package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.Map;
import java.util.Optional;

import org.bukkit.World;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;

import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.api.panels.Panel;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.listeners.PanelListenerManager;
import world.bentobox.bentobox.managers.PlayersManager;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.panels.CommonPanel;
import world.bentobox.biomes.utils.Constants;

/**
 * Shared fixture for admin panel tests. Builds a mocked addon/manager, a parent
 * panel that records rebuilds, and helpers that read the panel the code under
 * test actually opened (via BentoBox's {@link PanelListenerManager}).
 */
abstract class AbstractAdminPanelTest extends CommonTestSetup {

    /** Game mode name used for the panel world. */
    protected static final String GAMEMODE = "bskyblock";

    @Mock
    protected BiomesAddon addon;
    @Mock
    protected BiomesAddonManager manager;
    @Mock
    protected World panelWorld;
    @Mock
    protected PlayersManager playersManager;

    protected User user;
    protected ParentPanel parent;

    /**
     * Minimal concrete parent panel; counts how often it is rebuilt (return button).
     */
    static class ParentPanel extends CommonPanel {
        int builds;

        ParentPanel(BiomesAddon addon, User user, World world) {
            super(addon, user, world, "bsb", "bskyblock.");
        }

        @Override
        protected void build() {
            builds++;
        }
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        PanelListenerManager.getOpenPanels().clear();
        user = User.getInstance(mockPlayer);

        when(addon.getAddonManager()).thenReturn(manager);
        when(addon.getSettings()).thenReturn(new Settings());
        when(addon.getDataFolder()).thenReturn(new File("test-addon"));
        when(addon.getPlugin()).thenReturn(plugin);
        when(addon.getPlayers()).thenReturn(playersManager);
        when(addon.getIslands()).thenReturn(im);
        when(addon.getDescription()).thenReturn(new AddonDescription.Builder("main", "Biomes", "1.0").build());

        // Panel world belongs to a game mode called "BSkyBlock".
        GameModeAddon gameMode = mock(GameModeAddon.class);
        when(gameMode.getDescription()).thenReturn(new AddonDescription.Builder("main", "BSkyBlock", "1.0").build());
        when(iwm.getAddon(panelWorld)).thenReturn(Optional.of(gameMode));

        parent = new ParentPanel(addon, user, panelWorld);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        PanelListenerManager.getOpenPanels().clear();
        super.tearDown();
    }

    /**
     * Makes the locale manager return a template (with placeholders) for a key, so that
     * descriptions can be asserted to contain the values the panel substitutes.
     */
    protected void translation(String key, String template) {
        when(lm.get(any(), eq(key))).thenReturn(template);
    }

    /** Shortcut for {@code Constants.BUTTON + suffix}. */
    protected static String button(String suffix) {
        return Constants.BUTTON + suffix;
    }

    /** The panel currently open for the test user, or null. */
    protected Panel openPanel() {
        return PanelListenerManager.getOpenPanels().get(uuid);
    }

    /** All items of the open panel. */
    protected Map<Integer, PanelItem> items() {
        Panel panel = openPanel();
        assertNotNull(panel, "No panel was opened");
        return panel.getItems();
    }

    /** The item at a slot of the open panel; fails if absent. */
    protected PanelItem item(int slot) {
        PanelItem item = items().get(slot);
        assertNotNull(item, "No item in slot " + slot);
        return item;
    }

    /** Clicks a slot of the open panel with the given click type. */
    protected boolean click(int slot, ClickType clickType) {
        Panel panel = openPanel();
        PanelItem item = item(slot);
        assertTrue(item.getClickHandler().isPresent(), "No click handler in slot " + slot);
        return item.getClickHandler().get().onClick(panel, user, clickType, slot);
    }

    /** Left-clicks a slot of the open panel. */
    protected boolean click(int slot) {
        return click(slot, ClickType.LEFT);
    }

    /** Joined description of the item in the slot. */
    protected String description(int slot) {
        return String.join("\n", item(slot).getDescription());
    }
}
