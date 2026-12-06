package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.getNowDate;
import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.pojo.vo.TaxVO;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.utils.YearMonthPickerDialog;

import java.util.Locale;
import java.util.Objects;

public class TaxMagData extends AppCompatActivity {

    DatabaseHelper dbHelper = new DatabaseHelper(this);
    TextView tvTaxMagDataAll;
    TextView tvTaxMagData;
    TextView tvTaxMagDataMonthLabel;
    Button btnSelectDateTax;
    String nowDate;
    int year;
    int month;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tax_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("水电信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvTaxMagDataAll = findViewById(R.id.tv_tax_mag_data_all);
        tvTaxMagData = findViewById(R.id.tv_tax_mag_data_month);
        tvTaxMagDataMonthLabel = findViewById(R.id.tv_tax_mag_data_month_label);
        btnSelectDateTax = findViewById(R.id.btnSelectDateTax);

        nowDate = getNowDate();
        year = Integer.parseInt(nowDate.substring(0, 4));
        month = Integer.parseInt(nowDate.substring(5, 7));

        btnSelectDateTax.setOnClickListener(v ->
                YearMonthPickerDialog.show(this, year, month, (y, m) -> {
                    year = y;
                    month = m;
                    nowDate = String.format(Locale.getDefault(), "%04d-%02d", y, m);
                    bindMonth();
                }));

        TaxVO all = getAllTaxData();
        tvTaxMagDataAll.setText("水 " + all.getWater() + " 吨 · 电 " + all.getElectricity() + " 度");

        bindMonth();
    }

    /** 从其他页面返回时重新统计用量。 */
    @Override
    protected void onResume() {
        super.onResume();
        if (tvTaxMagData != null) {
            TaxVO all = getAllTaxData();
            tvTaxMagDataAll.setText("水 " + all.getWater() + " 吨 · 电 " + all.getElectricity() + " 度");
            bindMonth();
        }
    }

    /** 刷新选中月份的水电用量。 */
    private void bindMonth() {
        TaxVO monthData = getMonthTaxData(nowDate);
        tvTaxMagDataMonthLabel.setText(monthTranslation(nowDate));
        tvTaxMagData.setText("水 " + monthData.getWater() + " 吨 · 电 " + monthData.getElectricity() + " 度");
    }

    @SuppressLint("Range")
    private TaxVO getAllTaxData() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String query = "SELECT \n" +
                "  SUM(water - water_last) AS total_water_usage,\n" +
                "  SUM(electricity - electricity_last) AS total_electricity_usage\n" +
                "FROM room_w_e_tax;";

        int totalWaterUsage = 0;
        int totalElectricityUsage = 0;
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor.moveToFirst()) {
                totalWaterUsage = cursor.getInt(cursor.getColumnIndex("total_water_usage"));
                totalElectricityUsage = cursor.getInt(cursor.getColumnIndex("total_electricity_usage"));
            }
        } finally {
            db.close();
        }

        return new TaxVO(totalWaterUsage, totalElectricityUsage);
    }

    @SuppressLint("Range")
    private TaxVO getMonthTaxData(String date) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String query = "SELECT\n" +
                "  SUM(water - water_last) AS total_water_usage,\n" +
                "  SUM(electricity - electricity_last) AS total_electricity_usage\n" +
                "FROM room_w_e_tax\n" +
                "WHERE strftime('%Y-%m', room_w_e_tax.settlement) = ?;";

        int totalWaterUsage = 0;
        int totalElectricityUsage = 0;
        try (Cursor cursor = db.rawQuery(query, new String[]{date})) {
            if (cursor.moveToFirst()) {
                totalWaterUsage = cursor.getInt(cursor.getColumnIndex("total_water_usage"));
                totalElectricityUsage = cursor.getInt(cursor.getColumnIndex("total_electricity_usage"));
            }
        } finally {
            db.close();
        }

        return new TaxVO(totalWaterUsage, totalElectricityUsage);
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
