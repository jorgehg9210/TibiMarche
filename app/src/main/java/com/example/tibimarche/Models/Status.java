package com.example.tibimarche.Models;

public enum Status {
    Available("Available"),
    In_Cart("In Cart"),
    Maintenance("Maintenance"),
    Sold("Sold"),
    Delivered("Delivered"),
    On_Hold("On Hold");


    private final String displayName;

    Status(String displayName) {
        this.displayName = displayName;
    }


    public boolean isAvailable() {
        return this == Available;
    }

    // Sold and Delivered items are never touched by maintenance or holds
    public boolean isFinal() {
        return this == Sold || this == Delivered;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
