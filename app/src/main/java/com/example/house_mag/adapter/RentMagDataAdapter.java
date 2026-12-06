package com.example.house_mag.adapter;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.vo.RentMagDataVO;

import java.util.List;

public class RentMagDataAdapter extends ArrayAdapter<RentMagDataVO> {

    private Context context;
    private List<RentMagDataVO> items;

    public RentMagDataAdapter(Context context, List<RentMagDataVO> items) {
        super(context, R.layout.list_rent_mag_data_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        RentMagDataAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_rent_mag_data_item, parent, false);
            holder = new RentMagDataAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_rent_mag_data_item);
            convertView.setTag(holder);
        } else {
            holder = (RentMagDataAdapter.ViewHolder) convertView.getTag();
        }

        String roomName = items.get(position).getRoomName();
        Double totalCost = items.get(position).getTotalCost();
        int isCharge = items.get(position).getIsCharge();

        String str;
        if(isCharge == 1) {
            str = "房间：" + roomName + " 租金：¥" + totalCost;
        }
        else {
            str = "房间：" + roomName + " 租金：¥" + totalCost + "（未收账）";
        }

        holder.textView.setText(str);
        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
    }
}
