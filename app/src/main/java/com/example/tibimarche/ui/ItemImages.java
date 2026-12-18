package com.example.tibimarche.ui;

import android.content.res.ColorStateList;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.bumptech.glide.Glide;
import com.example.tibimarche.R;

import java.util.Locale;

/**
 * Shows an item's picture (Item.img) with Glide. Glide also plays animated GIFs.
 *
 * Item.img can be:
 *  - a local path such as "items/abyss_hammer.gif": a picture inside the app (app/src/main/assets/items/)
 *  - an http(s) link: older items saved in Firebase may still have one
 */
public final class ItemImages {

    /** Where Android serves the files in app/src/main/assets/. */
    private static final String ASSETS = "file:///android_asset/";

    /** Local item pictures start with this (see assets/items.json). */
    private static final String LOCAL_FOLDER = "items/";

    private ItemImages() {
    }

    /** True for "items/..." paths (pictures inside the app). */
    public static boolean isLocal(@Nullable String img) {
        return img != null && img.startsWith(LOCAL_FOLDER);
    }

    /** True for http:// and https:// links. */
    public static boolean isHttp(@Nullable String img) {
        if (img == null) {
            return false;
        }
        String lower = img.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /** True if Glide can show this img: a local "items/" path or an http(s) link. */
    public static boolean isValid(@Nullable String img) {
        return isLocal(img) || isHttp(img);
    }

    /**
     * Loads img into the ImageView. Returns false (and empties the view) when img is not a
     * valid picture, so the caller can hide the view or show a placeholder.
     */
    public static boolean load(@NonNull ImageView view, @Nullable String img) {
        if (isLocal(img)) {
            Glide.with(view).load(ASSETS + img).into(view);   // e.g. file:///android_asset/items/axe.gif
            return true;
        }
        if (isHttp(img)) {
            Glide.with(view).load(img).into(view);            // links are loaded as they are
            return true;
        }
        Glide.with(view).clear(view);
        return false;
    }

    /**
     * For lists (RecyclerView cards): shows the item picture, or a grey placeholder icon when the item
     * has no valid img. The tint is only for the placeholder; it is removed for real pictures so their
     * colors are not changed. Works with recycled cards because it always sets both the image and the tint.
     */
    public static void loadOrPlaceholder(@NonNull ImageView view, @Nullable String img) {
        if (load(view, img)) {
            ImageViewCompat.setImageTintList(view, null);   // real picture: no tint
        } else {
            view.setImageResource(android.R.drawable.ic_menu_gallery);
            ImageViewCompat.setImageTintList(view,
                    ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), R.color.tm_text_muted)));
        }
    }
}
