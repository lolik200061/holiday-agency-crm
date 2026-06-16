package com.example.holiday_management.model;

import javafx.beans.property.*;

public class Order {
    private final IntegerProperty id = new SimpleIntegerProperty();
    private final IntegerProperty clientId = new SimpleIntegerProperty();
    private final IntegerProperty eventId = new SimpleIntegerProperty();

    private final StringProperty clientName = new SimpleStringProperty();
    private final StringProperty eventTitle = new SimpleStringProperty();
    private final StringProperty eventDateTime = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();

    public Order(int id, int clientId, int eventId, String clientName, String eventTitle, String eventDateTime, String status) {
        this.id.set(id);
        this.clientId.set(clientId);
        this.eventId.set(eventId);
        this.clientName.set(clientName);
        this.eventTitle.set(eventTitle);
        this.eventDateTime.set(eventDateTime);
        this.status.set(status);
    }

    public int getId() { return id.get(); }
    public int getClientId() { return clientId.get(); }
    public int getEventId() { return eventId.get(); }

    public String getEventDateTime() { return eventDateTime.get(); }
    public String getEventTitle() { return eventTitle.get(); }
    public String getStatus() { return status.get(); }
    public String getClientName() { return clientName.get(); }
}