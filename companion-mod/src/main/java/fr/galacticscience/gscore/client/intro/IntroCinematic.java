package fr.galacticscience.gscore.client.intro;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.client.ClientConfig;
import fr.galacticscience.gscore.client.SoundSettings;
import fr.galacticscience.gscore.client.vesta.VestaClient;
import fr.galacticscience.gscore.intro.IntroCues;
import fr.galacticscience.gscore.intro.IntroNetwork;
import fr.galacticscience.gscore.intro.IntroSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The crash cinematic of a new player, drawn entirely on their own client (nobody else sees it). The camera leaves the player and
 * watches from a rise, 26 to 46 blocks beside the crash site: the Meridian comes out of the sky trailing fire and smoke, hits the
 * ground, the screen shakes and flashes, fades to black, and the player wakes up where they stand.
 *
 * <p>Timeline in client ticks (20 per second): 0 to 20 fade in; 20 to 360 the ship falls (the descent sound starts 9 s before the
 * impact, VESTA warns at 4); 360 impact (sound, explosion, flash, shaking); 424 to 454 fade to black; 454 to 506 black (silence, then
 * two beeps); at 506 the camera goes back to the player, the server is told, and 60 more ticks of waking up (the eyes open, two
 * blinks). About 28 s in all. Space or Enter skips straight to the fade to black. The player cannot move or act while it runs and
 * the server makes them immune.
 *
 * <p>The soundtrack of the fall (klaxon, hull noises, explosions, ship announcer, radio, countdown, re-entry) is a list of cues in
 * {@link IntroCues} fired at their tick; the voices follow the language of VESTA and have their subtitle box.
 *
 * <p>Everything is ticks and partial ticks, so pausing the game pauses the cinematic.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID, value = Dist.CLIENT)
public final class IntroCinematic {
    private enum Phase {
        OFF, WAITING, PLAYING, WAKING
    }

    private static final int FLIGHT_START = 20;
    private static final int IMPACT = 360;
    private static final int FADE_OUT = 424;
    private static final int BLACK = 454;
    private static final int RETURN = 506;
    /** The descent sound (9.5 s) starts this many ticks before the impact. */
    private static final int DESCENT_LEAD = 180;
    /** VESTA announces the hull breach at 5.2 s (the opening alert is the ship announcer's). Must match tools/crash/sequence.json. */
    private static final int VESTA_BREACH_TICK = 104;
    /** Ticks the subtitle of a crash voice stays after its sound. */
    private static final int LINGER = 14;
    private static final int WAKE_TICKS = 60;
    /** Ticks to wait for the world to show up before giving up on the camera (the cinematic is then skipped). */
    private static final int WAIT_LIMIT = 8 * 20;

    private static final double FLIGHT_REACH = 190.0;
    private static final double FLIGHT_SLOPE = 0.46;
    private static final double[] DISTANCES = {46.0, 36.0, 26.0};

    /** Height of each black bar of the letterbox, as a part of the screen height. The subtitles sit in the bottom one. */
    private static final float BAR = 0.11F;

    private static final ResourceLocation OVERLAY_LAYER = ResourceLocation.fromNamespaceAndPath(GsCore.MOD_ID, "vesta_overlay");

    private static Phase phase = Phase.OFF;
    private static int ticks;
    private static int waited;
    private static BlockPos crash = BlockPos.ZERO;
    private static float heading;
    private static float wakeYaw;
    private static Vec3 eye = Vec3.ZERO;
    @Nullable
    private static Marker camera;
    private static float cameraYaw;
    private static float cameraPitch;
    private static float shakeRoll;
    @Nullable
    private static CameraType savedCameraType;
    @Nullable
    private static SoundInstance descent;
    /** The sounds of the cues still playing, so that the impact, a skip or the end can cut them. */
    private static final List<LiveCue> LIVE = new ArrayList<>();
    @Nullable
    private static SpokenLine spoken;
    private static final RandomSource RANDOM = RandomSource.create();

    private record LiveCue(IntroCues.Cue cue, SoundInstance sound) {
    }

    /** The voice whose subtitle is on screen: its cue, the language it speaks, and the ticks between which the box shows. */
    private record SpokenLine(IntroCues.Cue cue, String language, int from, int until) {
    }

    /**
     * Where the subtitles end while the cinematic runs: the lines are centred in the bottom black bar, white on black, away from
     * the flash of the impact. Null when the cinematic is not playing (the subtitles then sit above the health bar).
     */
    @Nullable
    public static Integer subtitleBottom(int screenHeight, int lineCount) {
        if (phase != Phase.PLAYING) {
            return null;
        }
        int bar = (int) (screenHeight * BAR);
        return screenHeight - Math.max(2, (bar - lineCount * 10) / 2);
    }

    /** True from the packet to the end of the waking up: the player is out of control. */
    public static boolean isActive() {
        return phase != Phase.OFF;
    }

    // ------------------------------------------------------------------ start and end

    /** The server asked for the cinematic. */
    public static void start(BlockPos crashSite, float crashHeading, BlockPos wake, float yawOnWaking) {
        Minecraft minecraft = Minecraft.getInstance();
        if (phase != Phase.OFF) {
            return;
        }
        if (!ClientConfig.INTRO_CINEMATIC.get() || minecraft.level == null || minecraft.player == null) {
            sendDone();
            return;
        }
        crash = crashSite;
        heading = crashHeading;
        wakeYaw = yawOnWaking;
        phase = Phase.WAITING;
        ticks = 0;
        waited = 0;
    }

    private static void sendDone() {
        PacketDistributor.sendToServer(new IntroNetwork.Done());
    }

    /** Picks the camera spot once the world is there. False when no spot has its chunk loaded. */
    private static boolean placeCamera(Minecraft minecraft) {
        double rad = Math.toRadians(heading);
        double dirX = -Math.sin(rad);
        double dirZ = Math.cos(rad);
        double sideX = Math.cos(rad);
        double sideZ = Math.sin(rad);
        for (double distance : DISTANCES) {
            double x = crash.getX() + 0.5 + sideX * distance - dirX * 6.0;
            double z = crash.getZ() + 0.5 + sideZ * distance - dirZ * 6.0;
            int blockX = Mth.floor(x);
            int blockZ = Mth.floor(z);
            if (!minecraft.level.getChunkSource().hasChunk(blockX >> 4, blockZ >> 4)
                    || !minecraft.level.getChunkSource().hasChunk(crash.getX() >> 4, crash.getZ() >> 4)) {
                continue;
            }
            int ground = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
            eye = new Vec3(x, Math.max(ground, crash.getY()) + 7.0, z);
            return true;
        }
        return false;
    }

    private static void begin(Minecraft minecraft) {
        Marker marker = new Marker(EntityType.MARKER, minecraft.level);
        marker.setPos(eye.x, eye.y, eye.z);
        Vec3 target = shipPosition(0.0F);
        cameraYaw = yawTo(target);
        cameraPitch = pitchTo(target);
        marker.setYRot(cameraYaw);
        marker.setXRot(cameraPitch);
        marker.setOldPosAndRot();
        camera = marker;
        savedCameraType = minecraft.options.getCameraType();
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        minecraft.setCameraEntity(marker);
        phase = Phase.PLAYING;
        ticks = 0;
    }

    /** The camera goes back to the player, who looks where the wreck wants them to look; the server is told. */
    private static void giveBack(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player != null) {
            minecraft.setCameraEntity(player);
            player.setYRot(wakeYaw);
            player.setXRot(0.0F);
            player.yRotO = wakeYaw;
            player.xRotO = 0.0F;
            player.yHeadRot = wakeYaw;
            player.yHeadRotO = wakeYaw;
        }
        if (savedCameraType != null) {
            minecraft.options.setCameraType(savedCameraType);
            savedCameraType = null;
        }
        camera = null;
        shakeRoll = 0.0F;
        stopDescent(minecraft);
        stopCues(minecraft, false);
        spoken = null;
        phase = Phase.WAKING;
        ticks = 0;
        sendDone();
    }

    private static void stopDescent(Minecraft minecraft) {
        if (descent != null) {
            minecraft.getSoundManager().stop(descent);
            descent = null;
        }
    }

    /** Cuts the sounds of the cues: all of them, or only those that end with the impact. */
    private static void stopCues(Minecraft minecraft, boolean onlyAtImpact) {
        LIVE.removeIf(live -> {
            if (!onlyAtImpact || live.cue.stopAtImpact()) {
                minecraft.getSoundManager().stop(live.sound);
                return true;
            }
            return false;
        });
    }

    private static void reset() {
        phase = Phase.OFF;
        camera = null;
        descent = null;
        LIVE.clear();
        spoken = null;
        shakeRoll = 0.0F;
        savedCameraType = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    // ------------------------------------------------------------------ the ship

    private static double flight(float time) {
        double s = Mth.clamp((time - FLIGHT_START) / (IMPACT - FLIGHT_START), 0.0F, 1.0F);
        return Math.pow(s, 1.6);
    }

    /** Where the ship is, {@code time} in ticks. Before the flight it waits at the start of its path. */
    private static Vec3 shipPosition(float time) {
        double rad = Math.toRadians(heading);
        double remaining = 1.0 - flight(time);
        double back = FLIGHT_REACH * remaining;
        double wobble = Math.sin(time * 0.13) * 2.5 * remaining;
        return new Vec3(
                crash.getX() + 0.5 - (-Math.sin(rad)) * back + Math.cos(rad) * wobble,
                crash.getY() + 2.0 + FLIGHT_SLOPE * back,
                crash.getZ() + 0.5 - Math.cos(rad) * back + Math.sin(rad) * wobble);
    }

    private static float yawTo(Vec3 target) {
        return (float) (Math.atan2(-(target.x - eye.x), target.z - eye.z) * 180.0 / Math.PI);
    }

    private static float pitchTo(Vec3 target) {
        double dx = target.x - eye.x;
        double dz = target.z - eye.z;
        return (float) (-Math.atan2(target.y - eye.y, Math.hypot(dx, dz)) * 180.0 / Math.PI);
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (phase == Phase.OFF) {
            return;
        }
        if (minecraft.level == null || minecraft.player == null) {
            reset();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        switch (phase) {
            case WAITING -> tickWaiting(minecraft);
            case PLAYING -> tickPlaying(minecraft);
            case WAKING -> {
                ticks++;
                if (ticks >= WAKE_TICKS) {
                    phase = Phase.OFF;
                }
            }
            default -> {
            }
        }
    }

    private static void tickWaiting(Minecraft minecraft) {
        waited++;
        Screen screen = minecraft.screen;
        if (screen != null && waited < WAIT_LIMIT) {
            return;
        }
        if (waited < 10) {
            return;
        }
        if (placeCamera(minecraft)) {
            begin(minecraft);
        } else if (waited >= WAIT_LIMIT) {
            phase = Phase.OFF;
            sendDone();
        }
    }

    private static void tickPlaying(Minecraft minecraft) {
        ticks++;
        if (ticks == VESTA_BREACH_TICK) {
            VestaClient.say("crash_breach");
        }
        fireCues(minecraft);
        if (ticks == IMPACT - DESCENT_LEAD) {
            descent = new SimpleSoundInstance(IntroSounds.DESCENT.get().getLocation(), SoundSource.MASTER, 1.0F, 1.0F,
                    RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            minecraft.getSoundManager().play(descent);
        }
        if (ticks == IMPACT) {
            impactEffects(minecraft);
            stopCues(minecraft, true);
        }
        if (ticks >= FLIGHT_START && ticks < IMPACT) {
            trail(minecraft, ticks);
        }
        if (ticks > IMPACT && ticks < BLACK) {
            smokeColumn(minecraft);
        }
        moveCamera(minecraft);
        if (ticks >= RETURN) {
            giveBack(minecraft);
        }
    }

    /** Starts the cues whose tick has come (a cue at tick 0 starts on the first tick). */
    private static void fireCues(Minecraft minecraft) {
        for (IntroCues.Cue cue : IntroCues.all()) {
            if (Math.max(cue.tick(), 1) != ticks) {
                continue;
            }
            String language = VestaClient.language();
            if (cue.voice() && !SoundSettings.voice()) {
                showLine(cue, language);
                continue;
            }
            SoundEvent event = IntroSounds.get(cue, language);
            if (event == null) {
                continue;
            }
            SoundInstance instance = new SimpleSoundInstance(event.getLocation(), cue.voice() ? SoundSource.VOICE : SoundSource.MASTER,
                    cue.volume(), 1.0F, RandomSource.create(), cue.loop(), 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            minecraft.getSoundManager().play(instance);
            LIVE.add(new LiveCue(cue, instance));
            if (cue.voice()) {
                showLine(cue, language);
            }
        }
    }

    private static void showLine(IntroCues.Cue cue, String language) {
        spoken = new SpokenLine(cue, language, ticks, ticks + cue.duration(language) / 50 + LINGER);
    }

    private static void moveCamera(Minecraft minecraft) {
        Marker marker = camera;
        if (marker == null) {
            return;
        }
        float time = ticks;
        Vec3 target = time < IMPACT ? shipPosition(time) : new Vec3(crash.getX() + 0.5, crash.getY() + 7.0, crash.getZ() + 0.5);
        float wantedYaw = yawTo(target);
        float wantedPitch = pitchTo(target);
        float turn = Mth.wrapDegrees(wantedYaw - cameraYaw);
        cameraYaw += turn * 0.16F;
        cameraPitch += (wantedPitch - cameraPitch) * 0.16F;

        double proximity = flight(time);
        double shake = 0.18 * proximity;
        if (ticks >= IMPACT) {
            shake += 3.2 * Math.exp(-(ticks - IMPACT) / 24.0);
        }
        marker.setOldPosAndRot();
        marker.setPos(eye.x + Math.sin(time * 2.1) * shake * 0.06, eye.y + Math.cos(time * 2.7) * shake * 0.06, eye.z);
        marker.setYRot(cameraYaw + (float) (Math.sin(time * 2.3 + 1.0) * shake));
        marker.setXRot(cameraPitch + (float) (Math.cos(time * 3.1) * shake * 0.8));
        shakeRoll = (float) (Math.sin(time * 1.7) * shake * 0.7);
    }

    // ------------------------------------------------------------------ particles and sounds

    private static void particle(Minecraft minecraft, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        minecraft.level.addAlwaysVisibleParticle(type, x, y, z, vx, vy, vz);
    }

    /** Fire, smoke and embers behind and around the ship; a thick grey line that stays in the sky after it. */
    private static void trail(Minecraft minecraft, int tick) {
        Vec3 now = shipPosition(tick);
        Vec3 before = shipPosition(tick - 1);
        Vec3 step = now.subtract(before);
        Vec3 along = step.lengthSqr() > 1.0E-6 ? step.normalize() : new Vec3(0.0, -0.4, 1.0).normalize();
        Vec3 tail = now.subtract(along.scale(12.0));
        double heat = flight(tick);
        for (int i = 0; i < 6; i++) {
            particle(minecraft, ParticleTypes.FLAME, tail.x + gauss(1.4), tail.y + gauss(1.4), tail.z + gauss(1.4),
                    -along.x * 0.3 + gauss(0.05), -along.y * 0.3 + gauss(0.05), -along.z * 0.3 + gauss(0.05));
        }
        for (int i = 0; i < 4; i++) {
            particle(minecraft, ParticleTypes.LARGE_SMOKE, tail.x + gauss(1.8), tail.y + gauss(1.8), tail.z + gauss(1.8),
                    gauss(0.06), 0.02 + gauss(0.03), gauss(0.06));
        }
        particle(minecraft, ParticleTypes.CAMPFIRE_COSY_SMOKE, tail.x + gauss(1.0), tail.y + gauss(1.0), tail.z + gauss(1.0),
                gauss(0.01), 0.03, gauss(0.01));
        particle(minecraft, ParticleTypes.LAVA, tail.x + gauss(1.2), tail.y + gauss(1.2), tail.z + gauss(1.2), 0.0, 0.0, 0.0);
        Vec3 nose = now.add(along.scale(14.0));
        for (int i = 0; i < 3 + (int) (6 * heat); i++) {
            particle(minecraft, ParticleTypes.FLAME, nose.x + gauss(2.0), nose.y + gauss(2.0), nose.z + gauss(2.0),
                    gauss(0.1), gauss(0.1), gauss(0.1));
        }
        if (!ClientConfig.INTRO_SHIP_MODEL.get()) {
            fireball(minecraft, tick, tail, nose, along, heat);
        }
    }

    /**
     * Without the hull: a ball of fire from the tail to the nose, white hot at the front, that grows as the ship comes down, with
     * sparks thrown back and a thick smoke line behind. From afar it reads as a ship burning up on re-entry.
     */
    private static void fireball(Minecraft minecraft, int tick, Vec3 tail, Vec3 nose, Vec3 along, double heat) {
        double size = 2.0 + 2.5 * heat;
        if (tick % 2 == 0) {
            particle(minecraft, ParticleTypes.FLASH, nose.x, nose.y, nose.z, 0.0, 0.0, 0.0);
        }
        for (int i = 0; i < 14; i++) {
            // denser towards the nose
            double t = 1.0 - Math.pow(RANDOM.nextDouble(), 2.2);
            Vec3 at = tail.add(nose.subtract(tail).scale(t));
            double spread = size * (0.35 + 0.65 * t);
            particle(minecraft, ParticleTypes.FLAME, at.x + gauss(spread), at.y + gauss(spread), at.z + gauss(spread),
                    -along.x * 0.4 + gauss(0.08), -along.y * 0.4 + gauss(0.08), -along.z * 0.4 + gauss(0.08));
        }
        for (int i = 0; i < 2; i++) {
            particle(minecraft, ParticleTypes.SMALL_FLAME, nose.x + gauss(size), nose.y + gauss(size), nose.z + gauss(size),
                    -along.x * 0.9 + gauss(0.2), -along.y * 0.9 + gauss(0.2), -along.z * 0.9 + gauss(0.2));
            particle(minecraft, ParticleTypes.LAVA, nose.x + gauss(size), nose.y + gauss(size), nose.z + gauss(size), 0.0, 0.0, 0.0);
        }
        for (int i = 0; i < 3; i++) {
            particle(minecraft, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, tail.x + gauss(1.5), tail.y + gauss(1.5), tail.z + gauss(1.5),
                    gauss(0.02), 0.01, gauss(0.02));
        }
    }

    private static void impactEffects(Minecraft minecraft) {
        double x = crash.getX() + 0.5;
        double y = crash.getY() + 1.0;
        double z = crash.getZ() + 0.5;
        minecraft.getSoundManager().play(new SimpleSoundInstance(IntroSounds.IMPACT.get().getLocation(), SoundSource.MASTER, 1.0F, 1.0F,
                RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        stopDescent(minecraft);
        for (int i = 0; i < 4; i++) {
            particle(minecraft, ParticleTypes.EXPLOSION_EMITTER, x + gauss(4.0), y + gauss(1.0), z + gauss(4.0), 0.0, 0.0, 0.0);
        }
        for (int i = 0; i < 140; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double speed = 0.25 + RANDOM.nextDouble() * 1.0;
            particle(minecraft, ParticleTypes.FLAME, x, y + 1.0, z, Math.cos(angle) * speed, 0.15 + RANDOM.nextDouble() * 0.7,
                    Math.sin(angle) * speed);
        }
        for (int i = 0; i < 80; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double speed = RANDOM.nextDouble() * 0.5;
            particle(minecraft, ParticleTypes.LARGE_SMOKE, x + gauss(3.0), y + RANDOM.nextDouble() * 2, z + gauss(3.0),
                    Math.cos(angle) * speed, 0.1 + RANDOM.nextDouble() * 0.4, Math.sin(angle) * speed);
        }
        for (int i = 0; i < 40; i++) {
            particle(minecraft, ParticleTypes.LAVA, x + gauss(2.0), y + 1.0, z + gauss(2.0), 0.0, 0.0, 0.0);
        }
    }

    private static void smokeColumn(Minecraft minecraft) {
        double x = crash.getX() + 0.5;
        double z = crash.getZ() + 0.5;
        particle(minecraft, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x + gauss(3.0), crash.getY() + 2.0, z + gauss(3.0), gauss(0.01), 0.07, gauss(0.01));
        if (RANDOM.nextInt(3) == 0) {
            particle(minecraft, ParticleTypes.FLAME, x + gauss(3.0), crash.getY() + 1.0, z + gauss(3.0), gauss(0.02), 0.08, gauss(0.02));
        }
    }

    private static double gauss(double spread) {
        return (RANDOM.nextDouble() - 0.5) * 2.0 * spread;
    }

    // ------------------------------------------------------------------ rendering

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (phase != Phase.PLAYING || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ticks < FLIGHT_START || ticks >= IMPACT
                || !ClientConfig.INTRO_SHIP_MODEL.get()) {
            return;
        }
        float time = ticks + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (time >= IMPACT) {
            return;
        }
        Vec3 now = shipPosition(time);
        Vec3 ahead = shipPosition(time + 1.0F);
        Vec3 step = ahead.subtract(now);
        double horizontal = Math.hypot(step.x, step.z);
        float pitchDown = horizontal > 1.0E-6 ? (float) (Math.atan2(-step.y, horizontal) * 180.0 / Math.PI) : 25.0F;
        float roll = time * 1.8F + (float) Math.sin(time * 0.21) * 12.0F;
        CrashShipRenderer.render(event.getPoseStack(), event.getCamera(), now, heading, pitchDown, roll, (float) flight(time));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (phase == Phase.PLAYING && shakeRoll != 0.0F) {
            event.setRoll(event.getRoll() + shakeRoll);
        }
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(OVERLAY_LAYER, IntroCinematic::renderOverlay);
    }

    /**
     * While the cinematic runs every other layer stays away, ours excepted: the vanilla HUD, the suit bottles and the lack of air
     * banner of gscore, and the layers of the other mods.
     */
    @SubscribeEvent
    public static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        if (phase != Phase.OFF && !event.getName().equals(OVERLAY_LAYER)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (phase == Phase.PLAYING || phase == Phase.WAITING) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (phase != Phase.OFF) {
            var input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (phase != Phase.OFF) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Space or Enter: straight to the fade to black. */
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != InputConstants.PRESS) {
            return;
        }
        if (event.getKey() != InputConstants.KEY_SPACE && event.getKey() != InputConstants.KEY_RETURN) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (phase == Phase.WAITING) {
            phase = Phase.OFF;
            sendDone();
        } else if (phase == Phase.PLAYING && ticks < FADE_OUT) {
            ticks = FADE_OUT;
            stopDescent(minecraft);
            stopCues(minecraft, false);
            spoken = null;
        }
    }

    /** How black the screen is, 0 to 1, at this moment. */
    private static float blackness(float time) {
        switch (phase) {
            case WAITING:
                return 1.0F;
            case PLAYING:
                if (time < FLIGHT_START) {
                    return 1.0F - time / FLIGHT_START;
                }
                if (time >= FADE_OUT) {
                    return Mth.clamp((time - FADE_OUT) / (BLACK - FADE_OUT), 0.0F, 1.0F);
                }
                return 0.0F;
            case WAKING:
                // the eyes open a little, close again, then open for good
                if (time < 10.0F) {
                    return 1.0F - 0.45F * time / 10.0F;
                }
                if (time < 18.0F) {
                    return 0.55F + 0.4F * (time - 10.0F) / 8.0F;
                }
                if (time < 24.0F) {
                    return 0.95F - 0.35F * (time - 18.0F) / 6.0F;
                }
                if (time < 30.0F) {
                    return 0.6F + 0.3F * (time - 24.0F) / 6.0F;
                }
                return Mth.clamp(0.9F * (1.0F - (time - 30.0F) / (WAKE_TICKS - 30.0F)), 0.0F, 1.0F);
            default:
                return 0.0F;
        }
    }

    /** Black bars, the fade, the flash of the impact and the hint to skip; then the VESTA subtitle on top of all of it. */
    private static void renderOverlay(GuiGraphics graphics, DeltaTracker delta) {
        if (phase != Phase.OFF) {
            float partial = delta.getGameTimeDeltaPartialTick(false);
            float time = ticks + (Minecraft.getInstance().isPaused() ? 0.0F : partial);
            int width = graphics.guiWidth();
            int height = graphics.guiHeight();
            if (phase == Phase.PLAYING) {
                float bars = Mth.clamp(time / 25.0F, 0.0F, 1.0F);
                if (time > BLACK - 10) {
                    bars = Mth.clamp((BLACK - time) / 10.0F, 0.0F, 1.0F);
                }
                int barHeight = (int) (height * BAR * bars);
                graphics.fill(0, 0, width, barHeight, 0xFF000000);
                graphics.fill(0, height - barHeight, width, height, 0xFF000000);
                if (time >= IMPACT && time < IMPACT + 14) {
                    float flash = 0.85F * (1.0F - (time - IMPACT) / 14.0F);
                    graphics.fill(0, 0, width, height, ((int) (flash * 255.0F) << 24) | 0xFFF0D8);
                }
            }
            float black = blackness(time);
            if (black > 0.0F) {
                graphics.fill(0, 0, width, height, ((int) (Mth.clamp(black, 0.0F, 1.0F) * 255.0F) << 24));
            }
            if (phase == Phase.PLAYING && time > 30.0F && time < FADE_OUT) {
                float alpha = Mth.clamp(Math.min((time - 30.0F) / 20.0F, (FADE_OUT - time) / 10.0F), 0.0F, 1.0F) * 0.75F;
                Font font = Minecraft.getInstance().font;
                Component hint = Component.translatable("gscore.intro.skip");
                int color = ((int) (alpha * 255.0F) << 24) | 0xFFFFFF;
                graphics.drawString(font, hint, width - font.width(hint) - 10, Math.max(4, ((int) (height * BAR) - 8) / 2), color, false);
            }
        }
        renderSpokenLine(graphics, delta);
        VestaClient.renderSubtitle(graphics);
    }

    /** The subtitle box of the ship announcer or the radio, same paper as VESTA's. */
    private static void renderSpokenLine(GuiGraphics graphics, DeltaTracker delta) {
        SpokenLine line = spoken;
        if (line == null || phase != Phase.PLAYING || !SoundSettings.subtitles()) {
            return;
        }
        if (ticks >= line.until) {
            spoken = null;
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float time = ticks + (minecraft.isPaused() ? 0.0F : delta.getGameTimeDeltaPartialTick(false));
        float fade = Mth.clamp(Math.min((time - line.from) / 4.0F, (line.until - time) / 6.0F), 0.0F, 1.0F);
        if (fade <= 0.0F) {
            return;
        }
        Component text = Component.translatable("gscore.intro.line." + line.cue.id());
        String game = minecraft.options.languageCode;
        boolean gameFrench = game != null && game.toLowerCase().startsWith("fr");
        if ((line.language.equals("fr") != gameFrench) && line.cue.text().containsKey(line.language)) {
            // the voice was forced to another language than the game: the subtitle follows the voice
            text = Component.literal(line.cue.text().get(line.language));
        }
        Component label = Component.translatable("gscore.intro.speaker." + line.cue.speaker());
        VestaClient.drawBox(graphics, label, text, fade);
    }

    private IntroCinematic() {
    }
}
