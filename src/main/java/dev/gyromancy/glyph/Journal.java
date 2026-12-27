package dev.gyromancy.glyph;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import dev.gyromancy.Gyromancy;
import dev.gyromancy.net.Payloads.Opened;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Odile's journal, at the bottom of the grimoire: chapters that open one after the other, and a page for everything there is.
 * A page opens when its thing is held once, its creature met once, or its deed done. The list comes from journal.json, written with the texts.
 */
public record Journal(List<String> open) {
    public static final Journal NONE = new Journal(List.of());
    public static final Codec<Journal> CODEC = Codec.STRING.listOf().xmap(Journal::new, Journal::open);
    public static final StreamCodec<RegistryFriendlyByteBuf, Journal> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(1024)).map(Journal::new, Journal::open).cast();
    /** A glyph whose riddle can be read: "hint." and its name. Nobody is told, the page just isn't blank any more. */
    public static final String HINT = "hint.";
    private static final int EVERY = 20, RIDDLES = 4;
    private static final double MET = 14;

    /** What opens a page. */
    public enum Key { ITEM, SEEN, DEED }

    /** @param deed what opens it, empty for the first one @param color the color of its tab */
    public record Chapter(String id, String deed, int color, List<Page> pages) {
        public String key() {
            return "journal.gyromancy." + id;
        }
    }

    /** @param things the items that open it, or the name of the creature or the deed */
    public record Page(String chapter, String id, Item icon, Key by, List<String> things) {
        public String key() {
            return "journal.gyromancy." + chapter + "." + id;
        }

        public String name() {
            return chapter + "." + id;
        }

        /** The items it speaks about. */
        public List<Item> items() {
            return by == Key.ITEM ? things.stream().map(Journal::item).toList() : List.of();
        }
    }

    private static List<Chapter> chapters;

    public static List<Chapter> chapters() {
        if (chapters == null)
            chapters = load();
        return chapters;
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Gyromancy.id(name));
    }

    private static List<Chapter> load() {
        List<Chapter> all = new ArrayList<>();
        try (Reader in = new InputStreamReader(Objects.requireNonNull(Journal.class.getResourceAsStream("/data/gyromancy/journal.json")), StandardCharsets.UTF_8)) {
            for (JsonElement c : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject chapter = c.getAsJsonObject();
                String id = chapter.get("id").getAsString();
                List<Page> pages = new ArrayList<>();
                for (JsonElement p : chapter.getAsJsonArray("pages")) {
                    JsonObject page = p.getAsJsonObject();
                    JsonArray by = page.getAsJsonArray("things");
                    pages.add(new Page(id, page.get("id").getAsString(), item(page.get("icon").getAsString()), Key.valueOf(page.get("by").getAsString()),
                            by.asList().stream().map(JsonElement::getAsString).toList()));
                }
                all.add(new Chapter(id, chapter.get("deed").getAsString(), chapter.get("color").getAsInt(), List.copyOf(pages)));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return List.copyOf(all);
    }

    // ------------------------------------------------------------------ what a player has opened

    public static Journal of(Player player) {
        return player.getData(Gyromancy.JOURNAL);
    }

    public static boolean open(Player player, Chapter chapter) {
        return player.isCreative() || chapter.deed.isEmpty() || of(player).open.contains(chapter.id);
    }

    public static boolean open(Player player, Page page) {
        return player.isCreative() || of(player).open.contains(page.name());
    }

    /** Whether a player has discovered something: "spell.", "current.", "feat.", "legend." or "hint.", and its name. */
    public static boolean knows(Player player, String what) {
        return player.isCreative() || of(player).open.contains(what);
    }

    /** Writes new discoveries down, tells the player, and whoever shares theirs. */
    public static void learn(ServerPlayer player, java.util.Collection<String> what) {
        Set<String> known = new TreeSet<>(of(player).open);
        List<String> fresh = what.stream().filter(known::add).toList();
        if (fresh.isEmpty())
            return;
        player.setData(Gyromancy.JOURNAL, new Journal(List.copyOf(known)));
        List<String> loud = fresh.stream().filter(s -> !s.startsWith(HINT)).toList();
        if (!loud.isEmpty()) {
            if (player.connection != null)
                PacketDistributor.sendToPlayer(player, new Opened(loud));
            dev.gyromancy.spell.Sharing.pages(player, loud);
        }
    }

    /** Once a second: what is carried, who is near, and what has been done. */
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.tickCount % EVERY == 7 && player.isAlive())
            look(player);
    }

    public static void look(ServerPlayer player) {
        Set<String> known = new TreeSet<>(of(player).open);
        List<String> fresh = new ArrayList<>();
        for (Chapter c : chapters()) {
            if (!c.deed.isEmpty() && !known.contains(c.id) && done(player, c.deed))
                fresh.add(c.id);
            for (Page p : c.pages)
                if (!known.contains(p.name()) && opens(player, p))
                    fresh.add(p.name());
        }
        for (dev.gyromancy.spell.Legend l : dev.gyromancy.spell.Legend.values())
            if (!known.contains(l.earned()) && done(player, l.feat))
                fresh.add(l.earned());
        riddles(player, known, fresh);
        learn(player, fresh);
    }

    /** The riddle of a glyph can be read when the advancement before it is done, or when there would be too few left to look for. */
    private static void riddles(ServerPlayer player, Set<String> known, List<String> fresh) {
        int open = 0;
        List<Glyph> far = new ArrayList<>();
        for (Glyph g : Glyph.awake()) {
            if (Knowledge.of(player).unlocked().contains(g))
                continue;
            if (known.contains(HINT + g.getSerializedName())) {
                open++;
                continue;
            }
            AdvancementHolder a = player.server.getAdvancements().get(g.advancement);
            ResourceLocation before = a == null ? null : a.value().parent().orElse(null);
            if (a == null || before == null || done(player, before)) {
                fresh.add(HINT + g.getSerializedName());
                open++;
            } else
                far.add(g);
        }
        for (int i = 0; open < RIDDLES && i < far.size(); i++, open++)
            fresh.add(HINT + far.get(i).getSerializedName());
    }

    private static boolean opens(ServerPlayer player, Page page) {
        return switch (page.by) {
            case ITEM -> page.items().stream().anyMatch(i -> had(player, i));
            case SEEN -> {
                var type = BuiltInRegistries.ENTITY_TYPE.get(Gyromancy.id(page.things.getFirst()));
                yield !player.level().getEntities(player, player.getBoundingBox().inflate(MET), (Entity e) -> e.getType() == type).isEmpty();
            }
            case DEED -> done(player, page.things.getFirst());
        };
    }

    /** Carried now, or made or picked up long before the journal existed. */
    private static boolean had(ServerPlayer player, Item item) {
        return player.getInventory().hasAnyMatching((ItemStack s) -> s.is(item))
                || player.getStats().getValue(Stats.ITEM_CRAFTED.get(item)) > 0 || player.getStats().getValue(Stats.ITEM_PICKED_UP.get(item)) > 0;
    }

    private static boolean done(ServerPlayer player, String deed) {
        return done(player, Gyromancy.id("deeds/" + deed));
    }

    private static boolean done(ServerPlayer player, ResourceLocation id) {
        AdvancementHolder a = player.server.getAdvancements().get(id);
        return a != null && player.getAdvancements().getOrStartProgress(a).isDone();
    }
}
