package com.example.house_mag.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.Rent;
import com.example.house_mag.src.RentData;

import java.util.Date;
import java.util.List;

public class RentListCustomAdapter  extends ArrayAdapter<Rent> {

    private Context context;
    private List<Rent> items;

    public RentListCustomAdapter(Context context, List<Rent> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        RentListCustomAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_room_rent, parent, false);
            holder = new RentListCustomAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_rent_item);
            convertView.setTag(holder);
        } else {
            holder = (RentListCustomAdapter.ViewHolder) convertView.getTag();
        }

        String roomTaxId = items.get(position).getRoomTaxId();
        Double totalCost = items.get(position).getTotalCost();
        Date date = items.get(position).getSettlement();
        int isCharge = items.get(position).getIsCharge();

        String str;
        if(isCharge == 0){
            str = "日期：" + date.toString() + "\n金额：" + totalCost + "   未收账";
        }else {
            str = "日期：" + date.toString() + "\n金额：" + totalCost + "   已收账";
        }

        holder.textView.setText(str);
        holder.textView.setOnClickListener(view -> {
            Intent intent = new Intent(context, RentData.class);
            intent.putExtra("roomTaxId", roomTaxId);
            context.startActivity(intent);
        });

        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
    }
}
