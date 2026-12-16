package com.goodpeach;

import com.goodpeach.entity.GoodPeachEntity;
import com.goodpeach.item.BoneWhistleItem;
import com.goodpeach.item.PeachStaffItem;
import com.goodpeach.net.ModNetwork;
import com.goodpeach.registry.ModEffects;
import com.goodpeach.registry.ModEntities;
import com.goodpeach.registry.ModItems;
import com.goodpeach.worldgen.PeachColonyWorldgen;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = GoodPeachMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class GameEvents {
    /** NBT key of the per-witch "no potion gifts until" timestamp. */
    private static final String WITCH_GIFT_COOLDOWN = "goodpeach_witch_gift_cd";
    private static final List<HatBurst> BURSTS = new ArrayList<>();
    private static final String MOUNT_FLAG = "goodpeach_mount_was_bewitched";
    /** Eight minutes between potion gifts, per witch. */
    private static final long WITCH_GIFT_COOLDOWN_TICKS = 8L * 60L * 20L;
    private static final int[] SNAKE = {
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            26, 25, 24, 23, 22, 21, 20, 19, 18,
            27, 28, 29, 30, 31, 32, 33, 34, 35
    };

    /**
     * The pea-inted hat makes its wearer immune to both bewitchment effects, whatever the
     * source (staff, whistle or a peach's own spell) - and it banks the blocked duration so
     * the wearer can hand it to somebody else later.
     */
    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null || !HatUtil.isBewitchEffect(instance.getEffect())
                || !HatUtil.wearsHat(event.getEntity())) {
            return;
        }
        if (HatUtil.isPlainBewitchment(instance.getEffect())) {
            HatUtil.addAbsorbed(event.getEntity().getItemBySlot(EquipmentSlot.HEAD), instance.getDuration());
        }
        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Hat wearer's first hit dumps everything it banked into the victim. */
    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == attacker || !HatUtil.wearsHat(attacker)) {
            return;
        }
        ItemStack hat = attacker.getItemBySlot(EquipmentSlot.HEAD);
        if (HatUtil.absorbed(hat) > 0) {
            // Spending the banked time on a hit wears the hat down by one point.
            HatUtil.damageWornHat(attacker, 1);
            HatUtil.releaseTo(hat, victim);
        }
    }

    /** A bewitched player hits (and shoots) the thing that bewitched them for half damage. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Player player)
                || !player.hasEffect(ModEffects.BEWITCHMENT)) {
            return;
        }
        LivingEntity caster = BewitchUtil.casterOf(player);
        if (caster != null && caster == event.getEntity()) {
            event.setNewDamage(event.getNewDamage() * 0.5F);
        }
    }

    /** A bewitched bee stays calm, even when it is hit. */
    @SubscribeEvent
    public static void onBeeHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Bee bee && bee.hasEffect(ModEffects.BEWITCHMENT)) {
            bee.stopBeingAngry();
            bee.setTarget(null);
            bee.setLastHurtByMob(null);
        }
    }

    /**
     * Right-click on a bewitched horse / pig / strider / camel rides it; a staff in the main
     * hand swallows the interaction so villager and wandering-trader screens never open.
     */
    @SubscribeEvent
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        boolean staff = player.getMainHandItem().getItem() instanceof PeachStaffItem;
        // Riding wins over casting: right-clicking a bewitched mount always mounts it, staff or not.
        if (event.getTarget() instanceof LivingEntity living
                && !player.isSecondaryUseActive()
                && living.hasEffect(ModEffects.BEWITCHMENT)
                && isRideable(living)
                && !player.isPassenger()
                && player.startRiding(living, true)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player.getPersistentData().putBoolean(MOUNT_FLAG, true);
            if (living.isBaby() && player instanceof ServerPlayer serverPlayer) {
                Advancements.grantChild(serverPlayer, Advancements.BABY);
            }
            return;
        }
        if (staff) {
            // Swallow the interaction (villager / trader screens, etc.) but keep the staff charging:
            // cancelling alone would stop the item from ever entering its use state, which read as
            // the staff "spamming and retracting" instead of charging.
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            if (!player.isUsingItem()) {
                player.startUsingItem(InteractionHand.MAIN_HAND);
            }
        }
    }

    /** A staff is a casting tool, not a block tool: never let a chest / crafting table open. */
    @SubscribeEvent
    public static void onInteractBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !(player.getMainHandItem().getItem() instanceof PeachStaffItem)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (!player.isUsingItem()) {
            player.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    /** Wizard peaches in a composter: 65% chance of one layer, the peach is eaten either way. */
    @SubscribeEvent
    public static void onCompost(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (event.getHand() != InteractionHand.MAIN_HAND || !stack.is(ModItems.WIZARD_PEACH.get())) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.COMPOSTER)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        int fill = state.hasProperty(ComposterBlock.LEVEL) ? state.getValue(ComposterBlock.LEVEL) : 0;
        if (fill >= 7) {
            return;
        }
        if (serverLevel.random.nextFloat() < 0.65F) {
            serverLevel.setBlock(pos, state.setValue(ComposterBlock.LEVEL, fill + 1), 3);
            serverLevel.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            serverLevel.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.9F, 0.9F);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    private static boolean isRideable(LivingEntity entity) {
        return entity instanceof AbstractHorse || entity instanceof Pig || entity instanceof Strider;
    }

    /** "Caution: Reversing" — the first time the player is bewitched by a peach. */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getEffectInstance().getEffect().value() == ModEffects.BEWITCHMENT.get()) {
            Advancements.grantChild(player, Advancements.BEWITCHMENT);
        }
    }

    /** "If the Hat Fits" — the first time a wizard hat is equipped in the head slot. */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() == EquipmentSlot.HEAD
                && event.getEntity() instanceof ServerPlayer player
                && event.getTo().is(ModItems.PEA_INTED_HAT.get())) {
            Advancements.grantChild(player, Advancements.HAT);
        }
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!event.getName().equals(ResourceLocation.withDefaultNamespace("chests/buried_treasure"))) {
            return;
        }
        event.getTable().addPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemRandomChanceCondition.randomChance(0.10F))
                .add(LootItem.lootTableItem(ModItems.WIZARD_PEACH.get()))
                .build());
        event.getTable().addPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemRandomChanceCondition.randomChance(0.15F))
                .add(LootItem.lootTableItem(ModItems.BONE_WHISTLE.get()))
                .build());
    }

    /** Gives an island rabbit the permanent, icon-showing hop boost (idempotent). */
    private static void applyIslandHop(Rabbit rabbit) {
        MobEffectInstance hop = rabbit.getEffect(MobEffects.JUMP);
        if (hop != null && hop.getDuration() < 0 && hop.getAmplifier() == 0 && hop.showIcon()) {
            return;
        }
        rabbit.addEffect(new MobEffectInstance(MobEffects.JUMP, -1, 0, false, true, true));
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof Sheep sheep
                && level.getBiome(sheep.blockPosition()).is(PeachColonyWorldgen.PEACH_COLONY)) {
            // Peach Colony sheep only come in two colours.
            sheep.setColor(sheep.getRandom().nextBoolean() ? DyeColor.PINK : DyeColor.MAGENTA);
            return;
        }
        if (event.getEntity() instanceof Rabbit rabbit
                && level.getBiome(rabbit.blockPosition()).is(PeachColonyWorldgen.PEACH_COLONY)) {
            // Island rabbits can really hop: a permanent jump boost that never runs out.
            applyIslandHop(rabbit);
            return;
        }
        if (!(event.getEntity() instanceof Cat cat) || cat.isBaby()) {
            return;
        }
        Structure hut = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getOrThrow(BuiltinStructures.SWAMP_HUT);
        StructureStart start = level.structureManager().getStructureWithPieceAt(cat.blockPosition(), hut);
        if (start == null || !start.isValid()) {
            return;
        }
        boolean insideHutPiece = start.getPieces().stream()
                .anyMatch(piece -> piece.getBoundingBox().isInside(cat.blockPosition()));
        if (!insideHutPiece) {
            return;
        }
        if (level.random.nextFloat() >= 0.3F) {
            return;
        }
        double x = cat.getX();
        double y = cat.getY();
        double z = cat.getZ();
        float yRot = cat.getYRot();
        event.setCanceled(true);
        GoodPeachEntity peach = ModEntities.WIZARD_PEACH.get().create(level);
        if (peach != null) {
            peach.moveTo(x, y, z, yRot, 0.0F);
            peach.setPersistenceRequired();
            level.addFreshEntity(peach);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PeachStaffItem.forgetCaster(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        // The colony geometry is derived from the world seed; hand it over before any chunk of the overworld is made.
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            PeachColonyWorldgen.setSeed(level.getSeed());
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().is(net.minecraft.world.item.Items.BONE)
                && event.getLevel().getBlockState(event.getPos()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) {
            if (!event.getLevel().isClientSide) {
                if (!player.isCreative()) {
                    player.getMainHandItem().shrink(1);
                }
                ItemStack whistle = new ItemStack(ModItems.BONE_WHISTLE.get());
                if (!player.getInventory().add(whistle)) {
                    player.drop(whistle, false);
                }
                event.getLevel().playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.4F);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (player.getMainHandItem().is(ModItems.PEACH_STAFF.get())
                || player.getOffhandItem().is(ModItems.PEACH_STAFF.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Panda panda
                && panda.hasEffect(ModEffects.BEWITCHMENT)
                && event.getNewAboutToBeSetTarget() instanceof Player) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity droppedHat) {
            tickDroppedHat(droppedHat);
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }

        // Putting the hat on while bewitched drinks the remaining time into the hat instead of just
        // wiping it, so the wearer can hand that bewitchment on later.
        if (HatUtil.wearsHat(entity)) {
            MobEffectInstance bewitchment = entity.getEffect(ModEffects.BEWITCHMENT);
            if (bewitchment != null) {
                HatUtil.addAbsorbed(entity.getItemBySlot(EquipmentSlot.HEAD), bewitchment.getDuration());
                entity.removeEffect(ModEffects.BEWITCHMENT);
                entity.removeEffect(ModEffects.BEWITCHMENT_CASTING);
                BewitchUtil.forgetCaster(entity);
            }
        }
        tickChargedHat(entity);

        // The caster tag must not outlive the effect, otherwise a hat-granted bewitchment would
        // still drag the camera towards whatever bewitched the player last.
        if (!entity.hasEffect(ModEffects.BEWITCHMENT)) {
            BewitchUtil.forgetCaster(entity);
        }

        // Re-assert the island rabbits' hop every couple of seconds: mobs loaded from disk, or ones whose effect got
        // cleared by milk or a command, would otherwise never get it again.
        if (entity instanceof Rabbit rabbit && entity.tickCount % 40 == 0
                && entity.level().getBiome(entity.blockPosition()).is(PeachColonyWorldgen.PEACH_COLONY)) {
            applyIslandHop(rabbit);
        }

        if (entity instanceof Villager villager) {
            Integer left = PeachStaffItem.BABY_FARTS.get(villager.getUUID());
            if (left != null) {
                if (!villager.isAlive()) {
                    PeachStaffItem.BABY_FARTS.remove(villager.getUUID());
                } else {
                    ServerLevel level = (ServerLevel) villager.level();
                    for (int i = 0; i < 4; i++) {
                        level.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0.28F, 0.12F), 1.0F),
                                villager.getX() + (villager.getRandom().nextDouble() - 0.5D) * 0.7D,
                                villager.getY() + 0.3D + villager.getRandom().nextDouble() * 0.6D,
                                villager.getZ() + (villager.getRandom().nextDouble() - 0.5D) * 0.7D,
                                1, 0.05D, 0.02D, 0.05D, 0.01D);
                    }
                    level.sendParticles(ParticleTypes.CLOUD,
                            villager.getX(), villager.getY() + 0.4D, villager.getZ(),
                            1, 0.18D, 0.08D, 0.18D, 0.015D);
                    if (left <= 1) {
                        PeachStaffItem.BABY_FARTS.remove(villager.getUUID());
                    } else {
                        PeachStaffItem.BABY_FARTS.put(villager.getUUID(), left - 1);
                    }
                }
            }
        }

        if (entity instanceof Player player) {
            BoneWhistleItem.tick(player);
            if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                BoneWhistleItem.tickRings(serverLevel);
            }
            dropUntamedMount(player);
            if (player instanceof ServerPlayer serverPlayer) {
                LivingEntity pullTarget = BewitchUtil.casterOf(player);
                ModNetwork.sendPull(serverPlayer, pullTarget == null ? null : pullTarget.getUUID());
            }
            if (player.tickCount % 20 == 0) {
                absorbFromInventory(player);
            }
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                    && player.tickCount % 20 == 0
                    && player.level().getBiome(player.blockPosition()).is(PeachColonyWorldgen.PEACH_COLONY)) {
                // Reaching the colony also completes the wizard root, so the whole tab lights up.
                Advancements.grantChild(serverPlayer, Advancements.COLONY);
            }
            if (player.hasEffect(ModEffects.BEWITCHMENT)) {
                if (player.tickCount % 40 == 0) {
                    rotateHotbar(player);
                    rotateMain(player);
                }
            }
            return;
        }

        if (!(entity instanceof Mob mob)) {
            return;
        }

        // 目标死亡后立即清空，避免骷髅继续朝死亡苦力怕的位置射箭
        if (mob instanceof Panda panda && panda.hasEffect(ModEffects.BEWITCHMENT)
                && panda.getTarget() instanceof Player) {
            panda.setTarget(null);
            panda.setLastHurtByMob(null);
        }

        LivingEntity deadTarget = mob.getTarget();
        if (deadTarget != null && !deadTarget.isAlive()) {
            mob.setTarget(null);
        }
        if (entity instanceof Witch witch && witch.hasEffect(ModEffects.BEWITCHMENT)) {
            witchGift(witch);
        }
        if (entity instanceof net.minecraft.world.entity.animal.Sheep sheep) {
            BewitchUtil.tickSheep(sheep);
        }

        if (mob.hasEffect(ModEffects.YANDERE)) {
            tickYandere(mob);
        }
        if (entity instanceof Shulker shulker && shulker.hasEffect(ModEffects.BEWITCHMENT)) {
            tickShulker(shulker);
        }
        if (entity instanceof Bee bee && bee.hasEffect(ModEffects.BEWITCHMENT)) {
            if (bee.getRemainingPersistentAngerTime() > 0) {
                bee.stopBeingAngry();
            }
            if (bee.getTarget() instanceof Player) {
                bee.setTarget(null);
            }
        }
        syncYandereAttributes(mob);

        if (!entity.hasEffect(ModEffects.BEWITCHMENT) || entity.tickCount % 20 != 0) {
            return;
        }

        LivingEntity current = mob.getTarget();
        if (current instanceof Player || current instanceof TamableAnimal
                || current instanceof AbstractVillager || current instanceof AbstractGolem
                || (current instanceof Mob currentMob && currentMob.hasEffect(ModEffects.BEWITCHMENT))) {
            mob.setTarget(null);
        }

        if (mob instanceof Llama llama) {
            List<Monster> monsters = entity.level().getEntitiesOfClass(Monster.class,
                    entity.getBoundingBox().inflate(8.0D),
                    m -> m != entity && m.isAlive() && !m.hasEffect(ModEffects.BEWITCHMENT));
            if (!monsters.isEmpty()) {
                Monster monster = monsters.get(0);
                llama.setTarget(monster);
                monster.setTarget(llama);
            }
            LivingEntity llamaTarget = llama.getTarget();
            if (llamaTarget != null && llamaTarget.isAlive() && !(llamaTarget instanceof Player)
                    && !(llamaTarget instanceof TamableAnimal) && !(llamaTarget instanceof AbstractVillager)
                    && !(llamaTarget instanceof AbstractGolem)
                    && !(llamaTarget instanceof Mob lm && lm.hasEffect(ModEffects.BEWITCHMENT))) {
                llama.getNavigation().moveTo(llamaTarget, 1.2D);
                if (llama.distanceToSqr(llamaTarget) <= 6.25D
                        && llama.getPersistentData().getLong("goodpeach_llama_cd") <= llama.level().getGameTime()) {
                    llamaTarget.hurt(llama.damageSources().mobAttack(llama), 2.0F);
                    llama.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    llama.getPersistentData().putLong("goodpeach_llama_cd", llama.level().getGameTime() + 20L);
                }
            }
            return;
        }

        if (!(mob instanceof Monster)) {
            return;
        }

        List<Monster> monsters = entity.level().getEntitiesOfClass(Monster.class,
                entity.getBoundingBox().inflate(8.0D),
                m -> m != entity && m.isAlive() && !m.hasEffect(ModEffects.BEWITCHMENT));
        if (!monsters.isEmpty()) {
            Monster monster = monsters.get(0);
            mob.setTarget(monster);
            monster.setTarget(mob);
        }
    }

    /**
     * A bewitched witch now and then tosses a potion towards the nearest player as a pickup, instead of drinking it.
     * The chance is deliberately low (about one throw every 40 seconds of being in range).
     */
    /**
     * Riding through bewitchment is only a loan: if the spell ends while the mount is still untamed,
     * the mount bucks the rider off exactly like vanilla does (no silent teleport-out of the saddle).
     * Normal taming is never touched - only mounts the player got on through bewitchment are handled.
     */
    private static void dropUntamedMount(Player player) {
        if (!player.getPersistentData().getBoolean(MOUNT_FLAG)) {
            return;
        }
        if (!(player.getVehicle() instanceof AbstractHorse horse)) {
            player.getPersistentData().remove(MOUNT_FLAG);
            return;
        }
        // Camels can be steered without taming, so they are exempt.
        if (horse instanceof Camel) {
            player.getPersistentData().remove(MOUNT_FLAG);
            return;
        }
        if (horse.isTamed() || horse.hasEffect(ModEffects.BEWITCHMENT)) {
            return;
        }
        player.getPersistentData().remove(MOUNT_FLAG);
        horse.ejectPassengers();
        horse.makeMad();
    }

    private static void witchGift(Witch witch) {
        if (witch.tickCount % 20 != 0 || witch.getRandom().nextInt(40) != 0) {
            return;
        }
        long now = witch.level().getGameTime();
        if (witch.getPersistentData().getLong(WITCH_GIFT_COOLDOWN) > now) {
            return;
        }
        Player player = witch.level().getNearestPlayer(witch, 16.0D);
        if (player == null || !player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }
        Holder<Potion> potion = switch (witch.getRandom().nextInt(4)) {
            case 0 -> Potions.HEALING;
            case 1 -> Potions.FIRE_RESISTANCE;
            case 2 -> Potions.SWIFTNESS;
            default -> Potions.WATER_BREATHING;
        };

        ItemStack stack = PotionContents.createItemStack(Items.POTION, potion);
        ItemEntity drop = new ItemEntity(witch.level(),
                witch.getX(), witch.getEyeY() - 0.2D, witch.getZ(), stack);
        double dx = player.getX() - witch.getX();
        double dy = player.getEyeY() - witch.getEyeY();
        double dz = player.getZ() - witch.getZ();
        double horizontal = Math.max(0.001D, Math.sqrt(dx * dx + dz * dz));
        drop.setDeltaMovement(dx / horizontal * 0.45D, dy / horizontal * 0.35D + 0.30D, dz / horizontal * 0.45D);
        witch.level().addFreshEntity(drop);
        witch.level().playSound(null, witch.blockPosition(), SoundEvents.WITCH_THROW, SoundSource.NEUTRAL, 0.8F, 1.1F);
        witch.getPersistentData().putLong(WITCH_GIFT_COOLDOWN, now + WITCH_GIFT_COOLDOWN_TICKS);
    }

    private static void rotateHotbar(Player player) {
        Inventory inventory = player.getInventory();
        ItemStack last = inventory.getItem(8);
        for (int slot = 8; slot > 0; slot--) {
            inventory.setItem(slot, inventory.getItem(slot - 1));
        }
        inventory.setItem(0, last);
    }

    private static void rotateMain(Player player) {
        Inventory inventory = player.getInventory();
        ItemStack first = inventory.getItem(SNAKE[0]);
        for (int i = 0; i < SNAKE.length - 1; i++) {
            inventory.setItem(SNAKE[i], inventory.getItem(SNAKE[i + 1]));
        }
        inventory.setItem(SNAKE[SNAKE.length - 1], first);
    }

    /** 痴狂: nearest victim first, and the player once nothing else is left standing. */
    private static void tickYandere(Mob mob) {
        if (mob.tickCount % 20 != 0) {
            return;
        }
        LivingEntity current = mob.getTarget();
        // Chasing the player is the lowest priority: only keep it when nothing else is around.
        if (current != null && current.isAlive() && !(current instanceof Player)) {
            return;
        }
        List<LivingEntity> nearby = mob.level().getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(16.0D),
                candidate -> candidate != mob && candidate.isAlive()
                        && !(candidate instanceof Player)
                        && (candidate instanceof Monster || candidate instanceof NeutralMob)
                        && !candidate.hasEffect(ModEffects.YANDERE)
                        && !(candidate instanceof TamableAnimal tamed && tamed.isTame())
                        && !(candidate instanceof AbstractVillager));
        if (!nearby.isEmpty()) {
            mob.setTarget(nearby.get(0));
            return;
        }
        if (mob.tickCount % 200 == 0) {
            Player nearest = mob.level().getNearestPlayer(mob, 16.0D);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                mob.setTarget(nearest);
            }
        }
    }

    /** Bewitched shulkers use their bullets on monsters instead of players. */
    private static void tickShulker(Shulker shulker) {
        if (shulker.tickCount % 40 != 0) {
            return;
        }
        List<Monster> monsters = shulker.level().getEntitiesOfClass(Monster.class,
                shulker.getBoundingBox().inflate(8.0D),
                m -> m.isAlive() && !m.hasEffect(ModEffects.BEWITCHMENT));
        if (monsters.isEmpty()) {
            return;
        }
        LivingEntity target = monsters.get(0);
        shulker.level().addFreshEntity(new ShulkerBullet(shulker.level(), shulker, target, Direction.Axis.Y));
    }

    /**
     * The bewitchment drags the player towards whoever cast it: two blocks per second, one while sneaking.
     * Setting delta movement does nothing here (travel() overwrites it from the player's own input every
     * tick), so the player is moved directly instead.
     */
    /** Picking the hat up hands the banked bewitchment to the player. */
    private static void absorbFromInventory(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.items.get(slot);
            if (stack.is(ModItems.PEA_INTED_HAT.get()) && HatUtil.absorbed(stack) > 0) {
                // Handing the banked time over to the owner wears the hat a little.
                HatUtil.damageLooseHat(stack, (ServerLevel) player.level(), player, 1);
                HatUtil.releaseTo(stack, player);
                return;
            }
        }
    }

    /** A dropped hat bursts and spreads its banked bewitchment over everything within five blocks. */
    private static void tickDroppedHat(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (!stack.is(ModItems.PEA_INTED_HAT.get()) || !item.onGround()) {
            return;
        }
        int banked = HatUtil.absorbed(stack);
        if (banked <= 0) {
            return;
        }
        List<LivingEntity> nearby = item.level().getEntitiesOfClass(LivingEntity.class,
                item.getBoundingBox().inflate(5.0D),
                living -> living.isAlive() && !BewitchUtil.isImmuneToBewitchment(living));
        HatUtil.clearAbsorbed(stack);
        if (item.level() instanceof ServerLevel burstLevel) {
            // A bomb is the heavy use of the hat: two points instead of one.
            HatUtil.damageLooseHat(stack, burstLevel, null, 2);
        }
        // The bang always happens once a charged hat lands, even with nothing around that can be
        // bewitched -- the explosion is the feedback that the banked time was spent.
        item.level().playSound(null, item.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.NEUTRAL, 1.0F, 1.2F);
        if (item.level() instanceof ServerLevel serverLevel) {
            BURSTS.add(new HatBurst(serverLevel, item.position()));
        }
        if (nearby.isEmpty()) {
            return;
        }
        int each = Math.max(1, banked / nearby.size());
        java.util.Map<net.minecraft.world.entity.EntityType<?>, Integer> sameKind = new java.util.HashMap<>();
        for (LivingEntity living : nearby) {
            BewitchUtil.applyBewitchment(living, null, each);
            BewitchUtil.tryRainbow(living);
            sameKind.merge(living.getType(), 1, Integer::sum);
        }
        if (sameKind.values().stream().anyMatch(count -> count >= 3)
                && item.getOwner() instanceof ServerPlayer thrower) {
            Advancements.grantChild(thrower, Advancements.BOMBER);
        }
    }

    private static final ResourceLocation YANDERE_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(com.goodpeach.GoodPeachMod.MODID, "yandere_speed");
    private static final ResourceLocation YANDERE_ATTACK_ID =
            ResourceLocation.fromNamespaceAndPath(com.goodpeach.GoodPeachMod.MODID, "yandere_attack");

    /**
     * The effect carries its own attribute modifiers, but mobs rebuilt from a saved effect or
     * re-applied mid-fight have been seen to lose them, so the two modifiers are mirrored here.
     */
    static void syncYandereAttributes(Mob mob) {
        boolean yandere = mob.hasEffect(ModEffects.YANDERE);
        mirrorModifier(mob.getAttribute(Attributes.MOVEMENT_SPEED), YANDERE_SPEED_ID, yandere);
        mirrorModifier(mob.getAttribute(Attributes.ATTACK_DAMAGE), YANDERE_ATTACK_ID, yandere);
    }

    private static void mirrorModifier(AttributeInstance attribute, ResourceLocation id, boolean wanted) {
        if (attribute == null) {
            return;
        }
        AttributeModifier existing = attribute.getModifier(id);
        if (wanted && existing == null) {
            attribute.addTransientModifier(new AttributeModifier(id, 0.5D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!wanted && existing != null) {
            attribute.removeModifier(id);
        }
    }
    /** A charged hat keeps leaking a few hearts and pink dust while somebody wears it. */
    private static void tickChargedHat(LivingEntity wearer) {        if (wearer.tickCount % 10 != 0) {
            return;
        }
        if (!(wearer.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!HatUtil.wearsHat(wearer) || HatUtil.absorbed(wearer.getItemBySlot(EquipmentSlot.HEAD)) <= 0) {
            return;
        }
        serverLevel.sendParticles(new DustParticleOptions(new Vector3f(0.86F, 0.42F, 0.95F), 0.8F),
                wearer.getX(), wearer.getY() + 2.1D, wearer.getZ(), 3, 0.3D, 0.2D, 0.3D, 0.0D);
        if (wearer.tickCount % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.HEART,
                    wearer.getX(), wearer.getY() + 2.2D, wearer.getZ(), 1, 0.25D, 0.2D, 0.25D, 0.0D);
        }
    }

    /** A burst of pink dust that spreads out for two seconds and then fades unevenly. */
    static final class HatBurst {
        private final ServerLevel level;
        private final Vec3 center;
        private int age;

        HatBurst(ServerLevel level, Vec3 center) {
            this.level = level;
            this.center = center;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BURSTS.isEmpty()) {
            return;
        }
        Iterator<HatBurst> iterator = BURSTS.iterator();
        while (iterator.hasNext()) {
            HatBurst burst = iterator.next();
            if (++burst.age > 60) {
                iterator.remove();
                continue;
            }
            float fade = burst.age < 40 ? 1.0F : (60.0F - burst.age) / 20.0F;
            int points = Math.max(6, (int) (70.0F * fade));
            for (int i = 0; i < points; i++) {
                // Fading is done by dropping points at random, so the shell looks patchy instead of dimming evenly.
                if (fade < 1.0F && burst.level.random.nextFloat() > fade) {
                    continue;
                }
                double u = burst.level.random.nextDouble() * 2.0D - 1.0D;
                double theta = burst.level.random.nextDouble() * Math.PI * 2.0D;
                double radius = 5.0D * Math.cbrt(burst.level.random.nextDouble());
                double ring = Math.sqrt(1.0D - u * u);
                burst.level.sendParticles(new DustParticleOptions(new Vector3f(0.86F, 0.42F, 0.95F), 1.4F),
                        burst.center.x + radius * ring * Math.cos(theta),
                        burst.center.y + radius * u * 0.65D,
                        burst.center.z + radius * ring * Math.sin(theta),
                        1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
            if (burst.age % 10 == 0 && burst.age < 40) {
                burst.level.sendParticles(ParticleTypes.HEART,
                        burst.center.x, burst.center.y + 0.8D, burst.center.z,
                        4, 1.6D, 1.0D, 1.6D, 0.0D);
            }
        }
    }

    private GameEvents() {
    }
}
