//go:build windows

package main

import (
	"context"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"syscall"
	"time"
	"unsafe"
)

var (
	user32 = syscall.NewLazyDLL("user32.dll")
	procMessageBox = user32.NewProc("MessageBoxW")
	shell32 = syscall.NewLazyDLL("shell32.dll")
	procShellExecute = shell32.NewProc("ShellExecuteW")
)

const (
	mbOK = 0x00000000
	mbIconError = 0x00000010
	mbIconInformation = 0x00000040
	mbTopMost = 0x00040000
	swShow = 5
)

func showError(title, message string) {
	messageBox(title, message, mbOK|mbIconError|mbTopMost)
}

func showInfo(title, message string) {
	messageBox(title, message, mbOK|mbIconInformation|mbTopMost)
}

func messageBox(title, message string, flags uintptr) uintptr {
	t, _ := syscall.UTF16PtrFromString(title)
	m, _ := syscall.UTF16PtrFromString(message)
	result, _, _ := procMessageBox.Call(0, uintptr(unsafe.Pointer(m)), uintptr(unsafe.Pointer(t)), flags)
	return result
}

func openURL(url string) error {
	u, err := syscall.UTF16PtrFromString(url)
	if err != nil {
		return err
	}
	verb, _ := syscall.UTF16PtrFromString("open")
	result, _, callErr := procShellExecute.Call(0, uintptr(unsafe.Pointer(verb)), uintptr(unsafe.Pointer(u)), 0, 0, swShow)
	if result <= 32 {
		if callErr != syscall.Errno(0) {
			return callErr
		}
		return fmt.Errorf("ShellExecute retornou %d", result)
	}
	return nil
}

func hiddenCommand(exe string, args ...string) *exec.Cmd {
	cmd := exec.Command(exe, args...)
	cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true}
	return cmd
}

func startInstalledCopy(path string) error {
	return hiddenCommand(path, "--run").Start()
}

func createShortcuts(exePath, workingDir string) error {
	desktop := filepath.Join(os.Getenv("USERPROFILE"), "Desktop", "UniTV.lnk")
	startMenu := filepath.Join(os.Getenv("APPDATA"), "Microsoft", "Windows", "Start Menu", "Programs", "UniTV.lnk")
	ps := "$shell = New-Object -ComObject WScript.Shell; " +
		"$paths = @('" + escapePS(desktop) + "','" + escapePS(startMenu) + "'); " +
		"foreach ($p in $paths) { $s = $shell.CreateShortcut($p); " +
		"$s.TargetPath = '" + escapePS(exePath) + "'; " +
		"$s.WorkingDirectory = '" + escapePS(workingDir) + "'; " +
		"$s.Description = 'Abrir UniTV'; $s.Save() }"
	return runHidden("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", ps)
}

func removeShortcuts() error {
	paths := []string{
		filepath.Join(os.Getenv("USERPROFILE"), "Desktop", "UniTV.lnk"),
		filepath.Join(os.Getenv("APPDATA"), "Microsoft", "Windows", "Start Menu", "Programs", "UniTV.lnk"),
	}
	for _, p := range paths {
		_ = os.Remove(p)
	}
	return nil
}

func scheduleDirectoryRemoval(dir string) error {
	ps := "Start-Sleep -Seconds 2; Remove-Item -LiteralPath '" + escapePS(dir) + "' -Recurse -Force -ErrorAction SilentlyContinue"
	return hiddenCommand("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", ps).Start()
}

func escapePS(value string) string {
	return strings.ReplaceAll(value, "'", "''")
}

func runHidden(exe string, args ...string) error {
	cmd := hiddenCommand(exe, args...)
	output, err := cmd.CombinedOutput()
	if err != nil {
		return fmt.Errorf("%s: %w %s", exe, err, strings.TrimSpace(string(output)))
	}
	return nil
}

func runAndroidApp(apkPath string) error {
	player, adb, conf := findBlueStacks()
	if player == "" || adb == "" {
		_ = openURL(blueStacksURL)
		return fmt.Errorf("o runtime Android não está instalado.\n\nInstale o BlueStacks pelo site oficial: %s\n\nDepois crie uma instância Android 13 (Beta) com ABI personalizada ARM64 e execute o UniTV novamente.", blueStacksURL)
	}

	instances := readInstances(conf)
	if len(instances) == 0 {
		openMultiInstanceManager(player)
		return fmt.Errorf("não encontrei uma instância Android com ADB no BlueStacks.\n\nAbra o Multi-instance Manager, crie Android 13 (Beta), escolha ABI > Custom > ARM 64-bit, conclua o download e tente novamente.")
	}

	var lastErr error
	for _, instance := range prioritizeInstances(instances) {
		if err := launchOnInstance(player, adb, instance, apkPath); err == nil {
			return nil
		} else {
			lastErr = err
		}
	}
	if lastErr == nil {
		lastErr = fmt.Errorf("nenhuma instância compatível foi encontrada")
	}
	openMultiInstanceManager(player)
	return fmt.Errorf("não consegui executar o UniTV em uma instância ARM do BlueStacks.\n\nCrie uma instância Android 13 (Beta) com ABI personalizada ARM64 e tente novamente.\n\nDetalhes: %v", lastErr)
}

func findBlueStacks() (player, adb, conf string) {
	roots := []string{
		os.Getenv("ProgramFiles"),
		os.Getenv("ProgramFiles(x86)"),
		"C:\\Program Files",
		"C:\\Program Files (x86)",
	}
	for _, root := range roots {
		if root == "" {
			continue
		}
		for _, folder := range []string{"BlueStacks_nxt", "BlueStacks"} {
			dir := filepath.Join(root, folder)
			p := filepath.Join(dir, "HD-Player.exe")
			a := filepath.Join(dir, "HD-Adb.exe")
			if fileExists(p) && fileExists(a) {
				player, adb = p, a
				break
			}
		}
		if player != "" {
			break
		}
	}

	programData := os.Getenv("ProgramData")
	for _, candidate := range []string{
		filepath.Join(programData, "BlueStacks_nxt", "bluestacks.conf"),
		filepath.Join(programData, "BlueStacks", "bluestacks.conf"),
		"C:\\ProgramData\\BlueStacks_nxt\\bluestacks.conf",
	} {
		if fileExists(candidate) {
			conf = candidate
			break
		}
	}
	return
}

func fileExists(path string) bool {
	info, err := os.Stat(path)
	return err == nil && !info.IsDir()
}

func openMultiInstanceManager(player string) {
	manager := filepath.Join(filepath.Dir(player), "HD-MultiInstanceManager.exe")
	if fileExists(manager) {
		_ = hiddenCommand(manager).Start()
	}
}

func launchOnInstance(player, adb string, instance AndroidInstance, apkPath string) error {
	if err := hiddenCommand(player, "--instance", instance.Name).Start(); err != nil {
		return fmt.Errorf("iniciar instância %s: %w", instance.Name, err)
	}

	serial := "127.0.0.1:" + instance.ADBPort
	_, _ = runADB(adb, 15*time.Second, "connect", serial)

	deadline := time.Now().Add(110 * time.Second)
	var abiList string
	for time.Now().Before(deadline) {
		out, err := runADB(adb, 8*time.Second, "-s", serial, "shell", "getprop", "ro.product.cpu.abilist")
		if err == nil {
			abiList = strings.ToLower(strings.TrimSpace(out))
			if strings.Contains(abiList, "arm64-v8a") || strings.Contains(abiList, "armeabi-v7a") {
				break
			}
			if abiList != "" && !strings.Contains(abiList, "arm") {
				return fmt.Errorf("a instância %s não tem suporte ARM (ABI: %s)", instance.Name, abiList)
			}
		}
		time.Sleep(2 * time.Second)
	}
	if !strings.Contains(abiList, "arm64-v8a") && !strings.Contains(abiList, "armeabi-v7a") {
		return fmt.Errorf("tempo esgotado esperando a instância %s ficar pronta ou ABI ARM não disponível", instance.Name)
	}

	if _, err := runADB(adb, 15*time.Second, "-s", serial, "shell", "getprop", "sys.boot_completed"); err != nil {
		return fmt.Errorf("ADB não ficou pronto na instância %s: %w", instance.Name, err)
	}

	packageOut, packageErr := runADB(adb, 15*time.Second, "-s", serial, "shell", "pm", "path", packageName)
	if packageErr != nil || !strings.Contains(packageOut, "package:") {
		installOut, installErr := runADB(adb, 180*time.Second, "-s", serial, "install", "-r", apkPath)
		if installErr != nil {
			return fmt.Errorf("instalar APK em %s: %w (%s)", instance.Name, installErr, installOut)
		}
	}

	launchOut, launchErr := runADB(adb, 30*time.Second, "-s", serial, "shell", "monkey", "-p", packageName, "1")
	if launchErr != nil {
		return fmt.Errorf("abrir o pacote UniTV: %w (%s)", launchErr, launchOut)
	}
	return nil
}

func runADB(adb string, timeout time.Duration, args ...string) (string, error) {
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()

	cmd := exec.CommandContext(ctx, adb, args...)
	cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true}
	output, err := cmd.CombinedOutput()
	text := strings.TrimSpace(string(output))

	if ctx.Err() != nil {
		return text, fmt.Errorf("ADB excedeu o tempo limite")
	}
	if err != nil {
		return text, fmt.Errorf("ADB %v: %w", args, err)
	}
	if strings.Contains(strings.ToLower(text), "failure") {
		return text, fmt.Errorf("ADB retornou falha: %s", text)
	}
	return text, nil
}
