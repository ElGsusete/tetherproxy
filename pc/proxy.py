#!/usr/bin/env python3
"""TetherProxy - local HTTP/HTTPS proxy to share this PC's connection on your LAN.

Pure Python standard library. HTTPS requests are tunnelled with CONNECT
without decrypting them.
"""

import argparse
import socket
import socketserver
import sys
import threading
import time
from urllib.parse import urlsplit

MAX_HEADER = 65536
BUFSIZE = 65536


def log(msg):
    print(time.strftime("%H:%M:%S"), msg, flush=True)


def _shutdown(sock, how):
    try:
        sock.shutdown(how)
    except OSError:
        pass


def _pipe(src, dst):
    try:
        while True:
            data = src.recv(BUFSIZE)
            if not data:
                break
            dst.sendall(data)
    except OSError:
        pass
    finally:
        _shutdown(dst, socket.SHUT_WR)


def _tunnel(client, upstream, rest=b""):
    if rest:
        try:
            upstream.sendall(rest)
        except OSError:
            return
    threading.Thread(target=_pipe, args=(client, upstream), daemon=True).start()
    _pipe(upstream, client)
    _shutdown(client, socket.SHUT_WR)
    try:
        upstream.close()
    except OSError:
        pass


class ProxyHandler(socketserver.BaseRequestHandler):
    def handle(self):
        client = self.request
        peer = self.client_address[0]
        client.settimeout(30)
        try:
            buf = b""
            while b"\r\n\r\n" not in buf:
                chunk = client.recv(BUFSIZE)
                if not chunk:
                    return
                buf += chunk
                if len(buf) > MAX_HEADER:
                    self._error(client, 431, "Request Header Fields Too Large")
                    return
        except OSError:
            return

        head, _, rest = buf.partition(b"\r\n\r\n")
        lines = head.split(b"\r\n")
        try:
            parts = lines[0].decode("latin-1").split()
            if len(parts) != 3:
                raise ValueError("request line")
            method, target, version = parts
        except ValueError:
            self._error(client, 400, "Bad Request")
            return

        headers = []
        for line in lines[1:]:
            if b":" not in line:
                continue
            k, v = line.split(b":", 1)
            headers.append((k.decode("latin-1").strip(), v.decode("latin-1").strip()))

        if method.upper() == "CONNECT":
            self._do_connect(client, peer, target, rest)
        else:
            self._do_http(client, peer, method, target, version, headers, rest)

    @staticmethod
    def _error(client, code, reason):
        body = f"{code} {reason}\n".encode("ascii")
        resp = (
            f"HTTP/1.1 {code} {reason}\r\n"
            "Content-Type: text/plain\r\n"
            f"Content-Length: {len(body)}\r\n"
            "Connection: close\r\n\r\n"
        ).encode("ascii") + body
        try:
            client.sendall(resp)
        except OSError:
            pass

    @staticmethod
    def _split_hostport(target, default_port):
        if target.startswith("["):
            end = target.find("]")
            if end == -1:
                return None, None
            host = target[1:end]
            rest = target[end + 1:]
            port = int(rest[1:]) if rest.startswith(":") and rest[1:].isdigit() else default_port
        elif target.count(":") == 1:
            h, p = target.rsplit(":", 1)
            if not p.isdigit():
                return None, None
            host, port = h, int(p)
        else:
            host, port = target, default_port
        if not host or not (1 <= port <= 65535):
            return None, None
        return host, port

    def _do_connect(self, client, peer, target, rest):
        host, port = self._split_hostport(target, 443)
        if not host:
            self._error(client, 400, "Bad Request")
            return
        try:
            upstream = socket.create_connection((host, port), timeout=30)
        except OSError as exc:
            log(f"{peer} CONNECT {host}:{port} FALLO ({exc})")
            self._error(client, 502, "Bad Gateway")
            return
        upstream.settimeout(None)
        client.settimeout(None)
        try:
            client.sendall(b"HTTP/1.1 200 Connection Established\r\n\r\n")
        except OSError:
            upstream.close()
            return
        log(f"{peer} CONNECT {host}:{port} OK")
        _tunnel(client, upstream, rest)

    def _do_http(self, client, peer, method, target, version, headers, rest):
        if target.startswith("/"):
            host_hdr = next((v for k, v in headers if k.lower() == "host"), "")
            if not host_hdr:
                self._error(client, 400, "Bad Request")
                return
            url = "http://" + host_hdr + target
        else:
            url = target
        try:
            u = urlsplit(url)
            port = u.port or 80
        except ValueError:
            self._error(client, 400, "Bad Request")
            return
        if u.scheme.lower() != "http" or not u.hostname:
            self._error(client, 400, "Bad Request")
            return
        host = u.hostname
        path = u.path or "/"
        if u.query:
            path += "?" + u.query

        has_upgrade = any(k.lower() == "upgrade" for k, _ in headers)
        out_headers = []
        have_host = False
        for k, v in headers:
            kl = k.lower()
            if kl in ("proxy-connection", "proxy-authorization", "proxy-authenticate"):
                continue
            if kl == "host":
                have_host = True
            if not has_upgrade and kl in ("connection", "keep-alive"):
                continue
            out_headers.append((k, v))
        if not have_host:
            out_headers.insert(0, ("Host", u.netloc))
        if not has_upgrade:
            out_headers.append(("Connection", "close"))

        try:
            upstream = socket.create_connection((host, port), timeout=30)
        except OSError as exc:
            log(f"{peer} {method} {url} FALLO ({exc})")
            self._error(client, 502, "Bad Gateway")
            return
        upstream.settimeout(None)
        client.settimeout(None)

        req = [f"{method} {path} {version}"]
        req += [f"{k}: {v}" for k, v in out_headers]
        raw = ("\r\n".join(req) + "\r\n\r\n").encode("latin-1", "replace") + rest
        try:
            upstream.sendall(raw)
        except OSError:
            upstream.close()
            return
        log(f"{peer} {method} {url}")
        _tunnel(client, upstream)


class ProxyServer(socketserver.ThreadingTCPServer):
    daemon_threads = True
    allow_reuse_address = True
    request_queue_size = 64

    def handle_error(self, request, client_address):
        exc = sys.exc_info()[1]
        if not isinstance(exc, OSError):
            log(f"Error con {client_address[0]}: {exc!r}")


def port_open(host, port, timeout=0.6):
    try:
        with socket.create_connection((host, port), timeout=timeout):
            return True
    except OSError:
        return False


def detect_lan_ip():
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.connect(("8.8.8.8", 80))
        return sock.getsockname()[0]
    except OSError:
        return None
    finally:
        sock.close()


def main():
    parser = argparse.ArgumentParser(description="TetherProxy - local HTTP/HTTPS proxy")
    parser.add_argument("--host", default="0.0.0.0",
                        help="address to bind (default: all interfaces)")
    parser.add_argument("--port", type=int, default=8080)
    args = parser.parse_args()

    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

    check_host = "127.0.0.1" if args.host in ("0.0.0.0", "::") else args.host
    if port_open(check_host, args.port):
        print(f"Something is already listening on {args.host}:{args.port}.")
        print("If the proxy is already running, there is no need to start it again.")
        return 0

    try:
        server = ProxyServer((args.host, args.port), ProxyHandler)
    except OSError as exc:
        print(f"Could not open {args.host}:{args.port}: {exc}")
        print("Check that the IP belongs to this PC and that the port is free.")
        return 1

    shown_host = args.host
    if args.host in ("0.0.0.0", "::"):
        shown_host = detect_lan_ip() or "127.0.0.1"
    base = f"http://{shown_host}:{args.port}"
    print("=" * 64)
    print(f" TetherProxy HTTP/HTTPS proxy listening on {args.host}:{args.port}")
    print("=" * 64)
    print(" On the other computer, configure the proxy:")
    print(f"   HTTP_PROXY  = {base}")
    print(f"   HTTPS_PROXY = {base}")
    print(f"   (address {shown_host}  port {args.port})")
    print("")
    print(" Keep this window open while using the proxy. Press Ctrl+C to stop.")
    print("")
    try:
        server.serve_forever(poll_interval=0.5)
    except KeyboardInterrupt:
        print("\nStopping proxy...")
    finally:
        server.server_close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
