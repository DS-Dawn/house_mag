package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.getNowDate;
import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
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
import com.example.house_mag.utils.YearMonthPickerDialog;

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
    TextView tvAllRent;
    TextView tvSummary;
    String nowDate;
    int year;
    int month;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租金信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvAllRent = findViewById(R.id.tv_rent_mag_data_all_rent);
        tvDate = findViewById(R.id.tv_rent_mag_data_date);
        tvSummary = findViewById(R.id.tv_rent_mag_data_summary);
        Button btnSelectDate = findViewById(R.id.btnSelectDate);
        lvShowRentData = findViewById(R.id.lv_show_rent_data_by_date);

        nowDate = getNowDate();
        year = Integer.parseInt(nowDate.substring(0, 4));
        month = Integer.parseInt(nowDate.substring(5, 7));

        // 只需要年月，用自定义的年月选择器，比原来的日期弹窗少一步
        btnSelectDate.setOnClickListener(v -> YearMonthPickerDialog.show(this, year, month, (y, m) -> {
            year = y;
            month = m;
            nowDate = String.format(Locale.getDefault(), "%04d-%02d", y, m);
            bindMonth();
        }));

        bindMonth();
    }

    /** 从账单详情返回后重新统计，避免已收/待收金额还是旧值。 */
    @Override
    protected void onResume() {
        super.onResume();
        if (tvAllRent != null) {
            bindMonth();
        }
    }

    /** 刷新选中月份的概览与列表。 */
    private void bindMonth() {
        tvDate.setText(monthTranslation(nowDate));

        double[] summary = getMonthSummary(nowDate);
        double total = summary[0];
        double charged = summary[1];
        double pending = summary[2];
        int count = (int) summary[3];

        tvAllRent.setText("¥" + money(total));
        tvSummary.setText("已收 " + money(charged)
                + "  ·  待收 " + money(pending)
                + "  ·  共 " + count + " 笔\n累计收入 " + money(getAllRent()));

        list = getListRentDataByDate(nowDate);
        RentMagDataAdapter adapter = new RentMagDataAdapter(this, list);
        lvShowRentData.setAdapter(adapter);
    }

    private String money(double value) {
        return String.format(Locale.getDefault(), "%,.2f", value);
    }

    /** [合计, 已收, 待收, 笔数] */
    @SuppressLint("Range")
    private double[] getMonthSummary(String date) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String query = "SELECT \n" +
                "  SUM(total_cost) AS total,\n" +
                "  SUM(CASE WHEN is_charge = 1 THEN total_cost ELSE 0 END) AS charged,\n" +
                "  SUM(CASE WHEN is_charge = 0 THEN total_cost ELSE 0 END) AS pending,\n" +
                "  COUNT(*) AS cnt\n" +
                "FROM room_w_e_tax WHERE strftime('%Y-%m', settlement) = ?;";
        double[] result = new double[]{0, 0, 0, 0};
        try (Cursor cursor = db.rawQuery(query, new String[]{date})) {
            if (cursor.moveToFirst()) {
                result[0] = cursor.getDouble(cursor.getColumnIndex("total"));
                result[1] = cursor.getDouble(cursor.getColumnIndex("charged"));
                result[2] = cursor.getDouble(cursor.getColumnIndex("pending"));
                result[3] = cursor.getInt(cursor.getColumnIndex("cnt"));
            }
        } finally {
            db.close();
        }
        return result;
    }

    @SuppressLint("Range")
    private Double getAllRent() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String query = "SELECT SUM(total_cost) AS total FROM room_w_e_tax;";
        double total = 0.0;
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(cursor.getColumnIndex("total"));
            }
        } finally {
            db.close();
        }
        return total;
    }

    private List<RentMagDataVO> getListRentDataByDate(String date) {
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
            } while (cursor.moveToNext());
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
