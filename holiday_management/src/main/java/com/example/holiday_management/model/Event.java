package com.example.holiday_management.model;

import javafx.beans.property.*;

public class Event {
    private final IntegerProperty id = new SimpleIntegerProperty();
    private final StringProperty title = new SimpleStringProperty();
    private final IntegerProperty duration = new SimpleIntegerProperty();
    private final DoubleProperty price = new SimpleDoubleProperty();
    private final StringProperty description = new SimpleStringProperty();
    private final StringProperty photoPath = new SimpleStringProperty();
    private final StringProperty ageLimit = new SimpleStringProperty();

    public Event(int id, String title, int duration, double price, String description, String photoPath, String ageLimit) {
        this.id.set(id);
        this.title.set(title);
        this.duration.set(duration);
        this.price.set(price);
        this.description.set(description);
        this.photoPath.set(photoPath);
        this.ageLimit.set(ageLimit);
    }

    public int getId() { return id.get(); }
    public String getTitle() { return title.get(); }
    public int getDuration() { return duration.get(); }
    public double getPrice() { return price.get(); }
    public String getDescription() { return description.get(); }
    public String getPhotoPath() { return photoPath.get(); }
    public String getAgeLimit() { return ageLimit.get(); }
}