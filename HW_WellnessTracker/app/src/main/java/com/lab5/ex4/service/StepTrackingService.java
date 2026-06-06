package com.lab5.ex4.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.lab5.ex4.MainActivity;
import com.lab5.ex4.R;
import com.lab5.ex4.data.local.StepRecord;
import com.lab5.ex4.data.repository.StepRepository;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class StepTrackingService extends Service {

    private static final String TAG = "StepTrackingService";
    private static final String CHANNEL_ID = "fitness_tracking_channel";
    private static final int NOTIFICATION_ID = 4153;
    private static final long TRACKING_INTERVAL_SECONDS = 3L;
    private static final long NOTIFICATION_INTERVAL_SECONDS = 5L;
    private static final int MIN_STEP_INCREMENT = 20;
    private static final int MAX_STEP_INCREMENT = 50;
    private static final String ACTION_START = "com.lab5.ex4.action.START_TRACKING";
    private static final String ACTION_STOP = "com.lab5.ex4.action.STOP_TRACKING";
    private static final String EXTRA_BASELINE_STEPS = "extra_baseline_steps";
    private static final int STEPS_PER_POINT = 100;
    private static final double CALORIES_PER_STEP = 0.04d;

    private final IBinder binder = new StepTrackingBinder();
    private final Random random = new Random();
    private final NumberFormat wholeNumberFormat = NumberFormat.getIntegerInstance(Locale.getDefault());

    private ScheduledExecutorService scheduler;
    private StepRepository stepRepository;
    private NotificationManager notificationManager;
    private volatile int currentSteps;
    private volatile boolean hasCurrentSnapshot;

    public static Intent createStartIntent(Context context, int baselineSteps) {
        Intent intent = new Intent(context, StepTrackingService.class);
        intent.setAction(ACTION_START);
        intent.putExtra(EXTRA_BASELINE_STEPS, baselineSteps);
        return intent;
    }

    public static Intent createStopIntent(Context context) {
        Intent intent = new Intent(context, StepTrackingService.class);
        intent.setAction(ACTION_STOP);
        return intent;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        stepRepository = new StepRepository(getApplicationContext());
        notificationManager = getSystemService(NotificationManager.class);
        createNotificationChannel();
        loadLatestRecordedSteps();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            Log.d(TAG, "Stop action received. Ending background tracking.");
            TrackingStateStore.setTrackingServiceRunning(this, false);
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        int baselineSteps = intent != null ? intent.getIntExtra(EXTRA_BASELINE_STEPS, 0) : 0;
        startForeground(NOTIFICATION_ID, buildNotification(baselineSteps));
        TrackingStateStore.setTrackingServiceRunning(this, true);
        startTrackingLoop(baselineSteps);
        Log.d(TAG, "Foreground tracking service started with baseline steps=" + baselineSteps);
        return START_STICKY;
    }

    private void startTrackingLoop(int baselineSteps) {
        if (scheduler != null && !scheduler.isShutdown()) {
            Log.d(TAG, "Tracking loop already active. Ignoring duplicate start request.");
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.execute(() -> initializeCurrentSteps(baselineSteps));
        scheduler.scheduleAtFixedRate(
                this::generateAndStoreSteps,
                TRACKING_INTERVAL_SECONDS,
                TRACKING_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
        scheduler.scheduleAtFixedRate(
                this::refreshNotification,
                NOTIFICATION_INTERVAL_SECONDS,
                NOTIFICATION_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
    }

    private void initializeCurrentSteps(int baselineSteps) {
        StepRecord latestRecord = stepRepository.getLatestStepRecordSync();
        updateCurrentSnapshot(latestRecord != null ? latestRecord.getSteps() : baselineSteps);
        Log.d(TAG, "Service initialized at steps=" + currentSteps);
        updateNotification(currentSteps);
    }

    private void generateAndStoreSteps() {
        int increment = random.nextInt((MAX_STEP_INCREMENT - MIN_STEP_INCREMENT) + 1) + MIN_STEP_INCREMENT;
        currentSteps += increment;

        StepRecord savedRecord = stepRepository.saveStepRecordSync(currentSteps);
        Log.d(
                TAG,
                "Generated steps. added=" + increment
                        + ", total=" + savedRecord.getSteps()
                        + ", timestamp=" + savedRecord.getTimestamp()
        );
        updateCurrentSnapshot(savedRecord.getSteps());
    }

    private void refreshNotification() {
        Log.d(TAG, "Refreshing foreground notification. steps=" + currentSteps);
        updateNotification(currentSteps);
    }

    private void updateNotification(int totalSteps) {
        Notification notification = buildNotification(totalSteps);
        notificationManager.notify(NOTIFICATION_ID, notification);
    }

    private Notification buildNotification(int totalSteps) {
        Intent launchIntent = new Intent(this, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(getString(R.string.tracking_notification_title))
                .setContentText(
                        getString(
                                R.string.tracking_notification_steps_format,
                                wholeNumberFormat.format(totalSteps)
                        )
                )
                .setStyle(new NotificationCompat.InboxStyle()
                        .addLine(getString(R.string.tracking_notification_steps_format, wholeNumberFormat.format(totalSteps)))
                        .addLine(getString(R.string.tracking_notification_message)))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.tracking_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
        );
        notificationManager.createNotificationChannel(channel);
    }

    private void loadLatestRecordedSteps() {
        stepRepository.getLatestStepRecord(stepRecord -> {
            if (stepRecord == null || hasCurrentSnapshot) {
                return;
            }

            updateCurrentSnapshot(stepRecord.getSteps());
            Log.d(TAG, "Loaded latest step snapshot for binding. steps=" + currentSteps);
        });
    }

    private void updateCurrentSnapshot(int steps) {
        currentSteps = steps;
        hasCurrentSnapshot = true;
    }

    public int getCurrentSteps() {
        return currentSteps;
    }

    public int getCaloriesBurned() {
        return (int) Math.round(currentSteps * CALORIES_PER_STEP);
    }

    public int getPoints() {
        return currentSteps / STEPS_PER_POINT;
    }

    public boolean hasCurrentSnapshot() {
        return hasCurrentSnapshot;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "Client bound to step tracking service.");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.d(TAG, "Client unbound from step tracking service.");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        TrackingStateStore.setTrackingServiceRunning(this, false);
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        Log.d(TAG, "Foreground tracking service destroyed.");
        super.onDestroy();
    }

    public class StepTrackingBinder extends Binder {

        public StepTrackingService getService() {
            return StepTrackingService.this;
        }
    }
}
