package com.example.gastitos;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.exifinterface.media.ExifInterface;

import com.example.gastitos.datos.GestorTransacciones;
import com.example.gastitos.db.DBHelper;
import com.example.gastitos.modelo.Categorias;
import com.example.gastitos.modelo.Transaccion;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class ActivityPantallaGastos_Anadir extends AppCompatActivity {

    private static final String TAG_SELECTOR_FECHA = "selector_fecha";

    // Atributos
    private Transaccion.Tipo tipoSeleccionado = Transaccion.Tipo.ingreso;
    private DBHelper dbHelper;

    // Fecha tiene el día de hoy como valor por defecto
    private final Calendar fechaSeleccionada = Calendar.getInstance();

    private EditText etCantidad;
    private EditText etTitulo;
    private EditText etNota;
    private TextView tvFecha;
    private ChipGroup chipGroupCategoria;
    private MaterialButton btnIngreso;
    private MaterialButton btnGasto;

    private GestorTransacciones gestor;

    // Campos para gestionar la imagen seleccionada / cámara y permisos
    private Uri uriImagen = null;
    private ImageView ivPreviewImagen;
    private TextView tvEstadoPermisoImagen;
    private Uri uriFotoCamara = null;
    private MaterialButton btnHacerFoto;
    private static final String TAG_MULTIMEDIA = "GASTITOS_MULTIMEDIA";

    private final ActivityResultLauncher<String> selectorGaleriaLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
        if (uri != null) {

            // Procesa y comprime la imagen escogida
            File archivoProcesado = procesarYComprimirImagen(uri);
            if (archivoProcesado != null) {
                uriImagen = Uri.fromFile(archivoProcesado);
                ivPreviewImagen.setImageURI(uriImagen);
                ivPreviewImagen.setVisibility(View.VISIBLE);
                tvEstadoPermisoImagen.setVisibility(View.GONE);

                ivPreviewImagen.setAlpha(0f);
                ivPreviewImagen.animate().alpha(1f).setDuration(250).start();
            }
        }
    });

    private final ActivityResultLauncher<String> permisoGaleriaLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
        if (concedido) {
            tvEstadoPermisoImagen.setVisibility(View.GONE);
            selectorGaleriaLauncher.launch("image/*");
        } else {

            // Si no se concede el permiso, se explica el motivo del error
            mostrarAvisoPermisoGaleriaDenegado();
        }
    });

    private final ActivityResultLauncher<Uri> camaraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            correcto -> {
                if (correcto && uriFotoCamara != null) {
                    File archivoProcesado = procesarYComprimirImagen(uriFotoCamara);
                    if (archivoProcesado != null) {
                        uriImagen = Uri.fromFile(archivoProcesado);
                        ivPreviewImagen.setImageURI(uriImagen);
                        ivPreviewImagen.setVisibility(View.VISIBLE);
                        tvEstadoPermisoImagen.setVisibility(View.GONE);

                        ivPreviewImagen.setAlpha(0f);
                        ivPreviewImagen.animate().alpha(1f).setDuration(250).start();
                    }
                } else {
                    Toast.makeText(this, "No se ha hecho la foto.", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<String> permisoCamaraLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            concedido -> {
                if (concedido) {
                    tvEstadoPermisoImagen.setVisibility(View.GONE);
                    abrirCamaraConFileProvider();
                } else {
                    mostrarAvisoPermisoCamaraDenegado();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pantalla_gastos_anadir);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets teclado = insets.getInsets(WindowInsetsCompat.Type.ime());

            // El margen inferior es el mayor entre la barra de navegación y el teclado
            int inferior = Math.max(systemBars.bottom, teclado.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, inferior);
            return insets;
        });

        // Inicializamos la base de datos
        dbHelper = new DBHelper(this);

        // Inicializamos el gestor de transacciones
        gestor = new GestorTransacciones(this);

        // Enlazamos cada variable con su vista del XML
        etCantidad = findViewById(R.id.etCantidad);
        etTitulo = findViewById(R.id.etTitulo_AnadirGasto);
        etNota = findViewById(R.id.etNota_AnadirGasto);
        tvFecha = findViewById(R.id.tvFecha_AnadirGasto);
        chipGroupCategoria = findViewById(R.id.chipGroupCategoria_AnadirGasto);
        btnIngreso = findViewById(R.id.btnIngreso_AnadirGasto);
        btnGasto = findViewById(R.id.btnGasto_AnadirGasto);

        // Botón atrás y gesto/botón atrás del sistema: ambos llevan al menú principal
        findViewById(R.id.btnAtras_AnadirGasto).setOnClickListener(v -> irAlMenuPrincipal());

        // Solo se activa si no hay pantalla debajo; si la hay, el sistema muestra su animación
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(isTaskRoot()) {
            @Override
            public void handleOnBackPressed() {
                irAlMenuPrincipal();
            }
        });

        // Campo de texto
        // Formato de la cantidad
        etCantidad.addTextChangedListener(new TextWatcher() {
            private boolean isUpdating = false;

            // Último "." o "," escrito por el usuario y su posición (0 si se escribió otra cosa)
            private char separadorEscrito = 0;
            private int posicionEscrito = 0;

            // Si el separador decimal se escribió con un punto (0.000)
            private boolean decimalPorPunto = false;

            @Override
            public void afterTextChanged(Editable s) {
                if (isUpdating) return;
                isUpdating = true;

                String parteEntera;
                String decimales = null;

                if (separadorEscrito != 0) {
                    // Se acaba de escribir un "." o una ",": calculamos dónde queda el separador decimal
                    String completo = s.toString();
                    String sinSeparador = (completo.substring(0, posicionEscrito)
                            + completo.substring(posicionEscrito + 1)).replace(" €", "").replace("€", "");
                    String cifras = sinSeparador.replaceAll("[^0-9]", "");
                    int cifrasAntes = completo.substring(0, posicionEscrito).replaceAll("[^0-9]", "").length();

                    // Por defecto, la parte entera son las cifras que hay antes del separador
                    int corte = cifrasAntes;
                    boolean aceptado = true;

                    int posicionComa = sinSeparador.indexOf(",");
                    if (posicionComa >= 0) {
                        int cifrasComa = sinSeparador.substring(0, posicionComa).replaceAll("[^0-9]", "").length();

                        // Si la coma anterior tenía justo 3 cifras detrás era de miles y la nueva pasa a ser la decimal
                        // Si no, ignoramos el separador nuevo y dejamos la coma que había
                        if (cifrasAntes - cifrasComa != 3) {
                            corte = cifrasComa;
                            aceptado = false;
                        }
                    }
                    if (aceptado) decimalPorPunto = (separadorEscrito == '.');

                    parteEntera = cifras.substring(0, corte);
                    decimales = cifras.substring(corte);
                } else {
                    // Limpiamos cualquier " €", espacios y puntos previos (los puntos de miles los ponemos nosotros)
                    String textoLimpio = s.toString().replaceAll("[^0-9,]", "");

                    // Si hay varias comas (por ejemplo al pegar), la última es la decimal
                    int posicionComa = textoLimpio.lastIndexOf(",");
                    if (posicionComa >= 0) {
                        parteEntera = textoLimpio.substring(0, posicionComa).replace(",", "");
                        decimales = textoLimpio.substring(posicionComa + 1);
                    } else {
                        parteEntera = textoLimpio;
                        decimalPorPunto = false;
                    }
                }

                // Un punto seguido de 3 cifras es de miles (0.000), no decimal
                if (decimalPorPunto && decimales != null && decimales.length() == 3
                        && !parteEntera.isEmpty() && parteEntera.length() <= 3) {
                    parteEntera = parteEntera + decimales;
                    decimales = null;
                    decimalPorPunto = false;
                }

                if (parteEntera.isEmpty() && decimales == null) {
                    // Si solo queda el " €", vaciamos el campo para que se vea el hint
                    if (s.length() > 0) etCantidad.setText("");
                } else {
                    // Limitamos a 2 decimales
                    if (decimales != null && decimales.length() > 2) {
                        decimales = decimales.substring(0, 2);
                    }

                    // Quitamos ceros a la izquierda y limitamos a 9 cifras
                    parteEntera = parteEntera.replaceFirst("^0+(?=\\d)", "");
                    if (parteEntera.length() > 9) {
                        parteEntera = parteEntera.substring(0, 9);
                    }
                    if (parteEntera.isEmpty()) parteEntera = "0";

                    // Ponemos un punto cada 3 cifras
                    StringBuilder entera = new StringBuilder();
                    for (int i = 0; i < parteEntera.length(); i++) {
                        if (i > 0 && (parteEntera.length() - i) % 3 == 0) {
                            entera.append(".");
                        }
                        entera.append(parteEntera.charAt(i));
                    }

                    // Asegurar que haya un solo símbolo del euro
                    String res = entera + (decimales != null ? "," + decimales : "") + " €";
                    etCantidad.setText(res);

                    // Devolvemos el cursor justo antes del " €"
                    int posicionCursor = Math.max(0, res.length() - 2);
                    etCantidad.setSelection(posicionCursor);
                }

                isUpdating = false;
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isUpdating) return;

                // Guardamos si lo que se acaba de escribir es un punto o una coma
                separadorEscrito = 0;
                if (before == 0 && count == 1) {
                    char escrito = s.charAt(start);
                    if (escrito == '.' || escrito == ',') {
                        separadorEscrito = escrito;
                        posicionEscrito = start;
                    }
                }
            }
        });

        // Nota (permite desplazarse dentro del campo cuando el texto es largo)
        configurarScrollNota();

        // Gestión de imagen y el permiso

        // Enlace de vistas y click del botón de galería
        ivPreviewImagen = findViewById(R.id.ivPreviewImagen_AnadirGasto);
        tvEstadoPermisoImagen = findViewById(R.id.tvEstadoPermisoImagen_AnadirGasto);
        findViewById(R.id.btnSeleccionarImagen_AnadirGasto).setOnClickListener(v -> solicitarPermisoYGaleria());

        // Cámara
        btnHacerFoto = findViewById(R.id.btnHacerFoto_AnadirGasto);

        btnHacerFoto.setOnClickListener(v -> {
            animarPulsacion(v);
            solicitarPermisoYCamara();
        });

        // Botones Ingreso - Gasto

        // Deja "Ingresos" seleccionado en el estado inicial
        seleccionarTipo(Transaccion.Tipo.ingreso);

        btnIngreso.setOnClickListener(v -> {
            animarPulsacion(v);
            seleccionarTipo(Transaccion.Tipo.ingreso);
        });

        btnGasto.setOnClickListener(v -> {
            animarPulsacion(v);
            seleccionarTipo(Transaccion.Tipo.gasto);
        });

        // Fecha
        actualizarTextoFecha();
        findViewById(R.id.cardFecha_AnadirGasto).setOnClickListener(v -> mostrarSelectorFecha());

        // Botón Añadir transacción
        findViewById(R.id.btnAnadirTransaccion_AnadirGasto).setOnClickListener(v -> guardarTransaccion());
    }

    // Solicitar el permiso de imágenes y acceder a la galería
    private void solicitarPermisoYGaleria() {
        String permiso = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permiso) == PackageManager.PERMISSION_GRANTED) {
            selectorGaleriaLauncher.launch("image/*");
        } else if (shouldShowRequestPermissionRationale(permiso)) {
            new AlertDialog.Builder(this)
                    .setTitle("Permiso de galería necesario")
                    .setMessage("GASTITOS necesita acceso a tus imágenes para adjuntar una foto de tu transacción. También puedes guardar la transcción sin imagen ;)")
                    .setPositiveButton("Conceder permiso", (d, w) -> permisoGaleriaLauncher.launch(permiso))
                    .setNegativeButton("Guardar sin foto", (d, w) -> mostrarAvisoPermisoGaleriaDenegado())
                    .show();
        } else {
            permisoGaleriaLauncher.launch(permiso);
        }
    }

    // Explicar el motivo del error
    private void mostrarAvisoPermisoGaleriaDenegado() {
        uriImagen = null;
        ivPreviewImagen.setVisibility(View.GONE);
        tvEstadoPermisoImagen.setText("Permiso de la galería denegado. Puedes activarlo nuevamente en Información de la aplicación > Permisos.");
        tvEstadoPermisoImagen.setVisibility(View.VISIBLE);
    }

    // Solicitar el permiso de cámara y abrir la misma
    private void solicitarPermisoYCamara() {
        String permisoCamara = Manifest.permission.CAMERA;

        if (ContextCompat.checkSelfPermission(this, permisoCamara) == PackageManager.PERMISSION_GRANTED) {
            abrirCamaraConFileProvider();
        } else if (shouldShowRequestPermissionRationale(permisoCamara)) {
            new AlertDialog.Builder(this)
                    .setTitle("Permiso de cámara necesario")
                    .setMessage("GASTITOS necesita acceso de cámara para sacar fotos a la hora de añadir movimientos. También puedes guardar la transacción sin fotos ;)")
                    .setPositiveButton("Conceder permiso", (d, w) -> permisoCamaraLauncher.launch(permisoCamara))
                    .setNegativeButton("Cancelar", (d, w) -> mostrarAvisoPermisoCamaraDenegado())
                    .show();
        } else {
            permisoCamaraLauncher.launch(permisoCamara);
        }
    }

    // Crear el archivo en cache/images y genera su uri segura con FileProvider
    private void abrirCamaraConFileProvider() {
        try {
            File carpetaImg = new File(getCacheDir(), "images");
            if (!carpetaImg.exists() && !carpetaImg.mkdirs()) {
                throw new IOException("No se pudo crear la carpeta de imágenes");
            }

            File archivoFoto = new File(carpetaImg, "foto_" + System.currentTimeMillis() + ".jpg");
            uriFotoCamara = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivoFoto);
            camaraLauncher.launch(uriFotoCamara);
        } catch (Exception e) {
            Log.e(TAG_MULTIMEDIA, "Error al preparar la Uri con FileProvider", e);
            Toast.makeText(this, "No se pudo abrir la cámara.", Toast.LENGTH_SHORT).show();
        }
    }

    // Aviso si se rechaza el permiso a la cámara
    private void mostrarAvisoPermisoCamaraDenegado() {
        tvEstadoPermisoImagen.setText("Permiso de cámara denegado. Puedes activarlo en Información de la aplicación > Permisos.");
        tvEstadoPermisoImagen.setVisibility(View.VISIBLE);
    }

    // Lee el ángulo de rotación EXIF desde el Uri para normalizar fotos de cámara
    private float obtenerGradosExif(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return 0f;
            ExifInterface exif = new ExifInterface(in);
            int orientacion = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            switch (orientacion) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90f;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180f;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270f;
                default:
                    return 0f;
            }
        } catch (Exception e) {
            Log.e(TAG_MULTIMEDIA, "Error al leer orientación EXIF", e);
            return 0f;
        }
    }

    // Redimensiona con inSampleSize, normaliza con Matrix según EXIF y comprime a JPEG en getFilesDir()
    private File procesarYComprimirImagen(Uri uri) {
        int anchoMax = 1024;
        try {
            // Medir sin cargar la img
            BitmapFactory.Options medidasImagen = new BitmapFactory.Options();
            medidasImagen.inJustDecodeBounds = true;

            // Leer las medidas del uri
            try (InputStream streamMedidasImagen = getContentResolver().openInputStream(uri)) {
                if (streamMedidasImagen == null) return null;
                BitmapFactory.decodeStream(streamMedidasImagen, null, medidasImagen);
            }

            int anchoOriginal = medidasImagen.outWidth;
            int altoOriginal = medidasImagen.outHeight;
            if (anchoOriginal <= 0 || altoOriginal <= 0) return null;

            // Calcular por cuánto multiplicar la encogida de la img
            int inSampleSize = 1;
            while ((anchoOriginal / inSampleSize) > anchoMax || (altoOriginal / inSampleSize) > anchoMax) {
                inSampleSize *= 2;
            }

            // Cargar la img reducida en la memoria con Bitmap (img descomprimida en memoria)
            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = inSampleSize;
            Bitmap bitmapReducido;
            try (InputStream streamDecode = getContentResolver().openInputStream(uri)) {
                if (streamDecode == null) return null;
                bitmapReducido = BitmapFactory.decodeStream(streamDecode, null, opciones);
            }

            if (bitmapReducido == null) return null;

            // Aplicar rotación EXIF con Matrix antes de comprimir para evitar giros en la foto
            float grados = obtenerGradosExif(uri);
            if (grados != 0f) {
                Matrix matriz = new Matrix();
                matriz.postRotate(grados);
                Bitmap bitmapRotado = Bitmap.createBitmap(bitmapReducido, 0, 0, bitmapReducido.getWidth(), bitmapReducido.getHeight(), matriz, true);
                if (bitmapRotado != bitmapReducido) {
                    bitmapReducido.recycle();
                    bitmapReducido = bitmapRotado;
                }
            }

            // Preparar la carpeta propia de la app para guardar la copia
            // getFilesDir() = almacenamiento interno exclusivo de la app
            File carpetaSalida = new File(getFilesDir(), "movimientos_img");
            if (!carpetaSalida.exists() && !carpetaSalida.mkdirs()) {
                bitmapReducido.recycle();
                return null;
            }
            File archivoComprimido = new File(carpetaSalida, "img_" + System.currentTimeMillis() + ".jpg");

            // Comprimir y guardar en disco
            try (FileOutputStream out = new FileOutputStream(archivoComprimido)) {
                bitmapReducido.compress(Bitmap.CompressFormat.JPEG, 80, out);
                out.flush();
            }

            // Limpiar memoria y devolver el archivo
            bitmapReducido.recycle();
            return archivoComprimido;
        } catch (Exception e) {
            Log.e(TAG_MULTIMEDIA, "Error al redimensionar o comprimir la imagen", e);
            Toast.makeText(this, "No se pudo procesar la imagen.", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    // Volver a la pantalla principal
    private void irAlMenuPrincipal() {
        // Si no hay ninguna pantalla debajo, abrimos MainActivity para no cerrar la app
        if (isTaskRoot()) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    // Gestionar el ScrollView de "Notas (opcional)" para desplazarnos por la misma
    @SuppressLint("ClickableViewAccessibility")
    private void configurarScrollNota() {
        // Limitamos la altura en píxeles (200dp) para que el texto largo se desplace dentro del campo
        int alturaMaxima = (int) (200 * getResources().getDisplayMetrics().density);
        etNota.setMaxHeight(alturaMaxima);

        etNota.setOnTouchListener((v, event) -> {
            // Mientras haya texto oculto, el ScrollView de fuera no nos quita el gesto
            if (v.canScrollVertically(1) || v.canScrollVertically(-1)) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }

            // Al soltar, devolvemos el control al ScrollView
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
    }

    // Colorear botones "Ingreso" y "Gasto"

    // Colorea solo el botón activo y deja el otro en gris
    private void actualizarColorBotonesTipo(boolean esIngreso) {
        int verdeIngreso = ContextCompat.getColor(this, R.color.ingreso_principal);
        int rojoGasto = ContextCompat.getColor(this, R.color.gasto_principal);
        int grisFondoNoSeleccionado = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest, Color.parseColor("#E6E6E9"));
        int grisApagado = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
        int blanco = Color.WHITE;

        btnIngreso.setSelected(esIngreso);
        btnGasto.setSelected(!esIngreso);

        // Botón Ingreso
        btnIngreso.setBackgroundTintList(ColorStateList.valueOf(esIngreso ? verdeIngreso : grisFondoNoSeleccionado));
        btnIngreso.setTextColor(esIngreso ? blanco : grisApagado);
        btnIngreso.setIconTint(ColorStateList.valueOf(esIngreso ? blanco : grisApagado));

        // Botón Gasto
        btnGasto.setBackgroundTintList(ColorStateList.valueOf(!esIngreso ? rojoGasto : grisFondoNoSeleccionado));
        btnGasto.setTextColor(!esIngreso ? blanco : grisApagado);
        btnGasto.setIconTint(ColorStateList.valueOf(!esIngreso ? blanco : grisApagado));
    }

    // Animación de pulsación
    private void animarPulsacion(View v) {
        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
        ).start();
    }

    // Cambia el tipo seleccionado y actualiza el aspecto de los botones y las categorías
    private void seleccionarTipo(Transaccion.Tipo tipo) {
        tipoSeleccionado = tipo;
        boolean esIngreso = (tipo == Transaccion.Tipo.ingreso);

        btnIngreso.setBackgroundResource(R.drawable.selector_ingreso_anadir_gasto);
        btnGasto.setBackgroundResource(R.drawable.selector_gasto_anadir_gasto);
        actualizarColorBotonesTipo(esIngreso);

        // Las categorías dependen del tipo
        cargarCategorias(Categorias.porTipo(tipo), esIngreso);
    }

    // Rellena el ChipGroup con las categorías, en verde (ingreso) o rojo (gasto)
    private void cargarCategorias(String[] categorias, boolean esIngreso) {
        chipGroupCategoria.removeAllViews();

        ColorStateList fondo = ContextCompat.getColorStateList(this,
                esIngreso ? R.color.chip_fondo_ingreso : R.color.chip_fondo_gasto);
        ColorStateList borde = ColorStateList.valueOf(ContextCompat.getColor(this,
                esIngreso ? R.color.ingreso_principal : R.color.gasto_principal));

        for (String categoria : categorias) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_chip_categoria, chipGroupCategoria, false);
            chip.setId(View.generateViewId());
            chip.setText(categoria);
            chip.setChipBackgroundColor(fondo);
            chip.setChipStrokeColor(borde);
            chipGroupCategoria.addView(chip);
        }
    }

    // Devuelve el texto del chip marcado ("Otros" si no hay ninguno)
    private String obtenerCategoriaSeleccionada() {
        int id = chipGroupCategoria.getCheckedChipId();
        if (id == View.NO_ID) return Categorias.otros;
        Chip chip = chipGroupCategoria.findViewById(id);
        return chip.getText().toString();
    }

    // Muestra la fecha elegida en la tarjeta
    private void actualizarTextoFecha() {
        Calendar hoy = Calendar.getInstance();
        boolean esHoy = hoy.get(Calendar.YEAR) == fechaSeleccionada.get(Calendar.YEAR)
                && hoy.get(Calendar.DAY_OF_YEAR) == fechaSeleccionada.get(Calendar.DAY_OF_YEAR);

        SimpleDateFormat formato = new SimpleDateFormat("d 'de' MMMM yyyy", Locale.forLanguageTag("es-ES"));
        String texto = formato.format(fechaSeleccionada.getTime());
        tvFecha.setText(esHoy ? "Hoy, " + texto : texto);
    }

    private void mostrarSelectorFecha() {
        // Ocultamos el teclado y quitamos el foco de los campos de texto
        View foco = getCurrentFocus();
        if (foco != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(foco.getWindowToken(), 0);
            foco.clearFocus();
        }

        // Evitamos abrir dos selectores si se pulsa varias veces seguidas
        if (getSupportFragmentManager().findFragmentByTag(TAG_SELECTOR_FECHA) != null) return;

        // El selector trabaja en UTC: pasamos la fecha actual como medianoche UTC
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(fechaSeleccionada.get(Calendar.YEAR),
                fechaSeleccionada.get(Calendar.MONTH),
                fechaSeleccionada.get(Calendar.DAY_OF_MONTH));

        MaterialDatePicker<Long> selector = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Selecciona la fecha")
                .setSelection(utc.getTimeInMillis())
                .build();

        selector.addOnPositiveButtonClickListener(seleccion -> {
            Calendar elegida = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            elegida.setTimeInMillis(seleccion);

            // Cambiamos solo día/mes/año; la hora se mantiene
            fechaSeleccionada.set(elegida.get(Calendar.YEAR),
                    elegida.get(Calendar.MONTH),
                    elegida.get(Calendar.DAY_OF_MONTH));
            actualizarTextoFecha();
        });

        selector.show(getSupportFragmentManager(), TAG_SELECTOR_FECHA);
    }

    // Poner formato al texto. Devuelve null si el texto no es un número válido
    private Double parsearImporte(String texto) {
        // Quitamos los puntos de miles antes de cambiar la coma por punto
        String limpio = texto.replace("€", "").replace(" ", "").replace(".", "").replace(",", ".").trim();
        if (limpio.isEmpty()) return null;
        try {
            double valor = Double.parseDouble(limpio);

            // Que no supere los 2 decimales
            return Math.round(valor * 100.0) / 100.0;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void guardarTransaccion() {
        // Validar la cantidad indicada
        Double importe = parsearImporte(etCantidad.getText().toString());
        if (importe == null) {
            Toast.makeText(this, "Introduce una cantidad válida.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (importe <= 0) {
            Toast.makeText(this, "La cantidad debe ser mayor que 0", Toast.LENGTH_SHORT).show();
            return;
        }

        // Recoger el resto de campos del formulario
        String categoria = obtenerCategoriaSeleccionada();
        String titulo = etTitulo.getText().toString().trim();

        // Si el usuario no indica ningún título, se le pone el de la categoría
        if (titulo.isEmpty()) titulo = categoria;
        String nota = etNota.getText().toString().trim();

        // Convertir uriImagen a String si existe, o null si no hay foto
        String rutaImagen = (uriImagen != null) ? uriImagen.toString() : null;

        // Buscar el ID de la categoría en la tabla CATEGORIA y guardarla en TRANSACCION
        Transaccion transaccion = new Transaccion(tipoSeleccionado, importe, titulo, categoria, nota, rutaImagen, fechaSeleccionada.getTimeInMillis());

        if (gestor.guardar(transaccion)) {
            Toast.makeText(this, "Transacción guardada", Toast.LENGTH_SHORT).show();
            irAlMenuPrincipal();
        } else {
            Toast.makeText(this, "No se pudo guardar la transacción", Toast.LENGTH_SHORT).show();
        }
    }
}
