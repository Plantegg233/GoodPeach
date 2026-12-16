package com.goodpeach.item;

import com.goodpeach.HatUtil;

import com.goodpeach.Advancements;
import com.goodpeach.BewitchUtil;
import com.goodpeach.entity.GoodPeachEntity;
import com.goodpeach.registry.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PeachStaffItem extends Item {
    private static final int CAST_TICKS = 20;
    private static final float YANDERE_CHANCE = 0.052F;
    private static final int CONFUSE_TICKS = 40;
    private static final int BEWITCH_TICKS = 263;
    private static final double RANGE = 6.0D;
    private static final double BREAK_RANGE = 10.0D;
    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    public static final Map<UUID, Integer> BABY_FARTS = new HashMap<>();

    public PeachStaffItem(Properties properties) {
        super(properties);
    }

    /** 玩家登出时清掉未完成的引导，避免 CASTS 里残留条目。 */
    public static void forgetCaster(UUID playerId) {
        CASTS.remove(playerId);
    }

    public static ItemAttributeModifiers createAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath("goodpeach", "staff_damage"),
                                2.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath("goodpeach", "staff_speed"),
                                -2.8D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public int getEnchantmentValue() {
        return 14;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !CASTS.containsKey(player.getUUID())) {
            LivingEntity target = findTarget(player);
            if (target != null) {
                CASTS.put(player.getUUID(), startCast(target));
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.8F, 1.2F);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public net.minecraft.world.InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                                       LivingEntity target, InteractionHand hand) {
        if (target == player || !target.isAlive() || target.isSpectator()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        player.startUsingItem(hand);
        if (!player.level().isClientSide && !CASTS.containsKey(player.getUUID())) {
            LivingEntity found = findTarget(player);
            if (found != null) {
                CASTS.put(player.getUUID(), startCast(found));
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.8F, 1.2F);
            }
        }
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remaining) {
        if (level.isClientSide || !(living instanceof Player player)) {
            return;
        }
        Cast cast = CASTS.get(player.getUUID());
        if (cast == null) {
            LivingEntity found = findTarget(player);
            if (found == null) {
                return;
            }
            cast = startCast(found);
            CASTS.put(player.getUUID(), cast);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        Entity entity = level.getEntity(cast.targetId);
        if (!(entity instanceof LivingEntity target) || !target.isAlive() || !player.isAlive()
                || player.distanceToSqr(target) > BREAK_RANGE * BREAK_RANGE) {
            cancel(player, cast);
            return;
        }
        if (!player.hasLineOfSight(target)) {
            cancel(player, cast);
            return;
        }

        cast.ticks++;
        spawnBeam(level, player, target, cast.ticks % 12 == 0 ? 1 : 0);
        if (cast.ticks == CAST_TICKS) {
            target.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT_CASTING, CONFUSE_TICKS, 0,
                    false, true, true));
            cast.confused = true;
            target.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.9F, 0.8F);
        }
        if (cast.ticks >= CAST_TICKS + CONFUSE_TICKS) {
            if (!isImmune(target)) {
                boolean allowed = true;
                if (target instanceof Villager villager) {
                    long until = villager.getPersistentData().getLong("goodpeach_bewitch_lock");
                    if (level.getGameTime() < until) {
                        allowed = false;
                    } else {
                        applyVillagerBewitch(villager, player);
                        villager.getPersistentData().putLong("goodpeach_bewitch_lock",
                                level.getGameTime() + 72000L);
                    }
                }
                if (allowed) {
                    int ticks = HatUtil.bewitchTicks(player, BEWITCH_TICKS);
                    if (isYandereCandidate(target, cast) && player.getRandom().nextFloat() < YANDERE_CHANCE) {
                        BewitchUtil.rememberCaster(target, player);
                        target.removeEffect(ModEffects.BEWITCHMENT);
                        target.addEffect(new MobEffectInstance(ModEffects.YANDERE, ticks * 3, 0, false, true, true));
                    } else {
                        BewitchUtil.applyBewitchment(target, player, ticks);
                    }
                    BewitchUtil.tryRainbow(target);
                    // A hat (or another immunity) may have swallowed the effect entirely; in that
                    // case nothing was bewitched, so no advancement and no wear on the staff.
                    boolean landed = target.hasEffect(ModEffects.BEWITCHMENT)
                            || target.hasEffect(ModEffects.YANDERE);
                    if (landed) {
                        if (player instanceof ServerPlayer serverPlayer) {
                            if (cast.enraged) {
                                Advancements.checkChill(serverPlayer, target);
                            }
                            if (target instanceof Monster) {
                                Advancements.grantChild(serverPlayer, Advancements.STAFF);
                            }
                        }
                        if (!player.getAbilities().instabuild) {
                            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                        }
                    }
                }
            }
            target.removeEffect(ModEffects.BEWITCHMENT_CASTING);
            CASTS.remove(player.getUUID());
            player.stopUsingItem();
        }
    }

    /** Anything with a real attack can turn 痴狂 - monsters, plus angry mobs that were hunting a player. */
    private static boolean isYandereCandidate(LivingEntity target, Cast cast) {
        if (target instanceof Monster) {
            return true;
        }
        return cast.enraged && (target instanceof Wolf || target instanceof Llama || target instanceof AbstractGolem
                || target instanceof Panda || target instanceof PolarBear || target instanceof Bee);
    }

    private static void applyVillagerBewitch(Villager villager, Player player) {
        villager.getGossips().add(player.getUUID(), GossipType.MINOR_NEGATIVE, 25);
        ServerLevel level = (ServerLevel) villager.level();
        if (villager.isBaby()) {
            BABY_FARTS.put(villager.getUUID(), 40);
            if (player instanceof ServerPlayer serverPlayer) {
                Advancements.grantChild(serverPlayer, Advancements.KID);
            }
            level.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0.28F, 0.12F), 1.0F),
                    villager.getX(), villager.getY() + 0.5D, villager.getZ(),
                    30, 0.35D, 0.35D, 0.35D, 0.0D);
            level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO,
                    SoundSource.NEUTRAL, 1.0F, 0.55F);
            Vec3 away = villager.position().subtract(player.position());
            if (away.lengthSqr() < 1.0E-4D) {
                away = new Vec3(1.0D, 0.0D, 0.0D);
            }
            away = away.normalize().scale(4.0D);
            villager.getNavigation().moveTo(villager.getX() + away.x, villager.getY(),
                    villager.getZ() + away.z, 1.6D);
            return;
        }
        if (villager.getVillagerData().getProfession() == VillagerProfession.NITWIT) {
            throwGift(villager, player, new ItemStack(Items.EMERALD));
            return;
        }
        if (villager.getVillagerData().getProfession() == VillagerProfession.NONE) {
            return;
        }
        MerchantOffers offers = villager.getOffers();
        if (!offers.isEmpty()) {
            int limit = Math.min(2, offers.size());
            MerchantOffer chosen = null;
            for (int i = 0; i < limit; i++) {
                MerchantOffer offer = offers.get(i);
                if (villager.getVillagerData().getProfession() == VillagerProfession.LIBRARIAN
                        && offer.getResult().is(Items.ENCHANTED_BOOK)) {
                    continue;
                }
                chosen = offer;
                break;
            }
            if (chosen != null) {
                throwGift(villager, player, chosen.getResult().copy());
            }
        }
    }

    private static void throwGift(Villager villager, Player player, ItemStack gift) {
        if (gift.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(villager.level(), villager.getX(), villager.getY() + 1.0D,
                villager.getZ(), gift);
        Vec3 dir = player.position().add(0.0D, 0.7D, 0.0D).subtract(item.position());
        if (dir.lengthSqr() < 1.0E-4D) {
            dir = new Vec3(0.0D, 1.0D, 0.0D);
        }
        dir = dir.normalize().scale(0.3D);
        item.setDeltaMovement(dir.x, 0.25D, dir.z);
        item.setPickUpDelay(20);
        villager.level().addFreshEntity(item);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!level.isClientSide && living instanceof Player player) {
            Cast cast = CASTS.get(player.getUUID());
            if (cast != null) {
                cancel(player, cast);
            }
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    private static void cancel(Player player, Cast cast) {
        if (!cast.confused) {
            Entity entity = player.level().getEntity(cast.targetId);
            if (entity instanceof LivingEntity living) {
                living.removeEffect(ModEffects.BEWITCHMENT_CASTING);
            }
        }
        CASTS.remove(player.getUUID());
        player.stopUsingItem();
    }

    private static LivingEntity findTarget(Player player) {
        return findTarget(player, RANGE);
    }

    private static LivingEntity findTarget(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDistance = range;
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            maxDistance = eye.distanceTo(blockHit.getLocation());
        }
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(maxDistance)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, searchBox,
                entity -> entity instanceof LivingEntity && entity != player && entity.isPickable(),
                maxDistance * maxDistance);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity living)
                || living == player || !living.isAlive() || living.isSpectator()) {
            return null;
        }
        return living;
    }

    public static boolean isCasting(Player player) {
        return CASTS.containsKey(player.getUUID());
    }

    public static boolean isImmune(LivingEntity target) {
        return target instanceof EnderDragon || target instanceof WitherBoss || target instanceof Warden
                || target instanceof ElderGuardian || target instanceof GoodPeachEntity;
    }

    private static void spawnBeam(Level level, Player player, LivingEntity target, int hearts) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(0.55D));
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 delta = to.subtract(from);
        int steps = 3;
        for (int i = 0; i < steps; i++) {
            double t = (i + 0.5D) / steps;
            double x = from.x + delta.x * t + (player.getRandom().nextDouble() - 0.5D) * 0.08D;
            double y = from.y + delta.y * t + (player.getRandom().nextDouble() - 0.5D) * 0.08D;
            double z = from.z + delta.z * t + (player.getRandom().nextDouble() - 0.5D) * 0.08D;
            Vector3f color = i % 2 == 0 ? new Vector3f(0.96F, 0.42F, 0.90F) : new Vector3f(0.62F, 0.36F, 0.95F);
            server.sendParticles(new DustParticleOptions(color, 0.9F), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (hearts > 0) {
            double t = 0.35D + player.getRandom().nextDouble() * 0.3D;
            server.sendParticles(ParticleTypes.HEART,
                    from.x + delta.x * t, from.y + delta.y * t, from.z + delta.z * t,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static Cast startCast(LivingEntity target) {
        Cast cast = new Cast(target.getId());
        if (target instanceof Mob mob) {
            cast.enraged = mob.getTarget() instanceof Player;
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        return cast;
    }

    private static final class Cast {
        private final int targetId;
        private int ticks;
        private boolean confused;
        private boolean enraged;

        private Cast(int targetId) {
            this.targetId = targetId;
        }
    }
}
