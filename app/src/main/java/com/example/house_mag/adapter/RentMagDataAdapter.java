package com.example.house_mag.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.vo.RentMagDataVO;
import com.example.house_mag.src.RentData;

import java.util.List;
import java.util.Locale;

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
        String roomTaxId = items.get(position).getRoomTaxId();

        String money = String.format(Locale.getDefault(), "%,.2f",
                totalCost == null ? 0.0 : totalCost);
        String state = isCharge == 1 ? "已收账" : "未收账";
        holder.textView.setText(String.format(Locale.getDefault(),
                "房间 %s\n¥%s · %s", roomName, money, state));

        // 点开账单详情（之前这里没有点击事件，无法进入详情）
        convertView.setOnClickListener(v -> {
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
