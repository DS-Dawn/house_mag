package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.getNowDate;
import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RentMagDataAdapter;
import com.example.house_mag.pojo.vo.RentMagDataVO;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.utils.YearMonthPickerDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 房租数据。
 *
 * <p>顶部是选中月份的收入概览，列表第一项是「年度统计」卡片：
 * 当年合计、已收 / 待收、12 个月柱状图，点年份可以换一年的统计。</p>
 */
public class RentMagData extends AppCompatActivity {

    private static final int BAR_AREA_DP = 54;
    private static final int BAR_MAX_DP = 44;

    DatabaseHelper dbHelper = new DatabaseHelper(this);
    List<RentMagDataVO> list = new ArrayList<>();
    ListView lvShowRentData;
    TextView tvDate;
    TextView tvAllRent;
    TextView tvSummary;
    String nowDate;
    int year;
    int month;

    private TextView tvYearPick;
    private TextView tvYearTotal;
    private TextView tvYearSummary;
    private TextView tvEmpty;
    private LinearLayout llYearBars;
    private LinearLayout llYearMonths;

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

        // 年度统计做成列表头，滑账单时会一起滚走，不占固定高度
        View header = getLayoutInflater().inflate(R.layout.view_rent_mag_year_stats,
                lvShowRentData, false);
        lvShowRentData.addHeaderView(header, null, false);
        tvYearPick = header.findViewById(R.id.tv_rent_year_pick);
        tvYearTotal = header.findViewById(R.id.tv_rent_year_total);
        tvYearSummary = header.findViewById(R.id.tv_rent_year_summary);
        llYearBars = header.findViewById(R.id.ll_rent_year_bars);
        llYearMonths = header.findViewById(R.id.ll_rent_year_months);
        tvEmpty = header.findViewById(R.id.tv_rent_mag_data_empty);
        tvYearPick.setOnClickListener(v -> pickYear());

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

    /** 刷新选中月份的概览、年度统计与列表。 */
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

        bindYear();

        list = getListRentDataByDate(nowDate);
        RentMagDataAdapter adapter = new RentMagDataAdapter(this, list);
        lvShowRentData.setAdapter(adapter);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ================================================================== 年度统计
    /** 按年汇总 12 个月，并把柱状图画出来。 */
    private void bindYear() {
        double[] totals = new double[12];
        double[] charged = new double[12];
        int[] counts = new int[12];

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String sql = "SELECT CAST(strftime('%m', settlement) AS INTEGER) AS m, " +
                "  SUM(total_cost) AS total, " +
                "  SUM(CASE WHEN is_charge = 1 THEN total_cost ELSE 0 END) AS paid, " +
                "  COUNT(*) AS cnt " +
                "FROM room_w_e_tax WHERE strftime('%Y', settlement) = ? GROUP BY m;";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(year)})) {
            while (cursor.moveToNext()) {
                int m = cursor.getInt(0);
                if (m < 1 || m > 12) continue;
                totals[m - 1] = cursor.getDouble(1);
                charged[m - 1] = cursor.getDouble(2);
                counts[m - 1] = cursor.getInt(3);
            }
        } finally {
            db.close();
        }

        double yearTotal = 0;
        double yearCharged = 0;
        int yearCount = 0;
        for (int i = 0; i < 12; i++) {
            yearTotal += totals[i];
            yearCharged += charged[i];
            yearCount += counts[i];
        }

        tvYearPick.setText(String.format(Locale.getDefault(), "%d 年", year));
        tvYearTotal.setText("¥" + money(yearTotal));
        tvYearSummary.setText("已收 " + money(yearCharged)
                + "  ·  待收 " + money(yearTotal - yearCharged)
                + "  ·  共 " + yearCount + " 笔");
        buildBars(totals);
    }

    /** 12 根柱子：选中的月份用主色，有账单的月份用浅青色，没账单的月份留一条灰线。 */
    private void buildBars(double[] totals) {
        if (llYearBars == null || llYearMonths == null) return;
        llYearBars.removeAllViews();
        llYearMonths.removeAllViews();

        double max = 0;
        for (double value : totals) {
            max = Math.max(max, value);
        }

        int barArea = dp(BAR_AREA_DP);
        int maxBar = dp(BAR_MAX_DP);
        int primary = ContextCompat.getColor(this, R.color.primary);
        int soft = ContextCompat.getColor(this, R.color.teal_soft);
        int empty = ContextCompat.getColor(this, R.color.divider);
        int hint = ContextCompat.getColor(this, R.color.text_hint);

        for (int i = 0; i < 12; i++) {
            boolean selected = (i + 1) == month;
            boolean hasData = totals[i] > 0;

            FrameLayout slot = new FrameLayout(this);
            LinearLayout.LayoutParams slotLp = new LinearLayout.LayoutParams(
                    0, barArea, 1f);
            slot.setLayoutParams(slotLp);

            View bar = new View(this);
            int height = hasData && max > 0
                    ? Math.max(dp(4), (int) (maxBar * totals[i] / max))
                    : dp(2);
            FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, height);
            barLp.gravity = Gravity.BOTTOM;
            barLp.leftMargin = dp(4);
            barLp.rightMargin = dp(4);
            bar.setLayoutParams(barLp);
            bar.setBackgroundResource(R.drawable.bg_year_bar);
            bar.setBackgroundTintList(ColorStateList.valueOf(
                    hasData ? (selected ? primary : soft) : empty));
            slot.addView(bar);
            llYearBars.addView(slot);

            TextView label = new TextView(this);
            label.setText(String.valueOf(i + 1));
            label.setGravity(Gravity.CENTER);
            label.setTextSize(9);
            label.setTextColor(selected ? primary : hint);
            label.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, dp(16), 1f));
            llYearMonths.addView(label);
        }
    }

    /** 换年份：优先跳到该年最后一个有账单的月份，「年」本身也能单独统计。 */
    private void pickYear() {
        List<Integer> years = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT DISTINCT strftime('%Y', settlement) AS y FROM room_w_e_tax " +
                        "WHERE settlement IS NOT NULL ORDER BY y DESC", null)) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range") String value = cursor.getString(cursor.getColumnIndex("y"));
                try {
                    years.add(Integer.parseInt(value));
                } catch (NumberFormatException ignored) {
                    // 结算日期为空或格式异常的历史数据直接跳过
                }
            }
        } finally {
            db.close();
        }

        int thisYear = Calendar.getInstance().get(Calendar.YEAR);
        if (!years.contains(thisYear)) years.add(0, thisYear);
        if (!years.contains(year)) years.add(year);
        years.sort((a, b) -> b - a);

        String[] items = new String[years.size()];
        for (int i = 0; i < years.size(); i++) {
            items[i] = String.format(Locale.getDefault(), "%d 年", years.get(i));
        }

        new AlertDialog.Builder(this)
                .setTitle("选择统计年份")
                .setItems(items, (dialog, which) -> {
                    int y = years.get(which);
                    int m = lastMonthWithBills(y);
                    if (m <= 0) m = month;
                    year = y;
                    month = m;
                    nowDate = String.format(Locale.getDefault(), "%04d-%02d", y, m);
                    bindMonth();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 该年最后一个有账单的月份，没有则返回 0。 */
    private int lastMonthWithBills(int y) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT MAX(strftime('%m', settlement)) FROM room_w_e_tax " +
                        "WHERE strftime('%Y', settlement) = ?", new String[]{String.valueOf(y)})) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                try {
                    return Integer.parseInt(cursor.getString(0));
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        } finally {
            db.close();
        }
        return 0;
    }

    // ================================================================== 月度数据
    private String money(double value) {
        return String.format(Locale.getDefault(), "%,.2f", value);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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
                @SuppressLint("Range") java.sql.Date settlement = java.sql.Date.valueOf(cursor.getString(cursor.getColumnIndex("settlement")));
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
