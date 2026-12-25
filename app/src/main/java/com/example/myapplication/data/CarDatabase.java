package com.example.myapplication.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Embedded;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.Insert;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.Relation;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.Transaction;
import androidx.room.Update;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Database(entities = {CarDatabase.Vehicle.class, CarDatabase.Maintenance.class},
        version = 3, exportSchema = false)
public abstract class CarDatabase extends RoomDatabase {
    private static CarDatabase instance;
    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN owner TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN technicalControl TEXT");
            database.execSQL("ALTER TABLE Maintenance ADD COLUMN originalDate TEXT");
        }
    };

    private static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_vin TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_trim TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_engine TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_engineCode TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_fuel TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_transmission TEXT");
            database.execSQL("ALTER TABLE Vehicle ADD COLUMN parts_partReferences TEXT");
        }
    };

    public static synchronized CarDatabase get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    CarDatabase.class, "cartrack.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
        }
        return instance;
    }

    public abstract Cars cars();

    public static Vehicle vehicleFrom(Car car) {
        Vehicle vehicle = new Vehicle();
        vehicle.id = car.getId();
        vehicle.registration = car.getRegistration();
        vehicle.plateKey = plateKey(car.getRegistration());
        vehicle.brand = car.getBrand();
        vehicle.model = car.getModel();
        vehicle.year = car.getYear();
        vehicle.owner = car.getOwner();
        vehicle.technicalControl = car.getTechnicalControl();
        vehicle.parts = car.getParts();
        return vehicle;
    }

    static String plateKey(String registration) {
        return registration.toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "");
    }

    @Entity(indices = @Index(value = "plateKey", unique = true))
    public static class Vehicle {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String plateKey = "";
        public String registration;
        public String brand;
        public String model;
        public String year;
        public String owner;
        public String technicalControl;
        @Embedded(prefix = "parts_") public VehicleParts parts;
    }

    @Entity(foreignKeys = @ForeignKey(entity = Vehicle.class, parentColumns = "id",
            childColumns = "vehicleId", onDelete = ForeignKey.CASCADE),
            indices = @Index("vehicleId"))
    public static class Maintenance {
        @PrimaryKey(autoGenerate = true) public long id;
        public long vehicleId;
        public String title;
        public String description;
        public Long kilometers;
        public int date;
        public String originalDate;

        static Maintenance from(long vehicleId, HistoryEntry entry) {
            Maintenance row = new Maintenance();
            row.vehicleId = vehicleId;
            row.title = entry.getTitle();
            row.description = entry.getSubtitle();
            row.kilometers = entry.getKilometers();
            row.date = entry.getDateKey();
            row.originalDate = entry.getOriginalDate();
            return row;
        }
    }

    public static class VehicleWithHistory {
        @Embedded public Vehicle vehicle;
        @Relation(parentColumn = "id", entityColumn = "vehicleId")
        public List<Maintenance> history;

        public Car toCar() {
            List<Maintenance> sorted = new ArrayList<>(history);
            sorted.sort(Comparator.comparingInt((Maintenance row) -> row.date)
                    .thenComparingLong(row -> row.id));
            List<HistoryEntry> entries = new ArrayList<>();
            for (Maintenance row : sorted) {
                entries.add(new HistoryEntry(row.title, row.description, row.kilometers, row.date, row.originalDate));
            }
            return new Car(vehicle.id, vehicle.registration, vehicle.brand, vehicle.model,
                    vehicle.year, vehicle.owner, vehicle.technicalControl, entries, vehicle.parts);
        }
    }

    public static class VehicleEdits {
        public long id;
        @NonNull public String plateKey = "";
        public String registration;
        public String brand;
        public String model;
        public String year;
        @Embedded(prefix = "parts_") public VehicleParts parts;

        public VehicleEdits() {}

        @androidx.room.Ignore
        VehicleEdits(Vehicle vehicle) {
            id = vehicle.id;
            plateKey = vehicle.plateKey;
            registration = vehicle.registration;
            brand = vehicle.brand;
            model = vehicle.model;
            year = vehicle.year;
            parts = vehicle.parts;
        }
    }

    @Dao
    public abstract static class Cars {
        @Transaction
        @Query("SELECT * FROM Vehicle ORDER BY id")
        public abstract LiveData<List<VehicleWithHistory>> observeAll();

        @Transaction
        @Query("SELECT * FROM Vehicle ORDER BY id")
        public abstract List<VehicleWithHistory> snapshot();

        @Transaction
        @Query("SELECT * FROM Vehicle WHERE id = :id")
        public abstract LiveData<VehicleWithHistory> observe(long id);

        @Query("SELECT EXISTS(SELECT 1 FROM Vehicle WHERE plateKey = :key AND id != :id)")
        abstract boolean hasPlate(String key, long id);

        @Insert abstract long insert(Vehicle vehicle);
        @Update(entity = Vehicle.class)
        abstract int update(VehicleEdits edits);
        @Insert abstract void insert(Maintenance entry);

        @Query("SELECT EXISTS(SELECT 1 FROM Vehicle WHERE id = :id)")
        abstract boolean exists(long id);

        @Query("DELETE FROM Vehicle WHERE id = :id")
        public abstract int delete(long id);

        @Transaction
        public int save(Vehicle vehicle, List<HistoryEntry> history) {
            if (hasPlate(vehicle.plateKey, vehicle.id)) return 0;
            if (vehicle.id != 0) {
                return update(new VehicleEdits(vehicle)) == 1 ? 1 : -1;
            }
            long id = insert(vehicle);
            for (HistoryEntry entry : history) insert(Maintenance.from(id, entry));
            return 1;
        }

        @Transaction
        public int importCars(List<Car> cars) {
            int imported = 0;
            for (Car car : cars) {
                if (save(vehicleFrom(car), car.getHistory()) == 1) imported++;
            }
            return imported;
        }

        @Transaction
        public boolean addMaintenance(long id, HistoryEntry entry) {
            if (!exists(id)) return false;
            insert(Maintenance.from(id, entry));
            return true;
        }
    }
}
