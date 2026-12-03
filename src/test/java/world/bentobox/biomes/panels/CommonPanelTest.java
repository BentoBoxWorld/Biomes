package world.bentobox.biomes.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.reader.ItemTemplateRecord;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.hooks.VaultHook;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.level.Level;

/**
 * Tests for the text generators and helpers in {@link CommonPanel}.
 */
class CommonPanelTest extends PanelTestSupport {

    private static final String BIOME = "biomes.gui.descriptions.biome.";
    private static final String UNLOCK = BIOME + "unlock.";
    private static final String CHANGE = BIOME + "change.";
    private static final String BUNDLE = "biomes.gui.descriptions.bundle.";

    private TestCommonPanel panel;
    private BiomesObject biome;
    private User target;
    private Player targetPlayer;
    private BiomesIslandDataObject islandData;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        panel = new TestCommonPanel(addon, user, world, TOP_LABEL, "bskyblock.");

        biome = biome("bskyblock_plains", "Plains");
        biome.setDescription(List.of("First line", "Second line"));

        targetPlayer = mock(Player.class);
        when(targetPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(targetPlayer.getName()).thenReturn("bob");
        target = User.getInstance(targetPlayer);

        islandData = new BiomesIslandDataObject();
        islandData.setUniqueId("island");
        when(manager.getIslandData(world, target)).thenReturn(islandData);
        when(manager.isPurchased(eq(islandData), any(BiomesObject.class)))
                .thenAnswer(inv -> islandData.isPurchased(inv.getArgument(1, BiomesObject.class)));

        // Templates
        translate(BIOME + "lore", "[description]\n[biome]\n[change]\n[unlock]");
        translate(BIOME + "original", "Original: [biome]");
        translate(UNLOCK + "lore", "[items][money][level][permissions]");
        translate(UNLOCK + "money", "|Cost [number]");
        translate(UNLOCK + "level", "|Level [number]");
        translate(UNLOCK + "has", "HAS:");
        translate(UNLOCK + "missing", "MISS:");
        translate(UNLOCK + "item-single", "Item [color][number] x [item]");
        translate(UNLOCK + "item-title", "Items:");
        translate(UNLOCK + "item-list", "- [color][number] x [item]");
        translate(UNLOCK + "permission-single", "|Perm [permission]");
        translate(UNLOCK + "permissions-title", "|Perms:");
        translate(UNLOCK + "permissions-list", "- [permission]");
        translate(CHANGE + "lore", "[mode]\n[items]\n[money]\n[usage]");
        translate(CHANGE + "mode.static", "Static");
        translate(CHANGE + "mode.per_usage", "Per usage");
        translate(CHANGE + "mode.per_block", "Per block");
        translate(CHANGE + "money", "Pay [number]");
        translate(CHANGE + "number-of-usage", "|Used [number]");
        translate(CHANGE + "has", "HAS:");
        translate(CHANGE + "missing", "MISS:");
        translate(CHANGE + "item-single", "Item [color][number] x [item]");
        translate(CHANGE + "item-title", "Items:");
        translate(CHANGE + "item-list", "- [color][number] x [item]");

        VaultHook vault = mock(VaultHook.class);
        when(vault.format(anyDouble())).thenAnswer(inv -> "$" + (int) (double) inv.getArgument(0, Double.class));
        when(addon.getVaultHook()).thenReturn(vault);
    }

    private void noCustomDescription() {
        String reference = "biomes.custom-biome.bskyblock_plains.description";
        untranslated(reference);
        untranslated("biomes." + reference);
    }

    private void unlockAndPurchase() {
        islandData.unlockBiome(biome);
        islandData.purchaseBiome(biome);
    }

    // ---------------------------------------------------------------------
    // Biome description
    // ---------------------------------------------------------------------

    /**
     * Running a command for a user that is not a player does nothing. User.getPlayer() throws for a non-player,
     * so the old null check never applied and the method threw instead.
     */
    @Test
    void testExecuteCommandForConsoleDoesNothing() {
        User console = User.getInstance(mock(org.bukkit.command.ConsoleCommandSender.class));
        TestCommonPanel consolePanel = new TestCommonPanel(addon, console, world, TOP_LABEL, "bskyblock.");

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> consolePanel.executeCommand("bsb biomes"));
    }

    @Test
    void testCustomDescriptionReplacesBiomeDescription() {
        translate("biomes.custom-biome.bskyblock_plains.description", "A custom text");
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.startsWith("A custom text\n"), text);
        assertFalse(text.contains("First line"), text);
        assertTrue(text.contains("Original: Plains"), text);
    }

    @Test
    void testFallsBackToBiomeDescription() {
        noCustomDescription();
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.startsWith("First line\nSecond line\nOriginal: Plains"), text);
    }

    @Test
    void testEmptyLinesRemovedAndPipeKeepsBlankLine() {
        noCustomDescription();
        unlockAndPurchase();

        // Static mode without cost: the change lore only has the usage line, which starts with a pipe.
        String text = panel.generateBiomesDescription(biome, target);

        assertEquals("First line\nSecond line\nOriginal: Plains\n\nUsed 0\n", text);
    }

    @Test
    void testEscapedPipeIsKept() {
        noCustomDescription();
        biome.setDescription(List.of("a \\| b"));
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.startsWith("a | b\n"), text);
    }

    // ---------------------------------------------------------------------
    // Unlock description
    // ---------------------------------------------------------------------

    @Test
    void testUnlockDescriptionWithoutTarget() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        when(addon.isLevelProvided()).thenReturn(true);
        biome.setUnlockCost(250.0);
        biome.setUnlockLevel(10L);
        biome.setUnlockPermissions(Set.of("perm.b", "perm.a"));
        biome.setUnlockItems(List.of(new ItemStack(Material.DIRT, 3)));

        String text = panel.generateBiomesDescription(biome, null);

        assertTrue(text.contains("Item MISS:3 x "), text);
        assertTrue(text.contains("Cost 250"), text);
        assertTrue(text.contains("Level 10"), text);
        // Sorted permissions in a list
        assertTrue(text.contains("Perms:\n- perm.a\n- perm.b"), text);
        // Locked biome shows no change description
        assertFalse(text.contains("Used"), text);
    }

    @Test
    void testUnlockDescriptionHiddenWhenUnlockedAndPurchased() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        biome.setUnlockCost(250.0);
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertFalse(text.contains("Cost 250"), text);
        assertTrue(text.contains("Used 0"), text);
    }

    @Test
    void testPurchasedButLockedShowsOnlyLevelAndPermissions() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        when(addon.isLevelProvided()).thenReturn(true);
        Level level = mock(Level.class);
        when(addon.getLevelAddon()).thenReturn(level);
        when(level.getIslandLevel(world, target.getUniqueId())).thenReturn(5L);
        biome.setUnlockCost(250.0);
        biome.setUnlockLevel(10L);
        biome.setUnlockItems(List.of(new ItemStack(Material.DIRT, 3)));
        biome.setUnlockPermissions(Set.of("perm.a"));
        islandData.purchaseBiome(biome);

        String text = panel.generateBiomesDescription(biome, target);

        assertFalse(text.contains("Cost"), text);
        assertFalse(text.contains("Item"), text);
        assertTrue(text.contains("Level 10"), text);
        assertTrue(text.contains("Perm perm.a"), text);
    }

    @Test
    void testLevelReachedIsNotShown() {
        noCustomDescription();
        when(addon.isLevelProvided()).thenReturn(true);
        Level level = mock(Level.class);
        when(addon.getLevelAddon()).thenReturn(level);
        when(level.getIslandLevel(world, target.getUniqueId())).thenReturn(20L);
        biome.setUnlockLevel(10L);
        biome.setUnlockPermissions(Set.of("perm.a"));

        String text = panel.generateBiomesDescription(biome, target);

        assertFalse(text.contains("Level"), text);
        assertTrue(text.contains("Perm perm.a"), text);
    }

    @Test
    void testLevelIgnoredWithoutLevelAddon() {
        noCustomDescription();
        when(addon.isLevelProvided()).thenReturn(false);
        biome.setUnlockLevel(10L);
        biome.setUnlockPermissions(Set.of("perm.a"));

        String text = panel.generateBiomesDescription(biome, null);

        assertFalse(text.contains("Level"), text);
    }

    @Test
    void testMoneyIgnoredWithoutEconomy() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(false);
        biome.setUnlockCost(250.0);
        biome.setUnlockPermissions(Set.of("perm.a"));

        String text = panel.generateBiomesDescription(biome, null);

        assertFalse(text.contains("Cost"), text);
        assertTrue(text.contains("Perm perm.a"), text);
    }

    @Test
    void testOnlyMissingPermissionsAreListed() {
        noCustomDescription();
        biome.setUnlockPermissions(Set.of("perm.a", "perm.b"));
        when(targetPlayer.hasPermission("perm.a")).thenReturn(true);

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.contains("Perm perm.b"), text);
        assertFalse(text.contains("perm.a"), text);
    }

    @Test
    void testUnlockItemsListedAsMissing() {
        noCustomDescription();
        biome.setUnlockItems(List.of(new ItemStack(Material.DIRT, 2), new ItemStack(Material.STONE, 4)));

        String text = panel.generateBiomesDescription(biome, null);

        assertTrue(text.contains("Items:\n- MISS:2 x "), text);
        assertTrue(text.contains("- MISS:4 x "), text);
    }

    @Test
    void testCreativePlayerHasAllItems() {
        noCustomDescription();
        when(mockPlayer.getGameMode()).thenReturn(GameMode.CREATIVE);
        biome.setUnlockItems(List.of(new ItemStack(Material.DIRT, 3)));

        String text = panel.generateBiomesDescription(biome, null);

        assertTrue(text.contains("Item HAS:3 x "), text);
    }

    // ---------------------------------------------------------------------
    // Change description
    // ---------------------------------------------------------------------

    @Test
    void testChangeDescriptionStaticCost() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        biome.setCost(100.0);
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.contains("Static\n"), text);
        assertTrue(text.contains("Pay $100"), text);
        assertTrue(text.contains("Used 0"), text);
    }

    @Test
    void testChangeDescriptionPerUsageIncreasesCost() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        biome.setCostMode(BiomesObject.CostMode.PER_USAGE);
        biome.setCost(100.0);
        biome.setCostIncrement(5.0);
        biome.setItemCost(List.of(new ItemStack(Material.DIRT, 3)));
        unlockAndPurchase();
        islandData.increaseBiomeChangeCounter(biome);
        islandData.increaseBiomeChangeCounter(biome);

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.contains("Per usage"), text);
        assertTrue(text.contains("Pay $110"), text);
        assertTrue(text.contains("Item MISS:13 x "), text);
        assertTrue(text.contains("Used 2"), text);
    }

    @Test
    void testChangeDescriptionPerUsageFirstUseHasBaseCost() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        biome.setCostMode(BiomesObject.CostMode.PER_USAGE);
        biome.setCost(100.0);
        biome.setCostIncrement(5.0);
        biome.setItemCost(List.of(new ItemStack(Material.DIRT, 3)));
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.contains("Pay $100"), text);
        assertTrue(text.contains("Item MISS:3 x "), text);
    }

    @Test
    void testChangeDescriptionMultipleItems() {
        noCustomDescription();
        when(mockPlayer.getGameMode()).thenReturn(GameMode.CREATIVE);
        biome.setCostMode(BiomesObject.CostMode.PER_BLOCK);
        biome.setItemCost(List.of(new ItemStack(Material.DIRT, 3), new ItemStack(Material.STONE, 2)));
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertTrue(text.contains("Per block"), text);
        assertTrue(text.contains("Items:\n- HAS:3 x "), text);
        assertTrue(text.contains("- HAS:2 x "), text);
    }

    @Test
    void testChangeDescriptionWithoutCostHasNoMode() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        unlockAndPurchase();

        String text = panel.generateBiomesDescription(biome, target);

        assertFalse(text.contains("Static"), text);
        assertFalse(text.contains("Pay"), text);
    }

    @Test
    void testChangeDescriptionWithoutIslandData() {
        noCustomDescription();
        when(addon.isEconomyProvided()).thenReturn(true);
        biome.setCost(40.0);

        // No target: no island data, nothing to unlock
        String text = panel.generateBiomesDescription(biome, null);

        assertTrue(text.contains("Pay $40"), text);
        assertFalse(text.contains("Used"), text);
    }

    // ---------------------------------------------------------------------
    // Bundle description
    // ---------------------------------------------------------------------

    @Test
    void testBundleDescription() {
        translate(BUNDLE + "lore", "[description]\n[biomes]\n[permission]");
        translate(BUNDLE + "permission", "Perm for [id] in [gamemode]");
        translate(BUNDLE + "title", "Biomes:");
        translate(BUNDLE + "value", "- [biome]");
        BiomesBundleObject bundle = new BiomesBundleObject();
        bundle.setUniqueId("bskyblock_starter");
        bundle.setDescription(List.of("Starter bundle"));
        bundle.setBiomeObjects(new java.util.TreeSet<>(Set.of("bskyblock_plains", "bskyblock_missing")));
        when(manager.getBiomeByID("bskyblock_plains")).thenReturn(biome);

        String text = panel.generateBundleDescription(bundle);

        assertEquals("Starter bundle\nBiomes:\n- Plains\nPerm for bskyblock_starter in ", text);
    }

    @Test
    void testDummyBundleHasNoPermissionAndNoBiomes() {
        translate(BUNDLE + "lore", "[description]\n[biomes]\n[permission]");
        translate(BUNDLE + "permission", "Perm for [id]");
        translate(BUNDLE + "no-biomes", "No biomes");
        Set<String> saved = BiomesBundleObject.dummyBundle.getBiomeObjects();
        try {
            BiomesBundleObject.dummyBundle.setBiomeObjects(new java.util.HashSet<>());

            String text = panel.generateBundleDescription(BiomesBundleObject.dummyBundle);

            assertTrue(text.contains("No biomes"), text);
            assertFalse(text.contains("Perm for"), text);
        } finally {
            BiomesBundleObject.dummyBundle.setBiomeObjects(saved);
        }
    }

    // ---------------------------------------------------------------------
    // Buttons and commands
    // ---------------------------------------------------------------------

    @Test
    void testQuitButtonOfRootPanelClosesInventory() {
        PanelItem quit = panel.returnButton;
        assertEquals("biomes.gui.buttons.quit.name", quit.getName());

        quit.getClickHandler().orElseThrow().onClick(null, user, ClickType.LEFT, 0);

        verify(mockPlayer).closeInventory();
    }

    @Test
    void testReturnButtonOfChildPanelRebuildsParent() {
        TestCommonPanel child = new TestCommonPanel(panel);
        PanelItem back = child.returnButton;
        assertEquals("biomes.gui.buttons.return.name", back.getName());

        back.getClickHandler().orElseThrow().onClick(null, user, ClickType.LEFT, 0);

        assertEquals(1, panel.getBuilds());
        verify(mockPlayer, never()).closeInventory();
    }

    @Test
    void testReopenBuildsPanel() {
        CommonPanel.reopen(panel);
        CommonPanel.reopen(panel);

        assertEquals(2, panel.getBuilds());
    }

    @Test
    void testCommandButtonRunsCommandForMatchingClick() {
        ItemTemplateRecord template = new ItemTemplateRecord(new ItemStack(Material.COMPASS), "my.title",
                "my.description", null);
        template.addAction(new ItemTemplateRecord.ActionRecords(ClickType.LEFT, "COMMAND", "is go", "my.tip"));
        template.addAction(new ItemTemplateRecord.ActionRecords(ClickType.RIGHT, "OTHER", "ignored", null));

        PanelItem button = panel.createCommandButton(template, null);

        assertEquals("my.title", button.getName());
        assertEquals(Material.COMPASS, button.getItem().getType());
        assertEquals(List.of("my.description", "", "my.tip"), button.getDescription());

        button.getClickHandler().orElseThrow().onClick(null, user, ClickType.RIGHT, 0);
        verify(mockPlayer, never()).performCommand(anyString());

        button.getClickHandler().orElseThrow().onClick(null, user, ClickType.LEFT, 0);
        verify(mockPlayer).closeInventory();
        verify(mockPlayer).performCommand("is go");
    }

    @Test
    void testCommandButtonWithoutTooltips() {
        ItemTemplateRecord template = new ItemTemplateRecord(null, null, null, null);
        template.addAction(new ItemTemplateRecord.ActionRecords(ClickType.LEFT, "COMMAND", "spawn", null));

        PanelItem button = panel.createCommandButton(template, null);

        assertTrue(button.getDescription().isEmpty(), button.getDescription().toString());
    }

    @Test
    void testCallAdminCommand() {
        settings.setAdminCommand("biomes admin");

        panel.callCommand(false, "set", List.of("bob", "bskyblock_plains"));

        verify(mockPlayer).closeInventory();
        verify(setCommand).execute(user, "set", List.of("bob", "bskyblock_plains"));
    }

    @Test
    void testCallCommandMissingAdminCommand() {
        settings.setAdminCommand("other");

        panel.callCommand(false, "set", List.of());

        verify(addon).logError("Could not find BiomesAddon main command that starts with: other");
        verify(setCommand, never()).execute(any(User.class), anyString(), anyList());
    }
}
