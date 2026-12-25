package com.example.myapplication.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Représente une voiture avec ses infos générales et son historique.
 */
public class Car {

    private final long id;
    private final String registration;
    private final String brand;
    private final String model;
    private final String year;
    private final String owner;
    private final String technicalControl;
    private final VehicleParts parts;
    private final List<HistoryEntry> history;

    public Car(long id, String registration,
               String brand,
               String model,
               String year,
               List<HistoryEntry> history) {
        this(id, registration, brand, model, year, null, null, history);
    }

    public Car(long id, String registration, String brand, String model, String year,
               String owner, String technicalControl, List<HistoryEntry> history) {
        this(id, registration, brand, model, year, owner, technicalControl, history, null);
    }

    public Car(long id, String registration, String brand, String model, String year,
               String owner, String technicalControl, List<HistoryEntry> history, VehicleParts parts) {
        this.id = id;
        this.registration = registration;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.owner = owner;
        this.technicalControl = technicalControl;
        this.parts = parts;
        this.history = history != null ? new ArrayList<>(history) : new ArrayList<>();
    }

    public long getId() { return id; }
    public String getRegistration() { return registration; }
    public String getBrand()        { return brand; }
    public String getModel()        { return model; }
    public String getYear()         { return year; }

    /** Historique en lecture seule */
    public List<HistoryEntry> getHistory() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return brand + " " + model + " (" + year + ")";
    }

    public VehicleParts getParts() { return parts; }

    public String getOwner() { return owner; }

    public String getTechnicalControl() {
        return technicalControl;
    }
}
