@echo off
rem Gera latorre.net.xml a partir do recorte do OpenStreetMap (dados (c) colaboradores do
rem OpenStreetMap, licenca ODbL), com as faixas da Latorre corrigidas de 3 para 2 (ver o
rem comentario no inicio do latorre.osm). Recorte de ~200 m em volta do cruzamento; os semaforos
rem vizinhos da Ozanam ficam sem controle e as duas metades do cruzamento viram um semaforo so.
cd /d "%~dp0"
netconvert --osm-files latorre.osm --type-files latorre.typ.xml --node-files latorre.nod.xml --connection-files latorre.con.xml -o latorre.net.xml ^
 --keep-edges.in-geo-boundary -46.90215,-23.17890,-46.89815,-23.17530 ^
 --remove-edges.isolated true --geometry.remove true --junctions.join false ^
 --tls.unset 362556821,7288855498 --tls.join true --tls.join-dist 50 --tls.guess-signals false ^
 --tls.discard-simple false --ramps.guess false --osm.turn-lanes true --output.street-names true ^
 --no-turnarounds true --no-warnings true
