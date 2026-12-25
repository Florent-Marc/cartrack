package com.example.myapplication.data;

import java.text.NumberFormat;
import java.util.Locale;

public class HistoryEntry {
    private final String title;
    private final String subtitle;
    private final Long kilometers;
    private final int date;
    private final String originalDate;

    public HistoryEntry(String title, String subtitle, Long kilometers, int date) {
        this(title, subtitle, kilometers, date, null);
    }

    public HistoryEntry(String title, String subtitle, Long kilometers, int date, String originalDate) {
        this.title = title;
        this.subtitle = subtitle;
        this.kilometers = kilometers;
        this.date = date;
        this.originalDate = originalDate;
    }

    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public Long getKilometers() { return kilometers; }
    public int getDateKey() { return date; }
    public String getOriginalDate() { return originalDate; }

    public String getKm() {
        return kilometers == null ? "" : NumberFormat.getIntegerInstance().format(kilometers) + " km";
    }

    public String getDate() {
        if (originalDate != null) return originalDate;
        return String.format(Locale.ROOT, "%02d/%02d/%04d",
                date % 100, date / 100 % 100, date / 10000);
    }
}
