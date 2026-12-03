package world.bentobox.biomes.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import net.milkbowl.vault.economy.EconomyResponse;
import world.bentobox.bank.Bank;
import world.bentobox.bank.BankManager;
import world.bentobox.bank.BankResponse;
import world.bentobox.bank.data.Money;
import world.bentobox.bank.data.TxType;
import world.bentobox.bentobox.api.configuration.WorldSettings;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.bentobox.hooks.VaultHook;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.config.Settings.UpdateMode;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.events.BiomeChangedEvent;
import world.bentobox.biomes.events.BiomePreChangeEvent;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomeUpdateHelper} covering every refusal path of
 * {@link BiomeUpdateHelper#canChangeBiome()}, cost checks and withdrawals,
 * area calculation and starting the update task.
 * <p>
 * Uses a MockBukkit {@link PlayerMock} so that item removal is visible in a real inventory.
 */
@DisplayName("BiomeUpdateHelper checks, costs and update")
class BiomeUpdateHelperChecksTest extends CommonTestSetup {

    private static final String ERRORS = "biomes.errors.";

    @Mock
    private BiomesAddon addon;
    @Mock
    private Settings biomesSettings;
    @Mock
    private BiomesAddonManager addonManager;
    @Mock
    private BiomesObject biome;
    @Mock
    private BiomesIslandDataObject islandData;
    @Mock
    private VaultHook vaultHook;
    @Mock
    private UpdateQueue updateQueue;
    @Mock
    private Bank bank;
    @Mock
    private BankManager bankManager;
    @Mock
    private World netherWorld;
    @Mock
    private World endWorld;

    private PlayerMock player;
    private WorldMock serverWorld;
    private User callerUser;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Real item factory so that ItemStack#isSimilar works.
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(server.getItemFactory());
        // Tests run on the main thread unless a test says otherwise.
        mockedBukkit.when(Bukkit::isPrimaryThread).thenReturn(true);

        when(addon.getPlugin()).thenReturn(plugin);
        when(addon.getSettings()).thenReturn(biomesSettings);
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getIslands()).thenReturn(im);
        when(addon.getUpdateQueue()).thenReturn(updateQueue);
        when(addon.getVaultHook()).thenReturn(vaultHook);
        when(addon.getBankAddon()).thenReturn(bank);
        when(bank.getBankManager()).thenReturn(bankManager);
        when(addon.isEconomyProvided()).thenReturn(true);
        when(addon.isBankProvided()).thenReturn(false);
        when(biomesSettings.isUseBankAccount()).thenReturn(false);
        when(biomesSettings.isUseProtectionRange()).thenReturn(false);

        when(iwm.isNetherGenerate(world)).thenReturn(true);
        when(iwm.isNetherIslands(world)).thenReturn(true);
        when(iwm.isEndGenerate(world)).thenReturn(true);
        when(iwm.isEndIslands(world)).thenReturn(true);
        when(iwm.getIslandDistance(world)).thenReturn(200);
        when(iwm.getPermissionPrefix(world)).thenReturn("bskyblock.");
        when(iwm.getNetherWorld(world)).thenReturn(netherWorld);
        when(iwm.getEndWorld(world)).thenReturn(endWorld);

        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);

        // Island 0..400 on X and Z
        when(island.getUniqueId()).thenReturn("island-id");
        when(island.getMinX()).thenReturn(0);
        when(island.getMaxX()).thenReturn(400);
        when(island.getMinZ()).thenReturn(0);
        when(island.getMaxZ()).thenReturn(400);
        when(island.getMinProtectedX()).thenReturn(100);
        when(island.getMaxProtectedX()).thenReturn(300);
        when(island.getMinProtectedZ()).thenReturn(100);
        when(island.getMaxProtectedZ()).thenReturn(300);
        when(island.isAllowed(any(User.class), any())).thenReturn(true);

        // Biome
        when(biome.getUniqueId()).thenReturn("test_biome");
        when(biome.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(biome.getCost()).thenReturn(100.0);
        when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.STATIC);
        when(biome.getItemCost()).thenReturn(Collections.emptyList());
        when(biome.getUnlockPermissions()).thenReturn(Collections.emptySet());
        when(biome.getCostIncrement()).thenReturn(50.0);
        when(biome.getFriendlyName()).thenReturn("Test Biome");

        // Island data
        when(islandData.isUnlocked(biome)).thenReturn(true);
        when(addonManager.isPurchased(islandData, biome)).thenReturn(true);
        when(islandData.getBiomeChangeCounter(biome)).thenReturn(0);

        // Player with a real inventory, standing at 200, 64, 200 (chunk 12, 12)
        serverWorld = server.addSimpleWorld("biomes_world");
        mockedBukkit.when(Bukkit::getWorlds).thenReturn(List.of(serverWorld));
        player = server.addPlayer();
        player.teleport(new Location(serverWorld, 200, 64, 200));
        player.setOp(true);
        player.setGameMode(GameMode.SURVIVAL);
        callerUser = User.getInstance(player);

        when(im.getIsland(world, callerUser)).thenReturn(island);
        when(im.getIslandAt(any())).thenReturn(Optional.of(island));

        // Economy
        when(vaultHook.has(any(User.class), anyDouble())).thenReturn(true);
        when(vaultHook.format(anyDouble())).thenAnswer(inv -> String.valueOf((double) inv.getArgument(0)));
        EconomyResponse success = new EconomyResponse(0, 0, EconomyResponse.ResponseType.SUCCESS, null);
        when(vaultHook.withdraw(any(User.class), anyDouble())).thenReturn(success);

        when(updateQueue.addUpdateTask(any()))
            .thenReturn(CompletableFuture.completedFuture(UpdateQueue.Result.FINISHED));
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private BiomeUpdateHelper helper(UpdateMode mode, int range, boolean notForced) {
        return new BiomeUpdateHelper(addon, callerUser, callerUser, biome, islandData, world, mode, range,
            notForced);
    }

    private void assertLastMessage(User user, String key) {
        String last = user.getLastMessageKey();
        assertNotNull(last, "No message was sent, expected " + key);
        assertTrue(last.endsWith(key), "Expected message " + key + " but was " + last);
    }

    private void disableWorldProtection() {
        WorldSettings ws = mock(WorldSettings.class);
        Map<String, Boolean> flags = new HashMap<>();
        flags.put(BiomesAddon.BIOMES_WORLD_PROTECTION.getID(), false);
        when(ws.getWorldFlags()).thenReturn(flags);
        when(iwm.getWorldSettings(world)).thenReturn(ws);
    }

    private void useBank(double balance) {
        when(biomesSettings.isUseBankAccount()).thenReturn(true);
        when(addon.isBankProvided()).thenReturn(true);
        when(bankManager.getBalance(island)).thenReturn(new Money(balance));
    }

    private int countDiamonds() {
        return Arrays.stream(player.getInventory().getContents()).filter(Objects::nonNull)
            .filter(i -> i.getType() == Material.DIAMOND).mapToInt(ItemStack::getAmount).sum();
    }

    private BiomePreChangeEvent preChangeEvent() {
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(pim, atLeastOnce()).callEvent(captor.capture());
        return captor.getAllValues().stream().filter(BiomePreChangeEvent.class::isInstance)
            .map(BiomePreChangeEvent.class::cast).findFirst().orElseThrow();
    }

    private BiomeUpdateTask queuedTask() {
        ArgumentCaptor<BiomeUpdateTask> captor = ArgumentCaptor.forClass(BiomeUpdateTask.class);
        verify(updateQueue).addUpdateTask(captor.capture());
        return captor.getValue();
    }

    private void assertArea(BlockVector expectedMin, BlockVector expectedMax) {
        BiomePreChangeEvent event = preChangeEvent();
        assertEquals(expectedMin, event.getMinCoordinate());
        assertEquals(expectedMax, event.getMaxCoordinate());
    }

    // ---------------------------------------------------------------------
    // Refusal paths
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("canChangeBiome refusals")
    class Refusals {

        @Test
        @DisplayName("Nether biome refused when nether generation is off")
        void testNetherNotGenerated() {
            when(biome.getEnvironment()).thenReturn(World.Environment.NETHER);
            when(iwm.isNetherGenerate(world)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.wrong-world");
        }

        @Test
        @DisplayName("End biome refused when end islands are off")
        void testEndNotIslands() {
            when(biome.getEnvironment()).thenReturn(World.Environment.THE_END);
            when(iwm.isEndIslands(world)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.wrong-world");
        }

        @Test
        @DisplayName("Refused when player has no island")
        void testNoIsland() {
            when(im.getIsland(world, callerUser)).thenReturn(null);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.player-has-no-island");
        }

        @Test
        @DisplayName("Refused when caller stands in a different environment than the biome")
        void testCallerInWrongEnvironment() {
            // Nether is enabled for the game mode, but the player stands in the overworld
            when(biome.getEnvironment()).thenReturn(World.Environment.NETHER);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.wrong-world");
        }

        @Test
        @DisplayName("Refused when biome is not unlocked")
        void testNotUnlocked() {
            when(islandData.isUnlocked(biome)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-unlocked");
        }

        @Test
        @DisplayName("Refused as not unlocked when there is no island data")
        void testNoIslandData() {
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, callerUser, biome, null, world,
                UpdateMode.ISLAND, 1, true);
            assertFalse(helper.canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-unlocked");
        }

        @Test
        @DisplayName("Refused when biome is not purchased")
        void testNotPurchased() {
            when(addonManager.isPurchased(islandData, biome)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-purchased");
        }

        @Test
        @DisplayName("Refused when user lacks the update mode permission")
        void testNoUpdateModePermission() {
            player.setOp(false);
            BiomeUpdateHelper helper = helper(UpdateMode.CHUNK, 1, true);
            assertFalse(helper.hasPermissionToUpdateMode());
            assertFalse(helper.canChangeBiome());
            assertLastMessage(callerUser, "general.errors.no-permission");
        }

        @Test
        @DisplayName("Allowed with the specific biome permission for the update mode")
        void testSpecificUpdateModePermission() {
            player.setOp(false);
            org.bukkit.plugin.Plugin permPlugin = mock(org.bukkit.plugin.Plugin.class);
            when(permPlugin.isEnabled()).thenReturn(true);
            player.addAttachment(permPlugin, "bskyblock.biomes.set.range.test_biome", true);
            assertTrue(helper(UpdateMode.RANGE, 4, true).hasPermissionToUpdateMode());
            assertFalse(helper(UpdateMode.CHUNK, 1, true).hasPermissionToUpdateMode());
        }

        @Test
        @DisplayName("Refused when chunk count is zero")
        void testChunkZeroRange() {
            assertFalse(helper(UpdateMode.CHUNK, 0, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "incorrect-range");
        }

        @Test
        @DisplayName("Refused when range is negative")
        void testRangeNegative() {
            assertFalse(helper(UpdateMode.RANGE, -3, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "incorrect-range");
        }

        @Test
        @DisplayName("Refused when player is not on any island")
        void testNotOnIsland() {
            when(im.getIslandAt(any())).thenReturn(Optional.empty());
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.not-on-island");
        }

        @Test
        @DisplayName("Refused when player stands on someone else's island")
        void testOnOtherIsland() {
            when(im.getIslandAt(any())).thenReturn(Optional.of(mock(Island.class)));
            assertFalse(helper(UpdateMode.CHUNK, 1, true).canChangeBiome());
            assertLastMessage(callerUser, "general.errors.not-on-island");
        }

        @Test
        @DisplayName("Refused when island rank is too low")
        void testNoRank() {
            when(island.isAllowed(any(User.class), any())).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "no-rank");
        }

        @Test
        @DisplayName("Island mode refused when world protection flag is off")
        void testIslandModeWithoutWorldProtection() {
            disableWorldProtection();
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            // Sent with the same prefix as every other message.
            assertLastMessage(callerUser, BiomesAddon.BIOMES_WORLD_PROTECTION.getHintReference());
            assertTrue(callerUser.getLastMessageKey().startsWith("biomes.conversations.prefix"));
        }

        @Test
        @DisplayName("Chunk mode allowed when world protection flag is off")
        void testChunkModeWithoutWorldProtection() {
            disableWorldProtection();
            when(im.getIslandAt(any())).thenReturn(Optional.empty());
            assertTrue(helper(UpdateMode.CHUNK, 1, true).canChangeBiome());
            assertNull(callerUser.getLastMessageKey());
        }

        @Test
        @DisplayName("A failed check never withdraws money or items")
        void testFailedCheckTakesNothing() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            when(addonManager.isPurchased(islandData, biome)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            verify(updateQueue, never()).addUpdateTask(any());
            assertEquals(10, countDiamonds());
        }
    }

    // ---------------------------------------------------------------------
    // Forced (admin) paths
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Forced changes")
    class Forced {

        private User console() {
            User console = mock(User.class);
            when(console.isPlayer()).thenReturn(false);
            when(console.getName()).thenReturn("Console");
            return console;
        }

        @Test
        @DisplayName("Forced change skips unlock, purchase and cost checks")
        void testForcedSkipsChecks() {
            when(islandData.isUnlocked(biome)).thenReturn(false);
            when(addonManager.isPurchased(islandData, biome)).thenReturn(false);
            when(vaultHook.has(any(User.class), anyDouble())).thenReturn(false);
            assertTrue(helper(UpdateMode.ISLAND, 1, false).canChangeBiome());
            verify(vaultHook, never()).has(any(User.class), anyDouble());
        }

        @Test
        @DisplayName("Forced island mode without world protection refused for player")
        void testForcedIslandNoProtectionPlayer() {
            disableWorldProtection();
            assertFalse(helper(UpdateMode.ISLAND, 1, false).canChangeBiome());
            assertLastMessage(callerUser, BiomesAddon.BIOMES_WORLD_PROTECTION.getHintReference());
        }

        @Test
        @DisplayName("Forced island mode without world protection refused for console")
        void testForcedIslandNoProtectionConsole() {
            disableWorldProtection();
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, console(), callerUser, biome, islandData,
                world, UpdateMode.ISLAND, 1, false);
            assertFalse(helper.canChangeBiome());
            verify(addon).logWarning(anyString());
        }

        @Test
        @DisplayName("Forced chunk mode without world protection uses online target")
        void testForcedChunkNoProtectionOnlineTarget() {
            disableWorldProtection();
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, console(), callerUser, biome, islandData,
                world, UpdateMode.CHUNK, 1, false);
            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Forced chunk mode with world protection: admin not on island")
        void testForcedAdminNotOnIsland() {
            User target = User.getInstance(server.addPlayer());
            when(im.getIsland(world, target)).thenReturn(island);
            when(im.getIslandAt(any())).thenReturn(Optional.empty());
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, target, biome, islandData,
                world, UpdateMode.CHUNK, 1, false);
            assertFalse(helper.canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "admin-not-on-island");
        }

        @Test
        @DisplayName("Forced chunk mode with world protection: admin on island")
        void testForcedAdminOnIsland() {
            User target = User.getInstance(server.addPlayer());
            when(im.getIsland(world, target)).thenReturn(island);
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, target, biome, islandData,
                world, UpdateMode.CHUNK, 1, false);
            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Forced chunk mode from console: target not on island")
        void testForcedConsoleTargetNotOnIsland() {
            when(im.getIslandAt(any())).thenReturn(Optional.empty());
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, console(), callerUser, biome, islandData,
                world, UpdateMode.RANGE, 8, false);
            assertFalse(helper.canChangeBiome());
            verify(addon).logWarning(anyString());
        }

        @Test
        @DisplayName("Forced chunk mode from console: target on island")
        void testForcedConsoleTargetOnIsland() {
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, console(), callerUser, biome, islandData,
                world, UpdateMode.RANGE, 8, false);
            assertTrue(helper.canChangeBiome());
            verify(addon, never()).logWarning(anyString());
        }

        @Test
        @DisplayName("Forced update takes no money and queues the task")
        void testForcedUpdateTakesNothing() {
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            verify(updateQueue).addUpdateTask(any());
        }
    }

    // ---------------------------------------------------------------------
    // Cost checks
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Cost checks")
    class CostChecks {

        @Test
        @DisplayName("STATIC: not enough money in Vault")
        void testStaticNotEnoughMoneyVault() {
            when(vaultHook.has(callerUser, 100.0)).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-money");
        }

        @Test
        @DisplayName("STATIC: not enough money in Bank")
        void testStaticNotEnoughMoneyBank() {
            useBank(99.0);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-money-bank");
            verify(vaultHook, never()).has(any(User.class), anyDouble());
        }

        @Test
        @DisplayName("STATIC: enough money in Bank")
        void testStaticEnoughMoneyBank() {
            useBank(100.0);
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
        }

        @Test
        @DisplayName("STATIC: missing items")
        void testStaticMissingItems() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 99));
            when(biome.getItemCost()).thenReturn(
                List.of(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36)));
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-items");
        }

        @Test
        @DisplayName("STATIC: has items above one stack")
        void testStaticHasItems() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36));
            when(biome.getItemCost()).thenReturn(
                List.of(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36)));
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
        }

        @Test
        @DisplayName("STATIC: creative mode bypasses item check")
        void testStaticCreativeBypass() {
            player.setGameMode(GameMode.CREATIVE);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 64)));
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
        }

        @Test
        @DisplayName("STATIC: no economy means only items are checked")
        void testStaticNoEconomy() {
            when(addon.isEconomyProvided()).thenReturn(false);
            when(vaultHook.has(any(User.class), anyDouble())).thenReturn(false);
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            verify(vaultHook, never()).has(any(User.class), anyDouble());
        }

        @Test
        @DisplayName("PER_USAGE: Vault cost includes increment")
        void testPerUsageVaultCost() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(2);
            when(vaultHook.has(any(User.class), anyDouble())).thenReturn(false);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            verify(vaultHook).has(callerUser, 200.0);
            assertLastMessage(callerUser, ERRORS + "not-enough-money");
        }

        @Test
        @DisplayName("PER_USAGE: Bank balance too low for incremented cost")
        void testPerUsageBankTooLow() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(2);
            useBank(199.0);
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-money-bank");
        }

        @Test
        @DisplayName("PER_USAGE: Bank balance sufficient for incremented cost")
        void testPerUsageBankEnough() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(2);
            useBank(200.0);
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
        }

        @Test
        @DisplayName("PER_USAGE: item amount includes increment")
        void testPerUsageItems() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(biome.getCostIncrement()).thenReturn(1.0);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(2);
            when(addon.isEconomyProvided()).thenReturn(false);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 1)));
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 2));
            assertFalse(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-items");

            callerUser.clearLastMessageKey();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 1));
            assertTrue(helper(UpdateMode.ISLAND, 1, true).canChangeBiome());
        }

        @Test
        @DisplayName("PER_BLOCK: Vault cost scales with block count")
        void testPerBlockVaultCost() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(biome.getCost()).thenReturn(0.5);
            when(vaultHook.has(any(User.class), anyDouble())).thenReturn(false);
            // RANGE 10 at 200,64,200 -> 192..204, 56..68, 192..204 inclusive -> 13*13*13 = 2197 blocks
            assertFalse(helper(UpdateMode.RANGE, 10, true).canChangeBiome());
            verify(vaultHook).has(callerUser, 1098.5);
            assertLastMessage(callerUser, ERRORS + "not-enough-money");
        }

        @Test
        @DisplayName("PER_BLOCK: Bank balance checked against block cost")
        void testPerBlockBank() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(biome.getCost()).thenReturn(0.5);
            useBank(1098.0);
            assertFalse(helper(UpdateMode.RANGE, 10, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-money-bank");

            callerUser.clearLastMessageKey();
            useBank(1098.5);
            assertTrue(helper(UpdateMode.RANGE, 10, true).canChangeBiome());
        }

        @Test
        @DisplayName("PER_BLOCK: item cost scales with block count")
        void testPerBlockItems() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(addon.isEconomyProvided()).thenReturn(false);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 1)));
            // RANGE 2 at 200,64,200 -> 196..200, 60..64, 196..200 inclusive -> 5*5*5 = 125 blocks
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 60));
            assertFalse(helper(UpdateMode.RANGE, 2, true).canChangeBiome());
            assertLastMessage(callerUser, ERRORS + "not-enough-items");

            callerUser.clearLastMessageKey();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 1));
            assertTrue(helper(UpdateMode.RANGE, 2, true).canChangeBiome());
        }
    }

    // ---------------------------------------------------------------------
    // Area calculation
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Area calculation")
    class Area {

        private void run(UpdateMode mode, int range) {
            BiomeUpdateHelper helper = helper(mode, range, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
        }

        @Test
        @DisplayName("ISLAND mode covers the whole island and world height")
        void testIslandArea() {
            run(UpdateMode.ISLAND, 1);
            assertArea(new BlockVector(0, -64, 0), new BlockVector(399, 320, 399));
        }

        @Test
        @DisplayName("ISLAND mode with protection range")
        void testIslandAreaProtectionRange() {
            when(biomesSettings.isUseProtectionRange()).thenReturn(true);
            run(UpdateMode.ISLAND, 1);
            assertArea(new BlockVector(100, -64, 100), new BlockVector(299, 320, 299));
        }

        @Test
        @DisplayName("ISLAND mode clamps an unaligned island edge inside the island")
        void testIslandAreaUnalignedEdge() {
            when(island.getMinX()).thenReturn(-199);
            when(island.getMinZ()).thenReturn(-199);
            run(UpdateMode.ISLAND, 1);
            assertArea(new BlockVector(-196, -64, -196), new BlockVector(399, 320, 399));
        }

        @Test
        @DisplayName("CHUNK mode with one chunk")
        void testChunkAreaOne() {
            run(UpdateMode.CHUNK, 1);
            assertArea(new BlockVector(192, -64, 192), new BlockVector(207, 320, 207));
        }

        @Test
        @DisplayName("CHUNK mode with two chunks")
        void testChunkAreaTwo() {
            run(UpdateMode.CHUNK, 2);
            assertArea(new BlockVector(176, -64, 176), new BlockVector(223, 320, 223));
        }

        @Test
        @DisplayName("CHUNK mode is limited by the island minimum edge")
        void testChunkAreaClampedAtMin() {
            player.teleport(new Location(serverWorld, 5, 64, 5));
            run(UpdateMode.CHUNK, 3);
            BiomePreChangeEvent event = preChangeEvent();
            assertEquals(0, event.getMinX());
            assertEquals(0, event.getMinZ());
            assertEquals(47, event.getMaxX());
            assertEquals(47, event.getMaxZ());
        }

        @Test
        @DisplayName("RANGE mode is a cube around the player, normalised by 4")
        void testRangeArea() {
            run(UpdateMode.RANGE, 10);
            assertArea(new BlockVector(192, 56, 192), new BlockVector(204, 68, 204));
        }

        @Test
        @DisplayName("RANGE mode is limited by world height")
        void testRangeAreaWorldHeight() {
            player.teleport(new Location(serverWorld, 200, -60, 200));
            run(UpdateMode.RANGE, 20);
            BiomePreChangeEvent event = preChangeEvent();
            assertEquals(-64, event.getMinY());
            assertEquals(-52, event.getMaxY());
        }

        @Test
        @DisplayName("Without world protection the area is limited by island distance")
        void testAreaWithoutWorldProtection() {
            disableWorldProtection();
            player.teleport(new Location(serverWorld, 1000, 64, 1000));
            run(UpdateMode.RANGE, 1000);
            // island distance 200 around the player: 800..1200
            assertArea(new BlockVector(800, -64, 800), new BlockVector(1200, 320, 1200));
        }
    }

    // ---------------------------------------------------------------------
    // Withdrawals and update start
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Withdrawals")
    class Withdrawals {

        private BiomeUpdateHelper checkedHelper(UpdateMode mode, int range) {
            BiomeUpdateHelper helper = helper(mode, range, true);
            assertTrue(helper.canChangeBiome());
            return helper;
        }

        @Test
        @DisplayName("STATIC: Vault money and items above one stack are taken and task is queued")
        void testStaticWithdrawVaultAndItems() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 64),
                new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(
                List.of(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36)));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);
            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            assertEquals(138, countDiamonds());

            helper.updateIslandBiome();

            verify(vaultHook).withdraw(callerUser, 100.0);
            assertEquals(38, countDiamonds());
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("STATIC: Vault failure stops the change and takes no items")
        void testStaticVaultFailure() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);
            when(vaultHook.withdraw(any(User.class), anyDouble()))
                .thenReturn(new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, "broke"));

            helper.updateIslandBiome();

            assertLastMessage(callerUser, ERRORS + "could-not-remove-money");
            verify(addon).logError("broke");
            verify(updateQueue, never()).addUpdateTask(any());
            assertEquals(10, countDiamonds());
        }

        @Test
        @DisplayName("STATIC: Bank withdrawal success queues the task")
        void testStaticBankSuccess() {
            useBank(500.0);
            when(bankManager.withdraw(any(User.class), any(Island.class), any(Money.class), any(TxType.class)))
                .thenReturn(CompletableFuture.completedFuture(BankResponse.SUCCESS));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);

            helper.updateIslandBiome();

            ArgumentCaptor<Money> money = ArgumentCaptor.forClass(Money.class);
            verify(bankManager).withdraw(eq(callerUser), eq(island), money.capture(), eq(TxType.WITHDRAW));
            assertEquals(100.0, money.getValue().getValue(), 0.0001);
            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("STATIC: Bank withdrawal failure stops the change")
        void testStaticBankFailure() {
            useBank(500.0);
            when(bankManager.withdraw(any(User.class), any(Island.class), any(Money.class), any(TxType.class)))
                .thenReturn(CompletableFuture.completedFuture(BankResponse.FAILURE_LOW_BALANCE));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);

            helper.updateIslandBiome();

            assertLastMessage(callerUser, ERRORS + "could-not-remove-money");
            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("STATIC: items gone after the check stop the change")
        void testStaticItemsGoneBeforeWithdraw() {
            when(addon.isEconomyProvided()).thenReturn(false);
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);
            player.getInventory().clear();

            helper.updateIslandBiome();

            assertLastMessage(callerUser, ERRORS + "could-not-remove-items");
            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("STATIC: creative mode takes no items")
        void testStaticCreativeTakesNoItems() {
            when(addon.isEconomyProvided()).thenReturn(false);
            player.setGameMode(GameMode.CREATIVE);
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);

            helper.updateIslandBiome();

            assertEquals(10, countDiamonds());
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("PER_USAGE: money and items include the increment")
        void testPerUsageWithdraw() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(biome.getCostIncrement()).thenReturn(2.0);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(3);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 1)));
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);

            helper.updateIslandBiome();

            // money 100 + 2*3 = 106, items 1 + 6 = 7
            verify(vaultHook).withdraw(callerUser, 106.0);
            assertEquals(3, countDiamonds());
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("PER_USAGE: Vault failure stops the change")
        void testPerUsageVaultFailure() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.ISLAND, 1);
            when(vaultHook.withdraw(any(User.class), anyDouble()))
                .thenReturn(new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, "no"));

            helper.updateIslandBiome();

            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("PER_BLOCK: money and items scale with block count")
        void testPerBlockWithdraw() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(biome.getCost()).thenReturn(0.25);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 1)));
            // RANGE 2 -> 125 blocks
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 64),
                new ItemStack(Material.DIAMOND, 3));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.RANGE, 2);

            helper.updateIslandBiome();

            verify(vaultHook).withdraw(callerUser, 31.25);
            assertEquals(6, countDiamonds());
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("PER_BLOCK: Vault failure stops the change and takes no items")
        void testPerBlockVaultFailure() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 1)));
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 64));
            BiomeUpdateHelper helper = checkedHelper(UpdateMode.RANGE, 2);
            when(vaultHook.withdraw(any(User.class), anyDouble()))
                .thenReturn(new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, "no"));

            helper.updateIslandBiome();

            verify(updateQueue, never()).addUpdateTask(any());
            assertEquals(128, countDiamonds());
        }
    }

    // ---------------------------------------------------------------------
    // Fixed bugs
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Fixed bugs")
    class FixedBugs {

        private CompletableFuture<BankResponse> pendingBank() {
            useBank(500.0);
            CompletableFuture<BankResponse> pending = new CompletableFuture<>();
            when(bankManager.withdraw(any(User.class), any(Island.class), any(Money.class), any(TxType.class)))
                .thenReturn(pending);
            return pending;
        }

        @Test
        @DisplayName("Bank: change waits for the withdrawal and goes ahead on success")
        void testBankWaitsForSuccess() {
            CompletableFuture<BankResponse> pending = pendingBank();
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();
            verify(updateQueue, never()).addUpdateTask(any());

            pending.complete(BankResponse.SUCCESS);
            verify(updateQueue).addUpdateTask(any());
        }

        @Test
        @DisplayName("Bank: late failure queues nothing and gives the items back")
        void testBankLateFailure() {
            CompletableFuture<BankResponse> pending = pendingBank();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();
            pending.complete(BankResponse.FAILURE_LOW_BALANCE);

            verify(updateQueue, never()).addUpdateTask(any());
            assertLastMessage(callerUser, ERRORS + "could-not-remove-money");
            assertEquals(10, countDiamonds());
        }

        @Test
        @DisplayName("Bank: a withdrawal that fails with an exception is reported and changes nothing")
        void testBankExceptionalFailure() {
            CompletableFuture<BankResponse> pending = pendingBank();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();
            pending.completeExceptionally(new IllegalStateException("database down"));

            verify(updateQueue, never()).addUpdateTask(any());
            assertLastMessage(callerUser, ERRORS + "could-not-remove-money");
            assertEquals(10, countDiamonds());
        }

        @Test
        @DisplayName("Bank: result from another thread is handled on the main thread")
        void testBankResultOffMainThread() {
            CompletableFuture<BankResponse> pending = pendingBank();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            // Bank completes on the database thread
            mockedBukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
            pending.complete(BankResponse.SUCCESS);

            // Nothing is taken or queued until the main thread task runs
            ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
            verify(sch).runTask(eq(plugin), task.capture());
            assertEquals(10, countDiamonds());
            verify(updateQueue, never()).addUpdateTask(any());
            verify(islandData, never()).increaseBiomeChangeCounter(any(BiomesObject.class));
            assertNull(callerUser.getLastMessageKey());

            mockedBukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
            task.getValue().run();
            assertEquals(5, countDiamonds());
            verify(updateQueue).addUpdateTask(any());
            verify(islandData).increaseBiomeChangeCounter(biome);
            assertLastMessage(callerUser, "biomes.messages.update-done");
        }

        @Test
        @DisplayName("Bank: items gone while waiting for the Bank give the money back")
        void testBankRefundWhenItemsGone() {
            CompletableFuture<BankResponse> pending = pendingBank();
            when(bankManager.deposit(any(User.class), any(Island.class), any(Money.class), any(TxType.class)))
                .thenReturn(CompletableFuture.completedFuture(BankResponse.SUCCESS));
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            player.getInventory().clear();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 3));
            pending.complete(BankResponse.SUCCESS);

            ArgumentCaptor<Money> refund = ArgumentCaptor.forClass(Money.class);
            verify(bankManager).deposit(eq(callerUser), eq(island), refund.capture(), eq(TxType.DEPOSIT));
            assertEquals(100.0, refund.getValue().getValue(), 0.0001);
            assertEquals(3, countDiamonds());
            assertLastMessage(callerUser, ERRORS + "could-not-remove-items");
            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("Vault: items gone during the withdrawal give the money back")
        void testVaultRefundWhenItemsGone() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            when(vaultHook.withdraw(any(User.class), anyDouble())).thenAnswer(inv -> {
                player.getInventory().clear();
                return new EconomyResponse(100, 0, EconomyResponse.ResponseType.SUCCESS, null);
            });
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();

            verify(vaultHook).deposit(callerUser, 100.0);
            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("Items missing at withdrawal: no money is taken and remaining items are kept")
        void testNoMoneyTakenWhenItemsMissing() {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());
            player.getInventory().clear();
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 3));

            helper.updateIslandBiome();

            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            assertEquals(3, countDiamonds());
            assertLastMessage(callerUser, ERRORS + "could-not-remove-items");
            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("PER_BLOCK: RANGE 1 costs one block")
        void testPerBlockRangeOneNotFree() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            BiomeUpdateHelper helper = helper(UpdateMode.RANGE, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();

            verify(vaultHook).withdraw(callerUser, 100.0);
        }

        @Test
        @DisplayName("CHUNK mode reaches the island's last block at the max edge")
        void testChunkMaxEdge() {
            player.teleport(new Location(serverWorld, 390, 64, 390));
            BiomeUpdateHelper helper = helper(UpdateMode.CHUNK, 2, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            BiomePreChangeEvent event = preChangeEvent();
            assertEquals(399, event.getMaxX());
            assertEquals(399, event.getMaxZ());
        }

        @Test
        @DisplayName("Forced CHUNK change by an admin uses the admin's location")
        void testForcedAdminArea() {
            PlayerMock targetPlayer = server.addPlayer();
            targetPlayer.teleport(new Location(serverWorld, 40, 64, 40));
            User target = User.getInstance(targetPlayer);
            when(im.getIsland(world, target)).thenReturn(island);
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, target, biome, islandData, world,
                UpdateMode.CHUNK, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            // Admin stands at 200, 64, 200 -> chunk 12
            assertArea(new BlockVector(192, -64, 192), new BlockVector(207, 320, 207));
        }

        private User offlineTarget() {
            User target = mock(User.class);
            when(target.isOnline()).thenReturn(false);
            when(target.getName()).thenReturn("offline");
            when(im.getIsland(world, target)).thenReturn(island);
            return target;
        }

        @Test
        @DisplayName("Forced CHUNK change for an offline target uses the caller's location")
        void testForcedOfflineTargetUsesCaller() {
            disableWorldProtection();
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, offlineTarget(), biome, islandData,
                world, UpdateMode.CHUNK, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            assertArea(new BlockVector(192, -64, 192), new BlockVector(207, 320, 207));
        }

        @Test
        @DisplayName("Forced CHUNK change from console for an offline target is refused")
        void testForcedOfflineTargetConsole() {
            disableWorldProtection();
            User console = mock(User.class);
            when(console.isPlayer()).thenReturn(false);
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, console, offlineTarget(), biome, islandData,
                world, UpdateMode.CHUNK, 1, false);
            assertFalse(helper.canChangeBiome());
            verify(addon).logWarning("Target Player is not online. Cannot find biome change location!");
        }

        @Test
        @DisplayName("Cancelled pre-change event takes nothing and queues nothing")
        void testCancelledPreChangeEvent() {
            doAnswer(inv -> {
                if (inv.getArgument(0) instanceof BiomePreChangeEvent event) {
                    event.setCancelled(true);
                }
                return null;
            }).when(pim).callEvent(any());
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 10));
            when(biome.getItemCost()).thenReturn(List.of(new ItemStack(Material.DIAMOND, 5)));
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());

            helper.updateIslandBiome();

            assertTrue(preChangeEvent().isCancelled());
            verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
            verify(updateQueue, never()).addUpdateTask(any());
            verify(islandData, never()).increaseBiomeChangeCounter(any(BiomesObject.class));
            assertEquals(10, countDiamonds());
        }

        @Test
        @DisplayName("Forced ISLAND change for an offline target finishes and is logged")
        void testForcedIslandOfflineTarget() {
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, offlineTarget(), biome, islandData,
                world, UpdateMode.ISLAND, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();

            assertLastMessage(callerUser, "biomes.messages.update-done");
            verify(addon).log(anyString());
        }
    }

    // ---------------------------------------------------------------------
    // Update start
    // ---------------------------------------------------------------------

    @Nested
    @DisplayName("Starting the update")
    class UpdateStart {

        private BiomeUpdateHelper start() {
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, true);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            return helper;
        }

        @Test
        @DisplayName("Queued task targets the island and overworld")
        void testTaskQueued() {
            start();
            BiomeUpdateTask task = queuedTask();
            assertEquals("island-id", task.getIslandId());
            assertSame(world, task.getWorld());
            assertTrue(task.getNumberOfChunks() > 0);
        }

        /**
         * The ownership change listener and requests that skip the checks call updateIslandBiome without
         * canChangeBiome. The island and area must still be found, instead of the update failing on a null island.
         */
        @Test
        @DisplayName("Update without the checks first still finds the island and area")
        void testUpdateWithoutChecks() {
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, false);

            helper.updateIslandBiome();

            BiomeUpdateTask task = queuedTask();
            assertEquals("island-id", task.getIslandId());
            assertTrue(task.getNumberOfChunks() > 0);
            assertSame(island, preChangeEvent().getIsland());
        }

        @Test
        @DisplayName("Update without the checks first does nothing when the target has no island")
        void testUpdateWithoutChecksNoIsland() {
            when(im.getIsland(any(World.class), any(User.class))).thenReturn(null);
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, false);

            helper.updateIslandBiome();

            verify(updateQueue, never()).addUpdateTask(any());
        }

        @Test
        @DisplayName("Nether biome is applied in the nether world")
        void testNetherWorld() {
            when(biome.getEnvironment()).thenReturn(World.Environment.NETHER);
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            assertSame(netherWorld, queuedTask().getWorld());
        }

        @Test
        @DisplayName("End biome is applied in the end world")
        void testEndWorld() {
            when(biome.getEnvironment()).thenReturn(World.Environment.THE_END);
            BiomeUpdateHelper helper = helper(UpdateMode.ISLAND, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            assertSame(endWorld, queuedTask().getWorld());
        }

        @Test
        @DisplayName("Pre-change event is fired with island and user")
        void testPreChangeEvent() {
            start();
            BiomePreChangeEvent event = preChangeEvent();
            assertSame(island, event.getIsland());
            assertSame(callerUser, event.getUser());
            assertSame(biome, event.getBiomesObject());
        }

        @Test
        @DisplayName("Island data usage counter is increased and saved")
        void testUsageCounterMock() {
            start();
            verify(islandData).increaseBiomeChangeCounter(biome);
            verify(addonManager).saveIslandData(islandData);
        }

        @Test
        @DisplayName("Real island data counter goes up by one")
        void testUsageCounterReal() {
            BiomesIslandDataObject data = new BiomesIslandDataObject();
            data.setUniqueId("island-id");
            when(addonManager.isPurchased(data, biome)).thenReturn(true);
            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, callerUser, biome, data, world,
                UpdateMode.ISLAND, 1, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            assertEquals(1, data.getBiomeChangeCounter(biome));
            verify(addonManager).saveIslandData(data);
        }

        @Test
        @DisplayName("Finished update sends done message and fires changed event")
        void testFinished() {
            start();
            assertLastMessage(callerUser, "biomes.messages.update-done");
            ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
            verify(pim, atLeastOnce()).callEvent(captor.capture());
            BiomeChangedEvent changed = captor.getAllValues().stream().filter(BiomeChangedEvent.class::isInstance)
                .map(BiomeChangedEvent.class::cast).findFirst().orElseThrow();
            assertEquals(UpdateQueue.Result.FINISHED, changed.getResult());
            verify(addon).log(anyString());
        }

        @Test
        @DisplayName("Timed out update sends timeout message")
        void testTimeout() {
            when(updateQueue.addUpdateTask(any()))
                .thenReturn(CompletableFuture.completedFuture(UpdateQueue.Result.TIMEOUT));
            start();
            assertLastMessage(callerUser, ERRORS + "timeout");
            verify(addon).logWarning(anyString());
        }

        @Test
        @DisplayName("Failed update sends failed message")
        void testFailed() {
            when(updateQueue.addUpdateTask(any()))
                .thenReturn(CompletableFuture.completedFuture(UpdateQueue.Result.FAILED));
            start();
            assertLastMessage(callerUser, ERRORS + "failed");
            verify(addon).logError(anyString());
        }
    }
}
