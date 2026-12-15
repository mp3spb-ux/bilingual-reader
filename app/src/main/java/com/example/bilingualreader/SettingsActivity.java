package com.example.bilingualreader;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;

public class SettingsActivity extends Activity {

    public static final String[] LANG_NAMES = {"Русский", "English"};

    private TextView themeValue;
    private TextView langValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.apply(this);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        themeValue = findViewById(R.id.themeValue);
        findViewById(R.id.themeRow).setOnClickListener(v -> showThemeDialog());

        langValue = findViewById(R.id.langValue);
        findViewById(R.id.langRow).setOnClickListener(v -> showLangDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        themeValue.setText(ThemeManager.NAMES[ThemeManager.current(this)]);
        langValue.setText(LANG_NAMES[currentLang()]);
    }

    private int currentLang() {
        return getSharedPreferences("settings", MODE_PRIVATE)
                .getInt("priority_lang", 0);
    }

    private void showLangDialog() {
        int current = currentLang();
        new AlertDialog.Builder(this)
                .setTitle(R.string.lang_title)
                .setSingleChoiceItems(LANG_NAMES, current, null)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    ListView list = ((AlertDialog) d).getListView();
                    int selected = list.getCheckedItemPosition();
                    if (selected >= 0 && selected != current) {
                        getSharedPreferences("settings", MODE_PRIVATE)
                                .edit().putInt("priority_lang", selected).apply();
                        langValue.setText(LANG_NAMES[selected]);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showThemeDialog() {
        int current = ThemeManager.current(this);
        new AlertDialog.Builder(this)
                .setTitle(R.string.theme_title)
                .setSingleChoiceItems(ThemeManager.NAMES, current, null)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    ListView list = ((AlertDialog) d).getListView();
                    int selected = list.getCheckedItemPosition();
                    if (selected >= 0 && selected != current) {
                        ThemeManager.set(this, selected);
                        recreate();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}