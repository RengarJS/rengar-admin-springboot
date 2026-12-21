package com.rengar.common;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.util.CaptchaImageUtil;
import com.rengar.common.util.PasswordUtil;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class EnumAndUtilTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void statusEnumSerializationAndDeserialization() {
        assertEquals("0", objectMapper.writeValueAsString(StatusEnum.DISABLED));
        assertEquals("1", objectMapper.writeValueAsString(StatusEnum.ENABLED));
        assertEquals("disabled", StatusEnum.DISABLED.getDbValue());
        assertEquals("enabled", StatusEnum.ENABLED.getDbValue());

        assertEquals(StatusEnum.DISABLED, objectMapper.readValue("0", StatusEnum.class));
        assertEquals(StatusEnum.ENABLED, objectMapper.readValue("1", StatusEnum.class));
        assertEquals(StatusEnum.DISABLED, objectMapper.readValue("\"disabled\"", StatusEnum.class));
        assertEquals(StatusEnum.ENABLED, objectMapper.readValue("\"enabled\"", StatusEnum.class));
        assertThrows(Exception.class, () -> objectMapper.readValue("2", StatusEnum.class));
    }

    @Test
    void menuTypeEnumSerializationAndDeserialization() {
        assertEquals("1", objectMapper.writeValueAsString(MenuTypeEnum.MENU));
        assertEquals("2", objectMapper.writeValueAsString(MenuTypeEnum.BUTTON));
        assertEquals("menu", MenuTypeEnum.MENU.getDbValue());
        assertEquals("button", MenuTypeEnum.BUTTON.getDbValue());

        assertEquals(MenuTypeEnum.MENU, objectMapper.readValue("1", MenuTypeEnum.class));
        assertEquals(MenuTypeEnum.BUTTON, objectMapper.readValue("2", MenuTypeEnum.class));
        assertEquals(MenuTypeEnum.MENU, objectMapper.readValue("\"menu\"", MenuTypeEnum.class));
        assertEquals(MenuTypeEnum.BUTTON, objectMapper.readValue("\"button\"", MenuTypeEnum.class));
        assertThrows(Exception.class, () -> objectMapper.readValue("3", MenuTypeEnum.class));
    }

    @Test
    void passwordHashAndVerify() {
        String hashed = PasswordUtil.hash("admin2025");
        assertTrue(hashed.startsWith("$2b$"));
        assertTrue(PasswordUtil.verify("admin2025", hashed));
        assertFalse(PasswordUtil.verify("wrongpass", hashed));
    }

    @Test
    void captchaImageGenerates160x60Png() throws Exception {
        String dataUrl = CaptchaImageUtil.generateBase64Png("AB12");
        assertTrue(dataUrl.startsWith("data:image/png;base64,"));
        byte[] bytes = Base64.getDecoder().decode(dataUrl.substring("data:image/png;base64,".length()));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
        assertEquals(160, image.getWidth());
        assertEquals(60, image.getHeight());
    }
}
