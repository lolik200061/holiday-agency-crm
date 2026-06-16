package com.example.holiday_management.model;

public class Feedback {
    private int id;
    private int clientId;
    private String clientName;
    private String clientEmail; // НОВОЕ ПОЛЕ
    private String text;
    private String dateTime;
    private boolean isProcessed;
    private String adminResponse;

    public Feedback(int id, int clientId, String clientName, String clientEmail, String text, String dateTime, boolean isProcessed, String adminResponse) {
        this.id = id;
        this.clientId = clientId;
        this.clientName = clientName;
        this.clientEmail = clientEmail;
        this.text = text;
        this.dateTime = dateTime;
        this.isProcessed = isProcessed;
        this.adminResponse = adminResponse;
    }

    public int getId() { return id; }
    public String getClientName() { return clientName; }
    public String getClientEmail() { return clientEmail; } // НОВЫЙ ГЕТТЕР
    public String getText() { return text; }
    public String getDateTime() { return dateTime; }
    public boolean isProcessed() { return isProcessed; }
    public String getAdminResponse() { return adminResponse; }
}