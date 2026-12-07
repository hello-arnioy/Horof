package com.horof.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Set;

import static com.horof.keyboard.Palette.*;

public final class SetupActivity extends Activity {
    private InputMethodManager manager;
    private TextView enable;
    private TextView choose;
    private TextView status;
    private EditText practice;

    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        manager = getSystemService(InputMethodManager.class);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        LinearLayout page = column();
        page.setPadding(dp(this, 24), dp(this, 24), dp(this, 24), dp(this, 28));
        scroll.addView(page);
        if (Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout());
                int keyboard = insets.getInsets(WindowInsets.Type.ime()).bottom;
                scroll.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard));
                return insets;
            });
        }

        LinearLayout hero = column();
        hero.setBackground(shape(this, INK, 24));
        hero.setPadding(dp(this, 22), dp(this, 20), dp(this, 22), dp(this, 20));
        add(page, hero, 0);
        TextView wordmark = text("হরফ", 42, LIME, true);
        wordmark.setContentDescription("Horof");
        add(hero, wordmark, 0);
        add(hero, text("Horof Keyboard", 24, WHITE, true), 0);
        add(hero, text("Type Bangla with English letters.", 15, MUTED, false), 6);

        add(page, text("Set up your keyboard", 22, INK, true), 25);
        status = text("", 14, INK, false);
        add(page, status, 6);
        enable = button("1. Enable in Android Settings", R.drawable.ms_settings, INK, WHITE, () ->
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        add(page, enable, 12);
        choose = button("2. Select Horof", R.drawable.ms_keyboard, LIME, INK, () -> manager.showInputMethodPicker());
        add(page, choose, 8);

        add(page, text("Typing preferences", 22, INK, true), 22);
        add(page, button("Spacebar swipe layouts", R.drawable.ms_keyboard, 0xFFFFFFFF, INK,
                this::showSwipeLayoutSettings), 8);

        add(page, text("Try it here", 22, INK, true), 22);
        TextView example = text("ami banglay likhi  →  আমি বাংলায় লিখি", 15, INK, false);
        add(page, example, 5);
        practice = new EditText(this);
        practice.setId(View.generateViewId());
        practice.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        practice.setGravity(Gravity.TOP | Gravity.START);
        practice.setTextColor(INK);
        practice.setHintTextColor(0xFF4B675E);
        practice.setTextSize(18);
        practice.setHint("Type here");
        practice.setMinHeight(dp(this, 104));
        practice.setPadding(dp(this, 15), dp(this, 13), dp(this, 15), dp(this, 13));
        practice.setBackground(shape(this, 0xFFFFFFFF, 14));
        add(page, practice, 10);
        add(page, text("Swipe the spacebar to switch layouts, or tap the keyboard icon to choose one directly.",
                14, INK, false), 12);
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && status != null) refreshStatus();
    }

    private void refreshStatus() {
        ComponentName service = new ComponentName(this, HorofKeyboard.class);
        boolean enabled = false;
        for (InputMethodInfo method : manager.getEnabledInputMethodList()) {
            if (service.equals(method.getComponent())) {
                enabled = true;
                break;
            }
        }
        String chosen = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean selected = chosen != null && service.equals(ComponentName.unflattenFromString(chosen));
        status.setText(selected ? "Horof is selected." : enabled
                ? "Horof is enabled. Select it to begin." : "Enable Horof, then select it as your keyboard.");
        choose.setEnabled(enabled);
        choose.setAlpha(enabled ? 1f : 0.55f);
        enable.setText(enabled ? "Open keyboard settings" : "1. Enable in Android Settings");
        choose.setText(selected ? "Change keyboard" : "2. Select Horof");
    }

    private void showSwipeLayoutSettings() {
        SharedPreferences preferences = LayoutPreferences.open(this);
        Set<String> selected = new HashSet<>(LayoutPreferences.swipeLayouts(preferences));
        KeyboardLayout[] layouts = KeyboardLayout.values();
        String[] labels = new String[layouts.length];
        boolean[] checked = new boolean[layouts.length];
        for (int index = 0; index < layouts.length; index++) {
            labels[index] = layouts[index].label;
            checked[index] = selected.contains(layouts[index].name());
        }

        new AlertDialog.Builder(this)
                .setTitle("Spacebar swipe layouts")
                .setMultiChoiceItems(labels, checked, (dialog, index, enabled) -> {
                    String name = layouts[index].name();
                    if (enabled) selected.add(name);
                    else selected.remove(name);
                })
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) ->
                        preferences.edit().putStringSet(LayoutPreferences.SWIPE_LAYOUTS, selected).apply())
                .show();
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(String content, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private TextView button(String label, int icon, int fill, int color, Runnable action) {
        TextView view = text(label, 15, color, true);
        view.setMinHeight(dp(this, 48));
        view.setPadding(dp(this, 14), 0, dp(this, 14), 0);
        view.setCompoundDrawablePadding(dp(this, 8));
        view.setCompoundDrawablesRelative(symbol(this, icon, 20, color), null, null, null);
        view.setGravity(Gravity.CENTER);
        view.setBackground(surface(this, fill, 12));
        view.setFocusable(true);
        view.setOnClickListener(clicked -> action.run());
        return view;
    }

    private void add(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(this, top);
        parent.addView(view, params);
    }
}
