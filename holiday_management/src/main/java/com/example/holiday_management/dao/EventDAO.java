package com.example.holiday_management.dao;

import com.example.holiday_management.model.Event;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.sql.*;

public class EventDAO {

    public static ObservableList<Event> getAllEvents() {
        ObservableList<Event> list = FXCollections.observableArrayList();
        String query = "SELECT * FROM events ORDER BY title";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new Event(rs.getInt("id"), rs.getString("title"),
                        rs.getInt("duration_minutes"), rs.getDouble("price"),
                        rs.getString("description"), rs.getString("photo_path"),
                        rs.getString("age_limit")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static boolean saveEvent(Integer id, String title, int duration, double price, String description, String photoPath, String ageLimit) {
        String query;
        if (id == null) {
            query = "INSERT INTO events (title, duration_minutes, price, description, photo_path, age_limit) VALUES (?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE events SET title=?, duration_minutes=?, price=?, description=?, photo_path=?, age_limit=? WHERE id=?";
        }

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, title);
            pstmt.setInt(2, duration);
            pstmt.setDouble(3, price);
            pstmt.setString(4, description);
            pstmt.setString(5, photoPath);
            pstmt.setString(6, ageLimit);
            if (id != null) pstmt.setInt(7, id);

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String deleteEvent(int id) {
        String query = "DELETE FROM events WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
            return "SUCCESS";
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                return "Это мероприятие уже заказывали. Удаление запрещено, так как оно используется в истории заказов.";
            }
            return "Ошибка БД: " + e.getMessage();
        }
    }
}