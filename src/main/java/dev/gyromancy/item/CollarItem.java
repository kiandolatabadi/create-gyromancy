package dev.gyromancy.item;

import com.mojang.serialization.Codec;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.gyromancy.Stuff;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Slips onto one Create machine and makes it better than Create alone can. */
public class CollarItem extends Item {
    public enum Grade implements StringRepresentable {
        BRASS(1, 1), PRECISION(2, 1), STURDY(3, 0.25F);

        /** Extra work each tick, and the share of its stress that remains. */
        public final int extra;
        public final float stress;

        Grade(int extra, float stress) {
            this.extra = extra;
            this.stress = stress;
        }

        public static final Codec<Grade> CODEC = StringRepresentable.fromEnum(Grade::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Grade grade;

    public CollarItem(Grade grade, Properties properties) {
        super(properties);
        this.grade = grade;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof KineticBlockEntity machine) || machine instanceof GeneratingKineticBlockEntity)
            return InteractionResult.PASS;
        if (context.getLevel().isClientSide)
            return InteractionResult.SUCCESS;
        if (machine.hasData(Stuff.COLLAR.get())) {
            if (machine.getData(Stuff.COLLAR.get()) == grade)
                return InteractionResult.FAIL;
            Collars.drop(machine);
        }
        machine.setData(Stuff.COLLAR.get(), grade);
        machine.setChanged();
        Collars.watch(machine);
        if (context.getPlayer() != null)
            context.getItemInHand().consume(1, context.getPlayer());
        context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.BLOCKS, 1, 1.2F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gyromancy.collar.speed", grade.extra + 1).withStyle(ChatFormatting.GOLD));
        if (grade.stress < 1)
            lines.add(Component.translatable("item.gyromancy.collar.stress", Math.round(100 - grade.stress * 100)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.gyromancy.collar.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
