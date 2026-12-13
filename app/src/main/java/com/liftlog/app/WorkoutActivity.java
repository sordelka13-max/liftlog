package com.liftlog.app;

import android.app.Dialog;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.util.Locale;

public class WorkoutActivity extends Activity {
    private JSONObject db, ses;
    private LinearLayout list, restBar;
    private TextView clock, stats, restTv;
    private View restFill;
    private ScrollView scroll;
    private long restEnd, restTotal;
    private int rest;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        db = Store.db(this);
        ses = Store.active(db);
        if (ses == null) { finish(); return; }
        rest = Store.p(this).getInt("rest", 90);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 8));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.label(this, ses.optString("name"), 22, Ui.WHITE, true);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button fin = Ui.small(this, "Завершить", Ui.ACCENT, Color.BLACK);
        row.addView(fin);
        head.addView(row);
        clock = Ui.label(this, "", 13, Ui.ACCENT, true);
        stats = Ui.label(this, "", 13, Ui.DIM, false);
        LinearLayout info = new LinearLayout(this);
        info.addView(clock);
        info.addView(stats);
        stats.setPadding(Ui.dp(this, 12), 0, 0, 0);
        head.addView(info, Ui.lp(this, 4));
        root.addView(head);

        scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 16));
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        restBar = Ui.card(this);
        restBar.setVisibility(View.GONE);
        restTv = Ui.label(this, "", 16, Ui.WHITE, true);
        LinearLayout bar = new LinearLayout(this);
        bar.setWeightSum(100);
        bar.setBackground(Ui.shape(this, Ui.SOFT, 3));
        restFill = new View(this);
        restFill.setBackground(Ui.shape(this, Ui.ACCENT, 3));
        bar.addView(restFill, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), 0));
        LinearLayout rr = new LinearLayout(this);
        rr.setGravity(Gravity.CENTER_VERTICAL);
        rr.addView(restTv, new LinearLayout.LayoutParams(0, -2, 1));
        Button m15 = Ui.small(this, "−15", Ui.SOFT, Ui.WHITE), p15 = Ui.small(this, "+15", Ui.SOFT, Ui.WHITE), skip = Ui.small(this, "Пропустить", Ui.SOFT, Ui.WHITE);
        for (Button x : new Button[]{m15, p15, skip}) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = Ui.dp(this, 6); rr.addView(x, lp); }
        restBar.addView(rr);
        restBar.addView(bar, Ui.lp(this, 8));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 6));
        root.addView(restBar, rlp);
        m15.setOnClickListener(v -> restEnd -= 15000);
        p15.setOnClickListener(v -> { restEnd += 15000; restTotal += 15000; });
        skip.setOnClickListener(v -> { restEnd = 0; restBar.setVisibility(View.GONE); });

        Button add = Ui.button(this, "+ Упражнение", Ui.SOFT, Ui.WHITE);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 16));
        root.addView(add, alp);
        add.setOnClickListener(v -> pick());
        fin.setOnClickListener(v -> finishWorkout());
        setContentView(root);
        render();
        tick();
    }

    @Override
    protected void onDestroy() { super.onDestroy(); h.removeCallbacksAndMessages(null); }

    private void tick() {
        long now = System.currentTimeMillis();
        long s = (now - ses.optLong("id")) / 1000;
        clock.setText(String.format(Locale.US, "⏱ %02d:%02d", s / 60, s % 60));
        if (restEnd > 0) {
            long left = restEnd - now;
            if (left <= 0) {
                restTv.setText("Отдых закончен — вперёд! 💪");
                ((LinearLayout.LayoutParams) restFill.getLayoutParams()).weight = 100;
                restFill.requestLayout();
                restEnd = 0;
                buzz(350);
                h.postDelayed(() -> { if (restEnd == 0) restBar.setVisibility(View.GONE); }, 2500);
            } else {
                restTv.setText(String.format(Locale.US, "Отдых %02d:%02d", left / 60000, (left / 1000) % 60));
                ((LinearLayout.LayoutParams) restFill.getLayoutParams()).weight = 100f * (1f - left / (float) Math.max(1, restTotal));
                restFill.requestLayout();
            }
        }
        h.postDelayed(this::tick, 250);
    }

    private void buzz(long ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(ms);
        } catch (Exception ignored) { }
    }

    private void startRest() {
        restTotal = rest * 1000L;
        restEnd = System.currentTimeMillis() + restTotal;
        if (restBar.getVisibility() != View.VISIBLE) {
            restBar.setVisibility(View.VISIBLE);
            restBar.setTranslationY(Ui.dp(this, 60));
            restBar.animate().translationY(0).setDuration(220).start();
        }
    }

    private void updStats() {
        stats.setText("Подходов: " + Store.sets(ses) + " · " + Store.fmt(Math.round(Store.volume(ses))) + " кг");
    }

    private void render() {
        list.removeAllViews();
        JSONArray ea = Store.arr(ses, "ex");
        if (ea.length() == 0) {
            TextView t = Ui.label(this, "Добавьте первое упражнение кнопкой «+ Упражнение» внизу.", 14, Ui.DIM, false);
            list.addView(t, Ui.lp(this, 12));
        }
        for (int i = 0; i < ea.length(); i++) {
            final JSONObject ex = ea.optJSONObject(i);
            final int exIdx = i;
            LinearLayout card = Ui.card(this);
            LinearLayout hd = new LinearLayout(this);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            hd.addView(Ui.label(this, ex.optString("n"), 16, Ui.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
            TextView menu = Ui.label(this, "✕", 18, Ui.DIM, true);
            menu.setPadding(Ui.dp(this, 12), 0, 0, 0);
            hd.addView(menu);
            card.addView(hd);
            menu.setOnClickListener(v -> Ui.confirm(this, "Убрать «" + ex.optString("n") + "» из тренировки?", "Убрать", () -> {
                Store.arr(ses, "ex").remove(exIdx);
                Store.save(this, db);
                render();
            }));
            JSONObject last = Store.lastEx(db, ex.optString("n"));
            if (last != null) {
                StringBuilder sb = new StringBuilder("Прошлый раз: ");
                JSONArray ls = Store.arr(last, "s");
                for (int j = 0; j < ls.length(); j++) sb.append(Store.fmt(ls.optJSONObject(j).optDouble("w"))).append("×").append(ls.optJSONObject(j).optInt("r")).append(j < ls.length() - 1 ? " · " : "");
                card.addView(Ui.label(this, sb.toString(), 12, Ui.DIM, false), Ui.lp(this, 2));
            }
            final LinearLayout setsBox = new LinearLayout(this);
            setsBox.setOrientation(LinearLayout.VERTICAL);
            JSONArray ss = Store.arr(ex, "s");
            for (int j = 0; j < ss.length(); j++) setsBox.addView(setRow(ex, j));
            card.addView(setsBox, Ui.lp(this, 6));
            Button plus = Ui.small(this, "+ подход", Ui.SOFT, Ui.WHITE);
            card.addView(plus, Ui.lp(this, 6));
            plus.setOnClickListener(v -> {
                JSONArray a = Store.arr(ex, "s");
                JSONObject n = new JSONObject();
                JSONObject l2 = a.length() > 0 ? a.optJSONObject(a.length() - 1) : null;
                Store.put(n, "w", l2 == null ? 0.0 : l2.optDouble("w")); Store.put(n, "r", l2 == null ? 10 : l2.optInt("r")); Store.put(n, "d", false);
                a.put(n);
                Store.save(this, db);
                View r = setRow(ex, a.length() - 1);
                setsBox.addView(r);
                Ui.fadeIn(r, 0);
            });
            list.addView(card, Ui.lp(this, 12));
            Ui.fadeIn(card, i);
        }
        updStats();
    }

    private TextView stepBtn(String t) {
        TextView v = Ui.label(this, t, 20, Ui.ACCENT, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        Ui.press(v);
        return v;
    }

    private String show(JSONObject st, String key, String unit) {
        return key.equals("r") ? st.optInt("r") + " " + unit : Store.fmt(st.optDouble("w")) + " " + unit;
    }

    private void setVal(JSONObject st, String key, double v) {
        if (v < 0) v = 0;
        v = Math.round(v * 10) / 10.0;
        if (key.equals("r")) Store.put(st, "r", (int) Math.round(v)); else Store.put(st, "w", v);
        Store.save(this, db);
        updStats();
    }

    private LinearLayout stepper(final JSONObject st, final String key, final double step, final String unit) {
        final LinearLayout s = new LinearLayout(this);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setBackground(Ui.shape(this, Ui.SOFT, 14));
        TextView m = stepBtn("−"), p = stepBtn("+");
        final TextView v = Ui.label(this, show(st, key, unit), 14, Ui.WHITE, true);
        v.setGravity(Gravity.CENTER);
        s.addView(m);
        s.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        s.addView(p);
        m.setOnClickListener(x -> { setVal(st, key, st.optDouble(key) - step); v.setText(show(st, key, unit)); });
        p.setOnClickListener(x -> { setVal(st, key, st.optDouble(key) + step); v.setText(show(st, key, unit)); });
        v.setOnClickListener(x -> Ui.input(this, key.equals("r") ? "Повторения" : "Вес, кг", Store.fmt(st.optDouble(key)), t -> {
            try { setVal(st, key, Double.parseDouble(t.replace(',', '.'))); } catch (Exception ignored) { }
            v.setText(show(st, key, unit));
        }));
        return s;
    }

    private void styleCheck(TextView c, boolean done) {
        c.setBackground(Ui.shape(this, done ? Ui.ACCENT : Ui.SOFT, 20));
        c.setTextColor(done ? Color.BLACK : Ui.DIM);
    }

    private View setRow(final JSONObject ex, final int j) {
        final JSONObject st = Store.arr(ex, "s").optJSONObject(j);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        final TextView num = Ui.label(this, st.optBoolean("pr") ? "🏆" : String.valueOf(j + 1), 14, Ui.DIM, true);
        num.setGravity(Gravity.CENTER);
        row.addView(num, new LinearLayout.LayoutParams(Ui.dp(this, 26), -2));
        double ws = Store.p(this).getFloat("wstep", 2.5f);
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1.3f), b = new LinearLayout.LayoutParams(0, -2, 1f);
        a.rightMargin = Ui.dp(this, 6);
        b.rightMargin = Ui.dp(this, 6);
        row.addView(stepper(st, "w", ws, "кг"), a);
        row.addView(stepper(st, "r", 1, "повт"), b);
        final TextView chk = Ui.label(this, "✓", 18, Ui.DIM, true);
        chk.setGravity(Gravity.CENTER);
        row.addView(chk, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        styleCheck(chk, st.optBoolean("d"));
        chk.setOnClickListener(v -> {
            boolean now = !st.optBoolean("d");
            Store.put(st, "d", now);
            if (now) { checkPr(ex, st); startRest(); Ui.pop(chk); }
            else Store.put(st, "pr", false);
            Store.save(this, db);
            styleCheck(chk, now);
            num.setText(st.optBoolean("pr") ? "🏆" : String.valueOf(j + 1));
            updStats();
        });
        row.setOnLongClickListener(v -> {
            Ui.confirm(this, "Удалить подход " + (j + 1) + "?", "Удалить", () -> {
                Store.arr(ex, "s").remove(j);
                Store.save(this, db);
                render();
            });
            return true;
        });
        return row;
    }

    private void checkPr(JSONObject ex, JSONObject st) {
        double w = st.optDouble("w"), r = st.optInt("r");
        double hist = Store.best(db, ex.optString("n"))[1], cur = Store.est(w, r), sess = 0;
        JSONArray ss = Store.arr(ex, "s");
        for (int i = 0; i < ss.length(); i++) {
            JSONObject t = ss.optJSONObject(i);
            if (t != st && t.optBoolean("d")) sess = Math.max(sess, Store.est(t.optDouble("w"), t.optInt("r")));
        }
        if (hist > 0 && w > 0 && r > 0 && cur > Math.max(hist, sess) + 1e-9) {
            Store.put(st, "pr", true);
            Toast.makeText(this, "🏆 Новый рекорд: " + ex.optString("n") + " " + Store.fmt(w) + "×" + (int) r, Toast.LENGTH_LONG).show();
            buzz(120);
        }
    }

    private void addExercise(String name) {
        Store.arr(ses, "ex").put(Store.newEx(db, name));
        Store.save(this, db);
        render();
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void pick() {
        LinearLayout box = Ui.sheet(this);
        box.addView(Ui.label(this, "Выберите упражнение", 18, Ui.WHITE, true));
        final android.widget.EditText q = Ui.edit(this, "", false);
        q.setHint("Поиск или новое упражнение");
        box.addView(q, Ui.lp(this, 10));
        final LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.addView(items);
        box.addView(sv, new LinearLayout.LayoutParams(-1, Ui.dp(this, 360)));
        final Dialog d = Ui.dialog(this, box);
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            items.removeAllViews();
            String f = q.getText().toString().trim().toLowerCase(Locale.ROOT);
            boolean exact = false;
            List<String[]> lib = Store.library(db);
            for (final String[] e : lib) {
                if (!f.isEmpty() && !e[0].toLowerCase(Locale.ROOT).contains(f)) continue;
                if (e[0].toLowerCase(Locale.ROOT).equals(f)) exact = true;
                LinearLayout r = new LinearLayout(this);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
                r.addView(Ui.label(this, e[0], 15, Ui.WHITE, false), new LinearLayout.LayoutParams(0, -2, 1));
                r.addView(Ui.label(this, e[1], 12, Ui.DIM, false));
                items.addView(r);
                r.setOnClickListener(v -> { d.dismiss(); addExercise(e[0]); });
            }
            if (!f.isEmpty() && !exact) {
                final String name = q.getText().toString().trim();
                TextView c = Ui.chip(this, "+ Создать «" + name + "»", true);
                items.addView(c, Ui.lp(this, 10));
                c.setOnClickListener(v -> { d.dismiss(); Store.addCustom(this, db, name); addExercise(name); });
            }
        };
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { fill[0].run(); }
            public void afterTextChanged(Editable s) { }
        });
        fill[0].run();
    }

    private void finishWorkout() {
        JSONArray ea = Store.arr(ses, "ex"), out = new JSONArray();
        int prs = 0;
        for (int i = 0; i < ea.length(); i++) {
            JSONObject e = ea.optJSONObject(i);
            JSONArray ss = Store.arr(e, "s"), keep = new JSONArray();
            for (int j = 0; j < ss.length(); j++) {
                JSONObject t = ss.optJSONObject(j);
                if (t.optBoolean("d")) { keep.put(t); if (t.optBoolean("pr")) prs++; }
            }
            if (keep.length() > 0) { Store.put(e, "s", keep); out.put(e); }
        }
        if (out.length() == 0) {
            Ui.confirm(this, "Нет выполненных подходов. Удалить тренировку?", "Удалить", () -> {
                JSONArray a = Store.arr(db, "sessions");
                for (int k = 0; k < a.length(); k++) if (a.optJSONObject(k) == ses) { a.remove(k); break; }
                Store.save(this, db);
                finish();
            });
            return;
        }
        Store.put(ses, "ex", out);
        Store.put(ses, "end", System.currentTimeMillis());
        Store.save(this, db);
        long min = Math.max(1, (ses.optLong("end") - ses.optLong("id")) / 60000);
        LinearLayout l = Ui.sheet(this);
        l.addView(Ui.label(this, "Тренировка завершена 🎉", 20, Ui.WHITE, true));
        l.addView(Ui.label(this, "Время: " + min + " мин", 15, Ui.DIM, false), Ui.lp(this, 12));
        l.addView(Ui.label(this, "Подходов: " + Store.sets(ses), 15, Ui.DIM, false), Ui.lp(this, 4));
        l.addView(Ui.label(this, "Объём: " + Store.fmt(Math.round(Store.volume(ses))) + " кг", 15, Ui.DIM, false), Ui.lp(this, 4));
        if (prs > 0) l.addView(Ui.label(this, "🏆 Рекордов: " + prs, 16, Ui.ACCENT, true), Ui.lp(this, 8));
        Button ok = Ui.button(this, "Отлично", Ui.ACCENT, Color.BLACK);
        l.addView(ok, Ui.lp(this, 16));
        final Dialog d = Ui.dialog(this, l);
        d.setCancelable(false);
        ok.setOnClickListener(v -> { d.dismiss(); finish(); });
    }
}
