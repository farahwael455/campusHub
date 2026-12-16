package org.example.facade;

import org.example.models.*;
import org.example.chain.BookingHandler;
import org.example.chain.BookingHandler.*;
import org.example.strategy.BookingStrategy.*;
import org.example.proxy.ReservationService.*;
import org.example.observer.NotificationObserver.*;
import org.example.adapter.NotificationSender.*;
import org.example.singleton.DatabaseManager;

import java.time.Duration;
import java.sql.SQLException;
import org.example.composite.CampusComponent.*;
import java.util.HashMap;
import java.time.LocalDateTime;
public class ReservationFacade {

    private DatabaseManager db =
            DatabaseManager.getInstance();

    public void bookReservation(Reservation r)
            throws SQLException {

        // 1. Proxy Pattern
        ReservationProxy proxy = new ReservationProxy();

        if (!proxy.reserve(r.getUser(), r.getResource())) {
            r.reject();
            return;
        }

        // 2. Strategy Pattern
        BookingContext context = new BookingContext();

        if (r.getResource() instanceof Lab)
            context.setStrategy(new LabStrategy());

        else if (r.getResource() instanceof Equipment)
            context.setStrategy(new EquipmentStrategy());

        else
            context.setStrategy(new RoomStrategy());

        long seconds = Duration.between(
                r.getStartTime(),
                r.getEndTime()).getSeconds();

        int hours = (int) Math.ceil(seconds / 3600.0);

        if (!context.checkBooking(hours)) {
            r.reject();
            System.out.println("Invalid booking duration");
            return;
        }

        // 3. Real Database Availability
        boolean available = db.isAvailable(
                r.getResource().getId(),
                r.getStartTime(),
                r.getEndTime());

        // 4. Chain of Responsibility
        BookingHandler h1 = new TimeHandler();
        BookingHandler h2 = new AvailabilityHandler(available);
        BookingHandler h3 = new ApprovalHandler();

        h1.setNext(h2);
        h2.setNext(h3);

        h1.handle(r);

        // 5. State + Singleton
        if (r.getStatus().equals("Rejected"))
            return;

        db.addReservation(r);

        // 6. Observer Pattern
        NotificationSubject subject = new NotificationSubject();

        subject.subscribe(
                new StudentObserver(r.getUser().getName()));

        subject.notifyObservers(
                "Reservation status: " + r.getStatus());

        // 7. Adapter Pattern
        EmailAdapter adapter =
                new EmailAdapter(new OldEmailSystem());

        adapter.send(
                "Reservation status: " + r.getStatus());
    }
    // Approve Reservation
    public void approveReservation(int id, User admin)
            throws SQLException {

        if (!admin.getRole().equalsIgnoreCase("Admin")) {
            System.out.println("Access Denied");
            return;
        }

        Reservation r = db.getReservationById(id);

        if (r != null && r.getStatus().equals("Pending")) {
            r.approve();
            db.updateReservationStatus(r);
        }
    }

    // Reject Reservation
    public void rejectReservation(int id, User admin)
            throws SQLException {

        if (!admin.getRole().equalsIgnoreCase("Admin")) {
            System.out.println("Access Denied");
            return;
        }

        Reservation r = db.getReservationById(id);

        if (r != null && r.getStatus().equals("Pending")) {
            r.reject();
            db.updateReservationStatus(r);
        }
    }

    // Cancel Reservation
    public void cancelReservation(int id, User user)
            throws SQLException {

        Reservation r = db.getReservationById(id);

        if (r != null &&
                (r.getUser().getId() == user.getId() ||
                        user.getRole().equalsIgnoreCase("Admin")) &&
                (r.getStatus().equals("Approved") ||
                        r.getStatus().equals("Pending"))) {

            r.cancel();
            db.updateReservationStatus(r);

            notifyWaitlist(r.getResource());
        }
    }
    public void displayCampus() throws SQLException {

        ResourceGroup campus =
                new ResourceGroup("Campus");

        HashMap<String, ResourceGroup> buildings =
                new HashMap<>();

        for (Resource r : db.getResources()) {

            String location = r.getLocation();

            if (!buildings.containsKey(location)) {

                ResourceGroup building =
                        new ResourceGroup(location);

                buildings.put(location, building);

                campus.add(building);
            }

            buildings.get(location).add(new ResourceItem(r));
        }

        campus.display();
    }
    // Join Waitlist
    public void joinWaitlist(User user, Resource resource)
            throws SQLException {

        ReservationProxy proxy = new ReservationProxy();

        if (!proxy.reserve(user, resource))
            return;

        db.addToWaitlist(user.getId(), resource.getId());

        System.out.println("Added to waitlist!");
    }

    // Observer Pattern
    public void notifyWaitlist(Resource resource)
            throws SQLException {

        NotificationSubject subject =
                new NotificationSubject();

        ReservationProxy proxy = new ReservationProxy();

        for (User user : db.getWaitingUsers(resource.getId())) {

            if (proxy.reserve(user, resource)) {
                subject.subscribe(
                        new StudentObserver(user.getName()));
            }
        }

        subject.notifyObservers(
                "A slot reopened for " + resource.getName());
    }

    // Check-in
    public void checkIn(int id, User user)
            throws SQLException {

        Reservation r = db.getReservationById(id);

        LocalDateTime now = LocalDateTime.now();

        if (r != null &&
                r.getUser().getId() == user.getId() &&
                r.getStatus().equals("Approved") &&
                !now.isBefore(r.getStartTime()) &&
                now.isBefore(r.getEndTime())) {

            r.checkIn();
            db.updateReservationStatus(r);

            System.out.println("Checked in successfully!");

        } else {
            System.out.println("Check-in not allowed!");
        }
    }

    // No-show
    public void markNoShow(int id, User admin)
            throws SQLException {

        if (!admin.getRole().equalsIgnoreCase("Admin"))
            return;

        Reservation r = db.getReservationById(id);

        if (r != null &&
                r.getStatus().equals("Approved") &&
                !LocalDateTime.now().isBefore(
                        r.getStartTime().plusMinutes(15))) {

            r.noShow();
            db.updateReservationStatus(r);

            notifyWaitlist(r.getResource());
        }
    }
    public void exportCalendar() throws SQLException {

        for (Reservation r : db.getReservations()) {

            if (r.getStatus().equals("Approved") ||
                    r.getStatus().equals("CheckedIn")) {

                System.out.println(
                        r.getResource().getName() + " | " +
                                r.getStartTime() + " | " +
                                r.getEndTime());
            }
        }
    }
    public void importCalendar(Reservation r)
            throws SQLException {

        bookReservation(r);
    }
    public void showReport() throws SQLException {

        int total = 0;
        int approved = 0;
        int cancelled = 0;
        int checkedIn = 0;

        for (Reservation r : db.getReservations()) {

            total++;

            switch (r.getStatus()) {

                case "Approved":
                    approved++;
                    break;

                case "Cancelled":
                    cancelled++;
                    break;

                case "CheckedIn":
                    checkedIn++;
                    break;
            }
        }

        System.out.println("Total: " + total);
        System.out.println("Approved: " + approved);
        System.out.println("Cancelled: " + cancelled);
        System.out.println("Checked In: " + checkedIn);
    }
}