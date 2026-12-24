package com.rengar.common.util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 滑块拼图验证码生成工具（320x160 RGB PNG 背景 + 56x56 RGBA PNG 拼图块，SDF 抗锯齿算法与 NestJS / FastAPI 1:1 一致）
 */
public final class CaptchaImageUtil {

    public static final int SLIDER_WIDTH = 320;
    public static final int SLIDER_HEIGHT = 160;
    public static final int PUZZLE_SIZE = 56;
    public static final int SLIDER_MIN_X = 80;
    public static final int SLIDER_MAX_X = SLIDER_WIDTH - PUZZLE_SIZE - 16; // 248
    public static final int SLIDER_MIN_Y = 16;
    public static final int SLIDER_MAX_Y = SLIDER_HEIGHT - PUZZLE_SIZE - 16; // 88
    public static final int DECOY_COUNT = 2;

    private static final SecureRandom RANDOM = new SecureRandom();

    public record SliderPuzzleResult(
            String backgroundImage,
            String puzzleImage,
            int width,
            int height,
            int puzzleSize,
            int x,
            int y
    ) {
    }

    private record Rgb(int r, int g, int b) {
    }

    private record Theme(
            Rgb topLeft,
            Rgb topRight,
            Rgb bottomLeft,
            Rgb bottomRight,
            Rgb accent1,
            Rgb accent2,
            Rgb accent3,
            Rgb mountain1,
            Rgb mountain2,
            Rgb mountain3
    ) {
    }

    private record JigsawTabs(int top, int right, int bottom, int left) {
    }

    private record CircleDecor(int x, int y, int r, boolean ring, Rgb color, double alpha) {
    }

    private record StripeDecor(double cosA, double sinA, double offset, double width, Rgb color, double alpha) {
    }

    private static final Theme[] THEMES = new Theme[]{
            // 0: Aurora Indigo & Teal
            new Theme(
                    new Rgb(22, 38, 86), new Rgb(62, 46, 132),
                    new Rgb(19, 118, 146), new Rgb(94, 64, 162),
                    new Rgb(72, 229, 204), new Rgb(164, 118, 255), new Rgb(255, 186, 120),
                    new Rgb(26, 64, 108), new Rgb(18, 46, 84), new Rgb(13, 32, 62)
            ),
            // 1: Sunset Coral & Amber
            new Theme(
                    new Rgb(58, 38, 96), new Rgb(184, 76, 108),
                    new Rgb(244, 146, 96), new Rgb(250, 196, 114),
                    new Rgb(255, 230, 158), new Rgb(255, 128, 148), new Rgb(142, 98, 204),
                    new Rgb(132, 62, 98), new Rgb(88, 42, 84), new Rgb(52, 28, 66)
            ),
            // 2: Emerald Forest & Mint
            new Theme(
                    new Rgb(16, 82, 92), new Rgb(34, 148, 132),
                    new Rgb(72, 192, 152), new Rgb(154, 222, 168),
                    new Rgb(212, 250, 188), new Rgb(66, 216, 206), new Rgb(248, 212, 124),
                    new Rgb(24, 112, 104), new Rgb(16, 84, 82), new Rgb(11, 58, 62)
            ),
            // 3: Ocean Sky & Cobalt
            new Theme(
                    new Rgb(26, 104, 196), new Rgb(58, 172, 228),
                    new Rgb(126, 214, 242), new Rgb(64, 132, 218),
                    new Rgb(255, 246, 206), new Rgb(116, 236, 255), new Rgb(255, 174, 142),
                    new Rgb(34, 98, 162), new Rgb(24, 72, 132), new Rgb(16, 50, 98)
            ),
            // 4: Prism Violet & Rose
            new Theme(
                    new Rgb(74, 44, 146), new Rgb(194, 72, 146),
                    new Rgb(58, 128, 214), new Rgb(244, 156, 126),
                    new Rgb(255, 214, 156), new Rgb(134, 224, 255), new Rgb(255, 132, 192),
                    new Rgb(84, 52, 128), new Rgb(56, 38, 102), new Rgb(36, 26, 74)
            )
    };

    private CaptchaImageUtil() {
    }

    public static SliderPuzzleResult generateSliderPuzzle() {
        return generateSliderPuzzle(null);
    }

    public static SliderPuzzleResult generateSliderPuzzle(BufferedImage customBackground) {
        int width = customBackground != null ? customBackground.getWidth() : SLIDER_WIDTH;
        int height = customBackground != null ? customBackground.getHeight() : SLIDER_HEIGHT;
        int puzzleSize = PUZZLE_SIZE;

        int[] baseRgb = customBackground != null
                ? extractRgb(customBackground)
                : generateProceduralBackground(width, height);
        int[] bgRgb = baseRgb.clone();

        int maxX = Math.max(SLIDER_MIN_X, width - puzzleSize - 16);
        int maxY = Math.max(SLIDER_MIN_Y, height - puzzleSize - 16);
        int targetX = randInt(SLIDER_MIN_X, maxX);
        int targetY = randInt(SLIDER_MIN_Y, maxY);
        JigsawTabs tabs = randomTabs();
        double half = puzzleSize / 2.0;

        BufferedImage puzzleImg = new BufferedImage(puzzleSize, puzzleSize, BufferedImage.TYPE_INT_ARGB);

        // 1. Carve real target slot + 2 decoy slots with distinct jigsaw silhouettes
        carveRecessedSlot(bgRgb, width, puzzleSize, targetX, targetY, tabs);
        for (int[] decoy : pickDecoyPositions(width, height, puzzleSize, targetX, targetY, DECOY_COUNT)) {
            carveRecessedSlot(bgRgb, width, puzzleSize, decoy[0], decoy[1], randomDistinctTabs(tabs));
        }

        // 2. Render jigsaw puzzle tile (ARGB with white bevel stroke + drop shadow)
        for (int ly = 0; ly < puzzleSize; ly++) {
            int by = targetY + ly;
            double dy = ly - half;
            for (int lx = 0; lx < puzzleSize; lx++) {
                int bx = targetX + lx;
                double dx = lx - half;

                double d = jigsawSdf(dx, dy, tabs);
                double coverage = clamp(0.5 - d, 0.0, 1.0);
                int srcIdx = (by * width + bx) * 3;
                int sr = baseRgb[srcIdx];
                int sg = baseRgb[srcIdx + 1];
                int sb = baseRgb[srcIdx + 2];

                double dShadow = jigsawSdf(dx - 1.2, dy - 1.8, tabs);
                double shadowAlpha = 0.0;
                if (dShadow > -0.5 && dShadow < 3.6) {
                    double sNorm = clamp(1.0 - Math.max(dShadow, 0.0) / 3.6, 0.0, 1.0);
                    shadowAlpha = sNorm * sNorm * 0.46;
                }

                int argb = 0;
                if (coverage > 0.0) {
                    int pr = (int) clamp(Math.round(sr * 1.07 + 8), 0, 255);
                    int pg = (int) clamp(Math.round(sg * 1.07 + 8), 0, 255);
                    int pb = (int) clamp(Math.round(sb * 1.07 + 8), 0, 255);

                    if (d > -2.0) {
                        double strokeStrength = smoothstep(-2.0, -0.3, d);
                        double lightBias = (dx + dy < 0.0) ? 0.92 : 0.72;
                        double strokeAlpha = strokeStrength * lightBias;
                        pr = (int) Math.round(lerp(pr, 255.0, strokeAlpha));
                        pg = (int) Math.round(lerp(pg, 255.0, strokeAlpha));
                        pb = (int) Math.round(lerp(pb, 255.0, strokeAlpha));
                    }

                    double outAlpha = coverage + shadowAlpha * (1.0 - coverage);
                    if (outAlpha > 0.0) {
                        double invCov = 1.0 - coverage;
                        int outR = (int) Math.round((pr * coverage + 10.0 * shadowAlpha * invCov) / outAlpha);
                        int outG = (int) Math.round((pg * coverage + 16.0 * shadowAlpha * invCov) / outAlpha);
                        int outB = (int) Math.round((pb * coverage + 30.0 * shadowAlpha * invCov) / outAlpha);
                        int outA = (int) Math.round(clamp(outAlpha, 0.0, 1.0) * 255.0);
                        argb = (outA << 24) | (outR << 16) | (outG << 8) | outB;
                    }
                } else if (shadowAlpha > 0.0) {
                    int outA = (int) Math.round(shadowAlpha * 255.0);
                    argb = (outA << 24) | (10 << 16) | (16 << 8) | 30;
                }
                puzzleImg.setRGB(lx, ly, argb);
            }
        }

        BufferedImage bgImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int idx = (y * width + x) * 3;
                int rgb = (bgRgb[idx] << 16) | (bgRgb[idx + 1] << 8) | bgRgb[idx + 2];
                bgImg.setRGB(x, y, rgb);
            }
        }

        return new SliderPuzzleResult(
                encodeBase64Png(bgImg),
                encodeBase64Png(puzzleImg),
                width,
                height,
                puzzleSize,
                targetX,
                targetY
        );
    }

    private static int[] extractRgb(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] out = new int[w * h * 3];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int idx = (y * w + x) * 3;
                out[idx] = (rgb >> 16) & 0xff;
                out[idx + 1] = (rgb >> 8) & 0xff;
                out[idx + 2] = rgb & 0xff;
            }
        }
        return out;
    }

    private static int[] generateProceduralBackground(int width, int height) {
        int[] pixels = new int[width * height * 3];
        Theme theme = THEMES[RANDOM.nextInt(THEMES.length)];

        double phase1 = RANDOM.nextInt(628) / 100.0;
        double phase2 = RANDOM.nextInt(628) / 100.0;
        double phase3 = RANDOM.nextInt(628) / 100.0;
        double ribbonAmp = 14 + RANDOM.nextInt(14);
        double ribbonY = 32 + RANDOM.nextInt(44);
        int sunX = 48 + RANDOM.nextInt(width - 96);
        int sunY = 24 + RANDOM.nextInt(56);
        int sunRadius = 18 + RANDOM.nextInt(14);

        CircleDecor[] circles = new CircleDecor[7];
        for (int i = 0; i < circles.length; i++) {
            Rgb color = (i % 3 == 0) ? theme.accent1() : (i % 3 == 1 ? theme.accent2() : theme.accent3());
            circles[i] = new CircleDecor(
                    randInt(16, width - 16),
                    randInt(14, height - 14),
                    14 + RANDOM.nextInt(28),
                    i % 2 == 0,
                    color,
                    0.14 + RANDOM.nextInt(14) / 100.0
            );
        }

        StripeDecor[] stripes = new StripeDecor[4];
        for (int i = 0; i < stripes.length; i++) {
            double angle = Math.toRadians(15 + RANDOM.nextInt(60));
            Rgb color = (i % 2 == 0) ? theme.accent1() : theme.accent2();
            stripes[i] = new StripeDecor(
                    Math.cos(angle),
                    Math.sin(angle),
                    -80 + i * 75 + randInt(-20, 20),
                    10 + RANDOM.nextInt(14),
                    color,
                    0.08 + RANDOM.nextInt(8) / 100.0
            );
        }

        for (int y = 0; y < height; y++) {
            double ty = (double) y / (height - 1);
            for (int x = 0; x < width; x++) {
                double tx = (double) x / (width - 1);

                double topR = lerp(theme.topLeft().r(), theme.topRight().r(), tx);
                double topG = lerp(theme.topLeft().g(), theme.topRight().g(), tx);
                double topB = lerp(theme.topLeft().b(), theme.topRight().b(), tx);

                double botR = lerp(theme.bottomLeft().r(), theme.bottomRight().r(), tx);
                double botG = lerp(theme.bottomLeft().g(), theme.bottomRight().g(), tx);
                double botB = lerp(theme.bottomLeft().b(), theme.bottomRight().b(), tx);

                int idx = (y * width + x) * 3;
                pixels[idx] = (int) Math.round(lerp(topR, botR, ty));
                pixels[idx + 1] = (int) Math.round(lerp(topG, botG, ty));
                pixels[idx + 2] = (int) Math.round(lerp(topB, botB, ty));

                // Aurora ribbon
                double waveCenter = ribbonY
                        + Math.sin(tx * Math.PI * 2.4 + phase1) * ribbonAmp
                        + Math.cos(tx * Math.PI * 4.2 + phase2) * 5.0;
                double waveDist = Math.abs(y - waveCenter);
                if (waveDist < 26.0) {
                    double wAlpha = (1.0 - smoothstep(0.0, 26.0, waveDist)) * 0.34;
                    blendOverRgb(pixels, idx, theme.accent1().r(), theme.accent1().g(), theme.accent1().b(), wAlpha);
                }

                // Sun & halo
                double sunDist = Math.hypot(x - sunX, y - sunY);
                if (sunDist < sunRadius * 2.8) {
                    double halo = (1.0 - smoothstep(sunRadius * 0.7, sunRadius * 2.8, sunDist)) * 0.35;
                    blendOverRgb(pixels, idx, theme.accent1().r(), theme.accent1().g(), theme.accent1().b(), halo);
                    if (sunDist < sunRadius + 1.0) {
                        double core = (1.0 - smoothstep(sunRadius - 1.0, sunRadius + 1.0, sunDist)) * 0.82;
                        blendOverRgb(pixels, idx, 255, 250, 232, core);
                    }
                }

                // Translucent diagonal bands
                for (StripeDecor s : stripes) {
                    double dist = Math.abs(x * s.cosA() + y * s.sinA() - s.offset());
                    if (dist < s.width()) {
                        double a = (1.0 - smoothstep(s.width() - 1.5, s.width(), dist)) * s.alpha();
                        blendOverRgb(pixels, idx, s.color().r(), s.color().g(), s.color().b(), a);
                    }
                }

                // Layered parallax hills
                double h1 = height * 0.62
                        + Math.sin(tx * Math.PI * 2.1 + phase1) * 16.0
                        + Math.cos(tx * Math.PI * 5.0 + phase2) * 6.0;
                double h2 = height * 0.74
                        + Math.sin(tx * Math.PI * 2.8 + phase2 + 1.2) * 13.0
                        + Math.cos(tx * Math.PI * 6.2 + phase3) * 4.0;
                double h3 = height * 0.85
                        + Math.sin(tx * Math.PI * 3.5 + phase3) * 9.0
                        + Math.cos(tx * Math.PI * 7.5 + phase1) * 3.0;

                if (y >= h1 - 1.0) {
                    double cov = smoothstep(h1 - 1.0, h1 + 1.0, y);
                    blendOverRgb(pixels, idx, theme.mountain1().r(), theme.mountain1().g(), theme.mountain1().b(), cov * 0.86);
                }
                if (y >= h2 - 1.0) {
                    double cov = smoothstep(h2 - 1.0, h2 + 1.0, y);
                    blendOverRgb(pixels, idx, theme.mountain2().r(), theme.mountain2().g(), theme.mountain2().b(), cov * 0.92);
                }
                if (y >= h3 - 1.0) {
                    double cov = smoothstep(h3 - 1.0, h3 + 1.0, y);
                    blendOverRgb(pixels, idx, theme.mountain3().r(), theme.mountain3().g(), theme.mountain3().b(), cov * 0.96);
                }
            }
        }

        // Bokeh circles & rings
        for (CircleDecor c : circles) {
            int minX = Math.max(0, c.x() - c.r() - 2);
            int maxX = Math.min(width - 1, c.x() + c.r() + 2);
            int minY = Math.max(0, c.y() - c.r() - 2);
            int maxY = Math.min(height - 1, c.y() + c.r() + 2);
            for (int y = minY; y <= maxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    double dist = Math.hypot(x - c.x(), y - c.y());
                    double alpha = 0.0;
                    if (c.ring()) {
                        double ringDist = Math.abs(dist - c.r());
                        if (ringDist < 2.2) {
                            alpha = (1.0 - smoothstep(0.6, 2.2, ringDist)) * (c.alpha() * 1.45);
                        }
                    } else if (dist < c.r() + 1.0) {
                        alpha = (1.0 - smoothstep(c.r() - 1.5, c.r() + 1.0, dist)) * c.alpha();
                    }
                    if (alpha > 0.0) {
                        int idx = (y * width + x) * 3;
                        blendOverRgb(pixels, idx, c.color().r(), c.color().g(), c.color().b(), alpha);
                    }
                }
            }
        }

        // Starlight sparkles
        for (int i = 0; i < 28; i++) {
            int sx = randInt(8, width - 8);
            int sy = randInt(8, (int) (height * 0.7));
            int sr = (i % 3 == 0) ? 2 : 1;
            for (int dy = -sr; dy <= sr; dy++) {
                for (int dx = -sr; dx <= sr; dx++) {
                    double dist = Math.hypot(dx, dy);
                    if (dist <= sr + 0.5) {
                        int idx = ((sy + dy) * width + (sx + dx)) * 3;
                        double a = (1.0 - dist / (sr + 0.8)) * 0.65;
                        blendOverRgb(pixels, idx, 255, 255, 255, a);
                    }
                }
            }
        }

        return pixels;
    }

    private static JigsawTabs randomTabs() {
        int top = RANDOM.nextBoolean() ? 1 : -1;
        int right = RANDOM.nextBoolean() ? 1 : -1;
        int[] pool = new int[]{0, 0, 1, -1};
        int bottom = pool[RANDOM.nextInt(pool.length)];
        int left = pool[RANDOM.nextInt(pool.length)];
        if (top == right && bottom != -top && left != -top) {
            right = -right;
        }
        return new JigsawTabs(top, right, bottom, left);
    }

    private static JigsawTabs randomDistinctTabs(JigsawTabs exclude) {
        for (int i = 0; i < 20; i++) {
            JigsawTabs candidate = randomTabs();
            if (!candidate.equals(exclude)) {
                return candidate;
            }
        }
        return new JigsawTabs(-exclude.top(), -exclude.right(), exclude.bottom(), exclude.left());
    }

    private static List<int[]> pickDecoyPositions(
            int width, int height, int puzzleSize, int targetX, int targetY, int count
    ) {
        int minX = 16;
        int maxX = Math.max(minX, width - puzzleSize - 16);
        int minY = SLIDER_MIN_Y;
        int maxY = Math.max(minY, height - puzzleSize - 16);
        double minCenterDist = puzzleSize + 6.0;

        List<int[]> occupied = new ArrayList<>();
        occupied.add(new int[]{targetX, targetY});
        List<int[]> decoys = new ArrayList<>();

        for (int idx = 0; idx < count; idx++) {
            int[] placed = null;
            if (idx == 0) {
                int bandMinY = Math.max(minY, targetY - 14);
                int bandMaxY = Math.min(maxY, targetY + 14);
                for (int attempt = 0; attempt < 40; attempt++) {
                    int cx = randInt(minX, maxX);
                    int cy = randInt(bandMinY, bandMaxY);
                    if (isPositionFree(occupied, cx, cy, minCenterDist)) {
                        placed = new int[]{cx, cy};
                        break;
                    }
                }
            }
            if (placed == null) {
                for (int attempt = 0; attempt < 80; attempt++) {
                    int cx = randInt(minX, maxX);
                    int cy = randInt(minY, maxY);
                    if (isPositionFree(occupied, cx, cy, minCenterDist)) {
                        placed = new int[]{cx, cy};
                        break;
                    }
                }
            }
            if (placed != null) {
                occupied.add(placed);
                decoys.add(placed);
            }
        }
        return decoys;
    }

    private static boolean isPositionFree(List<int[]> occupied, int cx, int cy, double minDist) {
        for (int[] o : occupied) {
            if (Math.hypot(cx - o[0], cy - o[1]) < minDist) {
                return false;
            }
        }
        return true;
    }

    private static void carveRecessedSlot(
            int[] bgRgb, int width, int puzzleSize, int slotX, int slotY, JigsawTabs tabs
    ) {
        double half = puzzleSize / 2.0;
        for (int ly = 0; ly < puzzleSize; ly++) {
            int by = slotY + ly;
            double dy = ly - half;
            for (int lx = 0; lx < puzzleSize; lx++) {
                int bx = slotX + lx;
                double dx = lx - half;
                double d = jigsawSdf(dx, dy, tabs);
                double coverage = clamp(0.5 - d, 0.0, 1.0);
                if (coverage <= 0.0) {
                    continue;
                }
                int srcIdx = (by * width + bx) * 3;
                double dInnerShadow = jigsawSdf(dx - 2.0, dy - 2.0, tabs);
                double innerShadow = (d < 0.0 && dInnerShadow > -0.5)
                        ? clamp((dInnerShadow + 0.5) / 2.2, 0.0, 1.0) * 0.45
                        : 0.0;

                double slotDarken = 0.56 + innerShadow * 0.34;
                blendOverRgb(bgRgb, srcIdx, 12, 18, 32, coverage * slotDarken);

                double borderBand = 1.0 - smoothstep(0.0, 1.35, Math.abs(d + 0.35));
                if (borderBand > 0.0) {
                    blendOverRgb(bgRgb, srcIdx, 255, 255, 255, borderBand * 0.55);
                }
            }
        }
    }

    private static double jigsawSdf(double dx, double dy, JigsawTabs tabs) {
        double bodyHalf = 16.0;
        double cornerRadius = 3.2;
        double tabRadius = 6.0;
        double tabCenterOffset = 1.6;
        double smoothK = 1.8;

        double bx = Math.abs(dx) - (bodyHalf - cornerRadius);
        double by = Math.abs(dy) - (bodyHalf - cornerRadius);
        double d = Math.hypot(Math.max(bx, 0.0), Math.max(by, 0.0))
                + Math.min(Math.max(bx, by), 0.0)
                - cornerRadius;

        d = applyTab(d, dx, dy, 0.0, -(bodyHalf + tabs.top() * tabCenterOffset), tabs.top(), tabRadius, smoothK);
        d = applyTab(d, dx, dy, bodyHalf + tabs.right() * tabCenterOffset, 0.0, tabs.right(), tabRadius, smoothK);
        d = applyTab(d, dx, dy, 0.0, bodyHalf + tabs.bottom() * tabCenterOffset, tabs.bottom(), tabRadius, smoothK);
        d = applyTab(d, dx, dy, -(bodyHalf + tabs.left() * tabCenterOffset), 0.0, tabs.left(), tabRadius, smoothK);
        return d;
    }

    private static double applyTab(
            double d, double dx, double dy, double cx, double cy, int sign, double tabRadius, double smoothK
    ) {
        if (sign == 0) {
            return d;
        }
        double cd = Math.hypot(dx - cx, dy - cy) - tabRadius;
        return sign == 1 ? smin(d, cd, smoothK) : -smin(-d, cd, smoothK);
    }

    private static double smin(double a, double b, double k) {
        double h = Math.max(k - Math.abs(a - b), 0.0) / k;
        return Math.min(a, b) - h * h * k * 0.25;
    }

    private static void blendOverRgb(int[] buf, int idx, int r, int g, int b, double alpha) {
        double a = clamp(alpha, 0.0, 1.0);
        if (a <= 0.0) {
            return;
        }
        double inv = 1.0 - a;
        buf[idx] = (int) Math.round(buf[idx] * inv + r * a);
        buf[idx + 1] = (int) Math.round(buf[idx + 1] * inv + g * a);
        buf[idx + 2] = (int) Math.round(buf[idx + 2] * inv + b * a);
    }

    private static double clamp(double v, double min, double max) {
        return v < min ? min : Math.min(v, max);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static int randInt(int minInclusive, int maxInclusive) {
        return minInclusive + RANDOM.nextInt(maxInclusive - minInclusive + 1);
    }

    private static String encodeBase64Png(BufferedImage image) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to render slider captcha image", ex);
        }
    }
}
