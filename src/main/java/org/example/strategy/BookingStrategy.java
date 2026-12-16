package org.example.strategy;

public interface BookingStrategy {

    boolean validate(int hours);

    // Strategy 1
    class RoomStrategy implements BookingStrategy {

        public boolean validate(int hours) {
            return hours > 0 && hours <= 3;
        }
    }

    // Strategy 2
    class LabStrategy implements BookingStrategy {

        public boolean validate(int hours) {
            return hours > 0 && hours <= 2;
        }
    }

    // Strategy 3
    class EquipmentStrategy implements BookingStrategy {

        public boolean validate(int hours) {
            return hours > 0 && hours <= 5;
        }
    }

    // Context
    class BookingContext {

        private BookingStrategy strategy;

        public void setStrategy(BookingStrategy strategy) {
            this.strategy = strategy;
        }

        public boolean checkBooking(int hours) {
            return strategy.validate(hours);
        }
    }
}