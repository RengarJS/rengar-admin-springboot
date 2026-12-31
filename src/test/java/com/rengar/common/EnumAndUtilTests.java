package com.rengar.common;

import com.rengar.common.constant.MenuTypeEnum;
import com.rengar.common.constant.StatusEnum;
import com.rengar.common.util.CaptchaImageUtil;
import com.rengar.common.util.PasswordUtil;
import com.rengar.common.util.RsaCryptoUtil;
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
        String hashed = PasswordUtil.hash("admin@2027");
        assertTrue(hashed.startsWith("$2b$"));
        assertTrue(PasswordUtil.verify("admin@2027", hashed));
        assertFalse(PasswordUtil.verify("wrongpass", hashed));
    }

    @Test
    void sliderCaptchaGeneratesValidBackgroundAndPuzzlePng() throws Exception {
        CaptchaImageUtil.SliderPuzzleResult result = CaptchaImageUtil.generateSliderPuzzle();
        assertTrue(result.backgroundImage().startsWith("data:image/png;base64,"));
        assertTrue(result.puzzleImage().startsWith("data:image/png;base64,"));
        assertEquals(CaptchaImageUtil.SLIDER_WIDTH, result.width());
        assertEquals(CaptchaImageUtil.SLIDER_HEIGHT, result.height());
        assertEquals(CaptchaImageUtil.PUZZLE_SIZE, result.puzzleSize());
        assertTrue(result.x() >= CaptchaImageUtil.SLIDER_MIN_X && result.x() <= CaptchaImageUtil.SLIDER_MAX_X);
        assertTrue(result.y() >= CaptchaImageUtil.SLIDER_MIN_Y && result.y() <= CaptchaImageUtil.SLIDER_MAX_Y);

        byte[] bgBytes = Base64.getDecoder().decode(result.backgroundImage().substring("data:image/png;base64,".length()));
        BufferedImage bgImage = ImageIO.read(new ByteArrayInputStream(bgBytes));
        assertNotNull(bgImage);
        assertEquals(CaptchaImageUtil.SLIDER_WIDTH, bgImage.getWidth());
        assertEquals(CaptchaImageUtil.SLIDER_HEIGHT, bgImage.getHeight());

        byte[] puzzleBytes = Base64.getDecoder().decode(result.puzzleImage().substring("data:image/png;base64,".length()));
        BufferedImage puzzleImage = ImageIO.read(new ByteArrayInputStream(puzzleBytes));
        assertNotNull(puzzleImage);
        assertEquals(CaptchaImageUtil.PUZZLE_SIZE, puzzleImage.getWidth());
        assertEquals(CaptchaImageUtil.PUZZLE_SIZE, puzzleImage.getHeight());
    }

    @Test
    void rsaOaepSha256EncryptAndDecryptRoundTrip() throws Exception {
        RsaCryptoUtil.PemKeyPair pair = RsaCryptoUtil.generateKeyPairPem();
        assertTrue(pair.publicKey().startsWith("-----BEGIN PUBLIC KEY-----"));
        assertTrue(pair.privateKey().startsWith("-----BEGIN PRIVATE KEY-----"));

        String secret = "Admin@2027!密码";
        String ct1 = RsaCryptoUtil.encrypt(secret, pair.publicKey());
        String ct2 = RsaCryptoUtil.encrypt(secret, pair.publicKey());
        assertNotEquals(ct1, ct2);

        var privateKey = RsaCryptoUtil.parsePrivateKey(pair.privateKey());
        assertEquals(secret, RsaCryptoUtil.decrypt(ct1, privateKey));
        assertEquals(secret, RsaCryptoUtil.decrypt(ct2, privateKey));
        assertThrows(Exception.class, () -> RsaCryptoUtil.decrypt("invalid-ciphertext", privateKey));
    }
}
