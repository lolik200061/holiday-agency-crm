package com.example.holiday_management.model;

public class OrderStaff {
    private int id;
    private int orderId;
    private int employeeId;
    private String employeeName;
    private String staffRole;

    public OrderStaff(int id, int orderId, int employeeId, String employeeName, String staffRole) {
        this.id = id;
        this.orderId = orderId;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.staffRole = staffRole;
    }

    public int getId() { return id; }
    public int getOrderId() { return orderId; }
    public int getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public String getStaffRole() { return staffRole; }
}