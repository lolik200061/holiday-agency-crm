module com.example.holiday_management {
    // Требования для работы интерфейса
    requires javafx.controls;
    requires javafx.fxml;

    // Требование для работы с базой данных (JDBC)
    requires java.sql;
    requires java.desktop;
    requires java.mail;
    requires jbcrypt;
    requires javafx.swing;

    // Открываем доступ для JavaFX к основному пакету
    opens com.example.holiday_management to javafx.fxml;
    exports com.example.holiday_management;

    // ОТКРЫВАЕМ ПАКЕТ С КОНТРОЛЛЕРАМИ (Именно здесь была ошибка!)
    opens com.example.holiday_management.controller to javafx.fxml;

    // ОТКРЫВАЕМ ПАКЕТ С МОДЕЛЯМИ (Понадобится для работы таблиц TableView)
    opens com.example.holiday_management.model to javafx.base;
}
