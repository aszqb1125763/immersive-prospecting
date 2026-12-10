package com.zifeng.immersiveprospecting.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zifeng.immersiveprospecting.ImmersiveProspectingMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 无 OP 玩家选中矿脉后，在矿脉中心升起一道同色光柱（仿信标），
 * 帮助照着地图走过去。
 *
 * 两种表现叠加：
 * - {@link RenderLevelStageEvent} 里画两片交叉的发光带，远距离可见、带脉冲；
 * - 客户端 tick 在柱底撒粒子，近距离有实体感。
 */
@EventBusSubscriber(modid = ImmersiveProspectingMod.MODID, value = Dist.CLIENT)
public final class VeinBeamRenderer {
    private static final int DEFAULT_LIFE_TICKS = 1200;

    private static boolean active;
    private static int beamX;
    private static int beamZ;
    private static float red;
    private static float green;
    private static float blue;
    private static int lifeTicks;
    private static int age;

    private VeinBeamRenderer() {
    }

    /** 显示一道光柱；rgb 是 0xRRGGBB */
    public static void show(int x, int z, int rgb) {
        beamX = x;
        beamZ = z;
        red = ((rgb >> 16) & 0xFF) / 255f;
        green = ((rgb >> 8) & 0xFF) / 255f;
        blue = (rgb & 0xFF) / 255f;
        lifeTicks = DEFAULT_LIFE_TICKS;
        age = 0;
        active = true;
    }

    public static void clear() {
        active = false;
    }

    public static boolean isActive() {
        return active;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) {
            active = false;
            return;
        }
        if (++age >= lifeTicks) {
            active = false;
            return;
        }

        BlockPos pos = new BlockPos(beamX, 64, beamZ);
        if (!level.isLoaded(pos)) {
            return;
        }

        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, beamX, beamZ);
        RandomSource random = level.random;

        // 柱内的细小光点，让近处看得出"有东西"
        for (int i = 0; i < 5; i++) {
            double y = surface - 0.5 + random.nextDouble() * 22.0;
            double dx = (random.nextDouble() - 0.5) * 0.35;
            double dz = (random.nextDouble() - 0.5) * 0.35;
            level.addParticle(new DustParticleOptions(new Vector3f(red, green, blue), 1.3f),
                    beamX + 0.5 + dx, y, beamZ + 0.5 + dz, 0.0, 0.02, 0.0);
        }

        // 底部一圈扩散
        if (age % 4 == 0) {
            for (int i = 0; i < 3; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                level.addParticle(ParticleTypes.END_ROD,
                        beamX + 0.5 + Math.cos(angle) * 0.85,
                        surface + 0.3,
                        beamZ + 0.5 + Math.sin(angle) * 0.85,
                        0.0, 0.05, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!active || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null || !level.isLoaded(new BlockPos(beamX, 64, beamZ))) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();

        float cx = (float) (beamX + 0.5 - camera.x);
        float cz = (float) (beamZ + 0.5 - camera.z);
        float y0 = (float) (-64.0 - camera.y);
        float y1 = (float) (320.0 - camera.y);

        float pulse = 0.20f + 0.07f * (float) Math.sin(age * 0.22);
        float width = 0.30f;

        VertexConsumer buffer = minecraft.renderBuffers().bufferSource().getBuffer(RenderType.lightning());
        // 两片交叉面，任意角度都能看到
        quad(buffer, matrix, cx, cz, y0, y1, width, 0f);
        quad(buffer, matrix, cx, cz, y0, y1, width, (float) (Math.PI / 2));
        minecraft.renderBuffers().bufferSource().endBatch(RenderType.lightning());
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float cx, float cz,
                             float y0, float y1, float width, float angle) {
        float dx = (float) Math.cos(angle) * width;
        float dz = (float) Math.sin(angle) * width;
        float fade = 0.20f;

        buffer.addVertex(matrix, cx - dx, y0, cz - dz).setColor(red, green, blue, fade);
        buffer.addVertex(matrix, cx + dx, y0, cz + dz).setColor(red, green, blue, fade);
        buffer.addVertex(matrix, cx + dx, y1, cz + dz).setColor(red, green, blue, 0f);
        buffer.addVertex(matrix, cx - dx, y1, cz - dz).setColor(red, green, blue, 0f);

        // 背面
        buffer.addVertex(matrix, cx + dx, y0, cz + dz).setColor(red, green, blue, fade);
        buffer.addVertex(matrix, cx - dx, y0, cz - dz).setColor(red, green, blue, fade);
        buffer.addVertex(matrix, cx - dx, y1, cz - dz).setColor(red, green, blue, 0f);
        buffer.addVertex(matrix, cx + dx, y1, cz + dz).setColor(red, green, blue, 0f);
    }
}
