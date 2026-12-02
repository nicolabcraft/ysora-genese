package fr.galacticscience.gscore.intro;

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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.GsCore;

/**
 * The sound cues of the crash cinematic (ship announcer, radio, effects), read from {@code assets/gscore/intro/sequence.json}. The
 * file is written by {@code tools/gen_crash_audio.py} together with the sound files, the sound events and the subtitles, from
 * {@code tools/crash/sequence.json}, so the timing has one source. Sound events: {@code gscore:intro.<language>.<id>} for a voice,
 * {@code gscore:intro.sfx.<id>} for an effect. Subtitle of a voice: the language key {@code gscore.intro.line.<id>}, label
 * {@code gscore.intro.speaker.<speaker>}.
 */
public final class IntroCues {
    private static final String FILE = "/assets/" + GsCore.MOD_ID + "/intro/sequence.json";

    /**
     * @param tick       client tick of the cinematic at which it starts (20 per second)
     * @param volume     volume of the instance
     * @param voice      true for a spoken line (one file per language), false for an effect
     * @param speaker    who speaks (ship, pilot, control), null for an effect
     * @param loop       the effect repeats until stopped
     * @param stopAtImpact the sound is cut when the Meridian hits the ground
     * @param durationMs length of the file per language (a voice) or in total (an effect, key "all")
     * @param text       what is said, per language (for a voice language that is not the game language)
     */
    public record Cue(String id, int tick, float volume, boolean voice, @Nullable String speaker, boolean loop, boolean stopAtImpact,
            Map<String, Integer> durationMs, Map<String, String> text) {
        public int duration(String language) {
            Integer exact = durationMs.get(language);
            return exact != null ? exact : durationMs.values().stream().findFirst().orElse(2000);
        }

        /** Sound event path (without namespace) for a language. */
        public String soundPath(String language) {
            return voice ? "intro." + language + "." + id : "intro.sfx." + id;
        }
    }

    private static final List<Cue> CUES;
    private static final List<String> LANGUAGES = List.of("fr", "en");

    static {
        List<Cue> cues = new ArrayList<>();
        try (InputStream stream = IntroCues.class.getResourceAsStream(FILE)) {
            if (stream == null) {
                LogUtils.getLogger().error("Intro: {} is missing from the mod, the crash will have no extra sounds", FILE);
            } else {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement element : root.getAsJsonArray("cues")) {
                    JsonObject object = element.getAsJsonObject();
                    boolean voice = object.get("type").getAsString().equals("voice");
                    Map<String, Integer> durations = new LinkedHashMap<>();
                    Map<String, String> texts = new LinkedHashMap<>();
                    if (voice) {
                        for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("durationMs").entrySet()) {
                            durations.put(entry.getKey(), entry.getValue().getAsInt());
                        }
                        for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("text").entrySet()) {
                            texts.put(entry.getKey(), entry.getValue().getAsString());
                        }
                    } else {
                        durations.put("all", object.get("durationMs").getAsInt());
                    }
                    cues.add(new Cue(object.get("id").getAsString(), object.get("tick").getAsInt(), object.get("volume").getAsFloat(), voice,
                            voice ? object.get("speaker").getAsString() : null,
                            object.has("loop") && object.get("loop").getAsBoolean(),
                            object.has("stop") && object.get("stop").getAsString().equals("impact"),
                            Collections.unmodifiableMap(durations), Collections.unmodifiableMap(texts)));
                }
            }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Intro: {} could not be read, the crash will have no extra sounds", FILE, e);
            cues.clear();
        }
        CUES = Collections.unmodifiableList(cues);
    }

    public static List<Cue> all() {
        return CUES;
    }

    public static List<String> languages() {
        return LANGUAGES;
    }

    private IntroCues() {
    }
}
