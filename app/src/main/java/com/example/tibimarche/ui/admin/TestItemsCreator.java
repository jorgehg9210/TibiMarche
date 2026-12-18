package com.example.tibimarche.ui.admin;

import androidx.annotation.NonNull;

import com.example.tibimarche.Services.ItemRepository;
import com.example.tibimarche.Services.ServerList;
import com.example.tibimarche.data.ItemCatalog;
import com.example.tibimarche.models.Item;
import com.example.tibimarche.models.Vocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * TEST DATA (debug builds only): creates random items in the store, as the signed-in admin.
 * The admin Menu shows a "Create 50 test items" button only in debug builds (AdminMenuSheet).
 *
 * Each item is a random item from the catalog (assets/items.json) with its picture, description,
 * level and vocations, on a random server, with a random price (1.00 to 150.00 CAD) and a random
 * amount of gold paid. It is saved with ItemRepository.add(), the same code as the Add Item screen,
 * so the items are normal "Available" items that the website can read too.
 *
 * The items are added ONE AFTER THE OTHER (the next one starts when the last one is saved), so each
 * one gets its own id from the meta/nextItemId counter.
 * Note: we do NOT ask the website to email buyers with matching requests, because these are test items.
 */
public final class TestItemsCreator {

    /** Called when everything is done (or stopped by an error). */
    public interface Callback {
        void onDone(int created, @NonNull String message);
    }

    private final ItemRepository itemRepository = new ItemRepository();
    private final Random random = new Random();

    private final List<Item> catalog;
    private final String adminUid;
    private final int total;
    private final Callback callback;
    private int created = 0;

    public TestItemsCreator(int total, @NonNull String adminUid, @NonNull Callback callback) {
        this.catalog = ItemCatalog.getAll();
        this.total = total;
        this.adminUid = adminUid;
        this.callback = callback;
    }

    /** Starts creating the items. */
    public void start() {
        if (catalog.isEmpty()) {
            callback.onDone(0, "The item catalog is empty.");
            return;
        }
        addNext();
    }

    /** Adds one random item, and when it is saved, the next one. */
    private void addNext() {
        if (created >= total) {
            callback.onDone(created, created + " test items created.");
            return;
        }
        itemRepository.add(randomItem(), (ok, message, itemId) -> {
            if (!ok) {
                // Stop at the first error (for example no connection or no permission).
                callback.onDone(created, "Stopped after " + created + " items: " + message);
                return;
            }
            created++;
            addNext();
        });
    }

    /** Makes one random item, filled the same way the Add Item form fills it from the catalog. */
    @NonNull
    private ItemRepository.NewItem randomItem() {
        Item item = catalog.get(random.nextInt(catalog.size()));
        String server = ServerList.ALL.get(random.nextInt(ServerList.ALL.size()));

        // Level 0 in the catalog means "no level needed"; the store only accepts 1 to 5000.
        int level = Math.max(item.getLevel(), 1);

        // Vocations from the catalog; if there are none, the item is for everyone.
        List<Vocation> vocations = new ArrayList<>(item.getVocations());
        if (vocations.isEmpty()) {
            vocations.add(Vocation.ANY);
        }

        // Random price from 1.00 to 150.00 CAD (rounded to cents),
        // and random gold paid from 10,000 to 5,000,000 (rounded to the thousand).
        double price = Math.round((1 + random.nextDouble() * 149) * 100) / 100.0;
        long goldPaid = (10 + random.nextInt(4991)) * 1000L;

        return new ItemRepository.NewItem(item.getName(), server, level, goldPaid, price,
                item.getImg() == null ? "" : item.getImg(),
                item.getDescription() == null ? "" : item.getDescription(),
                vocations, adminUid);
    }
}
