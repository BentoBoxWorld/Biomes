package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.panels.PanelListener;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link BundleEditPanel}.
 */
class BundleEditPanelTest extends AbstractAdminPanelTest {

    private static final int TAB_INFO = 3;
    private static final int TAB_BIOMES = 5;
    private static final int NAME = 13;
    private static final int ICON = 11;
    private static final int DESCRIPTION = 14;
    private static final int PERMISSION = 20;
    private static final int FIRST_ELEMENT = 10;
    private static final int SECOND_ELEMENT = 11;
    private static final int ADD = 39;
    private static final int REMOVE = 41;
    private static final int RETURN = 44;

    private BiomesBundleObject bundle;
    private BiomesObject plains;
    private BiomesObject desert;
    private BiomesObject forest;
    private MockedStatic<ConversationUtils> conversation;

    private static BiomesObject biome(String id, String name, Biome vanilla, int order) {
        BiomesObject b = new BiomesObject();
        b.setUniqueId(id);
        b.setFriendlyName(name);
        b.setBiome(vanilla);
        b.setEnvironment(World.Environment.NORMAL);
        b.setOrder(order);
        return b;
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        plains = biome("bskyblock_plains", "Plains", Biome.PLAINS, 1);
        desert = biome("bskyblock_desert", "Desert", Biome.DESERT, 2);
        forest = biome("bskyblock_forest", "Forest", Biome.FOREST, 3);
        when(manager.getBiomeByID("bskyblock_plains")).thenReturn(plains);
        when(manager.getBiomeByID("bskyblock_desert")).thenReturn(desert);
        when(manager.getBiomeByID("bskyblock_forest")).thenReturn(forest);
        when(manager.getBiomes(panelWorld)).thenReturn(List.of(plains, desert, forest));

        bundle = new BiomesBundleObject();
        bundle.setUniqueId("bskyblock_starter");
        bundle.setFriendlyName("Starter");
        bundle.setBundleIcon(new ItemStack(Material.CHEST));
        bundle.setDescription(new ArrayList<>());
        bundle.setBiomeObjects(new HashSet<>(Set.of("bskyblock_desert", "bskyblock_plains", "missing_id")));

        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        BundleEditPanel.open(parent, bundle);
    }

    // ---------------------------------------------------------------------
    // Info tab
    // ---------------------------------------------------------------------

    @Test
    void testNullBundleSendsError() {
        BundleEditPanel.open(parent, null);
        assertNull(openPanel());
        verify(mockPlayer).sendMessage(any(net.kyori.adventure.text.Component.class));
    }

    @Test
    void testOpenInfoTab() {
        translation(Constants.TITLE + "edit-bundle", "Edit [bundle]");
        open();
        assertEquals("Edit Starter", openPanel().getName());
        assertTrue(item(TAB_INFO).isGlow());
        assertFalse(item(TAB_BIOMES).isGlow());
        assertEquals(Material.NAME_TAG, item(NAME).getItem().getType());
        assertEquals(Material.CHEST, item(ICON).getItem().getType());
        assertEquals(Material.WRITTEN_BOOK, item(DESCRIPTION).getItem().getType());
        assertEquals(Material.REDSTONE_TORCH, item(PERMISSION).getItem().getType());
        assertEquals(Material.OAK_DOOR, item(RETURN).getItem().getType());
        assertTrue(openPanel().getListener().isPresent());
        // Add/remove buttons are not shown on the info tab, only the border
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(ADD).getItem().getType());
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(REMOVE).getItem().getType());
    }

    @Test
    void testInfoDescriptionsShowValues() {
        bundle.setDescription(List.of("bundle line"));
        translation(button("bundle_name.value"), "Name: [bundle]");
        translation(button("bundle_permission.value"), "perm [gamemode].biomes.bundle.[id]");
        open();
        assertTrue(description(NAME).contains("Name: Starter"));
        assertTrue(description(DESCRIPTION).contains("bundle line"));
        assertTrue(description(PERMISSION).contains("perm " + GAMEMODE + ".biomes.bundle.bskyblock_starter"));
    }

    @Test
    void testEmptyDescription() {
        translation(button("bundle_description.none"), "NO-DESC");
        open();
        assertTrue(description(DESCRIPTION).contains("NO-DESC"));
    }

    @Test
    void testPermissionButtonDoesNothing() {
        open();
        assertTrue(click(PERMISSION));
        verify(manager, never()).saveBundle(any());
        conversation.verifyNoInteractions();
    }

    @Test
    @SuppressWarnings("unchecked")
    void testNameInput() {
        open();
        click(NAME);
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringInput(captor.capture(), any(User.class),
                anyString(), anyString(), eq("Starter")));
        captor.getValue().accept(null);
        assertEquals("Starter", bundle.getFriendlyName());
        verify(manager, never()).saveBundle(any());
        captor.getValue().accept("Advanced");
        assertEquals("Advanced", bundle.getFriendlyName());
        verify(manager).saveBundle(bundle);
    }

    @Test
    @SuppressWarnings("unchecked")
    void testDescriptionInput() {
        bundle.setDescription(List.of("old"));
        open();
        click(DESCRIPTION);
        ArgumentCaptor<Consumer<List<String>>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringListInput(captor.capture(), any(User.class),
                anyString(), anyString(), eq(List.of("old"))));
        captor.getValue().accept(null);
        assertEquals(List.of("old"), bundle.getDescription());
        verify(manager, never()).saveBundle(any());
        captor.getValue().accept(List.of("new"));
        assertEquals(List.of("new"), bundle.getDescription());
        verify(manager).saveBundle(bundle);
    }

    @Test
    void testIconClickTogglesSelection() {
        open();
        Inventory inventory = openPanel().getInventory();
        org.mockito.Mockito.clearInvocations(inventory);
        click(ICON);
        // Item refreshed in place
        verify(inventory).setItem(eq(ICON), any(ItemStack.class));
        // A rebuilt panel now shows the icon as selected
        click(TAB_INFO);
        assertTrue(item(ICON).isGlow());
        assertTrue(description(ICON).contains(Constants.TIPS + "click-on-item"));
        click(ICON);
        click(TAB_INFO);
        assertFalse(item(ICON).isGlow());
        assertTrue(description(ICON).contains(Constants.TIPS + "click-to-change"));
    }

    private InventoryClickEvent clickEvent(ItemStack current, int rawSlot, Inventory inventory) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getCurrentItem()).thenReturn(current);
        when(event.getRawSlot()).thenReturn(rawSlot);
        when(event.getInventory()).thenReturn(inventory);
        return event;
    }

    @Test
    void testIconChangerSetsIcon() {
        open();
        click(ICON);
        PanelListener listener = openPanel().getListener().orElseThrow();
        Inventory inventory = mock(Inventory.class);
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.EMERALD), 60, inventory));
        assertEquals(Material.EMERALD, bundle.getBundleIcon().getType());
        verify(manager).saveBundle(bundle);
        verify(inventory).setItem(eq(ICON), any(ItemStack.class));
        // Selection was cleared
        click(TAB_INFO);
        assertFalse(item(ICON).isGlow());
        assertEquals(Material.EMERALD, item(ICON).getItem().getType());
    }

    @Test
    void testIconChangerIgnoredWithoutSelection() {
        open();
        PanelListener listener = openPanel().getListener().orElseThrow();
        Inventory inventory = mock(Inventory.class);
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.EMERALD), 60, inventory));
        click(ICON);
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.EMERALD), 20, inventory));
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.AIR), 60, inventory));
        listener.onInventoryClick(user, clickEvent(null, 60, inventory));
        listener.onInventoryClose(null);
        listener.setup();
        assertEquals(Material.CHEST, bundle.getBundleIcon().getType());
        verify(manager, never()).saveBundle(any());
    }

    @Test
    void testReturnButton() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    // ---------------------------------------------------------------------
    // Biomes tab
    // ---------------------------------------------------------------------

    @Test
    void testBiomesTabListsBundleBiomesSorted() {
        open();
        click(TAB_BIOMES);
        assertTrue(item(TAB_BIOMES).isGlow());
        assertFalse(item(TAB_INFO).isGlow());
        // Sorted by order: plains (1), desert (2); the missing id is skipped
        assertEquals("Plains", item(FIRST_ELEMENT).getName());
        assertEquals("Desert", item(SECOND_ELEMENT).getName());
        assertFalse(items().containsKey(12));
        assertEquals(Material.WRITABLE_BOOK, item(ADD).getItem().getType());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
        assertFalse(item(REMOVE).isGlow());
        assertTrue(description(REMOVE).contains(Constants.TIPS + "select-before"));
        assertFalse(openPanel().getListener().isPresent());
    }

    @Test
    void testSelectElementEnablesRemove() {
        translation(button("remove_bundle_biome.value"), "- [biome]");
        open();
        click(TAB_BIOMES);
        assertFalse(item(FIRST_ELEMENT).isGlow());
        assertTrue(description(FIRST_ELEMENT).contains(Constants.TIPS + "click-to-select"));
        click(FIRST_ELEMENT);
        assertTrue(item(FIRST_ELEMENT).isGlow());
        assertTrue(description(FIRST_ELEMENT).contains(Constants.DESCRIPTIONS + "selected"));
        assertTrue(description(FIRST_ELEMENT).contains(Constants.TIPS + "click-to-deselect"));
        assertEquals(Material.LAVA_BUCKET, item(REMOVE).getItem().getType());
        assertTrue(item(REMOVE).isGlow());
        assertTrue(description(REMOVE).contains("- Plains"));
        // Deselect
        click(FIRST_ELEMENT);
        assertFalse(item(FIRST_ELEMENT).isGlow());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
    }

    @Test
    void testRemoveSelectedBiome() {
        open();
        click(TAB_BIOMES);
        click(FIRST_ELEMENT); // plains
        click(REMOVE);
        assertFalse(bundle.getBiomeObjects().contains("bskyblock_plains"));
        assertTrue(bundle.getBiomeObjects().contains("bskyblock_desert"));
        assertEquals("Desert", item(FIRST_ELEMENT).getName());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
    }

    @Test
    void testRemoveWithoutSelectionDoesNothing() {
        open();
        click(TAB_BIOMES);
        assertTrue(click(REMOVE));
        assertEquals(3, bundle.getBiomeObjects().size());
    }

    @Test
    void testAddModeListsOtherBiomes() {
        open();
        click(TAB_BIOMES);
        click(ADD);
        // ADD mode hides the header and the remove button
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(TAB_INFO).getItem().getType());
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(TAB_BIOMES).getItem().getType());
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(REMOVE).getItem().getType());
        // Only forest is not yet in the bundle
        assertEquals("Forest", item(FIRST_ELEMENT).getName());
        assertFalse(items().containsKey(SECOND_ELEMENT));
        assertFalse(item(ADD).isGlow());
        assertTrue(description(ADD).contains(Constants.TIPS + "select-before"));
    }

    @Test
    void testAddSelectedBiome() {
        translation(button("add_bundle_biome.value"), "+ [biome]");
        open();
        click(TAB_BIOMES);
        click(ADD);
        click(FIRST_ELEMENT); // forest
        assertTrue(item(ADD).isGlow());
        assertTrue(description(ADD).contains("+ Forest"));
        assertTrue(description(ADD).contains(Constants.TIPS + "click-to-add"));
        click(ADD);
        assertTrue(bundle.getBiomeObjects().contains("bskyblock_forest"));
        // Back in VIEW mode with header and remove button
        assertTrue(item(TAB_BIOMES).isGlow());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
        assertEquals("Forest", item(12).getName());
    }

    @Test
    void testAddModeCancelledWithoutSelection() {
        open();
        click(TAB_BIOMES);
        click(ADD);
        click(ADD);
        assertEquals(3, bundle.getBiomeObjects().size());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
    }

    @Test
    void testSwitchingToInfoClearsSelection() {
        open();
        click(TAB_BIOMES);
        click(FIRST_ELEMENT);
        click(TAB_INFO);
        click(TAB_BIOMES);
        assertFalse(item(FIRST_ELEMENT).isGlow());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
    }

    @Test
    void testPagingWithManyBiomes() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 25; i++) {
            String id = "bskyblock_b" + i;
            ids.add(id);
            when(manager.getBiomeByID(id)).thenReturn(biome(id, String.format("B%02d", i), Biome.PLAINS, i));
        }
        bundle.setBiomeObjects(ids);
        open();
        click(TAB_BIOMES);
        assertEquals("B00", item(FIRST_ELEMENT).getName());
        // next page button and search button
        assertEquals(Material.OAK_SIGN, item(26).getItem().getType());
        assertEquals(Material.ANVIL, item(40).getItem().getType());
        click(26);
        assertEquals("B21", item(FIRST_ELEMENT).getName());
        assertEquals(Material.OAK_SIGN, item(18).getItem().getType());
        click(18);
        assertEquals("B00", item(FIRST_ELEMENT).getName());
    }

    // ---------------------------------------------------------------------
    // Fixed bugs
    // ---------------------------------------------------------------------

    @Test
    void testAddingBiomesSavesBundle() {
        open();
        click(TAB_BIOMES);
        click(ADD);
        click(FIRST_ELEMENT); // forest
        click(ADD);
        verify(manager).saveBundle(bundle);
        assertTrue(bundle.getBiomeObjects().contains("bskyblock_forest"));
    }

    @Test
    void testLeavingAddModeWithoutSelectionDoesNotSave() {
        open();
        click(TAB_BIOMES);
        click(ADD);
        click(ADD);
        verify(manager, never()).saveBundle(any());
    }

    @Test
    void testRemovingBiomesSavesBundle() {
        open();
        click(TAB_BIOMES);
        click(FIRST_ELEMENT); // plains
        click(REMOVE);
        verify(manager).saveBundle(bundle);
        assertFalse(bundle.getBiomeObjects().contains("bskyblock_plains"));
    }
}
