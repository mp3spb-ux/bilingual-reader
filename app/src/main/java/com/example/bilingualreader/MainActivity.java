package com.example.bilingualreader;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private File booksDir;
    private final List<Entry> entries = new ArrayList<>();
    private EntryAdapter adapter;
    private ListView bookList;
    private TextView emptyView;
    private int appliedThemeIndex;
    /** Группы, которые пользователь развернул. Всё остальное свёрнуто (по умолчанию). */
    private final Set<String> expandedGroups = new HashSet<>();
    private SharedPreferences prefs;

    /** Элемент списка: группа (dir != null, file == null) или книга (file != null). */
    private static class Entry {
        final File dir;
        final File file;

        Entry(File dir) { this.dir = dir; this.file = null; }
        Entry(File dir, File file) { this.dir = dir; this.file = file; }
        boolean isGroup() { return file == null; }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appliedThemeIndex = ThemeManager.current(this);
        ThemeManager.apply(this);
        setContentView(R.layout.activity_main);

        booksDir = new File(getFilesDir(), "books");
        booksDir.mkdirs();
        syncAssetBooks();

        prefs = getSharedPreferences("ui", MODE_PRIVATE);
        expandedGroups.clear();
        for (String s : prefs.getString("expanded_groups", "").split(",")) {
            if (!s.isEmpty()) expandedGroups.add(s);
        }

        bookList = findViewById(R.id.bookList);
        emptyView = findViewById(R.id.emptyView);
        Button addButton = findViewById(R.id.addButton);
        Button addGroupButton = findViewById(R.id.addGroupButton);

        adapter = new EntryAdapter();
        bookList.setAdapter(adapter);

        bookList.setOnItemClickListener((parent, view, position, id) -> {
            Entry e = entries.get(position);
            if (e.isGroup()) {
                toggleGroup(e);
                return;
            }
            File file = e.file;
            Intent intent = new Intent(MainActivity.this, ReaderActivity.class);
            intent.putExtra("path", file.getAbsolutePath());
            intent.putExtra("title", titleFor(file));
            startActivity(intent);
        });

        bookList.setOnItemLongClickListener((parent, view, position, id) -> {
            Entry e = entries.get(position);
            if (e.isGroup()) showGroupActions(e);
            else showBookActions(e);
            return true;
        });

        addButton.setOnClickListener(v -> showAddDialog());
        addGroupButton.setOnClickListener(v -> showCreateGroupDialog());

        // стрелка «назад» на главном экране завершает приложение
        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        findViewById(R.id.settingsBtn).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ThemeManager.current(this) != appliedThemeIndex) {
            recreate();
            return;
        }
        reloadEntries();
    }

    private void toggleGroup(Entry group) {
        String name = group.dir.getName();
        if (expandedGroups.contains(name)) expandedGroups.remove(name);
        else expandedGroups.add(name);
        prefs.edit().putString("expanded_groups", TextUtils.join(",", expandedGroups)).apply();
        reloadEntries();
    }

    private class EntryAdapter extends BaseAdapter {
        @Override public int getCount() { return entries.size(); }
        @Override public Object getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int position) {
            return entries.get(position).isGroup() ? 0 : 1;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Entry e = entries.get(position);
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            if (e.isGroup()) {
                if (convertView == null || convertView.getId() != R.id.groupName) {
                    convertView = inflater.inflate(R.layout.list_item_group, parent, false);
                }
                TextView nameView = convertView.findViewById(R.id.groupName);
                TextView countView = convertView.findViewById(R.id.groupCount);
                File[] booksIn = listBooksIn(e.dir);
                boolean collapsed = !expandedGroups.contains(e.dir.getName());
                nameView.setText((collapsed ? "▸ " : "▾ ") + "📁 " + e.dir.getName());
                countView.setText(booksIn.length == 0 ? "" :
                        booksIn.length == 1 ? "1 книга" :
                        booksIn.length < 5 ? booksIn.length + " книги" : booksIn.length + " книг");
                return convertView;
            } else {
                if (convertView == null || convertView.getId() != R.id.bookTitle) {
                    convertView = inflater.inflate(R.layout.list_item_book, parent, false);
                }
                TextView titleView = convertView.findViewById(R.id.bookTitle);
                TextView previewView = convertView.findViewById(R.id.bookPreview);
                titleView.setText(titleFor(e.file));
                previewView.setText(previewFor(e.file));
                return convertView;
            }
        }
    }
    private File[] listBooksIn(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return new File[0];
        List<File> result = new ArrayList<>();
        for (File f : files) {
            if (f.isFile() && (f.getName().endsWith(".txt") || f.getName().endsWith(".json"))) {
                result.add(f);
            }
        }
        result.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return result.toArray(new File[0]);
    }

    private void reloadEntries() {
        entries.clear();
        File[] all = booksDir.listFiles();
        if (all != null) {
            List<File> groups = new ArrayList<>();
            List<File> rootBooks = new ArrayList<>();
            for (File f : all) {
                if (f.isDirectory()) groups.add(f);
                else if (f.getName().endsWith(".txt") || f.getName().endsWith(".json")) rootBooks.add(f);
            }
            groups.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            rootBooks.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            for (File g : groups) {
                entries.add(new Entry(g));
                if (!expandedGroups.contains(g.getName())) continue;
                for (File b : listBooksIn(g)) entries.add(new Entry(g, b));
            }
            for (File b : rootBooks) entries.add(new Entry(null, b));
        }
        adapter.notifyDataSetChanged();
        boolean empty = entries.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        bookList.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private String titleFor(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private String previewFor(File file) {
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buf = new byte[400];
            int read = in.read(buf);
            if (read <= 0) return "";
            String content = new String(buf, 0, read, "UTF-8").trim();
            if (content.startsWith("{") || content.startsWith("[")) {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("\"title\"\\s*:\\s*\"([^\"]*)\"").matcher(content);
                String title = m.find() ? m.group(1) : "";
                return title.isEmpty() ? "JSON-книга" : title;
            }
            content = content.replaceAll("[|#]", "").replaceAll("\\s+", " ").trim();
            return content.length() > 80 ? content.substring(0, 80) + "…" : content;
        } catch (IOException e) {
            return "";
        }
    }

    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_book, null);
        EditText titleInput = dialogView.findViewById(R.id.titleInput);
        EditText textInput = dialogView.findViewById(R.id.textInput);

        new AlertDialog.Builder(this)
                .setTitle("Новая книга")
                .setView(dialogView)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String text = textInput.getText().toString().trim();
                    if (title.isEmpty() || text.isEmpty()) {
                        Toast.makeText(this, "Заполните название и текст", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    saveBook(title, text);
                    reloadEntries();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveBook(String title, String text) {
        String safeName = sanitizeName(title);
        if (safeName.isEmpty()) safeName = "book_" + System.currentTimeMillis();
        String ext = text.trim().startsWith("{") || text.trim().startsWith("[") ? ".json" : ".txt";
        File file = new File(booksDir, safeName + ext);
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes("UTF-8"));
        } catch (IOException e) {
            Toast.makeText(this, "Не удалось сохранить: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String sanitizeName(String name) {
        return name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
    }

    private void showCreateGroupDialog() {
        EditText input = new EditText(this);
        input.setHint(R.string.dialog_title_new_group);
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_title_group)
                .setView(input)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    String name = sanitizeName(input.getText().toString().trim());
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Введите название группы", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    File dir = new File(booksDir, name);
                    if (dir.exists()) {
                        Toast.makeText(this, "Такая группа уже есть", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (dir.mkdirs()) {
                        Toast.makeText(this, getString(R.string.group_created, name), Toast.LENGTH_SHORT).show();
                        reloadEntries();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showGroupActions(Entry group) {
        new AlertDialog.Builder(this)
                .setTitle("📁 " + group.dir.getName())
                .setItems(new String[]{"Переименовать", "Удалить группу"}, (d, which) -> {
                    if (which == 0) renameGroup(group);
                    else deleteGroup(group);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void renameGroup(Entry group) {
        EditText input = new EditText(this);
        input.setText(group.dir.getName());
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_title_group)
                .setView(input)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    String name = sanitizeName(input.getText().toString().trim());
                    if (name.isEmpty() || name.equals(group.dir.getName())) return;
                    File target = new File(booksDir, name);
                    if (target.exists()) {
                        Toast.makeText(this, "Такая группа уже есть", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (group.dir.renameTo(target)) {
                        Toast.makeText(this, R.string.group_renamed, Toast.LENGTH_SHORT).show();
                        reloadEntries();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteGroup(Entry group) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_group_title)
                .setMessage(R.string.delete_group_msg)
                .setPositiveButton("Удалить", (d, which) -> {
                    for (File b : listBooksIn(group.dir)) {
                        b.renameTo(new File(booksDir, b.getName()));
                    }
                    group.dir.delete();
                    Toast.makeText(this, R.string.group_deleted, Toast.LENGTH_SHORT).show();
                    reloadEntries();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBookActions(Entry book) {
        List<String> groupNames = new ArrayList<>();
        File[] all = booksDir.listFiles();
        if (all != null) {
            for (File f : all) {
                if (f.isDirectory() && !f.equals(book.dir)) groupNames.add(f.getName());
            }
        }
        groupNames.sort(String::compareToIgnoreCase);

        String[] options = new String[groupNames.size() + 2];
        options[0] = getString(R.string.move_to_group);
        if (groupNames.isEmpty()) options[0] = getString(R.string.move_to_group) + " (нет групп)";
        for (int i = 0; i < groupNames.size(); i++) options[i + 1] = groupNames.get(i);
        options[options.length - 1] = "Удалить книгу";

        new AlertDialog.Builder(this)
                .setTitle(titleFor(book.file))
                .setItems(options, (d, which) -> {
                    if (which == options.length - 1) {
                        confirmDelete(book);
                    } else if (which == 0) {
                        if (groupNames.isEmpty()) {
                            Toast.makeText(this, "Сначала создайте группу", Toast.LENGTH_SHORT).show();
                        } else {
                            moveBookToGroup(book, new File(booksDir, groupNames.get(0)));
                        }
                    } else {
                        moveBookToGroup(book, new File(booksDir, groupNames.get(which - 1)));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void moveBookToGroup(Entry book, File targetDir) {
        File target = new File(targetDir, book.file.getName());
        if (target.exists()) {
            Toast.makeText(this, "Книга с таким названием уже в группе", Toast.LENGTH_SHORT).show();
            return;
        }
        if (book.file.renameTo(target)) {
            Toast.makeText(this, getString(R.string.moved_to_group, targetDir.getName()), Toast.LENGTH_SHORT).show();
            reloadEntries();
        } else {
            Toast.makeText(this, "Не удалось перенести книгу", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete(Entry book) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(titleFor(book.file))
                .setPositiveButton("Удалить", (d, which) -> {
                    book.file.delete();
                    reloadEntries();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Копирует книги из assets в папку книг, если их ещё нет:
     *  - *.json в корне assets → группа «Демо»;
     *  - assets/books/<группа>/*.json → одноимённая группа.
     * Вызывается при каждом запуске, уже существующие файлы не трогает.
     */
    private void syncAssetBooks() {
        try {
            copyAssetDir("", new File(booksDir, "Демо"), true);
            for (String group : getResources().getAssets().list("books")) {
                File dir = new File(booksDir, group);
                dir.mkdirs();
                copyAssetDir("books/" + group, dir, false);
            }
        } catch (IOException e) {
            // книги из assets опциональны
        }
    }

    private void copyAssetDir(String assetPath, File destDir, boolean onlyJson) {
        destDir.mkdirs();
        try {
            for (String name : getResources().getAssets().list(assetPath)) {
                if (onlyJson && !name.endsWith(".json")) continue;
                File target = new File(destDir, name);
                if (target.exists()) continue;
                try (InputStream in = getResources().getAssets().open(assetPath + "/" + name);
                     OutputStream out = new FileOutputStream(target)) {
                    byte[] buf = new byte[4096];
                    int read;
                    while ((read = in.read(buf)) > 0) {
                        out.write(buf, 0, read);
                    }
                }
            }
        } catch (IOException e) {
            // файл опционален
        }
    }
}