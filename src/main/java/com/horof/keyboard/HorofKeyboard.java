package com.horof.keyboard;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Build;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

import static com.horof.keyboard.Palette.*;

public final class HorofKeyboard extends InputMethodService {
    private enum Layer { LETTERS, SYMBOLS, EMOJI, NUMBER }

    private static final String[][] LATIN = {
        "q w e r t y u i o p".split(" "),
        "a s d f g h j k l".split(" "),
        "z x c v b n m".split(" ")
    };
    private static final String[][] BANGLA = {
        "অ আ ই ঈ উ ঊ ঋ এ ঐ ও ঔ".split(" "),
        "ক খ গ ঘ ঙ চ ছ জ ঝ ঞ".split(" "),
        "ট ঠ ড ঢ ণ ত থ দ ধ ন".split(" "),
        "প ফ ব ভ ম য র ল শ ষ স হ".split(" ")
    };
    private static final String[][] BANGLA_MORE = {
        "া ি ী ু ূ ৃ ে ৈ ো ৌ".split(" "),
        "্ ং ঃ ঁ ৎ ড় ঢ় য় ঽ ।".split(" "),
        "১ ২ ৩ ৪ ৫ ৬ ৭ ৮ ৯ ০".split(" ")
    };
    private static final String[][] SYMBOLS = {
        "1 2 3 4 5 6 7 8 9 0".split(" "),
        "@ # ৳ % & - + ( ) /".split(" "),
        "* : ; ! ? ' \" _ =".split(" ")
    };
    private static final String[][] EMOJI = {
        "😀 😄 😂 🥹 🙂 🙃 😉 😊 😍 🥰".split(" "),
        "😎 🤔 😭 😅 😴 😮 😢 😤 🙏 🤝".split(" "),
        "👍 👏 ❤️ 💚 ✨ 🎉 🔥 🌸 🌿 🇧🇩".split(" ")
    };
    private static final String[][] NUMBER = {
        "1 2 3".split(" "), "4 5 6".split(" "), "7 8 9".split(" ")
    };

    private KeyboardLayout mode = KeyboardLayout.PHONETIC;
    private Layer layer = Layer.LETTERS;
    private boolean shifted;
    private boolean banglaMore;
    private boolean fixedExtras;
    private boolean choosingLayout;
    private SharedPreferences preferences;
    private final SharedPreferences.OnSharedPreferenceChangeListener layoutPreferenceListener =
            (updated, key) -> {
                if (LayoutPreferences.SWIPE_LAYOUTS.equals(key)) render();
            };
    private boolean latinOnly;
    private int inputClass;
    private final StringBuilder raw = new StringBuilder();
    private List<String> candidates;
    private LinearLayout panel;
    private LinearLayout suggestions;
    private LinearLayout keys;

    @Override public void onCreate() {
        super.onCreate();
        preferences = LayoutPreferences.open(this);
        preferences.registerOnSharedPreferenceChangeListener(layoutPreferenceListener);
        String saved = preferences.getString(LayoutPreferences.LAST_LAYOUT, KeyboardLayout.PHONETIC.name());
        for (KeyboardLayout option : KeyboardLayout.values()) {
            if (option.name().equals(saved)) {
                mode = option;
                break;
            }
        }
    }

    @Override public void onDestroy() {
        preferences.unregisterOnSharedPreferenceChangeListener(layoutPreferenceListener);
        super.onDestroy();
    }

    @Override public View onCreateInputView() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(PANEL);
        int edgePadding = dp(this, 4);
        int bottomPadding = dp(this, 5);
        panel.setPadding(edgePadding, edgePadding, edgePadding, bottomPadding);
        panel.setOnApplyWindowInsetsListener((view, insets) -> {
            // The IME decor can already reserve bar space. Apply only insets it passes to this view.
            int insetBottom = bottomNavigationInset(insets);
            if (view.getPaddingBottom() != bottomPadding + insetBottom) {
                view.setPadding(edgePadding, edgePadding, edgePadding, bottomPadding + insetBottom);
            }
            return insets;
        });
        suggestions = new LinearLayout(this);
        suggestions.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(suggestions, new LinearLayout.LayoutParams(-1, dp(this, compact() ? 30 : 42)));
        keys = new LinearLayout(this);
        keys.setOrientation(LinearLayout.VERTICAL);
        panel.addView(keys);
        render();
        return panel;
    }

    @SuppressWarnings("deprecation")
    private int bottomNavigationInset(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            return insets.getInsets(WindowInsets.Type.navigationBars()
                    | WindowInsets.Type.captionBar()
                    | WindowInsets.Type.mandatorySystemGestures()
                    | WindowInsets.Type.displayCutout()).bottom;
        }
        int bottom = insets.getSystemWindowInsetBottom();
        if (Build.VERSION.SDK_INT == 29) {
            bottom = Math.max(bottom, insets.getMandatorySystemGestureInsets().bottom);
        }
        return bottom;
    }

    @Override public void onWindowShown() {
        super.onWindowShown();
        if (panel != null) panel.requestApplyInsets();
    }

    @Override public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        raw.setLength(0);
        shifted = false;
        banglaMore = false;
        fixedExtras = false;
        choosingLayout = false;
        int type = info.inputType;
        inputClass = type & InputType.TYPE_MASK_CLASS;
        int variation = type & InputType.TYPE_MASK_VARIATION;
        latinOnly = inputClass == InputType.TYPE_NULL || (inputClass == InputType.TYPE_CLASS_TEXT
                && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_URI
                || variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || (type & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0));
        boolean numeric = inputClass == InputType.TYPE_CLASS_NUMBER
                || inputClass == InputType.TYPE_CLASS_PHONE
                || inputClass == InputType.TYPE_CLASS_DATETIME;
        layer = numeric ? Layer.NUMBER : Layer.LETTERS;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        render();
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        finishWord();
        choosingLayout = false;
        super.onFinishInputView(finishingInput);
    }

    @Override public void onFinishInput() {
        raw.setLength(0);
        candidates = null;
        super.onFinishInput();
    }

    @Override public void onUpdateSelection(int oldStart, int oldEnd, int start, int end,
                                            int composingStart, int composingEnd) {
        super.onUpdateSelection(oldStart, oldEnd, start, end, composingStart, composingEnd);
        if (raw.length() > 0 && composingEnd >= 0
                && (start != composingEnd || end != composingEnd)) {
            finishWord();
            refreshSuggestions();
        }
    }

    private KeyboardLayout activeMode() {
        return latinOnly ? KeyboardLayout.ENGLISH : mode;
    }

    private boolean compact() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private void render() {
        if (panel == null) return;
        keys.removeAllViews();
        refreshSuggestions();
        if (choosingLayout) {
            renderLayoutPicker();
            return;
        }
        if (layer == Layer.NUMBER) {
            renderNumber();
            return;
        }
        if (layer == Layer.SYMBOLS || layer == Layer.EMOJI) {
            for (String[] row : layer == Layer.SYMBOLS ? SYMBOLS : EMOJI) addCharacters(row);
            LinearLayout editing = row();
            iconKey(editing, R.drawable.ms_arrow_back, "Move cursor left", 1, UTILITY, () -> moveCursor(KeyEvent.KEYCODE_DPAD_LEFT));
            key(editing, ".", "Period", 1, KEY, () -> type("."));
            iconKey(editing, R.drawable.ms_arrow_forward, "Move cursor right", 1, UTILITY, () -> moveCursor(KeyEvent.KEYCODE_DPAD_RIGHT));
            deleteKey(editing);
        } else if (activeMode().fixedLayout != null) {
            BanglaLayout layout = activeMode().fixedLayout;
            for (String[] row : fixedExtras ? layout.extras : layout.rows(shifted)) addCharacters(row);
        } else if (activeMode() == KeyboardLayout.BANGLA) {
            for (String[] row : banglaMore ? BANGLA_MORE : BANGLA) addCharacters(row);
        } else {
            addCharacters(LATIN[0]);
            LinearLayout middle = row();
            middle.setPadding(dp(this, 15), 0, dp(this, 15), 0);
            addCharacters(middle, LATIN[1]);
            LinearLayout bottom = row();
            shiftKey(bottom);
            addCharacters(bottom, LATIN[2]);
            deleteKey(bottom);
        }
        renderFooter();
    }

    private void renderFooter() {
        LinearLayout footer = row();
        key(footer, layer == Layer.LETTERS ? "123" : "ABC", "Toggle symbols", 1.15f, UTILITY,
                () -> showLayer(layer == Layer.LETTERS ? Layer.SYMBOLS : Layer.LETTERS));
        if (!latinOnly) {
            iconKey(footer, R.drawable.ms_mood, "Toggle emoji", 0.85f, layer == Layer.EMOJI ? LIME : UTILITY,
                    () -> showLayer(layer == Layer.EMOJI ? Layer.LETTERS : Layer.EMOJI));
        }
        boolean fixedLetters = layer == Layer.LETTERS && activeMode().fixedLayout != null;
        if (fixedLetters) {
            if (!fixedExtras) shiftKey(footer);
            key(footer, fixedExtras ? "অ" : "আরও", fixedExtras ? "Back to letters" : "More Bangla characters",
                    1.1f, fixedExtras ? LIME : UTILITY, () -> {
                        fixedExtras = !fixedExtras;
                        shifted = false;
                        render();
                    });
        } else if (activeMode() == KeyboardLayout.BANGLA && layer == Layer.LETTERS) {
            key(footer, banglaMore ? "ক" : "◌া", "Toggle Bangla letters and marks", 1, UTILITY, () -> {
                banglaMore = !banglaMore;
                render();
            });
        } else {
            key(footer, ",", "Comma", 0.8f, KEY, () -> type(","));
        }
        String spaceLabel = activeMode() == KeyboardLayout.ENGLISH ? "Space" : "স্পেস";
        boolean canSwipe = !latinOnly
                && mode.swipeTarget(LayoutPreferences.swipeLayouts(preferences), 1) != mode;
        TextView spacebar = key(footer, spaceLabel,
                canSwipe ? "Space. Swipe left or right to change layout" : "Space", 3.4f, KEY,
                () -> type(" "));
        if (canSwipe) {
            spacebar.setPadding(dp(this, 4), 0, dp(this, 4), 0);
            spacebar.setCompoundDrawables(
                    symbol(this, R.drawable.ms_chevron_left, 16, MUTED), null,
                    symbol(this, R.drawable.ms_chevron_right, 16, MUTED), null);
            spacebar.setOnTouchListener(new SpacebarGesture(this::swipeLayout));
        }
        if (fixedLetters || (activeMode() == KeyboardLayout.BANGLA && layer == Layer.LETTERS)) deleteKey(footer);
        else key(footer, activeMode() == KeyboardLayout.ENGLISH ? "." : "।", "Full stop", 0.8f, KEY,
                () -> type(activeMode() == KeyboardLayout.ENGLISH ? "." : "।"));
        enterKey(footer);
    }

    private void renderNumber() {
        for (String[] characters : NUMBER) addCharacters(characters);
        LinearLayout last = row();
        key(last, "0", "Zero", 1, KEY, () -> type("0"));
        if (inputClass == InputType.TYPE_CLASS_PHONE) {
            for (String mark : new String[]{"+", "*", "#"}) {
                key(last, mark, mark, 1, UTILITY, () -> type(mark));
            }
        } else {
            key(last, inputClass == InputType.TYPE_CLASS_DATETIME ? "/" : ".", "Separator",
                    1, UTILITY, () -> type(inputClass == InputType.TYPE_CLASS_DATETIME ? "/" : "."));
            key(last, "-", "Minus", 1, UTILITY, () -> type("-"));
        }
        deleteKey(last);
        enterKey(last);
    }

    private void refreshSuggestions() {
        if (suggestions == null) return;
        suggestions.removeAllViews();
        candidates = Phonetic.candidates(raw.toString());
        if (!latinOnly && layer != Layer.NUMBER) {
            TextView language = iconKey(suggestions, choosingLayout ? R.drawable.ms_close : R.drawable.ms_keyboard,
                    choosingLayout ? "Close layout picker" : "Choose layout. " + activeMode().label,
                    0, UTILITY, this::toggleLayoutPicker);
            language.setOnLongClickListener(view -> {
                android.view.inputmethod.InputMethodManager manager =
                        getSystemService(android.view.inputmethod.InputMethodManager.class);
                manager.showInputMethodPicker();
                return true;
            });
        }
        if (choosingLayout || candidates.isEmpty()) {
            TextView label = new TextView(this);
            label.setText(choosingLayout ? "Choose layout" : layer == Layer.NUMBER ? "Numbers" : layer == Layer.SYMBOLS ? "Symbols"
                    : layer == Layer.EMOJI ? "Emoji" : activeMode().label);
            label.setTextColor(MUTED);
            label.setTextSize(13);
            label.setGravity(Gravity.CENTER);
            suggestions.addView(label, new LinearLayout.LayoutParams(0, -1, 1));
        } else {
            for (int index = 0; index < candidates.size(); index++) {
                String word = candidates.get(index);
                key(suggestions, word, word, 1, index == 0 ? LIME : KEY, () -> selectWord(word));
            }
        }
        iconKey(suggestions, R.drawable.ms_keyboard_hide, "Hide keyboard", 0, UTILITY, () -> requestHideSelf(0));
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        keys.addView(row, new LinearLayout.LayoutParams(-1, dp(this, compact() ? 35 : 47)));
        return row;
    }

    private void addCharacters(String[] characters) { addCharacters(row(), characters); }

    private void addCharacters(LinearLayout row, String[] characters) {
        KeyboardLayout currentMode = activeMode();
        boolean uppercase = shifted && layer == Layer.LETTERS
                && (currentMode == KeyboardLayout.ENGLISH || currentMode == KeyboardLayout.PHONETIC);
        for (String character : characters) {
            String value = uppercase
                    ? character.toUpperCase(Locale.ROOT) : character;
            int category = Character.getType(value.codePointAt(0));
            boolean mark = category == Character.NON_SPACING_MARK || category == Character.COMBINING_SPACING_MARK;
            String label = mark ? "◌" + value : value;
            String description = value;
            if ("\u200C".equals(value)) {
                label = "NJ";
                description = "Zero-width non-joiner";
            } else if ("\u200D".equals(value)) {
                label = "J";
                description = "Zero-width joiner";
            } else if ("্".equals(value)) {
                description = "হসন্ত";
            }
            key(row, label, description, 1, KEY, () -> {
                type(value);
                if (shifted) {
                    shifted = false;
                    render();
                }
            });
        }
    }

    private TextView key(LinearLayout row, String label, String description, float weight,
                         int color, Runnable action) {
        TextView key = new TextView(this);
        key.setText(label);
        key.setContentDescription(description);
        key.setGravity(Gravity.CENTER);
        key.setSingleLine(true);
        key.setEllipsize(TextUtils.TruncateAt.END);
        key.setTextColor(color == LIME ? INK : WHITE);
        key.setTextSize(label.length() > 3 ? 14 : 17);
        key.setTypeface(Typeface.DEFAULT, color == LIME ? Typeface.BOLD : Typeface.NORMAL);
        key.setBackground(surface(this, color, 8));
        key.setOnClickListener(view -> action.run());
        key.setFocusable(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(weight == 0 ? dp(this, 40) : 0,
                -1, weight);
        params.setMargins(dp(this, 2), dp(this, 2), dp(this, 2), dp(this, 2));
        row.addView(key, params);
        return key;
    }

    private TextView iconKey(LinearLayout row, int resource, String description, float weight,
                             int color, Runnable action) {
        TextView view = key(row, "", description, weight, color, action);
        view.setForegroundGravity(Gravity.CENTER);
        view.setForeground(symbol(this, resource, 24, color == LIME ? INK : WHITE));
        return view;
    }

    private void shiftKey(LinearLayout row) {
        iconKey(row, R.drawable.ms_shift, shifted ? "Shift on" : "Shift", 1.4f, shifted ? LIME : UTILITY, () -> {
            shifted = !shifted;
            render();
        });
    }

    private void deleteKey(LinearLayout row) {
        iconKey(row, R.drawable.ms_backspace, "Backspace", 1.4f, UTILITY, this::backspace);
    }

    private void enterKey(LinearLayout row) {
        iconKey(row, R.drawable.ms_keyboard_return, "Enter", 1.25f, LIME, () -> {
            finishWord();
            if (!sendDefaultEditorAction(true)) sendKeyChar('\n');
            refreshSuggestions();
        });
    }

    private void toggleLayoutPicker() {
        choosingLayout = !choosingLayout;
        render();
    }

    private void renderLayoutPicker() {
        LinearLayout options = null;
        KeyboardLayout[] modes = KeyboardLayout.values();
        for (int index = 0; index < modes.length; index++) {
            if (index % 2 == 0) options = row();
            KeyboardLayout option = modes[index];
            boolean selected = option == mode;
            key(options, option.label, selected ? option.label + ", selected" : option.label, 1,
                    selected ? LIME : KEY, () -> selectLayout(option));
        }
    }

    private void swipeLayout(int direction) {
        KeyboardLayout target = mode.swipeTarget(LayoutPreferences.swipeLayouts(preferences), direction);
        if (target != mode) selectLayout(target);
    }

    private void selectLayout(KeyboardLayout option) {
        choosingLayout = false;
        if (option == mode) {
            render();
            return;
        }
        mode = option;
        preferences.edit().putString(LayoutPreferences.LAST_LAYOUT, option.name()).apply();
        banglaMore = false;
        fixedExtras = false;
        showLayer(Layer.LETTERS);
    }

    private void showLayer(Layer next) {
        finishWord();
        shifted = false;
        fixedExtras = false;
        layer = next;
        render();
    }

    private void type(String value) {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        if (inputClass == InputType.TYPE_NULL && value.length() == 1 && value.charAt(0) < 128) {
            sendKeyChar(value.charAt(0));
        } else if (layer == Layer.LETTERS && activeMode() == KeyboardLayout.PHONETIC && value.matches("[A-Za-z]")) {
            if (raw.length() == 64) finishWord();
            raw.append(value);
            updateWord(connection);
        } else {
            finishWord();
            connection.commitText(value, 1);
        }
        refreshSuggestions();
    }

    private void updateWord(InputConnection connection) {
        String word = Phonetic.candidates(raw.toString()).get(0);
        if (!connection.setComposingText(word, 1)) {
            connection.commitText(raw.toString(), 1);
            raw.setLength(0);
        }
    }

    private void selectWord(String word) {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null || raw.length() == 0) return;
        connection.commitText(word + " ", 1);
        raw.setLength(0);
        refreshSuggestions();
    }

    private void finishWord() {
        if (raw.length() == 0) return;
        raw.setLength(0);
        InputConnection connection = getCurrentInputConnection();
        if (connection != null) connection.finishComposingText();
    }

    private void backspace() {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        if (raw.length() > 0) {
            raw.deleteCharAt(raw.length() - 1);
            if (raw.length() == 0) {
                connection.commitText("", 1);
            } else {
                updateWord(connection);
            }
        } else {
            CharSequence selection = latinOnly ? null : connection.getSelectedText(0);
            if (latinOnly || !TextUtils.isEmpty(selection)) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
            } else {
                CharSequence before = connection.getTextBeforeCursor(128, 0);
                if (TextUtils.isEmpty(before)) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
                } else {
                    deleteBeforeCursor(connection, before);
                }
            }
        }
        refreshSuggestions();
    }

    private void deleteBeforeCursor(InputConnection connection, CharSequence before) {
        int last = Character.codePointBefore(before, before.length());
        boolean bangla = Character.UnicodeBlock.of(last) == Character.UnicodeBlock.BENGALI;
        boolean banglaJoiner = (last == 0x200C || last == 0x200D) && before.length() > 1
                && Character.UnicodeBlock.of(Character.codePointBefore(before, before.length() - 1))
                == Character.UnicodeBlock.BENGALI;
        if (bangla || banglaJoiner) {
            connection.deleteSurroundingTextInCodePoints(1, 0);
        } else {
            android.icu.text.BreakIterator iterator =
                    android.icu.text.BreakIterator.getCharacterInstance(Locale.ROOT);
            iterator.setText(before.toString());
            connection.deleteSurroundingText(before.length() - iterator.preceding(before.length()), 0);
        }
    }

    private void moveCursor(int keyCode) {
        finishWord();
        sendDownUpKeyEvents(keyCode);
        refreshSuggestions();
    }
}
