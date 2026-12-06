package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RentListCustomAdapter;
import com.example.house_mag.pojo.Rent;
import com.example.house_mag.sql.DatabaseHelper;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public class RentPage extends AppCompatActivity {

    private String roomId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_page);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租金流水");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Intent intent = getIntent();
        roomId = intent.getStringExtra("roomId");
        Double rent = intent.getDoubleExtra("rent", 0.0);

        Button button = findViewById(R.id.bu_goto_add_rent);
        button.setOnClickListener(view -> {
            Intent intent1 = new Intent(RentPage.this, RentAdd.class);
            intent1.putExtra("roomId", roomId);
            intent1.putExtra("rent", rent);
            this.startActivity(intent1);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        ListView listView = findViewById(R.id.lv_room_rent_flo);

        DatabaseHelper dbHelper = new DatabaseHelper(RentPage.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        List<Rent> list = new ArrayList<>();

        if (!Objects.equals(roomId, null)){
            try {
                Cursor cursor = db.query("room_w_e_tax", null, "room_id = ?",
                        new String[]{roomId}, null, null, "settlement desc");
                if (cursor.moveToFirst()) {
                    do {
                        @SuppressLint("Range") String roomTaxId = cursor.getString(cursor.getColumnIndex("room_tax_id"));
                        @SuppressLint("Range") Double totalCost = cursor.getDouble(cursor.getColumnIndex("total_cost"));
                        @SuppressLint("Range") Date settlement = Date.valueOf(cursor.getString(cursor.getColumnIndex("settlement")));
                        @SuppressLint("Range") int isCharge = cursor.getInt(cursor.getColumnIndex("is_charge"));
                        Rent rent = new Rent();
                        rent.setRoomTaxId(roomTaxId);
                        rent.setTotalCost(totalCost);
                        rent.setSettlement(settlement);
                        rent.setIsCharge(isCharge);
                        list.add(rent);
                    }while (cursor.moveToNext());
                }
                cursor.close();
            } finally {
                db.close();
            }
        }

        RentListCustomAdapter adapter = new RentListCustomAdapter(this, list);
        listView.setAdapter(adapter);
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