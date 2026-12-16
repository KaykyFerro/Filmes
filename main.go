package main

import (
	"crypto/sha256"
	"embed"
	"errors"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"strings"
)

const (
	appName        = "UniTV Windows"
	packageName    = "com.integration.unitvsiptv"
	appVersion     = "1.0.0"
	expectedSHA256 = "a35e4ef9494b1241686f86afdc83deefa0ef6bce874bab946db015cdf5f2bb16"
	blueStacksURL  = "https://www.bluestacks.com/download.html"
)

// The APK is embedded into the single Windows executable. It is intentionally
// not committed to the public source repository.
//
//go:embed assets/Unitv.apk
var apkFS embed.FS

func main() {
	if len(os.Args) > 1 && os.Args[1] == "--uninstall" {
		if err := uninstallSelf(); err != nil {
			showError("Não foi possível remover o UniTV", err.Error())
		} else {
			showInfo("UniTV removido", "O atalho e os arquivos do lançador foram removidos. O BlueStacks e os dados Android foram preservados.")
		}
		return
	}

	if len(os.Args) == 1 || os.Args[1] != "--run" {
		installed, err := installSelf()
		if err != nil {
			showError("Falha na instalação", err.Error())
			return
		}
		if installed {
			return // The installed copy was started by installSelf.
		}
	}

	if err := launchUniTV(); err != nil {
		showError("Não foi possível iniciar o UniTV", err.Error())
	}
}

func apkBytes() ([]byte, error) {
	data, err := apkFS.ReadFile("assets/Unitv.apk")
	if err != nil {
		return nil, fmt.Errorf("o APK não foi incluído nesta compilação: %w", err)
	}
	if len(data) < 4 || string(data[:4]) != "PK\x03\x04" {
		return nil, errors.New("o APK embutido está ausente ou inválido; compile novamente com o Unitv.apk original em assets/")
	}
	sum := fmt.Sprintf("%x", sha256.Sum256(data))
	if !strings.EqualFold(sum, expectedSHA256) {
		return nil, fmt.Errorf("a versão do APK não corresponde à versão validada para este build (SHA-256: %s)", sum)
	}
	return data, nil
}

func appDataDir() (string, error) {
	root := os.Getenv("LOCALAPPDATA")
	if root == "" {
		return "", errors.New("não foi possível localizar a pasta LocalAppData do Windows")
	}
	return filepath.Join(root, "Programs", "UniTVWindows"), nil
}

func installSelf() (bool, error) {
	exe, err := os.Executable()
	if err != nil {
		return false, err
	}
	targetDir, err := appDataDir()
	if err != nil {
		return false, err
	}
	targetExe := filepath.Join(targetDir, "UniTV.exe")
	same, _ := sameFilePath(exe, targetExe)
	if same {
		return false, nil
	}

	data, err := apkBytes()
	if err != nil {
		return false, err
	}
	if err := os.MkdirAll(targetDir, 0755); err != nil {
		return false, fmt.Errorf("criar diretório de instalação: %w", err)
	}
	if err := copyFile(exe, targetExe); err != nil {
		return false, fmt.Errorf("copiar o executável: %w", err)
	}
	apkPath := filepath.Join(targetDir, "Unitv.apk")
	if err := os.WriteFile(apkPath, data, 0644); err != nil {
		return false, fmt.Errorf("extrair o APK embutido: %w", err)
	}
	if err := createShortcuts(targetExe, targetDir); err != nil {
		return false, fmt.Errorf("criar atalhos do Windows: %w", err)
	}
	if err := startInstalledCopy(targetExe); err != nil {
		return false, fmt.Errorf("iniciar o UniTV instalado: %w", err)
	}
	return true, nil
}

func sameFilePath(a, b string) (bool, error) {
	aa, err := filepath.Abs(a)
	if err != nil {
		return false, err
	}
	bb, err := filepath.Abs(b)
	if err != nil {
		return false, err
	}
	return strings.EqualFold(filepath.Clean(aa), filepath.Clean(bb)), nil
}

func copyFile(src, dst string) error {
	in, err := os.Open(src)
	if err != nil {
		return err
	}
	defer in.Close()
	out, err := os.OpenFile(dst, os.O_CREATE|os.O_TRUNC|os.O_WRONLY, 0755)
	if err != nil {
		return err
	}
	_, copyErr := io.Copy(out, in)
	closeErr := out.Close()
	if copyErr != nil {
		return copyErr
	}
	return closeErr
}

func uninstallSelf() error {
	dir, err := appDataDir()
	if err != nil {
		return err
	}
	if err := removeShortcuts(); err != nil {
		return err
	}
	// A separate helper performs deletion after this process exits.
	return scheduleDirectoryRemoval(dir)
}

func launchUniTV() error {
	data, err := apkBytes()
	if err != nil {
		return err
	}
	dir, err := appDataDir()
	if err != nil {
		return err
	}
	apkPath := filepath.Join(dir, "Unitv.apk")
	if err := os.MkdirAll(dir, 0755); err != nil {
		return err
	}
	if existing, readErr := os.ReadFile(apkPath); readErr != nil || fmt.Sprintf("%x", sha256.Sum256(existing)) != expectedSHA256 {
		if err := os.WriteFile(apkPath, data, 0644); err != nil {
			return fmt.Errorf("preparar APK: %w", err)
		}
	}
	return runAndroidApp(apkPath)
}

// Keep a small compile-time reference to this version in the binary metadata.
var _ = appVersion
