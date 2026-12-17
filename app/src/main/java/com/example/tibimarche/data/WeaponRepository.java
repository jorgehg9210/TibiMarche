package com.example.tibimarche.data;

import android.content.Context;

import com.example.tibimarche.models.Weapon;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class WeaponRepository {

    private static final String FILE_NAME = "weapons.json";
    private static List<Weapon> cache;   // loaded on the first call

    private final Context context;

    public WeaponRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /** All weapons, sorted by name. */
    public List<Weapon> getAll() {
        if (cache == null) {
            cache = Collections.unmodifiableList(load());
        }
        return cache;
    }

    /**
     * Weapons that match the filters. Pass null (or 0 for maxLevel) to skip a filter.
     *
     * @param vocation "knight", "paladin", "sorcerer", "druid" or "monk"
     * @param maxLevel only weapons that need this level or less
     * @param search   part of the name, not case-sensitive
     */
    public List<Weapon> filter(String vocation, int maxLevel, String search) {
        List<Weapon> result = new ArrayList<>();
        String text = (search == null) ? "" : search.trim().toLowerCase();

        for (Weapon w : getAll()) {
            if (vocation != null && !w.isForVocation(vocation)) continue;
            if (maxLevel > 0 && w.getLevel() > maxLevel) continue;
            if (!text.isEmpty() && !w.getName().toLowerCase().contains(text)) continue;
            result.add(w);
        }
        return result;
    }

    /** The weapon with this exact name, or null if it isn't in the catalog. */
    public Weapon findByName(String name) {
        for (Weapon w : getAll()) {
            if (w.getName().equalsIgnoreCase(name)) return w;
        }
        return null;
    }

    private List<Weapon> load() {
        List<Weapon> weapons = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(readAsset());
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);

                JSONArray vocArray = o.getJSONArray("vocations");
                List<String> vocations = new ArrayList<>();
                for (int v = 0; v < vocArray.length(); v++) {
                    vocations.add(vocArray.getString(v));
                }

                weapons.add(new Weapon(
                        o.getString("name"),
                        o.optString("description", ""),
                        vocations,
                        o.optInt("level", 0),
                        o.getString("image")
                ));
            }
        } catch (IOException | JSONException e) {
            throw new RuntimeException("Could not read " + FILE_NAME, e);
        }
        return weapons;
    }

    private String readAsset() throws IOException {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = context.getAssets().open(FILE_NAME);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}