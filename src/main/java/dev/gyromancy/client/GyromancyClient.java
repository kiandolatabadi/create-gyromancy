package dev.gyromancy.client;

import dev.gyromancy.Gyromancy;
import dev.gyromancy.Stuff;
import dev.gyromancy.client.entity.Creatures;
import dev.gyromancy.client.fx.BoltRenderer;
import dev.gyromancy.client.fx.DragonRenderer;
import dev.gyromancy.client.fx.Drama;
import dev.gyromancy.client.fx.Fx;
import dev.gyromancy.client.fx.GlowParticle;
import dev.gyromancy.client.fx.LegendRenderer;
import dev.gyromancy.client.fx.ZoneRenderer;
import dev.gyromancy.client.gui.GlyphToast;
import dev.gyromancy.client.gui.PageToast;
import dev.gyromancy.client.gui.GrimoireScreen;
import dev.gyromancy.client.ponder.Ponders;
import dev.gyromancy.item.CarouselItem;
import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.Payloads;
import dev.gyromancy.wand.GrimoireItem;
import dev.gyromancy.world.Braid;
import java.util.List;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client entry point: connects everything that draws, listens or opens a screen. */
@Mod(value = Gyromancy.ID, dist = Dist.CLIENT)
public final class GyromancyClient {
    public GyromancyClient(IEventBus bus, net.neoforged.fml.ModContainer mod) {
        Settings.register(mod);
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Gyromancy.SPELL_BOLT.get(), BoltRenderer::new);
            event.registerEntityRenderer(Gyromancy.SPELL_ZONE.get(), ZoneRenderer::new);
            event.registerEntityRenderer(Gyromancy.LEGEND_ENTITY.get(), LegendRenderer::new);
            event.registerEntityRenderer(Gyromancy.SPECTRAL_DRAGON.get(), DragonRenderer::new);
            event.registerBlockEntityRenderer(Gyromancy.SINGING_STAND_ENTITY.get(), SingingStandRenderer::new);
            event.registerBlockEntityRenderer(Gyromancy.SPELL_HUB_ENTITY.get(), WheelRenderer::new);
            event.registerBlockEntityRenderer(Gyromancy.READER_ENTITY.get(), ReaderRenderer::new);
            Renderers.register(event);
            Creatures.renderers(event);
        });
        bus.addListener(Creatures::layers);
        bus.addListener(Worn::add);
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Gyromancy.id("block/liquid_amethyst_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return Gyromancy.id("block/liquid_amethyst_flow");
            }
        }, Stuff.LIQUID_AMETHYST_TYPE.get()));
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            PonderIndex.addPlugin(new Ponders());
            Descriptions.register();
        }));
        bus.addListener((RegisterParticleProvidersEvent event) -> Gyromancy.PARTICLES_BY_LOOK.values().forEach(type ->
                event.registerSpriteSet(type.get(), sprites -> (GlowOptions o, net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z,
                                                                double dx, double dy, double dz) -> new GlowParticle(level, x, y, z, dx, dy, dz, o, sprites))));
        bus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.CROSSHAIR, Gyromancy.id("circle"), CastInput::drawHud));
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, Gyromancy.id("lens"), LensView::drawHud));
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerBelowAll(Gyromancy.id("drama"), Drama::drawHud));
        bus.addListener(WandRenderer::registerModels);
        bus.addListener(WheelRenderer::registerModels);
        bus.addListener(BloomRenderer::registerModels);
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return RuneRenderer.get();
            }
        }, Gyromancy.RUNE.get()));
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return WandRenderer.get();
            }
        }, Gyromancy.WAND.get(), Stuff.PRECISION_CAROUSEL.get(), Stuff.STURDY_CAROUSEL.get()));

        NeoForge.EVENT_BUS.addListener(CastInput::onFrame);
        NeoForge.EVENT_BUS.addListener(CastInput::onTurn);
        NeoForge.EVENT_BUS.addListener(StandWriter::onFrame);
        NeoForge.EVENT_BUS.addListener(StandWriter::onClick);
        NeoForge.EVENT_BUS.addListener(StandWriter::onTick);
        NeoForge.EVENT_BUS.addListener(StandRing::onRender);
        NeoForge.EVENT_BUS.addListener(LensView::onRender);
        NeoForge.EVENT_BUS.addListener(LensView::onTick);
        NeoForge.EVENT_BUS.addListener(Glide::onTick);
        NeoForge.EVENT_BUS.addListener(Melody::onTick);
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            // Sneak and scroll to turn a carousel.
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().getItem() instanceof CarouselItem && event.getScrollDeltaY() != 0) {
                PacketDistributor.sendToServer(new Payloads.Spin(event.getScrollDeltaY() < 0));
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(Fx::onTick);
        NeoForge.EVENT_BUS.addListener(Fx::onRender);
        NeoForge.EVENT_BUS.addListener(Drama::onTick);
        NeoForge.EVENT_BUS.addListener(Drama::onCamera);
        NeoForge.EVENT_BUS.addListener(Drama::onFog);
        NeoForge.EVENT_BUS.addListener(Drama::onDistance);
        NeoForge.EVENT_BUS.addListener(Drama::onSound);
        NeoForge.EVENT_BUS.addListener(Drama::onClick);

        GrimoireItem.open = () -> Minecraft.getInstance().setScreen(new GrimoireScreen());
        Gyromancy.client = new Gyromancy.ClientSide() {
            @Override
            public void fx(Payloads.Fx fx) {
                Fx.add(fx);
                Melody.hear(fx);
            }

            @Override
            public void felt(Payloads.Felt felt) {
                Glide.felt = new Braid(felt.bits());
            }

            @Override
            public void reveal(Payloads.Reveal reveal) {
                Fx.reveal(reveal);
            }

            @Override
            public void lines(Payloads.Lines lines) {
                LensView.receive(lines);
            }

            @Override
            public void opened(Payloads.Opened opened) {
                Minecraft.getInstance().getToasts().addToast(new PageToast(opened.names()));
            }

            @Override
            public void learned(Payloads.Learned learned) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null)
                    mc.player.playSound(Gyromancy.LEARN_SOUND.get(), 0.6F, 1);
                learned.glyphs().forEach(g -> mc.getToasts().addToast(new GlyphToast(g, learned.glyphs().size() > 4)));
            }
        };
    }
}
