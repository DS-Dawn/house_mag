package com.example.house_mag.src;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;


import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Objects;

public class RoomSet extends AppCompatActivity {

    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.room_set);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房间信息管理");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        DatabaseHelper dbHelper = new DatabaseHelper(RoomSet.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Intent intent = getIntent();
        String roomId = intent.getStringExtra("roomId");
        String roomNamePr = intent.getStringExtra("roomName");
        double rentPr = intent.getDoubleExtra("rent", 0.0);

        EditText etRoomNameSet = findViewById(R.id.et_room_name_set);
        EditText etRoomRentSet = findViewById(R.id.et_room_rent_set);
        Button button = findViewById(R.id.bu_room_set);

        etRoomNameSet.setText(roomNamePr);
        etRoomRentSet.setText(String.valueOf(rentPr));

        button.setOnClickListener(view -> {
            String roomName = etRoomNameSet.getText().toString();
            double rent = Double.parseDouble(etRoomRentSet.getText().toString());

            System.out.println("roomName:" + roomName + "  rent" + rent);

            try {
                String sql = "UPDATE room SET room_name = ?, rent = ? WHERE room_id = ?;";
                SQLiteStatement statement = db.compileStatement(sql);

                statement.bindString(1, roomName);
                statement.bindDouble(2, rent);
                statement.bindString(3, roomId);

                statement.execute();
                statement.close();
            } catch (Exception e) {
                Log.e("Database_Error", "更新数据失败: " + e.getMessage());
                Toast.makeText(this, "更新房间信息失败", Toast.LENGTH_SHORT).show();
            } finally {
                if (db != null && db.isOpen()) {
                    db.close();
                }
            }

            // 显示操作成功的提示
            Toast.makeText(RoomSet.this, "修改成功", Toast.LENGTH_SHORT).show();

            // 延迟3秒后返回上一个页面
            // 返回上一个页面
            handler.postDelayed(this::finish, 1500); // 3000毫秒 = 3秒
        });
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