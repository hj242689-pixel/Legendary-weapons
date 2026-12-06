package com.mythicarms.world;

import com.mythicarms.ModContent;
import com.mythicarms.MythicArms;
import com.mythicarms.block.TreasureChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Builds one boss arena. Radius stays at 14 so everything is inside the chunks worldgen may touch. */
public class ArenaFeature extends Feature<NoneFeatureConfiguration> {
    public enum Kind { ANCIENT, COPPER, KEEPER }

    private static final int R = 13;
    private final Kind kind;

    public ArenaFeature(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        if (kind != Kind.ANCIENT && (!level.getFluidState(o).isEmpty() || !level.getFluidState(o.below()).isEmpty())) {
            return false;
        }
        int floor = o.getY() - 1;
        switch (kind) {
            case ANCIENT -> ancient(level, random, o, floor);
            case COPPER -> copper(level, random, o, floor);
            case KEEPER -> keeper(level, random, o, floor);
        }
        return true;
    }

    private interface Cell {
        void at(int dx, int dz, double dist);
    }

    private static void forDisc(int radius, Cell cell) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= radius + 0.5) cell.at(dx, dz, d);
            }
        }
    }

    private static void clear(WorldGenLevel level, BlockPos base, int height) {
        for (int y = 0; y <= height; y++) set(level, base.above(y), Blocks.AIR);
    }

    /** Fills from the floor down to solid ground so the arena never floats. */
    private static void support(WorldGenLevel level, BlockPos floorPos, BlockState state) {
        for (int i = 0; i < 24; i++) {
            BlockPos p = floorPos.below(i);
            if (i > 0 && level.getBlockState(p).isSolidRender(level, p)) break;
            set(level, p, state);
        }
    }

    private void chestAndBoss(WorldGenLevel level, RandomSource random, BlockPos floorCenter,
                              Block chest, EntityType<? extends Mob> boss) {
        BlockPos chestPos = floorCenter.offset(0, 1, 10);
        set(level, chestPos, chest.defaultBlockState().setValue(TreasureChestBlock.FACING, Direction.NORTH));
        RandomizableContainerBlockEntity.setLootTable(level, random, chestPos,
                new ResourceLocation(MythicArms.MODID, "chests/arena_materials"));
        Mob mob = boss.create(level.getLevel());
        if (mob == null) return;
        mob.moveTo(floorCenter.getX() + 0.5, floorCenter.getY() + 1, floorCenter.getZ() + 0.5, random.nextFloat() * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(floorCenter), MobSpawnType.STRUCTURE, null, null);
        mob.setPersistenceRequired();
        level.addFreshEntityWithPassengers(mob);
    }

    // ---------------- Deep Dark ----------------

    private void ancient(WorldGenLevel level, RandomSource random, BlockPos o, int floorY) {
        BlockPos c = new BlockPos(o.getX(), floorY, o.getZ());
        forDisc(R + 1, (dx, dz, d) -> {
            BlockPos base = c.offset(dx, 0, dz);
            if (d > R) { // containing wall
                for (int y = -1; y <= 12; y++) set(level, base.above(y), random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS);
                return;
            }
            clear(level, base.above(), 11);
            set(level, base.above(12), Blocks.DEEPSLATE_BRICKS);
            float r = random.nextFloat();
            set(level, base, r < 0.35F ? Blocks.SCULK : r < 0.5F ? Blocks.DEEPSLATE_TILES : r < 0.6F ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
            set(level, base.below(), Blocks.DEEPSLATE_BRICKS);
            if (d > 3 && d < R - 1 && random.nextInt(18) == 0) set(level, base.above(), Blocks.SCULK_VEIN.defaultBlockState());
        });
        // Pillars with soul lanterns
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 9), 0, (int) Math.round(Math.sin(a) * 9));
            for (int y = 1; y <= 11; y++) set(level, p.above(y), y % 4 == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
            set(level, p.above(12), Blocks.CHISELED_DEEPSLATE);
            for (Direction dir : Direction.Plane.HORIZONTAL) set(level, p.relative(dir).above(), Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, dir.getOpposite()));
            set(level, p.above(13).relative(Direction.NORTH), Blocks.AIR);
            set(level, p.above(8).relative(Direction.NORTH), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // Dais in the middle
        forDisc(3, (dx, dz, d) -> {
            set(level, c.offset(dx, 0, dz), d < 1.5 ? Blocks.REINFORCED_DEEPSLATE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE));
        });
        // Soul fire braziers
        for (int sx : new int[]{-1, 1}) {
            BlockPos p = c.offset(sx * 6, 1, 9);
            set(level, p, Blocks.POLISHED_DEEPSLATE);
            set(level, p.above(), Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true));
        }
        chestAndBoss(level, random, c, ModContent.CHEST_SILVER.get(), ModContent.ANCIENT_GUARDIAN.get());
    }

    // ---------------- Copper palace ----------------

    private void copper(WorldGenLevel level, RandomSource random, BlockPos o, int floorY) {
        BlockPos c = new BlockPos(o.getX(), floorY, o.getZ());
        int half = 12;
        for (int dx = -half - 1; dx <= half + 1; dx++) {
            for (int dz = -half - 1; dz <= half + 1; dz++) {
                BlockPos base = c.offset(dx, 0, dz);
                int edge = Math.max(Math.abs(dx), Math.abs(dz));
                support(level, base, Blocks.CUT_COPPER.defaultBlockState());
                clear(level, base.above(), 16);
                if (edge > half) { // outer step
                    set(level, base, Blocks.WAXED_EXPOSED_CUT_COPPER);
                    continue;
                }
                boolean checker = ((dx + dz) & 1) == 0;
                set(level, base, edge == half - 1 ? Blocks.WAXED_OXIDIZED_CUT_COPPER
                        : checker ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_EXPOSED_CUT_COPPER);
                if (edge == half) { // wall with windows
                    boolean gate = Math.abs(dx) <= 2 && dz == half;
                    for (int y = 1; y <= 6; y++) {
                        if (gate && y <= 4) continue;
                        boolean window = y >= 3 && y <= 4 && (Math.abs(dx) + Math.abs(dz)) % 4 == 0;
                        set(level, base.above(y), window ? Blocks.IRON_BARS : y == 6 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.WAXED_CUT_COPPER);
                    }
                }
            }
        }
        // Corner towers with lightning rods
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                BlockPos t = c.offset(sx * half, 0, sz * half);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int y = 1; y <= 12; y++) {
                            boolean core = dx == 0 && dz == 0;
                            set(level, t.offset(dx, y, dz), core && y > 2 ? Blocks.WAXED_OXIDIZED_COPPER : y % 4 == 0 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
                        }
                        set(level, t.offset(dx, 13, dz), Blocks.WAXED_OXIDIZED_CUT_COPPER);
                    }
                }
                set(level, t.above(14), Blocks.LIGHTNING_ROD);
                set(level, t.above(15), Blocks.LIGHTNING_ROD);
            }
        }
        // Inner colonnade
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 8), 0, (int) Math.round(Math.sin(a) * 8));
            for (int y = 1; y <= 7; y++) set(level, p.above(y), y == 1 || y == 7 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
            set(level, p.above(8), Blocks.COPPER_BLOCK);
            set(level, p.above(4).relative(Direction.NORTH), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, false));
        }
        // Central dais
        forDisc(4, (dx, dz, d) -> set(level, c.offset(dx, 1, dz), d < 2 ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() : Blocks.WAXED_CUT_COPPER_SLAB.defaultBlockState()));
        BlockPos fire = c.offset(0, 1, 6);
        set(level, fire.relative(Direction.EAST, 8).above(0), Blocks.AIR);
        for (int sx : new int[]{-5, 5}) {
            set(level, c.offset(sx, 1, 8), Blocks.WAXED_COPPER_BLOCK);
            set(level, c.offset(sx, 2, 8), Blocks.CAMPFIRE.defaultBlockState());
        }
        chestAndBoss(level, random, c.above(), ModContent.CHEST_GOLD.get(), ModContent.PROTOTYPE_DEFENDER.get());
    }

    // ---------------- Graveyard ----------------

    private void keeper(WorldGenLevel level, RandomSource random, BlockPos o, int floorY) {
        BlockPos c = new BlockPos(o.getX(), floorY, o.getZ());
        forDisc(R, (dx, dz, d) -> {
            BlockPos base = c.offset(dx, 0, dz);
            support(level, base, Blocks.COARSE_DIRT.defaultBlockState());
            clear(level, base.above(), 14);
            float r = random.nextFloat();
            set(level, base, r < 0.35F ? Blocks.COARSE_DIRT : r < 0.6F ? Blocks.PODZOL : r < 0.8F ? Blocks.BLACKSTONE : Blocks.GRAVEL);
            if (d < R - 1 && random.nextInt(25) == 0) set(level, base.above(), Blocks.DEAD_BUSH);
            if (d < R - 1 && random.nextInt(60) == 0) set(level, base.above(), Blocks.SOUL_FIRE);
            // low fence ring
            if (d > R - 1.2) {
                set(level, base.above(), Blocks.NETHER_BRICK_FENCE);
                if (random.nextInt(3) == 0) set(level, base.above(2), Blocks.NETHER_BRICK_FENCE);
            }
        });
        // Gravestones
        for (int i = 0; i < 18; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = 4 + random.nextDouble() * 7;
            BlockPos p = c.offset((int) (Math.cos(a) * d), 1, (int) (Math.sin(a) * d));
            if (p.distSqr(c) < 12) continue;
            set(level, p, Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(level, p.above(), random.nextBoolean() ? Blocks.POLISHED_BLACKSTONE_BRICK_SLAB : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
            set(level, p.relative(Direction.SOUTH), Blocks.COARSE_DIRT);
        }
        // Dead trees
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.7;
            BlockPos p = c.offset((int) (Math.cos(a) * 10), 1, (int) (Math.sin(a) * 10));
            int h = 5 + random.nextInt(3);
            for (int y = 0; y < h; y++) set(level, p.above(y), Blocks.DARK_OAK_LOG);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                set(level, p.above(h - 2).relative(dir), Blocks.DARK_OAK_LOG);
                set(level, p.above(h - 1).relative(dir, 2), Blocks.DARK_OAK_LOG);
            }
        }
        // Ritual circle and soul lanterns
        forDisc(4, (dx, dz, d) -> {
            if (d > 3.0 && d < 4.5) set(level, c.offset(dx, 0, dz), Blocks.CRYING_OBSIDIAN);
        });
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 6), 1, (int) Math.round(Math.sin(a) * 6));
            set(level, p, Blocks.POLISHED_BLACKSTONE);
            set(level, p.above(), Blocks.POLISHED_BLACKSTONE_WALL);
            set(level, p.above(2), Blocks.SOUL_LANTERN);
        }
        chestAndBoss(level, random, c, ModContent.CHEST_IRON.get(), ModContent.KEEPER.get());
    }
}
