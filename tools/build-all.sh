#!/usr/bin/env bash
# Buduje wszystkie wersje (albo podane) i kopiuje gotowe jary do dist/.
# Uzycie: tools/build-all.sh [wersja ...]
set -u
cd "$(dirname "$0")/.."
mkdir -p dist
versions=("$@")
if [ ${#versions[@]} -eq 0 ]; then
	for d in versions/*/; do versions+=("$(basename "$d")"); done
fi
failed=()
for v in "${versions[@]}"; do
	echo "=== $v"
	rm -f "versions/$v/build/libs/"*.jar
	if ./gradlew -p "versions/$v" build -q --console=plain; then
		for j in "versions/$v/build/libs/"apzzy-switcher-*.jar; do
			case "$j" in *-sources.jar|*-dev.jar) continue ;; esac
			rm -f dist/apzzy-switcher-*+mc"$v".jar
			cp "$j" dist/ && echo "    -> dist/$(basename "$j")"
		done
	else
		failed+=("$v")
	fi
done
echo
if [ ${#failed[@]} -gt 0 ]; then echo "BLEDY: ${failed[*]}"; exit 1; fi
echo "Wszystko zbudowane."
