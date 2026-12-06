package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.Handler;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.adapter.TenantListCustomAdapter;
import com.example.house_mag.pojo.Tenant;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class RoomPage extends AppCompatActivity {

    private String roomName = "";
    private double rent = 0.0;

    private String roomId = "";
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.room_page);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房间管理");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Intent intent = getIntent();
        roomId = intent.getStringExtra("roomId");
        roomName = intent.getStringExtra("roomName");
        rent = intent.getDoubleExtra("rent", 0.0);

        Button btTenantAdd = findViewById(R.id.bt_tenant_add);
        Button buRoomModify = findViewById(R.id.bu_room_modify);
        Button btRoomDelete = findViewById(R.id.bt_room_delete);
        Button buRoomRentFlo = findViewById(R.id.bu_room_rent_flo);

        // 跳转到添加租户
        btTenantAdd.setOnClickListener(view -> {
            Intent intent1 = new Intent(RoomPage.this, TenantSet.class);
            intent1.putExtra("roomId", roomId);
            startActivity(intent1);
        });

        // 房间流水
        buRoomRentFlo.setOnClickListener(view -> {
            Intent intent3 = new Intent(RoomPage.this, RentPage.class);
            intent3.putExtra("roomId", roomId);
            intent3.putExtra("rent", rent);
            startActivity(intent3);
        });

        // 跳转到房间设置
        buRoomModify.setOnClickListener(view -> {
            Intent intent2 = new Intent(RoomPage.this, RoomSet.class);
            intent2.putExtra("roomId", roomId);
            intent2.putExtra("roomName", roomName);
            intent2.putExtra("rent", rent);
            startActivity(intent2);
        });

        // 删除房间
        btRoomDelete.setOnClickListener(view -> {
            showConfirmationDialog(roomId);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    @SuppressLint("Range")
    private void loadData() {
        DatabaseHelper dbHelper = new DatabaseHelper(RoomPage.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        TextView tvRoomPage = findViewById(R.id.tv_room_page);

        Cursor cursor = db.query("room", null, "room_id = ?",
                new String[]{roomId}, null, null, null);
        if (cursor.moveToFirst()) {
            rent = cursor.getDouble(cursor.getColumnIndex("rent"));
        }

        String str = "房间：" + roomName + "\n租金：" + rent;
        tvRoomPage.setText(str);

        ListView lvTenantList = findViewById(R.id.lv_tenant_list);
        List<Tenant> tenantList = new ArrayList<>();

        String sql = "SELECT t.tenant_id, t.tenant_name, t.tenant_sex " +
                "FROM room_t_group rt, tenant t " +
                "WHERE room_id = ? and rt.tenant_id = t.tenant_id and is_leave = 0;";
        cursor = db.rawQuery(sql, new String[]{roomId});

        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String tenantId = cursor.getString(cursor.getColumnIndex("tenant_id"));
                @SuppressLint("Range") String tenantName = cursor.getString(cursor.getColumnIndex("tenant_name"));
                @SuppressLint("Range") String tenantSex = cursor.getString(cursor.getColumnIndex("tenant_sex"));
                Tenant tenant = new Tenant(tenantId, tenantName, tenantSex);
                tenantList.add(tenant);
            } while (cursor.moveToNext());
        } else {
            Toast.makeText(this, "暂无租客", Toast.LENGTH_SHORT).show();
        }

        // 添加适配器
        TenantListCustomAdapter adapter = new TenantListCustomAdapter(this, tenantList);
        lvTenantList.setAdapter(adapter);

        cursor.close();
        db.close();
    }

    // 删除弹窗确认
    private void showConfirmationDialog(String roomId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

        // 确认按钮
        builder.setPositiveButton("确定", (dialog, which) -> performAction(roomId));
        // 取消按钮
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        // 创建并显示弹框
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // 执行删除操作
    private void performAction(String roomId) {
        DatabaseHelper dbHelper = new DatabaseHelper(RoomPage.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();

        try {
            Cursor cursor = db.query("house_and_room", null, "room_id = ?", new String[]{roomId}, null, null, null);
            if (cursor.moveToFirst()) {
                @SuppressLint("Range") String houseId = cursor.getString(cursor.getColumnIndex("house_id"));

                // 房间个数减一
                String sql = "UPDATE house SET room_number = room_number - 1 WHERE house_id = ?;";
                SQLiteStatement statement = db.compileStatement(sql);

                statement.bindString(1, houseId);

                statement.execute();
                statement.close();
            }

            // 删除关联房间
            String table = "house_and_room";
            String whereClause = "room_id = ?";
            db.delete(table, whereClause, new String[]{roomId});

            // 删除关联租户信息
            table = "room_t_group";
            whereClause = "room_id = ?";
            db.delete(table, whereClause, new String[]{roomId});

            // 删除租客记录
            table = "room_w_e_tax";
            whereClause = "room_id = ?";
            db.delete(table, whereClause, new String[]{roomId});

            // 删除房间
            table = "room";
            whereClause = "room_id = ?";
            int delete = db.delete(table, whereClause, new String[]{roomId});

            if(delete > 0){
                Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();
            }
            else {
                Toast.makeText(this, "删除失败，未找到相关房间", Toast.LENGTH_SHORT).show();
            }

            db.setTransactionSuccessful(); // 标记事务成功
        } finally {
            db.endTransaction(); // 结束事务
            db.close();
            handler.postDelayed(this::finish, 100);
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