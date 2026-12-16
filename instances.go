package main

import (
	"bufio"
	"os"
	"regexp"
	"sort"
	"strings"
)

type AndroidInstance struct {
	Name    string
	ADBPort string
}

var adbPortPattern = regexp.MustCompile("^bst\\.instance\\.([^.]+)\\.status\\.adb_port\\s*=\\s*\"?(\\d+)\"?\\s*$")

func parseBlueStacksInstances(content string) []AndroidInstance {
	found := make(map[string]string)
	scanner := bufio.NewScanner(strings.NewReader(content))
	for scanner.Scan() {
		line := strings.TrimSpace(scanner.Text())
		match := adbPortPattern.FindStringSubmatch(line)
		if len(match) != 3 || match[2] == "0" {
			continue
		}
		found[match[1]] = match[2]
	}
	instances := make([]AndroidInstance, 0, len(found))
	for name, port := range found {
		instances = append(instances, AndroidInstance{Name: name, ADBPort: port})
	}
	return prioritizeInstances(instances)
}

func readInstances(path string) []AndroidInstance {
	if path == "" {
		return nil
	}
	data, err := os.ReadFile(path)
	if err != nil {
		return nil
	}
	return parseBlueStacksInstances(string(data))
}

func prioritizeInstances(instances []AndroidInstance) []AndroidInstance {
	out := append([]AndroidInstance(nil), instances...)
	priority := func(name string) int {
		n := strings.ToLower(name)
		switch {
		case strings.Contains(n, "tiramisu") || strings.Contains(n, "android13"):
			return 0
		case strings.Contains(n, "rvc") || strings.Contains(n, "android11"):
			return 1
		case strings.Contains(n, "pie"):
			return 2
		case strings.Contains(n, "nougat"):
			return 3
		default:
			return 4
		}
	}
	sort.Slice(out, func(i, j int) bool {
		pi, pj := priority(out[i].Name), priority(out[j].Name)
		if pi != pj {
			return pi < pj
		}
		return out[i].Name < out[j].Name
	})
	return out
}
