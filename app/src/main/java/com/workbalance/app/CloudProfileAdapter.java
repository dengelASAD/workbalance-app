package com.workbalance.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** RecyclerView adapter for Firestore profiles with a built-in search filter. */
final class CloudProfileAdapter extends RecyclerView.Adapter<CloudProfileAdapter.Holder> {
    private final List<CloudProfile> all = new ArrayList<>();
    private final List<CloudProfile> visible = new ArrayList<>();
    private final Consumer<CloudProfile> onEdit, onDelete;
    private final Runnable onChange;
    private String query = "";

    CloudProfileAdapter(Consumer<CloudProfile> onEdit, Consumer<CloudProfile> onDelete, Runnable onChange) {
        this.onEdit = onEdit;
        this.onDelete = onDelete;
        this.onChange = onChange;
    }

    void replace(List<CloudProfile> profiles) {
        all.clear();
        all.addAll(profiles);
        filter(query);
    }

    void filter(String text) {
        query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for (CloudProfile p : all) {
            String haystack = p.getName() + " " + p.getTitle() + " " + p.getDept();
            if (haystack.toLowerCase(Locale.ROOT).contains(query)) visible.add(p);
        }
        notifyDataSetChanged();
        onChange.run();
    }

    @Override
    public int getItemCount() {
        return visible.size();
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int type) {
        return new Holder(
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_cloud_profile, parent, false));
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        CloudProfile p = visible.get(position);
        holder.name.setText(p.getName());
        holder.meta.setText(p.getTitle() + " · " + p.getDept());
        holder.bio.setText(p.getBio());
        holder.bio.setVisibility(p.getBio().isEmpty() ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> onEdit.accept(p));
        holder.edit.setOnClickListener(v -> onEdit.accept(p));
        holder.delete.setOnClickListener(v -> onDelete.accept(p));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name, meta, bio;
        final View edit, delete;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.cp_name);
            meta = view.findViewById(R.id.cp_meta);
            bio = view.findViewById(R.id.cp_bio);
            edit = view.findViewById(R.id.cp_edit);
            delete = view.findViewById(R.id.cp_delete);
        }
    }
}
