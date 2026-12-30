package com.workbalance.app;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Role-specific dashboards and bottom-navigation configuration (Lab 6). */
final class RoleNavigation {
    private final MainActivity ui;

    RoleNavigation(MainActivity ui) {
        this.ui = ui;
    }

    void home() {
        Dashboard dashboard =
                switch (ui.role) {
                    case "HR" -> new HrDashboard(ui);
                    case "Manager" -> new DepartmentManagerDashboard(ui);
                    case "Finance" -> new FinanceManagerDashboard(ui);
                    case "Employee" -> new EmployeeDashboard(ui);
                    default -> throw new IllegalStateException("Sign in first");
                };
        dashboard.render();
    }

    /** Sets the label and icon of the two role-specific tabs. */
    static void configure(MainActivity ui, BottomNavigationView nav) {
        switch (ui.role) {
            case "HR":
                label(nav, R.id.nav_first, "People", R.drawable.ic_people);
                label(nav, R.id.nav_second, "Coverage", R.drawable.ic_plan);
                break;
            case "Manager":
                label(nav, R.id.nav_first, "Match", R.drawable.ic_match);
                label(nav, R.id.nav_second, "Hours", R.drawable.ic_clock);
                break;
            case "Finance":
                label(nav, R.id.nav_first, "Payroll", R.drawable.ic_wallet);
                label(nav, R.id.nav_second, "Payslips", R.drawable.ic_file);
                break;
            case "Employee":
                label(nav, R.id.nav_first, "Duties", R.drawable.ic_plan);
                label(nav, R.id.nav_second, "Hours", R.drawable.ic_clock);
                break;
            default:
                break;
        }
    }

    private static void label(BottomNavigationView nav, int id, String title, int icon) {
        nav.getMenu().findItem(id).setTitle(title).setIcon(icon);
    }

    /** The screen opened by each tab for the signed-in role. */
    static Runnable destination(MainActivity ui, int navId) {
        if (navId == R.id.nav_home) return ui::home;
        if (navId == R.id.nav_more) return ui::profile;
        boolean first = navId == R.id.nav_first;
        switch (ui.role) {
            case "HR":
                return first ? ui.coverage::directory : ui.coverage::requests;
            case "Manager":
                return first ? ui.coverage::requests : ui.duties::hours;
            case "Finance":
                return first ? ui.finance::payroll : ui.finance::slips;
            default:
                return first ? ui.duties::list : ui.duties::hours;
        }
    }

    /** Which tab a screen title belongs to, or 0 when it belongs to none. */
    static int tabFor(MainActivity ui, String title) {
        if (title.equals("Overview")) return R.id.nav_home;
        if (title.equals("Profile & settings")) return R.id.nav_more;
        switch (ui.role) {
            case "HR":
                if (title.equals("Employee directory")) return R.id.nav_first;
                if (title.equals("Coverage requests")) return R.id.nav_second;
                break;
            case "Manager":
                if (title.equals("Recommendations")) return R.id.nav_first;
                if (title.equals("Overtime approvals")) return R.id.nav_second;
                break;
            case "Finance":
                if (title.equals("Payroll review")) return R.id.nav_first;
                if (title.equals("Published payslips")) return R.id.nav_second;
                break;
            case "Employee":
                if (title.equals("My duties")) return R.id.nav_first;
                if (title.equals("My additional hours")) return R.id.nav_second;
                break;
            default:
                break;
        }
        return 0;
    }
}
