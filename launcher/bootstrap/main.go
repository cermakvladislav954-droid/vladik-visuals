package main

import (
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strings"
)

// ReleaseInfo represents GitHub release data
type ReleaseInfo struct {
	TagName string `json:"tag_name"`
	Assets  []struct {
		Name               string `json:"name"`
		BrowserDownloadURL string `json:"browser_download_url"`
	} `json:"assets"`
}

const (
	RepoOwner = "yourusername"
	RepoName  = "vladik-visuals"
	AppName   = "Vladik Visuals Launcher"
)

func main() {
	fmt.Printf("🚀 %s Bootstrap Installer\n", AppName)
	fmt.Println("================================")

	// Get latest release
	release, err := getLatestRelease()
	if err != nil {
		fmt.Printf("❌ Error fetching release: %v\n", err)
		waitForExit()
		os.Exit(1)
	}

	fmt.Printf("📦 Found release: %s\n", release.TagName)

	// Find appropriate asset for current platform
	asset := findAsset(release)
	if asset == nil {
		fmt.Printf("❌ No compatible installer found for %s/%s\n", runtime.GOOS, runtime.GOARCH)
		waitForExit()
		os.Exit(1)
	}

	fmt.Printf("⬇️  Downloading: %s\n", asset.Name)

	// Download to temp directory
	tempDir := os.TempDir()
	installerPath := filepath.Join(tempDir, asset.Name)

	if err := downloadFile(asset.BrowserDownloadURL, installerPath); err != nil {
		fmt.Printf("❌ Download failed: %v\n", err)
		waitForExit()
		os.Exit(1)
	}

	fmt.Println("✅ Download complete")

	// Run installer
	fmt.Println("🔧 Running installer...")
	if err := runInstaller(installerPath); err != nil {
		fmt.Printf("❌ Installation failed: %v\n", err)
		waitForExit()
		os.Exit(1)
	}

	fmt.Println("🎉 Installation complete!")
	fmt.Println("You can now launch Vladik Visuals Launcher from Start Menu.")
	waitForExit()
}

func getLatestRelease() (*ReleaseInfo, error) {
	url := fmt.Sprintf("https://api.github.com/repos/%s/%s/releases/latest", RepoOwner, RepoName)

	req, _ := http.NewRequest("GET", url, nil)
	req.Header.Set("Accept", "application/vnd.github.v3+json")
	req.Header.Set("User-Agent", AppName)

	client := &http.Client{}
	resp, err := client.Do(req)
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()

	if resp.StatusCode != 200 {
		return nil, fmt.Errorf("GitHub API returned %d", resp.StatusCode)
	}

	var release ReleaseInfo
	if err := json.NewDecoder(resp.Body).Decode(&release); err != nil {
		return nil, err
	}

	return &release, nil
}

func findAsset(release *ReleaseInfo) *struct {
	Name               string
	BrowserDownloadURL string
} {
	var patterns []string

	switch runtime.GOOS {
	case "windows":
		patterns = []string{".msi", ".exe"}
	case "linux":
		patterns = []string{".AppImage", ".deb", ".tar.gz"}
	case "darwin":
		patterns = []string{".dmg", ".app.tar.gz"}
	}

	for _, asset := range release.Assets {
		for _, pattern := range patterns {
			if strings.HasSuffix(asset.Name, pattern) {
				return &asset
			}
		}
	}
	return nil
}

func downloadFile(url, filepath string) error {
	req, _ := http.NewRequest("GET", url, nil)
	req.Header.Set("User-Agent", AppName)

	client := &http.Client{}
	resp, err := client.Do(req)
	if err != nil {
		return err
	}
	defer resp.Body.Close()

	if resp.StatusCode != 200 {
		return fmt.Errorf("download returned %d", resp.StatusCode)
	}

	out, err := os.Create(filepath)
	if err != nil {
		return err
	}
	defer out.Close()

	_, err = io.Copy(out, resp.Body)
	return err
}

func runInstaller(path string) error {
	var cmd *exec.Cmd

	switch runtime.GOOS {
	case "windows":
		if strings.HasSuffix(path, ".msi") {
			cmd = exec.Command("msiexec", "/i", path, "/qn")
		} else {
			cmd = exec.Command(path, "/S") // NSIS silent
		}
	case "linux":
		if strings.HasSuffix(path, ".AppImage") {
			cmd = exec.Command("chmod", "+x", path)
			if err := cmd.Run(); err != nil {
				return err
			}
			// Copy to ~/.local/bin
			dest := filepath.Join(os.Getenv("HOME"), ".local", "bin", "vladik-visuals-launcher")
			os.MkdirAll(filepath.Dir(dest), 0755)
			return copyFile(path, dest)
		} else if strings.HasSuffix(path, ".deb") {
			cmd = exec.Command("sudo", "dpkg", "-i", path)
		}
	case "darwin":
		if strings.HasSuffix(path, ".dmg") {
			cmd = exec.Command("hdiutil", "attach", path)
		}
	}

	if cmd != nil {
		cmd.Stdout = os.Stdout
		cmd.Stderr = os.Stderr
		return cmd.Run()
	}

	return fmt.Errorf("unsupported installer format")
}

func copyFile(src, dst string) error {
	in, err := os.Open(src)
	if err != nil {
		return err
	}
	defer in.Close()

	out, err := os.Create(dst)
	if err != nil {
		return err
	}
	defer out.Close()

	_, err = io.Copy(out, in)
	return err
}

func waitForExit() {
	fmt.Println("\nPress Enter to exit...")
	fmt.Scanln()
}