package com.example.house_mag.src;

import android.content.Intent;
import android.os.Bundle;

import android.view.MenuItem;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;


import com.example.house_mag.R;

import java.util.Objects;

public class RentMag extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.rent_mag);

        Button buRentData = findViewById(R.id.bu_rent_mag_rent_data);
        Button buTaxData = findViewById(R.id.bu_rent_mag_tax_data);
        Button buTenantData = findViewById(R.id.bu_rent_mag_tenant_data);

        Objects.requireNonNull(getSupportActionBar()).setTitle("房租信息");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // 租金数据
        buRentData.setOnClickListener(view -> {
            Intent intent = new Intent(this, RentMagData.class);
            startActivity(intent);
        });
        // 水电数据
        buTaxData.setOnClickListener(view -> {
            Intent intent = new Intent(this, TaxMagData.class);
            startActivity(intent);
        });
        // 租客数据
        buTenantData.setOnClickListener(view -> {
            Intent intent = new Intent(this, TenantMagData.class);
            startActivity(intent);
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