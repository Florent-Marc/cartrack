package com.example.myapplication.data;

public final class VehicleParts {
    public final String vin;
    public final String trim;
    public final String engine;
    public final String engineCode;
    public final String fuel;
    public final String transmission;
    public final String partReferences;

    public VehicleParts(String vin, String trim, String engine, String engineCode,
                        String fuel, String transmission, String partReferences) {
        this.vin = vin;
        this.trim = trim;
        this.engine = engine;
        this.engineCode = engineCode;
        this.fuel = fuel;
        this.transmission = transmission;
        this.partReferences = partReferences;
    }
}
