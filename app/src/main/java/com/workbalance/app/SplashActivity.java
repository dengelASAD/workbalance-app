package com.workbalance.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.app.AppCompatActivity;

/** Animated splash screen (Lab 5). Checks the saved session and Firebase auth state, then opens the app. */
public final class SplashActivity extends AppCompatActivity {
    private static final long DELAY_MS = 2200;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_splash);
        View logo = findViewById(R.id.splash_logo);
        View name = findViewById(R.id.splash_name);
        View tag = findViewById(R.id.splash_tag);
        logo.setScaleX(0.4f);
        logo.setScaleY(0.4f);
        logo.setAlpha(0f);
        name.setAlpha(0f);
        tag.setAlpha(0f);
        logo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(900)
                .setInterpolator(new OvershootInterpolator())
                .start();
        name.animate().alpha(1f).setStartDelay(500).setDuration(700).start();
        tag.animate().alpha(1f).setStartDelay(900).setDuration(700).start();
        handler.postDelayed(this::next, DELAY_MS);
    }

    private void next() {
        if (isFinishing() || isDestroyed()) return;
        Session session = new Session(this);
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_SOURCE, "splash");
        intent.putExtra(MainActivity.EXTRA_AUTH, Cloud.signedIn(this) ? "signed-in" : "signed-out");
        intent.putExtra(MainActivity.EXTRA_ROLE, session.role());
        intent.putExtra(MainActivity.EXTRA_EMAIL, session.email());
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
