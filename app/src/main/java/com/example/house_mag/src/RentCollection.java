package com.example.house_mag.src;

import static com.example.house_mag.utils.ToolUtils.getNowDate;
import static com.example.house_mag.utils.ToolUtils.monthTranslation;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.adapter.CollectionAdapter;
import com.example.house_mag.pojo.vo.CollectionVO;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.utils.YearMonthPickerDialog;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 收租情况：按自然月核实在租房间是否已交租，支持查看逾期租客并添加备注。
 * 空置房间（没有未退租的租约）既不显示也不计入汇总。
 *
 * <p>状态全部由现有表推导（账单 is_charge / 房间租金），备注写入新增的
 * {@code rent_collection} 表，不修改任何旧表结构。</p>
 */
public class RentCollection extends AppCompatActivity {

    /** 每月默认缴费日，没有单独设置过就按这个算逾期。 */
    private static final int DEFAULT_DUE_DAY = 5;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_UNPAID = 1;
    private static final int FILTER_OVERDUE = 2;

    private final List<CollectionVO> all = new ArrayList<>();
    private final List<CollectionVO> shown = new ArrayList<>();

    private CollectionAdapter adapter;
    private ListView listView;
    private TextView tvPeriod;
    private TextView tvTotal;
    private TextView tvPaid;
    private TextView tvUnpaid;
    private TextView tvOverdue;
    private TextView tvPaidTenant;
    private TextView tvEmpty;
    private TextView chipAll;
    private TextView chipUnpaid;
    private TextView chipOverdue;
    private Button btnDueDay;

    private String period;
    private int year;
    private int month;
    private int dueDay = DEFAULT_DUE_DAY;
    private int filter = FILTER_ALL;
    private boolean firstResume = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_collection);

        Objects.requireNonNull(getSupportActionBar()).setTitle("收租情况");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvPeriod = findViewById(R.id.tv_period);
        tvTotal = findViewById(R.id.tv_total);
        tvPaid = findViewById(R.id.tv_paid);
        tvUnpaid = findViewById(R.id.tv_unpaid);
        tvOverdue = findViewById(R.id.tv_overdue);
        tvPaidTenant = findViewById(R.id.tv_paid_tenant);
        tvEmpty = findViewById(R.id.tv_empty);
        chipAll = findViewById(R.id.chip_all);
        chipUnpaid = findViewById(R.id.chip_unpaid);
        chipOverdue = findViewById(R.id.chip_overdue);
        btnDueDay = findViewById(R.id.btn_due_day);
        listView = findViewById(R.id.lv_collection);

        period = getNowDate();
        year = Integer.parseInt(period.substring(0, 4));
        month = Integer.parseInt(period.substring(5, 7));

        adapter = new CollectionAdapter(this, shown, this::showNoteDialog);
        listView.setAdapter(adapter);

        findViewById(R.id.btn_pick_month).setOnClickListener(v ->
                YearMonthPickerDialog.show(this, year, month, (y, m) -> {
                    year = y;
                    month = m;
                    period = String.format(Locale.getDefault(), "%04d-%02d", y, m);
                    load();
                }));

        chipAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipUnpaid.setOnClickListener(v -> selectFilter(FILTER_UNPAID));
        chipOverdue.setOnClickListener(v -> selectFilter(FILTER_OVERDUE));
        btnDueDay.setOnClickListener(v -> showDueDayDialog());

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (firstResume) {
            firstResume = false;
            return;
        }
        load();
    }

    private void selectFilter(int value) {
        filter = value;
        setChipActive(chipAll, filter == FILTER_ALL);
        setChipActive(chipUnpaid, filter == FILTER_UNPAID);
        setChipActive(chipOverdue, filter == FILTER_OVERDUE);
        applyFilter();
    }

    private void setChipActive(TextView chip, boolean active) {
        chip.setBackgroundResource(active
                ? R.drawable.bg_month_cell_selected
                : R.drawable.bg_chip_soft);
        chip.setTextColor(ContextCompat.getColor(this, active ? R.color.white : R.color.primary));
    }

    /** 读取房间、当月账单、备注，计算状态并刷新界面。 */
    @SuppressLint("Range")
    private void load() {
        all.clear();
        tvPeriod.setText(monthTranslation(period));

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();
        try {
            dueDay = readDueDay(db);
            btnDueDay.setText(String.format(Locale.getDefault(), "每月 %d 日", dueDay));

            // 当月账单：room_id -> [total_cost, is_charge]
            Map<String, double[]> bills = new HashMap<>();
            try (Cursor cursor = db.rawQuery(
                    "SELECT room_id, total_cost, is_charge FROM room_w_e_tax " +
                            "WHERE strftime('%Y-%m', settlement) = ? ORDER BY settlement",
                    new String[]{period})) {
                while (cursor.moveToNext()) {
                    bills.put(cursor.getString(0),
                            new double[]{cursor.getDouble(1), cursor.getInt(2)});
                }
            }

            // 当月备注：room_id -> note
            Map<String, String> notes = new HashMap<>();
            try (Cursor cursor = db.rawQuery(
                    "SELECT room_id, note FROM rent_collection WHERE period = ?",
                    new String[]{period})) {
                while (cursor.moveToNext()) {
                    notes.put(cursor.getString(0), cursor.getString(1));
                }
            }

            // 只统计在租房间：没有未退租（is_leave = 0）租约的房间视为空置，不显示也不计入汇总。
            String sql = "SELECT h.house_name, r.room_id, r.room_name, r.rent, t.tenant_name " +
                    "FROM house h " +
                    "JOIN house_and_room hr ON hr.house_id = h.house_id " +
                    "JOIN room r ON r.room_id = hr.room_id " +
                    "JOIN room_t_group g ON g.room_id = r.room_id AND g.is_leave = 0 " +
                    "LEFT JOIN tenant t ON t.tenant_id = g.tenant_id " +
                    "GROUP BY r.room_id ORDER BY h.house_name, r.room_name";
            try (Cursor cursor = db.rawQuery(sql, null)) {
                while (cursor.moveToNext()) {
                    CollectionVO vo = new CollectionVO();
                    vo.houseName = cursor.getString(0);
                    vo.roomId = cursor.getString(1);
                    vo.roomName = cursor.getString(2);
                    vo.rent = cursor.isNull(3) ? null : cursor.getDouble(3);
                    vo.tenantName = cursor.getString(4);
                    vo.note = notes.get(vo.roomId);

                    double[] bill = bills.get(vo.roomId);
                    if (bill != null) {
                        vo.hasBill = true;
                        vo.billCost = bill[0];
                        vo.charged = bill[1] == 1;
                    }
                    all.add(vo);
                }
            }
        } finally {
            db.close();
        }

        computeStatus();
        updateSummary();
        applyFilter();
    }

    /**
     * 本月缴费日：优先取本月单独设置的值，其次沿用最近一次设置过的月份，
     * 都没有就用默认的 5 号。
     */
    private int readDueDay(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery(
                "SELECT due_day FROM collection_due WHERE period = ?", new String[]{period})) {
            if (cursor.moveToFirst()) return clampDay(cursor.getInt(0));
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT due_day FROM collection_due ORDER BY period DESC LIMIT 1", null)) {
            if (cursor.moveToFirst()) return clampDay(cursor.getInt(0));
        }
        return DEFAULT_DUE_DAY;
    }

    /** 31 号遇到 2 月这类情况时，按当月最后一天算。 */
    private int clampDay(int day) {
        int last = YearMonth.parse(period).lengthOfMonth();
        return Math.max(1, Math.min(day, last));
    }

    private void showDueDayDialog() {
        NumberPicker picker = new NumberPicker(this);
        picker.setMinValue(1);
        picker.setMaxValue(31);
        picker.setValue(clampDay(dueDay));
        picker.setWrapSelectorWheel(false);

        FrameLayout wrapper = new FrameLayout(this);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        wrapper.setPadding(0, pad, 0, 0);
        wrapper.addView(picker, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        new AlertDialog.Builder(this)
                .setTitle(monthTranslation(period) + " 缴费日")
                .setMessage("超过这一天还没交租，就记为逾期")
                .setView(wrapper)
                .setPositiveButton("保存", (dialog, which) -> saveDueDay(picker.getValue()))
                .setNegativeButton("取消", null)
                .show();
    }

    private void saveDueDay(int day) {
        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("period", period);
            values.put("due_day", clampDay(day));
            values.put("updated_at", new SimpleDateFormat("yyyy-MM-dd HH:mm",
                    Locale.getDefault()).format(new Date()));
            db.insertWithOnConflict("collection_due", null, values,
                    SQLiteDatabase.CONFLICT_REPLACE);
        } finally {
            db.close();
        }
        load();
    }

    private void computeStatus() {
        LocalDate today = LocalDate.now();
        YearMonth ym = YearMonth.parse(period);
        LocalDate due = ym.atDay(clampDay(dueDay));
        boolean pastDue = today.isAfter(due);
        long days = pastDue ? ChronoUnit.DAYS.between(due, today) : 0;

        for (CollectionVO vo : all) {
            if (vo.charged) {
                vo.status = CollectionVO.STATUS_PAID;
                vo.overdueDays = 0;
            } else if (pastDue) {
                vo.status = CollectionVO.STATUS_OVERDUE;
                vo.overdueDays = days;
            } else if (vo.hasBill) {
                vo.status = CollectionVO.STATUS_UNPAID;
            } else {
                vo.status = CollectionVO.STATUS_NO_BILL;
            }
        }
    }

    private void updateSummary() {
        double total = 0;
        double paid = 0;
        int overdue = 0;
        int paidTenant = 0;
        for (CollectionVO vo : all) {
            total += vo.amount();
            if (vo.status == CollectionVO.STATUS_PAID) {
                paid += vo.amount();
                paidTenant++;
            }
            if (vo.status == CollectionVO.STATUS_OVERDUE) {
                overdue++;
            }
        }
        tvTotal.setText(String.format(Locale.getDefault(), "¥%,.2f", total));
        tvPaid.setText(String.format(Locale.getDefault(), "¥%,.2f", paid));
        tvUnpaid.setText(String.format(Locale.getDefault(), "¥%,.2f", total - paid));
        tvOverdue.setText(String.format(Locale.getDefault(), "%d 户", overdue));
        tvPaidTenant.setText(String.format(Locale.getDefault(), "%d / %d 户",
                paidTenant, all.size()));
    }

    private void applyFilter() {
        shown.clear();
        for (CollectionVO vo : all) {
            if (filter == FILTER_UNPAID && vo.status == CollectionVO.STATUS_PAID) {
                continue;
            }
            if (filter == FILTER_OVERDUE && vo.status != CollectionVO.STATUS_OVERDUE) {
                continue;
            }
            shown.add(vo);
        }
        if (filter == FILTER_OVERDUE) {
            shown.sort((a, b) -> Long.compare(b.overdueDays, a.overdueDays));
        }
        adapter.notifyDataSetChanged();
        if (shown.isEmpty()) {
            tvEmpty.setText(all.isEmpty() ? "本月没有在租房间" : "没有符合条件的房间");
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void showNoteDialog(CollectionVO vo) {
        View view = getLayoutInflater().inflate(R.layout.dialog_collection_note, null, false);
        TextView info = view.findViewById(R.id.tv_dialog_info);
        EditText etNote = view.findViewById(R.id.et_note);

        String tenant = (vo.tenantName == null || vo.tenantName.trim().isEmpty())
                ? "未登记租客" : vo.tenantName;
        info.setText(String.format(Locale.getDefault(), "%s · %s · %s",
                vo.houseName, vo.roomName, tenant));
        etNote.setText(vo.note == null ? "" : vo.note);
        etNote.setSelection(etNote.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("收租备注")
                .setView(view)
                .setPositiveButton("保存", (dialog, which) -> saveNote(vo, etNote.getText().toString()))
                .setNegativeButton("取消", null)
                .show();
    }

    private void saveNote(CollectionVO vo, String note) {
        String trimmed = note == null ? "" : note.trim();
        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            if (TextUtils.isEmpty(trimmed)) {
                db.delete("rent_collection", "room_id = ? AND period = ?",
                        new String[]{vo.roomId, period});
            } else {
                ContentValues values = new ContentValues();
                values.put("room_id", vo.roomId);
                values.put("period", period);
                values.put("note", trimmed);
                values.put("updated_at", new SimpleDateFormat("yyyy-MM-dd HH:mm",
                        Locale.getDefault()).format(new Date()));
                db.insertWithOnConflict("rent_collection", null, values,
                        SQLiteDatabase.CONFLICT_REPLACE);
            }
        } finally {
            db.close();
        }
        Toast.makeText(this, TextUtils.isEmpty(trimmed) ? "备注已清除" : "备注已保存",
                Toast.LENGTH_SHORT).show();
        load();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
