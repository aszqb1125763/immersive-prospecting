package com.zifeng.immersiveprospecting.client;

import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.zifeng.immersiveprospecting.ImmersiveProspectingMod;
import com.zifeng.immersiveprospecting.ProspectResponsePayload;
import com.zifeng.immersiveprospecting.TeleportRequestPayload;
import com.zifeng.immersiveprospecting.VeinEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 矿脉分布图。
 *
 * 画的是 IE 真实的 MineralVein 几何（圆心 + 半径），不是逐点随机采样。
 * 视觉沿用技能树模组的一套规范：深黑面板、天蓝标题条、金色标题、半透明蓝紫边框、圆角。
 *
 * 右侧列表按矿脉<b>类别</b>聚合：每类一行（数量 + 最近距离），点击展开才列出该类每一处；
 * 选中类别时地图上同类矿脉全部保持高亮，其余淡化。
 *
 * 交互：
 * - 左键拖拽平移，滚轮缩放（以鼠标位置为中心），右键把视图中心移到鼠标处
 * - 「全部」按钮清空过滤、收起所有类别、取消选中
 * - R 重置视图，C 居中到最近矿脉，F 居中到选中矿脉，ESC 关闭
 */
public class VeinMapScreen extends Screen {
    // ---- 技能树同款配色 ----
    private static final int C_WINDOW_BG = 0xF0101010;
    private static final int C_PANEL_BG = 0xFF101010;
    private static final int C_MAP_BG = 0xFF1A2126;
    private static final int C_MAP_BG_LOW = 0xFF141A1F;
    private static final int C_ACCENT = 0xFF87CEEB;
    private static final int C_TITLE = 0xFFFFD700;
    private static final int C_BORDER = 0x554488AA;
    private static final int C_TEXT = 0xFFFFFFFF;
    private static final int C_TEXT_DIM = 0xFFAAAAAA;
    private static final int C_TEXT_FAINT = 0xFF888888;

    private static final int R_PANEL = 8;
    private static final int R_ROW = 6;
    private static final int R_BTN = 4;

    private static final int PAD = 8;
    private static final int ROW_H = 14;
    private static final int STATUS_H = 15;
    private static final int SLIDER_H = 22;
    private static final int BTN_W = 36;
    private static final int BTN_H = 14;
    private static final int LIST_TOP = 36;

    private static final float MIN_ZOOM = 0.02f;
    private static final float MAX_ZOOM = 8f;

    // ---------------------------------------------------------------- 界面贴图（全部 4x 超采样，边缘抗锯齿）
    private static final ResourceLocation TEX_CIRCLE =
            ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "textures/gui/vein_circle.png");
    private static final ResourceLocation TEX_BUTTON =
            ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "textures/gui/vein_button.png");
    private static final ResourceLocation TEX_PANEL =
            ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "textures/gui/vein_panel.png");
    private static final ResourceLocation TEX_SLIDER =
            ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "textures/gui/vein_slider.png");
    private static final ResourceLocation TEX_BUTTON_WIDE =
            ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "textures/gui/vein_button_wide.png");
    /** 矿脉圆贴图（256x256 抗锯齿白圆），采样时按矿石颜色 tint */
    private static NativeImage circleImage;
    private static boolean circleImageTried;

    private final ProspectResponsePayload data;
    private final List<VeinEntry> sorted;
    private final List<VeinGroup> groups;

    private final Map<String, Integer> colorCache = new HashMap<>();
    private final Map<String, String> nameCache = new HashMap<>();
    private final Map<String, List<Component>> outputCache = new HashMap<>();

    private double camX;
    private double camZ;
    private float zoom = 1f;

    private boolean dragging;
    private boolean dragMoved;
    private double dragLastX;
    private double dragLastY;

    /** 选中的具体矿脉 */
    private VeinEntry selected;
    /** 选中的矿脉类别（mineral id） */
    private String selectedGroup;
    /** 已展开的类别 */
    private final Set<String> expandedGroups = new LinkedHashSet<>();

    private VeinEntry hovered;

    private EditBox searchBox;
    private String filter = "";
    private List<Row> rowsCache;
    private String rowsFilterFor = "\u0000";
    private int rowsExpandedFor = -1;

    /** 原版地图式底图纹理 */
    private DynamicTexture mapTexture;
    private ResourceLocation mapTextureId;

    /** 矿脉层不透明度（0.1–1.0），跨界面保留 */
    private static float veinAlpha = 0.5f;
    /** 矿脉层预渲染纹理：视图/选中/透明度不变就只 blit，不重画 */
    private DynamicTexture veinTexture;
    private ResourceLocation veinTextureId;
    private int veinTexW = -1;
    private int veinTexH = -1;
    private boolean veinDirty = true;
    private boolean sliderDragging;

    // 上次重绘矿脉层时的状态，用来判断是否需要重绘（视图状态不算在内）
    private VeinEntry dirtySelected;
    private String dirtyFilter = "\u0001";

    private int listScroll;

    private int mapX;
    private int mapY;
    private int mapW;
    private int mapH;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int btnX;
    private int btnY;

    /** 一类矿脉：同 mineral id 的全部实例，按距离升序 */
    private record VeinGroup(String mineral, List<VeinEntry> veins, int nearest, int count) {
    }

    /** 列表里的一行：组行 vein 为 null，子行 group 为 false */
    private record Row(String mineral, VeinEntry vein, boolean group, int count, int nearest) {
    }

    public VeinMapScreen(ProspectResponsePayload data) {
        super(Component.translatable("screen.immersiveprospecting.map"));
        this.data = data;
        this.sorted = new ArrayList<>(data.veins());
        this.sorted.sort(Comparator.comparingDouble(v -> v.distanceTo(data.originX(), data.originZ())));
        this.groups = buildGroups();
        this.camX = data.originX();
        this.camZ = data.originZ();
    }

    private List<VeinGroup> buildGroups() {
        Map<String, List<VeinEntry>> byMineral = new LinkedHashMap<>();
        for (VeinEntry vein : sorted) {
            byMineral.computeIfAbsent(vein.mineral(), key -> new ArrayList<>()).add(vein);
        }
        List<VeinGroup> out = new ArrayList<>(byMineral.size());
        for (Map.Entry<String, List<VeinEntry>> entry : byMineral.entrySet()) {
            List<VeinEntry> list = entry.getValue();
            int nearest = (int) Math.round(list.get(0).distanceTo(data.originX(), data.originZ()));
            out.add(new VeinGroup(entry.getKey(), list, nearest, list.size()));
        }
        out.sort(Comparator.comparingInt(VeinGroup::nearest));
        return out;
    }

    // ------------------------------------------------------------------ 布局

    @Override
    protected void init() {
        super.init();

        listW = Mth.clamp(width / 5, 140, 196);
        mapX = PAD;
        mapY = PAD;
        mapW = Math.max(80, width - listW - PAD * 3);
        mapH = Math.max(80, height - PAD * 2 - STATUS_H - SLIDER_H);
        listX = mapX + mapW + PAD;
        listY = PAD;
        listH = mapH;
        veinDirty = true;

        btnX = listX + listW - BTN_W;
        btnY = listY + 18;

        searchBox = new EditBox(font, listX + 3, listY + 18, listW - BTN_W - 10, BTN_H,
                Component.translatable("screen.immersiveprospecting.search"));
        searchBox.setMaxLength(40);
        searchBox.setBordered(false);
        searchBox.setHint(Component.translatable("screen.immersiveprospecting.search"));
        searchBox.setResponder(text -> {
            filter = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
            rowsCache = null;
        });
        addRenderableWidget(searchBox);

        ensureMapTexture();
        smoothGuiTextures();
    }

    /** 界面贴图全部开启线性过滤，缩小/放大时边缘才是平滑的 */
    private static void smoothGuiTextures() {
        var textures = Minecraft.getInstance().getTextureManager();
        for (ResourceLocation id : new ResourceLocation[]{TEX_CIRCLE, TEX_BUTTON, TEX_PANEL, TEX_SLIDER}) {
            try {
                textures.getTexture(id).setFilter(true, false);
            } catch (Throwable ignored) {
                // 贴图还没加载时忽略，下一帧走默认过滤
            }
        }
    }

    /**
     * 画一张「直通 alpha」贴图（面板圆角/按钮/滑块/地形底图）。
     *
     * 不能直接用 {@code g.blit}：它走 position_tex 管线，本身不开关混合，而
     * {@code g.flush()} 收尾时 RenderType 会 clearRenderState() 把 BLEND 关掉。
     * 于是「先 fill/drawString、再 blit」的顺序里，blit 全部变成<b>不透明覆盖</b>——
     * 贴图自带的 alpha 被无视（半透明圆变成压暗的实心色块），
     * {@code setColor} 的 alpha 也被无视（不透明度滑块怎么拖都没反应）。
     * 所有需要透明的贴图都必须走这里。
     */
    private static void blitAlpha(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h,
                                  float u, float v, int uw, int uh) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, x, y, w, h, u, v, uw, uh, 256, 256);
        RenderSystem.disableBlend();
    }

    /** 用 48x48 面板贴图的九宫格平铺出任意尺寸的圆角面板（抗锯齿边缘） */
    private static void blitPanelFrame(GuiGraphics g, int x, int y, int w, int h) {
        int b = 8;
        if (w < 2 * b || h < 2 * b) {
            g.fill(x, y, x + w, y + h, C_PANEL_BG);
            return;
        }
        // 中心纯色底（矩形，无锯齿问题）
        g.fill(x + b, y + b, x + w - b, y + h - b, C_PANEL_BG);
        // 四个圆角
        blitAlpha(g, TEX_PANEL, x, y, b, b, 0, 0, b, b);
        blitAlpha(g, TEX_PANEL, x + w - b, y, b, b, 40, 0, b, b);
        blitAlpha(g, TEX_PANEL, x, y + h - b, b, b, 0, 40, b, b);
        blitAlpha(g, TEX_PANEL, x + w - b, y + h - b, b, b, 40, 40, b, b);
        // 四条边：1px 列/行平铺
        for (int i = 0; i < w - 2 * b; i++) {
            blitAlpha(g, TEX_PANEL, x + b + i, y, 1, b, b, 0, 1, b);
            blitAlpha(g, TEX_PANEL, x + b + i, y + h - b, 1, b, b, 40, 1, b);
        }
        for (int i = 0; i < h - 2 * b; i++) {
            blitAlpha(g, TEX_PANEL, x, y + b + i, b, 1, 0, b, b, 1);
            blitAlpha(g, TEX_PANEL, x + w - b, y + b + i, b, 1, 40, b, b, 1);
        }
    }

    /** 读取 256x256 的抗锯齿圆贴图，失败返回 null（回退到内存光栅化） */
    private static NativeImage circleImage() {
        if (circleImage != null || circleImageTried) {
            return circleImage;
        }
        circleImageTried = true;
        try {
            var optional = Minecraft.getInstance().getResourceManager().getResource(TEX_CIRCLE);
            if (optional.isPresent()) {
                try (var stream = optional.get().open()) {
                    circleImage = NativeImage.read(stream);
                }
            }
        } catch (Exception ignored) {
            circleImage = null;
        }
        return circleImage;
    }

    private static int bilinearAlpha(NativeImage image, float u, float v) {
        int w = image.getWidth();
        int h = image.getHeight();
        int x0 = (int) Math.floor(u);
        int y0 = (int) Math.floor(v);
        float fx = u - x0;
        float fy = v - y0;
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);
        x0 = Math.max(0, Math.min(w - 1, x0));
        y0 = Math.max(0, Math.min(h - 1, y0));
        int a00 = (image.getPixelRGBA(x0, y0) >>> 24) & 0xFF;
        int a10 = (image.getPixelRGBA(x1, y0) >>> 24) & 0xFF;
        int a01 = (image.getPixelRGBA(x0, y1) >>> 24) & 0xFF;
        int a11 = (image.getPixelRGBA(x1, y1) >>> 24) & 0xFF;
        float a0 = a00 + (a10 - a00) * fx;
        float a1 = a01 + (a11 - a01) * fx;
        return Math.round(a0 + (a1 - a0) * fy);
    }

    /**
     * 用抗锯齿圆贴图往矿脉层缓冲里盖一个圆：边缘用贴图 alpha 做覆盖率，
     * 描边取外圈（radius 到 outer 之间），中心是半透明填充。
     */
    private static void stampCircle(int[] buffer, int w, int h, float cx, float cz, float radius,
                                    int fill, int stroke, boolean withOutline) {
        NativeImage image = circleImage();
        if (image == null) {
            rasterizeCircle(buffer, w, h, cx, cz, radius, fill, stroke, withOutline);
            return;
        }
        float outer = withOutline ? radius + 1.4f : radius;
        if (outer < 0.5f) {
            return;
        }
        float strokeStart = withOutline ? radius / outer : 1.0f;
        int x0 = (int) Math.max(0, Math.floor(cx - outer));
        int x1 = (int) Math.min(w, Math.ceil(cx + outer));
        int y0 = (int) Math.max(0, Math.floor(cz - outer));
        int y1 = (int) Math.min(h, Math.ceil(cz + outer));
        int imgW = image.getWidth();
        int imgH = image.getHeight();
        for (int y = y0; y < y1; y++) {
            float dy = (y + 0.5f - cz) / outer;
            int row = y * w;
            for (int x = x0; x < x1; x++) {
                float dx = (x + 0.5f - cx) / outer;
                float dist2 = dx * dx + dy * dy;
                if (dist2 > 1.0f) {
                    continue;
                }
                float u = (dx * 0.5f + 0.5f) * (imgW - 1);
                float v = (dy * 0.5f + 0.5f) * (imgH - 1);
                int coverage = bilinearAlpha(image, u, v);
                if (coverage <= 0) {
                    continue;
                }
                boolean isStroke = withOutline && Math.sqrt(dist2) > strokeStart;
                int color = isStroke ? stroke : fill;
                int alpha = (color >>> 24) & 0xFF;
                if (alpha <= 0) {
                    continue;
                }
                int a = (alpha * coverage) / 255;
                blendPixel(buffer, row + x, (a << 24) | (color & 0xFFFFFF));
            }
        }
    }

    /** 把服务端采样的 MapColor 打包值转成 128×128 纹理，最近邻采样保留原版地图的像素观感 */
    private void ensureMapTexture() {
        if (mapTexture != null || !data.hasMap()) {
            return;
        }
        int pixels = data.mapPixels();
        byte[] colors = data.rawMapColors();
        if (colors.length < pixels * pixels) {
            return;
        }
        NativeImage image = new NativeImage(pixels, pixels, false);
        try {
            for (int y = 0; y < pixels; y++) {
                for (int x = 0; x < pixels; x++) {
                    int packed = colors[y * pixels + x] & 0xFF;
                    // 未加载像素保持透明，露出面板底色
                    image.setPixelRGBA(x, y, packed == 0 ? 0 : MapColor.getColorFromPackedId(packed));
                }
            }
            mapTexture = new DynamicTexture(image);
            mapTextureId = ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "prospect_map");
            Minecraft.getInstance().getTextureManager().register(mapTextureId, mapTexture);
            mapTexture.setFilter(false, false);
        } catch (Exception e) {
            mapTextureId = null;
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (mapTextureId != null) {
            Minecraft.getInstance().getTextureManager().release(mapTextureId);
            mapTextureId = null;
            mapTexture = null;
        }
        if (veinTextureId != null) {
            Minecraft.getInstance().getTextureManager().release(veinTextureId);
            veinTextureId = null;
            veinTexture = null;
            veinTexW = -1;
            veinTexH = -1;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 自绘背景，不要原版模糊底
    }

    // ------------------------------------------------------------------ 渲染

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, C_WINDOW_BG);

        // 矿脉层是静态视觉：只有视图/选中/透明度变了才重绘（技能树同款缓存思路）
        checkVeinDirty();
        if (veinDirty) {
            rebuildVeinLayer();
            veinDirty = false;
        }

        hovered = null;
        drawMap(g, mouseX, mouseY);
        drawSidebar(g, mouseX, mouseY);
        drawAlphaSlider(g, mouseX, mouseY);
        drawStatusBar(g);

        super.render(g, mouseX, mouseY, partialTick);

        if (hovered != null) {
            g.renderComponentTooltip(font, tooltipFor(hovered), mouseX, mouseY);
        }
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY) {
        // 屏幕区：直角 + 1px 内描边（圆角底会被方形 blit 盖出弧线残留）
        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, C_MAP_BG);
        g.fill(mapX, mapY, mapX + mapW, mapY + 1, 0xFF3A4650);
        g.fill(mapX, mapY, mapX + 1, mapY + mapH, 0xFF3A4650);
        g.flush();

        g.enableScissor(mapX + 1, mapY + 1, mapX + mapW - 1, mapY + mapH - 1);

        // L1 地形底图（最底层）
        drawMapImage(g);
        g.flush();

        // L2 网格与坐标（地图层）
        drawGrid(g);
        g.flush();

        // 先算悬浮，供 L3 的悬浮描边用
        if (inMap(mouseX, mouseY)) {
            hovered = pickAt(mouseX, mouseY);
        }

        // L3 矿脉层：预乘 alpha 纹理 + 图层 alpha，滑块每帧生效，不依赖纹理重绘/上传
        blitVeinLayer(g);
        // 悬浮描边不进缓存（每帧最多一个圆，开销可忽略）
        if (hovered != null) {
            drawCircleOutline(g, screenXOf(hovered.x()), screenZOf(hovered.z()),
                    (float) (hovered.radius() * zoom), 0xCCFFFFFF);
        }
        g.flush();

        // L4 标记层：扫描圈、选中连线、玩家
        drawScanRing(g);
        if (selected != null) {
            drawDashedLine(g,
                    screenXOf(data.originX()), screenZOf(data.originZ()),
                    screenXOf(selected.x()), screenZOf(selected.z()),
                    0xFFFFD700);
        }
        drawPlayer(g);

        g.disableScissor();

        // 边框
        g.renderOutline(mapX, mapY, mapW, mapH, 0xFF3A4650);
        g.fill(mapX + 1, mapY + mapH - 1, mapX + mapW - 1, mapY + mapH, 0xFF2A333B);
    }

    /** 视图/选中/过滤任一变化 → 矿脉层需要重绘；平移/缩放/透明度不触发 */
    private void checkVeinDirty() {
        if (selected != dirtySelected || !filter.equals(dirtyFilter)) {
            veinDirty = true;
            dirtySelected = selected;
            dirtyFilter = filter;
        }
    }

    // ------------------------------------------------------------------ 矿脉层预渲染

    /**
     * 把全部矿脉一次性光栅化到一张<b>与世界坐标对齐</b>的纹理里（512×512 像素覆盖 1024 格）。
     *
     * 这是性能关键：纹理不随视口变化。拖拽只改 blit 偏移、缩放只改 blit 尺寸，都不触发重绘；
     * 只有选中 / 搜索过滤变化才重画一次（不透明度在绘制时乘，不用重绘）。
     */
    private void rebuildVeinLayer() {
        if (!data.hasMap()) {
            return;
        }
        int pixels = data.mapPixels();
        int scale = data.mapScale();
        if (pixels < 2 || scale < 1) {
            return;
        }
        int halfWorld = pixels / 2 * scale;
        int startX = data.originX() - halfWorld;
        int startZ = data.originZ() - halfWorld;
        int[] buffer = new int[pixels * pixels];

        for (VeinEntry vein : sorted) {
            boolean isSelectedVein = selected != null && vein.sameVein(selected);
            boolean isSameType = selected != null && !isSelectedVein
                    && vein.mineral().equals(selected.mineral());
            // 选中后：其它类型完全不画
            if (selected != null && !isSelectedVein && !isSameType) {
                continue;
            }

            boolean match = matchesFilter(vein.mineral());
            float alphaMul = (selected == null && !match) ? 0.22f : 1.0f;

            // 世界坐标 → 纹理像素坐标
            float cx = (vein.x() - startX) / (float) scale;
            float cz = (vein.z() - startZ) / (float) scale;
            float radius = vein.radius() / (float) scale;
            if (cx + radius < 0 || cx - radius > pixels || cz + radius < 0 || cz - radius > pixels) {
                continue;
            }

            int base = colorFor(vein.mineral());
            int outline = brightenForOutline(base);

            int fillAlpha;
            int outlineAlpha;
            if (isSameType) {
                // 同类型：层内固定 30%，整层不透明度由滑块统一乘
                fillAlpha = Math.round(255 * 0.30f);
                outlineAlpha = Math.round(255 * 0.30f * 1.3f);
            } else {
                // 层内 alpha 不含滑块：先在圆之间正常叠加，最后整层统一乘 veinAlpha
                // 这样 10% 就是 PS 图层不透明度 10%，不会因为几百个圆层层叠加而变黑
                fillAlpha = (int) (((base >>> 24) & 0xFF) * alphaMul);
                outlineAlpha = (int) Math.min(255, ((outline >>> 24) & 0xFF) * alphaMul * 1.35f);
            }
            int fill = (fillAlpha << 24) | (base & 0xFFFFFF);
            int stroke = (outlineAlpha << 24) | (outline & 0xFFFFFF);

            if (selected != null && selected.sameVein(vein)) {
                stampCircle(buffer, pixels, pixels, cx, cz, radius, fill, 0xFFFFD700, true);
            } else if (radius < 1f) {
                int ix = (int) cx;
                int iy = (int) cz;
                if (ix >= 0 && ix < pixels && iy >= 0 && iy < pixels) {
                    blendPixel(buffer, iy * pixels + ix, 0xFF000000 | (base & 0xFFFFFF));
                }
            } else {
                stampCircle(buffer, pixels, pixels, cx, cz, radius, fill, stroke, radius >= 1.5f);
            }
        }

        uploadVeinLayer(buffer, pixels, pixels);
    }

    private void uploadVeinLayer(int[] buffer, int w, int h) {
        try {
            if (veinTexture == null || veinTexW != w || veinTexH != h) {
                if (veinTextureId != null) {
                    Minecraft.getInstance().getTextureManager().release(veinTextureId);
                }
                NativeImage image = new NativeImage(w, h, false);
                veinTexture = new DynamicTexture(image);
                veinTextureId = ResourceLocation.fromNamespaceAndPath(
                        ImmersiveProspectingMod.MODID, "prospect_veins");
                Minecraft.getInstance().getTextureManager().register(veinTextureId, veinTexture);
                // 线性过滤：矿脉层会按缩放放大到屏幕，最近邻会让抗锯齿圆重新出现锯齿
                veinTexture.setFilter(true, false);
                veinTexW = w;
                veinTexH = h;
            }
            NativeImage image = veinTexture.getPixels();
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int c = buffer[row + x];
                    int a = (c >>> 24) & 0xFF;
                    // 缓冲是预乘 alpha（见 blendPixel），原样写入；整层不透明度在
                    // blitVeinLayer 里用顶点颜色 alpha 乘，滑块不需要重绘纹理。
                    // NativeImage 按 ABGR 打包写入
                    int r = (c >> 16) & 0xFF;
                    int g = (c >> 8) & 0xFF;
                    int b = c & 0xFF;
                    image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                }
            }
            veinTexture.upload();
        } catch (Exception ignored) {
            veinTextureId = null;
            veinTexture = null;
        }
    }

    /** 在 int[] 缓冲里光栅化一个带描边的圆（纯内存运算，比 GuiGraphics.fill 快得多） */
    private static void rasterizeCircle(int[] buffer, int w, int h, float cx, float cz, float radius,
                                        int fill, int outline, boolean withOutline) {
        float outerRadius = withOutline ? radius + 1.4f : radius;
        int y0 = Math.max(0, (int) Math.floor(cz - outerRadius));
        int y1 = Math.min(h - 1, (int) Math.ceil(cz + outerRadius));

        for (int y = y0; y <= y1; y++) {
            float dy = y - cz + 0.5f;
            float outerSq = outerRadius * outerRadius - dy * dy;
            if (outerSq <= 0f) {
                continue;
            }
            float halfOuter = (float) Math.sqrt(outerSq);
            int ox0 = Math.max(0, (int) Math.floor(cx - halfOuter));
            int ox1 = Math.min(w - 1, (int) Math.ceil(cx + halfOuter));
            if (ox1 < ox0) {
                continue;
            }
            if (withOutline) {
                int row = y * w;
                for (int x = ox0; x <= ox1; x++) {
                    blendPixel(buffer, row + x, outline);
                }
            }

            float innerSq = radius * radius - dy * dy;
            if (innerSq > 0f) {
                float halfInner = (float) Math.sqrt(innerSq);
                int ix0 = Math.max(0, (int) Math.floor(cx - halfInner));
                int ix1 = Math.min(w - 1, (int) Math.ceil(cx + halfInner));
                int row = y * w;
                for (int x = ix0; x <= ix1; x++) {
                    blendPixel(buffer, row + x, fill);
                }
            }
        }
    }

    /**
     * 源 alpha 混合到目标像素，<b>预乘 alpha</b> 语义：
     * {@code rgb += src·a}、{@code a += srcA·(1−dstA)}（目标初始为全透明黑，正好是预乘结果）。
     * 因此贴图要用 ONE / ONE_MINUS_SRC_ALPHA 画（见 {@link #blitVeinLayer}），
     * 圆之间叠加时颜色会自然收敛到不透明本色，不会几百个圆叠成黑块。
     */
    private static void blendPixel(int[] buffer, int index, int color) {
        int alpha = color >>> 24;
        if (alpha == 0) {
            return;
        }
        int dst = buffer[index];
        if (alpha == 255) {
            buffer[index] = 0xFF000000 | (color & 0xFFFFFF);
            return;
        }
        int inv = 255 - alpha;
        int r = ((((color >> 16) & 0xFF) * alpha) + (((dst >> 16) & 0xFF) * inv)) / 255;
        int g = ((((color >> 8) & 0xFF) * alpha) + (((dst >> 8) & 0xFF) * inv)) / 255;
        int b = (((color & 0xFF) * alpha) + ((dst & 0xFF) * inv)) / 255;
        int outAlpha = alpha + (((dst >>> 24) * inv) / 255);
        buffer[index] = (outAlpha << 24) | (r << 16) | (g << 8) | b;
    }

    /** 选中单个矿脉时其余全淡；选中类别时只淡化其它类别 */
    private boolean isDimmed(VeinEntry vein) {
        if (selected != null) {
            return !vein.sameVein(selected);
        }
        if (selectedGroup != null) {
            return !selectedGroup.equals(vein.mineral());
        }
        return false;
    }

    /** 原版地图式底图：世界对齐纹理，一次 blit 铺满整张地图 */
    private void drawMapImage(GuiGraphics g) {
        // 未加载区块的像素是透明的，必须开混合，否则会画成黑块
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        blitWorldTexture(g, mapTextureId);
        RenderSystem.disableBlend();
    }

    /**
     * 画矿脉层。
     *
     * 矿脉层缓冲是<b>预乘 alpha</b>：{@link #blendPixel} 直接把 {@code src·a} 叠进目标，
     * alpha 单独累积，所以这里用 ONE / ONE_MINUS_SRC_ALPHA：
     * {@code out = fragRgb + (1 − fragA)·dst}。
     *
     * 关键：预乘纹理的「图层不透明度」必须把 <b>RGB 和 A 一起乘</b>，
     * 即 ColorModulator = (α, α, α, α)。只乘 A（setColor(1,1,1,α)）会让
     * {@code fragRgb} 保持本色不变，结果变成 {@code out = C + (1-α)·dst}——
     * 越拖越透明反而越亮，正是之前「滑块不生效/发白」的原因。
     */
    private void blitVeinLayer(GuiGraphics g) {
        if (veinTextureId == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        g.setColor(veinAlpha, veinAlpha, veinAlpha, veinAlpha);
        blitWorldTexture(g, veinTextureId);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** 把一张世界对齐的纹理按当前视图 blit 到地图区（拖拽/缩放只影响这里的参数，纹理不动） */
    private void blitWorldTexture(GuiGraphics g, ResourceLocation texture) {
        if (texture == null || !data.hasMap()) {
            return;
        }
        int pixels = data.mapPixels();
        int scale = data.mapScale();
        int halfWorld = pixels / 2 * scale;
        int startX = data.originX() - halfWorld;
        int startZ = data.originZ() - halfWorld;

        float screenX = screenXOf(startX);
        float screenZ = screenZOf(startZ);
        int size = Math.round((float) (pixels * scale * zoom));
        if (size <= 0) {
            return;
        }
        g.blit(texture, Math.round(screenX), Math.round(screenZ), size, size,
                0, 0, pixels, pixels, pixels, pixels);
    }

    private void drawGrid(GuiGraphics g) {
        int step = 16;
        while (step * zoom < 52f) {
            step *= 2;
        }

        double left = worldXAt(mapX);
        double right = worldXAt(mapX + mapW);
        double top = worldZAt(mapY);
        double bottom = worldZAt(mapY + mapH);

        long startX = (long) Math.floor(left / step) * step;
        for (long wx = startX; wx <= right; wx += step) {
            float sx = screenXOf(wx);
            if (sx < mapX || sx > mapX + mapW) continue;
            g.fill((int) sx, mapY, (int) sx + 1, mapY + mapH, 0x08FFFFFF);
        }
        long startZ = (long) Math.floor(top / step) * step;
        for (long wz = startZ; wz <= bottom; wz += step) {
            float sz = screenZOf(wz);
            if (sz < mapY || sz > mapY + mapH) continue;
            g.fill(mapX, (int) sz, mapX + mapW, (int) sz + 1, 0x08FFFFFF);
        }

        // 主网格 + 坐标（压得很淡，别把底图切碎）
        int major = step * 4;
        long majorX = (long) Math.floor(left / major) * major;
        for (long wx = majorX; wx <= right; wx += major) {
            float sx = screenXOf(wx);
            if (sx < mapX || sx > mapX + mapW) continue;
            g.fill((int) sx, mapY, (int) sx + 1, mapY + mapH, 0x1AFFFFFF);
            g.drawString(font, String.valueOf(wx), (int) sx + 3, mapY + 3, 0x6090A0B0, false);
        }
        long majorZ = (long) Math.floor(top / major) * major;
        for (long wz = majorZ; wz <= bottom; wz += major) {
            float sz = screenZOf(wz);
            if (sz < mapY || sz > mapY + mapH) continue;
            g.fill(mapX, (int) sz, mapX + mapW, (int) sz + 1, 0x1AFFFFFF);
            g.drawString(font, String.valueOf(wz), mapX + 3, (int) sz + 2, 0x6090A0B0, false);
        }

        float px = screenXOf(data.originX());
        float pz = screenZOf(data.originZ());
        if (px >= mapX && px <= mapX + mapW) {
            g.fill((int) px, mapY, (int) px + 1, mapY + mapH, 0x33FFD700);
        }
        if (pz >= mapY && pz <= mapY + mapH) {
            g.fill(mapX, (int) pz, mapX + mapW, (int) pz + 1, 0x33FFD700);
        }
    }

    private void drawScanRing(GuiGraphics g) {
        float cx = screenXOf(data.originX());
        float cz = screenZOf(data.originZ());
        float r = data.range() * zoom;
        if (r < 4f) return;
        int segments = Mth.clamp((int) (r * 0.7f), 48, 220);
        for (int i = 0; i < segments; i++) {
            if (i % 3 == 2) continue;
            double angle = i * Math.PI * 2.0 / segments;
            int x = (int) (cx + Math.cos(angle) * r);
            int y = (int) (cz + Math.sin(angle) * r);
            g.fill(x, y, x + 1, y + 1, 0x44FFD700);
        }
    }

    private void drawVein(GuiGraphics g, VeinEntry vein, boolean match, boolean dim) {
        float cx = screenXOf(vein.x());
        float cz = screenZOf(vein.z());
        float radius = (float) (vein.radius() * zoom);

        if (cx + radius < mapX || cx - radius > mapX + mapW
                || cz + radius < mapY || cz - radius > mapY + mapH) {
            return;
        }

        int color;
        int outline;
        if (dim) {
            color = 0x301A1D20;
            outline = 0x40202428;
        } else if (!match) {
            color = 0x28283035;
            outline = 0x38303840;
        } else {
            color = colorFor(vein.mineral());
            outline = brightenForOutline(color);
        }

        if (radius < 2f) {
            int x = (int) cx;
            int y = (int) cz;
            g.fill(x - 1, y - 1, x + 1, y + 1, dim ? 0x60202428 : color | 0xFF000000);
            return;
        }

        // 每个矿脉都带一圈同色描边；描边与填充共用一次扫描行，避免画两遍圆
        drawVeinCircle(g, cx, cz, radius, color, outline, radius >= 3.5f);

        if (selected != null && selected.sameVein(vein)) {
            drawCircleOutline(g, cx, cz, radius, 0xFFFFD700);
        } else if (hovered != null && hovered.sameVein(vein)) {
            drawCircleOutline(g, cx, cz, radius, 0xCCFFFFFF);
        }
    }

    /** 描边用提亮一档的同色相，和填充色有细微差别，边界才看得清 */
    private static int brightenForOutline(int fillColor) {
        int base = fillColor & 0xFFFFFF;
        int r = Math.min(255, (int) (((base >> 16) & 0xFF) * 1.38f) + 12);
        int g = Math.min(255, (int) (((base >> 8) & 0xFF) * 1.38f) + 12);
        int b = Math.min(255, (int) ((base & 0xFF) * 1.38f) + 12);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * 一次扫描行同时画描边圆与填充圆：每行先填外侧（描边色），再覆盖内侧（填充色）。
     * 比分别画两个圆少约一半 fill 调用。
     */
    private void drawVeinCircle(GuiGraphics g, float cx, float cz, float radius,
                                int fill, int outline, boolean withOutline) {
        float outerRadius = withOutline ? radius + 1.4f : radius;
        float top = Math.max(mapY, cz - outerRadius);
        float bottom = Math.min(mapY + mapH, cz + outerRadius);
        int step = outerRadius > 140f ? 2 : 1;

        for (float yy = top; yy < bottom; yy += step) {
            float dy = yy - cz;
            float halfOuter = (float) Math.sqrt(Math.max(0f, outerRadius * outerRadius - dy * dy));
            int ox1 = (int) Math.max(mapX, cx - halfOuter);
            int ox2 = (int) Math.min(mapX + mapW, cx + halfOuter);
            if (ox2 <= ox1) {
                continue;
            }
            if (withOutline) {
                g.fill(ox1, (int) yy, ox2, (int) yy + step, outline);
            }
            float innerSq = radius * radius - dy * dy;
            if (innerSq > 0f) {
                float halfInner = (float) Math.sqrt(innerSq);
                int ix1 = (int) Math.max(mapX, cx - halfInner);
                int ix2 = (int) Math.min(mapX + mapW, cx + halfInner);
                if (ix2 > ix1) {
                    g.fill(ix1, (int) yy, ix2, (int) yy + step, fill);
                }
            }
        }
    }

    private void drawCircleOutline(GuiGraphics g, float cx, float cz, float radius, int color) {
        int segments = Mth.clamp((int) (radius * 3f), 32, 256);
        for (int i = 0; i < segments; i++) {
            double angle = i * Math.PI * 2.0 / segments;
            int x = (int) (cx + Math.cos(angle) * radius);
            int y = (int) (cz + Math.sin(angle) * radius);
            g.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    private void drawPlayer(GuiGraphics g) {
        float px = screenXOf(data.originX());
        float pz = screenZOf(data.originZ());

        g.fill((int) px - 7, (int) pz, (int) px + 8, (int) pz + 1, 0xFFFFFFFF);
        g.fill((int) px, (int) pz - 7, (int) px + 1, (int) pz + 8, 0xFFFFFFFF);
        g.fill((int) px - 2, (int) pz - 2, (int) px + 3, (int) pz + 3, C_ACCENT);

        var player = Minecraft.getInstance().player;
        float yaw = player != null ? player.getYRot() : 0f;
        double rad = Math.toRadians(yaw);
        double dx = -Math.sin(rad);
        double dz = Math.cos(rad);
        int tx = (int) (px + dx * 11);
        int tz = (int) (pz + dz * 11);
        g.fill(tx - 1, tz - 1, tx + 2, tz + 2, 0xFFFF7043);
    }

    private void drawDashedLine(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1f) return;
        float ux = dx / length;
        float uy = dy / length;
        for (float t = 0; t < length; t += 9f) {
            float end = Math.min(length, t + 4.5f);
            int ax = (int) (x1 + ux * t);
            int ay = (int) (y1 + uy * t);
            int bx = (int) (x1 + ux * end);
            int by = (int) (y1 + uy * end);
            g.fill(Math.min(ax, bx), Math.min(ay, by),
                    Math.max(ax, bx) + 1, Math.max(ay, by) + 1, color);
        }
    }

    // ------------------------------------------------------------------ 侧栏

    private void drawSidebar(GuiGraphics g, int mouseX, int mouseY) {
        blitPanelFrame(g, listX - 5, listY, listW + 10, listH);

        g.fill(listX - 3, listY + 2, listX + listW + 3, listY + 4, C_ACCENT);
        g.drawString(font, sidebarTitle(), listX, listY + 7, C_TITLE, false);

        // 搜索框：EditBox 无边框，这里自绘圆角底 + 聚焦高亮
        int boxY = listY + 18;
        int boxW = listW - BTN_W - 4;
        fillRound(g, listX, boxY, boxW, BTN_H, 4, 0xFF0A0C0E);
        strokeRound(g, listX, boxY, boxW, BTN_H, 4,
                searchBox != null && searchBox.isFocused() ? C_ACCENT : 0xFF39434B);

        drawAllButton(g, mouseX, mouseY);

        int top = listY + LIST_TOP;
        int bottom = listBottom();
        int visibleRows = Math.max(1, (bottom - top) / ROW_H);
        List<Row> rows = rows();

        g.enableScissor(listX - 5, top, listX + listW + 5, bottom);
        int start = Mth.clamp(listScroll, 0, Math.max(0, rows.size() - visibleRows));
        for (int i = 0; i < visibleRows && start + i < rows.size(); i++) {
            Row row = rows.get(start + i);
            int ry = top + i * ROW_H;
            boolean rowHover = mouseX >= listX - 4 && mouseX <= listX + listW
                    && mouseY >= ry && mouseY < ry + ROW_H;
            drawRow(g, row, ry, rowHover);
        }
        g.disableScissor();

        if (rows.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("screen.immersiveprospecting.empty"),
                    listX + listW / 2, top + 6, C_TEXT_FAINT);
        }

        int total = rows.size();
        if (total > visibleRows) {
            int barX = listX + listW + 3;
            int barH = Math.max(12, (bottom - top) * visibleRows / total);
            int barY = top + (bottom - top - barH) * start / Math.max(1, total - visibleRows);
            g.fill(barX, top, barX + 2, bottom, 0xFF23262A);
            g.fill(barX, barY, barX + 2, barY + barH, C_ACCENT);
        }

        drawActionBar(g, mouseX, mouseY);
    }

    /** 列表底部留给操作条的空间 */
    private int listBottom() {
        return listY + listH - (selected != null ? 30 : 5);
    }

    /** 选中矿脉后的操作条：有 OP 显示传送按钮，无 OP 显示已标记光柱的提示 */
    private void drawActionBar(GuiGraphics g, int mouseX, int mouseY) {
        if (selected == null) {
            return;
        }
        int x = listX - 2;
        int w = listW + 4;
        int y = listY + listH - 26;
        int h = 20;

        if (data.canTeleport()) {
            boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
            blitWideButton(g, x, y, w, hover ? 1 : 0);
            String label = Component.translatable("screen.immersiveprospecting.teleport").getString();
            int tw = font.width(label);
            g.drawString(font, label, x + (w - tw) / 2, y + 6, 0xFFFFFFFF, false);
        } else {
            blitWideButton(g, x, y, w, 2);
            String label = Component.translatable("screen.immersiveprospecting.no_perm_beam").getString();
            int tw = font.width(label);
            g.drawString(font, label, x + (w - tw) / 2, y + 6, 0xFFB08C8C, false);
        }
    }

    /** 动态宽度按钮：左右圆角切片 + 中间 1px 平铺（20 高） */
    private static void blitWideButton(GuiGraphics g, int x, int y, int w, int state) {
        int u = state * 13;
        blitAlpha(g, TEX_BUTTON_WIDE, x, y, 6, 20, u, 0, 6, 20);
        blitAlpha(g, TEX_BUTTON_WIDE, x + w - 6, y, 6, 20, u + 7, 0, 6, 20);
        for (int i = 0; i < w - 12; i++) {
            blitAlpha(g, TEX_BUTTON_WIDE, x + 6 + i, y, 1, 20, u + 6, 0, 1, 20);
        }
    }

    private void drawRow(GuiGraphics g, Row row, int ry, boolean hover) {
        int color = colorFor(row.mineral()) | 0xFF000000;

        if (row.group()) {
            boolean sel = selectedGroup != null && selectedGroup.equals(row.mineral()) && selected == null;
            boolean expanded = expandedGroups.contains(row.mineral());
            if (sel) {
                fillRound(g, listX - 4, ry - 1, listW + 8, ROW_H, R_ROW, 0x50FFD700);
            } else if (hover) {
                fillRound(g, listX - 4, ry - 1, listW + 8, ROW_H, R_ROW, 0x22FFFFFF);
            }

            fillRound(g, listX, ry + 2, 8, 10, 3, color);
            g.drawString(font, expanded ? "▾" : "▸", listX + 9, ry + 3,
                    expanded ? C_ACCENT : C_TEXT_FAINT, false);

            String right = "×" + row.count();
            int rightWidth = font.width(right);
            int nameWidth = Math.max(16, listW - 22 - rightWidth - 4);
            String name = font.plainSubstrByWidth(nameOf(row.mineral()), nameWidth);
            g.drawString(font, name, listX + 19, ry + 3, sel ? C_TITLE : C_TEXT, false);
            g.drawString(font, right, listX + listW - rightWidth, ry + 3, C_TEXT_FAINT, false);
            return;
        }

        // 子行：具体的一处矿脉
        VeinEntry vein = row.vein();
        boolean sel = selected != null && selected.sameVein(vein);
        if (sel) {
            fillRound(g, listX + 2, ry - 1, listW + 2, ROW_H, R_ROW, 0x40FFD700);
        } else if (hover) {
            fillRound(g, listX + 2, ry - 1, listW + 2, ROW_H, R_ROW, 0x18FFFFFF);
        }

        fillRound(g, listX + 10, ry + 5, 4, 4, 2, color);

        String distance = row.nearest() + "m";
        String pos = vein.x() + "," + vein.z();
        int posWidth = font.width(pos);
        g.drawString(font, distance, listX + 19, ry + 3, sel ? C_TITLE : C_TEXT_DIM, false);
        g.drawString(font, pos, listX + listW - posWidth - 2, ry + 3, C_TEXT_FAINT, false);
    }

    private String sidebarTitle() {
        int shownGroups = 0;
        for (VeinGroup group : groups) {
            if (matchesFilter(group.mineral())) {
                shownGroups++;
            }
        }
        if (filter.isEmpty()) {
            return Component.translatable("screen.immersiveprospecting.vein_count", groups.size(), sorted.size())
                    .getString();
        }
        return Component.translatable("screen.immersiveprospecting.vein_count_filtered", shownGroups, groups.size())
                .getString();
    }

    private void drawAllButton(GuiGraphics g, int mouseX, int mouseY) {
        boolean hover = inButton(mouseX, mouseY);
        boolean active = !filter.isEmpty() || selected != null || selectedGroup != null || !expandedGroups.isEmpty();
        int state = hover ? 1 : (active ? 0 : 2);
        blitAlpha(g, TEX_BUTTON, btnX, btnY, BTN_W, BTN_H, state * BTN_W, 0, BTN_W, BTN_H);

        String label = Component.translatable("screen.immersiveprospecting.show_all").getString();
        int tw = font.width(label);
        g.drawString(font, label, btnX + (BTN_W - tw) / 2, btnY + 3, 0xFFFFFFFF, false);
    }

    // ------------------------------------------------------------------ 不透明度滑块

    private int sliderY() {
        return mapY + mapH + 3;
    }

    private int sliderTrackX() {
        return mapX + font.width(sliderLabel()) + 8;
    }

    private int sliderTrackW() {
        return Math.max(40, mapW - (sliderTrackX() - mapX) - 44);
    }

    private String sliderLabel() {
        return Component.translatable("screen.immersiveprospecting.vein_alpha").getString();
    }

    private void drawAlphaSlider(GuiGraphics g, int mouseX, int mouseY) {
        int y = sliderY();
        int trackX = sliderTrackX();
        int trackW = sliderTrackW();
        int trackY = y + 6;
        int trackH = 6;

        g.drawString(font, sliderLabel(), mapX, y + 5, C_TEXT_DIM, false);

        // 轨道 + 填充平铺（贴图 16x6 一段，抗锯齿圆角）
        for (int i = 0; i < trackW; i += 16) {
            blitAlpha(g, TEX_SLIDER, trackX + i, trackY, Math.min(16, trackW - i), 6, 0, 0,
                    Math.min(16, trackW - i), 6);
        }
        int fillW = (int) (trackW * (veinAlpha - 0.1f) / 0.9f);
        for (int i = 0; i < fillW; i += 16) {
            blitAlpha(g, TEX_SLIDER, trackX + i, trackY, Math.min(16, fillW - i), 6, 16, 0,
                    Math.min(16, fillW - i), 6);
        }

        boolean hover = inSlider(mouseX, mouseY);
        int knobX = trackX + fillW;
        blitAlpha(g, TEX_SLIDER, knobX - 4, trackY - 4, 8, 14, 32, 0, 8, 14);

        String percent = Math.round(veinAlpha * 100) + "%";
        g.drawString(font, percent, mapX + mapW - font.width(percent), y + 5, C_TITLE, false);
    }

    private boolean inSlider(double x, double y) {
        int top = sliderY();
        return x >= mapX && x <= mapX + mapW && y >= top && y <= top + SLIDER_H - 4;
    }

    private void setAlphaFromMouse(double mouseX) {
        int trackX = sliderTrackX();
        int trackW = sliderTrackW();
        float t = (float) Mth.clamp((mouseX - trackX) / (double) trackW, 0.0, 1.0);
        veinAlpha = 0.1f + t * 0.9f;
    }

    private void drawStatusBar(GuiGraphics g) {
        int y = height - STATUS_H;
        g.fill(0, y, width, height, C_PANEL_BG);
        g.fill(0, y, width, y + 1, C_ACCENT);

        String left = Component.translatable("screen.immersiveprospecting.status",
                String.format(Locale.ROOT, "%.2f", zoom),
                String.valueOf(groups.size()),
                String.valueOf(data.range())).getString();
        g.drawString(font, left, 6, y + 4, C_TEXT_DIM, false);

        String right;
        if (selected != null) {
            right = nameOf(selected.mineral()) + "  (" + selected.x() + ", " + selected.z() + ")";
        } else if (selectedGroup != null) {
            right = Component.translatable("screen.immersiveprospecting.selected_group",
                    nameOf(selectedGroup), groupCount(selectedGroup)).getString();
        } else {
            right = Component.translatable("screen.immersiveprospecting.hint").getString();
        }
        g.drawString(font, right, width - font.width(right) - 6, y + 4,
                selected != null || selectedGroup != null ? C_TITLE : C_TEXT_FAINT, false);
    }

    private int groupCount(String mineral) {
        for (VeinGroup group : groups) {
            if (group.mineral().equals(mineral)) {
                return group.count();
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ 数据

    /** 扁平行列表：组行 + 已展开组下的子行 */
    private List<Row> rows() {
        int expandedMask = expandedGroups.hashCode();
        if (rowsCache == null || !rowsFilterFor.equals(filter) || rowsExpandedFor != expandedMask) {
            rowsFilterFor = filter;
            rowsExpandedFor = expandedMask;
            List<Row> out = new ArrayList<>();
            for (VeinGroup group : groups) {
                if (!matchesFilter(group.mineral())) {
                    continue;
                }
                out.add(new Row(group.mineral(), null, true, group.count(), group.nearest()));
                if (expandedGroups.contains(group.mineral())) {
                    for (VeinEntry vein : group.veins()) {
                        int distance = (int) Math.round(vein.distanceTo(data.originX(), data.originZ()));
                        out.add(new Row(group.mineral(), vein, false, 1, distance));
                    }
                }
            }
            rowsCache = out;
        }
        return rowsCache;
    }

    private boolean matchesFilter(String mineral) {
        if (filter.isEmpty()) {
            return true;
        }
        return nameOf(mineral).toLowerCase(Locale.ROOT).contains(filter)
                || mineral.toLowerCase(Locale.ROOT).contains(filter);
    }

    private int colorFor(String mineral) {
        return colorCache.computeIfAbsent(mineral, id -> {
            int hash = Math.abs(id.hashCode());
            float hue = (hash % 997) / 997f;
            float saturation = 0.48f + ((hash / 997) % 22) / 100f;
            float brightness = 0.76f + ((hash / 24925) % 16) / 100f;
            int rgb = Mth.hsvToRgb(hue, Math.min(saturation, 0.78f), Math.min(brightness, 0.92f)) & 0xFFFFFF;
            // 返回不透明基色，实际不透明度由滑块的 veinAlpha 决定
            return 0xFF000000 | rgb;
        });
    }

    private String nameOf(String mineral) {
        return nameCache.computeIfAbsent(mineral, id -> {
            try {
                return Component.translatable(MineralMix.getTranslationKey(ResourceLocation.parse(id))).getString();
            } catch (Exception e) {
                return id;
            }
        });
    }

    private List<Component> tooltipFor(VeinEntry vein) {
        List<Component> lines = new ArrayList<>(10);
        lines.add(Component.translatable("screen.immersiveprospecting.tooltip.name", nameOf(vein.mineral()))
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFD700))));

        int distance = (int) Math.round(vein.distanceTo(data.originX(), data.originZ()));
        lines.add(Component.translatable("screen.immersiveprospecting.tooltip.distance", distance)
                .append(Component.literal("   "))
                .append(Component.translatable("screen.immersiveprospecting.tooltip.radius", vein.radius())));

        List<Component> outputs = outputLines(vein.mineral());
        if (!outputs.isEmpty()) {
            lines.add(Component.translatable("screen.immersiveprospecting.tooltip.output")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x87CEEB))));
            lines.addAll(outputs);
        }

        if (vein.depletion() > 0) {
            lines.add(Component.translatable("screen.immersiveprospecting.tooltip.depletion", vein.depletion())
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x8899A6))));
        } else {
            lines.add(Component.translatable("screen.immersiveprospecting.tooltip.untouched")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x8899A6))));
        }

        MutableComponent tail = Component.empty();
        if (vein.weight() >= 0) {
            tail.append(Component.translatable("screen.immersiveprospecting.tooltip.weight", vein.weight()));
            tail.append(Component.literal("   "));
        }
        tail.append(Component.translatable("screen.immersiveprospecting.tooltip.pos", vein.x(), vein.z()));
        lines.add(tail.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x8899A6))));
        return lines;
    }

    /** 矿脉的具体产出（物品名 + 概率），从客户端同步过来的 MineralMix 配方里读，最多 5 条 + 省略号 */
    private List<Component> outputLines(String mineral) {
        return outputCache.computeIfAbsent(mineral, id -> {
            List<Component> out = new ArrayList<>();
            try {
                var level = Minecraft.getInstance().level;
                if (level == null) {
                    return out;
                }
                var holder = level.getRecipeManager().byKey(ResourceLocation.parse(id));
                if (holder.isEmpty() || !(holder.get().value() instanceof MineralMix mix)) {
                    return out;
                }
                if (mix.outputs == null || mix.outputs.isEmpty()) {
                    return out;
                }
                int shown = 0;
                for (StackWithChance swc : mix.outputs) {
                    if (shown >= 5) {
                        break;
                    }
                    ItemStack stack = swc.stack().get();
                    if (stack.isEmpty()) {
                        continue;
                    }
                    int percent = Math.round(swc.chance() * 100f);
                    out.add(Component.literal("  ")
                            .append(stack.getHoverName())
                            .append(Component.literal("  " + percent + "%")
                                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xAAAAAA)))));
                    shown++;
                }
                if (mix.outputs.size() > shown) {
                    out.add(Component.literal("  …").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x888888))));
                }
            } catch (Exception ignored) {
                // 配方未同步或结构不符，退化为不显示产出
            }
            return out;
        });
    }

    // ------------------------------------------------------------------ 坐标换算

    private double worldXAt(double screenX) {
        return camX + (screenX - (mapX + mapW / 2.0)) / zoom;
    }

    private double worldZAt(double screenY) {
        return camZ + (screenY - (mapY + mapH / 2.0)) / zoom;
    }

    private float screenXOf(double worldX) {
        return (float) (mapX + mapW / 2.0 + (worldX - camX) * zoom);
    }

    private float screenZOf(double worldZ) {
        return (float) (mapY + mapH / 2.0 + (worldZ - camZ) * zoom);
    }

    private boolean inMap(double x, double y) {
        return x >= mapX && x <= mapX + mapW && y >= mapY && y <= mapY + mapH;
    }

    private boolean inList(double x, double y) {
        return x >= listX - 5 && x <= listX + listW + 5 && y >= listY && y <= listY + listH;
    }

    private boolean inButton(double x, double y) {
        return x >= btnX && x <= btnX + BTN_W && y >= btnY && y <= btnY + BTN_H;
    }

    private int rowAt(double mouseY) {
        return (int) ((mouseY - (listY + LIST_TOP)) / ROW_H);
    }

    private VeinEntry pickAt(double mouseX, double mouseY) {
        double wx = worldXAt(mouseX);
        double wz = worldZAt(mouseY);
        VeinEntry best = null;
        double bestDistance = Double.MAX_VALUE;
        for (VeinEntry vein : sorted) {
            double distance = Math.hypot(wx - vein.x(), wz - vein.z());
            if (distance <= vein.radius() && distance < bestDistance) {
                bestDistance = distance;
                best = vein;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ 交互

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        if (button == 0 && inButton(mouseX, mouseY)) {
            showAll();
            return true;
        }

        if (button == 0 && inSlider(mouseX, mouseY)) {
            sliderDragging = true;
            setAlphaFromMouse(mouseX);
            return true;
        }

        if (button == 0 && selected != null && inActionButton(mouseX, mouseY)) {
            if (data.canTeleport()) {
                PacketDistributor.sendToServer(new TeleportRequestPayload(selected.x(), selected.z()));
                onClose();
            }
            return true;
        }

        if (inList(mouseX, mouseY) && button == 0) {
            int index = rowAt(mouseY);
            if (index < 0) {
                return true;
            }
            List<Row> rows = rows();
            int start = Mth.clamp(listScroll, 0, Math.max(0, rows.size() - visibleRowCount()));
            int real = start + index;
            if (real < 0 || real >= rows.size()) {
                return true;
            }
            Row row = rows.get(real);

            if (row.group()) {
                if (expandedGroups.contains(row.mineral())) {
                    expandedGroups.remove(row.mineral());
                    selectedGroup = null;
                    selected = null;
                } else {
                    expandedGroups.add(row.mineral());
                    selectedGroup = row.mineral();
                    selected = null;
                    VeinEntry nearest = nearestOfGroup(row.mineral());
                    if (nearest != null) {
                        centerOn(nearest.x(), nearest.z());
                    }
                }
                rowsCache = null;
            } else {
                selected = row.vein();
                selectedGroup = row.mineral();
                if (selected != null) {
                    centerOn(selected.x(), selected.z());
                }
            }
            return true;
        }

        if (inMap(mouseX, mouseY)) {
            if (button == 0) {
                dragging = true;
                dragMoved = false;
                dragLastX = mouseX;
                dragLastY = mouseY;
                return true;
            }
            if (button == 1) {
                centerOn(worldXAt(mouseX), worldZAt(mouseY));
                return true;
            }
        }
        return false;
    }

    private VeinEntry nearestOfGroup(String mineral) {
        for (VeinGroup group : groups) {
            if (group.mineral().equals(mineral)) {
                return group.veins().isEmpty() ? null : group.veins().get(0);
            }
        }
        return null;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (sliderDragging) {
            setAlphaFromMouse(mouseX);
            return true;
        }
        if (dragging && button == 0) {
            if (Math.abs(mouseX - dragLastX) + Math.abs(mouseY - dragLastY) > 2.0) {
                dragMoved = true;
            }
            camX -= dragX / zoom;
            camZ -= dragY / zoom;
            dragLastX = mouseX;
            dragLastY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (sliderDragging) {
            sliderDragging = false;
            return true;
        }
        if (dragging && button == 0) {
            dragging = false;
            if (!dragMoved) {
                VeinEntry hit = pickAt(mouseX, mouseY);
                if (hit == null) {
                    selected = null;
                    selectedGroup = null;
                } else if (selected != null && selected.sameVein(hit)) {
                    selected = null;
                    selectedGroup = null;
                } else {
                    selected = hit;
                    selectedGroup = hit.mineral();
                }
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inList(mouseX, mouseY) && !inButton(mouseX, mouseY)) {
            listScroll -= (int) Math.signum(scrollY) * 2;
            listScroll = Mth.clamp(listScroll, 0, Math.max(0, rows().size() - visibleRowCount()));
            return true;
        }
        if (inMap(mouseX, mouseY) && scrollY != 0) {
            double anchorX = worldXAt(mouseX);
            double anchorZ = worldZAt(mouseY);
            float factor = scrollY > 0 ? 1.2f : 1f / 1.2f;
            zoom = Mth.clamp(zoom * factor, MIN_ZOOM, MAX_ZOOM);
            camX = anchorX - (mouseX - (mapX + mapW / 2.0)) / zoom;
            camZ = anchorZ - (mouseY - (mapY + mapH / 2.0)) / zoom;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_R -> {
                resetView();
                return true;
            }
            case GLFW.GLFW_KEY_C -> {
                if (!sorted.isEmpty()) {
                    centerOn(sorted.get(0).x(), sorted.get(0).z());
                }
                return true;
            }
            case GLFW.GLFW_KEY_F -> {
                if (selected != null) {
                    centerOn(selected.x(), selected.z());
                } else if (selectedGroup != null) {
                    VeinEntry nearest = nearestOfGroup(selectedGroup);
                    if (nearest != null) {
                        centerOn(nearest.x(), nearest.z());
                    }
                }
                return true;
            }
            case GLFW.GLFW_KEY_UP -> {
                listScroll = Math.max(0, listScroll - 1);
                return true;
            }
            case GLFW.GLFW_KEY_DOWN -> {
                listScroll = Math.min(Math.max(0, rows().size() - visibleRowCount()), listScroll + 1);
                return true;
            }
            default -> {
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        // 无 OP 不能传送，关界面时在矿脉中心升一道同色光柱，照着地图走过去
        if (selected != null && !data.canTeleport()) {
            VeinBeamRenderer.show(selected.x(), selected.z(), colorFor(selected.mineral()) & 0xFFFFFF);
        }
        super.onClose();
    }

    // ------------------------------------------------------------------ 工具

    private int visibleRowCount() {
        return Math.max(1, (listBottom() - (listY + LIST_TOP)) / ROW_H);
    }

    private boolean inActionButton(double x, double y) {
        int bx = listX - 2;
        int bw = listW + 4;
        int by = listY + listH - 26;
        return x >= bx && x <= bx + bw && y >= by && y <= by + 20;
    }

    private void centerOn(double worldX, double worldZ) {
        camX = worldX;
        camZ = worldZ;
    }

    private void resetView() {
        camX = data.originX();
        camZ = data.originZ();
        zoom = 1f;
        listScroll = 0;
    }

    /** 「全部」：清空过滤、收起所有类别、取消选中 */
    private void showAll() {
        if (searchBox != null) {
            searchBox.setValue("");
        }
        filter = "";
        rowsCache = null;
        selected = null;
        selectedGroup = null;
        expandedGroups.clear();
        listScroll = 0;
    }

    // ---- 圆角矩形（每行按圆的方程内缩，避免四角阶梯）----

    private static void fillRound(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Mth.clamp(radius, 0, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int inset;
            if (i < r) {
                inset = r - (int) Math.round(Math.sqrt((double) r * r - (double) (r - i - 1) * (r - i - 1)));
            } else if (i >= h - r) {
                int dy = i - (h - r);
                inset = r - (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            } else {
                inset = 0;
            }
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    private static void strokeRound(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 2 || h <= 2) return;
        int r = Mth.clamp(radius, 0, Math.min(w, h) / 2);
        g.fill(x + r, y, x + w - r, y + 1, color);
        g.fill(x + r, y + h - 1, x + w - r, y + h, color);
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int dy = r - i - 1;
            int dx = r - (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            g.fill(x + dx, y + i, x + dx + 1, y + i + 1, color);
            g.fill(x + w - 1 - dx, y + i, x + w - dx, y + i + 1, color);
            g.fill(x + dx, y + h - 1 - i, x + dx + 1, y + h - i, color);
            g.fill(x + w - 1 - dx, y + h - 1 - i, x + w - dx, y + h - i, color);
        }
    }
}
