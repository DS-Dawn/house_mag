package com.example.house_mag.sql;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 数据库入口。
 *
 * <p><b>兼容性约定（重要）：</b>老版本 APK 升级后必须仍能打开同一个数据库。
 * 因此：</p>
 * <ul>
 *     <li>{@link #DATABASE_VERSION} 不随功能迭代随意提升；</li>
 *     <li>已有表的结构、列名、列顺序一律不改，只允许新建表；</li>
 *     <li>升级/降级时绝不允许 DROP 或重建已有表，否则老用户数据会丢失。</li>
 * </ul>
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "my_house_database.db";
    /** v2 新增 rent_collection；v3 新增 collection_due / tenant_profile，原有表结构一律不动。 */
    public static final int DATABASE_VERSION = 3;

    // ==================== 建表语句（与线上老版本完全一致，不可改动字段） ====================

    private static final String CREATE_TABLE_HOUSE = "CREATE TABLE IF NOT EXISTS house (" +
            "house_id TEXT PRIMARY KEY, " +
            "house_name TEXT UNIQUE, " +
            "room_number INTEGER);";

    private static final String CREATE_TABLE_ROOM = "CREATE TABLE IF NOT EXISTS room (" +
            "room_id TEXT PRIMARY KEY, " +
            "room_name TEXT NOT NULL, " +
            "rent REAL);";

    private static final String CREATE_TABLE_HOUSE_AND_ROOM = "CREATE TABLE IF NOT EXISTS house_and_room (" +
            "house_id TEXT, " +
            "room_id TEXT, " +
            "PRIMARY KEY (house_id, room_id)" +
            ");";

    private static final String CREATE_TABLE_TENANT = "CREATE TABLE IF NOT EXISTS tenant (" +
            "tenant_id TEXT PRIMARY KEY, " +
            "tenant_id_card TEXT UNIQUE, " +
            "tenant_name TEXT NOT NULL, " +
            "tenant_sex TEXT, " +
            "tenant_phone TEXT, " +
            "tenant_id_card_img_front TEXT, " +
            "tenant_id_card_img_back TEXT);";

    private static final String CREATE_TABLE_ROOM_T_GROUP = "CREATE TABLE IF NOT EXISTS room_t_group (" +
            "room_id TEXT, " +
            "tenant_id TEXT, " +
            "come_date TEXT NOT NULL, " +
            "is_leave INTEGER DEFAULT 0, " +
            "leave_date TEXT DEFAULT NULL, " +
            "PRIMARY KEY (room_id, tenant_id));";

    private static final String CREATE_TABLE_W_E_TAX = "CREATE TABLE IF NOT EXISTS w_e_tax (" +
            "tax_id TEXT PRIMARY KEY, " +
            "water_tax REAL NOT NULL, " +
            "water_unit TEXT NOT NULL, " +
            "electricity_tax REAL NOT NULL, " +
            "electricity_unit TEXT NOT NULL);";

    private static final String CREATE_TABLE_ROOM_W_E_TAX = "CREATE TABLE IF NOT EXISTS room_w_e_tax (" +
            "room_tax_id TEXT PRIMARY KEY, " +
            "room_id TEXT not null," +
            "tax_id TEXT not null," +
            "rent REAL not null, " +
            "water_last INTEGER not null," +
            "electricity_last INTEGER not null," +
            "water INTEGER not null," +
            "electricity INTEGER not null," +
            "water_price REAL not null," +
            "electricity_price REAL not null, " +
            "total_cost REAL not null," +
            "settlement TEXT not null," +
            "is_charge INTEGER DEFAULT 0);";

    /** v2 新增：收租备注（按房间 + 月份记录，不动任何旧表）。 */
    private static final String CREATE_TABLE_RENT_COLLECTION = "CREATE TABLE IF NOT EXISTS rent_collection (" +
            "room_id TEXT NOT NULL, " +
            "period TEXT NOT NULL, " +
            "note TEXT, " +
            "updated_at TEXT, " +
            "PRIMARY KEY (room_id, period));";

    /** v3 新增：每个月的缴费日基准（例如每月 14 号），不动旧表。 */
    private static final String CREATE_TABLE_COLLECTION_DUE = "CREATE TABLE IF NOT EXISTS collection_due (" +
            "period TEXT PRIMARY KEY, " +
            "due_day INTEGER NOT NULL, " +
            "updated_at TEXT);";

    /** v3 新增：租客补充信息（月租金 / 押金 / 备注），不动 tenant 表。 */
    private static final String CREATE_TABLE_TENANT_PROFILE = "CREATE TABLE IF NOT EXISTS tenant_profile (" +
            "tenant_id TEXT PRIMARY KEY, " +
            "monthly_rent REAL, " +
            "deposit REAL, " +
            "note TEXT, " +
            "updated_at TEXT);";

    /** 全部建表语句，按原有顺序执行，方便 onCreate / onUpgrade 复用。 */
    private static final String[] CREATE_STATEMENTS = new String[]{
            CREATE_TABLE_HOUSE,
            CREATE_TABLE_ROOM,
            CREATE_TABLE_HOUSE_AND_ROOM,
            CREATE_TABLE_TENANT,
            CREATE_TABLE_ROOM_T_GROUP,
            CREATE_TABLE_W_E_TAX,
            CREATE_TABLE_ROOM_W_E_TAX,
            CREATE_TABLE_RENT_COLLECTION,
            CREATE_TABLE_COLLECTION_DUE,
            CREATE_TABLE_TENANT_PROFILE
    };

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (String statement : CREATE_STATEMENTS) {
            db.execSQL(statement);
        }
    }

    /**
     * 只做“增量”升级：补齐缺失的表，绝不删除任何已有数据。
     * 后续如果要新增表，请把语句追加到 {@link #CREATE_STATEMENTS} 并提升版本号，
     * 这里会自动补建，老用户的旧数据保持不变。
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            for (String statement : CREATE_STATEMENTS) {
                db.execSQL(statement);
            }
        } catch (Exception e) {
            Log.e("DatabaseHelper", "onUpgrade failed: " + e.getMessage());
        }
    }

    /** 用户安装了更低版本的 APK 时，不要抛异常，尽力保持可用。 */
    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 不做任何破坏性操作
    }

    /**
     * 导出数据库到应用外部私有目录（Android/data/包名/files/Download），
     * 之后通过分享面板发送到微信或文件。
     */
    public static void exportDatabase(Context context) {
        File dbFile = context.getDatabasePath(DATABASE_NAME);
        File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (storageDir == null) {
            Log.e("DatabaseHelper", "external files dir is null, skip export");
            return;
        }
        if (!storageDir.exists() && !storageDir.mkdirs()) {
            Log.e("DatabaseHelper", "cannot create backup dir");
            return;
        }
        File backupFile = new File(storageDir, DATABASE_NAME);

        try (FileInputStream fis = new FileInputStream(dbFile);
             FileOutputStream fos = new FileOutputStream(backupFile)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }
            Log.d("DatabaseHelper", "Database exported to " + backupFile.getAbsolutePath());
        } catch (IOException e) {
            Log.e("DatabaseHelper", "Error exporting database: " + e.getMessage());
        }
    }
}
