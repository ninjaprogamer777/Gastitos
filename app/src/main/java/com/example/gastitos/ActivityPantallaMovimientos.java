package com.example.gastitos;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gastitos.datos.GestorTransacciones;
import com.example.gastitos.modelo.Transaccion;
import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.Chart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class ActivityPantallaMovimientos extends AppCompatActivity {

    // Atributos
    // Contenedor vertical para los movimientos
    private LinearLayout contenedorMovimientos;
    private PieChart pieChart;
    private GestorTransacciones gestorTransacciones;
    // Formateador numérico para los importes
    private DecimalFormat formatoImporte;

    // Campo de búsqueda para filtrar
    private EditText etBuscarMovimiento;
    private String textoBusqueda = "";

    // Estado de los filtros
    private String filtroTipo = "TODOS";
    private String categoriaSeleccionada = "Todas";
    private Long fechaDesdeMs = null;
    private Long fechaHastaMs = null;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_movimientos);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Botón atrás y gesto/botón atrás del sistema: ambos llevan al menú principal
        findViewById(R.id.btnAtras_AnadirGasto).setOnClickListener(v -> irAlMenuPrincipal());

        // Enlaza el botón de filtro y abre el panel inferior al pulsarlo
        findViewById(R.id.btnFiltrarMovimientos).setOnClickListener(v -> mostrarDialogoFiltros());

        // Enlaza la barra de búsqueda y escucha cambios de texto en tiempo real
        etBuscarMovimiento = findViewById(R.id.etBuscarMovimiento);
        configurarBuscador();

        contenedorMovimientos = findViewById(R.id.contenedorMovimientos);
        pieChart = findViewById(R.id.pieChartMovimientos);
        gestorTransacciones = new GestorTransacciones(this);
        formatoImporte = crearFormatoImporte();

        configurarGrafica();
        cargarMovimientos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarMovimientos();
    }

    // Escucha lo que escribe el usuario y actualiza la lista
    private void configurarBuscador() {
        if (etBuscarMovimiento == null) {
            return;
        }
        etBuscarMovimiento.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {

            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                textoBusqueda = (s != null) ? s.toString().trim().toLowerCase(Locale.getDefault()) : "";
                cargarMovimientos();
            }
        });
    }

    // Volver a la pantalla principal
    private void irAlMenuPrincipal() {
        // Si no hay ninguna pantalla debajo, abrimos MainActivity para no cerrar la app
        if (isTaskRoot()) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    // Método para conseguir un color legible en base al modo claro u oscuro del dispositivo
    private int obtenerColorAtributo(int attRedId) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        getTheme().resolveAttribute(attRedId, typedValue, true);
        if (typedValue.resourceId != 0) {
            return ContextCompat.getColor(this, typedValue.resourceId);
        }
        return typedValue.data;
    }

    private void configurarGrafica() {

        /* Mostrar porcentajes, quitar un texto que viene predeterminado, marcar el agujero central
        y si hay muchas categorías, salta de línea (y también se usa comandos más generales como el
        tamaño del agujero o el tamaño del texto*/
        int colorTexto = obtenerColorAtributo(android.R.attr.textColorPrimary);

        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(58f);
        pieChart.setHoleColor(obtenerColorAtributo(android.R.attr.colorBackground));
        pieChart.setTransparentCircleRadius(62f);
        pieChart.setCenterTextSize(16f);
        pieChart.setNoDataTextColor(colorTexto);
        pieChart.setEntryLabelColor(colorTexto);
        pieChart.setCenterTextColor(colorTexto);
        pieChart.setEntryLabelTextSize(12f);

        // Poner formato a la leyenda de la gráfica
        Legend leyenda = pieChart.getLegend();
        leyenda.setEnabled(true);
        leyenda.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        leyenda.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        leyenda.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        leyenda.setWordWrapEnabled(true);
        leyenda.setTextSize(14f);
        leyenda.setFormSize(13f);
        leyenda.setXEntrySpace(14f);
        leyenda.setYEntrySpace(6f);
        leyenda.setTextColor(colorTexto);

        // Permitir que la leyenda salte de línea si hay muchas categorías
        pieChart.getLegend().setWordWrapEnabled(true);
        pieChart.getLegend().setTextColor(colorTexto);
    }

    /* Filtrado de categorías y fechas */

    // Obtiene categorías únicas ordenadas según el tipo de movimiento ("TODOS", "INGRESO", "GASTO")
    private List<String> obtenerCategoriasPorTipoFiltro(String tipoFiltroActual) {
        Set<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Transaccion t : gestorTransacciones.obtenerTodas()) {
            boolean esIngreso = (t.getTipo() == Transaccion.Tipo.ingreso);
            if ("INGRESO".equals(tipoFiltroActual) && !esIngreso) {
                continue;
            }
            if ("GASTO".equals(tipoFiltroActual) && esIngreso) {
                continue;
            }
            if (t.getCategoria() != null && !t.getCategoria().trim().isEmpty()) {
                set.add(t.getCategoria().trim());
            }
        }

        List<String> res = new ArrayList<>();
        res.add("Todas");
        res.addAll(set);
        return res;
    }

    // Aplicar estilo activo o inactivo
    private void estilosBotonFiltro(MaterialButton btn, boolean activo) {
        int colorActivo = ContextCompat.getColor(this, R.color.ingreso_principal);
        int colorTextoNormal = obtenerColorAtributo(android.R.attr.textColorPrimary);
        if (activo) {
            btn.setBackgroundTintList(ColorStateList.valueOf(colorActivo));
            btn.setStrokeColor(ColorStateList.valueOf(colorActivo));
            btn.setTextColor(Color.WHITE);
            btn.setIconTint(ColorStateList.valueOf(Color.WHITE));
        } else {
            btn.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            btn.setStrokeColor(ColorStateList.valueOf(colorTextoNormal));
            btn.setTextColor(colorTextoNormal);
            btn.setIconTint(ColorStateList.valueOf(colorTextoNormal));
        }
    }

    // Contar cuántas transacciones coinciden con los filtros temporales del diálogo
    private int contarCoincidenciasTemporales(List<Transaccion> todas, String tipo, String categoria, Long desde, Long hasta) {
        int total = 0;
        for (Transaccion t : todas) {
            if (coincideConParametros(t, tipo, categoria, desde, hasta, textoBusqueda)) {
                total++;
            }
        }
        return total;
    }

    // Abre el BottomSheet con tipos, desplegable de categorías y rango de fechas
    private void mostrarDialogoFiltros() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View vistaDialogo = getLayoutInflater().inflate(R.layout.dialog_filtro_movimientos, null);
        dialog.setContentView(vistaDialogo);

        // Obtiene todas las transacciones para calcular coincidencias en vivo
        List<Transaccion> todasLasTransacciones = gestorTransacciones.obtenerTodas();

        // Estados temporales antes de pulsar Aplicar filtro
        final String[] tipoTemp = {filtroTipo};
        final String[] categoriaTemp = {categoriaSeleccionada};
        final Long[] desdeTemp = {fechaDesdeMs};
        final Long[] hastaTemp = {fechaHastaMs};

        // Enlaza controles del nuevo panel de filtros
        View tvReset = vistaDialogo.findViewById(R.id.tvResetFiltros);
        MaterialButton btnTodos = vistaDialogo.findViewById(R.id.btnTipoTodos);
        MaterialButton btnIngresos = vistaDialogo.findViewById(R.id.btnTipoIngresos);
        MaterialButton btnGastos = vistaDialogo.findViewById(R.id.btnTipoGastos);

        // Spinner desplegable de categorías
        Spinner spinnerCategorias = vistaDialogo.findViewById(R.id.spinnerConceptosFiltro);
        MaterialButton btnFechaDesde = vistaDialogo.findViewById(R.id.btnFechaDesde);
        MaterialButton btnFechaHasta = vistaDialogo.findViewById(R.id.btnFechaHasta);
        MaterialButton btnAplicar = vistaDialogo.findViewById(R.id.btnAplicarFiltros);

        SimpleDateFormat sdfCorto = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        btnFechaDesde.setText(desdeTemp[0] != null ? sdfCorto.format(new Date(desdeTemp[0])) : "Sin límite");
        btnFechaHasta.setText(hastaTemp[0] != null ? sdfCorto.format(new Date(hastaTemp[0])) : "Sin límite");

        // Actualiza el número que aparece en el botón Aplicar filtro
        Runnable actualizarContador = () -> {
            int count = contarCoincidenciasTemporales(todasLasTransacciones, tipoTemp[0], categoriaTemp[0], desdeTemp[0], hastaTemp[0]);
            btnAplicar.setText("Aplicar filtro (" + count + ")");
        };

        // Rellena el Spinner con las categorías del tipo seleccionado
        Runnable actualizarSpinnerCategorias = () -> {
            List<String> catsTipo = obtenerCategoriasPorTipoFiltro(tipoTemp[0]);
            ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, catsTipo);
            adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerCategorias.setAdapter(adaptador);


            int pos = catsTipo.indexOf(categoriaTemp[0]);
            if (pos >= 0) {
                spinnerCategorias.setSelection(pos);
            } else {
                categoriaTemp[0] = "Todas";
                spinnerCategorias.setSelection(0);
            }
            actualizarContador.run();
        };

        // Actualiza los colores de los botones de tipo y refresca el desplegable de categorías
        Runnable refrescarEstilosTipo = () -> {
            estilosBotonFiltro(btnTodos, "TODOS".equals(tipoTemp[0]));
            estilosBotonFiltro(btnIngresos, "INGRESO".equals(tipoTemp[0]));
            estilosBotonFiltro(btnGastos, "GASTO".equals(tipoTemp[0]));
            actualizarSpinnerCategorias.run();
        };

        spinnerCategorias.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Object item = parent.getItemAtPosition(position);
                if (item != null) {
                    categoriaTemp[0] = item.toString();
                    actualizarContador.run();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Listeners de botones de tipo
        btnTodos.setOnClickListener(v -> {
            tipoTemp[0] = "TODOS";
            refrescarEstilosTipo.run();
        });
        btnIngresos.setOnClickListener(v -> {
            tipoTemp[0] = "INGRESO";
            refrescarEstilosTipo.run();
        });
        btnGastos.setOnClickListener(v -> {
            tipoTemp[0] = "GASTO";
            refrescarEstilosTipo.run();
        });

        // Abre calendario para elegir fecha de inicio (desde las 00:00:00)
        btnFechaDesde.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            if (desdeTemp[0] != null) {
                cal.setTimeInMillis(desdeTemp[0]);
            }
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar inicio = Calendar.getInstance();
                inicio.set(year, month, dayOfMonth, 0, 0, 0);
                inicio.set(Calendar.MILLISECOND, 0);
                desdeTemp[0] = inicio.getTimeInMillis();
                btnFechaDesde.setText(sdfCorto.format(inicio.getTime()));
                actualizarContador.run();
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // Abre calendario para elegir fecha de fin (hasta las 23:59:59)
        btnFechaHasta.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            if (hastaTemp[0] != null) {
                cal.setTimeInMillis(hastaTemp[0]);
            }
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                Calendar fin = Calendar.getInstance();
                fin.set(year, month, dayOfMonth, 23, 59, 59);
                fin.set(Calendar.MILLISECOND, 999);
                hastaTemp[0] = fin.getTimeInMillis();
                btnFechaHasta.setText(sdfCorto.format(fin.getTime()));
                actualizarContador.run();
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // Restablece todos los filtros al pulsar Reset
        tvReset.setOnClickListener(v -> {
            tipoTemp[0] = "TODOS";
            categoriaTemp[0] = "Todas";
            desdeTemp[0] = null;
            hastaTemp[0] = null;
            btnFechaDesde.setText("Sin límite");
            btnFechaHasta.setText("Sin límite");
            refrescarEstilosTipo.run();
        });

        // Guarda los filtros elegidos y recarga la pantalla
        btnAplicar.setOnClickListener(v -> {
            filtroTipo = tipoTemp[0];
            categoriaSeleccionada = categoriaTemp[0];
            fechaDesdeMs = desdeTemp[0];
            fechaHastaMs = hastaTemp[0];
            cargarMovimientos();
            dialog.dismiss();
        });

        refrescarEstilosTipo.run();
        dialog.show();
    }

    // Comprueba si una transacción cumple tipo, categoría, fechas y búsqueda
    private boolean coincideConParametros(Transaccion t, String tipoParam, String catParam, Long desdeParam, Long hastaParam, String busquedaParam) {
        boolean esIngreso = (t.getTipo() == Transaccion.Tipo.ingreso);
        if ("INGRESO".equals(tipoParam) && !esIngreso) {
            return false;
        }
        if ("GASTO".equals(tipoParam) && esIngreso) {
            return false;
        }

        String categoria = (t.getCategoria() != null) ? t.getCategoria().trim() : "";
        if (!"Todas".equalsIgnoreCase(catParam) && !categoria.equalsIgnoreCase(catParam)) {
            return false;
        }

        if (desdeParam != null && t.getFechaHora() < desdeParam) {
            return false;
        }
        if (hastaParam != null && t.getFechaHora() > hastaParam) {
            return false;
        }

        // Busca coincidencias en nombre (título) o en nota
        if (busquedaParam != null && !busquedaParam.isEmpty()) {
            String titulo = (t.getTitulo() != null) ? t.getTitulo().trim() : "";
            String tituloMinus = titulo.toLowerCase(Locale.getDefault());
            // Cambia getNota() por el getter real de tu clase Transaccion si tiene otro nombre
            String notaMinus = (t.getNota() != null) ? t.getNota().toLowerCase(Locale.getDefault()) : "";
            if (!tituloMinus.contains(busquedaParam) && !notaMinus.contains(busquedaParam)) {
                return false;
            }
        }

        return true;
    }

    // Comprueba si el movimiento pasa todos los filtros activos
    private boolean cumpleFiltros(Transaccion t) {
        return coincideConParametros(t, filtroTipo, categoriaSeleccionada, fechaDesdeMs, fechaHastaMs, textoBusqueda);
    }

    private void cargarMovimientos() {
        // Obtener las transacciones desde la db
        List<Transaccion> transacciones = gestorTransacciones.obtenerTodas();

        // Mapa para sumar cuánto dinero lleva cada categoría de gasto
        Map<String, Float> gastosPorCategoria = new HashMap<>();
        float totalGastos = 0f;

        for (Transaccion t : transacciones) {
            // Acumula solo los gastos para la gráfica
            if (t.getTipo() != Transaccion.Tipo.ingreso) {
                float importe = (float) t.getImporte();
                totalGastos += importe;
                float acumulado = gastosPorCategoria.getOrDefault(t.getCategoria(), 0f);
                gastosPorCategoria.put(t.getCategoria(), acumulado + importe);
            }
        }

        // Adaptar las transacciones a filas
        mostrarTransacciones(transacciones);

        actualizarGrafica(gastosPorCategoria, totalGastos);
    }

    // Crear y añadir cada fila con el layout item_transaccion
    private void mostrarTransacciones(List<Transaccion> transacciones) {
        contenedorMovimientos.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        SimpleDateFormat formatoMes = new SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES"));

        // Agrupa por mes solo las transacciones que pasan los filtros activos
        Map<String, List<Transaccion>> porMes = new LinkedHashMap<>();
        for (Transaccion t : transacciones) {
            if (!cumpleFiltros(t)) {
                continue;
            }

            String claveMes = formatoMes.format(new Date(t.getFechaHora()));
            claveMes = claveMes.substring(0, 1).toUpperCase(Locale.getDefault()) + claveMes.substring(1);
            porMes.computeIfAbsent(claveMes, k -> new ArrayList<>()).add(t);
        }

        // Aplicar el fondo a cada mes de transacciones
        int modoActual = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        boolean esModoOscuro = (modoActual == android.content.res.Configuration.UI_MODE_NIGHT_YES);
        int fondoTarjeta = esModoOscuro ? Color.parseColor("#2A2633") : Color.parseColor("#F3EDF7");

        int colorTexto = obtenerColorAtributo(android.R.attr.textColorPrimary);
        int margen = (int) (10 * getResources().getDisplayMetrics().density);

        for (Map.Entry<String, List<Transaccion>> entry : porMes.entrySet()) {

            // Crear la tarjeta del background para cada mes
            CardView tarjetaMes = new CardView(this);
            LinearLayout.LayoutParams paramsTarjeta = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            paramsTarjeta.setMargins(margen, margen, margen, margen);
            tarjetaMes.setLayoutParams(paramsTarjeta);
            tarjetaMes.setRadius(18f * getResources().getDisplayMetrics().density);
            tarjetaMes.setCardElevation(2f * getResources().getDisplayMetrics().density);
            tarjetaMes.setUseCompatPadding(false);
            tarjetaMes.setCardBackgroundColor(fondoTarjeta);

            LinearLayout interiorMes = new LinearLayout(this);
            interiorMes.setOrientation(LinearLayout.VERTICAL);
            interiorMes.setPadding(margen, margen, margen, margen);

            TextView tvMes = new TextView(this);
            tvMes.setText(entry.getKey());
            tvMes.setTextSize(16f);
            tvMes.setTypeface(tvMes.getTypeface(), Typeface.BOLD);
            tvMes.setTextColor(colorTexto);
            tvMes.setPadding(margen / 2, 0, margen / 2, margen / 2);
            interiorMes.addView(tvMes);

            for (Transaccion transaccion : entry.getValue()) {
                View fila = inflater.inflate(R.layout.item_transaccion, interiorMes, false);

                ImageView icono = fila.findViewById(R.id.imgTipoTransaccion);
                TextView txtTitulo = fila.findViewById(R.id.txtTituloTransaccion);
                TextView txtDetalle = fila.findViewById(R.id.txtDetalleTransaccion);
                TextView txtImporte = fila.findViewById(R.id.txtImporteTransaccion);

                boolean esIngreso = (transaccion.getTipo() == Transaccion.Tipo.ingreso);
                int colorPrincipal = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_principal : R.color.gasto_principal);
                int colorSuave = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_suave : R.color.gasto_suave);

                icono.setBackgroundTintList(ColorStateList.valueOf(colorSuave));
                icono.setImageResource(IconosCategorias.obtenerIconoCategoria(transaccion.getCategoria()));
                icono.setImageTintList(ColorStateList.valueOf(colorPrincipal));
                icono.setContentDescription(transaccion.getCategoria());

                txtTitulo.setText(transaccion.getTitulo());
                txtDetalle.setText(transaccion.getCategoria() + " · " + formatearFecha(transaccion.getFechaHora()));

                String signo = esIngreso ? "+" : "-";
                txtImporte.setText(signo + formatoImporte.format(transaccion.getImporte()) + " €");
                txtImporte.setTextColor(colorPrincipal);

                // Listener que abra la pantalla de detalle al pulsar el movimiento
                fila.setOnClickListener(v -> {
                    Intent intento = new Intent(this, ActivityPantallaMovimientos_Movimiento.class);
                    intento.putExtra("EXTRA_TRANSACCION", transaccion);
                    startActivity(intento);
                });

                // Añadir margen y separación para cada movimiento
                LinearLayout.LayoutParams paramsFila = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                int margenLateral = (int) (12 * getResources().getDisplayMetrics().density);
                int margenVertical = (int) (6 * getResources().getDisplayMetrics().density);
                paramsFila.setMargins(margenLateral, margenVertical, margenLateral, margenVertical);
                fila.setLayoutParams(paramsFila);

                interiorMes.addView(fila);
            }

            tarjetaMes.addView(interiorMes);
            contenedorMovimientos.addView(tarjetaMes);
        }
    }

    private void actualizarGrafica(Map<String, Float> gastosPorCategoria, float totalGastos) {

        // Si no hay gastos aún, se limpia la gráfica y se muestra un aviso
        if (gastosPorCategoria.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText("No has realizado ningún gasto (por ahora) :)");
            return;
        }

        // Convierte cada categoria e importe en un trozo con el PieEntry
        List<PieEntry> entradas = new ArrayList<>();
        for (Map.Entry<String, Float> entry : gastosPorCategoria.entrySet()) {
            entradas.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        // Agrupa los trozos y aplica un señor estilo propio
        PieDataSet dataSet = new PieDataSet(entradas, "");
        dataSet.setColors(
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#4ECDC4"),
                Color.parseColor("#FFD166"),
                Color.parseColor("#6C8EAD"),
                Color.parseColor("#9B5DE5"),
                Color.parseColor("#F15BB5")
        );

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(pieChart));
        data.setValueTextSize(12f);
        data.setValueTextColor(Color.WHITE);

        pieChart.setCenterText(String.format(Locale.getDefault(), "Gasto mes\n%.2f€", totalGastos));
        pieChart.setData(data);
        pieChart.animateY(1200, Easing.EaseOutCubic);

        // Redibuja la gráfica con los nuevos datos
        pieChart.invalidate();
    }

    // Formato del importe
    private DecimalFormat crearFormatoImporte() {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.US);
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", simbolos);
    }

    // Formato legible de la fecha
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

    // Comprobar si dos fechas corresponden al mismo día
    private boolean esMismoDia(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
