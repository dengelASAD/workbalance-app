package com.workbalance.app;

import static com.workbalance.app.Planner.check;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** SQLite data access for employees: read helpers and the delete operation of the CRUD cycle. */
final class EmployeeDao {
    private final Store db;

    EmployeeDao(Store db) {
        this.db = db;
    }

    List<Employee> all() {
        List<Employee> list = new ArrayList<>();
        for (Row r :
                db.query(
                        "SELECT s.*,a.email FROM staff s LEFT JOIN accounts a ON s.id=a.staff"
                                + " ORDER BY s.id")) list.add(Employee.from(r));
        return list;
    }

    /** Number of employees in each department. */
    Map<String, Integer> headcount() {
        Map<String, Integer> counts = new HashMap<>();
        for (Employee e : all()) {
            Integer now = counts.get(e.getDept());
            counts.put(e.getDept(), now == null ? 1 : now + 1);
        }
        return counts;
    }

    /** Returns the reason an employee cannot be deleted, or an empty string when deletion is safe. */
    String blocker(int id) {
        Row role = db.first("SELECT role FROM accounts WHERE staff=?", id);
        if (!role.isEmpty() && !role.is("role", "Employee"))
            return "This person has a " + role.s("role") + " sign-in. Change the account first.";
        if (!db.first(
                        "SELECT id FROM requests WHERE absent=? OR lead=? OR backup=? LIMIT 1",
                        id,
                        id,
                        id)
                .isEmpty())
            return "This employee is part of a coverage request. Set their status instead.";
        if (!db.first("SELECT id FROM duties WHERE staff=? LIMIT 1", id).isEmpty())
            return "This employee has temporary duties. Set their status instead.";
        return "";
    }

    /** Deletes the employee and their own dependent records inside one transaction. */
    void delete(int id) {
        String reason = blocker(id);
        check(reason.isEmpty(), reason);
        db.transaction(
                () -> {
                    db.exec(
                            "DELETE FROM replies WHERE concern IN (SELECT id FROM concerns WHERE"
                                    + " staff=?)",
                            id);
                    db.exec("DELETE FROM concerns WHERE staff=?", id);
                    db.exec("DELETE FROM payroll WHERE staff=?", id);
                    db.exec("DELETE FROM status_log WHERE staff=?", id);
                    db.exec("DELETE FROM alerts WHERE recipient=?", "Employee:" + id);
                    db.exec("DELETE FROM accounts WHERE staff=?", id);
                    db.exec("DELETE FROM staff WHERE id=?", id);
                });
    }
}
