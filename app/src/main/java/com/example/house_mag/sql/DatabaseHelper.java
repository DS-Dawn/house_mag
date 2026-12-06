package com.example.house_mag.sql;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "my_house_database.db";
    public static final int DATABASE_VERSION = 1;
//    public static final String BACKUP_PATH = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath();


    // 表创建语句
    private static final String CREATE_TABLE_HOUSE = "CREATE TABLE house (" +
            "house_id TEXT PRIMARY KEY, " +
            "house_name TEXT UNIQUE, " +
            "room_number INTEGER);";

    private static final String CREATE_TABLE_ROOM = "CREATE TABLE room (" +
            "room_id TEXT PRIMARY KEY, " +
            "room_name TEXT NOT NULL, " +
            "rent REAL);";

    private static final String CREATE_TABLE_HOUSE_AND_ROOM = "CREATE TABLE house_and_room (" +
            "house_id TEXT, " +
            "room_id TEXT, " +
            "PRIMARY KEY (house_id, room_id)" +
            ");";

    private static final String CREATE_TABLE_TENANT = "CREATE TABLE tenant (" +
            "tenant_id TEXT PRIMARY KEY, " +
            "tenant_id_card TEXT UNIQUE, " +
            "tenant_name TEXT NOT NULL, " +
            "tenant_sex TEXT, " +
            "tenant_phone TEXT, " +
            "tenant_id_card_img_front TEXT, " +
            "tenant_id_card_img_back TEXT);";

    private static final String CREATE_TABLE_ROOM_T_GROUP = "CREATE TABLE room_t_group (" +
            "room_id TEXT, " +
            "tenant_id TEXT, " +
            "come_date TEXT NOT NULL, " +
            "is_leave INTEGER DEFAULT 0, " +
            "leave_date TEXT DEFAULT NULL, " +
            "PRIMARY KEY (room_id, tenant_id));";

    private static final String CREATE_TABLE_W_E_TAX = "CREATE TABLE w_e_tax (" +
            "tax_id TEXT PRIMARY KEY, " +
            "water_tax REAL NOT NULL, " +
            "water_unit TEXT NOT NULL, " +
            "electricity_tax REAL NOT NULL, " +
            "electricity_unit TEXT NOT NULL);";

    private static final String CREATE_TABLE_ROOM_W_E_TAX = "CREATE TABLE room_w_e_tax (" +
            "room_tax_id TEXT PRIMARY KEY, " +
            "room_id TEXT not null," +
            "tax_id TEXT not null," +
            "rent REAL not null, " +
            "water_last INTEGER not null," +
            "electricity_last INTEGER not null," +
            "water INTEGER not null," +
            "electricity INTEGER not null," +
            "water_price REAL not null," +
            "electricity_price REAL not null, " +
            "total_cost REAL not null," +
            "settlement TEXT not null," +
            "is_charge INTEGER DEFAULT 0);";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_HOUSE);
        db.execSQL(CREATE_TABLE_ROOM);
        db.execSQL(CREATE_TABLE_HOUSE_AND_ROOM);
        db.execSQL(CREATE_TABLE_TENANT);
        db.execSQL(CREATE_TABLE_ROOM_T_GROUP);
        db.execSQL(CREATE_TABLE_W_E_TAX);
        db.execSQL(CREATE_TABLE_ROOM_W_E_TAX);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 在这里处理数据库版本升级
        db.execSQL("DROP TABLE IF EXISTS house");
        db.execSQL("DROP TABLE IF EXISTS room");
        db.execSQL("DROP TABLE IF EXISTS house_and_room");
        db.execSQL("DROP TABLE IF EXISTS tenant");
        db.execSQL("DROP TABLE IF EXISTS room_t_group");
        db.execSQL("DROP TABLE IF EXISTS w_e_tax");
        db.execSQL("DROP TABLE IF EXISTS room_w_e_tax");
        onCreate(db);
    }

    public static void exportDatabase(Context context) {
        try {
            File dbFile = context.getDatabasePath(DATABASE_NAME);

            File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            File backupFile = new File(storageDir, DATABASE_NAME);

            if (!backupFile.exists()) {
                backupFile.createNewFile();
            }

            FileInputStream fis = new FileInputStream(dbFile);
            FileOutputStream fos = new FileOutputStream(backupFile);

            byte[] buffer = new byte[1024];
            int length;

            while ((length = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }

            fis.close();
            fos.close();

            Log.d("DatabaseHelper", "Database exported to " + backupFile.getAbsolutePath());
        } catch (IOException e) {
            e.printStackTrace();
            Log.e("DatabaseHelper", "Error exporting database: " + e.getMessage());
        }
    }
}
