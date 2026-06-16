package com.example.holiday_management.model;

import javafx.beans.property.*;

public class RevenueReportItem {
    private final StringProperty eventTitle = new SimpleStringProperty();
    private final StringProperty ageLimit = new SimpleStringProperty();
    private final DoubleProperty price = new SimpleDoubleProperty();
    private final IntegerProperty totalOrders = new SimpleIntegerProperty();
    private final DoubleProperty totalIncome = new SimpleDoubleProperty();

    public RevenueReportItem(String eventTitle, String ageLimit, double price, int totalOrders, double totalIncome) {
        this.eventTitle.set(eventTitle);
        this.ageLimit.set(ageLimit);
        this.price.set(price);
        this.totalOrders.set(totalOrders);
        this.totalIncome.set(totalIncome);
    }

    public String getEventTitle() { return eventTitle.get(); }
    public String getAgeLimit() { return ageLimit.get(); }
    public double getPrice() { return price.get(); }
    public int getTotalOrders() { return totalOrders.get(); }
    public double getTotalIncome() { return totalIncome.get(); }
}