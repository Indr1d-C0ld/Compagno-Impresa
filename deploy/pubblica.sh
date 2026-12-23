#!/usr/bin/env bash
# =============================================================================
# Compagno d'Impresa — prove, build e pubblicazione su Balthasar, sotto /compagno/.
#
#   bash deploy/pubblica.sh              # prove + build + rsync + verifica
#   bash deploy/pubblica.sh --prova      # come sopra, ma rsync a secco
#   bash deploy/pubblica.sh --prepara    # prima volta: carica il sito e l'installatore
#                                        # in ~/Claude/balthasar-compagno, senza pubblicare
#
# La prima volta, dopo --prepara, cartella e Apache si fanno su Balthasar:
#   sudo bash ~/Claude/balthasar-compagno/installa.sh
# La build ha base relativa: non serve dirle il percorso.
# =============================================================================
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."

HOST=${COMPAGNO_HOST:-balthasar}
DEST=${COMPAGNO_DEST:-/var/www/html/compagno}
SERVIZIO=Claude/balthasar-compagno
URL=${COMPAGNO_URL:-https://timrouter.dns.army/compagno/}

echo "== prove e build =="
npm test --silent > /dev/null || { echo "!! prove del motore fallite: npm test" >&2; exit 1; }
npm run build --silent

VERSIONE=$(node -p "require('./package.json').version")
IMPRONTA=$(grep -oE 'compagno-[0-9a-f]{12}' dist/sw.js | head -1 | cut -d- -f2)
COMMIT=$(git rev-parse --short HEAD 2>/dev/null || echo "$IMPRONTA")
SPORCO=$([[ -n $(git status --porcelain 2>/dev/null) ]] && echo true || echo false)
# Scritto dopo la build: resta fuori dall'elenco del service worker e si legge sempre dalla rete.
cat > dist/version.json <<JSON
{"name":"Compagno d'Impresa","version":"$VERSIONE","commit":"$COMMIT","impronta":"$IMPRONTA","dirty":$SPORCO,"built":"$(date -Iseconds)"}
JSON
echo "   versione $VERSIONE, impronta $IMPRONTA"

carica(){ rsync -rltz --delete --delay-updates --chmod=D2775,F0664 "$@"; }

if [[ ${1:-} == --prepara ]]; then
  echo "== $HOST:~/$SERVIZIO =="
  ssh "$HOST" "mkdir -p ~/$SERVIZIO/sito"
  carica dist/ "$HOST:$SERVIZIO/sito/"
  scp -q deploy/apache-compagno.conf "$HOST:$SERVIZIO/apache-compagno.conf"
  scp -q deploy/installa-balthasar.sh "$HOST:$SERVIZIO/installa.sh"
  echo "   pronto. Adesso, su Balthasar:  sudo bash ~/$SERVIZIO/installa.sh"
  exit 0
fi

echo "== rsync verso $HOST:$DEST =="
if [[ ${1:-} == --prova ]]; then carica --dry-run --itemize-changes dist/ "$HOST:$DEST/"; exit 0; fi
carica dist/ "$HOST:$DEST/"

echo "== verifica =="
codice=$(curl -s -o /dev/null -w '%{http_code}' "$URL")
pubblicata=$(curl -s "${URL}version.json" | node -pe 'JSON.parse(require("fs").readFileSync(0)).impronta' 2>/dev/null || echo "?")
echo "   $URL → HTTP $codice, impronta pubblicata $pubblicata"
[[ $codice == 200 && $pubblicata == "$IMPRONTA" ]]
