package dev.gyromancy.spell;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.glyph.Glyph;
import dev.gyromancy.glyph.Journal;
import dev.gyromancy.glyph.Knowledge;
import dev.gyromancy.glyph.Unlocks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** What one player discovers, the others of the group know too, even those who come back tomorrow. */
public final class Sharing {
    private static final String GLYPH = "g:", PAGE = "j:", DEED = "a:";
    /** The group whose pool each player has already been given. */
    private static final Map<UUID, String> JOINED = new HashMap<>();
    private static boolean giving;

    static void forget() {
        JOINED.clear();
        giving = false;
    }

    /** Everything each group knows. */
    private static final class Pool extends SavedData {
        final Map<String, Set<String>> known = new HashMap<>();

        static Pool of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Pool::new, Pool::load), "gyromancy_shared");
        }

        private static Pool load(CompoundTag tag, HolderLookup.Provider registries) {
            Pool p = new Pool();
            for (String group : tag.getAllKeys())
                p.known.put(group, new TreeSet<>(tag.getList(group, Tag.TAG_STRING).stream().map(Tag::getAsString).toList()));
            return p;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            known.forEach((group, all) -> {
                ListTag list = new ListTag();
                all.forEach(s -> list.add(StringTag.valueOf(s)));
                tag.put(group, list);
            });
            return tag;
        }
    }

    /** The group of a player, or null when they discover on their own. */
    @Nullable
    private static String group(ServerPlayer p) {
        return switch (Rulebook.share()) {
            case ALONE -> null;
            case EVERYONE -> "everyone";
            case TEAM -> {
                String party = ModList.get().isLoaded("ftbteams") ? party(p) : null;
                yield party != null ? "party " + party : p.getTeam() != null ? "team " + p.getTeam().getName() : null;
            }
        };
    }

    /** The party of FTB Teams, without needing that mod to build this one. */
    @Nullable
    private static String party(ServerPlayer p) {
        try {
            Object api = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI").getMethod("api").invoke(null);
            Object manager = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API").getMethod("getManager").invoke(api);
            Object team = ((java.util.Optional<?>) Class.forName("dev.ftb.mods.ftbteams.api.TeamManager").getMethod("getTeamForPlayer", ServerPlayer.class).invoke(manager, p)).orElse(null);
            Class<?> kind = Class.forName("dev.ftb.mods.ftbteams.api.Team");
            return team == null || !(boolean) kind.getMethod("isPartyTeam").invoke(team) ? null : kind.getMethod("getId").invoke(team).toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ giving

    public static void glyphs(ServerPlayer p, Collection<Glyph> glyphs) {
        share(p, glyphs.stream().map(g -> GLYPH + g.getSerializedName()).toList());
    }

    public static void pages(ServerPlayer p, Collection<String> pages) {
        share(p, pages.stream().filter(s -> !s.startsWith(Journal.HINT)).map(s -> PAGE + s).toList());
    }

    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && counts(event.getAdvancement()))
            share(p, List.of(DEED + event.getAdvancement().id()));
    }

    private static boolean counts(AdvancementHolder a) {
        return a.id().getNamespace().equals(Gyromancy.ID) || Rulebook.shareAdvancements() && a.value().display().isPresent();
    }

    private static void share(ServerPlayer p, List<String> what) {
        if (giving || what.isEmpty() || p instanceof FakePlayer)
            return;
        String group = group(p);
        if (group == null)
            return;
        Pool pool = Pool.of(p.server);
        List<String> fresh = what.stream().filter(pool.known.computeIfAbsent(group, g -> new TreeSet<>())::add).toList();
        if (fresh.isEmpty())
            return;
        pool.setDirty();
        for (ServerPlayer o : List.copyOf(p.server.getPlayerList().getPlayers()))
            if (o != p && group.equals(group(o)))
                give(o, fresh);
    }

    // ------------------------------------------------------------------ receiving

    private static void give(ServerPlayer p, Collection<String> what) {
        giving = true;
        GameRules.BooleanValue loud = p.server.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS);
        boolean was = loud.get();
        loud.set(false, null);
        try {
            List<Glyph> glyphs = new ArrayList<>();
            Set<String> pages = new LinkedHashSet<>();
            for (String s : what) {
                String name = s.substring(2);
                if (s.startsWith(GLYPH))
                    Glyph.awake().stream().filter(g -> g.getSerializedName().equals(name)).forEach(glyphs::add);
                else if (s.startsWith(PAGE))
                    pages.add(name);
                else {
                    AdvancementHolder a = p.server.getAdvancements().get(ResourceLocation.parse(name));
                    if (a != null && counts(a) && !p.getAdvancements().getOrStartProgress(a).isDone())
                        for (String criterion : a.value().criteria().keySet())
                            p.getAdvancements().award(a, criterion);
                }
            }
            Unlocks.teach(p, glyphs);
            Journal.learn(p, pages);
        } finally {
            loud.set(was, null);
            giving = false;
        }
    }

    /** Whoever joins a group brings what they know, and receives the rest. */
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 100 != 40)
            return;
        String group = group(p);
        if (group == null) {
            JOINED.remove(p.getUUID());
            return;
        }
        if (group.equals(JOINED.put(p.getUUID(), group)))
            return;
        List<String> mine = new ArrayList<>();
        Knowledge.of(p).unlocked().forEach(g -> mine.add(GLYPH + g.getSerializedName()));
        Journal.of(p).open().stream().filter(s -> !s.startsWith(Journal.HINT)).forEach(s -> mine.add(PAGE + s));
        for (AdvancementHolder a : p.server.getAdvancements().getAllAdvancements())
            if (counts(a) && p.getAdvancements().getOrStartProgress(a).isDone())
                mine.add(DEED + a.id());
        share(p, mine);
        give(p, List.copyOf(Pool.of(p.server).known.getOrDefault(group, Set.of())));
    }

    public static void onLeave(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        JOINED.remove(event.getEntity().getUUID());
    }

    private Sharing() {}
}
