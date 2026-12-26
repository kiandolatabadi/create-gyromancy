package dev.gyromancy.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Knowledge;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Commands for trying things out, for operators and worlds with cheats: /gyromancy glyphs all, /gyromancy find wind. */
public final class Guide {
    private static final int FAR = 1600, STEP = 12;

    public static void register(RegisterCommandsEvent event) {
        List<String> places = new ArrayList<>(List.of("confluence"));
        for (Current c : Current.PURE)
            places.add(c.name().toLowerCase(Locale.ROOT));
        event.getDispatcher().register(Commands.literal("gyromancy").requires(s -> s.hasPermission(2))
                .then(Commands.literal("glyphs")
                        .then(Commands.literal("all").executes(c -> learn(c, Glyph.awake())))
                        .then(Commands.literal("none").executes(c -> learn(c, List.of()))))
                .then(Commands.literal("find").then(Commands.argument("what", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(places, b)).executes(Guide::find))));
    }

    private static int learn(CommandContext<CommandSourceStack> c, List<Glyph> all) throws CommandSyntaxException {
        c.getSource().getPlayerOrException().setData(Gyromancy.KNOWLEDGE, new Knowledge(all, all));
        c.getSource().sendSuccess(() -> Component.translatable("gyromancy.command.glyphs", all.size()), false);
        return all.size();
    }

    private static int find(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        String what = StringArgumentType.getString(c, "what");
        BlockPos found = what.equals("confluence") ? Ruins.confluence(player.serverLevel(), player.blockPosition()).above(3).south(8) : line(player, what);
        if (found == null) {
            c.getSource().sendFailure(Component.translatable("gyromancy.command.nothing", what));
            return 0;
        }
        String go = "/tp @s " + found.getX() + " " + found.getY() + " " + found.getZ();
        c.getSource().sendSuccess(() -> Component.translatable("gyromancy.command.found", what, Component.literal(found.toShortString()).withStyle(s -> s.withColor(ChatFormatting.LIGHT_PURPLE).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, go)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(go))))), false);
        return 1;
    }

    private static BlockPos line(ServerPlayer player, String what) {
        for (Current kind : Current.PURE)
            if (kind.name().equalsIgnoreCase(what))
                return kind == Current.DEEP ? Currents.closestGeode(player.serverLevel(), player.blockPosition()) : MapLines.closest(player.serverLevel(), kind, player.blockPosition(), FAR, STEP);
        return null;
    }

    private Guide() {}
}
