//go:build !windows

package sync

import (
	"os/exec"
	"runtime"
)

// OpenBrowser opens rawURL in the user's default browser.
func OpenBrowser(rawURL string) error {
	switch runtime.GOOS {
	case "darwin":
		return exec.Command("open", rawURL).Start()
	default:
		return exec.Command("xdg-open", rawURL).Start()
	}
}

func openBrowser(rawURL string) error {
	return OpenBrowser(rawURL)
}
