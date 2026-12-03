package world.bentobox.biomes.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.bukkit.block.Biome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import world.bentobox.bentobox.api.commands.CompositeCommand;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.utils.Utils;

/**
 * Tests for {@link BiomesCompositeCommand}.
 */
class BiomesCompositeCommandTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;
    @Mock
    private CompositeCommand parentCommand;
    @Mock
    private BiomesAddonManager addonManager;
    @Mock
    private Settings settings;

    private BiomesCompositeCommand command;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        addon = mock(BiomesAddon.class);
        parentCommand = mock(CompositeCommand.class);
        addonManager = mock(BiomesAddonManager.class);
        settings = mock(Settings.class);

        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getSettings()).thenReturn(settings);
        when(parentCommand.getAddon()).thenReturn(addon);

        // Create a concrete implementation for testing
        command = new BiomesCompositeCommand(addon, parentCommand, "test", "t") {
            @Override
            public void setup() {
                // Test implementation
            }

            @Override
            public boolean execute(User user, String label, List<String> args) {
                return true;
            }
        };
    }

    @Test
    void testGetBiomeObjectWithValidBiome() {
        try (MockedStatic<Utils> mockedUtils = Mockito.mockStatic(Utils.class)) {
            BiomesObject biome = mock(BiomesObject.class);
            when(biome.getUniqueId()).thenReturn("skyblock_plains");
            when(biome.getFriendlyName()).thenReturn("Plains");
            when(addonManager.getBiomeByID("skyblock_plains")).thenReturn(biome);

            // Mock the getWorld method and Utils
            when(command.getWorld()).thenReturn(world);
            mockedUtils.when(() -> Utils.getGameMode(world)).thenReturn("skyblock");

            List<String> args = Arrays.asList("plains");
            User user = User.getInstance(mockPlayer);

            BiomesObject result = command.getBiomeObject(args, user);

            assertEquals(biome, result);
        }
    }

    @Test
    void testGetBiomeObjectWithFullyQualifiedId() {
        BiomesObject biome = mock(BiomesObject.class);
        when(biome.getUniqueId()).thenReturn("skyblock_plains");
        when(addonManager.getBiomeByID("skyblock_plains")).thenReturn(biome);

        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("skyblock_plains");
        User user = User.getInstance(mockPlayer);

        BiomesObject result = command.getBiomeObject(args, user);

        assertEquals(biome, result);
    }

    @Test
    void testGetBiomeObjectWithUnknownBiome() {
        when(addonManager.getBiomeByID(any())).thenReturn(null);
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("unknown");
        User user = User.getInstance(mockPlayer);

        BiomesObject result = command.getBiomeObject(args, user);

        assertNull(result);
    }

    @Test
    void testGetBiomeObjectWithNoArgs() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = new ArrayList<>();
        User user = User.getInstance(mockPlayer);

        BiomesObject result = command.getBiomeObject(args, user);

        assertNull(result);
    }

    @Test
    void testGetUpdateModeWithValidMode() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND");
        User user = User.getInstance(mockPlayer);

        Settings.UpdateMode result = command.getUpdateMode(args, user);

        assertEquals(Settings.UpdateMode.ISLAND, result);
    }

    @Test
    void testGetUpdateModeWithChunkMode() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "CHUNK");
        User user = User.getInstance(mockPlayer);

        Settings.UpdateMode result = command.getUpdateMode(args, user);

        assertEquals(Settings.UpdateMode.CHUNK, result);
    }

    @Test
    void testGetUpdateModeWithRangeMode() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "RANGE");
        User user = User.getInstance(mockPlayer);

        Settings.UpdateMode result = command.getUpdateMode(args, user);

        assertEquals(Settings.UpdateMode.RANGE, result);
    }

    @Test
    void testGetUpdateModeWithInvalidMode() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "INVALID");
        User user = User.getInstance(mockPlayer);

        Settings.UpdateMode result = command.getUpdateMode(args, user);

        assertNull(result);
    }

    @Test
    void testGetUpdateModeWithNoMode() {
        when(command.getWorld()).thenReturn(world);
        when(settings.getDefaultMode()).thenReturn(Settings.UpdateMode.ISLAND);

        List<String> args = Arrays.asList("plains");
        User user = User.getInstance(mockPlayer);

        Settings.UpdateMode result = command.getUpdateMode(args, user);

        assertEquals(Settings.UpdateMode.ISLAND, result);
    }

    @Test
    void testGetUpdateRangeWithValidRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "50");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(50, result);
    }

    @Test
    void testGetUpdateRangeWithSmallRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "1");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(1, result);
    }

    @Test
    void testGetUpdateRangeWithLargeRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "1000");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(1000, result);
    }

    @Test
    void testGetUpdateRangeWithInvalidRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "invalid");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(-1, result);
    }

    @Test
    void testGetUpdateRangeWithZeroRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "0");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(0, result);
    }

    @Test
    void testGetUpdateRangeWithNegativeRange() {
        when(command.getWorld()).thenReturn(world);

        List<String> args = Arrays.asList("plains", "ISLAND", "-5");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(-5, result);
    }

    @Test
    void testGetUpdateRangeWithNoRange() {
        when(command.getWorld()).thenReturn(world);
        when(settings.getDefaultSize()).thenReturn(10);

        List<String> args = Arrays.asList("plains", "ISLAND");
        User user = User.getInstance(mockPlayer);

        int result = command.getUpdateRange(args, user);

        assertEquals(10, result);
    }

    @Test
    void testGetSingleLineDescriptionWithEmptyList() {
        List<String> stringList = new ArrayList<>();

        String result = command.getSingleLineDescription(stringList);

        assertEquals("", result);
    }

    @Test
    void testGetSingleLineDescriptionWithOneElement() {
        List<String> stringList = Arrays.asList("Single");

        String result = command.getSingleLineDescription(stringList);

        assertEquals("Single", result);
    }

    @Test
    void testGetSingleLineDescriptionWithMultipleElements() {
        List<String> stringList = Arrays.asList("This", "is", "a", "test");

        String result = command.getSingleLineDescription(stringList);

        assertEquals("This is a test", result);
    }

    @Test
    void testGetSingleLineDescriptionWithTwoElements() {
        List<String> stringList = Arrays.asList("First", "Second");

        String result = command.getSingleLineDescription(stringList);

        assertEquals("First Second", result);
    }

    @Test
    void testGetSingleLineDescriptionPreservesOrder() {
        List<String> stringList = Arrays.asList("1", "2", "3", "4", "5");

        String result = command.getSingleLineDescription(stringList);

        assertEquals("1 2 3 4 5", result);
    }

    @Test
    void testGetSingleLineDescriptionWithSpecialCharacters() {
        List<String> stringList = Arrays.asList("Test", "with", "special-chars!");

        String result = command.getSingleLineDescription(stringList);

        assertEquals("Test with special-chars!", result);
    }
}
