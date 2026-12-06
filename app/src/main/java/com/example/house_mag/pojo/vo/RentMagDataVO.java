package com.example.house_mag.pojo.vo;

import java.sql.Date;

public class RentMagDataVO {
    public String roomTaxId;
    public String roomId;
    public String roomName;
    public Double rent;
    public Double waterPrice;
    public Double electricityPrice;
    public Double totalCost;
    public Date settlement;
    public Integer isCharge;

    public RentMagDataVO() {
    }

    public RentMagDataVO(String roomTaxId, String roomId, String roomName, Double rent, Double waterPrice, Double electricityPrice, Double totalCost, Date settlement, Integer isCharge) {
        this.roomTaxId = roomTaxId;
        this.roomId = roomId;
        this.roomName = roomName;
        this.rent = rent;
        this.waterPrice = waterPrice;
        this.electricityPrice = electricityPrice;
        this.totalCost = totalCost;
        this.settlement = settlement;
        this.isCharge = isCharge;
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

    @Override
    public String toString() {
        return "RentMagDataVO{" +
                "roomTaxId='" + roomTaxId + '\'' +
                ", roomId='" + roomId + '\'' +
                ", roomName='" + roomName + '\'' +
                ", rent=" + rent +
                ", waterPrice=" + waterPrice +
                ", electricityPrice=" + electricityPrice +
                ", totalCost=" + totalCost +
                ", settlement=" + settlement +
                ", isCharge=" + isCharge +
                '}';
    }
}
