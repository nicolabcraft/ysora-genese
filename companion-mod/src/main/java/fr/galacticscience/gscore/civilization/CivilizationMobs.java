package fr.galacticscience.gscore.civilization;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import fr.galacticscience.gscore.registry.ModEntities;
import fr.galacticscience.gscore.registry.ModProfessions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

/**
 * What the DATA markers of the templates become: monsters, merchants, boss, lecterns with a book. Everything spawned is
 * persistent. Monsters and merchants are placed once, when the chunk that holds the marker is generated.
 */
public final class CivilizationMobs {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String ECHO_TAG = "gscore_vault_echo";

    /** Dispatches a marker. The rotation of the template is applied to the directions. */
    public static void handle(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, Rotation rotation) {
        String[] parts = marker.split(":", 3);
        switch (parts[0]) {
            case "boss" -> boss(level, pos);
            case "echo" -> echo(level, pos);
            case "drifter" -> drifter(level, pos, parts.length > 1 ? parts[1] : "pillager");
            case "villager" -> villager(level, pos, parts.length > 1 ? parts[1] : "survivor");
            case "book" -> book(level, pos, parts.length > 1 ? parts[1] : "shelter",
                    rotation.rotate(Direction.byName(parts.length > 2 ? parts[2] : "south")));
            case "mob" -> {
                if (marker.length() > 4) {
                    generic(level, pos, ResourceLocation.parse(marker.substring(4)));
                }
            }
            default -> LOGGER.warn("[GS-CIV] unknown marker '{}' at {}", marker, pos);
        }
    }

    @Nullable
    private static <T extends Mob> T spawn(ServerLevelAccessor level, BlockPos pos, EntityType<T> type) {
        T mob = type.create(level.getLevel());
        if (mob == null) {
            return null;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        mob.setPersistenceRequired();
        return mob;
    }

    private static void boss(ServerLevelAccessor level, BlockPos pos) {
        VaultWarden warden = spawn(level, pos, ModEntities.VAULT_WARDEN.get());
        if (warden == null) {
            return;
        }
        warden.setBaby(false);
        warden.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        warden.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        warden.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        warden.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            warden.setDropChance(slot, 0.0F);
        }
        level.addFreshEntityWithPassengers(warden);
    }

    private static void echo(ServerLevelAccessor level, BlockPos pos) {
        Husk husk = spawn(level, pos, EntityType.HUSK);
        if (husk == null) {
            return;
        }
        husk.setBaby(false);
        husk.setCustomName(Component.translatable("entity.gscore.stone_echo"));
        husk.setCustomNameVisible(true);
        husk.addTag(ECHO_TAG);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(36.0);
        husk.setHealth(36.0F);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            husk.setDropChance(slot, 0.0F);
        }
        level.addFreshEntityWithPassengers(husk);
    }

    private static void drifter(ServerLevelAccessor level, BlockPos pos, String type) {
        boolean brute = type.equals("vindicator");
        Mob mob = brute ? spawn(level, pos, EntityType.VINDICATOR) : spawn(level, pos, EntityType.PILLAGER);
        if (mob == null) {
            return;
        }
        mob.setCustomName(Component.translatable("entity.gscore.drifter." + (brute ? "brute" : "gunner")));
        mob.setCustomNameVisible(true);
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(level.getRandom().nextBoolean() ? Items.LEATHER_HELMET : Items.IRON_HELMET));
        mob.setDropChance(EquipmentSlot.HEAD, 0.0F);
        level.addFreshEntityWithPassengers(mob);
    }

    private static void generic(ServerLevelAccessor level, BlockPos pos, ResourceLocation id) {
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty()) {
            LOGGER.warn("[GS-CIV] unknown entity '{}' in a marker at {}", id, pos);
            return;
        }
        if (type.get().create(level.getLevel()) instanceof Mob mob) {
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            mob.setPersistenceRequired();
            level.addFreshEntityWithPassengers(mob);
        }
    }

    // ------------------------------------------------------------------ friendly people

    /**
     * {@code villager:survivor} and {@code villager:watcher}: the people of Ysora with their own merchant job (they trade the items of
     * the pack: carbon filters, rations, spirulina spores, regolith ice; no work station, they never lose it).
     * {@code villager:vanilla}: an unemployed villager that takes a vanilla job at one of the work stations the template puts in the room.
     */
    private static void villager(ServerLevelAccessor level, BlockPos pos, String kind) {
        Villager villager = EntityType.VILLAGER.create(level.getLevel());
        if (villager == null) {
            return;
        }
        villager.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        if (kind.equals("vanilla")) {
            // a villager like any other, without a job: it takes the vanilla one of a work station of the room (composter, cartography
            // table, lectern...) as soon as it finds a free one, and trades like the profession it chose
            villager.setPersistenceRequired();
            level.addFreshEntityWithPassengers(villager);
            return;
        }
        boolean watcher = kind.equals("watcher");
        villager.setVillagerData(villager.getVillagerData().setProfession(profession(watcher)).setLevel(5));
        villager.setVillagerXp(250);
        villager.overrideOffers(offers(kind));
        villager.setCustomName(Component.translatable("entity.gscore.civ." + (watcher ? "watcher" : "survivor")));
        villager.setCustomNameVisible(true);
        villager.setPersistenceRequired();
        villager.setInvulnerable(true);
        level.addFreshEntityWithPassengers(villager);
    }

    /** The gscore jobs, with their own skin on the client: a worn space suit for a survivor, the dark suit of the Watchers. */
    public static VillagerProfession profession(boolean watcher) {
        return (watcher ? ModProfessions.WATCHER : ModProfessions.SURVIVOR).get();
    }

    /** The trades are useful and finite (a few uses each, no restock): they help, they never replace a production line. */
    private static MerchantOffers offers(String kind) {
        MerchantOffers offers = new MerchantOffers();
        if (kind.equals("watcher")) {
            add(offers, "minecraft:coal", 6, "gscore:carbon_filter", 1, 4, 5);
            add(offers, "gscore:meridian_scrap", 8, "minecraft:experience_bottle", 2, 4, 5);
            add(offers, "minecraft:iron_ingot", 3, "gscore:survival_ration", 4, 4, 5);
            add(offers, "gscore:regolith_ice", 2, "gscore:spirulina_spores", 2, 6, 3);
            add(offers, "minecraft:amethyst_shard", 8, "minecraft:ender_pearl", 1, 2, 8);
        } else {
            add(offers, "minecraft:coal", 4, "gscore:survival_ration", 2, 6, 2);
            add(offers, "gscore:meridian_scrap", 6, "gscore:regolith_ice", 3, 6, 2);
            add(offers, "minecraft:flint", 8, "gscore:spirulina_spores", 2, 4, 3);
        }
        return offers;
    }

    private static void add(MerchantOffers offers, String cost, int costCount, String result, int resultCount, int maxUses, int xp) {
        ItemStack out = stack(result, resultCount);
        Optional<Item> in = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(cost));
        if (out.isEmpty() || in.isEmpty()) {
            LOGGER.warn("[GS-CIV] trade skipped ({} for {}): missing item", cost, result);
            return;
        }
        offers.add(new MerchantOffer(new ItemCost(in.get(), costCount), out, maxUses, xp, 0.0F));
    }

    private static ItemStack stack(String id, int count) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(item -> new ItemStack(item, count))
                .orElse(ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ lecterns

    private static void book(ServerLevelAccessor level, BlockPos pos, String id, @Nullable Direction facing) {
        Direction direction = facing == null ? Direction.SOUTH : facing;
        level.setBlock(pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, direction)
                .setValue(LecternBlock.HAS_BOOK, true), 2);
        if (level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
            lectern.setBook(journal(id));
        }
    }

    /** A signed book whose pages are translation keys {@code book.gscore.civ.<id>.1} and {@code .2}: each client reads its language. */
    public static ItemStack journal(String id) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = List.of(
                Filterable.passThrough(Component.translatable("book.gscore.civ." + id + ".1")),
                Filterable.passThrough(Component.translatable("book.gscore.civ." + id + ".2")));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Journal"), "Ysora", 0,
                pages, true));
        return book;
    }

    private CivilizationMobs() {
    }
}
