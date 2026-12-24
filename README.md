# Gastitos

Aplicación Android desarrollada en Java para el control de ingresos y gastos personales con almacenamiento de datos local en SQLite, consumo de API REST por HTTPS, detección de red, *easter egg* que reproduce contenido multimedia mediante el acelerómetro del dispositivo y adjuntos multimedia.

<p align="center">
  <img src="docs/logo.png" alt="Logo de Gastitos" width="200" />
</p>

## Funcionalidades principales
- **Bienvenida y perfil**: introducción, solicitud del nombre de usuario (`MisPrefs`) y pantalla final.

| Modo claro | Modo oscuro |
| :---: | :---: |
| <img src="docs/bienvenida_claro.png" alt="Bienvenida y perfil - modo claro" width="280" /> | <img src="docs/bienvenida_oscuro.png" alt="Bienvenida y perfil - modo oscuro" width="280" /> |

- **Pantalla principal**: balance neto, barras proporcionales por categoría, con posibilidad de alternar la tarjeta a un consejo financiero, filtros rápidos (`Todas`, `Ingresos`, `Gastos`) y últimos 5 movimientos realizados.

| Modo claro | Modo oscuro |
| :---: | :---: |
| <img src="docs/principal_claro.png" alt="Pantalla principal - modo claro" width="280" /> | <img src="docs/principal_oscuro.png" alt="Pantalla principal - modo oscuro" width="280" /> |

- **Alta de movimientos**: formateo de importes, selección de tipo/categoría con `ChipGroup`, `MaterialDatePicker` y adjuntar multimedia desde galería o cámara mediante `FileProvider`.

| Modo claro | Modo oscuro |
| :---: | :---: |
| <img src="docs/alta_claro.png" alt="Alta de movimientos - modo claro" width="280" /> | <img src="docs/alta_oscuro.png" alt="Alta de movimientos - modo oscuro" width="280" /> |

- **Historial y detalle**: gráfico circular (`PieChart`), búsqueda, filtros en `BottomSheetDialog` y vista en detalle de movimientos.

| Modo claro | Modo oscuro |
| :---: | :---: |
| <img src="docs/historial_claro.png" alt="Historial y detalle - modo claro" width="280" /> | <img src="docs/historial_oscuro.png" alt="Historial y detalle - modo oscuro" width="280" /> |

- **Base de datos local con SQLite**: base de datos `transacciones.db` con tablas `CATEGORIA` y `TRANSACCION` (relación `1:N`).
