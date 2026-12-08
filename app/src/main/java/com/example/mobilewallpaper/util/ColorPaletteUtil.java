package com.example.mobilewallpaper.util;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.palette.graphics.Palette;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Extracts a small, ordered set of prominent colors from a wallpaper bitmap using
 * AndroidX Palette, for the detail screen's color chips. Generation runs on a
 * Palette-managed background thread; the callback is delivered on the main thread.
 */
public final class ColorPaletteUtil {

    public interface Callback {
        void onColors(@NonNull List<Integer> colors);
    }

    private ColorPaletteUtil() {
    }

    public static void extract(@NonNull Bitmap bitmap, @NonNull Callback callback) {
        Palette.from(bitmap).maximumColorCount(24).generate(palette -> {
            List<Integer> colors = collect(palette);
            AppExecutors.get().mainThread().execute(() -> callback.onColors(colors));
        });
    }

    private static List<Integer> collect(Palette palette) {
        // Ordered, de-duplicated: the most useful swatches first.
        Set<Integer> ordered = new LinkedHashSet<>();
        if (palette != null) {
            addIfPresent(ordered, palette.getVibrantColor(0));
            addIfPresent(ordered, palette.getMutedColor(0));
            addIfPresent(ordered, palette.getDarkVibrantColor(0));
            addIfPresent(ordered, palette.getLightVibrantColor(0));
            addIfPresent(ordered, palette.getDarkMutedColor(0));
            addIfPresent(ordered, palette.getLightMutedColor(0));
            Palette.Swatch dominant = palette.getDominantSwatch();
            if (dominant != null) ordered.add(dominant.getRgb());
        }
        return new ArrayList<>(ordered);
    }

    private static void addIfPresent(Set<Integer> set, int color) {
        if (color != 0) set.add(color);
    }
}
