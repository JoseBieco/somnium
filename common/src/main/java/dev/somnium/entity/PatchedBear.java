package dev.somnium.entity;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import dev.somnium.Somnium;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.registry.SomniumSounds;
import dev.somnium.travel.SomniumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O Ursinho Remendado: com o braço no lugar, segue um amigo pelo Casarão e ajuda na luta. Nunca morre. */
public class PatchedBear extends PathfinderMob implements GeoEntity {
    /** O que o corpo mostra. A ordem vai pela rede. */
    public enum Mood {
        STAND("idle"), SIT("sit"), POINT("point"), COVER("cover");

        private final RawAnimation animation;

        Mood(String name) { animation = RawAnimation.begin().thenLoop(name); }
    }

    public static final int DOWN_TICKS = 100, LAMP_TICKS = 200;
    /** Da escada do Hall, cobre a casa, o jardim e o Quarto. */
    private static final int HOUSE = 64, WAVE_TICKS = 400;
    /** O jogo repete o clique segurado a cada 4 ticks: sem pausa, a lã que sobra iria para a mão dele, e quem o pega o soltaria de novo. */
    private static final int PAUSE_TICKS = 10, STUCK_TICKS = 40;
    private static final double NEAR = 3, FAR = 14, LAMP_REACH = 2.2, GREET = 5;
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final EntityDataAccessor<Boolean> MENDED = SynchedEntityData.defineId(PatchedBear.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(PatchedBear.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID friend;
    private @Nullable Vec3 safe;
    private @Nullable MusicBoxBlockEntity fight;
    private int downTicks, sinceLamp, stuckTicks;
    private long nextWave, nextTouch;

    public PatchedBear(EntityType<? extends PatchedBear> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 48); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MENDED, false);
        data.define(MOOD, Mood.SIT.ordinal());
    }

    public boolean isMended() { return entityData.get(MENDED); }

    public Mood mood() { return Mood.values()[entityData.get(MOOD)]; }

    private void show(Mood mood) { entityData.set(MOOD, mood.ordinal()); }

    /** A caixa de música o chama a cada tick da luta, enquanto ele está no quarto. */
    public void join(MusicBoxBlockEntity box) { fight = box; }

    // Cuidados

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || stack.is(Items.NAME_TAG)) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level) || !isAlive()) return InteractionResult.SUCCESS;
        long now = level.getGameTime();
        if (now < nextTouch) return InteractionResult.SUCCESS_SERVER;
        if (!isMended()) mend(level, player, stack);
        else if (stack.isEmpty() && player.isShiftKeyDown()) carry(level, player);
        else if (!stack.isEmpty()) hold(player, stack);
        else if (!getMainHandItem().isEmpty()) {
            player.setItemInHand(hand, getMainHandItem());
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        } else {
            friend = player.getUUID();
            wave();
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private void mend(ServerLevel level, Player player, ItemStack stack) {
        if (!stack.is(SomniumBlocks.DREAM_WOOL.asItem())) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.patched_bear.torn"));
            return;
        }
        stack.consume(1, player);
        entityData.set(MENDED, true);
        friend = player.getUUID();
        setHomeTo(blockPosition(), HOUSE);
        nextTouch = level.getGameTime() + PAUSE_TICKS;
        triggerAnim("action", "mend");
        playSound(SomniumSounds.of("entity.patched_bear.mend"), 1, 1);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 5, 0.3, 0.2, 0.3, 0);
    }

    /** Um item só, e nunca outro que guarde itens. */
    private void hold(Player player, ItemStack stack) {
        if (!getMainHandItem().isEmpty() || !stack.getItem().canFitInsideContainerItems()) return;
        setItemSlot(EquipmentSlot.MAINHAND, stack.copyWithCount(1));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack.copyWithCount(stack.getCount() - 1)); // pilha nova: no Criativo o jogo devolve a gasta, e ele devolve o item
        wave();
    }

    private void carry(ServerLevel level, Player player) {
        if (!SomniumSavedData.get(level.getServer()).hasBeatenBogeyman(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("somnium_insomnia_plane.patched_bear.stays"));
            return;
        }
        var item = new ItemStack(SomniumItems.PATCHED_BEAR);
        if (hasCustomName()) item.set(DataComponents.CUSTOM_NAME, getCustomName());
        if (!getMainHandItem().isEmpty()) item.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(getMainHandItem().copy())));
        playSound(SomniumSounds.of("entity.patched_bear.squeak"), 1, 1.2F);
        discard();
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.getCooldowns().addCooldown(item, PAUSE_TICKS);
    }

    /** Ao sair do item: consertado. Só segue alguém se for posto no Casarão. */
    public void unpack(ItemStack item) {
        if (level() instanceof ServerLevel level && level.structureManager().getStructureWithPieceAt(blockPosition(), structure -> structure.is(Somnium.id("wardrobe_manor"))) != null) setHomeTo(blockPosition(), HOUSE);
        entityData.set(MENDED, true);
        setCustomName(item.get(DataComponents.CUSTOM_NAME));
        setItemSlot(EquipmentSlot.MAINHAND, item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne());
        wave();
    }

    private void wave() {
        nextWave = level().getGameTime() + WAVE_TICKS;
        triggerAnim("action", "wave");
        playSound(SomniumSounds.of("entity.patched_bear.hum"), 0.7F, 1);
    }

    // Vida

    @Override
    protected void customServerAiStep(ServerLevel level) {
        MusicBoxBlockEntity box = fight;
        fight = null;
        sinceLamp++;
        if (onGround()) safe = position();
        if (downTicks > 0) downTicks--;
        if (downTicks > 0 || !isMended()) sit();
        else if (box != null && box.boss() != null) help(level, box);
        else {
            ServerPlayer leader = leader(level);
            if (leader != null) follow(leader);
            else {
                sit();
                greet(level);
            }
        }
    }

    private void sit() {
        getNavigation().stop();
        show(Mood.SIT);
    }

    private void greet(ServerLevel level) {
        Player near = level.getNearestPlayer(this, GREET);
        if (near == null) return;
        getLookControl().setLookAt(near);
        if (level.getGameTime() >= nextWave) wave();
    }

    /** O amigo, se está na casa. */
    private @Nullable ServerPlayer leader(ServerLevel level) {
        return friend != null && hasHome() && level.getPlayerByUUID(friend) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && isWithinHome(player.position()) ? player : null;
    }

    private void follow(ServerPlayer leader) {
        show(Mood.STAND);
        getLookControl().setLookAt(leader);
        double distance = distanceTo(leader);
        stuckTicks = distance > NEAR && getNavigation().isDone() ? stuckTicks + 1 : 0; // o amigo num andar a que ele não chega
        if (distance <= NEAR) getNavigation().stop();
        else if ((distance > FAR || stuckTicks > STUCK_TICKS) && leader.onGround() && level().noCollision(this, getBoundingBox().move(leader.position().subtract(position())))) {
            getNavigation().stop();
            teleportTo(leader.getX(), leader.getY(), leader.getZ());
        } else if (tickCount % 10 == 0) getNavigation().moveTo(leader, 1);
    }

    private void help(ServerLevel level, MusicBoxBlockEntity box) {
        if (box.boss().attack() == Attack.SEEK) { // apontar o verdadeiro acabaria com a brincadeira
            getNavigation().stop();
            show(Mood.COVER);
            return;
        }
        var exit = box.hideouts().stream().filter(Hideout::isPeeking).findFirst();
        if (exit.isPresent()) {
            getNavigation().stop();
            Vec3 way = exit.get().position().subtract(position());
            float turn = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
            setYRot(turn);
            setYBodyRot(turn);
            setYHeadRot(turn);
            if (mood() != Mood.POINT) playSound(SomniumSounds.of("entity.patched_bear.squeak"), 1.5F, 1);
            show(Mood.POINT);
            return;
        }
        show(Mood.STAND);
        var dark = box.lampsDark().stream().min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position())));
        if (sinceLamp < LAMP_TICKS || dark.isEmpty()) {
            Player near = level.getNearestPlayer(this, -1);
            if (near instanceof ServerPlayer player && distanceTo(player) <= FAR) follow(player);
            return;
        }
        BlockPos lamp = dark.get();
        if (Vec3.atBottomCenterOf(lamp).distanceTo(position()) > LAMP_REACH) {
            if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(lamp.getX() + 0.5, lamp.getY(), lamp.getZ() + 0.5, 1.2);
            return;
        }
        GiantLampBlock.set(level, lamp, true);
        GiantLampBlock.sound(level, lamp, true);
        sinceLamp = 0;
    }

    /** Só o que apaga de vez, como {@code /kill}, o tira do mundo. O resto o derruba sentado. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (source.getEntity() == null) return false; // afogar ou sufocar não o prende sentado
        if (downTicks == 0) playSound(SomniumSounds.of("entity.patched_bear.squeak"), 1, 0.9F);
        downTicks = DOWN_TICKS;
        return false;
    }

    /** Caiu no vazio: volta ao último chão. */
    @Override
    protected void onBelowWorld() {
        if (safe == null) safe = hasHome() ? Vec3.atBottomCenterOf(getHomePosition()) : position().with(net.minecraft.core.Direction.Axis.Y, level().getMaxY());
        setDeltaMovement(Vec3.ZERO);
        teleportTo(safe.x, safe.y, safe.z);
        resetFallDistance();
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    protected @Nullable SoundEvent getAmbientSound() { return isMended() ? SomniumSounds.of("entity.patched_bear.hum") : null; }

    @Override
    public int getAmbientSoundInterval() { return 400; }

    @Override
    protected float getSoundVolume() { return 0.4F; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("mended", isMended());
        output.storeNullable("friend", UUIDUtil.CODEC, friend);
        output.storeNullable("safe", Vec3.CODEC, safe);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(MENDED, input.getBooleanOr("mended", false));
        friend = input.read("friend", UUIDUtil.CODEC).orElse(null);
        safe = input.read("safe", Vec3.CODEC).orElse(null);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PatchedBear>("move", 4, test -> test.setAndContinue(mood() == Mood.STAND && test.isMoving() ? WALK : mood().animation)),
            new AnimationController<PatchedBear>("action", 2, test -> PlayState.STOP).triggerableAnim("wave", RawAnimation.begin().thenPlay("wave")).triggerableAnim("mend", RawAnimation.begin().thenPlay("mend")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
