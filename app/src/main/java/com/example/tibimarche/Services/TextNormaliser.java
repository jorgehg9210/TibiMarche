package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/** Same rule as the website's RequestRepository.Normalise: trimmed, lower case, inner spaces collapsed. */
public final class TextNormaliser {

    private TextNormaliser() {
    }

    @NonNull
    public static String normalise(@Nullable String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
