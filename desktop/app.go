package main

import (
	"fmt"
	"net"
	"strconv"
	"strings"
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

// LogEntry is one line of the in-memory desktop console.
type LogEntry struct {
	Seq    int64  `json:"seq"`
	Time   string `json:"time"`
	Kind   string `json:"kind"`
	Action string `json:"action,omitempty"`
	Target string `json:"target"`
	Result string `json:"result,omitempty"`
	Detail string `json:"detail,omitempty"`
}

// State is the snapshot the web panel renders.
type State struct {
	OK             bool       `json:"ok"`
	Running        bool       `json:"running"`
	Port           int        `json:"port"`
	ActivePort     int        `json:"activePort"`
	Addresses      []string   `json:"addresses"`
	Lang           string     `json:"lang"`
	Version        string     `json:"version"`
	Host           string     `json:"host"`
	IdleMinutes    int        `json:"idleMinutes"`
	MaxConnections int        `json:"maxConnections"`
	Log            []LogEntry `json:"log"`
}

const maxLogEntries = 120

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
	log        []LogEntry
	logSeq     int64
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
	logCopy := append([]LogEntry{}, a.log...)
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
		Log:            logCopy,
	}
}

func (a *App) appendLog(entry LogEntry) {
	a.mu.Lock()
	a.appendLogLocked(entry)
	a.mu.Unlock()
}

func (a *App) appendLogLocked(entry LogEntry) {
	a.logSeq++
	entry.Seq = a.logSeq
	if entry.Time == "" {
		entry.Time = time.Now().Format("15:04:05")
	}
	a.log = append(a.log, entry)
	if len(a.log) > maxLogEntries {
		a.log = append([]LogEntry{}, a.log[len(a.log)-maxLogEntries:]...)
	}
}

// LogStartup adds the first console line with the version and the local panel address.
func (a *App) LogStartup(panelAddr string) {
	a.appendLog(LogEntry{Kind: "app", Target: "TetherProxy Desktop " + a.version, Detail: panelAddr})
}

// ClearLog empties the in-memory console and returns the fresh state.
func (a *App) ClearLog() State {
	a.mu.Lock()
	a.log = nil
	a.mu.Unlock()
	return a.state()
}

func (a *App) onProxyEvent(ev proxy.Event) {
	switch ev.Kind {
	case "http":
		result := ""
		if ev.Status > 0 {
			result = strconv.Itoa(ev.Status)
		}
		a.appendLog(LogEntry{
			Kind:   "http",
			Action: ev.Method,
			Target: ev.Target,
			Result: result,
			Detail: formatDuration(ev.Duration) + " · " + formatBytes(ev.Bytes),
		})
	case "connect":
		detail := ""
		if ev.Phase == "close" {
			detail = formatBytes(ev.Bytes) + " · " + formatDuration(ev.Duration)
		}
		a.appendLog(LogEntry{Kind: "connect", Action: ev.Phase, Target: ev.Target, Detail: detail})
	}
}

func formatBytes(n int64) string {
	if n < 1024 {
		return fmt.Sprintf("%d B", n)
	}
	if n < 1024*1024 {
		return fmt.Sprintf("%.1f KB", float64(n)/1024)
	}
	return fmt.Sprintf("%.1f MB", float64(n)/(1024*1024))
}

func formatDuration(d time.Duration) string {
	if d < time.Second {
		return fmt.Sprintf("%d ms", d.Milliseconds())
	}
	seconds := d.Seconds()
	if seconds < 60 {
		text := strings.TrimSuffix(strconv.FormatFloat(seconds, 'f', 1, 64), ".0")
		return text + " s"
	}
	minutes := int(seconds) / 60
	return fmt.Sprintf("%d min %d s", minutes, int(seconds)%60)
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
	server := proxy.New(proxy.Config{Host: a.host, Port: port, OnEvent: a.onProxyEvent})
	if err := server.Start(); err != nil {
		a.appendLogLocked(LogEntry{Kind: "error", Action: "port_busy", Target: strconv.Itoa(port)})
		a.mu.Unlock()
		return State{}, &APIError{Code: "port_busy", Port: port}
	}
	a.srv = server
	a.port = port
	a.activePort = port
	a.persistLocked()
	a.appendLogLocked(LogEntry{Kind: "proxy", Action: "start", Target: net.JoinHostPort(a.host, strconv.Itoa(port))})
	a.mu.Unlock()
	return a.state(), nil
}

func (a *App) Stop() State {
	a.mu.Lock()
	if a.srv != nil {
		port := a.activePort
		a.srv.Stop()
		a.srv = nil
		a.appendLogLocked(LogEntry{Kind: "proxy", Action: "stop", Target: net.JoinHostPort(a.host, strconv.Itoa(port))})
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
