package com.example.gastitos.modelo;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.UUID;

public class Transaccion implements Serializable {

    public enum Tipo { ingreso, gasto }

    private final String id;
    private final Tipo tipo;
    private final double importe;
    private final String titulo;
    private final String categoria;

    // Opcional
    private final String nota;

    // Ruta / Uri de la imagen adjunta
    private final String uriImagen;

    // En milisegundos
    private final long fechaHora;

    // Constructor para transacciones nuevas (sin imagen): genera el id automáticamente
    public Transaccion(Tipo tipo, double importe, String titulo, String categoria, String nota, long fechaHora) {
        this(UUID.randomUUID().toString(), tipo, importe, titulo, categoria, nota, null, fechaHora);
    }

    // Constructor para transacciones nuevas (con imagen)
    public Transaccion(Tipo tipo, double importe, String titulo, String categoria, String nota, String uriImagen, long fechaHora) {
        this(UUID.randomUUID().toString(), tipo, importe, titulo, categoria, nota, uriImagen, fechaHora);
    };

    // Constructor privado: lo usa el de arriba y fromJson (cuando ya existe un id)
    private Transaccion(String id, Tipo tipo, double importe, String titulo, String categoria, String nota, String uriImagen, long fechaHora) {
        this.id = id;
        this.tipo = tipo;
        this.importe = importe;
        this.titulo = titulo;
        this.categoria = categoria;
        this.nota = nota;
        this.uriImagen = uriImagen;
        this.fechaHora = fechaHora;
    }

    public String getId() {
        return id;
    }

    public Tipo getTipo() {
        return tipo;

    }
    public double getImporte() {return importe;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getNota() {
        return nota;
    }
    public String getUriImagen() { return uriImagen; }

    public long getFechaHora() {
        return fechaHora;
    }

    // Conversión a JSON (para guardar)
    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("tipo", tipo.name());
        json.put("importe", importe);
        json.put("titulo", titulo);
        json.put("categoria", categoria);
        json.put("nota", nota);
        json.put("fechaHora", fechaHora);
        return json;
    }

    // Conversión desde JSON (para leer)
    public static Transaccion fromJson(JSONObject json) throws JSONException {
        return new Transaccion(
                Tipo.valueOf(json.getString("tipo")),
                json.getDouble("importe"),
                json.optString("titulo", json.optString("concepto", "")), // "concepto" = formato anterior
                json.optString("categoria", "Otros"),
                json.optString("nota", ""),
                json.optString("uriImagen", null),
                json.getLong("fechaHora")
        );
    }
}