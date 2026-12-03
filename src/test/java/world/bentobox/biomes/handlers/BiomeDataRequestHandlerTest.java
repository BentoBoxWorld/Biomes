package world.bentobox.biomes.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bukkit.block.Biome;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomeDataRequestHandler}.
 */
class BiomeDataRequestHandlerTest extends CommonTestSetup {

    @Mock
    private BiomesAddonManager addonManager;
    private BiomesAddon addon;
    private BiomeDataRequestHandler handler;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        addon = mock(BiomesAddon.class);
        addonManager = mock(BiomesAddonManager.class);

        when(addon.getAddonManager()).thenReturn(addonManager);

        handler = new BiomeDataRequestHandler(addon);
    }

    @Test
    void testHandlerCreation() {
        BiomeDataRequestHandler h = new BiomeDataRequestHandler(addon);
        assertEquals("biome-data", h.getLabel());
    }

    @Test
    void testHandleWithNullMetaData() {
        Object result = handler.handle(null);

        assertTrue(result instanceof Map);
        assertTrue(((Map<?, ?>) result).isEmpty());
    }

    @Test
    void testHandleWithEmptyMetaData() {
        Map<String, Object> metaData = new HashMap<>();
        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        assertTrue(((Map<?, ?>) result).isEmpty());
    }

    @Test
    void testHandleWithMissingBiomeId() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("other", "value");
        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        assertTrue(((Map<?, ?>) result).isEmpty());
    }

    @Test
    void testHandleWithInvalidBiomeIdType() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("biomeId", 123); // Wrong type
        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        assertTrue(((Map<?, ?>) result).isEmpty());
    }

    @Test
    void testHandleWithUnknownBiome() {
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("biomeId", "unknown_biome");

        when(addonManager.getBiomeByID("unknown_biome")).thenReturn(null);

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        assertTrue(((Map<?, ?>) result).isEmpty());
    }

    @Test
    void testHandleWithValidBiome() {
        BiomesObject biome = mock(BiomesObject.class);
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("biomeId", "skyblock_plains");

        when(addonManager.getBiomeByID("skyblock_plains")).thenReturn(biome);
        when(biome.getUniqueId()).thenReturn("skyblock_plains");
        when(biome.getBiome()).thenReturn(Biome.PLAINS);
        when(biome.getFriendlyName()).thenReturn("Plains");
        when(biome.getDescription()).thenReturn(Collections.singletonList("A flat biome"));
        when(biome.isDeployed()).thenReturn(true);
        when(biome.getIcon()).thenReturn(mock(ItemStack.class));
        when(biome.getOrder()).thenReturn(1);
        when(biome.getUnlockCost()).thenReturn(100.0);
        when(biome.getUnlockLevel()).thenReturn(10L);
        when(biome.getUnlockPermissions()).thenReturn(new HashSet<>());

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertFalse(resultMap.isEmpty());
        assertEquals("skyblock_plains", resultMap.get("uniqueId"));
        assertEquals("PLAINS", resultMap.get("biome"));
        assertEquals("Plains", resultMap.get("name"));
        assertEquals(true, resultMap.get("deployed"));
        assertEquals(1, resultMap.get("order"));
        assertEquals(100.0, resultMap.get("cost"));
        assertEquals(10L, resultMap.get("level"));
    }

    @Test
    void testHandleWithPermissions() {
        BiomesObject biome = mock(BiomesObject.class);
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("biomeId", "skyblock_desert");

        Set<String> permissions = new HashSet<>();
        permissions.add("biomes.desert");
        permissions.add("biomes.premium");

        when(addonManager.getBiomeByID("skyblock_desert")).thenReturn(biome);
        when(biome.getUniqueId()).thenReturn("skyblock_desert");
        when(biome.getBiome()).thenReturn(Biome.DESERT);
        when(biome.getFriendlyName()).thenReturn("Desert");
        when(biome.getDescription()).thenReturn(Collections.emptyList());
        when(biome.isDeployed()).thenReturn(true);
        when(biome.getIcon()).thenReturn(mock(ItemStack.class));
        when(biome.getOrder()).thenReturn(2);
        when(biome.getUnlockCost()).thenReturn(0.0);
        when(biome.getUnlockLevel()).thenReturn(0L);
        when(biome.getUnlockPermissions()).thenReturn(permissions);

        Object result = handler.handle(metaData);

        assertTrue(result instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        assertEquals(permissions, resultMap.get("permissions"));
    }

    @Test
    void testHandleReturnedMapStructure() {
        BiomesObject biome = mock(BiomesObject.class);
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("biomeId", "test_biome");

        when(addonManager.getBiomeByID("test_biome")).thenReturn(biome);
        when(biome.getUniqueId()).thenReturn("test_biome");
        when(biome.getBiome()).thenReturn(Biome.BEACH);
        when(biome.getFriendlyName()).thenReturn("Beach");
        when(biome.getDescription()).thenReturn(Collections.emptyList());
        when(biome.isDeployed()).thenReturn(false);
        when(biome.getIcon()).thenReturn(mock(ItemStack.class));
        when(biome.getOrder()).thenReturn(5);
        when(biome.getUnlockCost()).thenReturn(50.0);
        when(biome.getUnlockLevel()).thenReturn(5L);
        when(biome.getUnlockPermissions()).thenReturn(new HashSet<>());

        Object result = handler.handle(metaData);

        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;

        // Check all expected keys are present
        assertTrue(resultMap.containsKey("uniqueId"));
        assertTrue(resultMap.containsKey("biome"));
        assertTrue(resultMap.containsKey("name"));
        assertTrue(resultMap.containsKey("description"));
        assertTrue(resultMap.containsKey("deployed"));
        assertTrue(resultMap.containsKey("icon"));
        assertTrue(resultMap.containsKey("order"));
        assertTrue(resultMap.containsKey("cost"));
        assertTrue(resultMap.containsKey("level"));
        assertTrue(resultMap.containsKey("permissions"));
    }
}
