package com.example.house_mag.utils;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

public class SqlUtil {

    // 查询操作
    public static boolean queryIdRepeat(SQLiteDatabase db, String table, String id){
        String selection = null;

        switch (table){
            case "house": {
                selection = "house_id = ?";
                break;
            }
            case "room": {
                selection = "room_id = ?";
                break;
            }
            case "tenant": {
                selection = "tenant_id = ?";
                break;
            }
            case "w_e_tax": {
                selection = "tax_id = ?";
                break;
            }
            case "room_w_e_tax": {
                selection = "room_tax_id = ?";
                break;
            }
        }

        @SuppressLint("Recycle") Cursor cursor = db.query(table, null,
                selection, new String[]{id}, null, null, null);
        boolean b = cursor.moveToFirst();
        cursor.close();
        return b;
    }
}
