package com.horof.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class Phonetic {
    private static final Map<String, String> WORDS = new LinkedHashMap<>();
    private static final Map<String, String> CONSONANTS = new LinkedHashMap<>();
    private static final Map<String, String[]> VOWELS = new LinkedHashMap<>();

    static {
        add(WORDS, "ami=আমি amar=আমার amra=আমরা amader=আমাদের tumi=তুমি tomar=তোমার "
                + "apni=আপনি apnar=আপনার apnara=আপনারা bangla=বাংলা banglay=বাংলায় bangladesh=বাংলাদেশ "
                + "bhalo=ভালো valo=ভালো bhalobashi=ভালোবাসি valobashi=ভালোবাসি achi=আছি achho=আছো "
                + "acho=আছো accho=আছো achen=আছেন kemon=কেমন ami=আমি "
                + "dhonnobad=ধন্যবাদ dhonyobad=ধন্যবাদ shubho=শুভ shuvo=শুভ sokal=সকাল "
                + "shokal=সকাল rat=রাত raat=রাত rater=রাতের assalamu=আসসালামু alaikum=আলাইকুম "
                + "nomoskar=নমস্কার bondhu=বন্ধু bondhura=বন্ধুরা bondhutto=বন্ধুত্ব "
                + "dhaka=ঢাকা chattogram=চট্টগ্রাম gram=গ্রাম shohor=শহর "
                + "aj=আজ aaj=আজ kal=কাল ekhon=এখন pore=পরে abar=আবার asbo=আসবো "
                + "jabo=যাবো jete=যেতে kotha=কথা kothay=কোথায় ki=কি kii=কী ke=কে "
                + "keno=কেন na=না ha=হ্যাঁ hay=হয় hote=হতে holo=হলো "
                + "chai=চাই cha=চা khai=খাই khabo=খাবো khabar=খাবার pani=পানি jol=জল "
                + "lekha=লেখা likhi=লিখি likhte=লিখতে pori=পড়ি pora=পড়া pari=পারি "
                + "korbo=করবো kori=করি koro=করো korte=করতে kore=করে korechi=করেছি "
                + "shopno=স্বপ্ন swapno=স্বপ্ন golpo=গল্প kobita=কবিতা boi=বই gaan=গান "
                + "mon=মন manush=মানুষ desh=দেশ bhasha=ভাষা shobdo=শব্দ orth=অর্থ "
                + "shundor=সুন্দর sundor=সুন্দর shukriya=শুকরিয়া "
                + "shuvo=শুভ shubhokamna=শুভকামনা jonmodin=জন্মদিন obhinondon=অভিনন্দন "
                + "onek=অনেক khub=খুব beshi=বেশি kom=কম shob=সব sob=সব kichu=কিছু "
                + "tar=তার tara=তারা tini=তিনি she=সে se=সে ei=এই oi=ওই eta=এটা "
                + "ota=ওটা ekhane=এখানে sekhane=সেখানে biday=বিদায় dekha=দেখা "
                + "abar=আবার nishchoy=নিশ্চয় proshno=প্রশ্ন uttor=উত্তর "
                + "shikkha=শিক্ষা shomoy=সময় somoy=সময় shesh=শেষ shuru=শুরু "
                + "hridoy=হৃদয় bijoy=বিজয় ek=এক dui=দুই tin=তিন char=চার "
                + "panch=পাঁচ bhalo=ভালো chithi=চিঠি "
                + "raj=রাজ raja=রাজা rani=রানি shudhu=শুধু");
        add(CONSONANTS, "chh=ছ kkh=ক্ষ ng=ং kh=খ gh=ঘ ch=চ jh=ঝ Th=ঠ Dh=ঢ "
                + "th=থ dh=ধ ph=ফ bh=ভ sh=শ Sh=ষ Rh=ঢ় ny=ঞ rr=ড় "
                + "k=ক g=গ c=চ j=জ T=ট D=ড N=ণ R=ড় t=ত d=দ n=ন "
                + "p=প f=ফ b=ব v=ভ m=ম z=য y=য় r=র l=ল s=স h=হ w=ও x=ক্স q=ক");
        vowel("ou", "ঔ", "ৌ"); vowel("oi", "ঐ", "ৈ"); vowel("aa", "আ", "া");
        vowel("ii", "ঈ", "ী"); vowel("ee", "ঈ", "ী"); vowel("uu", "ঊ", "ূ");
        vowel("ri", "ঋ", "ৃ"); vowel("a", "আ", "া"); vowel("o", "অ", "");
        vowel("O", "ও", "ো"); vowel("i", "ই", "ি"); vowel("u", "উ", "ু");
        vowel("e", "এ", "ে");
    }

    private Phonetic() {}

    static List<String> candidates(String raw) {
        if (raw.isEmpty()) return Collections.emptyList();
        String normalized = raw.toLowerCase(Locale.ROOT);
        boolean hasExplicitCase = raw.matches(".*[TDNRSO].*");
        String exact = hasExplicitCase ? null : WORDS.get(normalized);
        String converted = convert(raw);
        LinkedHashSet<String> results = new LinkedHashSet<>();
        results.add(exact == null ? converted : exact);
        if (!hasExplicitCase) {
            List<String> completions = new ArrayList<>();
            WORDS.forEach((key, value) -> {
                if (key.startsWith(normalized) && !key.equals(normalized)) {
                    completions.add(value);
                }
            });
            for (String completion : completions) {
                if (results.size() == 3) break;
                results.add(completion);
            }
        }
        if (results.size() < 3) results.add(converted);
        if (results.size() < 3) results.add(raw);
        return new ArrayList<>(results);
    }

    private static String convert(String text) {
        StringBuilder result = new StringBuilder();
        boolean afterConsonant = false;
        for (int index = 0; index < text.length();) {
            String token = matchingToken(text, index);
            String[] vowels = VOWELS.get(token);
            String consonant = CONSONANTS.get(token);
            if (vowels != null) {
                result.append(vowels[afterConsonant ? 1 : 0]);
                afterConsonant = false;
            } else if (consonant != null) {
                if (afterConsonant && !token.equals("ng")) result.append("্");
                result.append(consonant);
                afterConsonant = !token.equals("ng") && !token.equals("w");
            } else {
                result.append(token);
                afterConsonant = false;
            }
            index += token.length();
        }
        return result.toString();
    }

    private static String matchingToken(String text, int index) {
        for (int length = Math.min(3, text.length() - index); length > 0; length--) {
            String token = text.substring(index, index + length);
            if (VOWELS.containsKey(token) || CONSONANTS.containsKey(token)) return token;
            String lower = token.toLowerCase(Locale.ROOT);
            if (VOWELS.containsKey(lower) || CONSONANTS.containsKey(lower)) return lower;
        }
        return text.substring(index, index + 1);
    }

    private static void add(Map<String, String> map, String entries) {
        for (String entry : entries.split(" ")) {
            String[] pair = entry.split("=");
            map.putIfAbsent(pair[0], pair[1]);
        }
    }

    private static void vowel(String key, String independent, String dependent) {
        VOWELS.put(key, new String[]{independent, dependent});
    }
}
