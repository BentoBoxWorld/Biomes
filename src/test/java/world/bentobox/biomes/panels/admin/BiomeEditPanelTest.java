package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.panels.PanelListener;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.database.objects.BiomesObject.CostMode;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.util.BiomeSelector;
import world.bentobox.biomes.panels.util.EnvironmentSelector;
import world.bentobox.biomes.panels.util.ItemSelector;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link BiomeEditPanel}.
 */
class BiomeEditPanelTest extends AbstractAdminPanelTest {

    // Slots used by the panel.
    private static final int TAB_PROPERTIES = 2;
    private static final int TAB_UNLOCK = 4;
    private static final int TAB_CHANGE = 6;
    private static final int BIOME = 19;
    private static final int ENVIRONMENT = 28;
    private static final int NAME = 11;
    private static final int ICON = 20;
    private static final int DESCRIPTION = 29;
    private static final int ORDER = 21;
    private static final int DEPLOYED = 25;
    private static final int UNLOCK_COST = 12;
    private static final int UNLOCK_ITEMS = 21;
    private static final int UNLOCK_LEVEL = 14;
    private static final int UNLOCK_PERMISSIONS = 23;
    private static final int CHANGE_COST = 12;
    private static final int CHANGE_ITEMS = 21;
    private static final int CHANGE_TYPE = 10;
    private static final int CHANGE_INCREMENT = 19;
    private static final int RETURN = 44;

    private BiomesObject biome;
    private MockedStatic<ConversationUtils> conversation;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        biome = new BiomesObject();
        biome.setUniqueId("bskyblock_plains");
        biome.setFriendlyName("Lovely Plains");
        biome.setBiome(Biome.PLAINS);
        biome.setEnvironment(World.Environment.NORMAL);
        biome.setOrder(3);
        biome.setIcon(new ItemStack(Material.GRASS_BLOCK));
        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        BiomeEditPanel.open(parent, biome);
    }

    // ---------------------------------------------------------------------
    // Layout
    // ---------------------------------------------------------------------

    @Test
    void testOpenShowsPropertiesTab() {
        open();
        // Properties tab selected by default
        assertTrue(item(TAB_PROPERTIES).isGlow());
        assertFalse(item(TAB_UNLOCK).isGlow());
        assertFalse(item(TAB_CHANGE).isGlow());
        assertEquals(Material.CRAFTING_TABLE, item(TAB_PROPERTIES).getItem().getType());
        assertEquals(Material.DROPPER, item(TAB_UNLOCK).getItem().getType());
        assertEquals(Material.HOPPER, item(TAB_CHANGE).getItem().getType());
        // Properties buttons
        assertEquals(Material.WATER_BUCKET, item(BIOME).getItem().getType());
        assertEquals(Material.DROPPER, item(ENVIRONMENT).getItem().getType());
        assertEquals(Material.NAME_TAG, item(NAME).getItem().getType());
        assertEquals(Material.GRASS_BLOCK, item(ICON).getItem().getType());
        assertEquals(Material.WRITTEN_BOOK, item(DESCRIPTION).getItem().getType());
        assertEquals(Material.HOPPER, item(ORDER).getItem().getType());
        assertEquals(Material.LEVER, item(DEPLOYED).getItem().getType());
        assertEquals(Material.OAK_DOOR, item(RETURN).getItem().getType());
        // Properties tab has an icon listener
        assertTrue(openPanel().getListener().isPresent());
    }

    @Test
    void testTitleContainsFriendlyName() {
        translation(Constants.TITLE + "edit-biome", "Edit [biome]");
        open();
        assertEquals("Edit Lovely Plains", openPanel().getName());
    }

    @Test
    void testNameButtonShowsCurrentName() {
        translation(button("name.value"), "Name: [name]");
        open();
        assertTrue(description(NAME).contains("Name: Lovely Plains"));
    }

    @Test
    void testBiomeButtonShowsBiomeId() {
        translation(button("biome.value"), "ID: [id]");
        open();
        assertTrue(description(BIOME).contains("ID: PLAINS"));
    }

    @Test
    void testOrderButtonShowsOrder() {
        translation(button("order.value"), "Order: [number]");
        open();
        assertTrue(description(ORDER).contains("Order: 3"));
    }

    @Test
    void testDeployedButtonShowsState() {
        biome.setDeployed(true);
        translation(button("deployed.enabled"), "DEPLOYED-ON");
        open();
        assertTrue(item(DEPLOYED).isGlow());
        assertTrue(description(DEPLOYED).contains("DEPLOYED-ON"));
    }

    @Test
    void testDeployedButtonNotDeployed() {
        translation(button("deployed.disabled"), "DEPLOYED-OFF");
        open();
        assertFalse(item(DEPLOYED).isGlow());
        assertTrue(description(DEPLOYED).contains("DEPLOYED-OFF"));
    }

    @Test
    void testEnvironmentButtonMarksCurrentEnvironment() {
        biome.setEnvironment(World.Environment.NETHER);
        translation(button("environment.enabled"), "[ON]");
        translation(button("environment.disabled"), "[OFF]");
        open();
        List<String> desc = item(ENVIRONMENT).getDescription();
        long on = desc.stream().filter(s -> s.startsWith("[ON]")).count();
        long off = desc.stream().filter(s -> s.startsWith("[OFF]")).count();
        assertEquals(1, on);
        assertEquals(2, off);
    }

    @Test
    void testDescriptionButtonEmpty() {
        translation(button("description.none"), "NO-DESCRIPTION");
        open();
        assertTrue(description(DESCRIPTION).contains("NO-DESCRIPTION"));
        assertFalse(description(DESCRIPTION).contains(Constants.TIPS + "shift-click-to-reset"));
    }

    @Test
    void testDescriptionButtonWithLines() {
        biome.setDescription(List.of("first line", "second line"));
        open();
        String desc = description(DESCRIPTION);
        assertTrue(desc.contains("first line"));
        assertTrue(desc.contains("second line"));
        assertTrue(desc.contains(Constants.TIPS + "shift-click-to-reset"));
    }

    // ---------------------------------------------------------------------
    // Tabs
    // ---------------------------------------------------------------------

    @Test
    void testUnlockTab() {
        open();
        click(TAB_UNLOCK);
        assertTrue(item(TAB_UNLOCK).isGlow());
        assertFalse(item(TAB_PROPERTIES).isGlow());
        // economy and level not provided -> barriers
        assertEquals(Material.BARRIER, item(UNLOCK_COST).getItem().getType());
        assertEquals(Material.BARRIER, item(UNLOCK_LEVEL).getItem().getType());
        assertEquals(Material.CHEST, item(UNLOCK_ITEMS).getItem().getType());
        assertEquals(Material.REDSTONE_LAMP, item(UNLOCK_PERMISSIONS).getItem().getType());
        // Properties buttons are gone
        assertFalse(items().containsKey(BIOME));
        assertFalse(openPanel().getListener().isPresent());
    }

    @Test
    void testUnlockTabWithProviders() {
        when(addon.isEconomyProvided()).thenReturn(true);
        when(addon.isLevelProvided()).thenReturn(true);
        biome.setUnlockLevel(5L);
        biome.setUnlockCost(12.5);
        translation(button("unlock_cost.value"), "Cost: [number]");
        translation(button("unlock_level.value"), "Level: [number]");
        open();
        click(TAB_UNLOCK);
        assertEquals(Material.GOLD_INGOT, item(UNLOCK_COST).getItem().getType());
        assertEquals(Material.BEACON, item(UNLOCK_LEVEL).getItem().getType());
        assertTrue(description(UNLOCK_LEVEL).contains("Level: 5"));
        assertTrue(description(UNLOCK_COST).contains("Cost: 12.5"));
    }

    @Test
    void testChangeTabStatic() {
        open();
        click(TAB_CHANGE);
        assertTrue(item(TAB_CHANGE).isGlow());
        assertEquals(Material.BARRIER, item(CHANGE_COST).getItem().getType());
        assertEquals(Material.CHEST, item(CHANGE_ITEMS).getItem().getType());
        assertEquals(Material.OBSIDIAN, item(CHANGE_TYPE).getItem().getType());
        // No increment for STATIC
        assertFalse(items().containsKey(CHANGE_INCREMENT));
    }

    @Test
    void testChangeTabPerUsageShowsIncrement() {
        biome.setCostMode(CostMode.PER_USAGE);
        biome.setCostIncrement(2.0);
        translation(button("change_increment.value"), "Inc: [number]");
        open();
        click(TAB_CHANGE);
        assertEquals(Material.OBSERVER, item(CHANGE_TYPE).getItem().getType());
        assertEquals(Material.REDSTONE_TORCH, item(CHANGE_INCREMENT).getItem().getType());
        assertTrue(description(CHANGE_INCREMENT).contains("Inc: 2"));
    }

    @Test
    void testChangeTabPerBlock() {
        biome.setCostMode(CostMode.PER_BLOCK);
        when(addon.isEconomyProvided()).thenReturn(true);
        open();
        click(TAB_CHANGE);
        assertEquals(Material.DIRT, item(CHANGE_TYPE).getItem().getType());
        assertEquals(Material.GOLD_INGOT, item(CHANGE_COST).getItem().getType());
    }

    @Test
    void testBackToPropertiesTab() {
        open();
        click(TAB_CHANGE);
        click(TAB_PROPERTIES);
        assertTrue(item(TAB_PROPERTIES).isGlow());
        assertTrue(items().containsKey(BIOME));
    }

    @Test
    void testReturnButtonRebuildsParent() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    // ---------------------------------------------------------------------
    // Properties handlers
    // ---------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private Consumer<String> captureStringInput(String expectedCurrent) {
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringInput(captor.capture(), any(User.class),
                anyString(), anyString(), eq(expectedCurrent)));
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private Consumer<List<String>> captureStringListInput(List<String> expectedCurrent) {
        ArgumentCaptor<Consumer<List<String>>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringListInput(captor.capture(), any(User.class),
                anyString(), anyString(), eq(expectedCurrent)));
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private Consumer<Number> captureNumericInput(Number min, Number max) {
        ArgumentCaptor<Consumer<Number>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createNumericInput(captor.capture(), any(User.class),
                anyString(), eq(min), eq(max)));
        return captor.getValue();
    }

    @Test
    void testNameInputPassesCurrentValueAndSaves() {
        open();
        click(NAME);
        Consumer<String> consumer = captureStringInput("Lovely Plains");
        consumer.accept("Sunny Plains");
        assertEquals("Sunny Plains", biome.getFriendlyName());
        verify(manager).saveBiome(biome);
        // panel was rebuilt with new name
        translation(button("name.value"), "Name: [name]");
        open();
        assertTrue(description(NAME).contains("Name: Sunny Plains"));
    }

    @Test
    void testNameInputCancelled() {
        open();
        click(NAME);
        captureStringInput("Lovely Plains").accept(null);
        assertEquals("Lovely Plains", biome.getFriendlyName());
        verify(manager, never()).saveBiome(any());
        // rebuilt
        assertTrue(items().containsKey(NAME));
    }

    @Test
    void testDescriptionInputPassesCurrentValueAndSaves() {
        biome.setDescription(new ArrayList<>(List.of("old")));
        open();
        click(DESCRIPTION, ClickType.LEFT);
        Consumer<List<String>> consumer = captureStringListInput(List.of("old"));
        consumer.accept(List.of("new 1", "new 2"));
        assertEquals(List.of("new 1", "new 2"), biome.getDescription());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testDescriptionInputCancelled() {
        biome.setDescription(new ArrayList<>(List.of("old")));
        open();
        click(DESCRIPTION);
        captureStringListInput(List.of("old")).accept(null);
        assertEquals(List.of("old"), biome.getDescription());
        verify(manager, never()).saveBiome(any());
    }

    @Test
    void testDescriptionShiftClickResets() {
        biome.setDescription(new ArrayList<>(List.of("old")));
        open();
        click(DESCRIPTION, ClickType.SHIFT_LEFT);
        assertTrue(biome.getDescription().isEmpty());
        verify(manager).saveBiome(biome);
        conversation.verifyNoInteractions();
    }

    @Test
    void testDescriptionShiftClickWhenEmptyOpensInput() {
        open();
        click(DESCRIPTION, ClickType.SHIFT_LEFT);
        captureStringListInput(Collections.emptyList());
        verify(manager, never()).saveBiome(any());
    }

    @Test
    void testOrderInput() {
        open();
        click(ORDER);
        Consumer<Number> consumer = captureNumericInput(0, 2000);
        consumer.accept(7);
        assertEquals(7, biome.getOrder());
        verify(manager).saveBiome(biome);
        translation(button("order.value"), "Order: [number]");
        open();
        assertTrue(description(ORDER).contains("Order: 7"));
    }

    @Test
    void testOrderInputCancelled() {
        open();
        click(ORDER);
        captureNumericInput(0, 2000).accept(null);
        assertEquals(3, biome.getOrder());
        verify(manager, never()).saveBiome(any());
    }

    @Test
    void testDeployedToggleValidBiome() {
        open();
        click(DEPLOYED);
        assertTrue(biome.isDeployed());
        verify(manager).saveBiome(biome);
        assertTrue(item(DEPLOYED).isGlow());
        click(DEPLOYED);
        assertFalse(biome.isDeployed());
        verify(manager, times(2)).saveBiome(biome);
    }

    @Test
    void testDeployedToggleInvalidBiome() {
        biome.setDeployed(true);
        open();
        // Keep the deploy handler, move to a tab that does not render the vanilla biome,
        // then make the biome invalid and use the handler.
        var deployHandler = item(DEPLOYED).getClickHandler().orElseThrow();
        click(TAB_UNLOCK);
        biome.setBiome(null);
        deployHandler.onClick(openPanel(), user, ClickType.LEFT, DEPLOYED);
        assertFalse(biome.isDeployed());
        verify(manager).saveBiome(biome);
        verify(mockPlayer).sendMessage(any(net.kyori.adventure.text.Component.class));
    }

    @Test
    void testBiomeSelectorSuccess() {
        try (MockedStatic<BiomeSelector> selector = mockStatic(BiomeSelector.class)) {
            open();
            click(BIOME);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, Biome>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> BiomeSelector.open(eq(user), eq(Set.of(Biome.PLAINS)), captor.capture()));
            captor.getValue().accept(true, Biome.DESERT);
            assertEquals(Biome.DESERT, biome.getBiome());
            verify(manager).saveBiome(biome);
        }
    }

    @Test
    void testBiomeSelectorCancelled() {
        try (MockedStatic<BiomeSelector> selector = mockStatic(BiomeSelector.class)) {
            open();
            click(BIOME);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, Biome>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> BiomeSelector.open(eq(user), any(), captor.capture()));
            captor.getValue().accept(false, Biome.DESERT);
            assertEquals(Biome.PLAINS, biome.getBiome());
            verify(manager, never()).saveBiome(any());
            assertTrue(items().containsKey(BIOME));
        }
    }

    @Test
    void testEnvironmentSelector() {
        try (MockedStatic<EnvironmentSelector> selector = mockStatic(EnvironmentSelector.class)) {
            open();
            click(ENVIRONMENT);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, World.Environment>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> EnvironmentSelector.open(eq(user), eq(World.Environment.NORMAL), captor.capture()));
            captor.getValue().accept(false, World.Environment.THE_END);
            assertEquals(World.Environment.NORMAL, biome.getEnvironment());
            verify(manager, never()).saveBiome(any());
            captor.getValue().accept(true, World.Environment.THE_END);
            assertEquals(World.Environment.THE_END, biome.getEnvironment());
            verify(manager).saveBiome(biome);
        }
    }

    @Test
    void testIconSelectionToggle() {
        open();
        assertFalse(item(ICON).isGlow());
        click(ICON);
        assertTrue(item(ICON).isGlow());
        assertTrue(description(ICON).contains(Constants.TIPS + "click-on-item"));
        click(ICON);
        assertFalse(item(ICON).isGlow());
        assertTrue(description(ICON).contains(Constants.TIPS + "click-to-change"));
    }

    private InventoryClickEvent clickEvent(ItemStack current, int rawSlot) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getCurrentItem()).thenReturn(current);
        when(event.getRawSlot()).thenReturn(rawSlot);
        return event;
    }

    @Test
    void testIconChangerSetsIconWhenSelected() {
        open();
        click(ICON);
        PanelListener listener = openPanel().getListener().orElseThrow();
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.DIAMOND), 50));
        assertEquals(Material.DIAMOND, biome.getIcon().getType());
        verify(manager).saveBiome(biome);
        // Selection cleared, panel rebuilt with new icon
        assertFalse(item(ICON).isGlow());
        assertEquals(Material.DIAMOND, item(ICON).getItem().getType());
    }

    @Test
    void testIconChangerIgnoredWhenNotSelected() {
        open();
        PanelListener listener = openPanel().getListener().orElseThrow();
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.DIAMOND), 50));
        assertEquals(Material.GRASS_BLOCK, biome.getIcon().getType());
        verify(manager, never()).saveBiome(any());
    }

    @Test
    void testIconChangerIgnoresPanelSlotsAndAir() {
        open();
        click(ICON);
        PanelListener listener = openPanel().getListener().orElseThrow();
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.DIAMOND), 10));
        listener.onInventoryClick(user, clickEvent(new ItemStack(Material.AIR), 50));
        listener.onInventoryClick(user, clickEvent(null, 50));
        listener.onInventoryClose(null);
        listener.setup();
        assertEquals(Material.GRASS_BLOCK, biome.getIcon().getType());
        verify(manager, never()).saveBiome(any());
    }

    @Test
    void testOtherButtonClearsIconSelection() {
        open();
        click(ICON);
        assertTrue(item(ICON).isGlow());
        click(DEPLOYED);
        assertFalse(item(ICON).isGlow());
    }

    // ---------------------------------------------------------------------
    // Unlock handlers
    // ---------------------------------------------------------------------

    @Test
    void testUnlockCostInput() {
        open();
        click(TAB_UNLOCK);
        click(UNLOCK_COST);
        Consumer<Number> consumer = captureNumericInput(0, Double.MAX_VALUE);
        consumer.accept(null);
        verify(manager, never()).saveBiome(any());
        consumer.accept(42.5);
        assertEquals(42.5, biome.getUnlockCost());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testUnlockLevelInput() {
        open();
        click(TAB_UNLOCK);
        click(UNLOCK_LEVEL);
        Consumer<Number> consumer = captureNumericInput(0, Long.MAX_VALUE);
        consumer.accept(null);
        verify(manager, never()).saveBiome(any());
        consumer.accept(10);
        assertEquals(10L, biome.getUnlockLevel());
        verify(manager).saveBiome(biome);
        // Still on unlock tab after rebuild
        assertTrue(item(TAB_UNLOCK).isGlow());
    }

    @Test
    void testUnlockPermissionsEmpty() {
        translation(button("unlock_permissions.none"), "NO-PERMS");
        open();
        click(TAB_UNLOCK);
        assertTrue(description(UNLOCK_PERMISSIONS).contains("NO-PERMS"));
        assertFalse(description(UNLOCK_PERMISSIONS).contains(Constants.TIPS + "shift-click-to-reset"));
    }

    @Test
    void testUnlockPermissionsListed() {
        biome.setUnlockPermissions(Set.of("perm.b", "perm.a"));
        translation(button("unlock_permissions.element"), "- [permission]");
        open();
        click(TAB_UNLOCK);
        String desc = description(UNLOCK_PERMISSIONS);
        assertTrue(desc.contains("- perm.a"));
        assertTrue(desc.contains("- perm.b"));
        assertTrue(desc.contains(Constants.TIPS + "shift-click-to-reset"));
    }

    @Test
    void testUnlockPermissionsInputPassesSortedCurrent() {
        biome.setUnlockPermissions(Set.of("perm.b", "perm.a"));
        open();
        click(TAB_UNLOCK);
        click(UNLOCK_PERMISSIONS);
        Consumer<List<String>> consumer = captureStringListInput(List.of("perm.a", "perm.b"));
        consumer.accept(null);
        verify(manager, never()).saveBiome(any());
        consumer.accept(List.of("perm.c"));
        assertEquals(Set.of("perm.c"), biome.getUnlockPermissions());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testUnlockPermissionsShiftClickResets() {
        biome.setUnlockPermissions(Set.of("perm.a"));
        open();
        click(TAB_UNLOCK);
        click(UNLOCK_PERMISSIONS, ClickType.SHIFT_RIGHT);
        assertTrue(biome.getUnlockPermissions().isEmpty());
        verify(manager).saveBiome(biome);
        conversation.verifyNoInteractions();
    }

    @Test
    void testUnlockItemsListedAndSelector() {
        List<ItemStack> items = new ArrayList<>(List.of(new ItemStack(Material.DIRT, 3)));
        biome.setUnlockItems(items);
        translation(button("unlock_items.element"), "[number] x [item]");
        open();
        click(TAB_UNLOCK);
        assertTrue(description(UNLOCK_ITEMS).contains("3 x "));
        try (MockedStatic<ItemSelector> selector = mockStatic(ItemSelector.class)) {
            click(UNLOCK_ITEMS);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, List<ItemStack>>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> ItemSelector.open(eq(user), same(items), captor.capture()));
            captor.getValue().accept(false, List.of());
            verify(manager, never()).saveBiome(any());
            List<ItemStack> newItems = List.of(new ItemStack(Material.STONE, 2));
            captor.getValue().accept(true, newItems);
            assertEquals(newItems, biome.getUnlockItems());
            verify(manager).saveBiome(biome);
        }
    }

    private static <T> T same(T value) {
        return org.mockito.ArgumentMatchers.same(value);
    }

    @Test
    void testUnlockItemsNone() {
        translation(button("unlock_items.none"), "NO-ITEMS");
        open();
        click(TAB_UNLOCK);
        assertTrue(description(UNLOCK_ITEMS).contains("NO-ITEMS"));
    }

    // ---------------------------------------------------------------------
    // Change handlers
    // ---------------------------------------------------------------------

    @Test
    void testChangeCostInput() {
        biome.setCost(1.0);
        translation(button("change_cost.value"), "Cost: [number]");
        open();
        click(TAB_CHANGE);
        assertTrue(description(CHANGE_COST).contains("Cost: 1"));
        click(CHANGE_COST);
        Consumer<Number> consumer = captureNumericInput(0, Double.MAX_VALUE);
        consumer.accept(null);
        verify(manager, never()).saveBiome(any());
        consumer.accept(99.0);
        assertEquals(99.0, biome.getCost());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testChangeItemsSelector() {
        open();
        click(TAB_CHANGE);
        try (MockedStatic<ItemSelector> selector = mockStatic(ItemSelector.class)) {
            click(CHANGE_ITEMS);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, List<ItemStack>>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> ItemSelector.open(eq(user), eq(Collections.emptyList()), captor.capture()));
            captor.getValue().accept(false, List.of());
            verify(manager, never()).saveBiome(any());
            List<ItemStack> newItems = List.of(new ItemStack(Material.EMERALD, 4));
            captor.getValue().accept(true, newItems);
            assertEquals(newItems, biome.getItemCost());
            verify(manager).saveBiome(biome);
        }
        translation(button("change_items.element"), "[number] x [item]");
        open();
        click(TAB_CHANGE);
        assertTrue(description(CHANGE_ITEMS).contains("4 x "));
    }

    @Test
    void testChangeTypeLeftClickCyclesForward() {
        open();
        click(TAB_CHANGE);
        CostMode before = biome.getCostMode();
        click(CHANGE_TYPE, ClickType.LEFT);
        CostMode[] values = CostMode.values();
        assertEquals(values[(before.ordinal() + 1) % values.length], biome.getCostMode());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testChangeTypeRightClickCyclesBackward() {
        open();
        click(TAB_CHANGE);
        CostMode before = biome.getCostMode();
        click(CHANGE_TYPE, ClickType.RIGHT);
        CostMode[] values = CostMode.values();
        assertEquals(values[(before.ordinal() - 1 + values.length) % values.length], biome.getCostMode());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testChangeTypeShowsTypeName() {
        biome.setCostMode(CostMode.PER_BLOCK);
        translation(button("change_type.name"), "Type: [type]");
        translation(button("change_type.per_block.name"), "Per Block");
        open();
        click(TAB_CHANGE);
        assertEquals("Type: Per Block", item(CHANGE_TYPE).getName());
    }

    @Test
    void testChangeIncrementInput() {
        biome.setCostMode(CostMode.PER_USAGE);
        open();
        click(TAB_CHANGE);
        click(CHANGE_INCREMENT);
        Consumer<Number> consumer = captureNumericInput(0, Double.MAX_VALUE);
        consumer.accept(null);
        verify(manager, never()).saveBiome(any());
        consumer.accept(0.5);
        assertEquals(0.5, biome.getCostIncrement());
        verify(manager).saveBiome(biome);
    }

    @Test
    void testOpenDoesNotSave() {
        open();
        verify(manager, never()).saveBiome(any());
        conversation.verifyNoInteractions();
    }

    // ---------------------------------------------------------------------
    // Fixed bugs
    // ---------------------------------------------------------------------

    @Test
    void testOrderIconStackShowsOrder() {
        open();
        assertEquals(3, item(ORDER).getItem().getAmount());
    }

    @Test
    void testOrderIconStackClamped() {
        biome.setOrder(500);
        open();
        assertEquals(64, item(ORDER).getItem().getAmount());
        biome.setOrder(-1);
        open();
        assertEquals(1, item(ORDER).getItem().getAmount());
    }

    @Test
    void testUnlockLevelIconStackShowsLevel() {
        when(addon.isLevelProvided()).thenReturn(true);
        biome.setUnlockLevel(5L);
        open();
        click(TAB_UNLOCK);
        assertEquals(5, item(UNLOCK_LEVEL).getItem().getAmount());
        biome.setUnlockLevel(1000L);
        click(TAB_UNLOCK);
        assertEquals(64, item(UNLOCK_LEVEL).getItem().getAmount());
    }

    @Test
    void testOpenWithoutVanillaBiome() {
        biome.setBiome(null);
        translation(Constants.DESCRIPTIONS + "unknown", "UNKNOWN");
        translation(button("biome.value"), "ID: [id]");
        translation(button("biome.name"), "Biome [biome]");
        open();
        assertEquals("Biome UNKNOWN", item(BIOME).getName());
        assertTrue(description(BIOME).contains("ID: UNKNOWN"));
    }

    @Test
    void testDeployInvalidBiomeFromPropertiesTab() {
        biome.setBiome(null);
        biome.setDeployed(true);
        open();
        click(DEPLOYED);
        assertFalse(biome.isDeployed());
        verify(manager).saveBiome(biome);
        verify(mockPlayer).sendMessage(any(net.kyori.adventure.text.Component.class));
        assertFalse(item(DEPLOYED).isGlow());
    }

    @Test
    void testBiomeSelectorWithoutVanillaBiome() {
        biome.setBiome(null);
        try (MockedStatic<BiomeSelector> selector = mockStatic(BiomeSelector.class)) {
            open();
            click(BIOME);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<BiConsumer<Boolean, Biome>> captor = ArgumentCaptor.forClass(BiConsumer.class);
            selector.verify(() -> BiomeSelector.open(eq(user), eq(Collections.emptySet()), captor.capture()));
            captor.getValue().accept(true, Biome.DESERT);
            assertEquals(Biome.DESERT, biome.getBiome());
            verify(manager).saveBiome(biome);
        }
    }
}
