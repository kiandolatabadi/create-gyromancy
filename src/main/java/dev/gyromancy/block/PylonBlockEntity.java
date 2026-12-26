package dev.gyromancy.block;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.gyromancy.Stuff;
import dev.gyromancy.block.PylonBlock.Size;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import dev.gyromancy.world.Land;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Holds the current it caught or received. It keeps flowing when the pylon before it is in an unloaded place. */
public class PylonBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    private static final double CATCH = 6;

    /** Where this pylon gets its current from. Without any, it catches the line that runs past. */
    private final List<GlobalPos> before = new ArrayList<>();
    public Braid braid = Braid.NONE;
    public float rpm, stress;
    private long line;

    public PylonBlockEntity(BlockPos pos, BlockState state) {
        super(Stuff.PYLON_ENTITY.get(), pos, state);
    }

    public Size size() {
        return ((PylonBlock) getBlockState().getBlock()).size;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide)
            Flows.pylons(level).add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide)
            Flows.pylons(level).remove(this);
    }

    /** The jewel floats here. */
    public Vec3 heart() {
        return worldPosition.getCenter().add(0, 0.85, 0);
    }

    /** Places in this dimension that feed this pylon. */
    public List<BlockPos> feeders() {
        return before.stream().filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos).toList();
    }

    /** For tests: this pylon always holds this current. */
    public void hold(Current kind) {
        fixed = true;
        pretend(kind);
        sync();
    }

    private boolean fixed;

    /** For Ponder scenes, where no real line runs. */
    public void pretend(Current kind, BlockPos... from) {
        braid = Braid.of(kind);
        rpm = kind.rpm;
        stress = kind.stress;
        warm();
        before.clear();
        for (BlockPos p : from)
            before.add(GlobalPos.of(level.dimension(), p));
    }

    // ------------------------------------------------------------------ links

    public String link(MinecraftServer server, GlobalPos from) {
        ServerLevel there = server.getLevel(from.dimension());
        if (there == null || !(there.getBlockEntity(from.pos()) instanceof PylonBlockEntity other))
            return "gone";
        boolean far = from.dimension() != level.dimension();
        if (far && (size() != Size.PORTAL || other.size() != Size.PORTAL))
            return "needs_portal";
        if (!far && !from.pos().closerThan(worldPosition, other.size() == Size.PORTAL ? Size.BRASS.range : other.size().range))
            return "too_far";
        if (other.isFedBy(server, GlobalPos.of(level.dimension(), worldPosition), 0))
            return "loop";
        if (before.contains(from))
            return "linked";
        while (before.size() >= size().lines)
            before.removeFirst();
        before.add(from);
        refresh();
        sync();
        return "linked";
    }

    private boolean isFedBy(MinecraftServer server, GlobalPos who, int depth) {
        if (GlobalPos.of(level.dimension(), worldPosition).equals(who) || depth > 64)
            return true;
        for (GlobalPos g : before) {
            ServerLevel l = server.getLevel(g.dimension());
            if (l != null && l.isLoaded(g.pos()) && l.getBlockEntity(g.pos()) instanceof PylonBlockEntity p && p.isFedBy(server, who, depth + 1))
                return true;
        }
        return false;
    }

    void unlink() {
        before.clear();
        refresh();
        sync();
    }

    // ------------------------------------------------------------------ the current

    void tick() {
        if (level.isClientSide) {
            motes();
            return;
        }
        if ((level.getGameTime() + worldPosition.hashCode()) % 20 == 0)
            refresh();
        if (!braid.isEmpty() && (level.getGameTime() + worldPosition.hashCode()) % Land.EVERY == 0)
            Land.touch((ServerLevel) level, worldPosition, braid);
    }

    private void refresh() {
        if (fixed)
            return;
        ServerLevel server = (ServerLevel) level;
        List<Flow> flows = new ArrayList<>();
        boolean waiting = false;
        for (GlobalPos g : List.copyOf(before)) {
            ServerLevel there = server.getServer().getLevel(g.dimension());
            if (there == null || !there.isLoaded(g.pos())) {
                waiting = true;
                continue;
            }
            if (!(there.getBlockEntity(g.pos()) instanceof PylonBlockEntity p)) {
                before.remove(g);
                sync();
            } else if (!p.braid.isEmpty())
                flows.add(new Flow(p.braid, 1, p.rpm, p.stress, p.line, p.heart(), Vec3.ZERO, true));
        }
        if (waiting && !braid.isEmpty())
            return;
        // A pylon with room for another current also catches what runs past, so a wild line and a brought one can meet in it.
        int most = size().lines;
        Flow sum = null;
        for (Flow f : flows)
            sum = sum == null ? f : sum.with(f);
        if (before.isEmpty() || most > 1)
            for (Flow f : Flows.natural(server, worldPosition, CATCH))
                if (sum == null)
                    sum = new Flow(f.braid(), 1, f.rpm(), f.stress() / Math.min(1, f.strength() * 1.5F), f.line(), f.point(), f.along(), true);
                else if (sum.braid().size() < most && (f.braid().bits() & ~sum.braid().bits()) != 0)
                    sum = sum.with(new Flow(f.braid(), 1, f.rpm(), f.stress() / Math.min(1, f.strength() * 1.5F), f.line(), f.point(), f.along(), true));
        Braid now = sum == null ? Braid.NONE : sum.braid().limit(most);
        if (!now.equals(braid) || sum != null && (sum.rpm() != rpm || Math.abs(sum.stress() - stress) > 0.5F || line != sum.line())) {
            braid = now;
            rpm = sum == null ? 0 : sum.rpm();
            stress = sum == null ? 0 : sum.stress();
            line = sum == null ? 0 : sum.line();
            warm();
            sync();
        }
    }

    // ------------------------------------------------------------------ heat

    /** Ember heats, Steam superheats. */
    private HeatLevel heat() {
        return braid.has(Current.STEAM) || braid.has(Current.UNISON) ? HeatLevel.SEETHING : braid.has(Current.EMBER) ? HeatLevel.KINDLED : HeatLevel.NONE;
    }

    private void warm() {
        if (level != null && getBlockState().hasProperty(BlazeBurnerBlock.HEAT_LEVEL) && getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL) != heat())
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat()));
    }

    /** The heat that pylons give to basins and boilers a few blocks around them. */
    public static HeatLevel heatNear(Level level, BlockPos pos) {
        HeatLevel best = HeatLevel.NONE;
        if (level == null)
            return best;
        for (PylonBlockEntity p : Flows.pylons(level))
            if (!p.isRemoved() && p.worldPosition.closerThan(pos, Land.WARM + 0.9) && p.heat().isAtLeast(best))
                best = p.heat();
        return best;
    }

    public void collect(BlockPos pos, double reach, List<Flow> found) {
        if (braid.isEmpty())
            return;
        Vec3 heart = heart();
        Flows.segment(braid, rpm, stress, line, heart, heart, pos, reach, true, found);
        for (BlockPos from : feeders())
            Flows.segment(braid, rpm, stress, line, from.getCenter().add(0, 0.85, 0), heart, pos, reach, true, found);
    }

    public void view(Vec3 eye, double range, Flows.Seen out) {
        if (braid.isEmpty())
            return;
        for (BlockPos from : feeders())
            if (from.getCenter().closerThan(eye, range * 3) || heart().closerThan(eye, range * 3))
                out.line(new Flow(braid, 1, rpm, stress, line, heart(), Vec3.ZERO, true), 0, List.of(from.getCenter().add(0, 0.85, 0), heart()));
    }

    private void motes() {
        if (braid.isEmpty() || level.random.nextInt(4) != 0)
            return;
        Vec3 h = heart().offsetRandom(level.random, 0.7F);
        level.addParticle(new GlowOptions(level.random.nextInt(3) == 0 ? braid.lead().look : GlowOptions.Look.MOTE, braid.color(level.random.nextInt(6)), 0.07F, 26), h.x, h.y, h.z, 0, 0.012, 0);
    }

    // ------------------------------------------------------------------ goggles, saving

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()).withStyle(ChatFormatting.WHITE));
        if (braid.isEmpty())
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.goggles.no_line")).withStyle(ChatFormatting.GRAY));
        else {
            tooltip.add(Component.literal("    ").append(braid.title()));
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.goggles.line", Math.round(Math.abs(rpm)), Math.round(stress)))
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("    ").append(Component.translatable(before.isEmpty() ? "gyromancy.pylon.how" : "gyromancy.pylon.fed", before.size()))
                .withStyle(ChatFormatting.DARK_GRAY));
        return true;
    }

    private void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (GlobalPos g : before)
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, g).result().ifPresent(list::add);
        tag.put("before", list);
        if (!braid.isEmpty()) {
            tag.putInt("braid", braid.bits());
            tag.putFloat("rpm", rpm);
            tag.putFloat("stress", stress);
            tag.putLong("line", line);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        before.clear();
        for (Tag t : tag.getList("before", Tag.TAG_COMPOUND))
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, t).result().filter(Objects::nonNull).ifPresent(before::add);
        braid = new Braid(tag.getInt("braid"));
        rpm = tag.getFloat("rpm");
        stress = tag.getFloat("stress");
        line = tag.getLong("line");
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
