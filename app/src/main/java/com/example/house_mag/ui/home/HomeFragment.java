package com.example.house_mag.ui.home;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.house_mag.databinding.HomeBinding;
import com.example.house_mag.sql.DatabaseHelper;
import com.example.house_mag.src.RentMag;
import com.example.house_mag.src.TaxList;
import com.example.house_mag.utils.ShareUtils;

import java.io.File;

public class HomeFragment extends Fragment {

    private HomeBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HomeViewModel homeViewModel =
                new ViewModelProvider(this).get(HomeViewModel.class);

        binding = HomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

//        final TextView textView = binding.textHome;
//        homeViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);

        final Button buRentMag = binding.buRentMag;
        final Button buWETaxSet = binding.buWETaxSet;
        final Button buBackupMag = binding.buBackupMag;

        buRentMag.setOnClickListener(view -> {
            Intent intent = new Intent(HomeFragment.this.getActivity(), RentMag.class);
            startActivity(intent);
        });

        buWETaxSet.setOnClickListener(view -> {
            Intent intent = new Intent(HomeFragment.this.getActivity(), TaxList.class);
            startActivity(intent);
        });

        buBackupMag.setOnClickListener(view -> {
            showConfirmationDialog();
        });

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(HomeFragment.this.getActivity());
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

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