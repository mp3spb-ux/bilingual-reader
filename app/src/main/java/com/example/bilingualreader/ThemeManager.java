package com.example.bilingualreader;

import android.app.Activity;
import android.content.Context;

/** Хранит и применяет выбранную пользователем тему оформления. */
public final class ThemeManager {

    public static final String[] NAMES = {
            "Индиго (светлая)", "Тёмная", "Сепия", "Лесная"
    };

    private static final int[] STYLES = {
            R.style.AppTheme,
            R.style.AppThemeDark,
            R.style.AppThemeSepia,
            R.style.AppThemeForest
    };

    private ThemeManager() {}

    /** По умолчанию — Сепия (индекс 2). */
    public static int current(Context ctx) {
        return ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getInt("theme", 2);
    }

    /** Вызывать до setContentView(). */
    public static void apply(Activity a) {
        int index = current(a);
        if (index < 0 || index >= STYLES.length) index = 0;
        a.setTheme(STYLES[index]);
    }

    public static void set(Context ctx, int index) {
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit().putInt("theme", index).apply();
    }
}