package com.ssbleach.fx;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ssbleach.SsBleach;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The add-on's own particles, drawn soft instead of in squares: a point of light, a petal and a snowflake, in any colour and size. */
public record Spark(Kind kind, int rgb, float size) implements ParticleOptions {
    public enum Kind { GLOW, PETAL, FLAKE, FLAME, SHARD }

    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SsBleach.ID);
    public static final RegistryObject<Type> GLOW = TYPES.register("glow", () -> new Type(Kind.GLOW));
    public static final RegistryObject<Type> PETAL = TYPES.register("petal", () -> new Type(Kind.PETAL));
    public static final RegistryObject<Type> FLAKE = TYPES.register("flake", () -> new Type(Kind.FLAKE));

    public static final RegistryObject<Type> FLAME = TYPES.register("flame", () -> new Type(Kind.FLAME));
    public static final RegistryObject<Type> SHARD = TYPES.register("shard", () -> new Type(Kind.SHARD));

    public static Spark glow(int rgb, float size) {
        return new Spark(Kind.GLOW, rgb, size);
    }

    public static Spark petal(int rgb, float size) {
        return new Spark(Kind.PETAL, rgb, size);
    }

    public static Spark flake(int rgb, float size) {
        return new Spark(Kind.FLAKE, rgb, size);
    }

    /** A tongue of fire. It has its own colours. */
    public static Spark flame(float size) {
        return new Spark(Kind.FLAME, 0xFFFFFF, size);
    }

    public static Spark shard(int rgb, float size) {
        return new Spark(Kind.SHARD, rgb, size);
    }

    @Override
    public ParticleType<?> getType() {
        return switch (kind) {
            case GLOW -> GLOW.get();
            case PETAL -> PETAL.get();
            case FLAKE -> FLAKE.get();
            case FLAME -> FLAME.get();
            case SHARD -> SHARD.get();
        };
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf b) {
        b.writeInt(rgb);
        b.writeFloat(size);
    }

    @Override
    public String writeToString() {
        return ForgeRegistries.PARTICLE_TYPES.getKey(getType()) + " " + rgb + " " + size;
    }

    public static final class Type extends ParticleType<Spark> {
        private final Codec<Spark> codec;

        Type(Kind kind) {
            super(true, new Deserializer<>() {
                @Override
                public Spark fromCommand(ParticleType<Spark> t, StringReader r) throws CommandSyntaxException {
                    r.expect(' ');
                    int rgb = r.readInt();
                    r.expect(' ');
                    return new Spark(kind, rgb, r.readFloat());
                }

                @Override
                public Spark fromNetwork(ParticleType<Spark> t, FriendlyByteBuf b) {
                    return new Spark(kind, b.readInt(), b.readFloat());
                }
            });
            codec = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("rgb").forGetter(Spark::rgb), Codec.FLOAT.fieldOf("size").forGetter(Spark::size)).apply(i, (c, s) -> new Spark(kind, c, s)));
        }

        @Override
        public Codec<Spark> codec() {
            return codec;
        }
    }
}
