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

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.PanelTestSupport;

/**
 * Tests for {@link BiomesPanel}, built from the real main_panel.yml template.
 */
class BiomesPanelTest extends PanelTestSupport {

    private static final String NEXT = "biomes.gui.buttons.next.name";
    private static final String PREVIOUS = "biomes.gui.buttons.previous.name";
    private static final String PURCHASE = "biomes.gui.buttons.buy.name";
    private static final String QUIT = "biomes.gui.buttons.quit.name";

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

    private BiomesObject addBiome(String id, String name, boolean purchased) {
        BiomesObject biome = biome(id, name);
        biomes.add(biome);
        if (purchased) {
            islandData.unlockBiome(biome);
            islandData.purchaseBiome(biome);
        }
        return biome;
    }

    private void open() {
        BiomesPanel.open(addon, world, user, TOP_LABEL, "bskyblock.");
    }

    @Test
    void testNoIslandShowsErrorAndNoPanel() {
        when(im.getIsland(world, user)).thenReturn(null);
        when(manager.validateIslandData(null)).thenReturn(null);
        addBiome("bskyblock_plains", "Plains", true);

        open();

        assertFalse(isPanelOpen());
        verify(lm, atLeastOnce()).get(any(), eq("general.errors.no-island"));
    }

    @Test
    void testNoBiomesLogsErrorAndNoPanel() {
        open();

        assertFalse(isPanelOpen());
        verify(addon).logError("There are no available biomes!");
        verify(lm, atLeastOnce()).get(any(), eq("biomes.errors.no-biomes"));
    }

    @Test
    void testOnlyPurchasedBiomesOfPlayerEnvironmentAreShown() {
        addBiome("bskyblock_plains", "Plains", true);
        addBiome("bskyblock_desert", "Desert", false);
        BiomesObject nether = addBiome("bskyblock_crimson", "Crimson", true);
        nether.setEnvironment(World.Environment.NETHER);

        open();

        assertEquals("biomes.gui.titles.player-panel", openPanel().getName());
        assertTrue(hasItem("Plains"));
        assertFalse(hasItem("Desert"), "Not purchased biome must be hidden without single menu");
        assertFalse(hasItem("Crimson"), "Biome of another environment must be hidden");
        // Single page: no paging buttons
        assertFalse(hasItem(NEXT));
        assertFalse(hasItem(PREVIOUS));
        assertTrue(hasItem(QUIT));
    }

    @Test
    void testPurchasedBiomeHasChangeAndAdvancedTooltips() {
        addBiome("bskyblock_plains", "Plains", true);

        open();

        String lore = joined(item("Plains"));
        assertTrue(lore.contains("biomes.gui.tips.left-click-to-apply"), lore);
        assertTrue(lore.contains("biomes.gui.tips.right-click-to-open"), lore);
    }

    @Test
    void testSingleMenuShowsLockedBiomeWithoutActions() {
        settings.setUseSingleMenu(true);
        addBiome("bskyblock_desert", "Desert", false);

        open();

        PanelItem desert = item("Desert");
        String lore = joined(desert);
        assertFalse(lore.contains("biomes.gui.tips.left-click-to-apply"), lore);
        assertFalse(lore.contains("biomes.gui.tips.right-click-to-open"), lore);

        // Clicks on a locked biome do nothing
        click("Desert", ClickType.LEFT);
        click("Desert", ClickType.RIGHT);
        verify(setCommand, never()).execute(any(), anyString(), anyList());
        assertEquals("biomes.gui.titles.player-panel", openPanel().getName());
    }

    @Test
    void testLeftClickChangesBiomeOnIsland() {
        addBiome("bskyblock_plains", "Plains", true);
        open();

        click("Plains", ClickType.LEFT);

        verify(mockPlayer).closeInventory();
        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "ISLAND", "1"));
    }

    @Test
    void testLeftClickWithoutWorldProtectionUsesIslandRange() {
        addBiome("bskyblock_plains", "Plains", true);
        when(iwm.inWorld(world)).thenReturn(false);
        when(iwm.getIslandDistance(world)).thenReturn(64);
        open();

        click("Plains", ClickType.LEFT);

        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "RANGE", "64"));
    }

    @Test
    void testChangeCommandNotExecutedWhenNotAllowed() {
        addBiome("bskyblock_plains", "Plains", true);
        when(setCommand.canExecute(any(), any(), any())).thenReturn(false);
        open();

        click("Plains", ClickType.LEFT);

        verify(setCommand, never()).execute(any(), anyString(), anyList());
    }

    @Test
    void testMissingGameModeCommandReportsError() {
        addBiome("bskyblock_plains", "Plains", true);
        when(commandsManager.getCommand(TOP_LABEL)).thenReturn(null);
        open();

        click("Plains", ClickType.LEFT);

        verify(addon).logError("Could not find GameMode command that starts with: " + TOP_LABEL);
    }

    @Test
    void testMissingBiomesCommandReportsError() {
        addBiome("bskyblock_plains", "Plains", true);
        when(topCommand.getSubCommand("biomes")).thenReturn(java.util.Optional.empty());
        open();

        click("Plains", ClickType.LEFT);

        verify(addon).logError("Could not find BiomesAddon main command that starts with: biomes");
    }

    @Test
    void testMissingSetCommandReportsError() {
        addBiome("bskyblock_plains", "Plains", true);
        when(biomesCommand.getSubCommand("set")).thenReturn(java.util.Optional.empty());
        open();

        click("Plains", ClickType.LEFT);

        verify(addon).logError("Could not find BiomesAddon SET command that starts with: set");
    }

    @Test
    void testRightClickOpensAdvancedPanel() {
        addBiome("bskyblock_plains", "Plains", true);
        open();

        click("Plains", ClickType.RIGHT);

        assertEquals("biomes.gui.titles.advanced-panel", openPanel().getName());
    }

    @Test
    void testPagingThroughBiomes() {
        for (int i = 0; i < 23; i++) {
            addBiome("bskyblock_b" + i, "Biome " + i, true);
        }
        translate("biomes.gui.buttons.next.description", "To page [number]");
        translate("biomes.gui.buttons.previous.description", "Back to page [number]");
        open();

        assertTrue(hasItem("Biome 0"));
        assertTrue(hasItem("Biome 20"));
        assertFalse(hasItem("Biome 21"));
        assertFalse(hasItem(PREVIOUS));
        assertTrue(joined(item(NEXT)).contains("To page 2"), joined(item(NEXT)));

        click(NEXT, ClickType.LEFT);

        assertTrue(hasItem("Biome 21"));
        assertTrue(hasItem("Biome 22"));
        assertFalse(hasItem("Biome 0"));
        assertFalse(hasItem(NEXT));
        assertTrue(joined(item(PREVIOUS)).contains("Back to page 1"), joined(item(PREVIOUS)));

        click(PREVIOUS, ClickType.LEFT);

        assertTrue(hasItem("Biome 0"));
        assertFalse(hasItem("Biome 21"));
    }

    /**
     * The page and purchase buttons show their click tooltips. The templates used the key "action:", which
     * BentoBox does not read (it reads "actions:"), so the tooltips were missing.
     */
    @Test
    void testPageAndPurchaseButtonsShowTooltips() {
        for (int i = 0; i < 23; i++) {
            addBiome("bskyblock_b" + i, "Biome " + i, i != 0);
        }
        open();

        assertTrue(joined(item(NEXT)).contains("biomes.gui.tips.click-to-next"), joined(item(NEXT)));
        assertTrue(joined(item(PURCHASE)).contains("biomes.gui.tips.click-to-view"), joined(item(PURCHASE)));

        click(NEXT, ClickType.LEFT);

        assertTrue(joined(item(PREVIOUS)).contains("biomes.gui.tips.click-to-previous"), joined(item(PREVIOUS)));
    }

    @Test
    void testPurchaseButtonOpensBuyPanel() {
        addBiome("bskyblock_plains", "Plains", true);
        addBiome("bskyblock_desert", "Desert", false);
        open();

        click(PURCHASE, ClickType.LEFT);

        assertEquals("biomes.gui.titles.buy-panel", openPanel().getName());
        assertTrue(hasItem("Desert"));
        assertFalse(hasItem("Plains"));
    }

    @Test
    void testPurchaseButtonWhenEverythingBought() {
        addBiome("bskyblock_plains", "Plains", true);
        open();

        click(PURCHASE, ClickType.LEFT);

        assertEquals("biomes.gui.titles.player-panel", openPanel().getName());
        verify(lm, atLeastOnce()).get(any(), eq("biomes.messages.everything-already-bought"));
    }

    @Test
    void testOnlyUnboughtBiomesStillOpensPanelWithPurchaseButton() {
        addBiome("bskyblock_desert", "Desert", false);

        open();

        assertFalse(hasItem("Desert"));
        assertTrue(hasItem(PURCHASE));
    }

    @Test
    void testQuitButtonClosesInventory() {
        addBiome("bskyblock_plains", "Plains", true);
        open();

        click(QUIT, ClickType.LEFT);

        verify(mockPlayer).closeInventory();
    }
}
