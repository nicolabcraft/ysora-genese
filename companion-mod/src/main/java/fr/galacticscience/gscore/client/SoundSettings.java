package fr.galacticscience.gscore.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.loading.FMLPaths;

/**
 * Client only: the sound and voice settings of the pack (VESTA's voice, its language, the voice subtitles, the air alarm).
 * They are set in the vanilla Music and Sounds screen ({@link SoundOptionsClient}) and kept in {@code config/gscore-sound.properties},
 * out of the mod config files, so that they do not show a second time in the mod settings.
 */
public final class SoundSettings {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final List<String> LANGUAGES = List.of("auto", "fr", "en");

    private static boolean loaded;
    private static boolean voice = true;
    private static boolean subtitles = false;
    private static String language = "auto";
    private static boolean alarmSound = true;
    private static boolean alarmFlashes = true;
    private static boolean alarmEdge = false;

    private SoundSettings() {
    }

    /** VESTA speaks her lines. False: subtitles only (if on). The volume follows the Voice slider. */
    public static boolean voice() {
        load();
        return voice;
    }

    /** What VESTA and the crash voices say, as a small line above the health and food bars. Off by default. */
    public static boolean subtitles() {
        load();
        return subtitles;
    }

    /** Language of the voices: auto (French when the game is in French, English otherwise), fr or en. */
    public static String language() {
        load();
        return language;
    }

    /** A soft alarm, in a slow loop, while the breath reserve is under half or the suit is nearly empty. */
    public static boolean alarmSound() {
        load();
        return alarmSound;
    }

    /** Every flashing light of the air alarms: the red or amber tint of the light of the room and the outline of the screen. False: no flashing at all, the sound and the text stay. */
    public static boolean alarmFlashes() {
        load();
        return alarmFlashes;
    }

    /** The glow on the edges of the screen during a base alarm, as before the lamps. Off by default: the base's lights flash instead. */
    public static boolean alarmEdge() {
        load();
        return alarmEdge;
    }

    public static void setAlarmEdge(boolean value) {
        load();
        alarmEdge = value;
        save();
    }

    public static void setVoice(boolean value) {
        load();
        voice = value;
        save();
    }

    public static void setSubtitles(boolean value) {
        load();
        subtitles = value;
        save();
    }

    public static void setLanguage(String value) {
        load();
        language = LANGUAGES.contains(value) ? value : "auto";
        save();
    }

    public static void setAlarmSound(boolean value) {
        load();
        alarmSound = value;
        save();
    }

    public static void setAlarmFlashes(boolean value) {
        load();
        alarmFlashes = value;
        save();
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("gscore-sound.properties");
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Could not read {}, defaults kept", file, e);
            return;
        }
        voice = Boolean.parseBoolean(properties.getProperty("voice", "true"));
        subtitles = Boolean.parseBoolean(properties.getProperty("subtitles", "false"));
        String read = properties.getProperty("language", "auto");
        language = LANGUAGES.contains(read) ? read : "auto";
        alarmSound = Boolean.parseBoolean(properties.getProperty("alarmSound", "true"));
        alarmFlashes = Boolean.parseBoolean(properties.getProperty("alarmFlashes", "true"));
        alarmEdge = Boolean.parseBoolean(properties.getProperty("alarmEdge", "false"));
    }

    private static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("voice", Boolean.toString(voice));
        properties.setProperty("subtitles", Boolean.toString(subtitles));
        properties.setProperty("language", language);
        properties.setProperty("alarmSound", Boolean.toString(alarmSound));
        properties.setProperty("alarmFlashes", Boolean.toString(alarmFlashes));
        properties.setProperty("alarmEdge", Boolean.toString(alarmEdge));
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, "Ysora sound settings, set in Options, Music and Sounds");
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", file, e);
        }
    }
}
