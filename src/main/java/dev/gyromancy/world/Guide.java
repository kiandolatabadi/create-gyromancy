package dev.gyromancy.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Journal;
import dev.gyromancy.glyph.Knowledge;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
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
                .then(Commands.literal("everything").executes(Guide::everything))
                .then(Commands.literal("arena")
                        .then(Commands.literal("save").then(Commands.argument("from", BlockPosArgument.blockPos()).then(Commands.argument("to", BlockPosArgument.blockPos()).executes(c -> {
                            int n = Arena.remember(c.getSource().getLevel(), BlockPosArgument.getBlockPos(c, "from"), BlockPosArgument.getBlockPos(c, "to"));
                            if (n < 0)
                                c.getSource().sendFailure(Component.translatable("gyromancy.command.arena_big", Arena.MOST));
                            else
                                c.getSource().sendSuccess(() -> Component.translatable("gyromancy.command.arena_saved", n), false);
                            return Math.max(0, n);
                        }))))
                        .then(Commands.literal("reset").executes(c -> {
                            boolean done = Arena.reset(c.getSource().getLevel());
                            if (done)
                                c.getSource().sendSuccess(() -> Component.translatable("gyromancy.command.arena_reset"), false);
                            else
                                c.getSource().sendFailure(Component.translatable("gyromancy.command.arena_none"));
                            return done ? 1 : 0;
                        })))
                .then(Commands.literal("find").then(Commands.argument("what", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(places, b)).executes(Guide::find))));
    }

    private static int learn(CommandContext<CommandSourceStack> c, List<Glyph> all) throws CommandSyntaxException {
        c.getSource().getPlayerOrException().setData(Gyromancy.KNOWLEDGE, new Knowledge(all, all));
        c.getSource().sendSuccess(() -> Component.translatable("gyromancy.command.glyphs", all.size()), false);
        return all.size();
    }

    /** Every glyph, spell, current, feat and page. */
    private static int everything(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        learn(c, Glyph.awake());
        List<String> all = new ArrayList<>();
        for (dev.gyromancy.spell.Reaction r : dev.gyromancy.spell.Reaction.values())
            all.add(r.known());
        for (Current k : Current.values())
            all.add("current." + k.getSerializedName());
        for (dev.gyromancy.spell.Legend l : dev.gyromancy.spell.Legend.values()) {
            all.add(l.earned());
            all.add(l.known());
        }
        for (Journal.Chapter chapter : Journal.chapters()) {
            all.add(chapter.id());
            chapter.pages().forEach(p -> all.add(p.name()));
        }
        Journal.learn(c.getSource().getPlayerOrException(), all);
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
