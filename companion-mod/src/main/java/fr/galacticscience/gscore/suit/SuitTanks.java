package fr.galacticscience.gscore.suit;

import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What the player carries in the two tank slots of the space equipment page. It is the value of the player attachment
 * {@link SuitRegistry#TANKS}: saved with the player, synced to the player it belongs to (the HUD and the screen read it).
 *
 * <p>The list is mutable: whoever changes a stack calls {@link #save} so the attachment is stored and synced again.
 */
public final class SuitTanks {
    public static final int SLOTS = 2;

    public static final Codec<SuitTanks> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(SuitTanks::new, SuitTanks::asList);
    public static final StreamCodec<RegistryFriendlyByteBuf, SuitTanks> STREAM_CODEC =
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.map(SuitTanks::new, SuitTanks::asList);

    private static final SuitTanks NONE = new SuitTanks(List.of());

    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public SuitTanks() {
    }

    private SuitTanks(List<ItemStack> source) {
        for (int i = 0; i < SLOTS && i < source.size(); i++) {
            stacks.set(i, source.get(i).copy());
        }
    }

    private List<ItemStack> asList() {
        return stacks;
    }

    public NonNullList<ItemStack> stacks() {
        return stacks;
    }

    public ItemStack get(int slot) {
        return stacks.get(slot);
    }

    public SuitTanks copy() {
        return new SuitTanks(stacks);
    }

    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    /** Units of oxygen in all the tanks. */
    public int units() {
        int total = 0;
        for (ItemStack stack : stacks) {
            total += SuitTankItem.content(stack);
        }
        return total;
    }

    /** Units the tanks present can hold together. */
    public int capacity() {
        int total = 0;
        for (ItemStack stack : stacks) {
            total += SuitTankItem.capacityOf(stack);
        }
        return total;
    }

    /** Takes up to {@code units} out of the tanks, first slot first. Returns what came out. The caller saves. */
    public int take(int units) {
        int taken = 0;
        for (ItemStack stack : stacks) {
            if (taken >= units) {
                break;
            }
            taken += SuitTankItem.take(stack, units - taken);
        }
        return taken;
    }

    // ------------------------------------------------------------------ on a player

    /** What the player carries now, without creating anything. Never null, never to be changed. */
    public static SuitTanks peek(Player player) {
        return player.hasData(SuitRegistry.TANKS.get()) ? player.getData(SuitRegistry.TANKS.get()) : NONE;
    }

    /** The tanks of the player, created when he has none yet. */
    public static SuitTanks of(Player player) {
        return player.getData(SuitRegistry.TANKS.get());
    }

    /** Stores the tanks again, which also sends them to the client of the player. */
    public static void save(Player player, SuitTanks tanks) {
        player.setData(SuitRegistry.TANKS.get(), tanks);
    }
}
