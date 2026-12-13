package com.liftlog.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class Store {
    static final String[][] LIB = {
            {"Жим лёжа", "Грудь"}, {"Жим гантелей", "Грудь"}, {"Разведение гантелей лёжа", "Грудь"}, {"Отжимания на брусьях", "Грудь"},
            {"Подтягивания", "Спина"}, {"Вертикальная тяга обратным хватом", "Спина"}, {"Тяга гантелей в наклоне", "Спина"},
            {"Горизонтальная тяга", "Спина"}, {"Становая тяга", "Спина"},
            {"Подъём штанги на бицепс", "Руки"}, {"Подъём гантелей сидя", "Руки"}, {"Разгибания со штангой лёжа", "Руки"}, {"Разгибания на блоке", "Руки"},
            {"Жим штанги сидя", "Плечи"}, {"Махи в стороны и перед собой", "Плечи"},
            {"Приседания со штангой", "Ноги"}, {"Разгибания на ноги", "Ноги"}, {"Выпады", "Ноги"}, {"Жим ногами", "Ноги"}, {"Румынская тяга", "Ноги"},
            {"Скручивания", "Пресс"}, {"Подъём ног в висе", "Пресс"}};
    static final String[][] TPL = {
            {"Грудь · Бицепс", "Разведение гантелей лёжа|Жим лёжа|Жим гантелей|Подъём штанги на бицепс|Подъём гантелей сидя"},
            {"Спина · Трицепс", "Подтягивания|Вертикальная тяга обратным хватом|Тяга гантелей в наклоне|Горизонтальная тяга|Разгибания со штангой лёжа|Разгибания на блоке"},
            {"Плечи · Ноги", "Махи в стороны и перед собой|Жим штанги сидя|Разгибания на ноги|Выпады|Жим ногами"}};

    static SharedPreferences p(Context c) { return c.getSharedPreferences("liftlog", Context.MODE_PRIVATE); }

    static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (Exception ignored) { } }

    static JSONArray arr(JSONObject o, String k) {
        JSONArray a = o.optJSONArray(k);
        if (a == null) { a = new JSONArray(); put(o, k, a); }
        return a;
    }

    static JSONObject db(Context c) {
        try { String s = p(c).getString("db", null); if (s != null) return new JSONObject(s); } catch (Exception ignored) { }
        return new JSONObject();
    }

    static void save(Context c, JSONObject d) { p(c).edit().putString("db", d.toString()).apply(); }

    static String fmt(double w) { return w == Math.rint(w) ? String.valueOf((long) w) : String.format(Locale.US, "%.1f", w); }

    static double est(double w, double r) { return w * (1 + r / 30.0); }

    static JSONObject active(JSONObject d) {
        JSONArray s = arr(d, "sessions");
        for (int i = 0; i < s.length(); i++) { JSONObject x = s.optJSONObject(i); if (x != null && x.optLong("end") == 0) return x; }
        return null;
    }

    static List<JSONObject> finished(JSONObject d) {
        List<JSONObject> out = new ArrayList<>();
        JSONArray s = arr(d, "sessions");
        for (int i = 0; i < s.length(); i++) { JSONObject x = s.optJSONObject(i); if (x != null && x.optLong("end") > 0) out.add(x); }
        Collections.sort(out, new Comparator<JSONObject>() {
            public int compare(JSONObject a, JSONObject b) { return Long.compare(b.optLong("id"), a.optLong("id")); }
        });
        return out;
    }

    static JSONObject lastEx(JSONObject d, String name) {
        for (JSONObject s : finished(d)) {
            JSONArray ea = arr(s, "ex");
            for (int i = 0; i < ea.length(); i++) {
                JSONObject e = ea.optJSONObject(i);
                if (e != null && name.equals(e.optString("n")) && arr(e, "s").length() > 0) return e;
            }
        }
        return null;
    }

    static JSONObject newEx(JSONObject d, String name) {
        JSONObject e = new JSONObject();
        put(e, "n", name);
        JSONArray ss = new JSONArray();
        JSONObject last = lastEx(d, name);
        if (last != null) {
            JSONArray ls = arr(last, "s");
            for (int i = 0; i < ls.length(); i++) {
                JSONObject t = ls.optJSONObject(i), n = new JSONObject();
                put(n, "w", t.optDouble("w")); put(n, "r", t.optInt("r")); put(n, "d", false);
                ss.put(n);
            }
        }
        if (ss.length() == 0) { JSONObject n = new JSONObject(); put(n, "w", 0.0); put(n, "r", 10); put(n, "d", false); ss.put(n); }
        put(e, "s", ss);
        return e;
    }

    static JSONObject start(Context c, JSONObject d, String name, String[] ex) {
        JSONObject s = new JSONObject();
        put(s, "id", System.currentTimeMillis()); put(s, "end", 0L); put(s, "name", name);
        JSONArray ea = new JSONArray();
        for (String n : ex) ea.put(newEx(d, n));
        put(s, "ex", ea);
        arr(d, "sessions").put(s);
        save(c, d);
        return s;
    }

    static List<String[]> library(JSONObject d) {
        List<String[]> out = new ArrayList<>();
        for (String[] x : LIB) out.add(x);
        JSONArray cu = arr(d, "custom");
        for (int i = 0; i < cu.length(); i++) { JSONObject o = cu.optJSONObject(i); if (o != null) out.add(new String[]{o.optString("n"), o.optString("g", "Другое")}); }
        return out;
    }

    static void addCustom(Context c, JSONObject d, String name) {
        JSONObject o = new JSONObject();
        put(o, "n", name); put(o, "g", "Другое");
        arr(d, "custom").put(o);
        save(c, d);
    }

    /** {максимальный вес, лучший расчётный 1ПМ} по завершённым тренировкам. */
    static double[] best(JSONObject d, String name) {
        double mw = 0, m1 = 0;
        for (JSONObject s : finished(d)) {
            JSONArray ea = arr(s, "ex");
            for (int i = 0; i < ea.length(); i++) {
                JSONObject e = ea.optJSONObject(i);
                if (e == null || !name.equals(e.optString("n"))) continue;
                JSONArray ss = arr(e, "s");
                for (int j = 0; j < ss.length(); j++) {
                    JSONObject t = ss.optJSONObject(j);
                    if (t == null || !t.optBoolean("d")) continue;
                    mw = Math.max(mw, t.optDouble("w")); m1 = Math.max(m1, est(t.optDouble("w"), t.optInt("r")));
                }
            }
        }
        return new double[]{mw, m1};
    }

    static double volume(JSONObject s) {
        double v = 0;
        JSONArray ea = arr(s, "ex");
        for (int i = 0; i < ea.length(); i++) {
            JSONArray ss = arr(ea.optJSONObject(i), "s");
            for (int j = 0; j < ss.length(); j++) { JSONObject t = ss.optJSONObject(j); if (t.optBoolean("d")) v += t.optDouble("w") * t.optInt("r"); }
        }
        return v;
    }

    static int sets(JSONObject s) {
        int n = 0;
        JSONArray ea = arr(s, "ex");
        for (int i = 0; i < ea.length(); i++) {
            JSONArray ss = arr(ea.optJSONObject(i), "s");
            for (int j = 0; j < ss.length(); j++) if (ss.optJSONObject(j).optBoolean("d")) n++;
        }
        return n;
    }

    static long weekStart() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_YEAR, -((c.get(Calendar.DAY_OF_WEEK) + 5) % 7));
        return c.getTimeInMillis();
    }
}
