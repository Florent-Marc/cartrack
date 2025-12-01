package com.example.myapplication.data;

/**
 * Une entrée dans l'historique d'un véhicule.
 */
public class HistoryEntry {

    private final String title;      // ex : "Vidange"
    private final String subtitle;   // ex : "Huile + filtre"
    private final String km;         // ex : "85 000 km"
    private final String date;       // ex : "18/02/2024"

    public HistoryEntry(String title, String subtitle, String km, String date) {
        this.title = title;
        this.subtitle = subtitle;
        this.km = km;
        this.date = date;
    }

    public String getTitle()   { return title; }
    public String getSubtitle(){ return subtitle; }
    public String getKm()      { return km; }
    public String getDate()    { return date; }
}
