package com.lab5.ex4;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.lab5.ex4.achievement.AchievementBadge;
import com.lab5.ex4.achievement.AchievementTracker;
import com.lab5.ex4.data.repository.StepRepository;
import com.lab5.ex4.service.StepTrackingService;
import com.lab5.ex4.service.TrackingStateStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textview.MaterialTextView;

import java.lang.ref.WeakReference;
import java.text.NumberFormat;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1201;
    private static final String STATE_CURRENT_STEPS = "state_current_steps";
    private static final String STATE_IS_TRACKING = "state_is_tracking";
    private static final int GOAL_STEPS = 10000;
    private static final int DEFAULT_STEPS = 2150;
    private static final int STEPS_PER_POINT = 100;
    private static final double CALORIES_PER_STEP = 0.04d;
    private static final long UI_REFRESH_INTERVAL_MS = 750L;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final NumberFormat wholeNumberFormat = NumberFormat.getIntegerInstance(Locale.getDefault());
    private final ArrayDeque<AchievementBadge> achievementPopupQueue = new ArrayDeque<>();
    private final ServiceConnection trackingServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            StepTrackingService.StepTrackingBinder binder = (StepTrackingService.StepTrackingBinder) service;
            stepTrackingService = binder.getService();
            isServiceBound = true;
            refreshDashboardState();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isServiceBound = false;
            stepTrackingService = null;
        }
    };

    private ProgressBar questProgressBar;
    private MaterialTextView currentStepsValue;
    private MaterialTextView caloriesValue;
    private MaterialTextView pointsValue;
    private MaterialTextView progressMetaText;
    private MaterialTextView questStatusText;
    private MaterialTextView achievementSummaryText;
    private MaterialTextView beginnerBadgeStatusText;
    private MaterialTextView activeBadgeStatusText;
    private MaterialTextView championBadgeStatusText;
    private MaterialTextView achievementPopupTitleText;
    private MaterialTextView achievementPopupDetailText;
    private MaterialCardView beginnerBadgeCard;
    private MaterialCardView activeBadgeCard;
    private MaterialCardView championBadgeCard;
    private MaterialCardView achievementPopupCard;
    private MaterialButton startTrackingButton;
    private MaterialButton stopTrackingButton;
    private StepRepository stepRepository;
    private StepTrackingService stepTrackingService;
    private AchievementTracker achievementTracker;
    private StatsCalculationTask statsCalculationTask;

    private boolean isTracking = false;
    private boolean shouldStartTrackingAfterPermission = false;
    private boolean isAchievementPopupShowing = false;
    private boolean isActivityVisible = false;
    private boolean hasServiceBinding = false;
    private boolean isServiceBound = false;
    private int currentSteps = DEFAULT_STEPS;
    private int currentCaloriesBurned = calculateCalories(DEFAULT_STEPS);
    private int currentPoints = calculatePoints(DEFAULT_STEPS);
    private int lastCompletedCalculationSteps = Integer.MIN_VALUE;
    private int pendingCalculationSteps = Integer.MIN_VALUE;

    private final Runnable uiRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshDashboardState();
            uiHandler.postDelayed(this, UI_REFRESH_INTERVAL_MS);
        }
    };
    private final Runnable hideAchievementPopupRunnable = this::hideAchievementPopup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        bindViews();
        stepRepository = new StepRepository(getApplicationContext());
        achievementTracker = new AchievementTracker(getApplicationContext());
        isTracking = TrackingStateStore.isTrackingServiceRunning(this);

        if (savedInstanceState != null) {
            currentSteps = savedInstanceState.getInt(STATE_CURRENT_STEPS, DEFAULT_STEPS);
            isTracking = savedInstanceState.getBoolean(STATE_IS_TRACKING, false);
        } else {
            loadLatestRecordedSteps();
        }

        startTrackingButton.setOnClickListener(view -> startTracking());
        stopTrackingButton.setOnClickListener(view -> stopTracking());

        requestStatsCalculation(currentSteps);
        applyAchievementState(achievementTracker.getAchievementStates(currentSteps).getBadges());
        renderDashboard();
    }

    private void bindViews() {
        questProgressBar = findViewById(R.id.questProgressBar);
        currentStepsValue = findViewById(R.id.currentStepsValue);
        caloriesValue = findViewById(R.id.caloriesValue);
        pointsValue = findViewById(R.id.pointsValue);
        progressMetaText = findViewById(R.id.progressMetaText);
        questStatusText = findViewById(R.id.questStatusText);
        achievementSummaryText = findViewById(R.id.achievementSummaryText);
        beginnerBadgeStatusText = findViewById(R.id.beginnerBadgeStatusText);
        activeBadgeStatusText = findViewById(R.id.activeBadgeStatusText);
        championBadgeStatusText = findViewById(R.id.championBadgeStatusText);
        achievementPopupTitleText = findViewById(R.id.achievementPopupTitleText);
        achievementPopupDetailText = findViewById(R.id.achievementPopupDetailText);
        beginnerBadgeCard = findViewById(R.id.beginnerBadgeCard);
        activeBadgeCard = findViewById(R.id.activeBadgeCard);
        championBadgeCard = findViewById(R.id.championBadgeCard);
        achievementPopupCard = findViewById(R.id.achievementPopupCard);
        startTrackingButton = findViewById(R.id.startTrackingButton);
        stopTrackingButton = findViewById(R.id.stopTrackingButton);
    }

    private void startTracking() {
        if (isTracking) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            shouldStartTrackingAfterPermission = true;
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST_CODE
            );
            return;
        }

        startTrackingInternal();
    }

    private void startTrackingInternal() {
        isTracking = true;
        TrackingStateStore.setTrackingServiceRunning(this, true);
        Intent trackingIntent = StepTrackingService.createStartIntent(this, currentSteps);
        ContextCompat.startForegroundService(this, trackingIntent);
        renderDashboard();
    }

    private void stopTracking() {
        if (!isTracking) {
            return;
        }

        isTracking = false;
        TrackingStateStore.setTrackingServiceRunning(this, false);
        startService(StepTrackingService.createStopIntent(this));
        renderDashboard();
    }

    private void refreshDashboardState() {
        boolean trackingState = TrackingStateStore.isTrackingServiceRunning(this);
        if (isTracking != trackingState) {
            isTracking = trackingState;
            renderDashboard();
        }

        if (isServiceBound && stepTrackingService != null && stepTrackingService.hasCurrentSnapshot()) {
            int latestSteps = stepTrackingService.getCurrentSteps();
            if (currentSteps != latestSteps) {
                currentSteps = latestSteps;
                requestStatsCalculation(currentSteps);
                renderDashboard();
            } else if (lastCompletedCalculationSteps != currentSteps && statsCalculationTask == null) {
                requestStatsCalculation(currentSteps);
            }
            return;
        }

        loadLatestRecordedSteps();
    }

    private void loadLatestRecordedSteps() {
        stepRepository.getLatestStepRecord(stepRecord -> {
            if (stepRecord == null) {
                return;
            }

            if (currentSteps != stepRecord.getSteps()) {
                currentSteps = stepRecord.getSteps();
                requestStatsCalculation(currentSteps);
                renderDashboard();
            } else if (lastCompletedCalculationSteps != currentSteps && statsCalculationTask == null) {
                requestStatsCalculation(currentSteps);
            }
        });
    }

    private void renderDashboard() {
        int visibleProgress = Math.min(currentSteps, GOAL_STEPS);

        String formattedSteps = wholeNumberFormat.format(currentSteps);
        String formattedGoal = wholeNumberFormat.format(GOAL_STEPS);

        currentStepsValue.setText(formattedSteps);
        caloriesValue.setText(getString(R.string.calories_value_format, wholeNumberFormat.format(currentCaloriesBurned)));
        pointsValue.setText(getString(R.string.points_value_format, wholeNumberFormat.format(currentPoints)));
        progressMetaText.setText(getString(R.string.progress_meta_format, formattedSteps, formattedGoal));
        questStatusText.setText(resolveQuestStatus());

        questProgressBar.setMax(GOAL_STEPS);
        questProgressBar.setProgress(visibleProgress, true);
        questProgressBar.setContentDescription(
                getString(R.string.progress_content_description, formattedSteps, formattedGoal)
        );

        startTrackingButton.setEnabled(!isTracking);
        stopTrackingButton.setEnabled(isTracking);
        applyAchievementState(achievementTracker.getAchievementStates(currentSteps).getBadges());
    }

    private String resolveQuestStatus() {
        if (isTracking && currentSteps < GOAL_STEPS) {
            return getString(R.string.status_active_goal_chasing);
        }

        if (isTracking) {
            return getString(R.string.status_active_bonus_mode);
        }

        if (currentSteps >= GOAL_STEPS) {
            return getString(R.string.status_paused_goal_complete);
        }

        return getString(R.string.status_paused_waiting);
    }

    private void requestStatsCalculation(int steps) {
        if (statsCalculationTask != null && pendingCalculationSteps == steps) {
            return;
        }

        if (statsCalculationTask == null && lastCompletedCalculationSteps == steps) {
            return;
        }

        if (statsCalculationTask != null) {
            statsCalculationTask.cancel(true);
        }

        pendingCalculationSteps = steps;
        statsCalculationTask = new StatsCalculationTask(this);
        statsCalculationTask.execute(steps);
    }

    private void onStatsCalculated(CalculationResult calculationResult) {
        statsCalculationTask = null;
        pendingCalculationSteps = Integer.MIN_VALUE;

        if (calculationResult == null || calculationResult.steps != currentSteps) {
            return;
        }

        currentCaloriesBurned = calculationResult.caloriesBurned;
        currentPoints = calculationResult.points;
        lastCompletedCalculationSteps = calculationResult.steps;
        processAchievementEvaluation(achievementTracker.evaluateAchievements(calculationResult.steps));
        renderDashboard();
    }

    private void processAchievementEvaluation(AchievementTracker.AchievementEvaluation evaluation) {
        applyAchievementState(evaluation.getBadges());

        for (AchievementBadge badge : evaluation.getNewlyUnlockedBadges()) {
            achievementPopupQueue.addLast(badge);
            animateBadgeUnlock(badge);
        }

        showNextAchievementPopupIfPossible();
    }

    private void applyAchievementState(List<AchievementBadge> badges) {
        int unlockedCount = 0;

        for (AchievementBadge badge : badges) {
            if (badge.isUnlocked()) {
                unlockedCount++;
            }
            applyBadgeState(badge);
        }

        achievementSummaryText.setText(getString(R.string.achievements_summary_format, unlockedCount));
    }

    private void applyBadgeState(AchievementBadge badge) {
        MaterialCardView badgeCard = getBadgeCard(badge.getType());
        MaterialTextView statusText = getBadgeStatusText(badge.getType());

        if (badgeCard == null || statusText == null) {
            return;
        }

        if (badge.isUnlocked()) {
            badgeCard.setCardBackgroundColor(ContextCompat.getColor(this, badge.getSurfaceColorResId()));
            badgeCard.setStrokeColor(ContextCompat.getColor(this, badge.getStrokeColorResId()));
            badgeCard.setAlpha(1f);
            statusText.setText(R.string.achievement_status_unlocked);
            statusText.setTextColor(ContextCompat.getColor(this, R.color.questInk));
        } else {
            badgeCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.questBadgeLocked));
            badgeCard.setStrokeColor(ContextCompat.getColor(this, R.color.questBadgeLockedStroke));
            badgeCard.setAlpha(0.72f);
            statusText.setText(R.string.achievement_status_locked);
            statusText.setTextColor(ContextCompat.getColor(this, R.color.questInkSoft));
        }
    }

    private void animateBadgeUnlock(AchievementBadge badge) {
        MaterialCardView badgeCard = getBadgeCard(badge.getType());
        if (badgeCard == null) {
            return;
        }

        badgeCard.animate().cancel();
        badgeCard.setScaleX(1f);
        badgeCard.setScaleY(1f);
        badgeCard.animate()
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(180L)
                .withEndAction(() -> badgeCard.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(180L)
                        .start())
                .start();
    }

    private void showNextAchievementPopupIfPossible() {
        if (!isActivityVisible || isAchievementPopupShowing || achievementPopupQueue.isEmpty()) {
            return;
        }

        AchievementBadge badge = achievementPopupQueue.removeFirst();
        isAchievementPopupShowing = true;

        achievementPopupTitleText.setText(badge.getNameResId());
        achievementPopupDetailText.setText(
                getString(
                        R.string.achievement_popup_detail_format,
                        wholeNumberFormat.format(badge.getGoalSteps())
                )
        );
        achievementPopupCard.setCardBackgroundColor(ContextCompat.getColor(this, badge.getSurfaceColorResId()));
        achievementPopupCard.setStrokeColor(ContextCompat.getColor(this, badge.getStrokeColorResId()));
        achievementPopupCard.animate().cancel();
        achievementPopupCard.setVisibility(View.VISIBLE);
        achievementPopupCard.setAlpha(0f);
        achievementPopupCard.setScaleX(0.92f);
        achievementPopupCard.setScaleY(0.92f);
        achievementPopupCard.setTranslationY(-32f);
        achievementPopupCard.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(260L)
                .start();

        uiHandler.removeCallbacks(hideAchievementPopupRunnable);
        uiHandler.postDelayed(hideAchievementPopupRunnable, 2300L);
    }

    private void hideAchievementPopup() {
        if (!isAchievementPopupShowing) {
            return;
        }

        achievementPopupCard.animate().cancel();
        achievementPopupCard.animate()
                .alpha(0f)
                .scaleX(0.92f)
                .scaleY(0.92f)
                .translationY(-32f)
                .setDuration(220L)
                .withEndAction(() -> {
                    achievementPopupCard.setVisibility(View.GONE);
                    isAchievementPopupShowing = false;
                    showNextAchievementPopupIfPossible();
                })
                .start();
    }

    private MaterialCardView getBadgeCard(AchievementBadge.Type type) {
        switch (type) {
            case BEGINNER:
                return beginnerBadgeCard;
            case ACTIVE:
                return activeBadgeCard;
            case CHAMPION:
                return championBadgeCard;
            default:
                return null;
        }
    }

    private MaterialTextView getBadgeStatusText(AchievementBadge.Type type) {
        switch (type) {
            case BEGINNER:
                return beginnerBadgeStatusText;
            case ACTIVE:
                return activeBadgeStatusText;
            case CHAMPION:
                return championBadgeStatusText;
            default:
                return null;
        }
    }

    private static int calculateCalories(int steps) {
        return (int) Math.round(steps * CALORIES_PER_STEP);
    }

    private static int calculatePoints(int steps) {
        return steps / STEPS_PER_POINT;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_CURRENT_STEPS, currentSteps);
        outState.putBoolean(STATE_IS_TRACKING, isTracking);
    }

    @Override
    protected void onStart() {
        super.onStart();
        isActivityVisible = true;
        hasServiceBinding = bindService(
                new Intent(this, StepTrackingService.class),
                trackingServiceConnection,
                BIND_AUTO_CREATE
        );
        refreshDashboardState();
        uiHandler.removeCallbacks(uiRefreshRunnable);
        uiHandler.post(uiRefreshRunnable);
        showNextAchievementPopupIfPossible();
    }

    @Override
    protected void onStop() {
        isActivityVisible = false;
        uiHandler.removeCallbacks(uiRefreshRunnable);
        uiHandler.removeCallbacks(hideAchievementPopupRunnable);
        achievementPopupCard.animate().cancel();
        achievementPopupCard.setVisibility(View.GONE);
        achievementPopupCard.setAlpha(0f);
        isAchievementPopupShowing = false;
        if (hasServiceBinding) {
            unbindService(trackingServiceConnection);
            hasServiceBinding = false;
            isServiceBound = false;
            stepTrackingService = null;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(uiRefreshRunnable);
        uiHandler.removeCallbacks(hideAchievementPopupRunnable);
        if (statsCalculationTask != null) {
            statsCalculationTask.cancel(true);
            statsCalculationTask = null;
        }
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != NOTIFICATION_PERMISSION_REQUEST_CODE) {
            return;
        }

        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (granted && shouldStartTrackingAfterPermission) {
            startTrackingInternal();
        }
        shouldStartTrackingAfterPermission = false;
    }

    private static final class CalculationResult {

        private final int steps;
        private final int caloriesBurned;
        private final int points;

        private CalculationResult(int steps, int caloriesBurned, int points) {
            this.steps = steps;
            this.caloriesBurned = caloriesBurned;
            this.points = points;
        }
    }

    @SuppressWarnings("deprecation")
    private static final class StatsCalculationTask extends AsyncTask<Integer, Void, CalculationResult> {

        private final WeakReference<MainActivity> activityReference;

        private StatsCalculationTask(MainActivity activity) {
            activityReference = new WeakReference<>(activity);
        }

        @Override
        protected CalculationResult doInBackground(Integer... values) {
            if (values == null || values.length == 0 || isCancelled()) {
                return null;
            }

            int steps = values[0];
            int caloriesBurned = calculateCalories(steps);
            int points = calculatePoints(steps);
            return new CalculationResult(steps, caloriesBurned, points);
        }

        @Override
        protected void onPostExecute(CalculationResult calculationResult) {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }

            activity.onStatsCalculated(calculationResult);
        }

        @Override
        protected void onCancelled() {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.statsCalculationTask != this) {
                return;
            }

            activity.statsCalculationTask = null;
            activity.pendingCalculationSteps = Integer.MIN_VALUE;
        }
    }
}
