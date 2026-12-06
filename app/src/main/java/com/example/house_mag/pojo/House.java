package com.example.house_mag.pojo;

import androidx.annotation.NonNull;

import java.util.Objects;

public class House {
//    house_id    text primary key comment '房产id',
//    house_name  text unique comment '房产名',
//    room_number integer comment '房间总数'

    public String houseId;
    public String houseName;
    public Integer roomNumber;

    public House() {
    }

    public House(String houseId, String houseName, Integer roomNumber) {
        this.houseId = houseId;
        this.houseName = houseName;
        this.roomNumber = roomNumber;
    }

    public String getHouseId() {
        return houseId;
    }

    public void setHouseId(String houseId) {
        this.houseId = houseId;
    }

    public String getHouseName() {
        return houseName;
    }

    public void setHouseName(String houseName) {
        this.houseName = houseName;
    }

    public Integer getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(Integer roomNumber) {
        this.roomNumber = roomNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        House house = (House) o;
        return Objects.equals(houseId, house.houseId) && Objects.equals(houseName, house.houseName) && Objects.equals(roomNumber, house.roomNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(houseId, houseName, roomNumber);
    }

    @NonNull
    @Override
    public String toString() {
        return "House{" +
                "houseId='" + houseId + '\'' +
                ", houseName='" + houseName + '\'' +
                ", roomNumber=" + roomNumber +
                '}';
    }
}
