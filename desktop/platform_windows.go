//go:build windows

package main

import (
	"os"
	"path/filepath"
	"strings"
	"syscall"
	"unsafe"
)

var (
	kernel32          = syscall.NewLazyDLL("kernel32.dll")
	procAttachConsole = kernel32.NewProc("AttachConsole")
	procCreateMutexW  = kernel32.NewProc("CreateMutexW")
	procGetStdHandle  = kernel32.NewProc("GetStdHandle")
	procGetFileType   = kernel32.NewProc("GetFileType")
	instanceMutex     uintptr
)

const (
	attachParentProcess = ^uintptr(0) // (DWORD)-1
	stdOutputHandle     = uintptr(0xFFFFFFF5)
	errorAlreadyExists  = syscall.Errno(183)
)

// attachParentConsole lets a GUI-subsystem build print -version or -no-browser
// output when it was launched from a terminal, while leaving redirected
// stdout/stderr (files, pipes) untouched and doing nothing on double-click.
func attachParentConsole() {
	handle, _, _ := procGetStdHandle.Call(stdOutputHandle)
	fileType, _, _ := procGetFileType.Call(handle)
	switch fileType {
	case 1, 2, 3: // disk, char, pipe: already usable or redirected
		return
	}
	ok, _, _ := procAttachConsole.Call(attachParentProcess)
	if ok == 0 {
		return
	}
	out, err := os.OpenFile("CONOUT$", os.O_WRONLY, 0)
	if err == nil {
		os.Stdout = out
		os.Stderr = out
	}
}

// alreadyRunningInstance reports whether another TetherProxy desktop process
// already owns the per-session mutex. The handle stays open until exit.
func alreadyRunningInstance() bool {
	name, err := syscall.UTF16PtrFromString(`Local\TetherProxyDesktopPanelInstance`)
	if err != nil {
		return false
	}
	handle, _, callErr := procCreateMutexW.Call(0, 0, uintptr(unsafe.Pointer(name)))
	if handle == 0 {
		return false
	}
	instanceMutex = handle
	if errno, ok := callErr.(syscall.Errno); ok && errno == errorAlreadyExists {
		return true
	}
	return false
}

func panelURLPath() string {
	dir, err := os.UserCacheDir()
	if err != nil || dir == "" {
		dir = os.TempDir()
	}
	return filepath.Join(dir, "TetherProxy", "panel.url")
}

// rememberPanelURL stores the current panel URL so a second launch can reopen it.
func rememberPanelURL(url string) func() {
	path := panelURLPath()
	_ = os.MkdirAll(filepath.Dir(path), 0o700)
	_ = os.WriteFile(path, []byte(url), 0o600)
	return func() { _ = os.Remove(path) }
}

func existingPanelURL() string {
	raw, err := os.ReadFile(panelURLPath())
	if err != nil {
		return ""
	}
	return strings.TrimSpace(string(raw))
}
