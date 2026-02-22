package com.example.registropedidosapp;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.registropedidosapp.ApiService;
import com.example.registropedidosapp.DatabaseHelper;
import com.example.registropedidosapp.PedidoAdapter;
import com.example.registropedidosapp.PedidoDTO;
import com.example.registropedidosapp.R;

import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import android.content.Intent;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;

public class ListaPedidosActivity extends AppCompatActivity {

    private RecyclerView rvPedidos;
    private PedidoAdapter adapter;
    private List<PedidoDTO> listaPedidos;
    private DatabaseHelper dbHelper;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_pedidos);


        rvPedidos = findViewById(R.id.rvPedidos);
        Button btnSincronizar = findViewById(R.id.btnSincronizar);
        dbHelper = new DatabaseHelper(this);
        rvPedidos.setLayoutManager(new LinearLayoutManager(this));

        // Configurar Retrofit con tu URL de Render
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://servidor-pedidos-oggm.onrender.com/") // Asegúrate del "/" al final
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ApiService.class);


        cargarPedidosDeSQLite();

        // Botón Sincronizar
        btnSincronizar.setOnClickListener(v -> sincronizarConServidor());
        Button btnExportar = findViewById(R.id.btnExportarCSV);
        btnExportar.setOnClickListener(v -> exportarCSV());
    }

    private void cargarPedidosDeSQLite() {
        listaPedidos = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Consultamos todos los pedidos
        Cursor cursor = db.rawQuery("SELECT * FROM " + DatabaseHelper.TABLE_PEDIDOS + " ORDER BY id DESC", null);

        if (cursor.moveToFirst()) {
            do {
                // Mapeo d el cursor al objeto DTO
                PedidoDTO p = new PedidoDTO(
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_CLIENTE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_TELEFONO)),
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DIRECCION)),
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DETALLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_PAGO)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_LATITUD)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_LONGITUD)),
                        cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FOTO))
                );
                // gurdado del ID local y el Estado para la UI
                p.setIdLocal(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID)));
                p.setEstado(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ESTADO)));
                p.setFecha(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FECHA)));
                listaPedidos.add(p);
            } while (cursor.moveToNext());
        }
        cursor.close();

        adapter = new PedidoAdapter(listaPedidos);
        rvPedidos.setAdapter(adapter);
    }

    private void sincronizarConServidor() {
        // Recuperar Token del Login
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        String token = "Bearer " + prefs.getString("token", "");

        int pendientes = 0;

        for (PedidoDTO pedido : listaPedidos) {
            if (pedido.getEstado().equals("Pendiente de sincronización")) {
                pendientes++;
                enviarPedidoIndividual(token, pedido);
            }
        }

        if (pendientes == 0) {
            Toast.makeText(this, "No hay pedidos pendientes", Toast.LENGTH_SHORT).show();
        }
    }

    private void enviarPedidoIndividual(String token, PedidoDTO pedido) {
        apiService.enviarPedido(token, pedido).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    actualizarEstadoBaseDatos(pedido.getIdLocal(), "Sincronizado", null);
                } else {
                    actualizarEstadoBaseDatos(pedido.getIdLocal(), "Error", "Error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                actualizarEstadoBaseDatos(pedido.getIdLocal(), "Error", t.getMessage());
            }
        });
    }

    private void actualizarEstadoBaseDatos(int id, String nuevoEstado, String errorMsj) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_ESTADO, nuevoEstado);
        if (errorMsj != null) values.put(DatabaseHelper.COLUMN_MSJ_ERROR, errorMsj);

        db.update(DatabaseHelper.TABLE_PEDIDOS, values, "id = ?", new String[]{String.valueOf(id)});

        // Refrescar la pantalla para que el profesor vea el cambio de color/estado
        runOnUiThread(this::cargarPedidosDeSQLite);
    }
    private void exportarCSV() {

        StringBuilder csvContent = new StringBuilder();

        csvContent.append("ID,Cliente,Telefono,Direccion,Detalle,Pago,Latitud,Longitud,Fecha,Estado\n");


        for (PedidoDTO p : listaPedidos) {
            csvContent.append(p.getIdLocal()).append(",")
                    .append(p.getNombre_cliente()).append(",")
                    .append(p.getTelefono()).append(",")
                    .append(p.getDireccion()).append(",")
                    .append(p.getDetalle()).append(",")
                    .append(p.getTipo_pago()).append(",")
                    .append(p.getLatitud()).append(",")
                    .append(p.getLongitud()).append(",")
                    .append(p.getFecha()).append(",")
                    .append(p.getEstado()).append("\n");
        }

        try {

            File carpetaCache = new File(getCacheDir(), "reportes");
            if (!carpetaCache.exists()) carpetaCache.mkdirs();

            File archivoCsv = new File(carpetaCache, "pedidos_local.csv");
            FileOutputStream out = new FileOutputStream(archivoCsv);
            out.write(csvContent.toString().getBytes());
            out.close();


            android.net.Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivoCsv);

            Intent intentShare = new Intent(Intent.ACTION_SEND);
            intentShare.setType("text/csv");
            intentShare.putExtra(Intent.EXTRA_SUBJECT, "Exportación de Pedidos");
            intentShare.putExtra(Intent.EXTRA_STREAM, uri);
            intentShare.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(intentShare, "Descargar CSV vía..."));

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al generar CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}