package main

import "testing"

func TestParseBlueStacksInstances(t *testing.T) {
	config := "# comments are ignored\n" +
		"bst.instance.Rvc64.status.adb_port=\"5555\"\n" +
		"bst.instance.Tiramisu64.status.adb_port=\"5565\"\n" +
		"bst.instance.Nougat32.status.adb_port=\"0\"\n" +
		"bst.instance.Bad.status.adb_port=\"not-a-port\"\n"
	got := parseBlueStacksInstances(config)
	if len(got) != 2 {
		t.Fatalf("expected 2 instances, got %#v", got)
	}
	if got[0].Name != "Tiramisu64" {
		t.Fatalf("expected Tiramisu64 first, got %#v", got)
	}
	if got[0].ADBPort != "5565" {
		t.Fatalf("unexpected port: %#v", got[0])
	}
}
