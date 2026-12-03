package com.example.tibimarche.Services;

import androidx.annotation.Nullable;

/**
 * Gold paid -> break-even price (CAD) -> price with a profit. Same as the website's GoldCalculator.
 * settings/goldRate is CAD per 1,000,000 gold.
 */
public final class GoldCalculator {

    public static final double GOLD_PER_RATE_UNIT = 1_000_000d;

    private GoldCalculator() {
    }

    /** Break-even price in CAD, or null when there is no gold rate. */
    @Nullable
    public static Double breakEven(long goldPaid, @Nullable Double ratePerUnit) {
        if (ratePerUnit == null || ratePerUnit <= 0) {
            return null;
        }
        return Math.round(goldPaid / GOLD_PER_RATE_UNIT * ratePerUnit * 100.0) / 100.0;
    }

    /** Break-even plus a profit percentage, in CAD. */
    public static double withProfit(double breakEven, double profitPercent) {
        return Math.round(breakEven * (1 + profitPercent / 100.0) * 100.0) / 100.0;
    }
}
