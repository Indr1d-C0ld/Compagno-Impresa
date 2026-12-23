#!/usr/bin/env bash
# Disegna nell'emulatore centinaia di situazioni prese dalle partite registrate (prove/tracce) e dice quale schermata si rompe.
#   prove/giro.sh SERIALE [una riga ogni quante, 12]     serve la versione di prova già installata
set -euo pipefail
cd "$(dirname "$0")"
s=${1:?seriale di adb}; ogni=${2:-12}; app=it.melchior.impresa.prova
a() { adb -s "$s" "$@"; }
f=$(mktemp); trap 'rm -f "$f"' EXIT
python3 - "$ogni" > "$f" <<'P'
import glob, gzip, json, sys
k = int(sys.argv[1]); n = 0
for t in sorted(glob.glob('tracce/*.gz')):
    for r in gzip.open(t, 'rt'):
        p = json.loads(r).get('p')
        if not p: continue
        n += 1
        if n % k == 0: print(json.dumps(p, ensure_ascii=False))
P
echo "$(wc -l < "$f") situazioni"
a push -q "$f" /data/local/tmp/giro.jsonl; a shell chmod 644 /data/local/tmp/giro.jsonl
a shell run-as $app sh -c "'mkdir -p files; cat /data/local/tmp/giro.jsonl > files/giro.jsonl'"
a logcat -c; a shell am force-stop $app
a shell am start -W -n $app/army.dns.timrouter.compagno.Giro ${3:-} ${4:-} ${5:-} > /dev/null
for _ in $(seq 1 280); do
  l=$(a logcat -d -s GIRO:I AndroidRuntime:E | grep -E "FINITO|FATAL" || true); [ -n "$l" ] && break; sleep 2
done
a logcat -d -s GIRO:I AndroidRuntime:E | grep -E -B1 -A14 "FATAL" | head -40 || true
a logcat -d -s GIRO:I | tail -1
