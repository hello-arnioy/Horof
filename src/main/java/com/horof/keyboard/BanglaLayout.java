package com.horof.keyboard;

enum BanglaLayout {
    // Probhat follows xkeyboard-config's in(ben_probhat).
    PROBHAT(
            new String[]{
                "\u200D ১ ২ ৩ ৪ ৫ ৬ ৭ ৮ ৯ ০ - =",
                "দ ূ ী র ট এ ু ি ও প ে ো",
                "া স ড ত গ হ জ ক ল ; ' \u200C",
                "\u09DF শ চ আ ব ন ম , । ্"
            },
            new String[]{
                "~ ! @ # ৳ % ^ ঞ ৎ ( ) _ +",
                "ধ ঊ ঈ \u09DC ঠ ঐ উ ই ঔ ফ ৈ ৌ",
                "অ ষ ঢ থ ঘ ঃ ঝ খ ং : \" ॥",
                "য \u09DD ছ ঋ ভ ণ ঙ ৃ ঁ ?"
            },
            new String[]{
                "ঌ ৠ ৡ ৢ ৣ ৄ ৗ ঽ ়",
                "৴ ৵ ৶ ৷ ৸ ৹ ৺ ৲ ₹"
            }),

    // National follows the classic Bangladesh layout in xkeyboard-config's bd(basic).
    NATIONAL(
            new String[]{
                "` ১ ২ ৩ ৪ ৫ ৬ ৭ ৮ ৯ ০ - =",
                "ঙ য ড প ট চ জ হ গ \u09DC [ ]",
                "ৃ ু ি ব ্ া ক ত দ ; ' \\",
                "ঁ ো ে র ন স ম , . /"
            },
            new String[]{
                "~ ! @ # $ % ^ & * ( ) _ +",
                "ং \u09DF ঢ ফ ঠ ছ ঝ ঞ ঘ \u09DD { }",
                "ৗ ূ ী ভ । অ খ থ ধ : \" |",
                "ঃ ৌ ৈ ল ণ ষ শ < > ?"
            },
            new String[]{
                "আ ই ঈ উ ঊ ঋ এ ঐ ও ঔ",
                "ৎ ঌ ৠ ৡ ৢ ৣ ৄ ৰ ৱ ঽ",
                "॥ ় \u200C \u200D ं ৺ ৳ ৲ ৴ ৵ ৶",
                "৷ ৸ ৹"
            });

    private final String[][] base;
    private final String[][] shift;
    final String[][] extras;

    BanglaLayout(String[] base, String[] shift, String[] extras) {
        this.base = splitRows(base);
        this.shift = splitRows(shift);
        this.extras = splitRows(extras);
    }

    String[][] rows(boolean shifted) {
        return shifted ? shift : base;
    }

    private static String[][] splitRows(String[] source) {
        String[][] rows = new String[source.length][];
        for (int index = 0; index < source.length; index++) {
            rows[index] = source[index].split(" ");
        }
        return rows;
    }
}
