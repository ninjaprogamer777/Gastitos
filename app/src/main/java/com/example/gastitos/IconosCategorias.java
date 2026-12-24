package com.example.gastitos;

import androidx.annotation.DrawableRes;

import java.util.Locale;

public final class IconosCategorias {

    private IconosCategorias() {

    }

    @DrawableRes
    public static int obtenerIconoCategoria(String categoria) {
        if (categoria == null) {
            return R.drawable.example_icon;
        }

        String cat = categoria.trim().toLowerCase(Locale.getDefault());
        switch (cat) {
            case "comida":
                return R.drawable.ic_comida;
            case "compras":
                return R.drawable.ic_compras;
            case "ocio":
                return R.drawable.ic_ocio;
            case "transporte":
                return R.drawable.ic_transporte;
            case "nomina":
            case "nómina":
                return R.drawable.ic_nomina;
            case "paga":
                return R.drawable.ic_paga;
            case "regalo":
                return R.drawable.ic_regalo;
            case "venta":
                return R.drawable.ic_venta;
            case "otros":
                return R.drawable.ic_otros;
            default:
                return R.drawable.example_icon;
        }
    }
}
