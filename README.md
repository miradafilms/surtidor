# Surtidor

Precios oficiales de carburante en España, actualizados cada hora. Fuente: Geoportal de Gasolineras, Ministerio para la Transición Ecológica y el Reto Demográfico. Proyecto independiente, sin relación con el Ministerio.

- `web/`: la app (`index.html`), la demostración (`demo.js`) y la presentación (`info/`).
- `robot/`: descarga y reduce los precios. Lo lanza GitHub Actions cada hora y publica la web.
- `historico/`: una copia de los precios al día.

Al cambiar la app hay que subir el número de `surtidor-NN` en `web/sw.js`.
