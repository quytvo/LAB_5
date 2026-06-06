package com.lab5.ex1;

import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.lang.ref.WeakReference;

public class MainActivity extends AppCompatActivity {
    private static final int MAX_COUNT = 10;

    private Button startButton;
    private ProgressBar progressBar;
    private TextView statusTextView;
    private CounterTask counterTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        startButton = findViewById(R.id.startButton);
        progressBar = findViewById(R.id.progressBar);
        statusTextView = findViewById(R.id.statusTextView);

        progressBar.setMax(MAX_COUNT);
        progressBar.setProgress(0);
        statusTextView.setText(R.string.status_idle);

        startButton.setOnClickListener(view -> {
            if (counterTask == null || counterTask.getStatus() == AsyncTask.Status.FINISHED) {
                counterTask = new CounterTask(this);
                counterTask.execute();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (counterTask != null && counterTask.getStatus() != AsyncTask.Status.FINISHED) {
            counterTask.cancel(true);
        }
        super.onDestroy();
    }

    private void showStartingState() {
        progressBar.setProgress(0);
        statusTextView.setText(R.string.status_starting);
        startButton.setEnabled(false);
    }

    private void showProgress(int progressValue) {
        progressBar.setProgress(progressValue);
        statusTextView.setText(getString(R.string.status_count_format, progressValue));
    }

    private void showFinishedState() {
        progressBar.setProgress(progressBar.getMax());
        statusTextView.setText(R.string.status_finished);
        startButton.setEnabled(true);
        counterTask = null;
    }

    private void showCancelledState() {
        startButton.setEnabled(true);
        counterTask = null;
    }

    @SuppressWarnings("deprecation")
    private static class CounterTask extends AsyncTask<Void, Integer, Void> {
        private final WeakReference<MainActivity> activityReference;

        CounterTask(MainActivity activity) {
            activityReference = new WeakReference<>(activity);
        }

        @Override
        protected void onPreExecute() {
            MainActivity activity = activityReference.get();
            if (activity != null && !activity.isFinishing()) {
                activity.showStartingState();
            }
        }

        @Override
        protected Void doInBackground(Void... unused) {
            for (int count = 1; count <= MAX_COUNT; count++) {
                if (isCancelled()) {
                    return null;
                }

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return null;
                }

                if (isCancelled()) {
                    return null;
                }

                publishProgress(count);
            }
            return null;
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            MainActivity activity = activityReference.get();
            if (activity != null && !activity.isFinishing() && !isCancelled() && values.length > 0) {
                activity.showProgress(values[0]);
            }
        }

        @Override
        protected void onPostExecute(Void unused) {
            MainActivity activity = activityReference.get();
            if (activity != null && !activity.isFinishing()) {
                activity.showFinishedState();
            }
        }

        @Override
        protected void onCancelled() {
            MainActivity activity = activityReference.get();
            if (activity != null && !activity.isFinishing()) {
                activity.showCancelledState();
            }
        }
    }
}
