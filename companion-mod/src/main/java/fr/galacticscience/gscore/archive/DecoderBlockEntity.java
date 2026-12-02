package fr.galacticscience.gscore.archive;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import fr.galacticscience.gscore.registry.ModBlockEntities;
import fr.galacticscience.gscore.side.MachineSides;
import fr.galacticscience.gscore.side.SideAccess;
import fr.galacticscience.gscore.side.SideConfig;
import fr.galacticscience.gscore.side.SideHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The Decoder: one input slot, one output slot, a FE buffer. It decodes the item in the input slot as its decoding file says
 * ({@link DecodingEntry}), drawing energy evenly; when it ends, the research is taught to the operator (the last player
 * who placed the block or used it) and the outputs are given back.
 *
 * <p>NBT: {@code Input} and {@code Output} (item stacks), {@code Energy} (FE), {@code Progress} (ticks), {@code Operator} (player UUID).
 */
public class DecoderBlockEntity extends BlockEntity implements SideHost {
    private static final String INPUT_KEY = "Input";
    private static final String OUTPUT_KEY = "Output";
    private static final String ENERGY_KEY = "Energy";
    private static final String PROGRESS_KEY = "Progress";
    private static final String OPERATOR_KEY = "Operator";
    private static final String LAST_KEY = "Last";

    /** What the screen says. */
    public static final int STATUS_WAIT_FRAGMENT = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_WAIT_ENERGY = 2;
    public static final int STATUS_NO_OPERATOR = 3;
    public static final int STATUS_NOTHING_TO_LEARN = 4;
    public static final int STATUS_DONE = 5;

    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int energy;
    private int progress;
    @Nullable
    private UUID operator;
    /** Translation key of the title of the last research decoded here, empty when none yet. */
    private String lastResearch = "";

    private final IItemHandler items = new Items();
    private final IEnergyStorage energyStorage = new Energy();
    private final SideConfig sides = new SideConfig(MachineSides.DECODER);

    public DecoderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DECODER.get(), pos, state);
    }

    public IItemHandler getItems() {
        return items;
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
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

    @Override
    public Direction getFacing() {
        return getBlockState().getValue(DecoderBlock.FACING);
    }

    public void setOperator(@Nullable UUID operator) {
        if (operator != null && !operator.equals(this.operator)) {
            this.operator = operator;
            setChanged();
        }
    }

    public ItemStack getInput() {
        return input;
    }

    public ItemStack getOutput() {
        return output;
    }

    public int getProgress() {
        return progress;
    }

    public int getEnergy() {
        return energy;
    }

    public int getCapacity() {
        return capacity();
    }

    public String getLastResearch() {
        return lastResearch;
    }

    /** Puts a stack in the input slot of the menu. An empty stack empties it. */
    public void setInput(ItemStack stack) {
        input = stack.isEmpty() ? ItemStack.EMPTY : stack;
        setChanged();
    }

    /** Puts a stack in the output slot of the menu. An empty stack empties it. */
    public void setOutput(ItemStack stack) {
        output = stack.isEmpty() ? ItemStack.EMPTY : stack;
        setChanged();
    }

    /** Progress of the running decoding, from 0 to 100. */
    public int getProgressPercent() {
        DecodingEntry entry = input.isEmpty() ? null : DecodingRegistry.find(input);
        return entry == null || entry.duration() <= 0 ? 0 : Math.min(100, progress * 100 / entry.duration());
    }

    /** FE a full decoding of the input takes, 0 when there is nothing to decode. */
    public int getEnergyNeeded() {
        DecodingEntry entry = input.isEmpty() ? null : DecodingRegistry.find(input);
        return entry == null ? 0 : (int) Math.min(Integer.MAX_VALUE, entry.energy());
    }

    /** One of the {@code STATUS_} values. */
    public int getStatus(ServerLevel level) {
        DecodingEntry entry = input.isEmpty() ? null : DecodingRegistry.find(input);
        if (entry == null || input.getCount() < entry.count()) {
            return output.isEmpty() ? STATUS_WAIT_FRAGMENT : STATUS_DONE;
        }
        if (operator == null) {
            return STATUS_NO_OPERATOR;
        }
        if (!canLearn(level, entry)) {
            return STATUS_NOTHING_TO_LEARN;
        }
        return progress > 0 ? STATUS_RUNNING : STATUS_WAIT_ENERGY;
    }

    private static int capacity() {
        return ArchiveConfig.safe(ArchiveConfig.DECODER_ENERGY_CAPACITY, ArchiveConfig.DEFAULT_DECODER_CAPACITY);
    }

    /** Takes the stack out for the player (empty hand click). */
    public ItemStack takeOutput() {
        ItemStack taken = output;
        output = ItemStack.EMPTY;
        setChanged();
        return taken;
    }

    /** Moves as much of {@code stack} as fits into the input slot. Returns how many items moved. */
    public int insertInput(ItemStack stack) {
        if (DecodingRegistry.find(stack) == null) {
            return 0;
        }
        if (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack)) {
            return 0;
        }
        int room = stack.getMaxStackSize() - input.getCount();
        int moved = Math.min(room, stack.getCount());
        if (moved <= 0) {
            return 0;
        }
        if (input.isEmpty()) {
            input = stack.copyWithCount(moved);
        } else {
            input.grow(moved);
        }
        setChanged();
        return moved;
    }

    public void serverTick(ServerLevel level) {
        if (level.getGameTime() % 8 == 0) {
            SideAccess.ejectItems(level, worldPosition, this, items, 64);
        }
        DecodingEntry entry = input.isEmpty() ? null : DecodingRegistry.find(input);
        boolean working = false;
        if (entry == null || input.getCount() < entry.count() || operator == null) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
        } else if (!canLearn(level, entry)) {
            // Nothing to learn for the operator: the input stays untouched, the machine waits.
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
        } else {
            long total = entry.energy();
            int step = (int) (total * (progress + 1) / entry.duration() - total * progress / entry.duration());
            if (energy >= step) {
                energy -= step;
                progress++;
                working = true;
                setChanged();
                if (progress >= entry.duration()) {
                    finish(level, entry);
                }
            }
        }
        BlockState state = getBlockState();
        if (state.getValue(DecoderBlock.LIT) != working) {
            level.setBlock(worldPosition, state.setValue(DecoderBlock.LIT, working), 3);
        }
    }

    /** True when the operator can still learn what this decoding grants. */
    private boolean canLearn(ServerLevel level, DecodingEntry entry) {
        if (operator == null) {
            return false;
        }
        if (entry.isRandom()) {
            return !ResearchApi.learnable(level.getServer(), operator).isEmpty();
        }
        ResourceLocation fixed = entry.fixedResearch();
        ResearchDefinition definition = fixed == null ? null : ResearchRegistry.get(fixed);
        return definition != null && ResearchApi.canLearn(level.getServer(), operator, definition);
    }

    private void finish(ServerLevel level, DecodingEntry entry) {
        progress = 0;
        ResearchDefinition learned = null;
        if (operator != null) {
            if (entry.isRandom()) {
                List<ResearchDefinition> choices = ResearchApi.learnable(level.getServer(), operator);
                if (!choices.isEmpty()) {
                    learned = choices.get(level.random.nextInt(choices.size()));
                }
            } else {
                ResourceLocation fixed = entry.fixedResearch();
                learned = fixed == null ? null : ResearchRegistry.get(fixed);
            }
        }
        if (learned == null) {
            return;
        }
        input.shrink(entry.count());
        if (input.isEmpty()) {
            input = ItemStack.EMPTY;
        }
        ResearchApi.grant(level.getServer(), operator, learned.id());
        lastResearch = learned.titleKey();
        for (DecodingEntry.Output out : entry.outputs()) {
            ItemStack stack = out.stack();
            if (stack.isEmpty()) {
                continue;
            }
            if (output.isEmpty()) {
                output = stack;
            } else if (ItemStack.isSameItemSameComponents(output, stack)
                    && output.getCount() + stack.getCount() <= output.getMaxStackSize()) {
                output.grow(stack.getCount());
            } else {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, stack);
            }
        }
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(operator);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("message.gscore.decoder.learned", learned.title()));
            player.sendSystemMessage(Component.translatable(learned.descriptionKey()).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        setChanged();
    }

    /** The lines shown on an empty hand click. */
    public List<Component> describe(ServerLevel level) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("message.gscore.decoder.energy", energy, capacity()));
        DecodingEntry entry = input.isEmpty() ? null : DecodingRegistry.find(input);
        if (input.isEmpty() || entry == null) {
            lines.add(Component.translatable("message.gscore.decoder.empty"));
        } else if (operator == null) {
            lines.add(Component.translatable("message.gscore.decoder.no_operator"));
        } else if (!canLearn(level, entry)) {
            lines.add(Component.translatable("message.gscore.decoder.nothing_to_learn"));
        } else if (progress > 0) {
            lines.add(Component.translatable("message.gscore.decoder.running", progress * 100 / entry.duration()));
        } else {
            lines.add(Component.translatable("message.gscore.decoder.waiting", entry.energy()));
        }
        return lines;
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, input);
        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, output);
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(INPUT_KEY, input.saveOptional(registries));
        tag.put(OUTPUT_KEY, output.saveOptional(registries));
        tag.putInt(ENERGY_KEY, energy);
        tag.putInt(PROGRESS_KEY, progress);
        if (operator != null) {
            tag.putUUID(OPERATOR_KEY, operator);
        }
        tag.putString(LAST_KEY, lastResearch);
        sides.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input = ItemStack.parseOptional(registries, tag.getCompound(INPUT_KEY));
        output = ItemStack.parseOptional(registries, tag.getCompound(OUTPUT_KEY));
        energy = Math.max(0, tag.getInt(ENERGY_KEY));
        progress = Math.max(0, tag.getInt(PROGRESS_KEY));
        operator = tag.hasUUID(OPERATOR_KEY) ? tag.getUUID(OPERATOR_KEY) : null;
        lastResearch = tag.getString(LAST_KEY);
        sides.load(tag);
    }

    /** Pipes and hoppers: input only into slot 0, output only out of slot 1. */
    private final class Items implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? input : output;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || DecodingRegistry.find(stack) == null) {
                return stack;
            }
            if (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack)) {
                return stack;
            }
            int moved = Math.min(stack.getMaxStackSize() - input.getCount(), stack.getCount());
            if (moved <= 0) {
                return stack;
            }
            if (!simulate) {
                if (input.isEmpty()) {
                    input = stack.copyWithCount(moved);
                } else {
                    input.grow(moved);
                }
                setChanged();
            }
            return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || output.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, output.getCount());
            ItemStack result = output.copyWithCount(taken);
            if (!simulate) {
                output.shrink(taken);
                if (output.isEmpty()) {
                    output = ItemStack.EMPTY;
                }
                setChanged();
            }
            return result;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && DecodingRegistry.find(stack) != null;
        }
    }

    /** Receives only, on every side. */
    private final class Energy implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int limit = ArchiveConfig.safe(ArchiveConfig.DECODER_MAX_RECEIVE, ArchiveConfig.DEFAULT_DECODER_RECEIVE);
            int accepted = Math.min(Math.min(Math.max(maxReceive, 0), limit), Math.max(capacity() - energy, 0));
            if (accepted > 0 && !simulate) {
                energy += accepted;
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return Math.min(energy, capacity());
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return energy < capacity();
        }
    }
}
