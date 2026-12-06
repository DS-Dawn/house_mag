package com.example.house_mag.ui.house;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.house_mag.adapter.HouseListCustomAdapter;
import com.example.house_mag.databinding.HouseBinding;
import com.example.house_mag.pojo.House;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;

public class HouseFragment extends Fragment {
    private HouseBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HouseViewModel houseViewModel =
                new ViewModelProvider(this).get(HouseViewModel.class);

        binding = HouseBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView_addHouse = binding.addHouse;
        textView_addHouse.setOnClickListener(view -> {
            Intent intent = new Intent(HouseFragment.this.getActivity(), AddHouse.class);
            startActivity(intent);
        });

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onResume(){
        super.onResume();
        loadData();
    }

    private void loadData(){
        ListView listHouse = binding.listHouse;

        DatabaseHelper dbHelper = new DatabaseHelper(HouseFragment.this.getActivity());
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Cursor cursor = db.query("house", null, null, null, null, null, null);

        List<House> list = new ArrayList<>();
        if (cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String houseId = cursor.getString(cursor.getColumnIndex("house_id"));
                @SuppressLint("Range") String houseName = cursor.getString(cursor.getColumnIndex("house_name"));
                @SuppressLint("Range") int roomNumber = cursor.getInt(cursor.getColumnIndex("room_number"));
                House house = new House(houseId, houseName, roomNumber);
                list.add(house);
            }while (cursor.moveToNext());
        }

        // 创建适配器并设置
        HouseListCustomAdapter adapter = new HouseListCustomAdapter(HouseFragment.this.getActivity(), list);
        listHouse.setAdapter(adapter);

        if (binding != null) {
            binding.tvHouseEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        }

        cursor.close();
        db.close();
    }
}