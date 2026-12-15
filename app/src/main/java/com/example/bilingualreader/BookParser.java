package com.example.bilingualreader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Основной формат книги — JSON:
 * {
 *   "title": "необязательное название",
 *   "paragraphs": [
 *     [ ["основное", "дополнение"], ["основное"], {"main": "x", "aux": "y"} ],
 *     ...
 *   ]
 * }
 * Слово может быть: строкой (только основное), массивом [основное, дополнение]
 * или объектом {"main": ..., "aux": ...}.
 *
 * Старый формат (слово|перевод, абзацы через пустую строку, # — комментарий)
 * поддерживается для файлов, не являющихся JSON.
 */
public class BookParser {

    public static class Word {
        public final String main;
        public final String aux; // может быть null

        public Word(String main, String aux) {
            this.main = main;
            this.aux = aux;
        }
    }

    public static class Paragraph {
        public final List<Word> words = new ArrayList<>();
    }

    public static List<Paragraph> parse(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                return parseJson(trimmed);
            } catch (Exception e) {
                // некорректный JSON — падаем в старый формат
            }
        }
        return parseLegacy(trimmed);
    }

    private static List<Paragraph> parseJson(String text) throws Exception {
        List<Paragraph> result = new ArrayList<>();
        JSONArray paragraphs;
        if (text.startsWith("{")) {
            paragraphs = new JSONObject(text).optJSONArray("paragraphs");
        } else {
            paragraphs = new JSONArray(text);
        }
        if (paragraphs == null) return result;

        for (int i = 0; i < paragraphs.length(); i++) {
            Object p = paragraphs.get(i);
            if (!(p instanceof JSONArray)) continue;
            Paragraph para = new Paragraph();
            JSONArray words = (JSONArray) p;
            for (int j = 0; j < words.length(); j++) {
                Word w = parseWord(words.get(j));
                if (w != null) para.words.add(w);
            }
            if (!para.words.isEmpty()) result.add(para);
        }
        return result;
    }

    private static Word parseWord(Object w) {
        if (w instanceof String) {
            String s = ((String) w).trim();
            return s.isEmpty() ? null : new Word(s, null);
        }
        if (w instanceof JSONArray) {
            JSONArray a = (JSONArray) w;
            if (a.length() == 0) return null;
            String main = a.optString(0, "").trim();
            if (main.isEmpty()) return null;
            String aux = a.length() > 1 ? a.optString(1, "").trim() : "";
            return new Word(main, aux.isEmpty() ? null : aux);
        }
        if (w instanceof JSONObject) {
            JSONObject o = (JSONObject) w;
            String main = o.optString("main", "").trim();
            if (main.isEmpty()) return null;
            String aux = o.optString("aux", "").trim();
            return new Word(main, aux.isEmpty() ? null : aux);
        }
        return null;
    }

    private static List<Paragraph> parseLegacy(String text) {
        List<Paragraph> result = new ArrayList<>();
        Paragraph current = null;

        for (String rawLine : text.split("\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                if (current != null && !current.words.isEmpty()) {
                    result.add(current);
                    current = null;
                }
                continue;
            }
            if (line.startsWith("#")) {
                continue;
            }
            if (current == null) {
                current = new Paragraph();
            }
            for (String token : line.split("\\s+")) {
                if (token.isEmpty()) continue;
                int bar = token.indexOf('|');
                if (bar >= 0) {
                    String main = token.substring(0, bar);
                    String aux = token.substring(bar + 1);
                    current.words.add(new Word(main, aux.isEmpty() ? null : aux));
                } else {
                    current.words.add(new Word(token, null));
                }
            }
        }
        if (current != null && !current.words.isEmpty()) {
            result.add(current);
        }
        return result;
    }
}