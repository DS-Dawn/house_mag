package com.example.house_mag.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.house_mag.R;
import com.example.house_mag.pojo.vo.CollectionVO;

import java.util.List;
import java.util.Locale;

/** 收租情况列表：房间 + 租客 + 应收金额 + 已交/未交/逾期状态。 */
public class CollectionAdapter extends ArrayAdapter<CollectionVO> {

    /** 行点击回调：MaterialCardView 自带 clickable，ListView 的 onItemClick 收不到事件。 */
    public interface OnItemClick {
        void onClick(CollectionVO vo);
    }

    private final Context context;
    private final List<CollectionVO> items;
    private final OnItemClick onItemClick;

    public CollectionAdapter(Context context, List<CollectionVO> items, OnItemClick onItemClick) {
        super(context, R.layout.list_collection_item, items);
        this.context = context;
        this.items = items;
        this.onItemClick = onItemClick;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context)
                    .inflate(R.layout.list_collection_item, parent, false);
            holder = new ViewHolder();
            holder.dot = convertView.findViewById(R.id.v_dot);
            holder.title = convertView.findViewById(R.id.tv_title);
            holder.sub = convertView.findViewById(R.id.tv_sub);
            holder.note = convertView.findViewById(R.id.tv_note);
            holder.status = convertView.findViewById(R.id.tv_status);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        CollectionVO vo = items.get(position);

        String tenant = (vo.tenantName == null || vo.tenantName.trim().isEmpty())
                ? "未登记租客" : vo.tenantName;
        holder.title.setText(String.format(Locale.getDefault(), "%s · %s", vo.roomName, tenant));

        String money = String.format(Locale.getDefault(), "¥%,.2f", vo.amount());
        String billFlag = vo.hasBill ? "" : "（未建账单）";
        holder.sub.setText(String.format(Locale.getDefault(), "%s · 应收 %s%s",
                vo.houseName, money, billFlag));

        if (vo.note == null || vo.note.trim().isEmpty()) {
            holder.note.setVisibility(View.GONE);
        } else {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText("备注：" + vo.note);
        }

        int colorRes;
        String statusText;
        switch (vo.status) {
            case CollectionVO.STATUS_PAID:
                colorRes = R.color.success;
                statusText = "已交";
                break;
            case CollectionVO.STATUS_OVERDUE:
                colorRes = R.color.danger;
                statusText = vo.overdueDays > 0 ? "逾期 " + vo.overdueDays + " 天" : "逾期";
                break;
            case CollectionVO.STATUS_UNPAID:
                colorRes = R.color.accent_dark;
                statusText = "未交";
                break;
            default:
                colorRes = R.color.text_hint;
                statusText = "未登记";
                break;
        }
        int color = ContextCompat.getColor(context, colorRes);
        holder.status.setText(statusText);
        holder.status.setTextColor(color);
        holder.dot.setBackgroundTintList(ColorStateList.valueOf(color));

        if (onItemClick != null) {
            convertView.setOnClickListener(v -> onItemClick.onClick(vo));
        }

        return convertView;
    }

    private static class ViewHolder {
        View dot;
        TextView title;
        TextView sub;
        TextView note;
        TextView status;
    }
}
