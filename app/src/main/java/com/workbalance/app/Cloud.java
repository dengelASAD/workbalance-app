package com.workbalance.app;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/**
 * Firebase helpers (Labs 9 to 12). The local SQLite account stays the gatekeeper, so the app keeps
 * working offline. Firebase Authentication mirrors each signed-in account and the profile is kept
 * in Firestore; sign-in and sign-out events go to the Realtime Database activity log.
 */
final class Cloud {
    interface Result {
        void done(boolean ok, String message);
    }

    /** Set to false in unit tests so no network call is attempted. */
    static boolean enabled = true;

    private Cloud() {}

    static boolean ready(Context context) {
        if (!enabled) return false;
        try {
            return !FirebaseApp.getApps(context).isEmpty();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Auth-state check used on app start. */
    static boolean signedIn(Context context) {
        if (!ready(context)) return false;
        try {
            return FirebaseAuth.getInstance().getCurrentUser() != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Signs in with Firebase Authentication. Accounts that HR created locally are registered in
     * Firebase automatically the first time they sign in, so no separate sign-up screen is needed.
     */
    static void signIn(
            Context context,
            String email,
            String password,
            String name,
            String role,
            String dept,
            Result result) {
        if (!ready(context)) {
            result.done(false, "Cloud sync is not configured. Working offline.");
            return;
        }
        try {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(
                            r -> {
                                saveProfile(auth.getCurrentUser(), name, email, role, dept);
                                logActivity(context, email, "sign_in");
                                result.done(true, "Cloud sign-in successful.");
                            })
                    .addOnFailureListener(
                            e -> {
                                if (e instanceof FirebaseAuthInvalidUserException
                                        || e instanceof FirebaseAuthInvalidCredentialsException) {
                                    register(context, auth, email, password, name, role, dept, result);
                                } else {
                                    result.done(false, "Cloud sign-in failed: " + e.getMessage());
                                }
                            });
        } catch (RuntimeException e) {
            result.done(false, "Cloud sync unavailable. Working offline.");
        }
    }

    private static void register(
            Context context,
            FirebaseAuth auth,
            String email,
            String password,
            String name,
            String role,
            String dept,
            Result result) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(
                        r -> {
                            saveProfile(auth.getCurrentUser(), name, email, role, dept);
                            logActivity(context, email, "registered");
                            result.done(true, "Cloud account created.");
                        })
                .addOnFailureListener(
                        e ->
                                result.done(
                                        false,
                                        e instanceof FirebaseAuthUserCollisionException
                                                ? "The cloud password differs from the local one."
                                                : "Cloud registration failed: " + e.getMessage()));
    }

    /** Stores the signed-in user's profile in Firestore: users/{uid}. */
    private static void saveProfile(
            FirebaseUser user, String name, String email, String role, String dept) {
        if (user == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("email", email);
        data.put("role", role);
        data.put("dept", dept);
        data.put("lastLogin", FieldValue.serverTimestamp());
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .set(data, SetOptions.merge());
    }

    /** Appends an entry to the Realtime Database activity log. */
    static void logActivity(Context context, String email, String event) {
        if (!ready(context)) return;
        try {
            Map<String, Object> entry = new HashMap<>();
            entry.put("user", email);
            entry.put("event", event);
            entry.put("time", ServerValue.TIMESTAMP);
            FirebaseDatabase.getInstance().getReference("activity_log").push().setValue(entry);
        } catch (RuntimeException ignored) {
            // The activity log is best effort.
        }
    }

    static void signOut(Context context) {
        if (!ready(context)) return;
        try {
            FirebaseAuth.getInstance().signOut();
        } catch (RuntimeException ignored) {
            // Nothing to sign out of.
        }
    }
}
