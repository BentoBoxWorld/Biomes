package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link BundleManagePanel}.
 */
class BundleManagePanelTest extends AbstractAdminPanelTest {

    private static final int CREATE = 1;
    private static final int DELETE = 2;
    private static final int FIRST = 10;
    private static final int SECOND = 11;
    private static final int RETURN = 44;

    private List<BiomesBundleObject> bundles;
    private BiomesBundleObject starter;
    private BiomesBundleObject premium;
    private MockedStatic<ConversationUtils> conversation;

    private static BiomesBundleObject bundle(String id, String name, Material icon) {
        BiomesBundleObject b = new BiomesBundleObject();
        b.setUniqueId(id);
        b.setFriendlyName(name);
        b.setBundleIcon(new ItemStack(icon));
        b.setDescription(new ArrayList<>());
        b.setBiomeObjects(new HashSet<>());
        return b;
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        starter = bundle("bskyblock_starter", "Starter", Material.CHEST);
        premium = bundle("bskyblock_premium", "Premium", Material.ENDER_CHEST);
        bundles = new ArrayList<>(List.of(starter, premium));
        when(manager.getBundles(panelWorld)).thenReturn(bundles);
        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        BundleManagePanel.open(parent);
    }

    @Test
    void testOpenLayout() {
        translation(Constants.TITLE + "manage-bundles", "Manage Bundles");
        open();
        assertEquals("Manage Bundles", openPanel().getName());
        assertEquals(Material.WRITABLE_BOOK, item(CREATE).getItem().getType());
        assertEquals(Material.BARRIER, item(DELETE).getItem().getType());
        assertFalse(item(DELETE).isGlow());
        assertTrue(description(DELETE).contains(Constants.TIPS + "select-before"));
        assertEquals("Starter", item(FIRST).getName());
        assertEquals(Material.CHEST, item(FIRST).getItem().getType());
        assertEquals("Premium", item(SECOND).getName());
        assertEquals(Material.ENDER_CHEST, item(SECOND).getItem().getType());
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-select"));
    }

    @Test
    void testElementDescriptionShowsBundleContents() {
        starter.setDescription(List.of("Starter bundle"));
        starter.setBiomeObjects(new HashSet<>(Set.of("bskyblock_plains")));
        world.bentobox.biomes.database.objects.BiomesObject plains =
                new world.bentobox.biomes.database.objects.BiomesObject();
        plains.setFriendlyName("Plains");
        when(manager.getBiomeByID("bskyblock_plains")).thenReturn(plains);
        translation(Constants.DESCRIPTIONS + "bundle.lore", "[description]|[biomes]|[permission]");
        translation(Constants.DESCRIPTIONS + "bundle.value", "* [biome]");
        translation(Constants.DESCRIPTIONS + "bundle.permission", "perm: [gamemode].[id]");
        translation(Constants.DESCRIPTIONS + "bundle.no-biomes", "EMPTY BUNDLE");
        open();
        String desc = description(FIRST);
        assertTrue(desc.contains("Starter bundle"));
        assertTrue(desc.contains("* Plains"));
        assertTrue(desc.contains("perm: " + GAMEMODE + ".bskyblock_starter"));
        assertTrue(description(SECOND).contains("EMPTY BUNDLE"));
    }

    @Test
    void testDeleteWithoutSelectionDoesNothing() {
        open();
        assertTrue(click(DELETE));
        conversation.verifyNoInteractions();
        verify(manager, never()).wipeBundle(any());
    }

    @Test
    void testRightClickSelectsAndDeselects() {
        translation(button("delete_bundle.value"), "- [bundle]");
        open();
        click(FIRST, ClickType.RIGHT);
        assertTrue(item(FIRST).isGlow());
        assertTrue(description(FIRST).contains(Constants.DESCRIPTIONS + "selected"));
        assertTrue(description(FIRST).contains(Constants.TIPS + "right-click-to-deselect"));
        assertEquals(Material.LAVA_BUCKET, item(DELETE).getItem().getType());
        assertTrue(item(DELETE).isGlow());
        assertTrue(description(DELETE).contains("- Starter"));
        click(FIRST, ClickType.RIGHT);
        assertFalse(item(FIRST).isGlow());
        assertEquals(Material.BARRIER, item(DELETE).getItem().getType());
    }

    @Test
    void testLeftClickOpensBundleEditor() {
        try (MockedStatic<BundleEditPanel> edit = mockStatic(BundleEditPanel.class)) {
            open();
            click(SECOND, ClickType.LEFT);
            edit.verify(() -> BundleEditPanel.open(any(BundleManagePanel.class), eq(premium)));
        }
    }

    @SuppressWarnings("unchecked")
    private Consumer<Boolean> captureConfirmation(ArgumentCaptor<String> question) {
        ArgumentCaptor<Consumer<Boolean>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createConfirmation(captor.capture(), any(User.class),
                question.capture(), anyString()));
        return captor.getValue();
    }

    @Test
    void testDeleteConfirmed() {
        translation(Constants.CONVERSATIONS + "confirm-deletion", "Delete [number]: [value]");
        open();
        click(FIRST, ClickType.RIGHT);
        click(DELETE);
        ArgumentCaptor<String> question = ArgumentCaptor.forClass(String.class);
        captureConfirmation(question).accept(true);
        assertEquals("Delete 1: Starter", question.getValue());
        verify(manager).wipeBundle(starter);
        verify(manager, never()).wipeBundle(premium);
        assertEquals(List.of(premium), bundles);
        assertEquals("Premium", item(FIRST).getName());
    }

    @Test
    void testDeleteMultipleListsAllNames() {
        translation(Constants.CONVERSATIONS + "confirm-deletion", "Delete [number]: [value]");
        open();
        click(FIRST, ClickType.RIGHT);
        click(SECOND, ClickType.RIGHT);
        click(DELETE);
        ArgumentCaptor<String> question = ArgumentCaptor.forClass(String.class);
        captureConfirmation(question).accept(true);
        assertTrue(List.of("Delete 2: Starter, Premium", "Delete 2: Premium, Starter").contains(question.getValue()),
                question.getValue());
        verify(manager).wipeBundle(starter);
        verify(manager).wipeBundle(premium);
        assertTrue(bundles.isEmpty());
    }

    @Test
    void testDeleteDeclined() {
        open();
        click(FIRST, ClickType.RIGHT);
        click(DELETE);
        captureConfirmation(ArgumentCaptor.forClass(String.class)).accept(false);
        verify(manager, never()).wipeBundle(any());
        assertEquals(2, bundles.size());
        assertTrue(item(FIRST).isGlow());
    }

    @SuppressWarnings("unchecked")
    private Consumer<String> clickCreate(ArgumentCaptor<Function<String, Boolean>> validation) {
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        open();
        click(CREATE);
        conversation.verify(() -> ConversationUtils.createIDStringInput(captor.capture(), validation.capture(),
                any(User.class), anyString(), anyString(), anyString()));
        return captor.getValue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void testCreateBundle() {
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        Consumer<String> consumer = clickCreate(validation);
        ArgumentCaptor<BiomesBundleObject> saved = ArgumentCaptor.forClass(BiomesBundleObject.class);
        try (MockedStatic<BundleEditPanel> edit = mockStatic(BundleEditPanel.class)) {
            consumer.accept("Gold <yellow>Pack");
            verify(manager).saveBundle(saved.capture());
            BiomesBundleObject created = saved.getValue();
            assertEquals("bskyblock_gold_pack", created.getUniqueId());
            assertEquals("Gold <yellow>Pack", created.getFriendlyName());
            assertEquals(Material.PAPER, created.getBundleIcon().getType());
            assertTrue(created.getDescription().isEmpty());
            assertTrue(created.getBiomeObjects().isEmpty());
            verify(manager).loadBundle(created, false, user);
            assertTrue(bundles.contains(created));
            edit.verify(() -> BundleEditPanel.open(any(BundleManagePanel.class), eq(created)));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void testCreateBundleValidation() {
        when(manager.getBundleById("bskyblock_starter")).thenReturn(starter);
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        clickCreate(validation);
        assertFalse(validation.getValue().apply("Starter"));
        assertTrue(validation.getValue().apply("Something Else"));
        verify(manager).getBundleById("bskyblock_something_else");
    }

    @Test
    @SuppressWarnings("unchecked")
    void testCreateBundleCancelled() {
        ArgumentCaptor<Function<String, Boolean>> validation = ArgumentCaptor.forClass(Function.class);
        Consumer<String> consumer = clickCreate(validation);
        var before = openPanel();
        consumer.accept(null);
        verify(manager, never()).saveBundle(any());
        assertNotSame(before, openPanel());
        assertEquals(2, bundles.size());
    }

    @Test
    void testReturnButton() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    @Test
    void testPagingAndNoSearchFilter() {
        for (int i = 0; i < 22; i++) {
            bundles.add(bundle("bskyblock_b" + i, "B" + i, Material.STONE));
        }
        open();
        assertEquals(Material.ANVIL, item(40).getItem().getType());
        click(26);
        assertEquals("B19", item(FIRST).getName());
        click(18);
        assertEquals("Starter", item(FIRST).getName());
    }

    // ---------------------------------------------------------------------
    // Fixed bugs
    // ---------------------------------------------------------------------

    @Test
    void testDeleteConfirmedClearsSelection() {
        open();
        click(FIRST, ClickType.RIGHT);
        click(DELETE);
        captureConfirmation(ArgumentCaptor.forClass(String.class)).accept(true);
        // Nothing is selected any more
        assertEquals(Material.BARRIER, item(DELETE).getItem().getType());
        assertFalse(item(DELETE).isGlow());
        assertFalse(item(FIRST).isGlow());
        // Clicking delete again does not ask or wipe again
        conversation.clearInvocations();
        click(DELETE);
        conversation.verifyNoInteractions();
        verify(manager).wipeBundle(starter);
    }

    @Test
    void testCreateBundleUsesConversationKeyForDuplicateName() {
        open();
        click(CREATE);
        conversation.verify(() -> ConversationUtils.createIDStringInput(any(), any(), any(User.class),
                anyString(), anyString(), eq(Constants.CONVERSATIONS + "object-already-exists")));
    }
}
