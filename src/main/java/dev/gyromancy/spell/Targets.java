package dev.gyromancy.spell;

import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Spell.Shot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/** Who and what a spell may touch, and where it aims. */
public final class Targets {
    /** A block and the side it was reached from. */
    public record Spot(BlockPos pos, Direction face) {}

    /** Where a spell is pointed at: a creature, a block, or just a point. */
    public record Aim(Vec3 point, @Nullable Entity entity, @Nullable Spot block) {}

    // ------------------------------------------------------------------ who is who

    public static boolean isEnemy(LivingEntity caster, Entity e) {
        if (e == caster || !(e instanceof LivingEntity) || owns(caster, e))
            return false;
        return e instanceof Enemy || e instanceof Mob mob && mob.getTarget() == caster;
    }

    public static boolean isAlly(LivingEntity caster, Entity e) {
        return e == caster || e instanceof Player || owns(caster, e) || e instanceof AbstractVillager
                || e instanceof AbstractGolem && !(e instanceof Enemy) || e.isAlliedTo(caster);
    }

    public static boolean owns(LivingEntity caster, Entity e) {
        return e instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID());
    }

    /** Whether the filter of a spell allows this creature or item. Without one, everything is allowed. */
    public static boolean allows(Source src, Shot s, Entity e) {
        return s.filter() == null || switch (s.filter()) {
            case ENEMIES -> isEnemy(src.caster(), e);
            case ALLIES -> isAlly(src.caster(), e);
            case ITEMS -> e instanceof ItemEntity;
            default -> false;
        };
    }

    public static boolean allows(Source src, Shot s, BlockPos pos) {
        return s.filter() == null || fits(s, src.level().getBlockState(pos));
    }

    private static boolean fits(Shot s, BlockState state) {
        return s.filter() == Glyph.CROPS ? isCrop(state) && (!harvests(s) || isRipe(state)) : s.filter() == Glyph.ORES && state.is(Tags.Blocks.ORES);
    }

    private static boolean harvests(Shot s) {
        return s.effects().contains(Glyph.BREAK) || s.effects().contains(Glyph.YIELD);
    }

    public static boolean isCrop(BlockState state) {
        Block b = state.getBlock();
        return b instanceof CropBlock || b instanceof NetherWartBlock || b instanceof CocoaBlock || b instanceof SweetBerryBushBlock
                || b instanceof StemBlock || b == Blocks.MELON || b == Blocks.PUMPKIN;
    }

    public static boolean isRipe(BlockState state) {
        return switch (state.getBlock()) {
            case CropBlock crop -> crop.isMaxAge(state);
            case NetherWartBlock wart -> state.getValue(NetherWartBlock.AGE) >= 3;
            case CocoaBlock cocoa -> state.getValue(CocoaBlock.AGE) >= 2;
            case SweetBerryBushBlock bush -> state.getValue(SweetBerryBushBlock.AGE) >= 3;
            default -> state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN);
        };
    }

    // ------------------------------------------------------------------ finding things

    public static List<Entity> around(Source src, Vec3 center, double radius) {
        return src.level().getEntities((Entity) null, new AABB(center, center).inflate(radius), e -> e.isAlive() && !e.isSpectator()
                && (e instanceof LivingEntity || e instanceof ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb
                    || e instanceof net.minecraft.world.entity.projectile.Projectile)
                && e.getBoundingBox().distanceToSqr(center) <= radius * radius);
    }

    /**
     * The closest thing this spell is about: a crop, an ore, an item, a friend or a foe if it says so.
     * Without a filter, what hurts looks for whoever isn't a friend, and what helps looks for a friend.
     */
    @Nullable
    public static Aim closest(Source src, Shot s, double radius) {
        Vec3 from = src.heart();
        if (s.filter() == Glyph.CROPS || s.filter() == Glyph.ORES) {
            int r = (int) Math.min(radius, 10);
            BlockPos center = BlockPos.containing(from), best = null;
            for (BlockPos p : BlockPos.withinManhattan(center, r, 5, r))
                if (fits(s, src.level().getBlockState(p))) {
                    best = p.immutable();
                    break;
                }
            return best == null ? null : new Aim(best.getCenter(), null, new Spot(best, Direction.UP));
        }
        boolean hurts = s.effects().isEmpty() || s.effects().stream().anyMatch(Effects::hurts), helps = !hurts && s.effects().stream().anyMatch(Effects::helps);
        return around(src, from, radius).stream().filter(e -> e != src.self() && e != src.caster() && (s.filter() != null ? allows(src, s, e)
                        : e instanceof LivingEntity && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && (!hurts || !isAlly(src.caster(), e)) && (!helps || isAlly(src.caster(), e))))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).map(e -> new Aim(e.getBoundingBox().getCenter(), e, null)).orElse(null);
    }

    /** First thing on a straight line. */
    public static Aim ray(Source src, Vec3 from, Vec3 dir, double range) {
        return ray(src, from, dir, range, false);
    }

    /** How far a line of sight goes before it leaves the land that is loaded. */
    static double loaded(Source src, Vec3 from, Vec3 dir, double range) {
        double far = 8;
        while (far < range && src.level().hasChunkAt(BlockPos.containing(from.add(dir.scale(Math.min(range, far + 8))))))
            far += 8;
        return Math.min(far, range);
    }

    /** @param surface looks for ground to stand on: through grass and flowers, but not through water */
    static Aim ray(Source src, Vec3 from, Vec3 dir, double wanted, boolean surface) {
        double range = loaded(src, from, dir, wanted);
        ServerRay ray = trace(src, from, dir, range, surface);
        if (ray.entity != null)
            return new Aim(ray.entity.getLocation(), ray.entity.getEntity(), null);
        if (ray.block.getType() != HitResult.Type.MISS)
            return new Aim(ray.block.getLocation(), null, new Spot(ray.block.getBlockPos(), ray.block.getDirection()));
        return new Aim(from.add(dir.scale(range)), null, null);
    }

    private record ServerRay(BlockHitResult block, @Nullable EntityHitResult entity) {}

    private static ServerRay trace(Source src, Vec3 from, Vec3 dir, double range, boolean surface) {
        Vec3 to = from.add(dir.scale(range));
        BlockHitResult block = src.level().clip(new ClipContext(from, to, surface ? ClipContext.Block.COLLIDER : ClipContext.Block.OUTLINE,
                surface && src.level().getFluidState(BlockPos.containing(from)).isEmpty() ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, src.caster()));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        Entity eyes = src.self() != null ? src.self() : src.caster();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(src.level(), eyes, from, end,
                new AABB(from, end).inflate(1), e -> e != eyes && e.isPickable() && !e.isSpectator() && !(e instanceof SpellEntity), 0.25F);
        return new ServerRay(block, entity);
    }

    /** Every block in a ball, from the centre outwards. */
    public static List<Spot> ball(Vec3 center, float radius) {
        BlockPos c = BlockPos.containing(center);
        int r = (int) Math.ceil(radius);
        List<Spot> list = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r)))
            if (p.getCenter().distanceToSqr(center) <= radius * radius)
                list.add(new Spot(p.immutable(), Direction.UP));
        list.sort(Comparator.comparingDouble(s -> s.pos().distSqr(c)));
        return list;
    }

    /** A flat disc on a surface: each block of the surface, and the one standing on it. */
    public static List<Spot> disc(Spot middle, float radius) {
        int r = (int) Math.ceil(radius);
        List<Spot> list = new ArrayList<>();
        Direction.Axis axis = middle.face().getAxis();
        for (BlockPos p : BlockPos.betweenClosed(middle.pos().offset(-r, -r, -r), middle.pos().offset(r, r, r)))
            if (p.get(axis) == middle.pos().get(axis) && p.distSqr(middle.pos()) <= radius * radius + 0.3)
                list.add(new Spot(p.immutable(), middle.face()));
        list.sort(Comparator.comparingDouble(s -> s.pos().distSqr(middle.pos())));
        return list;
    }

    private Targets() {}
}
