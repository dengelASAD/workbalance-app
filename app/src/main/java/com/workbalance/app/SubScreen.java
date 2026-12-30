package com.workbalance.app;

import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Base class for the secondary screens that share the header bar. */
abstract class SubScreen extends AppCompatActivity {
    void header(String title) {
        ((TextView) findViewById(R.id.bar_title)).setText(title);
        findViewById(R.id.bar_back).setOnClickListener(v -> finish());
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    void confirm(String title, String message, String yes, Runnable action) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(yes, (dialog, which) -> action.run())
                .show();
    }
}
