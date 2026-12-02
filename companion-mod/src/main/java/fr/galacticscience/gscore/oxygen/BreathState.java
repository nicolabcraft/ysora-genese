package fr.galacticscience.gscore.oxygen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Breath of a creature outside the air, counted in seconds (Ad Astra checks the air once per second).
 *
 * @param reserve  seconds of breath left
 * @param max      size of the reserve when it was last filled (kept here so the client needs no server config)
 * @param choke    seconds spent suffocating (reserve empty); 0 while the reserve lasts
 * @param distress true once the reserve fell under half or the creature is suffocating: the next breath of good air is a deep one
 */
public record BreathState(int reserve, int max, int choke, boolean distress) {
    public static final Codec<BreathState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("reserve").forGetter(BreathState::reserve),
            Codec.INT.fieldOf("max").forGetter(BreathState::max),
            Codec.INT.fieldOf("choke").forGetter(BreathState::choke),
            Codec.BOOL.fieldOf("distress").forGetter(BreathState::distress)).apply(instance, BreathState::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BreathState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BreathState::reserve,
            ByteBufCodecs.VAR_INT, BreathState::max,
            ByteBufCodecs.VAR_INT, BreathState::choke,
            ByteBufCodecs.BOOL, BreathState::distress,
            BreathState::new);

    /** The state of a creature that never lacked air. */
    public static BreathState full(int max) {
        return new BreathState(max, max, 0, false);
    }

    /** True when there is nothing to show or remember: full reserve, not suffocating, not in distress. */
    public boolean isRested() {
        return reserve >= max && choke == 0 && !distress;
    }

    /** Fraction of the reserve left, 0 to 1. */
    public float level() {
        return max <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float) reserve / max));
    }

    public boolean suffocating() {
        return reserve <= 0 && choke > 0;
    }
}
