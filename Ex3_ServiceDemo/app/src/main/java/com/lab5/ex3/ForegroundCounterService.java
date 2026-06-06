package com.lab5.ex3;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ForegroundCounterService extends Service {
    private static final String TAG = "ForegroundCounter";

    private ExecutorService executorService;
    private Future<?> counterTask;

    @Override
    public void onCreate() {
        super.onCreate();
        executorService = Executors.newSingleThreadExecutor();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (counterTask != null && !counterTask.isDone()) {
            ServiceDemoContract.broadcastStatus(this, "Foreground Service is already running.");
            return START_NOT_STICKY;
        }

        startForeground(
                ServiceDemoContract.FOREGROUND_NOTIFICATION_ID,
                buildNotification(0, true)
        );
        ServiceDemoContract.broadcastStatus(this, "Foreground Service started counting.");

        counterTask = executorService.submit(() -> {
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            for (int i = 1; i <= 100; i++) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                Log.d(TAG, "Foreground count: " + i);
                if (notificationManager != null) {
                    notificationManager.notify(
                            ServiceDemoContract.FOREGROUND_NOTIFICATION_ID,
                            buildNotification(i, true)
                    );
                }
                SystemClock.sleep(ServiceDemoContract.COUNT_DELAY_MS);
            }

            ServiceDemoContract.broadcastStatus(this, "Foreground Service completed counting to 100.");
            stopForeground(STOP_FOREGROUND_REMOVE);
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
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification buildNotification(int progress, boolean ongoing) {
        Intent launchIntent = new Intent(this, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, ServiceDemoContract.NOTIFICATION_CHANNEL_ID)
                .setContentTitle(getString(R.string.foreground_notification_title))
                .setContentText(ongoing
                        ? getString(R.string.foreground_notification_text, progress)
                        : getString(R.string.foreground_notification_done))
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentIntent(pendingIntent)
                .setOnlyAlertOnce(true)
                .setOngoing(ongoing);

        if (ongoing) {
            builder.setProgress(100, progress, false);
        }

        return builder.build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                ServiceDemoContract.NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription(getString(R.string.notification_channel_description));

        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }
}
