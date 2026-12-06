package com.example.house_mag.pojo.vo;

/**
 * 收租情况的一行：某个房间在某个自然月的交租状态。
 * 数据全部由现有表推导，备注存在新增的 rent_collection 表里。
 */
public class CollectionVO {

    public static final int STATUS_PAID = 0;     // 已交
    public static final int STATUS_UNPAID = 1;   // 有账单未收
    public static final int STATUS_NO_BILL = 2;  // 当月没有账单
    public static final int STATUS_OVERDUE = 3;  // 已过缴费日仍未交

    public String houseName;
    public String roomId;
    public String roomName;
    public String tenantName;
    public String note;

    public Double rent;
    public Double billCost;
    public boolean hasBill;
    public boolean charged;

    public int status;
    public long overdueDays;

    /** 应收金额：优先用当月账单金额，没有账单就用房间租金。 */
    public double amount() {
        if (billCost != null) {
            return billCost;
        }
        return rent == null ? 0.0 : rent;
    }
}
