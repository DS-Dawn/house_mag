package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Objects;

public class HouseSet extends AppCompatActivity {

    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.house_set);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房间设置");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        DatabaseHelper dbHelper = new DatabaseHelper(HouseSet.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Intent intent = getIntent();
        String houseId = intent.getStringExtra("houseId");
        String houseNameLast = intent.getStringExtra("houseName");

        EditText etHouseNameSet = findViewById(R.id.et_house_name_set);
        Button buHouseSet = findViewById(R.id.bu_house_set);
        Button buHouseDel = findViewById(R.id.bu_house_del);

        etHouseNameSet.setText(houseNameLast);

        buHouseSet.setOnClickListener(view -> {
            String houseName = etHouseNameSet.getText().toString();

            try {
                String sql = "UPDATE house SET house_name = ? WHERE house_id = ?;";
                SQLiteStatement statement = db.compileStatement(sql);

                statement.bindString(1, houseName);
                statement.bindString(2, houseId);

                statement.execute();
                statement.close();
            } catch (Exception e) {
                Log.e("Database_Error", "更新数据失败: " + e.getMessage());
                Toast.makeText(this, "更新房产信息失败", Toast.LENGTH_SHORT).show();
            } finally {
                if (db != null && db.isOpen()) {
                    db.close();
                }
            }

            Toast.makeText(HouseSet.this, "修改成功", Toast.LENGTH_SHORT).show();
            // 返回上一个页面
            handler.postDelayed(this::finish, 300);
        });

        buHouseDel.setOnClickListener(view -> {
            showConfirmationDialog(houseId);
        });
    }

    // 删除弹窗确认
    private void showConfirmationDialog(String houseId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

        builder.setPositiveButton("确定", (dialog, which) -> performAction(houseId));
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // 执行删除操作
    private void performAction(String houseId) {
        DatabaseHelper dbHelper = new DatabaseHelper(HouseSet.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();

        try {
            Cursor cursor = db.query("house_and_room", null, "house_id = ?", new String[]{houseId}, null, null, null);
            if (cursor.moveToFirst()) {
                do{
                    // 删除房间
                    @SuppressLint("Range") String roomId = cursor.getString(cursor.getColumnIndex("room_id"));

                    // 删除关联租户信息
                    String table = "room_t_group";
                    String whereClause = "room_id = ?";
                    db.delete(table, whereClause, new String[]{roomId});

                    // 删除租客记录
                    table = "room_w_e_tax";
                    whereClause = "room_id = ?";
                    db.delete(table, whereClause, new String[]{roomId});

                    // 删除房间
                    table = "room";
                    whereClause = "room_id = ?";
                    db.delete(table, whereClause, new String[]{roomId});
                }while (cursor.moveToNext());
            }

            // 删除关联
            String table = "house_and_room";
            String whereClause = "house_id = ?";
            db.delete(table, whereClause, new String[]{houseId});

            // 删除关联
            table = "house";
            whereClause = "house_id = ?";
            db.delete(table, whereClause, new String[]{houseId});

            db.setTransactionSuccessful(); // 标记事务成功
        } finally {
            db.endTransaction(); // 结束事务
            db.close();
            finish();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // 返回按钮的 ID
            finish(); // 关闭当前 Activity，返回上一页
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}