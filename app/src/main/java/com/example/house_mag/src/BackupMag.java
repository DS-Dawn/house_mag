package com.example.house_mag.src;

import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.utils.BackupManager;
import com.example.house_mag.utils.ShareUtils;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 备份管理：把数据库 + 身份证照片打包成 zip 保存 / 分享，并支持从 zip 或 .db 导入还原。
 *
 * <p>导入是「按表覆盖」而不是替换数据库文件：不需要重启 App，
 * 也不会破坏表结构，老版本备份可以直接导入。</p>
 */
public class BackupMag extends AppCompatActivity {

    private TextView tvDbVersion;
    private TextView tvStatHouses;
    private TextView tvStatRooms;
    private TextView tvStatTenants;
    private TextView tvDbSize;
    private TextView tvImageInfo;
    private TextView tvModeAll;
    private TextView tvModeDb;
    private TextView tvBackupHint;
    private TextView tvProgress;
    private TextView tvRecordCount;
    private TextView tvRecordsEmpty;
    private LinearLayout progressRow;
    private LinearLayout recordsContainer;
    private MaterialButton btnBackup;
    private MaterialButton btnSave;
    private MaterialButton btnImport;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private BackupManager.Stats stats = new BackupManager.Stats();
    private BackupManager.Prepared pending;
    private boolean includeImages = true;
    private boolean busy;

    private ActivityResultLauncher<String[]> importLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.backup_mag);

        Objects.requireNonNull(getSupportActionBar()).setTitle("备份管理");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        tvDbVersion = findViewById(R.id.tv_db_version);
        tvStatHouses = findViewById(R.id.tv_stat_houses);
        tvStatRooms = findViewById(R.id.tv_stat_rooms);
        tvStatTenants = findViewById(R.id.tv_stat_tenants);
        tvDbSize = findViewById(R.id.tv_db_size);
        tvImageInfo = findViewById(R.id.tv_image_info);
        tvModeAll = findViewById(R.id.tv_mode_all);
        tvModeDb = findViewById(R.id.tv_mode_db);
        tvBackupHint = findViewById(R.id.tv_backup_hint);
        tvProgress = findViewById(R.id.tv_progress);
        tvRecordCount = findViewById(R.id.tv_record_count);
        tvRecordsEmpty = findViewById(R.id.tv_records_empty);
        progressRow = findViewById(R.id.progress_row);
        recordsContainer = findViewById(R.id.ll_records);
        btnBackup = findViewById(R.id.btn_backup);
        btnSave = findViewById(R.id.btn_save);
        btnImport = findViewById(R.id.btn_import);

        importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        inspect(uri);
                    }
                });

        tvModeAll.setOnClickListener(view -> {
            if (includeImages) return;
            includeImages = true;
            applyMode();
        });
        tvModeDb.setOnClickListener(view -> {
            if (!includeImages) return;
            includeImages = false;
            applyMode();
        });

        btnBackup.setOnClickListener(view -> startBackup(true));
        btnSave.setOnClickListener(view -> startBackup(false));
        btnImport.setOnClickListener(view -> {
            if (busy) return;
            importLauncher.launch(new String[]{"*/*"});
        });

        applyMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAll();
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        if (pending != null) {
            pending.cleanup();
            pending = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ==================================================================
    // 本机数据 / 备份记录
    // ==================================================================

    private void refreshAll() {
        refreshStats();
        refreshRecords();
    }

    private void refreshStats() {
        executor.execute(() -> {
            final BackupManager.Stats scanned = BackupManager.scan(getApplicationContext());
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                stats = scanned;
                renderStats();
            });
        });
    }

    private void renderStats() {
        tvStatHouses.setText(String.format(Locale.getDefault(), "%d", stats.houses));
        tvStatRooms.setText(String.format(Locale.getDefault(), "%d", stats.rooms));
        tvStatTenants.setText(String.format(Locale.getDefault(), "%d", stats.tenants));
        tvDbSize.setText(BackupManager.formatSize(stats.dbBytes));
        tvDbVersion.setText(String.format(Locale.getDefault(), "数据库 v%d", stats.dbVersion));
        if (stats.imageCount == 0) {
            tvImageInfo.setText("0 张");
        } else {
            tvImageInfo.setText(String.format(Locale.getDefault(), "%d 张 · %s",
                    stats.imageCount, BackupManager.formatSize(stats.imageBytes)));
        }
        updateBackupHint();
    }

    private void updateBackupHint() {
        if (stats.imageCount == 0) {
            tvBackupHint.setText("本机还没有身份证照片，备份包里只有数据库。");
            return;
        }
        if (includeImages) {
            tvBackupHint.setText(String.format(Locale.getDefault(),
                    "将包含 %d 张照片（约 %s），备份包会大一些。",
                    stats.imageCount, BackupManager.formatSize(stats.imageBytes)));
        } else {
            tvBackupHint.setText(String.format(Locale.getDefault(),
                    "只打包数据库（约 %s），%d 张照片不会备份。",
                    BackupManager.formatSize(stats.dbBytes), stats.imageCount));
        }
    }

    private void applyMode() {
        tvModeAll.setBackgroundResource(includeImages
                ? R.drawable.bg_segment_selected : R.drawable.bg_segment_normal);
        tvModeAll.setTextColor(ContextCompat.getColor(this,
                includeImages ? R.color.white : R.color.text_secondary));
        tvModeAll.setTypeface(includeImages ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);

        tvModeDb.setBackgroundResource(includeImages
                ? R.drawable.bg_segment_normal : R.drawable.bg_segment_selected);
        tvModeDb.setTextColor(ContextCompat.getColor(this,
                includeImages ? R.color.text_secondary : R.color.white));
        tvModeDb.setTypeface(includeImages ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);

        updateBackupHint();
    }

    private void refreshRecords() {
        List<File> files = BackupManager.listBackups(this);
        recordsContainer.removeAllViews();
        tvRecordCount.setText(String.format(Locale.getDefault(), "%d 个", files.size()));
        tvRecordsEmpty.setVisibility(files.isEmpty() ? View.VISIBLE : View.GONE);

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        for (File file : files) {
            View row = getLayoutInflater().inflate(R.layout.item_backup_record,
                    recordsContainer, false);
            TextView name = row.findViewById(R.id.tv_record_name);
            TextView meta = row.findViewById(R.id.tv_record_meta);

            name.setText(displayName(file));
            meta.setText(String.format(Locale.getDefault(), "%s · %s",
                    format.format(new Date(file.lastModified())),
                    BackupManager.formatSize(file.length())));

            row.setOnClickListener(view -> shareFile(file));
            row.setOnLongClickListener(view -> {
                confirmDelete(file);
                return true;
            });
            recordsContainer.addView(row);
        }
    }

    /** 导入前自动备份用中文名显示，其它直接显示文件名。 */
    private String displayName(File file) {
        if (file.getName().startsWith(BackupManager.PRE_IMPORT_PREFIX)) {
            return "导入前自动备份";
        }
        return file.getName();
    }

    private void shareFile(File file) {
        if (!file.isFile()) {
            toast("备份文件已不存在");
            refreshRecords();
            return;
        }
        ShareUtils.shareFile(this, file, "application/octet-stream", "发送备份文件");
    }

    private void confirmDelete(File file) {
        new AlertDialog.Builder(this)
                .setTitle("删除备份")
                .setMessage("确定删除「" + displayName(file) + "」吗？删除后无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    if (file.delete()) {
                        toast("已删除");
                    } else {
                        toast("删除失败");
                    }
                    refreshRecords();
                })
                .show();
    }

    // ==================================================================
    // 备份
    // ==================================================================

    private void startBackup(boolean share) {
        if (busy) return;
        final boolean withImages = includeImages;
        setBusy(withImages ? "正在打包数据库和照片…" : "正在打包数据库…");

        executor.execute(() -> {
            try {
                File zip = BackupManager.createBackup(getApplicationContext(), withImages);
                String savedPath = null;
                if (!share) {
                    savedPath = BackupManager.publishToDownloads(getApplicationContext(), zip);
                }
                final String saved = savedPath;
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(null);
                    refreshAll();
                    if (share) {
                        ShareUtils.shareFile(this, zip, "application/octet-stream", "发送备份文件");
                    } else {
                        toast("已保存到 " + saved);
                    }
                });
            } catch (Exception e) {
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(null);
                    toast("备份失败：" + message(e));
                });
            }
        });
    }

    // ==================================================================
    // 导入
    // ==================================================================

    private void inspect(final Uri uri) {
        setBusy("正在读取备份文件…");
        executor.execute(() -> {
            try {
                final BackupManager.Prepared prepared =
                        BackupManager.prepare(getApplicationContext(), uri);
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        prepared.cleanup();
                        return;
                    }
                    setBusy(null);
                    pending = prepared;
                    showImportConfirm(prepared);
                });
            } catch (final Exception e) {
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(null);
                    toast(message(e));
                });
            }
        });
    }

    private void showImportConfirm(final BackupManager.Prepared prepared) {
        BackupManager.BackupInfo info = prepared.info;
        String created = info.createdAt == null || info.createdAt.isEmpty()
                ? "未知" : info.createdAt;
        StringBuilder content = new StringBuilder();
        content.append("房产 ").append(info.houses).append(" 套 · 房间 ")
                .append(info.rooms).append(" 间 · 在租租客 ")
                .append(info.tenants).append(" 位");
        if (info.images > 0) {
            content.append("\n照片 ").append(info.images).append(" 张（")
                    .append(BackupManager.formatSize(info.imageBytes)).append("）");
        } else {
            content.append("\n不含身份证照片");
        }

        String message = "备份时间：" + created
                + (info.appVersion == null || info.appVersion.isEmpty()
                ? "" : "（App " + info.appVersion + "）")
                + "\n备份内容：" + content
                + "\n数据库版本：v" + info.dbVersion
                + "\n备份体积：" + BackupManager.formatSize(info.dbBytes + info.imageBytes)
                + "\n\n导入会用这份备份覆盖本机现有的房产、房间、租客、账单、备注和照片，"
                + "无法撤销。开始前会自动把当前数据备份一份。";

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("导入备份")
                .setMessage(message)
                .setNegativeButton("取消", (d, which) -> {
                    prepared.cleanup();
                    pending = null;
                })
                .setPositiveButton("导入并覆盖", (d, which) -> {
                    // 交给导入流程自己清理临时文件，避免这里先删掉
                    pending = null;
                    startImport(prepared);
                })
                .create();
        dialog.setOnDismissListener(d -> {
            if (pending == prepared) {
                prepared.cleanup();
                pending = null;
            }
        });
        dialog.show();
    }

    private void startImport(final BackupManager.Prepared prepared) {
        setBusy("正在备份当前数据…");
        executor.execute(() -> {
            try {
                // 先给当前数据留一条后路，导入出错时用户还能找回
                BackupManager.createSafetyBackup(getApplicationContext());

                handler.post(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        tvProgress.setText("正在导入数据…");
                    }
                });

                final BackupManager.RestoreResult result =
                        BackupManager.restore(getApplicationContext(), prepared);
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(null);
                    prepared.cleanup();
                    pending = null;
                    refreshAll();
                    showImportResult(result);
                });
            } catch (final Exception e) {
                handler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(null);
                    prepared.cleanup();
                    pending = null;
                    refreshRecords();
                    new AlertDialog.Builder(this)
                            .setTitle("导入失败")
                            .setMessage(message(e) + "\n\n本机原有数据没有被修改。")
                            .setPositiveButton("知道了", null)
                            .show();
                });
            }
        });
    }

    private void showImportResult(BackupManager.RestoreResult result) {
        String message = "房产 " + result.houses + " 套 · 房间 " + result.rooms
                + " 间 · 在租租客 " + result.tenants + " 位"
                + (result.imagesRestored > 0
                ? "\n身份证照片 " + result.imagesRestored + " 张" : "")
                + "\n\n返回首页即可看到导入后的数据。";
        new AlertDialog.Builder(this)
                .setTitle("导入完成")
                .setMessage(message)
                .setPositiveButton("知道了", null)
                .show();
    }

    // ==================================================================
    // 通用
    // ==================================================================

    private void setBusy(String message) {
        busy = message != null;
        progressRow.setVisibility(busy ? View.VISIBLE : View.GONE);
        if (busy) {
            tvProgress.setText(message);
        }
        btnBackup.setEnabled(!busy);
        btnSave.setEnabled(!busy);
        btnImport.setEnabled(!busy);
    }

    private String message(Exception e) {
        String text = e.getMessage();
        return text == null || text.trim().isEmpty() ? "操作失败，请重试" : text;
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
