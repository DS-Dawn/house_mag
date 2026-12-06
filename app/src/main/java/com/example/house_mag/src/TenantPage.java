package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.io.File;
import java.util.Objects;


public class TenantPage extends AppCompatActivity {

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_page);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客信息");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        DatabaseHelper dbHelper = new DatabaseHelper(TenantPage.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Intent intent = getIntent();
        String tenantId = intent.getStringExtra("tenantId");

        TextView tvTenantName = findViewById(R.id.tv_tenant_name);
        TextView tvTenantSex = findViewById(R.id.tv_tenant_sex);
        TextView tvTenantIdCard = findViewById(R.id.tv_tenant_id_card);
        TextView tvTenantPhone = findViewById(R.id.tv_tenant_phone);
        TextView tvTenantComeDate = findViewById(R.id.tv_tenant_come_date);
        TextView tvTenantLeaveDate = findViewById(R.id.tv_tenant_leave_date);
        TextView tvTenantRent = findViewById(R.id.tv_tenant_rent);
        TextView tvTenantDeposit = findViewById(R.id.tv_tenant_deposit);
        TextView tvTenantNote = findViewById(R.id.tv_tenant_note);
        Button buDelTenant = findViewById(R.id.bu_del_tenant);
        ImageView imTenantIdCardFront = findViewById(R.id.im_tenant_id_card_front);
        ImageView imTenantIdCardBack = findViewById(R.id.im_tenant_id_card_back);

        buDelTenant.setOnClickListener(view -> {
            showConfirmationDialog(tenantId);
        });

        String sql = "SELECT t.tenant_id, tenant_id_card, tenant_name, tenant_sex, \n" +
                "       tenant_phone, tenant_id_card_img_front, tenant_id_card_img_back,\n" +
                "       rtg.come_date, rtg.leave_date\n" +
                "FROM room_t_group rtg, tenant t\n" +
                "WHERE rtg.tenant_id = t.tenant_id and t.tenant_id = ?;";
        Cursor cursor = db.rawQuery(sql, new String[]{tenantId});
//        Cursor cursor = db.query("tenant", null, "tenant_id = ?",
//                new String[]{tenantId}, null, null, null);

        if (cursor.moveToFirst()) {
            @SuppressLint("Range") String tenantName = cursor.getString(cursor.getColumnIndex("tenant_name"));
            @SuppressLint("Range") String tenantSex = cursor.getString(cursor.getColumnIndex("tenant_sex"));
            @SuppressLint("Range") String tenantIdCard = cursor.getString(cursor.getColumnIndex("tenant_id_card"));
            @SuppressLint("Range") String tenantPhone = cursor.getString(cursor.getColumnIndex("tenant_phone"));
            @SuppressLint("Range") String tenantIdCardImgFront = cursor.getString(cursor.getColumnIndex("tenant_id_card_img_front"));
            @SuppressLint("Range") String tenantIdCardImgBack = cursor.getString(cursor.getColumnIndex("tenant_id_card_img_back"));
            @SuppressLint("Range") String comeDate = cursor.getString(cursor.getColumnIndex("come_date"));
            @SuppressLint("Range") String leaveDate = cursor.getString(cursor.getColumnIndex("leave_date"));

            tvTenantName.setText(tenantName);
            tvTenantSex.setText(tenantSex == null ? "未填写" : tenantSex);
            tvTenantIdCard.setText(tenantIdCard == null ? "—" : tenantIdCard);
            tvTenantPhone.setText(tenantPhone == null ? "—" : tenantPhone);
            tvTenantComeDate.setText(comeDate == null ? "—" : comeDate);
            tvTenantLeaveDate.setText(leaveDate == null || leaveDate.trim().isEmpty() ? "在租中" : leaveDate);
            setImg(tenantIdCardImgFront, imTenantIdCardFront);
            setImg(tenantIdCardImgBack, imTenantIdCardBack);
            cursor.close();
        }

        // 月租金 / 押金 / 备注存在新增的 tenant_profile 表，老数据没有就显示「—」
        try (Cursor profile = db.rawQuery("SELECT monthly_rent, deposit, note " +
                "FROM tenant_profile WHERE tenant_id = ?", new String[]{tenantId})) {
            if (profile.moveToFirst()) {
                double rentValue = profile.getDouble(0);
                double depositValue = profile.getDouble(1);
                String noteValue = profile.getString(2);
                tvTenantRent.setText(profile.isNull(0) ? "—"
                        : String.format(java.util.Locale.getDefault(), "¥%,.2f", rentValue));
                tvTenantDeposit.setText(profile.isNull(1) ? "—"
                        : String.format(java.util.Locale.getDefault(), "¥%,.2f", depositValue));
                tvTenantNote.setText(noteValue == null || noteValue.trim().isEmpty()
                        ? "—" : noteValue);
            }
        }
        db.close();
    }

    private void showConfirmationDialog(String tenantId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

        // 确认按钮
        builder.setPositiveButton("确定", (dialog, which) -> performAction(tenantId));
        // 取消按钮
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        // 创建并显示弹框
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void performAction(String tenantId) {
        DatabaseHelper dbHelper = new DatabaseHelper(TenantPage.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {
            // 退租时同时记录退租日期，租客详情里才不会是「在租中」
            String leaveDate = new java.text.SimpleDateFormat("yyyy-MM-dd",
                    java.util.Locale.getDefault()).format(new java.util.Date());
            String sql = "UPDATE room_t_group SET is_leave = 1, leave_date = ? WHERE tenant_id = ?;";
            SQLiteStatement statement = db.compileStatement(sql);

            statement.bindString(1, leaveDate);
            statement.bindString(2, tenantId);
            statement.execute();
            statement.close();
        } finally {
            db.close();
            this.finish();
        }
    }

    private void setImg(String path, ImageView imageView){
        // 老数据里可能存在空路径或文件已被清理的情况，这里做好兜底，避免崩溃
        if (path == null || path.trim().isEmpty()) {
            imageView.setImageResource(R.drawable.ic_image);
            return;
        }
        if (!new File(path).exists()) {
            imageView.setImageResource(R.drawable.ic_image);
            return;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2; // 缩小为原图的1/2
        Bitmap scaledBitmap = BitmapFactory.decodeFile(path, options);
        if (scaledBitmap != null) {
            imageView.setImageBitmap(scaledBitmap);
        } else {
            imageView.setImageResource(R.drawable.ic_image);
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