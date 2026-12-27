package dev.gyromancy.block;

import dev.gyromancy.Stuff;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.world.Ruins;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An old pylon of the sky. Its lights still leave towards the Confluence. */
public class SkyBeaconBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 16, 12);

    public SkyBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            BlockPos ruin = Ruins.confluence(server, pos);
            if (player instanceof net.minecraft.server.level.ServerPlayer climber)
                dev.gyromancy.glyph.Unlocks.award(climber, "beacon");
            player.displayClientMessage(Component.translatable("gyromancy.beacon.points", Math.round(Math.sqrt(ruin.distSqr(pos))), ruin.getY()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == Stuff.SKY_BEACON_ENTITY.get() ? (l, p, s, be) -> ((Entity) be).tick() : null;
    }

    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.SKY_BEACON_ENTITY.get(), pos, state);
        }

        void tick() {
            if (!(level instanceof ServerLevel server) || level.getGameTime() % 3 != 0)
                return;
            Vec3 from = worldPosition.getCenter().add(0, 0.7, 0), way = Ruins.confluence(server, worldPosition).getCenter().subtract(from).normalize();
            Vec3 at = from.add(way.scale(level.random.nextDouble() * 24)).offsetRandom(level.random, 0.4F);
            server.sendParticles(new GlowOptions(GlowOptions.Look.SPARK, 0xFFF1C0, 0.14F, 40), at.x, at.y, at.z, 0, way.x, way.y, way.z, 0.5);
        }
    }
}
