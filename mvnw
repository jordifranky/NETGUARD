#!/usr/bin/env sh
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi
for d in "$HOME"/.m2/wrapper/dists/apache-maven-*/[!.]*/apache-maven-*/bin/mvn; do
  if [ -x "$d" ]; then
    exec "$d" "$@"
  fi
done
echo "[ERROR] No se encontro Maven instalado." >&2
exit 1
