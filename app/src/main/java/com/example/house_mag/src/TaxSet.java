package com.example.house_mag.src;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.house_mag.R;
import com.example.house_mag.sql.DatabaseHelper;

import java.util.Objects;
import java.util.UUID;

public class TaxSet extends AppCompatActivity {

    private Handler handler = new Handler();

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.tax_set);

        Objects.requireNonNull(getSupportActionBar()).setTitle("新建水电价格");
        // 显示返回按钮
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Button button = findViewById(R.id.bu_tax);
        EditText etWaterTax = findViewById(R.id.et_water_tax);
        EditText etEleTax = findViewById(R.id.et_electricity_tax);

        button.setOnClickListener(view -> {
            dbHelper = new DatabaseHelper(TaxSet.this);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            String waterTax = etWaterTax.getText().toString();
            String eleTax = etEleTax.getText().toString();

            if(!Objects.equals(waterTax, "") && !Objects.equals(eleTax, "")){
                double waterTaxNum = Double.parseDouble(waterTax);
                double eleTaxNum = Double.parseDouble(eleTax);
                String taxId = UUID.randomUUID().toString();

                db.execSQL("INSERT INTO w_e_tax (tax_id, water_tax, water_unit, electricity_tax, electricity_unit) VALUES (?, ?, ?, ?, ?)",
                        new Object[]{taxId, waterTaxNum, "吨", eleTaxNum, "度"});

                Toast.makeText(this, "添加成功", Toast.LENGTH_SHORT).show();
                handler.postDelayed(this::finish, 100);
            }
            else {
                Toast.makeText(this, "填写不能有空！", Toast.LENGTH_SHORT).show();
            }
        });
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