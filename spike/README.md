# Spike JasperReports 7 (12-reportes T2)

Descartable: no es código de producción. Resultado y decisiones: [`../docs/jasper7.md`](../docs/jasper7.md).

- `plantillas/`: proyecto de Jaspersoft Studio con las 28 plantillas del legado. Se convierten de v6 a v7 en Studio 7.1.1.
- `humo/`: plantilla v7 mínima (tabla, QR, tildes) para probar la cadena sin las del legado.
- `src/`: aplicación Spring Boot que carga los `.jasper` precompilados desde el JAR. Datos: valores de los dorados de T1.
- `comparar/`: compara la salida con los dorados de `caracterizacion`.

```bash
docker build --target otra-base -t sv-spike:otra-base . && docker build --target final -t sv-spike:final .   # --build-arg PLANTILLAS=humo
docker build --build-context caracterizacion=../../caracterizacion -t sv-spike:comparar comparar
bash correr.sh ventas-pdf.pdf ventas-xlsx.xlsx ticket.pdf
docker run --rm -v "$PWD/salida/final:/s:ro" -v "$PWD/../../caracterizacion/golden/reportes:/oro:ro" sv-spike:comparar /s /oro
```
