package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.TenantListCustomAdapter;
import com.example.house_mag.pojo.House;
import com.example.house_mag.pojo.Room;
import com.example.house_mag.pojo.Tenant;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TenantMagData extends AppCompatActivity {

    DatabaseHelper dbHelper = new DatabaseHelper(this);
    TextView tvHouseRoom;
    ListView list;
    Button buSelectSearch;
    String houseId;
    String houseName;
    String roomId;
    String roomName;
    String[] houseItems;
    String[] houseIdItems;
    String[] roomItems;
    String[] roomIdItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvHouseRoom = findViewById(R.id.tv_tenant_mag_data_house_room);
        list = findViewById(R.id.lv_tenant_mag_data);
        buSelectSearch = findViewById(R.id.bu_tenant_mag_data_select_search);
        init();
    }

    @SuppressLint("SetTextI18n")
    private void init(){
        buSelectSearch.setOnClickListener(view -> {
            selectHouse();
            if(!Objects.equals(houseName, null) && !Objects.equals(roomName, null)){
                tvHouseRoom.setText("房产：" + houseName + "\n" + "房间：" + roomName);
                // 查找全部租客
                List<Tenant> tenantList = selectTenantMagDataList();
                // 添加适配器
                TenantListCustomAdapter adapter = new TenantListCustomAdapter(this, tenantList);
                list.setAdapter(adapter);
            }
        });
    }

    // 选择房产
    private void selectHouse(){
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        Cursor cursor = db.query("house", null, null, null, null, null, null);

        List<House> listHouse = new ArrayList<>();
        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String houseId = cursor.getString(cursor.getColumnIndex("house_id"));
                @SuppressLint("Range") String houseName = cursor.getString(cursor.getColumnIndex("house_name"));
                @SuppressLint("Range") int roomNumber = cursor.getInt(cursor.getColumnIndex("room_number"));
                House house = new House(houseId, houseName, roomNumber);
                listHouse.add(house);
            }while (cursor.moveToNext());

            int len = listHouse.size();
            houseIdItems = new String[len];
            houseItems = new String[len];
            for (int i = 0; i < len; ++i){
                houseIdItems[i] = listHouse.get(i).getHouseId();
                houseItems[i] = listHouse.get(i).getHouseName();
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("请选择房产")
                    .setItems(houseItems, (dialog, which) -> {
                        houseName = houseItems[which];
                        houseId = houseIdItems[which];
                        selectRoom();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        }
        else {
            Toast.makeText(this, "没有房产数据！", Toast.LENGTH_SHORT).show();
        }

        db.close();
    }

    // 选择房间
    private void selectRoom(){
        SQLiteDatabase db = dbHelper.getWritableDatabase();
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

            int len = items.size();
            roomIdItems = new String[len];
            roomItems = new String[len];
            for (int i = 0; i < len; ++i){
                roomIdItems[i] = items.get(i).getRoomId();
                roomItems[i] = items.get(i).getRoomName();
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("请选择房间")
                    .setItems(roomItems, (dialog, which) -> {
                        roomName = roomItems[which];
                        roomId = roomIdItems[which];
                    })
                    .setNegativeButton("取消", null)
                    .show();
        }
        else {
            Toast.makeText(this, "没有房间数据！", Toast.LENGTH_SHORT).show();
        }
        db.close();
    }

    private List<Tenant> selectTenantMagDataList(){
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        List<Tenant> tenantList = new ArrayList<>();

        String sql = "SELECT t.tenant_id, t.tenant_name, t.tenant_sex " +
                "FROM room_t_group rt, tenant t " +
                "WHERE room_id = ? and rt.tenant_id = t.tenant_id ORDER BY rt.come_date DESC;";
        Cursor cursor = db.rawQuery(sql, new String[]{roomId});
        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String tenantId = cursor.getString(cursor.getColumnIndex("tenant_id"));
                @SuppressLint("Range") String tenantName = cursor.getString(cursor.getColumnIndex("tenant_name"));
                @SuppressLint("Range") String tenantSex = cursor.getString(cursor.getColumnIndex("tenant_sex"));
                Tenant tenant = new Tenant(tenantId, tenantName, tenantSex);
                tenantList.add(tenant);
            } while (cursor.moveToNext());
        } else {
            Toast.makeText(this, "暂无租客", Toast.LENGTH_SHORT).show();
        }
        db.close();
        return tenantList;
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