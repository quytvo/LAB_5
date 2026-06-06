package com.lab5.ex4.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.lab5.ex4.data.local.FitnessTrackerDatabase;
import com.lab5.ex4.data.local.StepRecord;
import com.lab5.ex4.data.local.StepRecordDao;

public class StepRepository {

    public interface LatestStepRecordCallback {
        void onLoaded(StepRecord stepRecord);
    }

    private final StepRecordDao stepRecordDao;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public StepRepository(Context context) {
        stepRecordDao = FitnessTrackerDatabase.getInstance(context).stepRecordDao();
    }

    public void saveStepRecord(int steps) {
        FitnessTrackerDatabase.databaseExecutor().execute(() -> saveStepRecordSync(steps));
    }

    public void getLatestStepRecord(LatestStepRecordCallback callback) {
        FitnessTrackerDatabase.databaseExecutor().execute(() -> {
            StepRecord stepRecord = stepRecordDao.getLatestRecord();
            mainHandler.post(() -> callback.onLoaded(stepRecord));
        });
    }

    public StepRecord getLatestStepRecordSync() {
        return stepRecordDao.getLatestRecord();
    }

    public StepRecord saveStepRecordSync(int steps) {
        StepRecord stepRecord = new StepRecord(steps, System.currentTimeMillis());
        long recordId = stepRecordDao.insert(stepRecord);
        stepRecord.setId(recordId);
        return stepRecord;
    }
}
