package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.pojo.WETax;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class RentAdd extends AppCompatActivity {

    String lastDate = "";
    String taxId = "";
    Double waterPrice = 0.0;
    Double electricityPrice = 0.0;

    private final List<WETax> weList = new ArrayList<>();
    private TextView tvWESelected;
    private TextView tvWEHint;
    private int selectedIndex = -1;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_add);

        Objects.requireNonNull(getSupportActionBar()).setTitle("添加租金流水");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        DatabaseHelper dbHelper = new DatabaseHelper(RentAdd.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        tvWESelected = findViewById(R.id.tv_w_e_selected);
        tvWEHint = findViewById(R.id.tv_w_e_hint);
        findViewById(R.id.card_w_e_choose).setOnClickListener(v -> showPriceDialog());

        Intent intent = getIntent();
        String roomId = intent.getStringExtra("roomId");
        Double rent = intent.getDoubleExtra("rent", 0.0);

        EditText etWater = findViewById(R.id.et_water);
        EditText etElectricity = findViewById(R.id.et_electricity);
        EditText etWaterLast = findViewById(R.id.et_water_last);
        EditText etElectricityLast = findViewById(R.id.et_electricity_last);
        Button button = findViewById(R.id.bu_rent_set);

        Cursor cursor = db.query("room_w_e_tax", null, "room_id = ?",
                new String[]{roomId}, null, null, "settlement desc");

        if (cursor.moveToFirst()) {
            try{
                @SuppressLint("Range") int waterLast = cursor.getInt(cursor.getColumnIndex("water"));
                @SuppressLint("Range") int electricityLast = cursor.getInt(cursor.getColumnIndex("electricity"));
                @SuppressLint("Range") java.sql.Date settlement = java.sql.Date.valueOf(cursor.getString(cursor.getColumnIndex("settlement")));
                etWaterLast.setText("" + waterLast);
                etElectricityLast.setText("" + electricityLast);
                lastDate = settlement.toString();
            } catch (Exception e) {
                Log.e("weError", e.toString());
            }
        }
        else {
            Toast.makeText(this, "没有历史数据，请填写历史数据", Toast.LENGTH_SHORT).show();
        }

        button.setOnClickListener(view -> {
            // 判断填写条件
            if(!Objects.equals(etWater.getText().toString(), "") &&
                    !Objects.equals(etElectricity.getText().toString(), "") &&
                    !Objects.equals(etWaterLast.getText().toString(), "") &&
                    !Objects.equals(etElectricityLast.getText().toString(), "")){
                if(waterPrice != 0.0 && electricityPrice != 0.0){
                    String roomTaxId = UUID.randomUUID().toString();
                    String waterStr = etWater.getText().toString();
                    String electricityStr = etElectricity.getText().toString();
                    String waterLastStr = etWaterLast.getText().toString();
                    String electricityLastStr = etElectricityLast.getText().toString();
                    int water = Integer.parseInt(waterStr);
                    int electricity = Integer.parseInt(electricityStr);
                    int waterLast = Integer.parseInt(waterLastStr);
                    int electricityLast = Integer.parseInt(electricityLastStr);
                    int waterUser = water - waterLast;
                    int electricityUser = electricity - electricityLast;

                    if(water - waterLast >= 0 && electricity - electricityLast >= 0) {
                        double waterPr = Math.floor((waterUser * waterPrice) * 10) / 10;
                        double electricityPr = Math.floor((electricityPrice * electricityUser) * 10) / 10;
                        double totalCost = waterPr + electricityPr + rent;
                        totalCost = Math.floor(totalCost * 10) / 10;

                        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        String settlement = dateFormat.format(new Date());

                        if(Objects.equals(lastDate, "") || compareDate(settlement)){
                            db.execSQL("INSERT INTO room_w_e_tax(room_tax_id, room_id, tax_id, rent" +
                                            ", water_last, electricity_last\n" +
                                            ", water, electricity, water_price, electricity_price\n" +
                                            ", total_cost, settlement, is_charge) \n" +
                                            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?);",
                                    new Object[]{roomTaxId, roomId, taxId, rent, waterLast, electricityLast
                                            , water, electricity, waterPr, electricityPr
                                            , totalCost, settlement, 0});
                            this.finish();
                        }
                        else {
                            Toast.makeText(this, "当前月份已经记过帐了！", Toast.LENGTH_SHORT).show();
                        }
                    }
                    else {
                        Toast.makeText(this, "当前水电不能小于历史水电！", Toast.LENGTH_SHORT).show();
                    }
                }
                else {
                    Toast.makeText(this, "没有水电单位，请先填写水电单位！", Toast.LENGTH_SHORT).show();
                }
            }
            else {
                Toast.makeText(this, "填写不能有空！", Toast.LENGTH_SHORT).show();
            }
        });

        cursor.close();
    }

    private boolean compareDate(String currentDate) {
        // 提取年份和月份并转换为整数
        int currentYear = Integer.parseInt(currentDate.substring(0, 4));
        int currentMonth = Integer.parseInt(currentDate.substring(5, 7));
        int lastYear = Integer.parseInt(lastDate.substring(0, 4));
        int lastMonth = Integer.parseInt(lastDate.substring(5, 7));

        // 比较
        if (currentYear > lastYear) {
            return true;
        } else if (currentYear == lastYear) {
            return currentMonth > lastMonth;
        } else {
            return false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从「水电设置」回来或首次进入时，重新读取单价列表
        loadWeList();
    }

    /** 读取全部水电单价方案；没有方案时给出引导。 */
    private void loadWeList() {
        weList.clear();
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("w_e_tax", null, null, null, null, null, "water_tax")) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range") String taxId = cursor.getString(cursor.getColumnIndex("tax_id"));
                @SuppressLint("Range") Double waterTax = cursor.getDouble(cursor.getColumnIndex("water_tax"));
                @SuppressLint("Range") String waterUnit = cursor.getString(cursor.getColumnIndex("water_unit"));
                @SuppressLint("Range") Double electricityTax = cursor.getDouble(cursor.getColumnIndex("electricity_tax"));
                @SuppressLint("Range") String electricityUnit = cursor.getString(cursor.getColumnIndex("electricity_unit"));
                weList.add(new WETax(taxId, waterTax, waterUnit, electricityTax, electricityUnit));
            }
        } finally {
            db.close();
        }

        if (weList.isEmpty()) {
            taxId = "";
            waterPrice = 0.0;
            electricityPrice = 0.0;
            selectedIndex = -1;
            tvWESelected.setText("还没有水电单价");
            tvWEHint.setText("点击去「水电设置」添加一条");
            return;
        }
        if (selectedIndex < 0 || selectedIndex >= weList.size()) {
            selectedIndex = 0;
        }
        applySelection(selectedIndex);
    }

    private void applySelection(int index) {
        WETax item = weList.get(index);
        taxId = item.getTaxId();
        waterPrice = item.getWaterTax();
        electricityPrice = item.getElectricityTax();

        tvWESelected.setText(String.format(Locale.getDefault(),
                "水 %s 元/%s · 电 %s 元/%s",
                money(item.getWaterTax()), unit(item.getWaterUnit()),
                money(item.getElectricityTax()), unit(item.getElectricityUnit())));
        tvWEHint.setText("本期水电费按这条单价计算");
    }

    private String money(Double value) {
        return String.format(Locale.getDefault(), "%,.2f", value == null ? 0.0 : value);
    }

    private String unit(String value) {
        return value == null || value.trim().isEmpty() ? "单位" : value;
    }

    private void showPriceDialog() {
        if (weList.isEmpty()) {
            startActivity(new Intent(this, TaxSet.class));
            return;
        }
        String[] items = new String[weList.size()];
        for (int i = 0; i < weList.size(); i++) {
            WETax item = weList.get(i);
            items[i] = String.format(Locale.getDefault(), "水 %s 元/%s · 电 %s 元/%s",
                    money(item.getWaterTax()), unit(item.getWaterUnit()),
                    money(item.getElectricityTax()), unit(item.getElectricityUnit()));
        }

        new AlertDialog.Builder(this)
                .setTitle("选择水电单价")
                .setSingleChoiceItems(items, selectedIndex, (dialog, which) -> {
                    selectedIndex = which;
                    applySelection(which);
                    dialog.dismiss();
                })
                .setNeutralButton("水电设置", (dialog, which) ->
                        startActivity(new Intent(this, TaxSet.class)))
                .setNegativeButton("取消", null)
                .show();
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