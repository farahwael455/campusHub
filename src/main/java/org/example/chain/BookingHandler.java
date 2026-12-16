package org.example.chain;

import org.example.models.*;

public abstract class BookingHandler {

    protected BookingHandler next;

    public void setNext(BookingHandler next) {
        this.next = next;
    }

    public abstract void handle(Reservation r);

    public static class TimeHandler extends BookingHandler {

        public void handle(Reservation r) {

            if (r.getEndTime().isAfter(r.getStartTime())) {

                if (next != null)
                    next.handle(r);

            } else {
                r.reject();
                System.out.println("Invalid time");
            }
        }
    }

    public static class AvailabilityHandler extends BookingHandler {

        private boolean available;

        public AvailabilityHandler(boolean available) {
            this.available = available;
        }

        public void handle(Reservation r) {

            if (available) {

                if (next != null)
                    next.handle(r);

            } else {
                r.reject();
                System.out.println("Resource unavailable");
            }
        }
    }

    public static class ApprovalHandler extends BookingHandler {

        public void handle(Reservation r) {

            if (r.getResource() instanceof Lab) {
                System.out.println("Waiting for admin approval");
            } else {
                r.approve();
            }
        }
    }
}