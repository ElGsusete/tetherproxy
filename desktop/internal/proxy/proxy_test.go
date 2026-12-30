package proxy

import (
	"bufio"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/http/httptest"
	"net/url"
	"strings"
	"sync"
	"testing"
	"time"
)

func freePort(t *testing.T) int {
	t.Helper()
	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	port := ln.Addr().(*net.TCPAddr).Port
	_ = ln.Close()
	return port
}

func startServer(t *testing.T, idle time.Duration) (*Server, int) {
	t.Helper()
	port := freePort(t)
	s := New(Config{Host: "127.0.0.1", Port: port, IdleTimeout: idle})
	if err := s.Start(); err != nil {
		t.Fatal(err)
	}
	t.Cleanup(s.Stop)
	return s, port
}

func TestPlainHTTPProxy(t *testing.T) {
	upstream := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = io.WriteString(w, "hello "+r.URL.Path)
	}))
	defer upstream.Close()

	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "GET %s/ok HTTP/1.1\r\nHost: %s\r\n\r\n", upstream.URL, strings.TrimPrefix(upstream.URL, "http://"))
	data, err := io.ReadAll(conn)
	if err != nil {
		t.Fatal(err)
	}
	if !strings.Contains(string(data), "200 OK") || !strings.Contains(string(data), "hello /ok") {
		t.Fatalf("unexpected response: %q", string(data))
	}
}

func TestConnectTunnelEcho(t *testing.T) {
	echoLn, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer echoLn.Close()
	go func() {
		for {
			c, err := echoLn.Accept()
			if err != nil {
				return
			}
			go func(c net.Conn) {
				defer c.Close()
				_, _ = io.Copy(c, c)
			}(c)
		}
	}()

	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "CONNECT %s HTTP/1.1\r\nHost: %s\r\n\r\n", echoLn.Addr().String(), echoLn.Addr().String())
	br := bufio.NewReader(conn)
	line, err := br.ReadString('\n')
	if err != nil {
		t.Fatal(err)
	}
	if !strings.Contains(line, "200") {
		t.Fatalf("expected 200, got %q", line)
	}
	for {
		l, _ := br.ReadString('\n')
		if l == "\r\n" || l == "" {
			break
		}
	}
	_, _ = conn.Write([]byte("ping"))
	buf := make([]byte, 4)
	if _, err := io.ReadFull(br, buf); err != nil {
		t.Fatal(err)
	}
	if string(buf) != "ping" {
		t.Fatalf("unexpected echo %q", string(buf))
	}
}

func TestSelfLoopRejected(t *testing.T) {
	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "CONNECT 127.0.0.1:%d HTTP/1.1\r\nHost: x\r\n\r\n", port)
	data, _ := io.ReadAll(conn)
	if !strings.Contains(string(data), "400 Bad Request") {
		t.Fatalf("expected 400, got %q", string(data))
	}
}

func TestConnectionLimit(t *testing.T) {
	_, port := startServer(t, 5*time.Second)
	addr := fmt.Sprintf("127.0.0.1:%d", port)
	conns := make([]net.Conn, 0, MaxConcurrent)
	for i := 0; i < MaxConcurrent; i++ {
		c, err := net.Dial("tcp", addr)
		if err != nil {
			t.Fatal(err)
		}
		conns = append(conns, c)
	}
	defer func() {
		for _, c := range conns {
			_ = c.Close()
		}
	}()
	time.Sleep(150 * time.Millisecond)

	extra, err := net.Dial("tcp", addr)
	if err != nil {
		t.Fatal(err)
	}
	_ = extra.SetReadDeadline(time.Now().Add(2 * time.Second))
	data, _ := io.ReadAll(extra)
	_ = extra.Close()
	if !strings.Contains(string(data), "503 Service Unavailable") {
		t.Fatalf("expected 503, got %q", string(data))
	}

	for i := 0; i < 5; i++ {
		_ = conns[i].Close()
	}
	time.Sleep(200 * time.Millisecond)
	next, err := net.Dial("tcp", addr)
	if err != nil {
		t.Fatal(err)
	}
	defer next.Close()
	_, _ = fmt.Fprintf(next, "CONNECT 127.0.0.1:%d HTTP/1.1\r\nHost: x\r\n\r\n", port)
	_ = next.SetReadDeadline(time.Now().Add(time.Second))
	line, _ := bufio.NewReader(next).ReadString('\n')
	if !strings.Contains(line, "400") {
		t.Fatalf("expected slot to be reusable, got %q", line)
	}
}

func TestIdleTunnelClosed(t *testing.T) {
	echoLn, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer echoLn.Close()
	go func() {
		for {
			c, err := echoLn.Accept()
			if err != nil {
				return
			}
			go func(c net.Conn) {
				buf := make([]byte, 64)
				for {
					if _, err := c.Read(buf); err != nil {
						_ = c.Close()
						return
					}
				}
			}(c)
		}
	}()

	_, port := startServer(t, 250*time.Millisecond)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "CONNECT %s HTTP/1.1\r\nHost: x\r\n\r\n", echoLn.Addr().String())
	br := bufio.NewReader(conn)
	line, _ := br.ReadString('\n')
	if !strings.Contains(line, "200") {
		t.Fatalf("expected 200, got %q", line)
	}
	for {
		l, _ := br.ReadString('\n')
		if l == "\r\n" || l == "" {
			break
		}
	}
	_ = conn.SetReadDeadline(time.Now().Add(3 * time.Second))
	start := time.Now()
	_, err = br.ReadByte()
	if err == nil {
		t.Fatal("expected tunnel to be closed by idle timeout")
	}
	if time.Since(start) < 150*time.Millisecond {
		t.Fatalf("tunnel closed too early: %v", time.Since(start))
	}
}

func TestPACFileServedOnProxyPort(t *testing.T) {
	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "GET /proxy.pac HTTP/1.1\r\nHost: 192.168.1.50:%d\r\nConnection: close\r\n\r\n", port)
	data, err := io.ReadAll(conn)
	if err != nil {
		t.Fatal(err)
	}
	text := string(data)
	if !strings.Contains(text, "200 OK") {
		t.Fatalf("expected 200, got %q", text)
	}
	if !strings.Contains(text, "application/x-ns-proxy-autoconfig") {
		t.Fatalf("missing PAC content type: %q", text)
	}
	want := fmt.Sprintf("PROXY 192.168.1.50:%d; DIRECT", port)
	if !strings.Contains(text, want) {
		t.Fatalf("PAC missing %q: %q", want, text)
	}
	for _, token := range []string{"FindProxyForURL", "localhost", "192.168.*", "172.31.*", "DIRECT"} {
		if !strings.Contains(text, token) {
			t.Fatalf("PAC missing token %q", token)
		}
	}
}

func TestPACFileSanitizesHostHeader(t *testing.T) {
	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	fmt.Fprintf(conn, "GET /proxy.pac HTTP/1.1\r\nHost: evil\";alert(1)//:%d\r\nConnection: close\r\n\r\n", port)
	data, _ := io.ReadAll(conn)
	text := string(data)
	if strings.Contains(text, "alert(1)") {
		t.Fatalf("host header was injected into PAC: %q", text)
	}
	if !strings.Contains(text, fmt.Sprintf("PROXY 127.0.0.1:%d; DIRECT", port)) {
		t.Fatalf("expected loopback fallback in PAC: %q", text)
	}
}

func TestPACDoesNotCountAsTunnel(t *testing.T) {
	s, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	fmt.Fprintf(conn, "GET /proxy.pac HTTP/1.1\r\nHost: 127.0.0.1:%d\r\nConnection: close\r\n\r\n", port)
	_, _ = io.ReadAll(conn)
	_ = conn.Close()
	time.Sleep(100 * time.Millisecond)
	if !s.Running() {
		t.Fatal("PAC request must not stop the server")
	}
}

func TestMalformedRequest(t *testing.T) {
	_, port := startServer(t, time.Second)
	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	_, _ = conn.Write([]byte("GARBAGE\r\n\r\n"))
	data, _ := io.ReadAll(conn)
	if !strings.Contains(string(data), "400 Bad Request") {
		t.Fatalf("expected 400, got %q", string(data))
	}
}

func TestConcurrentRequests(t *testing.T) {
	upstream := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = io.WriteString(w, "ok")
	}))
	defer upstream.Close()
	_, port := startServer(t, time.Second)
	var wg sync.WaitGroup
	errs := make(chan error, 8)
	for i := 0; i < 8; i++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
			if err != nil {
				errs <- err
				return
			}
			defer conn.Close()
			fmt.Fprintf(conn, "GET %s/x HTTP/1.1\r\nHost: %s\r\n\r\n", upstream.URL, strings.TrimPrefix(upstream.URL, "http://"))
			data, _ := io.ReadAll(conn)
			if !strings.Contains(string(data), "200 OK") {
				errs <- fmt.Errorf("bad response: %q", string(data))
			}
		}()
	}
	wg.Wait()
	close(errs)
	for err := range errs {
		t.Fatal(err)
	}
}

func TestEventCallbacksForHTTPAndConnect(t *testing.T) {
	events := make(chan Event, 32)
	upstream := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = io.WriteString(w, "hello events")
	}))
	defer upstream.Close()

	port := freePort(t)
	server := New(Config{
		Host:        "127.0.0.1",
		Port:        port,
		IdleTimeout: time.Second,
		OnEvent:     func(ev Event) { events <- ev },
	})
	if err := server.Start(); err != nil {
		t.Fatal(err)
	}
	t.Cleanup(server.Stop)

	proxyURL, _ := url.Parse(fmt.Sprintf("http://127.0.0.1:%d", port))
	client := &http.Client{Transport: &http.Transport{Proxy: http.ProxyURL(proxyURL)}}
	resp, err := client.Get(upstream.URL + "/events")
	if err != nil {
		t.Fatal(err)
	}
	body, _ := io.ReadAll(resp.Body)
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusOK || string(body) != "hello events" {
		t.Fatalf("unexpected response: %d %q", resp.StatusCode, string(body))
	}

	var httpEvent Event
	waitEvents(t, events, 2*time.Second, func(ev Event) bool {
		if ev.Kind == "http" {
			httpEvent = ev
			return true
		}
		return false
	})
	if httpEvent.Method != http.MethodGet || httpEvent.Status != http.StatusOK || httpEvent.Bytes <= 0 || httpEvent.Duration <= 0 {
		t.Fatalf("unexpected http event: %+v", httpEvent)
	}
	if !strings.Contains(httpEvent.Target, "/events") || !strings.HasPrefix(httpEvent.Target, "http://") {
		t.Fatalf("unexpected http target: %q", httpEvent.Target)
	}

	echoLn, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer echoLn.Close()
	go func() {
		for {
			c, err := echoLn.Accept()
			if err != nil {
				return
			}
			go func(c net.Conn) {
				defer c.Close()
				_, _ = io.Copy(c, c)
			}(c)
		}
	}()

	conn, err := net.Dial("tcp", fmt.Sprintf("127.0.0.1:%d", port))
	if err != nil {
		t.Fatal(err)
	}
	fmt.Fprintf(conn, "CONNECT %s HTTP/1.1\r\nHost: %s\r\n\r\n", echoLn.Addr().String(), echoLn.Addr().String())
	br := bufio.NewReader(conn)
	line, err := br.ReadString('\n')
	if err != nil || !strings.Contains(line, "200") {
		t.Fatalf("connect failed: %q %v", line, err)
	}
	for {
		l, _ := br.ReadString('\n')
		if l == "\r\n" || l == "" {
			break
		}
	}
	_, _ = conn.Write([]byte("ping"))
	buf := make([]byte, 4)
	if _, err := io.ReadFull(br, buf); err != nil {
		t.Fatal(err)
	}
	_ = conn.Close()

	var hasOpen, hasClose bool
	waitEvents(t, events, 2*time.Second, func(ev Event) bool {
		if ev.Kind != "connect" || ev.Target != echoLn.Addr().String() {
			return false
		}
		if ev.Phase == "open" {
			hasOpen = true
		}
		if ev.Phase == "close" {
			hasClose = true
			if ev.Bytes < 8 || ev.Duration <= 0 {
				t.Fatalf("unexpected connect close event: %+v", ev)
			}
		}
		return hasOpen && hasClose
	})
}

func waitEvents(t *testing.T, events <-chan Event, timeout time.Duration, match func(Event) bool) {
	t.Helper()
	deadline := time.After(timeout)
	for {
		select {
		case ev := <-events:
			if match(ev) {
				return
			}
		case <-deadline:
			t.Fatal("timed out waiting for proxy events")
		}
	}
}
