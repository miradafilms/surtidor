#!/usr/bin/env bash
# Descarga los precios oficiales, los reduce y guarda una copia al día
set -euo pipefail
cd "$(dirname "$0")/.."; T=$(mktemp -d)
curl -fsSL --retry 15 --retry-delay 20 --retry-all-errors --connect-timeout 20 --max-time 60 -o "$T/p.xls" https://geoportalgasolineras.es/resources/files/preciosEESS_es.xls
mkdir -p "$T/c" historico; javac -nowarn -d "$T/c" robot/Prices.java
java -cp "$T/c" com.citusmedia.surtidor.Prices "$T/p.xls" web/precios.json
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
