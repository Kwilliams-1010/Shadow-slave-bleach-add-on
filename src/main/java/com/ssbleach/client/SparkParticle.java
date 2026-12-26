package com.ssbleach.client;

import com.ssbleach.fx.Spark;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

final class SparkParticle extends TextureSheetParticle {
    private final Spark.Kind kind;
    private final float full, spin, shine;

    private SparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, Spark s, SpriteSet sprites) {
        super(level, x, y, z);
        kind = s.kind();
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = kind != Spark.Kind.GLOW;
        float tone = kind == Spark.Kind.GLOW ? 1 : 0.86f + random.nextFloat() * 0.14f;
        rCol = (s.rgb() >> 16 & 255) / 255f * tone;
        gCol = (s.rgb() >> 8 & 255) / 255f * tone;
        bCol = (s.rgb() & 255) / 255f * tone;
        shine = Math.max(rCol, Math.max(gCol, bCol));
        full = s.size() * (kind == Spark.Kind.GLOW ? 0.2f : 0.075f) * (0.8f + random.nextFloat() * 0.4f);
        quadSize = full;
        lifetime = switch (kind) {
            case GLOW -> 9 + random.nextInt(9);
            case PETAL -> 16 + random.nextInt(22);
            case FLAKE -> 22 + random.nextInt(24);
        };
        roll = oRoll = random.nextFloat() * 6.28f;
        spin = (random.nextFloat() - 0.5f) * (kind == Spark.Kind.PETAL ? 0.5f : 0.12f);
        friction = 0.9f;
        gravity = kind == Spark.Kind.PETAL ? 0.05f : kind == Spark.Kind.FLAKE ? 0.03f : 0;
        alpha = kind == Spark.Kind.GLOW ? 0.9f : 1;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += onGround ? 0 : spin;
        if (kind != Spark.Kind.GLOW && !onGround) {
            xd += Math.sin((age + full * 900) * 0.3) * 0.004;
            zd += Math.cos((age + full * 700) * 0.27) * 0.004;
        }
    }

    @Override
    public float getQuadSize(float partial) {
        float t = (age + partial) / lifetime;
        return kind == Spark.Kind.GLOW ? full * (1 - t * t * 0.75f) : full * Math.min(1, (1 - t) * 4);
    }

    @Override
    public void render(com.mojang.blaze3d.vertex.VertexConsumer out, net.minecraft.client.Camera camera, float partial) {
        if (kind == Spark.Kind.GLOW) {
            float t = (age + partial) / lifetime;
            alpha = 0.9f * (1 - t * t);
        }
        super.render(out, camera, partial);
    }

    @Override
    protected int getLightColor(float partial) {
        // Light shines by itself. Darkness, which Ichigo has plenty of, doesn't.
        return kind == Spark.Kind.GLOW && shine > 0.3f ? LightTexture.FULL_BRIGHT : Math.max(super.getLightColor(partial), LightTexture.pack(9, 9));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<Spark> {
        @Override
        public Particle createParticle(Spark s, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SparkParticle(level, x, y, z, vx, vy, vz, s, sprites);
        }
    }
}
