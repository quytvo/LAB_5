package com.lab5.ex3;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.lang.ref.WeakReference;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1001;

    private TextView statusTextView;
    private TextView resultTextView;
    private ExecutorService executorService;
    private Handler mainHandler;
    private BoundCounterService boundCounterService;
    private boolean isBound;
    private boolean shouldStartForegroundAfterPermission;
    private SumAsyncTask sumAsyncTask;

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String message = intent.getStringExtra(ServiceDemoContract.EXTRA_MESSAGE);
            if (message != null) {
                updateStatus(message);
            }
        }
    };

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            BoundCounterService.LocalBinder binder = (BoundCounterService.LocalBinder) service;
            boundCounterService = binder.getService();
            isBound = true;
            updateStatus(getString(R.string.bound_service_connected));
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
            boundCounterService = null;
            updateStatus(getString(R.string.bound_service_disconnected));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        statusTextView = findViewById(R.id.statusTextView);
        resultTextView = findViewById(R.id.resultTextView);
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(getMainLooper());

        findViewById(R.id.buttonStartBackgroundService).setOnClickListener(v -> startBackgroundService());
        findViewById(R.id.buttonStartForegroundService).setOnClickListener(v -> requestForegroundServiceStart());
        findViewById(R.id.buttonBindService).setOnClickListener(v -> bindCounterService());
        findViewById(R.id.buttonGetCurrentCount).setOnClickListener(v -> getCurrentCount());
        findViewById(R.id.buttonRunAsyncTask).setOnClickListener(v -> runAsyncTaskDemo());
        findViewById(R.id.buttonRunAsyncOperation).setOnClickListener(v -> runAsyncOperationDemo());
    }

    @Override
    protected void onStart() {
        super.onStart();

        IntentFilter filter = new IntentFilter(ServiceDemoContract.ACTION_SERVICE_STATUS);
        ContextCompat.registerReceiver(
                this,
                statusReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    @Override
    protected void onStop() {
        unregisterReceiver(statusReceiver);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (isBound) {
            unbindService(serviceConnection);
            isBound = false;
        }

        if (sumAsyncTask != null) {
            sumAsyncTask.cancel(true);
        }

        executorService.shutdownNow();
        super.onDestroy();
    }

    private void startBackgroundService() {
        Intent serviceIntent = new Intent(this, BackgroundCounterService.class);
        startService(serviceIntent);
        updateStatus(getString(R.string.background_service_requested));
    }

    private void requestForegroundServiceStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            shouldStartForegroundAfterPermission = true;
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST_CODE
            );
            updateStatus(getString(R.string.notification_permission_requested));
            return;
        }

        startForegroundCounterService();
    }

    private void startForegroundCounterService() {
        Intent serviceIntent = new Intent(this, ForegroundCounterService.class);
        ContextCompat.startForegroundService(this, serviceIntent);
        updateStatus(getString(R.string.foreground_service_requested));
    }

    private void bindCounterService() {
        if (isBound) {
            updateStatus(getString(R.string.bound_service_already_connected));
            return;
        }

        Intent serviceIntent = new Intent(this, BoundCounterService.class);
        boolean didBind = bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        updateStatus(didBind
                ? getString(R.string.bound_service_binding)
                : getString(R.string.bound_service_binding_failed));
    }

    private void getCurrentCount() {
        if (!isBound || boundCounterService == null) {
            updateStatus(getString(R.string.bound_service_not_connected));
            updateResult(getString(R.string.bound_service_not_connected));
            return;
        }

        int currentCount = boundCounterService.getCurrentCount();
        updateResult(getString(R.string.current_count_result, currentCount));
    }

    private void runAsyncTaskDemo() {
        if (sumAsyncTask != null) {
            updateStatus(getString(R.string.async_task_already_running));
            return;
        }

        sumAsyncTask = new SumAsyncTask(this);
        sumAsyncTask.execute();
    }

    private void runAsyncOperationDemo() {
        updateStatus(getString(R.string.async_operation_started));
        updateResult(getString(R.string.async_operation_running));

        executorService.execute(() -> {
            SystemClock.sleep(3000);
            int randomNumber = new Random().nextInt(1000);
            mainHandler.post(() -> updateResult(getString(R.string.async_operation_result, randomNumber)));
        });
    }

    private void updateStatus(String message) {
        statusTextView.setText(message);
    }

    private void updateResult(String message) {
        resultTextView.setText(message);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != NOTIFICATION_PERMISSION_REQUEST_CODE) {
            return;
        }

        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (granted && shouldStartForegroundAfterPermission) {
            startForegroundCounterService();
        } else {
            updateStatus(getString(R.string.notification_permission_denied));
        }
        shouldStartForegroundAfterPermission = false;
    }

    @SuppressWarnings("deprecation")
    private static final class SumAsyncTask extends android.os.AsyncTask<Void, Integer, Integer> {
        private final WeakReference<MainActivity> activityRef;

        private SumAsyncTask(MainActivity activity) {
            activityRef = new WeakReference<>(activity);
        }

        @Override
        protected void onPreExecute() {
            MainActivity activity = activityRef.get();
            if (activity != null) {
                activity.updateStatus(activity.getString(R.string.async_task_started));
                activity.updateResult(activity.getString(R.string.async_task_running));
            }
        }

        @Override
        protected Integer doInBackground(Void... voids) {
            int sum = 0;
            for (int i = 1; i <= 100; i++) {
                if (isCancelled()) {
                    return null;
                }
                sum += i;
                if (i % 20 == 0) {
                    publishProgress(i);
                }
                SystemClock.sleep(20);
            }
            return sum;
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            MainActivity activity = activityRef.get();
            if (activity != null && values.length > 0) {
                activity.updateStatus(activity.getString(R.string.async_task_progress, values[0]));
            }
        }

        @Override
        protected void onPostExecute(Integer result) {
            MainActivity activity = activityRef.get();
            if (activity != null && result != null) {
                activity.updateStatus(activity.getString(R.string.async_task_completed));
                activity.updateResult(activity.getString(R.string.async_task_result, result));
                activity.sumAsyncTask = null;
            }
        }

        @Override
        protected void onCancelled() {
            MainActivity activity = activityRef.get();
            if (activity != null) {
                activity.updateStatus(activity.getString(R.string.async_task_cancelled));
                activity.sumAsyncTask = null;
            }
        }
    }
}
