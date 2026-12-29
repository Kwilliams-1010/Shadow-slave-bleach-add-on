package com.ssbleach.net;

import com.ssbleach.SsBleach;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.item.Asauchi;
import com.ssbleach.seireitei.Talk;
import com.ssbleach.zanpakuto.Quiz;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Screens to open and what people say, to the player; their answers and choices, back. */
public final class Net {
    private static final String VERSION = "16";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(SsBleach.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private record OpenQuiz() {
    }

    private record Answers(byte[] answers) {
        void write(FriendlyByteBuf b) {
            b.writeByteArray(answers);
        }

        static Answers read(FriendlyByteBuf b) {
            return new Answers(b.readByteArray(Quiz.QUESTIONS));
        }
    }

    private record Choose(int path) {
    }

    private record OpenTalk(int who, Talk.Page page) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(who);
            b.writeComponent(page.text());
            b.writeCollection(page.options(), (o, x) -> {
                o.writeUtf(x.id());
                o.writeComponent(x.label());
            });
        }

        static OpenTalk read(FriendlyByteBuf b) {
            return new OpenTalk(b.readVarInt(), new Talk.Page(b.readComponent(), b.readList(o -> new Talk.Option(o.readUtf(), o.readComponent()))));
        }
    }

    private record Reply(int who, String id) {
    }

    private record OpenKin(int is, int hint, boolean may, int[] deeds, int way, boolean own) {
    }

    private record ChooseKin(int which) {
    }

    private record UsePower() {
    }

    private record GoWithin() {
    }

    private record UseAce() {
    }

    /** A move, or one of the two releases: see Moves. */
    private record Press(int what) {
    }

    private record Look(long[] v) {
    }

    private record ShowKin(java.util.UUID who, int is, int look, int[] paint) {
    }

    /** Somebody's blade is showing itself. Its owner's camera goes with it; everyone else sees them raise it. */
    private record Scene(int who, int on, int length, int shots, int color, float yaw, String name, String meaning, String phrase, String tag, int tagColor) {
    }

    private record SceneOver(int who) {
    }

    private record SkipScene() {
    }

    /** What they know: how often each has been cast (or -1), and how long it still rests. */
    private record Known(int[] casts, int[] rests) {
    }

    private record Hush() {
    }

    private record OpenGlass(int[] v) {
    }

    private record Again(int boss, int level) {
    }

    private record Say(int which) {
    }

    private record Said(boolean really) {
    }

    /** Two Bankai pushing against each other: everything there is to draw it with, all at once. */
    public record Clashing(int a, int b, int length, int wins, float edge, int colorA, int colorB, int worldA, int worldB, int powerA, int powerB, Component nameA, Component nameB, Component bankaiA, Component bankaiB, Vec3 atA, Vec3 atB) {
        void write(FriendlyByteBuf o) {
            for (int i : new int[] {a, b, length, wins + 1, colorA, colorB, worldA, worldB, powerA, powerB}) {
                o.writeVarInt(i);
            }
            o.writeFloat(edge);
            for (Component c : new Component[] {nameA, nameB, bankaiA, bankaiB}) {
                o.writeComponent(c);
            }
            for (Vec3 v : new Vec3[] {atA, atB}) {
                o.writeDouble(v.x);
                o.writeDouble(v.y);
                o.writeDouble(v.z);
            }
        }

        static Clashing read(FriendlyByteBuf i) {
            int[] v = new int[10];
            for (int k = 0; k < v.length; k++) {
                v[k] = i.readVarInt();
            }
            float edge = i.readFloat();
            return new Clashing(v[0], v[1], v[2], v[3] - 1, edge, v[4], v[5], v[6], v[7], v[8], v[9], i.readComponent(), i.readComponent(), i.readComponent(), i.readComponent(),
                    new Vec3(i.readDouble(), i.readDouble(), i.readDouble()), new Vec3(i.readDouble(), i.readDouble(), i.readDouble()));
        }
    }

    private record ClashOver(int who) {
    }

    private static void registerClash() {
        CHANNEL.registerMessage(22, Clashing.class, Clashing::write, Clashing::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.ClashView.begin(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(23, ClashOver.class, (m, b) -> b.writeVarInt(m.who), b -> new ClashOver(b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.ClashView.over(m.who)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void clash(ServerPlayer to, Clashing c) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), c);
    }

    public static void clashOver(ServerPlayer to, int who) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), new ClashOver(who));
    }

    private static void registerSpells() {
        CHANNEL.registerMessage(20, OpenGlass.class, (m, b) -> b.writeVarIntArray(m.v), b -> new OpenGlass(b.readVarIntArray(64)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.GlassScreen.open(m.v)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(21, Again.class, (m, b) -> {
            b.writeVarInt(m.boss);
            b.writeVarInt(m.level);
        }, b -> new Again(b.readVarInt(), b.readVarInt()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.rematch.Rematches.choose(from, m.boss, m.level);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(15, Known.class, (m, b) -> {
            b.writeVarIntArray(m.casts);
            b.writeVarIntArray(m.rests);
        }, b -> new Known(b.readVarIntArray(64), b.readVarIntArray(64)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.SpellHud.know(m.casts, m.rests)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(16, Hush.class, (m, b) -> { }, b -> new Hush(), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.SpellHud.hush()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(17, Say.class, (m, b) -> b.writeVarInt(m.which), b -> new Say(b.readVarInt()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null && !com.ssbleach.magic.Spells.begin(from, m.which)) {
                    hush(from);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(18, Said.class, (m, b) -> b.writeBoolean(m.really), b -> new Said(b.readBoolean()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.magic.Spells.cast(from, m.really);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void spells(ServerPlayer sp, int[] casts, int[] rests) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new Known(casts, rests));
    }

    public static void hush(ServerPlayer sp) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new Hush());
    }

    public static void say(int which) {
        CHANNEL.sendToServer(new Say(which));
    }

    public static void said(boolean really) {
        CHANNEL.sendToServer(new Said(really));
    }

    private Net() {
    }

    public static void register() {
        registerTalk();
        registerKin();
        registerWithin();
        registerScenes();
        registerSpells();
        registerClash();
        CHANNEL.registerMessage(0, OpenQuiz.class, (m, b) -> { }, b -> new OpenQuiz(), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientQuiz::open));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Answers.class, Answers::write, Answers::read, (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    ZanpakutoEvents.answered(from, m.answers);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, Choose.class, (m, b) -> b.writeVarInt(m.path), b -> new Choose(b.readVarInt()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    Asauchi.choose(from, m.path);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void registerTalk() {
        CHANNEL.registerMessage(3, OpenTalk.class, OpenTalk::write, OpenTalk::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientQuiz.talk(m.who, m.page)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, Reply.class, (m, b) -> {
            b.writeVarInt(m.who);
            b.writeUtf(m.id, 200);
        }, b -> new Reply(b.readVarInt(), b.readUtf(200)), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    Talk.answer(from, m.who, m.id);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void registerKin() {
        CHANNEL.registerMessage(5, OpenKin.class, (m, b) -> {
            b.writeVarInt(m.is);
            b.writeVarInt(m.hint);
            b.writeBoolean(m.may);
            b.writeVarIntArray(m.deeds);
            b.writeVarInt(m.way);
            b.writeBoolean(m.own);
        }, b -> new OpenKin(b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarIntArray(6), b.readVarInt(), b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.ClientKin.open(m.is, m.hint, m.may, m.deeds, m.way, m.own)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, ChooseKin.class, (m, b) -> b.writeVarInt(m.which), b -> new ChooseKin(b.readVarInt()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.kin.Kindred.choose(from, m.which);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7, UsePower.class, (m, b) -> { }, b -> new UsePower(), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.kin.Kindred.power(from);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(8, ShowKin.class, (m, b) -> {
            b.writeUUID(m.who);
            b.writeVarInt(m.is);
            b.writeVarInt(m.look);
            b.writeVarIntArray(m.paint);
        }, b -> new ShowKin(b.readUUID(), b.readVarInt(), b.readVarInt(), b.readVarIntArray(5)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.ClientKin.show(m.who, m.is, m.look, m.paint)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void registerWithin() {
        CHANNEL.registerMessage(19, Look.class, (m, b) -> b.writeLongArray(m.v), b -> new Look(b.readLongArray(null, 32)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.MoveHud.look(m.v)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(10, Press.class, (m, b) -> b.writeVarInt(m.what), b -> new Press(b.readVarInt()), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.zanpakuto.Moves.press(from, m.what);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(9, GoWithin.class, (m, b) -> { }, b -> new GoWithin(), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    net.minecraft.network.chat.Component no = com.ssbleach.kin.Inside.begin(from);
                    if (no != null) {
                        from.displayClientMessage(no, false);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void registerScenes() {
        CHANNEL.registerMessage(14, UseAce.class, (m, b) -> { }, b -> new UseAce(), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null && from.isAlive()) {
                    com.ssbleach.zanpakuto.Ace.use(from);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(11, Scene.class, (m, b) -> {
            b.writeVarInt(m.who);
            b.writeVarInt(m.on);
            b.writeVarInt(m.length);
            b.writeVarInt(m.shots);
            b.writeInt(m.color);
            b.writeFloat(m.yaw);
            b.writeUtf(m.name);
            b.writeUtf(m.meaning);
            b.writeUtf(m.phrase);
            b.writeUtf(m.tag);
            b.writeInt(m.tagColor);
        }, b -> new Scene(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readInt(), b.readFloat(), b.readUtf(), b.readUtf(), b.readUtf(), b.readUtf(), b.readInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.SceneView.begin(m.who, m.on, m.length, m.shots, m.color, m.yaw, m.name, m.meaning, m.phrase, m.tag, m.tagColor)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(12, SceneOver.class, (m, b) -> b.writeVarInt(m.who), b -> new SceneOver(b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.ssbleach.client.SceneView.over(m.who)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(13, SkipScene.class, (m, b) -> { }, b -> new SkipScene(), (m, ctx) -> {
            ServerPlayer from = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (from != null) {
                    com.ssbleach.zanpakuto.Scenes.end(from);
                }
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void scene(ServerPlayer who, int on, int length, int shots, int color, float yaw, String name, String meaning, String phrase, String tag, int tagColor) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> who), new Scene(who.getId(), on, length, shots, color, yaw, name, meaning, phrase, tag, tagColor));
    }

    public static void sceneOver(ServerPlayer who) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> who), new SceneOver(who.getId()));
    }

    public static void skipScene() {
        CHANNEL.sendToServer(new SkipScene());
    }

    public static void useAce() {
        CHANNEL.sendToServer(new UseAce());
    }

    public static void glass(ServerPlayer sp, int[] look) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenGlass(look));
    }

    public static void again(int boss, int level) {
        CHANNEL.sendToServer(new Again(boss, level));
    }

    public static void press(int what) {
        CHANNEL.sendToServer(new Press(what));
    }

    public static void moves(ServerPlayer sp, long[] look) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new Look(look));
    }

    public static void goWithin() {
        CHANNEL.sendToServer(new GoWithin());
    }

    public static void openKin(ServerPlayer sp, int is, int hint, boolean may, int[] deeds, int way, boolean own) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenKin(is, hint, may, deeds, way, own));
    }

    /** To everyone who can see them, and to themselves. */
    public static void showKin(ServerPlayer who, int is, int look, int[] paint) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> who), new ShowKin(who.getUUID(), is, look, paint));
    }

    public static void showKinTo(ServerPlayer to, ServerPlayer who, int is, int look, int[] paint) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), new ShowKin(who.getUUID(), is, look, paint));
    }

    public static void chooseKin(int which) {
        CHANNEL.sendToServer(new ChooseKin(which));
    }

    public static void usePower() {
        CHANNEL.sendToServer(new UsePower());
    }

    public static void openTalk(ServerPlayer sp, int who, Talk.Page page) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenTalk(who, page));
    }

    public static void answer(int who, String id) {
        CHANNEL.sendToServer(new Reply(who, id));
    }

    public static void chooseAsauchi(int path) {
        CHANNEL.sendToServer(new Choose(path));
    }

    public static void openQuiz(ServerPlayer sp) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenQuiz());
    }

    public static void sendAnswers(byte[] answers) {
        CHANNEL.sendToServer(new Answers(answers));
    }
}
