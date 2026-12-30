package com.workbalance.app;

import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;

/** Loads online images with Glide (Lab 4). Local vector drawables are the placeholder and fallback. */
final class Images {
    static boolean enabled = true;

    private Images() {}

    static void avatar(ImageView view, String name) {
        view.setImageResource(R.drawable.ic_person);
        if (!enabled || name == null || name.trim().isEmpty()) return;
        String url =
                "https://ui-avatars.com/api/?size=256&background=087E85&color=ffffff&name="
                        + Uri.encode(name.trim());
        try {
            Glide.with(view)
                    .load(url)
                    .placeholder(R.drawable.ic_person)
                    .error(R.drawable.ic_person)
                    .circleCrop()
                    .into(view);
        } catch (RuntimeException ignored) {
            // The local drawable stays in place if Glide cannot start.
        }
    }
}
