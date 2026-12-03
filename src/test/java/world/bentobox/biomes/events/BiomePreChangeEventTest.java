package world.bentobox.biomes.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.bukkit.block.Biome;
import org.bukkit.event.HandlerList;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.database.objects.BiomesObject;

/**
 * Tests for {@link BiomePreChangeEvent}.
 */
class BiomePreChangeEventTest extends CommonTestSetup {

    private BiomesObject biomesObject;
    private Island island;
    private BlockVector minCoordinate;
    private BlockVector maxCoordinate;
    private BiomePreChangeEvent event;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Create test objects
        biomesObject = mock(BiomesObject.class);
        island = mock(Island.class);
        minCoordinate = new BlockVector(0, 0, 0);
        maxCoordinate = new BlockVector(100, 100, 100);

        when(biomesObject.getBiome()).thenReturn(Biome.PLAINS);
        when(biomesObject.getUniqueId()).thenReturn("skyblock_plains");
        when(biomesObject.getFriendlyName()).thenReturn("Plains");
        when(island.getUniqueId()).thenReturn(UUID.randomUUID().toString());

        // Create event with user
        event = new BiomePreChangeEvent(biomesObject, mockPlayer != null ? User.getInstance(mockPlayer) : null,
                island, minCoordinate, maxCoordinate);
    }

    @Test
    void testEventConstructorWithUser() {
        User user = User.getInstance(mockPlayer);
        BiomePreChangeEvent evt = new BiomePreChangeEvent(biomesObject, user, island, minCoordinate,
                maxCoordinate);

        assertNotNull(evt);
        assertEquals(user, evt.getUser());
        assertEquals(user.getUniqueId(), evt.getUserUUID());
    }

    @Test
    void testEventConstructorWithoutUser() {
        BiomePreChangeEvent evt = new BiomePreChangeEvent(biomesObject, null, island, minCoordinate,
                maxCoordinate);

        assertNotNull(evt);
        assertNull(evt.getUser());
        assertNull(evt.getUserUUID());
    }

    @Test
    void testGetUser() {
        User user = User.getInstance(mockPlayer);
        BiomePreChangeEvent evt = new BiomePreChangeEvent(biomesObject, user, island, minCoordinate,
                maxCoordinate);

        assertEquals(user, evt.getUser());
    }

    @Test
    void testGetUserUUID() {
        User user = User.getInstance(mockPlayer);
        BiomePreChangeEvent evt = new BiomePreChangeEvent(biomesObject, user, island, minCoordinate,
                maxCoordinate);

        assertEquals(user.getUniqueId(), evt.getUserUUID());
    }

    @Test
    void testGetIsland() {
        assertEquals(island, event.getIsland());
    }

    @Test
    void testGetIslandUUID() {
        assertEquals(island.getUniqueId(), event.getIslandUUID());
    }

    @Test
    void testGetBiomesObject() {
        assertEquals(biomesObject, event.getBiomesObject());
    }

    @Test
    void testGetBiome() {
        assertEquals(Biome.PLAINS, event.getBiome());
    }

    @Test
    void testGetBiomeId() {
        assertEquals("skyblock_plains", event.getBiomeId());
    }

    @Test
    void testGetMinCoordinate() {
        assertEquals(minCoordinate, event.getMinCoordinate());
    }

    @Test
    void testGetMinX() {
        assertEquals(0, event.getMinX());
    }

    @Test
    void testGetMinY() {
        assertEquals(0, event.getMinY());
    }

    @Test
    void testGetMinZ() {
        assertEquals(0, event.getMinZ());
    }

    @Test
    void testGetMaxCoordinate() {
        assertEquals(maxCoordinate, event.getMaxCoordinate());
    }

    @Test
    void testGetMaxX() {
        assertEquals(100, event.getMaxX());
    }

    @Test
    void testGetMaxY() {
        assertEquals(100, event.getMaxY());
    }

    @Test
    void testGetMaxZ() {
        assertEquals(100, event.getMaxZ());
    }

    @Test
    void testGetHandlers() {
        HandlerList handlers = event.getHandlers();
        assertNotNull(handlers);
    }

    @Test
    void testGetHandlerListStatic() {
        HandlerList handlers = BiomePreChangeEvent.getHandlerList();
        assertNotNull(handlers);
    }

    @Test
    void testHandlersConsistency() {
        // Both getHandlers() and getHandlerList() should return same list
        event = new BiomePreChangeEvent(biomesObject, User.getInstance(mockPlayer), island, minCoordinate,
                maxCoordinate);
        assertEquals(event.getHandlers(), BiomePreChangeEvent.getHandlerList());
    }

    @Test
    void testCancellable() {
        assertFalse(event.isCancelled());
        event.setCancelled(true);
        assertTrue(event.isCancelled());
        event.setCancelled(false);
        assertFalse(event.isCancelled());
    }
}
