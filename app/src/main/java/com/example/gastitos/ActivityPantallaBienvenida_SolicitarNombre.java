package com.example.gastitos;

import android.os.Bundle;

import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ActivityPantallaBienvenida_SolicitarNombre extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_bienvenida_solicitar_nombre);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.txtComoQuieresQueTeLlamemos), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Enlazamos el campo de texto y los botones
        EditText editNombre = findViewById(R.id.editNombre);
        Button btnSiguiente = findViewById(R.id.buttonSiguiente);
        Button btnAnterior = findViewById(R.id.buttonAtras);

        // Acción del botón "Atrás"
        btnAnterior.setOnClickListener(v -> {
            Intent intent = new Intent (ActivityPantallaBienvenida_SolicitarNombre.this, ActivityPantallaBienvenida_Introduccion.class);
            startActivity(intent);

            finish();

            // Cambio de animación para que se vuelva hacia atrás
            overridePendingTransition(R.anim.slide_in_from_left, R.anim.slide_out_to_right);
        });

        // Acción del botón "Siguiente"
        btnSiguiente.setOnClickListener(v -> {
            String nombreUsuario = editNombre.getText().toString().trim();

            // Validación de campo de nombre relleno
            if (nombreUsuario.isEmpty()) {
                Toast.makeText(this, "Por favor, indique un nombre", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validación de nombre con longitud adecuada
            if (nombreUsuario.length() < 2) {
                Toast.makeText(this, "El nombre debe tener entre 2 a 20 caractéres", Toast.LENGTH_SHORT).show();
                return;
            }

            // Guardamos el nombre en SharedPreferences (Memoria local)
            SharedPreferences prefs = getSharedPreferences("MisPrefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("nombre_usuario", nombreUsuario);
            editor.apply();

            // Pasar a la pantalla final y cerrar esta pantalla
            Intent intent = new Intent(ActivityPantallaBienvenida_SolicitarNombre.this, ActivityPantallaBienvenida_Finalizar.class);
            startActivity(intent);

            finish();

            // Cambio de animación
            overridePendingTransition(R.anim.slide_in_from_right, R.anim.slide_out_to_left);
        });
    }
}