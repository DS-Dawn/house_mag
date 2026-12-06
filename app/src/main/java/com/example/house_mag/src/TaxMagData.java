package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.icu.util.Calendar;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RentMagDataAdapter;
import com.example.house_mag.pojo.vo.TaxVO;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Locale;
import java.util.Objects;

public class TaxMagData extends AppCompatActivity {

    DatabaseHelper dbHelper = new DatabaseHelper(this);
    TextView tvTaxMagDataAll;
    TextView tvTaxMagData;
    Button btnSelectDateTax;
    String nowDate;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.tax_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("水电信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvTaxMagDataAll = findViewById(R.id.tv_tax_mag_data_all);
        tvTaxMagData = findViewById(R.id.tv_tax_mag_data_month);
        btnSelectDateTax = findViewById(R.id.btnSelectDateTax);

        btnSelectDateTax.setOnClickListener(v -> showYearMonthPicker());

        TaxVO taxVO = getAllTaxData();
        tvTaxMagDataAll.setText("总使用水：" + taxVO.getWater() + "吨\n总使用电：" + taxVO.getElectricity() + "度");
    }

    private void showYearMonthPicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        @SuppressLint("SetTextI18n") DatePickerDialog datePicker = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
            nowDate = String.format(Locale.getDefault(),
                    "%04d-%02d", selectedYear, selectedMonth + 1);

            String dateStr = monthTranslation(nowDate);
            TaxVO taxVO = getMonthTaxData(nowDate);
            tvTaxMagData.setText(dateStr + "\n总使用水：" + taxVO.getWater() + "吨\n总使用电：" + taxVO.getElectricity() + "度");
        }, year, month, day);

        datePicker.show();
    }

    @SuppressLint("Range")
    private TaxVO getAllTaxData(){
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String query = "SELECT \n" +
                "  SUM(water - water_last) AS total_water_usage,\n" +
                "  SUM(electricity - electricity_last) AS total_electricity_usage\n" +
                "FROM room_w_e_tax;";

        @SuppressLint("Recycle") Cursor cursor = db.rawQuery(query, null);
        int totalWaterUsage = 0;
        int totalElectricityUsage = 0;
        if (cursor.moveToFirst()) {
            totalWaterUsage = cursor.getInt(cursor.getColumnIndex("total_water_usage"));
            totalElectricityUsage = cursor.getInt(cursor.getColumnIndex("total_electricity_usage"));
        }
        db.close();

        TaxVO t = new TaxVO(totalWaterUsage, totalElectricityUsage);
        return t;
    }

    @SuppressLint("Range")
    private TaxVO getMonthTaxData(String date){
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String query = "SELECT\n" +
                "  SUM(water - water_last) AS total_water_usage,\n" +
                "  SUM(electricity - electricity_last) AS total_electricity_usage\n" +
                "FROM room_w_e_tax\n" +
                "WHERE strftime('%Y-%m', room_w_e_tax.settlement) = ?;";

        @SuppressLint("Recycle") Cursor cursor = db.rawQuery(query, new String[]{date});
        int totalWaterUsage = 0;
        int totalElectricityUsage = 0;
        if (cursor.moveToFirst()) {
            totalWaterUsage = cursor.getInt(cursor.getColumnIndex("total_water_usage"));
            totalElectricityUsage = cursor.getInt(cursor.getColumnIndex("total_electricity_usage"));
        }
        db.close();

        TaxVO t = new TaxVO(totalWaterUsage, totalElectricityUsage);
        return t;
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