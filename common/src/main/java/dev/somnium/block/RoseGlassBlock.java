package dev.somnium.block;

import java.util.Locale;

import dev.somnium.boss.watchmaker.WatchmakerRules;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** O vitral caído em que se luta com o Relojoeiro: cada fatia tem um dos três sinais, que se acende no ataque Vitral. */
public class RoseGlassBlock extends Block {
    /** Os de {@link WatchmakerRules.Sign}, na mesma ordem. */
    public enum Sign implements StringRepresentable {
        SUN, MOON, EYE;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

        public static Sign at(double dx, double dz) { return values()[WatchmakerRules.sign(dx, dz).ordinal()]; }
    }

    public static final EnumProperty<Sign> SIGN = EnumProperty.create("sign", Sign.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public RoseGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SIGN, Sign.SUN).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SIGN, LIT); }
}
