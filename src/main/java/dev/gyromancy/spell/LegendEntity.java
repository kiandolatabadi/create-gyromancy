package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A Legend while it lasts. The server plays it in {@link Legends}; everyone around sees it, and finds it by its age. */
public class LegendEntity extends SpellEntity {
    private static final EntityDataAccessor<Integer> LEGEND = SynchedEntityData.defineId(LegendEntity.class, EntityDataSerializers.INT);
    /** The creature it is about, or -1. */
    private static final EntityDataAccessor<Integer> SUBJECT = SynchedEntityData.defineId(LegendEntity.class, EntityDataSerializers.INT);

    // What the server keeps while it plays.
    Source src;
    Strike k;
    Scars.Scar scar;
    List<Targets.Spot> work = List.of();
    int done;
    Vec3 last, way = Vec3.ZERO;
    final List<Entity> prey = new ArrayList<>();
    final Map<BlockPos, Integer> ground = new HashMap<>();
    final Map<Entity, Integer> rest = new HashMap<>();
    List<Timeline.Trip> trips = List.of();
    List<Runnable> undoing = List.of();

    net.minecraft.util.RandomSource random() {
        return random;
    }

    /** Free room for whoever draws it. */
    public Object drawing;

    public LegendEntity(EntityType<? extends LegendEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static LegendEntity open(Source src, Shot shot, Legend legend, Vec3 at, float size, int life, @Nullable Entity subject) {
        LegendEntity e = new LegendEntity(Gyromancy.LEGEND_ENTITY.get(), src.level());
        e.src = src;
        e.k = Strike.context(src, shot, at, src.dir(), size, Strike.Reach.PRECISE);
        e.scar = Scars.open(src.level(), at);
        e.setOwner(src.caster());
        e.setPos(at);
        e.last = at;
        e.look(Glyph.TOUCH, legend.glyphs, size, life, src.sunwise());
        e.entityData.set(LEGEND, legend.ordinal());
        e.entityData.set(SUBJECT, subject == null ? -1 : subject.getId());
        src.level().addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEGEND, 0).define(SUBJECT, -1);
    }

    public Legend legend() {
        return Legend.values()[Math.clamp(entityData.get(LEGEND), 0, Legend.values().length - 1)];
    }

    @Nullable
    public Entity subject() {
        return entityData.get(SUBJECT) < 0 ? null : level().getEntity(entityData.get(SUBJECT));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide)
            return;
        boolean[] fine = {false};
        Later.safely(() -> {
            if (src == null || src.isGone())
                discard();
            else
                Legends.play(this);
            fine[0] = true;
        });
        if (!fine[0] || tickCount >= life())
            discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && k != null && !isRemoved())
            Later.safely(() -> Legends.end(this));
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 400 * 400;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }
}
