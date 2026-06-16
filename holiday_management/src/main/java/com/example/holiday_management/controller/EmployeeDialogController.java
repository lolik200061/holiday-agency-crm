package com.example.holiday_management.controller;

import com.example.holiday_management.dao.EmployeeDAO;
import com.example.holiday_management.model.User;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class EmployeeDialogController {
    @FXML private TextField nameField;
    @FXML private ComboBox<String> positionCombo;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField loginField;
    @FXML private TextField passwordField;
    @FXML private TextField innField;
    @FXML private TextField passportField;

    private Stage dialogStage;
    private User employee;
    private boolean saveClicked = false;

    @FXML
    public void initialize() {
        positionCombo.setItems(javafx.collections.FXCollections.observableArrayList(
                "Ведущий", "Аниматор", "DJ", "Фотограф", "Декоратор", "Администратор"
        ));

        // 1. УМНАЯ МАСКА ТЕЛЕФОНА (как у клиентов)
        phoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) return;

            String digits = newValue.replaceAll("[^\\d]", "");
            if (digits.startsWith("7") || digits.startsWith("8")) digits = digits.substring(1);
            if (digits.length() > 10) digits = digits.substring(0, 10);

            StringBuilder sb = new StringBuilder("+7");
            if (digits.length() > 0) sb.append(" ").append(digits.substring(0, Math.min(3, digits.length())));
            if (digits.length() > 3) sb.append(" ").append(digits.substring(3, Math.min(6, digits.length())));
            if (digits.length() > 6) sb.append(" ").append(digits.substring(6, Math.min(8, digits.length())));
            if (digits.length() > 8) sb.append(" ").append(digits.substring(8));

            Platform.runLater(() -> {
                phoneField.setText(sb.toString());
                phoneField.positionCaret(sb.length());
            });
        });

        // 2. ОЧИСТКА ФИО (только буквы, пробелы и дефисы)
        nameField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && !newValue.matches("[a-zA-Zа-яА-ЯёЁ\\s\\-]*")) {
                Platform.runLater(() -> {
                    nameField.setText(newValue.replaceAll("[^a-zA-Zа-яА-ЯёЁ\\s\\-]", ""));
                    nameField.positionCaret(nameField.getText().length());
                });
            }
        });

        // 3. ОЧИСТКА ЛОГИНА (только латиница, цифры и подчеркивание)
        loginField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && !newValue.matches("[a-zA-Z0-9_]*")) {
                Platform.runLater(() -> {
                    loginField.setText(newValue.replaceAll("[^a-zA-Z0-9_]", ""));
                    loginField.positionCaret(loginField.getText().length());
                });
            }
        });

        // Маска ИНН (строго цифры)
        innField.setTextFormatter(new TextFormatter<>(change -> {
            if (change.getControlNewText().matches("\\d{0,12}")) return change;
            return null;
        }));

        // Маска Паспорта
        passportField.setTextFormatter(new TextFormatter<>(change -> {
            if (change.getControlNewText().length() <= 200) return change;
            return null;
        }));
    }

    public void setDialogStage(Stage dialogStage) { this.dialogStage = dialogStage; }

    public void setEmployee(User employee) {
        this.employee = employee;
        if (employee != null) {
            nameField.setText(employee.getFullName());
            positionCombo.setValue(employee.getPosition());
            phoneField.setText(employee.getPhone());
            emailField.setText(employee.getEmail());
            loginField.setText(employee.getLogin());
            passwordField.setPromptText("Оставьте пустым для сохр. старого"); // Скрываем старый хэш
            innField.setText(employee.getInn());
            passportField.setText(employee.getPassportData());
        } else {
            positionCombo.setValue("Аниматор");
            phoneField.setText("+7 ");
            passwordField.setPromptText("Обязательно");
            innField.clear();
            passportField.clear();
        }
    }

    public boolean isSaveClicked() { return saveClicked; }

    @FXML
    private void handleSave() {
        String name = nameField.getText() != null ? nameField.getText().trim() : "";
        String phoneText = phoneField.getText() != null ? phoneField.getText() : "";
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        String login = loginField.getText() != null ? loginField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText().trim() : "";
        String inn = innField.getText() != null ? innField.getText().trim() : "";
        String passport = passportField.getText() != null ? passportField.getText().trim() : "";
        String position = positionCombo.getValue();

        // 1. Проверка на пустые поля (исключили пароль из общей проверки)
        if (name.isEmpty() || login.isEmpty() || passport.isEmpty() || email.isEmpty() || inn.isEmpty()) {
            showValidationError("Незаполненные поля", "Все поля (кроме пароля при ред.) обязательны!");
            return;
        }

        // Проверка пароля для нового сотрудника
        if (employee == null && password.isEmpty()) {
            showValidationError("Незаполненные поля", "Для нового сотрудника необходимо задать пароль!");
            return;
        }

        // 2. Проверка телефона
        if (phoneText.length() < 16) {
            showValidationError("Неверный телефон", "Телефон должен быть введен полностью!\nФормат: +7 XXX XXX XX XX");
            return;
        }

        // 3. Проверка Email
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            showValidationError("Неверный Email", "Введите корректный Email (например, ivan@mail.ru).");
            return;
        }

        // 4. Проверка ИНН
        if (!inn.matches("^[0-9]{12}$")) {
            showValidationError("Неверный ИНН", "ИНН сотрудника должен состоять ровно из 12 цифр.");
            return;
        }

        // --- МАГИЯ BCRYPT: ХЭШИРУЕМ ПАРОЛЬ ---
        String hashedPassword = "";
        if (!password.isEmpty()) {
            hashedPassword = org.mindrot.jbcrypt.BCrypt.hashpw(password, org.mindrot.jbcrypt.BCrypt.gensalt());
        }

        String dbPhone = phoneText.replaceAll("\\s+", "");
        String status;

        if (employee == null) {
            // Передаем хэшированный пароль в DAO
            status = EmployeeDAO.addEmployee(name, dbPhone, email, login, hashedPassword, position, inn, passport);
        } else {
            // Передаем хэшированный пароль (или пустую строку, если не меняли) в DAO
            status = EmployeeDAO.updateEmployee(employee.getId(), name, dbPhone, email, login, hashedPassword, position, inn, passport);
        }

        if ("SUCCESS".equals(status)) {
            saveClicked = true;
            dialogStage.close();
        } else {
            if (status.contains("users_login_key")) showValidationError("Логин занят", "Этот логин уже существует в системе.");
            else if (status.contains("users_email_key")) showValidationError("Email занят", "Этот Email уже привязан к другому аккаунту.");
            else if (status.contains("employee_details_inn_key")) showValidationError("ИНН занят", "Сотрудник с таким ИНН уже числится.");
            else showValidationError("Ошибка БД", "Не удалось сохранить.\n" + status);
        }
    }

    @FXML private void handleCancel() { dialogStage.close(); }

    private void showValidationError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Внимание"); alert.setHeaderText(header); alert.setContentText(content); alert.showAndWait();
    }
}