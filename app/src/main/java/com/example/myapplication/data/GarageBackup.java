package com.example.myapplication.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

public final class GarageBackup {
    private static final String FORMAT = "cartrack-garage";
    private static final int VERSION = 1;
    private static final int MAX_BYTES = 8 * 1024 * 1024;

    private GarageBackup() {}

    public static void write(List<CarDatabase.VehicleWithHistory> snapshot, OutputStream output)
            throws JSONException, IOException {
        JSONArray vehicles = new JSONArray();
        for (CarDatabase.VehicleWithHistory row : snapshot) {
            Car car = row.toCar();
            JSONArray history = new JSONArray();
            for (HistoryEntry entry : car.getHistory()) {
                history.put(new JSONObject()
                        .put("title", entry.getTitle())
                        .put("description", entry.getSubtitle())
                        .put("kilometers", entry.getKilometers() == null
                                ? JSONObject.NULL : entry.getKilometers())
                        .put("date", entry.getDateKey()));
            }
            vehicles.put(new JSONObject()
                    .put("registration", car.getRegistration())
                    .put("brand", car.getBrand())
                    .put("model", car.getModel())
                    .put("year", car.getYear())
                    .put("history", history));
        }
        byte[] file = new JSONObject().put("format", FORMAT).put("version", VERSION)
                .put("vehicles", vehicles).toString(2).getBytes(StandardCharsets.UTF_8);
        if (file.length > MAX_BYTES) throw new IOException("Backup too large");
        output.write(file);
    }

    public static List<Car> read(InputStream input) throws IOException, JSONException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int count;
        while ((count = input.read(chunk)) != -1) {
            if (buffer.size() + count > MAX_BYTES) throw new JSONException("Backup too large");
            buffer.write(chunk, 0, count);
        }
        JSONObject backup = new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
        if (!FORMAT.equals(backup.opt("format")) || !Integer.valueOf(VERSION).equals(backup.opt("version"))) {
            throw new JSONException("Unrecognized backup format");
        }

        List<Car> cars = new ArrayList<>();
        JSONArray vehicles = backup.getJSONArray("vehicles");
        for (int i = 0; i < vehicles.length(); i++) {
            JSONObject car = vehicles.getJSONObject(i);
            String plate = readText(car, "registration", false);
            if (CarDatabase.plateKey(plate).isEmpty()) throw new JSONException("Invalid registration");
            JSONArray entries = car.getJSONArray("history");
            List<HistoryEntry> history = new ArrayList<>();
            for (int j = 0; j < entries.length(); j++) {
                JSONObject entry = entries.getJSONObject(j);
                Object rawKm = entry.get("kilometers");
                Long km = rawKm == JSONObject.NULL ? null : readInteger(rawKm);
                long date = readInteger(entry.get("date"));
                if (km != null && km < 0 || !isValidDate(date)) {
                    throw new JSONException("Invalid maintenance data");
                }
                history.add(new HistoryEntry(readText(entry, "title", false),
                        readText(entry, "description", true), km, (int) date));
            }
            String year = readText(car, "year", false);
            if (!year.matches("[0-9]{4}") || Integer.parseInt(year) < 1886) {
                throw new JSONException("Invalid vehicle year");
            }
            cars.add(new Car(0, plate, readText(car, "brand", false),
                    readText(car, "model", false), year, history));
        }
        return cars;
    }

    private static String readText(JSONObject row, String name, boolean allowEmpty) throws JSONException {
        Object value = row.get(name);
        if (!(value instanceof String) || (!allowEmpty && ((String) value).trim().isEmpty())) {
            throw new JSONException("Invalid field: " + name);
        }
        return (String) value;
    }

    private static long readInteger(Object value) throws JSONException {
        if (value instanceof Integer || value instanceof Long) return ((Number) value).longValue();
        throw new JSONException("Expected an integer");
    }

    private static boolean isValidDate(long date) {
        if (date < 10101 || date > 99991231) return false;
        Calendar calendar = new GregorianCalendar();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set((int) (date / 10000), (int) (date / 100 % 100) - 1, (int) (date % 100));
        try {
            calendar.getTimeInMillis();
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
