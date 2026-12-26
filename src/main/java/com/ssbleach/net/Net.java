package com.ssbleach.net;

import com.ssbleach.SsBleach;
import com.ssbleach.client.ClientQuiz;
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

/** Two messages: "open the quiz" to the player, and their answers back. */
public final class Net {
    private static final String VERSION = "1";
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
    }

    public static void openQuiz(ServerPlayer sp) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenQuiz());
    }

    public static void sendAnswers(byte[] answers) {
        CHANNEL.sendToServer(new Answers(answers));
    }
}
