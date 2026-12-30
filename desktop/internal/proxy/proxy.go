// Package proxy implements the same local HTTP/HTTPS relay as the Android app:
// CONNECT tunnels, plain HTTP forwarding, 64-connection limit, 10 minute idle
// timeout and self-loop protection.
package proxy

import (
	"bytes"
	"errors"
	"fmt"
	"io"
	"net"
	"net/url"
	"strconv"
	"strings"
	"sync"
	"sync/atomic"
	"time"
)

const (
	MaxHeaderBytes     = 65536
	MaxConcurrent      = 64
	DefaultIdleTimeout = 10 * time.Minute
)

var errHeaderTooLarge = errors.New("header too large")

// Event describes proxied activity for optional local console logging.
type Event struct {
	Kind     string        // "http" or "connect"
	Method   string        // HTTP method for Kind == "http"
	Target   string        // URL for HTTP, host:port for CONNECT
	Status   int           // HTTP response status when known
	Phase    string        // CONNECT phase: "open", "close" or "error"
	Bytes    int64         // response bytes or total tunnel bytes
	Duration time.Duration // elapsed time for the request or tunnel
}

type Config struct {
	Host          string
	Port          int
	IdleTimeout   time.Duration
	MaxConcurrent int
	OnEvent       func(Event)
}

type Server struct {
	cfg     Config
	mu      sync.Mutex
	ln      net.Listener
	conns   map[net.Conn]struct{}
	running atomic.Bool
	slots   chan struct{}
}

func New(cfg Config) *Server {
	if cfg.Host == "" {
		cfg.Host = "0.0.0.0"
	}
	if cfg.IdleTimeout <= 0 {
		cfg.IdleTimeout = DefaultIdleTimeout
	}
	if cfg.MaxConcurrent <= 0 {
		cfg.MaxConcurrent = MaxConcurrent
	}
	return &Server{cfg: cfg, conns: make(map[net.Conn]struct{})}
}

func (s *Server) Start() error {
	if !s.running.CompareAndSwap(false, true) {
		return nil
	}
	addr := net.JoinHostPort(s.cfg.Host, strconv.Itoa(s.cfg.Port))
	// An IPv4 listener must stay IPv4-only. A dual-stack wildcard socket can
	// silently share a port with another app bound to a specific IPv4 address.
	network := "tcp"
	if ip := net.ParseIP(s.cfg.Host); ip != nil && ip.To4() != nil {
		network = "tcp4"
	}
	ln, err := net.Listen(network, addr)
	if err != nil {
		s.running.Store(false)
		return err
	}
	s.mu.Lock()
	s.ln = ln
	s.slots = make(chan struct{}, s.cfg.MaxConcurrent)
	s.mu.Unlock()
	go s.acceptLoop(ln, s.slots)
	return nil
}

func (s *Server) Stop() {
	if !s.running.CompareAndSwap(true, false) {
		return
	}
	s.mu.Lock()
	ln := s.ln
	s.ln = nil
	conns := make([]net.Conn, 0, len(s.conns))
	for c := range s.conns {
		conns = append(conns, c)
	}
	s.mu.Unlock()
	if ln != nil {
		_ = ln.Close()
	}
	for _, c := range conns {
		_ = c.Close()
	}
}

func (s *Server) Running() bool { return s.running.Load() }
func (s *Server) Port() int     { return s.cfg.Port }
func (s *Server) Host() string  { return s.cfg.Host }

func (s *Server) emit(ev Event) {
	if s.cfg.OnEvent != nil {
		s.cfg.OnEvent(ev)
	}
}

func (s *Server) track(c net.Conn) {
	s.mu.Lock()
	s.conns[c] = struct{}{}
	s.mu.Unlock()
}

func (s *Server) untrack(c net.Conn) {
	s.mu.Lock()
	delete(s.conns, c)
	s.mu.Unlock()
}

func (s *Server) acceptLoop(ln net.Listener, slots chan struct{}) {
	for {
		conn, err := ln.Accept()
		if err != nil {
			return
		}
		select {
		case slots <- struct{}{}:
			s.track(conn)
			go func(c net.Conn) {
				defer func() {
					<-slots
					s.untrack(c)
					_ = c.Close()
				}()
				s.handle(c)
			}(conn)
		default:
			rejectOverloaded(conn)
		}
	}
}

func rejectOverloaded(c net.Conn) {
	_ = c.SetWriteDeadline(time.Now().Add(time.Second))
	body := "503 Service Unavailable\n"
	_, _ = io.WriteString(c, "HTTP/1.1 503 Service Unavailable\r\nContent-Type: text/plain\r\nContent-Length: "+
		strconv.Itoa(len(body))+"\r\nConnection: close\r\n\r\n"+body)
	_ = c.Close()
}

func (s *Server) handle(c net.Conn) {
	_ = c.SetReadDeadline(time.Now().Add(30 * time.Second))
	head, rest, err := readHeaders(c)
	if err != nil {
		if errors.Is(err, errHeaderTooLarge) {
			sendError(c, 431, "Request Header Fields Too Large")
		}
		return
	}
	lines := strings.Split(string(head), "\r\n")
	parts := strings.Fields(lines[0])
	if len(parts) != 3 || parts[0] == "" || parts[1] == "" {
		sendError(c, 400, "Bad Request")
		return
	}
	method, target, version := parts[0], parts[1], parts[2]
	headers := make([][2]string, 0, len(lines))
	for _, line := range lines[1:] {
		i := strings.IndexByte(line, ':')
		if i <= 0 {
			continue
		}
		headers = append(headers, [2]string{strings.TrimSpace(line[:i]), strings.TrimSpace(line[i+1:])})
	}
	if strings.EqualFold(method, "CONNECT") {
		s.handleConnect(c, target, rest)
		return
	}
	s.handleHTTP(c, method, target, version, headers, rest)
}

func readHeaders(c net.Conn) ([]byte, []byte, error) {
	buf := make([]byte, 0, 4096)
	tmp := make([]byte, 4096)
	sep := []byte("\r\n\r\n")
	for {
		n, err := c.Read(tmp)
		if n > 0 {
			buf = append(buf, tmp[:n]...)
			if idx := bytes.Index(buf, sep); idx >= 0 {
				return buf[:idx], buf[idx+4:], nil
			}
			if len(buf) > MaxHeaderBytes {
				return nil, nil, errHeaderTooLarge
			}
		}
		if err != nil {
			return nil, nil, err
		}
	}
}

func (s *Server) handleConnect(client net.Conn, target string, rest []byte) {
	started := time.Now()
	host, port, ok := splitHostPort(target, 443)
	if !ok || (port == s.cfg.Port && isLocalHostName(host)) {
		sendError(client, 400, "Bad Request")
		return
	}
	upstream, err := connectUpstream(host, port, 30*time.Second)
	if err != nil {
		sendError(client, 502, "Bad Gateway")
		s.emit(Event{Kind: "connect", Target: target, Phase: "error", Duration: time.Since(started)})
		return
	}
	defer upstream.Close()
	_ = client.SetDeadline(time.Time{})
	_ = upstream.SetDeadline(time.Time{})
	if _, err := io.WriteString(client, "HTTP/1.1 200 Connection Established\r\n\r\n"); err != nil {
		return
	}
	s.emit(Event{Kind: "connect", Target: target, Phase: "open"})
	if len(rest) > 0 {
		if _, err := upstream.Write(rest); err != nil {
			return
		}
	}
	bytes := relay(client, upstream, s.cfg.IdleTimeout)
	s.emit(Event{Kind: "connect", Target: target, Phase: "close", Bytes: bytes, Duration: time.Since(started)})
}

func (s *Server) handleHTTP(client net.Conn, method, target, version string, headers [][2]string, rest []byte) {
	started := time.Now()
	rawURL := target
	if strings.HasPrefix(target, "/") {
		hostHeader := headerValue(headers, "Host")
		if hostHeader == "" {
			sendError(client, 400, "Bad Request")
			return
		}
		if (strings.EqualFold(method, "GET") || strings.EqualFold(method, "HEAD")) && isPACPath(target) {
			servePAC(client, hostHeader, strings.EqualFold(method, "GET"), s.cfg.Port)
			return
		}
		rawURL = "http://" + hostHeader + target
	}
	u, err := url.Parse(rawURL)
	if err != nil || !strings.EqualFold(u.Scheme, "http") || u.Hostname() == "" {
		sendError(client, 400, "Bad Request")
		return
	}
	host := u.Hostname()
	port := 80
	if p := u.Port(); p != "" {
		port, err = parsePort(p)
		if err != nil {
			sendError(client, 400, "Bad Request")
			return
		}
	}
	if port == s.cfg.Port && isLocalHostName(host) {
		sendError(client, 400, "Bad Request")
		return
	}
	path := u.EscapedPath()
	if path == "" {
		path = "/"
	}
	if u.RawQuery != "" {
		path += "?" + u.RawQuery
	}
	logTarget := "http://" + u.Host + path

	hasUpgrade := false
	for _, h := range headers {
		if strings.EqualFold(h[0], "Upgrade") {
			hasUpgrade = true
			break
		}
	}
	out := make([][2]string, 0, len(headers)+2)
	haveHost := false
	for _, h := range headers {
		lk := strings.ToLower(h[0])
		if lk == "proxy-connection" || lk == "proxy-authorization" || lk == "proxy-authenticate" {
			continue
		}
		if lk == "host" {
			haveHost = true
		}
		if !hasUpgrade && (lk == "connection" || lk == "keep-alive") {
			continue
		}
		out = append(out, h)
	}
	if !haveHost {
		out = append([][2]string{{"Host", u.Host}}, out...)
	}
	if !hasUpgrade {
		out = append(out, [2]string{"Connection", "close"})
	}

	upstream, err := connectUpstream(host, port, 30*time.Second)
	if err != nil {
		sendError(client, 502, "Bad Gateway")
		s.emit(Event{Kind: "http", Method: method, Target: logTarget, Status: 502, Duration: time.Since(started)})
		return
	}
	defer upstream.Close()
	_ = client.SetDeadline(time.Time{})
	_ = upstream.SetDeadline(time.Time{})

	var b strings.Builder
	b.WriteString(method + " " + path + " " + version + "\r\n")
	for _, h := range out {
		b.WriteString(h[0] + ": " + h[1] + "\r\n")
	}
	b.WriteString("\r\n")
	if _, err := io.WriteString(upstream, b.String()); err != nil {
		return
	}
	if len(rest) > 0 {
		if _, err := upstream.Write(rest); err != nil {
			return
		}
	}
	status, bytes := relayHTTP(client, upstream, s.cfg.IdleTimeout)
	s.emit(Event{Kind: "http", Method: method, Target: logTarget, Status: status, Bytes: bytes, Duration: time.Since(started)})
}

func relay(client, upstream net.Conn, idle time.Duration) int64 {
	var total atomic.Int64
	done := make(chan struct{})
	go func() {
		total.Add(copyDir(upstream, client, idle))
		close(done)
	}()
	total.Add(copyDir(client, upstream, idle))
	_ = client.Close()
	_ = upstream.Close()
	<-done
	return total.Load()
}

// relayHTTP forwards an HTTP exchange and returns the upstream status code and
// the number of response bytes written back to the client.
func relayHTTP(client, upstream net.Conn, idle time.Duration) (int, int64) {
	done := make(chan struct{})
	go func() {
		copyDir(upstream, client, idle)
		close(done)
	}()
	buf := make([]byte, 32*1024)
	var status int
	var total int64
	var statusBuf []byte
	parsed := false
	for {
		if idle > 0 {
			_ = upstream.SetReadDeadline(time.Now().Add(idle))
		}
		n, err := upstream.Read(buf)
		if n > 0 {
			if !parsed {
				statusBuf = append(statusBuf, buf[:n]...)
				if idx := bytes.IndexByte(statusBuf, '\n'); idx >= 0 {
					status = parseStatusLine(string(statusBuf[:idx]))
					parsed = true
					statusBuf = nil
				} else if len(statusBuf) > 1024 {
					parsed = true
					statusBuf = nil
				}
			}
			if _, werr := client.Write(buf[:n]); werr != nil {
				break
			}
			total += int64(n)
		}
		if err != nil {
			break
		}
	}
	if tc, ok := client.(*net.TCPConn); ok {
		_ = tc.CloseWrite()
	} else {
		_ = client.Close()
	}
	_ = client.Close()
	_ = upstream.Close()
	<-done
	return status, total
}

func parseStatusLine(line string) int {
	line = strings.TrimRight(line, "\r")
	parts := strings.Fields(line)
	if len(parts) < 2 || !strings.HasPrefix(parts[0], "HTTP/") {
		return 0
	}
	code, err := strconv.Atoi(parts[1])
	if err != nil || code < 100 || code > 599 {
		return 0
	}
	return code
}

func copyDir(dst, src net.Conn, idle time.Duration) int64 {
	buf := make([]byte, 32*1024)
	var total int64
	for {
		if idle > 0 {
			_ = src.SetReadDeadline(time.Now().Add(idle))
		}
		n, err := src.Read(buf)
		if n > 0 {
			if _, werr := dst.Write(buf[:n]); werr != nil {
				break
			}
			total += int64(n)
		}
		if err != nil {
			break
		}
	}
	if tc, ok := dst.(*net.TCPConn); ok {
		_ = tc.CloseWrite()
	} else {
		_ = dst.Close()
	}
	return total
}

func headerValue(headers [][2]string, name string) string {
	for _, h := range headers {
		if strings.EqualFold(h[0], name) {
			return h[1]
		}
	}
	return ""
}

func isPACPath(target string) bool {
	return target == "/proxy.pac" || strings.HasPrefix(target, "/proxy.pac?")
}

func pacProxyHost(hostHeader string) string {
	host := strings.TrimSpace(hostHeader)
	if host == "" || strings.HasPrefix(host, "[") || len(host) > 80 {
		return "127.0.0.1"
	}
	if i := strings.LastIndexByte(host, ':'); i > 0 {
		host = host[:i]
	}
	if host == "" || len(host) > 64 {
		return "127.0.0.1"
	}
	for i := 0; i < len(host); i++ {
		c := host[i]
		ok := (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '.' || c == '-'
		if !ok {
			return "127.0.0.1"
		}
	}
	return host
}

func buildPAC(proxyHost string, proxyPort int) string {
	var b strings.Builder
	b.WriteString("function FindProxyForURL(url, host) {\n")
	b.WriteString("  if (isPlainHostName(host) || host == \"localhost\" || host == \"127.0.0.1\"")
	if proxyHost != "127.0.0.1" && proxyHost != "localhost" {
		b.WriteString(" || host == \"")
		b.WriteString(proxyHost)
		b.WriteString("\"")
	}
	b.WriteString(" || shExpMatch(host, \"127.*\") || shExpMatch(host, \"10.*\")")
	b.WriteString(" || shExpMatch(host, \"192.168.*\") || shExpMatch(host, \"169.254.*\")")
	b.WriteString(" || shExpMatch(host, \"*.local\")")
	for i := 16; i <= 31; i++ {
		fmt.Fprintf(&b, " || shExpMatch(host, \"172.%d.*\")", i)
	}
	b.WriteString(") {\n    return \"DIRECT\";\n  }\n")
	fmt.Fprintf(&b, "  return \"PROXY %s:%d; DIRECT\";\n}\n", proxyHost, proxyPort)
	return b.String()
}

func servePAC(c net.Conn, hostHeader string, includeBody bool, proxyPort int) {
	host := pacProxyHost(hostHeader)
	body := buildPAC(host, proxyPort)
	_ = c.SetWriteDeadline(time.Now().Add(5 * time.Second))
	head := fmt.Sprintf("HTTP/1.1 200 OK\r\nContent-Type: application/x-ns-proxy-autoconfig; charset=utf-8\r\nCache-Control: no-store\r\nContent-Length: %d\r\nConnection: close\r\n\r\n", len(body))
	_, _ = io.WriteString(c, head)
	if includeBody {
		_, _ = io.WriteString(c, body)
	}
}

func sendError(c net.Conn, code int, reason string) {
	_ = c.SetWriteDeadline(time.Now().Add(time.Second))
	body := fmt.Sprintf("%d %s\n", code, reason)
	_, _ = io.WriteString(c, fmt.Sprintf("HTTP/1.1 %d %s\r\nContent-Type: text/plain\r\nContent-Length: %d\r\nConnection: close\r\n\r\n%s",
		code, reason, len(body), body))
}

func splitHostPort(target string, defaultPort int) (string, int, bool) {
	if target == "" {
		return "", 0, false
	}
	if strings.HasPrefix(target, "[") {
		end := strings.IndexByte(target, ']')
		if end < 0 {
			return "", 0, false
		}
		host := target[1:end]
		if host == "" {
			return "", 0, false
		}
		rest := target[end+1:]
		port := defaultPort
		if rest != "" {
			if !strings.HasPrefix(rest, ":") {
				return "", 0, false
			}
			p, err := parsePort(rest[1:])
			if err != nil {
				return "", 0, false
			}
			port = p
		}
		return host, port, true
	}
	if i := strings.LastIndexByte(target, ':'); i >= 0 {
		host := target[:i]
		if host == "" || strings.Contains(host, ":") {
			return "", 0, false
		}
		p, err := parsePort(target[i+1:])
		if err != nil {
			return "", 0, false
		}
		return host, p, true
	}
	if defaultPort <= 0 {
		return "", 0, false
	}
	return target, defaultPort, true
}

func parsePort(s string) (int, error) {
	if s == "" || len(s) > 5 {
		return 0, errors.New("bad port")
	}
	for i := 0; i < len(s); i++ {
		if s[i] < '0' || s[i] > '9' {
			return 0, errors.New("bad port")
		}
	}
	v, err := strconv.Atoi(s)
	if err != nil || v < 1 || v > 65535 {
		return 0, errors.New("bad port")
	}
	return v, nil
}

func isLocalHostName(host string) bool {
	h := strings.ToLower(strings.Trim(host, "[]"))
	return h == "localhost" || h == "::1" || h == "0.0.0.0" || strings.HasPrefix(h, "127.")
}

func connectUpstream(host string, port int, timeout time.Duration) (net.Conn, error) {
	ips, err := net.LookupIP(host)
	if err != nil {
		return nil, err
	}
	var last error
	for _, ip := range ips {
		c, err := net.DialTimeout("tcp", net.JoinHostPort(ip.String(), strconv.Itoa(port)), timeout)
		if err == nil {
			return c, nil
		}
		last = err
	}
	if last == nil {
		last = fmt.Errorf("no addresses for %s", host)
	}
	return nil, last
}
