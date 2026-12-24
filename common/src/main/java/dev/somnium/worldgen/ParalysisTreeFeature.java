package dev.somnium.worldgen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import dev.somnium.entity.BarkEye;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Árvore com forma de gente que travou no meio de um gesto: duas pernas, tronco, cabeça, braços e dedos, com teias penduradas. */
public record ParalysisTreeFeature() implements Feature {
    public static final MapCodec<ParalysisTreeFeature> CODEC = MapCodec.unit(new ParalysisTreeFeature());
    /** Quanto cada perna pode descer para achar chão num declive. */
    private static final int STEP = 3;
    /** Uma em cada quantas árvores tem um Olho da Casca. */
    private static final int EYE_CHANCE = 10;

    @Override
    public MapCodec<ParalysisTreeFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (BuiltGround.near(level, origin, 5)) return false;
        var body = new Body(level, random, origin, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        int left = body.floor(-1), right = body.floor(1);
        if (left > STEP || right > STEP) return false;

        int hips = 2 + random.nextInt(2), shoulders = hips + 4 + random.nextInt(2);
        int pose = random.nextInt(3), lean = pose == 1 ? 2 : random.nextInt(2);
        body.limb(-1, -left, 0, -1, hips, 0);
        body.limb(1, -right, 0, 1, hips, 0);
        body.root(-1, -left);
        body.root(1, -right);
        body.limb(-1, hips, 0, 1, hips, 0);
        body.limb(0, hips, 0, 0, shoulders, lean);
        body.limb(-1, shoulders - 1, lean, 1, shoulders - 1, lean); // peito
        body.limb(-2, shoulders, lean, 2, shoulders, lean);
        body.limb(0, shoulders + 1, lean, 0, shoulders + 2, lean + 1); // cabeça caída para a frente

        for (int side : new int[] {-1, 1}) {
            int reach = random.nextInt(2);
            switch (pose) {
                case 0 -> { // ergue os braços
                    body.limb(2 * side, shoulders, lean, 3 * side, shoulders + 1, lean);
                    body.limb(3 * side, shoulders + 1, lean, (3 + reach) * side, shoulders + 3 + reach, lean);
                    body.hand((3 + reach) * side, shoulders + 3 + reach, lean, 1);
                }
                case 1 -> { // curvada, alcança o chão
                    body.limb(2 * side, shoulders, lean, 3 * side, shoulders - 1, lean + 2);
                    body.limb(3 * side, shoulders - 1, lean + 2, (2 + reach) * side, shoulders - 3, lean + 3);
                    body.hand((2 + reach) * side, shoulders - 3, lean + 3, -1);
                }
                default -> { // protege a cabeça
                    body.limb(2 * side, shoulders, lean, 4 * side, shoulders + 1, lean);
                    body.limb(4 * side, shoulders + 1, lean, 2 * side, shoulders + 3 + reach, lean + 1);
                    body.hand(2 * side, shoulders + 3 + reach, lean + 1, 1);
                }
            }
        }
        body.webs();
        if (random.nextInt(EYE_CHANCE) == 0) body.eye(shoulders, lean); // por último, para não mudar a forma da árvore
        return true;
    }

    /** Coordenadas do corpo: {@code s} para o lado, {@code u} para cima, {@code f} para a frente. */
    private record Body(WorldGenLevel level, RandomSource random, BlockPos origin, Direction front, List<BlockPos> arms) {
        Body(WorldGenLevel level, RandomSource random, BlockPos origin, Direction front) { this(level, random, origin, front, new ArrayList<>()); }

        BlockPos at(int s, int u, int f) { return origin.relative(front.getClockWise(), s).above(u).relative(front, f); }

        int floor(int s) {
            for (int down = 0; down <= STEP; down++) if (level.getBlockState(at(s, -down - 1, 0)).isSolidRender()) return down;
            return STEP + 1;
        }

        void limb(int s0, int u0, int f0, int s1, int u1, int f1) {
            int ds = s1 - s0, du = u1 - u0, df = f1 - f0;
            int steps = Math.max(Math.abs(ds), Math.max(Math.abs(du), Math.abs(df)));
            Direction.Axis axis = Math.abs(du) == steps ? Direction.Axis.Y : Math.abs(ds) == steps ? front.getClockWise().getAxis() : front.getAxis();
            for (int i = 0; i <= steps; i++) {
                float t = steps == 0 ? 0 : (float) i / steps;
                BlockPos pos = at(Math.round(s0 + ds * t), Math.round(u0 + du * t), Math.round(f0 + df * t));
                put(pos, SomniumBlocks.PARALYSIS_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                if (Math.abs(s0) >= 2) arms.add(pos);
            }
        }

        /** Raiz que sai do pé rente ao chão. */
        void root(int s, int u) {
            for (int f : new int[] {-1, 1}) {
                BlockPos pos = at(s, u, f);
                if (random.nextInt(3) > 0 && level.getBlockState(pos.below()).isSolidRender())
                    put(pos, SomniumBlocks.PARALYSIS_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, front.getAxis()));
            }
        }

        /** Palma de três blocos e um dedo em cada, para cima ou para baixo; o do meio é o mais comprido. */
        void hand(int s, int u, int f, int way) {
            limb(s - 1, u, f, s + 1, u, f);
            for (int side = -1; side <= 1; side++) {
                int length = side == 0 ? 3 : 1 + random.nextInt(2);
                for (int i = 1; i <= length; i++) put(at(s + side, u + way * i, f), SomniumBlocks.PARALYSIS_BRANCH.defaultBlockState());
            }
        }

        void webs() {
            for (BlockPos pos : arms) {
                if (random.nextInt(3) > 0) continue;
                int length = 1 + random.nextInt(2);
                for (int i = 1; i <= length && level.getBlockState(pos.below(i)).isAir(); i++) put(pos.below(i), SomniumBlocks.SPECTRAL_COBWEB.defaultBlockState());
            }
        }

        /** Num lado livre do tronco, de 2 a 5 blocos do chão. */
        void eye(int shoulders, int lean) {
            if (!level.getLevel().getGameRules().get(GameRules.SPAWN_MONSTERS)) return;
            record Spot(BlockPos log, Direction face) {}
            var spots = new ArrayList<Spot>();
            for (int u = 2; u <= Math.min(5, shoulders); u++) for (int f = 0; f <= lean; f++) {
                BlockPos log = at(0, u, f);
                if (level.getBlockState(log).is(SomniumBlocks.PARALYSIS_LOG)) for (Direction face : Direction.Plane.HORIZONTAL) if (level.getBlockState(log.relative(face)).isAir()) spots.add(new Spot(log, face));
            }
            if (spots.isEmpty()) return;
            Spot spot = spots.get(random.nextInt(spots.size()));
            BarkEye eye = SomniumEntities.BARK_EYE.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (eye == null) return;
            eye.attach(spot.log, spot.face);
            eye.setPersistenceRequired();
            level.addFreshEntity(eye);
        }

        private void put(BlockPos pos, BlockState state) {
            BlockState old = level.getBlockState(pos);
            if (old.isAir() || old.is(SomniumBlocks.SPECTRAL_COBWEB)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }
}
