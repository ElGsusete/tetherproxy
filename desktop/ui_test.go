package main

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/http/httptest"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func freePort(t *testing.T) int {
	t.Helper()
	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatalf("free port: %v", err)
	}
	port := ln.Addr().(*net.TCPAddr).Port
	_ = ln.Close()
	return port
}

func newTestUI(t *testing.T, version string) (*App, *UIServer, string) {
	t.Helper()
	cfg := filepath.Join(t.TempDir(), "tetherproxy.config.json")
	app := NewApp(version, "127.0.0.1", cfg)
	ui, err := NewUIServer(app)
	if err != nil {
		t.Fatalf("NewUIServer: %v", err)
	}
	ui.Start()
	t.Cleanup(func() {
		_ = ui.Close()
		app.Stop()
	})
	return app, ui, "http://" + ui.ln.Addr().String()
}

func apiRequest(t *testing.T, method, url, token string, body any) (*http.Response, map[string]any) {
	t.Helper()
	var reader io.Reader
	if body != nil {
		raw, err := json.Marshal(body)
		if err != nil {
			t.Fatal(err)
		}
		reader = bytes.NewReader(raw)
	}
	req, err := http.NewRequest(method, url, reader)
	if err != nil {
		t.Fatal(err)
	}
	if token != "" {
		req.Header.Set("X-Tether-Token", token)
	}
	if body != nil {
		req.Header.Set("Content-Type", "application/json")
	}
	resp, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatalf("%s %s: %v", method, url, err)
	}
	defer resp.Body.Close()
	var decoded map[string]any
	raw, _ := io.ReadAll(resp.Body)
	_ = json.Unmarshal(raw, &decoded)
	return resp, decoded
}

func TestIndexTokenInjectionAndStaticAssets(t *testing.T) {
	_, ui, base := newTestUI(t, "9.9.9")

	resp, err := http.Get(base + "/")
	if err != nil {
		t.Fatal(err)
	}
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusForbidden {
		t.Fatalf("index without token: got %d, want 403", resp.StatusCode)
	}

	resp, err = http.Get(base + "/?token=wrong")
	if err != nil {
		t.Fatal(err)
	}
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusForbidden {
		t.Fatalf("index with wrong token: got %d, want 403", resp.StatusCode)
	}

	resp, err = http.Get(base + "/?token=" + ui.token)
	if err != nil {
		t.Fatal(err)
	}
	page, _ := io.ReadAll(resp.Body)
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("index with token: got %d, want 200", resp.StatusCode)
	}
	html := string(page)
	if !strings.Contains(html, `content="`+ui.token+`"`) {
		t.Fatal("index did not inject the session token")
	}
	if !strings.Contains(html, `content="9.9.9"`) {
		t.Fatal("index did not inject the version")
	}
	if strings.Contains(html, "__TOKEN__") || strings.Contains(html, "__VERSION__") {
		t.Fatal("index still contains placeholders")
	}
	if got := resp.Header.Get("Content-Security-Policy"); !strings.Contains(got, "default-src 'self'") {
		t.Fatalf("missing CSP header: %q", got)
	}
	if got := resp.Header.Get("Cache-Control"); got != "no-store" {
		t.Fatalf("index cache-control: %q", got)
	}

	for _, asset := range []string{"/app.css", "/app.js", "/i18n.js", "/fonts/ibm_plex_sans_regular.ttf"} {
		resp, err := http.Get(base + asset)
		if err != nil {
			t.Fatal(err)
		}
		_, _ = io.Copy(io.Discard, resp.Body)
		_ = resp.Body.Close()
		if resp.StatusCode != http.StatusOK {
			t.Fatalf("%s: got %d, want 200", asset, resp.StatusCode)
		}
	}

	resp, err = http.Get(base + "/favicon.ico")
	if err != nil {
		t.Fatal(err)
	}
	ico, _ := io.ReadAll(resp.Body)
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusOK || resp.Header.Get("Content-Type") != "image/x-icon" {
		t.Fatalf("favicon: status=%d type=%q", resp.StatusCode, resp.Header.Get("Content-Type"))
	}
	if len(ico) < 6 || ico[0] != 0 || ico[1] != 0 || ico[2] != 1 || ico[3] != 0 {
		t.Fatalf("favicon is not an ICO file: % x", ico[:min(len(ico), 8)])
	}

	for _, missing := range []string{"/nope", "/fonts/missing.ttf", "/fonts/..%2fapp.js"} {
		resp, err := http.Get(base + missing)
		if err != nil {
			t.Fatal(err)
		}
		_ = resp.Body.Close()
		if resp.StatusCode != http.StatusNotFound {
			t.Fatalf("%s: got %d, want 404", missing, resp.StatusCode)
		}
	}
}

func TestAPIRequiresToken(t *testing.T) {
	_, ui, base := newTestUI(t, "2.0.0")

	resp, _ := apiRequest(t, "GET", base+"/api/state", "", nil)
	if resp.StatusCode != http.StatusUnauthorized {
		t.Fatalf("state without token: got %d, want 401", resp.StatusCode)
	}
	resp, _ = apiRequest(t, "GET", base+"/api/state", "not-the-token", nil)
	if resp.StatusCode != http.StatusUnauthorized {
		t.Fatalf("state with wrong token: got %d, want 401", resp.StatusCode)
	}
	resp, body := apiRequest(t, "GET", base+"/api/state", ui.token, nil)
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("state: got %d, want 200", resp.StatusCode)
	}
	if body["ok"] != true || body["running"] != false || body["port"] != float64(8080) || body["lang"] != "en" {
		t.Fatalf("unexpected initial state: %#v", body)
	}
	if body["version"] != "2.0.0" || body["maxConnections"] != float64(64) || body["idleMinutes"] != float64(10) {
		t.Fatalf("unexpected state metadata: %#v", body)
	}
	addrs, _ := body["addresses"].([]any)
	if len(addrs) == 0 {
		t.Fatal("state should always include at least one address")
	}
}

func TestStartStopAndProxyTraffic(t *testing.T) {
	app, ui, base := newTestUI(t, "2.0.0")
	upstream := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = io.WriteString(w, "hello from upstream")
	}))
	defer upstream.Close()

	port := freePort(t)
	resp, body := apiRequest(t, "POST", base+"/api/start", ui.token, map[string]any{"port": port})
	if resp.StatusCode != http.StatusOK || body["running"] != true || body["activePort"] != float64(port) || body["port"] != float64(port) {
		t.Fatalf("start failed: status=%d body=%#v", resp.StatusCode, body)
	}

	conn, err := net.DialTimeout("tcp", fmt.Sprintf("127.0.0.1:%d", port), 2*time.Second)
	if err != nil {
		t.Fatalf("dial proxy: %v", err)
	}
	target := strings.TrimPrefix(upstream.URL, "http://")
	_, _ = fmt.Fprintf(conn, "GET %s/check HTTP/1.1\r\nHost: %s\r\nConnection: close\r\n\r\n", upstream.URL, target)
	_ = conn.SetReadDeadline(time.Now().Add(5 * time.Second))
	raw, _ := io.ReadAll(conn)
	_ = conn.Close()
	if !strings.Contains(string(raw), "200 OK") || !strings.Contains(string(raw), "hello from upstream") {
		t.Fatalf("proxy response unexpected: %q", string(raw))
	}

	// A second app instance cannot open the same port.
	otherCfg := filepath.Join(t.TempDir(), "other.json")
	other := NewApp("2.0.0", "127.0.0.1", otherCfg)
	_, apiErr := other.Start(port)
	if apiErr == nil || apiErr.Code != "port_busy" || apiErr.Port != port {
		t.Fatalf("expected port_busy, got %#v", apiErr)
	}

	resp, body = apiRequest(t, "POST", base+"/api/stop", ui.token, map[string]any{})
	if resp.StatusCode != http.StatusOK || body["running"] != false {
		t.Fatalf("stop failed: status=%d body=%#v", resp.StatusCode, body)
	}

	// The port is free again and the listener really stopped.
	if conn, err := net.DialTimeout("tcp", fmt.Sprintf("127.0.0.1:%d", port), 300*time.Millisecond); err == nil {
		_ = conn.Close()
		t.Fatal("proxy port still accepts connections after stop")
	}
	resp, body = apiRequest(t, "POST", base+"/api/start", ui.token, map[string]any{"port": port})
	if resp.StatusCode != http.StatusOK || body["running"] != true {
		t.Fatalf("restart failed: status=%d body=%#v", resp.StatusCode, body)
	}
	stored := loadConfig(filepath.Join(filepath.Dir(app.configPath), "tetherproxy.config.json"))
	if stored.Port != port {
		t.Fatalf("port was not persisted: %+v", stored)
	}
}

func TestWildcardBindDetectsIPv4Conflict(t *testing.T) {
	occupied, err := net.Listen("tcp4", "0.0.0.0:0")
	if err != nil {
		t.Fatal(err)
	}
	defer occupied.Close()
	port := occupied.Addr().(*net.TCPAddr).Port

	app := NewApp("2.0.0", "0.0.0.0", filepath.Join(t.TempDir(), "config.json"))
	if _, apiErr := app.Start(port); apiErr == nil || apiErr.Code != "port_busy" || apiErr.Port != port {
		t.Fatalf("expected port_busy on an occupied IPv4 port, got %#v", apiErr)
	}
	if app.State().Running {
		t.Fatal("app must not report running after a failed bind")
	}
}

func TestStartRejectsInvalidPort(t *testing.T) {
	_, ui, base := newTestUI(t, "2.0.0")
	for _, port := range []int{0, 80, 1023, 65536, -1} {
		resp, body := apiRequest(t, "POST", base+"/api/start", ui.token, map[string]any{"port": port})
		if resp.StatusCode != http.StatusBadRequest {
			t.Fatalf("port %d: got status %d, want 400", port, resp.StatusCode)
		}
		errObj, _ := body["error"].(map[string]any)
		if errObj["code"] != "invalid_port" {
			t.Fatalf("port %d: unexpected error %#v", port, body)
		}
	}

	req, _ := http.NewRequest("POST", base+"/api/start", strings.NewReader("{broken"))
	req.Header.Set("X-Tether-Token", ui.token)
	resp, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	_ = resp.Body.Close()
	if resp.StatusCode != http.StatusBadRequest {
		t.Fatalf("malformed body: got %d, want 400", resp.StatusCode)
	}
}

func TestLanguagePersistsAndValidates(t *testing.T) {
	app, ui, base := newTestUI(t, "2.0.0")
	resp, body := apiRequest(t, "POST", base+"/api/lang", ui.token, map[string]any{"lang": "es"})
	if resp.StatusCode != http.StatusOK || body["lang"] != "es" {
		t.Fatalf("set lang failed: status=%d body=%#v", resp.StatusCode, body)
	}
	if stored := loadConfig(app.configPath); stored.Lang != "es" {
		t.Fatalf("lang was not saved: %+v", stored)
	}
	reloaded := NewApp("2.0.0", "0.0.0.0", app.configPath)
	if got := reloaded.State().Lang; got != "es" {
		t.Fatalf("lang did not survive reload: %q", got)
	}

	resp, body = apiRequest(t, "POST", base+"/api/lang", ui.token, map[string]any{"lang": "xx"})
	if resp.StatusCode != http.StatusBadRequest {
		t.Fatalf("invalid lang: got status %d, want 400", resp.StatusCode)
	}
	errObj, _ := body["error"].(map[string]any)
	if errObj["code"] != "invalid_lang" {
		t.Fatalf("invalid lang error: %#v", body)
	}
}

func TestQuitEndpointSignalsApp(t *testing.T) {
	app, ui, base := newTestUI(t, "2.0.0")
	quitCh := make(chan struct{}, 1)
	app.SetQuitFunc(func() {
		quitCh <- struct{}{}
	})
	resp, body := apiRequest(t, "POST", base+"/api/quit", ui.token, map[string]any{})
	if resp.StatusCode != http.StatusOK || body["ok"] != true {
		t.Fatalf("quit failed: status=%d body=%#v", resp.StatusCode, body)
	}
	select {
	case <-quitCh:
	case <-time.After(2 * time.Second):
		t.Fatal("quit signal was not sent")
	}
}

func TestConsoleLogAndClear(t *testing.T) {
	app, ui, base := newTestUI(t, "2.5.0")
	app.LogStartup(ui.DisplayAddr())

	_, state := apiRequest(t, "GET", base+"/api/state", ui.token, nil)
	log, ok := state["log"].([]any)
	if !ok || len(log) != 1 {
		t.Fatalf("expected one startup log entry: %#v", state["log"])
	}
	first := log[0].(map[string]any)
	if first["kind"] != "app" || first["target"] != "TetherProxy Desktop 2.5.0" || first["detail"] != ui.DisplayAddr() {
		t.Fatalf("unexpected startup entry: %#v", first)
	}

	port := freePort(t)
	resp, body := apiRequest(t, "POST", base+"/api/start", ui.token, map[string]any{"port": port})
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("start failed: %d %#v", resp.StatusCode, body)
	}
	log, _ = body["log"].([]any)
	if len(log) != 2 {
		t.Fatalf("expected startup and start entries: %#v", body["log"])
	}
	start := log[1].(map[string]any)
	if start["kind"] != "proxy" || start["action"] != "start" || start["target"] != fmt.Sprintf("127.0.0.1:%d", port) {
		t.Fatalf("unexpected proxy start entry: %#v", start)
	}

	resp, _ = apiRequest(t, "POST", base+"/api/console/clear", "", map[string]any{})
	if resp.StatusCode != http.StatusUnauthorized {
		t.Fatalf("clear without token: got %d, want 401", resp.StatusCode)
	}
	resp, body = apiRequest(t, "POST", base+"/api/console/clear", ui.token, map[string]any{})
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("clear failed: %d %#v", resp.StatusCode, body)
	}
	if log, ok = body["log"].([]any); !ok || len(log) != 0 {
		t.Fatalf("expected empty log after clear: %#v", body["log"])
	}

	resp, body = apiRequest(t, "POST", base+"/api/stop", ui.token, map[string]any{})
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("stop failed: %d %#v", resp.StatusCode, body)
	}
	log, _ = body["log"].([]any)
	if len(log) != 1 {
		t.Fatalf("expected one stop entry: %#v", body["log"])
	}
	stop := log[0].(map[string]any)
	if stop["kind"] != "proxy" || stop["action"] != "stop" {
		t.Fatalf("unexpected proxy stop entry: %#v", stop)
	}

	occupied, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer occupied.Close()
	busyPort := occupied.Addr().(*net.TCPAddr).Port
	resp, _ = apiRequest(t, "POST", base+"/api/start", ui.token, map[string]any{"port": busyPort})
	if resp.StatusCode != http.StatusConflict {
		t.Fatalf("busy start: got %d, want 409", resp.StatusCode)
	}
	_, state = apiRequest(t, "GET", base+"/api/state", ui.token, nil)
	log = state["log"].([]any)
	last := log[len(log)-1].(map[string]any)
	if last["kind"] != "error" || last["action"] != "port_busy" || last["target"] != fmt.Sprintf("%d", busyPort) {
		t.Fatalf("unexpected busy entry: %#v", last)
	}
}
