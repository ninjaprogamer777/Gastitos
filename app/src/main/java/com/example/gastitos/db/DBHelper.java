package com.example.gastitos.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.example.gastitos.modelo.Categorias;
import com.example.gastitos.modelo.Transaccion;

import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    // Atributos
    private static final int DB_VERSION = 2;

    // Constructor
    public DBHelper(@Nullable Context context) {
        super(context, "transacciones.db", null, DB_VERSION);
    }

    // Métodos
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Crear la tabla 'CATEGORIA'
        db.execSQL("CREATE TABLE CATEGORIA ("+
                "ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "LOGO TEXT," +
                "NOMBRE TEXT NOT NULL," +
                "TIPO TEXT NOT NULL CHECK (TIPO IN ('ingreso', 'gasto'))," +
                "UNIQUE (NOMBRE, TIPO)" +
                ");");

        // Crear la tabla 'TRANSACCION'
        db.execSQL("CREATE TABLE TRANSACCION(" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "IMPORTE REAL NOT NULL CHECK (IMPORTE > 0)," +
                "TITULO TEXT NOT NULL," +
                "FECHA INTEGER NOT NULL," +
                "CATEGORIA_ID INTEGER NOT NULL," +
                "NOTA TEXT," +
                "URI_IMAGEN TEXT," +
                "FOREIGN KEY (CATEGORIA_ID) REFERENCES CATEGORIA (ID)" +
                ");");

        // Insertar las categorías iniciales
        insertarCategoriasIniciales(db, Categorias.ingreso, "ingreso");
        insertarCategoriasIniciales(db, Categorias.gasto, "gasto");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        // Eliminamos las tablas actuales y las reemplazamos por las nuevas
        db.execSQL("DROP TABLE IF EXISTS CATEGORIA");
        db.execSQL("DROP TABLE IF EXISTS TRANSACCION");
        onCreate(db);

    }

    public long insertar (Transaccion transaccion, long categoriaId) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues valores = new ContentValues();
        valores.put("IMPORTE", transaccion.getImporte());
        valores.put("TITULO", transaccion.getTitulo());
        valores.put("NOTA", transaccion.getNota());
        valores.put("URI_IMAGEN", transaccion.getUriImagen());
        valores.put("CATEGORIA_ID", categoriaId);
        valores.put("FECHA", transaccion.getFechaHora());

        long id = db.insert("TRANSACCION", null, valores);
        db.close();

        // Si el insert falla, devuelve -1
        return id;
    }

    public long obtenerIdCategoria (String nombre, String tipo) {
        // Si no se encuentra la categoría, se devuelve el -1
        long id = -1;

        // Consulta la base de datos en modo lectura
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT ID FROM CATEGORIA WHERE NOMBRE = ? AND TIPO = ?", new String[] {nombre, tipo}
        );

        while (c.moveToNext()) {
            id = c.getLong(0);
        }

        c.close();
        db.close();
        return id;
    }

    private void insertarCategoriasIniciales (SQLiteDatabase db, String[] lista, String tipo) {
        for (String nombre : lista) {
            ContentValues valores = new ContentValues();
            valores.put("NOMBRE", nombre);
            valores.put("TIPO", tipo);
            db.insert("CATEGORIA", null, valores);
        }
    }

    public List<Transaccion> listarTransacciones() {
        List<Transaccion> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String sql = "SELECT t.IMPORTE, t.TITULO, t.FECHA, t.NOTA, t.URI_IMAGEN, c.NOMBRE, c.TIPO " +
                "FROM TRANSACCION t " +
                "INNER JOIN CATEGORIA c ON t.CATEGORIA_ID = c.ID " +
                "ORDER BY t.FECHA DESC, t.ID DESC";

        Cursor c = db.rawQuery(sql, null);

        while (c.moveToNext()) {
            double importe = c.getDouble(0);
            String titulo = c.getString(1);
            long fechaHora = c.getLong(2);
            String nota = c.getString(3);
            String uriImagenGuardada = c.getString(4);
            String categoria = c.getString(5);
            Transaccion.Tipo tipo = Transaccion.Tipo.valueOf(c.getString(6));

            lista.add(new Transaccion(tipo, importe, titulo, categoria, nota, uriImagenGuardada, fechaHora));
        }

        c.close();
        db.close();
        return lista;
    }
}
