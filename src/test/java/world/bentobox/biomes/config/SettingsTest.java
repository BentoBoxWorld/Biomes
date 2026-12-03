package world.bentobox.biomes.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings.UpdateMode;

/**
 * Tests for {@link Settings}.
 */
class SettingsTest extends CommonTestSetup {

    private Settings settings;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        settings = new Settings();
    }

    @Test
    void testDefaultConstructor() {
        assertNotNull(settings);
    }

    @Test
    void testGetSetDefaultMode() {
        settings.setDefaultMode(UpdateMode.ISLAND);
        assertEquals(UpdateMode.ISLAND, settings.getDefaultMode());

        settings.setDefaultMode(UpdateMode.CHUNK);
        assertEquals(UpdateMode.CHUNK, settings.getDefaultMode());

        settings.setDefaultMode(UpdateMode.RANGE);
        assertEquals(UpdateMode.RANGE, settings.getDefaultMode());
    }

    @Test
    void testGetSetChangeOceanBiomes() {
        settings.setChangeOceanBiomes(true);
        assertTrue(settings.isChangeOceanBiomes());

        settings.setChangeOceanBiomes(false);
        assertFalse(settings.isChangeOceanBiomes());
    }

    @Test
    void testGetSetDefaultSize() {
        settings.setDefaultSize(100);
        assertEquals(100, settings.getDefaultSize());

        settings.setDefaultSize(500);
        assertEquals(500, settings.getDefaultSize());
    }

    @Test
    void testGetSetResetBiomes() {
        settings.setResetBiomes(true);
        assertTrue(settings.isResetBiomes());

        settings.setResetBiomes(false);
        assertFalse(settings.isResetBiomes());
    }

    @Test
    void testGetSetCoolDown() {
        settings.setCoolDown(60);
        assertEquals(60, settings.getCoolDown());

        settings.setCoolDown(300);
        assertEquals(300, settings.getCoolDown());
    }

    @Test
    void testGetSetDisabledGameModes() {
        Set<String> modes = new HashSet<>();
        modes.add("SkyBlock");
        modes.add("CaveBlock");

        settings.setDisabledGameModes(modes);
        assertEquals(modes, settings.getDisabledGameModes());
    }

    @Test
    void testGetDisabledGameModesDefault() {
        assertNotNull(settings.getDisabledGameModes());
    }

    @Test
    void testGetSetUseProtectionRange() {
        settings.setUseProtectionRange(true);
        assertTrue(settings.isUseProtectionRange());

        settings.setUseProtectionRange(false);
        assertFalse(settings.isUseProtectionRange());
    }

    @Test
    void testGetSetNotifyUnlockedBiomes() {
        settings.setNotifyUnlockedBiomes(true);
        assertTrue(settings.isNotifyUnlockedBiomes());

        settings.setNotifyUnlockedBiomes(false);
        assertFalse(settings.isNotifyUnlockedBiomes());
    }

    @Test
    void testGetSetPlayerCommand() {
        settings.setPlayerCommand("biome");
        assertEquals("biome", settings.getPlayerCommand());

        settings.setPlayerCommand("b");
        assertEquals("b", settings.getPlayerCommand());
    }

    @Test
    void testGetSetPlayerSetCommand() {
        settings.setPlayerSetCommand("set");
        assertEquals("set", settings.getPlayerSetCommand());

        settings.setPlayerSetCommand("change");
        assertEquals("change", settings.getPlayerSetCommand());
    }

    @Test
    void testGetSetPlayerBuyCommand() {
        settings.setPlayerBuyCommand("buy");
        assertEquals("buy", settings.getPlayerBuyCommand());

        settings.setPlayerBuyCommand("purchase");
        assertEquals("purchase", settings.getPlayerBuyCommand());
    }

    @Test
    void testGetSetPlayerInfoCommand() {
        settings.setPlayerInfoCommand("info");
        assertEquals("info", settings.getPlayerInfoCommand());

        settings.setPlayerInfoCommand("details");
        assertEquals("details", settings.getPlayerInfoCommand());
    }

    @Test
    void testGetSetAdminCommand() {
        settings.setAdminCommand("biomesadmin");
        assertEquals("biomesadmin", settings.getAdminCommand());

        settings.setAdminCommand("ba");
        assertEquals("ba", settings.getAdminCommand());
    }

    @Test
    void testGetSetConcurrentBiomeUpdates() {
        settings.setConcurrentBiomeUpdates(2);
        assertEquals(2, settings.getConcurrentBiomeUpdates());

        settings.setConcurrentBiomeUpdates(5);
        assertEquals(5, settings.getConcurrentBiomeUpdates());
    }

    @Test
    void testGetSetChangeTimeout() {
        settings.setChangeTimeout(30L);
        assertEquals(30L, settings.getChangeTimeout());

        settings.setChangeTimeout(60L);
        assertEquals(60L, settings.getChangeTimeout());
    }

    @Test
    void testGetSetUseBankAccount() {
        settings.setUseBankAccount(true);
        assertTrue(settings.isUseBankAccount());

        settings.setUseBankAccount(false);
        assertFalse(settings.isUseBankAccount());
    }

    @Test
    void testGetSetUseChunkRefresh() {
        settings.setUseChunkRefresh(true);
        assertTrue(settings.isUseChunkRefresh());

        settings.setUseChunkRefresh(false);
        assertFalse(settings.isUseChunkRefresh());
    }

    @Test
    void testGetSetUseSingleMenu() {
        settings.setUseSingleMenu(true);
        assertTrue(settings.isUseSingleMenu());

        settings.setUseSingleMenu(false);
        assertFalse(settings.isUseSingleMenu());
    }

    @Test
    void testUpdateModeGetMode() {
        assertEquals(UpdateMode.ISLAND, UpdateMode.getMode("ISLAND"));
        assertEquals(UpdateMode.CHUNK, UpdateMode.getMode("CHUNK"));
        assertEquals(UpdateMode.RANGE, UpdateMode.getMode("RANGE"));
    }

    @Test
    void testUpdateModeGetModeInvalid() {
        assertNull(UpdateMode.getMode("INVALID"));
    }

    @Test
    void testUpdateModeGetModeNull() {
        assertNull(UpdateMode.getMode(null));
    }

    @Test
    void testUpdateModeValues() {
        UpdateMode[] modes = UpdateMode.values();
        assertEquals(3, modes.length);
    }

    @Test
    void testUpdateModeIsland() {
        assertEquals("ISLAND", UpdateMode.ISLAND.name());
    }

    @Test
    void testUpdateModeChunk() {
        assertEquals("CHUNK", UpdateMode.CHUNK.name());
    }

    @Test
    void testUpdateModeRange() {
        assertEquals("RANGE", UpdateMode.RANGE.name());
    }

    @Test
    void testMultipleSettingsCalls() {
        settings.setDefaultMode(UpdateMode.ISLAND);
        settings.setCoolDown(60);
        settings.setChangeOceanBiomes(true);
        settings.setDefaultSize(200);

        assertEquals(UpdateMode.ISLAND, settings.getDefaultMode());
        assertEquals(60, settings.getCoolDown());
        assertTrue(settings.isChangeOceanBiomes());
        assertEquals(200, settings.getDefaultSize());
    }

    @Test
    void testBooleanPropertiesToggling() {
        // Test toggling various boolean properties
        settings.setChangeOceanBiomes(false);
        assertFalse(settings.isChangeOceanBiomes());
        settings.setChangeOceanBiomes(true);
        assertTrue(settings.isChangeOceanBiomes());

        settings.setResetBiomes(true);
        assertTrue(settings.isResetBiomes());
        settings.setResetBiomes(false);
        assertFalse(settings.isResetBiomes());
    }

    @Test
    void testLargeNumberValues() {
        settings.setCoolDown(99999);
        assertEquals(99999, settings.getCoolDown());

        settings.setDefaultSize(100000);
        assertEquals(100000, settings.getDefaultSize());

        settings.setChangeTimeout(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, settings.getChangeTimeout());
    }

    @Test
    void testZeroValues() {
        settings.setCoolDown(0);
        assertEquals(0, settings.getCoolDown());

        settings.setDefaultSize(0);
        assertEquals(0, settings.getDefaultSize());

        settings.setConcurrentBiomeUpdates(0);
        assertEquals(0, settings.getConcurrentBiomeUpdates());
    }

    @Test
    void testNegativeValues() {
        settings.setCoolDown(-1);
        assertEquals(-1, settings.getCoolDown());

        settings.setChangeTimeout(-1L);
        assertEquals(-1L, settings.getChangeTimeout());
    }

    @Test
    void testCommandSettingsEmpty() {
        settings.setPlayerCommand("");
        assertEquals("", settings.getPlayerCommand());

        settings.setAdminCommand("");
        assertEquals("", settings.getAdminCommand());
    }

    @Test
    void testDisabledGameModesEmpty() {
        settings.setDisabledGameModes(new HashSet<>());
        assertTrue(settings.getDisabledGameModes().isEmpty());
    }

    @Test
    void testDisabledGameModesMultiple() {
        Set<String> modes = new HashSet<>();
        modes.add("Mode1");
        modes.add("Mode2");
        modes.add("Mode3");

        settings.setDisabledGameModes(modes);
        assertEquals(3, settings.getDisabledGameModes().size());
        assertTrue(settings.getDisabledGameModes().contains("Mode1"));
    }
}
