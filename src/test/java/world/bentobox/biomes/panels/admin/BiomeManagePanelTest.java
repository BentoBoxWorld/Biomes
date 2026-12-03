package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link BiomeManagePanel}.
 */
class BiomeManagePanelTest extends AbstractAdminPanelTest {

    private static final int ADD = 1;
    private static final int REMOVE = 2;
    private static final int FIRST = 10;
    private static final int SECOND = 11;
    private static final int SEARCH = 40;
    private static final int RETURN = 44;

    private List<BiomesObject> biomes;
    private BiomesObject plains;
    private BiomesObject desert;
    private MockedStatic<ConversationUtils> conversation;

    private static BiomesObject biome(String id, String name, Biome vanilla) {
        BiomesObject b = new BiomesObject();
        b.setUniqueId(id);
        b.setFriendlyName(name);
        b.setBiome(vanilla);
        b.setEnvironment(World.Environment.NORMAL);
        return b;
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        plains = biome("bskyblock_plains", "Plains", Biome.PLAINS);
        desert = biome("bskyblock_desert", "Desert", Biome.DESERT);
        biomes = new ArrayList<>(List.of(plains, desert));
        when(manager.getBiomes(panelWorld)).thenReturn(biomes);
        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        BiomeManagePanel.open(parent);
    }

    @Test
    void testOpenLayout() {
        translation(Constants.TITLE + "manage-biomes", "Manage Biomes");
        open();
        assertEquals("Manage Biomes", openPanel().getName());
        assertEquals(Material.WRITABLE_BOOK, item(ADD).getItem().getType());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
        assertFalse(item(REMOVE).isGlow());
        assertTrue(description(REMOVE).contains(Constants.TIPS + "select-before"));
        assertEquals("Plains", item(FIRST).getName());
        assertEquals("Desert", item(SECOND).getName());
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-select"));
        // No search button for small lists: slot 40 is border
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(SEARCH).getItem().getType());
    }

    @Test
    void testRemoveWithoutSelectionDoesNothing() {
        open();
        assertTrue(click(REMOVE));
        conversation.verifyNoInteractions();
        verify(manager, never()).removeBiome(any());
    }

    @Test
    void testRightClickSelectsAndDeselects() {
        translation(button("remove_biome.value"), "- [biome]");
        open();
        click(FIRST, ClickType.RIGHT);
        assertTrue(item(FIRST).isGlow());
        assertTrue(description(FIRST).contains(Constants.DESCRIPTIONS + "selected"));
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-deselect"));
        assertEquals(Material.LAVA_BUCKET, item(REMOVE).getItem().getType());
        assertTrue(item(REMOVE).isGlow());
        assertTrue(description(REMOVE).contains("- Plains"));
        click(FIRST, ClickType.RIGHT);
        assertFalse(item(FIRST).isGlow());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
    }

    @Test
    void testLeftClickOpensEditPanel() {
        try (MockedStatic<BiomeEditPanel> edit = mockStatic(BiomeEditPanel.class)) {
            open();
            click(SECOND, ClickType.LEFT);
            edit.verify(() -> BiomeEditPanel.open(any(BiomeManagePanel.class), eq(desert)));
        }
    }

    @SuppressWarnings("unchecked")
    private Consumer<Boolean> captureConfirmation(String expectedQuestion) {
        ArgumentCaptor<Consumer<Boolean>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createConfirmation(captor.capture(), any(User.class),
                eq(expectedQuestion), anyString()));
        return captor.getValue();
    }

    @Test
    void testRemoveConfirmed() {
        translation(Constants.CONVERSATIONS + "confirm-deletion", "Delete [number]: [value]");
        open();
        click(FIRST, ClickType.RIGHT);
        click(SECOND, ClickType.RIGHT);
        click(REMOVE);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Boolean>> captor = ArgumentCaptor.forClass(Consumer.class);
        ArgumentCaptor<String> question = ArgumentCaptor.forClass(String.class);
        conversation.verify(() -> ConversationUtils.createConfirmation(captor.capture(), any(User.class),
                question.capture(), anyString()));
        // Iteration order of the selected set is not fixed
        assertTrue(List.of("Delete 2: Plains, Desert", "Delete 2: Desert, Plains").contains(question.getValue()),
                question.getValue());
        captor.getValue().accept(true);
        verify(manager).removeBiome(plains);
        verify(manager).removeBiome(desert);
        assertTrue(biomes.isEmpty());
        assertEquals(Material.BARRIER, item(REMOVE).getItem().getType());
        assertFalse(items().containsKey(FIRST));
    }

    @Test
    void testRemoveDeclined() {
        open();
        click(FIRST, ClickType.RIGHT);
        click(REMOVE);
        captureConfirmation(Constants.CONVERSATIONS + "confirm-deletion").accept(false);
        verify(manager, never()).removeBiome(any());
        assertEquals(2, biomes.size());
        // Still selected
        assertTrue(item(FIRST).isGlow());
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<Consumer<String>> clickAdd(ArgumentCaptor<Function<String, Boolean>> validation) {
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        open();
        click(ADD);
        conversation.verify(() -> ConversationUtils.createIDStringInput(captor.capture(), validation.capture(),
                any(User.class), anyString(), anyString(),
                eq(Constants.CONVERSATIONS + "object-already-exists")));
        return captor;
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAddBiomeCreatesSanitizedIdAndSavesFriendlyName() {
        BiomesObject created = biome("bskyblock_my_biome", "bskyblock_my_biome", Biome.THE_VOID);
        when(manager.createBiome("bskyblock_my_biome")).thenReturn(created);
        AtomicReference<String> nameWhenSaved = new AtomicReference<>();
        doAnswer(inv -> {
            nameWhenSaved.set(inv.<BiomesObject>getArgument(0).getFriendlyName());
            return null;
        }).when(manager).saveBiome(created);

        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        ArgumentCaptor<Consumer<String>> consumer = clickAdd(validation);
        try (MockedStatic<BiomeEditPanel> edit = mockStatic(BiomeEditPanel.class)) {
            consumer.getValue().accept("My <red>Biome");
            edit.verify(() -> BiomeEditPanel.open(any(BiomeManagePanel.class), eq(created)));
        }
        verify(manager).createBiome("bskyblock_my_biome");
        assertEquals("My <red>Biome", created.getFriendlyName());
        assertEquals("My <red>Biome", nameWhenSaved.get());
        assertTrue(biomes.contains(created));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAddBiomeValidation() {
        when(manager.containsBiome("bskyblock_existing_one")).thenReturn(true);
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        clickAdd(validation);
        assertFalse(validation.getValue().apply("Existing One"));
        assertTrue(validation.getValue().apply("Brand New"));
        verify(manager).containsBiome("bskyblock_brand_new");
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAddBiomeCancelledRebuilds() {
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        ArgumentCaptor<Consumer<String>> consumer = clickAdd(validation);
        var before = openPanel();
        consumer.getValue().accept(null);
        verify(manager, never()).createBiome(anyString());
        verify(manager, never()).saveBiome(any());
        assertNotSame(before, openPanel());
        assertEquals("Plains", item(FIRST).getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAddBiomeCreateFails() {
        when(manager.createBiome(anyString())).thenReturn(null);
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        ArgumentCaptor<Consumer<String>> consumer = clickAdd(validation);
        consumer.getValue().accept("Taken");
        verify(manager).createBiome("bskyblock_taken");
        verify(manager, never()).saveBiome(any());
        assertEquals(2, biomes.size());
    }

    @Test
    void testReturnButton() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    private void addManyBiomes() {
        for (int i = 0; i < 22; i++) {
            biomes.add(biome("bskyblock_extra" + i, "Extra" + i, Biome.FOREST));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchFiltersByNameAndBiome() {
        addManyBiomes();
        open();
        assertEquals(Material.ANVIL, item(SEARCH).getItem().getType());
        click(SEARCH, ClickType.LEFT);
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringInput(captor.capture(), any(User.class),
                anyString(), anyString()));
        // Matches vanilla biome name
        captor.getValue().accept("desert");
        assertEquals("Desert", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
        // Search button stays while a search is active and shows the value
        translation(button("search.search"), "Searching [value]");
        captor.getValue().accept("PLAINS");
        assertEquals("Plains", item(FIRST).getName());
        assertTrue(description(SEARCH).contains("Searching PLAINS"));
        // Matches friendly name
        captor.getValue().accept("extra21");
        assertEquals("Extra21", item(FIRST).getName());
        // Cancelled search keeps filter
        captor.getValue().accept(null);
        assertEquals("Extra21", item(FIRST).getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchRightClickClears() {
        addManyBiomes();
        open();
        click(SEARCH, ClickType.LEFT);
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringInput(captor.capture(), any(User.class),
                anyString(), anyString()));
        captor.getValue().accept("desert");
        assertFalse(items().containsKey(SECOND));
        click(SEARCH, ClickType.RIGHT);
        assertEquals("Plains", item(FIRST).getName());
        assertEquals("Desert", item(SECOND).getName());
    }

    @Test
    void testPaging() {
        addManyBiomes();
        open();
        assertEquals(Material.OAK_SIGN, item(26).getItem().getType());
        click(26);
        assertEquals("Extra19", item(FIRST).getName());
        assertEquals(Material.OAK_SIGN, item(18).getItem().getType());
        click(18);
        assertEquals("Plains", item(FIRST).getName());
    }
}
