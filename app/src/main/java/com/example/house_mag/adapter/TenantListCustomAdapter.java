package com.example.house_mag.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.pojo.Tenant;
import com.example.house_mag.src.RoomPage;
import com.example.house_mag.src.TenantPage;

import java.util.List;

public class TenantListCustomAdapter extends ArrayAdapter<Tenant> {

    private Context context;
    private List<Tenant> items;

    public TenantListCustomAdapter(Context context, List<Tenant> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        TenantListCustomAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_tenant_item, parent, false);
            holder = new TenantListCustomAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_tenant_list);
            holder.metaView = convertView.findViewById(R.id.tv_tenant_meta);
            convertView.setTag(holder);
        } else {
            holder = (TenantListCustomAdapter.ViewHolder) convertView.getTag();
        }

        String tenantId = items.get(position).getTenantId();
        String tenantName = items.get(position).getTenantName();
        String tenantSex = items.get(position).getTenantSex();
        String roomName = items.get(position).roomName;
        String comeDate = items.get(position).comeDate;
        boolean onLeave = items.get(position).isLeave != 1;

        holder.textView.setText(tenantName);

        StringBuilder meta = new StringBuilder();
        meta.append("性别 ").append(tenantSex == null || tenantSex.trim().isEmpty() ? "未填写" : tenantSex);
        if (roomName != null && !roomName.trim().isEmpty()) {
            meta.append(" · 房间 ").append(roomName.replace(",", "、"));
            meta.append(onLeave ? " · 在租" : " · 已退租");
        }
        if (comeDate != null && !comeDate.trim().isEmpty()) {
            meta.append(" · 入住 ").append(comeDate);
        }
        holder.metaView.setText(meta.toString());
        holder.metaView.setTextColor(ContextCompat.getColor(context,
                onLeave ? R.color.success : R.color.text_secondary));

        convertView.setOnClickListener(view -> {
            Intent intent = new Intent(context, TenantPage.class);
            intent.putExtra("tenantId", tenantId);
            context.startActivity(intent);
        });

        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
        TextView metaView;
    }
}

