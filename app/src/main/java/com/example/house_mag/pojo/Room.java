package com.example.house_mag.pojo;

import java.util.Objects;

public class Room {
//    room_id   text primary key comment '房间id',
//    room_name text not null comment '房间名',
//    rent      real comment '单间租金'

    public String roomId;
    public String roomName;
    public Double rent;

    public Room() {
    }

    public Room(String roomId, String roomName, Double rent) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.rent = rent;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Room room = (Room) o;
        return Objects.equals(roomId, room.roomId) && Objects.equals(roomName, room.roomName) && Objects.equals(rent, room.rent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roomId, roomName, rent);
    }

    @Override
    public String toString() {
        return "Room{" +
                "roomId='" + roomId + '\'' +
                ", roomName='" + roomName + '\'' +
                ", rent=" + rent +
                '}';
    }
}
