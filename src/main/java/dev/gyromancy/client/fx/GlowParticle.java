package dev.gyromancy.client.fx;

import dev.gyromancy.net.GlowOptions;
import dev.gyromancy.net.GlowOptions.Look;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

/** A coloured, glowing speck. The look decides how it moves. */
public class GlowParticle extends TextureSheetParticle {
    private final Look look;
    private final SpriteSet sprites;
    private final float size, sway;

    public GlowParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, GlowOptions options, SpriteSet sprites) {
        super(level, x, y, z);
        look = options.look();
        this.sprites = sprites;
        size = quadSize = options.size();
        sway = random.nextFloat() * Mth.TWO_PI;
        lifetime = Math.max(4, Math.round(options.life() * (0.75F + random.nextFloat() * 0.5F)));
        xd = dx;
        yd = dy;
        zd = dz;
        float shade = 0.85F + random.nextFloat() * 0.15F;
        setColor((options.color() >> 16 & 255) / 255F * shade, (options.color() >> 8 & 255) / 255F * shade, (options.color() & 255) / 255F * shade);
        gravity = switch (look) {
            case EMBER -> -0.06F;
            case FLAKE -> 0.05F;
            case DROP -> 0.6F;
            case SHARD -> 0.7F;
            case LEAF -> 0.03F;
            case SMOKE -> -0.03F;
            default -> 0;
        };
        friction = look == Look.SHARD || look == Look.DROP ? 0.96F : 0.88F;
        hasPhysics = look == Look.SHARD || look == Look.DROP;
        roll = oRoll = look == Look.LEAF || look == Look.SHARD || look == Look.FLAKE ? sway : 0;
        if (look == Look.MOTE)
            pickSprite(sprites);
        else
            setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        if (look == Look.LEAF || look == Look.FLAKE) {
            xd += Mth.sin(age * 0.25F + sway) * 0.003;
            zd += Mth.cos(age * 0.21F + sway) * 0.003;
            roll += 0.09F;
        } else if (look == Look.SHARD && !onGround) {
            roll += 0.25F;
        }
        if (look != Look.MOTE)
            setSpriteFromAge(sprites);
    }

    @Override
    public float getQuadSize(float partial) {
        float t = (age + partial) / lifetime;
        return size * (look == Look.MOTE ? Mth.sin(Mth.PI * Mth.clamp(t, 0, 1)) : t < 0.1F ? 0.5F + t * 5 : 1 - 0.4F * t);
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
