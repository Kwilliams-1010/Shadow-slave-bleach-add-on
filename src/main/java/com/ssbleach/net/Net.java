package com.ssbleach.net;

import com.ssbleach.SsBleach;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.item.Asauchi;
import com.ssbleach.seireitei.Talk;
import com.ssbleach.zanpakuto.Quiz;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Screens to open and what people say, to the player; their answers and choices, back. */
public final class Net {
    private static final String VERSION = "3";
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

    private Net() {
    }

    public static void register() {
        registerTalk();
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
