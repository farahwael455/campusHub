package org.example.models;

public class User {

    private int id;
    private String name;
    private String role;
    private boolean trained;

    // Constructor
    public User(int id, String name,
                String role, boolean trained) {

        this.id = id;
        this.name = name;
        this.role = role;
        this.trained = trained;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public boolean isTrained() {
        return trained;
    }
}