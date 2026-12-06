package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.getNowDate;
import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.icu.util.Calendar;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RentMagDataAdapter;
import com.example.house_mag.pojo.vo.RentMagDataVO;
import com.example.house_mag.sql.DatabaseHelper;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class RentMagData extends AppCompatActivity {

    DatabaseHelper dbHelper = new DatabaseHelper(this);
    List<RentMagDataVO> list = new ArrayList<>();
    ListView lvShowRentData;
    TextView tvDate;
    String nowDate;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租金信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        TextView tvAllRent = findViewById(R.id.tv_rent_mag_data_all_rent);
        tvDate = findViewById(R.id.tv_rent_mag_data_date);
        Button btnSelectDate = findViewById(R.id.btnSelectDate);
        lvShowRentData = findViewById(R.id.lv_show_rent_data_by_date);

        tvAllRent.setText("总收入：¥" + getAllRent());
        btnSelectDate.setOnClickListener(v -> showYearMonthPicker());

        nowDate = getNowDate();
        tvDate.setText(monthTranslation(nowDate));
        list = getListRentDataByDate(nowDate);
        RentMagDataAdapter adapter = new RentMagDataAdapter(this, list);
        lvShowRentData.setAdapter(adapter);
    }

    private void showYearMonthPicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePicker = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
            nowDate = String.format(Locale.getDefault(),
                    "%04d-%02d", selectedYear, selectedMonth + 1);

            list = getListRentDataByDate(nowDate);
            tvDate.setText(monthTranslation(nowDate));
            RentMagDataAdapter adapter = new RentMagDataAdapter(this, list);
            lvShowRentData.setAdapter(adapter);
        }, year, month, day);
        
        datePicker.show();
    }

    @SuppressLint("Range")
    private Double getAllRent(){
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String query = "SELECT \n" +
                "    SUM(CASE WHEN is_charge = 1 THEN total_cost ELSE 0 END) AS charged_total,\n" +
                "    SUM(CASE WHEN is_charge = 0 THEN total_cost ELSE 0 END) AS uncharged_total\n" +
                "FROM room_w_e_tax;";

        @SuppressLint("Recycle") Cursor cursor = db.rawQuery(query, null);
        double chargedTotal = 0.0;
        double unchargedTotal = 0.0;
        if (cursor.moveToFirst()) {
            chargedTotal = cursor.getDouble(cursor.getColumnIndex("charged_total"));
            unchargedTotal = cursor.getDouble(cursor.getColumnIndex("uncharged_total"));
        }
        db.close();
        return chargedTotal + unchargedTotal;
    }

    private List<RentMagDataVO> getListRentDataByDate(String date){
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        List<RentMagDataVO> list = new ArrayList<>();

        String query = "SELECT  rt.room_tax_id, rt.room_id, r.room_name, rt.rent, water_price, electricity_price, total_cost, settlement, is_charge FROM room r, room_w_e_tax rt\n" +
                "WHERE rt.room_id = r.room_id and strftime('%Y-%m', rt.settlement) = ? order by room_name;";
        @SuppressLint("Recycle") Cursor cursor = db.rawQuery(query, new String[]{date});
        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String roomTaxId = cursor.getString(cursor.getColumnIndex("room_tax_id"));
                @SuppressLint("Range") String roomId = cursor.getString(cursor.getColumnIndex("room_id"));
                @SuppressLint("Range") String roomName = cursor.getString(cursor.getColumnIndex("room_name"));
                @SuppressLint("Range") double rent = cursor.getDouble(cursor.getColumnIndex("rent"));
                @SuppressLint("Range") double waterPrice = cursor.getDouble(cursor.getColumnIndex("water_price"));
                @SuppressLint("Range") double electricityPrice = cursor.getDouble(cursor.getColumnIndex("electricity_price"));
                @SuppressLint("Range") double totalCost = cursor.getDouble(cursor.getColumnIndex("total_cost"));
                @SuppressLint("Range") Date settlement = Date.valueOf(cursor.getString(cursor.getColumnIndex("settlement")));
                @SuppressLint("Range") int isCharge = cursor.getInt(cursor.getColumnIndex("is_charge"));
                RentMagDataVO rentMagDataVO = new RentMagDataVO(roomTaxId, roomId, roomName, rent,
                        waterPrice, electricityPrice, totalCost, settlement, isCharge);
                list.add(rentMagDataVO);
            }while (cursor.moveToNext());
        }

        db.close();
        return list;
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