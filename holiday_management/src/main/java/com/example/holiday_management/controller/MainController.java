package com.example.holiday_management.controller;

import com.example.holiday_management.dao.ClientDAO;
import com.example.holiday_management.dao.DatabaseManager;
import com.example.holiday_management.dao.EventDAO;
import com.example.holiday_management.dao.OrderDAO;
import com.example.holiday_management.model.*;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import javafx.scene.image.WritableImage;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;

public class MainController {

    // --- КНОПКИ МЕНЮ (ДЛЯ ПРАВ ДОСТУПА) ---
// --- КНОПКИ МЕНЮ (ДЛЯ ПРАВ ДОСТУПА) ---
    @FXML private Button btnOrders, btnClients, btnEmployees, btnFeedback, btnReports, btnSchedule, btnMySchedule;
    @FXML private Label currentUserLabel;
    @FXML private Button btnAddEvent;
    @FXML private VBox assignStaffBox; // Контейнер назначения во вкладке Графика
    // --- ПЕРЕМЕННЫЕ ДЛЯ ЛИЧНОГО ГРАФИКА ---
    @FXML private Tab myScheduleTab;
    @FXML private VBox myScheduleContainer;
    @FXML private Label eventsHintLabel;
    // --- НАВИГАЦИЯ (ВКЛАДКИ) ---
    @FXML private TabPane mainTabPane;
    @FXML private Tab ordersTab, eventsTab, clientsTab, reportsTab, scheduleTab, feedbackTab, employeesTab;
    @FXML
    private void handleShowMyScheduleTab() {
        mainTabPane.getSelectionModel().select(myScheduleTab);
        loadMySchedule();
    }
    // --- РАСПИСАНИЕ ---
    @FXML private VBox scheduleOrdersContainer;
    @FXML private Label schedOrderTitleLabel, schedOrderInfoLabel;
    @FXML private javafx.scene.layout.FlowPane assignedStaffContainer;
    @FXML private ComboBox<String> availableStaffCombo;
    private Order selectedScheduleOrder;
    private java.util.List<User> currentAvailableEmployees;

    // --- ОБРАТНАЯ СВЯЗЬ ---
    @FXML private VBox feedbackListContainer;
    @FXML private Label fbClientNameLabel, fbDateLabel;
    @FXML private TextArea fbMessageArea, fbReplyArea;
    private com.example.holiday_management.model.Feedback selectedFeedback;

    // --- ОТЧЕТЫ: ГРАФИКИ И ФИНАНСЫ ---
    @FXML private PieChart popularityChart, ageChart;
    @FXML private javafx.scene.chart.BarChart<String, Number> monthChart;
    @FXML private javafx.scene.chart.CategoryAxis monthAxis;
    @FXML private DatePicker revStartDate, revEndDate;
    @FXML private ComboBox<String> revGroupCombo;

    @FXML private TableView<com.example.holiday_management.model.RevenueReportItem> revenueTable;
    @FXML private TableColumn<com.example.holiday_management.model.RevenueReportItem, String> revEventCol, revAgeCol;
    @FXML private TableColumn<com.example.holiday_management.model.RevenueReportItem, Double> revPriceCol, revIncomeCol;
    @FXML private TableColumn<com.example.holiday_management.model.RevenueReportItem, Integer> revCountCol;

    // --- СОТРУДНИКИ ---
    @FXML private TableView<User> employeeTable;
    @FXML private TableColumn<User, String> empNameCol, empPosCol, empPhoneCol, empEmailCol;

    // --- ОТЧЕТЫ: ЗАНЯТОСТЬ СОТРУДНИКОВ ---
    @FXML private ComboBox<String> staffReportCombo;
    @FXML private DatePicker staffStartDate, staffEndDate;
    @FXML private TableView<StaffReportItem> staffReportTable;
    @FXML private TableColumn<StaffReportItem, String> srDateCol, srEmpCol, srRoleCol, srEventCol, srStatusCol;

    @FXML private PieChart staffPieChart;
    @FXML private PieChart staffPersonalPieChart;
    @FXML private javafx.scene.chart.BarChart<String, Number> staffBarChart;

    // --- ЗАКАЗЫ И КЛИЕНТЫ ---
    @FXML private TableView<Order> orderTable;
    @FXML private TableColumn<Order, String> clientCol, eventCol, dateCol, statusCol;
    private ObservableList<Order> orders = FXCollections.observableArrayList();

    @FXML private TableView<User> clientTable;
    @FXML private TableColumn<User, String> clientNameCol, clientPhoneCol, clientEmailCol, clientLoginCol;
    @FXML private FlowPane eventsContainer;

    // --- мероприятия ---
    @FXML private TextField searchEventField;
    @FXML private ComboBox<String> filterAgeCombo;
    @FXML private TextField filterPriceField;
    // --- УВЕДОМЛЕНИЯ ---
    @FXML private ListView<Order> notificationList;
    private Set<String> notifiedEvents = new HashSet<>();
    // === ПЕРЕМЕННЫЕ ДЛЯ АВТООБНОВЛЕНИЯ ===
    private int lastFeedbackCount = -1;
    // =========================================================================
    // ИНИЦИАЛИЗАЦИЯ
    // =========================================================================
    @FXML
    public void initialize() {
        // Настройка таблицы заказов
        clientCol.setCellValueFactory(new PropertyValueFactory<>("clientName"));
        dateCol.setCellValueFactory(new PropertyValueFactory<>("eventDateTime"));
        eventCol.setCellValueFactory(new PropertyValueFactory<>("eventTitle"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Настройка таблицы клиентов
        clientNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        clientPhoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        clientEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        clientLoginCol.setCellValueFactory(new PropertyValueFactory<>("login"));

        // Настройка таблицы отчета по сотрудникам
        srDateCol.setCellValueFactory(new PropertyValueFactory<>("dateTime"));
        srEmpCol.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        srRoleCol.setCellValueFactory(new PropertyValueFactory<>("role"));
        srEventCol.setCellValueFactory(new PropertyValueFactory<>("eventTitle"));
        srStatusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
// --- КРАСИВОЕ ФОРМАТИРОВАНИЕ ДАТЫ В ТАБЛИЦЕ ЗАКАЗОВ ---
        dateCol.setCellFactory(column -> new TableCell<Order, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    try {
                        // Очищаем строку от миллисекунд, если они есть (например, .0)
                        String cleanDt = item;
                        if (cleanDt.contains(".")) {
                            cleanDt = cleanDt.substring(0, cleanDt.indexOf("."));
                        }
                        // Превращаем строку из БД в объект LocalDateTime
                        java.time.LocalDateTime dt = java.time.LocalDateTime.parse(cleanDt.replace(" ", "T"));
                        // Задаем нужный нам красивый формат: ДД.ММ.ГГГГ ЧЧ:ММ
                        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

                        setText(dt.format(formatter));
                        setStyle("-fx-alignment: CENTER;"); // Заодно выровняем дату по центру для красоты
                    } catch (Exception e) {
                        // Если что-то пошло не так при парсинге, выводим как есть
                        setText(item);
                    }
                }
            }
        });
        // Включаем автоматическое растягивание колонок для всех существующих таблиц
        if (orderTable != null) orderTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        if (clientTable != null) clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        if (employeeTable != null) employeeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        if (revenueTable != null) revenueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        if (staffReportTable != null) staffReportTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        // Настройка финансовой таблицы
        revEventCol.setCellValueFactory(new PropertyValueFactory<>("eventTitle"));
        revAgeCol.setCellValueFactory(new PropertyValueFactory<>("ageLimit"));
        revPriceCol.setCellValueFactory(new PropertyValueFactory<>("price"));
        revCountCol.setCellValueFactory(new PropertyValueFactory<>("totalOrders"));
        revIncomeCol.setCellValueFactory(new PropertyValueFactory<>("totalIncome"));

        // ВАЖНО: ТОТ САМЫЙ ПОТЕРЯННЫЙ БЛОК ДЛЯ ТАБЛИЦЫ СОТРУДНИКОВ
        if (empNameCol != null) empNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        if (empPosCol != null) empPosCol.setCellValueFactory(new PropertyValueFactory<>("position"));
        if (empPhoneCol != null) empPhoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        if (empEmailCol != null) empEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
// Настройка фильтров мероприятий
        if (filterAgeCombo != null) {
            filterAgeCombo.setItems(FXCollections.observableArrayList("Любой", "0+", "6+", "12+", "16+", "18+"));
            filterAgeCombo.setValue("Любой");

            // Добавляем слушатели (чтобы карточки фильтровались сразу при вводе)
            searchEventField.textProperty().addListener((obs, old, newVal) -> loadEvents());
            filterAgeCombo.valueProperty().addListener((obs, old, newVal) -> loadEvents());
            filterPriceField.textProperty().addListener((obs, old, newVal) -> {
                if (!newVal.matches("\\d*")) {
                    Platform.runLater(() -> filterPriceField.setText(newVal.replaceAll("[^\\d]", "")));
                } else {
                    loadEvents();
                }
            });
        }
        // Настройка фильтров отчетов
        revGroupCombo.setItems(FXCollections.observableArrayList("По дням", "По неделям", "По месяцам"));
        revGroupCombo.setValue("По месяцам");
        // Настройка фильтров отчетов
        if (revGroupCombo != null) {
            revGroupCombo.setItems(FXCollections.observableArrayList("По дням", "По неделям", "По месяцам"));
            revGroupCombo.setValue("По месяцам");

            // === ДОБАВЬ ЭТИ 3 СТРОЧКИ ===
            // Заставляем графики доходов обновляться при любом изменении дат или группировки
            revStartDate.valueProperty().addListener((obs, old, newVal) -> loadPopularityStatistics());
            revEndDate.valueProperty().addListener((obs, old, newVal) -> loadPopularityStatistics());
            revGroupCombo.valueProperty().addListener((obs, old, newVal) -> loadPopularityStatistics());
            // ===========================
        }

        // Загрузка данных
        loadOrders();
        loadClients();
        loadEvents();
        loadFeedback();
        loadEmployees(); // ВАЖНО: КОМАНДА НА ЗАГРУЗКУ СОТРУДНИКОВ ИЗ БД!

        // Загрузка графиков и таблиц
        loadPopularityStatistics();
        setupStaffReportFilters();
        startNotificationService();

        // Делаем графики кликабельными
        popularityChart.setStyle("-fx-cursor: hand;");
        ageChart.setStyle("-fx-cursor: hand;");
        monthChart.setStyle("-fx-cursor: hand;");
        staffPieChart.setStyle("-fx-cursor: hand;");
        staffBarChart.setStyle("-fx-cursor: hand;");

        popularityChart.setOnMouseClicked(e -> showDetailedPieChart(popularityChart, "Детально: Доля заказов по программам"));
        ageChart.setOnMouseClicked(e -> showDetailedPieChart(ageChart, "Детально: Заказы по возрастным категориям"));
        monthChart.setOnMouseClicked(e -> showDetailedBarChart(monthChart, "Детально: Динамика заказов по месяцам"));
        staffPieChart.setOnMouseClicked(e -> showDetailedPieChart(staffPieChart, "Детально: Распределение нагрузки"));
        staffBarChart.setOnMouseClicked(e -> showDetailedBarChart(staffBarChart, "Детально: Динамика занятости"));

        // При смене дат обновляем ВСЁ
        staffStartDate.valueProperty().addListener((observable, oldValue, newValue) -> {
            loadOverallStaffStatistics();
            loadPersonalStaffStatistics();
        });
        staffEndDate.valueProperty().addListener((observable, oldValue, newValue) -> {
            loadOverallStaffStatistics();
            loadPersonalStaffStatistics();
        });

        // При смене сотрудника обновляем ТОЛЬКО личные графики (чтобы левый не моргал!)
        staffReportCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            loadPersonalStaffStatistics();
        });
// Включаем умную подсветку статусов
        setupTableStatusHighlighting();

        // Включаем автоматическое растягивание колонок для всех таблиц
        orderTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        employeeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        // ===============================================================
        // НАСТРОЙКА ПАНЕЛИ УВЕДОМЛЕНИЙ (КЛИКИ И ДИЗАЙН)
        // ===============================================================
        notificationList.setCellFactory(param -> new ListCell<Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                if (empty || order == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    // --- КРАСИВОЕ ФОРМАТИРОВАНИЕ ДАТЫ ---
                    String displayDate = order.getEventDateTime();
                    try {
                        String cleanDt = displayDate;
                        if (cleanDt.contains(".")) {
                            cleanDt = cleanDt.substring(0, cleanDt.indexOf("."));
                        }
                        java.time.LocalDateTime dt = java.time.LocalDateTime.parse(cleanDt.replace(" ", "T"));
                        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
                        displayDate = dt.format(formatter);
                    } catch (Exception e) {
                        // Если что-то пошло не так, выводим как есть
                    }

                    // Выводим уже отформатированную дату
                    setText("📅 " + displayDate + "\n🎉 " + order.getEventTitle());
                    setStyle("-fx-padding: 10; -fx-border-color: #bdc3c7; -fx-border-width: 0 0 1 0; -fx-cursor: hand; -fx-font-size: 13px;");
                }
            }
        });

        // Обработка двойного клика по уведомлению
        notificationList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && notificationList.getSelectionModel().getSelectedItem() != null) {
                Order selected = notificationList.getSelectionModel().getSelectedItem();
                mainTabPane.getSelectionModel().select(scheduleTab);
                loadScheduleOrders();
                showScheduleOrderDetails(selected);
            }
        });
        // ===============================================================
// НАСТРОЙКА КОНТЕКСТНОГО МЕНЮ (ПКМ) ДЛЯ ЗАКАЗОВ
// ===============================================================
        if (orderTable != null) {
            orderTable.setRowFactory(tv -> {
                TableRow<Order> row = new TableRow<>();
                ContextMenu contextMenu = new ContextMenu();

                MenuItem editItem = new MenuItem("Редактировать");
                editItem.setOnAction(event -> {
                    Order selected = row.getItem();
                    showOrderDialog(selected);
                });

                MenuItem cancelItem = new MenuItem("Отменить заказ");
                cancelItem.setStyle("-fx-text-fill: #e74c3c;"); // Красный цвет
                cancelItem.setOnAction(event -> {
                    Order selected = row.getItem();

                    // БИЗНЕС-ЛОГИКА: Запрещаем отменять уже проведенные праздники
                    if ("проведён".equalsIgnoreCase(selected.getStatus())) {
                        showAlert("Действие запрещено", "Нельзя отменить мероприятие, которое уже было проведено.");
                        return;
                    }

                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Отменить заказ: " + selected.getEventTitle() + "?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                        if (com.example.holiday_management.dao.OrderDAO.cancelOrder(selected.getId())) {
                            loadOrders();
                            loadPopularityStatistics();
                        } else {
                            showAlert("Ошибка", "Не удалось отменить заказ.");
                        }
                    }
                });

                // --- НОВАЯ КНОПКА: УДАЛЕНИЕ ИЗ БАЗЫ ---
                MenuItem deleteItem = new MenuItem("❌ Удалить из базы");
                deleteItem.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;"); // Темно-красный цвет
                deleteItem.setOnAction(event -> {
                    Order selected = row.getItem();

                    // БИЗНЕС-ЛОГИКА: Запрещаем удалять активные заказы
                    if (!"отменён".equalsIgnoreCase(selected.getStatus().trim())) {
                        showAlert("Удаление запрещено", "Удалить можно только заказы со статусом 'отменён'.\nСначала отмените этот заказ.");
                        return;
                    }

                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Вы уверены, что хотите навсегда удалить заказ: " + selected.getEventTitle() + "?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                        if (com.example.holiday_management.dao.OrderDAO.deleteOrder(selected.getId())) {
                            loadOrders();
                            loadPopularityStatistics();
                        } else {
                            showAlert("Ошибка", "Не удалось удалить заказ.");
                        }
                    }
                });

                // Добавляем все элементы меню + визуальную черту (SeparatorMenuItem) перед удалением
                contextMenu.getItems().addAll(editItem, cancelItem, new SeparatorMenuItem(), deleteItem);

                row.contextMenuProperty().bind(
                        javafx.beans.binding.Bindings.when(row.emptyProperty())
                                .then((ContextMenu) null)
                                .otherwise(contextMenu)
                );
                return row;
            });
        }
        applyRolePermissions();
        // ===============================================================
        // НАСТРОЙКА КОНТЕКСТНОГО МЕНЮ (ПКМ) ДЛЯ КЛИЕНТОВ
        // ===============================================================
        if (clientTable != null) {
            clientTable.setRowFactory(tv -> {
                TableRow<User> row = new TableRow<>();
                ContextMenu contextMenu = new ContextMenu();

                MenuItem editItem = new MenuItem("Редактировать");
                editItem.setOnAction(event -> {
                    User selected = row.getItem();
                    showClientDialog(selected); // Вызываем наш универсальный метод
                });

                MenuItem deleteItem = new MenuItem("Удалить");
                deleteItem.setStyle("-fx-text-fill: red;");
                deleteItem.setOnAction(event -> {
                    User selected = row.getItem();
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Удалить клиента " + selected.getFullName() + "?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                        String status = com.example.holiday_management.dao.ClientDAO.deleteClient(selected.getId());
                        if ("SUCCESS".equals(status)) {
                            loadClients();
                        } else {
                            showAlert("Ошибка удаления", status);
                        }
                    }
                });

                contextMenu.getItems().addAll(editItem, deleteItem);

                // Меню показывается только если строка не пустая (не кликаем по пустоте)
                row.contextMenuProperty().bind(
                        javafx.beans.binding.Bindings.when(row.emptyProperty())
                                .then((ContextMenu) null)
                                .otherwise(contextMenu)
                );
                return row;
            });
        }
        // ===============================================================
        // НАСТРОЙКА КОНТЕКСТНОГО МЕНЮ (ПКМ) ДЛЯ СОТРУДНИКОВ
        // ===============================================================
        if (employeeTable != null) {
            employeeTable.setRowFactory(tv -> {
                TableRow<User> row = new TableRow<>();
                ContextMenu contextMenu = new ContextMenu();

                MenuItem editItem = new MenuItem("Редактировать");
                editItem.setOnAction(event -> {
                    User selected = row.getItem();
                    showEmployeeDialog(selected);
                });

                MenuItem deleteItem = new MenuItem("Удалить");
                deleteItem.setStyle("-fx-text-fill: red;");
                deleteItem.setOnAction(event -> {
                    User selected = row.getItem();
                    // Вызываем логику удаления
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Удалить сотрудника " + selected.getFullName() + "?");
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                        String status = com.example.holiday_management.dao.EmployeeDAO.deleteEmployee(selected.getId());
                        if ("SUCCESS".equals(status)) {
                            loadEmployees();
                            currentAvailableEmployees = com.example.holiday_management.dao.ScheduleDAO.getAvailableEmployees();
                            setupStaffReportFilters();
                        } else {
                            showAlert("Ошибка удаления", status);
                        }
                    }
                });

                contextMenu.getItems().addAll(editItem, deleteItem);

                // Меню показывается только если строка не пустая
                row.contextMenuProperty().bind(
                        javafx.beans.binding.Bindings.when(row.emptyProperty())
                                .then((ContextMenu) null)
                                .otherwise(contextMenu)
                );
                return row;
            });
        }
        // Запускаем фоновое прослушивание новых сообщений с сайта
        startFeedbackAutoUpdate();
    }

    // =========================================================================
    // НАВИГАЦИЯ (БОКОВОЕ МЕНЮ)
    // =========================================================================
    @FXML private void handleShowOrdersTab() { mainTabPane.getSelectionModel().select(ordersTab); }
    @FXML private void handleShowEventsTab() { mainTabPane.getSelectionModel().select(eventsTab); }
    @FXML private void handleShowClientsTab() { mainTabPane.getSelectionModel().select(clientsTab); }
    @FXML private void handleShowFeedbackTab() { mainTabPane.getSelectionModel().select(feedbackTab); }
    @FXML private void handleShowScheduleTab() { mainTabPane.getSelectionModel().select(scheduleTab); loadScheduleOrders(); }
    @FXML private void handleShowReportsTab() { mainTabPane.getSelectionModel().select(reportsTab); }
    @FXML private void handleShowEmployeesTab() { mainTabPane.getSelectionModel().select(employeesTab); }

    // =========================================================================
    // МОДУЛЬ: АНАЛИТИКА И ФИНАНСЫ
    // =========================================================================
    @FXML
    private void handleResetRevFilters() {
        // Очищаем даты
        revStartDate.setValue(null);
        revEndDate.setValue(null);
        // Возвращаем группировку по умолчанию
        revGroupCombo.setValue("По месяцам");
    }

    @FXML
    private void handleResetStaffFilters() {
        // Очищаем даты
        staffStartDate.setValue(null);
        staffEndDate.setValue(null);
        // Сбрасываем выбор сотрудника
        staffReportCombo.setValue("Все сотрудники");
    }
    @FXML
    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Вы действительно хотите выйти из своей учетной записи?");
        confirm.setTitle("Выход из системы");
        confirm.setHeaderText(null);

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            // Очищаем "память" о текущем пользователе
            com.example.holiday_management.model.UserSession.cleanSession();

            try {
                // Вызываем наш идеальный метод из MainApp!
                com.example.holiday_management.MainApp.showLoginScene();
            } catch (IOException e) {
                e.printStackTrace();
                showAlert("Ошибка", "Не удалось загрузить экран авторизации: " + e.getMessage());
            }
        }
    }
    @FXML
    private void loadPopularityStatistics() {
        ObservableList<PieChart.Data> eventData = FXCollections.observableArrayList();
        ObservableList<PieChart.Data> ageData = FXCollections.observableArrayList();
        javafx.scene.chart.XYChart.Series<String, Number> monthSeries = new javafx.scene.chart.XYChart.Series<>();
        ObservableList<RevenueReportItem> revData = FXCollections.observableArrayList();

        String dateFilter = "";
        // НОВОЕ: Создаем список для хранения параметров (наших дат)
        java.util.List<Object> params = new java.util.ArrayList<>();

        // НОВОЕ: Безопасное формирование фильтра через '?'
        if (revStartDate != null && revStartDate.getValue() != null) {
            dateFilter += " AND o.event_datetime >= ?";
            // Берем начало дня
            params.add(java.sql.Timestamp.valueOf(revStartDate.getValue().atStartOfDay()));
        }

        if (revEndDate != null && revEndDate.getValue() != null) {
            dateFilter += " AND o.event_datetime <= ?";
            // Берем конец дня (23:59:59)
            params.add(java.sql.Timestamp.valueOf(revEndDate.getValue().atTime(23, 59, 59)));
        }

        String groupFormat = "YYYY-MM";
        if (revGroupCombo != null && "По дням".equals(revGroupCombo.getValue())) {
            groupFormat = "YYYY-MM-DD";
        } else if (revGroupCombo != null && "По неделям".equals(revGroupCombo.getValue())) {
            groupFormat = "IYYY-IW";
        }

        // Строки запросов остаются теми же, но теперь в dateFilter лежат '?'
        String queryEvents = "SELECT e.title, COUNT(o.id) as cnt FROM orders o JOIN events e ON o.event_id = e.id WHERE o.status != 'отменён'" + dateFilter + " GROUP BY e.title";
        String queryAge = "SELECT e.age_limit, COUNT(o.id) as cnt FROM orders o JOIN events e ON o.event_id = e.id WHERE o.status != 'отменён'" + dateFilter + " GROUP BY e.age_limit";
        String queryMonths = "SELECT TO_CHAR(o.event_datetime, '" + groupFormat + "') as period_val, COUNT(o.id) as cnt FROM orders o WHERE o.status != 'отменён'" + dateFilter + " GROUP BY period_val ORDER BY period_val";
        String queryTable = "SELECT e.title, e.age_limit, e.price, COUNT(o.id) AS total_orders, SUM(e.price) AS total_income FROM events e LEFT JOIN orders o ON e.id = o.event_id AND o.status != 'отменён'" + dateFilter + " GROUP BY e.title, e.age_limit, e.price ORDER BY total_orders DESC";

        try (Connection conn = DatabaseManager.getConnection()) {

            // 1. Статистика по мероприятиям (Используем PreparedStatement)
            try (PreparedStatement pstmt = conn.prepareStatement(queryEvents)) {
                for (int i = 0; i < params.size(); i++) pstmt.setObject(i + 1, params.get(i));
                try (ResultSet rsEvents = pstmt.executeQuery()) {
                    while (rsEvents.next()) eventData.add(new PieChart.Data(rsEvents.getString("title"), rsEvents.getInt("cnt")));
                }
            }
            popularityChart.setData(eventData);

            // 2. Статистика по возрасту
            try (PreparedStatement pstmt = conn.prepareStatement(queryAge)) {
                for (int i = 0; i < params.size(); i++) pstmt.setObject(i + 1, params.get(i));
                try (ResultSet rsAge = pstmt.executeQuery()) {
                    while (rsAge.next()) ageData.add(new PieChart.Data(rsAge.getString("age_limit"), rsAge.getInt("cnt")));
                }
            }
            ageChart.setData(ageData);

            // 3. Статистика по месяцам/неделям
            try (PreparedStatement pstmt = conn.prepareStatement(queryMonths)) {
                for (int i = 0; i < params.size(); i++) pstmt.setObject(i + 1, params.get(i));
                try (ResultSet rsMonths = pstmt.executeQuery()) {
                    while (rsMonths.next()) monthSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(rsMonths.getString("period_val"), rsMonths.getInt("cnt")));
                }
            }
            monthChart.getData().clear();
            monthChart.getData().add(monthSeries);

            // 4. Финансовая таблица
            try (PreparedStatement pstmt = conn.prepareStatement(queryTable)) {
                for (int i = 0; i < params.size(); i++) pstmt.setObject(i + 1, params.get(i));
                try (ResultSet rsTable = pstmt.executeQuery()) {
                    while (rsTable.next()) {
                        double income = rsTable.getObject("total_income") != null ? rsTable.getDouble("total_income") : 0.0;
                        revData.add(new com.example.holiday_management.model.RevenueReportItem(
                                rsTable.getString("title"), rsTable.getString("age_limit"),
                                rsTable.getDouble("price"), rsTable.getInt("total_orders"), income
                        ));
                    }
                }
            }
            revenueTable.setItems(revData);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    // =========================================================================
    // МОДУЛЬ: ЗАНЯТОСТЬ СОТРУДНИКОВ (С ГРАФИКАМИ)
    // =========================================================================
    private void setupStaffReportFilters() {
        ObservableList<String> staffNames = FXCollections.observableArrayList("Все сотрудники");
        java.util.List<User> employees = com.example.holiday_management.dao.ScheduleDAO.getAvailableEmployees();
        for (User u : employees) staffNames.add(u.getFullName());
        staffReportCombo.setItems(staffNames);
        staffReportCombo.setValue("Все сотрудники");

        // ВАЖНО: При первом запуске грузим всё
        loadOverallStaffStatistics();
        loadPersonalStaffStatistics();
    }

    // Метод 1: Обновляет ТОЛЬКО общую левую диаграмму (зависит только от дат)
    private void loadOverallStaffStatistics() {
        ObservableList<PieChart.Data> overallPieData = FXCollections.observableArrayList();
        String dateFilter = "";
        if (staffStartDate != null && staffStartDate.getValue() != null) dateFilter += " AND o.event_datetime >= '" + staffStartDate.getValue() + " 00:00:00'";
        if (staffEndDate != null && staffEndDate.getValue() != null) dateFilter += " AND o.event_datetime <= '" + staffEndDate.getValue() + " 23:59:59'";

        String queryOverallPie = "SELECT u.full_name as label, COUNT(os.id) as cnt FROM order_staff os JOIN orders o ON os.order_id = o.id JOIN users u ON os.employee_id = u.id WHERE o.status != 'отменён'" + dateFilter + " GROUP BY u.full_name";

        try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rsOverall = stmt.executeQuery(queryOverallPie)) {
            while (rsOverall.next()) {
                overallPieData.add(new PieChart.Data(rsOverall.getString("label"), rsOverall.getInt("cnt")));
            }
            staffPieChart.setData(overallPieData);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Метод 2: Обновляет личные графики и таблицу (зависит и от дат, и от сотрудника)
    private void loadPersonalStaffStatistics() {
        ObservableList<StaffReportItem> reportData = FXCollections.observableArrayList();
        ObservableList<PieChart.Data> personalPieData = FXCollections.observableArrayList();
        javafx.scene.chart.XYChart.Series<String, Number> barSeries = new javafx.scene.chart.XYChart.Series<>();

        String dateFilter = "";
        if (staffStartDate != null && staffStartDate.getValue() != null) dateFilter += " AND o.event_datetime >= '" + staffStartDate.getValue() + " 00:00:00'";
        if (staffEndDate != null && staffEndDate.getValue() != null) dateFilter += " AND o.event_datetime <= '" + staffEndDate.getValue() + " 23:59:59'";

        String staffFilter = "";
        boolean isAllStaff = staffReportCombo == null || staffReportCombo.getValue() == null || "Все сотрудники".equals(staffReportCombo.getValue());
        if (!isAllStaff) staffFilter += " AND u.full_name = '" + staffReportCombo.getValue() + "'";

        String queryTable = "SELECT o.event_datetime, u.full_name, os.staff_role, e.title, o.status " +
                "FROM order_staff os JOIN orders o ON os.order_id = o.id JOIN events e ON o.event_id = e.id JOIN users u ON os.employee_id = u.id " +
                "WHERE o.status != 'отменён'" + dateFilter + staffFilter + " ORDER BY o.event_datetime DESC";

        String queryPersonalPie = "SELECT e.title as label, COUNT(os.id) as cnt FROM order_staff os JOIN orders o ON os.order_id = o.id JOIN events e ON o.event_id = e.id JOIN users u ON os.employee_id = u.id WHERE o.status != 'отменён'" + dateFilter + staffFilter + " GROUP BY e.title";

        String queryBar = "SELECT TO_CHAR(o.event_datetime, 'YYYY-MM') as period_val, COUNT(os.id) as cnt " +
                "FROM order_staff os JOIN orders o ON os.order_id = o.id JOIN users u ON os.employee_id = u.id " +
                "WHERE o.status != 'отменён'" + dateFilter + staffFilter + " GROUP BY period_val ORDER BY period_val";

        try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement()) {
            ResultSet rsTable = stmt.executeQuery(queryTable);
            while (rsTable.next()) reportData.add(new StaffReportItem(rsTable.getString("event_datetime"), rsTable.getString("full_name"), rsTable.getString("staff_role"), rsTable.getString("title"), rsTable.getString("status")));
            staffReportTable.setItems(reportData);

            ResultSet rsPersonal = stmt.executeQuery(queryPersonalPie);
            while (rsPersonal.next()) personalPieData.add(new PieChart.Data(rsPersonal.getString("label"), rsPersonal.getInt("cnt")));
            staffPersonalPieChart.setData(personalPieData);

            ResultSet rsBar = stmt.executeQuery(queryBar);
            while (rsBar.next()) barSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(rsBar.getString("period_val"), rsBar.getInt("cnt")));
            staffBarChart.getData().clear();
            staffBarChart.getData().add(barSeries);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // =========================================================================
    // ЭКСПОРТ И УВЕДОМЛЕНИЯ
    // =========================================================================
    @FXML
    private void exportStatisticsToCSV() {
        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Сохранить статистику и доходы");
        fileChooser.setInitialFileName("Отчет_HoliDay_" + java.time.LocalDate.now() + ".csv");
        fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Excel / CSV File", "*.csv"));

        File file = fileChooser.showSaveDialog(mainTabPane.getScene().getWindow());

        if (file != null) {
            // СОХРАНЯЕМ ТОЛЬКО ЧИСТУЮ CSV ТАБЛИЦУ
            try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileOutputStream(file), true, java.nio.charset.Charset.forName("CP1251"))) {

                writer.println("Название программы;Возрастная категория;Стоимость;Всего заказов;Общая выручка (руб)");

                String dateFilter = "";
                if (revStartDate != null && revStartDate.getValue() != null) dateFilter += " AND o.event_datetime >= '" + revStartDate.getValue() + " 00:00:00'";
                if (revEndDate != null && revEndDate.getValue() != null) dateFilter += " AND o.event_datetime <= '" + revEndDate.getValue() + " 23:59:59'";

                String query = "SELECT e.title, e.age_limit, e.price, COUNT(o.id) AS total_orders, SUM(e.price) AS total_income " +
                        "FROM events e " +
                        "LEFT JOIN orders o ON e.id = o.event_id AND o.status != 'отменён'" + dateFilter +
                        " GROUP BY e.title, e.age_limit, e.price " +
                        "ORDER BY total_orders DESC";

                try (Connection conn = DatabaseManager.getConnection();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(query)) {

                    while (rs.next()) {
                        String title = rs.getString("title");
                        String age = rs.getString("age_limit");
                        double price = rs.getDouble("price");
                        int ordersCount = rs.getInt("total_orders");
                        double income = rs.getObject("total_income") != null ? rs.getDouble("total_income") : 0.0;

                        writer.println(title + ";" + age + ";" + price + ";" + ordersCount + ";" + income);
                    }
                }

                // Обновленное сообщение об успехе
                showAlert("Успех", "Отчет успешно выгружен!\nДанные сохранены в файл CSV.");

            } catch (Exception e) {
                showAlert("Ошибка", "Не удалось сохранить CSV файл.");
                e.printStackTrace();
            }
        }
    }
    private void startNotificationService() {
        Runnable checkEventsTask = () -> {
            String query = "SELECT o.id, o.client_id, o.event_id, u.full_name, e.title, o.event_datetime, o.status " +
                    "FROM orders o " +
                    "JOIN events e ON o.event_id = e.id " +
                    "JOIN users u ON o.client_id = u.id " +
                    "WHERE o.event_datetime >= NOW() " +
                    "AND o.status != 'отменён' " +
                    "ORDER BY o.event_datetime ASC LIMIT 3";

            try (Connection conn = DatabaseManager.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {

                java.time.LocalDateTime now = java.time.LocalDateTime.now();
                ObservableList<Order> upcomingOrders = FXCollections.observableArrayList();

                while (rs.next()) {
                    Order order = new Order(
                            rs.getInt("id"), rs.getInt("client_id"), rs.getInt("event_id"),
                            rs.getString("full_name"), rs.getString("title"),
                            rs.getString("event_datetime"), rs.getString("status")
                    );
                    upcomingOrders.add(order);

                    String rawDt = order.getEventDateTime();
                    String cleanDt = rawDt;
                    // Исправление ошибки: используем новую переменную cleanDt, чтобы не менять оригинальную
                    if (cleanDt.contains(".")) cleanDt = cleanDt.substring(0, cleanDt.indexOf("."));
                    java.time.LocalDateTime eventTime = java.time.LocalDateTime.parse(cleanDt.replace(" ", "T"));

                    long minutesToEvent = java.time.temporal.ChronoUnit.MINUTES.between(now, eventTime);

                    if (minutesToEvent >= 0 && minutesToEvent <= 60) {
                        String eventIdStr = String.valueOf(order.getId());
                        if (!notifiedEvents.contains(eventIdStr)) {
                            notifiedEvents.add(eventIdStr);

                            // СОЗДАЕМ СТРОГИЕ (FINAL) КОПИИ ДЛЯ ЛЯМБДА-ВЫРАЖЕНИЯ
                            final String notifyTitle = order.getEventTitle();
                            final String notifyTime = cleanDt;

                            Platform.runLater(() -> {
                                java.awt.Toolkit.getDefaultToolkit().beep();
                                Alert alert = new Alert(Alert.AlertType.WARNING);
                                alert.setTitle("Внимание: Скоро мероприятие!");
                                alert.setHeaderText("Мероприятие начнется менее чем через час!");
                                alert.setContentText("Программа: " + notifyTitle + "\nНачало: " + notifyTime);
                                alert.show();
                            });
                        }
                    }
                }

                Platform.runLater(() -> notificationList.setItems(upcomingOrders));

            } catch (SQLException e) {
                e.printStackTrace();
            }
        };

        checkEventsTask.run();
        Timeline timeline = new Timeline(new KeyFrame(Duration.minutes(1), event -> checkEventsTask.run()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    // =========================================================================
    // ОСТАЛЬНЫЕ МЕТОДЫ (РАСПИСАНИЕ, ОБРАТНАЯ СВЯЗЬ И Т.Д.)
    // =========================================================================
    private void loadScheduleOrders() {
        scheduleOrdersContainer.getChildren().clear();

        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        for (Order order : orders) {
            if ("отменён".equalsIgnoreCase(order.getStatus())) continue;

            try {
                String dtStr = order.getEventDateTime();
                if (dtStr.contains(".")) {
                    dtStr = dtStr.substring(0, dtStr.indexOf("."));
                }
                java.time.LocalDateTime eventTime = java.time.LocalDateTime.parse(dtStr.replace(" ", "T"));

                if (eventTime.isBefore(now)) {
                    continue;
                }
            } catch (Exception e) {
                System.out.println("Ошибка парсинга даты: " + order.getEventDateTime());
                e.printStackTrace();
            }

            javafx.scene.layout.VBox card = new javafx.scene.layout.VBox(5);
            card.setStyle("-fx-background-color: #fdfdfd; -fx-border-color: #bdc3c7; -fx-border-radius: 5; -fx-padding: 10; -fx-cursor: hand;");

            Label title = new Label(order.getEventTitle());
            title.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

            Label date = new Label("📅 " + order.getEventDateTime());
            date.setStyle("-fx-text-fill: #34495e;");

            int staffCount = com.example.holiday_management.dao.ScheduleDAO.getStaffForOrder(order.getId()).size();
            Label staffInfo = new Label(staffCount == 0 ? "⚠️ Команда не назначена" : "👥 Назначено: " + staffCount);
            staffInfo.setStyle(staffCount == 0 ? "-fx-text-fill: #e74c3c; -fx-font-weight: bold;" : "-fx-text-fill: #27ae60;");

            card.getChildren().addAll(title, date, staffInfo);
            card.setOnMouseClicked(e -> showScheduleOrderDetails(order));

            scheduleOrdersContainer.getChildren().add(card);
        }
    }

    private void showScheduleOrderDetails(Order order) {
        this.selectedScheduleOrder = order;
        schedOrderTitleLabel.setText("Мероприятие: " + order.getEventTitle());
        schedOrderInfoLabel.setText("Дата: " + order.getEventDateTime() + " | Клиент: " + order.getClientName());

        loadAssignedStaff();

        currentAvailableEmployees = com.example.holiday_management.dao.ScheduleDAO.getAvailableEmployees();
        ObservableList<String> empNames = FXCollections.observableArrayList();

        for (User u : currentAvailableEmployees) {
            empNames.add(u.getFullName() + " (" + u.getPosition() + ")");
        }
        availableStaffCombo.setItems(empNames);
    }

    private void loadAssignedStaff() {
        assignedStaffContainer.getChildren().clear();
        if (selectedScheduleOrder == null) return;

        java.util.List<com.example.holiday_management.model.OrderStaff> staffList =
                com.example.holiday_management.dao.ScheduleDAO.getStaffForOrder(selectedScheduleOrder.getId());

        if (staffList.isEmpty()) {
            assignedStaffContainer.getChildren().add(new Label("Пока никто не назначен."));
        }

        for (com.example.holiday_management.model.OrderStaff os : staffList) {
            javafx.scene.layout.HBox badge = new javafx.scene.layout.HBox(10);
            badge.setStyle("-fx-background-color: #e8f4f8; -fx-border-color: #3498db; -fx-border-radius: 15; -fx-background-radius: 15; -fx-padding: 5 10 5 10;");
            badge.setAlignment(javafx.geometry.Pos.CENTER);

            Label nameLabel = new Label(os.getEmployeeName() + " (" + os.getStaffRole() + ")");
            nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2980b9;");

            Button removeBtn = new Button("✖");
            removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #e74c3c; -fx-cursor: hand; -fx-padding: 0; -fx-font-size: 14px; -fx-font-weight: bold;");

            removeBtn.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Снятие с мероприятия");
                confirm.setHeaderText("Снять сотрудника " + os.getEmployeeName() + " с этого заказа?");
                confirm.setContentText("Освободившееся место можно будет назначить другому сотруднику.");

                java.util.Optional<ButtonType> result = confirm.showAndWait();
                if (result.isPresent() && result.get() == ButtonType.OK) {
                    com.example.holiday_management.dao.ScheduleDAO.removeAssignment(os.getId());
                    loadAssignedStaff();
                    loadScheduleOrders();
                }
            });

            badge.getChildren().addAll(nameLabel, removeBtn);
            assignedStaffContainer.getChildren().add(badge);
        }
    }

    @FXML
    private void handleAssignStaff() {
        if (selectedScheduleOrder == null) {
            showAlert("Внимание", "Выберите заказ из списка слева."); return;
        }
        int selectedIndex = availableStaffCombo.getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0) {
            showAlert("Внимание", "Выберите сотрудника из выпадающего списка."); return;
        }

        User selectedEmp = currentAvailableEmployees.get(selectedIndex);

        // --- БИЗНЕС-ЛОГИКА: ПРОВЕРКА КОНФЛИКТОВ ---
        String conflict = com.example.holiday_management.dao.ScheduleDAO.checkEmployeeConflict(selectedScheduleOrder.getId(), selectedEmp.getId());
        if (conflict != null) {
            showAlert("Накладка в расписании!", "Сотрудник " + selectedEmp.getFullName() + " уже занят!\n" + conflict);
            return;
        }
        // ------------------------------------------

        String role = selectedEmp.getPosition();
        if (role == null || role.isEmpty()) role = "Сотрудник";

        String status = com.example.holiday_management.dao.ScheduleDAO.assignEmployee(selectedScheduleOrder.getId(), selectedEmp.getId(), role);

        if ("SUCCESS".equals(status)) {
            loadAssignedStaff();
            loadScheduleOrders();
        } else {
            showAlert("Ошибка назначения", status);
        }
    }

    @FXML
    private void handleAutoAssign() {
        int count = com.example.holiday_management.dao.ScheduleDAO.autoAssignSchedule();
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Авто-распределение");
        info.setHeaderText(null);
        if (count > 0) {
            info.setContentText("Успешно распределено новых заказов: " + count + ". \nКонфликты времени были учтены автоматически.");
        } else {
            info.setContentText("Новых распределений нет. Либо все заказы уже имеют ведущих, либо свободных сотрудников на это время нет.");
        }
        info.showAndWait();
        loadScheduleOrders();
        if (selectedScheduleOrder != null) loadAssignedStaff();
    }

    private void loadFeedback() {
        feedbackListContainer.getChildren().clear();
        java.util.List<com.example.holiday_management.model.Feedback> feedbacks = com.example.holiday_management.dao.FeedbackDAO.getAllFeedback();

        for (com.example.holiday_management.model.Feedback fb : feedbacks) {
            javafx.scene.layout.VBox card = new javafx.scene.layout.VBox(5);

            if (!fb.isProcessed()) {
                card.setStyle("-fx-background-color: #fff3e0; -fx-border-color: #ffb74d; -fx-border-radius: 5; -fx-background-radius: 5; -fx-padding: 10; -fx-cursor: hand;");
            } else {
                card.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #e0e0e0; -fx-border-radius: 5; -fx-background-radius: 5; -fx-padding: 10; -fx-cursor: hand;");
            }

            Label nameLabel = new Label(fb.getClientName());
            nameLabel.setStyle("-fx-font-weight: bold;");

            Label dateLabel = new Label(fb.getDateTime() != null ? fb.getDateTime() : "Нет даты");
            dateLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #95a5a6;");

            String previewText = fb.getText().length() > 30 ? fb.getText().substring(0, 30) + "..." : fb.getText();
            Label previewLabel = new Label(previewText);
            previewLabel.setStyle("-fx-text-fill: #34495e;");

            card.getChildren().addAll(nameLabel, dateLabel, previewLabel);
            card.setOnMouseClicked(e -> showFeedbackDetails(fb));

            feedbackListContainer.getChildren().add(card);
        }
    }

    private void showFeedbackDetails(com.example.holiday_management.model.Feedback fb) {
        this.selectedFeedback = fb;
        fbClientNameLabel.setText("От: " + fb.getClientName());

        String statusText = fb.isProcessed() ? "Обработано" : "Новое";
        fbDateLabel.setText((fb.getDateTime() != null ? fb.getDateTime() : "") + " | Статус: " + statusText);

        fbMessageArea.setText(fb.getText());

        if (fb.isProcessed()) {
            fbReplyArea.setText(fb.getAdminResponse() != null ? fb.getAdminResponse() : "Ответ отправлен.");
            fbReplyArea.setDisable(true);
        } else {
            fbReplyArea.clear();
            fbReplyArea.setPromptText("Напишите ответ клиенту...");
            fbReplyArea.setDisable(false);
        }
    }

    @FXML
    private void handleSendReply() {
        if (selectedFeedback == null) {
            showAlert("Внимание", "Сначала выберите сообщение из списка.");
            return;
        }
        if (fbReplyArea.getText().trim().isEmpty()) {
            showAlert("Внимание", "Текст ответа не может быть пустым.");
            return;
        }

        String replyText = fbReplyArea.getText();
        String originalMessage = selectedFeedback.getText();
        String clientEmail = selectedFeedback.getClientEmail();

        String emailBody = "Здравствуйте, " + selectedFeedback.getClientName() + "!\n\n" +
                "Ответ на ваше обращение:\n" +
                "--------------------------------------------------\n" +
                replyText + "\n" +
                "--------------------------------------------------\n\n" +
                "Ваше исходное сообщение:\n" +
                "> " + originalMessage.replace("\n", "\n> ") + "\n\n" +
                "С уважением,\nКоманда Holiday Management";

        // === МАГИЯ АСИНХРОННОСТИ: Отправляем письмо в фоновом потоке, чтобы не вешать интерфейс ===
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            if (clientEmail != null && !clientEmail.isEmpty() && clientEmail.contains("@")) {
                return com.example.holiday_management.utils.EmailSender.sendEmail(
                        clientEmail,
                        "Ответ от службы поддержки Holiday Management",
                        emailBody
                );
            }
            return false;
        }).thenAccept(emailSent -> {
            // Когда письмо отправилось (или нет), возвращаемся в главный поток интерфейса
            Platform.runLater(() -> {
                if (com.example.holiday_management.dao.FeedbackDAO.markAsProcessed(selectedFeedback.getId(), replyText)) {
                    String alertText = "Ответ успешно сохранен в базе данных!";
                    if (emailSent) {
                        alertText += "\nПисьмо успешно отправлено клиенту на адрес: " + clientEmail;
                    } else if (clientEmail != null && !clientEmail.isEmpty()) {
                        alertText += "\n⚠️ Ошибка при отправке Email. Проверьте настройки интернета или почты.";
                    }

                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setHeaderText(null);
                    info.setContentText(alertText);
                    info.showAndWait();

                    loadFeedback(); // Обновляем список

                    fbClientNameLabel.setText("Выберите сообщение из списка");
                    fbMessageArea.clear();
                    fbReplyArea.clear();
                    fbDateLabel.setText("");
                    selectedFeedback = null;
                } else {
                    showAlert("Ошибка", "Не удалось обновить статус сообщения в БД.");
                }
            });
        });
    }

    private void loadOrders() {
        com.example.holiday_management.dao.OrderDAO.autoUpdatePastOrders();
        orders.clear();
        String query = "SELECT o.id, o.client_id, o.event_id, u.full_name, e.title, o.event_datetime, o.status " +
                "FROM orders o JOIN users u ON o.client_id = u.id " +
                "JOIN events e ON o.event_id = e.id ORDER BY o.event_datetime DESC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                orders.add(new Order(
                        rs.getInt("id"), rs.getInt("client_id"), rs.getInt("event_id"),
                        rs.getString("full_name"), rs.getString("title"),
                        rs.getString("event_datetime"), rs.getString("status")
                ));
            }
            orderTable.setItems(orders);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    @FXML private void handleAddOrder() { showOrderDialog(null); }





    private void showOrderDialog(Order order) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/holiday_management/view/order_dialog.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle(order == null ? "Новый заказ" : "Редактирование заказа");
            dialogStage.getIcons().add(new Image(getClass().getResourceAsStream("/logotype.png")));
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.setScene(new Scene(loader.load()));

            OrderDialogController controller = loader.getController();
            controller.setDialogStage(dialogStage);
            controller.setOrder(order);

            dialogStage.showAndWait();
            if (controller.isSaveClicked()) loadOrders();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadEvents() {
        eventsContainer.getChildren().clear();
        ObservableList<Event> allEvents = EventDAO.getAllEvents();

        // Считываем значения фильтров
        String searchText = searchEventField != null && searchEventField.getText() != null ? searchEventField.getText().toLowerCase().trim() : "";
        String ageFilter = filterAgeCombo != null ? filterAgeCombo.getValue() : "Любой";
        String priceText = filterPriceField != null && filterPriceField.getText() != null ? filterPriceField.getText().trim() : "";
        double maxPrice = priceText.isEmpty() ? Double.MAX_VALUE : Double.parseDouble(priceText);

        for (Event event : allEvents) {

            // --- ЛОГИКА ФИЛЬТРАЦИИ ---
            boolean matchesSearch = searchText.isEmpty() || event.getTitle().toLowerCase().contains(searchText);
            boolean matchesAge = "Любой".equals(ageFilter) || event.getAgeLimit().equals(ageFilter);
            boolean matchesPrice = event.getPrice() <= maxPrice;

            if (!matchesSearch || !matchesAge || !matchesPrice) {
                continue; // Пропускаем карточку, если она не подходит под фильтры
            }
            // -------------------------

            VBox card = new VBox(10);
            card.setStyle("-fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 5);");
            card.setPrefWidth(280);
            card.setMinHeight(350);

            javafx.scene.image.ImageView imageView = new javafx.scene.image.ImageView();
            imageView.setFitWidth(250);
            imageView.setFitHeight(150);
            imageView.setPreserveRatio(true);

            String photoPath = event.getPhotoPath();
            if (photoPath != null && !photoPath.isEmpty()) {
                File file = new File("src/main/resources/events/" + photoPath);
                if (file.exists()) imageView.setImage(new javafx.scene.image.Image(file.toURI().toString()));
            }

            Label titleLabel = new Label(event.getTitle());
            titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
            titleLabel.setWrapText(true);

            Label infoLabel = new Label("⏳ " + event.getDuration() + " мин   |   💰 " + event.getPrice() + " руб.   |   👶 " + event.getAgeLimit());
            infoLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold;");

            Label descLabel = new Label(event.getDescription());
            descLabel.setWrapText(true);
            descLabel.setStyle("-fx-text-fill: #7f8c8d;");
            VBox.setVgrow(descLabel, Priority.ALWAYS);

            card.getChildren().addAll(imageView, titleLabel, infoLabel, descLabel);
// БИЗНЕС-ЛОГИКА: Разрешаем редактировать и удалять ТОЛЬКО администратору
            if ("администратор".equals(com.example.holiday_management.model.UserSession.role)) {
                ContextMenu contextMenu = new ContextMenu();
                MenuItem editItem = new MenuItem("Редактировать");
                editItem.setOnAction(e -> showEventDialog(event));

                MenuItem deleteItem = new MenuItem("Удалить");
                deleteItem.setStyle("-fx-text-fill: red;");
                deleteItem.setOnAction(e -> deleteEventCard(event));

                contextMenu.getItems().addAll(editItem, deleteItem);
                card.setOnContextMenuRequested(e -> contextMenu.show(card, e.getScreenX(), e.getScreenY()));
            }

            eventsContainer.getChildren().add(card);
        }
    }

    private void deleteEventCard(Event event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Удаление");
        confirm.setHeaderText("Удалить мероприятие: " + event.getTitle() + "?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String status = EventDAO.deleteEvent(event.getId());
            if ("SUCCESS".equals(status)) {
                loadEvents();
                loadPopularityStatistics();
            } else showAlert("Удаление отменено", status);
        }
    }

    @FXML private void handleAddEvent() { showEventDialog(null); }

    private void showEventDialog(Event event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/holiday_management/view/event_dialog.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle(event == null ? "Новое мероприятие" : "Редактирование");
            dialogStage.getIcons().add(new Image(getClass().getResourceAsStream("/logotype.png")));
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.setScene(new Scene(loader.load()));

            EventDialogController controller = loader.getController();
            controller.setDialogStage(dialogStage);
            controller.setEvent(event);

            dialogStage.showAndWait();
            if (controller.isSaveClicked()) {
                loadEvents();
                loadPopularityStatistics();
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadClients() {
        clientTable.setItems(ClientDAO.getAllClients());
    }
    // --- ДОБАВЛЕННЫЙ МЕТОД ДЛЯ СОЗДАНИЯ НОВОГО КЛИЕНТА ---
    @FXML
    private void handleAddClient() {
        showClientDialog(null); // Передаем null, чтобы диалог понял, что нужно создать нового
    }

    private void showClientDialog(User client) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/holiday_management/view/client_dialog.fxml"));
            Stage dialogStage = new Stage();

            // ВОТ ЭТА СТРОЧКА ДЕЛАЕТ НАЗВАНИЕ ДИНАМИЧЕСКИМ:
            dialogStage.setTitle(client == null ? "Новый клиент" : "Редактирование клиента");

            dialogStage.getIcons().add(new Image(getClass().getResourceAsStream("/logotype.png")));
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.setScene(new Scene(loader.load()));

            ClientDialogController controller = loader.getController();
            controller.setDialogStage(dialogStage);
            controller.setClient(client);

            dialogStage.showAndWait();
            if (controller.isSaveClicked()) loadClients();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    // =========================================================================
    // ДЕТАЛЬНЫЙ ПРОСМОТР ГРАФИКОВ (UX)
    // =========================================================================
    private void showDetailedPieChart(PieChart originalChart, String title) {
        PieChart detailedChart = new PieChart();
        ObservableList<PieChart.Data> newData = FXCollections.observableArrayList();

        for (PieChart.Data d : originalChart.getData()) {
            newData.add(new PieChart.Data(d.getName(), d.getPieValue()));
        }

        detailedChart.setData(newData);
        detailedChart.setTitle(title);
        detailedChart.setLegendSide(javafx.geometry.Side.RIGHT);
        detailedChart.setLabelsVisible(true);

        showChartInModal(detailedChart, title);
    }

    private void showDetailedBarChart(javafx.scene.chart.BarChart<String, Number> originalChart, String title) {
        javafx.scene.chart.CategoryAxis xAxis = new javafx.scene.chart.CategoryAxis();
        xAxis.setLabel("Период");
        javafx.scene.chart.NumberAxis yAxis = new javafx.scene.chart.NumberAxis();
        yAxis.setLabel("Количество");

        javafx.scene.chart.BarChart<String, Number> detailedChart = new javafx.scene.chart.BarChart<>(xAxis, yAxis);

        for (javafx.scene.chart.XYChart.Series<String, Number> series : originalChart.getData()) {
            javafx.scene.chart.XYChart.Series<String, Number> newSeries = new javafx.scene.chart.XYChart.Series<>();
            newSeries.setName(series.getName());
            for (javafx.scene.chart.XYChart.Data<String, Number> data : series.getData()) {
                newSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(data.getXValue(), data.getYValue()));
            }
            detailedChart.getData().add(newSeries);
        }

        detailedChart.setTitle(title);
        detailedChart.setLegendVisible(false);

        showChartInModal(detailedChart, title);
    }

    private void showChartInModal(javafx.scene.Node chartNode, String title) {
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.initModality(Modality.APPLICATION_MODAL);

        VBox vbox = new VBox(chartNode);
        VBox.setVgrow(chartNode, Priority.ALWAYS);
        vbox.setStyle("-fx-padding: 30; -fx-background-color: white;");

        Scene scene = new Scene(vbox, 800, 600);
        stage.setScene(scene);
        stage.show();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // =========================================================================
    // МОДУЛЬ: УПРАВЛЕНИЕ СОТРУДНИКАМИ (CRUD)
    // =========================================================================
    private void loadEmployees() {
        if (employeeTable != null) {
            employeeTable.setItems(FXCollections.observableArrayList(com.example.holiday_management.dao.EmployeeDAO.getAllEmployees()));
        }
    }

    @FXML private void handleAddEmployee() { showEmployeeDialog(null); }

    @FXML private void handleEditEmployee() {
        if (employeeTable != null) {
            User selected = employeeTable.getSelectionModel().getSelectedItem();
            if (selected != null) showEmployeeDialog(selected);
            else showAlert("Внимание", "Выберите сотрудника для редактирования.");
        }
    }

    @FXML private void handleDeleteEmployee() {
        if (employeeTable != null) {
            User selected = employeeTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Удалить сотрудника " + selected.getFullName() + "?");
                if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    String status = com.example.holiday_management.dao.EmployeeDAO.deleteEmployee(selected.getId());
                    if ("SUCCESS".equals(status)) {
                        loadEmployees();
                        currentAvailableEmployees = com.example.holiday_management.dao.ScheduleDAO.getAvailableEmployees();
                        setupStaffReportFilters();
                    }
                    else showAlert("Ошибка удаления", status);
                }
            } else showAlert("Внимание", "Выберите сотрудника.");
        }
    }

    private void showEmployeeDialog(User employee) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/holiday_management/view/employee_dialog.fxml"));
            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle(employee == null ? "Новый сотрудник" : "Редактирование сотрудника");
            stage.getIcons().add(new Image(getClass().getResourceAsStream("/logotype.png")));
            stage.setScene(new Scene(loader.load()));

            EmployeeDialogController controller = loader.getController();
            controller.setDialogStage(stage);
            controller.setEmployee(employee);

            stage.showAndWait();
            if (controller.isSaveClicked()) {
                loadEmployees();
                currentAvailableEmployees = com.example.holiday_management.dao.ScheduleDAO.getAvailableEmployees();
                setupStaffReportFilters();
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
    private void setupTableStatusHighlighting() {
        statusCol.setCellFactory(column -> new TableCell<Order, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);

                if (item == null || empty) {
                    setText(null);
                    setStyle("");
                    textFillProperty().unbind(); // Очищаем старые привязки
                } else {
                    setText(item.toUpperCase());

                    // Оставляем в стилях только жирный шрифт
                    setStyle("-fx-font-weight: bold;");

                    // Определяем цвет в зависимости от статуса
                    javafx.scene.paint.Color statusColor;
                    if (item.equalsIgnoreCase("отменён")) {
                        statusColor = javafx.scene.paint.Color.web("#e74c3c"); // Красный
                    } else if (item.equalsIgnoreCase("проведён")) {
                        statusColor = javafx.scene.paint.Color.web("#27ae60"); // Зеленый
                    } else if (item.equalsIgnoreCase("новый")) {
                        statusColor = javafx.scene.paint.Color.web("#f39c12"); // Оранжевый
                    } else if (item.equalsIgnoreCase("подтверждён")) {
                        statusColor = javafx.scene.paint.Color.web("#8e44ad"); // Фиолетовый
                    } else {
                        statusColor = javafx.scene.paint.Color.web("#2c3e50"); // Темно-синий/серый для остальных
                    }

                    // Очищаем предыдущие привязки, чтобы не было конфликтов
                    textFillProperty().unbind();

                    // Умная магия: связываем цвет текста с состоянием выделения строки
                    if (getTableRow() != null) {
                        textFillProperty().bind(
                                javafx.beans.binding.Bindings.when(getTableRow().selectedProperty())
                                        .then(javafx.scene.paint.Color.WHITE) // Если выделено -> белый
                                        .otherwise(statusColor)               // Иначе -> цвет статуса
                        );
                    } else {
                        setTextFill(statusColor);
                    }
                }
            }
        });
    }
    @FXML
    private void handleResetEventFilters() {
        searchEventField.clear();
        filterAgeCombo.setValue("Любой");
        filterPriceField.clear();
    }
    private void applyRolePermissions() {
        String role = com.example.holiday_management.model.UserSession.role;
        currentUserLabel.setText("👤 " + com.example.holiday_management.model.UserSession.userName + " (" + role + ")");

        if (!"администратор".equals(role)) {
            // --- РЕЖИМ СОТРУДНИКА ---
            btnOrders.setVisible(false); btnOrders.setManaged(false);
            btnClients.setVisible(false); btnClients.setManaged(false);
            btnEmployees.setVisible(false); btnEmployees.setManaged(false);
            btnFeedback.setVisible(false); btnFeedback.setManaged(false);
            btnReports.setVisible(false); btnReports.setManaged(false);

            // Скрываем админский график
            btnSchedule.setVisible(false); btnSchedule.setManaged(false);

            // Показываем личный график
            btnMySchedule.setVisible(true); btnMySchedule.setManaged(true);

            // Скрываем подсказку про ПКМ в мероприятиях и кнопку добавления
            if (eventsHintLabel != null) { eventsHintLabel.setVisible(false); eventsHintLabel.setManaged(false); }
            if (btnAddEvent != null) { btnAddEvent.setVisible(false); btnAddEvent.setManaged(false); }

            // По умолчанию перекидываем сотрудника на его личный график
            mainTabPane.getSelectionModel().select(myScheduleTab);
            loadMySchedule();

        } else {
            // --- РЕЖИМ АДМИНИСТРАТОРА ---
            // Админу личный график не нужен, он видит общее полотно
            btnMySchedule.setVisible(false); btnMySchedule.setManaged(false);

            if (eventsHintLabel != null) { eventsHintLabel.setVisible(true); eventsHintLabel.setManaged(true); }

            // Админа перекидываем на панель заказов (как главное окно)
            mainTabPane.getSelectionModel().select(ordersTab);
        }
    }
    private void loadMySchedule() {
        myScheduleContainer.getChildren().clear();
        int currentUserId = com.example.holiday_management.model.UserSession.userId;

        // 1. Создаем две секции: для предстоящих и для истории
        VBox upcomingSection = new VBox(15); // 15 - отступ между карточками
        VBox historySection = new VBox(15);
        historySection.setStyle("-fx-padding: 40 0 0 0;"); // Отступ сверху, чтобы отделить историю

        // Заголовки для секций
        Label upcomingTitle = new Label("🚀 Мои предстоящие мероприятия");
        upcomingTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        upcomingSection.getChildren().add(upcomingTitle);

        Label historyTitle = new Label("📜 История проведенных мероприятий");
        historyTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #7f8c8d;");
        historySection.getChildren().add(historyTitle);

        String query = "SELECT o.event_datetime, e.title, e.duration_minutes, u.full_name as client_name, o.status, os.staff_role " +
                "FROM order_staff os " +
                "JOIN orders o ON os.order_id = o.id " +
                "JOIN events e ON o.event_id = e.id " +
                "JOIN users u ON o.client_id = u.id " +
                "WHERE os.employee_id = ? AND o.status != 'отменён' " +
                "ORDER BY o.event_datetime ASC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, currentUserId);
            ResultSet rs = pstmt.executeQuery();

            int upcomingCount = 0;
            int historyCount = 0;

            while (rs.next()) {
                String status = rs.getString("status").toLowerCase(); // Приводим к нижнему регистру для надежности

                // Создаем красивую карточку заказа
                VBox card = new VBox(8);

                // Если мероприятие уже проведено, делаем карточку визуально "бледнее" (серой)
                if (status.equals("проведён")) {
                    card.setStyle("-fx-background-color: #f9f9f9; -fx-border-color: #e0e0e0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 20;");
                } else {
                    card.setStyle("-fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 20; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 10, 0, 0, 5);");
                }

                Label dateLabel = new Label("📅 " + rs.getString("event_datetime"));
                dateLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2980b9; -fx-font-size: 18px;");

                Label titleLabel = new Label("🎉 " + rs.getString("title") + " (" + rs.getString("duration_minutes") + " мин)");
                titleLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #2c3e50; -fx-font-weight: bold;");

                Label roleLabel = new Label("👔 Ваша роль: " + rs.getString("staff_role"));
                roleLabel.setStyle("-fx-text-fill: #8e44ad; -fx-font-weight: bold;");

                Label clientLabel = new Label("📞 Клиент: " + rs.getString("client_name"));
                clientLabel.setStyle("-fx-text-fill: #7f8c8d;");

                Label statusLabel = new Label("Статус: " + status.toUpperCase());
                statusLabel.setStyle("-fx-font-weight: bold; " +
                        (status.equals("проведён") ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #f39c12;"));

                card.getChildren().addAll(dateLabel, titleLabel, roleLabel, clientLabel, statusLabel);

                // 2. Сортируем карточки по секциям
                if (status.equals("проведён")) {
                    historySection.getChildren().add(card);
                    historyCount++;
                } else {
                    upcomingSection.getChildren().add(card);
                    upcomingCount++;
                }
            }

            // 3. Добавляем заглушки, если в какой-то из секций пусто
            if (upcomingCount == 0) {
                Label emptyLabel = new Label("У вас пока нет назначенных предстоящих мероприятий.");
                emptyLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #95a5a6; -fx-font-style: italic;");
                upcomingSection.getChildren().add(emptyLabel);
            }

            if (historyCount == 0) {
                Label emptyLabel = new Label("Вы еще не провели ни одного мероприятия.");
                emptyLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #95a5a6; -fx-font-style: italic;");
                historySection.getChildren().add(emptyLabel);
            }

            // 4. Добавляем обе готовые секции на главный экран
            myScheduleContainer.getChildren().addAll(upcomingSection, historySection);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    // === МЕТОД: Автоматический мониторинг новых сообщений ===
    private void startFeedbackAutoUpdate() {
        // Создаем таймер, который срабатывает каждые 3 секунды
        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(3), ev -> {

            // Быстро узнаем, сколько сообщений в базе прямо сейчас
            int currentCount = com.example.holiday_management.dao.FeedbackDAO.getFeedbackCount();

            // Если это первый запуск, просто запоминаем стартовое количество
            if (lastFeedbackCount == -1) {
                lastFeedbackCount = currentCount;
                return;
            }

            // ЕСЛИ КОЛИЧЕСТВО ИЗМЕНИЛОСЬ (клиент написал на сайте)
            if (currentCount > lastFeedbackCount) {
                lastFeedbackCount = currentCount; // Обновляем счетчик

                // Если сотрудник прямо сейчас сидит на вкладке "Сообщения" - обновляем список!
                if (mainTabPane.getSelectionModel().getSelectedItem() == feedbackTab) {
                    loadFeedback();
                }

                // Бонус: всплывающее уведомление поверх всех окон Windows (опционально)
                // Можно раскомментировать, если хочешь, чтобы вылезало окошко:
                // Platform.runLater(() -> showAlert("Новое сообщение!", "Вам пришло новое обращение с сайта. Загляните во вкладку 'Сообщения'."));
            }
        }));

        timeline.setCycleCount(Timeline.INDEFINITE); // Таймер работает бесконечно
        timeline.play(); // Запускаем!
    }
}