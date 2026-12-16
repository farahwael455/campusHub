package org.example.models;

public class StudyRoom extends Resource {

    public StudyRoom(int id, String name,
                     String location, int capacity) {

        super(id, name, location, capacity);
    }

    @Override
    public String getType() {
        return "Study Room";
    }
}