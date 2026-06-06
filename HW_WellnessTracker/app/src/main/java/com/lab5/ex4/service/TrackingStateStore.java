package com.lab5.ex4.service;

import android.content.Context;
import android.content.SharedPreferences;

public final class TrackingStateStore {

    private static final String PREFERENCES_NAME = "fitness_tracker_service_state";
    private static final String KEY_IS_TRACKING = "key_is_tracking";

    private TrackingStateStore() {
    }

    public static boolean isTrackingServiceRunning(Context context) {
        return getPreferences(context).getBoolean(KEY_IS_TRACKING, false);
    }

    public static void setTrackingServiceRunning(Context context, boolean isRunning) {
        getPreferences(context).edit().putBoolean(KEY_IS_TRACKING, isRunning).apply();
    }

    private static SharedPreferences getPreferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
