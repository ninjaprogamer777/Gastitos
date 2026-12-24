package com.example.gastitos;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

public class ActivityPantallaBienvenida_Finalizar extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_bienvenida_finalizar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Enlazar el botón
        Button btnFinalizar = findViewById(R.id.buttonFinalizar);

        // Listener que al hacer clic en el botón redirija el usuario a la pantalla principal
        btnFinalizar.setOnClickListener(v -> {
            Intent intento = new Intent(ActivityPantallaBienvenida_Finalizar.this, MainActivity.class);
            startActivity(intento);

            finish();

            // Animación
            overridePendingTransition(R.anim.slide_in_from_right, R.anim.slide_out_to_left);

        });
    }
}