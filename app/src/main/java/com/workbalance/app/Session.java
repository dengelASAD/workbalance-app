package com.workbalance.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Login session and user settings kept in SharedPreferences (Lab 8). */
final class Session {
    private static final String FILE = "settings";
    private final SharedPreferences prefs;

    Session(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    boolean staySignedIn() {
        return prefs.getBoolean("stay_signed_in", true);
    }

    void setStaySignedIn(boolean value) {
        prefs.edit().putBoolean("stay_signed_in", value).apply();
        if (!value) clear();
    }

    boolean confirmSignOut() {
        return prefs.getBoolean("confirm_sign_out", true);
    }

    void setConfirmSignOut(boolean value) {
        prefs.edit().putBoolean("confirm_sign_out", value).apply();
    }

    void save(String role, String email) {
        if (!staySignedIn()) return;
        prefs.edit().putString("session_role", role).putString("session_email", email).apply();
    }

    String role() {
        return prefs.getString("session_role", "");
    }

    String email() {
        return prefs.getString("session_email", "");
    }

    void clear() {
        prefs.edit().remove("session_role").remove("session_email").apply();
    }
}
