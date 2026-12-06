package com.example.house_mag.adapter;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.house_mag.R;
import com.example.house_mag.pojo.WETax;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.List;

public class TaxListCustomAdapter extends ArrayAdapter<WETax> {

    private Handler handler = new Handler();
    private Context context;
    private List<WETax> items;

    public TaxListCustomAdapter(Context context, List<WETax> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        TaxListCustomAdapter.ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.list_item, parent, false);
            holder = new TaxListCustomAdapter.ViewHolder();
            holder.textView = convertView.findViewById(R.id.tv_list);
            holder.btnDelete = convertView.findViewById(R.id.btnDelete);
            convertView.setTag(holder);
        } else {
            holder = (TaxListCustomAdapter.ViewHolder) convertView.getTag();
        }

        Double waterTax = items.get(position).getWaterTax();
        Double electricityTax = items.get(position).getElectricityTax();
        String waterUnit = items.get(position).getWaterUnit();
        String electricityUnit = items.get(position).getElectricityUnit();

        String str = "水费价格：" + waterTax + "/" + waterUnit + "\n电费价格：" + electricityTax + "/" + electricityUnit;
        holder.textView.setText(str);

        // 设置删除按钮的点击事件
        holder.btnDelete.setOnClickListener(v -> {
            // 处理删除逻辑
            showConfirmationDialog(items.get(position).getTaxId(), position);
        });

        return convertView;
    }

    private void showConfirmationDialog(String taxId, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

        // 确认按钮
        builder.setPositiveButton("确定", (dialog, which) -> performAction(taxId, position));
        // 取消按钮
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        // 创建并显示弹框
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // 执行删除操作
    private void performAction(String taxId, int position) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        try (SQLiteDatabase db = dbHelper.getWritableDatabase()) {
            items.remove(position);
            notifyDataSetChanged();
            int delete = db.delete("w_e_tax", "tax_id = ?", new String[]{taxId});
            if (delete > 0) {
                Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private static class ViewHolder {
        TextView textView;
        Button btnDelete;
    }
}
