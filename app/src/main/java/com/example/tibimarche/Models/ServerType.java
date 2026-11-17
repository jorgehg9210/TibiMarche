package com.example.tibimarche.Models;


public enum ServerType {
    OPEN_PVP("Open PvP"),
    OPTIONAL_PVP("Optional PvP"),
    RETRO_OPEN_PVP("Retro Open PvP"),
    HARDCORE_PVP("Hardcore PvP"),
    RETRO_HARDCORE_PVP("Retro Hardcore PvP");

    private final String displayName;

    ServerType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
