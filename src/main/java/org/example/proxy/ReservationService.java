package org.example.proxy;

import org.example.models.*;

public interface ReservationService {

    boolean reserve(User user, Resource resource);

    class RealReservation implements ReservationService {

        public boolean reserve(User user, Resource resource) {
            return true;
        }
    }

    class ReservationProxy implements ReservationService {

        private RealReservation real = new RealReservation();

        public boolean reserve(User user, Resource resource) {

            if (resource instanceof Lab && !user.isTrained()) {
                System.out.println("Access Denied");
                return false;
            }

            return real.reserve(user, resource);
        }
    }
}