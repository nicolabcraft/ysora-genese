package fr.galacticscience.gscore.archive;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The research each scope knows, stored with the overworld data. A scope is the id of an FTB Teams team when the mod is
 * there (a lone player has a team of their own whose id is the player id), the player id otherwise.
 */
public final class ResearchData extends SavedData {
    private static final String DATA_NAME = "gscore_research";
    private static final String SCOPES_KEY = "scopes";
    private static final String SCOPE_KEY = "scope";
    private static final String KNOWN_KEY = "known";

    private static final Factory<ResearchData> FACTORY = new Factory<>(ResearchData::new, ResearchData::load, null);

    private final Map<UUID, Set<ResourceLocation>> known = new HashMap<>();

    public static ResearchData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static ResearchData load(CompoundTag tag, HolderLookup.Provider registries) {
        ResearchData data = new ResearchData();
        for (Tag entry : tag.getList(SCOPES_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) entry;
            if (!compound.contains(SCOPE_KEY)) {
                continue;
            }
            Set<ResourceLocation> set = new LinkedHashSet<>();
            for (Tag id : compound.getList(KNOWN_KEY, Tag.TAG_STRING)) {
                ResourceLocation parsed = ResourceLocation.tryParse(id.getAsString());
                if (parsed != null) {
                    set.add(parsed);
                }
            }
            data.known.put(NbtUtils.loadUUID(compound.get(SCOPE_KEY)), set);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag scopes = new ListTag();
        known.forEach((scope, set) -> {
            if (set.isEmpty()) {
                return;
            }
            CompoundTag compound = new CompoundTag();
            compound.put(SCOPE_KEY, NbtUtils.createUUID(scope));
            ListTag ids = new ListTag();
            set.forEach(id -> ids.add(StringTag.valueOf(id.toString())));
            compound.put(KNOWN_KEY, ids);
            scopes.add(compound);
        });
        tag.put(SCOPES_KEY, scopes);
        return tag;
    }

    public Set<ResourceLocation> of(UUID scope) {
        return known.getOrDefault(scope, Set.of());
    }

    public boolean add(UUID scope, ResourceLocation id) {
        boolean added = known.computeIfAbsent(scope, key -> new LinkedHashSet<>()).add(id);
        if (added) {
            setDirty();
        }
        return added;
    }

    public boolean remove(UUID scope, ResourceLocation id) {
        Set<ResourceLocation> set = known.get(scope);
        boolean removed = set != null && set.remove(id);
        if (removed) {
            setDirty();
        }
        return removed;
    }
}
