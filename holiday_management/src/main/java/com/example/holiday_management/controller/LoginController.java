package com.example.holiday_management.controller;

import com.example.holiday_management.MainApp;
import com.example.holiday_management.dao.DatabaseManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.image.ImageView;
import java.io.IOException;
import java.sql.*;

public class LoginController {

    // Элементы для адаптивного дизайна
    @FXML private VBox leftPane;
    @FXML private ImageView logoImage;

    // Элементы формы
    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;

    // === 1. ПЕРЕМЕННЫЕ ДЛЯ ЗАЩИТЫ ОТ ПОДБОРА ===
    private int failedAttempts = 0;      // Счетчик неудачных попыток
    private long lockoutEndTime = 0;     // Время, до которого действует блокировка (в миллисекундах)

    @FXML
    public void initialize() {
        // МАГИЯ АДАПТИВНОСТИ:
        // Логотип всегда будет занимать ровно 75% ширины от левой половины экрана.
    }

    @FXML
    private void handleLogin() {
        // === 2. ПРОВЕРКА БЛОКИРОВКИ ПЕРЕД ЗАПРОСОМ В БД ===
        long currentTime = System.currentTimeMillis();
        if (currentTime < lockoutEndTime) {
            long secondsLeft = (lockoutEndTime - currentTime) / 1000;
            showError("Слишком много неудачных попыток.\nПожалуйста, подождите " + secondsLeft + " секунд перед следующей попыткой.");
            return; // Прерываем вход
        }

        String login = loginField.getText();
        String pass = passwordField.getText();

        String query = "SELECT u.id, u.full_name, u.password_hash, r.name FROM users u " +
                "JOIN roles r ON u.role_id = r.id " +
                "WHERE u.login = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, login);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                String role = rs.getString("name");
                int userId = rs.getInt("id");

                boolean isPasswordCorrect = false;

                if (storedHash != null) {
                    // Проверяем, является ли пароль хэшем BCrypt
                    if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2y$") || storedHash.startsWith("$2b$")) {
                        try {
                            isPasswordCorrect = org.mindrot.jbcrypt.BCrypt.checkpw(pass, storedHash);
                        } catch (IllegalArgumentException e) {
                            isPasswordCorrect = false; // Защита от поврежденных хэшей
                        }
                    } else {
                        // ЭТО СТАРЫЙ ПАРОЛЬ БЕЗ ШИФРОВАНИЯ (Например, "12345")
                        if (storedHash.equals(pass)) {
                            isPasswordCorrect = true;

                            // === УМНАЯ МИГРАЦИЯ: Незаметно шифруем пароль и обновляем базу ===
                            String newSecureHash = org.mindrot.jbcrypt.BCrypt.hashpw(pass, org.mindrot.jbcrypt.BCrypt.gensalt());
                            String updateQuery = "UPDATE users SET password_hash = ? WHERE id = ?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                                updateStmt.setString(1, newSecureHash);
                                updateStmt.setInt(2, userId);
                                updateStmt.executeUpdate();
                                System.out.println("Пароль успешно мигрирован на безопасный хэш для пользователя ID: " + userId);
                            }
                        }
                    }
                }

                if (isPasswordCorrect) {
                    if ("клиент".equals(role)) {
                        showError("Доступ запрещен. Это приложение только для персонала.");
                    } else {
                        // === 3. СБРОС СЧЕТЧИКА ПРИ УСПЕШНОМ ВХОДЕ ===
                        failedAttempts = 0;

                        com.example.holiday_management.model.UserSession.userId = userId;
                        com.example.holiday_management.model.UserSession.userName = rs.getString("full_name");
                        com.example.holiday_management.model.UserSession.role = role.toLowerCase();

                        System.out.println("Авторизация успешна. Сотрудник: " + rs.getString("full_name"));
                        try {
                            MainApp.showMainScene();
                        } catch (IOException e) {
                            e.printStackTrace();
                            showError("Ошибка загрузки окна: " + e.getMessage());
                        }
                    }
                } else {
                    // === 4. ПАРОЛЬ НЕ ПОДОШЕЛ -> УВЕЛИЧИВАЕМ СЧЕТЧИК ===
                    handleFailedLogin();
                }
            } else {
                // === 5. ЛОГИН НЕ НАЙДЕН -> УВЕЛИЧИВАЕМ СЧЕТЧИК ===
                handleFailedLogin();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Ошибка базы данных: " + e.getMessage());
        }
    }

    // === 6. НОВЫЙ МЕТОД: ЛОГИКА БЛОКИРОВКИ ===
    private void handleFailedLogin() {
        failedAttempts++;
        if (failedAttempts >= 3) {
            // Устанавливаем время блокировки: текущее время + 30 000 миллисекунд (30 сек)
            lockoutEndTime = System.currentTimeMillis() + 30000;
            showError("Слишком много попыток входа.\nВ целях безопасности доступ заблокирован на 30 секунд.");
        } else {
            int attemptsLeft = 3 - failedAttempts;
            showError("Неверный логин или пароль.\nОсталось попыток: " + attemptsLeft);
        }
    }

    @FXML
    private void handleForgotPassword() {
        // 1. Создаем диалоговое окно для ввода Email
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Восстановление пароля");
        dialog.setHeaderText("Сброс пароля сотрудника");
        dialog.setContentText("Введите ваш корпоративный Email:");

        // Ждем, пока пользователь введет данные и нажмет ОК
        dialog.showAndWait().ifPresent(email -> {
            if (email.trim().isEmpty()) {
                showError("Email не может быть пустым.");
                return;
            }

            // 2. Ищем сотрудника в базе (строго НЕ клиента)
            String query = "SELECT u.id, u.full_name FROM users u " +
                    "JOIN roles r ON u.role_id = r.id " +
                    "WHERE u.email = ? AND r.name != 'клиент'";

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(query)) {

                pstmt.setString(1, email.trim());
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    int userId = rs.getInt("id");
                    String fullName = rs.getString("full_name");

                    // 3. Генерируем новый случайный пароль для отправки на почту
                    String tempPassword = generateTempPassword();

                    // === ШИФРУЕМ ПАРОЛЬ ПЕРЕД СОХРАНЕНИЕМ В БАЗУ ===
                    String hashedTempPassword = org.mindrot.jbcrypt.BCrypt.hashpw(tempPassword, org.mindrot.jbcrypt.BCrypt.gensalt());

                    // 4. Сохраняем ХЭШ в базу данных
                    String updateQuery = "UPDATE users SET password_hash = ? WHERE id = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                        updateStmt.setString(1, hashedTempPassword); // Кладем зашифрованный
                        updateStmt.setInt(2, userId);
                        updateStmt.executeUpdate();
                    }

                    // 5. Формируем тело письма
                    String subject = "Восстановление доступа - HoliDay";
                    String body = "Здравствуйте, " + fullName + "!\n\n"
                            + "Ваш новый временный пароль для входа в корпоративную систему: " + tempPassword + "\n\n"
                            + "Никому не сообщайте эти данные.\n"
                            + "С уважением, система управления мероприятиями HoliDay.";

                    // === 6. ОТПРАВЛЯЕМ ПИСЬМО АСИНХРОННО (БЕЗ ЗАВИСАНИЯ) ===
                    java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                        return com.example.holiday_management.utils.EmailSender.sendEmail(email.trim(), subject, body);
                    }).thenAccept(isSent -> {
                        // Возвращаемся в главный поток для показа уведомления
                        Platform.runLater(() -> {
                            if (isSent) {
                                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                                successAlert.setTitle("Успех");
                                successAlert.setHeaderText(null);
                                successAlert.setContentText("Новый пароль успешно отправлен на вашу почту!");
                                successAlert.showAndWait();
                            } else {
                                showError("Не удалось отправить письмо. Проверьте настройки интернета или данные в EmailSender.");
                            }
                        });
                    });

                } else {
                    showError("Сотрудник с таким Email не найден или у вас нет прав доступа.");
                }

            } catch (SQLException e) {
                e.printStackTrace();
                showError("Ошибка базы данных: " + e.getMessage());
            }
        });
    }
    // Вспомогательный метод для генерации надежного временного пароля
    private String generateTempPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$";
        StringBuilder sb = new StringBuilder();
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка авторизации");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}