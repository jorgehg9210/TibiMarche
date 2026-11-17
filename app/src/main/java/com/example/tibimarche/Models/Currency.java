package com.example.tibimarche.Models;

import java.util.Map;

public enum Currency {
    CAD("Canadian Dollars"),
    USD("US Dollars"),
    MXN("Mexican Pesos"),
    BRL("Brazilian Reais"),
    EUR("Euros");

    private final String displayName;

    // 1 CAD = rateFromCad units of this currency. CAD itself is always 1.0.
    // volatile: the rate may be set from a Firestore callback thread and read from the UI thread.
    private volatile double rateFromCAD = 1.0;

    Currency(String displayName) {
        this.displayName = displayName;
    }

    // Returns how much of this currency equal $1 CAD
    public double getRate() {
        return rateFromCAD;
    }

    //Sets how much of this currency equal 1 CAD (Admin). CAD is fixed at 1.0
    public void setRate(double rateFromCAD) {
        if (this == CAD) {
            throw new IllegalArgumentException("The CAD rate is fixed at 1.0.");
        }
        if (rateFromCAD <= 0 || Double.isNaN(rateFromCAD) || Double.isInfinite(rateFromCAD)) {
            throw new IllegalArgumentException("Rate must be a positive number.");
        }
        this.rateFromCAD = rateFromCAD;
    }

    //Sets several rates at once, e.g. the map read from Firestore. CAD entries are ignored
    public static void setRates(Map<Currency, Double> rates) {
        for (Map.Entry<Currency, Double> entry : rates.entrySet()) {
            if (entry.getKey() != CAD && entry.getValue() != null) {
                entry.getKey().setRate(entry.getValue());
            }
        }
    }

    //Converts an amount in CAD into this currency (display and checkout only)
    public double convertFromCAD(double amountCAD) {
        return (amountCAD * rateFromCAD);
    }

    //returns the readable version of each
    @Override
    public String toString() {
        return displayName;
    }


}