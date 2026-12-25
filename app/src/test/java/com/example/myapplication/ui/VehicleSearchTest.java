package com.example.myapplication.ui;

import com.example.myapplication.data.Car;
import com.example.myapplication.data.VehicleParts;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VehicleSearchTest {
    private final Car renault = new Car(1, "1-ABC-123", "Renault", "Mégane IV", "2020",
            null, null, List.of(), new VehicleParts("VF1-RFB12345", "Intens", null,
            "K9K", null, null, null));
    private final Car citroen = new Car(2, "2-DEF-456", "Citroën", "C4", "2018", List.of());
    private final List<Car> garage = List.of(renault, citroen);

    @Test
    public void findsFormattedAndCompactIdentifiers() {
        assertEquals(List.of(renault), VehicleSearch.filter(garage, "1 abc 123"));
        assertEquals(List.of(renault), VehicleSearch.filter(garage, "1abc123"));
        assertEquals(List.of(renault), VehicleSearch.filter(garage, "vf1rfb"));
    }

    @Test
    public void findsMixedFieldsInAnyOrderWithoutAccents() {
        assertEquals(List.of(renault), VehicleSearch.filter(garage, "2020 MEGANE renault K9K"));
        assertEquals(List.of(citroen), VehicleSearch.filter(garage, "c4 citroen"));
        assertTrue(VehicleSearch.filter(garage, "Citroën 2020").isEmpty());
    }

    @Test
    public void clearingQueryShowsWholeGarage() {
        assertEquals(garage, VehicleSearch.filter(garage, " "));
    }
}
