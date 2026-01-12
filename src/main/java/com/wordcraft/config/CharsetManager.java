package com.wordcraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.wordcraft.WordCraftMod;
import com.wordcraft.util.WordcraftText;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CharsetManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type CHARSET_TYPE = new TypeToken<Map<String, List<List<Integer>>>>() {}.getType();
    private static final Map<Character, boolean[][]> CHARSET = new LinkedHashMap<>();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("wordcraft").resolve("charset.json");

    private CharsetManager() {}

    public static void init() {
        ensureDefaultFile();
        load();
    }

    public static boolean[][] getPattern(char c) {
        boolean[][] pattern = CHARSET.get(c);
        if (pattern != null) {
            return pattern;
        }
        char upper = Character.toUpperCase(c);
        if (upper != c) {
            pattern = CHARSET.get(upper);
            if (pattern != null) {
                return pattern;
            }
        }
        char lower = Character.toLowerCase(c);
        return lower == c ? null : CHARSET.get(lower);
    }

    public static Set<Character> getAvailableCharacters() {
        return Collections.unmodifiableSet(CHARSET.keySet());
    }

    private static void ensureDefaultFile() {
        if (Files.exists(CONFIG_PATH)) {
            return;
        }
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            boolean copied = copyDefaultCharset();
            if (copied) {
                WordCraftMod.LOGGER.info("Created default charset at {}", CONFIG_PATH);
                return;
            }
        } catch (IOException e) {
            WordCraftMod.LOGGER.error("Failed to create default charset file", e);
            return;
        }
        try {
            Map<String, List<List<Integer>>> defaults = buildDefaultCharset();
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(defaults, writer);
            }
            WordCraftMod.LOGGER.info("Created default charset from built-in patterns at {}", CONFIG_PATH);
        } catch (IOException e) {
            WordCraftMod.LOGGER.error("Failed to create fallback charset file", e);
        }
    }

    private static boolean copyDefaultCharset() throws IOException {
        try (var stream = CharsetManager.class.getResourceAsStream("/assets/wordcraft/charset.json")) {
            if (stream == null) {
                return false;
            }
            Files.copy(stream, CONFIG_PATH);
            return true;
        }
    }

    private static void load() {
        CHARSET.clear();
        if (!Files.exists(CONFIG_PATH)) {
            WordCraftMod.LOGGER.warn("Charset file missing at {}", CONFIG_PATH);
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            Map<String, List<List<Integer>>> data = GSON.fromJson(reader, CHARSET_TYPE);
            if (data == null) {
                return;
            }
            data.forEach((key, rows) -> {
                if (key == null || key.length() != 1) {
                    return;
                }
                boolean[][] pattern = toPattern(rows);
                if (pattern != null) {
                    CHARSET.put(key.charAt(0), pattern);
                }
            });
            WordCraftMod.LOGGER.info("Loaded {} character patterns", CHARSET.size());
        } catch (IOException e) {
            WordCraftMod.LOGGER.error("Failed to read charset file", e);
        }
    }

    private static boolean[][] toPattern(List<List<Integer>> rows) {
        if (rows == null || rows.size() != WordcraftText.CHAR_HEIGHT) {
            return null;
        }
        boolean[][] result = new boolean[WordcraftText.CHAR_HEIGHT][WordcraftText.CHAR_WIDTH];
        for (int row = 0; row < WordcraftText.CHAR_HEIGHT; row++) {
            List<Integer> cols = rows.get(row);
            if (cols == null || cols.size() != WordcraftText.CHAR_WIDTH) {
                return null;
            }
            for (int col = 0; col < WordcraftText.CHAR_WIDTH; col++) {
                result[row][col] = cols.get(col) != 0;
            }
        }
        return result;
    }

    private static Map<String, List<List<Integer>>> buildDefaultCharset() {
        Map<String, List<List<Integer>>> map = new LinkedHashMap<>();
        for (Map.Entry<Character, String[]> entry : DefaultCharacters.PATTERNS.entrySet()) {
            List<List<Integer>> rows = entryToRows(entry.getValue());
            map.put(String.valueOf(entry.getKey()), rows);
        }
        return map;
    }

    private static List<List<Integer>> entryToRows(String[] lines) {
        if (lines.length != WordcraftText.CHAR_HEIGHT) {
            throw new IllegalArgumentException("Invalid default charset height for lines: " + lines.length);
        }
        List<List<Integer>> rows = new java.util.ArrayList<>();
        for (String line : lines) {
            if (line.length() != WordcraftText.CHAR_WIDTH) {
                throw new IllegalArgumentException("Invalid default charset width for line " + line);
            }
            List<Integer> cols = new java.util.ArrayList<>(WordcraftText.CHAR_WIDTH);
            for (char c : line.toCharArray()) {
                cols.add(c == '1' ? 1 : 0);
            }
            rows.add(cols);
        }
        return rows;
    }

    private static final class DefaultCharacters {
        private static final Map<Character, String[]> PATTERNS = new LinkedHashMap<>();

        static {
            PATTERNS.put(' ', new String[]{
                    "00000",
                    "00000",
                    "00000",
                    "00000",
                    "00000",
                    "00000",
                    "00000"
            });
            PATTERNS.put('A', new String[]{
                    "01110",
                    "10001",
                    "10001",
                    "11111",
                    "10001",
                    "10001",
                    "10001"
            });
            PATTERNS.put('B', new String[]{
                    "11110",
                    "10001",
                    "10001",
                    "11110",
                    "10001",
                    "10001",
                    "11110"
            });
            PATTERNS.put('C', new String[]{
                    "01111",
                    "10000",
                    "10000",
                    "10000",
                    "10000",
                    "10000",
                    "01111"
            });
            PATTERNS.put('D', new String[]{
                    "11110",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "11110"
            });
            PATTERNS.put('E', new String[]{
                    "11111",
                    "10000",
                    "10000",
                    "11110",
                    "10000",
                    "10000",
                    "11111"
            });
            PATTERNS.put('F', new String[]{
                    "11111",
                    "10000",
                    "10000",
                    "11110",
                    "10000",
                    "10000",
                    "10000"
            });
            PATTERNS.put('G', new String[]{
                    "01111",
                    "10000",
                    "10000",
                    "10111",
                    "10001",
                    "10001",
                    "01111"
            });
            PATTERNS.put('H', new String[]{
                    "10001",
                    "10001",
                    "10001",
                    "11111",
                    "10001",
                    "10001",
                    "10001"
            });
            PATTERNS.put('I', new String[]{
                    "01110",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "01110"
            });
            PATTERNS.put('J', new String[]{
                    "00001",
                    "00001",
                    "00001",
                    "00001",
                    "10001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('K', new String[]{
                    "10001",
                    "10010",
                    "10100",
                    "11000",
                    "10100",
                    "10010",
                    "10001"
            });
            PATTERNS.put('L', new String[]{
                    "10000",
                    "10000",
                    "10000",
                    "10000",
                    "10000",
                    "10000",
                    "11111"
            });
            PATTERNS.put('M', new String[]{
                    "10001",
                    "11011",
                    "10101",
                    "10001",
                    "10001",
                    "10001",
                    "10001"
            });
            PATTERNS.put('N', new String[]{
                    "10001",
                    "11001",
                    "10101",
                    "10011",
                    "10001",
                    "10001",
                    "10001"
            });
            PATTERNS.put('O', new String[]{
                    "01110",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('P', new String[]{
                    "11110",
                    "10001",
                    "10001",
                    "11110",
                    "10000",
                    "10000",
                    "10000"
            });
            PATTERNS.put('Q', new String[]{
                    "01110",
                    "10001",
                    "10001",
                    "10001",
                    "10101",
                    "10010",
                    "01101"
            });
            PATTERNS.put('R', new String[]{
                    "11110",
                    "10001",
                    "10001",
                    "11110",
                    "10100",
                    "10010",
                    "10001"
            });
            PATTERNS.put('S', new String[]{
                    "01111",
                    "10000",
                    "10000",
                    "01110",
                    "00001",
                    "00001",
                    "11110"
            });
            PATTERNS.put('T', new String[]{
                    "11111",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "00100"
            });
            PATTERNS.put('U', new String[]{
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('V', new String[]{
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "01010",
                    "00100"
            });
            PATTERNS.put('W', new String[]{
                    "10001",
                    "10001",
                    "10001",
                    "10001",
                    "10101",
                    "11011",
                    "10001"
            });
            PATTERNS.put('X', new String[]{
                    "10001",
                    "01010",
                    "00100",
                    "00100",
                    "01010",
                    "10001",
                    "10001"
            });
            PATTERNS.put('Y', new String[]{
                    "10001",
                    "01010",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "00100"
            });
            PATTERNS.put('Z', new String[]{
                    "11111",
                    "00001",
                    "00010",
                    "00100",
                    "01000",
                    "10000",
                    "11111"
            });
            PATTERNS.put('0', new String[]{
                    "01110",
                    "10001",
                    "10011",
                    "10101",
                    "11001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('1', new String[]{
                    "00100",
                    "01100",
                    "00100",
                    "00100",
                    "00100",
                    "00100",
                    "01110"
            });
            PATTERNS.put('2', new String[]{
                    "01110",
                    "10001",
                    "00001",
                    "00010",
                    "00100",
                    "01000",
                    "11111"
            });
            PATTERNS.put('3', new String[]{
                    "11110",
                    "00001",
                    "00001",
                    "00110",
                    "00001",
                    "00001",
                    "11110"
            });
            PATTERNS.put('4', new String[]{
                    "10001",
                    "10001",
                    "10001",
                    "11111",
                    "00001",
                    "00001",
                    "00001"
            });
            PATTERNS.put('5', new String[]{
                    "11111",
                    "10000",
                    "11110",
                    "00001",
                    "00001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('6', new String[]{
                    "01110",
                    "10000",
                    "11110",
                    "10001",
                    "10001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('7', new String[]{
                    "11111",
                    "00001",
                    "00010",
                    "00100",
                    "01000",
                    "01000",
                    "01000"
            });
            PATTERNS.put('8', new String[]{
                    "01110",
                    "10001",
                    "10001",
                    "01110",
                    "10001",
                    "10001",
                    "01110"
            });
            PATTERNS.put('9', new String[]{
                    "01110",
                    "10001",
                    "10001",
                    "01111",
                    "00001",
                    "00001",
                    "01110"
            });

        }
    }
}
