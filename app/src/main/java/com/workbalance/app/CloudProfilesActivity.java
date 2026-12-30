package com.workbalance.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * Cloud profiles stored in Firestore (Labs 10 and 12): create, read with a live snapshot listener,
 * update, and delete behind an AlertDialog. Search filters the list and the sort spinner runs a
 * Firestore orderBy query.
 */
public final class CloudProfilesActivity extends SubScreen {
    private static final String[] SORTS = {"Name A to Z", "Name Z to A", "Department"};

    private CloudProfileAdapter adapter;
    private ListenerRegistration registration;
    private TextView empty;
    private String owner = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_cloud_profiles);
        header("Cloud profiles");
        String email = getIntent().getStringExtra(MainActivity.EXTRA_EMAIL);
        owner = email == null ? "" : email;
        empty = findViewById(R.id.cloud_empty);
        adapter = new CloudProfileAdapter(this::form, this::askDelete, this::showEmpty);
        RecyclerView list = findViewById(R.id.cloud_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        EditText search = findViewById(R.id.cloud_search);
        search.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

                    public void onTextChanged(CharSequence s, int a, int b, int c) {}

                    public void afterTextChanged(Editable s) {
                        adapter.filter(s.toString());
                    }
                });
        Spinner sort = findViewById(R.id.cloud_sort);
        sort.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, SORTS));
        sort.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onNothingSelected(AdapterView<?> parent) {}

                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        listen(position);
                    }
                });
        findViewById(R.id.cloud_add).setOnClickListener(v -> form(null));
        if (!Cloud.ready(this)) {
            toast("Cloud sync is not configured. Add your google-services.json to use this screen.");
        }
    }

    private CollectionReference profiles() {
        return FirebaseFirestore.getInstance().collection("profiles");
    }

    /** Live query: the snapshot listener refreshes the list whenever the cloud data changes. */
    private void listen(int sortMode) {
        if (registration != null) registration.remove();
        registration = null;
        if (!Cloud.ready(this)) {
            showEmpty();
            return;
        }
        try {
            CollectionReference col = profiles();
            Query query =
                    sortMode == 1
                            ? col.orderBy("nameLower", Query.Direction.DESCENDING)
                            : sortMode == 2 ? col.orderBy("dept") : col.orderBy("nameLower");
            registration =
                    query.addSnapshotListener(
                            (snapshot, error) -> {
                                if (error != null) {
                                    toast("Could not load profiles: " + error.getMessage());
                                    return;
                                }
                                if (snapshot == null) return;
                                List<CloudProfile> found = new ArrayList<>();
                                for (DocumentSnapshot doc : snapshot.getDocuments())
                                    found.add(CloudProfile.from(doc));
                                adapter.replace(found);
                            });
        } catch (RuntimeException ex) {
            toast("Cloud profiles are unavailable right now.");
        }
    }

    private void showEmpty() {
        empty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    /** Add form when profile is null, otherwise an edit form pre-filled with the profile. */
    private void form(CloudProfile existing) {
        View view = getLayoutInflater().inflate(R.layout.dialog_cloud_profile, null);
        EditText name = view.findViewById(R.id.dp_name);
        EditText title = view.findViewById(R.id.dp_title);
        EditText dept = view.findViewById(R.id.dp_dept);
        EditText bio = view.findViewById(R.id.dp_bio);
        if (existing != null) {
            name.setText(existing.getName());
            title.setText(existing.getTitle());
            dept.setText(existing.getDept());
            bio.setText(existing.getBio());
        }
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(existing == null ? "Add profile" : "Edit profile")
                        .setView(view)
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Save", null)
                        .create();
        dialog.setOnShowListener(
                d ->
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                                .setOnClickListener(
                                        v -> {
                                            if (!valid(name, title, dept)) return;
                                            CloudProfile p =
                                                    new CloudProfile(
                                                            existing == null ? "" : existing.getId(),
                                                            name.getText().toString().trim(),
                                                            title.getText().toString().trim(),
                                                            dept.getText().toString().trim(),
                                                            bio.getText().toString().trim());
                                            save(p, existing == null);
                                            dialog.dismiss();
                                        }));
        dialog.show();
    }

    private boolean valid(EditText name, EditText title, EditText dept) {
        boolean ok = true;
        if (name.getText().toString().trim().length() < 2) {
            name.setError("Enter the full name (at least 2 characters).");
            ok = false;
        }
        if (title.getText().toString().trim().isEmpty()) {
            title.setError("Enter the job title.");
            ok = false;
        }
        if (dept.getText().toString().trim().isEmpty()) {
            dept.setError("Enter the department.");
            ok = false;
        }
        return ok;
    }

    private void save(CloudProfile p, boolean create) {
        if (!Cloud.ready(this)) {
            toast("Cloud sync is not configured. Profile not saved.");
            return;
        }
        try {
            if (create) {
                profiles()
                        .add(p.toMap(owner))
                        .addOnSuccessListener(r -> toast("Profile created."))
                        .addOnFailureListener(e -> toast("Could not create profile: " + e.getMessage()));
            } else {
                profiles()
                        .document(p.getId())
                        .set(p.toMap(owner))
                        .addOnSuccessListener(r -> toast("Profile updated."))
                        .addOnFailureListener(e -> toast("Could not update profile: " + e.getMessage()));
            }
        } catch (RuntimeException ex) {
            toast("Could not reach the cloud database.");
        }
    }

    private void askDelete(CloudProfile p) {
        confirm(
                "Delete " + p.getName() + "?",
                "This removes the profile from the cloud. This cannot be undone.",
                "Delete",
                () -> {
                    try {
                        profiles()
                                .document(p.getId())
                                .delete()
                                .addOnSuccessListener(r -> toast("Profile deleted."))
                                .addOnFailureListener(e -> toast("Could not delete profile: " + e.getMessage()));
                    } catch (RuntimeException ex) {
                        toast("Could not reach the cloud database.");
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (registration != null) registration.remove();
        super.onDestroy();
    }
}
