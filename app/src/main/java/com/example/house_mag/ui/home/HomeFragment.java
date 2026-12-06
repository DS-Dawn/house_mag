package com.example.house_mag.ui.home;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.house_mag.databinding.HomeBinding;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.src.RentCollection;
import com.example.house_mag.src.RentMag;
import com.example.house_mag.src.TaxList;
import com.example.house_mag.utils.ShareUtils;

import java.io.File;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private HomeBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HomeViewModel homeViewModel =
                new ViewModelProvider(this).get(HomeViewModel.class);

        binding = HomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        binding.buRentMag.setOnClickListener(view -> startActivity(
                new Intent(HomeFragment.this.getActivity(), RentMag.class)));

        binding.buWETaxSet.setOnClickListener(view -> startActivity(
                new Intent(HomeFragment.this.getActivity(), TaxList.class)));

        // 收租情况：当月各房间是否交租 + 逾期租客备注
        binding.buCollection.setOnClickListener(view -> startActivity(
                new Intent(HomeFragment.this.getActivity(), RentCollection.class)));

        binding.buBackupMag.setOnClickListener(view -> showConfirmationDialog());

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    /** 首页概览：房产 / 房间 / 在租租客数量，只做只读查询。 */
    private void loadStats() {
        if (binding == null) return;
        DatabaseHelper dbHelper = new DatabaseHelper(requireContext());
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try {
            binding.tvStatHouses.setText(String.format(Locale.getDefault(), "%d", count(db, "SELECT COUNT(*) FROM house")));
            binding.tvStatRooms.setText(String.format(Locale.getDefault(), "%d", count(db, "SELECT COUNT(*) FROM room")));
            binding.tvStatTenants.setText(String.format(Locale.getDefault(), "%d", count(db, "SELECT COUNT(*) FROM room_t_group WHERE is_leave = 0")));
        } catch (Exception ignored) {
            // 数据库为空或首次启动时，保留 0
        } finally {
            db.close();
        }
    }

    private int count(SQLiteDatabase db, String sql) {
        Cursor cursor = db.rawQuery(sql, null);
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(HomeFragment.this.getActivity());
        builder.setTitle("导出并分享备份"); // 设置标题
        builder.setMessage("将把整个数据库导出为文件，并调起分享面板发送到微信或文件。确定继续吗？"); // 设置消息

        builder.setPositiveButton("确定", (dialog, which) -> performAction());
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // 执行
    private void performAction() {
        sendFileToWeChat(HomeFragment.this.getActivity());
    }

    public void sendFileToWeChat(Context context) {
        DatabaseHelper.exportDatabase(context);
        File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        File dbFile = new File(storageDir, DatabaseHelper.DATABASE_NAME);
        ShareUtils.shareDatabaseFile(context, dbFile);
    }
}
