package com.yourco.meshchat.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.yourco.meshchat.R;

/**
 * Keeps the mesh running while the app is backgrounded. Android kills background BLE
 * quickly, so relaying must live inside a foreground service with an ongoing
 * notification.
 *
 * Wire your MeshRouter + BleMeshTransport lifecycle to onCreate()/onDestroy() here so
 * the mesh keeps relaying even when no screen is open.
 */
public class MeshService extends Service {

    private static final String CHANNEL_ID = "mesh";
    private static final int NOTIFICATION_ID = 1;

    public static void start(Context context) {
        context.startForegroundService(new Intent(context, MeshService.class));
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, MeshService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NOTIFICATION_ID, buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        // TODO: start the mesh here (transport.start()), sharing one router instance
        //       with the UI, e.g. via MeshChatApp.
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        // TODO: stop the mesh here (transport.stop()).
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.mesh_service_channel),
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.mesh_service_running))
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build();
    }
}
