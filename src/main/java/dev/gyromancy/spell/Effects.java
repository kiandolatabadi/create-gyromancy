package dev.gyromancy.spell;

import com.google.common.collect.ImmutableMap;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.block.VeiledBlock;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.GlowOptions.Look;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.net.Payloads.Reveal;
import dev.gyromancy.spell.Targets.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** The 36 effects: what each one does once, to a creature, and to a block. */
public final class Effects {
    static final String SAFE_FALL = "gyromancy_safe_fall", SUMMONED = "gyromancy_summoned", GIFT = "gyromancy_gift";

    private static final Map<Block, Block> TRANSFORM = ImmutableMap.<Block, Block>builder()
            .put(Blocks.DIRT, Blocks.GRASS_BLOCK).put(Blocks.GRASS_BLOCK, Blocks.PODZOL).put(Blocks.PODZOL, Blocks.MYCELIUM)
            .put(Blocks.COARSE_DIRT, Blocks.DIRT).put(Blocks.ROOTED_DIRT, Blocks.DIRT).put(Blocks.COBBLESTONE, Blocks.STONE)
            .put(Blocks.STONE, Blocks.SMOOTH_STONE).put(Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE).put(Blocks.GRAVEL, Blocks.COBBLESTONE)
            .put(Blocks.SAND, Blocks.SANDSTONE).put(Blocks.RED_SAND, Blocks.RED_SANDSTONE).put(Blocks.CLAY, Blocks.TERRACOTTA)
            .put(Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS).put(Blocks.NETHERRACK, Blocks.NETHER_BRICKS)
            .put(Blocks.SOUL_SAND, Blocks.SOUL_SOIL).put(Blocks.MUD, Blocks.PACKED_MUD).put(Blocks.PACKED_MUD, Blocks.MUD_BRICKS)
            .put(Blocks.DEAD_BUSH, Blocks.OAK_SAPLING).put(Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK).build();

    private static final Map<Block, Block> REVERT = ImmutableMap.<Block, Block>builder()
            .put(Blocks.GRASS_BLOCK, Blocks.DIRT).put(Blocks.PODZOL, Blocks.DIRT).put(Blocks.MYCELIUM, Blocks.DIRT)
            .put(Blocks.DIRT_PATH, Blocks.DIRT).put(Blocks.FARMLAND, Blocks.DIRT).put(Blocks.STONE, Blocks.COBBLESTONE)
            .put(Blocks.SMOOTH_STONE, Blocks.STONE).put(Blocks.STONE_BRICKS, Blocks.STONE).put(Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICKS)
            .put(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE).put(Blocks.SANDSTONE, Blocks.SAND).put(Blocks.RED_SANDSTONE, Blocks.RED_SAND)
            .put(Blocks.TERRACOTTA, Blocks.CLAY).put(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE).put(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS)
            .put(Blocks.NETHER_BRICKS, Blocks.NETHERRACK).put(Blocks.PACKED_MUD, Blocks.MUD).put(Blocks.MUD_BRICKS, Blocks.PACKED_MUD)
            .put(Blocks.GLASS, Blocks.SAND).put(Blocks.OBSIDIAN, Blocks.MAGMA_BLOCK).build();

    private static final Map<Block, Block> CRUSH = ImmutableMap.of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.GRAVEL,
            Blocks.GRAVEL, Blocks.SAND, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
            Blocks.COBBLED_DEEPSLATE, Blocks.GRAVEL, Blocks.GLASS, Blocks.SAND);

    private static final Map<Block, Block> REPAIR = ImmutableMap.<Block, Block>builder()
            .put(Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS).put(Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS)
            .put(Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES).put(Blocks.CRACKED_NETHER_BRICKS, Blocks.NETHER_BRICKS)
            .put(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS).put(Blocks.DAMAGED_ANVIL, Blocks.CHIPPED_ANVIL)
            .put(Blocks.CHIPPED_ANVIL, Blocks.ANVIL).build();

    private static final Map<EntityType<?>, EntityType<? extends Mob>> KIN = ImmutableMap.<EntityType<?>, EntityType<? extends Mob>>builder()
            .put(EntityType.ZOMBIE, EntityType.HUSK).put(EntityType.HUSK, EntityType.DROWNED).put(EntityType.DROWNED, EntityType.ZOMBIE)
            .put(EntityType.SKELETON, EntityType.STRAY).put(EntityType.STRAY, EntityType.BOGGED).put(EntityType.BOGGED, EntityType.SKELETON)
            .put(EntityType.SPIDER, EntityType.CAVE_SPIDER).put(EntityType.CAVE_SPIDER, EntityType.SPIDER).put(EntityType.COW, EntityType.MOOSHROOM)
            .put(EntityType.SQUID, EntityType.GLOW_SQUID).put(EntityType.SLIME, EntityType.MAGMA_CUBE).put(EntityType.PIG, EntityType.HOGLIN)
            .put(EntityType.HOGLIN, EntityType.PIG).put(EntityType.MAGMA_CUBE, EntityType.SLIME).build();

    // ------------------------------------------------------------------ what an effect is

    public static boolean hurts(Glyph g) {
        return switch (g) {
            case FLAME, EXPLODE, STORM, PUSH, SCATTER, FROST, HARM, WITHER, PULL, SLAM, IMPLODE, SLOW, EXPOSE, SHADE, SILENCE, PARCH, STRIP,
                 CONDENSE, BREAK -> true;
            default -> false;
        };
    }

    public static boolean helps(Glyph g) {
        return switch (g) {
            case MEND, GROW, HASTEN, SHIELD, VEIL, LIFT, YIELD, APPLY -> true;
            default -> false;
        };
    }

    static Look look(Glyph g) {
        return switch (g) {
            case FLAME, EXPLODE -> Look.EMBER;
            case MEND, GROW, YIELD -> Look.LEAF;
            case FROST -> Look.FLAKE;
            case WATER, PARCH -> Look.DROP;
            case STORM, HASTEN, LIGHT, SEEK -> Look.SPARK;
            case BREAK, GENERATE, SLAM, CONDENSE, STRIP, SHIELD -> Look.SHARD;
            case WITHER, SHADE, VEIL, SILENCE, IMPLODE -> Look.SMOKE;
            default -> Look.MOTE;
        };
    }

    static void sparkle(Strike k, Vec3 at, Glyph g, int count) {
        k.level.sendParticles(new GlowOptions(look(g), g.color, 0.16F, 22), at.x, at.y, at.z, count, 0.28, 0.28, 0.28, 0.045);
    }

    static void sound(Strike k, SoundEvent sound, float volume, float pitch) {
        k.level.playSound(null, k.center.x, k.center.y, k.center.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean mayChange(Strike k, BlockPos pos) {
        return k.level.isInWorldBounds(pos) && k.level.isLoaded(pos) && k.caster.mayBuild() && k.level.mayInteract(k.caster, pos)
                && dev.gyromancy.block.WardStoneBlock.allows(k.level, pos, k.caster);
    }

    // ------------------------------------------------------------------ once per hit

    static void center(Glyph g, Strike k, List<Entity> entities) {
        sparkle(k, k.center, g, 14);
        switch (g) {
            case FLAME -> sound(k, SoundEvents.FIRECHARGE_USE, 0.6F, 1.2F);
            case MEND -> sound(k, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3F);
            case GROW -> sound(k, SoundEvents.BONE_MEAL_USE, 1, 1);
            case PUSH, SCATTER -> sound(k, SoundEvents.BREEZE_SHOOT, 0.7F, 1.2F);
            case LIFT -> sound(k, SoundEvents.BREEZE_JUMP, 0.8F, 1.3F);
            case PULL, GATHER -> sound(k, SoundEvents.BREEZE_INHALE, 0.7F, 1.3F);
            case FROST -> sound(k, SoundEvents.PLAYER_HURT_FREEZE, 0.8F, 1.1F);
            case WATER -> sound(k, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.5F, 1.3F);
            case HARM, WITHER -> sound(k, SoundEvents.EVOKER_CAST_SPELL, 0.6F, 0.8F);
            case SHIELD -> sound(k, SoundEvents.SHIELD_BLOCK, 0.6F, 1.4F);
            case SLAM -> sound(k, SoundEvents.MACE_SMASH_GROUND, 0.8F, 1);
            case HASTEN -> sound(k, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.8F);
            case SLOW -> sound(k, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.6F);
            case SILENCE -> sound(k, SoundEvents.SCULK_CLICKING_STOP, 1, 0.7F);
            case TRANSFORM -> sound(k, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5F, 1.4F);
            case EXPLODE -> {
                float size = Math.min(8, 2 * k.power * Math.max(1, k.radius / 2.5F));
                k.level.explode(k.caster, k.center.x, k.center.y, k.center.z, size,
                        k.gentle ? Level.ExplosionInteraction.NONE : Level.ExplosionInteraction.TNT);
            }
            case IMPLODE -> {
                sound(k, SoundEvents.WARDEN_SONIC_CHARGE, 0.5F, 2);
                k.src.show(FxKind.IMPACT, k.center, new Vec3(0, 1, 0), 2.4F, g.color, g.lightColor(), 14, List.of());
                for (Entity e : Targets.around(k.src, k.center, 5 + k.radius))
                    if (e != k.caster)
                        drag(e, k.center.subtract(e.getBoundingBox().getCenter()).scale(0.35));
                if (!k.gentle)
                    for (Spot s : Targets.ball(k.center, Math.min(4, 1.3F * k.power)))
                        Loot.breakBlock(k, s.pos(), 0);
            }
            case STORM -> {
                Vec3 top = k.center.add(0, 14, 0);
                k.src.show(FxKind.ARC, top, k.center, 0.16F, g.color, 0xFFFFFF, 10, List.of());
                sound(k, SoundEvents.TRIDENT_THUNDER.value(), 0.7F, 1.6F);
            }
            case SEEK -> reveal(k, 14 + 8 * k.radius);
            case BLINK -> {
                if (entities.isEmpty() || k.reach != Strike.Reach.PRECISE)
                    blink(k, k.caster, k.reach == Strike.Reach.PRECISE || k.center.distanceTo(k.caster.position()) > 4 ? within(k, k.center)
                            : k.caster.position().add(k.dir.scale(8 * k.power)));
            }
            case SUMMON -> summon(k);
            case REVERT -> {
                sound(k, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5F, 0.8F);
                // On yourself, or where a Legend has been: what magic has dug comes back.
                if (k.reach == Strike.Reach.PRECISE && !Scars.heal(k) && entities.contains(k.caster))
                    Loot.undo(k, Math.round(32 * k.power));
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ creatures and items

    static void entity(Glyph g, Strike k, Entity e, float power) {
        if (e instanceof ItemEntity item) {
            item(g, k, item, 1);
            return;
        }
        if (e instanceof ExperienceOrb) {
            if (g == Glyph.GATHER || g == Glyph.PULL)
                drag(e, k.caster.position().subtract(e.position()).scale(0.2));
            return;
        }
        if (e instanceof Projectile p) {
            if (g == Glyph.SHIELD)
                reflect(k, p);
            return;
        }
        if (!(e instanceof LivingEntity t))
            return;
        int time = Math.round(k.duration * 20);
        int strong = Math.max(0, Math.round((power - 1) * 2));
        Vec3 middle = t.getBoundingBox().getCenter();
        sparkle(k, middle, g, 6);
        switch (g) {
            case FLAME -> {
                hurt(k, t, 3 * power);
                t.igniteForSeconds(4 * k.duration);
            }
            case MEND -> {
                if (t.isInvertedHealAndHarm())
                    hurt(k, t, 4 * power);
                else
                    t.heal(4 * power);
                repair(t, Math.round(8 * power));
                // In an Aurora, a cure is shared with every friend nearby.
                if (dev.gyromancy.world.Breath.felt(k.caster).contains(dev.gyromancy.world.Current.AURORA))
                    for (Entity o : Targets.around(k.src, middle, 8))
                        if (o != t && o instanceof LivingEntity f && Targets.isAlly(k.caster, f))
                            f.heal(3 * power);
            }
            case GROW -> {
                if (t instanceof AgeableMob baby && baby.isBaby())
                    baby.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-baby.getAge()) * 4, true);
            }
            case PUSH -> push(k, t, away(k, t).add(0, 0.35, 0).scale(1.1 * power));
            case SCATTER -> push(k, t, Vec3.directionFromRotation(-20, t.getId() * 137.5F % 360).scale(1.1 * power));
            case LIFT -> {
                push(k, t, new Vec3(0, 1.05 * power, 0).add(t == k.caster ? k.caster.getLookAngle().scale(0.6) : Vec3.ZERO));
                give(t, MobEffects.SLOW_FALLING, 3 * time, 0);
            }
            case EXPLODE, IMPLODE -> hurt(k, t, 3 * power);
            case GENERATE -> placeCommon(k, t.blockPosition().below());
            case TRANSFORM -> transform(k, t);
            case YIELD -> gift(k, t);
            case APPLY -> applyOffhand(k, t);
            case HASTEN -> {
                give(t, MobEffects.MOVEMENT_SPEED, 10 * time, strong);
                give(t, MobEffects.DIG_SPEED, 10 * time, strong);
            }
            case SHIELD -> {
                give(t, MobEffects.ABSORPTION, 15 * time, strong);
                give(t, MobEffects.DAMAGE_RESISTANCE, 8 * time, Math.min(2, strong));
            }
            case LIGHT -> {
                give(t, MobEffects.GLOWING, 10 * time, 0);
                if (t.isInvertedHealAndHarm())
                    hurt(k, t, 4 * power);
            }
            case SEEK -> give(t, MobEffects.GLOWING, 20 * time, 0);
            case WATER -> {
                t.extinguishFire();
                give(t, Gyromancy.SOAKED, 8 * time, 0);
                if (t.isSensitiveToWater())
                    hurt(k, t, 5 * power);
            }
            case STORM -> {
                boolean wet = t.hasEffect(Gyromancy.SOAKED) || t.isInWaterOrRain();
                hurt(k, t, (wet ? 9 : 5) * power);
                k.src.show(FxKind.ARC, k.center.distanceTo(middle) < 0.5 ? middle.add(0, 9, 0) : k.center, middle, 0.09F, g.color, 0xFFFFFF, 9, List.of());
                if (wet)
                    shock(k, t, 4 * power, 3);
            }
            case BLINK -> {
                if (t == k.caster)
                    blink(k, t, t.position().add(k.dir.scale(8 * power)));
                else {
                    Vec3 mine = k.caster.position(), theirs = t.position();
                    blink(k, t, mine);
                    blink(k, k.caster, theirs);
                }
            }
            case FROST -> {
                hurt(k, t, 2 * power);
                t.setTicksFrozen(Math.min(400, t.getTicksFrozen() + Math.round(160 * power)));
                give(t, MobEffects.MOVEMENT_SLOWDOWN, 5 * time, 1 + strong);
                t.extinguishFire();
            }
            case HARM -> hurt(k, t, 7 * power);
            case WITHER -> give(t, MobEffects.WITHER, 6 * time, 1 + strong);
            case PULL -> push(k, t, toward(k, t).scale(0.32 * Math.min(8, t.distanceTo(k.caster)) * power).add(0, 0.25, 0));
            case SLAM -> {
                double height = height(t);
                push(k, t, new Vec3(0, -2 * power, 0));
                if (t == k.caster)
                    keepSafe(t, 60);
                else
                    hurt(k, t, (float) (3 + Math.min(12, height * 1.5)) * power);
            }
            case BREAK -> {
                hurt(k, t, 2 * power);
                for (ItemStack armor : t.getArmorSlots())
                    if (armor.isDamageableItem())
                        armor.setDamageValue(Math.min(armor.getMaxDamage() - 1, armor.getDamageValue() + Math.round(20 * power)));
                if (t instanceof Player p)
                    p.disableShield();
            }
            case REVERT -> {
                t.removeAllEffects();
                t.clearFire();
                t.setTicksFrozen(0);
                if (t instanceof net.minecraft.world.entity.monster.ZombieVillager zombie)
                    cure(k, zombie);
            }
            case CONDENSE -> give(t, Gyromancy.SHRUNK, 10 * time, 0);
            case GATHER -> push(k, t, toward(k, t).scale(0.5 * power));
            case STRIP -> {
                List<Holder<MobEffect>> good = t.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                        .filter(m -> m.value().isBeneficial()).toList();
                good.forEach(t::removeEffect);
                if (t instanceof IShearable s && s.isShearable(k.caster, new ItemStack(Items.SHEARS), k.level, t.blockPosition()))
                    s.onSheared(k.caster, new ItemStack(Items.SHEARS), k.level, t.blockPosition()).forEach(t::spawnAtLocation);
            }
            case SLOW -> give(t, MobEffects.MOVEMENT_SLOWDOWN, 8 * time, 2 + strong);
            case EXPOSE -> {
                give(t, Gyromancy.EXPOSED, 10 * time, Math.min(1, strong));
                give(t, MobEffects.GLOWING, 10 * time, 0);
            }
            case SHADE -> {
                give(t, MobEffects.BLINDNESS, 6 * time, 0);
                if (t instanceof Mob m)
                    forget(m);
            }
            case VEIL -> {
                give(t, MobEffects.INVISIBILITY, 15 * time, 0);
                if (t == k.caster)
                    Targets.around(k.src, t.position(), 24).forEach(o -> {
                        if (o instanceof Mob m && m.getTarget() == t)
                            forget(m);
                    });
            }
            case PARCH -> {
                t.removeEffect(Gyromancy.SOAKED);
                boolean water = t.canBreatheUnderwater() || t instanceof net.minecraft.world.entity.monster.Slime;
                hurt(k, t, (water ? 8 : 2) * power);
                give(t, MobEffects.WEAKNESS, 6 * time, 0);
            }
            case SILENCE -> give(t, Gyromancy.SILENCED, 8 * time, 0);
            default -> {}
        }
    }

    static void item(Glyph g, Strike k, ItemEntity e, int multiply) {
        if (Loot.process(k, e, g, multiply))
            return;
        if (g == Glyph.MEND && e.getItem().isDamaged()) {
            ItemStack whole = e.getItem().copy();
            whole.setDamageValue(0);
            e.setItem(whole);
            sparkle(k, e.position().add(0, 0.2, 0), g, 14);
            sound(k, SoundEvents.ANVIL_USE, 0.3F, 1.7F);
            return;
        }
        switch (g) {
            case GATHER, PULL, SUMMON -> {
                sparkle(k, e.position().add(0, 0.2, 0), g, 3);
                fly(k, e);
            }
            case PUSH -> drag(e, away(k, e).scale(0.6).add(0, 0.25, 0));
            case LIFT -> drag(e, new Vec3(0, 0.6, 0));
            case SCATTER -> drag(e, Vec3.directionFromRotation(-35, e.getId() * 137.5F % 360).scale(0.5));
            default -> {}
        }
    }

    /** An item travels to the caster and is picked up on arrival. */
    static void fly(Strike k, ItemEntity e) {
        e.setPickUpDelay(0);
        e.setNoGravity(true);
        e.noPhysics = true;
        step(k, e, 40);
    }

    private static void step(Strike k, ItemEntity e, int left) {
        if (!e.isAlive())
            return;
        Vec3 way = k.caster.getBoundingBox().getCenter().subtract(e.position());
        if (left <= 0 || way.length() < 1.2 || !k.caster.isAlive()) {
            e.noPhysics = false;
            e.setNoGravity(false);
            e.setDeltaMovement(Vec3.ZERO);
            if (way.length() < 1.6)
                e.playerTouch(k.caster);
            return;
        }
        drag(e, way.normalize().scale(Math.min(way.length(), 0.35 + 0.03 * (40 - left))).subtract(e.getDeltaMovement()));
        Later.in(k.level, 1, () -> step(k, e, left - 1));
    }

    // ------------------------------------------------------------------ blocks

    static boolean block(Glyph g, Strike k, Spot spot, float power) {
        ServerLevelView v = new ServerLevelView(k, spot);
        if (!mayChange(k, spot.pos()))
            return false;
        boolean done = switch (g) {
            case FLAME -> flame(v);
            case MEND -> swap(v, REPAIR);
            case GROW -> {
                boolean grown = false;
                for (int i = 0; i <= k.shot.count(Glyph.STRONGER); i++)
                    grown |= grow(v.k, v.front) || grow(v.k, v.pos);
                yield grown;
            }
            case PUSH -> shift(k, v.pos, Direction.getNearest(k.dir.x, k.dir.y, k.dir.z));
            case PULL -> shift(k, v.pos, Direction.getNearest(-k.dir.x, -k.dir.y, -k.dir.z));
            case LIFT -> movable(k, v.pos) && toss(k, v.pos, 0.75 * power);
            case GENERATE -> switch (k.reach) {
                case BALL -> v.pos.getY() == BlockPos.containing(k.center).getY() - 1 && placeCommon(k, v.pos);
                case FILL -> placeCommon(k, v.pos);
                default -> placeCommon(k, v.front);
            };
            case TRANSFORM -> swap(v, TRANSFORM);
            case YIELD -> harvest(k, v.front) || harvest(k, v.pos);
            case SCATTER -> spill(k, v.pos);
            case APPLY -> useOffhand(k, spot);
            case HASTEN -> hurry(k, v.pos, power);
            case SHIELD -> switch (k.reach) {
                case BALL -> false;
                case FILL -> ward(k, v.pos, 200);
                default -> ward(k, v.front, 200);
            };
            case LIGHT -> {
                BlockPos at = k.reach == Strike.Reach.FILL ? v.pos : v.front;
                yield (k.reach == Strike.Reach.PRECISE || at.getX() % 4 == 0 && at.getZ() % 4 == 0 && k.reach != Strike.Reach.BALL)
                        && k.level.getBlockState(at).canBeReplaced() && k.level.setBlockAndUpdate(at, Gyromancy.MOTE_LIGHT.get().defaultBlockState());
            }
            case WATER -> water(v);
            case STORM -> {
                BlockState s = v.state();
                if (s.getBlock() instanceof LightningRodBlock rod)
                    rod.onLightningStrike(s, k.level, v.pos);
                yield WeatheringCopper.getPrevious(s).map(p -> k.level.setBlockAndUpdate(v.pos, WeatheringCopper.getFirst(p))).orElse(false);
            }
            case FROST -> frost(v);
            case WITHER -> rot(k, v.front) | rot(k, v.pos);
            case SLAM -> swap(v, CRUSH);
            case BREAK -> Loot.breakBlock(k, v.pos, 0);
            case REVERT -> unweather(k, v.pos) || swap(v, REVERT);
            case GATHER -> false;
            case STRIP -> strip(k, spot);
            case SHADE -> darken(k, v.front) | darken(k, v.pos);
            case VEIL -> k.reach != Strike.Reach.BALL && VeiledBlock.veil(k.level, v.pos, Math.round(100 * k.duration));
            case PARCH -> dry(k, v.front) | dry(k, v.pos);
            default -> false;
        };
        if (done && k.reach != Strike.Reach.PRECISE)
            sparkle(k, spot.pos().getCenter().add(Vec3.atLowerCornerOf(spot.face().getNormal()).scale(0.6)), g, 2);
        return done;
    }

    /** A block and the place in front of it. */
    private record ServerLevelView(Strike k, BlockPos pos, BlockPos front) {
        ServerLevelView(Strike k, Spot s) {
            this(k, s.pos(), k.reach == Strike.Reach.PRECISE || k.reach == Strike.Reach.FLAT ? s.pos().relative(s.face()) : s.pos());
        }

        BlockState state() {
            return k.level.getBlockState(pos);
        }
    }

    private static boolean swap(ServerLevelView v, Map<Block, Block> table) {
        Block to = table.get(v.state().getBlock());
        if (to == null)
            return false;
        BlockState next = to.defaultBlockState();
        if (next.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && v.state().hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            next = next.setValue(BlockStateProperties.HORIZONTAL_FACING, v.state().getValue(BlockStateProperties.HORIZONTAL_FACING));
        return v.k.level.setBlockAndUpdate(v.pos, next);
    }

    private static boolean flame(ServerLevelView v) {
        BlockState s = v.state();
        Level level = v.k.level;
        if (CampfireBlock.canLight(s) || CandleBlock.canLight(s) || CandleCakeBlock.canLight(s))
            return level.setBlockAndUpdate(v.pos, s.setValue(BlockStateProperties.LIT, true));
        if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW))
            return level.removeBlock(v.pos, false);
        if (s.is(Blocks.ICE) || s.is(Blocks.FROSTED_ICE))
            return level.setBlockAndUpdate(v.pos, Blocks.WATER.defaultBlockState());
        if (s.is(Blocks.WET_SPONGE))
            return level.setBlockAndUpdate(v.pos, Blocks.SPONGE.defaultBlockState());
        if (s.getBlock() instanceof TntBlock tnt) {
            tnt.onCaughtFire(s, level, v.pos, null, v.k.caster);
            return level.removeBlock(v.pos, false);
        }
        boolean sparse = v.k.reach == Strike.Reach.PRECISE || v.k.reach == Strike.Reach.FILL || (v.front.getX() + v.front.getZ() & 1) == 0;
        if (v.k.gentle || !sparse || !BaseFireBlock.canBePlacedAt(level, v.front, Direction.UP))
            return false;
        return level.setBlockAndUpdate(v.front, BaseFireBlock.getState(level, v.front));
    }

    private static boolean water(ServerLevelView v) {
        BlockState s = v.state(), f = v.k.level.getBlockState(v.front);
        Level level = v.k.level;
        if (f.is(BlockTags.FIRE))
            return level.removeBlock(v.front, false);
        if (s.is(Blocks.LAVA) || f.is(Blocks.LAVA)) {
            BlockPos p = s.is(Blocks.LAVA) ? v.pos : v.front;
            return level.setBlockAndUpdate(p, (level.getFluidState(p).isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState());
        }
        if (s.hasProperty(BlockStateProperties.LIT) && s.getBlock() instanceof CampfireBlock)
            return level.setBlockAndUpdate(v.pos, s.setValue(BlockStateProperties.LIT, false));
        if (s.hasProperty(FarmBlock.MOISTURE))
            return level.setBlockAndUpdate(v.pos, s.setValue(FarmBlock.MOISTURE, 7));
        if (s.is(Blocks.CAULDRON))
            return level.setBlockAndUpdate(v.pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        if (s.is(Blocks.DIRT))
            return level.setBlockAndUpdate(v.pos, Blocks.MUD.defaultBlockState());
        if (s.is(Blocks.SPONGE))
            return level.setBlockAndUpdate(v.pos, Blocks.WET_SPONGE.defaultBlockState());
        if (s.getBlock() instanceof ConcretePowderBlock powder) {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(powder);
            Block concrete = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id.withPath(p -> p.replace("_powder", "")));
            return level.setBlockAndUpdate(v.pos, concrete.defaultBlockState());
        }
        if (v.k.reach != Strike.Reach.PRECISE || v.k.gentle || level.dimensionType().ultraWarm())
            return false;
        if (s.getBlock() instanceof LiquidBlockContainer c && c.canPlaceLiquid(v.k.caster, level, v.pos, s, Fluids.WATER))
            return c.placeLiquid(level, v.pos, s, Fluids.WATER.getSource(false));
        return f.canBeReplaced(Fluids.WATER) && level.setBlockAndUpdate(v.front, Blocks.WATER.defaultBlockState());
    }

    private static boolean frost(ServerLevelView v) {
        Level level = v.k.level;
        boolean done = false;
        for (BlockPos p : List.of(v.front, v.pos)) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.WATER) && level.getFluidState(p).isSource())
                return level.setBlockAndUpdate(p, (v.k.power > 1.4F ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState());
            if (s.is(Blocks.LAVA))
                return level.setBlockAndUpdate(p, (level.getFluidState(p).isSource() ? Blocks.OBSIDIAN : Blocks.BASALT).defaultBlockState());
            if (s.is(BlockTags.FIRE))
                done |= level.removeBlock(p, false);
            if (s.is(Blocks.MAGMA_BLOCK))
                done |= level.setBlockAndUpdate(p, Blocks.NETHERRACK.defaultBlockState());
        }
        if (v.k.reach == Strike.Reach.FILL)
            return ward(v.k, v.pos, 200);
        BlockState snow = Blocks.SNOW.defaultBlockState();
        return done || level.isEmptyBlock(v.front) && snow.canSurvive(level, v.front) && level.setBlockAndUpdate(v.front, snow);
    }

    static boolean grow(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        if (s.isAir())
            return false;
        if (s.is(Blocks.BUDDING_AMETHYST)) {
            for (int i = 0; i < 12; i++)
                s.randomTick(k.level, pos, k.level.random);
            return true;
        }
        if (s.is(Blocks.SUGAR_CANE) || s.is(Blocks.CACTUS) || s.is(Blocks.NETHER_WART) || s.is(Blocks.CHORUS_FLOWER)
                || s.is(BlockTags.SAPLINGS) || s.getBlock() instanceof VineBlock) {
            for (int i = 0; i < 24 && k.level.getBlockState(pos).is(s.getBlock()); i++)
                k.level.getBlockState(pos).randomTick(k.level, pos, k.level.random);
            return true;
        }
        if (k.reach != Strike.Reach.PRECISE && s.is(Blocks.GRASS_BLOCK) && (pos.getX() + pos.getZ() * 3) % 7 != 0)
            return false; // an area of grass shouldn't become a jungle
        boolean done = false;
        for (int i = 0; i < Math.max(1, Math.round(k.power * 1.5F)); i++)
            done |= net.minecraft.world.item.BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), k.level, pos, k.caster);
        if (done)
            k.level.levelEvent(1505, pos, 5);
        return done;
    }

    private static boolean rot(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MYCELIUM))
            return k.level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        if (s.is(BlockTags.LEAVES) || s.is(BlockTags.CROPS) || s.is(BlockTags.FLOWERS) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS)
                || s.is(Blocks.FERN) || s.is(Blocks.VINE))
            return k.level.destroyBlock(pos, false, k.caster);
        return s.is(BlockTags.SAPLINGS) && k.level.setBlockAndUpdate(pos, Blocks.DEAD_BUSH.defaultBlockState());
    }

    private static boolean unweather(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        return WeatheringCopper.getPrevious(s).map(p -> k.level.setBlockAndUpdate(pos, p)).orElse(false);
    }

    private static boolean strip(Strike k, Spot spot) {
        ItemStack axe = new ItemStack(Items.NETHERITE_AXE);
        BlockState s = k.level.getBlockState(spot.pos());
        UseOnContext context = new UseOnContext(k.level, k.caster, InteractionHand.MAIN_HAND, axe,
                new BlockHitResult(spot.pos().getCenter(), spot.face(), spot.pos(), false));
        for (var ability : List.of(ItemAbilities.AXE_STRIP, ItemAbilities.AXE_SCRAPE, ItemAbilities.AXE_WAX_OFF)) {
            BlockState next = s.getToolModifiedState(context, ability, false);
            if (next != null)
                return k.level.setBlockAndUpdate(spot.pos(), next);
        }
        return false;
    }

    private static boolean darken(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        if (s.is(Gyromancy.MOTE_LIGHT.get()) || s.is(BlockTags.FIRE))
            return k.level.removeBlock(pos, false);
        if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH))
            return k.level.destroyBlock(pos, true, k.caster);
        return s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) && !(s.getBlock() instanceof AbstractFurnaceBlock)
                && k.level.setBlockAndUpdate(pos, s.setValue(BlockStateProperties.LIT, false));
    }

    private static boolean dry(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        if (s.getBlock() instanceof LiquidBlock)
            return k.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        if (s.getBlock() instanceof BucketPickup pickup && !pickup.pickupBlock(k.caster, k.level, pos, s).isEmpty())
            return true;
        if (s.hasProperty(FarmBlock.MOISTURE))
            return k.level.setBlockAndUpdate(pos, s.setValue(FarmBlock.MOISTURE, 0));
        if (s.is(Blocks.WET_SPONGE))
            return k.level.setBlockAndUpdate(pos, Blocks.SPONGE.defaultBlockState());
        if (s.is(Blocks.MUD))
            return k.level.setBlockAndUpdate(pos, Blocks.CLAY.defaultBlockState());
        return s.is(Blocks.WATER_CAULDRON) && k.level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
    }

    static boolean placeCommon(Strike k, BlockPos pos) {
        if (!mayChange(k, pos) || !k.level.getBlockState(pos).canBeReplaced())
            return false;
        // The block in the other hand is copied when it is a common one.
        BlockState state = Blocks.COBBLESTONE.defaultBlockState();
        if (k.caster.getOffhandItem().getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().is(Gyromancy.COMMON_BLOCKS))
            state = b.getBlock().defaultBlockState();
        if (!k.level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()))
            return false;
        return k.level.setBlockAndUpdate(pos, state);
    }

    static boolean ward(Strike k, BlockPos pos, int ticks) {
        if (!mayChange(k, pos) || !k.level.getBlockState(pos).canBeReplaced())
            return false;
        k.level.setBlockAndUpdate(pos, Gyromancy.WARD_GLASS.get().defaultBlockState());
        k.level.scheduleTick(pos, Gyromancy.WARD_GLASS.get(), Math.round(ticks * k.duration) + Math.floorMod(pos.hashCode(), 12));
        return true;
    }

    private static boolean movable(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        return !s.isAir() && !s.liquid() && !s.hasBlockEntity() && s.getDestroySpeed(k.level, pos) >= 0 && s.getPistonPushReaction() == PushReaction.NORMAL
                && !k.gentle;
    }

    private static boolean shift(Strike k, BlockPos pos, Direction way) {
        BlockPos to = pos.relative(way);
        if (!movable(k, pos) || !mayChange(k, to) || !k.level.getBlockState(to).canBeReplaced())
            return false;
        BlockState s = k.level.getBlockState(pos);
        k.level.removeBlock(pos, false);
        k.level.setBlockAndUpdate(to, s);
        k.level.playSound(null, to, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.6F, 0.8F);
        return true;
    }

    private static boolean toss(Strike k, BlockPos pos, double speed) {
        if (!k.level.getBlockState(pos.above()).canBeReplaced())
            return false;
        FallingBlockEntity block = FallingBlockEntity.fall(k.level, pos, k.level.getBlockState(pos));
        block.setDeltaMovement(0, speed, 0);
        block.hurtMarked = true;
        return true;
    }

    /** Takes a ripe crop and leaves it planted; digs ores with extra luck. */
    static boolean harvest(Strike k, BlockPos pos) {
        BlockState s = k.level.getBlockState(pos);
        if (s.is(Tags.Blocks.ORES))
            return Loot.breakBlock(k, pos, 3);
        if (!Targets.isCrop(s) || !Targets.isRipe(s))
            return false;
        ItemStack hoe = new ItemStack(Items.NETHERITE_HOE);
        for (ItemStack drop : Block.getDrops(s, k.level, pos, null, k.caster, hoe)) {
            drop.grow(drop.is(Tags.Items.SEEDS) ? 0 : 1);
            Block.popResource(k.level, pos, drop);
        }
        var age = s.getProperties().stream().filter(p -> p.getName().equals("age")).findFirst().orElse(null);
        if (age instanceof net.minecraft.world.level.block.state.properties.IntegerProperty i)
            return k.level.setBlockAndUpdate(pos, s.setValue(i, s.is(Blocks.SWEET_BERRY_BUSH) ? 1 : 0));
        return k.level.removeBlock(pos, false);
    }

    private static boolean spill(Strike k, BlockPos pos) {
        var inventory = k.level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (inventory == null)
            return false;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.extractItem(i, 16, false);
            if (!stack.isEmpty()) {
                Block.popResource(k.level, pos.above(), stack);
                return true;
            }
        }
        return false;
    }

    private static boolean useOffhand(Strike k, Spot spot) {
        ItemStack stack = k.caster.getOffhandItem();
        if (stack.isEmpty() || stack.getItem() instanceof dev.gyromancy.wand.WandItem)
            return false;
        ItemStack copy = stack.copy();
        boolean done = stack.useOn(new UseOnContext(k.level, k.caster, InteractionHand.OFF_HAND, stack,
                new BlockHitResult(spot.pos().getCenter().add(Vec3.atLowerCornerOf(spot.face().getNormal()).scale(0.5)), spot.face(), spot.pos(), false)))
                .consumesAction();
        if (done && k.caster.hasInfiniteMaterials())
            k.caster.setItemInHand(InteractionHand.OFF_HAND, copy);
        return done;
    }

    /** A hurried machine may cast Hasten itself. It never hurries anything while it is being hurried, or time would run away. */
    private static boolean hurrying;

    @SuppressWarnings("unchecked")
    private static boolean hurry(Strike k, BlockPos pos, float power) {
        if (hurrying)
            return false;
        BlockState s = k.level.getBlockState(pos);
        BlockEntity be = k.level.getBlockEntity(pos);
        if (be != null) {
            var ticker = (BlockEntityTicker<BlockEntity>) s.getTicker(k.level, (BlockEntityType<BlockEntity>) be.getType());
            if (ticker == null)
                return false;
            hurrying = true;
            try {
                for (int i = 0; i < 60 * power && !be.isRemoved(); i++)
                    ticker.tick(k.level, pos, k.level.getBlockState(pos), be);
            } finally {
                hurrying = false;
            }
            return true;
        }
        if (!s.isRandomlyTicking() || s.is(Blocks.GRASS_BLOCK))
            return false;
        for (int i = 0; i < 6 * power && k.level.getBlockState(pos).isRandomlyTicking(); i++)
            k.level.getBlockState(pos).randomTick(k.level, pos, k.level.random);
        return true;
    }

    // ------------------------------------------------------------------ helpers for creatures

    static DamageSource source(Strike k) {
        return k.level.damageSources().indirectMagic(k.caster, k.caster);
    }

    static float hurt(Strike k, LivingEntity t, float damage) {
        if (k.gentle && !Targets.isEnemy(k.caster, t) || t instanceof Player p && p != k.caster && !k.caster.canHarmPlayer(p))
            return 0;
        t.invulnerableTime = 0;
        float before = t.getHealth();
        t.hurt(source(k), damage);
        return Math.max(0, before - t.getHealth());
    }

    static void give(LivingEntity t, Holder<MobEffect> effect, int ticks, int level) {
        t.addEffect(new MobEffectInstance(effect, ticks, level, false, true, true));
    }

    static void drag(Entity e, Vec3 change) {
        e.setDeltaMovement(e.getDeltaMovement().add(change));
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    static void push(Strike k, LivingEntity t, Vec3 change) {
        double held = 1 - Math.min(0.9, t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        drag(t, change.scale(t == k.caster ? 1 : held));
        if (t == k.caster || Targets.isAlly(k.caster, t))
            keepSafe(t, 100);
    }

    /** No fall damage for a moment: magic that moves you never kills you. */
    static void keepSafe(LivingEntity t, int ticks) {
        t.resetFallDistance();
        t.getPersistentData().putLong(SAFE_FALL, t.level().getGameTime() + ticks);
    }

    private static Vec3 away(Strike k, Entity e) {
        // Whoever was hit by the spell before this one is pushed on, not where it happens to look.
        if (!k.src.hand() && e == k.src.self())
            return e.position().subtract(k.caster.position()).multiply(1, 0, 1).add(0, 0.01, 0).normalize();
        Vec3 way = k.reach == Strike.Reach.PRECISE ? k.dir : e.getBoundingBox().getCenter().subtract(k.center);
        return way.lengthSqr() < 0.01 ? k.dir : way.multiply(1, 0.4, 1).normalize();
    }

    static Vec3 toward(Strike k, Entity e) {
        Vec3 way = (k.src.hand() || e == k.src.self() ? k.caster.getBoundingBox().getCenter() : k.center).subtract(e.getBoundingBox().getCenter());
        return way.lengthSqr() < 0.01 ? Vec3.ZERO : way.normalize();
    }

    private static double height(Entity e) {
        BlockPos p = e.blockPosition();
        int h = 0;
        while (h < 24 && e.level().getBlockState(p.below(h + 1)).getCollisionShape(e.level(), p.below(h + 1)).isEmpty())
            h++;
        return h;
    }

    static void forget(Mob m) {
        m.setTarget(null);
        m.setLastHurtByMob(null);
        m.getNavigation().stop();
    }

    static void reflect(Strike k, Projectile p) {
        if (p.getOwner() == k.caster || p instanceof SpellBolt)
            return;
        Vec3 back = p.getOwner() != null ? p.getOwner().getEyePosition().subtract(p.position()).normalize() : p.getDeltaMovement().normalize().scale(-1);
        p.setOwner(k.caster);
        p.setDeltaMovement(back.scale(Math.max(0.8, p.getDeltaMovement().length())));
        p.hurtMarked = true;
        sound(k, SoundEvents.SHIELD_BLOCK, 0.7F, 1.6F);
        sparkle(k, p.position(), Glyph.SHIELD, 8);
    }

    private static void repair(LivingEntity t, int amount) {
        for (ItemStack s : t.getAllSlots())
            if (s.isDamaged())
                s.setDamageValue(Math.max(0, s.getDamageValue() - amount));
    }

    private static void transform(Strike k, LivingEntity t) {
        EntityType<? extends Mob> kin = KIN.get(t.getType());
        if (kin != null && t instanceof Mob m && !Targets.owns(k.caster, t)) {
            float health = m.getHealth() / m.getMaxHealth();
            Mob next = m.convertTo(kin, true);
            if (next != null)
                next.setHealth(next.getMaxHealth() * health);
        }
    }

    private static void cure(Strike k, net.minecraft.world.entity.monster.ZombieVillager z) {
        CompoundTagBridge.startCure(z, k.caster);
        sound(k, SoundEvents.ZOMBIE_VILLAGER_CURE, 1, 1);
    }

    /** Animals give something, once a minute each. */
    private static void gift(Strike k, LivingEntity t) {
        long now = k.level.getGameTime();
        if (!(t instanceof net.minecraft.world.entity.animal.Animal a) || a.isBaby() || t.getPersistentData().getLong(GIFT) > now)
            return;
        ItemStack gift = switch (net.minecraft.world.entity.EntityType.getKey(t.getType()).getPath()) {
            case "sheep" -> new ItemStack(Items.WHITE_WOOL, 2);
            case "chicken" -> new ItemStack(Items.EGG, 2);
            case "cow", "mooshroom", "horse", "donkey", "llama" -> new ItemStack(Items.LEATHER);
            case "bee" -> new ItemStack(Items.HONEYCOMB);
            case "rabbit" -> new ItemStack(Items.RABBIT_HIDE);
            case "turtle" -> new ItemStack(Items.TURTLE_SCUTE);
            case "armadillo" -> new ItemStack(Items.ARMADILLO_SCUTE);
            case "goat", "camel" -> new ItemStack(Items.STRING, 2);
            default -> new ItemStack(Items.BONE_MEAL);
        };
        t.spawnAtLocation(gift);
        t.getPersistentData().putLong(GIFT, now + 1200);
    }

    private static void applyOffhand(Strike k, LivingEntity t) {
        ItemStack stack = k.caster.getOffhandItem();
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) {
            potion.forEachEffect(e -> t.addEffect(new MobEffectInstance(e.getEffect(), e.mapDuration(d -> Math.max(20, d / 2)), e.getAmplifier())));
            if (!k.caster.hasInfiniteMaterials() && k.level.getGameTime() != k.caster.getPersistentData().getLong("gyromancy_applied")) {
                k.caster.getPersistentData().putLong("gyromancy_applied", k.level.getGameTime());
                stack.shrink(1);
                k.caster.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE));
            }
        } else if (!stack.isEmpty() && t != k.caster) {
            k.caster.interactOn(t, InteractionHand.OFF_HAND);
        }
    }

    /** Lightning jumps between soaked creatures. */
    static void shock(Strike k, LivingEntity from, float damage, int jumps) {
        Vec3 at = from.getBoundingBox().getCenter();
        from.removeEffect(Gyromancy.SOAKED);
        Targets.around(k.src, at, 9).stream().filter(e -> e instanceof LivingEntity l && l != from && l != k.caster
                        && !Targets.owns(k.caster, l) && (l.hasEffect(Gyromancy.SOAKED) || l.isInWaterOrRain()))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).ifPresent(e -> {
                    k.src.show(FxKind.ARC, at, e.getBoundingBox().getCenter(), 0.09F, Glyph.STORM.color, 0xFFFFFF, 10, List.of());
                    Later.in(k.level, 3, () -> {
                        hurt(k, (LivingEntity) e, damage);
                        if (jumps > 1)
                            shock(k, (LivingEntity) e, damage, jumps - 1);
                    });
                });
    }

    /** A blink goes 32 blocks at most, further when it is strong. A portal or a bolt goes all the way. */
    static Vec3 within(Strike k, Vec3 to) {
        Vec3 way = to.subtract(k.caster.position());
        double most = 32 * Math.max(1, k.power);
        return !k.src.seesFar() || way.length() <= most ? to : k.caster.position().add(way.normalize().scale(most));
    }

    /** Teleports to the closest free place around a point. */
    static void blink(Strike k, LivingEntity who, Vec3 to) {
        Vec3 from = who.position();
        Vec3 back = k.dir.scale(-0.5);
        for (int i = 0; i < 10; i++)
            for (double up : new double[] {0, 0.6, 1.1, -1}) {
                Vec3 p = to.add(back.scale(i)).add(0, up, 0);
                if (!k.level.isInWorldBounds(BlockPos.containing(p)) || !k.level.noCollision(who, who.getDimensions(who.getPose()).makeBoundingBox(p)))
                    continue;
                k.src.show(FxKind.BLINK, from, new Vec3(0, 1, 0), who.getBbHeight(), Glyph.BLINK.color, Glyph.BLINK.lightColor(), 14, List.of());
                who.stopRiding();
                who.teleportTo(p.x, p.y, p.z);
                keepSafe(who, 40);
                k.src.show(FxKind.BLINK, p, new Vec3(0, 1, 0), who.getBbHeight(), Glyph.BLINK.color, Glyph.BLINK.lightColor(), 14, List.of());
                k.level.playSound(null, p.x, p.y, p.z, Gyromancy.BLINK_SOUND.get(), SoundSource.PLAYERS, 0.8F, 1);
                k.level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(who));
                return;
            }
    }

    static void reveal(Strike k, float radius) {
        BlockPos c = BlockPos.containing(k.center);
        int r = (int) Math.min(28, radius);
        List<BlockPos> blocks = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (blocks.size() >= 400 || p.distSqr(c) > r * r || !k.level.isLoaded(p))
                continue;
            BlockState s = k.level.getBlockState(p);
            int color = s.is(Blocks.BUDDING_AMETHYST) ? 0xC79BFF : s.is(Blocks.SPAWNER) ? 0xFF4060 : s.is(Blocks.CHEST) ? 0xFFC060
                    : s.is(Tags.Blocks.ORES) ? oreColor(s) : 0;
            if (color != 0) {
                blocks.add(p.immutable());
                colors.add(color);
            }
        }
        if (k.caster.connection != null && !(k.caster instanceof net.neoforged.neoforge.common.util.FakePlayer))
            PacketDistributor.sendToPlayer(k.caster, new Reveal(blocks, colors, Math.round(200 * k.duration)));
        sound(k, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4F);
    }

    public static int oreColor(BlockState s) {
        if (s.is(BlockTags.DIAMOND_ORES)) return 0x5DECF5;
        if (s.is(BlockTags.GOLD_ORES)) return 0xFFD84A;
        if (s.is(BlockTags.IRON_ORES)) return 0xE3B79A;
        if (s.is(BlockTags.REDSTONE_ORES)) return 0xFF3030;
        if (s.is(BlockTags.LAPIS_ORES)) return 0x4870FF;
        if (s.is(BlockTags.EMERALD_ORES)) return 0x2FE070;
        if (s.is(BlockTags.COPPER_ORES)) return 0xE8804A;
        if (s.is(BlockTags.COAL_ORES)) return 0x707070;
        if (s.is(Blocks.ANCIENT_DEBRIS)) return 0xA5673F;
        return 0xD8E4E0;
    }

    /** A spectral wolf for thirty seconds, or an iron golem when the spell is strong. */
    static void summon(Strike k) {
        Mob mob;
        if (k.power >= 2) {
            IronGolem golem = EntityType.IRON_GOLEM.create(k.level);
            golem.setPlayerCreated(true);
            mob = golem;
        } else {
            Wolf wolf = EntityType.WOLF.create(k.level);
            wolf.tame(k.caster);
            wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
            wolf.setHealth(30);
            mob = wolf;
        }
        Vec3 at = k.center.add(0, 0.1, 0);
        mob.moveTo(at.x, at.y, at.z, k.caster.getYRot(), 0);
        mob.getPersistentData().putBoolean(SUMMONED, true);
        give(mob, MobEffects.GLOWING, 1200, 0);
        give(mob, MobEffects.DAMAGE_BOOST, 1200, Math.max(0, Math.round(k.power) - 1));
        k.level.addFreshEntity(mob);
        Targets.around(k.src, at, 16).stream().filter(e -> Targets.isEnemy(k.caster, e))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).ifPresent(e -> mob.setTarget((LivingEntity) e));
        k.src.show(FxKind.BLINK, at, new Vec3(0, 1, 0), 1.2F, Glyph.SUMMON.color, Glyph.SUMMON.lightColor(), 20, List.of());
        sound(k, SoundEvents.EVOKER_PREPARE_SUMMON, 0.5F, 1.6F);
        Later.in(k.level, Math.round(600 * k.duration), () -> {
            if (mob.isAlive()) {
                k.src.show(FxKind.BLINK, mob.position(), new Vec3(0, 1, 0), 1.2F, Glyph.SUMMON.color, Glyph.SUMMON.lightColor(), 20, List.of());
                mob.discard();
            }
        });
    }

    private Effects() {}
}
