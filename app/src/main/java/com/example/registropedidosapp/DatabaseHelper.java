package com.example.registropedidosapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "Pedidos.db";
    private static final int DATABASE_VERSION = 1;

    // Nombre de la tabla y columnas
    public static final String TABLE_PEDIDOS = "pedidos";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_CLIENTE = "nombre_cliente";
    public static final String COLUMN_TELEFONO = "telefono";
    public static final String COLUMN_DIRECCION = "direccion";
    public static final String COLUMN_DETALLE = "detalle";
    public static final String COLUMN_PAGO = "tipo_pago";
    public static final String COLUMN_FOTO = "foto_path";
    public static final String COLUMN_LATITUD = "latitud";
    public static final String COLUMN_LONGITUD = "longitud";
    public static final String COLUMN_FECHA = "fecha_hora";

    public static final String COLUMN_ESTADO = "estado";
    public static final String COLUMN_MSJ_ERROR = "mensaje_error";

    public static final String TABLE_RUTA = "ruta_seguimiento";
    public static final String COL_RUTA_LAT = "latitud";
    public static final String COL_RUTA_LON = "longitud";
    public static final String COL_RUTA_TIEMPO = "timestamp";


    private static final String TABLE_CREATE =
            "CREATE TABLE " + TABLE_PEDIDOS + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_CLIENTE + " TEXT, " +
                    COLUMN_TELEFONO + " TEXT, " +
                    COLUMN_DIRECCION + " TEXT, " +
                    COLUMN_DETALLE + " TEXT, " +
                    COLUMN_PAGO + " TEXT, " +
                    COLUMN_FOTO + " TEXT, " +
                    COLUMN_LATITUD + " REAL, " +
                    COLUMN_LONGITUD + " REAL, " +
                    COLUMN_FECHA + " DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    COLUMN_ESTADO + " TEXT DEFAULT 'Pendiente de sincronización', " +
    COLUMN_MSJ_ERROR + " TEXT);";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(TABLE_CREATE);
        // En el onCreate del DatabaseHelper:
        String createRutaTable = "CREATE TABLE " + TABLE_RUTA + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_RUTA_LAT + " DOUBLE, " +
                COL_RUTA_LON + " DOUBLE, " +
                COL_RUTA_TIEMPO + " DATETIME DEFAULT CURRENT_TIMESTAMP)";
        db.execSQL(createRutaTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PEDIDOS);
        onCreate(db);
    }

}