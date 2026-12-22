#!/usr/bin/env bash
# Genera los documentos en los dos contenedores (sin red, solo lectura) y los deja en salida/<imagen>/.
# Uso: correr.sh <caso.ext>...   p. ej. correr.sh ventas-pdf.pdf ventas-xlsx.xlsx ticket.pdf
set -euo pipefail
cd "$(dirname "$0")"
export MSYS_NO_PATHCONV=1
uno() {
  local img=$1; shift
  local c=sv-spike-$img s=salida/$img
  mkdir -p "$s"
  docker rm -f "$c" >/dev/null 2>&1 || true
  docker run -d --name "$c" --read-only --tmpfs /tmp --cap-drop ALL --cpus 2 --memory 512m -p 127.0.0.1::8080 "sv-spike:$img" >/dev/null
  local p; p=$(docker port "$c" 8080 | cut -d: -f2)
  for _ in $(seq 60); do curl -s "127.0.0.1:$p/" >/dev/null && break; sleep 0.5; done
  for f in "$@"; do curl -s -w "$img $f %{http_code} %{time_total}s\n" -o "$s/$f" "127.0.0.1:$p/$f"; done
  for f in "$@"; do [[ $f == *.pdf ]] && echo "$img medir ${f%.pdf} $(curl -s "127.0.0.1:$p/medir/${f%.pdf}?n=200")"; done
  docker logs "$c" 2>&1 | grep -E "Started|WARN|ERROR|Exception|Caused" | cut -c1-250 | head -12 || true
  docker rm -f "$c" >/dev/null
}
uno otra-base "$@" & uno final "$@" & wait
