package com.liftlog.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProgressActivity extends Activity {
    private JSONObject db;
    private String sel;
    private int metric; // 0 вес, 1 1ПМ, 2 объём

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        db = Store.db(this);
        Set<String> names = new LinkedHashSet<>();
        for (JSONObject s : Store.finished(db)) {
            JSONArray ea = Store.arr(s, "ex");
            for (int i = 0; i < ea.length(); i++) names.add(ea.optJSONObject(i).optString("n"));
        }
        if (!names.isEmpty()) sel = names.iterator().next();
        build(new ArrayList<>(names));
    }

    private void build(final List<String> names) {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = Ui.page(this);
        sv.addView(root);
        root.addView(Ui.label(this, "📈 Прогресс", 26, Ui.WHITE, true));
        root.addView(Ui.accentBar(this), new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 4)));
        if (names.isEmpty()) {
            root.addView(Ui.label(this, "Здесь появятся графики, когда вы завершите первую тренировку.", 14, Ui.DIM, false), Ui.lp(this, 16));
            setContentView(sv);
            return;
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        hs.addView(chips);
        for (final String n : names) {
            TextView c = Ui.chip(this, n, n.equals(sel));
            chips.addView(c, chipLp());
            c.setOnClickListener(v -> { sel = n; build(names); });
        }
        root.addView(hs, Ui.lp(this, 16));

        LinearLayout mr = new LinearLayout(this);
        String[] mn = {"Вес", "1ПМ", "Объём"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            TextView c = Ui.chip(this, mn[i], metric == i);
            mr.addView(c, chipLp());
            c.setOnClickListener(v -> { metric = k; build(names); });
        }
        root.addView(mr, Ui.lp(this, 10));

        List<Double> ys = new ArrayList<>();
        List<String> xs = new ArrayList<>();
        SimpleDateFormat f = new SimpleDateFormat("d MMM", new Locale("ru"));
        List<JSONObject> fin = Store.finished(db);
        double maxW = 0, max1 = 0;
        int cnt = 0;
        List<String> rows = new ArrayList<>();
        for (int idx = fin.size() - 1; idx >= 0; idx--) {
            JSONObject s = fin.get(idx);
            JSONArray ea = Store.arr(s, "ex");
            for (int i = 0; i < ea.length(); i++) {
                JSONObject e = ea.optJSONObject(i);
                if (!sel.equals(e.optString("n"))) continue;
                double mw = 0, m1 = 0, vol = 0;
                StringBuilder sb = new StringBuilder();
                JSONArray ss = Store.arr(e, "s");
                for (int j = 0; j < ss.length(); j++) {
                    JSONObject t = ss.optJSONObject(j);
                    mw = Math.max(mw, t.optDouble("w"));
                    m1 = Math.max(m1, Store.est(t.optDouble("w"), t.optInt("r")));
                    vol += t.optDouble("w") * t.optInt("r");
                    sb.append(Store.fmt(t.optDouble("w"))).append("×").append(t.optInt("r")).append(j < ss.length() - 1 ? ", " : "");
                }
                ys.add(metric == 0 ? mw : metric == 1 ? m1 : vol);
                xs.add(f.format(new Date(s.optLong("id"))));
                maxW = Math.max(maxW, mw); max1 = Math.max(max1, m1);
                cnt++;
                rows.add(0, xs.get(xs.size() - 1) + " — " + sb);
            }
        }
        double[] y = new double[ys.size()];
        for (int i = 0; i < y.length; i++) y[i] = Math.round(ys.get(i) * 10) / 10.0;
        ChartView chart = new ChartView(this);
        chart.set(y, xs.toArray(new String[0]), metric == 1 ? "кг" : metric == 2 ? "кг" : "кг");
        LinearLayout card = Ui.card(this);
        card.addView(chart, new LinearLayout.LayoutParams(-1, Ui.dp(this, 220)));
        root.addView(card, Ui.lp(this, 14));

        LinearLayout rec = Ui.card(this);
        rec.addView(Ui.label(this, "🏆 Рекорды", 16, Ui.WHITE, true));
        rec.addView(Ui.label(this, "Максимальный вес: " + Store.fmt(maxW) + " кг", 14, Ui.ACCENT, false), Ui.lp(this, 6));
        rec.addView(Ui.label(this, "Лучший 1ПМ (оценка): " + Store.fmt(Math.round(max1 * 10) / 10.0) + " кг", 14, Ui.ACCENT, false), Ui.lp(this, 2));
        rec.addView(Ui.label(this, "Тренировок с упражнением: " + cnt, 14, Ui.DIM, false), Ui.lp(this, 2));
        root.addView(rec, Ui.lp(this, 12));

        root.addView(Ui.label(this, "Все подходы", 16, Ui.WHITE, true), Ui.lp(this, 18));
        for (int i = 0; i < Math.min(15, rows.size()); i++) {
            TextView t = Ui.label(this, rows.get(i), 13, Ui.DIM, false);
            root.addView(t, Ui.lp(this, 6));
        }
        setContentView(sv);
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.rightMargin = Ui.dp(this, 8);
        return p;
    }
}
