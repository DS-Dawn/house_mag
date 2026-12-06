package com.example.house_mag.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.House;
import com.example.house_mag.src.RoomList;

import java.util.List;

public class HouseListCustomAdapter extends ArrayAdapter<House> {

    private Context context;
    private List<House> items;

    public HouseListCustomAdapter(Context context, List<House> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        HouseListCustomAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_house_item, parent, false);
            holder = new HouseListCustomAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_house_list);
            convertView.setTag(holder);
        } else {
            holder = (HouseListCustomAdapter.ViewHolder) convertView.getTag();
        }

        String houseId = items.get(position).getHouseId();
        String houseName = items.get(position).getHouseName();
        Integer roomNumber = items.get(position).getRoomNumber();
        String str = "房产：" + houseName + "  房间数：" + roomNumber;
        holder.textView.setText(str);
        holder.textView.setOnClickListener(view -> {
            Intent intent = new Intent(context, RoomList.class);
            intent.putExtra("houseId", houseId);
            intent.putExtra("houseName", houseName);
            intent.putExtra("roomNumber", roomNumber);
            context.startActivity(intent);
        });

        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
    }
}
