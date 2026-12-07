package com.horof.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;

final class Palette {
    static final int PAPER = 0xFFF5F3E8;
    static final int INK = 0xFF173C35;
    static final int PANEL = 0xFF102E29;
    static final int KEY = 0xFF254740;
    static final int UTILITY = 0xFF375A51;
    static final int LIME = 0xFFD3ED9C;
    static final int WHITE = 0xFFF6FAF0;
    static final int MUTED = 0xFFB7CCBF;

    private Palette() {}

    static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    static GradientDrawable shape(Context context, int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(context, radius));
        return background;
    }

    static Drawable symbol(Context context, int resource, int size, int tint) {
        Drawable icon = context.getDrawable(resource).mutate();
        icon.setTint(tint);
        icon.setBounds(0, 0, dp(context, size), dp(context, size));
        return icon;
    }

    static RippleDrawable surface(Context context, int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x33000000),
                shape(context, color, radius), shape(context, 0xFFFFFFFF, radius));
    }
}
