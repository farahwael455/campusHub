package org.example.models;

public class Lab extends Resource {

    public Lab(int id, String name,
               String location, int capacity) {

        super(id, name, location, capacity);
    }

    @Override
    public String getType() {
        return "Lab";
    }
}