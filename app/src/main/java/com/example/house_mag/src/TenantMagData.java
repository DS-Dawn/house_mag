package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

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
import java.util.Locale;
import java.util.Objects;

/**
 * 租客查找。
 *
 * <p>打开即列出全部租客，可以按关键字（姓名 / 手机号 / 身份证）实时过滤，
 * 也可以再选房产与房间缩小范围。旧版本要点两次「查找」才出数据，
 * 这里改成选完房间立刻刷新。</p>
 */
public class TenantMagData extends AppCompatActivity {

    private final DatabaseHelper dbHelper = new DatabaseHelper(this);
    private final List<Tenant> tenants = new ArrayList<>();

    private EditText etKeyword;
    private TextView tvFilter;
    private TextView tvCount;
    private TextView tvEmpty;
    private ListView listView;
    private TenantListCustomAdapter adapter;

    private String houseId;
    private String houseName;
    private String roomId;
    private String roomName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_mag_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客查找");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        etKeyword = findViewById(R.id.et_tenant_keyword);
        tvFilter = findViewById(R.id.tv_tenant_mag_data_house_room);
        tvCount = findViewById(R.id.tv_tenant_count);
        tvEmpty = findViewById(R.id.tv_tenant_empty);
        listView = findViewById(R.id.lv_tenant_mag_data);

        adapter = new TenantListCustomAdapter(this, tenants);
        listView.setAdapter(adapter);

        findViewById(R.id.bu_tenant_mag_data_select_search).setOnClickListener(v -> selectHouse());

        etKeyword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                load();
            }
        });

        updateFilterText();
        // 打开就先把全部租客列出来，不用点两次才有数据
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void updateFilterText() {
        if (TextUtils.isEmpty(houseName)) {
            tvFilter.setText("全部房产 · 全部房间");
        } else if (TextUtils.isEmpty(roomName)) {
            tvFilter.setText(houseName + " · 全部房间");
        } else {
            tvFilter.setText(houseName + " · " + roomName);
        }
    }

    // ================================================================== 选择范围
    private void selectHouse() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<House> listHouse = new ArrayList<>();
        try (Cursor cursor = db.query("house", null, null, null, null, null, "house_name")) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range") String id = cursor.getString(cursor.getColumnIndex("house_id"));
                @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex("house_name"));
                @SuppressLint("Range") int roomNumber = cursor.getInt(cursor.getColumnIndex("room_number"));
                listHouse.add(new House(id, name, roomNumber));
            }
        }
        if (listHouse.isEmpty()) {
            resetFilter();
            return;
        }

        String[] names = new String[listHouse.size() + 1];
        names[0] = "全部房产（不限）";
        for (int i = 0; i < listHouse.size(); i++) {
            names[i + 1] = listHouse.get(i).getHouseName();
        }

        new AlertDialog.Builder(this)
                .setTitle("选择房产")
                .setItems(names, (dialog, which) -> {
                    if (which == 0) {
                        resetFilter();
                    } else {
                        House house = listHouse.get(which - 1);
                        houseId = house.getHouseId();
                        houseName = house.getHouseName();
                        clearRoom();
                        selectRoom();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void resetFilter() {
        houseId = null;
        houseName = null;
        clearRoom();
        updateFilterText();
        load();
    }

    private void clearRoom() {
        roomId = null;
        roomName = null;
    }

    private void selectRoom() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Room> items = new ArrayList<>();
        String sql = "SELECT room.room_id, room.room_name, room.rent " +
                "FROM room, house_and_room " +
                "WHERE house_and_room.house_id = ? AND house_and_room.room_id = room.room_id " +
                "ORDER BY room.room_name;";
        try (Cursor cursor = db.rawQuery(sql, new String[]{houseId})) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range") String id = cursor.getString(cursor.getColumnIndex("room_id"));
                @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex("room_name"));
                @SuppressLint("Range") double rent = cursor.getDouble(cursor.getColumnIndex("rent"));
                items.add(new Room(id, name, rent));
            }
        }

        String[] names = new String[items.size() + 1];
        names[0] = "全部房间";
        for (int i = 0; i < items.size(); i++) {
            names[i + 1] = items.get(i).getRoomName();
        }

        new AlertDialog.Builder(this)
                .setTitle("选择房间")
                .setItems(names, (dialog, which) -> {
                    if (which > 0) {
                        roomId = items.get(which - 1).getRoomId();
                        roomName = items.get(which - 1).getRoomName();
                    } else {
                        clearRoom();
                    }
                    updateFilterText();
                    // 选完立刻出结果
                    load();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // ================================================================== 查询
    @SuppressLint("Range")
    private void load() {
        if (adapter == null) return;

        String keyword = etKeyword.getText() == null ? "" : etKeyword.getText().toString().trim();
        String like = "%" + keyword + "%";

        List<String> args = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        if (!TextUtils.isEmpty(keyword)) {
            where.append(" AND (t.tenant_name LIKE ? OR IFNULL(t.tenant_phone,'') LIKE ?" +
                    " OR IFNULL(t.tenant_id_card,'') LIKE ?) ");
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (!TextUtils.isEmpty(houseId)) {
            where.append(" AND hr.house_id = ? ");
            args.add(houseId);
        }
        if (!TextUtils.isEmpty(roomId)) {
            where.append(" AND rt.room_id = ? ");
            args.add(roomId);
        }

        // GROUP BY 保证一个租客只出现一行（历史租约合并成「101、102」这种）
        String sql = "SELECT t.tenant_id, t.tenant_name, t.tenant_sex, t.tenant_phone, " +
                "GROUP_CONCAT(DISTINCT r.room_name) AS rooms, " +
                "MAX(rt.come_date) AS come_date, MIN(rt.is_leave) AS is_leave " +
                "FROM tenant t " +
                "LEFT JOIN room_t_group rt ON rt.tenant_id = t.tenant_id " +
                "LEFT JOIN room r ON r.room_id = rt.room_id " +
                "LEFT JOIN house_and_room hr ON hr.room_id = rt.room_id " +
                where +
                " GROUP BY t.tenant_id " +
                "ORDER BY is_leave ASC, come_date DESC, t.tenant_name ASC";

        tenants.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(sql, args.toArray(new String[0]))) {
            while (cursor.moveToNext()) {
                Tenant tenant = new Tenant();
                tenant.tenantId = cursor.getString(cursor.getColumnIndex("tenant_id"));
                tenant.tenantName = cursor.getString(cursor.getColumnIndex("tenant_name"));
                tenant.tenantSex = cursor.getString(cursor.getColumnIndex("tenant_sex"));
                tenant.tenantPhone = cursor.getString(cursor.getColumnIndex("tenant_phone"));
                tenant.roomName = cursor.getString(cursor.getColumnIndex("rooms"));
                tenant.comeDate = cursor.getString(cursor.getColumnIndex("come_date"));
                tenant.isLeave = cursor.isNull(cursor.getColumnIndex("is_leave"))
                        ? 1 : cursor.getInt(cursor.getColumnIndex("is_leave"));
                tenants.add(tenant);
            }
        }

        adapter.notifyDataSetChanged();
        tvCount.setText(String.format(Locale.getDefault(), "共 %d 位租客", tenants.size()));
        tvEmpty.setVisibility(tenants.isEmpty() ? View.VISIBLE : View.GONE);
        if (tenants.isEmpty()) {
            tvEmpty.setText(TextUtils.isEmpty(keyword) && TextUtils.isEmpty(houseId)
                    ? "还没有租客，去房间里添加吧"
                    : "没有找到符合条件的租客");
        }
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
