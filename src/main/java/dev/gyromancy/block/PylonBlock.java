package dev.gyromancy.block;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.gyromancy.Stuff;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Catches a line and bends it to the next pylon. A wrench links them, in the direction of the current. */
public class PylonBlock extends Block implements EntityBlock, IWrenchable {

    public enum Size {
        ANDESITE(32, 1), BRASS(128, 2), STURDY(512, 6), PORTAL(0, 6);

        /** How far it bends a line, and how many currents it can braid. */
        public final int range, lines;

        Size(int range, int lines) {
            this.range = range;
            this.lines = lines;
        }
    }

    private static final VoxelShape SHAPE = Shapes.or(box(2, 0, 2, 14, 4, 14), box(5, 4, 5, 11, 16, 11));
    /** The pylon each player touched last with a wrench. */
    private static final Map<UUID, GlobalPos> LINKING = new HashMap<>();

    public static void forget() {
        LINKING.clear();
    }

    public final Size size;

    public PylonBlock(Size size, Properties properties) {
        super(properties);
        this.size = size;
        registerDefaultState(defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlazeBurnerBlock.HEAT_LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel() instanceof ServerLevel level))
            return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof PylonBlockEntity here))
            return InteractionResult.PASS;
        GlobalPos mine = GlobalPos.of(level.dimension(), context.getClickedPos()), from = LINKING.remove(player.getUUID());
        String answer;
        if (from == null) {
            LINKING.put(player.getUUID(), mine);
            answer = "from";
        } else if (from.equals(mine)) {
            here.unlink();
            answer = "unlinked";
        } else
            answer = here.link(level.getServer(), from);
        player.displayClientMessage(Component.translatable("gyromancy.pylon." + answer, size.range), true);
        level.playSound(null, context.getClickedPos(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, 1,
                answer.equals("linked") ? 1.4F : 0.9F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PylonBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Stuff.PYLON_ENTITY.get() ? (l, p, s, be) -> ((PylonBlockEntity) be).tick() : null;
    }
}
