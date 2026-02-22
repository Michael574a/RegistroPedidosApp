package com.example.registropedidosapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;


public class DetallePedidoActivity extends AppCompatActivity {
    // Definimos las variables de clase
    private MapView mapa;
    private Polyline trazadoRuta;
    private boolean rastreando = false;
    private long tiempoInicio = 0L;
    private Handler handlerCronometro = new Handler();
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_detalle_pedido);


        String nombre = getIntent().getStringExtra("nombre");
        String tel = getIntent().getStringExtra("telefono");
        String dir = getIntent().getStringExtra("direccion");
        String det = getIntent().getStringExtra("detalle");
        String pago = getIntent().getStringExtra("pago");
        String fecha = getIntent().getStringExtra("fecha");
        String rutaFoto = getIntent().getStringExtra("foto");
        double lat = getIntent().getDoubleExtra("latitud", 0);
        double lon = getIntent().getDoubleExtra("longitud", 0);


        TextView tvNombre = findViewById(R.id.detCliente);
        TextView tvTel = findViewById(R.id.detTelefono);
        TextView tvDir = findViewById(R.id.detDireccion);
        TextView tvDet = findViewById(R.id.detDetalle);
        TextView tvPago = findViewById(R.id.detPago);
        TextView tvFecha = findViewById(R.id.detFecha);
        TextView tvGps = findViewById(R.id.detGps);
        ImageView ivFoto = findViewById(R.id.ivDetalleFoto);

        //  Asignar valores de texto
        tvNombre.setText("Cliente: " + nombre);
        tvTel.setText("Teléfono: " + tel);
        tvDir.setText("Dirección: " + dir);
        tvDet.setText("Detalle: " + det);
        tvPago.setText("Método de Pago: " + pago);
        tvFecha.setText("Fecha: " + (fecha != null ? fecha : "N/A"));
        tvGps.setText("Coordenadas: " + lat + ", " + lon);


        mapa = findViewById(R.id.mapaDetalle);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(17.0);

        // MARCADOR DEL PEDIDO
        if (lat != 0 && lon != 0) {
            GeoPoint puntoPedido = new GeoPoint(lat, lon);
            mapa.getController().setCenter(puntoPedido);

            Marker marker = new Marker(mapa);
            marker.setPosition(puntoPedido);
            marker.setTitle("Punto de Entrega");
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mapa.getOverlays().add(marker); // Agregamos el marcador
        }

        // Manejo de la RUTA
        trazadoRuta = new Polyline();
        trazadoRuta.getOutlinePaint().setColor(Color.BLUE);
        trazadoRuta.getOutlinePaint().setStrokeWidth(10f);
        mapa.getOverlays().add(trazadoRuta); // Agregamos la capa de la ruta


        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        Button btnIniciar = findViewById(R.id.btnIniciarRuta);
        Button btnDetener = findViewById(R.id.btnDetenerRuta);

        btnIniciar.setOnClickListener(v -> {
            rastreando = true;
            tiempoInicio = System.currentTimeMillis();
            btnIniciar.setVisibility(View.GONE);
            btnDetener.setVisibility(View.VISIBLE);
            iniciarRastreoGps();
            handlerCronometro.postDelayed(runnableCronometro, 0);
        });

        btnDetener.setOnClickListener(v -> {
            rastreando = false;
            btnDetener.setVisibility(View.GONE);
            btnIniciar.setVisibility(View.VISIBLE);
            btnIniciar.setText("Reiniciar Ruta");
            if (fusedLocationClient != null && locationCallback != null) {
                fusedLocationClient.removeLocationUpdates(locationCallback);
            }
            handlerCronometro.removeCallbacks(runnableCronometro);
        });

        // Cargar foto si esq existe
        if (rutaFoto != null && !rutaFoto.isEmpty()) {
            File imgFile = new File(rutaFoto);
            if (imgFile.exists()) {
                Bitmap myBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                ivFoto.setImageBitmap(myBitmap);
            }
        }
    }

    private void iniciarRastreoGps() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull com.google.android.gms.location.LocationResult locationResult) {
                if (!rastreando) return;
                for (android.location.Location location : locationResult.getLocations()) {
                    GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
                    trazadoRuta.addPoint(point); // Agrega punto a la ruta azul
                    mapa.getController().animateTo(point); // Sigue al vendedor
                    mapa.invalidate(); // Refresca para mostrar el marcador Y la línea
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        }
    }

    private Runnable runnableCronometro = new Runnable() {
        @Override
        public void run() {
            long millis = System.currentTimeMillis() - tiempoInicio;
            int segundos = (int) (millis / 1000);
            int minutos = segundos / 60;
            segundos = segundos % 60;
            TextView tvCronometro = findViewById(R.id.tvCronometro);
            tvCronometro.setText(String.format("%02d:%02d", minutos, segundos));
            handlerCronometro.postDelayed(this, 1000);
        }
    };
}