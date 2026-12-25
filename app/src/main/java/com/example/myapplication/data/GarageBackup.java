package com.example.myapplication.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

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
                        .put("date", entry.getDateKey())
                        .put("originalDate", entry.getOriginalDate()));
            }
            JSONObject vehicle = new JSONObject()
                    .put("registration", car.getRegistration())
                    .put("brand", car.getBrand())
                    .put("model", car.getModel())
                    .put("year", car.getYear())
                    .put("owner", car.getOwner())
                    .put("technicalControl", car.getTechnicalControl())
                    .put("history", history);
            VehicleParts parts = car.getParts();
            if (parts != null) {
                vehicle.put("parts", new JSONObject()
                        .put("vin", parts.vin)
                        .put("trim", parts.trim)
                        .put("engine", parts.engine)
                        .put("engineCode", parts.engineCode)
                        .put("fuel", parts.fuel)
                        .put("transmission", parts.transmission)
                        .put("partReferences", parts.partReferences));
            }
            vehicles.put(vehicle);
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
        JSONTokener reader = new JSONTokener(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
        Object root = reader.nextValue();
        if (reader.nextClean() != 0) throw new JSONException("Unexpected content after backup");
        if (root instanceof JSONArray) return readVehicles((JSONArray) root, true);
        if (!(root instanceof JSONObject)) throw new JSONException("Unrecognized backup format");

        JSONObject backup = (JSONObject) root;
        if (!FORMAT.equals(backup.opt("format")) || !Integer.valueOf(VERSION).equals(backup.opt("version"))) {
            throw new JSONException("Unrecognized backup format");
        }
        return readVehicles(backup.getJSONArray("vehicles"), false);
    }

    private static List<Car> readVehicles(JSONArray vehicles, boolean legacy) throws JSONException {
        List<Car> cars = new ArrayList<>();
        for (int i = 0; i < vehicles.length(); i++) {
            JSONObject car = vehicles.getJSONObject(i);
            String plate = readText(car, "registration", false);
            if (CarDatabase.plateKey(plate).isEmpty()) throw new JSONException("Invalid registration");
            JSONArray entries = car.getJSONArray("history");
            List<HistoryEntry> history = new ArrayList<>();
            for (int j = 0; j < entries.length(); j++) {
                JSONObject entry = entries.getJSONObject(j);
                history.add(legacy ? readLegacyEntry(entry) : readEntry(entry));
            }
            String year = readText(car, "year", true);
            boolean unknownYear = year.isEmpty() || "/".equals(year) || "-".equals(year);
            if (!unknownYear && (!year.matches("[0-9]{4}") || Integer.parseInt(year) < 1886)) {
                throw new JSONException("Invalid vehicle year");
            }
            cars.add(new Car(0, plate, readText(car, "brand", false),
                    readText(car, "model", false), year, optionalText(car, "owner"),
                    optionalText(car, "technicalControl"), history, readParts(car)));
        }
        return cars;
    }

    private static VehicleParts readParts(JSONObject car) throws JSONException {
        if (car.isNull("parts")) return null;
        JSONObject parts = car.getJSONObject("parts");
        return new VehicleParts(optionalText(parts, "vin"),
                optionalText(parts, "trim"),
                optionalText(parts, "engine"),
                optionalText(parts, "engineCode"),
                optionalText(parts, "fuel"),
                optionalText(parts, "transmission"),
                optionalText(parts, "partReferences"));
    }

    private static HistoryEntry readEntry(JSONObject entry) throws JSONException {
        Object rawKm = entry.get("kilometers");
        Long km = rawKm == JSONObject.NULL ? null : readInteger(rawKm);
        long date = readInteger(entry.get("date"));
        String originalDate = optionalText(entry, "originalDate");
        if ((km != null && km < 0) || (date != 0 && !isValidDate(date))
                || (date == 0 && originalDate == null)) {
            throw new JSONException("Invalid maintenance data");
        }
        return new HistoryEntry(readText(entry, "title", false),
                readText(entry, "description", true), km, (int) date, originalDate);
    }

    private static HistoryEntry readLegacyEntry(JSONObject entry) throws JSONException {
        String mileage = readText(entry, "km", true)
                .replaceAll("(?i)km\\s*$", "").replaceAll("[\\s\\u00a0\\u202f]+", "");
        Long km = null;
        if (!mileage.isEmpty() && !"/".equals(mileage) && !"-".equals(mileage)) {
            try {
                km = Long.valueOf(mileage);
            } catch (NumberFormatException exception) {
                throw new JSONException("Invalid legacy mileage");
            }
            if (km < 0) throw new JSONException("Invalid legacy mileage");
        }

        String date = readText(entry, "date", true);
        int dateKey = 0;
        if (date.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
            int candidate = Integer.parseInt(date.substring(6, 10)) * 10000
                    + Integer.parseInt(date.substring(3, 5)) * 100
                    + Integer.parseInt(date.substring(0, 2));
            if (isValidDate(candidate)) dateKey = candidate;
        }
        return new HistoryEntry(readText(entry, "title", false),
                readText(entry, "subtitle", true), km, dateKey, dateKey == 0 ? date : null);
    }

    private static String optionalText(JSONObject row, String name) throws JSONException {
        return row.isNull(name) ? null : readText(row, name, true);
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
