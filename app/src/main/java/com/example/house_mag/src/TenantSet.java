package com.example.house_mag.src;

import android.app.DatePickerDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.icu.util.Calendar;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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

import java.io.File;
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

    /** 为空表示「添加租客」；有值表示「修改租客信息」。 */
    private String tenantId;
    /** 编辑时展示的那条租约，保存时只改这一条，不动历史记录。 */
    private String editRoomId;
    private String editComeDate;

    private TextView tvPhotoRequired;
    private TextView buSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_set);

        roomId = getIntent().getStringExtra("roomId");
        tenantId = getIntent().getStringExtra("tenantId");
        boolean editMode = !TextUtils.isEmpty(tenantId);

        Objects.requireNonNull(getSupportActionBar()).setTitle(editMode ? "修改租客信息" : "租客添加");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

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

        imIdCardFront = findViewById(R.id.im_id_card_front);
        imIdCardBack = findViewById(R.id.im_id_card_back);
        frontHint = findViewById(R.id.fl_front_hint);
        backHint = findViewById(R.id.fl_back_hint);

        TextView tvTitle = findViewById(R.id.tv_tenant_set_title);
        tvPhotoRequired = findViewById(R.id.tv_photo_required);
        buSave = findViewById(R.id.bu_tenant_add_set);
        if (editMode) {
            tvTitle.setText("修改租客信息");
            buSave.setText("保存修改");
            // 编辑时照片可以不重新上传，去掉「必填」标记
            tvPhotoRequired.setVisibility(View.GONE);
        }

        // 性别使用下拉选择，避免手输错别字
        String[] sexItems = new String[]{"男", "女"};
        ArrayAdapter<String> sexAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, sexItems);
        ((MaterialAutoCompleteTextView) etTenantSex).setAdapter(sexAdapter);

        if (editMode) {
            prefillFromTenant();
        } else {
            prefillFromRoom();
        }

        // 改内容时自动清掉上一次的红色提示，避免提示一直挂在输入框下面
        clearErrorOnInput(tilName, etTenantName);
        clearErrorOnInput(tilIdCard, etIdCard);
        clearErrorOnInput(tilPhone, etTenantPhone);
        clearErrorOnInput(tilSex, etTenantSex);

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

    /** 编辑模式：把已有的租客 / 费用 / 当前租约回填到表单。 */
    private void prefillFromTenant() {
        try (Cursor cursor = db.rawQuery(
                "SELECT tenant_name, tenant_sex, tenant_phone, tenant_id_card, " +
                        "tenant_id_card_img_front, tenant_id_card_img_back " +
                        "FROM tenant WHERE tenant_id = ?", new String[]{tenantId})) {
            if (cursor.moveToFirst()) {
                etTenantName.setText(nz(cursor.getString(0)));
                etTenantSex.setText(nz(cursor.getString(1)));
                etTenantPhone.setText(nz(cursor.getString(2)));
                etIdCard.setText(nz(cursor.getString(3)));
                imIdCardFrontPath = cursor.getString(4);
                imIdCardBackPath = cursor.getString(5);
                showSavedImage(imIdCardFrontPath, imIdCardFront, frontHint);
                showSavedImage(imIdCardBackPath, imIdCardBack, backHint);
            }
        }

        boolean hasRent = false;
        try (Cursor profile = db.rawQuery("SELECT monthly_rent, deposit, note " +
                "FROM tenant_profile WHERE tenant_id = ?", new String[]{tenantId})) {
            if (profile.moveToFirst()) {
                if (!profile.isNull(0)) {
                    etTenantRent.setText(numberText(profile.getDouble(0)));
                    hasRent = true;
                }
                if (!profile.isNull(1)) {
                    etTenantDeposit.setText(numberText(profile.getDouble(1)));
                }
                etTenantNote.setText(nz(profile.getString(2)));
            }
        }

        // 优先回填仍在租的那条租约；都退租了就回填最近一条
        String sql = "SELECT rtg.room_id, rtg.come_date, r.room_name, r.rent " +
                "FROM room_t_group rtg LEFT JOIN room r ON r.room_id = rtg.room_id " +
                "WHERE rtg.tenant_id = ? " +
                "ORDER BY IFNULL(rtg.is_leave, 1) ASC, rtg.come_date DESC LIMIT 1;";
        try (Cursor lease = db.rawQuery(sql, new String[]{tenantId})) {
            if (lease.moveToFirst()) {
                editRoomId = lease.getString(0);
                editComeDate = lease.getString(1);
                String roomName = lease.getString(2);
                etAddCheckInDate.setText(nz(editComeDate));
                if (!TextUtils.isEmpty(roomName)) {
                    tvRoom.setText("房间 " + roomName);
                }
                // 没有单独记录月租金时，沿用房间租金，方便房东直接改
                if (!hasRent && !lease.isNull(3)) {
                    double rent = lease.getDouble(3);
                    if (rent > 0) {
                        etTenantRent.setText(numberText(rent));
                    }
                }
            }
        }
    }

    /** 回填历史照片：文件还在就显示，文件丢了就保留路径并提示重新上传。 */
    private void showSavedImage(String path, ImageView imageView, View hint) {
        if (TextUtils.isEmpty(path) || !new File(path).exists()) {
            return;
        }
        imageView.setImageBitmap(loadPreview(path));
        hint.setVisibility(View.GONE);
    }

    /** 金额去掉多余的小数位：600.0 显示成 600。 */
    private String numberText(double value) {
        return value == Math.floor(value) && !Double.isInfinite(value)
                ? String.valueOf((long) value)
                : String.valueOf(value);
    }

    private String nz(String value) {
        return value == null ? "" : value;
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
        boolean editMode = !TextUtils.isEmpty(tenantId);

        boolean valid = check(tilName, tenantName, "请输入租客姓名");
        valid &= check(tilIdCard, idCard, "请输入身份证号");
        valid &= check(tilPhone, tenantPhone, "请输入手机号");
        valid &= check(tilSex, tenantSex, "请选择性别");
        valid &= check(tilDate, comeDate, "请选择入住日期");
        if (!valid) return;

        // 编辑时照片可以不重新上传，沿用原来的图
        if (!editMode && (TextUtils.isEmpty(imIdCardFrontPath)
                || TextUtils.isEmpty(imIdCardBackPath))) {
            Toast.makeText(this, "请上传身份证正反面照片", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!editMode && roomId == null) {
            Toast.makeText(this, "房间信息缺失，请返回重试", Toast.LENGTH_SHORT).show();
            return;
        }

        String updatedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",
                Locale.getDefault()).format(new java.util.Date());
        String rentText = text(etTenantRent);
        String depositText = text(etTenantDeposit);
        String note = text(etTenantNote);

        if (editMode) {
            updateTenant(tenantName, idCard, tenantPhone, tenantSex, comeDate,
                    rentText, depositText, note, updatedAt);
        } else {
            insertTenant(tenantName, idCard, tenantPhone, tenantSex, comeDate,
                    rentText, depositText, note, updatedAt);
        }
    }

    private void insertTenant(String tenantName, String idCard, String tenantPhone,
                              String tenantSex, String comeDate, String rentText,
                              String depositText, String note, String updatedAt) {
        String newTenantId = UUID.randomUUID().toString();

        db.beginTransaction();
        try {
            db.execSQL("INSERT INTO tenant (tenant_id, tenant_id_card, tenant_name, tenant_sex, " +
                            "tenant_phone, tenant_id_card_img_front, tenant_id_card_img_back) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?);",
                    new Object[]{newTenantId, idCard, tenantName, tenantSex, tenantPhone,
                            imIdCardFrontPath, imIdCardBackPath});

            db.execSQL("INSERT INTO room_t_group (room_id, tenant_id, come_date) VALUES (?, ?, ?);",
                    new Object[]{roomId, newTenantId, comeDate});

            // 月租金 / 押金 / 备注存在新增的 tenant_profile 表，不动 tenant 表结构
            db.execSQL("INSERT INTO tenant_profile (tenant_id, monthly_rent, deposit, note, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?);",
                    new Object[]{newTenantId, toDouble(rentText), toDouble(depositText), note, updatedAt});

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

    /**
     * 修改租客：只改这一个租客的记录，不动表结构。
     *
     * <p>入住日期只更新详情页展示的那一条租约（room_id + 原入住日期定位），
     * 换过房间的历史租约不会被一起改掉。</p>
     */
    private void updateTenant(String tenantName, String idCard, String tenantPhone,
                              String tenantSex, String comeDate, String rentText,
                              String depositText, String note, String updatedAt) {
        if (idCardUsedByOther(idCard)) {
            tilIdCard.setError("该身份证号已被其他租客使用");
            Toast.makeText(this, "该身份证号已被其他租客使用", Toast.LENGTH_LONG).show();
            return;
        }

        db.beginTransaction();
        try {
            db.execSQL("UPDATE tenant SET tenant_id_card = ?, tenant_name = ?, tenant_sex = ?, " +
                            "tenant_phone = ?, tenant_id_card_img_front = ?, " +
                            "tenant_id_card_img_back = ? WHERE tenant_id = ?;",
                    new Object[]{idCard, tenantName, tenantSex, tenantPhone,
                            imIdCardFrontPath, imIdCardBackPath, tenantId});

            db.execSQL("INSERT OR REPLACE INTO tenant_profile " +
                            "(tenant_id, monthly_rent, deposit, note, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?);",
                    new Object[]{tenantId, toDouble(rentText), toDouble(depositText), note, updatedAt});

            if (!TextUtils.isEmpty(editRoomId) && !TextUtils.isEmpty(editComeDate)
                    && !comeDate.equals(editComeDate)) {
                db.execSQL("UPDATE room_t_group SET come_date = ? " +
                                "WHERE tenant_id = ? AND room_id = ? AND come_date = ?;",
                        new Object[]{comeDate, tenantId, editRoomId, editComeDate});
                editComeDate = comeDate;
            }

            db.setTransactionSuccessful();
            Toast.makeText(this, "租客信息已更新", Toast.LENGTH_SHORT).show();
            finish();
        } catch (SQLiteConstraintException e) {
            Toast.makeText(this, "该身份证号已被其他租客使用", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "保存失败，请重试", Toast.LENGTH_LONG).show();
        } finally {
            db.endTransaction();
        }
    }

    /** 身份证号唯一：修改时要排除租客自己。 */
    private boolean idCardUsedByOther(String idCard) {
        if (TextUtils.isEmpty(idCard)) return false;
        try (Cursor cursor = db.rawQuery(
                "SELECT tenant_id FROM tenant WHERE tenant_id_card = ? AND tenant_id <> ?",
                new String[]{idCard, tenantId})) {
            return cursor.moveToFirst();
        }
    }

    private void clearErrorOnInput(TextInputLayout layout, EditText editText) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                layout.setError(null);
            }
        });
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
