package com.hybridkeyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Setup helper + preferences. Built in code so there are no layout resources to break. */
public class SettingsActivity extends Activity {
    private TextView status;
    private SharedPreferences sp;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences(Prefs.NAME, MODE_PRIVATE);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Theme.BACKGROUND);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(24), dp(18), dp(24));
        sv.addView(col);

        TextView title = new TextView(this);
        title.setText("Hybrid Keyboard");
        title.setTextSize(26);
        title.setTextColor(Theme.TEXT);
        col.addView(title);
        TextView sub = new TextView(this);
        sub.setText("English (Gboard-style) + Bangla (Bangla Board layout). Works fully offline.");
        sub.setTextColor(Theme.TEXT_HINT);
        sub.setPadding(0, dp(4), 0, dp(16));
        col.addView(sub);

        status = new TextView(this);
        status.setTextSize(16);
        status.setTextColor(Theme.TEXT);
        status.setPadding(dp(14), dp(12), dp(14), dp(12));
        status.setBackgroundColor(Color.WHITE);
        col.addView(status);

        col.addView(button("1. Enable keyboard", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            }
        }));
        col.addView(button("2. Select as current keyboard", new View.OnClickListener() {
            @Override public void onClick(View v) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showInputMethodPicker();
            }
        }));

        col.addView(header("Try it"));
        EditText test = new EditText(this);
        test.setHint("Tap here and type in English or বাংলা");
        test.setMinLines(2);
        test.setBackgroundColor(Color.WHITE);
        test.setPadding(dp(14), dp(12), dp(14), dp(12));
        col.addView(test);

        col.addView(header("Preferences"));
        col.addView(toggle("Vibrate on key press", Prefs.K_VIBRATE, true));
        col.addView(toggle("Sound on key press", Prefs.K_SOUND, false));
        col.addView(toggle("Show suggestions", Prefs.K_SUGGEST, true));
        col.addView(toggle("Auto-correction", Prefs.K_AUTOCORRECT, true));
        col.addView(toggle("Auto-capitalisation", Prefs.K_AUTOCAP, true));
        col.addView(toggle("Double-space inserts full stop", Prefs.K_DOUBLE_SPACE, true));
        col.addView(toggle("Key hints (numbers, symbols)", Prefs.K_HINTS, true));
        col.addView(toggle("Key preview bubble", Prefs.K_PREVIEW, true));

        final TextView hLabel = new TextView(this);
        hLabel.setTextColor(Theme.TEXT);
        hLabel.setPadding(0, dp(14), 0, 0);
        col.addView(hLabel);
        SeekBar sb = new SeekBar(this);
        sb.setMax(50); // 80%..130%
        int cur = sp.getInt(Prefs.K_HEIGHT, 100);
        sb.setProgress(Math.max(0, Math.min(50, cur - 80)));
        hLabel.setText("Keyboard height: " + cur + "%");
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                int v = 80 + p;
                hLabel.setText("Keyboard height: " + v + "%");
                sp.edit().putInt(Prefs.K_HEIGHT, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        col.addView(sb);

        col.addView(header("Privacy"));
        TextView priv = new TextView(this);
        priv.setText("This keyboard has no internet permission and no permissions at all. Nothing you type "
                + "leaves your phone. Passwords are never learned or suggested. Learned words are stored only on this device.");
        priv.setTextColor(Theme.TEXT_HINT);
        col.addView(priv);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        boolean enabled = false, selected = false;
        try {
            String enabledList = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_INPUT_METHODS);
            String def = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            enabled = enabledList != null && enabledList.contains(getPackageName());
            selected = def != null && def.contains(getPackageName());
        } catch (Exception ignored) {
            // status stays "not enabled"
        }
        status.setText((enabled ? "✔ Keyboard enabled\n" : "✘ Keyboard not enabled yet\n")
                + (selected ? "✔ Hybrid Keyboard is the current keyboard" : "✘ Not the current keyboard yet"));
    }

    private TextView header(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(18);
        t.setTextColor(Theme.ACCENT);
        t.setPadding(0, dp(22), 0, dp(6));
        return t;
    }

    private Button button(String s, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(s);
        bt.setAllCaps(false);
        bt.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        bt.setLayoutParams(lp);
        bt.setGravity(Gravity.CENTER);
        return bt;
    }

    private Switch toggle(String label, final String key, boolean def) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(Theme.TEXT);
        sw.setChecked(sp.getBoolean(key, def));
        sw.setPadding(0, dp(8), 0, dp(8));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton v, boolean on) {
                sp.edit().putBoolean(key, on).apply();
            }
        });
        return sw;
    }
}
