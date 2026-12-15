package fr.galacticscience.gscore.client.hud;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import earth.terrarium.adastra.api.systems.PlanetData;
import earth.terrarium.adastra.client.utils.ClientData;
import fr.galacticscience.gscore.suit.SuitTanks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Reads the oxygen of the Ad Astra space suit the player wears, on the client, the way the Ad Astra overlay does: the amount
 * through {@code SpaceSuitItem.getOxygenAmount}, the size of the tank from the chestplate. Nothing of Ad Astra is copied.
 *
 * <p>{@code SpaceSuitItem} implements an interface of Common Storage Lib, which the mod does not compile against, so the three
 * members used are reached by method handles. If one of them is missing in another Ad Astra version the suit part of the
 * alert simply stays off.
 *
 * <p>The oxygen tanks worn in the space equipment page count as part of the reserve: they feed the suit once its own tank is
 * empty, so the level and the seconds left are those of the suit and the tanks together.
 */
public final class SuitReader {
    private static final String SUIT_CLASS = "earth.terrarium.adastra.common.items.armor.SpaceSuitItem";
    /** One unit of oxygen is used every 12 ticks outside the air (Ad Astra), that is 0.6 s per unit. */
    private static final double SECONDS_PER_UNIT = 0.6;

    @Nullable
    private static final Class<?> SUIT;
    @Nullable
    private static final MethodHandle HAS_FULL_SET;
    @Nullable
    private static final MethodHandle OXYGEN_AMOUNT;
    @Nullable
    private static final Field TANK_SIZE;
    private static final Map<Item, Long> CAPACITY = new HashMap<>();

    static {
        Class<?> suit = null;
        MethodHandle hasFullSet = null;
        MethodHandle oxygenAmount = null;
        Field tankSize = null;
        try {
            suit = Class.forName(SUIT_CLASS);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            hasFullSet = lookup.findStatic(suit, "hasFullSet", MethodType.methodType(boolean.class, LivingEntity.class));
            oxygenAmount = lookup.findStatic(suit, "getOxygenAmount", MethodType.methodType(long.class, Entity.class));
            tankSize = suit.getDeclaredField("tankSize");
            tankSize.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            tankSize = null;
        }
        SUIT = suit;
        HAS_FULL_SET = hasFullSet;
        OXYGEN_AMOUNT = oxygenAmount;
        TANK_SIZE = tankSize;
    }

    /**
     * What the suit holds: fraction of everything it can use (its own tank and the oxygen tanks, 0 to 1), fraction of its own tank
     * alone, seconds of oxygen left outside the air, the units and the size of the tank of the suit, and the units the oxygen tanks hold.
     */
    public record Suit(float level, float suitLevel, int seconds, int suitUnits, int suitCapacity, int tankUnits) {
    }

    /** The suit worn by the player (full set), or null. */
    @Nullable
    public static Suit read(Player player) {
        if (HAS_FULL_SET == null || OXYGEN_AMOUNT == null) {
            return null;
        }
        try {
            if (!(boolean) HAS_FULL_SET.invoke((LivingEntity) player)) {
                return null;
            }
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            long amount = (long) OXYGEN_AMOUNT.invoke((Entity) player);
            long capacity = capacityOf(chest);
            float suitLevel = capacity > 0 ? Math.min(1.0F, (float) amount / capacity) : chest.getBarWidth() / 13.0F;
            SuitTanks tanks = SuitTanks.peek(player);
            int tankUnits = tanks.units();
            long totalCapacity = capacity + tanks.capacity();
            float level = capacity > 0 && totalCapacity > 0 ? Math.min(1.0F, (float) (amount + tankUnits) / totalCapacity) : suitLevel;
            return new Suit(level, suitLevel, (int) Math.ceil((amount + tankUnits) * SECONDS_PER_UNIT * 100.0
                    / fr.galacticscience.gscore.oxygen.OxygenConfig.suitConsumptionPercent()), (int) Math.min(amount, Integer.MAX_VALUE),
                    (int) Math.min(capacity, Integer.MAX_VALUE), tankUnits);
        } catch (Throwable e) {
            return null;
        }
    }

    /** True when Ad Astra told the client that the air where the player stands is breathable. */
    public static boolean breathableHere() {
        PlanetData data = ClientData.getLocalData();
        return data != null && data.oxygen();
    }

    private static long capacityOf(ItemStack chest) {
        Item item = chest.getItem();
        Long known = CAPACITY.get(item);
        if (known != null) {
            return known;
        }
        long size = 0;
        if (TANK_SIZE != null && SUIT != null && SUIT.isInstance(item)) {
            try {
                size = TANK_SIZE.getLong(item);
            } catch (ReflectiveOperationException | RuntimeException e) {
                size = 0;
            }
        }
        CAPACITY.put(item, size);
        return size;
    }

    private SuitReader() {
    }
}
