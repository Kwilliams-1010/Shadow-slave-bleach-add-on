package com.ssbleach.palace;

import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.palace.Skyhold.Isle;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Town;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lets the tests look at what the palace keeps to itself. */
public final class PalaceProbe {
    private PalaceProbe() {
    }

    private static boolean solid(int x, int y, int z) {
        BlockState s = Skyhold.at(x, y, z);
        return s != null && !s.is(ModBlocks.WARM_SPRING.get()) && !s.is(ModBlocks.COLD_SPRING.get()) && !(s.getBlock() instanceof SlabBlock);
    }

    private static boolean slab(int x, int y, int z) {
        BlockState s = Skyhold.at(x, y, z);
        return s != null && s.getBlock() instanceof SlabBlock;
    }

    /** Somebody's feet can be in this block. */
    private static boolean stand(int x, int y, int z) {
        BlockState under = Skyhold.at(x, y - 1, z);
        return !solid(x, y, z) && !solid(x, y + 1, z) && !slab(x, y + 1, z) && (slab(x, y, z) || under != null && !(under.getBlock() instanceof SlabBlock) || slab(x, y, z));
    }

    /** Everywhere you can walk to from here, a jump of one block at most. */
    private static Set<BlockPos> walk(Vec3 from) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(BlockPos.containing(from));
        seen.add(next.peek());
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (int k = 0; k < 4; k++) {
                int x = p.getX() + (k == 0 ? 1 : k == 1 ? -1 : 0), z = p.getZ() + (k == 2 ? 1 : k == 3 ? -1 : 0);
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos q = new BlockPos(x, p.getY() + dy, z);
                    if (stand(q.getX(), q.getY(), q.getZ())) {
                        if (dy == 1 && solid(p.getX(), p.getY() + 2, p.getZ())) {
                            continue;
                        }
                        if (seen.add(q)) {
                            next.add(q);
                        }
                        break;
                    }
                    if (solid(x, p.getY() + dy, z) && dy <= 0) {
                        break;
                    }
                }
            }
        }
        return seen;
    }

    private static boolean near(Set<BlockPos> all, Vec3 at) {
        BlockPos c = BlockPos.containing(at);
        return BlockPos.betweenClosedStream(c.offset(-1, -1, -1), c.offset(1, 1, 1)).anyMatch(all::contains);
    }

    public static void run(BiConsumer<String, Boolean> check, ServerLevel w, ServerPlayer sp) {
        Set<BlockPos> out = walk(Skyhold.ARRIVAL);
        for (Isle i : Isle.values()) {
            check.accept("you can walk to " + Trials.flag(i), near(out, i.middle().add(i == Isle.LOOM ? -8 : 0, 0, i == Isle.FEAST ? 4 : i == Isle.SPRINGS ? 7 : 0)));
        }
        check.accept("and to the great door", near(out, new Vec3(0.5, Skyhold.G, 17.5)));
        check.accept("but not through it", !near(out, new Vec3(0.5, Skyhold.G, 11.5)) && !near(out, Skyhold.THRONE));
        Set<BlockPos> in = walk(new Vec3(0.5, Skyhold.G, 12.5));
        check.accept("from inside you can get to the king", near(in, Skyhold.THRONE) && near(in, new Vec3(0.5, Skyhold.G, -29.5)));
        check.accept("and not out again except by the door", !near(in, Skyhold.ARRIVAL));
        long posts = Skyhold.posts().stream().filter(p -> near(out, p.at()) || near(in, p.at())).count();
        check.accept("every post can be walked to: " + posts, posts == Skyhold.posts().size());
        long chests = Skyhold.chests().stream().filter(p -> near(out, Vec3.atBottomCenterOf(p)) || near(in, Vec3.atBottomCenterOf(p))).peek(p -> { }).count();
        check.accept("so can every chest: " + chests + " of " + Skyhold.chests().size(), chests == Skyhold.chests().size());
        long baskets = Skyhold.baskets().stream().filter(p -> near(out, Vec3.atBottomCenterOf(p))).count();
        check.accept("and every basket: " + baskets, baskets == Skyhold.baskets().size() && baskets == 12);
        check.accept("nothing is where a basket goes", Skyhold.baskets().stream().allMatch(p -> Skyhold.at(p.getX(), p.getY(), p.getZ()) == null && solid(p.getX(), p.getY() - 1, p.getZ())));
        for (Town.Post p : Palace.people()) {
            BlockPos q = BlockPos.containing(p.at());
            check.accept(p.id() + " has somewhere to stand", stand(q.getX(), q.getY(), q.getZ()) && (near(out, p.at()) || near(in, p.at())));
        }
        // the loom: no step is further than a running jump, and none is under another by less than your height
        var steps = Skyhold.cloths();
        double most = 0;
        boolean clear = true;
        for (int k = 0; k + 1 < steps.size(); k++) {
            Vec3 a = Vec3.atCenterOf(steps.get(k).get(4)), b = Vec3.atCenterOf(steps.get(k + 1).get(4));
            most = Math.max(most, Math.max(Math.abs(a.x - b.x), Math.abs(a.z - b.z)) - 3);
            clear &= steps.get(k).stream().allMatch(p -> Skyhold.at(p.getX(), p.getY(), p.getZ()) == null && Skyhold.at(p.getX(), p.getY() + 1, p.getZ()) == null && Skyhold.at(p.getX(), p.getY() + 2, p.getZ()) == null);
        }
        check.accept("the steps are " + most + " apart at most, and clear: " + clear, most <= 2 && clear);
        // the trials themselves, with the real rules
        for (String f : Trials.ALL) {
            Realms.kept(sp).getCompound("ssbleach").remove(f);
        }
        check.accept("a trial won't start from somewhere else", Trials.begin(sp, Isle.FEAST) != null);
        float was = sp.getMaxHealth();
        Trials.pass(sp, Isle.FEAST);
        check.accept("a feast is worth 6 health", sp.getMaxHealth() == was + 6);
        Trials.pass(sp, Isle.FEAST);
        check.accept("but only once", sp.getMaxHealth() == was + 6);
        for (Isle i : Isle.values()) {
            Trials.pass(sp, i);
        }
        check.accept("all five are kept", Trials.passed(sp) == 5);
        check.accept("and Orie's cloak is handed over", sp.getInventory().items.stream().anyMatch(s -> s.is(com.ssbleach.item.ModItems.CLOAK_OF_THREADS.get())));
        for (String f : Trials.ALL) {
            Realms.kept(sp).getCompound("ssbleach").remove(f);
        }
        Voice.feed(sp);
        check.accept("forgetting the feast takes it back", sp.getMaxHealth() == was);
    }

    public static Vec3 loomTop() {
        return Isle.LOOM.middle().multiply(1, 0, 1).add(2, Skyhold.loomTop(), 0);
    }

    public static int[] look(Isle i) {
        return Trials.look(i);
    }

    public static List<Mob> mobs(Isle i) {
        return Trials.mobs(i);
    }

    public static Set<BlockPos> full(Isle i) {
        return Trials.full(i);
    }

    public static void hurry(Isle i, int by) {
        Trials.hurry(i, by);
    }

    public static void knock(ServerPlayer sp) {
        Palace.knock(sp, new BlockPos(0, Skyhold.G + 1, 15));
    }

    public static int count() {
        return Skyhold.posts().size();
    }
}
