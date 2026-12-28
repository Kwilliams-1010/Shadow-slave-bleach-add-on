package com.ssbleach.seireitei;

import com.ssbleach.hueco.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/** The drawing of the Seireitei: every block of it and everyone's place. North is where the captain's hall is. */
public final class Town {
    /** Half the length of the outer wall, and the height you walk at. */
    public static final int R = 72, GROUND = 64, TOP = 128;
    public static final Vec3 ARRIVAL = new Vec3(0.5, GROUND, 56.5);

    /** Someone's place. They face {@code yaw} and stroll up to {@code roam} blocks. */
    public record Post(String id, Role role, Vec3 at, float yaw, int roam) {
    }

    interface Put {
        void put(int x, int y, int z, BlockState s);
    }

    private static Town drawn;

    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>(400_000);
    private final List<Post> posts = new ArrayList<>();
    private final Set<Long> taken = new HashSet<>();

    private static synchronized Town drawn() {
        if (drawn == null) {
            Town t = new Town();
            t.draw();
            drawn = t;
        }
        return drawn;
    }

    public static boolean inside(int x, int z, int margin) {
        return Math.abs(x) <= R + margin && Math.abs(z) <= R + margin;
    }

    static BlockState at(int x, int y, int z) {
        return drawn().blocks.get(BlockPos.asLong(x, y, z));
    }

    public static List<Post> posts() {
        return drawn().posts;
    }

    // ---- small tools

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static BlockState beam(Direction.Axis a) {
        return of(ModBlocks.TIMBER).setValue(RotatedPillarBlock.AXIS, a);
    }

    private static BlockState shelf(Direction front) {
        return of(ModBlocks.SCROLL_SHELF).setValue(HorizontalDirectionalBlock.FACING, front);
    }

    private static BlockState stairs(Direction up) {
        return of(ModBlocks.PAVING_STAIRS).setValue(StairBlock.FACING, up);
    }

    private void set(int x, int y, int z, BlockState s) {
        if (s == null) {
            blocks.remove(BlockPos.asLong(x, y, z));
        } else {
            blocks.put(BlockPos.asLong(x, y, z), s);
        }
    }

    private BlockState get(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    /** The top layer of the ground. Nothing grows where a floor has been laid. */
    private void floor(int x0, int z0, int x1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                set(x, GROUND - 1, z, s);
                taken.add(BlockPos.asLong(x, 0, z));
            }
        }
    }

    private void post(String id, Role role, double x, int y, double z, float yaw, int roam) {
        posts.add(new Post(id, role, new Vec3(x + 0.5, y, z + 0.5), yaw, roam));
    }

    // ---- roofs

    /** Rings of tiles, each one block in and one block up. @return the height just above the last ring */
    private int rings(int cx, int cz, int hw, int hd, int y, int count) {
        for (int k = 0; k < count; k++, y++) {
            int x0 = cx - hw + k, x1 = cx + hw - k, z0 = cz - hd + k, z1 = cz + hd - k;
            if (x0 > x1 || z0 > z1) {
                return y;
            }
            if (x0 == x1 || z0 == z1) {
                Direction.Axis along = x0 == x1 && z0 != z1 ? Direction.Axis.Z : Direction.Axis.X;
                box(x0, y, z0, x1, y, z1, of(ModBlocks.ROOF_RIDGE).setValue(RoofRidge.AXIS, along));
                return y + 1;
            }
            box(x0 + 1, y, z1, x1 - 1, y, z1, RoofTiles.slope(Direction.NORTH));
            box(x0 + 1, y, z0, x1 - 1, y, z0, RoofTiles.slope(Direction.SOUTH));
            box(x1, y, z0 + 1, x1, y, z1 - 1, RoofTiles.slope(Direction.WEST));
            box(x0, y, z0 + 1, x0, y, z1 - 1, RoofTiles.slope(Direction.EAST));
            set(x1, y, z1, RoofTiles.corner(Direction.NORTH));
            set(x0, y, z1, RoofTiles.corner(Direction.EAST));
            set(x0, y, z0, RoofTiles.corner(Direction.SOUTH));
            set(x1, y, z0, RoofTiles.corner(Direction.WEST));
        }
        return y;
    }

    // ---- buildings

    /** Four walls: posts, a plank foot, plaster and paper screens. {@code door} cells either side of the middle of the front stay open. */
    private void walls(int cx, int cz, int hw, int hd, int y, int h, Direction front, int door, int doorHeight) {
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int z = cz - hd; z <= cz + hd; z++) {
                boolean ew = Math.abs(x - cx) == hw, ns = Math.abs(z - cz) == hd;
                if (!ew && !ns) {
                    continue;
                }
                Direction side = ew ? x > cx ? Direction.EAST : Direction.WEST : z > cz ? Direction.SOUTH : Direction.NORTH;
                int along = ew ? z - cz : x - cx;
                boolean corner = ew && ns, pillar = corner || Math.floorMod(along, 3) == 0 && !(side == front && Math.abs(along) <= door);
                for (int k = 0; k < h; k++) {
                    BlockState s;
                    if (!corner && side == front && Math.abs(along) <= door && k < doorHeight) {
                        s = null;
                    } else if (k == h - 1 && !corner) {
                        s = beam(ew ? Direction.Axis.Z : Direction.Axis.X);
                    } else if (pillar) {
                        s = beam(Direction.Axis.Y);
                    } else if (k == 0) {
                        s = of(ModBlocks.TIMBER_PLANKS);
                    } else {
                        s = of(k < 3 && Math.floorMod(along, 6) < 3 ? ModBlocks.SHOJI : ModBlocks.PLASTER);
                    }
                    set(x, y + k, z, s);
                }
            }
        }
    }

    /** One storey: floor, walls, ceiling and its skirt of roof. @return the height its roof reached */
    private int storey(int cx, int cz, int hw, int hd, int y, int h, Direction front, int door, int eaves, int rings) {
        walls(cx, cz, hw, hd, y, h, front, door, Math.min(3, h - 1));
        box(cx - hw, y + h, cz - hd, cx + hw, y + h, cz + hd, of(ModBlocks.TIMBER_PLANKS));
        return rings(cx, cz, hw + eaves, hd + eaves, y + h - eaves + 1, rings);
    }

    private void house(int cx, int cz, int hw, int hd, int h, Direction front, int door) {
        floor(cx - hw - 1, cz - hd - 1, cx + hw + 1, cz + hd + 1, of(ModBlocks.PAVING));
        floor(cx - hw + 1, cz - hd + 1, cx + hw - 1, cz + hd - 1, of(ModBlocks.TATAMI));
        storey(cx, cz, hw, hd, GROUND, h, front, door, 2, 99);
        int out = (front.getAxis() == Direction.Axis.X ? hw : hd) + 1;
        for (int side : new int[]{-1, 1}) { // a lamp each side of the way in, under the eaves
            int off = side * (door + 1);
            lamp(cx + front.getStepX() * out + (front.getStepX() == 0 ? off : 0), GROUND + h - 2, cz + front.getStepZ() * out + (front.getStepZ() == 0 ? off : 0));
        }
        lamp(cx, GROUND + h - 1, cz);
    }

    private void lamp(int x, int y, int z) {
        set(x, y, z, of(ModBlocks.PAPER_LANTERN));
    }

    private void lampPost(int x, int z) {
        if (get(x, GROUND, z) == null) {
            box(x, GROUND, z, x, GROUND + 2, z, of(ModBlocks.TIMBER_FENCE));
            lamp(x, GROUND + 3, z);
        }
    }

    static void tree(int x, int y, int z, long seed, Put out) {
        Random r = new Random(seed);
        BlockState log = beamOf(ModBlocks.BLOSSOM_LOG.get(), Direction.Axis.Y), leaf = ModBlocks.BLOSSOM_LEAVES.get().defaultBlockState();
        int h = 4 + r.nextInt(3), dx = 0, dz = 0, lean = r.nextInt(4);
        List<int[]> clumps = new ArrayList<>();
        for (int k = 0; k < h; k++) {
            if (k == 2 || k == 4) { // the trunk leans a little as it grows
                dx += lean == 0 ? 1 : lean == 1 ? -1 : 0;
                dz += lean == 2 ? 1 : lean == 3 ? -1 : 0;
                out.put(x + dx, y + k - 1, z + dz, log);
            }
            out.put(x + dx, y + k, z + dz, log);
        }
        clumps.add(new int[]{x + dx, y + h + 1, z + dz, 3});
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + r.nextDouble();
            int bx = (int) Math.round(Math.cos(a) * 2.6), bz = (int) Math.round(Math.sin(a) * 2.6);
            out.put(x + dx + Integer.signum(bx), y + h - 1, z + dz + Integer.signum(bz), log);
            clumps.add(new int[]{x + dx + bx, y + h - r.nextInt(2), z + dz + bz, 2});
        }
        List<int[]> leaves = new ArrayList<>();
        for (int[] c : clumps) {
            for (int a = -c[3]; a <= c[3]; a++) {
                for (int b = -2; b <= 2; b++) {
                    for (int d = -c[3]; d <= c[3]; d++) {
                        double far = (a * a + d * d) / (double) (c[3] * c[3] + 1) + b * b / 4.2;
                        if (far < 0.95 || far < 1.15 && r.nextInt(3) == 0) {
                            leaves.add(new int[]{c[0] + a, c[1] + b, c[2] + d});
                        }
                    }
                }
            }
        }
        for (int[] l : leaves) {
            out.put(l[0], l[1], l[2], leaf);
        }
        for (int k = 0; k < h - 1; k++) {
            out.put(x + (k >= 4 ? dx : k >= 2 ? Integer.signum(dx) : 0), y + k, z + (k >= 4 ? dz : k >= 2 ? Integer.signum(dz) : 0), log);
        }
    }

    private static BlockState beamOf(Block b, Direction.Axis a) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }

    // ---- the whole town

    private void draw() {
        BlockState paving = of(ModBlocks.PAVING), gravel = of(ModBlocks.RAKED_GRAVEL), turf = of(ModBlocks.TURF);
        int y = GROUND;
        box(-R - 2, y - 9, -R - 2, R + 2, y - 2, R + 2, Blocks.DIRT.defaultBlockState());
        box(-R - 2, y - 1, -R - 2, R + 2, y - 1, R + 2, turf);

        // Streets
        floor(-6, -30, 6, 68, gravel);
        floor(-4, -30, 4, 68, paving);
        floor(-62, 7, 62, 15, gravel);
        floor(-62, 9, 62, 13, paving);
        floor(-12, 50, 12, 64, paving); // the square inside the gate
        wall();
        gate();
        hall();
        smithy(-26, 27);
        shop(26, 27);
        archive(-37, -13);
        yard(39, -14);
        garden(-38, 48);
        pagoda(-47, -50);
        sealedGate(46, -48);

        int[][] homes = {{20, 48}, {36, 48}, {52, 48}, {20, 62}, {36, 62}, {52, 62}, {-18, 62}, {-60, 62}, {-60, 30}, {56, 27}, {-61, -4}, {-61, -26}, {30, -62}, {-26, -64}};
        for (int i = 0; i < homes.length; i++) {
            int x = homes[i][0], z = homes[i][1];
            Direction front = x < -50 ? Direction.EAST : x > 50 && z < 40 ? Direction.WEST : z < -50 ? Direction.SOUTH : z > 55 ? Direction.NORTH : Direction.SOUTH;
            boolean wide = i % 3 == 0;
            house(x, z, wide && front.getAxis() == Direction.Axis.Z ? 6 : 5, wide && front.getAxis() == Direction.Axis.X ? 6 : 4, 4 + i % 2, front, 1);
            floor(x + front.getStepX() * 6, z + front.getStepZ() * 6, x + front.getStepX() * 8, z + front.getStepZ() * 8, gravel);
            // A chest at the back of a few of them.
            if (i % 4 == 1) {
                set(x - front.getStepX() * 3, y, z - front.getStepZ() * 2, Blocks.BARREL.defaultBlockState());
            }
            if (i % 2 == 0 && i < 12) {
                post("home_" + i, i % 4 == 0 ? Role.TOWNSMAN : Role.TOWNSWOMAN, x + front.getStepX() * 7, y, z + front.getStepZ() * 7, front.toYRot(), 9);
            }
        }
        for (int z = -24; z <= 46; z += 10) {
            if (z < 6 || z > 16) {
                lampPost(-6, z);
                lampPost(6, z);
            }
        }
        for (int x = 16; x <= 60; x += 11) {
            lampPost(x, 7);
            lampPost(-x, 15);
        }
        plant();
        joinFences();
    }

    private void wall() {
        BlockState plaster = of(ModBlocks.PLASTER), paving = of(ModBlocks.PAVING);
        for (int s = -R; s <= R; s++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int k = -1; k <= 1; k++) {
                    for (int h = -9; h <= 8; h++) {
                        BlockState b = h < 2 ? paving : Math.floorMod(s, 12) == 0 || h == 8 ? beam(h == 8 ? Direction.Axis.X : Direction.Axis.Y) : plaster;
                        set(s, GROUND + h, side * R + k, b);
                        set(side * R + k, GROUND + h, s, h == 8 ? beam(Direction.Axis.Z) : b);
                    }
                }
                for (int k = 1; k <= 2; k++) { // a little roof runs along the top
                    set(s, GROUND + 10 - k, side * R + k, RoofTiles.slope(Direction.NORTH));
                    set(s, GROUND + 10 - k, side * R - k, RoofTiles.slope(Direction.SOUTH));
                    set(side * R + k, GROUND + 10 - k, s, RoofTiles.slope(Direction.WEST));
                    set(side * R - k, GROUND + 10 - k, s, RoofTiles.slope(Direction.EAST));
                }
                set(s, GROUND + 9, side * R, plaster);
                set(side * R, GROUND + 9, s, plaster);
                set(s, GROUND + 10, side * R, of(ModBlocks.ROOF_RIDGE));
                set(side * R, GROUND + 10, s, of(ModBlocks.ROOF_RIDGE).setValue(RoofRidge.AXIS, Direction.Axis.Z));
            }
        }
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                int x = a * (R - 2), z = b * (R - 2);
                box(x - 4, GROUND, z - 4, x + 4, TOP - 1, z + 4, null);
                box(x - 4, GROUND - 9, z - 4, x + 4, GROUND + 1, z + 4, paving);
                storey(x, z, 4, 4, GROUND + 2, 11, Direction.UP, 0, 2, 99);
                taken.add(BlockPos.asLong(x, 0, z));
            }
        }
    }

    private void gate() {
        int y = GROUND, z = R - 1;
        box(-11, y, z - 4, 11, y + 20, z + 3, null);
        box(-11, y, z - 3, 11, y + 1, z + 3, of(ModBlocks.PAVING));
        walls(0, z, 11, 3, y + 2, 8, Direction.UP, 0, 0);
        box(-10, y + 2, z - 2, 10, y + 9, z + 2, of(ModBlocks.PLASTER));
        // The great doors, shut. Nobody walks in this way.
        box(-4, y, z - 3, 4, y + 7, z - 3, of(ModBlocks.TIMBER_PLANKS));
        box(-5, y, z - 3, -5, y + 8, z - 3, beam(Direction.Axis.Y));
        box(5, y, z - 3, 5, y + 8, z - 3, beam(Direction.Axis.Y));
        box(0, y, z - 3, 0, y + 7, z - 3, beam(Direction.Axis.Y));
        box(-5, y + 8, z - 3, 5, y + 8, z - 3, beam(Direction.Axis.X));
        box(-4, y + 3, z - 3, 4, y + 3, z - 3, beam(Direction.Axis.X));
        int up = rings(0, z, 14, 6, y + 9, 4);
        storey(0, z, 10, 2, up, 4, Direction.UP, 0, 2, 99);
        box(-10, up - 1, z - 2, 10, up - 1, z + 2, of(ModBlocks.TIMBER_PLANKS));
        lamp(-6, y + 7, z - 4);
        lamp(6, y + 7, z - 4);
        post("gate_west", Role.GUARD, -7, y, z - 6, 180, 0);
        post("gate_east", Role.GUARD, 7, y, z - 6, 180, 0);
        post("registrar", Role.CLERK, -10, y, 53, -90, 0);
    }

    private void hall() {
        int y = GROUND, cz = -46;
        BlockState paving = of(ModBlocks.PAVING);
        floor(-22, cz - 14, 22, cz + 15, paving);
        box(-21, y, cz - 13, 21, y + 2, cz + 13, paving);
        for (int k = 0; k < 3; k++) { // broad steps up to the terrace
            box(-7, y + k, cz + 14, 7, y + k, cz + 16 - k, paving);
            box(-7, y + k, cz + 16 - k, 7, y + k, cz + 16 - k, stairs(Direction.NORTH));
        }
        y += 3;
        for (int x = -21; x <= 21; x++) {
            for (int z = -13; z <= 13; z++) {
                boolean edge = Math.abs(x) == 21 || Math.abs(z) == 13;
                if (edge && !(z == 13 && Math.abs(x) <= 7)) {
                    set(x, y, cz + z, of(ModBlocks.TIMBER_FENCE));
                    if (Math.abs(x) == 21 && Math.abs(z) == 13) {
                        lamp(x, y + 1, cz + z);
                    }
                }
            }
        }
        box(-14, y - 1, cz - 7, 14, y - 1, cz + 7, of(ModBlocks.TATAMI));
        int up = storey(0, cz, 15, 8, y, 7, Direction.SOUTH, 3, 3, 8);
        box(-10, up - 1, cz - 3, 10, up - 1, cz + 3, of(ModBlocks.TIMBER_PLANKS));
        storey(0, cz, 10, 3, up, 4, Direction.UP, 0, 2, 99);
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -4; z <= 4; z += 4) { // two rows of columns inside
                box(s * 7, y, cz + z, s * 7, y + 6, cz + z, beam(Direction.Axis.Y));
                lamp(s * 6, y + 4, cz + z);
            }
            lamp(s * 5, y + 5, cz + 9);
            post("hall_" + (s < 0 ? "west" : "east"), Role.GUARD, s * 6, y, cz + 11, 0, 0);
        }
        // Her table, with maps and papers behind it
        box(-3, y, cz - 6, 3, y, cz - 6, of(ModBlocks.PAVING_SLAB));
        box(-6, y, cz - 7, 6, y + 2, cz - 7, shelf(Direction.SOUTH));
        box(-2, y, cz - 4, 2, y, cz - 4, of(ModBlocks.TIMBER_PLANKS));
        lamp(-2, y + 1, cz - 4);
        post("captain", Role.CAPTAIN, 0, y, cz - 2, 0, 0);
    }

    private void smithy(int x, int z) {
        int y = GROUND;
        house(x, z, 8, 6, 5, Direction.EAST, 4);
        floor(x - 7, z - 5, x + 7, z + 5, of(ModBlocks.PAVING));
        box(x - 7, y, z - 2, x - 6, y + 14, z + 2, of(ModBlocks.PAVING)); // the furnace and its chimney
        box(x - 6, y, z - 1, x - 6, y + 1, z + 1, null);
        box(x - 6, y, z - 1, x - 6, y, z + 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, Direction.EAST));
        box(x - 7, y + 15, z - 1, x - 7, y + 15, z + 1, Blocks.CAMPFIRE.defaultBlockState());
        Block forge = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("shadowslave", "soul_forge"));
        if (forge != null && forge != Blocks.AIR) {
            set(x - 2, y, z - 4, forge.defaultBlockState());
        }
        set(x - 1, y, z, Blocks.ANVIL.defaultBlockState());
        set(x - 2, y, z + 4, Blocks.SMITHING_TABLE.defaultBlockState());
        set(x - 3, y, z + 4, Blocks.GRINDSTONE.defaultBlockState());
        set(x - 4, y, z + 4, Blocks.BARREL.defaultBlockState());
        post("smith", Role.SMITH, x + 1, y, z + 1, -90, 0);
        floor(x + 10, z - 3, -7, z + 3, of(ModBlocks.RAKED_GRAVEL));
    }

    private void shop(int x, int z) {
        int y = GROUND;
        house(x, z, 8, 6, 5, Direction.WEST, 4);
        box(x - 5, y, z - 3, x - 5, y, z + 3, of(ModBlocks.TIMBER_PLANKS));
        lamp(x - 5, y + 1, z - 3);
        for (int k = -5; k <= 5; k++) {
            set(x + 7, y, z + k, Blocks.BARREL.defaultBlockState());
            set(x + 7, y + 1, z + k, k % 2 == 0 ? shelf(Direction.WEST) : Blocks.BARREL.defaultBlockState());
        }
        box(x - 1, y, z + 4, x + 2, y + 1, z + 5, Blocks.BARREL.defaultBlockState());
        post("trader", Role.TRADER, x - 3, y, z, 90, 0);
        floor(x - 10, z - 3, 7, z + 3, of(ModBlocks.RAKED_GRAVEL));
    }

    private void archive(int x, int z) {
        int y = GROUND;
        floor(x - 11, z - 9, x + 11, z + 9, of(ModBlocks.PAVING));
        floor(x - 9, z - 7, x + 9, z + 7, of(ModBlocks.TATAMI));
        int up = storey(x, z, 10, 8, y, 6, Direction.EAST, 2, 2, 5);
        box(x - 7, up - 1, z - 5, x + 7, up - 1, z + 5, of(ModBlocks.TIMBER_PLANKS));
        storey(x, z, 7, 5, up, 4, Direction.UP, 0, 2, 99);
        box(x - 9, y, z - 7, x + 8, y + 3, z - 7, shelf(Direction.SOUTH));
        box(x - 9, y, z + 7, x + 8, y + 3, z + 7, shelf(Direction.NORTH));
        box(x - 9, y, z - 6, x - 9, y + 3, z + 6, shelf(Direction.EAST));
        for (int s = -1; s <= 1; s += 2) {
            box(x - 5, y, z + 4 * s, x + 4, y + 2, z + 4 * s, shelf(s > 0 ? Direction.NORTH : Direction.SOUTH));
            lamp(x - 6, y + 4, z + 5 * s);
            lamp(x + 6, y + 4, z + 5 * s);
        }
        lamp(x, y + 5, z);
        set(x - 7, y, z, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        set(x - 8, y, z + 5, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        post("archivist", Role.ARCHIVIST, x - 1, y, z, -90, 0);
        floor(x + 12, z - 2, -7, z + 2, of(ModBlocks.RAKED_GRAVEL));
    }

    private void yard(int x, int z) {
        int y = GROUND;
        floor(x - 15, z - 13, x + 15, z + 13, of(ModBlocks.PAVING));
        floor(x - 14, z - 12, x + 14, z + 12, of(ModBlocks.RAKED_GRAVEL));
        for (int a = -15; a <= 15; a++) {
            for (int b = -13; b <= 13; b++) {
                if ((Math.abs(a) == 15 || Math.abs(b) == 13) && !(a == -15 && Math.abs(b) <= 2)) {
                    set(x + a, y, z + b, of(ModBlocks.TIMBER_FENCE));
                    if (Math.abs(a) == 15 && Math.abs(b) == 13) {
                        lamp(x + a, y + 1, z + b);
                    }
                }
            }
        }
        int[][] dummies = {{8, -7}, {9, 0}, {8, 7}, {0, -9}, {0, 9}};
        for (int i = 0; i < dummies.length; i++) {
            post("dummy_" + i, Role.DUMMY, x + dummies[i][0], y, z + dummies[i][1], i < 3 ? 90 : i == 3 ? 0 : 180, 0);
        }
        post("yard", Role.GUARD, x - 12, y, z - 4, -90, 0);
        floor(x - 16, z - 2, 7, z + 2, of(ModBlocks.RAKED_GRAVEL));
    }

    private void garden(int x, int z) {
        int y = GROUND;
        for (int a = -14; a <= 14; a++) {
            for (int b = -11; b <= 11; b++) {
                double far = Math.sqrt(a * a / 121.0 + b * b / 56.0);
                if (far < 1) {
                    set(x + a, y - 1, z + b, Blocks.WATER.defaultBlockState());
                    set(x + a, y - 2, z + b, far < 0.7 ? Blocks.WATER.defaultBlockState() : of(ModBlocks.RAKED_GRAVEL));
                    set(x + a, y - 3, z + b, of(ModBlocks.RAKED_GRAVEL));
                } else if (far < 1.22) {
                    set(x + a, y - 1, z + b, of(ModBlocks.PAVING));
                } else if (far < 1.45) {
                    set(x + a, y - 1, z + b, of(ModBlocks.RAKED_GRAVEL));
                }
                if (far < 1.45) {
                    taken.add(BlockPos.asLong(x + a, 0, z + b));
                }
            }
        }
        for (int b = -10; b <= 10; b++) { // the bridge
            for (int a = -1; a <= 1; a++) {
                set(x + a, y, z + b, Math.abs(b) == 10 ? stairs(b > 0 ? Direction.NORTH : Direction.SOUTH) : of(ModBlocks.TIMBER_PLANKS));
            }
            if (Math.abs(b) <= 8) {
                set(x - 2, y, z + b, beam(Direction.Axis.Z));
                set(x + 2, y, z + b, beam(Direction.Axis.Z));
                set(x - 2, y + 1, z + b, of(ModBlocks.TIMBER_FENCE));
                set(x + 2, y + 1, z + b, of(ModBlocks.TIMBER_FENCE));
            }
        }
        for (int[] p : new int[][]{{-12, -5}, {12, -5}, {-12, 6}, {12, 6}}) {
            set(x + p[0], y, z + p[1], of(ModBlocks.STONE_LANTERN));
        }
        post("garden", Role.TOWNSWOMAN, x + 5, y, z - 11, 180, 6);
    }

    private void pagoda(int x, int z) {
        int y = GROUND;
        floor(x - 9, z - 9, x + 9, z + 9, of(ModBlocks.PAVING));
        for (int hw = 7; hw >= 3; hw--) {
            box(x - hw, y - 1, z - hw, x + hw, y - 1, z + hw, of(ModBlocks.TIMBER_PLANKS));
            y = storey(x, z, hw, hw, y, 5, hw == 7 ? Direction.EAST : Direction.UP, hw == 7 ? 1 : 0, 2, hw == 3 ? 99 : 3);
        }
        box(x, y - 1, z, x, y + 3, z, beam(Direction.Axis.Y));
        lamp(x, y + 4, z);
        lamp(x, GROUND + 4, z);
        floor(x + 9, z - 1, x + 25, z + 1, of(ModBlocks.RAKED_GRAVEL));
    }

    /** The way into the Seam. Its guard lets people through. */
    private void sealedGate(int x, int z) {
        int y = GROUND;
        floor(x - 9, z - 5, x + 9, z + 7, of(ModBlocks.PAVING));
        box(x - 7, y, z - 2, x + 7, y, z + 2, of(ModBlocks.PAVING));
        box(x - 3, y, z + 3, x + 3, y, z + 3, stairs(Direction.NORTH));
        for (int a = -6; a <= 6; a++) {
            for (int b = -6; b <= 6; b++) {
                double far = Math.sqrt(a * a + b * b);
                if (far < 6.5) {
                    set(x + a, y + 6 + b, z, far > 4.6 ? of(ModBlocks.CARVED_PALE_STONE) : a == 0 || Math.abs(b) < 5 && Math.floorMod(b, 2) == 0 && Math.abs(a) == 1 ? of(ModBlocks.SEAM_STITCH) : of(ModBlocks.SEAM_CLOTH));
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            box(x + 8 * s, y, z, x + 8 * s, y + 4, z, of(ModBlocks.PALE_STONE_PILLAR));
            set(x + 8 * s, y + 5, z, of(ModBlocks.STONE_LANTERN));
        }
        post("sealed_gate", Role.GATEKEEPER, x, y, z + 5, 0, 0);
        floor(x - 1, z + 7, x + 1, z + 22, of(ModBlocks.RAKED_GRAVEL));
    }

    /** Blossom trees wherever nothing else stands, never too close together. */
    private void plant() {
        Random r = new Random(1945);
        List<int[]> grown = new ArrayList<>();
        for (int i = 0; i < 4000 && grown.size() < 70; i++) {
            int x = r.nextInt(R * 2 - 14) - R + 7, z = r.nextInt(R * 2 - 14) - R + 7;
            if (x > 32 && x < 60 && z < -24) {
                continue; // nothing in front of the sealed gate
            }
            boolean free = grown.stream().allMatch(g -> Math.abs(g[0] - x) + Math.abs(g[1] - z) > 9);
            for (int a = -4; a <= 4 && free; a++) {
                for (int b = -4; b <= 4 && free; b++) {
                    boolean near = Math.abs(a) <= 1 && Math.abs(b) <= 1;
                    free = !(near && taken.contains(BlockPos.asLong(x + a, 0, z + b)));
                    for (int h = 0; h < 12 && free; h++) {
                        free = get(x + a, GROUND + h, z + b) == null;
                    }
                }
            }
            if (free) {
                grown.add(new int[]{x, z});
                tree(x, GROUND, z, r.nextLong(), (px, py, pz, s) -> {
                    if (get(px, py, pz) == null || s.is(ModBlocks.BLOSSOM_LOG.get()) && get(px, py, pz).is(ModBlocks.BLOSSOM_LEAVES.get())) {
                        set(px, py, pz, s);
                    }
                });
            }
        }
    }

    private void joinFences() {
        for (long at : blocks.keySet().toLongArray()) {
            BlockState s = blocks.get(at);
            if (s.getBlock() instanceof FenceBlock) {
                BlockPos p = BlockPos.of(at);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState n = blocks.get(p.relative(d).asLong());
                    boolean joins = n != null && (n.getBlock() instanceof FenceBlock || n.is(ModBlocks.TIMBER.get()) || n.is(ModBlocks.PLASTER.get()) || n.is(ModBlocks.TIMBER_PLANKS.get()));
                    s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), joins);
                }
                blocks.put(at, s);
            }
        }
    }
}
