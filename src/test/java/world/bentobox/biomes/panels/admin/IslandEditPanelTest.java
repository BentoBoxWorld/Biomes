package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import com.google.common.collect.ImmutableSet;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.user.AdvancedPanel;
import world.bentobox.biomes.panels.util.BundleSelector;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link IslandEditPanel}.
 */
class IslandEditPanelTest extends AbstractAdminPanelTest {

    private static final int ISLAND_NAME = 1;
    private static final int ISLAND_BUNDLE = 3;
    private static final int OWNER_BUNDLE = 4;
    private static final int RESET = 8;
    private static final int FIRST = 10;
    private static final int SECOND = 11;
    private static final int RETURN = 44;

    private BiomesIslandDataObject islandData;
    private BiomesObject plains;
    private BiomesObject desert;
    private BiomesBundleObject starter;
    private UUID memberId;
    private MockedStatic<ConversationUtils> conversation;

    private static BiomesObject biome(String id, String name, Biome vanilla) {
        BiomesObject b = new BiomesObject();
        b.setUniqueId(id);
        b.setFriendlyName(name);
        b.setBiome(vanilla);
        b.setEnvironment(World.Environment.NORMAL);
        b.setIcon(new ItemStack(Material.GRASS_BLOCK));
        return b;
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        memberId = UUID.randomUUID();
        islandData = new BiomesIslandDataObject();
        islandData.setUniqueId("island-1");
        plains = biome("bskyblock_plains", "Plains", Biome.PLAINS);
        desert = biome("bskyblock_desert", "Desert", Biome.DESERT);
        starter = new BiomesBundleObject();
        starter.setUniqueId("bskyblock_starter");
        starter.setFriendlyName("Starter");
        starter.setBundleIcon(new ItemStack(Material.CHEST));

        when(island.getName()).thenReturn("Paradise");
        when(island.getUniqueId()).thenReturn("island-1");
        when(island.getOwner()).thenReturn(uuid);
        when(island.getMemberSet()).thenReturn(ImmutableSet.of(uuid, memberId));
        when(playersManager.getName(uuid)).thenReturn("tastybento");
        when(playersManager.getName(memberId)).thenReturn("member");

        when(manager.getIslandData(island)).thenReturn(islandData);
        when(manager.getIslandBiomes(panelWorld, islandData)).thenReturn(List.of(plains, desert));
        when(manager.getBundleById("bskyblock_starter")).thenReturn(starter);
        // Free biomes: unlocked means purchased
        when(manager.isPurchased(any(), any())).thenAnswer(inv -> {
            BiomesIslandDataObject data = inv.getArgument(0);
            BiomesObject b = inv.getArgument(1);
            return data.isPurchased(b);
        });
        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        IslandEditPanel.open(parent, island);
    }

    @Test
    void testNoIslandDataSendsError() {
        when(manager.getIslandData(island)).thenReturn(null);
        open();
        assertNull(openPanel());
        verify(mockPlayer).sendMessage(any(net.kyori.adventure.text.Component.class));
    }

    @Test
    void testOpenLayout() {
        translation(Constants.TITLE + "edit-island", "Edit [island]");
        translation(button("island_name.name"), "Island [name]");
        open();
        assertEquals("Edit Paradise", openPanel().getName());
        assertEquals("Island Paradise", item(ISLAND_NAME).getName());
        assertEquals(Material.NAME_TAG, item(ISLAND_NAME).getItem().getType());
        assertEquals(Material.NAME_TAG, item(ISLAND_BUNDLE).getItem().getType());
        assertEquals(Material.STRUCTURE_VOID, item(OWNER_BUNDLE).getItem().getType());
        assertEquals(Material.OBSERVER, item(RESET).getItem().getType());
        assertEquals("Plains", item(FIRST).getName());
        assertEquals("Desert", item(SECOND).getName());
        assertEquals(Material.OAK_DOOR, item(RETURN).getItem().getType());
    }

    @Test
    void testTitleFallsBackToOwnerName() {
        when(island.getName()).thenReturn("");
        translation(Constants.DESCRIPTIONS + "island-owner", "[player]'s island");
        translation(Constants.TITLE + "edit-island", "Edit [island]");
        open();
        assertEquals("Edit tastybento's island", openPanel().getName());
    }

    @Test
    void testTitleFallsBackToUnknownOwner() {
        when(island.getName()).thenReturn(null);
        when(island.getOwner()).thenReturn(null);
        when(island.getMemberSet()).thenReturn(ImmutableSet.of());
        when(playersManager.getName(null)).thenReturn("");
        translation(Constants.DESCRIPTIONS + "island-owner", "[player]'s island");
        translation(Constants.DESCRIPTIONS + "unknown", "Nobody");
        translation(Constants.TITLE + "edit-island", "Edit [island]");
        translation(button("island_name.owner"), "Owner: [player]");
        translation(button("island_name.description"), "[owner]");
        open();
        assertEquals("Edit Nobody's island", openPanel().getName());
        assertTrue(description(ISLAND_NAME).contains("Owner: Nobody"));
    }

    @Test
    void testIslandNameDescriptionListsMembers() {
        translation(button("island_name.owner"), "Owner: [player]");
        translation(button("island_name.value"), "Member: [player]");
        translation(button("island_name.description"), "[owner]|[members]|ID [id]");
        open();
        String desc = description(ISLAND_NAME);
        assertTrue(desc.contains("Owner: tastybento"), desc);
        assertTrue(desc.contains("Member: member"), desc);
        assertFalse(desc.contains("Member: tastybento"), desc);
        assertTrue(desc.contains("ID island-1"), desc);
    }

    @Test
    void testIslandBundleShown() {
        islandData.setIslandBundle("bskyblock_starter");
        translation(button("island_bundle.value"), "Bundle: [bundle]");
        open();
        assertEquals(Material.CHEST, item(ISLAND_BUNDLE).getItem().getType());
        assertTrue(description(ISLAND_BUNDLE).contains("Bundle: Starter"));
    }

    @Test
    void testOwnerBundleOverridesIslandBundle() {
        islandData.setIslandBundle("bskyblock_starter");
        islandData.setOwnerBundle("bskyblock_starter");
        translation(button("island_bundle.overwritten"), "OVERWRITTEN");
        translation(button("owner_bundle.value"), "Owner bundle: [bundle]");
        open();
        assertEquals(Material.STRUCTURE_VOID, item(ISLAND_BUNDLE).getItem().getType());
        assertTrue(description(ISLAND_BUNDLE).contains("OVERWRITTEN"));
        assertEquals(Material.CHEST, item(OWNER_BUNDLE).getItem().getType());
        assertTrue(description(OWNER_BUNDLE).contains("Owner bundle: Starter"));
    }

    @Test
    void testNameAndOwnerBundleClicksDoNothing() {
        open();
        assertTrue(click(ISLAND_NAME));
        assertTrue(click(OWNER_BUNDLE));
        verify(manager, never()).saveIslandData(any());
    }

    @SuppressWarnings("unchecked")
    private Consumer<BiomesBundleObject> captureBundleSelector(MockedStatic<BundleSelector> selector,
            BiomesBundleObject expectedCurrent) {
        ArgumentCaptor<Consumer<BiomesBundleObject>> captor = ArgumentCaptor.forClass(Consumer.class);
        if (expectedCurrent == null) {
            selector.verify(() -> BundleSelector.open(any(IslandEditPanel.class), isNull(), captor.capture()));
        } else {
            selector.verify(() -> BundleSelector.open(any(IslandEditPanel.class), eq(expectedCurrent),
                    captor.capture()));
        }
        return captor.getValue();
    }

    @Test
    void testIslandBundleSelectSetsBundle() {
        when(manager.getIslandBiomes(panelWorld, islandData)).thenReturn(List.of(plains, desert), List.of(plains));
        try (MockedStatic<BundleSelector> selector = mockStatic(BundleSelector.class)) {
            open();
            click(ISLAND_BUNDLE);
            captureBundleSelector(selector, null).accept(starter);
        }
        assertEquals("bskyblock_starter", islandData.getIslandBundle());
        verify(manager).saveIslandData(islandData);
        // Element list refreshed from the manager
        assertEquals("Plains", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
    }

    @Test
    void testIslandBundleSelectDummyClearsBundle() {
        islandData.setIslandBundle("bskyblock_starter");
        try (MockedStatic<BundleSelector> selector = mockStatic(BundleSelector.class)) {
            open();
            click(ISLAND_BUNDLE);
            Consumer<BiomesBundleObject> consumer = captureBundleSelector(selector, starter);
            consumer.accept(BiomesBundleObject.dummyBundle);
            assertNull(islandData.getIslandBundle());
            islandData.setIslandBundle("bskyblock_starter");
            consumer.accept(null);
            assertNull(islandData.getIslandBundle());
        }
        verify(manager, times(2)).saveIslandData(islandData);
    }

    @Test
    void testResetToDefault() {
        islandData.setIslandBundle("bskyblock_starter");
        islandData.unlockBiome(plains);
        islandData.purchaseBiome(plains);
        islandData.adjustBiomeChangeCounter(plains, 4);
        open();
        click(RESET);
        assertNull(islandData.getIslandBundle());
        assertTrue(islandData.getUnlockedBiomes().isEmpty());
        assertTrue(islandData.getPurchasedBiomes().isEmpty());
        assertEquals(0, islandData.getBiomeChangeCounter(plains));
        verify(manager).saveIslandData(islandData);
    }

    @Test
    void testReturnButton() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    // ---------------------------------------------------------------------
    // Elements
    // ---------------------------------------------------------------------

    @Test
    void testLockedBiomeRightClickUnlocks() {
        open();
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-unlock"));
        click(FIRST, ClickType.RIGHT);
        assertTrue(islandData.isUnlocked(plains));
        assertFalse(islandData.isPurchased(plains));
        verify(manager).saveIslandData(islandData);
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-buy"));
    }

    @Test
    void testUnlockedBiomeRightClickPurchases() {
        islandData.unlockBiome(plains);
        open();
        click(FIRST, ClickType.RIGHT);
        assertTrue(islandData.isPurchased(plains));
        verify(manager).saveIslandData(islandData);
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-change"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testPurchasedBiomeRightClickAdjustsCounter() {
        islandData.unlockBiome(plains);
        islandData.purchaseBiome(plains);
        open();
        click(FIRST, ClickType.RIGHT);
        ArgumentCaptor<Consumer<Number>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createNumericInput(captor.capture(), any(User.class),
                anyString(), eq(0), eq(Integer.MAX_VALUE)));
        captor.getValue().accept(null);
        verify(manager, never()).saveIslandData(any());
        captor.getValue().accept(6);
        assertEquals(6, islandData.getBiomeChangeCounter(plains));
        verify(manager).saveIslandData(islandData);
    }

    @Test
    void testLeftClickOpensAdvancedPanelForOwner() {
        try (MockedStatic<AdvancedPanel> advanced = mockStatic(AdvancedPanel.class)) {
            open();
            click(SECOND, ClickType.LEFT);
            advanced.verify(() -> AdvancedPanel.open(any(IslandEditPanel.class), eq(desert), eq(user)));
        }
        verify(manager, never()).saveIslandData(any());
    }

    @Test
    void testPagingOverManyBiomes() {
        List<BiomesObject> many = new java.util.ArrayList<>();
        for (int i = 0; i < 23; i++) {
            many.add(biome("bskyblock_b" + i, "B" + i, Biome.FOREST));
        }
        when(manager.getIslandBiomes(panelWorld, islandData)).thenReturn(many);
        open();
        assertEquals(Material.OAK_SIGN, item(26).getItem().getType());
        click(26);
        assertEquals("B21", item(FIRST).getName());
        assertEquals("B22", item(SECOND).getName());
    }

    @Test
    void testSingleMemberIslandHasNoMemberList() {
        // Island owned by another player with no other members
        UUID other = UUID.randomUUID();
        Player otherPlayer = mock(Player.class);
        when(otherPlayer.getUniqueId()).thenReturn(other);
        when(otherPlayer.getName()).thenReturn("other");
        User.getInstance(otherPlayer);
        when(island.getOwner()).thenReturn(other);
        when(island.getMemberSet()).thenReturn(ImmutableSet.of(other));
        when(playersManager.getName(other)).thenReturn("other");
        translation(button("island_name.owner"), "Owner: [player]");
        translation(button("island_name.description"), "[owner][members]");
        open();
        assertEquals("Owner: other", description(ISLAND_NAME));
    }

    // ---------------------------------------------------------------------
    // Fixed bugs
    // ---------------------------------------------------------------------

    @Test
    void testFreeUnlockedBiomeTooltipMatchesClick() {
        // Unlocked biome without a price counts as purchased by the manager
        islandData.unlockBiome(plains);
        when(manager.isPurchased(islandData, plains)).thenReturn(true);
        open();
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-change"));
        assertFalse(description(FIRST).contains(Constants.TIPS + "right-click-to-buy"));
        click(FIRST, ClickType.RIGHT);
        // The click opens the change counter input rather than purchasing
        conversation.verify(() -> ConversationUtils.createNumericInput(any(), any(User.class), anyString(),
                eq(0), eq(Integer.MAX_VALUE)));
        assertFalse(islandData.isPurchased(plains));
    }
}
