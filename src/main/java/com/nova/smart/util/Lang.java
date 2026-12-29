package com.nova.smart.util;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ngôn ngữ hiển thị. Chữ trong code là tiếng Việt; bản tiếng Anh nằm ở resources/lang/en.txt. Câu
 * chưa có bản dịch sẽ hiện nguyên tiếng Việt.
 */
public final class Lang {
    private static final Map<String, String> EXACT = new LinkedHashMap<>();
    private static final Map<Pattern, String> PATTERNS = new LinkedHashMap<>();
    private static boolean english;

    static {
        load();
        english = "en".equals(System.getProperty("nova.lang", saved()));
    }

    private Lang() {}

    public static boolean english() {
        return english;
    }

    /** Đổi ngôn ngữ và nhớ lựa chọn cho lần mở sau. */
    public static void use(boolean toEnglish) {
        english = toEnglish;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), english ? "en" : "vi");
        } catch (IOException unsaved) {
            // Không ghi được thì lần sau mở lại bằng tiếng Việt, phiên này vẫn dùng bình thường.
        }
    }

    public static String t(String text) {
        if (!english || text == null || text.isBlank()) {
            return text;
        }
        String key = text.strip();
        String found = find(key);
        return found == null ? text : text.replace(key, found);
    }

    /** Tên trường: cùng một chữ tiếng Việt nhưng tiếng Anh dùng số ít, ví dụ Product. */
    public static String field(String text) {
        String singular = english ? EXACT.get(text + " [1]") : null;
        return singular == null ? t(text) : singular;
    }

    /** Dịch chữ đã có sẵn trên màn hình; giữ bản gốc để đổi qua lại được. */
    public static void apply(Node node) {
        if (node instanceof Labeled labeled) {
            labeled.setText(
                    t((String) node.getProperties().computeIfAbsent("vi", k -> labeled.getText())));
        } else if (node instanceof TextInputControl input) {
            input.setPromptText(
                    t(
                            (String)
                                    node.getProperties()
                                            .computeIfAbsent("vi", k -> input.getPromptText())));
        } else if (node instanceof Parent parent && !node.getStyleClass().contains("language-switch")) {
            parent.getChildrenUnmodifiable().forEach(Lang::apply);
        }
    }

    private static String find(String key) {
        String exact = EXACT.get(key);
        if (exact != null) {
            return exact;
        }
        for (var entry : PATTERNS.entrySet()) {
            Matcher matcher = entry.getKey().matcher(key);
            if (matcher.matches()) {
                String result = entry.getValue();
                for (int i = 1; i <= matcher.groupCount(); i++) {
                    result = result.replace("{" + i + "}", t(matcher.group(i)));
                }
                return result;
            }
        }
        return null;
    }

    private static void load() {
        try (var input = Lang.class.getResourceAsStream("/lang/en.txt")) {
            String all = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            for (String line : all.split("\\R")) {
                int split = line.indexOf(" => ");
                if (line.startsWith("#") || split < 0) {
                    continue;
                }
                String from = line.substring(0, split).strip().replace("\\n", "\n");
                String to = line.substring(split + 4).strip().replace("\\n", "\n");
                if (from.contains("{1}")) {
                    String regex = Pattern.quote(from).replaceAll("\\{\\d}", "\\\\E(.+)\\\\Q");
                    PATTERNS.put(Pattern.compile(regex, Pattern.DOTALL), to);
                } else {
                    EXACT.put(from, to);
                }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static Path file() {
        return Path.of(System.getProperty("nova.home", "."), "data", "language.txt");
    }

    private static String saved() {
        try {
            return Files.exists(file()) ? Files.readString(file()).strip() : "vi";
        } catch (IOException unreadable) {
            return "vi";
        }
    }
}
