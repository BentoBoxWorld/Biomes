package world.bentobox.biomes.panels.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.panels.PanelTestSupport;
import world.bentobox.biomes.panels.TestCommonPanel;

/**
 * Tests for {@link BundleSelector}.
 */
class BundleSelectorTest extends PanelTestSupport {

    private static final String SELECTED = "biomes.gui.descriptions.selected";

    private TestCommonPanel parent;
    private BiomesBundleObject starter;
    private BiomesBundleObject chosen;
    private Set<String> savedDummyBiomes;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        savedDummyBiomes = BiomesBundleObject.dummyBundle.getBiomeObjects();
        parent = new TestCommonPanel(addon, user, world, TOP_LABEL, "bskyblock.");
        starter = new BiomesBundleObject();
        starter.setUniqueId("bskyblock_starter");
        starter.setFriendlyName("Starter");
        starter.setBundleIcon(new ItemStack(Material.CHEST));
        when(manager.getBundles(world)).thenReturn(new ArrayList<>(List.of(starter)));
        when(manager.getBiomes(world)).thenReturn(List.of(biome("bskyblock_plains", "Plains"),
                biome("bskyblock_desert", "Desert")));
    }

    @AfterEach
    void restoreDummyBundle() {
        BiomesBundleObject.dummyBundle.setBiomeObjects(savedDummyBiomes);
    }

    private Map<Integer, PanelItem> open(BiomesBundleObject selected) {
        BundleSelector.open(parent, selected, bundle -> chosen = bundle);
        return openPanel().getItems();
    }

    @Test
    void testDummyBundleFirstAndSelectedWhenNoBundle() {
        Map<Integer, PanelItem> items = open(null);

        assertEquals("biomes.gui.titles.bundle-selector", openPanel().getName());
        // Dummy bundle holds all biomes of the game mode
        assertEquals(Set.of("bskyblock_plains", "bskyblock_desert"),
                BiomesBundleObject.dummyBundle.getBiomeObjects());
        assertEquals(Material.STRUCTURE_VOID, items.get(10).getItem().getType());
        assertTrue(items.get(10).isGlow());
        assertTrue(items.get(10).getDescription().contains(SELECTED));
        assertEquals("Starter", items.get(11).getName());
        assertFalse(items.get(11).isGlow());
        assertFalse(items.get(11).getDescription().contains(SELECTED));
    }

    /**
     * BiomesAddonManager.getBundles returns an unmodifiable empty list for a world that is not a game mode world.
     * Opening the selector used to throw UnsupportedOperationException when it added the dummy bundle to it.
     */
    @Test
    void testOpensWhenBundleListIsUnmodifiable() {
        when(manager.getBundles(world)).thenReturn(java.util.Collections.emptyList());

        Map<Integer, PanelItem> items = open(null);

        assertEquals(Material.STRUCTURE_VOID, items.get(10).getItem().getType());
    }

    @Test
    void testSelectedBundleGlows() {
        Map<Integer, PanelItem> items = open(starter);

        assertFalse(items.get(10).isGlow());
        assertTrue(items.get(11).isGlow());
        assertTrue(items.get(11).getDescription().contains(SELECTED));
    }

    @Test
    void testChooseBundle() {
        Map<Integer, PanelItem> items = open(null);

        click(11, items.get(11), ClickType.LEFT);
        assertSame(starter, chosen);

        click(10, items.get(10), ClickType.LEFT);
        assertSame(BiomesBundleObject.dummyBundle, chosen);
    }

    @Test
    void testReturnRebuildsParent() {
        Map<Integer, PanelItem> items = open(null);

        click(44, items.get(44), ClickType.LEFT);

        assertEquals(1, parent.getBuilds());
    }
}
