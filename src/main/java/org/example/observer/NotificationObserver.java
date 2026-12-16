package org.example.observer;

import java.util.ArrayList;

public interface NotificationObserver {

    void update(String message);

    // Concrete Observer
    class StudentObserver implements NotificationObserver {

        private String name;

        public StudentObserver(String name) {
            this.name = name;
        }

        public void update(String message) {
            System.out.println(name + ": " + message);
        }
    }

    // Subject
    class NotificationSubject {

        private ArrayList<NotificationObserver> observers =
                new ArrayList<>();

        public void subscribe(NotificationObserver observer) {
            observers.add(observer);
        }

        public void unsubscribe(NotificationObserver observer) {
            observers.remove(observer);
        }

        public void notifyObservers(String message) {

            for (NotificationObserver observer : observers) {
                observer.update(message);
            }
        }
    }
}