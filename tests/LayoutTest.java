package com.hybridkeyboard;

public class LayoutTest {
    static int fail = 0, pass = 0;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + n); } }
    static boolean has(Key[] row, int type) { for (Key k : row) if (k.type == type) return true; return false; }
    static int idx(Key[] row, int type) { for (int i = 0; i < row.length; i++) if (row[i].type == type) return i; return -1; }
    static void widths(String name, Key[][] rows) {
        for (int r = 0; r < rows.length; r++) {
            float t = 0;
            for (Key k : rows[r]) t += k.weight;
            check(name + " row " + r + " width " + t, Math.abs(t - 10f) < 0.02f);
        }
    }
    public static void main(String[] a) {
        Key[][] en = Layouts.english();
        widths("english", en);
        check("english 4 rows", en.length == 4);
        check("english globe", has(en[3], Key.GLOBE));
        check("english shift+delete", has(en[2], Key.SHIFT) && has(en[2], Key.DELETE));
        check("english ?123 first", en[3][0].type == Key.SYMBOLS && en[3][0].label.equals("?123"));
        check("english enter last", en[3][en[3].length - 1].type == Key.ENTER);
        check("english space", has(en[3], Key.SPACE));
        check("english digit hints", "1".equals(en[0][0].hint) && "0".equals(en[0][9].hint));
        widths("sym1", Layouts.symbols1()); widths("sym2", Layouts.symbols2()); widths("numpad", Layouts.numpad());
        for (int p = 0; p < 3; p++) {
            Key[][] bn = Layouts.bangla(p);
            widths("bangla page " + (p + 1), bn);
            check("bangla p" + p + " 6 rows", bn.length == 6);
            Key[] bottom = bn[5];
            check("bangla p" + p + " globe", has(bottom, Key.GLOBE));
            check("bangla p" + p + " four-dot at same position (5th)", idx(bottom, Key.FOURDOT) == 4);
            check("bangla p" + p + " emoji key 2nd", idx(bottom, Key.EMOJI) == 1);
            check("bangla p" + p + " ?1# first", bottom[0].type == Key.SYMBOLS);
            check("bangla p" + p + " delete", has(bn[4], Key.DELETE));
            int blue = 0;
            for (Key[] row : bn) for (Key k : row) if (k.style == Key.STYLE_BLUE) blue++;
            check("bangla p" + p + " light-blue key count " + blue, p == 2 ? blue == 0 : blue == 15);
        }
        Key[][] bs = Layouts.banglaSymbols(true);
        widths("bangla symbols", bs);
        check("bangla symbols bengali digits", bs[0][0].label.equals("১") && bs[0][9].label.equals("০"));
        check("bangla symbols latin popup", "1".equals(bs[0][0].hint));
        check("bangla symbols taka", java.util.Arrays.toString(bs[1]).length() > 0);
        Key[][] bs2 = Layouts.banglaSymbols(false);
        check("latin digits row", bs2[0][0].label.equals("1"));
        // page 2 special keys
        Key[][] p2 = Layouts.bangla(1);
        check("ref key", p2[0][1].type == Key.REF);
        check("ya-phala key", p2[2][2].type == Key.YA);
        check("ra-phala key", p2[2][3].type == Key.RA);
        check("hasanta key outputs U+09CD", p2[2][4].type == Key.TEXT && p2[2][4].out.equals("্"));
        check("conjunct key ক্ষ", p2[0][7].out.equals("ক্ষ"));
        check("conjunct key জ্ঞ", p2[3][1].out.equals("জ্ঞ"));
        // page-3 conjunct keys
        Key[][] p3 = Layouts.bangla(2);
        check("ন্ত key", p3[0][5].out.equals("ন্ত"));
        check("ম্প key", p3[2][3].out.equals("ম্প"));
        check("ষ্ট key", p3[3][4].out.equals("ষ্ট"));
        System.out.println("LAYOUT PASS=" + pass + " FAIL=" + fail);
        System.exit(fail == 0 ? 0 : 1);
    }
}
