package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** What bolts and zones share: a look that the client can draw. They are never saved. */
public abstract class SpellEntity extends Projectile {
    private static final EntityDataAccessor<String> GLYPHS = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SUNWISE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> ORBS = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);

    private List<Glyph> glyphs;

    protected SpellEntity(EntityType<? extends SpellEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(GLYPHS, "").define(SHAPE, Glyph.BOLT.ordinal()).define(LIFE, 40).define(SIZE, 1F).define(SUNWISE, true).define(ORBS, 3);
    }

    protected void look(Glyph shape, List<Glyph> effects, float size, int life, boolean sunwise) {
        StringBuilder text = new StringBuilder();
        effects.stream().limit(12).forEach(g -> text.append((char) ('0' + g.ordinal())));
        entityData.set(GLYPHS, text.toString());
        entityData.set(SHAPE, shape.ordinal());
        entityData.set(SIZE, size);
        entityData.set(LIFE, life);
        entityData.set(SUNWISE, sunwise);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GLYPHS.equals(key))
            glyphs = null;
    }

    public List<Glyph> glyphs() {
        if (glyphs == null)
            glyphs = entityData.get(GLYPHS).chars().mapToObj(c -> Glyph.values()[Math.clamp(c - '0', 0, Glyph.values().length - 1)]).toList();
        return glyphs;
    }

    public Glyph shape() {
        return Glyph.values()[Math.clamp(entityData.get(SHAPE), 0, Glyph.values().length - 1)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    /** Lights left in an Orbit. */
    public int orbs() {
        return entityData.get(ORBS) % 100;
    }

    protected void orbs(int n) {
        entityData.set(ORBS, entityData.get(ORBS) / 100 * 100 + Math.max(0, n));
    }

    /** How fast they turn. It shares a number with their count. */
    public float spin() {
        return (float) Math.pow(1.6, entityData.get(ORBS) / 100);
    }

    protected void spin(int faster) {
        entityData.set(ORBS, orbs() + faster * 100);
    }

    public boolean sunwise() {
        return entityData.get(SUNWISE);
    }

    public int color() {
        return Strike.color(glyphs());
    }

    public int second() {
        return Strike.second(glyphs());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 144 * 144;
    }

    protected static void sparkleAt(Entity e, int color, int count) {
        if (e.level() instanceof net.minecraft.server.level.ServerLevel level)
            level.sendParticles(new dev.gyromancy.net.GlowOptions(dev.gyromancy.net.GlowOptions.Look.SPARK, color, 0.14F, 18),
                    e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), count, 0.1, 0.1, 0.1, 0.12);
    }
}
