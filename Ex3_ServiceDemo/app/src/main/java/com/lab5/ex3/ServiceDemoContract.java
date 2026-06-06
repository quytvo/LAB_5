package com.lab5.ex3;

import android.content.Context;
import android.content.Intent;

public final class ServiceDemoContract {
    public static final String ACTION_SERVICE_STATUS = "com.lab5.ex3.action.SERVICE_STATUS";
    public static final String EXTRA_MESSAGE = "com.lab5.ex3.extra.MESSAGE";
    public static final String NOTIFICATION_CHANNEL_ID = "counter_service_channel";
    public static final int FOREGROUND_NOTIFICATION_ID = 1001;
    public static final long COUNT_DELAY_MS = 100L;

    private ServiceDemoContract() {
    }

    public static void broadcastStatus(Context context, String message) {
        Intent intent = new Intent(ACTION_SERVICE_STATUS);
        intent.setPackage(context.getPackageName());
        intent.putExtra(EXTRA_MESSAGE, message);
        context.sendBroadcast(intent);
    }
}
