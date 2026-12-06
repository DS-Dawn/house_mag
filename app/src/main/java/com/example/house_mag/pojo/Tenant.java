package com.example.house_mag.pojo;

import androidx.annotation.NonNull;

import java.util.Objects;

public class Tenant {
//    tenant_id                text primary key comment '用户id',
//    tenant_id_card           text unique comment '用户身份证号码',
//    tenant_name              text not null comment '用户姓名',
//    tenant_sex               text comment '用户性别',
//    tenant_phone             text comment '用户电话',
//    tenant_id_card_img_front text comment '用户身份证正面图片地址',
//    tenant_id_card_img_back  text comment '用户身份证反面图片地址'

    public String tenantId;
    public String tenantIdCard;
    public String tenantName;
    public String tenantSex;
    public String tenantPhone;
    public String tenantIdCardImgFront;
    public String tenantIdCardImgBack;

    /** 列表展示用的附加信息（来自 room_t_group / room，可为空）。 */
    public String roomName;
    public String comeDate;
    public int isLeave = 1;

    public Tenant() {
    }

    public Tenant(String tenantId, String tenantName, String tenantSex) {
        this.tenantId = tenantId;
        this.tenantName = tenantName;
        this.tenantSex = tenantSex;
    }

    public Tenant(String tenantId, String tenantIdCard, String tenantName, String tenantSex, String tenantPhone) {
        this.tenantId = tenantId;
        this.tenantIdCard = tenantIdCard;
        this.tenantName = tenantName;
        this.tenantSex = tenantSex;
        this.tenantPhone = tenantPhone;
    }

    public Tenant(String tenantId, String tenantIdCard, String tenantName, String tenantSex, String tenantPhone, String tenantIdCardImgFront, String tenantIdCardImgBack) {
        this.tenantId = tenantId;
        this.tenantIdCard = tenantIdCard;
        this.tenantName = tenantName;
        this.tenantSex = tenantSex;
        this.tenantPhone = tenantPhone;
        this.tenantIdCardImgFront = tenantIdCardImgFront;
        this.tenantIdCardImgBack = tenantIdCardImgBack;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getTenantIdCard() {
        return tenantIdCard;
    }

    public void setTenantIdCard(String tenantIdCard) {
        this.tenantIdCard = tenantIdCard;
    }

    public String getTenantName() {
        return tenantName;
    }

    public void setTenantName(String tenantName) {
        this.tenantName = tenantName;
    }

    public String getTenantSex() {
        return tenantSex;
    }

    public void setTenantSex(String tenantSex) {
        this.tenantSex = tenantSex;
    }

    public String getTenantPhone() {
        return tenantPhone;
    }

    public void setTenantPhone(String tenantPhone) {
        this.tenantPhone = tenantPhone;
    }

    public String getTenantIdCardImgFront() {
        return tenantIdCardImgFront;
    }

    public void setTenantIdCardImgFront(String tenantIdCardImgFront) {
        this.tenantIdCardImgFront = tenantIdCardImgFront;
    }

    public String getTenantIdCardImgBack() {
        return tenantIdCardImgBack;
    }

    public void setTenantIdCardImgBack(String tenantIdCardImgBack) {
        this.tenantIdCardImgBack = tenantIdCardImgBack;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tenant tenant = (Tenant) o;
        return Objects.equals(tenantId, tenant.tenantId) && Objects.equals(tenantIdCard, tenant.tenantIdCard) && Objects.equals(tenantName, tenant.tenantName) && Objects.equals(tenantSex, tenant.tenantSex) && Objects.equals(tenantPhone, tenant.tenantPhone) && Objects.equals(tenantIdCardImgFront, tenant.tenantIdCardImgFront) && Objects.equals(tenantIdCardImgBack, tenant.tenantIdCardImgBack);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenantId, tenantIdCard, tenantName, tenantSex, tenantPhone, tenantIdCardImgFront, tenantIdCardImgBack);
    }

    @NonNull
    @Override
    public String toString() {
        return "Tenant{" +
                "tenantId='" + tenantId + '\'' +
                ", tenantIdCard='" + tenantIdCard + '\'' +
                ", tenantName='" + tenantName + '\'' +
                ", tenantSex='" + tenantSex + '\'' +
                ", tenantPhone='" + tenantPhone + '\'' +
                ", tenantIdCardImgFront='" + tenantIdCardImgFront + '\'' +
                ", tenantIdCardImgBack='" + tenantIdCardImgBack + '\'' +
                '}';
    }
}
