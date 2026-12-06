package com.example.house_mag.ui.house;

import android.annotation.SuppressLint;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Objects;
import java.util.UUID;

public class AddHouse extends AppCompatActivity {

    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.add_house);

        Objects.requireNonNull(getSupportActionBar()).setTitle("添加房产");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Button button = findViewById(R.id.bu_next);
        EditText etAddHouseName = findViewById(R.id.et_add_house_name);
        EditText etAddFloor = findViewById(R.id.et_add_floor);
        EditText etAddFloorRoom = findViewById(R.id.et_add_floor_room);

        button.setOnClickListener(view -> {
            DatabaseHelper dbHelper = new DatabaseHelper(AddHouse.this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            String addHouseName = etAddHouseName.getText().toString();
            String addFloor = etAddFloor.getText().toString();
            String addFloorRoom = etAddFloorRoom.getText().toString();

            if(!Objects.equals(addHouseName, "") &&
                    !Objects.equals(addFloor, "") &&
                    !Objects.equals(addFloorRoom, "")){

                int floorNum = Integer.parseInt(addFloor);
                int roomNum = Integer.parseInt(addFloorRoom);
                String houseId = UUID.randomUUID().toString();

                db.beginTransaction();
                try {
                    // 执行插入操作
                    db.execSQL("INSERT INTO house (house_id, house_name, room_number) VALUES (?, ?, ?)",
                            new Object[]{houseId, addHouseName, floorNum * roomNum});

                    for (int floor = 1; floor <= floorNum; floor++) {
                        for (int room = 1; room <= roomNum; room++) {
                            @SuppressLint("DefaultLocale") String roomNumber = String.format("%d%02d", floor, room);
                            String roomId = UUID.randomUUID().toString();

                            // 插入操作
                            db.execSQL("INSERT INTO room (room_id, room_name, rent) VALUES (?, ?, ?)",
                                    new Object[]{roomId, roomNumber, null});

                            db.execSQL("INSERT INTO house_and_room (house_id, room_id) VALUES (?, ?)",
                                    new Object[]{houseId, roomId});
                        }
                    }

                    db.setTransactionSuccessful(); // 标记事务成功
                    Toast.makeText(AddHouse.this, "添加房产成功", Toast.LENGTH_SHORT).show();
                }
                catch (Exception e) {
                    Toast.makeText(AddHouse.this, "添加失败", Toast.LENGTH_SHORT).show();
                }
                finally {
                    db.endTransaction(); // 结束事务
                    db.close();
                    handler.postDelayed(this::finish, 300);
                }
            }
            else {
                Toast.makeText(this, "填写不能有空！", Toast.LENGTH_SHORT).show();
            }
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