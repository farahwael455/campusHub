package org.example.models;

public class Equipment extends Resource {

    public Equipment(int id, String name,
                     String location, int capacity) {

        super(id, name, location, capacity);
    }

    @Override
    public String getType() {
        return "Equipment";
    }
}