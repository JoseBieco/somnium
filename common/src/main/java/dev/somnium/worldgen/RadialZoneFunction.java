package dev.somnium.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Zona da dimensão em cada coluna: o valor é o {@link RadialProfile.Zone#value} escolhido. */
public record RadialZoneFunction(DensityFunction nightmare, DensityFunction abyss, DensityFunction dream, float sigma) implements DensityFunction {
    public static final MapCodec<RadialZoneFunction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        DensityFunction.CODEC.fieldOf("nightmare").forGetter(RadialZoneFunction::nightmare),
        DensityFunction.CODEC.fieldOf("abyss").forGetter(RadialZoneFunction::abyss),
        DensityFunction.CODEC.fieldOf("dream").forGetter(RadialZoneFunction::dream),
        Codec.floatRange(Float.MIN_NORMAL, Float.MAX_VALUE).fieldOf("sigma").forGetter(RadialZoneFunction::sigma)
    ).apply(i, RadialZoneFunction::new));

    @Override
    public DensitySampler compileSampler(DensityFunction.CompileContext context) {
        return new Sampler(nightmare.compileSampler(context), abyss.compileSampler(context), dream.compileSampler(context), sigma);
    }

    @Override
    public DensityFunction rewriteChildren(DfRewriteRule rule) {
        DensityFunction nightmare = rule.rewrite(this.nightmare), abyss = rule.rewrite(this.abyss), dream = rule.rewrite(this.dream);
        return nightmare == this.nightmare && abyss == this.abyss && dream == this.dream ? this : new RadialZoneFunction(nightmare, abyss, dream, sigma);
    }

    @Override
    public Interval range() { return Interval.of(-0.75f, 0.75f); }

    @Override
    public @DensityFunction.Axes int domainAxes() {
        return AXIS_X | AXIS_Z | nightmare.domainAxes() | abyss.domainAxes() | dream.domainAxes();
    }

    @Override
    public MapCodec<RadialZoneFunction> codec() { return CODEC; }

    private record Sampler(DensitySampler nightmare, DensitySampler abyss, DensitySampler dream, float sigma) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            DensitySampler.sampleVolumeNaive(context, output, volume, this);
        }

        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            return RadialProfile.pick(Math.sqrt((double) x * x + (double) z * z),
                RadialProfile.toUniform(nightmare.sampleValue(context, x, y, z), sigma),
                RadialProfile.toUniform(abyss.sampleValue(context, x, y, z), sigma),
                RadialProfile.toUniform(dream.sampleValue(context, x, y, z), sigma)).value;
        }
    }
}
