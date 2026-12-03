package world.bentobox.biomes.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.bukkit.block.Biome;
import org.bukkit.event.HandlerList;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.tasks.UpdateQueue;

/**
 * Tests for {@link BiomeChangedEvent}.
 */
class BiomeChangedEventTest extends CommonTestSetup {

    private BiomesObject biomesObject;
    private Island island;
    private BlockVector minCoordinate;
    private BlockVector maxCoordinate;
    private UpdateQueue.Result result;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        biomesObject = mock(BiomesObject.class);
        island = mock(Island.class);
        minCoordinate = new BlockVector(0, 0, 0);
        maxCoordinate = new BlockVector(100, 100, 100);
        result = mock(UpdateQueue.Result.class);

        when(biomesObject.getBiome()).thenReturn(Biome.FOREST);
        when(biomesObject.getUniqueId()).thenReturn("skyblock_forest");
        when(island.getUniqueId()).thenReturn(UUID.randomUUID().toString());
    }

    @Test
    void testEventConstructorWithUserAndResult() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertNotNull(event);
        assertEquals(user, event.getUser());
        assertEquals(result, event.getResult());
    }

    @Test
    void testEventConstructorWithoutUser() {
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, null, island, minCoordinate, maxCoordinate,
                result);

        assertNotNull(event);
        assertNull(event.getUser());
        assertNull(event.getUserUUID());
    }

    @Test
    void testEventConstructorWithNullResult() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                null);

        assertNotNull(event);
        assertNull(event.getResult());
    }

    @Test
    void testGetUser() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(user, event.getUser());
    }

    @Test
    void testGetUserUUID() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(user.getUniqueId(), event.getUserUUID());
    }

    @Test
    void testGetIsland() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(island, event.getIsland());
    }

    @Test
    void testGetIslandUUID() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(island.getUniqueId(), event.getIslandUUID());
    }

    @Test
    void testGetBiomesObject() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(biomesObject, event.getBiomesObject());
    }

    @Test
    void testGetBiome() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(Biome.FOREST, event.getBiome());
    }

    @Test
    void testGetBiomeId() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals("skyblock_forest", event.getBiomeId());
    }

    @Test
    void testGetMinCoordinate() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(minCoordinate, event.getMinCoordinate());
    }

    @Test
    void testGetMaxCoordinate() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(maxCoordinate, event.getMaxCoordinate());
    }

    @Test
    void testGetResult() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        assertEquals(result, event.getResult());
    }

    @Test
    void testGetHandlers() {
        User user = User.getInstance(mockPlayer);
        BiomeChangedEvent event = new BiomeChangedEvent(biomesObject, user, island, minCoordinate, maxCoordinate,
                result);

        HandlerList handlers = event.getHandlers();
        assertNotNull(handlers);
    }

    @Test
    void testGetHandlerListStatic() {
        HandlerList handlers = BiomeChangedEvent.getHandlerList();
        assertNotNull(handlers);
    }
}
