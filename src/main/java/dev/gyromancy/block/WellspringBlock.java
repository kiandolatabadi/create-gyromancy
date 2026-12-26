package dev.gyromancy.block;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.gyromancy.Stuff;
import dev.gyromancy.item.ColoredAmethyst;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Flows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The heart of a Wellspring. Set on a mechanical bearing with vanes around it, it pours out a line of its own while it turns.
 * The material of the vanes sets how much the line can carry, and the width sets its speed.
 */
public class WellspringBlock extends Block implements IWrenchable {
    public static final EnumProperty<Current> KIND = EnumProperty.create("kind", Current.class, Current.PURE);
    /** Where the poured line leaves the core, in both directions of the axis of the bearing. */
    private static final int[] STRESS = {60, 150, 400, 1200};
    private static final int MOST = 16000;

    public WellspringBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(KIND, Current.DEEP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND);
    }

    /** Colored amethyst gives the core its color. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof ColoredAmethyst gem) || state.getValue(KIND) == gem.kind)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state.setValue(KIND, gem.kind));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2F);
            player.displayClientMessage(Component.translatable("gyromancy.wellspring.kind", gem.kind.title()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One arm of a Wellspring. */
    public static class Vane extends Block implements IWrenchable {
        public final int grade;

        public Vane(int grade, Properties properties) {
            super(properties);
            this.grade = grade;
        }
    }

    /** Vanes hold on to each other and to the core without glue. */
    public static void registerChecks() {
        BlockMovementChecks.registerAttachedCheck((state, world, pos, direction) -> {
            boolean mine = state.getBlock() instanceof Vane || state.getBlock() instanceof WellspringBlock;
            Block other = world.getBlockState(pos.relative(direction)).getBlock();
            return mine && (other instanceof Vane || other instanceof WellspringBlock) ? CheckResult.SUCCESS : CheckResult.PASS;
        });
        MovementBehaviour.REGISTRY.register(Stuff.WELLSPRING.get(), new Pouring());
    }

    /** What the core does while it turns. */
    static class Pouring implements MovementBehaviour {
        @Override
        public void tick(MovementContext context) {
            if (context.position == null || context.contraption == null || context.contraption.entity == null)
                return;
            Vec3 center = context.position;
            Current kind = context.state.getValue(KIND);
            if (context.world.isClientSide) {
                if (context.world.random.nextInt(2) == 0 && context.relativeMotion != null) {
                    Vec3 p = center.offsetRandom(context.world.random, 1.4F);
                    context.world.addParticle(new GlowOptions(kind.look, kind.color, 0.10F, 26), p.x, p.y, p.z, 0, 0.02, 0);
                }
                return;
            }
            long id = context.contraption.entity.getUUID().getLeastSignificantBits();
            float turned = context.data.getFloat("angle"), now = angle(context);
            context.data.putFloat("angle", now);
            if (Math.abs(Mth.wrapDegrees(now - turned)) < 0.05F || context.world.getGameTime() % 5 != 0)
                return;
            int width = 0;
            float stress = 0;
            for (var entry : context.contraption.getBlocks().entrySet())
                if (entry.getValue().state().getBlock() instanceof Vane vane) {
                    stress += STRESS[vane.grade];
                    BlockPos d = entry.getKey().subtract(context.localPos);
                    width = Math.max(width, Math.max(Math.abs(d.getX()), Math.max(Math.abs(d.getY()), Math.abs(d.getZ()))));
                }
            if (width == 0)
                return;
            float way = Math.signum(Mth.wrapDegrees(now - turned));
            Vec3 along = axis(context);
            Flows.pour((ServerLevel) context.world, id, new Flows.Spring(kind, way * Math.min(128, 16 * width), Math.min(MOST, stress), center.subtract(along.scale(2)),
                    center.add(along.scale(12 + width * 8)), context.world.getGameTime() + 25));
        }

        private static float angle(MovementContext context) {
            Vec3 a = context.rotation.apply(new Vec3(1, 0, 0)), b = context.rotation.apply(new Vec3(0, 1, 0));
            // Whatever the axis is, one of these two arms turns with it.
            return (float) Math.toDegrees(Math.abs(axis(context).y) > 0.5 ? Math.atan2(a.z, a.x) : Math.abs(axis(context).z) > 0.5 ? Math.atan2(b.x, b.y) : Math.atan2(b.y, b.z));
        }

        private static Vec3 axis(MovementContext context) {
            Direction d = context.contraption instanceof com.simibubi.create.content.contraptions.bearing.BearingContraption b ? b.getFacing() : Direction.fromAxisAndDirection(Axis.Y,
                    Direction.AxisDirection.POSITIVE);
            return Vec3.atLowerCornerOf(d.getNormal());
        }
    }
}
