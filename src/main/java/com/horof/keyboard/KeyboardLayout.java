package com.horof.keyboard;

import java.util.Set;

enum KeyboardLayout {
    PHONETIC("Phonetic · ফোনেটিক", null),
    PROBHAT("Probhat · প্রভাত", BanglaLayout.PROBHAT),
    NATIONAL("National · জাতীয়", BanglaLayout.NATIONAL),
    ENGLISH("English", null),
    BANGLA("Bangla letters", null);

    final String label;
    final BanglaLayout fixedLayout;

    KeyboardLayout(String label, BanglaLayout fixedLayout) {
        this.label = label;
        this.fixedLayout = fixedLayout;
    }

    KeyboardLayout swipeTarget(Set<String> enabled, int direction) {
        KeyboardLayout[] layouts = values();
        for (int step = 1; step < layouts.length; step++) {
            KeyboardLayout candidate = layouts[Math.floorMod(ordinal() + step * direction, layouts.length)];
            if (enabled.contains(candidate.name())) return candidate;
        }
        return this;
    }
}
