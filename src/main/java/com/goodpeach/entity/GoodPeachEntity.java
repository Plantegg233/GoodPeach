package com.goodpeach.entity;

import com.goodpeach.Advancements;
import com.goodpeach.registry.ModEffects;
import com.goodpeach.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class GoodPeachEntity extends TamableAnimal {
    private int danceTime;
    private int danceCooldown = 100;
    private boolean groupDance;
    private double danceCenterX;
    private double danceCenterY;
    private double danceCenterZ;
    private double danceSpeed = 1.2D;

    private int bewitchPhase;
    private int bewitchTicks;
    private int bewitchCooldown;
    private int villagerLockout;
    private boolean villagerGift;
    private int pigRideTicks;
    private int pigRideTotal;
    @Nullable
    private LivingEntity bewitchTarget;

    public GoodPeachEntity(EntityType<? extends GoodPeachEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(3, new FollowOwnerNoTeleportGoal(this, 1.3D, 8.0F, 2.0F));
        this.goalSelector.addGoal(4, new FollowBoneMealGoal(this, 1.2D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.3D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.tickDance();
            this.tickBewitch();
            this.tickPigRide();
            this.tryBewitchAngryBee();
        }
    }

    /** Every now and then a peach hops on a nearby pig for a while. */
    private void tickPigRide() {
        if (this.getVehicle() instanceof Pig pig) {
            if (!pig.isAlive()) {
                this.stopRiding();
                this.setNoAi(false);
                this.pigRideTicks = 0;
                return;
            }
            this.pigRideTicks++;
            this.getNavigation().stop();
            if (this.pigRideTicks >= this.pigRideTotal) {
                this.stopRiding();
                this.setNoAi(false);
                this.pigRideTicks = 0;
            }
            return;
        }
        this.pigRideTicks = 0;
        if (this.isTame() && this.isOrderedToSit()) {
            return;
        }
        if (this.getTarget() != null || this.getLastHurtByMob() != null) {
            return;
        }
        if (this.tickCount % 20 != 0 || this.random.nextFloat() >= 0.04F) {
            return;
        }
        List<Pig> pigs = this.level().getEntitiesOfClass(Pig.class, this.getBoundingBox().inflate(6.0D),
                pig -> pig.isAlive() && pig.getFirstPassenger() == null);
        if (pigs.isEmpty()) {
            return;
        }
        pigs.sort(java.util.Comparator.comparingDouble(this::distanceToSqr));
        Pig pig = pigs.get(0);
        if (this.distanceToSqr(pig) > 4.0D) {
            // Walk over first; never pop onto a pig from a few blocks away.
            this.getNavigation().moveTo(pig, 1.2D);
            return;
        }
        if (this.startRiding(pig, true)) {
            if (pig.getPassengers().size() > 1) {
                // Another peach grabbed the same pig in this very tick; only one may ride.
                this.stopRiding();
                return;
            }
            this.setNoAi(true);
            this.pigRideTicks = 0;
            this.pigRideTotal = 360 + this.random.nextInt(141);
        }
    }

    /** A tamed peach calms bees that are angry at its owner, which also completes "Chill Out!". */
    /** Bees are calmed by bewitchment like anything else, casting included. */
    private void tryBewitchAngryBee() {
        if (!this.isTame() || this.tickCount % 20 != 0) {
            return;
        }
        if (this.bewitchPhase != 0 || this.bewitchCooldown > 0) {
            return;
        }
        UUID ownerId = this.getOwnerUUID();
        if (ownerId == null) {
            return;
        }
        List<Bee> bees = this.level().getEntitiesOfClass(Bee.class, this.getBoundingBox().inflate(16.0D),
                bee -> bee.isAlive() && bee.isAngry()
                        && ownerId.equals(bee.getPersistentAngerTarget())
                        && this.hasLineOfSight(bee));
        if (bees.isEmpty()) {
            return;
        }
        this.beginBewitch(bees.get(0), false);
    }

    private void tickDance() {
        if (this.getPersistentData().getLong("goodpeach_summoning") > this.level().getGameTime()) {
            this.danceTime = 0;
            return;
        }
        if (this.danceTime > 0) {
            this.danceTime--;

            if (this.groupDance && this.danceTime > 100) {
                if (this.distanceToSqr(this.danceCenterX, this.danceCenterY, this.danceCenterZ) < 1.0D) {
                    this.danceTime = 100;
                } else {
                    if (this.danceTime % 10 == 0) {
                        this.getNavigation().moveTo(this.danceCenterX, this.danceCenterY, this.danceCenterZ, this.danceSpeed);
                    }
                    return;
                }
            }

            this.getNavigation().stop();

            if (this.danceTime % 12 == 0) {
                this.setDeltaMovement(this.getDeltaMovement().x,
                        0.22D + this.random.nextDouble() * 0.12D,
                        this.getDeltaMovement().z);
                this.hasImpulse = true;
            }
            if (this.danceTime % 8 == 0) {
                ServerLevel level = (ServerLevel) this.level();
                double px = this.getX();
                double py = this.getY() + this.getBbHeight() + 0.25D;
                double pz = this.getZ();
                int kind = (this.danceTime / 8) % 3;
                if (kind == 0) {
                    level.sendParticles(ParticleTypes.NOTE, px, py, pz, 1, 0.2D, 0.2D, 0.2D, this.random.nextDouble());
                } else if (kind == 1) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, px, py, pz, 1, 0.3D, 0.3D, 0.3D, 0.0D);
                } else {
                    level.sendParticles(ParticleTypes.HEART, px, py, pz, 1, 0.3D, 0.3D, 0.3D, 0.0D);
                }
            }
            if ((this.danceTime + this.getId()) % 25 == 0) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.CAT_AMBIENT,
                        SoundSource.NEUTRAL, 0.7F, 1.0F + this.random.nextFloat() * 0.3F);
            }
            return;
        }

        if (this.danceCooldown > 0) {
            this.danceCooldown--;
            return;
        }

        if (!this.isTame()) {
            List<GoodPeachEntity> wild = this.level().getEntitiesOfClass(GoodPeachEntity.class,
                    this.getBoundingBox().inflate(15.0D), e -> e != this && !e.isTame() && e.danceTime <= 0);
            if (wild.size() >= 2) {
                double cx = this.getX();
                double cy = this.getY();
                double cz = this.getZ();
                for (GoodPeachEntity other : wild) {
                    cx += other.getX();
                    cy += other.getY();
                    cz += other.getZ();
                }
                int n = wild.size() + 1;
                this.danceCenterX = cx / n;
                this.danceCenterY = cy / n;
                this.danceCenterZ = cz / n;
                this.groupDance = true;
                this.danceSpeed = 1.2D;
                this.danceTime = 180;
                this.danceCooldown = 320;
                this.getNavigation().moveTo(this.danceCenterX, this.danceCenterY, this.danceCenterZ, 1.2D);
            }
            return;
        }

        if (this.isOrderedToSit()) {
            return;
        }

        if (!this.getNavigation().isDone()) {
            return;
        }

        if (this.getOwner() instanceof Player owner && owner.isSleeping()
                && this.distanceToSqr(owner) < 64.0D && this.random.nextFloat() < 0.7F) {
            owner.getSleepingPos().ifPresent(pos -> {
                BlockPos foot = pos;
                BlockState state = this.level().getBlockState(pos);
                if (state.getBlock() instanceof BedBlock) {
                    BedPart part = state.getValue(BedBlock.PART);
                    Direction facing = state.getValue(BedBlock.FACING);
                    if (part == BedPart.HEAD) {
                        foot = pos.relative(facing.getOpposite());
                    }
                }
                this.danceCenterX = foot.getX() + 0.5D;
                this.danceCenterY = foot.getY() + 0.5625D;
                this.danceCenterZ = foot.getZ() + 0.5D;
                this.groupDance = true;
                this.danceSpeed = 1.6D;
                this.danceTime = 170;
                this.danceCooldown = 300;
                this.getNavigation().moveTo(this.danceCenterX, this.danceCenterY, this.danceCenterZ, 1.6D);
            });
            return;
        }

        long tamedNear = this.level().getEntitiesOfClass(GoodPeachEntity.class,
                        this.getBoundingBox().inflate(6.0D),
                        e -> e != this && e.isTame() && e.getNavigation().isDone())
                .size();
        if (this.random.nextFloat() < 0.005F || tamedNear >= 2) {
            this.danceTime = 80 + this.random.nextInt(60);
            this.danceCooldown = 300;
        }
    }

    private void tickBewitch() {
        if (this.villagerLockout > 0) {
            this.villagerLockout--;
        }
        if (this.bewitchCooldown > 0) {
            this.bewitchCooldown--;
        }
        long now = this.level().getGameTime();
        if (this.getPersistentData().getLong("goodpeach_summoning") > now) {
            if (this.bewitchPhase != 0) {
                this.cancelBewitch();
            }
            return;
        }
        if (this.bewitchPhase == 0 && this.getPersistentData().getLong("goodpeach_summon_cd") > now) {
            return;
        }

        if (this.bewitchPhase != 0) {
            if (this.isDeadOrDying() || this.bewitchTarget == null || !this.bewitchTarget.isAlive()
                    || this.bewitchTarget.level() != this.level()) {
                this.cancelBewitch();
                return;
            }
            if (this.distanceToSqr(this.bewitchTarget) > 400.0D) {
                this.cancelBewitch();
                return;
            }

            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            this.bewitchTicks--;

            if (this.bewitchTicks % 6 == 0) {
                this.spawnBewitchParticles(this, 4, 1);
            }

            if (this.bewitchPhase == 1) {
                if (this.bewitchTicks <= 0) {
                    this.bewitchPhase = 2;
                    this.bewitchTicks = 104;
                    this.removeEffect(ModEffects.BEWITCHMENT_CASTING);
                    this.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT_CASTING, 104, 0,
                            false, true, true));
                    if (this.bewitchTarget instanceof Player player) {
                        player.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT_CASTING, 104, 0,
                                false, false, false));
                    } else if (this.bewitchTarget != null) {
                        this.bewitchTarget.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT_CASTING, 104, 0,
                                false, false, false));
                    }
                }
            } else {
                if (this.bewitchTicks % 4 == 0) {
                    this.spawnLinkParticles();
                }
                if (this.bewitchTarget instanceof Player) {
                    if (this.bewitchTicks % 12 == 0) {
                        this.spawnBewitchParticles(this.bewitchTarget, 1, 0);
                    }
                } else if (this.bewitchTicks % 8 == 0) {
                    this.spawnBewitchParticles(this.bewitchTarget, 2, 1);
                }
                if (this.villagerGift && this.bewitchTarget instanceof Villager villager
                        && this.bewitchTicks % 10 == 0) {
                    villager.getNavigation().moveTo(this, 1.2D);
                }
                if (this.bewitchTicks <= 0) {
                    this.finishBewitch();
                }
            }
            return;
        }

        if (this.bewitchCooldown > 0 || this.tickCount % 20 != 0) {
            return;
        }

        if (!this.isTame() && this.villagerLockout <= 0 && this.random.nextInt(6000) == 0) {
            Villager farmer = this.findFarmer();
            if (farmer != null) {
                this.beginBewitch(farmer, true);
                this.villagerLockout = 6000;
                return;
            }
        }

        LivingEntity target = this.findBewitchTarget();
        if (target != null) {
            this.beginBewitch(target, false);
        }
    }

    private void beginBewitch(LivingEntity target, boolean villagerGift) {
        this.bewitchTarget = target;
        this.villagerGift = villagerGift;
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        this.bewitchPhase = 1;
        this.bewitchTicks = 20;
        this.getNavigation().stop();
        this.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT_CASTING, 20, 0, false, true, true));
    }

    @Nullable
    private Villager findFarmer() {
        List<Villager> farmers = this.level().getEntitiesOfClass(Villager.class,
                this.getBoundingBox().inflate(12.0D),
                v -> v.isAlive() && !v.isBaby()
                        && v.getVillagerData().getProfession() == VillagerProfession.FARMER
                        && this.hasLineOfSight(v));
        return farmers.isEmpty() ? null : farmers.get(0);
    }

    @Nullable
    private LivingEntity findBewitchTarget() {
        long now = this.level().getGameTime();
        if (this.getPersistentData().getLong("goodpeach_summoning") > now
                || this.getPersistentData().getLong("goodpeach_summon_cd") > now) {
            return null;
        }
        LivingEntity attacker = this.getLastHurtByMob();
        if (this.isValidBewitchTarget(attacker)) {
            return attacker;
        }

        if (this.isTame() && this.getOwner() instanceof Player owner) {
            LivingEntity ownerAttacker = owner.getLastHurtByMob();
            if (this.isValidBewitchTarget(ownerAttacker)) {
                return ownerAttacker;
            }
            List<Llama> llamas = this.level().getEntitiesOfClass(Llama.class,
                    this.getBoundingBox().inflate(16.0D),
                    l -> l.isAlive() && !l.hasEffect(ModEffects.BEWITCHMENT)
                            && this.isValidBewitchTarget(l) && l.getTarget() instanceof Player);
            if (!llamas.isEmpty()) {
                return llamas.get(0);
            }
            List<Wolf> wolves = this.level().getEntitiesOfClass(Wolf.class,
                    this.getBoundingBox().inflate(16.0D),
                    w -> w.isAlive() && !w.hasEffect(ModEffects.BEWITCHMENT)
                            && this.isValidBewitchTarget(w) && w.isAngryAt(owner));
            if (!wolves.isEmpty()) {
                return wolves.get(0);
            }
            List<Panda> pandas = this.level().getEntitiesOfClass(Panda.class,
                    this.getBoundingBox().inflate(16.0D),
                    p -> p.isAlive() && !p.hasEffect(ModEffects.BEWITCHMENT)
                            && this.isValidBewitchTarget(p) && p.getTarget() instanceof Player);
            if (!pandas.isEmpty()) {
                return pandas.get(0);
            }
            List<AbstractGolem> golems = this.level().getEntitiesOfClass(AbstractGolem.class,
                    this.getBoundingBox().inflate(16.0D),
                    g -> g.getTarget() == owner && g.isAlive()
                            && !g.hasEffect(ModEffects.BEWITCHMENT));
            if (!golems.isEmpty()) {
                return golems.get(0);
            }
        }

        double range = this.isTame() ? 8.0D : 5.0D;
        List<Monster> monsters = this.level().getEntitiesOfClass(Monster.class,
                this.getBoundingBox().inflate(range), this::isValidBewitchTarget);
        if (!monsters.isEmpty()) {
            monsters.sort(Comparator.comparingDouble(this::distanceToSqr));
            return monsters.get(0);
        }

        for (GoodPeachEntity peach : this.level().getEntitiesOfClass(GoodPeachEntity.class,
                this.getBoundingBox().inflate(8.0D), e -> e != this)) {
            LivingEntity peachAttacker = peach.getLastHurtByMob();
            if (this.isValidBewitchTarget(peachAttacker)) {
                return peachAttacker;
            }
        }
        return null;
    }

    /**
     * A peach riding a pig must not register as the pig's controlling passenger: vanilla gates
     * RandomStrollGoal (and a few other goals) on hasControllingPassenger(), so the pig would
     * otherwise stand frozen with a peach on its back.
     */
    @Override
    public boolean canControlVehicle() {
        return false;
    }

    public boolean canBewitch() {
        return this.bewitchCooldown <= 0 && this.bewitchPhase == 0;
    }

    private boolean isValidBewitchTarget(@Nullable LivingEntity target) {
        if (target == null || target == this || !target.isAlive()) {
            return false;
        }
        if (target.hasEffect(ModEffects.BEWITCHMENT)) {
            return false;
        }
        if (target instanceof Warden || target instanceof EnderMan || target instanceof EnderDragon
                || target instanceof Witch || target instanceof WitherBoss || target instanceof ElderGuardian) {
            return false;
        }
        if (target instanceof GoodPeachEntity) {
            return false;
        }
        if (!(target instanceof Player) && !(target instanceof Monster) && !(target instanceof Wolf)
                && !(target instanceof Llama) && !(target instanceof Panda) && !(target instanceof Bee)) {
            return false;
        }
        if ((target instanceof Wolf || target instanceof Llama || target instanceof Panda || target instanceof Bee)
                && !this.isTame()) {
            return false;
        }
        if (target instanceof Panda panda && !(panda.getTarget() instanceof Player)) {
            return false;
        }
        if (this.isTame() && this.isOwnedBy(target)) {
            return false;
        }
        return this.distanceToSqr(target) <= 256.0D;
    }

    private void finishBewitch() {
        if (this.bewitchTarget != null) {
            this.bewitchTarget.removeEffect(ModEffects.BEWITCHMENT_CASTING);
            if (this.bewitchTarget instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (this.bewitchTarget instanceof Wolf wolf) {
                wolf.setPersistentAngerTarget(null);
                wolf.setRemainingPersistentAngerTime(0);
                wolf.setLastHurtByMob(null);
                wolf.setTarget(null);
                wolf.getNavigation().stop();
            }
            if (this.bewitchTarget instanceof Llama llama) {
                llama.setTarget(null);
                llama.setLastHurtByMob(null);
                llama.getNavigation().stop();
            }
            if (this.bewitchTarget instanceof Panda panda) {
                panda.setTarget(null);
                panda.setLastHurtByMob(null);
                panda.getNavigation().stop();
            }
            if (this.bewitchTarget instanceof Bee bee) {
                bee.stopBeingAngry();
                bee.setTarget(null);
                bee.setLastHurtByMob(null);
            }
            if (this.villagerGift && this.bewitchTarget instanceof Villager villager) {
                villager.spawnAtLocation(new ItemStack(Items.BONE_MEAL));
            }
            if (!(this.bewitchTarget instanceof Player)) {
                this.bewitchTarget.getPersistentData().remove("goodpeach_friendly");
            }
            this.bewitchTarget.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT, 263, 0, false, true, true));
            com.goodpeach.BewitchUtil.rememberCaster(this.bewitchTarget, this);
            com.goodpeach.BewitchUtil.tryRainbow(this.bewitchTarget);
            this.bewitchCooldown = this.villagerGift ? 1200 : 2400;
        }
        this.removeEffect(ModEffects.BEWITCHMENT_CASTING);
        this.bewitchPhase = 0;
        this.bewitchTicks = 0;
        this.bewitchTarget = null;
        this.villagerGift = false;
    }

    private void cancelBewitch() {
        if (this.bewitchTarget != null) {
            this.bewitchTarget.removeEffect(ModEffects.BEWITCHMENT_CASTING);
            if (this.bewitchTarget instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
        this.removeEffect(ModEffects.BEWITCHMENT_CASTING);
        this.bewitchPhase = 0;
        this.bewitchTicks = 0;
        this.bewitchTarget = null;
        this.villagerGift = false;
    }

    private void spawnBewitchParticles(LivingEntity entity, int dustCount, int heartCount) {
        ServerLevel level = (ServerLevel) this.level();
        double x = entity.getX();
        double y = entity.getY() + entity.getBbHeight() * 0.6D;
        double z = entity.getZ();
        if (dustCount > 0) {
            level.sendParticles(new DustParticleOptions(new Vector3f(0.96F, 0.42F, 0.90F), 1.2F),
                    x, y, z, dustCount, 0.3D, 0.4D, 0.3D, 0.01D);
        }
        if (heartCount > 0) {
            level.sendParticles(ParticleTypes.HEART, x, y + 0.35D, z, heartCount, 0.25D, 0.25D, 0.25D, 0.0D);
        }
    }

    private void spawnLinkParticles() {
        if (this.bewitchTarget == null) {
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        Vec3 from = this.position().add(0.0D, this.getBbHeight() * 0.6D, 0.0D);
        Vec3 to = this.bewitchTarget.position()
                .add(0.0D, this.bewitchTarget.getBbHeight() * 0.6D, 0.0D);
        for (int i = 0; i < 8; i++) {
            double t = (i + 0.5D) / 8.0D;
            double x = from.x + (to.x - from.x) * t + (this.random.nextDouble() - 0.5D) * 0.3D;
            double y = from.y + (to.y - from.y) * t + (this.random.nextDouble() - 0.5D) * 0.3D;
            double z = from.z + (to.z - from.z) * t + (this.random.nextDouble() - 0.5D) * 0.3D;
            Vector3f color = i % 2 == 0
                    ? new Vector3f(0.96F, 0.42F, 0.90F)
                    : new Vector3f(0.62F, 0.36F, 0.95F);
            level.sendParticles(new DustParticleOptions(color, 1.0F), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (this.random.nextFloat() < 0.4F) {
            double t = this.random.nextDouble();
            level.sendParticles(ParticleTypes.HEART,
                    from.x + (to.x - from.x) * t,
                    from.y + (to.y - from.y) * t,
                    from.z + (to.z - from.z) * t,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    public int getBewitchPhase() {
        return this.bewitchPhase;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (stack.is(Items.LEAD)) {
            return InteractionResult.PASS;
        }

        if (!this.isTame() && stack.is(Items.BONE_MEAL)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (this.random.nextFloat() < 0.15F) {
                this.setTame(true, true);
                this.setOwnerUUID(player.getUUID());
                this.setPersistenceRequired();
                if (player instanceof ServerPlayer serverPlayer) {
                    Advancements.grantChild(serverPlayer, Advancements.TAME);
                }
                if (!this.level().isClientSide) {
                    ((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART,
                            this.getX(), this.getY() + this.getBbHeight() + 0.2D, this.getZ(),
                            7, 0.3D, 0.3D, 0.3D, 0.0D);
                }
                this.level().playSound(null, this.blockPosition(), SoundEvents.CAT_PURR,
                        SoundSource.NEUTRAL, 1.0F, 1.0F);
            } else if (!this.level().isClientSide) {
                ((ServerLevel) this.level()).sendParticles(ParticleTypes.SMOKE,
                        this.getX(), this.getY() + this.getBbHeight() * 0.6D, this.getZ(),
                        6, 0.25D, 0.25D, 0.25D, 0.01D);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (this.isTame() && this.isOwnedBy(player)) {
            if (player.isShiftKeyDown()) {
                for (int i = 0; i < 3; i++) {
                    this.level().playSound(null, this.blockPosition(), SoundEvents.CAT_AMBIENT,
                            SoundSource.NEUTRAL, 0.8F, 1.1F + i * 0.15F);
                }
                this.level().playSound(null, this.blockPosition(), SoundEvents.CAT_PURR,
                        SoundSource.NEUTRAL, 1.0F, 1.0F);
                if (!this.level().isClientSide) {
                    ((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART,
                            this.getX(), this.getY() + this.getBbHeight() + 0.2D, this.getZ(),
                            5, 0.3D, 0.3D, 0.3D, 0.0D);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            this.setOrderedToSit(!this.isOrderedToSit());
            this.jumping = false;
            this.navigation.stop();
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable(this.isOrderedToSit()
                        ? "message.goodpeach.peach.sit"
                        : "message.goodpeach.peach.follow"), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.getVehicle() instanceof Pig) {
            this.stopRiding();
            this.setNoAi(false);
            this.pigRideTicks = 0;
        }
        return hurt;
    }

    /** Drops come from data/goodpeach/loot_table/entities/wizard_peach.json (no looting function, so Looting does nothing). */
    @Override
    public void die(DamageSource source) {
        super.die(source);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAT_DEATH;
    }
}
