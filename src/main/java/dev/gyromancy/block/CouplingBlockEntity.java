package dev.gyromancy.block;

import dev.gyromancy.world.Current;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import dev.gyromancy.Stuff;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.world.Braid;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A bloom: a flower of metal and amethyst that opens beside a current and turns it into rotation.
 * Each one is its own source of rotation, so distant networks never touch each other.
 * It gives all the stress that the line has, however many couplings stand along it.
 */
public class CouplingBlockEntity extends GeneratingKineticBlockEntity {
    private static final double REACH = 5;
    /** Stress units per RPM that a pouring coupling asks from its shaft. A little is always lost on the way. */
    private static final float POURED = 32, KEPT = 0.9F;

    public Braid braid = Braid.NONE;
    /** The only current it drinks, when somebody gave it a colored amethyst. */
    @Nullable
    public Current tint;
    /** How much of the line reaches it, from 0 to 1, and where the line is. The flower shows both. */
    private float pull;
    @Nullable
    private Vec3 source;
    /** How far the flower is open now and a tick ago, and where it leans. Kept by the client. */
    public float open = -1, openBefore = -1;
    public Vec3 lean = Vec3.ZERO, leanBefore = Vec3.ZERO;
    private float made, capacity;
    private long line;

    public CouplingBlockEntity(BlockPos pos, BlockState state) {
        super(Stuff.COUPLING_ENTITY.get(), pos, state);
        setLazyTickRate(20);
    }

    public boolean sending() {
        return getBlockState().getValue(CouplingBlock.SENDING);
    }

    private boolean copper() {
        return getBlockState().getBlock() instanceof CouplingBlock c && c.copper;
    }

    @Override
    public float getGeneratedSpeed() {
        return sending() ? 0 : convertToDirection(made, getBlockState().getValue(CouplingBlock.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = sending() ? 0 : capacity;
        return lastCapacityProvided;
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = sending() ? POURED : 0;
        return lastStressApplied;
    }

    /** Lets go of the shaft before the direction changes. */
    void stop() {
        made = 0;
        updateGeneratedRotation();
        detachKinetics();
        removeSource();
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!level.isClientSide)
            listen();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level != null && !level.isClientSide)
            listen();
    }

    /** Looks at the line again. */
    void listen() {
        ServerLevel server = (ServerLevel) level;
        Flow flow = tint == null ? Flows.at(server, worldPosition, REACH) : Flows.only(server, worldPosition, REACH, tint);
        Braid before = braid;
        braid = flow == null ? Braid.NONE : flow.braid();
        if (before.isEmpty() != braid.isEmpty())
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, braid.isEmpty() ? 0.55F : 1.1F + 0.08F * braid.lead().ordinal());
        float felt = flow == null ? 0 : Math.min(1, flow.strength() * 1.5F);
        Vec3 where = flow == null ? null : flow.point();
        boolean moved = Math.abs(felt - pull) > 0.04F || (where == null) != (source == null) || where != null && where.distanceToSqr(source) > 0.25;
        if (moved) {
            pull = felt;
            source = where;
        }
        line = flow == null ? 0 : flow.line();
        if (copper() && sending() && flow != null)
            Flows.senders(level).add(this);
        else
            Flows.senders(level).remove(this);
        if (sending()) {
            if (getSpeed() == 0)
                attachKinetics();
            if (moved || !before.equals(braid))
                sendData();
            return;
        }
        float speed = flow == null ? 0 : flow.rpm(), room = flow == null ? 0 : flow.capacity();
        if (copper() && flow != null) {
            float poured = 0;
            int pouring = 0;
            for (CouplingBlockEntity c : List.copyOf(Flows.senders(level)))
                if (c.line == line && !c.isRemoved() && c.getSpeed() != 0 && !c.isOverStressed()) {
                    float s = convertToDirection(c.getSpeed(), c.getBlockState().getValue(CouplingBlock.FACING));
                    pouring++;
                    if (Math.abs(s) > Math.abs(poured))
                        poured = s;
                }
            if (pouring > 0) {
                speed = poured;
                room = POURED * KEPT * pouring;
            }
        }
        if (speed == made && Math.abs(room - capacity) < 0.05F && before.equals(braid)) {
            if (moved)
                sendData();
            return;
        }
        made = speed;
        capacity = room;
        updateGeneratedRotation();
        sendData();
    }

    @Override
    public void remove() {
        super.remove();
        Flows.senders(level).remove(this);
    }

    /** Gives it a colored amethyst, or takes it back. Returns the one it had. */
    @Nullable
    Current tint(@Nullable Current kind) {
        Current had = tint;
        tint = kind;
        listen();
        notifyUpdate();
        return had;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (tint != null)
            net.minecraft.world.level.block.Block.popResource(level, worldPosition, new net.minecraft.world.item.ItemStack(Stuff.COLORED.get(tint).get()));
    }

    /** For Ponder scenes, where no real line runs. */
    public void pretend(Braid held, @Nullable Vec3 from) {
        braid = held;
        pull = 1;
        source = from;
    }

    /** Where the line passes that it drinks from. */
    @Nullable
    public Vec3 source() {
        return source;
    }

    /** Opens and closes, slowly, and turns to the line. */
    private void move() {
        float goal = braid.isEmpty() ? 0 : sending() ? getSpeed() == 0 ? 0.4F : 1 : 0.35F + 0.65F * pull;
        if (isOverStressed())
            goal *= 0.5F;
        if (open < 0)
            open = goal;
        openBefore = open;
        open += net.minecraft.util.Mth.clamp((goal - open) * 0.09F, -0.035F, 0.035F);
        Vec3 want = source == null || braid.isEmpty() ? Vec3.ZERO : source.subtract(worldPosition.getCenter());
        want = want.lengthSqr() < 0.4 ? Vec3.ZERO : want.normalize();
        leanBefore = lean;
        lean = lean.lerp(want, 0.06);
    }

    @Override
    protected net.minecraft.world.phys.AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(REACH);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide)
            move();
        if (!level.isClientSide || braid.isEmpty() || level.random.nextInt(5) != 0 || getSpeed() == 0)
            return;
        Vec3 back = Vec3.atLowerCornerOf(getBlockState().getValue(CouplingBlock.FACING).getOpposite().getNormal());
        Vec3 at = worldPosition.getCenter().add(back.scale(0.5)).offsetRandom(level.random, 0.9F), to = worldPosition.getCenter().add(back.scale(0.45)).subtract(at).scale(0.06);
        int tone = braid.color(level.random.nextInt(6));
        if (sending())
            level.addParticle(new GlowOptions(GlowOptions.Look.MOTE, tone, 0.06F, 18), at.x + to.x * 16, at.y + to.y * 16, at.z + to.z * 16, -to.x, -to.y, -to.z);
        else
            level.addParticle(new GlowOptions(GlowOptions.Look.MOTE, tone, 0.06F, 18), at.x, at.y, at.z, to.x, to.y, to.z);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ").append(braid.isEmpty() ? Component.translatable("gyromancy.goggles.no_line").withStyle(ChatFormatting.RED) : braid.title()));
        if (tint != null)
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.bloom.only", tint.title())).withStyle(ChatFormatting.GRAY));
        if (copper())
            tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.coupling." + (sending() ? "pours" : "takes"))).withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("made", made);
        tag.putFloat("room", capacity);
        tag.putInt("braid", braid.bits());
        tag.putFloat("pull", pull);
        if (tint != null)
            tag.putString("tint", tint.getSerializedName());
        if (source != null) {
            tag.putDouble("source_x", source.x);
            tag.putDouble("source_y", source.y);
            tag.putDouble("source_z", source.z);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        made = tag.getFloat("made");
        capacity = tag.getFloat("room");
        braid = new Braid(tag.getInt("braid"));
        pull = tag.getFloat("pull");
        tint = Current.byName(tag.getString("tint"));
        source = tag.contains("source_x") ? new Vec3(tag.getDouble("source_x"), tag.getDouble("source_y"), tag.getDouble("source_z")) : null;
    }
}
