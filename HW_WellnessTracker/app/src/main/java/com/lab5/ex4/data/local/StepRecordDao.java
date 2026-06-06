package com.lab5.ex4.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

@Dao
public interface StepRecordDao {

    @Insert
    long insert(StepRecord stepRecord);

    @Query("SELECT * FROM step_records ORDER BY timestamp DESC, id DESC LIMIT 1")
    StepRecord getLatestRecord();
}
