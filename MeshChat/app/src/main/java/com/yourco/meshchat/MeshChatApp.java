package com.yourco.meshchat;

import android.app.Application;

import com.yourco.meshchat.data.AppDatabase;
import com.yourco.meshchat.data.Identity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application entry point. Initializes the local database and this device's identity,
 * and holds a background executor for database work. At this size a simple manual
 * holder is cleaner than a DI framework like Hilt.
 */
public class MeshChatApp extends Application {

    private static MeshChatApp instance;
    private AppDatabase database;
    private Identity identity;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        database = AppDatabase.get(this);
        identity = Identity.load(this);
    }

    public static MeshChatApp get() { return instance; }
    public AppDatabase database() { return database; }
    public Identity identity() { return identity; }
    public ExecutorService io() { return io; }
}
