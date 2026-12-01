package fr.galacticscience.gscore.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.api.GenesisApi;
import fr.galacticscience.gscore.api.GenesisStage;
import fr.galacticscience.gscore.core.GenesisEnergy;
import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Brain of a gate. Idle until an attunement item (or the test command) fixes a destination; then it
 * fills the frame with portal blocks, lights the frame, and closes the gate again after a delay.
 */
public class GateControllerBlockEntity extends BlockEntity {
    private static final String ENERGY_KEY = "energy";
    private static final String TARGET_KEY = "target";
    private static final String RETURN_KEY = "return_gate";
    private static final String HOME_KEY = "home";
    private static final String TICKS_KEY = "ticks_left";
    private static final String AXIS_KEY = "axis";
    private static final int CHECK_INTERVAL = 20;

    private final GenesisEnergy energy = new GenesisEnergy(
            () -> GateConfig.SPEC.isLoaded() ? GateConfig.ENERGY_PER_ACTIVATION.get() : 0, this::setChanged);

    @Nullable
    private ResourceKey<Level> target;
    private boolean returnGate;
    @Nullable
    private BlockPos home;
    /** Ticks before the gate closes, -1 for a gate that stays open. */
    private int ticksLeft = -1;
    private Direction.Axis axis = Direction.Axis.X;

    public GateControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GATE_CONTROLLER.get(), pos, state);
    }

    public GenesisEnergy getEnergy() {
        return energy;
    }

    public boolean isActive() {
        return target != null;
    }

    public boolean isReturnGate() {
        return returnGate;
    }

    @Nullable
    public ResourceKey<Level> getTarget() {
        return target;
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public Direction.Axis getAxis() {
        return axis;
    }

    /**
     * Tries to open the gate towards a destination. Returns the reason it cannot, null once it is open.
     *
     * @param player     who opens it, or null for the test command: the key is then not asked for
     * @param attunement the stack that was used (consumed on success), or null when none was used
     */
    @Nullable
    public Component activate(ServerLevel level, GateDestination destination, @Nullable Player player,
                              @Nullable ItemStack attunement) {
        if (target != null) {
            return Component.translatable("message.gscore.gate.already_active", GateDestination.dimensionName(target));
        }
        if (destination.dimension() == level.dimension()) {
            return Component.translatable("message.gscore.gate.same_dimension");
        }
        if (level.getServer().getLevel(destination.dimension()) == null) {
            return Component.translatable("message.gscore.gate.no_dimension",
                    GateDestination.dimensionName(destination.dimension()));
        }
        int stage = GenesisApi.getStage(level.getServer());
        int required = destination.requiredStage();
        if (stage < required) {
            return Component.translatable("message.gscore.gate.stage", required, GenesisStage.displayName(required));
        }
        Optional<Direction.Axis> found = GateGeometry.findAxis(level, worldPosition);
        if (found.isEmpty()) {
            return Component.translatable("message.gscore.gate.frame_incomplete");
        }
        if (!GateGeometry.interiorClear(level, worldPosition, found.get())) {
            return Component.translatable("message.gscore.gate.blocked");
        }
        int cost = GateConfig.ENERGY_PER_ACTIVATION.get();
        if (energy.getEnergyStored() < cost) {
            return Component.translatable("message.gscore.gate.no_energy", energy.getEnergyStored(), cost);
        }
        boolean free = player != null && player.hasInfiniteMaterials();
        int keySlot = -1;
        if (player != null && !free) {
            if (GateConfig.isKeyUnknown()) {
                return Component.translatable("message.gscore.gate.key_unknown", GateConfig.KEY_ITEM.get());
            }
            Optional<Item> key = GateConfig.keyItem();
            if (key.isPresent()) {
                keySlot = findSlot(player.getInventory(), key.get());
                if (keySlot < 0) {
                    return Component.translatable("message.gscore.gate.no_key", key.get().getDescription());
                }
            }
        }

        energy.consume(cost);
        if (keySlot >= 0) {
            player.getInventory().getItem(keySlot).shrink(1);
        }
        if (attunement != null && !free) {
            attunement.shrink(1);
        }
        open(level, found.get(), destination.dimension(), null, false);
        return null;
    }

    private static int findSlot(Inventory inventory, Item item) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Opens the gate: portal blocks in the interior, lit frame, and a timer unless it is a return gate
     * or the config says gates stay open. A return gate remembers where it leads in {@code homePos}.
     */
    public void open(ServerLevel level, Direction.Axis frameAxis, ResourceKey<Level> destination,
                     @Nullable BlockPos homePos, boolean isReturn) {
        axis = frameAxis;
        target = destination;
        home = homePos;
        returnGate = isReturn;
        int seconds = GateConfig.OPEN_SECONDS.get();
        ticksLeft = isReturn || seconds == 0 ? -1 : seconds * 20;

        BlockState portal = ModBlocks.GATE_PORTAL.get().defaultBlockState().setValue(GatePortalBlock.AXIS, frameAxis);
        for (BlockPos pos : GateGeometry.interior(worldPosition, frameAxis)) {
            level.setBlock(pos, portal, Block.UPDATE_ALL);
        }
        setFrameLit(level, true);
        level.setBlock(worldPosition, getBlockState().setValue(GateControllerBlock.ACTIVE, true), Block.UPDATE_ALL);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    /** Closes the gate. {@code controllerStays} is false when the controller itself is being removed. */
    public void close(ServerLevel level, boolean controllerStays) {
        if (target == null) {
            return;
        }
        for (BlockPos pos : GateGeometry.interior(worldPosition, axis)) {
            if (level.getBlockState(pos).is(ModBlocks.GATE_PORTAL.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        setFrameLit(level, false);
        target = null;
        home = null;
        returnGate = false;
        ticksLeft = -1;
        if (controllerStays) {
            level.setBlock(worldPosition, getBlockState().setValue(GateControllerBlock.ACTIVE, false), Block.UPDATE_ALL);
            level.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        setChanged();
    }

    private void setFrameLit(ServerLevel level, boolean lit) {
        for (BlockPos pos : GateGeometry.frame(worldPosition, axis)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.GATE_FRAME.get()) && state.getValue(GateFrameBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(GateFrameBlock.LIT, lit), Block.UPDATE_ALL);
            }
        }
    }

    public void serverTick(ServerLevel level) {
        if (target == null) {
            return;
        }
        if (ticksLeft > 0 && --ticksLeft == 0) {
            close(level, true);
            return;
        }
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            if (GateGeometry.frameComplete(level, worldPosition, axis)) {
                setChanged();
            } else {
                close(level, true);
            }
        }
    }

    /** Lines shown to a player who right clicks the controller with an empty hand. */
    public List<Component> describeStatus(ServerLevel level) {
        List<Component> lines = new ArrayList<>();
        if (target != null) {
            lines.add(Component.translatable("message.gscore.gate.status_open", GateDestination.dimensionName(target)));
            if (ticksLeft > 0) {
                lines.add(Component.translatable("message.gscore.gate.status_timer", (ticksLeft + 19) / 20));
            }
            if (!returnGate) {
                lines.add(Component.translatable("message.gscore.gate.status_close_hint"));
            }
            return lines;
        }
        lines.add(Component.translatable("message.gscore.gate.status_idle"));
        lines.add(Component.translatable("message.gscore.gate.status_energy", energy.getEnergyStored(),
                GateConfig.ENERGY_PER_ACTIVATION.get()));
        if (GateGeometry.findAxis(level, worldPosition).isEmpty()) {
            lines.add(Component.translatable("message.gscore.gate.frame_incomplete"));
        } else {
            lines.add(Component.translatable("message.gscore.gate.status_attune_hint"));
        }
        return lines;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(ENERGY_KEY, energy.rawStored());
        if (target != null) {
            tag.putString(TARGET_KEY, target.location().toString());
            tag.putBoolean(RETURN_KEY, returnGate);
            tag.putInt(TICKS_KEY, ticksLeft);
            tag.putString(AXIS_KEY, axis.getName());
            if (home != null) {
                tag.putLong(HOME_KEY, home.asLong());
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setRawStored(tag.getInt(ENERGY_KEY));
        ResourceLocation targetId = tag.contains(TARGET_KEY) ? ResourceLocation.tryParse(tag.getString(TARGET_KEY)) : null;
        target = targetId == null ? null : ResourceKey.create(Registries.DIMENSION, targetId);
        returnGate = tag.getBoolean(RETURN_KEY);
        ticksLeft = tag.contains(TICKS_KEY) ? tag.getInt(TICKS_KEY) : -1;
        axis = "z".equals(tag.getString(AXIS_KEY)) ? Direction.Axis.Z : Direction.Axis.X;
        home = tag.contains(HOME_KEY) ? BlockPos.of(tag.getLong(HOME_KEY)) : null;
    }
}
