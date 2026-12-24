package com.example.gastitos;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gastitos.datos.GestorTransacciones;
import com.example.gastitos.modelo.Transaccion;
import com.google.android.material.chip.ChipGroup;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Máximo de transacciones que se ven en la tarjeta
    private static final int MAX_TRANSACCIONES = 5;

    // Atributos
    private GestorTransacciones gestor;
    private DecimalFormat formatoImporte;

    private ChipGroup chipGroupFiltro;
    private LinearLayout listaTransacciones;
    private TextView txtListaVacia;
    private View btnVerMasAbajo;
    private View btnVerMasArriba;

    // Estado del easter egg
    private boolean easterEggActivo = false;
    private SensorManager sensorManager;
    private Sensor acelerometro;
    private long ultimaAgitacionMs = 0L;
    private static final float UMBRAL_AGITACION = 14.0f;
    private static final long TIEMPO_MINIMO_ENTRE_AGITACIONES_MS = 800L;

    private final SensorEventListener listenerEasterEgg = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (!easterEggActivo || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
                return;
            }

            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            double magnitud = Math.sqrt(x * x + y * y + z * z);
            double aceleracionLineal = Math.abs(magnitud - SensorManager.GRAVITY_EARTH);

            if (aceleracionLineal > UMBRAL_AGITACION) {
                long ahora = System.currentTimeMillis();
                if (ahora - ultimaAgitacionMs > TIEMPO_MINIMO_ENTRE_AGITACIONES_MS) {
                    ultimaAgitacionMs = ahora;
                    dispararEasterEgg();
                }
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

    // Vistas de Ingreso total y barras proporcionales por categoría
    private TextView lblGastoCantidad;
    private TextView tituloCatUno, tituloCatDos, tituloCatTres;
    private ImageView iconoCatUno, iconoCatDos, iconoCatTres;
    private FrameLayout contenedorBarraUno, contenedorBarraDos, contenedorBarraTres;
    private View barraUno, barraDos, barraTres;

    // Red
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private View cardAvisoSinRed;

    // Estado y vistas para alternar entre conteo de dinero y consejo financiero
    private boolean modoConsejoActivo = false;
    private int colorTarjetaOriginal;
    private com.google.android.material.card.MaterialCardView cardGastoTotal;
    private View grupoContenidoNormal;
    private View layoutModoConsejo;
    private TextView btnModoConsejo;
    private TextView lblTextoConsejoTarjeta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Comprobación de primer inicio de sesión
        SharedPreferences prefs = getSharedPreferences("MisPrefs", MODE_PRIVATE);
        String nombreUsuario = prefs.getString("nombre_usuario", null);

        // Si no hay nombre indicado, se abre la pantalla de solicitar nombre
        if (nombreUsuario == null) {
            Intent intent = new Intent(MainActivity.this, ActivityPantallaBienvenida_Introduccion.class);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Inicializa el sensor del easter egg
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }

        // El botón activa y desactiva el easter egg
        View btnAjustes = findViewById(R.id.btnEasterEgg);
        if (btnAjustes != null) {
            btnAjustes.setOnClickListener(v -> {
                easterEggActivo = !easterEggActivo;
                if (easterEggActivo) {
                    registrarSensorEasterEgg();
                    Toast.makeText(this, "Easter egg activado", Toast.LENGTH_SHORT).show();
                } else {
                    desregistrarSensorEasterEgg();
                    Toast.makeText(this, "Easter egg desactivado", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Configura los botones "!" y "€" para cambiar color y contenido de la tarjeta
        cardGastoTotal = findViewById(R.id.cardGastoTotal);
        grupoContenidoNormal = findViewById(R.id.grupoContenidoNormal);
        layoutModoConsejo = findViewById(R.id.layoutModoConsejo);
        btnModoConsejo = findViewById(R.id.btnModoConsejo);
        ColorStateList colorTextoBotonOriginal = btnModoConsejo.getTextColors();
        lblTextoConsejoTarjeta = findViewById(R.id.lblTextoConsejoTarjeta);

        colorTarjetaOriginal = cardGastoTotal.getCardBackgroundColor().getDefaultColor();

        btnModoConsejo.setOnClickListener(v -> {
            modoConsejoActivo = !modoConsejoActivo;
            if (modoConsejoActivo) {

                // Cambia a estética de consejo financiero y pide el dato por HTTPS
                btnModoConsejo.setText("€");
                btnModoConsejo.setTextColor(android.graphics.Color.WHITE);
                cardGastoTotal.setCardBackgroundColor(android.graphics.Color.parseColor("#1B5E20"));
                grupoContenidoNormal.setVisibility(View.GONE);
                layoutModoConsejo.setVisibility(View.VISIBLE);
                lblTextoConsejoTarjeta.setText("Cargando consejo...");
                cargarConsejoEnTarjeta();
            } else {

                // Vuelve al conteo de dinero y categorías original
                btnModoConsejo.setText("!");
                btnModoConsejo.setTextColor(colorTextoBotonOriginal);
                cardGastoTotal.setCardBackgroundColor(colorTarjetaOriginal);
                layoutModoConsejo.setVisibility(View.GONE);
                grupoContenidoNormal.setVisibility(View.VISIBLE);
                actualizarResumenIngresoYCategorias();
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Comprobar la conexión a Internet
        cardAvisoSinRed = findViewById(R.id.cardAvisoSinRed);
        connectivityManager = getSystemService(ConnectivityManager.class);

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(android.net.Network network) {
                runOnUiThread(() -> cardAvisoSinRed.setVisibility(View.GONE));
            }

            @Override
            public void onLost(android.net.Network network) {
                runOnUiThread(() -> cardAvisoSinRed.setVisibility(View.VISIBLE));
            }
        };

        if (connectivityManager != null) {
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
            if (connectivityManager.getActiveNetwork() == null) {
                cardAvisoSinRed.setVisibility(View.VISIBLE);
            }
        }

        // Saludo dinámico de la pantalla de inicio
        TextView txtSaludo = findViewById(R.id.txtSaludo);
        Calendar calendar = Calendar.getInstance();
        int hora = calendar.get(Calendar.HOUR_OF_DAY);

        String saludoTiempo;
        if (hora >= 5 && hora < 14) {
            saludoTiempo = "¡Buenos días";
        } else if (hora >= 14 && hora < 21) {
            saludoTiempo = "¡Buenas tardes";
        } else {
            saludoTiempo = "¡Buenas noches";
        }
        txtSaludo.setText(saludoTiempo + ", " + nombreUsuario + "!");

        // Subtítulo dinámico
        TextView txtSubtitulo = findViewById(R.id.txtSubtitulo);
        String[] frasesSubtitulo = {
                "¿Un nuevo gasto?",
                "Cada céntimo cuenta.",
                "¿En qué se nos va el dinero hoy?",
                "A gastar, no ahorréis nada 😈",
                "💸💸💸",
                "¿Capricho o necesidad?",
                "Otro día, otro GASTITO ;)",
                "Mantén tus cuentas al día",
                "¿Apuntamos un movimiento?"
        };
        int indiceAleatorio = new java.util.Random().nextInt(frasesSubtitulo.length);
        txtSubtitulo.setText(frasesSubtitulo[indiceAleatorio]);

        // Botón + (Añadir Gasto)
        Button btnAnadir = findViewById(R.id.btnAnadir);
        btnAnadir.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ActivityPantallaGastos_Anadir.class);
            startActivity(intent);
        });

        /* Transacciones recientes */
        gestor = new GestorTransacciones(this);
        formatoImporte = crearFormatoImporte();

        // Enlaza las vistas de Ingreso total y barras de categorías
        lblGastoCantidad = findViewById(R.id.lblGastoCantidad);
        tituloCatUno = findViewById(R.id.tituloCatUno);
        tituloCatDos = findViewById(R.id.tituloCatDos);
        tituloCatTres = findViewById(R.id.tituloCatTres);
        iconoCatUno = findViewById(R.id.iconoCatUno);
        iconoCatDos = findViewById(R.id.iconoCatDos);
        iconoCatTres = findViewById(R.id.iconoCatTres);
        contenedorBarraUno = findViewById(R.id.contenedorBarraUno);
        contenedorBarraDos = findViewById(R.id.contenedorBarraDos);
        contenedorBarraTres = findViewById(R.id.contenedorBarraTres);
        barraUno = findViewById(R.id.barraUno);
        barraDos = findViewById(R.id.barraDos);
        barraTres = findViewById(R.id.barraTres);

        // Enlazar las vistas de la tarjeta de transacciones
        chipGroupFiltro = findViewById(R.id.chipGroupFiltro);
        listaTransacciones = findViewById(R.id.listaTransacciones);
        txtListaVacia = findViewById(R.id.txtListaVacia);
        btnVerMasAbajo = findViewById(R.id.btnVerMasAbajo);
        btnVerMasArriba = findViewById(R.id.btnVerMasArriba);

        chipGroupFiltro.setOnCheckedStateChangeListener((group, checkIds) -> cargarTransacciones());

        View.OnClickListener verMas = view -> {
            Intent intent = new Intent(MainActivity.this, ActivityPantallaMovimientos.class);
            startActivity(intent);
        };
        btnVerMasAbajo.setOnClickListener(verMas);
        btnVerMasArriba.setOnClickListener(verMas);

        // Inicializa el resumen de ingresos y barras proporcionales al abrir
        actualizarResumenIngresoYCategorias();
        cargarTransacciones();
    }

    private void registrarSensorEasterEgg() {
        if (easterEggActivo && sensorManager != null && acelerometro != null) {
            sensorManager.registerListener(listenerEasterEgg, acelerometro, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void desregistrarSensorEasterEgg() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(listenerEasterEgg);
        }
    }

    private void dispararEasterEgg() {
        android.media.MediaPlayer mediaPlayer = android.media.MediaPlayer.create(this, R.raw.easter_egg_sound);
        if (mediaPlayer != null) {
            mediaPlayer.setOnCompletionListener(android.media.MediaPlayer::release);
            mediaPlayer.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        desregistrarSensorEasterEgg();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registrarSensorEasterEgg();
        // Actualiza el ingreso total y las barras al volver al menú principal
        if (gestor != null) {
            actualizarResumenIngresoYCategorias();
        }
        // Recargamos la lista cada vez que se vuelve al Main
        if (listaTransacciones != null) {
            cargarTransacciones();
        }
    }

    private static class ResumenCategoriaMes {
        final String nombre;
        final double total;
        final Transaccion.Tipo tipo;

        ResumenCategoriaMes(String nombre, double total, Transaccion.Tipo tipo) {
            this.nombre = nombre;
            this.total = total;
            this.tipo = tipo;
        }
    }

    // Calcula el balance neto y actualiza las 3 barras con los movimientos del mes actual
    private void actualizarResumenIngresoYCategorias() {
        List<Transaccion> todas = gestor.obtenerTodas();

        double totalIngresos = 0.0;
        double totalGastos = 0.0;

        // Acumular por separado tanto ingresos como gastos del mes actual
        Map<String, Double> importesMesPorCategoriaYTipo = new HashMap<>();
        Map<String, Transaccion.Tipo> tipoPorClave = new HashMap<>();

        Calendar ahora = Calendar.getInstance();
        int anoActual = ahora.get(Calendar.YEAR);
        int mesActual = ahora.get(Calendar.MONTH);
        Calendar fechaTransaccion = Calendar.getInstance();

        for (Transaccion t : todas) {
            if (t.getTipo() == Transaccion.Tipo.ingreso) {
                totalIngresos += t.getImporte();
            } else {
                totalGastos += t.getImporte();
            }

            // Solo acumula en las barras los gastos pertenecientes al mes y año en curso
            fechaTransaccion.setTimeInMillis(t.getFechaHora());
            boolean esMismoMes = fechaTransaccion.get(Calendar.YEAR) == anoActual && fechaTransaccion.get(Calendar.MONTH) == mesActual;

            if (esMismoMes) {
                String cat = (t.getCategoria() != null && !t.getCategoria().trim().isEmpty())
                        ? t.getCategoria().trim()
                        : "Sin categoría";
                Transaccion.Tipo tipo = (t.getTipo() == Transaccion.Tipo.ingreso)
                        ? Transaccion.Tipo.ingreso
                        : Transaccion.Tipo.gasto;

                String clave = tipo.name() + "::" + cat;
                double actual = importesMesPorCategoriaYTipo.getOrDefault(clave, 0.0);
                importesMesPorCategoriaYTipo.put(clave, actual + t.getImporte());
                tipoPorClave.put(clave, tipo);
            }
        }

        double balanceNeto = totalIngresos - totalGastos;
        lblGastoCantidad.setText(formatoImporte.format(balanceNeto) + " €");

        List<ResumenCategoriaMes> ordenadas = new ArrayList<>();
        for (Map.Entry<String, Double> entry : importesMesPorCategoriaYTipo.entrySet()) {
            String clave = entry.getKey();
            String nombreCategoria = clave.substring(clave.indexOf("::") + 2);
            ordenadas.add(new ResumenCategoriaMes(nombreCategoria, entry.getValue(), tipoPorClave.get(clave)));
        }

        ordenadas.sort((a, b) -> Double.compare(b.total, a.total));
        double maxCantidad = ordenadas.isEmpty() ? 0.0 : ordenadas.get(0).total;

        configurarFilaCategoria(0, ordenadas, maxCantidad, iconoCatUno, tituloCatUno, contenedorBarraUno, barraUno);
        configurarFilaCategoria(1, ordenadas, maxCantidad, iconoCatDos, tituloCatDos, contenedorBarraDos, barraDos);
        configurarFilaCategoria(2, ordenadas, maxCantidad, iconoCatTres, tituloCatTres, contenedorBarraTres, barraTres);
    }

    // Configurar el texto, colores y ancho de cada categoría
    private void configurarFilaCategoria(int indice, List<ResumenCategoriaMes> ordenadas, double maxCantidad, ImageView ivIcono, TextView tvTitulo, FrameLayout contenedorBarra, View barra) {
        if (indice >= ordenadas.size() || maxCantidad <= 0.0) {
            tvTitulo.setText("Sin movimientos");
            if (ivIcono != null) {
                ivIcono.setImageResource(R.drawable.example_icon);
            }
            ajustarAnchoBarra(contenedorBarra, barra, 0f);
            return;
        }

        ResumenCategoriaMes item = ordenadas.get(indice);
        boolean esIngreso = (item.tipo == Transaccion.Tipo.ingreso);

        if (ivIcono != null) {
            ivIcono.setImageResource(IconosCategorias.obtenerIconoCategoria(item.nombre));
        }

        int colorBorde = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_principal : R.color.gasto_principal);
        int colorRelleno = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_suave : R.color.gasto_suave);

        String signo = esIngreso ? "+" : "-";
        tvTitulo.setText(item.nombre + " · " + signo + formatoImporte.format(item.total) + " €");

        android.graphics.drawable.GradientDrawable drawableBarra = new android.graphics.drawable.GradientDrawable();
        drawableBarra.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        drawableBarra.setCornerRadius(16f);
        drawableBarra.setColor(colorRelleno);
        int grosorBordePx = Math.round(2f * getResources().getDisplayMetrics().density);
        drawableBarra.setStroke(grosorBordePx, colorBorde);
        barra.setBackground(drawableBarra);

        float proporcion = (float) (item.total / maxCantidad);
        ajustarAnchoBarra(contenedorBarra, barra, proporcion);
    }

    // Ajusta el ancho de la barra en función de la proporción respecto al máximo
    private void ajustarAnchoBarra(FrameLayout contenedorBarra, View barra, float proporcion) {
        float proporcionSegura = Math.max(0f, Math.min(1f, proporcion));
        contenedorBarra.post(() -> {
            int anchoDisponible = contenedorBarra.getWidth();
            int nuevoAncho = Math.round(anchoDisponible * proporcionSegura);
            ViewGroup.LayoutParams params = barra.getLayoutParams();
            params.width = nuevoAncho;
            barra.setLayoutParams(params);
        });
    }

    // Devuelve el tipo que marca el filtro (null = devuelve todas las transacciones)
    private Transaccion.Tipo obtenerFiltroActual() {
        int id = chipGroupFiltro.getCheckedChipId();
        if (id == R.id.chipIngresos) {
            return Transaccion.Tipo.ingreso;
        } else if (id == R.id.chipGastos) {
            return Transaccion.Tipo.gasto;
        }
        return null;
    }

    // Consulta el consejo por HTTPS en segundo plano y actualiza el texto de la tarjeta
    private void cargarConsejoEnTarjeta() {
        retrofit2.Retrofit retrofit = new retrofit2.Retrofit.Builder().baseUrl("https://api.adviceslip.com/").addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create()).build();

        retrofit.create(com.example.gastitos.red.ApiConsejo.class).obtenerConsejo().enqueue(new retrofit2.Callback<com.example.gastitos.red.RespuestaConsejo>() {
                    @Override
                    public void onResponse(
                            retrofit2.Call<com.example.gastitos.red.RespuestaConsejo> call,
                            retrofit2.Response<com.example.gastitos.red.RespuestaConsejo> response
                    ) {
                        if (!modoConsejoActivo) return;
                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().slip != null
                                && response.body().slip.advice != null) {
                            lblTextoConsejoTarjeta.setText(response.body().slip.advice);
                        } else {
                            lblTextoConsejoTarjeta.setText("No se pudo obtener el consejo ahora mismo.");
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<com.example.gastitos.red.RespuestaConsejo> call, Throwable t) {
                        if (!modoConsejoActivo) return;
                        lblTextoConsejoTarjeta.setText("Sin conexión o error al cargar el consejo.");
                    }
                });
    }


    // Rellena la tarjeta con las transacciones más recientes según el filtro
    private void cargarTransacciones() {
        List<Transaccion> transacciones = gestor.obtenerRecientes(obtenerFiltroActual());
        listaTransacciones.removeAllViews();

        // Si no hay nada que mostrar, se ve un mensaje
        boolean hayTransacciones = !transacciones.isEmpty();
        txtListaVacia.setVisibility(hayTransacciones ? View.GONE : View.VISIBLE);
        if (!hayTransacciones) {

            // Mensaje distinto si no hay nada guardado o si es el filtro el que no encuentra nada
            boolean hayAlgoGuardado = !gestor.obtenerTodas().isEmpty();
            txtListaVacia.setText(hayAlgoGuardado ? "No hay movimientos en esta categoría" : "Aún no hay transacciones :(");
        }

        // Añadimos una fila por transacción, hasta el máximo
        LayoutInflater inflater = LayoutInflater.from(this);
        int limite = Math.min(transacciones.size(), MAX_TRANSACCIONES);
        for (int i = 0; i < limite; i++) {
            listaTransacciones.addView(crearFila(inflater, transacciones.get(i)));
        }

        // El botón "Ver más" de abajo se ve solo si hay más de 5
        btnVerMasAbajo.setVisibility(transacciones.size() > MAX_TRANSACCIONES ? View.VISIBLE : View.GONE);
    }

    // Crear la fila de una transacción
    private View crearFila(LayoutInflater inflater, Transaccion transaccion) {
        View fila = inflater.inflate(R.layout.item_transaccion, listaTransacciones, false);

        ImageView icono = fila.findViewById(R.id.imgTipoTransaccion);
        TextView txtTitulo = fila.findViewById(R.id.txtTituloTransaccion);
        TextView txtDetalle = fila.findViewById(R.id.txtDetalleTransaccion);
        TextView txtImporte = fila.findViewById(R.id.txtImporteTransaccion);

        // Verde -> Ingreso y Rojo -> Gasto
        boolean esIngreso = (transaccion.getTipo() == Transaccion.Tipo.ingreso);
        int colorPrincipal = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_principal : R.color.gasto_principal);
        int colorSuave = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_suave : R.color.gasto_suave);

        // Círculo de color suave con la flecha de color fuerte
        icono.setBackgroundTintList(ColorStateList.valueOf(colorSuave));
        icono.setImageResource(IconosCategorias.obtenerIconoCategoria(transaccion.getCategoria()));
        icono.setImageTintList(ColorStateList.valueOf(colorPrincipal));
        icono.setContentDescription(transaccion.getCategoria());

        txtTitulo.setText(transaccion.getTitulo());
        txtDetalle.setText(transaccion.getCategoria() + " · " + formatearFecha(transaccion.getFechaHora()));

        // Importe con "+" o "-" según el tipo de transacción
        String signo = esIngreso ? "+" : "-";
        txtImporte.setText(signo + formatoImporte.format(transaccion.getImporte()) + " €");
        txtImporte.setTextColor(colorPrincipal);

        // Abrir el detalle de la transacción cuando se pulse una fila
        fila.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ActivityPantallaMovimientos_Movimiento.class);
            intent.putExtra("EXTRA_TRANSACCION", transaccion);
            startActivity(intent);
        });

        return fila;
    }

    // Formato del importe (0.000,00)
    private DecimalFormat crearFormatoImporte() {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.US);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", simbolos);
    }

    // Formato de la fecha
    private String formatearFecha(long ms) {
        Locale es = Locale.forLanguageTag("es-ES");

        Calendar fecha = Calendar.getInstance();
        fecha.setTimeInMillis(ms);
        Calendar hoy = Calendar.getInstance();
        Calendar ayer = Calendar.getInstance();
        ayer.add(Calendar.DAY_OF_YEAR, -1);

        String horaMinutos = new SimpleDateFormat("HH:mm", es).format(fecha.getTime());
        if (esMismoDia(fecha, hoy)) {
            return "Hoy, " + horaMinutos;
        } else if (esMismoDia(fecha, ayer)) {
            return "Ayer, " + horaMinutos;
        }

        String patron = (fecha.get(Calendar.YEAR) == hoy.get(Calendar.YEAR)) ? "d MMM" : "d MMM yyyy";
        return new SimpleDateFormat(patron, es).format(fecha.getTime());
    }

    // Comprobar si dos fechas son del mismo día
    private boolean esMismoDia(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
