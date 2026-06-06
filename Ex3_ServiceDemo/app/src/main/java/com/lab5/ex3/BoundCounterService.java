package com.lab5.ex3;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class BoundCounterService extends Service {
    private static final String TAG = "BoundCounterService";

    private final IBinder binder = new LocalBinder();
    private ExecutorService executorService;
    private Future<?> counterTask;
    private volatile int currentCount;

    public class LocalBinder extends Binder {
        public BoundCounterService getService() {
            return BoundCounterService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        executorService = Executors.newSingleThreadExecutor();
    }

    @Override
    public IBinder onBind(Intent intent) {
        startCountingIfNeeded();
        ServiceDemoContract.broadcastStatus(this, "Bound Service is active.");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        ServiceDemoContract.broadcastStatus(this, "Bound Service was unbound.");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (counterTask != null) {
            counterTask.cancel(true);
        }
        executorService.shutdownNow();
        super.onDestroy();
    }

    public int getCurrentCount() {
        return currentCount;
    }

    private void startCountingIfNeeded() {
        if (counterTask != null && !counterTask.isDone()) {
            return;
        }

        counterTask = executorService.submit(() -> {
            int start = currentCount == 0 ? 1 : currentCount + 1;
            for (int i = start; i <= 100; i++) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                currentCount = i;
                Log.d(TAG, "Bound count: " + currentCount);
                SystemClock.sleep(ServiceDemoContract.COUNT_DELAY_MS);
            }
            ServiceDemoContract.broadcastStatus(this, "Bound Service reached 100.");
        });
    }
}
