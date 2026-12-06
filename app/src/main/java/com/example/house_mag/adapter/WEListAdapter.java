package com.example.house_mag.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.house_mag.R;
import com.example.house_mag.pojo.WETax;

import java.util.List;

public class WEListAdapter extends ArrayAdapter<WETax> {

    private Context context;
    private List<WETax> items;

    public WEListAdapter(Context context, List<WETax> items) {
        super(context, R.layout.list_item, items);
        this.context = context;
        this.items = items;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return createItemView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return createItemView(position, convertView, parent);
    }

    private View createItemView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(android.R.layout.simple_spinner_item, parent, false);
        }

        TextView textView = convertView.findViewById(android.R.id.text1);
        Double waterTax = items.get(position).getWaterTax();
        Double electricityTax = items.get(position).getElectricityTax();
        String waterUnit = items.get(position).getWaterUnit();
        String electricityUnit = items.get(position).getElectricityUnit();

        String str = "水:" + waterTax + "元/" + waterUnit + " 电:" + electricityTax + "元/" + electricityUnit;
        textView.setText(str);

        return convertView;
    }

    private static class ViewHolder {
        TextView textView;
    }
}
