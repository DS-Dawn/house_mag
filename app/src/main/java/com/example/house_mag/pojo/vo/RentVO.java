package com.example.house_mag.pojo.vo;

import java.sql.Date;

public class RentVO {

    public String roomName;
    public Double rent;
    public Integer waterLast;
    public Integer electricityLast;
    public Integer water;
    public Integer electricity;
    public Integer waterUser;
    public Integer electricityUser;
    public Double waterPrice;
    public Double electricityPrice;
    public Double totalCost;
    public Date settlement;
    public Double waterTax;
    public String waterUnit;
    public Double electricityTax;
    public String electricityUnit;

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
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

    public Integer getWaterUser() {
        return waterUser;
    }

    public void setWaterUser(Integer waterUser) {
        this.waterUser = waterUser;
    }

    public Integer getElectricityUser() {
        return electricityUser;
    }

    public void setElectricityUser(Integer electricityUser) {
        this.electricityUser = electricityUser;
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
}
