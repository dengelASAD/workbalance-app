package com.workbalance.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class EmployeeAdapter extends RecyclerView.Adapter<EmployeeAdapter.Holder> {
    private final Coverage coverage;
    private final List<Row> people;
    private final List<Row> visible = new ArrayList<>();
    private final View emptyView;

    EmployeeAdapter(Coverage coverage, List<Row> people, View emptyView) {
        this.coverage = coverage;
        this.people = people;
        this.emptyView = emptyView;
        visible.addAll(people);
        updateEmpty();
    }

    /** Shows the empty-list message when no employee matches. */
    private void updateEmpty() {
        if (emptyView != null) emptyView.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    void filter(String query) {
        String key = query.trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for (Row e : people) {
            String text = e.s("name") + " " + e.s("title") + " " + e.s("detail");
            if (text.toLowerCase(Locale.ROOT).contains(key)) visible.add(e);
        }
        notifyDataSetChanged();
        updateEmpty();
    }

    @Override
    public int getItemCount() {
        return visible.size();
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int type) {
        View item =
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.employee_row, parent, false);
        return new Holder(item);
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        Row person = visible.get(position);
        holder.name.setText(person.s("name") + " · " + person.s("title"));
        holder.detail.setText(person.s("detail"));
        Images.avatar(holder.avatar, person.s("name"));
        holder.card.setOnClickListener(v -> coverage.ui.openDetail(person));
        holder.edit.setOnClickListener(v -> coverage.ui.navigate(() -> coverage.profile(person)));
        holder.status.setOnClickListener(v -> coverage.ui.navigate(() -> coverage.status(person)));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name, detail;
        final ImageView avatar;
        final View card, edit, status;

        Holder(View view) {
            super(view);
            card = view.findViewById(R.id.employee_card);
            avatar = view.findViewById(R.id.avatar);
            name = view.findViewById(R.id.heading);
            detail = view.findViewById(R.id.details);
            edit = view.findViewById(R.id.edit_employee);
            status = view.findViewById(R.id.change_status);
        }
    }
}
