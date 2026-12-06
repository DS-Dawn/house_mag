package com.example.house_mag.src;

import static com.example.house_mag.utils.ShareUtils.saveBitmapToFile;
import static com.example.house_mag.utils.ShareUtils.shareImageToWeChat;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.Handler;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import java.io.File;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.pojo.vo.RentVO;
import com.example.house_mag.sql.DatabaseHelper;

import java.sql.Date;
import java.util.Objects;

public class RentData extends AppCompatActivity {

    private RentVO rentVO = new RentVO();
    private Handler handler = new Handler();

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("租金信息");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        DatabaseHelper dbHelper = new DatabaseHelper(RentData.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Intent intent = getIntent();
        String roomTaxId = intent.getStringExtra("roomTaxId");

        TextView tvRentRoomName = findViewById(R.id.tv_rent_room_name);
        TextView tvRentRent = findViewById(R.id.tv_rent_rent);
        TextView tvRentWaterPrice = findViewById(R.id.tv_rent_water_price);
        TextView tvRentElectricityPrice = findViewById(R.id.tv_rent_electricity_price);
        TextView tvRentWaterUser = findViewById(R.id.tv_rent_water_user);
        TextView tvRentElectricityUser = findViewById(R.id.tv_rent_electricity_user);
        TextView tvRentWater = findViewById(R.id.tv_rent_water);
        TextView tvRentElectricity = findViewById(R.id.tv_rent_electricity);
        TextView tvRentWaterLast = findViewById(R.id.tv_rent_water_last);
        TextView tvRentElectricityLast = findViewById(R.id.tv_rent_electricity_last);
        TextView tvRentTotalCost = findViewById(R.id.tv_rent_total_cost);
        TextView tvRentSettlement = findViewById(R.id.tv_rent_settlement);
        TextView tvRentWaterTax = findViewById(R.id.tv_rent_water_tax);
        TextView tvRentEleTax = findViewById(R.id.tv_rent_ele_tax);
        TextView tvRentIsCharge = findViewById(R.id.tv_rent_is_charge);

        Cursor cursor = db.query("room_w_e_tax", null, "room_tax_id = ?",
                new String[]{roomTaxId}, null, null, null);

        if(cursor.moveToFirst()){
            @SuppressLint("Range") String roomId = cursor.getString(cursor.getColumnIndex("room_id"));
            @SuppressLint("Range") String tax_id = cursor.getString(cursor.getColumnIndex("tax_id"));
            @SuppressLint("Range") double rent = cursor.getDouble(cursor.getColumnIndex("rent"));
            @SuppressLint("Range") int waterLast = cursor.getInt(cursor.getColumnIndex("water_last"));
            @SuppressLint("Range") int electricityLast = cursor.getInt(cursor.getColumnIndex("electricity_last"));
            @SuppressLint("Range") int water = cursor.getInt(cursor.getColumnIndex("water"));
            @SuppressLint("Range") int electricity = cursor.getInt(cursor.getColumnIndex("electricity"));
            @SuppressLint("Range") double waterPrice = cursor.getDouble(cursor.getColumnIndex("water_price"));
            @SuppressLint("Range") double electricityPrice = cursor.getDouble(cursor.getColumnIndex("electricity_price"));
            @SuppressLint("Range") double totalCost = cursor.getDouble(cursor.getColumnIndex("total_cost"));
            @SuppressLint("Range") Date settlement = Date.valueOf(cursor.getString(cursor.getColumnIndex("settlement")));
            @SuppressLint("Range") int isCharge = cursor.getInt(cursor.getColumnIndex("is_charge"));

            // 计算使用的水/电
            int waterUser = water - waterLast;
            int electricityUser = electricity - electricityLast;

            if(isCharge == 0)tvRentIsCharge.setText("租客是否结账：否");
            else tvRentIsCharge.setText("租客是否结账：是");

            tvRentRent.setText("租金：" + rent+ "元");
            tvRentWaterPrice.setText("水费：" + waterPrice + "元");
            tvRentElectricityPrice.setText("电费：" + electricityPrice+ "元");
            tvRentWaterUser.setText("本月用水：" + waterUser + "吨");
            tvRentElectricityUser.setText("本月用电：" + electricityUser + "度");
            tvRentWater.setText("(截止本月)房间总用水：" + water + "吨");
            tvRentElectricity.setText("(截止本月)房间总用电：" + electricity + "度");
            tvRentWaterLast.setText("(截止上个月)历史用水：" + waterLast + "吨");
            tvRentElectricityLast.setText("(截止上个月)历史用电：" + electricityLast + "度");
            tvRentTotalCost.setText("本月总费用：" + totalCost + "元");
            tvRentSettlement.setText("记账日期：" + settlement.toString());

            if (!Objects.equals(roomId, null)){
                cursor = db.query("room", null, "room_id = ?",
                        new String[]{roomId}, null, null, null);
                if(cursor.moveToFirst()){
                    @SuppressLint("Range") String roomName = cursor.getString(cursor.getColumnIndex("room_name"));
                    tvRentRoomName.setText("房间：" + roomName);
                    rentVO.setRoomName(roomName);
                }
            }

            cursor = db.query("w_e_tax", null, "tax_id = ?",
                    new String[]{tax_id}, null, null, null);
            if(cursor.moveToFirst()){
                @SuppressLint("Range") double waterTax = cursor.getDouble(cursor.getColumnIndex("water_tax"));
                @SuppressLint("Range") String waterUnit = cursor.getString(cursor.getColumnIndex("water_unit"));
                @SuppressLint("Range") double electricityTax = cursor.getDouble(cursor.getColumnIndex("electricity_tax"));
                @SuppressLint("Range") String electricityUnit = cursor.getString(cursor.getColumnIndex("electricity_unit"));
                rentVO.setWaterTax(waterTax);
                rentVO.setWaterUnit(waterUnit);
                rentVO.setElectricityTax(electricityTax);
                rentVO.setElectricityUnit(electricityUnit);

                tvRentWaterTax.setText("水费单位：" + waterTax + "元/吨");
                tvRentEleTax.setText("电费单位：" + electricityTax + "元/度");
            }
            rentVO.setRent(rent);
            rentVO.setWaterLast(waterLast);
            rentVO.setElectricityLast(electricityLast);
            rentVO.setWater(water);
            rentVO.setElectricity(electricity);
            rentVO.setWaterUser(waterUser);
            rentVO.setElectricityUser(electricityUser);
            rentVO.setWaterPrice(waterPrice);
            rentVO.setElectricityPrice(electricityPrice);
            rentVO.setTotalCost(totalCost);
            rentVO.setSettlement(settlement);

            cursor.close();
        }

        Button buSetCharge =  findViewById(R.id.bu_set_charge);
        Button buRentShare =  findViewById(R.id.bu_rent_share);
        Button buRentDel =  findViewById(R.id.bu_rent_del);

        buSetCharge.setOnClickListener(view -> {
            showRentChargeDialog(roomTaxId);
        });

        buRentShare.setOnClickListener(view -> {
            shareWXRentData();
        });

        buRentDel.setOnClickListener(view -> {
            showConfirmationDialog(roomTaxId);
        });

        cursor.close();
        db.close();
    }

    private void shareWXRentData() {
        Bitmap rentDataBitmap = createRentDataBitmap();
        File file = saveBitmapToFile(this, rentDataBitmap);
        shareImageToWeChat(this, file);
    }

    private void showRentChargeDialog(String roomTaxId){
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("是否确认已收取租金？"); // 设置消息

        builder.setPositiveButton("确定", (dialog, which) -> setRentCharge(roomTaxId));
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void setRentCharge(String roomTaxId){
        DatabaseHelper dbHelper = new DatabaseHelper(RentData.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            String sql = "UPDATE room_w_e_tax SET is_charge = 1 WHERE room_tax_id = ?;";
            SQLiteStatement statement = db.compileStatement(sql);
            statement.bindString(1, roomTaxId);
            statement.execute();
            statement.close();
            Toast.makeText(this, "修改成功", Toast.LENGTH_SHORT).show();
        } finally {
            db.close();
            handler.postDelayed(this::finish, 200);
        }
    }

    private Bitmap createRentDataBitmap() {
        // 创建 Bitmap 对象
        int width = 810; // 图片宽度
        int height = 1000; // 图片高度
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // 设置背景颜色
        Paint backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.WHITE);
        canvas.drawRect(0, 0, width, height, backgroundPaint);

        // 设置文本样式
        Paint textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(40);
        textPaint.setAntiAlias(true);

        // 绘制标题
        canvas.drawText("租金收据", 50, 80, textPaint);
        // 绘制数据
        int y = 150;
        canvas.drawText("房间: " + rentVO.getRoomName(), 50, y, textPaint);
        y += 60;
        canvas.drawText("（截止上月）总用水: " + rentVO.getWaterLast() + " 吨", 50, y, textPaint);
        y += 60;
        canvas.drawText("（截止本月）总用水: " + rentVO.getWater() + " 吨", 50, y, textPaint);
        y += 60;
        canvas.drawText("当月用水: " + rentVO.getWaterUser() + " 吨", 50, y, textPaint);
        y += 60;
        canvas.drawText("（截止上月）总用电: :" + rentVO.getElectricityLast() + " 度", 50, y, textPaint);
        y += 60;
        canvas.drawText("（截止本月）总用电: " + rentVO.getElectricity() + " 度", 50, y, textPaint);
        y += 60;
        canvas.drawText("当月用电: " + rentVO.getElectricityUser() + " 度", 50, y, textPaint);
        y += 60;
        canvas.drawText("水费单位: " + rentVO.getWaterTax() + " 元/吨", 50, y, textPaint);
        y += 60;
        canvas.drawText("电费单位: " + rentVO.getElectricityTax() + " 元/度", 50, y, textPaint);
        y += 60;
        canvas.drawText("水费: " + rentVO.getWaterPrice() + " 元", 50, y, textPaint);
        y += 60;
        canvas.drawText("电费: " + rentVO.getElectricityPrice() + " 元", 50, y, textPaint);
        y += 60;
        canvas.drawText("租金: " + rentVO.getRent() + " 元", 50, y, textPaint);
        y += 60;
        canvas.drawText("总费用: " + rentVO.getTotalCost() + " 元", 50, y, textPaint);
        y += 60;
        canvas.drawText("记账日期: " + rentVO.getSettlement(), 50, y, textPaint);

        return bitmap;
    }

    private void showConfirmationDialog(String roomTaxId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("确认操作"); // 设置标题
        builder.setMessage("您确定要执行此操作吗？"); // 设置消息

        builder.setPositiveButton("确定", (dialog, which) -> performAction(roomTaxId));
        builder.setNegativeButton("取消", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    // 执行删除操作
    private void performAction(String roomTaxId) {
        DatabaseHelper dbHelper = new DatabaseHelper(RentData.this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        try {
            String table = "room_w_e_tax";
            String whereClause = "room_tax_id = ?";
            int delete = db.delete(table, whereClause, new String[]{roomTaxId});

            if(delete > 0){
                Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();
            }
            else {
                Toast.makeText(this, "删除失败，未找到相关记录", Toast.LENGTH_SHORT).show();
            }
        } finally {
            db.close();
            handler.postDelayed(this::finish, 200);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // 返回按钮的 ID
            finish(); // 关闭当前 Activity，返回上一页
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}