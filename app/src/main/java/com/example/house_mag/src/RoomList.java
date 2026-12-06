package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RoomListCustomAdapter;
import com.example.house_mag.pojo.Room;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class RoomList extends AppCompatActivity {

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.room_list);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房间列表");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        Intent intent = getIntent();
        String houseId = intent.getStringExtra("houseId");
        String houseName = intent.getStringExtra("houseName");
        int roomNumber = intent.getIntExtra("roomNumber", 0);

        dbHelper = new DatabaseHelper(RoomList.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor house = db.query("house", null, "house_id = ?", new String[]{houseId}, null, null, null);
        if(house.moveToFirst()){
            @SuppressLint("Range") String houseName1 = house.getString(house.getColumnIndex("house_name"));
            houseName = houseName1;
        }

        TextView tvRoomList = findViewById(R.id.tv_room_list);
        String str = houseName;
        tvRoomList.setText(str);

        String finalHouseName = houseName;
        tvRoomList.setOnClickListener(view -> {
            Intent intent1 = new Intent(RoomList.this, HouseSet.class);
            intent1.putExtra("houseId", houseId);
            intent1.putExtra("houseName", finalHouseName);
            RoomList.this.startActivity(intent1);
        });

        ListView lv_room_list = findViewById(R.id.lv_room_list);
        String sql = "SELECT room.room_id, room.room_name, room.rent " +
                "FROM room, house_and_room " +
                "where house_and_room.house_id = ? and house_and_room.room_id = room.room_id " +
                "order by room_name;";
        Cursor cursor = db.rawQuery(sql, new String[]{houseId});

        List<Room> items = new ArrayList<>();

        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String roomId = cursor.getString(cursor.getColumnIndex("room_id"));
                @SuppressLint("Range") String roomName = cursor.getString(cursor.getColumnIndex("room_name"));
                @SuppressLint("Range") Double rent = cursor.getDouble(cursor.getColumnIndex("rent"));
                Room room = new Room(roomId, roomName, rent);
                items.add(room);
            } while (cursor.moveToNext());
        } else {
            Toast.makeText(this, "没有数据", Toast.LENGTH_SHORT).show();
        }

        // 创建适配器并设置
        RoomListCustomAdapter adapter = new RoomListCustomAdapter(this, items);
        lv_room_list.setAdapter(adapter);

        db.close();
        house.close();
        cursor.close();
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