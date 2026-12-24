# Gastitos

Aplicación Android desarrollada en Java para el control de ingresos y gastos personales con almacenamiento de datos local en SQLite, consumo de API REST por HTTPS, detección de red, *easter egg* que reproduce contenido multimedia mediante el acelerómetro del dispositivo y adjuntos multimedia.

<p align="center">
  <img src="docs/logo.png" alt="Logo de Gastitos" width="120" />
</p>

## Funcionalidades principales
- **Bienvenida y perfil (`SharedPreferences`)**: introducción, solicitud del nombre de usuario (`MisPrefs`) y pantalla final.
- **Pantalla principal (`MainActivity`)**: balance neto, barras proporcionales por categoría, con posibilidad de alternar la tarjeta a un consejo financiero (`https://api.adviceslip.com/advice`), filtros rápidos (`Todas`, `Ingresos`, `Gastos`) y últimos 5 movimientos realizados.
- **Alta de movimientos (`ActivityPantallaGastos_Anadir`)**: formateo de importes, selección de tipo/categoría (`ChipGroup`), `MaterialDatePicker` y adjuntar multimedia desde galería o cámara (`FileProvider`).
- **Historial y detalle (`ActivityPantallaMovimientos`, `ActivityPantallaMovimientos_Movimiento`)**: gráfico circular (`PieChart`), búsqueda, filtros en `BottomSheetDialog` y vista en detalle de movimientos.
- **Persistencia local (`SQLite`)**: base de datos `transacciones.db` con tablas `CATEGORIA` y `TRANSACCION` (relación `1:N`).

## Mapa de criterios (RA2 / UD4 y RA3 / UD5)

| Criterio | Requisito | Ubicación en el proyecto |
| :--- | :--- | :--- |
| **2.j** | Seguridad y permisos (declaración, solicitud y gestión de denegación) | `AndroidManifest.xml` y `ActivityPantallaGastos_Anadir` (permisos de cámara/galería y mensaje orientativo tras denegación) |
| **2.c** | Conectividad (`ConnectivityManager`, `NetworkCallback`, aviso sin red) | `MainActivity` (`cardAvisoSinRed` y registro y cancelación de `NetworkCallback`) |
| **2.e** | HTTP/HTTPS y servicios web con Retrofit y Gson | Cliente Retrofit/Gson hacia `https://api.adviceslip.com/advice` en `MainActivity` |
| **2.d** | Sensores (`SensorManager`, acelerómetro) | `MainActivity` (*easter egg* con acelerómetro y `R.raw.easter_egg_sound`) |
| **3.a–3.b** | Captura y almacenamiento (cámara/galería, `FileProvider`, ruta/URI) | `ActivityPantallaGastos_Anadir`, `file_paths.xml` y `getFilesDir()/movimientos_img` |
| **3.c–3.d** | Procesamiento (orientación EXIF y compresión JPEG) | `ActivityPantallaGastos_Anadir` (corrección EXIF y compresión JPEG) |
| **3.e–3.g** | Reproducción y control de estados | `MainActivity` (reproducción de `R.raw.easter_egg_sound` en el *easter egg*) |
| **3.f–3.h** | Animación, robustez y entrega (vídeo de 1–2 min + este `README.md`) | `try/catch`, feedback visual y demostración en vídeo de 1–2 minutos |
