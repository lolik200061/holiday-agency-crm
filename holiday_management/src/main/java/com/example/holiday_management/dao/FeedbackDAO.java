package com.example.holiday_management.dao;

import com.example.holiday_management.model.Feedback;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FeedbackDAO {

    public static List<Feedback> getAllFeedback() {
        List<Feedback> list = new ArrayList<>();
        // ДОБАВЛЕН u.email В SELECT
        String query = "SELECT f.id, f.client_id, u.full_name, u.email, f.message_text, f.created_at, f.is_processed, f.admin_response " +
                "FROM feedback f JOIN users u ON f.client_id = u.id " +
                "ORDER BY f.created_at DESC";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new Feedback(
                        rs.getInt("id"), rs.getInt("client_id"), rs.getString("full_name"),
                        rs.getString("email"), // ВЫТЯГИВАЕМ EMAIL
                        rs.getString("message_text"), rs.getString("created_at"),
                        rs.getBoolean("is_processed"), rs.getString("admin_response")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static boolean markAsProcessed(int feedbackId, String adminResponse) {
        // Обновляем статус на true и записываем ответ в БД
        String query = "UPDATE feedback SET is_processed = true, admin_response = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, adminResponse);
            pstmt.setInt(2, feedbackId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    // === НОВЫЙ МЕТОД: Быстрый подсчет количества сообщений для автообновления ===
    public static int getFeedbackCount() {
        String query = "SELECT COUNT(id) FROM feedback";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}