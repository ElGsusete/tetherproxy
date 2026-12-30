package main

import (
	"os"
	"path/filepath"
	"testing"
)

func TestConfigRoundTrip(t *testing.T) {
	path := filepath.Join(t.TempDir(), "nested", "tetherproxy.config.json")
	if err := saveConfig(path, Config{Port: 9090, Lang: "fr"}); err != nil {
		t.Fatalf("saveConfig: %v", err)
	}
	got := loadConfig(path)
	if got.Port != 9090 || got.Lang != "fr" {
		t.Fatalf("unexpected config: %+v", got)
	}
	// Saving over an existing file must also work on Windows.
	if err := saveConfig(path, Config{Port: 8081, Lang: "de"}); err != nil {
		t.Fatalf("second saveConfig: %v", err)
	}
	got = loadConfig(path)
	if got.Port != 8081 || got.Lang != "de" {
		t.Fatalf("unexpected updated config: %+v", got)
	}
}

func TestConfigDefaultsOnMissingOrInvalidFile(t *testing.T) {
	dir := t.TempDir()
	if got := loadConfig(filepath.Join(dir, "missing.json")); got != defaultConfig() {
		t.Fatalf("missing file should use defaults, got %+v", got)
	}
	if got := loadConfig(""); got != defaultConfig() {
		t.Fatalf("empty path should use defaults, got %+v", got)
	}

	bad := filepath.Join(dir, "bad.json")
	if err := os.WriteFile(bad, []byte("{not json"), 0o644); err != nil {
		t.Fatal(err)
	}
	if got := loadConfig(bad); got != defaultConfig() {
		t.Fatalf("invalid json should use defaults, got %+v", got)
	}

	outOfRange := filepath.Join(dir, "range.json")
	if err := os.WriteFile(outOfRange, []byte(`{"port":80,"lang":"xx"}`), 0o644); err != nil {
		t.Fatal(err)
	}
	if got := loadConfig(outOfRange); got != defaultConfig() {
		t.Fatalf("invalid values should use defaults, got %+v", got)
	}
}

func TestConfigPathIsBesideExecutable(t *testing.T) {
	path := defaultConfigPath()
	if filepath.Base(path) != "tetherproxy.config.json" {
		t.Fatalf("unexpected config file name: %q", path)
	}
}
