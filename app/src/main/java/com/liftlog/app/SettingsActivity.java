package com.liftlog.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class SettingsActivity extends Activity {
    private static final float[] STEPS = {1f, 2f, 2.5f, 5f};

    private void apply() { recreate(); }

    private void stepper(LinearLayout root, String title, final String key, final int def, final int step, final int min, final int max, final String unit) {
        LinearLayout row = Ui.card(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(Ui.label(this, title, 15, Ui.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView m = Ui.label(this, "−", 22, Ui.ACCENT, true), p = Ui.label(this, "+", 22, Ui.ACCENT, true);
        final TextView v = Ui.label(this, Store.p(this).getInt(key, def) + " " + unit, 15, Ui.WHITE, true);
        v.setGravity(Gravity.CENTER);
        for (TextView t : new TextView[]{m, p}) { t.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4)); Ui.press(t); }
        row.addView(m);
        row.addView(v, new LinearLayout.LayoutParams(Ui.dp(this, 80), -2));
        row.addView(p);
        m.setOnClickListener(x -> { int n = Math.max(min, Store.p(this).getInt(key, def) - step); Store.p(this).edit().putInt(key, n).apply(); v.setText(n + " " + unit); });
        p.setOnClickListener(x -> { int n = Math.min(max, Store.p(this).getInt(key, def) + step); Store.p(this).edit().putInt(key, n).apply(); v.setText(n + " " + unit); });
        root.addView(row, Ui.lp(this, 10));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = Ui.page(this);
        sv.addView(root);
        root.addView(Ui.label(this, "⚙ Настройки", 26, Ui.WHITE, true));
        root.addView(Ui.accentBar(this), new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 4)));

        root.addView(Ui.label(this, "Тема", 14, Ui.WHITE, true), Ui.lp(this, 18));
        LinearLayout tr = new LinearLayout(this);
        Button d = Ui.button(this, "🌙 Тёмная", Ui.dark ? Ui.ACCENT : Ui.SOFT, Ui.dark ? Color.BLACK : Ui.WHITE);
        Button l = Ui.button(this, "☀ Светлая", !Ui.dark ? Ui.ACCENT : Ui.SOFT, !Ui.dark ? Color.BLACK : Ui.WHITE);
        tr.addView(d, new LinearLayout.LayoutParams(0, -2, 1));
        tr.addView(l, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(tr, Ui.lp(this, 6));
        d.setOnClickListener(v -> { Store.p(this).edit().putBoolean("dark", true).apply(); apply(); });
        l.setOnClickListener(v -> { Store.p(this).edit().putBoolean("dark", false).apply(); apply(); });

        root.addView(Ui.label(this, "Цвет акцента", 14, Ui.WHITE, true), Ui.lp(this, 16));
        LinearLayout cr = new LinearLayout(this);
        int cur = Store.p(this).getInt("accent", 0);
        for (int i = 0; i < Ui.ACCENTS.length; i++) {
            final int k = i;
            Button c = new Button(this);
            c.setBackground(Ui.shape(this, Ui.ACCENTS[i], 14));
            c.setStateListAnimator(null);
            c.setText(i == cur ? "✓" : "");
            c.setTextColor(Color.BLACK);
            Ui.press(c);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1);
            p.rightMargin = Ui.dp(this, 4);
            cr.addView(c, p);
            c.setOnClickListener(v -> { Store.p(this).edit().putInt("accent", k).apply(); apply(); });
        }
        root.addView(cr, Ui.lp(this, 6));

        root.addView(Ui.label(this, "Тренировка", 14, Ui.WHITE, true), Ui.lp(this, 20));
        stepper(root, "Отдых между подходами", "rest", 90, 15, 15, 300, "сек");
        stepper(root, "Цель: тренировок в неделю", "goal", 3, 1, 1, 7, "");
        LinearLayout ws = Ui.card(this);
        ws.setOrientation(LinearLayout.HORIZONTAL);
        ws.setGravity(Gravity.CENTER_VERTICAL);
        ws.addView(Ui.label(this, "Шаг веса (кнопки − и +)", 15, Ui.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        final TextView sv2 = Ui.chip(this, Store.fmt(Store.p(this).getFloat("wstep", 2.5f)) + " кг", true);
        ws.addView(sv2);
        sv2.setOnClickListener(v -> {
            float c = Store.p(this).getFloat("wstep", 2.5f);
            int i = 0;
            for (int k = 0; k < STEPS.length; k++) if (STEPS[k] == c) i = k;
            float n = STEPS[(i + 1) % STEPS.length];
            Store.p(this).edit().putFloat("wstep", n).apply();
            sv2.setText(Store.fmt(n) + " кг");
        });
        root.addView(ws, Ui.lp(this, 10));

        Button clear = Ui.button(this, "Удалить все данные", 0xFF4A2B2B, 0xFFFFFFFF);
        root.addView(clear, Ui.lp(this, 28));
        clear.setOnClickListener(v -> Ui.confirm(this, "Удалить все тренировки и упражнения?", "Удалить", () -> { Store.p(this).edit().remove("db").apply(); finish(); }));
        setContentView(sv);
    }
}
