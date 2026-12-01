package fr.galacticscience.gscore.gate;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Persistent gate bookkeeping, stored with the overworld data: where the return gates that the mod
 * built stand (so an arrival finds them without loading anything), and where each player came from.
 */
public final class GateData extends SavedData {
    private static final String DATA_NAME = "gscore_gates";
    private static final String GATES_KEY = "return_gates";
    private static final String ORIGINS_KEY = "origins";
    private static final String DIMENSION_KEY = "dimension";
    private static final String POS_KEY = "pos";
    private static final String PLAYER_KEY = "player";

    private static final Factory<GateData> FACTORY = new Factory<>(GateData::new, GateData::load, null);

    private final Set<GlobalPos> returnGates = new LinkedHashSet<>();
    private final Map<UUID, GlobalPos> origins = new HashMap<>();

    public static GateData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static GateData load(CompoundTag tag, HolderLookup.Provider registries) {
        GateData data = new GateData();
        for (Tag entry : tag.getList(GATES_KEY, Tag.TAG_COMPOUND)) {
            GlobalPos pos = readPos((CompoundTag) entry);
            if (pos != null) {
                data.returnGates.add(pos);
            }
        }
        for (Tag entry : tag.getList(ORIGINS_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) entry;
            GlobalPos pos = readPos(compound);
            if (pos != null && compound.contains(PLAYER_KEY)) {
                data.origins.put(NbtUtils.loadUUID(compound.get(PLAYER_KEY)), pos);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag gates = new ListTag();
        returnGates.forEach(pos -> gates.add(writePos(pos)));
        tag.put(GATES_KEY, gates);
        ListTag players = new ListTag();
        origins.forEach((player, pos) -> {
            CompoundTag compound = writePos(pos);
            compound.put(PLAYER_KEY, NbtUtils.createUUID(player));
            players.add(compound);
        });
        tag.put(ORIGINS_KEY, players);
        return tag;
    }

    @Nullable
    private static GlobalPos readPos(CompoundTag tag) {
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString(DIMENSION_KEY));
        if (dimension == null || !tag.contains(POS_KEY)) {
            return null;
        }
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong(POS_KEY)));
    }

    private static CompoundTag writePos(GlobalPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString(DIMENSION_KEY, pos.dimension().location().toString());
        tag.putLong(POS_KEY, pos.pos().asLong());
        return tag;
    }

    public void addReturnGate(ResourceKey<Level> dimension, BlockPos controller) {
        if (returnGates.add(GlobalPos.of(dimension, controller.immutable()))) {
            setDirty();
        }
    }

    public void removeReturnGate(ResourceKey<Level> dimension, BlockPos controller) {
        if (returnGates.remove(GlobalPos.of(dimension, controller))) {
            setDirty();
        }
    }

    /**
     * The registered return gate closest to {@code center} in that dimension, within {@code radius} blocks
     * on the horizontal plane (the height of an arrival is not known yet when it is looked up).
     */
    public Optional<BlockPos> nearestReturnGate(ResourceKey<Level> dimension, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistance = (double) radius * radius;
        for (GlobalPos gate : returnGates) {
            if (gate.dimension() == dimension) {
                double dx = gate.pos().getX() - center.getX();
                double dz = gate.pos().getZ() - center.getZ();
                double distance = dx * dx + dz * dz;
                if (distance <= bestDistance) {
                    best = gate.pos();
                    bestDistance = distance;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    public void rememberOrigin(UUID player, GlobalPos origin) {
        if (!origin.equals(origins.put(player, origin))) {
            setDirty();
        }
    }

    @Nullable
    public GlobalPos origin(UUID player) {
        return origins.get(player);
    }
}
