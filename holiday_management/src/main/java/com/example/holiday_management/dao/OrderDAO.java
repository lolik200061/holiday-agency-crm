package com.example.holiday_management.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class OrderDAO {

    // Сохранение (INSERT или UPDATE)
    public static boolean saveOrder(Integer orderId, int clientId, int eventId, String datetime, int participants, String status) {
        String query;
        if (orderId == null) {
            // Добавление нового заказа
            query = "INSERT INTO orders (client_id, event_id, event_datetime, participants_count, status) VALUES (?, ?, ?::timestamp, ?, ?)";
        } else {
            // Обновление существующего
            query = "UPDATE orders SET client_id=?, event_id=?, event_datetime=?::timestamp, participants_count=?, status=? WHERE id=?";
        }

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, clientId);
            pstmt.setInt(2, eventId);
            pstmt.setString(3, datetime); // Формат "YYYY-MM-DD HH:mm:00"
            pstmt.setInt(4, participants);
            pstmt.setString(5, status);

            if (orderId != null) {
                pstmt.setInt(6, orderId);
            }

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Метод отмены заказа с автоматическим снятием команды
    public static boolean cancelOrder(int orderId) {
        String deleteStaffQuery = "DELETE FROM order_staff WHERE order_id = ?";
        String updateStatusQuery = "UPDATE orders SET status = 'отменён' WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            // Включаем ручное управление транзакцией
            conn.setAutoCommit(false);

            try (PreparedStatement ps1 = conn.prepareStatement(deleteStaffQuery);
                 PreparedStatement ps2 = conn.prepareStatement(updateStatusQuery)) {

                // 1. Сначала увольняем аниматоров с этого заказа
                ps1.setInt(1, orderId);
                ps1.executeUpdate();

                // 2. Затем ставим заказу статус "отменён"
                ps2.setInt(1, orderId);
                int rows = ps2.executeUpdate();

                // 3. Подтверждаем обе операции
                conn.commit();
                return rows > 0;
            } catch (SQLException e) {
                conn.rollback(); // Если ошибка - откатываем всё назад
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    // Автоматический перевод старых заказов в статус "проведён"
    public static void autoUpdatePastOrders() {
        // Если дата меньше текущей и заказ не отменен и еще не проведен -> делаем проведенным
        String query = "UPDATE orders SET status = 'проведён' " +
                "WHERE event_datetime <= NOW() " +
                "AND status NOT IN ('отменён', 'проведён')";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(query);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    // === НОВЫЙ МЕТОД: Удаление заказа ===
    public static boolean deleteOrder(int orderId) {
        String query = "DELETE FROM orders WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, orderId);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}