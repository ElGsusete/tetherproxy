package main

import (
	"encoding/json"
	"errors"
	"os"
	"path/filepath"
)

const (
	defaultPort = 8080
	minPort     = 1024
	maxPort     = 65535
)

var supportedLangs = map[string]bool{
	"en": true,
	"es": true,
	"fr": true,
	"de": true,
	"pt": true,
}

// Config is stored as JSON next to the executable so the app stays portable.
type Config struct {
	Port int    `json:"port"`
	Lang string `json:"lang"`
}

func defaultConfig() Config {
	return Config{Port: defaultPort, Lang: "en"}
}

func defaultConfigPath() string {
	exe, err := os.Executable()
	if err == nil {
		if resolved, err := filepath.EvalSymlinks(exe); err == nil {
			exe = resolved
		}
		return filepath.Join(filepath.Dir(exe), "tetherproxy.config.json")
	}
	return "tetherproxy.config.json"
}

// loadConfig returns defaults when the file is missing or invalid so a bad
// config never prevents the app from starting.
func loadConfig(path string) Config {
	cfg := defaultConfig()
	if path == "" {
		return cfg
	}
	data, err := os.ReadFile(path)
	if err != nil {
		return cfg
	}
	var stored Config
	if err := json.Unmarshal(data, &stored); err != nil {
		return cfg
	}
	if stored.Port >= minPort && stored.Port <= maxPort {
		cfg.Port = stored.Port
	}
	if supportedLangs[stored.Lang] {
		cfg.Lang = stored.Lang
	}
	return cfg
}

func saveConfig(path string, cfg Config) error {
	if path == "" {
		return nil
	}
	data, err := json.MarshalIndent(cfg, "", "  ")
	if err != nil {
		return err
	}
	data = append(data, '\n')
	dir := filepath.Dir(path)
	if err := os.MkdirAll(dir, 0o755); err != nil {
		return err
	}
	tmp, err := os.CreateTemp(dir, ".tetherproxy-config-*")
	if err != nil {
		return err
	}
	tmpName := tmp.Name()
	cleanup := true
	defer func() {
		if cleanup {
			_ = os.Remove(tmpName)
		}
	}()
	if _, err := tmp.Write(data); err != nil {
		_ = tmp.Close()
		return err
	}
	if err := tmp.Close(); err != nil {
		return err
	}
	if err := os.Rename(tmpName, path); err != nil {
		// Windows can refuse a rename over an existing file.
		if removeErr := os.Remove(path); removeErr != nil && !errors.Is(removeErr, os.ErrNotExist) {
			return err
		}
		if err := os.Rename(tmpName, path); err != nil {
			return err
		}
	}
	cleanup = false
	return nil
}
