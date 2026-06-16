package com.example.holiday_management.dao;

import com.example.holiday_management.model.OrderStaff;
import com.example.holiday_management.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDAO {

    // Получить всех сотрудников, назначенных на конкретный заказ
    public static List<OrderStaff> getStaffForOrder(int orderId) {
        List<OrderStaff> list = new ArrayList<>();
        String query = "SELECT os.id, os.order_id, os.employee_id, u.full_name, os.staff_role " +
                "FROM order_staff os JOIN users u ON os.employee_id = u.id " +
                "WHERE os.order_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, orderId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new OrderStaff(rs.getInt("id"), rs.getInt("order_id"), rs.getInt("employee_id"),
                        rs.getString("full_name"), rs.getString("staff_role")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<User> getAvailableEmployees() {
        List<User> list = new ArrayList<>();
        // Здесь тоже оставляем строго 'сотрудник'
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

    // Ручное назначение сотрудника (сработает триггер trg_staff_schedule_overlap в БД)
    public static String assignEmployee(int orderId, int employeeId, String role) {
        String query = "INSERT INTO order_staff (order_id, employee_id, staff_role) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, orderId);
            pstmt.setInt(2, employeeId);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
            return "SUCCESS";
        } catch (SQLException e) {
            return "Ошибка БД (Сотрудник занят или роль недопустима): " + e.getMessage();
        }
    }

    // Удаление назначения
    public static void removeAssignment(int assignmentId) {
        String query = "DELETE FROM order_staff WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, assignmentId);
            pstmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // АВТОМАТИЧЕСКОЕ СОСТАВЛЕНИЕ РАСПИСАНИЯ
    public static int autoAssignSchedule() {
        int assignedCount = 0;
        // Находим будущие активные заказы
        String ordersQuery = "SELECT id FROM orders WHERE event_datetime >= NOW() AND status != 'отменён'";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rsOrders = stmt.executeQuery(ordersQuery)) {

            List<User> allEmployees = getAvailableEmployees();

            while (rsOrders.next()) {
                int orderId = rsOrders.getInt("id");

                // Если на заказ еще никто не назначен
                if (getStaffForOrder(orderId).isEmpty() && !allEmployees.isEmpty()) {

                    // Перебираем сотрудников по очереди
                    for (User emp : allEmployees) {
                        // Берем строгую должность сотрудника из базы данных (без лишних приписок)
                        String role = emp.getPosition() != null && !emp.getPosition().isEmpty() ? emp.getPosition() : "Сотрудник";

                        // Пытаемся назначить. Если он занят, БД выдаст ошибку, и цикл пойдет дальше
                        String status = assignEmployee(orderId, emp.getId(), role);

                        if ("SUCCESS".equals(status)) {
                            assignedCount++;
                            break; // Сотрудник успешно назначен, переходим к следующему заказу
                        }
                    }
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return assignedCount;
    }
    // Возвращает текст конфликта, если он есть, или null, если сотрудник свободен
    public static String checkEmployeeConflict(int targetOrderId, int employeeId) {
        // SQL-магия: проверяем, пересекается ли время нового заказа со временем уже взятых заказов
        String query = "SELECT e.title, TO_CHAR(o.event_datetime, 'DD.MM.YYYY HH24:MI') as dt " +
                "FROM order_staff os " +
                "JOIN orders o ON os.order_id = o.id " +
                "JOIN events e ON o.event_id = e.id " +
                "WHERE os.employee_id = ? AND o.id != ? AND o.status NOT IN ('отменён', 'проведён') " +
                "AND (o.event_datetime, o.event_datetime + (e.duration_minutes * interval '1 minute')) " +
                "OVERLAPS " +
                "( (SELECT event_datetime FROM orders WHERE id = ?), " +
                "  (SELECT o2.event_datetime + (e2.duration_minutes * interval '1 minute') FROM orders o2 JOIN events e2 ON o2.event_id = e2.id WHERE o2.id = ?) )";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, employeeId);
            pstmt.setInt(2, targetOrderId);
            pstmt.setInt(3, targetOrderId);
            pstmt.setInt(4, targetOrderId);

            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return "В это время он ведет: " + rs.getString("title") + " (" + rs.getString("dt") + ")";
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null; // Конфликтов нет!
    }
}