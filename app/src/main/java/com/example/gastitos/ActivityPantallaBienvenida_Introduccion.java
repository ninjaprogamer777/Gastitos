package com.example.gastitos;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ActivityPantallaBienvenida_Introduccion extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_bienvenida_introduccion);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Enlazar el botón
        Button btnComenzar = findViewById(R.id.buttonComenzar);

        btnComenzar.setOnClickListener(v -> {
            // Pasar a la pantalla de solicitar nombre
            Intent intent = new Intent(ActivityPantallaBienvenida_Introduccion.this, ActivityPantallaBienvenida_SolicitarNombre.class);
            startActivity(intent);

            finish();

            // Cambio de animación
            overridePendingTransition(R.anim.slide_in_from_right, R.anim.slide_out_to_left);
        });
    }
}