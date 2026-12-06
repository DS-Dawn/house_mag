package com.example.house_mag.pojo;

import java.sql.Date;

public class Rent {
    public String roomTaxId;
    public String roomId;
    public String taxId;
    public Double rent;
    public Integer waterLast;
    public Integer electricityLast;
    public Integer water;
    public Integer electricity;
    public Double waterPrice;
    public Double electricityPrice;
    public Double totalCost;
    public Date settlement;
    public Integer isCharge;

    public Rent() {
    }

    public String getRoomTaxId() {
        return roomTaxId;
    }

    public void setRoomTaxId(String roomTaxId) {
        this.roomTaxId = roomTaxId;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public Double getRent() {
        return rent;
    }

    public void setRent(Double rent) {
        this.rent = rent;
    }

    public Integer getWaterLast() {
        return waterLast;
    }

    public void setWaterLast(Integer waterLast) {
        this.waterLast = waterLast;
    }

    public Integer getElectricityLast() {
        return electricityLast;
    }

    public void setElectricityLast(Integer electricityLast) {
        this.electricityLast = electricityLast;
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

    public Double getWaterPrice() {
        return waterPrice;
    }

    public void setWaterPrice(Double waterPrice) {
        this.waterPrice = waterPrice;
    }

    public Double getElectricityPrice() {
        return electricityPrice;
    }

    public void setElectricityPrice(Double electricityPrice) {
        this.electricityPrice = electricityPrice;
    }

    public Double getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(Double totalCost) {
        this.totalCost = totalCost;
    }

    public Date getSettlement() {
        return settlement;
    }

    public void setSettlement(Date settlement) {
        this.settlement = settlement;
    }

    public Integer getIsCharge() {
        return isCharge;
    }

    public void setIsCharge(Integer isCharge) {
        this.isCharge = isCharge;
    }
}
