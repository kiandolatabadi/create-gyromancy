package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.net.Payloads.FxKind;
import dev.gyromancy.spell.Targets.Spot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** The 29 named reactions. Each one replaces its two effects with something stronger. */
final class Reactions {

    /** Once per hit. */
    static void center(Reaction r, Strike k, List<Entity> entities) {
        Effects.sparkle(k, k.center, r.first, 14);
        Effects.sparkle(k, k.center, r.second, 14);
        Effects.sound(k, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7F);
        k.src.show(FxKind.IMPACT, k.center, k.dir, 1.6F + k.radius * 0.5F, r.first.color, r.second.color, 18, List.of(r.first, r.second));
        switch (r) {
            case FIREWAVE -> Effects.sound(k, SoundEvents.BLAZE_SHOOT, 0.8F, 0.8F);
            case CLEAN_MINING -> k.keepLoot = true;
            case MOTHERLODE -> k.keepLoot = k.compactLoot = true;
            case HOT_HARVEST -> Effects.sound(k, SoundEvents.FIRECHARGE_USE, 0.6F, 1.4F);
            case SINGULARITY -> singularity(k, 40);
            case METEOR -> {
                boolean self = k.shot.target() == Glyph.SELF && k.shot.shape() == Glyph.TOUCH && k.src.self() == k.caster;
                if (self) {
                    k.caster.getPersistentData().putFloat(Effects.METEOR, 3 * k.power);
                    Effects.keepSafe(k.caster, 100);
                    Effects.drag(k.caster, new Vec3(0, -2.6, 0));
                    if (k.caster.onGround())
                        land(k.caster, k.src);
                } else {
                    k.src.show(FxKind.PILLAR, k.center, new Vec3(0, 1, 0), 2, r.first.color, r.second.color, 18, List.of());
                    k.level.explode(k.caster, k.center.x, k.center.y, k.center.z, Math.min(8, 3.4F * k.power),
                            k.gentle ? Level.ExplosionInteraction.NONE : Level.ExplosionInteraction.TNT);
                }
            }
            case QUIET_BLAST -> {
                for (Spot s : Targets.ball(k.center, Math.min(5, 2.6F * k.power)))
                    Loot.breakBlock(k, s.pos(), 0);
                k.src.show(FxKind.BURST, k.center, k.dir, 3, r.first.color, r.second.color, 14, List.of());
            }
            case PHASE_STEP -> {
                Effects.give(k.caster, MobEffects.DAMAGE_RESISTANCE, 60, 4);
                Effects.blink(k, k.caster, destination(k));
            }
            case DECOY -> {
                decoy(k);
                Effects.give(k.caster, MobEffects.INVISIBILITY, 120, 0);
                Targets.around(k.src, k.caster.position(), 28).forEach(e -> {
                    if (e instanceof Mob m && m.getTarget() == k.caster)
                        Effects.forget(m);
                });
                Effects.blink(k, k.caster, destination(k));
            }
            case GUIDED_FLIGHT -> {
                Effects.push(k, k.caster, k.caster.getLookAngle().scale(2.3 * k.power).add(0, 0.5, 0));
                Effects.give(k.caster, MobEffects.SLOW_FALLING, 100, 0);
                Effects.sound(k, SoundEvents.BREEZE_JUMP, 1, 1);
            }
            case GRAPPLE -> {
                Vec3 way = k.center.subtract(k.caster.position());
                k.src.show(FxKind.BEAM, k.src.tip(), k.center, 0.06F, r.first.color, r.second.color, 16, List.of());
                Effects.push(k, k.caster, way.normalize().scale(Math.min(3.2, 0.5 + way.length() * 0.14)).add(0, 0.35, 0));
            }
            case FORTRESS -> Effects.sound(k, SoundEvents.SHIELD_BLOCK, 1, 0.7F);
            case ICE_BRIDGE -> {
                Vec3 way = k.caster.getLookAngle().multiply(1, 0, 1).normalize();
                Vec3 side = way.yRot((float) (Math.PI / 2));
                Vec3 feet = k.caster.position().add(0, -0.5, 0);
                for (int i = 0; i < Math.round(16 * k.duration); i++) {
                    int step = i;
                    Later.in(k.level, 1 + i / 2, () -> {
                        for (int w = -1; w <= 1; w++)
                            Effects.ward(k, BlockPos.containing(feet.add(way.scale(step)).add(side.scale(w))), 260);
                    });
                }
            }
            case HUNTERS_SIGHT -> {
                Effects.give(k.caster, MobEffects.NIGHT_VISION, 600, 0);
                Effects.give(k.caster, MobEffects.INVISIBILITY, 300, 0);
                Targets.around(k.src, k.caster.position(), 48).forEach(e -> {
                    if (e instanceof LivingEntity l && l != k.caster)
                        Effects.give(l, MobEffects.GLOWING, 400, 0);
                });
                Effects.reveal(k, 14);
            }
            case SUPPLY_DROP -> supply(k);
            case POTION_MIST -> mist(k);
            case UNDO -> Loot.undo(k, Math.round(32 * k.power));
            case STASIS -> {
                k.src.show(FxKind.BURST, k.center, k.dir, 3 + k.radius, r.first.color, r.second.color, 30, List.of());
                for (Entity e : Targets.around(k.src, k.center, 3 + k.radius))
                    if (e instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() != k.caster)
                        p.discard();
            }
            case STEAM_BURST -> Effects.sound(k, SoundEvents.FIRE_EXTINGUISH, 1, 0.8F);
            default -> {}
        }
    }

    static void entity(Reaction r, Strike k, Entity e) {
        float p = k.power;
        int time = Math.round(20 * k.duration);
        if (e instanceof ItemEntity item) {
            switch (r) {
                case HOT_HARVEST -> {
                    List<ItemStack> made = Loot.smelt(k.level, item.getItem());
                    if (made != null)
                        item.setItem(made.getFirst().copyWithCount(Math.min(made.getFirst().getMaxStackSize(), made.getFirst().getCount())));
                    Effects.sparkle(k, item.position(), Glyph.FLAME, 5);
                    Effects.fly(k, item);
                }
                case DOUBLED_ALCHEMY -> Effects.item(Glyph.TRANSFORM, k, item, 2);
                case CLEAN_MINING -> Effects.fly(k, item);
                default -> {
                    Effects.item(r.first, k, item, 1);
                    if (item.isAlive())
                        Effects.item(r.second, k, item, 1);
                }
            }
            return;
        }
        if (!(e instanceof LivingEntity t)) {
            Effects.entity(r.first, k, e, p);
            Effects.entity(r.second, k, e, p);
            return;
        }
        Vec3 middle = t.getBoundingBox().getCenter();
        switch (r) {
            case FIREWAVE -> {
                Effects.entity(Glyph.PUSH, k, t, p * 1.6F);
                Effects.hurt(k, t, 5 * p);
                t.igniteForSeconds(7 * k.duration);
            }
            case FREEZING_GALE -> {
                Effects.entity(Glyph.PUSH, k, t, p * 0.7F);
                Effects.hurt(k, t, 4 * p);
                t.setTicksFrozen(400);
                Effects.give(t, MobEffects.MOVEMENT_SLOWDOWN, 7 * time, 4);
            }
            case CHAIN_SHOCK -> {
                Effects.give(t, Gyromancy.SOAKED, 5 * time, 0);
                Targets.around(k.src, middle, 7).forEach(o -> {
                    if (o instanceof LivingEntity l && Targets.isEnemy(k.caster, l))
                        Effects.give(l, Gyromancy.SOAKED, 5 * time, 0);
                });
                Effects.hurt(k, t, 7 * p);
                Effects.shock(k, t, 7 * p, 6);
            }
            case METEOR, SINGULARITY, STEAM_BURST -> {
                Effects.hurt(k, t, 6 * p);
                Effects.entity(Glyph.PUSH, k, t, r == Reaction.STEAM_BURST ? p * 1.1F : 0.2F);
                if (r == Reaction.STEAM_BURST)
                    k.level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, middle.x, middle.y, middle.z, 12, 0.3, 0.4, 0.3, 0.05);
            }
            case SUNLANCE -> {
                Effects.hurt(k, t, (t.isInvertedHealAndHarm() ? 22 : 8) * p);
                Effects.give(t, MobEffects.GLOWING, 8 * time, 0);
                k.src.show(FxKind.PILLAR, t.position(), new Vec3(0, 1, 0), 0.8F, r.first.color, r.second.color, 14, List.of());
            }
            case LIFESTEAL -> {
                float dealt = Effects.hurt(k, t, 7 * p);
                k.caster.heal(dealt * 0.6F);
                k.src.show(FxKind.BEAM, middle, k.caster.getBoundingBox().getCenter(), 0.07F, r.second.color, r.first.color, 14, List.of());
            }
            case SECOND_WIND -> {
                t.heal(7 * p);
                Effects.give(t, MobEffects.REGENERATION, 6 * time, 1);
                Effects.give(t, MobEffects.MOVEMENT_SPEED, 10 * time, 1);
                Effects.give(t, MobEffects.DIG_SPEED, 10 * time, 1);
            }
            case ROT_BLOOM -> {
                Effects.hurt(k, t, 5 * p);
                Effects.give(t, MobEffects.WITHER, 5 * time, 1);
                for (Spot s : Targets.ball(t.position(), 3.5F))
                    if (Targets.isCrop(k.level.getBlockState(s.pos())))
                        Effects.grow(k, s.pos());
            }
            case STASIS -> {
                t.setDeltaMovement(Vec3.ZERO);
                Effects.give(t, MobEffects.MOVEMENT_SLOWDOWN, 6 * time, 9);
                Effects.give(t, Gyromancy.SILENCED, 6 * time, 0);
                Effects.give(t, MobEffects.WEAKNESS, 6 * time, 9);
            }
            case DISARM -> {
                Effects.hurt(k, t, 4 * p);
                if (t instanceof Mob m && !m.getMainHandItem().isEmpty()) {
                    m.spawnAtLocation(m.getMainHandItem().copy());
                    m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                }
                Effects.give(t, Gyromancy.EXPOSED, 8 * time, 0);
            }
            case BRITTLE -> {
                Effects.give(t, Gyromancy.EXPOSED, 8 * time, 1);
                Effects.hurt(k, t, 3 * p);
            }
            case FORTRESS -> Effects.entity(Glyph.SHIELD, k, t, p * 1.5F);
            case LIVING_RAIN -> Effects.entity(Glyph.GROW, k, t, p);
            case HOT_HARVEST, CLEAN_MINING, MOTHERLODE, QUIET_BLAST, PHASE_STEP, DECOY, GUIDED_FLIGHT, HUNTERS_SIGHT, GRAPPLE, SUPPLY_DROP,
                 POTION_MIST, UNDO, ICE_BRIDGE, DOUBLED_ALCHEMY -> {}
        }
    }

    static void block(Reaction r, Strike k, Spot s) {
        switch (r) {
            case CLEAN_MINING, MOTHERLODE -> Loot.breakBlock(k, s.pos(), 0);
            case FIREWAVE, STEAM_BURST -> Effects.block(Glyph.FLAME, k, s, k.power);
            case FREEZING_GALE -> Effects.block(Glyph.FROST, k, s, k.power);
            case LIVING_RAIN -> {
                BlockState below = k.level.getBlockState(s.pos());
                if (below.hasProperty(FarmBlock.MOISTURE))
                    k.level.setBlockAndUpdate(s.pos(), below.setValue(FarmBlock.MOISTURE, 7));
                for (int i = 0; i < 4; i++) {
                    Effects.grow(k, s.pos().above());
                    if (Targets.isCrop(k.level.getBlockState(s.pos())))
                        Effects.grow(k, s.pos());
                }
            }
            case ROT_BLOOM -> {
                Effects.grow(k, s.pos());
                Effects.grow(k, s.pos().relative(s.face()));
            }
            case FORTRESS -> {
                BlockPos at = k.reach == Strike.Reach.PRECISE || k.reach == Strike.Reach.FLAT ? s.pos().relative(s.face()) : s.pos();
                if (k.reach != Strike.Reach.BALL || Math.abs(s.pos().getCenter().distanceTo(k.center) - k.radius) < 0.9)
                    Effects.ward(k, at, 6000);
            }
            case DOUBLED_ALCHEMY -> Effects.block(Glyph.TRANSFORM, k, s, k.power);
            case CHAIN_SHOCK -> Effects.block(Glyph.STORM, k, s, k.power);
            case ICE_BRIDGE, GRAPPLE, SUPPLY_DROP, UNDO, QUIET_BLAST -> {}
            default -> {}
        }
    }

    // ------------------------------------------------------------------ the bigger ones

    private static Vec3 destination(Strike k) {
        return k.center.distanceTo(k.caster.position()) > 3 ? Effects.within(k, k.center) : k.caster.position().add(k.dir.scale(10 * k.power));
    }

    /** Drags everything in for two seconds, crackling. */
    private static void singularity(Strike k, int left) {
        if (left <= 0) {
            k.src.show(FxKind.BURST, k.center, k.dir, 4, Glyph.IMPLODE.color, Glyph.STORM.color, 14, List.of());
            return;
        }
        k.src.show(FxKind.IMPACT, k.center, new Vec3(0, 1, 0), 1.6F, Glyph.IMPLODE.color, Glyph.STORM.color, 8, List.of());
        for (Entity e : Targets.around(k.src, k.center, 9)) {
            if (e == k.caster || Targets.owns(k.caster, e))
                continue;
            Vec3 way = k.center.subtract(e.getBoundingBox().getCenter());
            e.setDeltaMovement(way.normalize().scale(Math.min(0.75, way.length() * 0.25)));
            e.hurtMarked = true;
            if (left % 10 == 0 && e instanceof LivingEntity t) {
                Effects.hurt(k, t, 2.5F * k.power);
                k.src.show(FxKind.ARC, k.center, t.getBoundingBox().getCenter(), 0.07F, Glyph.STORM.color, 0xFFFFFF, 8, List.of());
            }
        }
        if (left % 10 == 0)
            Effects.sound(k, SoundEvents.BREEZE_INHALE, 0.8F, 0.6F);
        Later.in(k.level, 2, () -> singularity(k, left - 2));
    }

    /** Called when a caster who dived with Meteor touches the ground. */
    static void land(LivingEntity caster, Source src) {
        float size = caster.getPersistentData().getFloat(Effects.METEOR);
        caster.getPersistentData().remove(Effects.METEOR);
        if (size <= 0)
            return;
        Vec3 at = caster.position();
        src.show(FxKind.AREA, at.add(0, 0.05, 0), new Vec3(0, 1, 0), size + 1, Glyph.EXPLODE.color, Glyph.SLAM.color, 20,
                List.of(Glyph.SLAM, Glyph.EXPLODE));
        src.level().explode(caster, at.x, at.y + 0.3, at.z, Math.min(8, size), Level.ExplosionInteraction.TNT);
    }

    private static void decoy(Strike k) {
        ArmorStand copy = EntityType.ARMOR_STAND.create(k.level);
        CompoundTagBridge.makeMarker(copy);
        copy.moveTo(k.caster.getX(), k.caster.getY(), k.caster.getZ(), k.caster.getYRot(), 0);
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (slot.isArmor())
                copy.setItemSlot(slot, k.caster.getItemBySlot(slot).copy());
        if (copy.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, new net.minecraft.world.item.component.ResolvableProfile(k.caster.getGameProfile()));
            copy.setItemSlot(EquipmentSlot.HEAD, head);
        }
        copy.setCustomName(Component.literal(k.caster.getScoreboardName()));
        copy.setInvulnerable(true);
        copy.getPersistentData().putBoolean(Effects.SUMMONED, true);
        k.level.addFreshEntity(copy);
        Later.in(k.level, 140, () -> {
            k.src.show(FxKind.BLINK, copy.position(), new Vec3(0, 1, 0), 1.8F, Glyph.VEIL.color, Glyph.BLINK.color, 16, List.of());
            copy.discard();
        });
    }

    /** Refills the stacks of the hotbar from the closest container. */
    private static void supply(Strike k) {
        net.neoforged.neoforge.items.IItemHandler chest = null;
        for (BlockPos p : BlockPos.withinManhattan(k.caster.blockPosition(), 16, 6, 16))
            if (k.level.getBlockEntity(p) != null && (chest = k.level.getCapability(Capabilities.ItemHandler.BLOCK, p, null)) != null)
                break;
        if (chest == null) {
            k.caster.displayClientMessage(Component.translatable("gyromancy.no_chest"), true);
            return;
        }
        for (int h = 0; h < 9; h++) {
            ItemStack held = k.caster.getInventory().getItem(h);
            if (held.isEmpty() || !held.isStackable())
                continue;
            for (int i = 0; i < chest.getSlots() && held.getCount() < held.getMaxStackSize(); i++)
                if (ItemStack.isSameItemSameComponents(chest.getStackInSlot(i), held))
                    held.grow(chest.extractItem(i, held.getMaxStackSize() - held.getCount(), false).getCount());
        }
        for (int i = 0; i < chest.getSlots(); i++) {
            ItemStack food = chest.getStackInSlot(i);
            if (food.has(DataComponents.FOOD) && !k.caster.getInventory().contains(food)) {
                ItemHandlerHelper.giveItemToPlayer(k.caster, chest.extractItem(i, 16, false));
                break;
            }
        }
        Effects.sound(k, SoundEvents.ENDER_CHEST_OPEN, 0.6F, 1.4F);
    }

    /** Turns the potion in the other hand into a cloud. */
    private static void mist(Strike k) {
        ItemStack stack = k.caster.getOffhandItem();
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion == null)
            return;
        AreaEffectCloud cloud = new AreaEffectCloud(k.level, k.center.x, k.center.y, k.center.z);
        cloud.setOwner(k.caster);
        cloud.setRadius(3 * Math.max(1, k.power));
        cloud.setDuration(Math.round(300 * k.duration));
        cloud.setRadiusPerTick(-0.004F);
        cloud.setPotionContents(potion);
        k.level.addFreshEntity(cloud);
        if (!k.caster.hasInfiniteMaterials()) {
            stack.shrink(1);
            k.caster.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE));
        }
    }

    private Reactions() {}
}
