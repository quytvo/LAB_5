package com.lab5.ex4.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "step_records")
public class StepRecord {

    @PrimaryKey(autoGenerate = true)
    private long id;
    private int steps;
    private long timestamp;

    public StepRecord(int steps, long timestamp) {
        this.steps = steps;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
