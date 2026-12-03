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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import com.google.common.collect.ImmutableSet;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.utils.Constants;

/**
 * Tests for {@link IslandManagePanel}.
 */
class IslandManagePanelTest extends AbstractAdminPanelTest {

    private static final int TAB_ONLINE = 1;
    private static final int TAB_ALL = 2;
    private static final int MANAGE = 6;
    private static final int CLEAR = 7;
    private static final int FIRST = 10;
    private static final int SECOND = 11;
    private static final int THIRD = 12;
    private static final int SEARCH = 40;
    private static final int RETURN = 44;

    private List<Island> islands;
    private Island aliceIsland;
    private Island bobIsland;
    private Island myIsland;
    private UUID alice;
    private UUID bob;
    private MockedStatic<ConversationUtils> conversation;

    private UUID player(String name) {
        UUID id = UUID.randomUUID();
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        User.getInstance(p);
        when(playersManager.getName(id)).thenReturn(name);
        return id;
    }

    private Island island(String name, UUID owner, UUID... members) {
        Island is = mock(Island.class);
        when(is.getName()).thenReturn(name);
        when(is.getOwner()).thenReturn(owner);
        when(is.isOwned()).thenReturn(owner != null);
        when(is.getUniqueId()).thenReturn("id-" + (name == null ? owner : name));
        ImmutableSet.Builder<UUID> set = ImmutableSet.builder();
        if (owner != null) {
            set.add(owner);
        }
        set.add(members);
        when(is.getMemberSet()).thenReturn(set.build());
        return is;
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        alice = player("alice");
        bob = player("bob");
        when(playersManager.getName(uuid)).thenReturn("tastybento");

        myIsland = island("My Island", uuid);
        bobIsland = island(null, bob, alice);
        aliceIsland = island("", alice);
        Island unowned = island("Nobody", null);
        islands = new ArrayList<>(List.of(myIsland, bobIsland, unowned, aliceIsland));
        when(im.getIslands(panelWorld)).thenReturn(islands);
        // Only the test user is online
        mockedBukkit.when(Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(mockPlayer));
        conversation = mockStatic(ConversationUtils.class);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        conversation.close();
        super.tearDown();
    }

    private void open() {
        IslandManagePanel.open(parent);
    }

    /** Opens the panel and switches to the "all islands" tab. */
    private void openAll() {
        open();
        click(TAB_ALL);
    }

    private void addManyIslands() {
        for (int i = 0; i < 20; i++) {
            UUID owner = player(String.format("zed%02d", i));
            islands.add(island("Filler " + i, owner));
        }
    }

    @SuppressWarnings("unchecked")
    private Consumer<String> search() {
        click(SEARCH, ClickType.LEFT);
        ArgumentCaptor<Consumer<String>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createStringInput(captor.capture(), any(User.class),
                anyString(), anyString()));
        return captor.getValue();
    }

    @Test
    void testOpenLayoutSortedOwnedIslands() {
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        assertTrue(item(TAB_ONLINE).isGlow());
        assertFalse(item(TAB_ALL).isGlow());
        assertEquals(Material.WRITTEN_BOOK, item(TAB_ONLINE).getItem().getType());
        assertEquals(Material.CHEST, item(TAB_ALL).getItem().getType());
        assertTrue(item(MANAGE).isGlow());
        assertFalse(item(CLEAR).isGlow());
        assertEquals(Material.CRAFTING_TABLE, item(MANAGE).getItem().getType());
        assertEquals(Material.LAVA_BUCKET, item(CLEAR).getItem().getType());
        // Online tab: only the island of the online test user
        assertEquals("My Island", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
        // All tab: unowned island is skipped; islands sorted by owner name
        click(TAB_ALL);
        assertEquals("alice's island", item(FIRST).getName());
        assertEquals("bob's island", item(SECOND).getName());
        assertEquals("My Island", item(THIRD).getName());
        assertFalse(items().containsKey(13));
        assertTrue(description(FIRST).contains(Constants.TIPS + "click-to-manage"));
        assertEquals(Material.OAK_DOOR, item(RETURN).getItem().getType());
    }

    @Test
    void testElementDescriptionShowsOwnerAndMembers() {
        translation(button("island_name.owner"), "Owner: [player]");
        translation(button("island_name.element"), "Member: [player]");
        translation(button("island_name.description"), "[owner]|[members]|[id]");
        openAll();
        String desc = description(SECOND); // bob's island, alice is a member
        assertTrue(desc.contains("Owner: bob"), desc);
        assertTrue(desc.contains("Member: alice"), desc);
        assertFalse(desc.contains("Member: bob"), desc);
        assertFalse(description(FIRST).contains("Member:"));
    }

    @Test
    void testManageClickOpensIslandEditPanel() {
        try (MockedStatic<IslandEditPanel> edit = mockStatic(IslandEditPanel.class)) {
            openAll();
            click(THIRD);
            edit.verify(() -> IslandEditPanel.open(any(IslandManagePanel.class), eq(myIsland)));
        }
        conversation.verifyNoInteractions();
    }

    @Test
    void testOnlineTabFiltersOnOpenAndOnTabSwitch() {
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        // Only tastybento is online, so only "My Island" is listed
        assertEquals("My Island", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
        click(TAB_ALL);
        assertEquals("alice's island", item(FIRST).getName());
        assertEquals("My Island", item(THIRD).getName());
        click(TAB_ONLINE);
        assertEquals("My Island", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
    }

    @Test
    void testOnlineTabIncludesIslandsWithOnlineMember() {
        // alice is an online member of bob's island and owns her own
        Player alicePlayer = User.getInstance(alice).getPlayer();
        mockedBukkit.when(Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(alicePlayer));
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        assertEquals("alice's island", item(FIRST).getName());
        assertEquals("bob's island", item(SECOND).getName());
        assertFalse(items().containsKey(THIRD));
    }

    @Test
    void testTabButtonsSwitchActiveTab() {
        open();
        click(TAB_ALL);
        assertTrue(item(TAB_ALL).isGlow());
        assertFalse(item(TAB_ONLINE).isGlow());
        click(TAB_ONLINE);
        assertTrue(item(TAB_ONLINE).isGlow());
    }

    @Test
    void testClearActionSelected() {
        open();
        click(CLEAR);
        assertTrue(item(CLEAR).isGlow());
        assertFalse(item(MANAGE).isGlow());
        assertTrue(description(FIRST).contains(Constants.TIPS + "click-to-clear"));
        click(MANAGE);
        assertTrue(item(MANAGE).isGlow());
    }

    @SuppressWarnings("unchecked")
    private Consumer<Boolean> clearIsland(int slot, ArgumentCaptor<String> question) {
        openAll();
        click(CLEAR);
        click(slot);
        ArgumentCaptor<Consumer<Boolean>> captor = ArgumentCaptor.forClass(Consumer.class);
        conversation.verify(() -> ConversationUtils.createConfirmation(captor.capture(), any(User.class),
                question.capture(), anyString()));
        return captor.getValue();
    }

    @Test
    void testClearConfirmedWipesData() {
        translation(Constants.CONVERSATIONS + "confirm-island-data-deletion", "Clear [player]?");
        ArgumentCaptor<String> question = ArgumentCaptor.forClass(String.class);
        clearIsland(SECOND, question).accept(true);
        assertEquals("Clear bob?", question.getValue());
        verify(manager).wipeIslandData(bobIsland);
        assertTrue(item(CLEAR).isGlow());
    }

    @Test
    void testClearDeclinedKeepsData() {
        clearIsland(FIRST, ArgumentCaptor.forClass(String.class)).accept(false);
        verify(manager, never()).wipeIslandData(any(Island.class));
    }

    @Test
    void testReturnButton() {
        open();
        click(RETURN);
        assertEquals(1, parent.builds);
    }

    @Test
    void testSearchByIslandName() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        open();
        // Online tab has a single island, so no search button there
        assertEquals(Material.MAGENTA_STAINED_GLASS_PANE, item(SEARCH).getItem().getType());
        click(TAB_ALL);
        assertEquals(Material.ANVIL, item(SEARCH).getItem().getType());
        search().accept("filler 7");
        assertEquals("Filler 7", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
    }

    @Test
    void testSearchByMemberName() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        click(TAB_ALL);
        // alice owns her island and is a member of bob's
        search().accept("ALICE");
        assertEquals("alice's island", item(FIRST).getName());
        assertEquals("bob's island", item(SECOND).getName());
        assertFalse(items().containsKey(THIRD));
    }

    @Test
    void testSearchOnOnlineTabKeepsOnlyIslandsWithOnlineMembers() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        openAll();
        // "b" matches bob's island (member bob) and My Island (member tastybento).
        search().accept("b");
        assertEquals("bob's island", item(FIRST).getName());
        // Switching to the online tab keeps the search; only tastybento is online.
        click(TAB_ONLINE);
        assertEquals("My Island", item(FIRST).getName());
        assertFalse(items().containsKey(SECOND));
    }

    @Test
    void testSearchOnAllTabKeepsOfflineIslands() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        click(TAB_ALL);
        search().accept("b");
        assertEquals("bob's island", item(FIRST).getName());
        assertEquals("My Island", item(SECOND).getName());
        assertFalse(items().containsKey(THIRD));
    }

    @Test
    void testSearchClearOnAllTabRestoresList() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        translation(button("island_name.island-owner"), "[player]'s island");
        open();
        click(TAB_ALL);
        search().accept("filler 7");
        click(SEARCH, ClickType.RIGHT);
        assertEquals("alice's island", item(FIRST).getName());
        assertEquals("bob's island", item(SECOND).getName());
    }

    @Test
    void testSearchCancelledKeepsList() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        open();
        click(TAB_ALL);
        Consumer<String> consumer = search();
        consumer.accept("filler 3");
        consumer.accept(null);
        assertEquals("Filler 3", item(FIRST).getName());
    }

    @Test
    void testPaging() {
        addManyIslands();
        translation(button("island_name.name"), "[name]");
        openAll();
        click(26);
        // 23 islands: page 2 starts with the 22nd (sorted by owner name)
        assertEquals("Filler 18", item(FIRST).getName());
        click(18);
        assertEquals(Material.OAK_SIGN, item(26).getItem().getType());
    }
}
