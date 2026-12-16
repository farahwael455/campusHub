package org.example.state;

public interface ReservationState {

    String getStatus();

    default ReservationState approve() { return this; }

    default ReservationState reject() { return this; }

    default ReservationState cancel() { return this; }

    default ReservationState checkIn() { return this; }

    default ReservationState noShow() { return this; }

    class Pending implements ReservationState {

        public String getStatus() { return "Pending"; }

        public ReservationState approve() {
            return new Approved();
        }

        public ReservationState reject() {
            return new Rejected();
        }

        public ReservationState cancel() {
            return new Cancelled();
        }
    }

    class Approved implements ReservationState {

        public String getStatus() { return "Approved"; }

        public ReservationState cancel() {
            return new Cancelled();
        }

        public ReservationState checkIn() {
            return new CheckedIn();
        }

        public ReservationState noShow() {
            return new NoShow();
        }
    }

    class Rejected implements ReservationState {
        public String getStatus() { return "Rejected"; }
    }

    class Cancelled implements ReservationState {
        public String getStatus() { return "Cancelled"; }
    }

    class CheckedIn implements ReservationState {
        public String getStatus() { return "CheckedIn"; }
    }

    class NoShow implements ReservationState {
        public String getStatus() { return "NoShow"; }
    }
}