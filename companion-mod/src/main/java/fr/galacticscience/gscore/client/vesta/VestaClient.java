package fr.galacticscience.gscore.client.vesta;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.client.intro.IntroCinematic;
import fr.galacticscience.gscore.vesta.VestaLines;
import fr.galacticscience.gscore.vesta.VestaSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * VESTA, client side: receives the lines from the server (or from the intro cinematic), keeps them in a queue so two lines never
 * overlap, picks the language of the voice (the game language, unless the client config forces one), plays the voice file and shows
 * the subtitle box. The queue is ordered by priority; a line already waiting or playing is not queued twice, and a low priority line
 * that waited too long (the moment has passed) is dropped.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class VestaClient {
    /** Silence between two lines, in milliseconds. */
    private static final long GAP_MS = 500;
    /** Time after the end of the voice during which the subtitle stays on screen. */
    private static final long LINGER_MS = 700;
    /** A line that waited longer than this is dropped unless its priority is at least {@link #KEEP_PRIORITY}. */
    private static final long STALE_MS = 15_000;
    private static final int KEEP_PRIORITY = 80;
    private static final int QUEUE_LIMIT = 5;

    private record Queued(VestaLines.Line line, String language, long queuedAt) {
    }

    private record Playing(VestaLines.Line line, String language, long startedAt, long endsAt) {
    }

    private static final List<Queued> QUEUE = new ArrayList<>();
    @Nullable
    private static Playing playing;
    private static long freeAt;

    /** Called when the server (or the intro) asks for a line. Unknown ids are ignored. */
    public static void say(String id) {
        VestaLines.Line line = VestaLines.get(id);
        if (line == null) {
            return;
        }
        if ((playing != null && playing.line.id().equals(id)) || QUEUE.stream().anyMatch(queued -> queued.line.id().equals(id))) {
            return;
        }
        QUEUE.add(new Queued(line, language(), Util.getMillis()));
        QUEUE.sort((a, b) -> Integer.compare(b.line.priority(), a.line.priority()));
        while (QUEUE.size() > QUEUE_LIMIT) {
            QUEUE.remove(QUEUE.size() - 1);
        }
    }

    /** True while a line is playing or waiting (the intro uses it to leave VESTA the room). */
    public static boolean busy() {
        return playing != null || !QUEUE.isEmpty();
    }

    /** Language of the voice: fr or en. */
    public static String language() {
        String configured = SoundSettings.language();
        if (configured.equals("fr") || configured.equals("en")) {
            return configured;
        }
        String game = Minecraft.getInstance().options.languageCode;
        return game != null && game.toLowerCase().startsWith("fr") ? "fr" : "en";
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        long now = Util.getMillis();
        if (playing != null && now >= playing.endsAt + LINGER_MS) {
            freeAt = Math.max(freeAt, playing.endsAt + GAP_MS);
            playing = null;
        }
        if (playing != null || now < freeAt) {
            return;
        }
        while (!QUEUE.isEmpty()) {
            Queued next = QUEUE.remove(0);
            if (now - next.queuedAt > STALE_MS && next.line.priority() < KEEP_PRIORITY) {
                continue;
            }
            start(minecraft, next, now);
            return;
        }
    }

    private static void start(Minecraft minecraft, Queued next, long now) {
        long duration = next.line.duration(next.language);
        playing = new Playing(next.line, next.language, now, now + duration);
        if (!SoundSettings.voice()) {
            return;
        }
        SoundEvent sound = VestaSounds.get(next.language, next.line.id());
        if (sound != null) {
            SoundInstance instance = new SimpleSoundInstance(sound.getLocation(), SoundSource.VOICE, 1.0F, 1.0F,
                    RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            minecraft.getSoundManager().play(instance);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        QUEUE.clear();
        playing = null;
        freeAt = 0;
    }

    // ------------------------------------------------------------------ subtitle box

    private static final int ORANGE_LIGHT = 0xFFFF8A3D;

    /** The subtitle of VESTA: a small line above the health and food bars, only when the voice subtitles are on. */
    public static void renderSubtitle(GuiGraphics graphics) {
        Playing current = playing;
        if (current == null || !SoundSettings.subtitles()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        long now = Util.getMillis();
        float fade = Mth.clamp(Math.min((now - current.startedAt) / 220.0F, (current.endsAt + LINGER_MS - now) / 300.0F), 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        Component text = Component.translatable("gscore.vesta.line." + current.line.id());
        String game = minecraft.options.languageCode;
        boolean gameFrench = game != null && game.toLowerCase().startsWith("fr");
        if ((current.language.equals("fr") != gameFrench) && current.line.text().containsKey(current.language)) {
            // the voice was forced to another language than the game: the subtitle follows the voice
            text = Component.literal(current.line.text().get(current.language));
        }
        drawBox(graphics, Component.literal("VESTA"), text, fade);
    }

    /**
     * The subtitle: one small line of text centred just above the health and food bars, the speaker in orange then the line in
     * white, on a light shadow like the vanilla subtitles. Long lines wrap upwards. The crash cinematic uses it too for the ship
     * announcer and the radio, and moves it into its bottom black bar. The height of the bars comes from the vanilla HUD (armour, air and mount rows push it up).
     */
    public static void drawBox(GuiGraphics graphics, Component label, Component text, float fade) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        if (fade < 0.02F) {
            return; // the font draws a near zero alpha as opaque
        }
        String prefix = label.getString() + " : ";
        int maxWidth = Math.min(320, graphics.guiWidth() - 40);
        List<FormattedCharSequence> lines = font.split(FormattedText.of(prefix + text.getString(), Style.EMPTY), maxWidth);
        int bars = Math.max(39, Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight));
        Integer cinematic = IntroCinematic.subtitleBottom(graphics.guiHeight(), lines.size());
        int bottom = cinematic != null ? cinematic : graphics.guiHeight() - bars - 3;
        int y = bottom - lines.size() * 10;
        int shadow = withAlpha(0x99000000, fade);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int w = font.width(line);
            int x = (graphics.guiWidth() - w) / 2;
            int ly = y + i * 10;
            graphics.fill(x - 3, ly - 1, x + w + 3, ly + 9, shadow);
            graphics.drawString(font, line, x, ly, withAlpha(0xFFFFFFFF, fade), false);
            if (i == 0) {
                // the speaker, redrawn in orange over the white
                graphics.drawString(font, label.getString(), x, ly, withAlpha(ORANGE_LIGHT, fade), false);
            }
        }
    }

    public static int withAlpha(int argb, float alpha) {
        int a = Mth.clamp((int) (((argb >>> 24) & 0xFF) * alpha), 0, 255);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private VestaClient() {
    }
}
