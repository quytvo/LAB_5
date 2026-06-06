package com.lab5.ex3;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class BackgroundCounterService extends Service {
    private static final String TAG = "BackgroundCounter";

    private ExecutorService executorService;
    private Future<?> counterTask;

    @Override
    public void onCreate() {
        super.onCreate();
        executorService = Executors.newSingleThreadExecutor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (counterTask != null && !counterTask.isDone()) {
            ServiceDemoContract.broadcastStatus(this, "Background Service is already running.");
            return START_NOT_STICKY;
        }

        ServiceDemoContract.broadcastStatus(this, "Background Service started counting.");
        counterTask = executorService.submit(() -> {
            for (int i = 1; i <= 100; i++) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                Log.d(TAG, "Background count: " + i);
                SystemClock.sleep(ServiceDemoContract.COUNT_DELAY_MS);
            }
            ServiceDemoContract.broadcastStatus(this, "Background Service completed counting to 100.");
            stopSelf();
        });
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (counterTask != null) {
            counterTask.cancel(true);
        }
        executorService.shutdownNow();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
