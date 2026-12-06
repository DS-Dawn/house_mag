package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.RoomListCustomAdapter;
import com.example.house_mag.pojo.Room;
import com.example.house_mag.sql.DatabaseHelper;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * 某处房产下的房间列表。
 *
 * <p>除了查看房间，还可以直接在这里「添加房间」：
 * 新房间写入 room + house_and_room，并把 house.room_number 同步成最新数量，
 * 全程一个事务；房间号在同一房产内做重名校验。表结构未做任何改动。</p>
 */
public class RoomList extends AppCompatActivity {

    private String houseId;
    private String houseName;

    private final List<Room> items = new ArrayList<>();

    private ListView listView;
    private TextView tvHouseName;
    private TextView tvCount;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.room_list);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房间列表");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        houseId = getIntent().getStringExtra("houseId");
        houseName = getIntent().getStringExtra("houseName");

        listView = findViewById(R.id.lv_room_list);
        tvHouseName = findViewById(R.id.tv_room_list);
        tvCount = findViewById(R.id.tv_room_count);
        tvEmpty = findViewById(R.id.tv_room_empty);

        tvHouseName.setOnClickListener(view -> {
            Intent intent = new Intent(RoomList.this, HouseSet.class);
            intent.putExtra("houseId", houseId);
            intent.putExtra("houseName", houseName);
            RoomList.this.startActivity(intent);
        });

        findViewById(R.id.bu_add_room).setOnClickListener(view -> showAddRoomDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    // ==================================================================
    // 读取
    // ==================================================================

    private void loadData() {
        if (TextUtils.isEmpty(houseId)) {
            Toast.makeText(this, "没有找到房产信息", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        DatabaseHelper dbHelper = new DatabaseHelper(RoomList.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            // 房产可能刚被改名，每次回来都按 house_id 取最新名字
            try (Cursor house = db.query("house", null, "house_id = ?",
                    new String[]{houseId}, null, null, null)) {
                if (house.moveToFirst()) {
                    @SuppressLint("Range") String name =
                            house.getString(house.getColumnIndex("house_name"));
                    houseName = name;
                }
            }
            tvHouseName.setText(TextUtils.isEmpty(houseName) ? "房产" : houseName);

            String sql = "SELECT room.room_id, room.room_name, room.rent " +
                    "FROM room, house_and_room " +
                    "where house_and_room.house_id = ? and house_and_room.room_id = room.room_id " +
                    "order by room_name;";
            try (Cursor cursor = db.rawQuery(sql, new String[]{houseId})) {
                items.clear();
                if (cursor.moveToFirst()) {
                    do {
                        @SuppressLint("Range") String roomId = cursor.getString(cursor.getColumnIndex("room_id"));
                        @SuppressLint("Range") String roomName = cursor.getString(cursor.getColumnIndex("room_name"));
                        @SuppressLint("Range") Double rent = cursor.getDouble(cursor.getColumnIndex("rent"));
                        boolean rentIsNull = cursor.isNull(cursor.getColumnIndex("rent"));
                        items.add(new Room(roomId, roomName, rentIsNull ? null : rent));
                    } while (cursor.moveToNext());
                }
            }
        } finally {
            db.close();
        }

        RoomListCustomAdapter adapter = new RoomListCustomAdapter(this, items);
        listView.setAdapter(adapter);

        tvCount.setText(String.format(Locale.getDefault(), "%d 间", items.size()));
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ==================================================================
    // 添加房间
    // ==================================================================

    private void showAddRoomDialog() {
        if (TextUtils.isEmpty(houseId)) {
            Toast.makeText(this, "没有找到房产信息", Toast.LENGTH_SHORT).show();
            return;
        }

        View content = LayoutInflater.from(this).inflate(R.layout.dialog_add_room, null, false);
        TextInputLayout tilName = content.findViewById(R.id.til_add_room_name);
        TextInputLayout tilRent = content.findViewById(R.id.til_add_room_rent);
        EditText etName = content.findViewById(R.id.et_add_room_name);
        EditText etRent = content.findViewById(R.id.et_add_room_rent);

        // 按现有房间号给个下一间的建议值，直接改也能用
        etName.setText(suggestRoomName());
        etName.setSelection(etName.getText().length());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("添加房间")
                .setView(content)
                .setNegativeButton("取消", null)
                .setPositiveButton("添加", null)
                .create();

        dialog.setOnShowListener(d -> {
            clearOnType(etName, tilName);
            clearOnType(etRent, tilRent);

            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(view -> {
                String name = etName.getText().toString().trim();
                String rentText = etRent.getText().toString().trim();

                if (name.isEmpty()) {
                    tilName.setError("请填写房间号");
                    etName.requestFocus();
                    return;
                }
                if (name.length() > 20) {
                    tilName.setError("房间号最多 20 个字");
                    etName.requestFocus();
                    return;
                }

                Double rent = null;
                if (!rentText.isEmpty()) {
                    try {
                        rent = Double.parseDouble(rentText);
                    } catch (NumberFormatException e) {
                        tilRent.setError("租金请填写数字");
                        etRent.requestFocus();
                        return;
                    }
                    if (rent < 0 || rent > 10_000_000) {
                        tilRent.setError("租金请填写 0 ~ 10000000 之间的数字");
                        etRent.requestFocus();
                        return;
                    }
                }

                String error = insertRoom(name, rent);
                if (error != null) {
                    tilName.setError(error);
                    etName.requestFocus();
                    return;
                }

                hideKeyboard(etName);
                dialog.dismiss();
                loadData();
                scrollToRoom(name);
                Toast.makeText(this, "已添加房间 " + name, Toast.LENGTH_SHORT).show();
            });

            etName.requestFocus();
            // 键盘上的「完成」等同点「添加」
            etRent.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    positive.performClick();
                    return true;
                }
                return false;
            });
            InputMethodManager imm = getSystemService(InputMethodManager.class);
            if (imm != null) {
                imm.showSoftInput(etName, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        dialog.show();
    }

    /**
     * 写入新房间。
     *
     * @return 出错时返回给用户看的原因，成功返回 null
     */
    private String insertRoom(String name, Double rent) {
        DatabaseHelper dbHelper = new DatabaseHelper(RoomList.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            try (Cursor cursor = db.rawQuery(
                    "SELECT 1 FROM room r, house_and_room hr " +
                            "WHERE hr.house_id = ? AND hr.room_id = r.room_id " +
                            "AND lower(trim(r.room_name)) = lower(trim(?))",
                    new String[]{houseId, name})) {
                if (cursor.moveToFirst()) {
                    return "房间号「" + name + "」已经存在";
                }
            }

            db.beginTransaction();
            try {
                String roomId = UUID.randomUUID().toString();
                db.execSQL("INSERT INTO room (room_id, room_name, rent) VALUES (?, ?, ?)",
                        new Object[]{roomId, name, rent});
                db.execSQL("INSERT INTO house_and_room (house_id, room_id) VALUES (?, ?)",
                        new Object[]{houseId, roomId});
                // 房间总数按实际关联关系重算，避免旧数据里 room_number 不准
                db.execSQL("UPDATE house SET room_number = " +
                                "(SELECT COUNT(*) FROM house_and_room WHERE house_id = ?) " +
                                "WHERE house_id = ?",
                        new Object[]{houseId, houseId});
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return null;
        } catch (Exception e) {
            Log.e("RoomList", "add room failed: " + e.getMessage());
            return "添加失败：" + e.getMessage();
        } finally {
            db.close();
        }
    }

    /** 现有的房间号若都是数字，就按最大号 +1 作为建议值。 */
    private String suggestRoomName() {
        int max = -1;
        int width = 3;
        for (Room room : items) {
            String name = room.getRoomName() == null ? "" : room.getRoomName().trim();
            if (!name.matches("\\d{1,6}")) continue;
            int value = Integer.parseInt(name);
            if (value > max) {
                max = value;
                width = name.length();
            }
        }
        return max < 0 ? "" : String.format(Locale.getDefault(), "%0" + width + "d", max + 1);
    }

    private void scrollToRoom(String name) {
        for (int i = 0; i < items.size(); i++) {
            if (name.equalsIgnoreCase(items.get(i).getRoomName())) {
                listView.setSelection(i);
                return;
            }
        }
    }

    private void clearOnType(EditText editText, TextInputLayout layout) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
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
