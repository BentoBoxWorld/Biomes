package world.bentobox.biomes.panels.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.config.Settings.UpdateMode;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.PanelTestSupport;
import world.bentobox.biomes.panels.TestCommonPanel;

/**
 * Tests for {@link AdvancedPanel}, built from the real advanced_panel.yml template.
 */
class AdvancedPanelTest extends PanelTestSupport {

    private static final String ISLAND = "biomes.gui.buttons.island.name";
    private static final String CHUNK = "biomes.gui.buttons.chunk.name";
    private static final String RANGE = "biomes.gui.buttons.range.name";
    private static final String REDUCE = "biomes.gui.buttons.reduce.name";
    private static final String INCREASE = "biomes.gui.buttons.increase.name";
    private static final String ACCEPT = "biomes.gui.buttons.accept.name";

    private TestCommonPanel parent;
    private BiomesObject plains;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        parent = new TestCommonPanel(addon, user, world, TOP_LABEL, "bskyblock.");
        plains = biome("bskyblock_plains", "Plains");
        translate("biomes.gui.buttons.accept.description", "Set [biome] with [mode] size [number]");
        translate("biomes.gui.descriptions.update-mode.island", "Island");
        translate("biomes.gui.descriptions.update-mode.chunk", "Chunk");
        translate("biomes.gui.descriptions.update-mode.range", "Range");
        translate("biomes.gui.buttons.increase.description", "Add [number]");
        translate("biomes.gui.buttons.reduce.description", "Remove [number]");
    }

    private void open() {
        AdvancedPanel.open(parent, plains, null);
    }

    /**
     * @return the items with the given name, ordered by slot
     */
    private List<Map.Entry<Integer, PanelItem>> entries(String name) {
        return openPanel().getItems().entrySet().stream()
                .filter(e -> name.equals(e.getValue().getName()))
                .sorted(Comparator.comparing(Map.Entry::getKey)).toList();
    }

    /** Clicks the n-th (by slot) item with the given name. */
    private void clickNth(String name, int index) {
        Map.Entry<Integer, PanelItem> entry = entries(name).get(index);
        click(entry.getKey(), entry.getValue(), ClickType.LEFT);
    }

    private PanelItem nth(String name, int index) {
        return entries(name).get(index).getValue();
    }

    private String acceptLore() {
        return joined(item(ACCEPT));
    }

    @Test
    void testOpensWithDefaultModeSelected() {
        open();

        assertEquals("biomes.gui.titles.advanced-panel", openPanel().getName());
        assertTrue(item(ISLAND).isGlow());
        assertFalse(item(CHUNK).isGlow());
        assertFalse(item(RANGE).isGlow());
        assertTrue(acceptLore().contains("with Island size 1"), acceptLore());
        // Two reduce and two increase buttons, in order 5, 1 and 1, 5
        assertEquals(2, entries(REDUCE).size());
        assertEquals(2, entries(INCREASE).size());
        assertTrue(joined(nth(REDUCE, 0)).contains("Remove 5"));
        assertTrue(joined(nth(INCREASE, 1)).contains("Add 5"));
        // Range is at the minimum, so reduce buttons show a barrier
        assertEquals(Material.BARRIER, nth(REDUCE, 0).getItem().getType());
        assertNotEquals(Material.BARRIER, nth(INCREASE, 0).getItem().getType());
    }

    @Test
    void testDefaultModeFromSettings() {
        settings.setDefaultMode(UpdateMode.CHUNK);

        open();

        assertTrue(item(CHUNK).isGlow());
        assertFalse(item(ISLAND).isGlow());
    }

    @Test
    void testAcceptWithDefaults() {
        open();

        click(ACCEPT, ClickType.LEFT);

        verify(mockPlayer).closeInventory();
        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "ISLAND", "1"));
    }

    @Test
    void testChunkModeIncreaseAndAccept() {
        open();
        click(CHUNK, ClickType.LEFT);
        assertTrue(item(CHUNK).isGlow());

        clickNth(INCREASE, 1); // +5
        clickNth(INCREASE, 0); // +1
        assertTrue(acceptLore().contains("with Chunk size 7"), acceptLore());

        click(ACCEPT, ClickType.LEFT);

        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "CHUNK", "7"));
    }

    @Test
    void testIncreaseStopsAtModeMaximum() {
        open();
        click(CHUNK, ClickType.LEFT); // max 25

        for (int i = 0; i < 6; i++) {
            clickNth(INCREASE, 1);
        }

        assertTrue(acceptLore().contains("size 25"), acceptLore());
        assertEquals(Material.BARRIER, nth(INCREASE, 0).getItem().getType());
        assertEquals(Material.BARRIER, nth(INCREASE, 1).getItem().getType());
    }

    @Test
    void testReduceStopsAtModeMinimum() {
        open();
        click(RANGE, ClickType.LEFT); // min 4: range is raised to 4
        assertTrue(acceptLore().contains("with Range size 4"), acceptLore());

        clickNth(INCREASE, 1); // 9
        clickNth(REDUCE, 1); // 8
        assertTrue(acceptLore().contains("size 8"), acceptLore());

        clickNth(REDUCE, 0); // 3 -> clamped to 4
        assertTrue(acceptLore().contains("size 4"), acceptLore());
        assertEquals(Material.BARRIER, nth(REDUCE, 1).getItem().getType());
    }

    @Test
    void testSwitchingToSmallerModeClampsRange() {
        open();
        click(RANGE, ClickType.LEFT);
        for (int i = 0; i < 10; i++) {
            clickNth(INCREASE, 1); // 4 + 50 = 54
        }
        assertTrue(acceptLore().contains("size 54"), acceptLore());

        click(CHUNK, ClickType.LEFT); // max 25

        assertTrue(acceptLore().contains("with Chunk size 25"), acceptLore());
        click(ISLAND, ClickType.LEFT); // max 1
        assertTrue(acceptLore().contains("with Island size 1"), acceptLore());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testRightClickAcceptAsksForNumber() {
        try (MockedStatic<ConversationUtils> conversations = mockStatic(ConversationUtils.class)) {
            open();
            click(RANGE, ClickType.LEFT);

            click(ACCEPT, ClickType.RIGHT);

            ArgumentCaptor<Consumer<Number>> consumer = ArgumentCaptor.forClass(Consumer.class);
            conversations.verify(() -> ConversationUtils.createNumericInput(consumer.capture(), eq(user),
                    anyString(), eq(4), eq(400)));
            verify(setCommand, never()).execute(any(User.class), anyString(), anyList());

            consumer.getValue().accept(42);
            assertTrue(acceptLore().contains("size 42"), acceptLore());

            // Cancelled input keeps the value and reopens the panel
            consumer.getValue().accept(null);
            assertTrue(acceptLore().contains("size 42"), acceptLore());

            click(ACCEPT, ClickType.LEFT);
            verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "RANGE", "42"));
        }
    }

    @Test
    void testIslandModeWithoutWorldProtectionUsesIslandDistance() {
        when(iwm.inWorld(world)).thenReturn(false);
        when(iwm.getIslandDistance(world)).thenReturn(100);
        open();

        click(ACCEPT, ClickType.LEFT);

        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "RANGE", "100"));
    }

    @Test
    void testChunkModeWithoutWorldProtectionKeepsMode() {
        when(iwm.inWorld(world)).thenReturn(false);
        open();
        click(CHUNK, ClickType.LEFT);
        clickNth(INCREASE, 0);

        click(ACCEPT, ClickType.LEFT);

        verify(setCommand).execute(user, "set", List.of("bskyblock_plains", "CHUNK", "2"));
    }

    @Test
    void testAdminTargetUsesAdminSetCommand() {
        Player targetPlayer = mock(Player.class);
        when(targetPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(targetPlayer.getName()).thenReturn("bob");
        User target = User.getInstance(targetPlayer);
        AdvancedPanel.open(parent, plains, target);

        click(ACCEPT, ClickType.LEFT);

        verify(setCommand).execute(user, "set", List.of("bob", "bskyblock_plains", "ISLAND", "1"));
    }

    @Test
    void testReturnRebuildsParent() {
        open();
        assertEquals(0, parent.getBuilds());

        click("biomes.gui.buttons.return.name", ClickType.LEFT);

        assertEquals(1, parent.getBuilds());
    }
}
