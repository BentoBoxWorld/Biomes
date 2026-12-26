package world.bentobox.biomes.panels.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.bukkit.block.Biome;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.PanelTestSupport;
import world.bentobox.biomes.utils.Utils;

/**
 * Tests for {@link BiomeSelector} and the paging it inherits from {@link PagedSelector}.
 */
class BiomeSelectorTest extends PanelTestSupport {

    private static final String ID_PREFIX = "ID ";
    private static final String NEXT = "biomes.gui.buttons.next.name";
    private static final String PREVIOUS = "biomes.gui.buttons.previous.name";
    private static final String SEARCH = "biomes.gui.buttons.search.name";
    private static final String CANCEL = "biomes.gui.buttons.cancel.name";

    private Boolean accepted;
    private Biome chosen;
    private int calls;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        translate("biomes.gui.buttons.biome.description", ID_PREFIX + "[id]");
        translate("biomes.gui.buttons.biome-filter.name", "Filter [filter]");
        for (String mode : List.of("temperate", "warm", "cold", "snowy", "aquatic", "nether", "the_end", "neutral",
                "cave")) {
            translate("biomes.gui.buttons.biome-filter." + mode, mode);
        }
    }

    private void open(Set<Biome> excluded) {
        BiomeSelector.open(user, excluded, (ok, biome) -> {
            calls++;
            accepted = ok;
            chosen = biome;
        });
    }

    /**
     * @return biome element buttons in the open panel, keyed by biome name
     */
    private Map<String, Map.Entry<Integer, PanelItem>> shownBiomes() {
        return openPanel().getItems().entrySet().stream()
                .filter(e -> !e.getValue().getDescription().isEmpty()
                        && e.getValue().getDescription().getFirst().startsWith(ID_PREFIX))
                .collect(Collectors.toMap(e -> e.getValue().getDescription().getFirst().substring(ID_PREFIX.length()),
                        e -> e));
    }

    private void assertAllShownMatch(Predicate<Biome> predicate) {
        Map<String, Map.Entry<Integer, PanelItem>> shown = shownBiomes();
        List<String> expected = Utils.biomeRegistry().stream().filter(predicate).map(Utils::getBiomeName).sorted().toList();
        assertEquals(expected, new ArrayList<>(shown.keySet()).stream().sorted().toList());
    }

    @Test
    void testOpenShowsFiltersFirstPageAndCancel() {
        BiomeSelector.open(user, (ok, biome) -> {
            accepted = ok;
            chosen = biome;
        });

        assertEquals("biomes.gui.titles.biome-selector", openPanel().getName());
        assertEquals("Filter temperate", openPanel().getItems().get(0).getName());
        assertEquals("Filter cave", openPanel().getItems().get(8).getName());
        assertEquals(CANCEL, openPanel().getItems().get(44).getName());
        // Sorted by name, first page holds 21 biomes
        Map<String, Map.Entry<Integer, PanelItem>> shown = shownBiomes();
        assertEquals(21, shown.size());
        String first = Utils.biomeRegistry().stream().map(Utils::getBiomeName).sorted().findFirst().orElseThrow();
        assertEquals(10, shown.get(first).getKey());
        assertTrue(hasItem(NEXT));
        assertTrue(hasItem(SEARCH));
        assertFalse(hasItem(PREVIOUS));
    }

    @Test
    void testExcludedBiomesAreNotShown() {
        Set<Biome> excluded = Utils.biomeRegistry().stream()
                .filter(b -> b != Biome.PLAINS && b != Biome.DESERT).collect(Collectors.toSet());

        open(excluded);

        assertEquals(Set.of("PLAINS", "DESERT"), shownBiomes().keySet());
        assertFalse(hasItem(NEXT));
        assertFalse(hasItem(SEARCH));
    }

    @Test
    void testChooseBiome() {
        open(new HashSet<>());
        click(0, openPanel().getItems().get(7), ClickType.LEFT); // neutral filter
        Map.Entry<Integer, PanelItem> theVoid = shownBiomes().get("THE_VOID");

        click(theVoid.getKey(), theVoid.getValue(), ClickType.LEFT);

        assertEquals(1, calls);
        assertTrue(accepted);
        assertEquals(Biome.THE_VOID, chosen);
    }

    @Test
    void testCancel() {
        open(new HashSet<>());

        click(CANCEL, ClickType.LEFT);

        assertEquals(1, calls);
        assertFalse(accepted);
        assertNull(chosen);
    }

    @Test
    void testFilters() {
        open(new HashSet<>());
        List<Predicate<Biome>> filters = List.of(Utils::isTemperateBiome, Utils::isWarmBiome, Utils::isColdBiome,
                Utils::isSnowyBiome, Utils::isAquaticBiome, Utils::isNetherBiome, Utils::isTheEndBiome,
                Utils::isNeutralBiome, Utils::isCaveBiome);

        for (int slot = 0; slot < filters.size(); slot++) {
            click(slot, openPanel().getItems().get(slot), ClickType.LEFT);
            assertAllShownMatch(filters.get(slot));
        }
        assertEquals(0, calls);
    }

    @Test
    void testPaging() {
        open(new HashSet<>());
        Set<String> firstPage = shownBiomes().keySet();

        click(NEXT, ClickType.LEFT);

        Set<String> secondPage = shownBiomes().keySet();
        assertEquals(21, secondPage.size());
        assertTrue(secondPage.stream().noneMatch(firstPage::contains));
        assertTrue(hasItem(PREVIOUS));

        click(PREVIOUS, ClickType.LEFT);

        assertEquals(firstPage, shownBiomes().keySet());
        assertFalse(hasItem(PREVIOUS));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchCombinesWithFilter() {
        translate("biomes.gui.buttons.search.search", "Searching [value]");
        open(new HashSet<>());
        try (MockedStatic<ConversationUtils> conversations = mockStatic(ConversationUtils.class)) {
            click(SEARCH, ClickType.LEFT);
            ArgumentCaptor<Consumer<String>> consumer = ArgumentCaptor.forClass(Consumer.class);
            conversations.verify(() -> ConversationUtils.createStringInput(consumer.capture(), eq(user),
                    anyString(), anyString()));

            consumer.getValue().accept("Ocean");
            assertAllShownMatch(b -> Utils.getBiomeName(b).contains("OCEAN"));
            assertTrue(joined(item(SEARCH)).contains("Searching Ocean"));

            // Aquatic filter on top of the search
            click(4, openPanel().getItems().get(4), ClickType.LEFT);
            assertAllShownMatch(b -> Utils.getBiomeName(b).contains("OCEAN") && Utils.isAquaticBiome(b));

            // Right click clears the search, the filter stays
            click(SEARCH, ClickType.RIGHT);
            assertAllShownMatch(Utils::isAquaticBiome);
            assertFalse(hasItem(SEARCH));
        }
    }
}
