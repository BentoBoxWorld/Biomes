package world.bentobox.biomes.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.bukkit.block.Biome;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.database.objects.BiomesObject;

/**
 * Tests for {@link BiomeUnlockedEvent}.
 */
class BiomeUnlockedEventTest extends CommonTestSetup {

    private BiomesObject biomesObject;
    private Island island;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        biomesObject = mock(BiomesObject.class);
        island = mock(Island.class);

        when(biomesObject.getBiome()).thenReturn(Biome.JUNGLE);
        when(biomesObject.getUniqueId()).thenReturn("skyblock_jungle");
        when(biomesObject.getFriendlyName()).thenReturn("Jungle");
        when(island.getUniqueId()).thenReturn(UUID.randomUUID().toString());
    }

    @Test
    void testEventConstructorWithUser() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertNotNull(event);
        assertEquals(user, event.getUser());
        assertEquals(user.getUniqueId(), event.getUserUUID());
    }

    @Test
    void testEventConstructorWithoutUser() {
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, null, island);

        assertNotNull(event);
        assertNull(event.getUser());
        assertNull(event.getUserUUID());
    }

    @Test
    void testGetUser() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(user, event.getUser());
    }

    @Test
    void testGetUserUUID() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(user.getUniqueId(), event.getUserUUID());
    }

    @Test
    void testGetIsland() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(island, event.getIsland());
    }

    @Test
    void testGetIslandUUID() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(island.getUniqueId(), event.getIslandUUID());
    }

    @Test
    void testGetBiomesObject() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(biomesObject, event.getBiomesObject());
    }

    @Test
    void testGetBiome() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(Biome.JUNGLE, event.getBiome());
    }

    @Test
    void testGetBiomeId() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals("skyblock_jungle", event.getBiomeId());
    }

    @Test
    void testGetHandlers() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        HandlerList handlers = event.getHandlers();
        assertNotNull(handlers);
    }

    @Test
    void testGetHandlerListStatic() {
        HandlerList handlers = BiomeUnlockedEvent.getHandlerList();
        assertNotNull(handlers);
    }

    @Test
    void testCancellableNotCancelledByDefault() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertFalse(event.isCancelled());
    }

    @Test
    void testSetCancelled() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        event.setCancelled(true);
        assertTrue(event.isCancelled());

        event.setCancelled(false);
        assertFalse(event.isCancelled());
    }

    @Test
    void testHandlersConsistency() {
        User user = User.getInstance(mockPlayer);
        BiomeUnlockedEvent event = new BiomeUnlockedEvent(biomesObject, user, island);

        assertEquals(event.getHandlers(), BiomeUnlockedEvent.getHandlerList());
    }
}
