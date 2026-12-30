package com.workbalance.app;

import android.content.Intent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

/** Profile and settings tab: shows the account, saves preferences in SharedPreferences (Lab 8). */
final class ProfileScreen {
    private final MainActivity ui;

    ProfileScreen(MainActivity ui) {
        this.ui = ui;
    }

    void show() {
        ui.show("Profile & settings");
        String name = ui.self > 0 ? ui.name(ui.self) : roleName();
        View card = ui.add(R.layout.profile_card);
        ((TextView) card.findViewById(R.id.profile_name)).setText(name);
        ((TextView) card.findViewById(R.id.profile_role)).setText(roleName() + dept());
        ((TextView) card.findViewById(R.id.profile_email)).setText(ui.account.s("email"));
        Images.avatar(card.findViewById(R.id.profile_avatar), name);

        Session session = ui.session();
        ui.card("Settings");
        CheckBox stay = ui.tick("Keep me signed in on this device", session.staySignedIn());
        stay.setOnCheckedChangeListener(
                (button, checked) -> {
                    session.setStaySignedIn(checked);
                    if (checked) session.save(ui.role, ui.account.s("email"));
                    ui.toast(checked ? "You will stay signed in." : "You will be asked to sign in next time.");
                });
        CheckBox ask = ui.tick("Ask before signing out", session.confirmSignOut());
        ask.setOnCheckedChangeListener(
                (button, checked) -> {
                    session.setConfirmSignOut(checked);
                    ui.toast("Setting saved.");
                });

        ui.card("Workspace");
        ui.secondary("Search workspace", () -> ui.navigate(new WorkspaceSearch(ui)::show));
        if (ui.is("HR")) ui.secondary("Workforce analytics", () -> ui.navigate(ui.coverage::analytics));
        if (ui.is("HR") || ui.is("Manager"))
            ui.secondary("Assignments & handover", () -> ui.navigate(ui.duties::list));
        if (!ui.is("Finance"))
            ui.secondary(
                    "Coverage calendar", () -> ui.navigate(() -> ui.calendarPage(Dates.month(Dates.today()))));
        if (ui.is("Employee")) ui.secondary("My payslips", () -> ui.navigate(ui.finance::slips));
        ui.secondary(
                ui.is("Finance") ? "Salary corrections" : "Concerns", () -> ui.navigate(ui.finance::concerns));

        ui.card("Cloud");
        ui.secondary("Cloud profiles (Firestore)", () -> open(CloudProfilesActivity.class));
        ui.secondary("Send feedback (Realtime Database)", () -> open(FeedbackActivity.class));

        ui.card("Account");
        android.widget.Button out = ui.secondary("Sign out", this::signOut);
        out.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(ui.getColor(R.color.danger_light)));
        out.setTextColor(ui.getColor(R.color.danger));
    }

    private void open(Class<?> screen) {
        ui.startActivity(
                new Intent(ui, screen)
                        .putExtra(MainActivity.EXTRA_EMAIL, ui.account.s("email"))
                        .putExtra(MainActivity.EXTRA_ROLE, ui.role));
    }

    private void signOut() {
        if (ui.session().confirmSignOut())
            ui.confirm("Sign out?", "You will return to the role screen.", "Sign out", ui::signOut);
        else ui.signOut();
    }

    private String roleName() {
        switch (ui.role) {
            case "HR":
                return "HR Administrator";
            case "Manager":
                return "Department Manager";
            case "Finance":
                return "Finance Manager";
            default:
                return "Employee";
        }
    }

    private String dept() {
        return ui.dept == null || ui.dept.isEmpty() ? "" : " · " + ui.dept;
    }
}
