package com.rengar.common.util;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 图形验证码生成工具（160x60 PNG，输出 data:image/png;base64,...）
 */
public final class CaptchaImageUtil {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 60;
    private static final SecureRandom RANDOM = new SecureRandom();

    private CaptchaImageUtil() {
    }

    public static String generateBase64Png(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // 浅色随机背景
            g2d.setColor(new Color(240 + RANDOM.nextInt(15), 240 + RANDOM.nextInt(15), 240 + RANDOM.nextInt(15)));
            g2d.fillRect(0, 0, WIDTH, HEIGHT);

            // 干扰曲线/直线
            for (int i = 0; i < 6; i++) {
                g2d.setColor(randomColor(130, 210));
                g2d.setStroke(new BasicStroke(1.2f + RANDOM.nextFloat()));
                int x1 = RANDOM.nextInt(WIDTH);
                int y1 = RANDOM.nextInt(HEIGHT);
                int x2 = RANDOM.nextInt(WIDTH);
                int y2 = RANDOM.nextInt(HEIGHT);
                g2d.drawLine(x1, y1, x2, y2);
            }

            // 干扰噪点
            for (int i = 0; i < 80; i++) {
                g2d.setColor(randomColor(120, 220));
                int x = RANDOM.nextInt(WIDTH);
                int y = RANDOM.nextInt(HEIGHT);
                g2d.fillRect(x, y, 2, 2);
            }

            // 绘制字符
            int charCount = code.length();
            int charWidth = (WIDTH - 24) / Math.max(charCount, 1);
            for (int i = 0; i < charCount; i++) {
                char c = code.charAt(i);
                int fontSize = 30 + RANDOM.nextInt(8);
                int style = RANDOM.nextBoolean() ? Font.BOLD : (Font.BOLD | Font.ITALIC);
                g2d.setFont(new Font(Font.SANS_SERIF, style, fontSize));
                g2d.setColor(randomColor(25, 110));

                int x = 16 + i * charWidth + RANDOM.nextInt(6);
                int y = 40 + RANDOM.nextInt(10);
                double angle = (RANDOM.nextDouble() - 0.5) * 0.55;

                AffineTransform original = g2d.getTransform();
                g2d.rotate(angle, x, y);
                g2d.drawString(String.valueOf(c), x, y);
                g2d.setTransform(original);
            }
        } finally {
            g2d.dispose();
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());
            return "data:image/png;base64," + base64;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to render captcha image", ex);
        }
    }

    private static Color randomColor(int min, int max) {
        int bound = Math.max(1, max - min);
        return new Color(
                min + RANDOM.nextInt(bound),
                min + RANDOM.nextInt(bound),
                min + RANDOM.nextInt(bound)
        );
    }
}
