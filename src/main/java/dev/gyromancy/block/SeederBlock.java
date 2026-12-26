package dev.gyromancy.block;

import dev.gyromancy.world.Currents;
import dev.gyromancy.net.Payloads.Fx;
import dev.gyromancy.net.Payloads.FxKind;
import java.util.ArrayList;
import net.neoforged.neoforge.network.PacketDistributor;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.world.Current;
import dev.gyromancy.world.Flow;
import dev.gyromancy.world.Flows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;

/**
 * The Geode Sower points a line at the three blocks in front of it. Calcite becomes budding amethyst, and budding amethyst grows fast.
 * Three of them together wake up as a geode, and Deep lines start there.
 */
public class SeederBlock extends DirectionalBlock implements EntityBlock, IWrenchable {
    private static final int SEED_TIME = 60, DEPTH = 3;

    public SeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends DirectionalBlock> codec() {
        return simpleCodec(SeederBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Stuff.SEEDER_ENTITY.get() ? (l, p, s, be) -> ((Entity) be).tick() : null;
    }

    public static class Entity extends BlockEntity implements IHaveGoggleInformation {
        private Current kind;
        private float strength, progress;
        /** Whether a geode is awake where it points. */
        private boolean awake;

        public Entity(BlockPos pos, BlockState state) {
            super(Stuff.SEEDER_ENTITY.get(), pos, state);
        }

        void tick() {
            Direction facing = getBlockState().getValue(FACING);
            if (level.isClientSide) {
                if (kind != null && level.random.nextInt(3) == 0) {
                    Vec3 dir = Vec3.atLowerCornerOf(facing.getNormal()), at = worldPosition.getCenter().add(dir.scale(0.55)).offsetRandom(level.random, 0.3F);
                    level.addParticle(new GlowOptions(GlowOptions.Look.SPARK, kind.color, 0.05F, 14), at.x, at.y, at.z, dir.x * 0.05, dir.y * 0.05, dir.z * 0.05);
                }
                return;
            }
            if ((level.getGameTime() + worldPosition.hashCode()) % 20 != 0)
                return;
            ServerLevel server = (ServerLevel) level;
            Flow flow = Flows.at(server, worldPosition, 5);
            Current now = flow == null ? null : flow.braid().lead();
            strength = flow == null ? 0 : flow.strength() * (flow.has(Current.VERDANT) ? 3 : flow.has(Current.DEEP) ? 1.5F : 1);
            // It reaches through what it has already sown.
            BlockPos calcite = null;
            List<BlockPos> sown = new ArrayList<>();
            for (int far = 1; far <= DEPTH && calcite == null; far++) {
                BlockPos p = worldPosition.relative(facing, far);
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.CALCITE))
                    calcite = p;
                else if (s.is(Blocks.BUDDING_AMETHYST))
                    sown.add(p);
                else
                    break;
            }
            if (now != null && calcite != null) {
                progress += strength;
                server.sendParticles(new GlowOptions(GlowOptions.Look.SHARD, 0xC79BFF, 0.07F, 20), calcite.getX() + 0.5, calcite.getY() + 0.5, calcite.getZ() + 0.5, 4, 0.35, 0.35, 0.35, 0.01);
                if (progress >= SEED_TIME) {
                    progress = 0;
                    level.setBlockAndUpdate(calcite, Blocks.BUDDING_AMETHYST.defaultBlockState());
                    level.playSound(null, calcite, Gyromancy.LEARN_SOUND.get(), SoundSource.BLOCKS, 0.7F, 1);
                }
            } else {
                progress = 0;
                for (int i = 0; now != null && !sown.isEmpty() && i < Math.round(6 * strength); i++) {
                    BlockPos p = sown.get(server.random.nextInt(sown.size()));
                    level.getBlockState(p).randomTick(server, p, server.random);
                }
            }
            if (now != null && !sown.isEmpty()) {
                BlockPos heart = sown.get(sown.size() / 2);
                boolean before = awake;
                if (Currents.awaken(server, heart))
                    wake(server, heart);
                awake = Currents.hasGeode(server, heart);
                if (awake != before)
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
            if (now != kind) {
                kind = now;
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
            setChanged();
        }

        /** Everyone around sees and hears it. */
        private static void wake(ServerLevel server, BlockPos heart) {
            Vec3 at = heart.getCenter();
            int color = Current.DEEP.color;
            PacketDistributor.sendToPlayersNear(server, null, at.x, at.y, at.z, 72, new Fx(FxKind.PILLAR, at.add(0, 0.5, 0), new Vec3(0, 1, 0), 1.6F, color, 0xFFFFFF, 40, true, List.of()));
            PacketDistributor.sendToPlayersNear(server, null, at.x, at.y, at.z, 72, new Fx(FxKind.BURST, at, new Vec3(0, 1, 0), 5, color, 0xF3DCFF, 30, true, List.of()));
            server.playSound(null, heart, Gyromancy.ZENITH_SOUND.get(), SoundSource.BLOCKS, 1.5F, 0.8F);
            for (var p : server.players())
                if (p.distanceToSqr(at) < 32 * 32)
                    p.displayClientMessage(Component.translatable("gyromancy.seeder.wakes"), true);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()).withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.literal("    ").append(kind == null ? Component.translatable("gyromancy.goggles.no_line").withStyle(ChatFormatting.RED) : kind.title()));
            BlockState front = level.getBlockState(worldPosition.relative(getBlockState().getValue(FACING)));
            tooltip.add(Component.literal("    ").append(Component.translatable(front.is(Blocks.CALCITE) ? "gyromancy.seeder.seeds" : front.is(Blocks.BUDDING_AMETHYST)
                    ? "gyromancy.seeder.grows" : "gyromancy.seeder.how")).withStyle(ChatFormatting.GRAY));
            int buds = Currents.buds(level, worldPosition.relative(getBlockState().getValue(FACING), 2));
            if (awake)
                tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.seeder.awake")).withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (buds > 0)
                tooltip.add(Component.literal("    ").append(Component.translatable("gyromancy.seeder.buds", Math.min(buds, Currents.BUDS), Currents.BUDS)).withStyle(ChatFormatting.LIGHT_PURPLE));
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putFloat("progress", progress);
            tag.putBoolean("awake", awake);
            if (kind != null)
                tag.putString("kind", kind.getSerializedName());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            progress = tag.getFloat("progress");
            awake = tag.getBoolean("awake");
            kind = Current.byName(tag.getString("kind"));
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
