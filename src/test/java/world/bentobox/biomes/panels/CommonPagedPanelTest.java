package world.bentobox.biomes.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import lv.id.bonne.panelutils.PanelUtils;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.builders.PanelBuilder;
import world.bentobox.bentobox.api.panels.builders.PanelItemBuilder;

/**
 * Tests for paging and searching in {@link CommonPagedPanel}.
 */
class CommonPagedPanelTest extends PanelTestSupport {

    private static final String NEXT = "biomes.gui.buttons.next.name";
    private static final String PREVIOUS = "biomes.gui.buttons.previous.name";
    private static final String SEARCH = "biomes.gui.buttons.search.name";

    /**
     * Paged panel over plain strings, with a border like the real panels. Optionally slot 12 is taken by a fixed
     * item, so elements must flow around it.
     */
    private class StringPanel extends CommonPagedPanel<String> {
        private final List<String> all;
        private List<String> filtered;
        private int filterUpdates;
        private boolean fixedItem;

        StringPanel(List<String> elements) {
            super(CommonPagedPanelTest.this.addon, CommonPagedPanelTest.this.user, CommonPagedPanelTest.this.world,
                    TOP_LABEL, "bskyblock.");
            this.all = elements;
            this.filtered = elements;
        }

        @Override
        protected void build() {
            PanelBuilder builder = new PanelBuilder().user(user).name("paged");
            PanelUtils.fillBorder(builder, Material.BLUE_STAINED_GLASS_PANE);
            if (fixedItem) {
                builder.item(12, new PanelItemBuilder().icon(Material.STONE).name("fixed").build());
            }
            populateElements(builder, filtered);
            builder.build();
        }

        @Override
        protected void updateFilters() {
            filterUpdates++;
            filtered = all.stream().filter(e -> e.contains(searchString)).toList();
        }

        @Override
        protected PanelItem createElementButton(String object) {
            return new PanelItemBuilder().icon(Material.PAPER).name(object).build();
        }
    }

    private StringPanel open(int count) {
        return open(count, false);
    }

    private StringPanel open(int count, boolean fixedItem) {
        List<String> elements = new ArrayList<>();
        IntStream.range(0, count).forEach(i -> elements.add("e" + i));
        StringPanel panel = new StringPanel(elements);
        panel.fixedItem = fixedItem;
        panel.build();
        return panel;
    }

    private int slotOf(String name) {
        return findEntry(name).orElseThrow().getKey();
    }

    @Test
    void testSinglePageHasNoNavigation() {
        open(5, true);

        assertEquals(10, slotOf("e0"));
        assertEquals(11, slotOf("e1"));
        assertEquals(12, slotOf("fixed"));
        assertEquals(13, slotOf("e2"), "Occupied slot is skipped");
        assertFalse(hasItem(NEXT));
        assertFalse(hasItem(PREVIOUS));
        assertFalse(hasItem(SEARCH));
    }

    @Test
    void testPagingForwardAndBack() {
        translate("biomes.gui.buttons.next.description", "Page [number]");
        translate("biomes.gui.buttons.previous.description", "Page [number]");
        open(45);

        assertEquals(10, slotOf("e0"));
        assertEquals(19, slotOf("e7"), "Border slots are skipped");
        assertEquals(34, slotOf("e20"));
        assertFalse(hasItem("e21"));
        assertEquals(26, slotOf(NEXT));
        assertEquals(40, slotOf(SEARCH));
        assertFalse(hasItem(PREVIOUS));
        assertEquals("Page 2", item(NEXT).getDescription().getFirst());
        assertEquals(2, item(NEXT).getItem().getAmount());

        click(NEXT, ClickType.LEFT);
        assertTrue(hasItem("e21"));
        assertTrue(hasItem("e41"));
        assertFalse(hasItem("e20"));
        assertEquals(18, slotOf(PREVIOUS));
        assertEquals("Page 1", item(PREVIOUS).getDescription().getFirst());

        click(NEXT, ClickType.LEFT);
        assertTrue(hasItem("e42"));
        assertTrue(hasItem("e44"));
        assertFalse(hasItem(NEXT));
        assertEquals(2, item(PREVIOUS).getItem().getAmount());

        click(PREVIOUS, ClickType.LEFT);
        click(PREVIOUS, ClickType.LEFT);
        assertTrue(hasItem("e0"));
        assertFalse(hasItem(PREVIOUS));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchFiltersAndClears() {
        translate("biomes.gui.buttons.search.search", "Searching [value]");
        StringPanel panel = open(30);
        try (MockedStatic<ConversationUtils> conversations = mockStatic(ConversationUtils.class)) {
            click(SEARCH, ClickType.LEFT);

            ArgumentCaptor<Consumer<String>> consumer = ArgumentCaptor.forClass(Consumer.class);
            conversations.verify(() -> ConversationUtils.createStringInput(consumer.capture(), eq(user),
                    anyString(), anyString()));

            // Cancelled input changes nothing but rebuilds
            consumer.getValue().accept(null);
            assertEquals(0, panel.filterUpdates);
            assertTrue(hasItem("e0"));

            consumer.getValue().accept("e2");
            assertEquals(1, panel.filterUpdates);
            assertTrue(hasItem("e2"));
            assertTrue(hasItem("e29"));
            assertFalse(hasItem("e1"));
            assertFalse(hasItem(NEXT));
            // Search button stays while a search is active, and shows the search text
            String lore = joined(item(SEARCH));
            assertTrue(lore.contains("Searching e2"), lore);
            assertTrue(lore.contains("biomes.gui.tips.right-click-to-clear"), lore);

            click(SEARCH, ClickType.RIGHT);
            assertEquals(2, panel.filterUpdates);
            assertTrue(hasItem("e1"));
            assertTrue(hasItem(NEXT));
            assertFalse(joined(item(SEARCH)).contains("right-click-to-clear"));
        }
    }
}
