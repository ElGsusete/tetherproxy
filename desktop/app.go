package main

import (
	"fmt"
	"sync"
	"time"

	"github.com/ElGsusete/tetherproxy/desktop/internal/proxy"
)

// APIError is safe to return to the local panel. Codes are translated there.
type APIError struct {
	Code string `json:"code"`
	Port int    `json:"port,omitempty"`
}

func (e *APIError) Error() string {
	if e.Port > 0 {
		return fmt.Sprintf("%s: %d", e.Code, e.Port)
	}
	return e.Code
}

// State is the snapshot the web panel renders.
type State struct {
	OK             bool     `json:"ok"`
	Running        bool     `json:"running"`
	Port           int      `json:"port"`
	ActivePort     int      `json:"activePort"`
	Addresses      []string `json:"addresses"`
	Lang           string   `json:"lang"`
	Version        string   `json:"version"`
	Host           string   `json:"host"`
	IdleMinutes    int      `json:"idleMinutes"`
	MaxConnections int      `json:"maxConnections"`
}

// App owns the proxy process, the persistent settings and the quit signal.
type App struct {
	version    string
	host       string
	configPath string

	mu         sync.Mutex
	port       int
	activePort int
	lang       string
	srv        *proxy.Server
	quit       func()
}

func NewApp(version, host, configPath string) *App {
	if host == "" {
		host = "0.0.0.0"
	}
	cfg := loadConfig(configPath)
	return &App{
		version:    version,
		host:       host,
		configPath: configPath,
		port:       cfg.Port,
		activePort: cfg.Port,
		lang:       cfg.Lang,
	}
}

func (a *App) SetQuitFunc(fn func()) {
	a.mu.Lock()
	a.quit = fn
	a.mu.Unlock()
}

func (a *App) RequestQuit() {
	a.mu.Lock()
	fn := a.quit
	a.mu.Unlock()
	if fn != nil {
		fn()
	}
}

func (a *App) persistLocked() {
	_ = saveConfig(a.configPath, Config{Port: a.port, Lang: a.lang})
}

func (a *App) state() State {
	a.mu.Lock()
	running := a.srv != nil
	port := a.port
	activePort := a.port
	if running {
		activePort = a.activePort
	}
	lang := a.lang
	a.mu.Unlock()

	return State{
		OK:             true,
		Running:        running,
		Port:           port,
		ActivePort:     activePort,
		Addresses:      localIPv4Addresses(),
		Lang:           lang,
		Version:        a.version,
		Host:           a.host,
		IdleMinutes:    int(proxy.DefaultIdleTimeout / time.Minute),
		MaxConnections: proxy.MaxConcurrent,
	}
}

func (a *App) State() State {
	return a.state()
}

func (a *App) Start(port int) (State, *APIError) {
	if port < minPort || port > maxPort {
		return State{}, &APIError{Code: "invalid_port"}
	}

	a.mu.Lock()
	if a.srv != nil {
		a.mu.Unlock()
		return a.state(), nil
	}
	server := proxy.New(proxy.Config{Host: a.host, Port: port})
	if err := server.Start(); err != nil {
		a.mu.Unlock()
		return State{}, &APIError{Code: "port_busy", Port: port}
	}
	a.srv = server
	a.port = port
	a.activePort = port
	a.persistLocked()
	a.mu.Unlock()
	return a.state(), nil
}

func (a *App) Stop() State {
	a.mu.Lock()
	if a.srv != nil {
		a.srv.Stop()
		a.srv = nil
	}
	a.mu.Unlock()
	return a.state()
}

func (a *App) SetLang(lang string) (State, *APIError) {
	if !supportedLangs[lang] {
		return State{}, &APIError{Code: "invalid_lang"}
	}
	a.mu.Lock()
	a.lang = lang
	a.persistLocked()
	a.mu.Unlock()
	return a.state(), nil
}
