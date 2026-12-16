package com.goodpeach.item;

import com.goodpeach.HatUtil;

import com.goodpeach.Advancements;
import com.goodpeach.BewitchUtil;
import com.goodpeach.entity.GoodPeachEntity;
import com.goodpeach.registry.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BoneWhistleItem extends Item {
    private static final Map<UUID, Summon> SUMMONS = new HashMap<>();
    private static final List<RingEffect> RINGS = new ArrayList<>();
    private static final long PARTICIPANT_LOCK = 6000L;

    public BoneWhistleItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown(this, 100);
        ServerLevel server = (ServerLevel) level;
        long now = level.getGameTime();
        List<GoodPeachEntity> peaches = level.getEntitiesOfClass(GoodPeachEntity.class,
                player.getBoundingBox().inflate(15.0D),
                p -> p.isAlive() && !(p.isTame() && p.isOrderedToSit()));
        long eligible = peaches.size();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            flat = new Vec3(0.0D, 0.0D, 1.0D);
        }
        flat = flat.normalize().scale(5.0D);
        Vec3 center = new Vec3(player.getX() + flat.x, player.getY(), player.getZ() + flat.z);
        int count = peaches.size();
        String[] shapes = {"triangle", "square", "circle"};
        String shape = shapes[player.getRandom().nextInt(shapes.length)];
        String shapeName = switch (shape) {
            case "triangle" -> "message.goodpeach.shape.triangle";
            case "square" -> "message.goodpeach.shape.square";
            default -> "message.goodpeach.shape.circle";
        };
        double radius = Math.min(6.0D, 1.6D + count * 0.22D);
        List<Vec3> spots = shapePoints(shape, count, center, radius);

        for (GoodPeachEntity peach : peaches) {
            peach.setTarget(null);
            peach.setNoAi(false);
            peach.getNavigation().stop();
            peach.getPersistentData().putLong("goodpeach_summoning", now + 240L);
        }

        List<PeachSpot> assigned = new ArrayList<>();
        List<Vec3> remaining = new ArrayList<>(spots);
        for (GoodPeachEntity peach : peaches) {
            Vec3 best = null;
            double bestDist = Double.MAX_VALUE;
            for (Vec3 spot : remaining) {
                double d = peach.position().distanceToSqr(spot);
                if (d < bestDist) {
                    bestDist = d;
                    best = spot;
                }
            }
            if (best != null) {
                remaining.remove(best);
                assigned.add(new PeachSpot(peach.getUUID(), best));
                peach.getNavigation().moveTo(best.x, best.y, best.z, 1.5D);
                peach.getLookControl().setLookAt(best.x, best.y, best.z);
            }
        }
        SUMMONS.put(player.getUUID(), new Summon(player.getUUID(), assigned, center, count, (int) eligible, level.getGameTime()));
        player.displayClientMessage(Component.translatable("message.goodpeach.whistle.summon", count, Component.translatable(shapeName)), true);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0F, 1.1F);
        for (int i = 0; i < 12; i++) {
            server.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.75F, 0.9F), 1.0F),
                    player.getX(), player.getY() + 1.0D, player.getZ(), 1, 0.3D, 0.2D, 0.3D, 0.01D);
        }
        return InteractionResultHolder.success(stack);
    }

    public static void tick(Player player) {
        Summon summon = SUMMONS.get(player.getUUID());
        if (summon == null) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            SUMMONS.remove(player.getUUID());
            return;
        }
        summon.ticks++;
        if (!player.isAlive()) {
            clearSummon(level, summon);
            SUMMONS.remove(player.getUUID());
            return;
        }

        int arrived = 0;
        long now = level.getGameTime();
        Iterator<PeachSpot> it = summon.spots.iterator();
        while (it.hasNext()) {
            PeachSpot spot = it.next();
            var entity = level.getEntity(spot.id);
            if (!(entity instanceof GoodPeachEntity peach) || !peach.isAlive()) {
                it.remove();
                continue;
            }
            peach.setTarget(null);
            peach.getPersistentData().putLong("goodpeach_summoning", summon.startedAt + 240L);
            if (peach.position().distanceToSqr(spot.pos) <= 6.25D) {
                arrived++;
                peach.getNavigation().stop();
                peach.setNoAi(true);
                peach.setDeltaMovement(0.0D, peach.getDeltaMovement().y, 0.0D);
                peach.getLookControl().setLookAt(summon.center.x, summon.center.y + 0.6D, summon.center.z);
            } else {
                peach.setNoAi(false);
                if (summon.ticks % 10 == 0) {
                    peach.getNavigation().moveTo(spot.pos.x, spot.pos.y, spot.pos.z, 1.5D);
                }
            }
        }

        if (summon.spots.isEmpty()) {
            clearSummon(level, summon);
            SUMMONS.remove(player.getUUID());
            return;
        }

        if (summon.ticks <= 60 && arrived == summon.count) {
            player.displayClientMessage(Component.translatable("message.goodpeach.whistle.ready"), true);
            finish(level, player, summon, arrived);
            SUMMONS.remove(player.getUUID());
            return;
        }
        if (summon.ticks == 60) {
            if (arrived * 2 < summon.count) {
                finish(level, player, summon, arrived);
                SUMMONS.remove(player.getUUID());
            }
            return;
        }
        if (summon.ticks >= 100) {
            finish(level, player, summon, arrived);
            SUMMONS.remove(player.getUUID());
        }
    }

    private static void finish(ServerLevel level, Player player, Summon summon, int arrived) {
        long now = level.getGameTime();
        List<GoodPeachEntity> participants = new ArrayList<>();
        int effective = 0;
        for (PeachSpot spot : summon.spots) {
            if (level.getEntity(spot.id) instanceof GoodPeachEntity peach && peach.isAlive()) {
                participants.add(peach);
                if (peach.canBewitch()
                        && peach.getPersistentData().getLong("goodpeach_summon_cd") <= now) {
                    effective++;
                }
            }
        }
        boolean grant = effective >= 3;
        int ticks = 263;
        double radius = 15.0D;
        if (effective >= 25) {
            ticks = 2400;
            radius = 30.0D;
        } else if (effective >= 8) {
            ticks = 600;
            radius = 15.0D;
        }

        for (GoodPeachEntity peach : participants) {
            boolean participated = peach.canBewitch()
                    && peach.getPersistentData().getLong("goodpeach_summon_cd") <= now;
            peach.setNoAi(false);
            peach.setDeltaMovement(0.0D, 0.42D, 0.0D);
            level.playSound(null, peach.blockPosition(), SoundEvents.CAT_AMBIENT, SoundSource.NEUTRAL, 0.8F, 1.35F);
            if (participated) {
                level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                                new org.joml.Vector3f(0.96F, 0.42F, 0.90F), 1.2F),
                        peach.getX(), peach.getY() + 0.8D, peach.getZ(), 10, 0.35D, 0.4D, 0.35D, 0.01D);
                level.sendParticles(ParticleTypes.HEART,
                        peach.getX(), peach.getY() + 1.0D, peach.getZ(), 3, 0.25D, 0.3D, 0.25D, 0.0D);
            } else {
                level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                                new org.joml.Vector3f(0.42F, 0.42F, 0.42F), 1.0F),
                        peach.getX(), peach.getY() + 0.8D, peach.getZ(), 6, 0.3D, 0.35D, 0.3D, 0.0D);
            }
            peach.getPersistentData().putLong("goodpeach_summoning", 0L);
        }

        if (!grant) {
            report(player, summon.count, effective, "message.goodpeach.whistle.noCharm");
            return;
        }

        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(summon.center, summon.center)
                .inflate(radius);
        List<LivingEntity> targets = new ArrayList<>(
                level.getEntitiesOfClass(Monster.class, area, m -> m.isAlive()));
        boolean tamedPresent = participants.stream().anyMatch(p -> p.isTame() && p.canBewitch()
                && p.getPersistentData().getLong("goodpeach_summon_cd") <= now);
        if (tamedPresent) {
            targets.addAll(level.getEntitiesOfClass(AbstractGolem.class, area,
                    g -> g.isAlive() && g.getTarget() instanceof Player && !g.hasEffect(ModEffects.BEWITCHMENT)));
            targets.addAll(level.getEntitiesOfClass(Llama.class, area,
                    l -> l.isAlive() && l.getTarget() instanceof Player && !l.hasEffect(ModEffects.BEWITCHMENT)));
            targets.addAll(level.getEntitiesOfClass(Wolf.class, area,
                    w -> w.isAlive() && w.getTarget() instanceof Player && !w.hasEffect(ModEffects.BEWITCHMENT)));
            targets.addAll(level.getEntitiesOfClass(Panda.class, area,
                    p -> p.isAlive() && p.getTarget() instanceof Player && !p.hasEffect(ModEffects.BEWITCHMENT)));
        }
        int applied = 0;
        for (LivingEntity target : targets) {
            if (target instanceof net.minecraft.world.entity.monster.ElderGuardian
                    || target instanceof net.minecraft.world.entity.monster.warden.Warden
                    || target instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                    || target instanceof net.minecraft.world.entity.monster.EnderMan
                    || target instanceof net.minecraft.world.entity.monster.Witch) {
                continue;
            }
            target.addEffect(new MobEffectInstance(ModEffects.BEWITCHMENT,
                    HatUtil.bewitchTicks(player, ticks), 0, false, true, true));
            BewitchUtil.tryRainbow(target);
            if (target instanceof Wolf wolf) {
                wolf.setPersistentAngerTarget(null);
                wolf.setRemainingPersistentAngerTime(0);
                wolf.setLastHurtByMob(null);
                wolf.setTarget(null);
                wolf.getNavigation().stop();
            } else if (target instanceof Llama llama) {
                llama.setTarget(null);
                llama.setLastHurtByMob(null);
                llama.getNavigation().stop();
            } else if (target instanceof Panda panda) {
                panda.setTarget(null);
                panda.setLastHurtByMob(null);
                panda.getNavigation().stop();
            } else if (target instanceof AbstractGolem golem) {
                golem.setTarget(null);
            }
            applied++;
        }
        if (applied > 0) {
            for (GoodPeachEntity peach : participants) {
                if (peach.canBewitch()
                        && peach.getPersistentData().getLong("goodpeach_summon_cd") <= now) {
                    peach.getPersistentData().putLong("goodpeach_summon_cd", now + PARTICIPANT_LOCK);
                }
            }
            spawnRangeRing(level, summon.center, radius);
            if (player instanceof ServerPlayer serverPlayer) {
                Advancements.grantChild(serverPlayer, Advancements.WHISTLE);
            }
        }
        String seconds = ticks == 263 ? "13.14" : String.valueOf(ticks / 20);
        report(player, summon.count, effective,
                applied > 0 ? "message.goodpeach.whistle.bewitched" : "message.goodpeach.whistle.noTargets", seconds);
    }

    /**
     * Reports the outcome of a whistle call in a single action-bar line: the participant count and
     * the outcome are separated by a few spaces (two separate messages read as two chat lines, and
     * a literal {@code \\n} does not break lines in a Component at all).
     */
    private static void report(Player player, int count, int effective, String tailKey, Object... tailArgs) {
        player.displayClientMessage(Component.empty()
                .append(Component.translatable("message.goodpeach.whistle.participants", count, effective))
                .append(Component.literal("    "))
                .append(Component.translatable(tailKey, tailArgs)), true);
    }

    private static void spawnRangeRing(ServerLevel level, Vec3 center, double radius) {
        RINGS.add(new RingEffect(level, center, radius));
    }

    public static void tickRings(ServerLevel level) {
        long now = level.getGameTime();
        Iterator<RingEffect> iterator = RINGS.iterator();
        while (iterator.hasNext()) {
            RingEffect ring = iterator.next();
            if (ring.level != level) {
                continue;
            }
            if (ring.age >= 60) {
                iterator.remove();
                continue;
            }
            if (ring.lastTick == now) {
                continue;
            }
            ring.lastTick = now;
            float fade = ring.age < 40 ? 1.0F : (60 - ring.age) / 20.0F;
            int points = Math.max(8, (int) (90 * fade));
            double y = ring.center.y + 0.08D;
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2.0D * i / points;
                level.sendParticles(new DustParticleOptions(
                                new Vector3f(0.86F, 0.42F, 0.95F), 0.6F + 0.6F * fade),
                        ring.center.x + Math.cos(angle) * ring.radius,
                        y,
                        ring.center.z + Math.sin(angle) * ring.radius,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (ring.age % 20 == 0) {
                for (int i = 0; i < 8; i++) {
                    double angle = Math.PI * 2.0D * i / 8.0D;
                    level.sendParticles(ParticleTypes.HEART,
                            ring.center.x + Math.cos(angle) * ring.radius,
                            ring.center.y + 0.35D,
                            ring.center.z + Math.sin(angle) * ring.radius,
                            1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            ring.age++;
        }
    }

    private static final class RingEffect {
        private final ServerLevel level;
        private final Vec3 center;
        private final double radius;
        private int age;
        private long lastTick = -1L;

        private RingEffect(ServerLevel level, Vec3 center, double radius) {
            this.level = level;
            this.center = center;
            this.radius = radius;
        }
    }

    private static void clearSummon(ServerLevel level, Summon summon) {
        for (PeachSpot spot : summon.spots) {
            if (level.getEntity(spot.id) instanceof GoodPeachEntity peach) {
                peach.getPersistentData().putLong("goodpeach_summoning", 0L);
                peach.setNoAi(false);
            }
        }
    }

    private static List<Vec3> shapePoints(String shape, int count, Vec3 center, double radius) {
        List<Vec3> points = new ArrayList<>();
        switch (shape) {
            case "triangle" -> polygon(points, count, center, radius, 3);
            case "square" -> polygon(points, count, center, radius, 4);
            default -> {
                for (int i = 0; i < count; i++) {
                    double a = Math.PI * 2.0D * i / count;
                    points.add(new Vec3(center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius));
                }
            }
        }
        return points;
    }

    private static void polygon(List<Vec3> points, int count, Vec3 center, double radius, int sides) {
        Vec3[] vertices = new Vec3[sides];
        for (int i = 0; i < sides; i++) {
            double a = -Math.PI / 2.0D + Math.PI * 2.0D * i / sides;
            vertices[i] = new Vec3(center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius);
        }
        for (int i = 0; i < count; i++) {
            double t = (i + 0.5D) / count * sides;
            int edge = (int) Math.floor(t) % sides;
            double f = t - Math.floor(t);
            Vec3 a = vertices[edge];
            Vec3 b = vertices[(edge + 1) % sides];
            points.add(new Vec3(a.x + (b.x - a.x) * f, center.y, a.z + (b.z - a.z) * f));
        }
    }

@Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    private record PeachSpot(UUID id, Vec3 pos) {
    }

    private static final class Summon {
        private final UUID playerId;
        private final List<PeachSpot> spots;
        private final Vec3 center;
        private final int count;
        private final int eligible;
        private final long startedAt;
        private int ticks;
        private int readyTicks;

        private Summon(UUID playerId, List<PeachSpot> spots, Vec3 center, int count, int eligible, long startedAt) {
            this.playerId = playerId;
            this.spots = new ArrayList<>(spots);
            this.center = center;
            this.count = count;
            this.eligible = eligible;
            this.startedAt = startedAt;
        }
    }
}
