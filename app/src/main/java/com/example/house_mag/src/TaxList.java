package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.TaxListCustomAdapter;
import com.example.house_mag.pojo.WETax;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TaxList extends AppCompatActivity {

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tax_list);

        Objects.requireNonNull(getSupportActionBar()).setTitle("水电管理");

        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Button bu_add_tax = findViewById(R.id.bu_add_tax);

        bu_add_tax.setOnClickListener(view -> {
            Intent intent = new Intent(TaxList.this, TaxSet.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        ListView lv_tax_list = findViewById(R.id.lv_tax_list);

        // SQL
        dbHelper = new DatabaseHelper(TaxList.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String table = "w_e_tax";
        // 获取数据
        Cursor cursor = db.query(table, null, null, null, null, null, null);

        List<WETax> items = new ArrayList<>();

        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String taxId = cursor.getString(cursor.getColumnIndex("tax_id"));
                @SuppressLint("Range") Double waterTax = cursor.getDouble(cursor.getColumnIndex("water_tax"));
                @SuppressLint("Range") String waterUnit = cursor.getString(cursor.getColumnIndex("water_unit"));
                @SuppressLint("Range") Double electricityTax = cursor.getDouble(cursor.getColumnIndex("electricity_tax"));
                @SuppressLint("Range") String electricityUnit = cursor.getString(cursor.getColumnIndex("electricity_unit"));

                WETax weTax = new WETax(taxId, waterTax, waterUnit, electricityTax, electricityUnit);
                items.add(weTax);
            } while (cursor.moveToNext());
        } else {
            Toast.makeText(this, "没有数据", Toast.LENGTH_SHORT).show();
        }

        // 创建适配器并设置
        TaxListCustomAdapter adapter = new TaxListCustomAdapter(this, items);
        lv_tax_list.setAdapter(adapter);

        db.close();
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