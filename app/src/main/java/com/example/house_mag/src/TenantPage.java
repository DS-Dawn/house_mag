package com.example.house_mag.src;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.utils.ImageUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;


/**
 * 租客详情。
 *
 * <p>支持「修改信息」：跳到 {@link TenantSet} 的编辑模式，保存后回到本页会自动刷新。
 * 已经退租的租客不再显示「办理退租」按钮，只保留「修改信息」。</p>
 */
public class TenantPage extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private String tenantId;
    private String tenantName = "";
    private String frontPath = "";
    private String backPath = "";

    private TextView tvTenantName;
    private TextView tvTenantSex;
    private TextView tvTenantStatus;
    private TextView tvTenantIdCard;
    private TextView tvTenantPhone;
    private TextView tvTenantComeDate;
    private TextView tvTenantLeaveDate;
    private TextView tvTenantRent;
    private TextView tvTenantDeposit;
    private TextView tvTenantNote;
    private ImageView imTenantIdCardFront;
    private ImageView imTenantIdCardBack;
    private View buEditTenant;
    private View buDelTenant;
    private View buDeleteTenant;
    private View spaceActions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_page);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客信息");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new DatabaseHelper(TenantPage.this);
        tenantId = getIntent().getStringExtra("tenantId");

        tvTenantName = findViewById(R.id.tv_tenant_name);
        tvTenantSex = findViewById(R.id.tv_tenant_sex);
        tvTenantStatus = findViewById(R.id.tv_tenant_status);
        tvTenantIdCard = findViewById(R.id.tv_tenant_id_card);
        tvTenantPhone = findViewById(R.id.tv_tenant_phone);
        tvTenantComeDate = findViewById(R.id.tv_tenant_come_date);
        tvTenantLeaveDate = findViewById(R.id.tv_tenant_leave_date);
        tvTenantRent = findViewById(R.id.tv_tenant_rent);
        tvTenantDeposit = findViewById(R.id.tv_tenant_deposit);
        tvTenantNote = findViewById(R.id.tv_tenant_note);
        imTenantIdCardFront = findViewById(R.id.im_tenant_id_card_front);
        imTenantIdCardBack = findViewById(R.id.im_tenant_id_card_back);
        buEditTenant = findViewById(R.id.bu_edit_tenant);
        buDelTenant = findViewById(R.id.bu_del_tenant);
        buDeleteTenant = findViewById(R.id.bu_delete_tenant);
        spaceActions = findViewById(R.id.space_tenant_actions);

        // 修改信息：带上 tenantId 进入同一个表单的编辑模式
        buEditTenant.setOnClickListener(view -> {
            Intent intent = new Intent(TenantPage.this, TenantSet.class);
            intent.putExtra("tenantId", tenantId);
            startActivity(intent);
        });

        buDelTenant.setOnClickListener(view -> showConfirmationDialog(tenantId));
        buDeleteTenant.setOnClickListener(view -> showDeleteDialog());

        // 点击身份证照片全屏预览，方便看清小字
        imTenantIdCardFront.setOnClickListener(v -> openPreview(frontPath, "身份证人像面"));
        imTenantIdCardBack.setOnClickListener(v -> openPreview(backPath, "身份证国徽面"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从修改页回来要能看到新数据，所以放进 onResume
        loadData();
    }

    @SuppressLint("Range")
    private void loadData() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // 一个租客可能有多条租约（换过房间），优先取仍在租的那条
        String sql = "SELECT t.tenant_id, t.tenant_id_card, t.tenant_name, t.tenant_sex, " +
                "       t.tenant_phone, t.tenant_id_card_img_front, t.tenant_id_card_img_back, " +
                "       rtg.come_date, rtg.leave_date, rtg.is_leave\n" +
                "FROM tenant t\n" +
                "LEFT JOIN room_t_group rtg ON rtg.tenant_id = t.tenant_id\n" +
                "WHERE t.tenant_id = ?\n" +
                "ORDER BY IFNULL(rtg.is_leave, 1) ASC, rtg.come_date DESC\n" +
                "LIMIT 1;";

        try (Cursor cursor = db.rawQuery(sql, new String[]{tenantId})) {
            if (cursor.moveToFirst()) {
                String name = cursor.getString(cursor.getColumnIndex("tenant_name"));
                tenantName = name == null ? "" : name;
                String tenantSex = cursor.getString(cursor.getColumnIndex("tenant_sex"));
                String tenantIdCard = cursor.getString(cursor.getColumnIndex("tenant_id_card"));
                String tenantPhone = cursor.getString(cursor.getColumnIndex("tenant_phone"));
                String imgFront = cursor.getString(cursor.getColumnIndex("tenant_id_card_img_front"));
                String imgBack = cursor.getString(cursor.getColumnIndex("tenant_id_card_img_back"));
                frontPath = imgFront == null ? "" : imgFront;
                backPath = imgBack == null ? "" : imgBack;
                String comeDate = cursor.getString(cursor.getColumnIndex("come_date"));
                String leaveDate = cursor.getString(cursor.getColumnIndex("leave_date"));
                boolean isLeave = !cursor.isNull(cursor.getColumnIndex("is_leave"))
                        && cursor.getInt(cursor.getColumnIndex("is_leave")) == 1;

                tvTenantName.setText(name);
                tvTenantSex.setText(tenantSex == null || tenantSex.trim().isEmpty()
                        ? "未填写" : tenantSex);
                tvTenantIdCard.setText(tenantIdCard == null || tenantIdCard.trim().isEmpty()
                        ? "—" : tenantIdCard);
                tvTenantPhone.setText(tenantPhone == null || tenantPhone.trim().isEmpty()
                        ? "—" : tenantPhone);
                tvTenantComeDate.setText(comeDate == null || comeDate.trim().isEmpty()
                        ? "—" : comeDate);
                tvTenantLeaveDate.setText(isLeave
                        ? (leaveDate == null || leaveDate.trim().isEmpty() ? "已退租" : leaveDate)
                        : "在租中");
                setImg(imgFront, imTenantIdCardFront);
                setImg(imgBack, imTenantIdCardBack);
                applyStatus(isLeave);
            }
        }

        // 月租金 / 押金 / 备注存在新增的 tenant_profile 表，老数据没有就显示「—」
        tvTenantRent.setText("—");
        tvTenantDeposit.setText("—");
        tvTenantNote.setText("—");
        try (Cursor profile = db.rawQuery("SELECT monthly_rent, deposit, note " +
                "FROM tenant_profile WHERE tenant_id = ?", new String[]{tenantId})) {
            if (profile.moveToFirst()) {
                double rentValue = profile.getDouble(0);
                double depositValue = profile.getDouble(1);
                String noteValue = profile.getString(2);
                tvTenantRent.setText(profile.isNull(0) ? "—"
                        : String.format(Locale.getDefault(), "¥%,.2f", rentValue));
                tvTenantDeposit.setText(profile.isNull(1) ? "—"
                        : String.format(Locale.getDefault(), "¥%,.2f", depositValue));
                tvTenantNote.setText(noteValue == null || noteValue.trim().isEmpty()
                        ? "—" : noteValue);
            }
        }
    }

    /** 在租状态 + 按钮显隐：在租可改可退租，已退租只留「删除租客」。 */
    private void applyStatus(boolean isLeave) {
        tvTenantStatus.setText(isLeave ? "已退租" : "在租中");
        tvTenantStatus.setBackgroundResource(isLeave
                ? R.drawable.bg_chip_muted : R.drawable.bg_chip_soft);
        tvTenantStatus.setTextColor(ContextCompat.getColor(this,
                isLeave ? R.color.text_secondary : R.color.primary));

        buEditTenant.setVisibility(isLeave ? View.GONE : View.VISIBLE);
        buDelTenant.setVisibility(isLeave ? View.GONE : View.VISIBLE);
        spaceActions.setVisibility(isLeave ? View.GONE : View.VISIBLE);
        buDeleteTenant.setVisibility(isLeave ? View.VISIBLE : View.GONE);
    }

    private void showConfirmationDialog(String tenantId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("办理退租"); // 设置标题
        builder.setMessage("确认该租客已经退租吗？退租日期会记录为今天。"); // 设置消息

        // 确认按钮
        builder.setPositiveButton("确认退租", (dialog, which) -> performAction(tenantId));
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
                    Locale.getDefault()).format(new java.util.Date());
            String sql = "UPDATE room_t_group SET is_leave = 1, leave_date = ? WHERE tenant_id = ?;";
            SQLiteStatement statement = db.compileStatement(sql);

            statement.bindString(1, leaveDate);
            statement.bindString(2, tenantId);
            statement.execute();
            statement.close();
            Toast.makeText(this, "已办理退租", Toast.LENGTH_SHORT).show();
        } finally {
            db.close();
            this.finish();
        }
    }

    private void showDeleteDialog() {
        new AlertDialog.Builder(this)
                .setTitle("删除租客")
                .setMessage("删除后这名租客的资料、租约记录和身份证照片会一起删除，无法恢复。\n\n确认删除「"
                        + tenantName + "」吗？")
                .setPositiveButton("删除", (dialog, which) -> deleteTenant())
                .setNegativeButton("取消", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * 删除租客：清掉 tenant / room_t_group / tenant_profile 里属于他的行。
     *
     * <p>只动数据行，不改表结构；身份证照片在本应用目录里且没有别的租客在用才删文件。
     * 收租情况里的房间备注按「房间 + 月份」存，属于房间不属于租客，保持原样。</p>
     */
    private void deleteTenant() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        List<String> imagePaths = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("SELECT tenant_id_card_img_front, tenant_id_card_img_back " +
                "FROM tenant WHERE tenant_id = ?", new String[]{tenantId})) {
            if (cursor.moveToFirst()) {
                addPath(imagePaths, cursor.getString(0));
                addPath(imagePaths, cursor.getString(1));
            }
        }

        db.beginTransaction();
        try {
            db.delete("tenant_profile", "tenant_id = ?", new String[]{tenantId});
            db.delete("room_t_group", "tenant_id = ?", new String[]{tenantId});
            db.delete("tenant", "tenant_id = ?", new String[]{tenantId});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        removeUnusedImages(db, imagePaths);
        Toast.makeText(this, "已删除租客「" + tenantName + "」", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void addPath(List<String> paths, String path) {
        if (path != null && !path.trim().isEmpty() && !paths.contains(path)) {
            paths.add(path);
        }
    }

    /** 只清理本应用 Pictures 目录里、且已经没有任何租客引用的照片。 */
    private void removeUnusedImages(SQLiteDatabase db, List<String> paths) {
        File picturesDir = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
        if (picturesDir == null || paths.isEmpty()) return;
        String prefix = picturesDir.getAbsolutePath() + File.separator;

        for (String path : paths) {
            if (!path.startsWith(prefix)) continue;
            try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM tenant " +
                            "WHERE tenant_id_card_img_front = ? OR tenant_id_card_img_back = ?",
                    new String[]{path, path})) {
                if (cursor.moveToFirst() && cursor.getInt(0) > 0) continue;
            }
            File file = new File(path);
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    private void setImg(String path, ImageView imageView){
        // 老数据里可能存在空路径或文件已被清理的情况，这里做好兜底，避免崩溃
        if (path == null || path.trim().isEmpty() || !new File(path).exists()) {
            showPlaceholder(imageView);
            return;
        }
        Bitmap scaledBitmap = ImageUtil.decodeThumbnail(path, 2); // 缩小为原图的1/2
        if (scaledBitmap != null) {
            imageView.setPadding(0, 0, 0, 0);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setImageBitmap(scaledBitmap);
        } else {
            showPlaceholder(imageView);
        }
    }

    /** 打开全屏预览；没有照片或文件丢了就提示一下。 */
    private void openPreview(String path, String label) {
        if (path == null || path.trim().isEmpty() || !new File(path).exists()) {
            Toast.makeText(this, "照片不存在或已被清理", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(TenantPage.this, ImagePreview.class);
        intent.putExtra("path", path);
        intent.putExtra("label", label);
        startActivity(intent);
    }

    /** 没有照片时用居中的小图标占位，避免整张卡片都是放大的图库图标。 */
    private void showPlaceholder(ImageView imageView) {
        int padding = (int) (26 * getResources().getDisplayMetrics().density);
        imageView.setPadding(padding, padding, padding, padding);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setImageResource(R.drawable.ic_image);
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
