package com.example.house_mag.src;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.utils.ImageUtil;
import com.example.house_mag.widget.ZoomImageView;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 身份证照片全屏预览：双指缩放、双击放大、放大后拖动。
 *
 * <p>入参：{@code path}（文件绝对路径）、{@code label}（例如「身份证人像面」）。</p>
 */
public class ImagePreview extends AppCompatActivity {

    /** 预览图长边上限，身份证小字 2400px 足够看清。 */
    private static final int MAX_DECODE_SIDE = 2400;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ZoomImageView imageView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_preview);

        imageView = findViewById(R.id.preview_image);
        ProgressBar progress = findViewById(R.id.preview_progress);
        TextView label = findViewById(R.id.preview_label);
        ImageButton close = findViewById(R.id.preview_close);

        close.setOnClickListener(v -> finish());

        String path = getIntent().getStringExtra("path");
        String labelText = getIntent().getStringExtra("label");
        if (!TextUtils.isEmpty(labelText)) {
            label.setText(labelText);
        }

        if (TextUtils.isEmpty(path) || !new File(path).exists()) {
            Toast.makeText(this, "照片不存在或已被清理", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        executor.execute(() -> {
            Bitmap bitmap = ImageUtil.decodeForPreview(path, MAX_DECODE_SIDE);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                progress.setVisibility(View.GONE);
                if (bitmap == null) {
                    Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                imageView.setImageBitmap(bitmap);
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        if (imageView != null) {
            imageView.setImageDrawable(null);
        }
    }
}
