package dev.gyromancy.block;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Ring.Reading;
import dev.gyromancy.item.ColoredAmethyst;
import dev.gyromancy.spell.CastHandler;
import dev.gyromancy.world.Flows;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Casts one spell for each full turn of the wheel behind it.
 * It drinks from currents nearby, or from amethyst shards, and keeps what its spells collect in the containers beside it.
 */
public class ReaderBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    public static final int REACH = 3;
    private static final int MAX_CHARGE = 4000, PER_SHARD = 100, SYNC_EVERY = 10;

    private int charge, next;
    /** Part of a turn done since the last spell. */
    private float turned;
    private boolean starved;

    /** Lets funnels and chutes bring shards. */
    public final IItemHandler input = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int used = feed(stack, simulate);
            return used == 0 ? stack : stack.copyWithCount(stack.getCount() - used);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.AMETHYST_SHARD) || stack.getItem() instanceof ColoredAmethyst;
        }
    };

    /** Pipes can bring liquid amethyst: one millibucket is one charge. */
    public final IFluidHandler tank = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return MAX_CHARGE;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(Stuff.LIQUID_AMETHYST.get());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int taken = isFluidValid(0, resource) ? Math.min(resource.getAmount(), MAX_CHARGE - charge) : 0;
            if (taken > 0 && action.execute()) {
                charge += taken;
                changed();
            }
            return taken;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int amount, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    public ReaderBlockEntity(BlockPos pos, BlockState state) {
        super(Gyromancy.READER_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------ the wheel behind

    /** True for a hub whose wheel turns past a reader that sits in this direction. */
    static boolean isHub(BlockGetter level, BlockPos pos, Direction towards) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SpellHubBlock && state.getValue(SpellHubBlock.AXIS) != towards.getAxis();
    }

    public SpellHubBlockEntity hub() {
        Direction back = getBlockState().getValue(ReaderBlock.FACING).getOpposite();
        for (int far = 1; far <= REACH; far++)
            if (isHub(level, worldPosition.relative(back, far), back) && level.getBlockEntity(worldPosition.relative(back, far)) instanceof SpellHubBlockEntity hub)
                return hub;
        return null;
    }

    public float share() {
        return charge / (float) MAX_CHARGE;
    }

    // ------------------------------------------------------------------ charge

    /** Returns how many shards were taken. */
    int feed(ItemStack stack, boolean simulate) {
        int worth = stack.is(Items.AMETHYST_SHARD) ? PER_SHARD : stack.getItem() instanceof ColoredAmethyst ? PER_SHARD * 3 : 0;
        if (worth == 0)
            return 0;
        int used = Math.min(stack.getCount(), (MAX_CHARGE - charge) / worth);
        if (used > 0 && !simulate) {
            charge += used * worth;
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.8F + share());
            changed();
        }
        return used;
    }

    void serverTick() {
        ServerLevel server = (ServerLevel) level;
        long time = server.getGameTime() + worldPosition.hashCode();
        if (time % 20 == 0 && charge < MAX_CHARGE) {
            float flow = Flows.drink(server, worldPosition);
            if (flow > 0) {
                charge = Math.min(MAX_CHARGE, charge + Math.round(20 * flow));
                changed();
            }
        }
        if (time % 5 == 0)
            empty();
        SpellHubBlockEntity hub = hub();
        if (hub == null || hub.getSpeed() == 0 || hub.runes().isEmpty() || server.hasNeighborSignal(worldPosition)) {
            turned = 0;
            return;
        }
        // Turns per minute to turns per tick. The ancients read each turn twice.
        turned += Math.abs(hub.getSpeed()) / 1200F * (hub.size() == SpellHubBlock.Size.ANCIENT ? 2 : 1);
        if (turned < 1)
            return;
        turned -= 1;
        cast(server, hub);
    }

    private void cast(ServerLevel server, SpellHubBlockEntity hub) {
        ServerPlayer hand = hand(server);
        List<Glyph> ring = hub.inOrder();
        Reading reading = hub.reading();
        if (!reading.works()) {
            CastHandler.wheelFails(hand, ring, hub.sunwise(), reading);
            return;
        }
        next %= reading.turns().size();
        int cost = CastHandler.cost(reading.turns().get(next));
        if (charge < cost) {
            if (!starved)
                level.playSound(null, worldPosition, Gyromancy.FIZZLE_SOUND.get(), SoundSource.BLOCKS, 0.5F, 0.8F);
            starved = true;
            return;
        }
        starved = false;
        charge -= cost;
        if (ring.contains(Glyph.APPLY) || ring.contains(Glyph.GENERATE))
            borrow(hand);
        CastHandler.wheelCasts(hand, ring, hub.sunwise(), reading.turns().get(next));
        next = (next + 1) % reading.turns().size();
        changed();
    }

    /** The invisible hand that casts: it stands in front of the reader and looks where the reader points. */
    private ServerPlayer hand(ServerLevel server) {
        Direction facing = getBlockState().getValue(ReaderBlock.FACING);
        ServerPlayer hand = FakePlayerFactory.get(server, new GameProfile(
                UUID.nameUUIDFromBytes(("gyromancy reader " + worldPosition.asLong()).getBytes(StandardCharsets.UTF_8)), "[Gyromancy]"));
        hand.setGameMode(GameType.SURVIVAL);
        Vec3 eye = worldPosition.getCenter().add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.55));
        float yaw = facing.getAxis().isHorizontal() ? facing.toYRot() : 0, pitch = facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0;
        hand.moveTo(eye.x, eye.y - hand.getEyeHeight(), eye.z, yaw, pitch);
        hand.setYHeadRot(yaw);
        return hand;
    }

    // ------------------------------------------------------------------ the containers beside it

    private IItemHandler container(Direction side) {
        if (side == getBlockState().getValue(ReaderBlock.FACING))
            return null;
        return level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.relative(side), side.getOpposite());
    }

    /** Apply and Generate use something: it comes from a container beside the reader. */
    private void borrow(ServerPlayer hand) {
        if (!hand.getOffhandItem().isEmpty())
            return;
        for (Direction d : Direction.values()) {
            IItemHandler box = container(d);
            for (int i = 0; box != null && i < box.getSlots(); i++) {
                ItemStack taken = box.extractItem(i, 16, false);
                if (!taken.isEmpty()) {
                    hand.setItemInHand(InteractionHand.OFF_HAND, taken);
                    return;
                }
            }
        }
    }

    /** Puts away everything the spells brought back. What doesn't fit falls in front. */
    void empty() {
        if (!(level instanceof ServerLevel server))
            return;
        Inventory inventory = hand(server).getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.removeItemNoUpdate(i);
            for (Direction d : Direction.values()) {
                IItemHandler box = stack.isEmpty() ? null : container(d);
                if (box != null)
                    stack = ItemHandlerHelper.insertItemStacked(box, stack, false);
            }
            if (!stack.isEmpty())
                Block.popResource(level, worldPosition.relative(getBlockState().getValue(ReaderBlock.FACING)), stack);
        }
    }

    // ------------------------------------------------------------------ goggles, saving

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.gyromancy.reader")).withStyle(ChatFormatting.WHITE));
        tooltip.add(Component.literal("    ").append(Component.translatable("item.gyromancy.wand.charge", charge, MAX_CHARGE)).withStyle(ChatFormatting.LIGHT_PURPLE));
        SpellHubBlockEntity hub = hub();
        if (hub == null)
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.wheel.no_hub")).withStyle(ChatFormatting.RED));
        else if (hub.getSpeed() != 0)
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.wheel.rhythm", Math.round(Math.abs(hub.getSpeed())))).withStyle(ChatFormatting.GRAY));
        return true;
    }

    private void changed() {
        setChanged();
        if (level.getGameTime() % SYNC_EVERY == 0 || share() > 0.99F || charge < PER_SHARD)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("charge", charge);
        tag.putInt("next", next);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = tag.getInt("charge");
        next = tag.getInt("next");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
