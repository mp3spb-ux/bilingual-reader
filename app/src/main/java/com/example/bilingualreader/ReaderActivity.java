package com.example.bilingualreader;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ReaderActivity extends Activity {

    private static final int MIN_SIZE = 12;
    private static final int MAX_SIZE = 40;

    private LinearLayout content;
    private int mainSizeSp = 20;
    private String bookPath;
    private String bookTitle;
    private List<BookParser.Paragraph> paragraphs;
    private boolean swapped; // показывать auxiliary как основной язык

    private int appliedThemeIndex;
    private int primaryTextColor;
    private int accentTextColor;
    private int highlightBgColor;
    private int highlightTextColor;

    private int themeColor(int attrRes) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(attrRes, tv, true);
        return tv.data;
    }

    private final List<TextView> mainViews = new ArrayList<>();
    private final List<TextView> auxViews = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appliedThemeIndex = ThemeManager.current(this);
        ThemeManager.apply(this);
        setContentView(R.layout.activity_reader);

        primaryTextColor = themeColor(R.attr.primaryText);
        accentTextColor = themeColor(R.attr.accentText);
        highlightBgColor = themeColor(R.attr.highlightBg);
        highlightTextColor = themeColor(R.attr.highlightText);

        bookPath = getIntent().getStringExtra("path");
        bookTitle = getIntent().getStringExtra("title");

        TextView titleView = findViewById(R.id.readerTitle);
        titleView.setText(bookTitle != null ? bookTitle : "");

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        content = findViewById(R.id.readerContent);
        ScrollView scroll = findViewById(R.id.readerScroll);

        android.content.SharedPreferences readerPrefs =
                getSharedPreferences("reader", MODE_PRIVATE);
        String swapKey = "swap_" + bookPath;
        int priorityLang = getSharedPreferences("settings", MODE_PRIVATE)
                .getInt("priority_lang", 0);
        // без личного переключения книга следует глобальному приоритетному языку
        swapped = readerPrefs.contains(swapKey)
                ? readerPrefs.getBoolean(swapKey, false)
                : priorityLang == 1;

        Button swapLang = findViewById(R.id.swapLang);
        swapLang.setOnClickListener(v -> {
            swapped = !swapped;
            readerPrefs.edit().putBoolean(swapKey, swapped).apply();
            buildViews();
        });

        Button fontDown = findViewById(R.id.fontDown);
        Button fontUp = findViewById(R.id.fontUp);
        fontDown.setOnClickListener(v -> changeFontSize(-2));
        fontUp.setOnClickListener(v -> changeFontSize(+2));

        // тап по пустому месту — снять выделение
        scroll.setOnClickListener(v -> clearSelection());

        renderBook();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ThemeManager.current(this) != appliedThemeIndex) {
            recreate();
        }
    }

    private void renderBook() {
        String text = readBook();
        if (text == null) {
            Toast.makeText(this, "Не удалось открыть книгу", Toast.LENGTH_SHORT).show();
            return;
        }
        paragraphs = BookParser.parse(text);
        buildViews();
    }

    private void buildViews() {
        mainViews.clear();
        auxViews.clear();
        content.removeAllViews();
        if (paragraphs == null) return;

        float density = getResources().getDisplayMetrics().density;
        int paragraphGap = Math.round(24 * density);

        for (BookParser.Paragraph paragraph : paragraphs) {
            WordFlowLayout flow = new WordFlowLayout(this, null);
            flow.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            for (BookParser.Word word : paragraph.words) {
                flow.addView(makeWordCell(word));
            }
            content.addView(flow);

            // отступ между абзацами
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, paragraphGap));
            content.addView(spacer);
        }
        applyFontSizes();
    }

    private View makeWordCell(BookParser.Word word) {
        String main = word.main;
        String aux = word.aux;
        if (swapped && aux != null) {
            String t = main;
            main = aux;
            aux = t;
        }

        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(8, 4, 8, 4);
        cell.setBackgroundResource(android.R.color.transparent);

        TextView auxView = new TextView(this);
        auxView.setText(aux != null ? aux : "");
        auxView.setTextColor(accentTextColor);
        auxView.setVisibility(aux != null ? View.VISIBLE : View.GONE);
        auxView.setSingleLine(true);

        TextView mainView = new TextView(this);
        mainView.setText(main);
        mainView.setTextColor(primaryTextColor);
        mainView.setSingleLine(true);

        cell.addView(auxView);
        cell.addView(mainView);

        cell.setOnClickListener(v -> {
            if (cell.isSelected()) {
                cell.setSelected(false);
                cell.setBackgroundResource(android.R.color.transparent);
                mainView.setTextColor(primaryTextColor);
            } else {
                clearSelection();
                cell.setSelected(true);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(highlightBgColor);
                bg.setCornerRadius(12f * getResources().getDisplayMetrics().density);
                cell.setBackground(bg);
                mainView.setTextColor(highlightTextColor);
            }
        });

        mainViews.add(mainView);
        auxViews.add(auxView);
        return cell;
    }

    private void clearSelection() {
        for (View child : findAllCells(content)) {
            child.setSelected(false);
            child.setBackgroundResource(android.R.color.transparent);
            TextView main = (TextView) ((LinearLayout) child).getChildAt(1);
            main.setTextColor(primaryTextColor);
        }
    }

    private List<View> findAllCells(View parent) {
        List<View> result = new ArrayList<>();
        collectCells(parent, result);
        return result;
    }

    private void collectCells(View parent, List<View> out) {
        if (parent instanceof android.view.ViewGroup) {
            for (int i = 0; i < ((android.view.ViewGroup) parent).getChildCount(); i++) {
                View child = ((android.view.ViewGroup) parent).getChildAt(i);
                if (child instanceof LinearLayout && ((LinearLayout) child).getOrientation() == LinearLayout.VERTICAL) {
                    out.add(child);
                } else {
                    collectCells(child, out);
                }
            }
        }
    }

    private void changeFontSize(int delta) {
        int newSize = mainSizeSp + delta;
        if (newSize < MIN_SIZE || newSize > MAX_SIZE) return;
        mainSizeSp = newSize;
        applyFontSizes();
    }

    private void applyFontSizes() {
        for (TextView tv : mainViews) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, mainSizeSp);
        }
        int auxSize = Math.max(8, Math.round(mainSizeSp * 0.6f));
        for (TextView tv : auxViews) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, auxSize);
        }
    }

    private String readBook() {
        if (bookPath == null) return null;
        try (InputStream in = new FileInputStream(new File(bookPath))) {
            byte[] buf = new byte[65536];
            StringBuilder sb = new StringBuilder();
            int read;
            while ((read = in.read(buf)) > 0) {
                sb.append(new String(buf, 0, read, "UTF-8"));
            }
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }
}