package world.bentobox.biomes.panels.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.World;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.PanelTestSupport;

/**
 * Tests for {@link BuyPanel}, built from the real buy_panel.yml template.
 */
class BuyPanelTest extends PanelTestSupport {

    private static final String TITLE = "biomes.gui.titles.buy-panel";
    private static final String NEXT = "biomes.gui.buttons.next.name";
    private static final String PREVIOUS = "biomes.gui.buttons.previous.name";
    private static final String TIP = "biomes.gui.tips.click-to-buy";

    private BiomesIslandDataObject islandData;
    private final List<BiomesObject> biomes = new ArrayList<>();

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        islandData = new BiomesIslandDataObject();
        islandData.setUniqueId("island");
        when(im.getIsland(world, user)).thenReturn(island);
        when(manager.validateIslandData(island)).thenReturn(islandData);
        when(manager.getIslandBiomes(world, islandData)).thenReturn(biomes);
        when(manager.isPurchased(eq(islandData), any(BiomesObject.class)))
                .thenAnswer(inv -> islandData.isPurchased(inv.getArgument(1, BiomesObject.class)));
    }

    private BiomesObject addBiome(String id, String name, boolean unlocked, boolean purchased) {
        BiomesObject biome = biome(id, name);
        biomes.add(biome);
        if (unlocked) {
            islandData.unlockBiome(biome);
        }
        if (purchased) {
            islandData.purchaseBiome(biome);
        }
        return biome;
    }

    private void open() {
        BuyPanel.open(addon, world, user, TOP_LABEL, "bskyblock.");
    }

    @Test
    void testNoIsland() {
        when(manager.validateIslandData(island)).thenReturn(null);
        addBiome("bskyblock_desert", "Desert", true, false);

        open();

        assertFalse(isPanelOpen());
        verify(lm, atLeastOnce()).get(any(), eq("general.errors.no-island"));
    }

    @Test
    void testEverythingAlreadyBought() {
        addBiome("bskyblock_plains", "Plains", true, true);

        open();

        assertFalse(isPanelOpen());
        verify(addon).logError("There are no available biomes!");
        verify(lm, atLeastOnce()).get(any(), eq("biomes.messages.everything-already-bought"));
    }

    @Test
    void testShowsOnlyBiomesNotYetPurchasedInPlayerEnvironment() {
        addBiome("bskyblock_plains", "Plains", true, true);
        addBiome("bskyblock_desert", "Desert", true, false);
        addBiome("bskyblock_crimson", "Crimson", true, false).setEnvironment(World.Environment.NETHER);

        open();

        assertEquals(TITLE, openPanel().getName());
        assertTrue(hasItem("Desert"));
        assertFalse(hasItem("Plains"));
        assertFalse(hasItem("Crimson"));
        assertFalse(hasItem(NEXT));
        assertFalse(hasItem(PREVIOUS));
    }

    @Test
    void testBuyTooltipOnlyForUnlockedBiome() {
        addBiome("bskyblock_desert", "Desert", true, false);
        addBiome("bskyblock_jungle", "Jungle", false, false);

        open();

        assertTrue(joined(item("Desert")).contains(TIP), joined(item("Desert")));
        assertFalse(joined(item("Jungle")).contains(TIP), joined(item("Jungle")));
    }

    @Test
    void testLeftClickBuysBiome() {
        addBiome("bskyblock_desert", "Desert", true, false);
        open();

        click("Desert", ClickType.LEFT);

        verify(mockPlayer).closeInventory();
        verify(buyCommand).execute(user, "buy", List.of("bskyblock_desert"));
    }

    @Test
    void testRightClickDoesNothing() {
        addBiome("bskyblock_desert", "Desert", true, false);
        open();

        click("Desert", ClickType.RIGHT);

        verify(buyCommand, never()).execute(any(), anyString(), anyList());
    }

    @Test
    void testPaging() {
        for (int i = 0; i < 22; i++) {
            addBiome("bskyblock_b" + i, "Biome " + i, true, false);
        }
        open();

        assertTrue(hasItem("Biome 20"));
        assertFalse(hasItem("Biome 21"));
        assertFalse(hasItem(PREVIOUS));

        click(NEXT, ClickType.LEFT);

        assertTrue(hasItem("Biome 21"));
        assertFalse(hasItem("Biome 0"));
        assertFalse(hasItem(NEXT));

        click(PREVIOUS, ClickType.LEFT);

        assertTrue(hasItem("Biome 0"));
        assertFalse(hasItem(PREVIOUS));
    }

    @Test
    void testQuitWhenOpenedDirectly() {
        addBiome("bskyblock_desert", "Desert", true, false);
        open();

        click("biomes.gui.buttons.quit.name", ClickType.LEFT);

        verify(mockPlayer).closeInventory();
    }

    @Test
    void testReturnToBiomesPanelWhenOpenedFromIt() {
        addBiome("bskyblock_plains", "Plains", true, true);
        addBiome("bskyblock_desert", "Desert", true, false);
        BiomesPanel.open(addon, world, user, TOP_LABEL, "bskyblock.");
        click("biomes.gui.buttons.buy.name", ClickType.LEFT);
        assertEquals(TITLE, openPanel().getName());

        click("biomes.gui.buttons.return.name", ClickType.LEFT);

        assertEquals("biomes.gui.titles.player-panel", openPanel().getName());
        assertTrue(hasItem("Plains"));
    }
}
