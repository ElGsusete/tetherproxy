package main

import (
	"context"
	"crypto/rand"
	"crypto/subtle"
	"encoding/hex"
	"encoding/json"
	"io/fs"
	"net"
	"net/http"
	"path"
	"strings"
	"time"
)

const contentSecurityPolicy = "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; font-src 'self'; connect-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

// UIServer serves the embedded panel and its loopback-only API.
type UIServer struct {
	app    *App
	token  string
	ln     net.Listener
	server *http.Server
	web    fs.FS
}

func NewUIServer(app *App) (*UIServer, error) {
	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return nil, err
	}
	raw := make([]byte, 24)
	if _, err := rand.Read(raw); err != nil {
		_ = ln.Close()
		return nil, err
	}
	webFS, err := fs.Sub(webAssets, "web")
	if err != nil {
		_ = ln.Close()
		return nil, err
	}
	u := &UIServer{
		app:   app,
		token: hex.EncodeToString(raw),
		ln:    ln,
		web:   webFS,
	}
	u.server = &http.Server{
		Handler:           u.routes(),
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       10 * time.Second,
		WriteTimeout:      15 * time.Second,
		IdleTimeout:       60 * time.Second,
	}
	return u, nil
}

func (u *UIServer) URL() string {
	return "http://" + u.ln.Addr().String() + "/?token=" + u.token
}

// DisplayAddr is the panel host:port without the session token.
func (u *UIServer) DisplayAddr() string {
	return u.ln.Addr().String()
}

func (u *UIServer) Start() {
	go func() {
		_ = u.server.Serve(u.ln)
	}()
}

func (u *UIServer) Close() error {
	ctx, cancel := context.WithTimeout(context.Background(), 2*time.Second)
	defer cancel()
	return u.server.Shutdown(ctx)
}

func (u *UIServer) routes() http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /{$}", u.handleIndex)
	mux.HandleFunc("GET /app.css", u.handleStatic)
	mux.HandleFunc("GET /app.js", u.handleStatic)
	mux.HandleFunc("GET /i18n.js", u.handleStatic)
	mux.HandleFunc("GET /fonts/{name}", u.handleFont)
	mux.HandleFunc("GET /favicon.ico", func(w http.ResponseWriter, r *http.Request) {
		u.serveAsset(w, r, "favicon.ico")
	})
	mux.HandleFunc("GET /api/state", u.requireToken(u.handleState))
	mux.HandleFunc("POST /api/start", u.requireToken(u.handleStart))
	mux.HandleFunc("POST /api/stop", u.requireToken(u.handleStop))
	mux.HandleFunc("POST /api/lang", u.requireToken(u.handleLang))
	mux.HandleFunc("POST /api/console/clear", u.requireToken(u.handleConsoleClear))
	mux.HandleFunc("POST /api/quit", u.requireToken(u.handleQuit))

	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		h := w.Header()
		h.Set("X-Content-Type-Options", "nosniff")
		h.Set("Referrer-Policy", "no-referrer")
		h.Set("X-Frame-Options", "DENY")
		h.Set("Content-Security-Policy", contentSecurityPolicy)
		mux.ServeHTTP(w, r)
	})
}

func (u *UIServer) tokenMatches(candidate string) bool {
	if candidate == "" || len(candidate) != len(u.token) {
		return false
	}
	return subtle.ConstantTimeCompare([]byte(candidate), []byte(u.token)) == 1
}

func (u *UIServer) requireToken(next http.HandlerFunc) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		if !u.tokenMatches(r.Header.Get("X-Tether-Token")) {
			writeJSON(w, http.StatusUnauthorized, map[string]any{
				"ok": false, "error": APIError{Code: "unauthorized"},
			})
			return
		}
		next(w, r)
	}
}

func (u *UIServer) handleIndex(w http.ResponseWriter, r *http.Request) {
	if !u.tokenMatches(r.URL.Query().Get("token")) {
		http.Error(w, "Forbidden", http.StatusForbidden)
		return
	}
	raw, err := fs.ReadFile(u.web, "index.html")
	if err != nil {
		http.Error(w, "Panel not available", http.StatusInternalServerError)
		return
	}
	page := strings.ReplaceAll(string(raw), "__TOKEN__", u.token)
	page = strings.ReplaceAll(page, "__VERSION__", u.app.version)
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	_, _ = w.Write([]byte(page))
}

func contentTypeFor(name string) string {
	switch path.Ext(name) {
	case ".css":
		return "text/css; charset=utf-8"
	case ".js":
		return "text/javascript; charset=utf-8"
	case ".ttf":
		return "font/ttf"
	case ".ico":
		return "image/x-icon"
	default:
		return "application/octet-stream"
	}
}

func (u *UIServer) serveAsset(w http.ResponseWriter, r *http.Request, name string) {
	data, err := fs.ReadFile(u.web, name)
	if err != nil {
		http.NotFound(w, r)
		return
	}
	w.Header().Set("Content-Type", contentTypeFor(name))
	w.Header().Set("Cache-Control", "public, max-age=3600")
	_, _ = w.Write(data)
}

func (u *UIServer) handleStatic(w http.ResponseWriter, r *http.Request) {
	switch r.URL.Path {
	case "/app.css", "/app.js", "/i18n.js":
		u.serveAsset(w, r, strings.TrimPrefix(r.URL.Path, "/"))
	default:
		http.NotFound(w, r)
	}
}

func (u *UIServer) handleFont(w http.ResponseWriter, r *http.Request) {
	name := r.PathValue("name")
	if name == "" || strings.ContainsAny(name, `/\`) || !strings.HasSuffix(name, ".ttf") {
		http.NotFound(w, r)
		return
	}
	data, err := fs.ReadFile(u.web, "fonts/"+name)
	if err != nil {
		http.NotFound(w, r)
		return
	}
	w.Header().Set("Content-Type", "font/ttf")
	w.Header().Set("Cache-Control", "public, max-age=3600")
	_, _ = w.Write(data)
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(v)
}

func writeAPIError(w http.ResponseWriter, status int, code string, port int) {
	writeJSON(w, status, map[string]any{
		"ok":    false,
		"error": APIError{Code: code, Port: port},
	})
}

func decodeJSON(w http.ResponseWriter, r *http.Request, dst any) error {
	r.Body = http.MaxBytesReader(w, r.Body, 1024)
	dec := json.NewDecoder(r.Body)
	return dec.Decode(dst)
}

func (u *UIServer) handleState(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, u.app.State())
}

func (u *UIServer) handleStart(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Port int `json:"port"`
	}
	if err := decodeJSON(w, r, &req); err != nil {
		writeAPIError(w, http.StatusBadRequest, "invalid_port", 0)
		return
	}
	if req.Port < minPort || req.Port > maxPort {
		writeAPIError(w, http.StatusBadRequest, "invalid_port", 0)
		return
	}
	state, apiErr := u.app.Start(req.Port)
	if apiErr != nil {
		writeAPIError(w, http.StatusConflict, apiErr.Code, apiErr.Port)
		return
	}
	writeJSON(w, http.StatusOK, state)
}

func (u *UIServer) handleStop(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, u.app.Stop())
}

func (u *UIServer) handleLang(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Lang string `json:"lang"`
	}
	if err := decodeJSON(w, r, &req); err != nil || !supportedLangs[req.Lang] {
		writeAPIError(w, http.StatusBadRequest, "invalid_lang", 0)
		return
	}
	state, apiErr := u.app.SetLang(req.Lang)
	if apiErr != nil {
		writeAPIError(w, http.StatusBadRequest, apiErr.Code, 0)
		return
	}
	writeJSON(w, http.StatusOK, state)
}

func (u *UIServer) handleConsoleClear(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, u.app.ClearLog())
}

func (u *UIServer) handleQuit(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
	time.AfterFunc(150*time.Millisecond, u.app.RequestQuit)
}
