package com.example.tibimarche.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.Services.TextNormaliser;
import com.example.tibimarche.models.Item;
import com.example.tibimarche.models.Vocation;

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
import java.util.Locale;

/**
 * The item catalog: every item the store knows about, read from assets/items.json
 * (only weapons for now; other equipment will be added to the same file).
 *
 * The file is read ONCE, when the app starts (TibiaMarcheApp calls {@link #load}), and the list is kept
 * in memory. After that, any code can use the static methods, for example ItemNameList.
 *
 * Catalog items only have name, description, img, level and vocations. The store fields
 * (price, server, gold paid...) are typed by the admin on the Add Item screen.
 *
 * Not to be confused with Services/ItemRepository, which reads and writes the items for sale in Firebase.
 */
public final class ItemCatalog {

    private static final String FILE_NAME = "items.json";

    /** Filled by load(); null until then. */
    private static List<Item> items;

    private ItemCatalog() {
        // only static methods: no objects of this class
    }

    /** Reads assets/items.json. Called once from TibiaMarcheApp.onCreate(); later calls do nothing. */
    public static void load(@NonNull Context context) {
        if (items != null) {
            return;   // already loaded
        }
        List<Item> list = readFile(context.getApplicationContext());

        // Sort by name (not case-sensitive) so dropdowns are in alphabetical order.
        Collections.sort(list, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        items = Collections.unmodifiableList(list);
    }

    /**
     * Every catalog item, sorted by name.
     * Treat these items as read-only templates: don't change them with their setters.
     */
    @NonNull
    public static List<Item> getAll() {
        if (items == null) {
            throw new IllegalStateException("ItemCatalog.load() must run first (it runs in TibiaMarcheApp).");
        }
        return items;
    }

    /**
     * Catalog items that match the filters. Pass null (or 0 for maxLevel) to skip a filter.
     *
     * @param vocation only items this vocation can use
     * @param maxLevel only items that need this level or less
     * @param search   part of the name, not case-sensitive
     */
    @NonNull
    public static List<Item> filter(@Nullable Vocation vocation, int maxLevel, @Nullable String search) {
        String text = TextNormaliser.normalise(search);
        List<Item> result = new ArrayList<>();

        for (Item item : getAll()) {
            if (vocation != null && !item.canBeUsedBy(vocation)) continue;
            if (maxLevel > 0 && item.getLevel() > maxLevel) continue;
            if (!text.isEmpty() && !TextNormaliser.normalise(item.getName()).contains(text)) continue;
            result.add(item);
        }
        return result;
    }

    /** The catalog item with this name (ignores case and extra spaces), or null if there is none. */
    @Nullable
    public static Item findByName(@Nullable String name) {
        String wanted = TextNormaliser.normalise(name);
        for (Item item : getAll()) {
            if (TextNormaliser.normalise(item.getName()).equals(wanted)) {
                return item;
            }
        }
        return null;
    }

    /**
     * Turns the JSON vocation words ("knight", "paladin", ...) into Vocation values.
     * When all five are listed the item is for everyone, so the result is just [ANY].
     */
    @NonNull
    static List<Vocation> toVocations(@NonNull JSONArray words) throws JSONException {
        List<Vocation> vocations = new ArrayList<>();
        for (int i = 0; i < words.length(); i++) {
            // "knight" -> Vocation.KNIGHT. An unknown word throws, so a typo in items.json is noticed.
            vocations.add(Vocation.valueOf(words.getString(i).trim().toUpperCase(Locale.ROOT)));
        }

        // Every vocation except ANY itself (KNIGHT, PALADIN, SORCERER, DRUID, MONK).
        int realVocations = Vocation.values().length - 1;
        if (vocations.contains(Vocation.ANY) || vocations.size() >= realVocations) {
            vocations.clear();
            vocations.add(Vocation.ANY);
        }
        return vocations;
    }

    /** Reads and parses items.json into Items. */
    @NonNull
    private static List<Item> readFile(@NonNull Context context) {
        List<Item> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(readAsset(context));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                list.add(new Item(
                        o.getString("name"),
                        o.optString("description", ""),
                        o.optString("img", ""),
                        o.optInt("level", 0),
                        toVocations(o.getJSONArray("vocations"))
                ));
            }
        } catch (IOException | JSONException | IllegalArgumentException e) {
            // The file ships inside the app, so this only happens if items.json is broken.
            throw new RuntimeException("Could not read " + FILE_NAME, e);
        }
        return list;
    }

    /** The whole asset file as text. */
    @NonNull
    private static String readAsset(@NonNull Context context) throws IOException {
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
