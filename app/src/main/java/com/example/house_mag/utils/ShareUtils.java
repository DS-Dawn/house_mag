package com.example.house_mag.utils;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public class ShareUtils {

    public static void shareImageToWeChat(Context context, File imageFile) {
        // 获取文件的 Uri
        Uri imageUri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", imageFile);

        // 创建分享 Intent
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/*"); // 设置分享类型为图片
        intent.putExtra(Intent.EXTRA_STREAM, imageUri); // 添加图片 Uri
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); // 授予读取权限

        // 检查微信是否安装
        if (isWeChatInstalled(context)) {
            intent.setPackage("com.tencent.mm"); // 指定微信包名
            context.startActivity(intent); // 启动分享
        } else {
            // 如果微信未安装，提示用户
            Toast.makeText(context, "微信未安装", Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean isWeChatInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("com.tencent.mm", 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static File saveBitmapToFile(Context context, Bitmap bitmap) {
        // 获取应用的缓存目录
        File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (storageDir == null) {
            return null;
        }

        String imgId = UUID.randomUUID().toString();

        // 创建文件
        File imageFile = new File(storageDir, imgId);

        try (FileOutputStream out = new FileOutputStream(imageFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); // 保存为 PNG 格式
            out.flush();
            return imageFile;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void shareDatabaseFile(Context context, File databaseFile) {
        shareFile(context, databaseFile, "application/octet-stream", "选择分享对象");
    }

    /**
     * 把任意文件（备份 zip、数据库等）交给系统分享面板，可发送到微信、QQ 或文件管理器。
     */
    public static void shareFile(Context context, File file, String mimeType, String chooserTitle) {
        if (file == null || !file.isFile()) {
            Toast.makeText(context, "文件不存在", Toast.LENGTH_SHORT).show();
            return;
        }

        // 获取文件的 Uri
        Uri fileUri = FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", file);

        Log.i("fileDatabase", fileUri.toString());

        // 创建分享 Intent
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(mimeType == null || mimeType.isEmpty()
                ? "application/octet-stream" : mimeType);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);

        // 创建选择器
        Intent chooserIntent = Intent.createChooser(shareIntent,
                chooserTitle == null ? "选择分享对象" : chooserTitle);

        // 授予临时权限
        List<ResolveInfo> resolveInfos = context.getPackageManager()
                .queryIntentActivities(chooserIntent, PackageManager.MATCH_DEFAULT_ONLY);
        for (ResolveInfo resolveInfo : resolveInfos) {
            context.grantUriPermission(resolveInfo.activityInfo.packageName, fileUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }

        // 启动分享
        context.startActivity(chooserIntent);
    }
}

