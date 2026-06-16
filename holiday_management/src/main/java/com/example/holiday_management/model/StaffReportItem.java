package com.example.holiday_management.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class StaffReportItem {
    private final StringProperty dateTime = new SimpleStringProperty();
    private final StringProperty employeeName = new SimpleStringProperty();
    private final StringProperty role = new SimpleStringProperty();
    private final StringProperty eventTitle = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();

    public StaffReportItem(String dateTime, String employeeName, String role, String eventTitle, String status) {
        this.dateTime.set(dateTime);
        this.employeeName.set(employeeName);
        this.role.set(role);
        this.eventTitle.set(eventTitle);
        this.status.set(status);
    }

    public String getDateTime() { return dateTime.get(); }
    public String getEmployeeName() { return employeeName.get(); }
    public String getRole() { return role.get(); }
    public String getEventTitle() { return eventTitle.get(); }
    public String getStatus() { return status.get(); }
}