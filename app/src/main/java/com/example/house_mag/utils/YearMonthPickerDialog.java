package com.example.house_mag.utils;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.house_mag.R;

import java.util.Calendar;

/**
 * 只选「年 + 月」的统计月份选择器。
 *
 * <p>数据统计页只需要自然月，原来用 {@code DatePickerDialog} 让用户选到「日」既多余又难用。
 * 这里换成：年份左右切换 + 12 个月份宫格 + 本月/上月快捷按钮。</p>
 *
 * <p>不涉及任何数据库改动，回调里给出 {@code yyyy-MM} 需要的年、月值。</p>
 */
public class YearMonthPickerDialog {

    public interface OnSelectedListener {
        /**
         * @param year  年，例如 2026
         * @param month 月，1-12
         */
        void onSelected(int year, int month);
    }

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;

    private final AppCompatActivity activity;
    private final OnSelectedListener listener;

    private int year;
    private int month;

    private TextView tvYear;
    private GridLayout gridMonths;
    private AlertDialog dialog;

    private YearMonthPickerDialog(AppCompatActivity activity, int year, int month,
                                  OnSelectedListener listener) {
        this.activity = activity;
        this.year = year;
        this.month = month;
        this.listener = listener;
    }

    /** 弹出选择器，year/month 为当前选中的年月。 */
    public static void show(AppCompatActivity activity, int year, int month,
                            OnSelectedListener listener) {
        new YearMonthPickerDialog(activity, year, month, listener).show();
    }

    private void show() {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_year_month, null, false);

        tvYear = view.findViewById(R.id.tv_year);
        gridMonths = view.findViewById(R.id.grid_months);

        view.findViewById(R.id.btn_prev_year).setOnClickListener(v -> {
            if (year > MIN_YEAR) {
                year--;
                render();
            }
        });
        view.findViewById(R.id.btn_next_year).setOnClickListener(v -> {
            if (year < MAX_YEAR) {
                year++;
                render();
            }
        });
        view.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            if (month < 1) month = 1;
            listener.onSelected(year, month);
            dialog.dismiss();
        });

        view.findViewById(R.id.tv_quick_this_month).setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            year = now.get(Calendar.YEAR);
            month = now.get(Calendar.MONTH) + 1;
            render();
        });
        view.findViewById(R.id.tv_quick_last_month).setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            now.add(Calendar.MONTH, -1);
            year = now.get(Calendar.YEAR);
            month = now.get(Calendar.MONTH) + 1;
            render();
        });

        dialog = new AlertDialog.Builder(activity)
                .setView(view)
                .create();
        dialog.show();

        render();
    }

    private void render() {
        tvYear.setText(String.valueOf(year));
        gridMonths.removeAllViews();

        for (int m = 1; m <= 12; m++) {
            TextView cell = new TextView(activity);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = dp(46);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            cell.setLayoutParams(lp);
            cell.setGravity(Gravity.CENTER);
            cell.setText(m + "月");
            cell.setTextSize(14);
            cell.setTypeface(null, android.graphics.Typeface.BOLD);

            boolean selected = m == month;
            cell.setBackgroundResource(selected
                    ? R.drawable.bg_month_cell_selected
                    : R.drawable.bg_month_cell);
            cell.setTextColor(ContextCompat.getColor(activity,
                    selected ? R.color.white : R.color.text_primary));

            final int selectedMonth = m;
            cell.setOnClickListener(v -> {
                month = selectedMonth;
                render();
            });
            gridMonths.addView(cell);
        }
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
