package com.example.registropedidosapp;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Date;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class FormularioPedidoActivity extends AppCompatActivity {
    private TextView tvGps;
    private EditText etNombre, etTelefono, etDireccion, etDetalle;
    private RadioGroup rgPago;
    private ImageView ivFoto;
    private DatabaseHelper dbHelper;
    private double latitudActual = 0, longitudActual = 0;
    private String pathFoto = "";
    private ApiService apiService;
    private MapView mapa;


    private final ActivityResultLauncher<ScanOptions> qrLauncher = registerForActivityResult(
            new ScanContract(), result -> {
                if(result.getContents() != null) {
                    parsearDatosQR(result.getContents());
                }
            });

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    Bitmap imageBitmap = (Bitmap) extras.get("data");
                    ivFoto.setImageBitmap(imageBitmap);
                    ivFoto.setVisibility(View.VISIBLE);
                    pathFoto = guardarImagenEnAlmacenamiento(imageBitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_formulario_pedido);


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Inicializar Vistas
        tvGps = findViewById(R.id.tvGps);
        etNombre = findViewById(R.id.etNombre);
        etTelefono = findViewById(R.id.etTelefono);
        etDireccion = findViewById(R.id.etDireccion);
        etDetalle = findViewById(R.id.etDetalle);
        rgPago = findViewById(R.id.rgPago);
        ivFoto = findViewById(R.id.ivFoto);

        // Inicializar Mapa
        mapa = findViewById(R.id.map);
        if (mapa != null) {
            mapa.setTileSource(TileSourceFactory.MAPNIK);
            mapa.setMultiTouchControls(true);
            mapa.getController().setZoom(15.0);
        }

        //  Inicializar DB
        dbHelper = new DatabaseHelper(this);
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://servidor-pedidos-oggm.onrender.com")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ApiService.class);


        findViewById(R.id.btnLeerQR).setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setPrompt("Escanee el QR del cliente");
            qrLauncher.launch(options);
        });

        findViewById(R.id.btnTomarFoto).setOnClickListener(v -> verificarPermisosCamara());
        findViewById(R.id.btnGuardarPedido).setOnClickListener(v -> guardarEnLocal());


        verificarUbicacionActiva();
        obtenerUbicacion();
    }

    private void obtenerUbicacion() {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(this);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }

        client.getLastLocation().addOnSuccessListener(location -> {
            if (location != null && mapa != null) {
                latitudActual = location.getLatitude();
                longitudActual = location.getLongitude();
                tvGps.setText("GPS: " + latitudActual + ", " + longitudActual);

                GeoPoint startPoint = new GeoPoint(latitudActual, longitudActual);
                mapa.getController().setCenter(startPoint);

                // Agregar marcador
                mapa.getOverlays().clear(); // Limpiar marcadores viejos
                Marker marker = new Marker(mapa);
                marker.setPosition(startPoint);
                marker.setTitle("Ubicación actual");
                mapa.getOverlays().add(marker);
                mapa.invalidate(); // Refrescar mapa
            }
        });
    }



    private String guardarImagenEnAlmacenamiento(Bitmap bitmap) {
        String nombreFoto = "foto_" + System.currentTimeMillis() + ".jpg";
        File directorio = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File archivoFoto = new File(directorio, nombreFoto);
        try (FileOutputStream fos = new FileOutputStream(archivoFoto)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
            return archivoFoto.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
            return "";
        }
    }

    private void verificarPermisosCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 200);
        } else {
            abrirCamara();
        }
    }

    private void abrirCamara() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraLauncher.launch(intent);
    }

    private void verificarUbicacionActiva() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            new AlertDialog.Builder(this)
                    .setTitle("Ubicación desactivada")
                    .setMessage("Por favor activa el GPS")
                    .setPositiveButton("Activar", (d, w) -> startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .show();
        }
    }

    private void parsearDatosQR(String contenido) {
        try {
            // Separamos por el caracter "|"
            String[] partes = contenido.split("\\|");

            // Bloque 1: Nombre y Teléfono
            String bloquePrincipal = partes[0];
            if (bloquePrincipal.contains("CLIENTE") && bloquePrincipal.contains("TEL")) {
                // Extraer Nombre: texto entre "CLIENTE"
                String nombre = bloquePrincipal.substring(bloquePrincipal.indexOf("CLIENTE") + 7, bloquePrincipal.indexOf("TEL")).trim();
                // Extraer Teléfono: texto después de "TEL"
                String tel = bloquePrincipal.substring(bloquePrincipal.indexOf("TEL") + 3).trim();

                etNombre.setText(nombre);
                etTelefono.setText(tel);
            }

            //Extraer Dirección
            if (partes.length > 1 && partes[1].contains("DIR=")) {
                String dir = partes[1].replace("DIR=", "").trim();
                etDireccion.setText(dir);
            }

            Toast.makeText(this, "✅ Datos cargados desde QR", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {

            Toast.makeText(this, "❌ Formato de QR no reconocido", Toast.LENGTH_LONG).show();
            etNombre.setText("Error en QR");
        }
    }
    private void guardarEnLocal() {
        // Validar que el RadioGroup tenga algo seleccionado
        int selectedId = rgPago.getCheckedRadioButtonId();
        if (selectedId == -1) {
            Toast.makeText(this, "⚠️ Por favor, seleccione un método de pago", Toast.LENGTH_SHORT).show();
            return;
        }

        //  Obtener el texto del RadioButton seleccionado
        RadioButton rbSeleccionado = findViewById(selectedId);
        String metodoPago = rbSeleccionado.getText().toString();

        // Preparar los datos para la DB
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(DatabaseHelper.COLUMN_CLIENTE, etNombre.getText().toString().trim());
        values.put(DatabaseHelper.COLUMN_TELEFONO, etTelefono.getText().toString().trim());
        values.put(DatabaseHelper.COLUMN_DIRECCION, etDireccion.getText().toString().trim());
        values.put(DatabaseHelper.COLUMN_DETALLE, etDetalle.getText().toString().trim());
        values.put(DatabaseHelper.COLUMN_PAGO, metodoPago);
        values.put(DatabaseHelper.COLUMN_LATITUD, latitudActual);
        values.put(DatabaseHelper.COLUMN_LONGITUD, longitudActual);
        values.put(DatabaseHelper.COLUMN_FOTO, pathFoto); // La ruta que generamos con la cámara
        values.put(DatabaseHelper.COLUMN_ESTADO, "Pendiente de sincronización");

        String fechaActual = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new java.util.Date());
        values.put(DatabaseHelper.COLUMN_FECHA, fechaActual);

        long resultado = db.insert(DatabaseHelper.TABLE_PEDIDOS, null, values);

        if (resultado != -1) {
            Toast.makeText(this, "💾 Pedido guardado en el teléfono", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "❌ Error al guardar en base de datos", Toast.LENGTH_SHORT).show();
        }
    }
}