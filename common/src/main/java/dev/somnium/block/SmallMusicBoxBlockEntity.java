package dev.somnium.block;

import java.util.Optional;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class SmallMusicBoxBlockEntity extends BlockEntity {
    public static final ResourceKey<JukeboxSong> THEME = ResourceKey.create(Registries.JUKEBOX_SONG, Somnium.id("manor"));
    /** Um disco só entra se existir a melodia dele em caixinha, com este final no nome. */
    private static final String ARRANGED = "_box";

    private final JukeboxSongPlayer songs = new JukeboxSongPlayer(this::setChanged, getBlockPos(), () -> false);
    private ItemStack disc = ItemStack.EMPTY;

    public SmallMusicBoxBlockEntity(BlockPos pos, BlockState state) { super(SomniumBlocks.SMALL_MUSIC_BOX_ENTITY, pos, state); }

    public JukeboxSongPlayer songs() { return songs; }

    public ItemStack disc() { return disc; }

    static Optional<Holder.Reference<JukeboxSong>> melody(Level level, ItemStack stack) {
        var playable = stack.get(DataComponents.JUKEBOX_PLAYABLE);
        if (playable == null) return Optional.empty();
        return playable.song().unwrapKey().flatMap(key -> {
            Identifier id = key.identifier();
            return level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(ResourceKey.create(Registries.JUKEBOX_SONG, id.withSuffix(ARRANGED)));
        });
    }

    void insert(ServerLevel level, ItemStack stack) {
        eject(level);
        disc = stack;
        songs.stop(level, getBlockState());
        melody(level, disc).ifPresent(song -> songs.play(level, song));
        setChanged();
    }

    /** Com disco, devolve-o. Sem disco, começa ou para o tema da casa. */
    void touch(ServerLevel level) {
        boolean stop = songs.isPlaying() || !disc.isEmpty();
        songs.stop(level, getBlockState());
        eject(level);
        if (!stop) songs.play(level, level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).getOrThrow(THEME));
        setChanged();
    }

    private void eject(ServerLevel level) {
        if (!disc.isEmpty()) { // como a jukebox: a regra block_drops não vale para o que é do jogador
            var item = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.01, worldPosition.getZ() + 0.5, disc);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        disc = ItemStack.EMPTY;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(level instanceof ServerLevel server)) return;
        songs.stop(server, state);
        eject(server);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!disc.isEmpty()) output.store("disc", ItemStack.CODEC, disc);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        disc = input.read("disc", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
