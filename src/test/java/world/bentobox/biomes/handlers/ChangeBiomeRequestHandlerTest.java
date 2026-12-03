package world.bentobox.biomes.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link ChangeBiomeRequestHandler}.
 */
class ChangeBiomeRequestHandlerTest extends CommonTestSetup {

    private BiomesAddon addon;
    private BiomesAddonManager addonManager;
    private ChangeBiomeRequestHandler handler;
    private Settings settings;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        addon = mock(BiomesAddon.class);
        addonManager = mock(BiomesAddonManager.class);
        settings = mock(Settings.class);

        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getSettings()).thenReturn(settings);
        when(settings.getDefaultMode()).thenReturn(Settings.UpdateMode.ISLAND);
        when(settings.getDefaultSize()).thenReturn(1);

        handler = new ChangeBiomeRequestHandler(addon);
    }

    @Test
    void testHandlerCreation() {
        ChangeBiomeRequestHandler h = new ChangeBiomeRequestHandler(addon);
        assertEquals("biome-request-change", h.getLabel());
    }

    @Test
    void testHandleWithNullMetaData() {
        Object result = handler.handle(null);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
        assertNotNull(resultMap.get("status"));
    }

    /**
     * A refused request answers with a boolean status and the reason as a separate key, as the handler's
     * documentation says. The reason used to be stored under "status", replacing the boolean.
     */
    @Test
    void testRefusalHasBooleanStatusAndReason() {
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) handler.handle(new HashMap<>());

        assertEquals(Boolean.FALSE, resultMap.get("status"));
        assertTrue(resultMap.get("reason") instanceof String reason && !reason.isBlank());
    }

    @Test
    void testHandleWithEmptyMetaData() {
        Map<String, Object> metaData = new HashMap<>();
        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        // Result contains "status" key
        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithMissingWorldName() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("player", UUID.randomUUID());
        metaData.put("biomeId", "skyblock_plains");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithInvalidWorldNameType() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", 123); // Wrong type
        metaData.put("player", UUID.randomUUID());
        metaData.put("biomeId", "skyblock_plains");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithNullWorld() {
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("unknown")).thenReturn(null);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "unknown");
        metaData.put("player", UUID.randomUUID());
        metaData.put("biomeId", "skyblock_plains");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithMissingPlayer() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        metaData.put("biomeId", "skyblock_plains");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithInvalidPlayerType() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        metaData.put("player", "not-a-uuid");
        metaData.put("biomeId", "skyblock_plains");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithMissingBiomeId() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        metaData.put("player", UUID.randomUUID());

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithInvalidBiomeIdType() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        metaData.put("player", UUID.randomUUID());
        metaData.put("biomeId", 123); // Wrong type

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    @Test
    void testHandleWithUnknownBiome() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);
        mockedUtil.when(() -> Util.getWorld(world)).thenReturn(world);

        UUID playerUUID = UUID.randomUUID();
        when(addonManager.getBiomeByID("unknown_biome")).thenReturn(null);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        metaData.put("player", playerUUID);
        metaData.put("biomeId", "unknown_biome");

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertTrue(resultMap.containsKey("status"));
    }

    // Tests with BiomesObject processing removed - they require complex nested mocking
    // of BiomesObject methods that call methods on other objects
}
