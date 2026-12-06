package com.example.house_mag.utils;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AbsListView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.house_mag.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 身份证等图片选择工具。
 *
 * <p>支持四种来源：拍照、系统相册（Android 13+ 为照片选择器，无需存储权限）、
 * 微信保存到手机的图片、系统文件选择器。</p>
 *
 * <p>所有图片都会被压缩（长边 1600px，JPEG 质量自适应，单张不超过 1.5MB），
 * 并按 EXIF 修正方向后复制到应用私有目录 {@code Android/data/<pkg>/files/Pictures}，
 * 数据库里只保存绝对路径，因此不会因为系统回收 URI 权限而失效。</p>
 */
public class ImagePickerUtil {

    public interface Listener {
        /** 图片已经保存到应用目录，可以直接入库。 */
        void onPicked(String savedPath);
    }

    private static final int MAX_DIM = 1600;
    private static final int THUMB_DIM = 260;
    /** 单张图片上限 1.5MB。 */
    private static final long MAX_BYTES = 1536L * 1024L;
    /** 质量递减尝试，先保证画质，超了再逐级降。 */
    private static final int[] QUALITY_STEPS = {88, 82, 76, 70, 62, 54, 46};

    private final AppCompatActivity activity;
    private final Listener listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private File cameraFile;

    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher;
    private final ActivityResultLauncher<Uri> cameraLauncher;
    private final ActivityResultLauncher<String[]> documentLauncher;
    private final ActivityResultLauncher<String> cameraPermissionLauncher;
    private final ActivityResultLauncher<String> mediaPermissionLauncher;

    private boolean pendingWeChat;

    public ImagePickerUtil(AppCompatActivity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;

        galleryLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        handleUri(uri);
                    }
                });

        cameraLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && cameraFile != null) {
                        handleUri(Uri.fromFile(cameraFile));
                    } else if (cameraFile != null) {
                        // 用户取消拍照，删掉空文件
                        //noinspection ResultOfMethodCallIgnored
                        cameraFile.delete();
                    }
                });

        documentLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        handleUri(uri);
                    }
                });

        cameraPermissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchCamera();
                    } else {
                        toast("没有相机权限，无法拍照");
                    }
                });

        mediaPermissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        if (pendingWeChat) {
                            pendingWeChat = false;
                            openWeChat();
                        }
                    } else {
                        pendingWeChat = false;
                        toast("没有读取图片权限，请改用文件选择");
                        openFilePicker();
                    }
                });
    }

    // ==================================================================
    // 入口
    // ==================================================================

    /** 弹出底部选择面板。 */
    public void show() {
        final BottomSheetDialog sheet = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.sheet_pick_image, null);
        sheet.setContentView(view);

        view.findViewById(R.id.tv_cancel).setOnClickListener(v -> sheet.dismiss());

        view.findViewById(R.id.row_camera).setOnClickListener(v -> {
            sheet.dismiss();
            ensureCameraPermission();
        });

        view.findViewById(R.id.row_gallery).setOnClickListener(v -> {
            sheet.dismiss();
            openGallery();
        });

        view.findViewById(R.id.row_wechat).setOnClickListener(v -> {
            sheet.dismiss();
            openWeChat();
        });

        view.findViewById(R.id.row_files).setOnClickListener(v -> {
            sheet.dismiss();
            openFilePicker();
        });

        sheet.show();
    }

    /** Activity 销毁时释放线程池。 */
    public void release() {
        executor.shutdownNow();
    }

    // ==================================================================
    // 各来源
    // ==================================================================

    private void openGallery() {
        galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void openFilePicker() {
        documentLauncher.launch(new String[]{"image/*"});
    }

    private void ensureCameraPermission() {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        File dir = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir == null) {
            toast("存储不可用，无法拍照");
            return;
        }
        if (!dir.exists() && !dir.mkdirs()) {
            toast("无法创建图片目录");
            return;
        }
        cameraFile = new File(dir, "CAM_" + System.currentTimeMillis() + ".jpg");
        try {
            Uri uri = FileProvider.getUriForFile(activity,
                    activity.getPackageName() + ".fileprovider", cameraFile);
            cameraLauncher.launch(uri);
        } catch (Exception e) {
            toast("无法打开相机");
        }
    }

    private void openWeChat() {
        if (!hasMediaPermission()) {
            pendingWeChat = true;
            mediaPermissionLauncher.launch(mediaPermission());
            return;
        }
        executor.execute(() -> {
            final List<Uri> images = queryWeChatImages();
            handler.post(() -> {
                if (images.isEmpty()) {
                    showWeChatEmptyDialog();
                } else {
                    showWeChatGrid(images);
                }
            });
        });
    }

    private boolean hasMediaPermission() {
        String permission = mediaPermission();
        return ContextCompat.checkSelfPermission(activity, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private String mediaPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_IMAGES;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    /** 查询相册中属于微信的图片（微信保存图片时一般放在 WeiXin / 微信 相册下）。 */
    private List<Uri> queryWeChatImages() {
        List<Uri> result = new ArrayList<>();
        String[] projection = {MediaStore.Images.Media._ID};
        String[] patterns = {"%weixin%", "%wechat%", "%微信%", "%micromsg%"};
        StringBuilder selection = new StringBuilder();
        for (int i = 0; i < patterns.length; i++) {
            if (i > 0) selection.append(" OR ");
            selection.append(MediaStore.Images.Media.BUCKET_DISPLAY_NAME).append(" LIKE ?");
        }
        String order = MediaStore.Images.Media.DATE_ADDED + " DESC";

        ContentResolver resolver = activity.getContentResolver();
        try (Cursor cursor = resolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection, selection.toString(), patterns, order)) {
            if (cursor != null) {
                int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                while (cursor.moveToNext() && result.size() < 60) {
                    long id = cursor.getLong(idColumn);
                    result.add(ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id));
                }
            }
        } catch (Exception ignored) {
            // 部分机型不允许按相册名查询，交给文件选择兜底
        }
        return result;
    }

    private void showWeChatGrid(List<Uri> images) {
        GridView grid = new GridView(activity);
        int padding = dp(6);
        grid.setPadding(padding, padding, padding, padding);
        grid.setNumColumns(4);
        grid.setHorizontalSpacing(dp(4));
        grid.setVerticalSpacing(dp(4));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        // 高度按行数自适应，图片很少时不要留一大片空白
        int rows = Math.min(4, (images.size() + 3) / 4);
        int height = rows * dp(84) + Math.max(0, rows - 1) * dp(4) + padding * 2;
        grid.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, height));

        WeChatAdapter adapter = new WeChatAdapter(images);
        grid.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("微信图片")
                .setMessage("选择一张作为身份证照片")
                .setView(grid)
                .setNegativeButton("取消", null)
                .create();

        grid.setOnItemClickListener((parent, view, position, id) -> {
            dialog.dismiss();
            handleUri(images.get(position));
        });
        dialog.show();
    }

    private void showWeChatEmptyDialog() {
        new AlertDialog.Builder(activity)
                .setTitle("没有找到微信图片")
                .setMessage("微信里的图片需要先保存到手机：在微信中长按图片 → 保存到手机。\n保存后再回来选择，或直接从文件中选择。")
                .setPositiveButton("从文件选择", (d, w) -> openFilePicker())
                .setNegativeButton("取消", null)
                .show();
    }

    private class WeChatAdapter extends BaseAdapter {
        private final List<Uri> data;

        WeChatAdapter(List<Uri> data) {
            this.data = data;
        }

        @Override
        public int getCount() {
            return data.size();
        }

        @Override
        public Object getItem(int position) {
            return data.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView imageView;
            if (convertView instanceof ImageView) {
                imageView = (ImageView) convertView;
            } else {
                imageView = new ImageView(activity);
                imageView.setLayoutParams(new AbsListView.LayoutParams(dp(84), dp(84)));
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageView.setBackgroundColor(0xFFF1F3F4);
                imageView.setContentDescription("微信图片");
            }

            final Uri uri = data.get(position);
            imageView.setTag(uri);
            imageView.setImageDrawable(null);

            executor.execute(() -> {
                final Bitmap bitmap = decodeThumb(uri);
                handler.post(() -> {
                    if (bitmap != null && uri.equals(imageView.getTag())) {
                        imageView.setImageBitmap(bitmap);
                    }
                });
            });
            return imageView;
        }
    }

    // ==================================================================
    // 读取 / 压缩 / 保存
    // ==================================================================

    private void handleUri(final Uri uri) {
        executor.execute(() -> {
            try {
                final String path = copyToAppDir(uri);
                handler.post(() -> listener.onPicked(path));
            } catch (Exception e) {
                handler.post(() -> toast("图片读取失败，请换一张试试"));
            } finally {
                // 相机临时文件用完即删
                if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                    File file = new File(uri.getPath());
                    if (file.getName().startsWith("CAM_")) {
                        //noinspection ResultOfMethodCallIgnored
                        file.delete();
                    }
                }
            }
        });
    }

    private String copyToAppDir(Uri uri) throws IOException {
        ContentResolver resolver = activity.getContentResolver();

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) throw new IOException("无法打开图片");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("图片格式不支持");
        }

        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= MAX_DIM
                && bounds.outHeight / (sample * 2) >= MAX_DIM) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) throw new IOException("无法打开图片");
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("图片解码失败");

        bitmap = applyExif(bitmap, readOrientation(uri));
        bitmap = scaleDown(bitmap);

        File dir = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir == null) throw new IOException("存储不可用");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建图片目录");

        File outFile = new File(dir, "IMG_" + UUID.randomUUID() + ".jpg");
        try {
            saveJpeg(bitmap, outFile);
        } finally {
            bitmap.recycle();
        }
        return outFile.getAbsolutePath();
    }

    /**
     * 写 JPEG，保证文件不超过 {@link #MAX_BYTES}：
     * 先按质量递减压到 1.5MB 以内，实在压不下去再缩小尺寸重来。
     */
    private void saveJpeg(Bitmap source, File outFile) throws IOException {
        Bitmap current = source;
        boolean currentIsCopy = false;
        try {
            for (int round = 0; round < 4; round++) {
                byte[] data = compressToLimit(current);
                if (data.length <= MAX_BYTES || round == 3) {
                    try (FileOutputStream out = new FileOutputStream(outFile)) {
                        out.write(data);
                    }
                    return;
                }

                int maxSide = Math.max(current.getWidth(), current.getHeight());
                int target = Math.round(maxSide * 0.75f);
                if (target < 720) {
                    // 已经很小了还没压下来，只能用最低质量兜底
                    try (FileOutputStream out = new FileOutputStream(outFile)) {
                        out.write(compressToLimit(current));
                    }
                    return;
                }
                float ratio = target / (float) maxSide;
                Bitmap scaled = Bitmap.createScaledBitmap(current,
                        Math.max(1, Math.round(current.getWidth() * ratio)),
                        Math.max(1, Math.round(current.getHeight() * ratio)), true);
                if (currentIsCopy && current != scaled) {
                    current.recycle();
                }
                current = scaled;
                currentIsCopy = true;
            }
        } finally {
            if (currentIsCopy && current != source) {
                current.recycle();
            }
        }
    }

    private byte[] compressToLimit(Bitmap bitmap) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        for (int quality : QUALITY_STEPS) {
            buffer.reset();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, buffer);
            if (buffer.size() <= MAX_BYTES) {
                break;
            }
        }
        return buffer.toByteArray();
    }

    private int readOrientation(Uri uri) {
        try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
            if (in == null) return ExifInterface.ORIENTATION_NORMAL;
            ExifInterface exif = new ExifInterface(in);
            return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private Bitmap applyExif(Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1, -1);
                break;
            default:
                return bitmap;
        }
        try {
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) {
                bitmap.recycle();
            }
            return rotated;
        } catch (OutOfMemoryError | IllegalArgumentException e) {
            return bitmap;
        }
    }

    private Bitmap scaleDown(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int max = Math.max(width, height);
        if (max <= MAX_DIM) return bitmap;

        float ratio = MAX_DIM / (float) max;
        Bitmap scaled = Bitmap.createScaledBitmap(bitmap,
                Math.max(1, Math.round(width * ratio)),
                Math.max(1, Math.round(height * ratio)), true);
        if (scaled != bitmap) bitmap.recycle();
        return scaled;
    }

    private Bitmap decodeThumb(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0) return null;

            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= THUMB_DIM
                    && bounds.outHeight / (sample * 2) >= THUMB_DIM) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                return BitmapFactory.decodeStream(in, null, options);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
