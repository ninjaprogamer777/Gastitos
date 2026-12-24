package com.example.gastitos.modelo;

public final class Categorias {

    public static final String otros = "Otros";
    public static final String[] gasto = {"Comida", "Transporte", "Ocio", "Compras", otros};
    public static final String[] ingreso = {"Nómina", "Paga", "Regalo", "Venta", otros};

    // Clase solo con constantes
    private Categorias () { }

    // Devolver la lista de categorías que corresponde a cada tipo
    public static String[] porTipo(Transaccion.Tipo tipo) {
        return tipo == Transaccion.Tipo.ingreso ? ingreso : gasto;
    }

}
