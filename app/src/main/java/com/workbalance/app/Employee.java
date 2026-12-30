package com.workbalance.app;

import java.util.ArrayList;
import java.util.List;

/** Employee model for the SQLite staff table (Labs 1 and 2: constructors, getters and setters). */
final class Employee {
    private int id;
    private String name = "";
    private String title = "";
    private String dept = "";
    private String skills = "";
    private int capacity = 40;
    private String email = "";

    Employee() {}

    Employee(int id, String name, String title, String dept, String skills, int capacity, String email) {
        this.id = id;
        this.name = name;
        this.title = title;
        this.dept = dept;
        this.skills = skills;
        this.capacity = capacity;
        this.email = email;
    }

    static Employee from(Row row) {
        return new Employee(
                row.id(),
                row.s("name"),
                row.s("title"),
                row.s("dept"),
                row.s("skills"),
                row.n("capacity"),
                row.s("email"));
    }

    int getId() {
        return id;
    }

    void setId(int id) {
        this.id = id;
    }

    String getName() {
        return name;
    }

    void setName(String name) {
        this.name = name;
    }

    String getTitle() {
        return title;
    }

    void setTitle(String title) {
        this.title = title;
    }

    String getDept() {
        return dept;
    }

    void setDept(String dept) {
        this.dept = dept;
    }

    String getSkills() {
        return skills;
    }

    void setSkills(String skills) {
        this.skills = skills;
    }

    int getCapacity() {
        return capacity;
    }

    void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    String getEmail() {
        return email;
    }

    void setEmail(String email) {
        this.email = email;
    }

    /** Skills as a list, one entry per comma-separated skill. */
    List<String> skillList() {
        List<String> list = new ArrayList<>();
        for (String s : skills.split(",")) if (!s.trim().isEmpty()) list.add(s.trim());
        return list;
    }
}
