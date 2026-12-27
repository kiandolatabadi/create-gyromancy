package dev.gyromancy.spell;

import dev.gyromancy.glyph.Journal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The last ten seconds, for Rewind. Nothing is saved: only where creatures were, who died, and which blocks were broken, placed or blown up,
 * and only within 32 blocks of someone who knows the Legend.
 */
public final class Timeline {
    static final int SECONDS = 10, BEAT = 5, SPAN = SECONDS * 20, REACH = 32;
    private static final int MOST = 6000;
    static final String BARE = "gyromancy_rewound";

    /** Where a creature was, and how it felt. */
    record Moment(long time, Vec3 at, float yaw, float pitch, float health, int food) {}

    private record Change(long time, BlockPos pos, BlockState was, boolean byPlayer) {}

    private record Gone(long time, CompoundTag body, Vec3 at) {}

    private static final class Past {
        final Map<UUID, Deque<Moment>> paths = new HashMap<>();
        final Deque<Change> changes = new ArrayDeque<>();
        final Deque<Gone> gone = new ArrayDeque<>();
    }

    private static final Map<ServerLevel, Past> PASTS = new WeakHashMap<>();

    static void forget() {
        PASTS.clear();
    }

    private static List<ServerPlayer> watchers(ServerLevel level) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && Journal.knows(p, Legend.REWIND.earned())).toList();
    }

    @Nullable
    private static Past watched(ServerLevel level, BlockPos pos) {
        Past past = PASTS.get(level);
        return past != null && watchers(level).stream().anyMatch(p -> p.blockPosition().closerThan(pos, REACH + 8)) ? past : null;
    }

    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % BEAT != 0)
            return;
        List<ServerPlayer> watchers = watchers(level);
        if (watchers.isEmpty()) {
            PASTS.remove(level);
            return;
        }
        Past past = PASTS.computeIfAbsent(level, l -> new Past());
        long now = level.getGameTime(), old = now - SPAN;
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer p : watchers)
            for (Entity e : level.getEntities((Entity) null, p.getBoundingBox().inflate(REACH), e -> e instanceof LivingEntity && e.isAlive()))
                if (seen.size() < 200 && seen.add(e.getUUID()) && (!(e instanceof Player) || watchers.contains(e)))
                    past.paths.computeIfAbsent(e.getUUID(), u -> new ArrayDeque<>())
                            .addLast(new Moment(now, e.position(), e.getYRot(), e.getXRot(), ((LivingEntity) e).getHealth(), e instanceof Player who ? who.getFoodData().getFoodLevel() : 0));
        past.paths.values().removeIf(path -> {
            while (!path.isEmpty() && path.getFirst().time < old)
                path.removeFirst();
            return path.isEmpty();
        });
        while (!past.changes.isEmpty() && (past.changes.getFirst().time < old || past.changes.size() > MOST))
            past.changes.removeFirst();
        while (!past.gone.isEmpty() && past.gone.getFirst().time < old)
            past.gone.removeFirst();
    }

    // ------------------------------------------------------------------ what happens

    private static void note(ServerLevel level, BlockPos pos, BlockState was, boolean byPlayer) {
        // Chests and machines keep their own time.
        Past past = was.hasBlockEntity() ? null : watched(level, pos);
        if (past != null)
            past.changes.addLast(new Change(level.getGameTime(), pos.immutable(), was, byPlayer));
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level)
            note(level, event.getPos(), event.getState(), true);
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level && !event.getPlacedBlock().hasBlockEntity())
            note(level, event.getPos(), event.getBlockSnapshot().getState(), event.getEntity() instanceof Player);
    }

    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level)
            for (BlockPos p : event.getAffectedBlocks())
                if (!level.getBlockState(p).isAir())
                    note(level, p, level.getBlockState(p), false);
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel level) || m.getPersistentData().getBoolean(Effects.SUMMONED))
            return;
        Past past = watched(level, m.blockPosition());
        if (past == null || !m.shouldBeSaved())
            return;
        CompoundTag body = new CompoundTag();
        body.putString("id", EntityType.getKey(m.getType()).toString());
        past.gone.addLast(new Gone(level.getGameTime(), m.saveWithoutId(body), m.position()));
    }

    // ------------------------------------------------------------------ going back

    /** One creature on its way back. */
    record Trip(Entity who, List<Moment> path) {}

    /** The paths of everyone around, the most recent moment first. Whoever died gets up again first. */
    static List<Trip> trips(LegendEntity e) {
        Past past = PASTS.get(e.src.level());
        if (past == null)
            return List.of();
        ServerLevel level = e.src.level();
        for (Gone g : List.copyOf(past.gone)) {
            if (g.at.distanceTo(e.position()) > REACH)
                continue;
            UUID id = g.body.getUUID("UUID");
            Entity body = level.getEntity(id);
            if (body != null)
                body.discard();
            Deque<Moment> path = past.paths.get(id);
            float health = path == null || path.isEmpty() ? 20 : path.getFirst().health;
            g.body.putFloat("Health", Math.max(1, health));
            g.body.putShort("DeathTime", (short) 0);
            g.body.putShort("HurtTime", (short) 0);
            Later.in(level, body == null ? 0 : 1, () -> EntityType.create(g.body, level).ifPresent(back -> {
                back.getPersistentData().putBoolean(BARE, true);
                back.setDeltaMovement(Vec3.ZERO);
                back.clearFire();
                level.addFreshEntity(back);
            }));
        }
        past.gone.clear();
        List<Trip> trips = new ArrayList<>();
        for (Entity o : level.getEntities((Entity) null, AABB.ofSize(e.position(), REACH * 2, REACH * 2, REACH * 2), o -> o instanceof LivingEntity && (!(o instanceof Player) || o == e.src.caster()))) {
            Deque<Moment> path = past.paths.get(o.getUUID());
            if (path != null && !path.isEmpty())
                trips.add(new Trip(o, List.copyOf(path).reversed()));
        }
        return trips;
    }

    /** Everything that was changed around, the last change first. The list is taken: nothing can be undone twice. */
    static List<Runnable> undo(LegendEntity e) {
        ServerLevel level = e.src.level();
        Past past = PASTS.get(level);
        if (past == null)
            return List.of();
        List<Runnable> jobs = new ArrayList<>();
        for (Change c : List.copyOf(past.changes).reversed())
            if (c.pos.getCenter().distanceTo(e.position()) <= REACH)
                jobs.add(() -> back(e, level, c));
        past.changes.clear();
        return jobs;
    }

    private static void back(LegendEntity e, ServerLevel level, Change c) {
        BlockState now = level.getBlockState(c.pos);
        if (now == c.was || now.hasBlockEntity() || !level.isLoaded(c.pos) || !Effects.mayChange(e.k, c.pos))
            return;
        List<ServerPlayer> near = level.players().stream().filter(p -> p.distanceToSqr(e) < 64 * 64).toList();
        if (!c.was.isAir()) {
            // What was mined goes back into the wall.
            for (ItemStack drop : Block.getDrops(c.was, level, c.pos, null))
                take(level, near, c.pos, drop);
        } else if (c.byPlayer && !now.isAir() && !e.src.caster().hasInfiniteMaterials())
            e.src.caster().getInventory().placeItemBackInInventory(new ItemStack(now.getBlock()));
        level.setBlock(c.pos, c.was, Block.UPDATE_ALL);
    }

    private static void take(ServerLevel level, List<ServerPlayer> near, BlockPos pos, ItemStack drop) {
        int left = drop.getCount();
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(12)))
            if (left > 0 && ItemStack.isSameItem(i.getItem(), drop)) {
                int n = Math.min(left, i.getItem().getCount());
                ItemStack rest = i.getItem().copyWithCount(i.getItem().getCount() - n);
                left -= n;
                if (rest.isEmpty())
                    i.discard();
                else
                    i.setItem(rest);
            }
        for (ServerPlayer p : near)
            for (ItemStack s : p.getInventory().items)
                if (left > 0 && ItemStack.isSameItem(s, drop)) {
                    int n = Math.min(left, s.getCount());
                    s.shrink(n);
                    left -= n;
                }
    }

    private Timeline() {}
}
