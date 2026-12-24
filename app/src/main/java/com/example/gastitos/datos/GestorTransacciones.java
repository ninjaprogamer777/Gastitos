package com.example.gastitos.datos;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.gastitos.db.DBHelper;
import com.example.gastitos.modelo.Transaccion;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GestorTransacciones {

    // Atributos
    private static final String PREFS = "MisPrefs";
    private static final String CLAVE_TRANSACCIONES = "transacciones";

    private final SharedPreferences prefs;

    private final DBHelper dbHelper;

    public GestorTransacciones(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        dbHelper = new DBHelper(context.getApplicationContext());
    }

    // Guarda una transacción nueva al final de la lista.
    public boolean guardar(Transaccion transaccion) {
        if (transaccion == null || transaccion.getTipo() == null)
            return false;

        // String con 'ingreso' o 'gasto'
        String tipoTexto = transaccion.getTipo().name();

        long categoriaId = dbHelper.obtenerIdCategoria(transaccion.getCategoria(), tipoTexto);
        if (categoriaId == -1)
            return false;

        long idInsertado = dbHelper.insertar(transaccion, categoriaId);
        return idInsertado != -1;
    }

    // Devuelve todas las transacciones guardadas
    public List<Transaccion> obtenerTodas() {
        return dbHelper.listarTransacciones();
    }

    // Devuelve las transacciones de la más reciente a la más antigua
    public List<Transaccion> obtenerRecientes(Transaccion.Tipo tipo) {
        List<Transaccion> lista = new ArrayList<>();
        for (Transaccion t : obtenerTodas()) {
            if (tipo == null || t.getTipo() == tipo) {
                lista.add(t);
            }
        }

        // Damos la vuelta primero para que, con la misma fecha, salga antes la última guardada
        Collections.reverse(lista);
        Collections.sort(lista, (a, b) -> Long.compare(b.getFechaHora(), a.getFechaHora()));
        return lista;
    }

    // Balance = ingresos - gastos
    public double calcularBalance() {
        double balance = 0;
        for (Transaccion t : obtenerTodas()) {
            balance += (t.getTipo() == Transaccion.Tipo.ingreso) ? t.getImporte() : -t.getImporte();
        }
        return balance;
    }

    // Gasto de este mes agrupado por categoría.
    public Map<String, Double> gastosPorCategoriaDelMes() {
        Map<String, Double> resultado = new LinkedHashMap<>();
        Calendar ahora = Calendar.getInstance();
        Calendar fecha = Calendar.getInstance();

        for (Transaccion t : obtenerTodas()) {
            if (t.getTipo() != Transaccion.Tipo.gasto) continue;

            fecha.setTimeInMillis(t.getFechaHora());
            boolean esEsteMes = fecha.get(Calendar.YEAR) == ahora.get(Calendar.YEAR)
                    && fecha.get(Calendar.MONTH) == ahora.get(Calendar.MONTH);
            if (!esEsteMes) continue;

            double acumulado = resultado.containsKey(t.getCategoria())
                    ? resultado.get(t.getCategoria()) : 0;
            resultado.put(t.getCategoria(), acumulado + t.getImporte());
        }
        return resultado;
    }

    // Total gastado este mes (suma de todas las categorías)
    public double gastoTotalDelMes() {
        double total = 0;
        for (double valor : gastosPorCategoriaDelMes().values()) {
            total += valor;
        }
        return total;
    }
}