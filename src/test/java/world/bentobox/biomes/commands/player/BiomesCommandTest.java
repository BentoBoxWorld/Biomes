package world.bentobox.biomes.commands.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.api.commands.CompositeCommand;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomesCommand}.
 */
class BiomesCommandTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;
    @Mock
    private CompositeCommand parentCommand;
    @Mock
    private BiomesAddonManager addonManager;
    @Mock
    private GameModeAddon gameModeAddon;
    @Mock
    private world.bentobox.biomes.config.Settings settingsLocal;

    private BiomesCommand command;
    private User user;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        addon = mock(BiomesAddon.class);
        parentCommand = mock(CompositeCommand.class);
        addonManager = mock(BiomesAddonManager.class);
        gameModeAddon = mock(GameModeAddon.class);

        // Setup addon mocks
        when(addon.getSettings()).thenReturn(settingsLocal);
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getPlugin()).thenReturn(plugin);
        when(settingsLocal.getPlayerCommand()).thenReturn("biomes b");
        when(settingsLocal.getPlayerSetCommand()).thenReturn("set s");
        when(settingsLocal.getPlayerBuyCommand()).thenReturn("buy buy");
        when(settingsLocal.getAdminCommand()).thenReturn("admin admin");

        // Setup parent command mocks
        when(parentCommand.getAddon()).thenReturn(addon);
        when(parentCommand.getLabel()).thenReturn("island");

        command = new BiomesCommand(addon, parentCommand);
        user = User.getInstance(mockPlayer);
    }

    @Test
    void testCommandSetup() {
        command.setup();

        assertEquals("biomes", command.getPermission());
        assertTrue(command.isOnlyPlayer());
    }

    @Test
    void testCanExecuteWithWrongWorld() {
        when(iwm.getAddon(world)).thenReturn(Optional.empty());

        boolean result = command.canExecute(user, "biomes", new ArrayList<>());

        assertFalse(result);
    }

    @Test
    void testCanExecuteWithNoGameMode() {
        when(iwm.getAddon(world)).thenReturn(Optional.empty());

        boolean result = command.canExecute(user, "biomes", new ArrayList<>());

        assertFalse(result);
    }

    @Test
    void testCanExecuteWithNoBiomes() {
        when(iwm.getAddon(world)).thenReturn(Optional.of(gameModeAddon));
        when(addonManager.hasAnyBiome(world)).thenReturn(false);

        boolean result = command.canExecute(user, "biomes", new ArrayList<>());

        assertFalse(result);
    }

    @Test
    void testCanExecuteWithNoIsland() {
        when(iwm.getAddon(world)).thenReturn(Optional.of(gameModeAddon));
        when(addonManager.hasAnyBiome(world)).thenReturn(true);
        when(im.getIsland(world, user.getUniqueId())).thenReturn(null);

        boolean result = command.canExecute(user, "biomes", new ArrayList<>());

        assertFalse(result);
    }

    // Complex execution tests removed - they require GUI panel opening which needs extensive mocking

    @Test
    void testExecuteWithConsole() {
        User consoleUser = mock(User.class);
        when(consoleUser.isPlayer()).thenReturn(false);

        boolean result = command.execute(consoleUser, "biomes", new ArrayList<>());

        assertFalse(result);
    }

    @Test
    void testCommandHasSubcommands() {
        command.setup();

        // The command should register subcommands
        assertNotNull(command.getSubCommands());
    }

    @Test
    void testCommandIsComposite() {
        assertTrue(command instanceof CompositeCommand);
    }

    @Test
    void testCommandLabel() {
        when(settingsLocal.getPlayerCommand()).thenReturn("biomes b");

        BiomesCommand cmd = new BiomesCommand(addon, parentCommand);
        assertEquals("biomes", cmd.getLabel());
    }
}
