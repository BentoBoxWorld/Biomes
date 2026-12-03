package world.bentobox.biomes.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
 * Tests for {@link BiomePurchasedEvent}.
 */
class BiomePurchasedEventTest extends CommonTestSetup {

    private BiomesObject biomesObject;
    private Island island;
    private User user;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        biomesObject = mock(BiomesObject.class);
        island = mock(Island.class);
        user = User.getInstance(mockPlayer);

        when(biomesObject.getBiome()).thenReturn(Biome.DESERT);
        when(biomesObject.getUniqueId()).thenReturn("skyblock_desert");
        when(biomesObject.getFriendlyName()).thenReturn("Desert");
        when(island.getUniqueId()).thenReturn(UUID.randomUUID().toString());
    }

    @Test
    void testEventConstructor() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertNotNull(event);
        assertEquals(user, event.getUser());
        assertEquals(user.getUniqueId(), event.getUserUUID());
        assertEquals(island, event.getIsland());
        assertEquals(biomesObject, event.getBiomesObject());
    }

    @Test
    void testGetUser() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(user, event.getUser());
    }

    @Test
    void testGetUserUUID() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(user.getUniqueId(), event.getUserUUID());
    }

    @Test
    void testGetIsland() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(island, event.getIsland());
    }

    @Test
    void testGetIslandUUID() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(island.getUniqueId(), event.getIslandUUID());
    }

    @Test
    void testGetBiomesObject() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(biomesObject, event.getBiomesObject());
    }

    @Test
    void testGetBiome() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(Biome.DESERT, event.getBiome());
    }

    @Test
    void testGetBiomeId() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals("skyblock_desert", event.getBiomeId());
    }

    @Test
    void testGetHandlers() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        HandlerList handlers = event.getHandlers();
        assertNotNull(handlers);
    }

    @Test
    void testGetHandlerListStatic() {
        HandlerList handlers = BiomePurchasedEvent.getHandlerList();
        assertNotNull(handlers);
    }

    @Test
    void testHandlersConsistency() {
        BiomePurchasedEvent event = new BiomePurchasedEvent(biomesObject, user, island);

        assertEquals(event.getHandlers(), BiomePurchasedEvent.getHandlerList());
    }
}
