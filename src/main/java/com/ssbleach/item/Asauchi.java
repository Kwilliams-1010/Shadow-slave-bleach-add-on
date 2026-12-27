package com.ssbleach.item;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Aizen;
import com.ssbleach.captain.Byakuya;
import com.ssbleach.captain.Hitsugaya;
import com.ssbleach.captain.Yamamoto;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.ichigo.Ichigo;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** A nameless blade that can still become a great one: it gives you one of the add-on's Aspects. */
public class Asauchi extends Item {
    /** An Aspect, the Memory that goes with it (or null: some fight with your own zanpakutō), and its colour. Add new ones at the end: the number is what the screen sends. */
    public record Path(ResourceLocation aspect, @Nullable ResourceLocation blade, int color) {
        public Rank rank() {
            return com.shadowslavemod.api.aspect.AspectRegistryApi.rankOf(aspect);
        }

        /** The weakest soul that could carry it: two ranks below the Aspect itself. */
        public Rank needs() {
            return Rank.values()[Math.max(Rank.SLEEPER.ordinal(), rank().ordinal() - 2)];
        }
    }

    public static final List<Path> PATHS = java.util.stream.Stream.concat(java.util.stream.Stream.of(new Path(Ichigo.ASPECT, Ichigo.ZANGETSU, 0x5CC4FF), new Path(Byakuya.ASPECT, Byakuya.SENBONZAKURA, 0xFFB3D1), new Path(Hitsugaya.ASPECT, Hitsugaya.HYORINMARU, 0xBFE8FF), new Path(Yamamoto.ASPECT, Yamamoto.RYUJIN_JAKKA, 0xFF8A3C), new Path(Aizen.ASPECT, Aizen.KYOKA, 0xC9A6FF)),
            com.ssbleach.office.Offices.ALL.stream().map(c -> new Path(c.id, null, c.color))).toList();

    public Asauchi(Properties p) {
        super(p);
    }

    /** @return the reason this one won't work for them, or null */
    protected String refuses(ServerPlayer sp) {
        return null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientQuiz::openAsauchi);
        }
        return InteractionResultHolder.success(p.getItemInHand(hand));
    }

    /** The player said yes. Everything is checked again here: the screen can't be trusted. */
    public static boolean choose(ServerPlayer sp, int path) {
        ItemStack s = sp.getMainHandItem().getItem() instanceof Asauchi ? sp.getMainHandItem() : sp.getOffhandItem();
        if (!(s.getItem() instanceof Asauchi) || path < 0 || path >= PATHS.size()) {
            return false;
        }
        Path to = PATHS.get(path);
        String no = !PlayerSoulApi.rank(sp).atLeast(Rank.SLEEPER) ? "item.ssbleach.asauchi.rank" : to.aspect.equals(PlayerSoulApi.aspect(sp)) ? "item.ssbleach.asauchi.same" : ((Asauchi) s.getItem()).refuses(sp);
        if (no == null && !PlayerSoulApi.rank(sp).atLeast(to.needs())) {
            sp.displayClientMessage(Component.translatable("item.ssbleach.asauchi.weak", Component.translatable("aspect_rank.shadowslave." + to.rank().id()), Component.translatable(to.needs().translationKey())), true);
            return false;
        }
        if (no != null || !PlayerSoulApi.setAspect(sp, to.aspect)) {
            sp.displayClientMessage(Component.translatable(no != null ? no : "item.ssbleach.asauchi.refused"), true);
            return false;
        }
        s.shrink(1);
        if (to.blade != null) {
            ShadowSlaveApi.grantMemory(sp, to.blade, 1);
        }
        sp.serverLevel().sendParticles(SlashWave.dust(to.color, 2), sp.getX(), sp.getY() + 1, sp.getZ(), 90, 0.8, 1.2, 0.8, 0);
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4f, 0.7f);
        sp.sendSystemMessage(Component.translatable("item.ssbleach.asauchi.done", Component.translatable("aspect." + to.aspect.getNamespace() + "." + to.aspect.getPath())));
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.asauchi.desc").withStyle(ChatFormatting.GRAY));
    }
}
