package com.example.myapplication.ui;

import com.example.myapplication.data.Car;
import com.example.myapplication.data.VehicleParts;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class VehicleSearch {
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");

    private VehicleSearch() {}

    static List<Car> filter(List<Car> cars, String query) {
        String normalized = normalize(query);
        if (normalized.isEmpty()) return cars;

        String[] terms = normalized.split(" ");
        String compactQuery = normalized.replace(" ", "");
        List<Car> matches = new ArrayList<>();
        for (Car car : cars) {
            VehicleParts parts = car.getParts();
            String plate = normalize(car.getRegistration()).replace(" ", "");
            String vin = normalize(parts == null ? null : parts.vin).replace(" ", "");
            String searchable = plate + " " + vin + " " + normalize(car.getBrand()) + " "
                    + normalize(car.getModel()) + " " + normalize(car.getYear());
            if (parts != null) {
                searchable += " " + normalize(parts.trim) + " " + normalize(parts.engineCode);
            }
            if (plate.contains(compactQuery) || vin.contains(compactQuery)
                    || containsAll(searchable, terms)) {
                matches.add(car);
            }
        }
        return matches;
    }

    private static boolean containsAll(String searchable, String[] terms) {
        for (String term : terms) {
            if (!searchable.contains(term)) return false;
        }
        return true;
    }

    private static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String unaccented = ACCENTS.matcher(decomposed).replaceAll("");
        return SEPARATORS.matcher(unaccented).replaceAll(" ").trim();
    }
}
