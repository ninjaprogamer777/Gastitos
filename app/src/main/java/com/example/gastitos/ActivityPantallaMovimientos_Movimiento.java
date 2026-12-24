package com.example.gastitos;

import static android.content.ContentValues.TAG;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gastitos.modelo.Transaccion;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ActivityPantallaMovimientos_Movimiento extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_movimientos_movimiento);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Conectar el botón de atrás hacia finish();
        MaterialButton btnAtras = findViewById(R.id.btnAtras_Movimiento);
        if (btnAtras != null) {
            btnAtras.setOnClickListener(v -> finish());
        }

        // Recuperar la transacción enviada por Intent (si la transacción tiene Serializable)
        Transaccion transaccion = (Transaccion) getIntent().getSerializableExtra("EXTRA_TRANSACCION");
        if (transaccion == null) {
            finish();
            return;
        }

        // Calcular colores según si es ingreso o gasto
        boolean esIngreso = transaccion.getTipo() == Transaccion.Tipo.ingreso;
        int colorPrincipal = ContextCompat.getColor(this, esIngreso ? R.color.ingreso_principal : R.color.gasto_principal);

        // Mismo color pero con transparencia (36 de 255) para el fondo del círculo
        int colorFondoCirculo = ColorUtils.setAlphaComponent(colorPrincipal, 36);

        // Buscar las vistas del XML
        TextView tvCabecera = findViewById(R.id.tvCabeceraDetalle);
        FrameLayout badgeCabecera = findViewById(R.id.badgeCabeceraDetalle);
        ImageView ivIconoDetalle = findViewById(R.id.ivIconoDetalle);
        TextView tvTitulo = findViewById(R.id.tvTituloDetalle);
        TextView tvFecha = findViewById(R.id.tvFechaDetalle);
        TextView tvTipo = findViewById(R.id.tvTipoDetalle);
        TextView tvCategoria = findViewById(R.id.tvCategoriaDetalle);
        TextView tvImporte = findViewById(R.id.tvImporteDetalle);
        LinearLayout layoutNota = findViewById(R.id.layoutNotaDetalle);
        TextView tvNota = findViewById(R.id.tvNotaDetalle);
        MaterialCardView cardImagen = findViewById(R.id.cardImagenDetalle);
        TextView tvTituloImagen = findViewById(R.id.tvTituloImagenDetalle);
        ImageView ivImagen = findViewById(R.id.ivImagenDetalle);

        // Aplicar el color que corresponda
        if (tvCabecera != null) tvCabecera.setBackgroundColor(colorPrincipal);
        if (tvImporte != null) tvImporte.setTextColor(colorPrincipal);
        if (tvTituloImagen != null) tvTituloImagen.setTextColor(colorPrincipal);

        // Teñir el círculo con .mutate()
        if (badgeCabecera != null && badgeCabecera.getBackground() instanceof GradientDrawable) {
            GradientDrawable fondo = (GradientDrawable) badgeCabecera.getBackground().mutate();
            fondo.setColor(colorFondoCirculo);
        }

        // Pintar el título e icono (si no hay título se usa la categoría)
        String titulo = !TextUtils.isEmpty(transaccion.getTitulo()) ? transaccion.getTitulo() : transaccion.getCategoria();
        if (tvTitulo != null) tvTitulo.setText(titulo);
        if (ivIconoDetalle != null) {
            ivIconoDetalle.setImageResource(IconosCategorias.obtenerIconoCategoria(transaccion.getCategoria()));
            ivIconoDetalle.setImageTintList(ColorStateList.valueOf(colorPrincipal));
            ivIconoDetalle.setContentDescription(transaccion.getCategoria());
        }

        // Pintar cada apartado
        if (tvTipo != null) tvTipo.setText(esIngreso ? "Ingreso" : "Gasto");
        if (tvCategoria != null) tvCategoria.setText(transaccion.getCategoria());

        NumberFormat formatoMoneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES"));
        String signo = esIngreso ? "+" : "-";
        if (tvImporte != null) {
            tvImporte.setText(signo + formatoMoneda.format(transaccion.getImporte()));
        }

        SimpleDateFormat formatoFecha = new SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-ES"));
        if (tvFecha != null) {
            tvFecha.setText(formatoFecha.format(new Date(transaccion.getFechaHora())));
        }

        // Mostrar la nota en el caso en el que exista
        if (layoutNota != null && tvNota != null) {
            if (!TextUtils.isEmpty(transaccion.getNota())) {
                tvNota.setText(transaccion.getNota());
                layoutNota.setVisibility(MaterialCardView.VISIBLE);
            } else {
                layoutNota.setVisibility(MaterialCardView.GONE);
            }
        }

        // Mostrar la imagen guardada si hay Uri (si falla al cargar se oculta)
        if (cardImagen != null && ivImagen != null) {
            String rutaImagen = transaccion.getUriImagen();
            if (!TextUtils.isEmpty(rutaImagen)){
                try {
                    ivImagen.setImageURI(Uri.parse(rutaImagen));
                    cardImagen.setVisibility(MaterialCardView.VISIBLE);
                } catch (Exception e) {
                    Log.e(TAG, "Error al cargar la imagen en el detalle", e);
                    cardImagen.setVisibility(MaterialCardView.GONE);
                }
            } else {
                cardImagen.setVisibility(MaterialCardView.GONE);
            }
        }


    }

}