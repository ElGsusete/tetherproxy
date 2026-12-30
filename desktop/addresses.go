package main

import (
	"net"
	"strings"
)

var virtualInterfaceMarkers = []string{
	"docker", "veth", "virbr", "vmnet", "vbox", "virtualbox", "hyper-v",
	"vethernet", "tailscale", "zerotier", "utun", "tun", "tap", "wg",
	"bridge", "br-", "loopback", "ham", "nordlynx", "proton", "mullvad",
	"bluetooth", "npcap", "wsl",
}

func isVirtualInterface(name string) bool {
	lower := strings.ToLower(strings.TrimSpace(name))
	for _, marker := range virtualInterfaceMarkers {
		if strings.Contains(lower, marker) {
			return true
		}
	}
	return false
}

func usableIPv4(ip net.IP) (string, bool) {
	v4 := ip.To4()
	if v4 == nil || v4.IsLoopback() || v4.IsLinkLocalUnicast() || v4.IsUnspecified() {
		return "", false
	}
	return v4.String(), true
}

// localIPv4Addresses lists LAN addresses with the default-route address first.
// It falls back to loopback so the panel always shows a usable address.
func localIPv4Addresses() []string {
	seen := make(map[string]bool)
	var out []string
	add := func(ip string) {
		if ip != "" && !seen[ip] {
			seen[ip] = true
			out = append(out, ip)
		}
	}

	// A connected UDP socket performs a route lookup without sending packets.
	if conn, err := net.Dial("udp4", "192.0.2.1:9"); err == nil {
		if local, ok := conn.LocalAddr().(*net.UDPAddr); ok {
			if ip, ok := usableIPv4(local.IP); ok {
				add(ip)
			}
		}
		_ = conn.Close()
	}

	ifaces, err := net.Interfaces()
	if err == nil {
		for _, iface := range ifaces {
			if iface.Flags&net.FlagUp == 0 || iface.Flags&net.FlagLoopback != 0 {
				continue
			}
			if isVirtualInterface(iface.Name) {
				continue
			}
			addrs, err := iface.Addrs()
			if err != nil {
				continue
			}
			for _, addr := range addrs {
				ipNet, ok := addr.(*net.IPNet)
				if !ok {
					continue
				}
				if ip, ok := usableIPv4(ipNet.IP); ok {
					add(ip)
				}
			}
		}
	}

	if len(out) == 0 {
		out = append(out, "127.0.0.1")
	}
	return out
}
