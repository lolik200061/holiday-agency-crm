package com.example.holiday_management.model;

public class UserSession {
    public static int userId;
    public static String userName;
    public static String role;

    // Метод для очистки сессии при выходе (пригодится на будущее)
    public static void cleanSession() {
        userId = 0;
        userName = null;
        role = null;
    }
}