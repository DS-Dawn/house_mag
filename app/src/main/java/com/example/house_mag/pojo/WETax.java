package com.example.house_mag.pojo;

import androidx.annotation.NonNull;

import java.util.Objects;

public class WETax {
//    tax_id           text primary key comment '水电税id',
//    water_tax        real not null comment '水价格',
//    water_unit       text not null comment '水单位',
//    electricity_tax  real not null comment '电价格',
//    electricity_unit text not null comment '电单位'

    public String taxId;
    public Double waterTax;
    public String waterUnit;
    public Double electricityTax;
    public String electricityUnit;

    public WETax() {
    }

    public WETax(String taxId, Double waterTax, String waterUnit, Double electricityTax, String electricityUnit) {
        this.taxId = taxId;
        this.waterTax = waterTax;
        this.waterUnit = waterUnit;
        this.electricityTax = electricityTax;
        this.electricityUnit = electricityUnit;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public Double getWaterTax() {
        return waterTax;
    }

    public void setWaterTax(Double waterTax) {
        this.waterTax = waterTax;
    }

    public String getWaterUnit() {
        return waterUnit;
    }

    public void setWaterUnit(String waterUnit) {
        this.waterUnit = waterUnit;
    }

    public Double getElectricityTax() {
        return electricityTax;
    }

    public void setElectricityTax(Double electricityTax) {
        this.electricityTax = electricityTax;
    }

    public String getElectricityUnit() {
        return electricityUnit;
    }

    public void setElectricityUnit(String electricityUnit) {
        this.electricityUnit = electricityUnit;
    }

    @NonNull
    @Override
    public String toString() {
        return "WETax{" +
                "taxId='" + taxId + '\'' +
                ", waterTax=" + waterTax +
                ", waterUnit='" + waterUnit + '\'' +
                ", electricityTax=" + electricityTax +
                ", electricityUnit='" + electricityUnit + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WETax weTax = (WETax) o;
        return Objects.equals(taxId, weTax.taxId) && Objects.equals(waterTax, weTax.waterTax) && Objects.equals(waterUnit, weTax.waterUnit) && Objects.equals(electricityTax, weTax.electricityTax) && Objects.equals(electricityUnit, weTax.electricityUnit);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taxId, waterTax, waterUnit, electricityTax, electricityUnit);
    }
}
