package com.example.house_mag.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.Room;
import com.example.house_mag.src.RoomPage;

import java.util.List;

public class RoomListCustomAdapter extends ArrayAdapter<Room> {

    private Context context;
    private List<Room> items;

    public RoomListCustomAdapter(Context context, List<Room> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        RoomListCustomAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_room_item, parent, false);
            holder = new RoomListCustomAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_room_list);
            convertView.setTag(holder);
        } else {
            holder = (RoomListCustomAdapter.ViewHolder) convertView.getTag();
        }

        String roomId = items.get(position).getRoomId();
        String roomName = items.get(position).getRoomName();
        Double rent = items.get(position).getRent();

        String str = "房间：" + roomName + "  租金：" + rent;
        holder.textView.setText(str);

        holder.textView.setOnClickListener(view -> {
            Intent intent = new Intent(context, RoomPage.class);
            intent.putExtra("roomId", roomId);
            intent.putExtra("roomName", roomName);
            intent.putExtra("rent", rent);
            context.startActivity(intent);
        });

        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
    }
}
