package com.example.house_mag.pojo.vo;

public class TaxVO {
    public Integer water;
    public Integer electricity;

    public TaxVO(Integer water, Integer electricity) {
        this.water = water;
        this.electricity = electricity;
    }

    public Integer getWater() {
        return water;
    }

    public void setWater(Integer water) {
        this.water = water;
    }

    public Integer getElectricity() {
        return electricity;
    }

    public void setElectricity(Integer electricity) {
        this.electricity = electricity;
    }
}
