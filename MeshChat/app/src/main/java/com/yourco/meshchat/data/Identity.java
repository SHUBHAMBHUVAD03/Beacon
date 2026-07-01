package com.yourco.meshchat.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;

/**
 * This device's identity in the mesh: a stable numeric id plus a display name.
 *
 * For the MVP the id is a random long saved in SharedPreferences. When you add
 * encryption (protocol/Crypto), derive the id from the device's public key instead,
 * and store the private key in the Android Keystore — never in plain preferences.
 */
public class Identity {

    private static final String PREFS = "identity";
    private static final String KEY_ID = "device_id";
    private static final String KEY_NAME = "nickname";

    public final long id;
    public String nickname;

    private final SharedPreferences prefs;

    private Identity(SharedPreferences prefs, long id, String nickname) {
        this.prefs = prefs;
        this.id = id;
        this.nickname = nickname;
    }

    public static Identity load(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long id = prefs.getLong(KEY_ID, 0L);
        if (id == 0L) {
            id = new SecureRandom().nextLong();
            prefs.edit().putLong(KEY_ID, id).apply();
        }
        String name = prefs.getString(KEY_NAME, "anon" + Math.abs(id % 10000));
        return new Identity(prefs, id, name);
    }

    public void setNickname(String name) {
        this.nickname = name;
        prefs.edit().putString(KEY_NAME, name).apply();
    }
}
