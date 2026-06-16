package com.example.holiday_management.dao;

import com.example.holiday_management.model.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.sql.*;

public class ClientDAO {

    public static ObservableList<User> getAllClients() {
        ObservableList<User> list = FXCollections.observableArrayList();
        // Получаем только пользователей с ролью 'клиент'
        String query = "SELECT u.id, u.full_name, u.phone, u.email, u.login " +
                "FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'клиент'";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new User(rs.getInt("id"), rs.getString("full_name"),
                        rs.getString("phone"), rs.getString("email"), rs.getString("login")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static boolean updateClient(int id, String fullName, String phone, String email, String login, String password) {
        boolean updatePassword = (password != null && !password.trim().isEmpty());
        String query;

        if (updatePassword) {
            // ИЗМЕНЕНИЕ ЗДЕСЬ: password_hash вместо password
            query = "UPDATE users SET full_name=?, phone=?, email=?, login=?, password_hash=? WHERE id=?";
        } else {
            query = "UPDATE users SET full_name=?, phone=?, email=?, login=? WHERE id=?";
        }

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, fullName);
            pstmt.setString(2, phone);
            pstmt.setString(3, email);
            pstmt.setString(4, login);
            if (updatePassword) {
                pstmt.setString(5, password);
                pstmt.setInt(6, id);
            } else {
                pstmt.setInt(5, id);
            }
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String deleteClient(int id) {
        String query = "DELETE FROM users WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
            return "SUCCESS";
        } catch (SQLException e) {
            // Если у клиента есть заказы, PostgreSQL выбросит ошибку 23503 (foreign_key_violation)
            if ("23503".equals(e.getSQLState())) {
                return "У этого клиента есть оформленные заказы. Удаление невозможно.";
            }
            return "Ошибка базы данных: " + e.getMessage();
        }
    }
    public static boolean addClient(String fullName, String phone, String email, String login, String password) {
        // ИЗМЕНЕНИЕ ЗДЕСЬ: password_hash вместо password
        String query = "INSERT INTO users (full_name, phone, email, login, password_hash, role_id) " +
                "VALUES (?, ?, ?, ?, ?, (SELECT id FROM roles WHERE name = 'клиент'))";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, fullName);
            pstmt.setString(2, phone);
            pstmt.setString(3, email);
            pstmt.setString(4, login);
            pstmt.setString(5, password);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}