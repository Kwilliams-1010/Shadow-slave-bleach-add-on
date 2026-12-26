package com.ssbleach.net;

import com.ssbleach.SsBleach;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.item.Asauchi;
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

/** "Open the quiz" to the player; their answers, and what they chose for the Asauchi, back. */
public final class Net {
    private static final String VERSION = "2";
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

    private Net() {
    }

    public static void register() {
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
