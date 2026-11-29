#!/usr/bin/env bash
# Odpala dev-klienta kazdej podanej wersji z -Dapzzy.selftest=true i sprawdza wynik.
# Uzycie: tools/selftest.sh [wersja ...]   (bez argumentow: wszystkie)
set -u
cd "$(dirname "$0")/.."
versions=("$@")
if [ ${#versions[@]} -eq 0 ]; then
	for d in versions/*/; do versions+=("$(basename "$d")"); done
fi

kill_client() {
	powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | ? { \$_.CommandLine -like '*KnotClient*' -and \$_.CommandLine -like '*ias-apzzy*versions*$1*' } | % { Stop-Process -Id \$_.ProcessId -Force }" >/dev/null 2>&1
}

results=()
for v in "${versions[@]}"; do
	dir="versions/$v"
	mkdir -p "$dir/run"
	rm -f "$dir/run/screenshots/selftest-"*.png "$dir/run/apzzy-selftest.log" "$dir/run/logs/latest.log"
	log="$dir/run/selftest-console.log"
	echo "=== $v"
	./gradlew -p "$dir" runClient --console=plain > "$log" 2>&1 &
	status="TIMEOUT"
	for _ in $(seq 1 480); do
		sleep 1
		if grep -aqs "SELFTEST done" "$log" "$dir/run/logs/latest.log" "$dir/run/apzzy-selftest.log"; then status="OK"; break; fi
		if grep -aqsE -- "---- Minecraft Crash Report|BUILD FAILED|Mixin apply failed" "$log" "$dir/run/logs/latest.log"; then status="CRASH"; break; fi
	done
	sleep 3
	kill_client "$v"
	wait 2>/dev/null
	shots=$(ls "$dir/run/screenshots/selftest-"*.png 2>/dev/null | wc -l)
	echo "    $status, zrzuty: $shots"
	grep -ahs "SELFTEST" "$log" "$dir/run/apzzy-selftest.log" | grep -aE "login|versions|done" | sed 's/^.*SELFTEST/    SELFTEST/' | sort -u | head -4
	results+=("$v:$status:$shots")
done
echo
echo "PODSUMOWANIE: ${results[*]}"
