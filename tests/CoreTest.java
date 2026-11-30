import com.hybridkeyboard.*;
import java.io.*;
import java.util.*;

public class CoreTest {
    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) {
        if (ok) pass++; else { fail++; System.out.println("FAIL: " + name); }
    }
    static void eq(String name, Object exp, Object act) {
        boolean ok = Objects.equals(exp, act);
        if (!ok) System.out.println("   expected [" + exp + "] got [" + act + "]");
        check(name, ok);
    }

    // simulate an editor with the Bangla keys
    static StringBuilder ed = new StringBuilder();
    static void type(String s) { ed.append(s); }
    static void ya() { ed.append(BanglaEngine.yaPhala(ed)); }
    static void ra() { ed.append(BanglaEngine.RA_PHALA); }
    static void ref() { ed.append(BanglaEngine.REF); }
    static void bs() { int n = BanglaEngine.backspaceLength(ed); ed.setLength(ed.length() - n); }
    static String cps(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) b.append(String.format("U+%04X ", (int) s.charAt(i)));
        return b.toString().trim();
    }

    public static void main(String[] a) throws Exception {
        String assets = a[0];
        // ---------- Bangla ----------
        String[][] conj = {
            {"ক্ষ", "ক্ষ"}, {"জ্ঞ", "জ্ঞ"}, {"ত্র", "ত্র"},
            {"শ্র", "শ্র"}, {"ন্ত", "ন্ত"}, {"দ্ধ", "দ্ধ"},
            {"ষ্ট", "ষ্ট"}, {"ঙ্ক", "ঙ্ক"}, {"ঙ্গ", "ঙ্গ"},
            {"ঞ্চ", "ঞ্চ"}, {"ঞ্জ", "ঞ্জ"}, {"স্ত", "স্ত"},
            {"ন্দ", "ন্দ"}, {"ম্প", "ম্প"}};
        for (String[] c : conj) eq("conjunct literal " + c[0], c[1], c[0]);
        // typed via keys: consonant, hasanta key, consonant
        ed.setLength(0); type("শ"); ra(); eq("শ + ra-phala", "শ্র", ed.toString());
        ed.setLength(0); type("স"); type("্"); type("ত"); eq("স + ্ + ত", "স্ত", ed.toString());
        // conjunct-key backspace -> removes tail consonant+hasanta together
        ed.setLength(0); type("ক্ষ"); bs(); eq("backspace conjunct", "ক", ed.toString());
        ed.setLength(0); type("ষ্ক্র"); bs(); eq("backspace triple conjunct step1", "ষ্ক", ed.toString());
        bs(); eq("step2", "ষ", ed.toString()); bs(); eq("step3", "", ed.toString());
        // kar and sign deletion deletes exactly one char
        ed.setLength(0); type("কি"); bs(); eq("backspace kar", "ক", ed.toString());
        ed.setLength(0); type("কং"); bs(); eq("backspace anusvara", "ক", ed.toString());
        // ref
        ed.setLength(0); ref(); type("ক"); eq("ref + ক (র্ক)", "র্ক", ed.toString());
        ed.setLength(0); type("ক"); ref(); bs(); eq("backspace ref leaves র", "কর", ed.toString());
        // ya-phala
        ed.setLength(0); type("ব"); ya(); eq("ব + ্য", "ব্য", ed.toString());
        ed.setLength(0); type("র"); ya(); eq("র + ZWJ ্য", "র‍্য", ed.toString());
        bs(); eq("backspace র‍্য removes ZWJ together", "র", ed.toString());
        // word: বাংলা  ব + া + ং + ল + া
        ed.setLength(0); type("ব"); type("া"); type("ং"); type("ল"); type("া");
        eq("বাংলা", "বাংলা", ed.toString());
        for (int i = 0; i < 5; i++) bs();
        eq("delete word fully", "", ed.toString());
        // vowels / consonant coverage in layout data (reads generated source)
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[1])), "UTF-8");
        for (int cp = 0x0985; cp <= 0x0994; cp++) { if (cp == 0x098C || cp == 0x098D || cp == 0x098E || cp == 0x0991 || cp == 0x0992) continue; check("vowel U+" + Integer.toHexString(cp) + " on keyboard", src.contains(String.format("\\u%04X|", cp))); }
        for (int cp = 0x0995; cp <= 0x09B9; cp++) { if (cp == 0x09A9 || cp == 0x09B1 || cp == 0x09B3 || cp == 0x09B4 || cp == 0x09B5) continue; check("consonant U+" + Integer.toHexString(cp) + " on keyboard", src.contains(String.format("\\u%04X|", cp))); }
        for (int cp : new int[]{0x09DC, 0x09DD, 0x09DF, 0x09CE, 0x0982, 0x0983, 0x0981, 0x09CD, 0x09BE, 0x09BF, 0x09C0, 0x09C1, 0x09C2, 0x09C3, 0x09C7, 0x09C8, 0x09CB, 0x09CC, 0x0964})
            check("sign U+" + Integer.toHexString(cp) + " on keyboard", src.contains(String.format("\\u%04X|", cp)));
        eq("currentWord", "আমি", BanglaEngine.currentWord("তুমি আমি"));

        // ---------- English ----------
        long t0 = System.currentTimeMillis();
        WordList en = WordList.load(new FileInputStream(assets + "/en_words.txt"), EnglishLogic.ALPHABET);
        System.out.println("English words loaded: " + en.size() + " in " + (System.currentTimeMillis() - t0) + " ms");
        check("dict has hello", en.contains("hello"));
        check("dict has Hello (case-insens)", en.contains("Hello"));
        check("dict lacks asdfgh", !en.contains("asdfgh"));
        EnglishLogic.Result r = EnglishLogic.suggest("teh", en, false);
        eq("autocorrect teh", "the", r.autocorrect);
        r = EnglishLogic.suggest("Teh", en, true); eq("autocorrect Teh keeps case", "The", r.autocorrect);
        r = EnglishLogic.suggest("dont", en, false); eq("dont -> don't", "don't", r.autocorrect);
        r = EnglishLogic.suggest("i", en, false); eq("i -> I", "I", r.autocorrect);
        r = EnglishLogic.suggest("wierd", en, false); eq("wierd", "weird", r.autocorrect);
        r = EnglishLogic.suggest("helo", en, false); eq("helo -> hello", "hello", r.autocorrect);
        r = EnglishLogic.suggest("beautifull", en, false); eq("beautifull", "beautiful", r.autocorrect);
        r = EnglishLogic.suggest("hello", en, false); eq("valid word not corrected", null, r.autocorrect);
        r = EnglishLogic.suggest("Rahim", en, false); eq("capitalised name mid-sentence untouched", null, r.autocorrect);
        r = EnglishLogic.suggest("iPhone", en, false); eq("mixed-case untouched", null, r.autocorrect);
        r = EnglishLogic.suggest("hel", en, false);
        System.out.println("suggest(hel) = " + r.items + " auto=" + r.autocorrect);
        check("hel suggestions non-empty", r.items.size() == 3 && !r.items.get(1).isEmpty());
        r = EnglishLogic.suggest("pro", en, false); System.out.println("suggest(pro) = " + r.items);
        r = EnglishLogic.suggest("Beau", en, false); System.out.println("suggest(Beau) = " + r.items);
        r = EnglishLogic.suggest("tha", en, false); System.out.println("suggest(tha) = " + r.items + " auto=" + r.autocorrect);
        r = EnglishLogic.suggest("thnks", en, false); System.out.println("suggest(thnks) = " + r.items + " auto=" + r.autocorrect);
        // autocap
        check("autocap empty", EnglishLogic.shouldAutoCap(""));
        check("autocap after '. '", EnglishLogic.shouldAutoCap("Hello world. "));
        check("autocap after '? '", EnglishLogic.shouldAutoCap("Really? "));
        check("autocap after '! '", EnglishLogic.shouldAutoCap("Wow! "));
        check("autocap after newline", EnglishLogic.shouldAutoCap("abc\n"));
        check("no autocap mid sentence", !EnglishLogic.shouldAutoCap("hello "));
        check("no autocap right after period (no space)", !EnglishLogic.shouldAutoCap("3."));
        check("no autocap after comma", !EnglishLogic.shouldAutoCap("yes, "));
        check("autocap after quote", EnglishLogic.shouldAutoCap("He said \"stop.\" "));
        eq("currentWord", "don't", EnglishLogic.currentWord("I said don't"));
        eq("currentWord empty after space", "", EnglishLogic.currentWord("hi "));

        // ---------- Emoji ----------
        EmojiDb db = EmojiDb.load(new FileInputStream(assets + "/emoji.tsv"));
        System.out.println("Emoji: " + db.all().size());
        for (String g : EmojiDb.GROUPS) check("emoji group " + g + " non-empty", db.group(g).size() > 50);
        for (String q : new String[]{"smile", "heart", "cat", "food", "car"}) {
            List<EmojiDb.Entry> res = db.search(q, 40);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(8, res.size()); i++) sb.append(res.get(i).text).append(' ');
            System.out.println("search '" + q + "': " + res.size() + " -> " + sb);
            check("emoji search " + q, res.size() > 3);
        }
        check("emoji bengali search", db.search("হাসি", 10).size() > 0);
        System.out.println("PASS=" + pass + " FAIL=" + fail);
        System.exit(fail == 0 ? 0 : 1);
    }
}
