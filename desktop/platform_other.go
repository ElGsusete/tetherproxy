//go:build !windows

package main

func attachParentConsole() {}

func alreadyRunningInstance() bool { return false }

func rememberPanelURL(string) func() { return func() {} }

func existingPanelURL() string { return "" }
