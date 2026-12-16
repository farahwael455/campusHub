package org.example.models;

import java.time.LocalDateTime;
import org.example.state.ReservationState;

public class Reservation {

    private int id;
    private User user;
    private Resource resource;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    // Current state
    private ReservationState state;

    // Constructor
    public Reservation(int id, User user,
                       Resource resource,
                       LocalDateTime startTime,
                       LocalDateTime endTime) {

        this.id = id;
        this.user = user;
        this.resource = resource;
        this.startTime = startTime;
        this.endTime = endTime;

        this.state = new ReservationState.Pending();
    }

    // Getters
    public int getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Resource getResource() {
        return resource;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public String getStatus() {
        return state.getStatus();
    }

    // State operations
    public void approve() {
        state = state.approve();
    }

    public void reject() {
        state = state.reject();
    }

    public void cancel() {
        state = state.cancel();
    }
    public void checkIn() {
        state = state.checkIn();
    }

    public void noShow() {
        state = state.noShow();
    }

}