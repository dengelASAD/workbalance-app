package com.workbalance.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Feedback screen on the Firebase Realtime Database (Lab 9): send feedback and watch it arrive live. */
public final class FeedbackActivity extends SubScreen {
    private DatabaseReference feedback;
    private Query recent;
    private ValueEventListener listener;
    private String email = "", role = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_feedback);
        header("Feedback");
        String e = getIntent().getStringExtra(MainActivity.EXTRA_EMAIL);
        String r = getIntent().getStringExtra(MainActivity.EXTRA_ROLE);
        email = e == null ? "" : e;
        role = r == null ? "" : r;
        EditText message = findViewById(R.id.feedback_message);
        RatingBar rating = findViewById(R.id.feedback_rating);
        findViewById(R.id.feedback_send).setOnClickListener(v -> send(message, rating));
        if (!Cloud.ready(this)) {
            toast("Cloud sync is not configured. Add your google-services.json to send feedback.");
            return;
        }
        try {
            feedback = FirebaseDatabase.getInstance().getReference("feedback");
            listener =
                    new ValueEventListener() {
                        @Override
                        public void onDataChange(DataSnapshot snapshot) {
                            show(snapshot);
                        }

                        @Override
                        public void onCancelled(DatabaseError error) {
                            toast("Could not load feedback: " + error.getMessage());
                        }
                    };
            recent = feedback.orderByChild("time").limitToLast(20);
            recent.addValueEventListener(listener);
        } catch (RuntimeException ex) {
            toast("Feedback is unavailable right now.");
        }
    }

    private void send(EditText message, RatingBar rating) {
        String text = message.getText().toString().trim();
        if (text.length() < 5) {
            message.setError("Write at least 5 characters.");
            toast("Please write a little more feedback.");
            return;
        }
        if (feedback == null) {
            toast("Cloud sync is not configured. Feedback not sent.");
            return;
        }
        Map<String, Object> entry = new HashMap<>();
        entry.put("user", email);
        entry.put("role", role);
        entry.put("rating", (int) rating.getRating());
        entry.put("message", text);
        entry.put("time", ServerValue.TIMESTAMP);
        feedback.push()
                .setValue(entry)
                .addOnSuccessListener(
                        x -> {
                            toast("Thank you! Your feedback was sent.");
                            message.setText("");
                        })
                .addOnFailureListener(x -> toast("Could not send feedback: " + x.getMessage()));
    }

    private void show(DataSnapshot snapshot) {
        LinearLayout list = findViewById(R.id.feedback_list);
        list.removeAllViews();
        List<DataSnapshot> items = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) items.add(child);
        Collections.reverse(items);
        findViewById(R.id.feedback_empty).setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        for (DataSnapshot item : items) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_feedback, list, false);
            Object stars = item.child("rating").getValue();
            Object who = item.child("user").getValue();
            Object text = item.child("message").getValue();
            ((TextView) row.findViewById(R.id.fb_head))
                    .setText((stars == null ? "–" : stars + " / 5") + " · " + (who == null ? "Anonymous" : who));
            ((TextView) row.findViewById(R.id.fb_body)).setText(text == null ? "" : String.valueOf(text));
            list.addView(row);
        }
    }

    @Override
    protected void onDestroy() {
        if (recent != null && listener != null) recent.removeEventListener(listener);
        super.onDestroy();
    }
}
