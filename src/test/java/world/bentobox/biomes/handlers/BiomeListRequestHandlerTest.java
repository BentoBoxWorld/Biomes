package world.bentobox.biomes.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.World;
import org.bukkit.block.Biome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomeListRequestHandler}.
 */
class BiomeListRequestHandlerTest extends CommonTestSetup {

    private BiomesAddon addon;
    private BiomesAddonManager addonManager;
    private BiomeListRequestHandler handler;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        addon = mock(BiomesAddon.class);
        addonManager = mock(BiomesAddonManager.class);

        when(addon.getAddonManager()).thenReturn(addonManager);

        handler = new BiomeListRequestHandler(addon);
    }

    @Test
    void testHandlerCreation() {
        BiomeListRequestHandler h = new BiomeListRequestHandler(addon);
        assertEquals("biomes-list", h.getLabel());
    }

    @Test
    void testHandleWithNullMetaData() {
        Object result = handler.handle(null);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithEmptyMetaData() {
        Map<String, Object> metaData = new HashMap<>();
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithMissingWorldName() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("other", "value");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithInvalidWorldNameType() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", 123); // Wrong type
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithNullWorld() {
        // Bukkit mock is already set up in CommonTestSetup
        // This test assumes getWorld("unknown") returns null by default

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "unknown");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithValidWorldNoBiomes() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        when(addonManager.getBiomes(world)).thenReturn(Collections.emptyList());

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertTrue(((List<?>) result).isEmpty());
    }

    @Test
    void testHandleWithValidWorldWithBiomes() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("skyblock")).thenReturn(world);

        BiomesObject biome1 = mock(BiomesObject.class);
        BiomesObject biome2 = mock(BiomesObject.class);
        BiomesObject biome3 = mock(BiomesObject.class);

        when(biome1.getUniqueId()).thenReturn("skyblock_plains");
        when(biome2.getUniqueId()).thenReturn("skyblock_desert");
        when(biome3.getUniqueId()).thenReturn("skyblock_forest");

        List<BiomesObject> biomes = new ArrayList<>();
        biomes.add(biome1);
        biomes.add(biome2);
        biomes.add(biome3);

        when(addonManager.getBiomes(world)).thenReturn(biomes);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "skyblock");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        @SuppressWarnings("unchecked")
        List<String> resultList = (List<String>) result;

        assertEquals(3, resultList.size());
        assertTrue(resultList.contains("skyblock_plains"));
        assertTrue(resultList.contains("skyblock_desert"));
        assertTrue(resultList.contains("skyblock_forest"));
    }

    @Test
    void testHandleReturnsList() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("test")).thenReturn(world);

        BiomesObject biome = mock(BiomesObject.class);
        when(biome.getUniqueId()).thenReturn("test_biome");

        when(addonManager.getBiomes(world)).thenReturn(Collections.singletonList(biome));

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "test");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof List);
        assertEquals(1, ((List<?>) result).size());
    }

    @Test
    void testHandleWithMultipleBiomes() {
        World world = mock(World.class);
        mockedBukkit.when(() -> org.bukkit.Bukkit.getWorld("world")).thenReturn(world);

        List<BiomesObject> biomes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            BiomesObject biome = mock(BiomesObject.class);
            when(biome.getUniqueId()).thenReturn("world_biome_" + i);
            biomes.add(biome);
        }

        when(addonManager.getBiomes(world)).thenReturn(biomes);

        Map<String, Object> metaData = new HashMap<>();
        metaData.put("world-name", "world");
        Object result = handler.handle(metaData);

        @SuppressWarnings("unchecked")
        List<String> resultList = (List<String>) result;

        assertEquals(10, resultList.size());
        for (int i = 0; i < 10; i++) {
            assertTrue(resultList.contains("world_biome_" + i));
        }
    }
}
