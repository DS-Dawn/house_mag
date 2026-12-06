package com.example.house_mag.src;

import android.app.DatePickerDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.icu.util.Calendar;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.utils.ImagePickerUtil;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class TenantSet extends AppCompatActivity {

    private SQLiteDatabase db;
    private ImagePickerUtil picker;

    private ImageView currentSelectedImageView; // 用于记录当前操作的 ImageView
    private ImageView imIdCardFront;
    private ImageView imIdCardBack;
    private View frontHint;
    private View backHint;

    private String imIdCardFrontPath;
    private String imIdCardBackPath;

    private TextInputLayout tilName;
    private TextInputLayout tilIdCard;
    private TextInputLayout tilPhone;
    private TextInputLayout tilSex;
    private TextInputLayout tilDate;
    private TextInputLayout tilRent;

    private EditText etTenantName;
    private EditText etIdCard;
    private EditText etTenantPhone;
    private EditText etTenantSex;
    private EditText etAddCheckInDate;
    private EditText etTenantRent;
    private EditText etTenantDeposit;
    private EditText etTenantNote;
    private TextView tvRoom;

    private String roomId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_set);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客添加");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        roomId = getIntent().getStringExtra("roomId");

        DatabaseHelper dbHelper = new DatabaseHelper(TenantSet.this);
        db = dbHelper.getWritableDatabase();

        tilName = findViewById(R.id.til_name);
        tilIdCard = findViewById(R.id.til_id_card);
        tilPhone = findViewById(R.id.til_phone);
        tilSex = findViewById(R.id.til_sex);
        tilDate = findViewById(R.id.til_date);
        tilRent = findViewById(R.id.til_rent);

        etTenantName = findViewById(R.id.et_add_tenant_name);
        etIdCard = findViewById(R.id.et_add_id_card);
        etTenantPhone = findViewById(R.id.et_add_tenant_phone);
        etTenantSex = findViewById(R.id.et_add_tenant_sex);
        etAddCheckInDate = findViewById(R.id.et_add_check_in_date);
        etTenantRent = findViewById(R.id.et_tenant_rent);
        etTenantDeposit = findViewById(R.id.et_tenant_deposit);
        etTenantNote = findViewById(R.id.et_tenant_note);
        tvRoom = findViewById(R.id.tv_tenant_set_room);

        prefillFromRoom();

        imIdCardFront = findViewById(R.id.im_id_card_front);
        imIdCardBack = findViewById(R.id.im_id_card_back);
        frontHint = findViewById(R.id.fl_front_hint);
        backHint = findViewById(R.id.fl_back_hint);

        // 性别使用下拉选择，避免手输错别字
        String[] sexItems = new String[]{"男", "女"};
        ArrayAdapter<String> sexAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, sexItems);
        ((MaterialAutoCompleteTextView) etTenantSex).setAdapter(sexAdapter);

        // 选图工具：拍照 / 相册 / 微信 / 文件
        picker = new ImagePickerUtil(this, path -> applyImage(path));

        findViewById(R.id.fl_front).setOnClickListener(view -> {
            currentSelectedImageView = imIdCardFront;
            picker.show();
        });

        findViewById(R.id.fl_back).setOnClickListener(view -> {
            currentSelectedImageView = imIdCardBack;
            picker.show();
        });

        etAddCheckInDate.setOnClickListener(v -> showDatePicker());
        // 日期输入框右侧的日历图标也要能点开选择器
        tilDate.setEndIconOnClickListener(v -> showDatePicker());

        findViewById(R.id.bu_tenant_add_set).setOnClickListener(view -> saveTenant());

        // 拍照后旋转屏幕不丢失已选图片
        if (savedInstanceState != null) {
            String front = savedInstanceState.getString("frontPath");
            String back = savedInstanceState.getString("backPath");
            if (!TextUtils.isEmpty(front)) {
                currentSelectedImageView = imIdCardFront;
                applyImage(front);
            }
            if (!TextUtils.isEmpty(back)) {
                currentSelectedImageView = imIdCardBack;
                applyImage(back);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@androidx.annotation.NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("frontPath", imIdCardFrontPath);
        outState.putString("backPath", imIdCardBackPath);
    }

    /** 房间号显示在卡片上，月租金默认填房间的租金。 */
    private void prefillFromRoom() {
        if (TextUtils.isEmpty(roomId)) return;
        try (Cursor cursor = db.rawQuery(
                "SELECT room_name, rent FROM room WHERE room_id = ?", new String[]{roomId})) {
            if (cursor.moveToFirst()) {
                String name = cursor.getString(0);
                double rent = cursor.getDouble(1);
                tvRoom.setText("房间 " + name);
                if (rent > 0) {
                    etTenantRent.setText(String.format(Locale.getDefault(), "%s",
                            rent == Math.floor(rent) ? String.valueOf((long) rent) : String.valueOf(rent)));
                }
            }
        }
        // 入住日期默认今天，符合大多数房东的习惯
        if (TextUtils.isEmpty(text(etAddCheckInDate))) {
            etAddCheckInDate.setText(new java.text.SimpleDateFormat("yyyy-MM-dd",
                    Locale.getDefault()).format(new java.util.Date()));
        }
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePicker = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String formattedDate = String.format(Locale.getDefault(),
                            "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay);
                    etAddCheckInDate.setText(formattedDate);
                    tilDate.setError(null);
                }, year, month, day);
        datePicker.show();
    }

    /** 选图回调：保存路径并显示预览。 */
    private void applyImage(String path) {
        if (path == null) return;
        if (currentSelectedImageView == imIdCardFront) {
            imIdCardFrontPath = path;
            frontHint.setVisibility(View.GONE);
        } else if (currentSelectedImageView == imIdCardBack) {
            imIdCardBackPath = path;
            backHint.setVisibility(View.GONE);
        } else {
            return;
        }
        currentSelectedImageView.setImageBitmap(loadPreview(path));
    }

    private Bitmap loadPreview(String path) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4; // 缩略图足够，避免大图占内存
        return BitmapFactory.decodeFile(path, options);
    }

    private void saveTenant() {
        String tenantName = text(etTenantName);
        String idCard = text(etIdCard);
        String tenantPhone = text(etTenantPhone);
        String tenantSex = text(etTenantSex);
        String comeDate = text(etAddCheckInDate);

        boolean valid = check(tilName, tenantName, "请输入租客姓名");
        valid &= check(tilIdCard, idCard, "请输入身份证号");
        valid &= check(tilPhone, tenantPhone, "请输入手机号");
        valid &= check(tilSex, tenantSex, "请选择性别");
        valid &= check(tilDate, comeDate, "请选择入住日期");
        if (!valid) return;

        if (TextUtils.isEmpty(imIdCardFrontPath) || TextUtils.isEmpty(imIdCardBackPath)) {
            Toast.makeText(this, "请上传身份证正反面照片", Toast.LENGTH_SHORT).show();
            return;
        }
        if (roomId == null) {
            Toast.makeText(this, "房间信息缺失，请返回重试", Toast.LENGTH_SHORT).show();
            return;
        }

        String tenantId = UUID.randomUUID().toString();
        String rentText = text(etTenantRent);
        String depositText = text(etTenantDeposit);
        String note = text(etTenantNote);
        String updatedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",
                Locale.getDefault()).format(new java.util.Date());

        db.beginTransaction();
        try {
            db.execSQL("INSERT INTO tenant (tenant_id, tenant_id_card, tenant_name, tenant_sex, " +
                            "tenant_phone, tenant_id_card_img_front, tenant_id_card_img_back) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?);",
                    new Object[]{tenantId, idCard, tenantName, tenantSex, tenantPhone,
                            imIdCardFrontPath, imIdCardBackPath});

            db.execSQL("INSERT INTO room_t_group (room_id, tenant_id, come_date) VALUES (?, ?, ?);",
                    new Object[]{roomId, tenantId, comeDate});

            // 月租金 / 押金 / 备注存在新增的 tenant_profile 表，不动 tenant 表结构
            db.execSQL("INSERT INTO tenant_profile (tenant_id, monthly_rent, deposit, note, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?);",
                    new Object[]{tenantId, toDouble(rentText), toDouble(depositText), note, updatedAt});

            db.setTransactionSuccessful();
            Toast.makeText(this, "租客添加成功", Toast.LENGTH_SHORT).show();
            finish();
        } catch (SQLiteConstraintException e) {
            Toast.makeText(this, "该身份证号已存在，请勿重复添加", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "保存失败，请重试", Toast.LENGTH_LONG).show();
        } finally {
            db.endTransaction();
        }
    }

    /** 空字符串转成 null，方便数据库里区分「没填」和「0」。 */
    private Double toDouble(String value) {
        if (TextUtils.isEmpty(value)) return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private boolean check(TextInputLayout layout, String value, String message) {
        if (TextUtils.isEmpty(value)) {
            layout.setError(message);
            return false;
        }
        layout.setError(null);
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (picker != null) {
            picker.release();
        }
        if (db != null && db.isOpen()) {
            db.close();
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
