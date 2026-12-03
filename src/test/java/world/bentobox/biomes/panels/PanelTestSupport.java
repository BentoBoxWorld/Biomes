package world.bentobox.biomes.panels;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;

import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.commands.CompositeCommand;
import world.bentobox.bentobox.api.panels.Panel;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.listeners.PanelListenerManager;
import world.bentobox.bentobox.managers.CommandsManager;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Shared setup for panel tests: a mocked {@link BiomesAddon} whose data folder holds the real panel templates,
 * a user backed by the mocked player, a command tree for the player and admin commands, and helpers to find
 * and click items in the panel that is open for the user.
 */
public abstract class PanelTestSupport extends CommonTestSetup {

    protected static final String TOP_LABEL = "bsb";

    @Mock
    protected BiomesAddon addon;
    @Mock
    protected BiomesAddonManager manager;
    @Mock
    protected CommandsManager commandsManager;
    @Mock
    protected CompositeCommand topCommand;
    @Mock
    protected CompositeCommand biomesCommand;
    @Mock
    protected CompositeCommand setCommand;
    @Mock
    protected CompositeCommand buyCommand;

    @TempDir
    protected Path dataFolder;

    protected Settings settings;
    protected User user;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        PanelListenerManager.getOpenPanels().clear();

        // Real panel templates in the addon data folder
        Path panels = Files.createDirectories(dataFolder.resolve("panels"));
        for (String name : List.of("main_panel.yml", "buy_panel.yml", "advanced_panel.yml")) {
            Files.copy(Path.of("src/main/resources/panels", name), panels.resolve(name),
                    StandardCopyOption.REPLACE_EXISTING);
        }

        settings = new Settings();
        when(addon.getSettings()).thenReturn(settings);
        when(addon.getAddonManager()).thenReturn(manager);
        when(addon.getDataFolder()).thenReturn(dataFolder.toFile());
        when(addon.getPlugin()).thenReturn(plugin);
        when(addon.getIslands()).thenReturn(im);
        when(addon.getDescription()).thenReturn(new AddonDescription.Builder("main", "Biomes", "2.4.1").build());

        // Player state
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(inv.getContents()).thenReturn(new ItemStack[0]);

        // Command tree: /bsb biomes set|buy
        when(plugin.getCommandsManager()).thenReturn(commandsManager);
        when(commandsManager.getCommand(TOP_LABEL)).thenReturn(topCommand);
        when(topCommand.getSubCommand("biomes")).thenReturn(Optional.of(biomesCommand));
        when(biomesCommand.getSubCommand("set")).thenReturn(Optional.of(setCommand));
        when(biomesCommand.getSubCommand("buy")).thenReturn(Optional.of(buyCommand));
        when(setCommand.canExecute(any(), any(), any())).thenReturn(true);
        when(buyCommand.canExecute(any(), any(), any())).thenReturn(true);

        user = User.getInstance(mockPlayer);
    }

    /**
     * Makes the locales manager return the given text for the given reference.
     */
    protected void translate(String reference, String text) {
        when(lm.get(any(), eq(reference))).thenReturn(text);
    }

    /**
     * Makes the locales manager know nothing about the given reference.
     */
    protected void untranslated(String reference) {
        when(lm.get(any(), eq(reference))).thenReturn(null);
    }

    protected static BiomesObject biome(String id, String name) {
        BiomesObject biome = new BiomesObject();
        biome.setUniqueId(id);
        biome.setFriendlyName(name);
        biome.setBiome(org.bukkit.block.Biome.PLAINS);
        biome.setEnvironment(World.Environment.NORMAL);
        biome.setDeployed(true);
        return biome;
    }

    /**
     * @return the panel open for the user, failing if there is none
     */
    protected Panel openPanel() {
        Panel panel = PanelListenerManager.getOpenPanels().get(uuid);
        assertNotNull(panel, "No panel is open for the user");
        return panel;
    }

    protected boolean isPanelOpen() {
        return PanelListenerManager.getOpenPanels().containsKey(uuid);
    }

    protected List<PanelItem> items(Predicate<PanelItem> filter) {
        List<PanelItem> result = new ArrayList<>();
        openPanel().getItems().values().stream().filter(filter).forEach(result::add);
        return result;
    }

    protected Optional<Map.Entry<Integer, PanelItem>> findEntry(String name) {
        return openPanel().getItems().entrySet().stream()
                .filter(e -> name.equals(e.getValue().getName())).findFirst();
    }

    protected PanelItem item(String name) {
        Optional<Map.Entry<Integer, PanelItem>> entry = findEntry(name);
        assertTrue(entry.isPresent(), "No item named " + name + " in " + names());
        return entry.get().getValue();
    }

    protected boolean hasItem(String name) {
        return findEntry(name).isPresent();
    }

    protected List<String> names() {
        return openPanel().getItems().values().stream().map(PanelItem::getName).toList();
    }

    /**
     * Clicks the item with the given name in the open panel.
     */
    protected void click(String name, ClickType clickType) {
        Map.Entry<Integer, PanelItem> entry = findEntry(name).orElseThrow(
                () -> new AssertionError("No item named " + name + " in " + names()));
        click(entry.getKey(), entry.getValue(), clickType);
    }

    protected void click(int slot, PanelItem item, ClickType clickType) {
        Panel panel = openPanel();
        PanelItem.ClickHandler handler = item.getClickHandler()
                .orElseThrow(() -> new AssertionError("Item " + item.getName() + " has no click handler"));
        handler.onClick(panel, user, clickType, slot);
    }

    protected static String joined(PanelItem item) {
        return String.join("\n", item.getDescription());
    }
}
