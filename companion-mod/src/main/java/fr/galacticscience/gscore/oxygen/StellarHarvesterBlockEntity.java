package fr.galacticscience.gscore.oxygen;

import java.util.ArrayList;
import java.util.List;

import fr.galacticscience.gscore.side.MachineSides;
import fr.galacticscience.gscore.side.SideAccess;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Holds one Star Shard and gives its energy to the machines within a few blocks (no cable) or to anything that pulls FE
 * from it. It only burns what machines take: an idle harvester keeps its shard. When the shard is spent it turns into a
 * Dead Star Shard, quietly.
 */
public class StellarHarvesterBlockEntity extends BlockEntity implements SideHost {
    private static final int SCAN_INTERVAL = 20;

    private final EnergyView view = new EnergyView();
    private final ShardItems shardItems = new ShardItems();
    private final SideConfig sides = new SideConfig(MachineSides.HARVESTER);
    private ItemStack shard = ItemStack.EMPTY;
    /** FE burned from the current shard. */
    private long burned;
    private final List<BlockPos> targets = new ArrayList<>();
    private int budget;
    /** FE given since the last second, and what the last second gave per tick. */
    private long lastGiven;
    private int rate;
    private int signal;

    public StellarHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(OxygenRegistry.STELLAR_HARVESTER_BE.get(), pos, state);
    }

    public IEnergyStorage getEnergyView() {
        return view;
    }

    /** The slot of the shard as hoppers and pipes see it: a live shard goes in, the spent one comes out. */
    public IItemHandler getShardItems() {
        return shardItems;
    }

    @Override
    public SideConfig getSides() {
        return sides;
    }

    @Override
    public void sidesChanged() {
        setChanged();
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
        }
    }

    /** This block has no facing: its faces are the compass ones. */
    @Override
    public Direction getFacing() {
        return Direction.NORTH;
    }

    public boolean isEmpty() {
        return shard.isEmpty();
    }

    private boolean hasLiveShard() {
        return shard.is(OxygenRegistry.STELLAR_SHARD.get());
    }

    public int getSignal() {
        return signal;
    }

    /** Puts one live shard in when the slot is free. The energy already burned from it is kept. */
    public boolean insert(ItemStack stack) {
        if (!shard.isEmpty() || !stack.is(OxygenRegistry.STELLAR_SHARD.get()) || stack.getMaxDamage() <= 0) {
            return false;
        }
        shard = stack.copyWithCount(1);
        burned = (long) ((double) shard.getDamageValue() / shard.getMaxDamage() * OxygenConfig.SHARD_TOTAL_ENERGY.get());
        refreshState(true);
        setChanged();
        return true;
    }

    /** What the slot of the menu shows: the stack the harvester keeps, live or dead. */
    public ItemStack getShard() {
        return shard;
    }

    /** Puts a stack in the slot of the menu (a swap leaves the old one to the player). An empty stack empties the slot. */
    public void setShard(ItemStack stack) {
        if (stack.isEmpty()) {
            take();
            return;
        }
        shard = stack.copyWithCount(1);
        burned = hasLiveShard() && shard.getMaxDamage() > 0
                ? (long) ((double) shard.getDamageValue() / shard.getMaxDamage() * OxygenConfig.SHARD_TOTAL_ENERGY.get())
                : 0;
        refreshState(hasLiveShard());
        setChanged();
    }

    /** FE given per tick over the last second, rounded up. */
    public int getRate() {
        return rate;
    }

    /** Machines found around the harvester at the last scan. */
    public int getTargetCount() {
        return targets.size();
    }

    /** 0 no shard, 1 spent shard, 2 live shard. */
    public int getShardState() {
        return shard.isEmpty() ? 0 : hasLiveShard() ? 2 : 1;
    }

    /** Takes the shard out (live or dead). */
    public ItemStack take() {
        ItemStack out = shard;
        shard = ItemStack.EMPTY;
        burned = 0;
        refreshState(false);
        setChanged();
        return out;
    }

    public void serverTick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % 8 == 0 && !shard.isEmpty() && !hasLiveShard()) {
            SideAccess.ejectItems(level, worldPosition, this, shardItems, 1);
        }
        if (time % SCAN_INTERVAL == 0) {
            rate = (int) Math.min(Integer.MAX_VALUE, (lastGiven + SCAN_INTERVAL - 1) / SCAN_INTERVAL);
            lastGiven = 0;
        }
        if (!hasLiveShard()) {
            return;
        }
        if (time % SCAN_INTERVAL == 0) {
            scan(level);
            updateSignal(level);
        }
        budget = OxygenConfig.HARVESTER_MAX_OUTPUT_PER_TICK.get();
        for (BlockPos target : targets) {
            if (budget <= 0 || !hasLiveShard()) {
                break;
            }
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, target, null);
            if (storage == null || !storage.canReceive()) {
                continue;
            }
            int offered = storage.receiveEnergy(budget, true);
            if (offered > 0) {
                int accepted = storage.receiveEnergy(offered, false);
                spend(level, accepted);
                budget -= accepted;
            }
        }
    }

    private void scan(ServerLevel level) {
        targets.clear();
        int radius = OxygenConfig.HARVESTER_RADIUS.get();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = worldPosition.offset(x, y, z);
                    if (pos.equals(worldPosition) || level.getBlockEntity(pos) == null) {
                        continue;
                    }
                    IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
                    if (storage != null && storage.canReceive()) {
                        targets.add(pos);
                    }
                }
            }
        }
    }

    /** Burns FE from the shard. The durability bar follows. Returns false once the shard is dead. */
    private void spend(ServerLevel level, int energy) {
        if (energy <= 0 || !hasLiveShard()) {
            return;
        }
        lastGiven += energy;
        burned += energy;
        long total = OxygenConfig.SHARD_TOTAL_ENERGY.get();
        if (burned >= total) {
            shard = new ItemStack(OxygenRegistry.DEAD_STAR_SHARD.get());
            burned = 0;
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);
            refreshState(false);
        } else {
            int damage = (int) Math.min(shard.getMaxDamage() - 1, burned * shard.getMaxDamage() / total);
            if (damage != shard.getDamageValue()) {
                shard.setDamageValue(damage);
            }
        }
        setChanged();
    }

    private void updateSignal(ServerLevel level) {
        int updated = hasLiveShard() ? Math.max(1, Mth.ceil(15.0 * StellarShardItem.remaining(shard))) : 0;
        if (updated != signal) {
            signal = updated;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void refreshState(boolean lit) {
        if (level != null && !level.isClientSide && getBlockState().getValue(StellarHarvesterBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(StellarHarvesterBlock.LIT, lit), 3);
        }
        if (level instanceof ServerLevel serverLevel) {
            updateSignal(serverLevel);
        }
    }

    /** FE still in the shard. */
    public long remainingEnergy() {
        return hasLiveShard() ? Math.max(0, OxygenConfig.SHARD_TOTAL_ENERGY.get() - burned) : 0;
    }

    public List<Component> describeStatus(ServerLevel level) {
        if (shard.isEmpty()) {
            return List.of(Component.translatable("message.gscore.harvester.empty"));
        }
        if (!hasLiveShard()) {
            return List.of(Component.translatable("message.gscore.harvester.dead"));
        }
        long total = OxygenConfig.SHARD_TOTAL_ENERGY.get();
        return List.of(
                Component.translatable("message.gscore.harvester.shard", Math.round(100.0 * remainingEnergy() / total)),
                Component.translatable("message.gscore.harvester.energy", remainingEnergy(), total),
                Component.translatable("message.gscore.harvester.machines", targets.size(), OxygenConfig.HARVESTER_RADIUS.get()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!shard.isEmpty()) {
            tag.put("shard", shard.save(registries));
        }
        tag.putLong("burned", burned);
        sides.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shard = tag.contains("shard") ? ItemStack.parseOptional(registries, tag.getCompound("shard")) : ItemStack.EMPTY;
        burned = Math.max(0, tag.getLong("burned"));
        sides.load(tag);
    }

    /** One slot: a live shard can be put in when it is free, only the spent shard can be taken out. */
    private final class ShardItems implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return shard;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!shard.isEmpty() || !stack.is(OxygenRegistry.STELLAR_SHARD.get()) || stack.getMaxDamage() <= 0) {
                return stack;
            }
            if (!simulate) {
                insert(stack);
            }
            return stack.getCount() > 1 ? stack.copyWithCount(stack.getCount() - 1) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (shard.isEmpty() || hasLiveShard() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            return simulate ? shard.copy() : take();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(OxygenRegistry.STELLAR_SHARD.get()) && stack.getMaxDamage() > 0;
        }
    }

    /** What cables and pipes of other mods see: FE that can be pulled, burning the shard. */
    private final class EnergyView implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (!hasLiveShard() || level == null || level.isClientSide) {
                return 0;
            }
            int give = (int) Math.min(Math.min(maxExtract, OxygenConfig.HARVESTER_MAX_OUTPUT_PER_TICK.get()), remainingEnergy());
            if (give > 0 && !simulate && level instanceof ServerLevel serverLevel) {
                spend(serverLevel, give);
            }
            return Math.max(give, 0);
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, remainingEnergy());
        }

        @Override
        public int getMaxEnergyStored() {
            return OxygenConfig.SHARD_TOTAL_ENERGY.get();
        }

        @Override
        public boolean canExtract() {
            return hasLiveShard();
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }
}
