package dev.somnium.item;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverClone;
import dev.somnium.entity.Solidify;
import dev.somnium.platform.Registrar;
import dev.somnium.registry.SomniumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Equipamento de Vigília e o que cada peça faz por quem a veste. */
public final class WakefulnessItems {
    public static final TagKey<EntityType<?>> ONEIRIC = TagKey.create(Registries.ENTITY_TYPE, Somnium.id("oneiric")), NO_FLAT_BONUS = TagKey.create(Registries.ENTITY_TYPE, Somnium.id("no_flat_bonus"));
    private static final TagKey<Item> REPAIRS = TagKey.create(Registries.ITEM, Somnium.id("repairs_wakefulness"));
    private static final TagKey<Block> INSTANT = TagKey.create(Registries.BLOCK, Somnium.id("wakefulness_instant")), SHOVEL_INSTANT = TagKey.create(Registries.BLOCK, Somnium.id("wakefulness_shovel_instant"));

    // Números do Diamante, com reparo próprio.
    private static final ToolMaterial TOOL = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 8, 3, 10, REPAIRS);
    private static final ArmorMaterial ARMOR = new ArmorMaterial(33, Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 8, ArmorType.HELMET, 3), 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2, 0, REPAIRS,
        ResourceKey.create(EquipmentAssets.ROOT_ID, Somnium.id("wakefulness")));

    private static final float ONEIRIC_BONUS = 3, ONEIRIC_PROTECTION = 0.8F, INSTANT_SPEED = 60;
    private static final double FALL_REDUCTION = -0.3, INVERSION_FALL = 0.5, SET_SPEED = 0.1, CLONE_RANGE = 64;
    private static final int SOLID_TICKS = 40, HASTE_TICKS = 60, REVEAL_TICKS = 40, SOFT_FALL_TICKS = 140;
    /** Até quando a próxima queda de cada um é a da Inversão. */
    private static final Map<ServerPlayer, Long> SOFT_FALLS = new WeakHashMap<>();
    private static final AttributeModifier SET_BONUS = new AttributeModifier(Somnium.id("wakefulness_set"), SET_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    public static Item SWORD, PICKAXE, AXE, SHOVEL, HOE, SPEAR, HELMET, CHESTPLATE, LEGGINGS, BOOTS;

    private WakefulnessItems() {}

    public static void register(Registrar registrar) {
        SWORD = SomniumItems.item(registrar, "wakefulness_sword", Sword::new, SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane.wakefulness_sword", 2).sword(TOOL, 3, -2.4F));
        PICKAXE = SomniumItems.item(registrar, "wakefulness_pickaxe", Pickaxe::new, SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane.wakefulness_pickaxe", 1).pickaxe(TOOL, 1, -2.8F).delayedComponent(DataComponents.TOOL, context -> digger(context, INSTANT, BlockTags.MINEABLE_WITH_PICKAXE)));
        AXE = SomniumItems.item(registrar, "wakefulness_axe", Weapon::new, SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane.wakefulness_axe", 1).axe(TOOL, 5, -3));
        SHOVEL = SomniumItems.item(registrar, "wakefulness_shovel", Item::new, SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane.wakefulness_shovel", 1).shovel(TOOL, 1.5F, -3)
            .delayedComponent(DataComponents.TOOL, context -> digger(context, SHOVEL_INSTANT, BlockTags.MINEABLE_WITH_SHOVEL)));
        HOE = SomniumItems.item(registrar, "wakefulness_hoe", Item::new, new Item.Properties().hoe(TOOL, -3, 0));
        SPEAR = SomniumItems.item(registrar, "wakefulness_spear", Weapon::new, SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane.wakefulness_spear", 1).spear(TOOL, 1.05F, 1.075F, 0.5F, 3, 10, 6.5F, 5.1F, 10, 4.6F));
        HELMET = armor(registrar, "wakefulness_helmet", ArmorType.HELMET, Function.identity());
        CHESTPLATE = armor(registrar, "wakefulness_chestplate", ArmorType.CHESTPLATE, Function.identity());
        LEGGINGS = armor(registrar, "wakefulness_leggings", ArmorType.LEGGINGS, Function.identity());
        BOOTS = armor(registrar, "wakefulness_boots", ArmorType.BOOTS, properties -> properties.attributes(ARMOR.createAttributes(ArmorType.BOOTS).withModifierAdded(Attributes.FALL_DAMAGE_MULTIPLIER,
            new AttributeModifier(Somnium.id("wakefulness_boots"), FALL_REDUCTION, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.FEET)));
    }

    /** Como a ferramenta comum, mas o que está em {@code instant} sai na hora. */
    private static Tool digger(HolderGetter.Provider blocks, TagKey<Block> instant, TagKey<Block> mineable) {
        return new Tool(List.of(Tool.Rule.minesAndDrops(blocks.getOrThrow(instant), INSTANT_SPEED), Tool.Rule.deniesDrops(blocks.getOrThrow(TOOL.incorrectBlocksForDrops())), Tool.Rule.minesAndDrops(blocks.getOrThrow(mineable), TOOL.speed())), 1, 1, true);
    }

    private static Item armor(Registrar registrar, String name, ArmorType type, Function<Item.Properties, Item.Properties> extra) {
        return SomniumItems.item(registrar, name, Item::new, extra.apply(SomniumItems.described(new Item.Properties(), "item.somnium_insomnia_plane." + name, type == ArmorType.CHESTPLATE ? 1 : 2).humanoidArmor(ARMOR, type)));
    }

    /** O bônus fixo contra seres oníricos vale neste alvo? */
    static boolean takesFlatBonus(Entity victim) { return victim.is(ONEIRIC) && !victim.is(NO_FLAT_BONUS); }

    private static boolean wears(LivingEntity entity, EquipmentSlot slot, Item piece) { return entity.getItemBySlot(slot).is(piece); }

    public static boolean wearsHelmet(LivingEntity entity) { return wears(entity, EquipmentSlot.HEAD, HELMET); }

    public static boolean wearsBoots(LivingEntity entity) { return wears(entity, EquipmentSlot.FEET, BOOTS); }

    private static boolean wearsAll(LivingEntity entity) {
        return wears(entity, EquipmentSlot.HEAD, HELMET) && wears(entity, EquipmentSlot.CHEST, CHESTPLATE) && wearsLeggings(entity) && wearsBoots(entity);
    }

    /** O elmo recusa este efeito? */
    public static boolean isImmune(LivingEntity entity, MobEffectInstance effect) {
        return (effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS)) && wears(entity, EquipmentSlot.HEAD, HELMET);
    }

    /** As calças cortam a Lentidão e a Levitação pela metade. */
    public static MobEffectInstance shorten(LivingEntity entity, MobEffectInstance effect) {
        return (effect.is(MobEffects.SLOWNESS) || effect.is(MobEffects.LEVITATION)) && wearsLeggings(entity) ? effect.withScaledDuration(0.5F) : effect;
    }

    public static boolean wearsLeggings(LivingEntity entity) { return wears(entity, EquipmentSlot.LEGS, LEGGINGS); }

    /** O elmo mostra a {@code viewer} que este é o Tecelão verdadeiro, depois de um tempo entre as cópias. */
    public static boolean marksReal(Player viewer, Entity entity) {
        return entity instanceof NightmareWeaver && !(entity instanceof WeaverClone) && wears(viewer, EquipmentSlot.HEAD, HELMET)
            && !entity.level().getEntitiesOfClass(WeaverClone.class, entity.getBoundingBox().inflate(CLONE_RANGE), clone -> clone.tickCount >= REVEAL_TICKS).isEmpty();
    }

    /** A Inversão de Gravidade acabou de jogar este jogador para cima. */
    public static void softenNextFall(ServerPlayer player) { SOFT_FALLS.put(player, player.level().getGameTime() + SOFT_FALL_TICKS); }

    /** O dano que chega à armadura de quem usa o peitoral, ou as botas depois da Inversão. */
    public static float protect(LivingEntity entity, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FALL) && entity instanceof ServerPlayer player) {
            Long until = SOFT_FALLS.remove(player);
            // A queda já chega aqui com o corte das botas; o total é que vira metade.
            return until != null && player.level().getGameTime() <= until && wearsBoots(player) ? damage * (float) (INVERSION_FALL / (1 + FALL_REDUCTION)) : damage;
        }
        return source.getEntity() != null && source.getEntity().is(ONEIRIC) && wears(entity, EquipmentSlot.CHEST, CHESTPLATE) ? damage * ONEIRIC_PROTECTION : damage;
    }

    public static void tick(ServerPlayer player) {
        if (wears(player, EquipmentSlot.HEAD, HELMET)) {
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.DARKNESS);
        }
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean bonus = wearsAll(player) && Penumbra.isAt(player.level(), player.blockPosition());
        if (bonus == speed.hasModifier(SET_BONUS.id())) return;
        if (bonus) speed.addTransientModifier(SET_BONUS);
        else speed.removeModifier(SET_BONUS);
    }

    private static class Weapon extends Item {
        Weapon(Properties properties) { super(properties); }

        @Override
        public float getAttackDamageBonus(Entity victim, float damage, DamageSource source) { return takesFlatBonus(victim) ? ONEIRIC_BONUS : 0; }
    }

    private static class Sword extends Weapon {
        Sword(Properties properties) { super(properties); }

        @Override
        public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.hurtEnemy(stack, victim, attacker);
            if (victim instanceof Solidify vex) vex.somnium$solidify(SOLID_TICKS);
        }
    }

    private static class Pickaxe extends Item {
        Pickaxe(Properties properties) { super(properties); }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
            // Vale a luz onde o jogador está: dentro do bloco quebrado é sempre escuro.
            if (!level.isClientSide() && Penumbra.isAt(level, miner.blockPosition())) miner.addEffect(new MobEffectInstance(MobEffects.HASTE, HASTE_TICKS));
            return super.mineBlock(stack, level, state, pos, miner);
        }
    }
}
