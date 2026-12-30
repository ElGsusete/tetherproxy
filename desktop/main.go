package main

import (
	"flag"
	"fmt"
	"os"
	"os/exec"
	"os/signal"
	"runtime"
	"syscall"
)

// version is injected at build time with -ldflags "-X main.version=...".
var version = "dev"

func openBrowser(url string) error {
	var cmd *exec.Cmd
	switch runtime.GOOS {
	case "windows":
		cmd = exec.Command("rundll32", "url.dll,FileProtocolHandler", url)
	case "darwin":
		cmd = exec.Command("open", url)
	default:
		cmd = exec.Command("xdg-open", url)
	}
	return cmd.Start()
}

func main() {
	attachParentConsole()
	noBrowser := flag.Bool("no-browser", false, "print the panel URL instead of opening a browser")
	configPath := flag.String("config", "", "path to the JSON config file (default: next to the executable)")
	host := flag.String("host", "0.0.0.0", "address the proxy listens on")
	showVersion := flag.Bool("version", false, "print the version and exit")
	flag.Parse()

	if *showVersion {
		fmt.Println("TetherProxy Desktop", version)
		return
	}

	if alreadyRunningInstance() {
		if url := existingPanelURL(); url != "" {
			if *noBrowser {
				fmt.Println("UI_URL=" + url)
			} else if err := openBrowser(url); err != nil {
				fmt.Fprintln(os.Stderr, "Could not open the browser automatically. Open this URL:")
				fmt.Println(url)
			}
		}
		return
	}

	path := *configPath
	if path == "" {
		path = defaultConfigPath()
	}
	app := NewApp(version, *host, path)
	ui, err := NewUIServer(app)
	if err != nil {
		fmt.Fprintln(os.Stderr, "TetherProxy could not start the local panel:", err)
		os.Exit(1)
	}

	quitCh := make(chan struct{}, 1)
	app.SetQuitFunc(func() {
		select {
		case quitCh <- struct{}{}:
		default:
		}
	})

	ui.Start()
	app.LogStartup(ui.DisplayAddr())
	url := ui.URL()
	cleanupPanelURL := rememberPanelURL(url)
	defer cleanupPanelURL()
	if *noBrowser {
		fmt.Println("UI_URL=" + url)
	} else if err := openBrowser(url); err != nil {
		fmt.Fprintln(os.Stderr, "Could not open the browser automatically. Open this URL:")
		fmt.Println(url)
	}

	sigCh := make(chan os.Signal, 1)
	signal.Notify(sigCh, os.Interrupt, syscall.SIGTERM)
	select {
	case <-quitCh:
	case <-sigCh:
	}

	_ = ui.Close()
	app.Stop()
}
