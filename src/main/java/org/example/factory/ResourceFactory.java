package org.example.factory;

import org.example.models.*;

public interface ResourceFactory {

    Resource createResource(int id, String name,
                            String location, int capacity);

    class RoomFactory implements ResourceFactory {

        public Resource createResource(int id, String name,
                                       String location, int capacity) {

            return new StudyRoom(id, name, location, capacity);
        }
    }

    class LabFactory implements ResourceFactory {

        public Resource createResource(int id, String name,
                                       String location, int capacity) {

            return new Lab(id, name, location, capacity);
        }
    }

    class EquipmentFactory implements ResourceFactory {

        public Resource createResource(int id, String name,
                                       String location, int capacity) {

            return new Equipment(id, name, location, capacity);
        }
    }
}