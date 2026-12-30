package com.workbalance.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import java.util.Map;

/**
 * Detail screen for one employee (Labs 5 and 8). The record arrives through Intent extras, Edit hands
 * control back to the main screen, and Delete removes the SQLite record after an AlertDialog.
 */
public final class EmployeeDetailActivity extends SubScreen {
    static final String ACTION = "action";
    static final String ACTION_EDIT = "edit";
    static final String ACTION_DELETED = "deleted";

    private int id;
    private String name = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_employee_detail);
        header("Employee details");
        Intent in = getIntent();
        id = in.getIntExtra("id", 0);
        name = text(in.getStringExtra("name"));
        String dept = text(in.getStringExtra("dept"));
        String email = text(in.getStringExtra("email"));
        ((TextView) findViewById(R.id.detail_name)).setText(name);
        ((TextView) findViewById(R.id.detail_title)).setText(text(in.getStringExtra("title")) + " · " + dept);
        ((TextView) findViewById(R.id.detail_status)).setText(text(in.getStringExtra("status")));
        Images.avatar(findViewById(R.id.detail_avatar), name);
        StringBuilder body = new StringBuilder();
        body.append("Department: ").append(dept).append('\n');
        body.append("Skills: ").append(text(in.getStringExtra("skills"))).append('\n');
        body.append("Weekly capacity: ").append(in.getIntExtra("capacity", 0)).append(" h\n");
        body.append("Sign-in: ").append(email.isEmpty() ? "No account" : email).append("\n\n");
        body.append(text(in.getStringExtra("workload")));
        String history = text(in.getStringExtra("history"));
        if (!history.isEmpty()) body.append("\n\nRecent status changes\n").append(history);
        String team = headcount(dept);
        if (!team.isEmpty()) body.append("\n\n").append(team);
        ((TextView) findViewById(R.id.detail_body)).setText(body.toString());

        findViewById(R.id.detail_edit)
                .setOnClickListener(
                        v -> {
                            setResult(RESULT_OK, new Intent().putExtra(ACTION, ACTION_EDIT).putExtra("id", id));
                            finish();
                        });
        findViewById(R.id.detail_delete)
                .setOnClickListener(
                        v ->
                                confirm(
                                        "Delete " + name + "?",
                                        "This permanently removes the employee and their sign-in,"
                                                + " payroll and concern records.",
                                        "Delete",
                                        this::delete));
    }

    private String headcount(String dept) {
        Database database = new Database(this);
        try {
            database.getReadableDatabase();
            Map<String, Integer> counts = new EmployeeDao(database).headcount();
            Integer n = counts.get(dept);
            return n == null ? "" : n + " employees in " + dept;
        } catch (RuntimeException ex) {
            return "";
        } finally {
            database.close();
        }
    }

    private void delete() {
        if (id == getIntent().getIntExtra("self", -1)) {
            toast("You cannot delete your own employee record.");
            return;
        }
        Database database = new Database(this);
        try {
            database.getWritableDatabase();
            new EmployeeDao(database).delete(id);
        } catch (IllegalArgumentException ex) {
            toast(ex.getMessage());
            return;
        } catch (RuntimeException ex) {
            toast("Could not delete the employee. Please try again.");
            return;
        } finally {
            database.close();
        }
        toast(name + " was deleted.");
        setResult(RESULT_OK, new Intent().putExtra(ACTION, ACTION_DELETED));
        finish();
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
