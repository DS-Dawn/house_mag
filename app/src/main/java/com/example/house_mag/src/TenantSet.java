package com.example.house_mag.src;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.icu.util.Calendar;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class TenantSet extends AppCompatActivity {

    private SQLiteDatabase db;
    private ImageView currentSelectedImageView; // 用于记录当前操作的ImageView
    private static final int REQUEST_CAMERA = 1;
    private static final int REQUEST_GALLERY = 2;
    private static final int PERMISSION_REQUEST_CODE = 100;
    private String currentPhotoPath;
    private String imIdCardFrontPath;
    private String imIdCardBackPath;
    private String imgPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tenant_set);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租客添加");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Intent intent = getIntent();
        String roomId = intent.getStringExtra("roomId");

        DatabaseHelper dbHelper = new DatabaseHelper(TenantSet.this);
        db = dbHelper.getWritableDatabase();

        Button button = findViewById(R.id.bu_tenant_add_set);
        EditText etTenantName = findViewById(R.id.et_add_tenant_name);
        EditText etIdCard = findViewById(R.id.et_add_id_card);
        EditText etTenantPhone = findViewById(R.id.et_add_tenant_phone);
        EditText etTenantSex = findViewById(R.id.et_add_tenant_sex);
        EditText etAddCheckInDate = findViewById(R.id.et_add_check_in_date);
        ImageView imIdCardFront = findViewById(R.id.im_id_card_front);
        ImageView imIdCardBack = findViewById(R.id.im_id_card_back);

        imIdCardFront.setOnClickListener(view -> {
            currentSelectedImageView = imIdCardFront;
            selectImage();
        });

        imIdCardBack.setOnClickListener(view -> {
            currentSelectedImageView = imIdCardBack;
            selectImage();
        });

        etAddCheckInDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePicker = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
                // 格式化日期为 yyyy-MM-dd
                String formattedDate = String.format(Locale.getDefault(),
                        "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay);
                etAddCheckInDate.setText(formattedDate);
            }, year, month, day);

            datePicker.show();
        });

        button.setOnClickListener(view -> {
            String tenantName = etTenantName.getText().toString();
            String idCard = etIdCard.getText().toString();
            String tenantPhone = etTenantPhone.getText().toString();
            String tenantSex = etTenantSex.getText().toString();
            String tenantId = UUID.randomUUID().toString();
            String comeDate = etAddCheckInDate.getText().toString();

            if(!Objects.equals(tenantName, "") &&
                    !Objects.equals(idCard, "") &&
                    !Objects.equals(tenantPhone, "") &&
                    !Objects.equals(tenantSex, "") &&
                    !Objects.equals(comeDate, "") &&
                    !Objects.equals(imIdCardFrontPath, "") &&
                    !Objects.equals(imIdCardBackPath, "")){
                db.beginTransaction();
                try {
                    // 执行插入操作
                    db.execSQL("INSERT INTO tenant (tenant_id, tenant_id_card, tenant_name, tenant_sex, tenant_phone, tenant_id_card_img_front, tenant_id_card_img_back) \n" +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?);",
                            new Object[]{tenantId, idCard, tenantName, tenantSex, tenantPhone, imIdCardFrontPath, imIdCardBackPath});

                    db.execSQL("INSERT INTO room_t_group (room_id, tenant_id, come_date) VALUES (?, ?, ?);",
                            new Object[]{roomId, tenantId, comeDate});
                    db.setTransactionSuccessful(); // 标记事务成功
                } catch (Exception e) {
                    Log.e("Database_Error", "插入数据失败: " + e.getMessage());
                } finally {
                    db.endTransaction(); // 结束事务
                    db.close(); // 关闭数据库连接
                }
                finish();
            }
            else {
                Toast.makeText(this, "填写不能为空！", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null && db.isOpen()) {
            db.close();
        }
    }

    // 启动图片选择
    private void selectImage() {
        final CharSequence[] options = {"拍照", "相册", "取消"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("选择图片");
        builder.setItems(options, (dialog, which) -> {
            if (options[which].equals("拍照")) {
                if (checkCameraPermission()) {
                    openCamera();
                }
            } else if (options[which].equals("相册")) {
                if (checkStoragePermission()) {
                    openGallery();
                }
            }
        });
        builder.show();
    }

    // 检查权限
    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_REQUEST_CODE);
            return false;
        }
        return true;
    }

    private boolean checkStoragePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSION_REQUEST_CODE);
            return false;
        }
        return true;
    }

    // 处理权限请求结果
    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == PERMISSION_REQUEST_CODE) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                selectImage();
            }
        }
    }

    // 打开相机
    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        File photoFile = createImageFile();
        if (photoFile != null) {
            Uri photoURI = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider",
                    photoFile);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
            startActivityForResult(takePictureIntent, REQUEST_CAMERA);
        }
    }

    // 创建临时图片文件
    private File createImageFile() {
        String imageId = UUID.randomUUID().toString();
        String imageFileName = "JPEG_" + imageId;
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = null;
        try {
            image = File.createTempFile(imageFileName, ".jpg", storageDir);
            currentPhotoPath = image.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return image;
    }

    // 打开相册
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_GALLERY);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_CAMERA) {
                // 直接使用保存的文件路径
                File file = new File(currentPhotoPath);
                String path = file.getAbsolutePath();
                showImgAndSave(path);
            } else if (requestCode == REQUEST_GALLERY) {
                Uri selectedImage = data.getData();
                String path = getPathFromUri(selectedImage);
                if(Objects.equals(null, path)){
                    Toast.makeText(this, "path地址为空！", Toast.LENGTH_SHORT).show();
                }
                // 保存到本地并获取路径
                path = saveImageToLocal(path);
                showImgAndSave(path);
            }
        }
    }

    // 显示图片
    private void showImgAndSave(String path){
        ImageView imIdCardFront = findViewById(R.id.im_id_card_front);
        ImageView imIdCardBack = findViewById(R.id.im_id_card_back);
        if(currentSelectedImageView == imIdCardFront){
            imIdCardFrontPath = path;
        }
        else if(currentSelectedImageView == imIdCardBack){
            imIdCardBackPath = path;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2; // 缩小为原图的1/2
        Bitmap scaledBitmap = BitmapFactory.decodeFile(path, options);
        currentSelectedImageView.setImageBitmap(scaledBitmap);
    }

    // 从URI获取真实路径
    private String getPathFromUri(Uri uri) {
        String[] projection = {MediaStore.Images.Media.DATA};
        Cursor cursor = getContentResolver().query(uri, projection, null, null, null);
        if (cursor != null) {
            int column_index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
            cursor.moveToFirst();
            String path = cursor.getString(column_index);
            cursor.close();
            return path;
        }
        return uri.getPath(); // 备用方案
    }

    // 保存到应用公有目录
    private String saveImageToLocal(String sourcePath) {
        try {
            String imageId = UUID.randomUUID().toString();
            File sourceFile = new File(sourcePath);
            String fileName = "IMG_" + imageId + ".jpg";
            File destFile = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), fileName);

            InputStream in = new FileInputStream(sourceFile);
            OutputStream out = new FileOutputStream(destFile);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            in.close();
            out.close();
            return destFile.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "图片转存出现错误！", Toast.LENGTH_SHORT).show();
            return null;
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