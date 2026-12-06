package com.example.house_mag.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.util.Log;

import com.example.house_mag.sql.DatabaseHelper;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 备份 / 导入。
 *
 * <p>备份包是一个普通 zip：
 * <pre>
 * my_house_database.db     完整数据库快照
 * Pictures/IMG_xxx.jpg     租客身份证照片
 * backup-info.txt          备份信息（时间、条数、体积），导入前用来预览
 * </pre>
 *
 * <p><b>导入不会替换数据库文件</b>，而是把备份里的数据按表「清空 + 逐行写回」，
 * 因此不需要重启 App，也不会破坏当前的表结构：只写两边都存在的列，
 * 老版本备份（缺少新增表 / 新增列）同样可以导入。</p>
 */
public final class BackupManager {

    private static final String TAG = "BackupManager";

    public static final String DB_ENTRY = DatabaseHelper.DATABASE_NAME;
    public static final String MANIFEST_ENTRY = "backup-info.txt";
    public static final String IMAGE_DIR_ENTRY = "Pictures/";
    public static final String ZIP_PREFIX = "house_mag_";
    public static final String PRE_IMPORT_PREFIX = "before_import_";

    private BackupManager() {
    }

    // ==================================================================
    // 数据结构
    // ==================================================================

    /** 本机现有数据概况。 */
    public static final class Stats {
        public int houses;
        public int rooms;
        public int tenants;
        public int imageCount;
        public long dbBytes;
        public long imageBytes;
        public int dbVersion;
    }

    /** 备份包里的信息，用于导入前的预览。 */
    public static final class BackupInfo {
        public String fileName = "";
        public String createdAt = "";
        public String appVersion = "";
        public int dbVersion;
        public int houses;
        public int rooms;
        public int tenants;
        public int images;
        public long dbBytes;
        public long imageBytes;
        /** 是否读取到了 backup-info.txt（老备份没有这个文件）。 */
        public boolean fromManifest;
    }

    /** 已经解包到缓存、等待用户确认的备份。 */
    public static final class Prepared {
        public File workDir;
        public File dbFile;
        public File imageDir;
        public boolean zip;
        public BackupInfo info = new BackupInfo();

        /** 用户在确认框点了取消，或者导入结束后清理临时文件。 */
        public void cleanup() {
            deleteRecursively(workDir);
        }
    }

    /** 导入结果。 */
    public static final class RestoreResult {
        public int tables;
        public int houses;
        public int rooms;
        public int tenants;
        public int imagesRestored;
    }

    // ==================================================================
    // 目录
    // ==================================================================

    /** 备份文件统一放在应用外部目录，可直接分享或用文件管理器查看。 */
    public static File backupDir(Context context) {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File dir = new File(base, "backups");
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "cannot create backup dir: " + dir);
        }
        return dir;
    }

    /** 身份证照片目录（与拍照 / 相册写入的位置保持一致）。 */
    public static File picturesDir(Context context) {
        File dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir == null) {
            dir = new File(context.getFilesDir(), "Pictures");
        }
        return dir;
    }

    /** 本机已有的备份文件，新的排在前面。 */
    public static List<File> listBackups(Context context) {
        List<File> result = new ArrayList<>();
        File[] files = backupDir(context).listFiles();
        if (files == null) return result;
        for (File file : files) {
            if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) {
                result.add(file);
            }
        }
        result.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return result;
    }

    /** 统计本机数据：条数、数据库大小、照片张数与体积。 */
    public static Stats scan(Context context) {
        Stats stats = new Stats();

        File dbFile = context.getDatabasePath(DB_ENTRY);
        stats.dbBytes = dbFile.isFile() ? dbFile.length() : 0;

        File pictures = picturesDir(context);
        File[] images = pictures.listFiles();
        if (images != null) {
            for (File image : images) {
                if (image.isFile() && isImage(image.getName())) {
                    stats.imageCount++;
                    stats.imageBytes += image.length();
                }
            }
        }

        try {
            DatabaseHelper helper = new DatabaseHelper(context);
            SQLiteDatabase db = helper.getReadableDatabase();
            try {
                stats.dbVersion = db.getVersion();
                stats.houses = count(db, "house");
                stats.rooms = count(db, "room");
                stats.tenants = count(db, "room_t_group WHERE is_leave = 0");
            } finally {
                db.close();
                helper.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "scan counts failed: " + e.getMessage());
        }
        return stats;
    }

    private static int count(SQLiteDatabase db, String from) {
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + from, null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    // ==================================================================
    // 备份
    // ==================================================================

    /**
     * 生成备份 zip。调用者必须在线程里执行。
     *
     * @param withImages 是否把身份证照片一起打包（照片多时备份会明显变大）
     */
    public static File createBackup(Context context, boolean withImages) throws Exception {
        File dir = backupDir(context);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File zip = new File(dir, ZIP_PREFIX + stamp + ".zip");

        File dbFile = context.getDatabasePath(DB_ENTRY);
        if (!dbFile.isFile()) {
            throw new IOException("数据库还没有生成，先录一条数据再备份");
        }
        checkpoint(context);

        Stats stats = scan(context);
        List<File> images = withImages ? listImages(context) : new ArrayList<>();
        long imageBytes = 0;
        for (File image : images) {
            imageBytes += image.length();
        }

        try (ZipOutputStream out = new ZipOutputStream(
                new BufferedOutputStream(new FileOutputStream(zip)))) {
            addFile(out, DB_ENTRY, dbFile);
            for (File image : images) {
                addFile(out, IMAGE_DIR_ENTRY + image.getName(), image);
            }
            out.putNextEntry(new ZipEntry(MANIFEST_ENTRY));
            out.write(manifest(context, stats, images.size(), imageBytes)
                    .getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.finish();
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            zip.delete();
            throw e;
        }
        return zip;
    }

    /** 导入前的自动安全备份，文件名带 before_import_ 前缀，方便区分。 */
    public static File createSafetyBackup(Context context) throws Exception {
        File source = createBackup(context, true);
        File target = new File(source.getParentFile(), PRE_IMPORT_PREFIX + source.getName());
        if (source.renameTo(target)) {
            return target;
        }
        return source;
    }

    private static List<File> listImages(Context context) {
        List<File> images = new ArrayList<>();
        File[] files = picturesDir(context).listFiles();
        if (files == null) return images;
        for (File file : files) {
            if (file.isFile() && isImage(file.getName())) {
                images.add(file);
            }
        }
        images.sort(Comparator.comparing(File::getName));
        return images;
    }

    private static boolean isImage(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
    }

    /**
     * 复制数据库前先把 WAL 里的内容合并回主文件，
     * 否则备份出来的 db 可能缺少最近写入的数据。
     */
    private static void checkpoint(Context context) {
        try {
            DatabaseHelper helper = new DatabaseHelper(context);
            SQLiteDatabase db = helper.getWritableDatabase();
            try (Cursor cursor = db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null)) {
                cursor.moveToFirst();
            } finally {
                db.close();
                helper.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "checkpoint failed: " + e.getMessage());
        }
    }

    private static void addFile(ZipOutputStream out, String entryName, File file) throws IOException {
        out.putNextEntry(new ZipEntry(entryName));
        try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
        out.closeEntry();
    }

    private static String manifest(Context context, Stats stats, int images, long imageBytes) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        StringBuilder builder = new StringBuilder();
        builder.append("app=house_mag\n");
        builder.append("format=1\n");
        builder.append("version=").append(appVersion(context)).append('\n');
        builder.append("db_version=").append(stats.dbVersion).append('\n');
        builder.append("created=").append(format.format(new Date())).append('\n');
        builder.append("db=").append(DB_ENTRY).append('\n');
        builder.append("db_bytes=").append(stats.dbBytes).append('\n');
        builder.append("houses=").append(stats.houses).append('\n');
        builder.append("rooms=").append(stats.rooms).append('\n');
        builder.append("tenants=").append(stats.tenants).append('\n');
        builder.append("images=").append(images).append('\n');
        builder.append("image_bytes=").append(imageBytes).append('\n');
        return builder.toString();
    }

    private static String appVersion(Context context) {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /** 把备份文件另存一份到手机「下载」目录，卸载 App 也不会丢。 */
    public static String publishToDownloads(Context context, File zip) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, zip.getName());
            values.put(MediaStore.Downloads.MIME_TYPE, "application/zip");
            values.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/房东工具");
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IOException("无法写入「下载」目录");
            try (OutputStream out = resolver.openOutputStream(uri);
                 InputStream in = new BufferedInputStream(new FileInputStream(zip))) {
                if (out == null) throw new IOException("无法写入「下载」目录");
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
            return "下载/房东工具/" + zip.getName();
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "房东工具");
        try {
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法写入「下载」目录");
            File target = new File(dir, zip.getName());
            copyFileOrThrow(zip, target);
            return "下载/房东工具/" + zip.getName();
        } catch (Exception e) {
            // Android 9 上没有授予存储权限时，退回到应用自己的下载目录
            File fallback = new File(context.getExternalFilesDir(
                    Environment.DIRECTORY_DOWNLOADS), "房东工具");
            if (!fallback.exists() && !fallback.mkdirs()) throw new IOException("无法写入备份目录");
            File target = new File(fallback, zip.getName());
            copyFileOrThrow(zip, target);
            return target.getAbsolutePath();
        }
    }

    private static void copyFileOrThrow(File source, File target) throws IOException {
        try (InputStream in = new BufferedInputStream(new FileInputStream(source));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
    }

    // ==================================================================
    // 解析备份文件
    // ==================================================================

    /**
     * 把用户选中的文件（zip 备份包或单独的 .db）解到缓存目录，读取概要信息。
     * 调用者必须在线程里执行，用完记得 {@link Prepared#cleanup()}。
     */
    public static Prepared prepare(Context context, Uri uri) throws Exception {
        File work = new File(context.getCacheDir(), "backup_import_" + System.currentTimeMillis());
        if (!work.exists() && !work.mkdirs()) throw new IOException("无法创建临时目录");

        Prepared prepared = new Prepared();
        prepared.workDir = work;
        try {
            File raw = new File(work, "picked.dat");
            long declared = querySize(context, uri);
            long free = work.getUsableSpace();
            if (declared > 0 && declared + 1024L * 1024L > free) {
                throw new IOException("手机剩余空间不足，放不下这份备份");
            }
            copyUri(context, uri, raw);

            byte[] head = new byte[4];
            int read;
            try (InputStream in = new FileInputStream(raw)) {
                read = in.read(head);
            }
            boolean zipped = read == 4 && head[0] == 'P' && head[1] == 'K';
            boolean sqlite = read == 4 && head[0] == 'S' && head[1] == 'Q'
                    && head[2] == 'L' && head[3] == 'i';

            if (zipped) {
                prepared.zip = true;
                unzip(raw, work, prepared);
            } else if (sqlite) {
                prepared.zip = false;
                File db = new File(work, DB_ENTRY);
                if (!raw.renameTo(db) && !copyFile(raw, db)) {
                    throw new IOException("无法读取备份文件");
                }
                prepared.dbFile = db;
            } else {
                throw new IOException("这不是本应用的备份文件（需要 .zip 备份包或 .db 数据库）");
            }

            if (prepared.dbFile == null || !prepared.dbFile.isFile()) {
                throw new IOException("备份包里没有数据库文件");
            }
            readInfo(prepared);
            return prepared;
        } catch (Exception e) {
            prepared.cleanup();
            throw e;
        }
    }

    private static void unzip(File zip, File work, Prepared prepared) throws IOException {
        File imageDir = new File(work, "Pictures");
        long total = 0;
        try (ZipInputStream in = new ZipInputStream(
                new BufferedInputStream(new FileInputStream(zip)))) {
            ZipEntry entry;
            byte[] buffer = new byte[16 * 1024];
            while ((entry = in.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                // 解压体积上限 2GB，避免异常压缩包把存储撑爆
                total += Math.max(entry.getSize(), 0);
                if (total > 2L * 1024 * 1024 * 1024) {
                    throw new IOException("备份包解压后过大，已停止");
                }
                String name = entry.getName().replace('\\', '/');
                if (name.startsWith("/") || name.contains("..")) {
                    // 防路径穿越，直接跳过
                    continue;
                }
                String base = name.substring(name.lastIndexOf('/') + 1);
                if (base.startsWith(".") || name.startsWith("__MACOSX")) continue;

                if (name.endsWith(".db") || base.equals(DB_ENTRY)) {
                    File db = new File(work, DB_ENTRY);
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(db))) {
                        copyStream(in, out, buffer);
                    }
                    prepared.dbFile = db;
                } else if ((name.startsWith(IMAGE_DIR_ENTRY)
                        || name.contains("/" + IMAGE_DIR_ENTRY)) && isImage(base)) {
                    if (!imageDir.exists() && !imageDir.mkdirs()) continue;
                    File image = new File(imageDir, base);
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(image))) {
                        copyStream(in, out, buffer);
                    }
                    prepared.imageDir = imageDir;
                } else if (base.equals(MANIFEST_ENTRY)) {
                    File manifest = new File(work, MANIFEST_ENTRY);
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(manifest))) {
                        copyStream(in, out, buffer);
                    }
                }
            }
        }
    }

    /** 读取备份概览：优先用 backup-info.txt，老备份没有就查数据库。 */
    private static void readInfo(Prepared prepared) {
        BackupInfo info = prepared.info;
        File manifest = new File(prepared.workDir, MANIFEST_ENTRY);
        if (manifest.isFile()) {
            Map<String, String> values = parse(manifest);
            info.fromManifest = !values.isEmpty();
            info.createdAt = value(values, "created");
            info.appVersion = value(values, "version");
            info.dbVersion = number(values, "db_version");
            info.houses = number(values, "houses");
            info.rooms = number(values, "rooms");
            info.tenants = number(values, "tenants");
            info.images = number(values, "images");
            info.dbBytes = numberLong(values, "db_bytes");
            info.imageBytes = numberLong(values, "image_bytes");
        }

        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(prepared.dbFile.getAbsolutePath(),
                    null, SQLiteDatabase.OPEN_READONLY);
            info.dbVersion = db.getVersion();
            if (!info.fromManifest || info.houses == 0) {
                info.houses = count(db, "house");
                info.rooms = count(db, "room");
                info.tenants = count(db, "room_t_group WHERE is_leave = 0");
            }
        } catch (Exception e) {
            Log.w(TAG, "read backup db failed: " + e.getMessage());
        } finally {
            if (db != null) db.close();
        }

        File[] images = prepared.imageDir == null ? null : prepared.imageDir.listFiles();
        if (images != null) {
            info.images = images.length;
            long bytes = 0;
            for (File image : images) {
                bytes += image.length();
            }
            info.imageBytes = bytes;
        } else {
            info.images = 0;
            info.imageBytes = 0;
        }
        info.dbBytes = prepared.dbFile.length();
    }

    private static Map<String, String> parse(File manifest) {
        Map<String, String> values = new LinkedHashMap<>();
        try (InputStream in = new FileInputStream(manifest)) {
            byte[] data = new byte[(int) Math.min(manifest.length(), 8192)];
            int read = in.read(data);
            if (read <= 0) return values;
            String text = new String(data, 0, read, StandardCharsets.UTF_8);
            for (String line : text.split("\n")) {
                int index = line.indexOf('=');
                if (index > 0) {
                    values.put(line.substring(0, index).trim(), line.substring(index + 1).trim());
                }
            }
        } catch (Exception ignored) {
        }
        return values;
    }

    private static String value(Map<String, String> values, String key) {
        String value = values.get(key);
        return value == null ? "" : value;
    }

    private static int number(Map<String, String> values, String key) {
        return (int) numberLong(values, key);
    }

    private static long numberLong(Map<String, String> values, String key) {
        try {
            return Long.parseLong(value(values, key));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ==================================================================
    // 导入
    // ==================================================================

    /**
     * 把备份数据写回本机数据库（整库覆盖）。调用者必须在线程里执行。
     *
     * <p>逐表处理：本机表先清空，再把备份里同名列逐行插入，整个过程在一个事务里，
     * 任何一行失败都会回滚，不会留下半套数据。表结构完全不动。</p>
     */
    public static RestoreResult restore(Context context, Prepared prepared) throws Exception {
        if (prepared == null || prepared.dbFile == null || !prepared.dbFile.isFile()) {
            throw new IOException("备份包里没有数据库文件");
        }
        RestoreResult result = new RestoreResult();

        // 1. 照片先落地，这样回填路径时文件已经存在
        File targetPictures = picturesDir(context);
        Set<String> restoredImages = new HashSet<>();
        if (prepared.imageDir != null && prepared.imageDir.isDirectory()) {
            File[] images = prepared.imageDir.listFiles();
            if (images != null) {
                if (!targetPictures.exists() && !targetPictures.mkdirs()) {
                    throw new IOException("无法创建照片目录");
                }
                for (File image : images) {
                    if (!image.isFile()) continue;
                    File target = new File(targetPictures, image.getName());
                    if (!target.exists() || target.length() != image.length()) {
                        if (!copyFile(image, target)) {
                            throw new IOException("照片写入失败：" + image.getName());
                        }
                    }
                    restoredImages.add(image.getName());
                    result.imagesRestored++;
                }
            }
        }

        SQLiteDatabase source = SQLiteDatabase.openDatabase(
                prepared.dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
        DatabaseHelper helper = new DatabaseHelper(context);
        SQLiteDatabase db = helper.getWritableDatabase();
        try {
            if (!tableExists(source, "house")) {
                throw new IOException("备份里的数据库不完整（缺少房产表）");
            }
            Set<String> sourceTables = new HashSet<>(listTables(source));
            List<String> liveTables = listTables(db);

            db.beginTransaction();
            try {
                for (String table : liveTables) {
                    db.delete(quote(table), null, null);
                    if (!sourceTables.contains(table)) {
                        // 备份来自更老的版本，没有这张表，保持为空即可
                        continue;
                    }
                    List<String> columns = sharedColumns(db, source, table);
                    if (columns.isEmpty()) continue;
                    copyRows(source, db, table, columns);
                    result.tables++;
                }
                if (!restoredImages.isEmpty()) {
                    remapImagePaths(db, targetPictures, restoredImages);
                }
                db.setTransactionSuccessful();
            } catch (Exception e) {
                // 事务未标记成功，endTransaction 会自动回滚，本机数据保持原样
                throw new IOException("导入失败，已恢复原数据：" + e.getMessage(), e);
            } finally {
                if (db.inTransaction()) db.endTransaction();
            }

            result.houses = count(db, "house");
            result.rooms = count(db, "room");
            result.tenants = count(db, "room_t_group WHERE is_leave = 0");
        } finally {
            db.close();
            helper.close();
            source.close();
        }
        return result;
    }

    private static void copyRows(SQLiteDatabase source, SQLiteDatabase db,
                                 String table, List<String> columns) {
        StringBuilder names = new StringBuilder();
        StringBuilder marks = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                names.append(',');
                marks.append(',');
            }
            names.append(quote(columns.get(i)));
            marks.append('?');
        }
        String insert = "INSERT INTO " + quote(table) + " (" + names + ") VALUES (" + marks + ")";
        String select = "SELECT " + names + " FROM " + quote(table);

        SQLiteStatement statement = db.compileStatement(insert);
        try (Cursor cursor = source.rawQuery(select, null)) {
            while (cursor.moveToNext()) {
                statement.clearBindings();
                for (int i = 0; i < columns.size(); i++) {
                    switch (cursor.getType(i)) {
                        case Cursor.FIELD_TYPE_NULL:
                            statement.bindNull(i + 1);
                            break;
                        case Cursor.FIELD_TYPE_INTEGER:
                            statement.bindLong(i + 1, cursor.getLong(i));
                            break;
                        case Cursor.FIELD_TYPE_FLOAT:
                            statement.bindDouble(i + 1, cursor.getDouble(i));
                            break;
                        case Cursor.FIELD_TYPE_BLOB:
                            statement.bindBlob(i + 1, cursor.getBlob(i));
                            break;
                        default:
                            statement.bindString(i + 1, cursor.getString(i));
                            break;
                    }
                }
                statement.executeInsert();
            }
        } finally {
            statement.close();
        }
    }

    /**
     * 老备份里的图片路径可能是别的手机上的绝对路径，
     * 只要文件名能在本机照片目录找到，就把路径改成当前设备上的位置。
     */
    private static void remapImagePaths(SQLiteDatabase db, File pictureDir, Set<String> restored) {
        List<String[]> updates = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT tenant_id, tenant_id_card_img_front, tenant_id_card_img_back FROM tenant",
                null)) {
            while (cursor.moveToNext()) {
                String tenantId = cursor.getString(0);
                String front = cursor.isNull(1) ? null : cursor.getString(1);
                String back = cursor.isNull(2) ? null : cursor.getString(2);
                String newFront = remap(front, pictureDir, restored);
                String newBack = remap(back, pictureDir, restored);
                if (!TextUtils.equals(newFront, front) || !TextUtils.equals(newBack, back)) {
                    updates.add(new String[]{tenantId, newFront, newBack});
                }
            }
        }
        for (String[] update : updates) {
            db.execSQL("UPDATE tenant SET tenant_id_card_img_front = ?, "
                            + "tenant_id_card_img_back = ? WHERE tenant_id = ?",
                    new Object[]{update[1], update[2], update[0]});
        }
    }

    private static String remap(String path, File pictureDir, Set<String> restored) {
        if (path == null || path.trim().isEmpty()) return path;
        String name = new File(path).getName();
        if (!restored.contains(name)) return path;
        File target = new File(pictureDir, name);
        return target.getAbsolutePath();
    }

    // ==================================================================
    // 工具方法
    // ==================================================================

    private static List<String> listTables(SQLiteDatabase db) {
        List<String> tables = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' "
                        + "AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' "
                        + "ORDER BY name", null)) {
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0));
            }
        }
        return tables;
    }

    private static boolean tableExists(SQLiteDatabase db, String table) {
        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                new String[]{table})) {
            return cursor.moveToFirst();
        }
    }

    private static List<String> sharedColumns(SQLiteDatabase db, SQLiteDatabase source, String table) {
        Set<String> sourceColumns = new HashSet<>(columns(source, table));
        List<String> shared = new ArrayList<>();
        for (String column : columns(db, table)) {
            if (sourceColumns.contains(column)) {
                shared.add(column);
            }
        }
        return shared;
    }

    private static List<String> columns(SQLiteDatabase db, String table) {
        List<String> columns = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + quote(table) + ")", null)) {
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(1));
            }
        }
        return columns;
    }

    private static String quote(String identifier) {
        return '"' + identifier.replace("\"", "\"\"") + '"';
    }

    /** 文件选择器里拿到的文件大小，拿不到就返回 -1。 */
    private static long querySize(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getLong(0);
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private static void copyUri(Context context, Uri uri, File target) throws IOException {        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("无法读取所选文件");
            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
        }
    }

    private static void copyStream(InputStream in, OutputStream out, byte[] buffer) throws IOException {
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
    }

    private static boolean copyFile(File source, File target) {
        try (InputStream in = new BufferedInputStream(new FileInputStream(source));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return true;
        } catch (IOException e) {
            Log.e(TAG, "copy failed: " + source + " -> " + target + ", " + e.getMessage());
            return false;
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    /** 把字节数显示成「1.2 MB」这样。 */
    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.getDefault(), "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb);
        return String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0);
    }
}
