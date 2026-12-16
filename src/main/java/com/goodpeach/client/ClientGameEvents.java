package com.goodpeach.client;

import com.goodpeach.GoodPeachMod;
import com.goodpeach.registry.ModEffects;
import com.goodpeach.registry.ModParticles;
import com.goodpeach.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.goodpeach.HatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = GoodPeachMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ClientGameEvents {
    private static final ResourceLocation OVERLAY =
            ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "textures/gui/charm_overlay.png");
    private static float pink;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            pink = 0.0F;
            return;
        }
        tickEnchantedHats(minecraft);
        boolean active = minecraft.player.hasEffect(ModEffects.BEWITCHMENT)
                || minecraft.player.hasEffect(ModEffects.BEWITCHMENT_CASTING);
        if (active) {
            pink = Math.min(1.0F, pink + 0.05F);
        } else {
            pink = Math.max(0.0F, pink - 0.025F);
        }
        ClientBewitchPull.tick(minecraft);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (pink <= 0.001F) {
            return;
        }
        GuiGraphics gui = event.getGuiGraphics();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        int alpha = (int) (pink * 110.0F);
        gui.fill(0, 0, width, height, (alpha << 24) | 0x00FF8FD0);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, pink);
        gui.blit(OVERLAY, 0, 0, 0, 0, width, height, width, height);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        TintContext.set(event.getEntity());
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        TintContext.clear();
        HatRenderer.render(event.getEntity(), event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight(), event.getRenderer().getModel());
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.isUsingItem()) {
            return;
        }
        if (!player.getUseItem().is(ModItems.PEACH_STAFF.get())) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.translate(0.0D, 0.06D, -0.12D);
        pose.mulPose(Axis.XP.rotationDegrees(-30.0F));
        float t = player.tickCount;
        pose.translate(Math.sin(t * 1.7F) * 0.008F, Math.cos(t * 2.3F) * 0.008F, 0.0F);
    }

    /**
     * Camera easing runs per rendered frame rather than per tick: a tick only advances 20 times a
     * second, so applying the spring there is what made the pull feel choppy.
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        ClientBewitchPull.frame(Minecraft.getInstance());
    }


    /**
     * An enchanted hat slowly spirals pink-purple dust upwards around the wearer, with small
     * coloured star sparks in between -- the "worn enchantment" look.
     */
    /**
     * The hat frame of a wearer, taken from the very model that is being rendered whenever that model is humanoid, so
     * particles sit exactly where the hat mesh sits.
     */
    private static org.joml.Matrix4f hatFrame(Minecraft minecraft, LivingEntity wearer) {
        net.minecraft.client.renderer.entity.EntityRenderer<?> renderer = minecraft.getEntityRenderDispatcher()
                .getRenderer(wearer);
        if (renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> livingRenderer) {
            return HatRenderer.hatMatrix(wearer, 1.0F, livingRenderer.getModel());
        }
        return HatRenderer.hatMatrix(wearer, 1.0F, null);
    }

    private static void tickEnchantedHats(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        for (LivingEntity wearer : minecraft.level.getEntitiesOfClass(LivingEntity.class,
                minecraft.player.getBoundingBox().inflate(32.0D), living -> {
                    if (living.isSpectator()) {
                        return false;
                    }
                    ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
                    return head.is(ModItems.PEA_INTED_HAT.get()) && head.isEnchanted();
                })) {
            if (wearer.isInvisible()) {
                continue;
            }
            if (wearer == minecraft.player && minecraft.isPaused()) {
                continue;
            }
            int tick = wearer.tickCount;
            // The helix and the sparks both live in the hat's own frame: origin at the top centre of the head, +Y up,
            // +Z towards the face. That way head pitch, swimming and elytra flight all carry the effect along.
            org.joml.Matrix4f transform = hatFrame(minecraft, wearer);
            // The helix starts just above the hat and climbs one block over its ~40 tick cycle.
            double angle = tick * 0.58D;
            double radius = 0.42D;
            for (int i = 0; i < 2; i++) {
                double a = angle + i * Math.PI;
                org.joml.Vector3f offset = new org.joml.Vector3f(
                        (float) (Math.cos(a) * radius),
                        0.20F + (tick % 40) * 0.011F + i * 0.06F,
                        (float) (Math.sin(a) * radius));
                transform.transformPosition(offset);
                minecraft.level.addParticle(new DustParticleOptions(
                                new org.joml.Vector3f(0.86F, 0.42F, 0.95F), 0.7F),
                        wearer.getX() + offset.x, wearer.getY() + offset.y, wearer.getZ() + offset.z,
                        Math.cos(a) * 0.01D, 0.012D, Math.sin(a) * 0.01D);
            }
            if (tick % 6 == 0) {
                // A dedicated white spark with no gravity at all (vanilla firework sparks fall at 0.1 per tick), spawned
                // inside the hat's own transform so it hugs the hat while swimming and flying.
                org.joml.Vector3f offset = new org.joml.Vector3f(
                        (wearer.getRandom().nextFloat() - 0.5F) * 0.5F,
                        0.20F + wearer.getRandom().nextFloat() * 0.3F,
                        (wearer.getRandom().nextFloat() - 0.5F) * 0.5F);
                transform.transformPosition(offset);
                minecraft.level.addParticle(ModParticles.HAT_SPARK.get(),
                        wearer.getX() + offset.x, wearer.getY() + offset.y, wearer.getZ() + offset.z,
                        (wearer.getRandom().nextDouble() - 0.5D) * 0.03D,
                        (wearer.getRandom().nextDouble() - 0.5D) * 0.03D,
                        (wearer.getRandom().nextDouble() - 0.5D) * 0.03D);
            }
        }
    }

    private ClientGameEvents() {
    }
}
