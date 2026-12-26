#!/usr/bin/env bash
# Descarga los precios oficiales, los reduce y guarda una copia al día
set -euo pipefail
cd "$(dirname "$0")/.."; T=$(mktemp -d)
URL=${URL:-https://geoportalgasolineras.es/resources/files/preciosEESS_es.xls}
OUT=${GITHUB_OUTPUT:-/dev/null}; N=24; [ "${GITHUB_EVENT_NAME:-}" = push ] && N=4
VIVO=${VIVO:-https://gasolineras.citusmedia.com/precios.json}
# horas que tienen los precios de un fichero, según su propia fecha
edad() { python3 - "$1" <<'P'
import json,sys,datetime as d,zoneinfo
z=zoneinfo.ZoneInfo('Europe/Madrid')
try: print(round((d.datetime.now(z)-d.datetime.strptime(json.load(open(sys.argv[1]))['t'],'%d/%m/%Y %H:%M').replace(tzinfo=z)).total_seconds()/3600,2))
except Exception: print(9999)
P
}
menor() { python3 -c "import sys;sys.exit(not float('$1')<float('$2'))"; }
curl -fsSL --compressed --retry 3 --max-time 60 -o "$T/v.json" "$VIVO" || echo '{}' > "$T/v.json"
mkdir -p "$T/c" historico; javac -nowarn -d "$T/c" robot/Prices.java
# El Ministerio reparte entre varios servidores y a ratos fallan: se insiste con conexiones nuevas hasta leer un fichero completo
E=9999
for i in $(seq "$N"); do
  if curl -fsSL --connect-timeout 15 --max-time 60 -o "$T/p.xls" "$URL" 2>/dev/null && java -cp "$T/c" com.citusmedia.surtidor.Prices "$T/p.xls" "$T/n.json" 2>/dev/null; then
    e=$(edad "$T/n.json"); if menor "$e" "$E"; then E=$e; cp "$T/n.json" "$T/b.json"; fi
    menor "$E" 1.5 && break
  fi
  [ "$i" = "$N" ] || sleep "${PAUSA:-8}"
done
V=$(edad "$T/v.json"); echo "Intentos: $i. Precios descargados de hace $E h; publicados, de hace $V h"
# se publica siempre lo más reciente; «viejo» pide otro intento en unos minutos
if [ "$E" != 9999 ] && ! menor "$V" "$E"; then cp "$T/b.json" web/precios.json; F=$E; else cp "$T/v.json" web/precios.json; F=$V; fi
menor "$F" 6 || { echo "Precios de hace más de 6 horas"; echo "viejo=si" >> "$OUT"; [ "$F" != 9999 ] || exit 1; echo "aviso=si" >> "$OUT"; }
menor "$F" 1.5 || echo "viejo=si" >> "$OUT"
[ "$E" != 9999 ] || { echo "ok=si" >> "$OUT"; exit 0; }
# una foto diaria: la primera a partir de las 12 h, y si no la hay, la última
D=$(TZ=Europe/Madrid date +%F); H=$(TZ=Europe/Madrid date +%-H); F="historico/$D.csv.gz"
if [ "$H" -lt 12 ] || [ ! -f "historico/.$D" ]; then
  python3 - web/precios.json "$F" <<'P'
import json,sys,gzip
r=json.load(open(sys.argv[1]))['rows'];v=lambda x:'' if x is None else f'{x:.3f}'
b='\n'.join(f'{x[3]},{x[4]},'+','.join(v(p) for p in x[5:9]) for x in sorted(r,key=lambda x:(x[3],x[4]))).encode()
open(sys.argv[2],'wb').write(gzip.compress(b,9,mtime=0))
P
  [ "$H" -lt 12 ] || { rm -f historico/.20*; touch "historico/.$D"; }
fi
ls -la web/precios.json "$F"
echo "ok=si" >> "$OUT"
