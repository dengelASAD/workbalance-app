package com.workbalance.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Base fragment for every bottom-navigation destination (Lab 6). Each tab is its own Fragment that
 * hosts the screen builder; MainActivity fills the page once the view exists.
 */
public abstract class PageFragment extends Fragment {
    /** Menu id of the bottom-navigation item this fragment belongs to, or 0 before sign-in. */
    abstract int navId();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_page, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).pageReady(this);
    }
}
