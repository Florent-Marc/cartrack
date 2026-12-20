package com.example.myapplication.data;

import java.text.NumberFormat;
import java.util.Locale;

public class HistoryEntry {
    private final String title;
    private final String subtitle;
    private final Long kilometers;
    private final int date;

    public HistoryEntry(String title, String subtitle, Long kilometers, int date) {
        this.title = title;
        this.subtitle = subtitle;
        this.kilometers = kilometers;
        this.date = date;
    }

    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public Long getKilometers() { return kilometers; }
    public int getDateKey() { return date; }

    public String getKm() {
        return kilometers == null ? "" : NumberFormat.getIntegerInstance().format(kilometers) + " km";
    }

    public String getDate() {
        return String.format(Locale.ROOT, "%02d/%02d/%04d",
                date % 100, date / 100 % 100, date / 10000);
    }
}
