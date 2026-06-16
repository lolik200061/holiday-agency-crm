package com.example.holiday_management.model;

public class User {
    private int id;
    private String fullName;
    private String phone;
    private String email;
    private String login;
    private String password; // НОВОЕ ПОЛЕ: ПАРОЛЬ

    private String position;
    private String inn;
    private String passport_data;

    // Конструктор для Клиента
    public User(int id, String fullName, String phone, String email, String login) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.login = login;
    }

    // Конструктор для Сотрудника (полный набор данных)
    public User(int id, String fullName, String phone, String email, String login, String password, String position, String inn, String passport_data) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.login = login;
        this.password = password;
        this.position = position;
        this.inn = inn;
        this.passport_data = passport_data;
    }
    public int getId() { return id; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getLogin() { return login; }
    public String getPassword() { return password; } // Геттер пароля
    public String getPosition() { return position; }
    public String getInn() { return inn; }
    public String getPassportData() { return passport_data; } // Оставляем CamelCase для Java-логики, если нужно
}