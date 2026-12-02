package fr.galacticscience.gscore.oxygen;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;

import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.common.systems.EnvironmentEffects;
import fr.galacticscience.gscore.GsCore;
import fr.galacticscience.gscore.intro.IntroSequence;
import fr.galacticscience.gscore.mixin.OxygenDistributorInvoker;
import fr.galacticscience.gscore.state.PlanetState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Test of the emergency module on a server without players ({@code /gscore oxygen dome watch <seconds>}). A fake player in a full
 * space suit stands on the spawn cell of the dome, and for each real tick the probe does what a player there would cause: the
 * planet tick of Ad Astra on the chunks around the dome (vanilla only random ticks chunks near a player) and the tick of the
 * suit. Every 30 seconds it logs a {@code [GS-DOME]} line: suit, air, leaves, collector, distributor, harvester, airlock.
 * The chunks of the module are forced for the length of the watch: with nobody online the level stops ticking block entities after
 * 15 seconds, and the machines would stand still.
 */
@EventBusSubscriber(modid = GsCore.MOD_ID)
public final class DomeProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int REPORT_EVERY = 600;
    /** Half side of the box searched around the spawn cell for the machines and the leaves of the module. */
    private static final int REACH = 10;
    private static final ResourceLocation DISTRIBUTOR = ResourceLocation.fromNamespaceAndPath("ad_astra", "oxygen_distributor");

    @Nullable
    private static Watch watch;

    private record Watch(ServerLevel level, BlockPos dome, FakePlayer player, long start, long end) {
    }

    /** Starts a watch of {@code seconds}. Returns the first report, or null when the world has no dome. */
    @Nullable
    public static String start(MinecraftServer server, int seconds) {
        BlockPos dome = PlanetState.get(server).getDomePos();
        if (dome == null) {
            return null;
        }
        ServerLevel level = server.overworld();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("gscore-dome-probe".getBytes()),
                "GsDomeProbe"));
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        IntroSequence.arrive(player, false);
        player.moveTo(dome.getX() + 0.5, dome.getY(), dome.getZ() + 0.5, 0.0F, 0.0F);
        long now = level.getGameTime();
        forceChunks(level, dome, true);
        watch = new Watch(level, dome, player, now, now + seconds * 20L);
        String line = report(watch, now);
        LOGGER.info("[GS-DOME] {}", line);
        return line;
    }

    /** One report on the module, now. Null when the world has no dome. */
    @Nullable
    public static String describe(MinecraftServer server) {
        BlockPos dome = PlanetState.get(server).getDomePos();
        if (dome == null) {
            return null;
        }
        ServerLevel level = server.overworld();
        long now = level.getGameTime();
        return report(new Watch(level, dome, null, now, now), now);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Watch w = watch;
        if (w == null) {
            return;
        }
        ServerLevel level = w.level();
        long now = level.getGameTime();
        if (!OxygenApi.API.hasOxygen(level)) {
            int cx = SectionPos.blockToSectionCoord(w.dome().getX());
            int cz = SectionPos.blockToSectionCoord(w.dome().getZ());
            for (int x = cx - 1; x <= cx + 1; x++) {
                for (int z = cz - 1; z <= cz + 1; z++) {
                    if (level.hasChunk(x, z)) {
                        EnvironmentEffects.tickChunk(level, level.getChunk(x, z));
                    }
                }
            }
        }
        FakePlayer player = w.player();
        player.tickCount++;
        ItemStack suit = player.getItemBySlot(EquipmentSlot.CHEST);
        suit.inventoryTick(level, player, 38, false);
        long elapsed = now - w.start();
        if (now >= w.end() || elapsed > 0 && elapsed % REPORT_EVERY == 0) {
            LOGGER.info("[GS-DOME] {}", report(w, now));
        }
        if (now >= w.end()) {
            forceChunks(level, w.dome(), false);
            watch = null;
            LOGGER.info("[GS-DOME] watch over");
        }
    }

    private static void forceChunks(ServerLevel level, BlockPos dome, boolean add) {
        int cx = SectionPos.blockToSectionCoord(dome.getX());
        int cz = SectionPos.blockToSectionCoord(dome.getZ());
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                level.setChunkForced(x, z, add);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        watch = null;
    }

    private static String report(Watch w, long now) {
        ServerLevel level = w.level();
        BlockPos dome = w.dome();
        StringBuilder out = new StringBuilder("t=" + (now - w.start()) / 20 + "s");
        if (w.player() != null) {
            out.append(" suit=").append(suitOxygen(w.player().getItemBySlot(EquipmentSlot.CHEST))).append("mB")
                    .append(" probeBreathes=").append(OxygenApi.API.hasOxygen(w.player()));
        }
        out.append(" airAtSpawn=").append(OxygenApi.API.hasOxygen(level, dome.above()));
        int leaves = 0;
        int grass = 0;
        int dirt = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -REACH; x <= REACH; x++) {
            for (int y = 0; y <= 9; y++) {
                for (int z = -REACH; z <= REACH; z++) {
                    var state = level.getBlockState(cursor.setWithOffset(dome, x, y, z));
                    if (state.is(BlockTags.LEAVES)) {
                        leaves++;
                    } else if (state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                        grass++;
                    } else if (state.is(net.minecraft.world.level.block.Blocks.DIRT)) {
                        dirt++;
                    }
                }
            }
        }
        out.append(" leaves=").append(leaves).append(" grass=").append(grass).append(" dirt=").append(dirt);
        for (BlockPos pos : BlockPos.betweenClosed(dome.offset(-REACH, -1, -REACH), dome.offset(REACH, 2, REACH))) {
            var be = level.getBlockEntity(pos);
            if (be == null) {
                continue;
            }
            if (be instanceof OxygenCollectorBlockEntity collector) {
                out.append(" | collector leaves=").append(collector.getLeaves()).append(" tank=").append(collector.getTankAmount())
                        .append(" energy=").append(collector.getEnergy().getEnergyStored()).append(" status=").append(collector.getStatus());
            } else if (DISTRIBUTOR.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()))) {
                IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
                IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
                out.append(" | distributor bubble=").append(bubble(be))
                        .append(" lit=").append(be.getBlockState().getOptionalValue(BlockStateProperties.LIT).orElse(false));
                if (fluids != null) {
                    out.append(" tanks=");
                    for (int i = 0; i < fluids.getTanks(); i++) {
                        out.append(i == 0 ? "" : "/").append(fluids.getFluidInTank(i).getAmount());
                    }
                }
                if (energy != null) {
                    out.append(" energy=").append(energy.getEnergyStored());
                }
            } else if (be instanceof StellarHarvesterBlockEntity harvester) {
                ItemStack shard = harvester.getShard();
                out.append(" | harvester shard=").append(harvester.getShardState()).append(" wear=")
                        .append(shard.isEmpty() ? "-" : shard.getDamageValue() + "/" + shard.getMaxDamage())
                        .append(" rate=").append(harvester.getRate());
            }
        }
        int open = 0;
        for (BlockPos door : fr.galacticscience.gscore.wreck.AirlockDoors.find(level, dome)) {
            open += level.getBlockState(door).getValue(BlockStateProperties.OPEN) ? 1 : 0;
        }
        out.append(" | doorsOpen=").append(open);
        return out.toString();
    }

    /** Oxygen in the tank of the suit, in mB, -1 when it cannot be read. */
    private static long suitOxygen(ItemStack suit) {
        IFluidHandlerItem tank = suit.getCapability(Capabilities.FluidHandler.ITEM);
        if (tank == null) {
            return -1;
        }
        long total = 0;
        for (int i = 0; i < tank.getTanks(); i++) {
            total += tank.getFluidInTank(i).getAmount();
        }
        return total;
    }

    /** Blocks of the bubble of the distributor (its own count, through the invoker: the class is internal to Ad Astra). */
    private static Object bubble(BlockEntity distributor) {
        return distributor instanceof OxygenDistributorInvoker invoker ? invoker.gscore$bubbleCount() : "?";
    }

    private DomeProbe() {
    }
}
