package dev.aurora.module.impl;

import java.util.ArrayList;
import java.util.List;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.Overlay;
import dev.aurora.render.Projection;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Радиус / зона действия предметов (Дезка, Явка, Огненный заряд, Божья аура, Трапка, Пласт, Снежок).
 * Логика и числа перенесены из присланного модуля RadiusHelper; отрисовка идёт через проекцию на экран.
 */
public class RadiusHelper extends Module {
    private static final int IDX_DEZKA = 0, IDX_YAVKA = 1, IDX_FIRE_CHARGE = 2, IDX_GOD_AURA = 3,
            IDX_TRAPKA = 4, IDX_PLAST = 5, IDX_SNOWBALL = 6;

    private static final int FILL_ALPHA = 0x55;
    private static final int OUTLINE_ALPHA = 0xFF;
    private static final float TRANSITION_DURATION = 0.5f;
    private static final float CIRCLE_STEP_DEGREES = 5.0f;
    private static final float OUTLINE_WIDTH = 3.0f;
    private static final double PLAST_EXTRA_EXPAND = 0.5d;
    private static final double PLAST_SURFACE_OFFSET = 0.01d;
    private static final double DEZKA_RADIUS = 10.0d;
    private static final double YAVKA_RADIUS = 10.0d;
    private static final double GOD_AURA_RADIUS = 2.0d;
    private static final double DRAGON_SKIN_SIZE = 7.0d;
    private static final double DRAGON_SKIN_HALF_SIZE = DRAGON_SKIN_SIZE / 2.0d;
    private static final double DRAGON_PLAST_DEPTH = 2.0d;
    private static final double DRAGON_PLAST_HALF_DEPTH = DRAGON_PLAST_DEPTH / 2.0d;
    private static final float TRAJECTORY_WIDTH = 2.25f;
    private static final double SNOWBALL_RADIUS = 7.0d;
    private static final double SNOWBALL_SPEED = 1.5d;
    private static final double SNOWBALL_GRAVITY = 0.03d;
    private static final double SNOWBALL_DRAG = 0.99d;
    private static final int SNOWBALL_MAX_STEPS = 160;
    private static final int SNOWBALL_SUBSTEPS = 6;

    private final Setting.Bool[] items = {
            add(new Setting.Bool("Дезка", true)),
            add(new Setting.Bool("Явка", true)),
            add(new Setting.Bool("Огненный Заряд", true)),
            add(new Setting.Bool("Божья Аура", true)),
            add(new Setting.Bool("Трапка", true)),
            add(new Setting.Bool("Пласт", true)),
            add(new Setting.Bool("Снежок", true))
    };

    private final Setting.ColorPick dezkaColor = add(new Setting.ColorPick("Цвет Дезки", 0xFF005500));
    private final Setting.ColorPick yavkaColor = add(new Setting.ColorPick("Цвет Явки", 0xFF999999));
    private final Setting.ColorPick fireChargeColor = add(new Setting.ColorPick("Цвет Огненного Заряда", 0xFF550000));
    private final Setting.ColorPick godAuraColor = add(new Setting.ColorPick("Цвет Божьей Ауры", 0xFF009999));
    private final Setting.ColorPick trapkaColor = add(new Setting.ColorPick("Цвет Трапки", 0xFF8B4513));
    private final Setting.ColorPick plastColor = add(new Setting.ColorPick("Цвет Пласта", 0xFF333333));
    private final Setting.ColorPick snowballColor = add(new Setting.ColorPick("Цвет Снежка", 0xFFA0DCFF));
    private final Setting.Bool hitIndicator = add(new Setting.Bool("Показывать попадание", true));
    private final Setting.ColorPick hitColor = add(new Setting.ColorPick("Цвет попадания", 0xFF00FF88));
    private final Setting.Bool fillEnabled = add(new Setting.Bool("Заполнение", true));
    private final Setting.Bool dragonSkin = add(new Setting.Bool("Драконий скин", false));

    private int currentFillColor = withAlpha(0x005500, FILL_ALPHA);
    private int currentOutlineColor = withAlpha(0x005500, OUTLINE_ALPHA);
    private int targetFillColor = currentFillColor;
    private int targetOutlineColor = currentOutlineColor;
    private float transitionTimer = 0.0f;
    private boolean lastPlayersInRadius = false;
    private int activeTransitionItem = -1;
    private float td;

    private record SnowballPrediction(List<Vec3d> trajectory, Vec3d landingPos) {}

    public RadiusHelper() {
        super("RadiusHelper", "Показывает радиус/зону действия предметов.", Category.INFO, false);
        dezkaColor.visible = items[IDX_DEZKA]::get;
        yavkaColor.visible = items[IDX_YAVKA]::get;
        fireChargeColor.visible = items[IDX_FIRE_CHARGE]::get;
        godAuraColor.visible = items[IDX_GOD_AURA]::get;
        trapkaColor.visible = items[IDX_TRAPKA]::get;
        plastColor.visible = items[IDX_PLAST]::get;
        snowballColor.visible = items[IDX_SNOWBALL]::get;
        hitColor.visible = hitIndicator::get;
    }

    @Override
    public void onDisable() {
        activeTransitionItem = -1;
    }

    @Override
    public void onRender(DrawContext ctx) {
        if (mc.player == null || mc.world == null) return;
        td = mc.getRenderTickCounter().getTickProgress(false);
        if (!Projection.begin(td)) return;

        ClientPlayerEntity player = mc.player;
        ItemStack mainHand = player.getMainHandStack();
        ItemStack offHand = player.getOffHandStack();
        int activeItemIndex = resolveActiveItemIndex(mainHand, offHand);

        Vec3d centerPos = new Vec3d(player.getX(), player.getY() - 1.4, player.getZ());

        if (activeItemIndex == IDX_DEZKA) {
            renderRadiusPreset(ctx, player, centerPos, DEZKA_RADIUS, IDX_DEZKA, dezkaColor.get());
            return;
        }
        if (activeItemIndex == IDX_YAVKA) {
            renderRadiusPreset(ctx, player, centerPos, YAVKA_RADIUS, IDX_YAVKA, yavkaColor.get());
            return;
        }
        if (activeItemIndex == IDX_FIRE_CHARGE) {
            renderRadiusPreset(ctx, player, centerPos, 10.0, IDX_FIRE_CHARGE, fireChargeColor.get());
            return;
        }
        if (activeItemIndex == IDX_GOD_AURA) {
            renderRadiusPreset(ctx, player, centerPos, GOD_AURA_RADIUS, IDX_GOD_AURA, godAuraColor.get());
            return;
        }
        if (activeItemIndex == IDX_SNOWBALL) {
            renderSnowballPrediction(ctx, player, IDX_SNOWBALL, snowballColor.get());
            return;
        }
        if (activeItemIndex == IDX_TRAPKA) {
            Box cube = getTrapkaBox(player);
            int baseColor = trapkaColor.get();
            boolean playersInRadius = hasPlayersInBox(player, cube);
            boolean highlight = hitIndicator.get() && playersInRadius;
            int highlightColor = hitIndicator.get() ? hitColor.get() : baseColor;
            updateTransition(IDX_TRAPKA, highlight, baseColor, highlightColor);
            renderCubeOutline(ctx, cube, currentOutlineColor);
            return;
        }
        if (activeItemIndex == IDX_PLAST) {
            Box plane = getPlastBox(player);
            int baseColor = plastColor.get();
            boolean playersInRadius = hasPlayersInPlastBox(player, plane);
            boolean highlight = hitIndicator.get() && playersInRadius;
            int highlightColor = hitIndicator.get() ? hitColor.get() : baseColor;
            updateTransition(IDX_PLAST, highlight, baseColor, highlightColor);
            renderPlane(ctx, plane, currentFillColor, currentOutlineColor);
            return;
        }
        activeTransitionItem = -1;
    }

    private int resolveActiveItemIndex(ItemStack mainHand, ItemStack offHand) {
        int mainIndex = getEnabledItemIndex(mainHand);
        if (mainIndex != -1) return mainIndex;
        return getEnabledItemIndex(offHand);
    }

    private int getEnabledItemIndex(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;
        Item item = stack.getItem();
        if (item == Items.ENDER_EYE) return items[IDX_DEZKA].get() ? IDX_DEZKA : -1;
        if (item == Items.SUGAR) return items[IDX_YAVKA].get() ? IDX_YAVKA : -1;
        if (item == Items.FIRE_CHARGE) return items[IDX_FIRE_CHARGE].get() ? IDX_FIRE_CHARGE : -1;
        if (item == Items.PHANTOM_MEMBRANE) return items[IDX_GOD_AURA].get() ? IDX_GOD_AURA : -1;
        if (item == Items.NETHERITE_SCRAP) return items[IDX_TRAPKA].get() ? IDX_TRAPKA : -1;
        if (item == Items.DRIED_KELP) return items[IDX_PLAST].get() ? IDX_PLAST : -1;
        if (item == Items.SNOWBALL) return items[IDX_SNOWBALL].get() ? IDX_SNOWBALL : -1;
        return -1;
    }

    private void renderRadiusPreset(DrawContext ctx, ClientPlayerEntity player, Vec3d centerPos, double radius, int itemIndex, int baseColor) {
        if (activeTransitionItem != itemIndex) {
            activeTransitionItem = itemIndex;
            lastPlayersInRadius = false;
            transitionTimer = 0.0f;
            currentFillColor = withAlpha(baseColor, FILL_ALPHA);
            currentOutlineColor = withAlpha(baseColor, OUTLINE_ALPHA);
            targetFillColor = currentFillColor;
            targetOutlineColor = currentOutlineColor;
        }

        boolean playersInRadius = hasPlayersInRadius(player, centerPos, radius);
        boolean highlight = hitIndicator.get() && playersInRadius;
        int highlightColor = hitIndicator.get() ? hitColor.get() : baseColor;
        updateColors(highlight,
                withAlpha(baseColor, FILL_ALPHA), withAlpha(baseColor, OUTLINE_ALPHA),
                withAlpha(highlightColor, FILL_ALPHA), withAlpha(highlightColor, OUTLINE_ALPHA));
        renderRadiusCircle(ctx, player, radius, currentFillColor, currentOutlineColor);
    }

    private void renderSnowballPrediction(DrawContext ctx, ClientPlayerEntity player, int itemIndex, int baseColor) {
        SnowballPrediction prediction = predictSnowballPrediction(player);
        if (prediction == null || prediction.trajectory().size() < 2) {
            activeTransitionItem = -1;
            return;
        }

        if (activeTransitionItem != itemIndex) {
            activeTransitionItem = itemIndex;
            lastPlayersInRadius = false;
            transitionTimer = 0.0f;
            currentFillColor = withAlpha(baseColor, FILL_ALPHA);
            currentOutlineColor = withAlpha(baseColor, OUTLINE_ALPHA);
            targetFillColor = currentFillColor;
            targetOutlineColor = currentOutlineColor;
        }

        Vec3d landingCenter = prediction.landingPos().add(0.0, 0.03, 0.0);
        boolean playersInRadius = hasPlayersInRadius(player, landingCenter, SNOWBALL_RADIUS);
        boolean highlight = hitIndicator.get() && playersInRadius;
        int highlightColor = hitIndicator.get() ? hitColor.get() : baseColor;

        updateColors(highlight,
                withAlpha(baseColor, FILL_ALPHA), withAlpha(baseColor, OUTLINE_ALPHA),
                withAlpha(highlightColor, FILL_ALPHA), withAlpha(highlightColor, OUTLINE_ALPHA));

        renderTrajectory(ctx, prediction.trajectory(), currentOutlineColor);
        renderRadiusCircle(ctx, landingCenter, SNOWBALL_RADIUS, currentFillColor, currentOutlineColor);
    }

    private SnowballPrediction predictSnowballPrediction(ClientPlayerEntity player) {
        if (mc.world == null) return null;

        List<Vec3d> points = new ArrayList<>();
        Vec3d position = getInterpolatedEyePos(player);
        Vec3d velocity = player.getRotationVec(td).normalize().multiply(SNOWBALL_SPEED);
        points.add(position);

        Vec3d landing = null;
        outer:
        for (int i = 0; i < SNOWBALL_MAX_STEPS; i++) {
            for (int stepIndex = 0; stepIndex < SNOWBALL_SUBSTEPS; stepIndex++) {
                Vec3d prev = position;
                Vec3d step = velocity.multiply(1.0 / SNOWBALL_SUBSTEPS);
                position = position.add(step);

                HitResult hit = mc.world.raycast(new RaycastContext(prev, position,
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, player));
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockHitResult blockHit = (BlockHitResult) hit;
                    landing = blockHit.getPos();
                    points.add(landing);
                    break outer;
                }

                points.add(position);
                if (position.y < mc.world.getBottomY() - 8.0) {
                    landing = position;
                    break outer;
                }

                double drag = Math.pow(SNOWBALL_DRAG, 1.0 / SNOWBALL_SUBSTEPS);
                velocity = velocity.subtract(0.0, SNOWBALL_GRAVITY / SNOWBALL_SUBSTEPS, 0.0).multiply(drag);
            }
        }

        if (points.size() < 2) return null;
        if (landing == null) landing = points.get(points.size() - 1);
        return new SnowballPrediction(points, landing);
    }

    private void renderTrajectory(DrawContext ctx, List<Vec3d> points, int color) {
        for (int i = 1; i < points.size(); i++) {
            Overlay.thickLine3(ctx, points.get(i - 1), points.get(i), color, TRAJECTORY_WIDTH);
        }
    }

    private void updateColors(boolean playersInRadius, int baseFillColor, int baseOutlineColor, int lightFillColor, int lightOutlineColor) {
        if (playersInRadius != lastPlayersInRadius) {
            transitionTimer = 0.0f;
            lastPlayersInRadius = playersInRadius;
        }

        targetFillColor = playersInRadius ? lightFillColor : baseFillColor;
        targetOutlineColor = playersInRadius ? lightOutlineColor : baseOutlineColor;

        transitionTimer = Math.min(transitionTimer + (td / TRANSITION_DURATION), 1.0f);
        currentFillColor = lerpColor(currentFillColor, targetFillColor, transitionTimer);
        currentOutlineColor = lerpColor(currentOutlineColor, targetOutlineColor, transitionTimer);
    }

    private void updateTransition(int itemIndex, boolean highlight, int baseColor, int highlightColor) {
        if (activeTransitionItem != itemIndex) {
            activeTransitionItem = itemIndex;
            lastPlayersInRadius = false;
            transitionTimer = 0.0f;
            currentFillColor = withAlpha(baseColor, FILL_ALPHA);
            currentOutlineColor = withAlpha(baseColor, OUTLINE_ALPHA);
            targetFillColor = currentFillColor;
            targetOutlineColor = currentOutlineColor;
        }
        updateColors(highlight,
                withAlpha(baseColor, FILL_ALPHA), withAlpha(baseColor, OUTLINE_ALPHA),
                withAlpha(highlightColor, FILL_ALPHA), withAlpha(highlightColor, OUTLINE_ALPHA));
    }

    private int lerpColor(int startColor, int endColor, float t) {
        int startA = (startColor >> 24) & 0xFF, startR = (startColor >> 16) & 0xFF, startG = (startColor >> 8) & 0xFF, startB = startColor & 0xFF;
        int endA = (endColor >> 24) & 0xFF, endR = (endColor >> 16) & 0xFF, endG = (endColor >> 8) & 0xFF, endB = endColor & 0xFF;
        int a = (int) (startA + (endA - startA) * t);
        int r = (int) (startR + (endR - startR) * t);
        int g = (int) (startG + (endG - startG) * t);
        int b = (int) (startB + (endB - startB) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static Vec3d posOf(PlayerEntity e) {
        return new Vec3d(e.getX(), e.getY(), e.getZ());
    }

    private boolean hasPlayersInRadius(ClientPlayerEntity player, Vec3d centerPos, double radius) {
        double radiusSq = radius * radius;
        for (PlayerEntity entity : mc.world.getPlayers()) {
            if (shouldIgnoreHitHighlightTarget(player, entity)) continue;
            if (!canSeeTarget(player, entity)) continue;
            if (posOf(entity).squaredDistanceTo(centerPos) <= radiusSq) return true;
        }
        return false;
    }

    private boolean hasPlayersInBox(ClientPlayerEntity player, Box box) {
        for (PlayerEntity entity : mc.world.getPlayers()) {
            if (shouldIgnoreHitHighlightTarget(player, entity)) continue;
            if (!canSeeTarget(player, entity)) continue;
            if (entity.getBoundingBox().intersects(box)) return true;
        }
        return false;
    }

    private boolean hasPlayersInPlastBox(ClientPlayerEntity player, Box box) {
        return hasPlayersInBox(player, box);
    }

    private boolean canSeeTarget(ClientPlayerEntity player, PlayerEntity target) {
        if (mc.world == null) return false;

        Vec3d from = player.getEyePos();
        Box box = target.getBoundingBox();
        Vec3d[] checks = new Vec3d[]{
                target.getEyePos(),
                box.getCenter(),
                new Vec3d(box.minX, box.getCenter().y, box.minZ),
                new Vec3d(box.maxX, box.getCenter().y, box.maxZ)
        };

        for (Vec3d to : checks) {
            HitResult hit = mc.world.raycast(new RaycastContext(from, to,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private boolean shouldIgnoreHitHighlightTarget(ClientPlayerEntity player, PlayerEntity entity) {
        return entity == player || !entity.isAlive() || entity.isSpectator() || entity.isInvisible() || entity.isInvisibleTo(player);
    }

    private void renderRadiusCircle(DrawContext ctx, ClientPlayerEntity player, double radius, int fillColor, int outlineColor) {
        Vec3d interpolatedPos = player.getLerpedPos(td);
        double y = interpolatedPos.y + player.getHeight() - 1.4;
        Vec3d center = new Vec3d(interpolatedPos.x, y, interpolatedPos.z);
        renderRadiusCircle(ctx, center, radius, fillColor, outlineColor);
    }

    private void renderRadiusCircle(DrawContext ctx, Vec3d center, double radius, int fillColor, int outlineColor) {
        List<Vec3d> ring = new ArrayList<>();
        for (float angle = 0.0f; angle < 360.0f; angle += CIRCLE_STEP_DEGREES) {
            double radians = Math.toRadians(angle);
            ring.add(new Vec3d(center.x + Math.sin(radians) * radius, center.y, center.z - Math.cos(radians) * radius));
        }
        if (fillEnabled.get()) Overlay.fillPolygon3(ctx, ring, fillColor);
        for (int i = 0; i < ring.size(); i++) {
            Overlay.thickLine3(ctx, ring.get(i), ring.get((i + 1) % ring.size()), outlineColor, OUTLINE_WIDTH);
        }
    }

    private Box getTrapkaBox(ClientPlayerEntity player) {
        Vec3d position = player.getLerpedPos(td);
        double cubeX = Math.floor(position.x) + 0.5;
        double cubeY = Math.floor(position.y) + 0.5 + 1.625;
        double cubeZ = Math.floor(position.z) + 0.5;

        float halfSize = dragonSkin.get() ? (float) DRAGON_SKIN_HALF_SIZE : 2.0f;
        return new Box(cubeX - halfSize, cubeY - halfSize, cubeZ - halfSize, cubeX + halfSize, cubeY + halfSize, cubeZ + halfSize);
    }

    private void renderCubeOutline(DrawContext ctx, Box cube, int outlineColor) {
        boxOutline(ctx, cube, outlineColor);
    }

    private Box getPlastBox(ClientPlayerEntity player) {
        if (mc.world == null) {
            Vec3d p = new Vec3d(player.getX(), player.getY(), player.getZ());
            return new Box(p, p);
        }
        if (dragonSkin.get()) return getDragonPlastBox(player);

        float width = 4.0f, height = 4.0f, thickness = 1.5f;
        float halfWidth = width / 2.0f, halfHeight = height / 2.0f, halfThickness = thickness / 2.0f;

        Vec3d lookVec = player.getRotationVec(td);
        Vec3d eyePos = getInterpolatedEyePos(player);
        Direction normal = getDominantLookDirection(lookVec);
        double shift = halfThickness + PLAST_SURFACE_OFFSET;
        Vec3d center = eyePos.add(lookVec.multiply(4.0)).add(
                normal.getOffsetX() * shift, normal.getOffsetY() * shift, normal.getOffsetZ() * shift);

        Box plane = switch (normal.getAxis()) {
            case X -> new Box(center.x - halfThickness, center.y - halfHeight, center.z - halfWidth,
                    center.x + halfThickness, center.y + halfHeight, center.z + halfWidth);
            case Y -> new Box(center.x - halfWidth, center.y - halfThickness, center.z - halfHeight,
                    center.x + halfWidth, center.y + halfThickness, center.z + halfHeight);
            case Z -> new Box(center.x - halfWidth, center.y - halfHeight, center.z - halfThickness,
                    center.x + halfWidth, center.y + halfHeight, center.z + halfThickness);
        };
        return switch (normal.getAxis()) {
            case X -> new Box(plane.minX, plane.minY - PLAST_EXTRA_EXPAND, plane.minZ - PLAST_EXTRA_EXPAND,
                    plane.maxX, plane.maxY + PLAST_EXTRA_EXPAND, plane.maxZ + PLAST_EXTRA_EXPAND);
            case Y -> new Box(plane.minX - PLAST_EXTRA_EXPAND, plane.minY, plane.minZ - PLAST_EXTRA_EXPAND,
                    plane.maxX + PLAST_EXTRA_EXPAND, plane.maxY, plane.maxZ + PLAST_EXTRA_EXPAND);
            case Z -> new Box(plane.minX - PLAST_EXTRA_EXPAND, plane.minY - PLAST_EXTRA_EXPAND, plane.minZ,
                    plane.maxX + PLAST_EXTRA_EXPAND, plane.maxY + PLAST_EXTRA_EXPAND, plane.maxZ);
        };
    }

    private Box getDragonPlastBox(ClientPlayerEntity player) {
        Vec3d lookVec = player.getRotationVec(td);
        Vec3d eyePos = getInterpolatedEyePos(player);
        Direction normal = getDominantLookDirection(lookVec);
        double shift = DRAGON_PLAST_HALF_DEPTH + PLAST_SURFACE_OFFSET;
        Vec3d center = eyePos.add(lookVec.multiply(4.0)).add(
                normal.getOffsetX() * shift, normal.getOffsetY() * shift, normal.getOffsetZ() * shift);

        return switch (normal.getAxis()) {
            case X -> new Box(center.x - DRAGON_PLAST_HALF_DEPTH, center.y - DRAGON_SKIN_HALF_SIZE, center.z - DRAGON_SKIN_HALF_SIZE,
                    center.x + DRAGON_PLAST_HALF_DEPTH, center.y + DRAGON_SKIN_HALF_SIZE, center.z + DRAGON_SKIN_HALF_SIZE);
            case Y -> new Box(center.x - DRAGON_SKIN_HALF_SIZE, center.y - DRAGON_PLAST_HALF_DEPTH, center.z - DRAGON_SKIN_HALF_SIZE,
                    center.x + DRAGON_SKIN_HALF_SIZE, center.y + DRAGON_PLAST_HALF_DEPTH, center.z + DRAGON_SKIN_HALF_SIZE);
            case Z -> new Box(center.x - DRAGON_SKIN_HALF_SIZE, center.y - DRAGON_SKIN_HALF_SIZE, center.z - DRAGON_PLAST_HALF_DEPTH,
                    center.x + DRAGON_SKIN_HALF_SIZE, center.y + DRAGON_SKIN_HALF_SIZE, center.z + DRAGON_PLAST_HALF_DEPTH);
        };
    }

    private void renderPlane(DrawContext ctx, Box plane, int fillColor, int outlineColor) {
        if (fillEnabled.get()) drawFilledBox(ctx, plane, fillColor);
        boxOutline(ctx, plane, outlineColor);
    }

    private Direction getDominantLookDirection(Vec3d lookVec) {
        double ax = Math.abs(lookVec.x), ay = Math.abs(lookVec.y), az = Math.abs(lookVec.z);
        if (ay >= ax && ay >= az) return lookVec.y >= 0.0 ? Direction.UP : Direction.DOWN;
        if (ax >= az) return lookVec.x >= 0.0 ? Direction.EAST : Direction.WEST;
        return lookVec.z >= 0.0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void quad(DrawContext ctx, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        Overlay.fillPolygon3(ctx, List.of(a, b, c, d), color);
    }

    private void drawFilledBox(DrawContext ctx, Box box, int color) {
        quad(ctx, new Vec3d(box.minX, box.minY, box.minZ), new Vec3d(box.maxX, box.minY, box.minZ), new Vec3d(box.maxX, box.minY, box.maxZ), new Vec3d(box.minX, box.minY, box.maxZ), color);
        quad(ctx, new Vec3d(box.minX, box.minY, box.minZ), new Vec3d(box.minX, box.maxY, box.minZ), new Vec3d(box.maxX, box.maxY, box.minZ), new Vec3d(box.maxX, box.minY, box.minZ), color);
        quad(ctx, new Vec3d(box.maxX, box.minY, box.minZ), new Vec3d(box.maxX, box.maxY, box.minZ), new Vec3d(box.maxX, box.maxY, box.maxZ), new Vec3d(box.maxX, box.minY, box.maxZ), color);
        quad(ctx, new Vec3d(box.minX, box.minY, box.maxZ), new Vec3d(box.maxX, box.minY, box.maxZ), new Vec3d(box.maxX, box.maxY, box.maxZ), new Vec3d(box.minX, box.maxY, box.maxZ), color);
        quad(ctx, new Vec3d(box.minX, box.minY, box.minZ), new Vec3d(box.minX, box.minY, box.maxZ), new Vec3d(box.minX, box.maxY, box.maxZ), new Vec3d(box.minX, box.maxY, box.minZ), color);
        quad(ctx, new Vec3d(box.minX, box.maxY, box.minZ), new Vec3d(box.minX, box.maxY, box.maxZ), new Vec3d(box.maxX, box.maxY, box.maxZ), new Vec3d(box.maxX, box.maxY, box.minZ), color);
    }

    private void boxOutline(DrawContext ctx, Box b, int color) {
        Vec3d[] v = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            v[i] = new Vec3d((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
        }
        int[][] e = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : e) Overlay.thickLine3(ctx, v[ed[0]], v[ed[1]], color, OUTLINE_WIDTH);
    }

    private static int withAlpha(int rgb, int alpha) {
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    private Vec3d getInterpolatedEyePos(ClientPlayerEntity player) {
        Vec3d p = player.getLerpedPos(td);
        return p.add(0, player.getEyeHeight(player.getPose()), 0);
    }
}
