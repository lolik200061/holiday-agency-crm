package com.example.holiday_management.dao;

import com.example.holiday_management.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {

    public static List<User> getAllEmployees() {
        List<User> list = new ArrayList<>();
        // Оставили только 'сотрудник', убрали 'администратор'
        String query = "SELECT u.id, u.full_name, u.phone, u.email, u.login, u.password_hash, ed.position, ed.inn, ed.passport_data " +
                "FROM users u " +
                "JOIN roles r ON u.role_id = r.id " +
                "LEFT JOIN employee_details ed ON u.id = ed.user_id " +
                "WHERE LOWER(TRIM(r.name)) = 'сотрудник' " +
                "ORDER BY u.full_name";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new User(
                        rs.getInt("id"), rs.getString("full_name"), rs.getString("phone"),
                        rs.getString("email"), rs.getString("login"), rs.getString("password_hash"),
                        rs.getString("position"), rs.getString("inn"), rs.getString("passport_data")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static String addEmployee(String fullName, String phone, String email, String login, String password, String position, String inn, String passport) {
        String roleQuery = "SELECT id FROM roles WHERE LOWER(TRIM(name)) = 'сотрудник' LIMIT 1";
        String insertUser = "INSERT INTO users (role_id, full_name, phone, email, login, password_hash) VALUES (?, ?, ?, ?, ?, ?)";
        String insertDetails = "INSERT INTO employee_details (user_id, position, inn, passport_data) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int roleId = 2;
                try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(roleQuery)) {
                    if (rs.next()) roleId = rs.getInt("id");
                }

                int newUserId;
                try (PreparedStatement pstmt = conn.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
                    pstmt.setInt(1, roleId); pstmt.setString(2, fullName); pstmt.setString(3, phone);
                    pstmt.setString(4, email); pstmt.setString(5, login); pstmt.setString(6, password);
                    pstmt.executeUpdate();
                    ResultSet keys = pstmt.getGeneratedKeys();
                    if (keys.next()) newUserId = keys.getInt(1); else throw new SQLException("Ошибка ID");
                }

                try (PreparedStatement pstmt = conn.prepareStatement(insertDetails)) {
                    pstmt.setInt(1, newUserId); pstmt.setString(2, position); pstmt.setString(3, inn); pstmt.setString(4, passport);
                    pstmt.executeUpdate();
                }

                conn.commit(); return "SUCCESS";
            } catch (SQLException ex) { conn.rollback(); return "Ошибка БД: " + ex.getMessage(); }
        } catch (SQLException e) { return "Ошибка: " + e.getMessage(); }
    }

    // ТЕПЕРЬ ОБНОВЛЯЕМ ПАРОЛЬ ТОЛЬКО ЕСЛИ ОН БЫЛ ВВЕДЕН
    public static String updateEmployee(int id, String fullName, String phone, String email, String login, String password, String position, String inn, String passport) {
        boolean updatePassword = (password != null && !password.trim().isEmpty());

        String updateUser;
        if (updatePassword) {
            updateUser = "UPDATE users SET full_name=?, phone=?, email=?, login=?, password_hash=? WHERE id=?";
        } else {
            updateUser = "UPDATE users SET full_name=?, phone=?, email=?, login=? WHERE id=?";
        }

        String updateDetails = "UPDATE employee_details SET position=?, inn=?, passport_data=? WHERE user_id=?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Обновляем основную таблицу users
                try (PreparedStatement pstmt = conn.prepareStatement(updateUser)) {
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
                    pstmt.executeUpdate();
                }

                // 2. Обновляем детали сотрудника
                try (PreparedStatement pstmt = conn.prepareStatement(updateDetails)) {
                    pstmt.setString(1, position);
                    pstmt.setString(2, inn);
                    pstmt.setString(3, passport);
                    pstmt.setInt(4, id);

                    if (pstmt.executeUpdate() == 0) {
                        try (PreparedStatement ins = conn.prepareStatement("INSERT INTO employee_details (user_id, position, inn, passport_data) VALUES (?, ?, ?, ?)")) {
                            ins.setInt(1, id); ins.setString(2, position); ins.setString(3, inn); ins.setString(4, passport); ins.executeUpdate();
                        }
                    }
                }
                conn.commit();
                return "SUCCESS";
            } catch (SQLException ex) {
                conn.rollback();
                return "Ошибка БД: " + ex.getMessage();
            }
        } catch (SQLException e) {
            return "Ошибка: " + e.getMessage();
        }
    }

    public static String deleteEmployee(int id) {
        try (Connection conn = DatabaseManager.getConnection(); PreparedStatement pstmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            pstmt.setInt(1, id); pstmt.executeUpdate(); return "SUCCESS";
        } catch (SQLException e) { return "Сотрудник привязан к заказам! Снимите его с расписания."; }
    }
}