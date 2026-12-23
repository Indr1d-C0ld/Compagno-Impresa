#!/usr/bin/env bash
# =============================================================================
# Balthasar — ospitalita' di Compagno d'Impresa, landing e bot (da root).
#
#   sudo bash ~/Claude/balthasar-compagno/installa.sh             # tutto
#   sudo bash ~/Claude/balthasar-compagno/installa.sh --solo-sito
#
# 1. Crea /var/www/html/compagno dell'utente, gruppo www-data, ci mette il sito (la prima
#    volta) e installa la configurazione di Apache con autoprova; se la prova
#    fallisce torna indietro.
# 2. Reinstalla la landing (card, interruttore, mappa del sito).
# 3. Pubblica la nota del diario, preparata in bozza, se il sito risponde.
# 4. Aggiorna il bot Telegram (comando /compagno).
# Rilanciabile. Gli aggiornamenti del sito si fanno da Melchior, senza sudo.
# =============================================================================
set -euo pipefail
[[ $EUID -eq 0 ]] || exec sudo bash "$0" "$@"
SRC="$(cd "$(dirname "$(readlink -f "$0")")" && pwd)"
WEB=/var/www/html/compagno
CONF=/etc/apache2/conf-available/compagno.conf
HOST=timrouter.dns.army
# Chi ha lanciato sudo: sono suoi il sito, la landing e il bot.
UTENTE=${SUDO_USER:?lanciare con sudo dal proprio utente}
CASA=$(getent passwd "$UTENTE" | cut -d: -f6)

echo "== cartella del sito =="
install -d -o "$UTENTE" -g www-data -m 2775 "$WEB"
if [[ ! -s $WEB/index.html ]]; then
  # come utente normale: i file restano suoi, cosi' poi si aggiorna da Melchior senza sudo
  runuser -u "$UTENTE" -- rsync -rlt --chmod=D2775,F0664 "$SRC/sito/" "$WEB/"
  echo "   sito copiato: $(find "$WEB" -type f | wc -l) file"
else
  echo "   sito gia' presente: non lo tocco"
fi
ls -ld "$WEB" | awk '{print "   " $1, $3":"$4, $NF}'

echo "== configurazione di Apache =="
PRIMA=""
[[ -f $CONF ]] && { PRIMA=$(mktemp); cp "$CONF" "$PRIMA"; }
install -o root -g root -m 0644 "$SRC/apache-compagno.conf" "$CONF"
a2enconf -q compagno
if apache2ctl configtest 2>&1 | grep -q "Syntax OK"; then
  systemctl reload apache2
  echo "   compagno.conf attiva, Apache ricaricato"
else
  apache2ctl configtest || true
  if [[ -n $PRIMA ]]; then cp "$PRIMA" "$CONF"; else a2disconf -q compagno; rm -f "$CONF"; fi
  echo "!! prova di Apache fallita: configurazione ritirata, niente ricaricato" >&2
  exit 1
fi
sleep 1
for p in "" sw.js manifest.webmanifest version.json arte/soglia.png; do
  printf '   %-24s %s\n' "/compagno/$p" "$(curl -s -o /dev/null -w '%{http_code} %{content_type}' --resolve "$HOST:443:127.0.0.1" "https://$HOST/compagno/$p")"
done
regole=$(curl -sI --resolve "$HOST:443:127.0.0.1" "https://$HOST/compagno/" | grep -ci '^content-security-policy' || true)
echo "   regole di sicurezza: $([[ $regole == 1 ]] && echo attive || echo '!! assenti')"
[[ ${1:-} == --solo-sito ]] && exit 0

echo "== landing (card, interruttore, mappa del sito) =="
bash "$CASA/Claude/balthasar-landingpage/repo/installa.sh"

echo "== nota del diario =="
runuser -u "$UTENTE" -- php "$SRC/diario-2.0/pubblica.php" --in-linea || echo "!! nota non pubblicata: rilancia quando il sito risponde" >&2

echo "== bot Telegram (/compagno) =="
bash "$CASA/Claude/balthasar-telegrambot/aggiorna-bot.sh"
