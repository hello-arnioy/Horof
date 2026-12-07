package com.horof.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

final class LayoutPreferences {
    static final String LAST_LAYOUT = "last_layout";
    static final String SWIPE_LAYOUTS = "swipe_layouts";

    private LayoutPreferences() {}

    static SharedPreferences open(Context context) {
        return context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE);
    }

    static Set<String> swipeLayouts(SharedPreferences preferences) {
        Set<String> selected = preferences.getStringSet(SWIPE_LAYOUTS, null);
        if (selected != null) return selected;

        Set<String> defaults = new HashSet<>();
        for (KeyboardLayout layout : KeyboardLayout.values()) defaults.add(layout.name());
        return defaults;
    }
}
