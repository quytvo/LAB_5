package com.lab5.ex4.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {StepRecord.class}, version = 1, exportSchema = false)
public abstract class FitnessTrackerDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "fitness_tracker.db";
    private static final ExecutorService DATABASE_EXECUTOR = Executors.newSingleThreadExecutor();

    private static volatile FitnessTrackerDatabase instance;

    public abstract StepRecordDao stepRecordDao();

    public static FitnessTrackerDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (FitnessTrackerDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            FitnessTrackerDatabase.class,
                            DATABASE_NAME
                    ).build();
                }
            }
        }

        return instance;
    }

    public static ExecutorService databaseExecutor() {
        return DATABASE_EXECUTOR;
    }
}
