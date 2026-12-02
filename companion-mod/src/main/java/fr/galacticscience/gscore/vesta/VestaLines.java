package fr.galacticscience.gscore.vesta;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;

/**
 * The lines VESTA can say. The list comes from {@code assets/gscore/vesta/lines.json}, written by {@code tools/gen_vesta_voice.py}
 * together with the voice files, the sound events and the subtitles, so there is one source for all of them. The file travels in
 * the mod jar, so the server and the client read the same list. Sound event of a line: {@code gscore:vesta.<language>.<id>};
 * subtitle: the language key {@code gscore.vesta.line.<id>}.
 */
public final class VestaLines {
    private static final String FILE = "/assets/" + GsCore.MOD_ID + "/vesta/lines.json";

    /**
     * @param once       said at most once to a player
     * @param cooldown   seconds a player must wait before hearing it again (0: no wait)
     * @param priority   the higher one goes first in the queue of a player
     * @param durationMs length of the voice file per language
     * @param text       what she says, per language (the subtitle uses the language files; this is for a voice language that is
     *                   not the game language)
     */
    public record Line(String id, boolean once, int cooldown, int priority, Map<String, Integer> durationMs, Map<String, String> text) {
        public int duration(String language) {
            Integer exact = durationMs.get(language);
            return exact != null ? exact : durationMs.values().stream().findFirst().orElse(3000);
        }
    }

    private static final Map<String, Line> LINES;
    private static final List<String> LANGUAGES;

    static {
        Map<String, Line> lines = new LinkedHashMap<>();
        List<String> languages = new ArrayList<>();
        try (InputStream stream = VestaLines.class.getResourceAsStream(FILE)) {
            if (stream == null) {
                LogUtils.getLogger().error("VESTA: {} is missing from the mod, VESTA will stay silent", FILE);
            } else {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement language : root.getAsJsonArray("languages")) {
                    languages.add(language.getAsString());
                }
                JsonArray array = root.getAsJsonArray("lines");
                for (JsonElement element : array) {
                    JsonObject object = element.getAsJsonObject();
                    Map<String, Integer> durations = new LinkedHashMap<>();
                    for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("durationMs").entrySet()) {
                        durations.put(entry.getKey(), entry.getValue().getAsInt());
                    }
                    Map<String, String> texts = new LinkedHashMap<>();
                    for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("text").entrySet()) {
                        texts.put(entry.getKey(), entry.getValue().getAsString());
                    }
                    String id = object.get("id").getAsString();
                    lines.put(id, new Line(id, object.get("once").getAsBoolean(), object.get("cooldown").getAsInt(),
                            object.get("priority").getAsInt(), Collections.unmodifiableMap(durations), Collections.unmodifiableMap(texts)));
                }
            }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("VESTA: {} could not be read, VESTA will stay silent", FILE, e);
            lines.clear();
        }
        LINES = Collections.unmodifiableMap(lines);
        LANGUAGES = Collections.unmodifiableList(languages);
    }

    @Nullable
    public static Line get(String id) {
        return LINES.get(id);
    }

    public static Iterable<String> ids() {
        return LINES.keySet();
    }

    public static List<String> languages() {
        return LANGUAGES;
    }

    /** Sound event path (without namespace) of a line in a language, for example {@code vesta.fr.wake}. */
    public static String soundPath(String language, String id) {
        return "vesta." + language + "." + id;
    }

    private VestaLines() {
    }
}
