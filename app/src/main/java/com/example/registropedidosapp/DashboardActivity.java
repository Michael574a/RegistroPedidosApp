package com.example.registropedidosapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class DashboardActivity extends AppCompatActivity {

    private TextView tvTotal, tvSincronizados, tvPendientes;
    private MapView mapa;
    private DatabaseHelper dbHelper;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_dashboard);

        dbHelper = new DatabaseHelper(this);


        tvTotal = findViewById(R.id.tvTotal);
        tvSincronizados = findViewById(R.id.tvSincronizados);
        tvPendientes = findViewById(R.id.tvPendientes);
        mapa = findViewById(R.id.mapaGlobal);

        //Mapa
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(6.0);
        mapa.getController().setCenter(new GeoPoint(-2.15, -79.9)); // Centro por defecto

        // Botones
        findViewById(R.id.btnIrFormulario).setOnClickListener(v ->
                startActivity(new Intent(this, FormularioPedidoActivity.class)));

        findViewById(R.id.btnIrLista).setOnClickListener(v ->
                startActivity(new Intent(this, ListaPedidosActivity.class)));

        // Retrofit
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://servidor-pedidos-oggm.onrender.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ApiService.class);

        actualizarContadores();
        cargarMarcadoresServidor();
    }

    private void actualizarContadores() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Total
        Cursor c1 = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_PEDIDOS, null);
        c1.moveToFirst();
        tvTotal.setText(String.valueOf(c1.getInt(0)));
        c1.close();

        // Sincronizados
        Cursor c2 = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_PEDIDOS + " WHERE " + DatabaseHelper.COLUMN_ESTADO + " = 'Sincronizado'", null);
        c2.moveToFirst();
        tvSincronizados.setText(String.valueOf(c2.getInt(0)));
        c2.close();

        // Pendientes
        Cursor c3 = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_PEDIDOS + " WHERE " + DatabaseHelper.COLUMN_ESTADO + " LIKE 'Pendiente%'", null);
        c3.moveToFirst();
        tvPendientes.setText(String.valueOf(c3.getInt(0)));
        c3.close();
    }

    private void cargarMarcadoresServidor() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        String token = "Bearer " + prefs.getString("token", "");

        apiService.obtenerPedidos(token).enqueue(new Callback<List<PedidoDTO>>() {
            @Override
            public void onResponse(Call<List<PedidoDTO>> call, Response<List<PedidoDTO>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (PedidoDTO pedido : response.body()) {
                        if (pedido.getLatitud() != 0) {
                            Marker m = new Marker(mapa);
                            m.setPosition(new GeoPoint(pedido.getLatitud(), pedido.getLongitud()));
                            m.setTitle(pedido.getNombre_cliente() + ": " + pedido.getDetalle());
                            mapa.getOverlays().add(m);
                        }
                    }
                    mapa.invalidate();
                }
            }

            @Override
            public void onFailure(Call<List<PedidoDTO>> call, Throwable t) {
                Toast.makeText(DashboardActivity.this, "Error al cargar mapa: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarContadores();
    }
}