package com.workbalance.app;

import static com.workbalance.app.Accounts.*;
import static com.workbalance.app.Dates.*;
import static com.workbalance.app.Planner.*;

import android.content.Intent;
import android.os.*;
import android.view.View;
import android.widget.*;

import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.*;
import java.util.*;

public final class MainActivity extends Screen {
    static final String EXTRA_SOURCE = "source";
    static final String EXTRA_AUTH = "auth_state";
    static final String EXTRA_ROLE = "role";
    static final String EXTRA_EMAIL = "email";
    private static final int REQUEST_DETAIL = 31;

    Coverage coverage;
    Duties duties;
    Finance finance;
    String export;
    private PageFragment current;
    private Runnable pending;
    private boolean listDirty;
    private Session session;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        session = new Session(this);
        if (state != null) export = state.getString("export");
        findViewById(R.id.back).setOnClickListener(v -> onBackPressed());
        findViewById(R.id.alerts).setOnClickListener(v -> {
            if (account != null && !"Notifications".equals(currentTitle())) navigate(this::inbox);
        });
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            onTab(item.getItemId());
            return true;
        });
        nav.setOnItemReselectedListener(item -> onTab(item.getItemId()));
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new LoginFragment())
                .commit();
        findViewById(R.id.fragment_container).post(this::openWorkspace);
    }

    Session session() {
        return session;
    }

    private String currentTitle() {
        TextView title = findViewById(R.id.title);
        return title == null ? "" : title.getText().toString();
    }

    /** Called by every fragment once its view exists; runs the screen that was waiting for it. */
    void pageReady(PageFragment fragment) {
        current = fragment;
        View root = fragment.requireView();
        content = root.findViewById(R.id.content);
        box = content;
        EditText search = root.findViewById(R.id.search_employee);
        changed(
                search,
                () -> {
                    androidx.recyclerview.widget.RecyclerView list = root.findViewById(R.id.directory);
                    if (list.getAdapter() instanceof EmployeeAdapter adapter) adapter.filter(str(search));
                });
        Runnable next = pending;
        pending = null;
        if (db == null) {
            show(getString(R.string.opening));
            label(getString(R.string.loading));
            return;
        }
        if (next != null) safe(next);
        else if (page != null) safe(page);
    }

    /** Shows a screen inside the fragment for the given tab, switching fragments when needed. */
    void switchTo(int navId, Runnable render) {
        if (current != null && current.isAdded() && current.getView() != null && current.navId() == navId) {
            render.run();
            return;
        }
        pending = render;
        Fragment next;
        if (navId == R.id.nav_home) next = new HomeFragment();
        else if (navId == R.id.nav_first) next = new PrimaryFragment();
        else if (navId == R.id.nav_second) next = new SecondaryFragment();
        else if (navId == R.id.nav_more) next = new MoreFragment();
        else next = new LoginFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, next).commit();
    }

    /** Runs now if a fragment view is showing, otherwise as soon as the first fragment is ready. */
    private void runOnPage(Runnable action) {
        if (content != null && current != null && current.isAdded()) action.run();
        else pending = action;
    }

    private void onTab(int navId) {
        if (account == null || db == null) return;
        Runnable destination = RoleNavigation.destination(this, navId);
        history.clear();
        if (navId != R.id.nav_home) history.push(this::home);
        page = destination;
        switchTo(navId, () -> safe(destination));
    }

    /** Keeps the bottom navigation in step with the screen being shown. */
    void syncNav(String title, boolean signed) {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setVisibility(signed ? View.VISIBLE : View.GONE);
        if (!signed) return;
        RoleNavigation.configure(this, nav);
        int tab = RoleNavigation.tabFor(this, title);
        if (tab != 0) nav.getMenu().findItem(tab).setChecked(true);
    }

    /** Opens the main screen for the selected tab; used by every "back to home" path. */
    void profile() {
        switchTo(R.id.nav_more, () -> new ProfileScreen(this).show());
    }

    private void openWorkspace() {
        if (content != null) {
            show(getString(R.string.opening));
            label(getString(R.string.loading));
        }
        new Thread(this::loadWorkspace, "workbalance-sqlite").start();
    }

    private void loadWorkspace() {
        Database workspace = new Database(this);
        try {
            WorkspaceInstaller.prepare(this);
            workspace.getWritableDatabase();
        } catch (RuntimeException failure) {
            android.util.Log.e("WorkBalance", "Could not open local SQLite database", failure);
            workspace.close();
            runOnUiThread(() -> showDatabaseError(failure));
            return;
        }
        runOnUiThread(
                () -> {
                    if (isDestroyed() || isFinishing()) {
                        workspace.close();
                        return;
                    }
                    db = workspace;
                    plan = new Planner(db);
                    coverage = new Coverage(this);
                    duties = new Duties(this);
                    finance = new Finance(this);

                    runOnPage(this::startSession);
                });
    }

    private void showDatabaseError(RuntimeException failure) {
        if (isDestroyed() || isFinishing()) return;
        show(getString(R.string.database_error));
        label(getString(R.string.recovery, failure.getClass().getSimpleName()));
        label(String.valueOf(failure.getMessage()));
        button(getString(R.string.retry), this::openWorkspace);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("export", export);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Lab 4 lifecycle: refresh the bell when coming back from another screen.
        if (db != null && account == null && !session.role().isEmpty() && !session.email().isEmpty()) {
            startSession();
            return;
        }
        if (db != null && account != null && content != null) refreshBadge();
    }

    protected void onDestroy() {
        super.onDestroy();
        if (db != null && page != null) db.close();
    }

    /** Restores a saved session (Lab 8) or shows the role screen. */
    private void startSession() {
        String savedRole = getIntent().getStringExtra(EXTRA_ROLE);
        String savedEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        if (savedRole == null) savedRole = session.role();
        if (savedEmail == null) savedEmail = session.email();
        if (session.staySignedIn() && !savedRole.isEmpty() && !savedEmail.isEmpty()) {
            Row saved =
                    db.first(
                            "SELECT * FROM accounts WHERE email=? AND role=?", savedEmail, savedRole);
            if (!saved.isEmpty()) {
                begin(saved, savedRole);
                toast("Welcome back.");
                return;
            }
            session.clear();
        }
        login();
    }

    /** Starts a signed-in session for the account. */
    private void begin(Row a, String key) {
        account = a;
        role = key;
        dept = a.s("dept");
        self = a.n("staff");
        recipient = key + (self > 0 ? ":" + self : is("Manager") ? ":" + dept : "");
        history.clear();
        page = this::home;
        home();
    }

    void signOut() {
        String email = account == null ? "" : account.s("email");
        Cloud.logActivity(this, email, "sign_out");
        Cloud.signOut(this);
        session.clear();
        toast("You have been signed out.");
        login();
    }

    /** Opens the detail screen for one employee. The record travels in Intent extras (Lab 8). */
    void openDetail(Row e) {
        Employee emp = Employee.from(e);
        StringBuilder history = new StringBuilder();
        for (Row log :
                db.query("SELECT * FROM status_log WHERE staff=? ORDER BY id DESC LIMIT 3", emp.getId())) {
            if (history.length() > 0) history.append('\n');
            history.append(log.s("day")).append(" · ").append(log.s("label")).append(" · ").append(log.s("note"));
        }
        Intent intent =
                new Intent(this, EmployeeDetailActivity.class)
                        .putExtra("id", emp.getId())
                        .putExtra("name", emp.getName())
                        .putExtra("title", emp.getTitle())
                        .putExtra("dept", emp.getDept())
                        .putExtra("skills", emp.getSkills())
                        .putExtra("capacity", emp.getCapacity())
                        .putExtra("email", emp.getEmail())
                        .putExtra("status", plan.away(e, today(), today()) ? "Unavailable" : "Available")
                        .putExtra("workload", workload(e))
                        .putExtra("history", history.toString())
                        .putExtra("self", self);
        listDirty = true;
        startActivityForResult(intent, REQUEST_DETAIL);
    }

    void login() {
        account = null;
        dept = "";
        recipient = "";
        history.clear();
        page = this::login;
        self = 0;
        role = "";
        switchTo(0, this::renderLogin);
    }

    private void renderLogin() {
        show("Choose your role");
        new RoleSelection(this).show();
    }

    void signIn(String key) {
        show(key + " sign in");
        card("Account");
        List<Row> rows =
                db.query(
                        "SELECT a.*,s.name,s.title FROM accounts a LEFT JOIN staff s ON"
                            + " s.id=a.staff WHERE role=? ORDER BY CASE WHEN a.staff=2 THEN 0 ELSE"
                            + " 1 END,a.id",
                        key);
        if (rows.isEmpty()) {
            label("No active account exists for this role. Sign in as HR to create an employee account.");
            return;
        }
        Spinner choice = null;
        if (rows.size() > 1) {
            String[] display = names(rows);
            if (key.equals("Manager"))
                for (int i = 0; i < rows.size(); i++) display[i] = rows.get(i).s("dept");
            choice = pick(key.equals("Manager") ? "Department" : "Employee", display);
        }
        EditText email = field("Email address", rows.get(0).s("email"));
        email.setSingleLine();
        email.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        String remembered = getSharedPreferences("signin", MODE_PRIVATE)
                .getString(key, rows.get(0).s("email"));
        int selected = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).s("email").equalsIgnoreCase(remembered)) selected = i;
        }
        email.setText(rows.get(selected).s("email"));
        if (choice != null) choice.setSelection(selected);
        if (choice != null) watch(choice, i -> email.setText(rows.get(i).s("email")));
        EditText pass = password("Password");
        button(
                "Sign in",
                () -> {
                    String address = str(email).toLowerCase(Locale.ROOT);
                    if (address.isEmpty()) fail(email, "Enter your email address.");
                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches())
                        fail(email, "Enter a valid email address.");
                    String secret = pass.getText().toString();
                    if (secret.isEmpty()) fail(pass, "Enter your password.");
                    Row a = db.first("SELECT * FROM accounts WHERE email=? AND role=?", address, key);
                    if (!verify(a, secret)) fail(pass, "Incorrect email or password.");
                    getSharedPreferences("signin", MODE_PRIVATE).edit()
                            .putString(key, a.s("email")).apply();
                    session.save(key, a.s("email"));
                    begin(a, key);
                    toast("Signed in successfully.");
                    String display = self > 0 ? name(self) : key;
                    Cloud.signIn(
                            this,
                            a.s("email"),
                            secret,
                            display,
                            key,
                            a.s("dept"),
                            (ok, message) -> {
                                if (!isFinishing() && !ok) toast(message);
                            });
                });
    }

    void home() {
        switchTo(R.id.nav_home, this::renderHome);
    }

    private void renderHome() {
        show("Overview");
        new RoleNavigation(this).home();
        if (is("HR") || is("Manager")) {
            for (Row r :
                    db.query(
                            "SELECT * FROM requests WHERE status='Assigned' AND due<=? AND"
                                    + " due<=finish AND (?='HR' OR dept=?)",
                            today(),
                            role,
                            dept)) {
                card("Workload review due");
                label(r.s("title") + " · " + r.s("due"));
                secondary("View plan", () -> navigate(duties::list));
            }
            for (Row r :
                    db.query(
                            "SELECT * FROM requests WHERE status='Assigned' AND (?='HR' OR dept=?)"
                                    + " ORDER BY finish LIMIT 5",
                            role,
                            dept)) {
                card("Handover · " + r.s("finish"));
                label(r.s("title"));
            }
        }
    }

    void calendarPage(String monthKey) {
        show("Coverage calendar");
        card(monthKey);
        String first = monthKey + "-01", next = month(Dates.add(first, 32)) + "-01";
        secondary("Previous month", () -> calendarPage(month(Dates.add(first, -1))));
        secondary("Next month", () -> calendarPage(month(next)));
        List<Row> events =
                db.query(
                        "SELECT DISTINCT r.* FROM requests r LEFT JOIN duties d ON d.request=r.id"
                            + " WHERE r.start<? AND r.finish>=? AND (?='HR' OR (?='Manager' AND"
                            + " r.dept=?) OR (d.staff=? AND d.state IN ('Active','Closed'))) ORDER"
                            + " BY r.finish",
                        next,
                        first,
                        role,
                        role,
                        dept,
                        self);
        if (events.isEmpty()) label("No coverage for this month.");
        for (Row r : events) {
            card(r.s("title") + " · " + r.s("status"));
            label(r.s("start") + " to " + r.s("finish") + "\n" + r.s("dept"));
            if (!is("Employee")
                    && r.is("status", "Assigned")
                    && r.s("due").startsWith(monthKey)
                    && r.s("due").compareTo(r.s("finish")) <= 0) label("Review due " + r.s("due"));
        }
    }

    void inbox() {
        show("Notifications");
        List<Row> messages = db.query(
                "SELECT * FROM alerts WHERE recipient=? ORDER BY seen,id DESC", recipient);
        int unread = 0;
        for (Row message : messages) if (message.n("seen") == 0) unread++;
        card(unread == 0 ? "You're all caught up" : unread + " unread notifications");
        label("Coverage, assignments and payroll updates appear here.");
        if (unread > 0) secondary("Mark all as read", () -> {
            db.exec("UPDATE alerts SET seen=1 WHERE recipient=?", recipient);
            inbox();
        });
        if (messages.isEmpty()) {
            card("No notifications yet");
            label("New activity for your account will appear here.");
        }
        for (Row message : messages) {
            boolean fresh = message.n("seen") == 0;
            card(fresh ? "●  New update" : "Update");
            label(message.s("message"));
            TextView date = label(message.s("day"));
            date.setTextSize(12);
            if (fresh) secondary("Mark as read", () -> {
                db.exec("UPDATE alerts SET seen=1 WHERE id=? AND recipient=?", message.id(), recipient);
                inbox();
            });
        }
    }

    void saveDatabase() {
        if (!is("HR")) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Export local database?")
                .setMessage(
                        "The SQLite file contains payroll and account data. Choose a private"
                                + " location.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Choose location",
                        (dialog, which) ->
                                startActivityForResult(
                                        new Intent(Intent.ACTION_CREATE_DOCUMENT)
                                                .addCategory(Intent.CATEGORY_OPENABLE)
                                                .setType("application/octet-stream")
                                                .putExtra(
                                                        Intent.EXTRA_TITLE,
                                                        "WorkBalance-" + today() + ".db"),
                                        23))
                .show();
    }

    void download(Row p, String text) {
        export = text;
        startActivityForResult(
                new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TITLE, "Payslip-" + p.id() + ".txt"),
                22);
    }

    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == REQUEST_DETAIL) {
            String action = data == null ? null : data.getStringExtra(EmployeeDetailActivity.ACTION);
            if (EmployeeDetailActivity.ACTION_EDIT.equals(action)) {
                Row person =
                        db.first(
                                "SELECT s.*,a.email FROM staff s LEFT JOIN accounts a ON s.id=a.staff"
                                        + " WHERE s.id=?",
                                data.getIntExtra("id", 0));
                if (!person.isEmpty()) {
                    listDirty = false;
                    navigate(() -> coverage.profile(person));
                }
            } else if (EmployeeDetailActivity.ACTION_DELETED.equals(action) && page != null) {
                listDirty = false;
                safe(page);
            }
            return;
        }
        if (code == 23
                && result == RESULT_OK
                && data != null
                && data.getData() != null
                && is("HR")) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                if (out == null) throw new IOException("No output stream");
                db.snapshot(getDatabasePath(WorkspaceInstaller.FILE), out);
                toast("Database exported");
            } catch (Exception error) {
                toast("Export failed. Choose another location.");
            }
            return;
        }
        if (code == 22
                && result == RESULT_OK
                && data != null
                && data.getData() != null
                && export != null) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                if (out == null) throw new IOException();
                out.write(export.getBytes("UTF-8"));
                toast("Payslip saved");
            } catch (Exception ex) {
                toast("Could not save payslip");
            }
        }
        export = null;
    }
}
