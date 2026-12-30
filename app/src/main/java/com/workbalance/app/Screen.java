package com.workbalance.app;

import static com.workbalance.app.Dates.*;
import static com.workbalance.app.Planner.*;

import android.app.*;
import android.text.*;
import android.view.*;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.*;
import java.util.function.*;

abstract class Screen extends AppCompatActivity {
    Database db;
    Planner plan;
    Row account;
    String role = "", dept = "", recipient = "";
    int self;
    LinearLayout content, box;
    EditText searchInput;
    Runnable page;
    final Deque<Runnable> history = new ArrayDeque<>();

    abstract void home();

    void navigate(Runnable next) {
        if (page != null) history.push(page);
        page = next;
        next.run();
    }

    public void onBackPressed() {
        if (!history.isEmpty()) {
            page = history.pop();
            page.run();
        } else super.onBackPressed();
    }

    void show(String title) {
        RecyclerView list = findViewById(R.id.directory);
        list.setAdapter(null);
        findViewById(R.id.directory_header).setVisibility(View.GONE);
        findViewById(R.id.directory_empty).setVisibility(View.GONE);
        list.setVisibility(View.GONE);
        findViewById(R.id.scroll).setVisibility(View.VISIBLE);
        searchInput = null;
        content.removeAllViews();
        box = content;
        ((TextView) findViewById(R.id.title)).setText(title);
        findViewById(R.id.back).setVisibility(history.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.title).setVisibility(View.VISIBLE);
        ((MainActivity) this).syncNav(title, account != null);
        refreshBadge();
        ((ScrollView) findViewById(R.id.scroll)).scrollTo(0, 0);
    }

    /** Updates the notification bell. Called by every screen and again from onResume. */
    void refreshBadge() {
        Button inbox = findViewById(R.id.alerts);
        boolean signed = account != null && db != null;
        inbox.setVisibility(signed ? View.VISIBLE : View.GONE);
        if (signed) {
            int unread = (int) db.value("count(*) v FROM alerts WHERE recipient=? AND seen=0", recipient);
            inbox.setText(unread > 0 ? String.valueOf(unread) : "");
            inbox.setContentDescription("Notifications, " + unread + " unread");
        }
    }

    @SuppressWarnings("unchecked")
    <T extends View> T add(int layout) {
        View v = getLayoutInflater().inflate(layout, box, false);
        box.addView(v);
        return (T) v;
    }

    LinearLayout card(String title) {
        box = content;
        box = add(R.layout.card);
        ((TextView) box.findViewById(R.id.heading)).setText(title);
        return box;
    }

    TextView label(String text) {
        TextView v = add(R.layout.textview);
        v.setText(text);
        return v;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    void safe(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException ex) {
            toast(ex.getMessage());
        } catch (android.database.SQLException ex) {
            toast("Check for duplicate records or invalid values.");
        }
    }

    Button button(String title, Runnable action) {
        Button b = add(R.layout.button);
        b.setText(title);
        b.setOnClickListener(v -> safe(action));
        return b;
    }

    Button secondary(String title, Runnable action) {
        Button b = button(title, action);
        b.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(getColor(R.color.secondary_surface)));
        b.setTextColor(getColor(R.color.secondary_text));
        return b;
    }

    void commit(Runnable action, String msg) {
        db.transaction(action);
        toast(msg);
        history.clear();
        page = this::home;
        home();
    }

    void save(String title, Runnable action) {
        button(title, () -> commit(action, "Saved successfully"));
    }

    /** Saves in one transaction, shows a Toast and then opens the given screen. */
    void commitTo(Runnable action, String msg, Runnable next) {
        db.transaction(action);
        toast(msg);
        history.clear();
        page = next;
        next.run();
    }

    void saveTo(String title, String msg, Runnable next, Runnable action) {
        button(title, () -> commitTo(action, msg, next));
    }

    /** Confirmation dialog shown before any destructive action. */
    void confirm(String title, String message, String yes, Runnable action) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(yes, (dialog, which) -> safe(action))
                .show();
    }

    EditText field(String title, Object initial) {
        TextView l = label(title);
        EditText e = add(R.layout.edittext);
        e.setId(View.generateViewId());
        l.setLabelFor(e.getId());
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setText(String.valueOf(initial));
        return e;
    }

    EditText password(String title) {
        EditText e = field(title, "");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    EditText number(String title, Object val) {
        EditText e = field(title, val);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        return e;
    }

    EditText date(String title, String val) {
        EditText e = field(title, val);
        e.setFocusable(false);
        e.setOnClickListener(
                v -> {
                    Calendar c = calendar(str(e).isEmpty() ? today() : str(e));
                    new DatePickerDialog(
                                    this,
                                    (picker, y, m, d) ->
                                            e.setText(
                                                    String.format(
                                                            Locale.US,
                                                            "%04d-%02d-%02d",
                                                            y,
                                                            m + 1,
                                                            d)),
                                    c.get(Calendar.YEAR),
                                    c.get(Calendar.MONTH),
                                    c.get(Calendar.DAY_OF_MONTH))
                            .show();
                });
        return e;
    }

    CheckBox tick(String text, boolean selected) {
        CheckBox c = add(R.layout.checkbox);
        c.setText(text);
        c.setChecked(selected);
        return c;
    }

    void options(Spinner s, List<String> labels) {
        ArrayAdapter<String> a =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
        s.setAdapter(a);
    }

    Spinner pick(String title, String... labels) {
        label(title);
        Spinner s = add(R.layout.spinner);
        options(s, Arrays.asList(labels));
        return s;
    }

    void watch(Spinner s, IntConsumer action) {
        s.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onNothingSelected(AdapterView<?> a) {}

                    public void onItemSelected(AdapterView<?> a, View v, int i, long l) {
                        action.accept(i);
                    }
                });
    }

    void changed(EditText e, Runnable r) {
        e.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int st, int c, int n) {}

                    public void onTextChanged(CharSequence s, int st, int b, int c) {}

                    public void afterTextChanged(Editable e) {
                        r.run();
                    }
                });
    }

    static String sel(Spinner s) {
        return String.valueOf(s.getSelectedItem());
    }

    static String str(EditText e) {
        return e.getText().toString().trim();
    }

    static String need(EditText e) {
        try {
            return required(str(e));
        } catch (IllegalArgumentException ex) {
            e.setError("This field is required.");
            throw ex;
        }
    }

    /** Shows the message on the field itself and stops the save. */
    static void fail(EditText e, String message) {
        e.setError(message);
        throw new IllegalArgumentException(message);
    }

    static double decimal(EditText e) {
        double v;
        try {
            v = Double.parseDouble(str(e));
        } catch (NumberFormatException ex) {
            fail(e, "Enter a valid number.");
            return 0;
        }
        if (v < 0 || v > 1000000000) fail(e, "Value outside allowed range.");
        return v;
    }

    static int num(EditText e) {
        double x = decimal(e);
        if (x != (int) x) fail(e, "Enter whole numbers.");
        return (int) x;
    }

    static String fmt(double n) {
        return String.format(Locale.US, "%,.2f", n).replaceAll("\\.00$", "");
    }

    String name(int id) {
        return plan.employee(id).s("name");
    }

    String workload(Row e) {
        return fmt(plan.week(e))
                + " h this week · "
                + e.s("capacity")
                + " h regular limit · "
                + limit(e.n("capacity"))
                + " h coverage limit";
    }

    boolean is(String s) {
        return role.equals(s);
    }

    String[] names(List<Row> staff) {
        String[] values = new String[staff.size()];
        for (int i = 0; i < staff.size(); i++) {
            Row e = staff.get(i);
            values[i] = e.s("name") + " — " + e.s("title");
        }
        return values;
    }

    void search(String... states) {
        LinearLayout bar = card("Search");
        EditText input = field("Name, status or details", "");
        searchInput = input;
        List<String> options = new ArrayList<>();
        options.add("All statuses");
        Collections.addAll(options, states);
        Spinner status = states.length == 0 ? null : pick("Status", options.toArray(new String[0]));
        Runnable filter =
                () -> {
                    if (input != searchInput) return;
                    String key = str(input).toLowerCase(Locale.ROOT);
                    for (int i = content.indexOfChild(bar) + 1; i < content.getChildCount(); i++) {
                        View item = content.getChildAt(i);
                        boolean visible =
                                text(item).toLowerCase(Locale.ROOT).contains(key)
                                        && (status == null
                                                || status.getSelectedItemPosition() <= 0
                                                || sel(status).equals(item.getTag()));
                        item.setVisibility(visible ? View.VISIBLE : View.GONE);
                    }
                };
        changed(input, filter);
        if (status != null) watch(status, i -> filter.run());
    }

    String text(View v) {
        if (v instanceof TextView) return ((TextView) v).getText().toString();
        StringBuilder b = new StringBuilder();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) b.append(text(g.getChildAt(i))).append(" ");
        }
        return b.toString();
    }
}
