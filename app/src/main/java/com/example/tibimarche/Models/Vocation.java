package com.example.tibimarche.Models;

public enum Vocation {
    ANY("Any"),
    KNIGHT("Knight"),
    PALADIN("Paladin"),
    SORCERER("Sorcerer"),
    DRUID("Druid"),
    MONK("Monk");



    private final String displayName;

    Vocation(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}