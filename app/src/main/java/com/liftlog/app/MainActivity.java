package com.liftlog.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    @Override
    protected void onResume() {
        super.onResume();
        Ui.init(this);
        build();
    }

    private void startWorkout(String name, String[] ex) {
        JSONObject d = Store.db(this);
        if (Store.active(d) == null) Store.start(this, d, name, ex);
        startActivity(new Intent(this, WorkoutActivity.class));
    }

    private void build() {
        final JSONObject d = Store.db(this);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = Ui.page(this);
        sv.addView(root);
        SimpleDateFormat df = new SimpleDateFormat("EEEE, d MMMM", new Locale("ru"));
        root.addView(Ui.label(this, "💪 Lift Log", 30, Ui.WHITE, true));
        root.addView(Ui.accentBar(this), new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 4)));
        root.addView(Ui.label(this, df.format(new Date()), 13, Ui.DIM, false), Ui.lp(this, 8));
        int idx = 0;

        JSONObject act = Store.active(d);
        if (act != null) {
            Button cont = Ui.button(this, "▶ Продолжить: " + act.optString("name"), Ui.ACCENT, Color.BLACK);
            root.addView(cont, Ui.lp(this, 14));
            cont.setOnClickListener(v -> startActivity(new Intent(this, WorkoutActivity.class)));
            Ui.fadeIn(cont, idx++);
        }

        // неделя
        List<JSONObject> fin = Store.finished(d);
        long ws = Store.weekStart();
        int cnt = 0, sets = 0;
        double vol = 0;
        for (JSONObject s : fin) if (s.optLong("id") >= ws) { cnt++; sets += Store.sets(s); vol += Store.volume(s); }
        int goal = Store.p(this).getInt("goal", 3);
        LinearLayout wk = Ui.card(this);
        wk.setOrientation(LinearLayout.HORIZONTAL);
        wk.setGravity(Gravity.CENTER_VERTICAL);
        RingView ring = new RingView(this);
        wk.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 100), Ui.dp(this, 100)));
        ring.set(cnt / (float) goal, cnt + "/" + goal, "тренировок");
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(this, 16), 0, 0, 0);
        tx.addView(Ui.label(this, "Эта неделя", 16, Ui.WHITE, true));
        tx.addView(Ui.label(this, "Объём: " + Store.fmt(Math.round(vol)) + " кг", 14, Ui.DIM, false), Ui.lp(this, 4));
        tx.addView(Ui.label(this, "Подходов: " + sets, 14, Ui.DIM, false), Ui.lp(this, 2));
        tx.addView(Ui.label(this, "Всего тренировок: " + fin.size(), 14, Ui.DIM, false), Ui.lp(this, 2));
        wk.addView(tx);
        root.addView(wk, Ui.lp(this, 14));
        Ui.fadeIn(wk, idx++);

        // быстрый старт
        root.addView(Ui.label(this, "Начать тренировку", 16, Ui.WHITE, true), Ui.lp(this, 20));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        hs.addView(chips);
        TextView free = Ui.chip(this, "⚡ Свободная", true);
        chips.addView(free, chipLp());
        free.setOnClickListener(v -> startWorkout("Тренировка", new String[0]));
        String[] icons = {"🔥", "⚡", "💪"};
        for (int i = 0; i < Store.TPL.length; i++) {
            final String[] t = Store.TPL[i];
            TextView c = Ui.chip(this, icons[i] + " " + t[0], false);
            chips.addView(c, chipLp());
            c.setOnClickListener(v -> startWorkout(t[0], t[1].split("\\|")));
        }
        root.addView(hs, Ui.lp(this, 8));

        // действия
        LinearLayout acts = new LinearLayout(this);
        Button pr = Ui.button(this, "📈 Прогресс", Ui.SOFT, Ui.WHITE);
        Button st = Ui.button(this, "⚙ Настройки", Ui.SOFT, Ui.WHITE);
        acts.addView(pr, new LinearLayout.LayoutParams(0, -2, 1));
        acts.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(acts, Ui.lp(this, 12));
        pr.setOnClickListener(v -> startActivity(new Intent(this, ProgressActivity.class)));
        st.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        // история
        root.addView(Ui.label(this, "История", 16, Ui.WHITE, true), Ui.lp(this, 20));
        if (fin.isEmpty()) root.addView(Ui.label(this, "Пока пусто. Начните первую тренировку: подходы, веса и повторения запишутся сами.", 13, Ui.DIM, false), Ui.lp(this, 8));
        SimpleDateFormat sd = new SimpleDateFormat("EEE, d MMM · HH:mm", new Locale("ru"));
        for (int i = 0; i < Math.min(30, fin.size()); i++) {
            final JSONObject s = fin.get(i);
            LinearLayout card = Ui.card(this);
            card.addView(Ui.label(this, s.optString("name"), 16, Ui.WHITE, true));
            long min = Math.max(1, (s.optLong("end") - s.optLong("id")) / 60000);
            card.addView(Ui.label(this, sd.format(new Date(s.optLong("id"))), 12, Ui.DIM, false), Ui.lp(this, 2));
            card.addView(Ui.label(this, Store.arr(s, "ex").length() + " упр. · " + Store.sets(s) + " подх. · " + Store.fmt(Math.round(Store.volume(s))) + " кг · " + min + " мин", 13, Ui.ACCENT, false), Ui.lp(this, 6));
            root.addView(card, Ui.lp(this, 10));
            Ui.fadeIn(card, idx++);
            card.setOnClickListener(v -> details(s));
            card.setOnLongClickListener(v -> {
                Ui.confirm(this, "Удалить тренировку?", "Удалить", () -> {
                    JSONArray a = Store.arr(d, "sessions");
                    for (int k = 0; k < a.length(); k++) if (a.optJSONObject(k) == s) { a.remove(k); break; }
                    Store.save(this, d);
                    build();
                });
                return true;
            });
        }
        setContentView(sv);
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.rightMargin = Ui.dp(this, 8);
        return p;
    }

    private void details(JSONObject s) {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = Ui.sheet(this);
        sv.addView(l);
        l.addView(Ui.label(this, s.optString("name"), 20, Ui.WHITE, true));
        JSONArray ea = Store.arr(s, "ex");
        for (int i = 0; i < ea.length(); i++) {
            JSONObject e = ea.optJSONObject(i);
            StringBuilder sb = new StringBuilder();
            JSONArray ss = Store.arr(e, "s");
            for (int j = 0; j < ss.length(); j++) {
                JSONObject t = ss.optJSONObject(j);
                sb.append(Store.fmt(t.optDouble("w"))).append("×").append(t.optInt("r")).append(t.optBoolean("pr") ? "🏆" : "").append(j < ss.length() - 1 ? "   " : "");
            }
            l.addView(Ui.label(this, e.optString("n"), 15, Ui.WHITE, true), Ui.lp(this, 14));
            l.addView(Ui.label(this, sb.toString(), 14, Ui.ACCENT, false), Ui.lp(this, 2));
        }
        Ui.dialog(this, sv);
    }
}
