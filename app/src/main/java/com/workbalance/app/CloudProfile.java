package com.workbalance.app;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** A user profile stored in Firestore (collection "profiles"). */
final class CloudProfile {
    private String id = "";
    private String name = "";
    private String title = "";
    private String dept = "";
    private String bio = "";

    CloudProfile() {}

    CloudProfile(String id, String name, String title, String dept, String bio) {
        this.id = id;
        this.name = name;
        this.title = title;
        this.dept = dept;
        this.bio = bio;
    }

    static CloudProfile from(DocumentSnapshot doc) {
        return new CloudProfile(
                doc.getId(),
                text(doc.getString("name")),
                text(doc.getString("title")),
                text(doc.getString("dept")),
                text(doc.getString("bio")));
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    /** Fields written to Firestore. nameLower makes the sort order case-insensitive. */
    Map<String, Object> toMap(String owner) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("nameLower", name.toLowerCase(Locale.ROOT));
        map.put("title", title);
        map.put("dept", dept);
        map.put("bio", bio);
        map.put("owner", owner);
        return map;
    }

    String getId() {
        return id;
    }

    void setId(String id) {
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

    String getBio() {
        return bio;
    }

    void setBio(String bio) {
        this.bio = bio;
    }
}
