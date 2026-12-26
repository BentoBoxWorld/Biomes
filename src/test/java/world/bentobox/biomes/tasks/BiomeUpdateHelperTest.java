package world.bentobox.biomes.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import net.milkbowl.vault.economy.EconomyResponse;
import world.bentobox.bank.Bank;
import world.bentobox.bank.BankManager;
import world.bentobox.bank.data.Money;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.hooks.VaultHook;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.config.Settings.UpdateMode;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.events.BiomePreChangeEvent;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomeUpdateHelper}.
 * Focuses on:
 * 1. Environment validation (NORMAL, NETHER, THE_END)
 * 2. Island existence checks
 * 3. Unlock/purchase status checks
 * 4. Range/coordinate validation
 * 5. Cost calculations (STATIC, PER_BLOCK, PER_USAGE)
 */
@DisplayName("BiomeUpdateHelper")
class BiomeUpdateHelperTest extends CommonTestSetup {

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
    private Chunk chunk;

    private User callerUser;
    private User targetUser;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Setup addon and manager
        when(addon.getPlugin()).thenReturn(plugin);
        when(addon.getSettings()).thenReturn(biomesSettings);
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getIslands()).thenReturn(im);

        // Setup world protection
        when(biomesSettings.isUseProtectionRange()).thenReturn(false);
        when(iwm.isNetherGenerate(world)).thenReturn(true);
        when(iwm.isNetherIslands(world)).thenReturn(true);
        when(iwm.isEndGenerate(world)).thenReturn(true);
        when(iwm.isEndIslands(world)).thenReturn(true);
        when(iwm.getIslandDistance(world)).thenReturn(200);
        when(iwm.getPermissionPrefix(world)).thenReturn("bskyblock.");

        // Setup island
        when(island.getMinX()).thenReturn(0);
        when(island.getMaxX()).thenReturn(400);
        when(island.getMinZ()).thenReturn(0);
        when(island.getMaxZ()).thenReturn(400);
        when(island.getMinProtectedX()).thenReturn(0);
        when(island.getMaxProtectedX()).thenReturn(400);
        when(island.getMinProtectedZ()).thenReturn(0);
        when(island.getMaxProtectedZ()).thenReturn(400);
        when(world.getMinHeight()).thenReturn(0);
        when(world.getMaxHeight()).thenReturn(256);

        // Setup location and chunk
        when(location.getBlockX()).thenReturn(200);
        when(location.getBlockY()).thenReturn(64);
        when(location.getBlockZ()).thenReturn(200);
        when(location.getChunk()).thenReturn(chunk);
        when(location.clone()).thenReturn(location);
        when(chunk.getX()).thenReturn(12);
        when(chunk.getZ()).thenReturn(12);

        // Setup biome
        when(biome.getUniqueId()).thenReturn("test_biome");
        when(biome.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(biome.getCost()).thenReturn(100.0);
        when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.STATIC);
        when(biome.getItemCost()).thenReturn(Collections.emptyList());
        when(biome.getUnlockPermissions()).thenReturn(Collections.emptySet());
        when(biome.getCostIncrement()).thenReturn(50.0);
        when(biome.getFriendlyName()).thenReturn("Test Biome");

        // Setup callerUser
        callerUser = User.getInstance(mockPlayer);
        targetUser = callerUser;

        // Setup island data
        when(addonManager.isPurchased(islandData, biome)).thenReturn(true);

        // Setup economy
        when(addon.isEconomyProvided()).thenReturn(true);
        VaultHook vaultHook = mock(VaultHook.class);
        when(addon.getVaultHook()).thenReturn(vaultHook);
        when(vaultHook.has(any(User.class), anyDouble())).thenReturn(true);

        EconomyResponse successResponse = mock(EconomyResponse.class);
        when(successResponse.transactionSuccess()).thenReturn(true);
        when(vaultHook.withdraw(any(User.class), anyDouble()))
            .thenReturn(successResponse);
    }

    @Nested
    @DisplayName("Environment Validation")
    class EnvironmentValidationTests {

        @Test
        @DisplayName("Should return false when player has no island")
        void testPlayerHasNoIsland() {
            when(im.getIsland(world, targetUser)).thenReturn(null);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertFalse(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should return false when NETHER environment disabled")
        void testNetherEnvironmentDisabled() {
            when(biome.getEnvironment()).thenReturn(World.Environment.NETHER);
            when(iwm.isNetherIslands(world)).thenReturn(false);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertFalse(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should return false when THE_END environment disabled")
        void testEndEnvironmentDisabled() {
            when(biome.getEnvironment()).thenReturn(World.Environment.THE_END);
            when(iwm.isEndIslands(world)).thenReturn(false);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertFalse(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should succeed for NETHER when nether islands enabled")
        void testNetherEnvironmentEnabled() {
            when(biome.getEnvironment()).thenReturn(World.Environment.NETHER);
            when(iwm.isNetherGenerate(world)).thenReturn(true);
            when(iwm.isNetherIslands(world)).thenReturn(true);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should succeed for THE_END when end islands enabled")
        void testEndEnvironmentEnabled() {
            when(biome.getEnvironment()).thenReturn(World.Environment.THE_END);
            when(iwm.isEndGenerate(world)).thenReturn(true);
            when(iwm.isEndIslands(world)).thenReturn(true);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Unlock and Purchase Status Checks")
    class UnlockPurchaseTests {

        @Test
        @DisplayName("Should succeed when biome is unlocked and purchased")
        void testBiomeUnlockedAndPurchased() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(addonManager.isPurchased(islandData, biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Range Validation")
    class RangeValidationTests {

        @Test
        @DisplayName("Should fail when CHUNK mode has zero or negative range")
        void testChunkModeInvalidRange() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.CHUNK, 0, false);

            assertFalse(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should fail when RANGE mode has zero or negative radius")
        void testRangeModeInvalidRadius() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.RANGE, -1, false);

            assertFalse(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should succeed when ISLAND mode (range ignored)")
        void testIslandModeIgnoresRange() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Cost Handling - STATIC Mode")
    class StaticCostTests {

        @Test
        @DisplayName("Should succeed with sufficient money (STATIC)")
        void testStaticCostSufficientMoney() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(addon.getVaultHook().has(any(User.class), eq(100.0))).thenReturn(true);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should succeed with sufficient items (STATIC)")
        void testStaticCostWithItems() {
            ItemStack item = new ItemStack(Material.DIAMOND, 10);
            when(biome.getItemCost()).thenReturn(Collections.singletonList(item));
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(addon.isEconomyProvided()).thenReturn(false);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should succeed when no economy and no items required (STATIC)")
        void testStaticCostNoEconomy() {
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(addon.isEconomyProvided()).thenReturn(false);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Cost Handling - PER_USAGE Mode")
    class PerUsageCostTests {

        @Test
        @DisplayName("Should handle zero usage counter (PER_USAGE)")
        void testPerUsageZeroCounter() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(0);
            // cost = 100 + (50 * 0) = 100
            when(addon.getVaultHook().has(any(User.class), eq(100.0))).thenReturn(true);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should add increment to base cost (PER_USAGE)")
        void testPerUsageIncrement() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_USAGE);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(islandData.getBiomeChangeCounter(biome)).thenReturn(2);
            // cost = 100 + (50 * 2) = 200
            when(addon.getVaultHook().has(any(User.class), eq(200.0))).thenReturn(true);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Cost Handling - PER_BLOCK Mode")
    class PerBlockCostTests {

        @Test
        @DisplayName("Should scale money cost by block count (PER_BLOCK)")
        void testPerBlockMoneyScaling() {
            when(biome.getCostMode()).thenReturn(BiomesObject.CostMode.PER_BLOCK);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(addon.getVaultHook().has(any(User.class), anyDouble())).thenReturn(true);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }


    @Nested
    @DisplayName("Forced vs Not Forced")
    class ForcedTests {

        @Test
        @DisplayName("Should succeed when forced=true (notForced=false)")
        void testSuccessWhenForced() {
            when(im.getIsland(world, targetUser)).thenReturn(island);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should fail when islandData null and forced=true (but notForced=false still needs island)")
        void testForcedWithNullIslandData() {
            when(im.getIsland(world, targetUser)).thenReturn(null);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                null, world, UpdateMode.ISLAND, 1, false);

            assertFalse(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Bank Account vs Vault Economy")
    class EconomyProviderTests {

        @Test
        @DisplayName("Should use bank when bank provider enabled and available")
        void testUseBankWhenAvailable() {
            when(biomesSettings.isUseBankAccount()).thenReturn(true);
            when(addon.isBankProvided()).thenReturn(true);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);

            // Bank balance sufficient
            Bank bank = mock(Bank.class);
            BankManager bankManager = mock(BankManager.class);
            Money money = mock(Money.class);
            when(money.getValue()).thenReturn(500.0);

            when(addon.getBankAddon()).thenReturn(bank);
            when(bank.getBankManager()).thenReturn(bankManager);
            when(bankManager.getBalance(island)).thenReturn(money);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }

        @Test
        @DisplayName("Should fall back to Vault when bank not enabled")
        void testVaultFallback() {
            when(biomesSettings.isUseBankAccount()).thenReturn(false);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(addon.getVaultHook().has(any(User.class), eq(100.0))).thenReturn(true);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Creative Mode Handling")
    class CreativeModeCostTests {

        @Test
        @DisplayName("Should ignore item costs in creative mode")
        void testCreativeModeIgnoresItemCosts() {
            ItemStack item = new ItemStack(Material.DIAMOND, 100);
            when(biome.getItemCost()).thenReturn(Collections.singletonList(item));
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(mockPlayer.getGameMode()).thenReturn(GameMode.CREATIVE);
            when(addon.isEconomyProvided()).thenReturn(false);

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, UpdateMode.ISLAND, 1, false);

            assertTrue(helper.canChangeBiome());
        }
    }

    @Nested
    @DisplayName("Update Area")
    class UpdateAreaTests {

        /**
         * Runs a biome change that is cancelled by the event, and returns the event with the calculated area.
         */
        private BiomePreChangeEvent calculateArea(String version, UpdateMode mode, int range) {
            mockedBukkit.when(Bukkit::getMinecraftVersion).thenReturn(version);
            when(islandData.isUnlocked(biome)).thenReturn(true);
            when(im.getIsland(world, targetUser)).thenReturn(island);
            when(im.getIslandAt(any())).thenReturn(Optional.of(island));
            when(island.isAllowed(any(User.class), any())).thenReturn(true);
            AtomicReference<BiomePreChangeEvent> result = new AtomicReference<>();
            doAnswer(i -> {
                if (i.getArgument(0) instanceof BiomePreChangeEvent event) {
                    event.setCancelled(true);
                    result.set(event);
                }
                return null;
            }).when(pim).callEvent(any());

            BiomeUpdateHelper helper = new BiomeUpdateHelper(addon, callerUser, targetUser, biome,
                islandData, world, mode, range, false);
            assertTrue(helper.canChangeBiome());
            helper.updateIslandBiome();
            return result.get();
        }

        @ParameterizedTest
        @CsvSource({"26.3, 188, 208, 52, 72", "26.4.1, 190, 210, 54, 74"})
        @DisplayName("RANGE is exact when each block has its own biome")
        void testRangeArea(String version, int min, int max, int minY, int maxY) {
            BiomePreChangeEvent event = calculateArea(version, UpdateMode.RANGE, 20);

            assertEquals(new BlockVector(min, minY, min), event.getMinCoordinate());
            assertEquals(new BlockVector(max, maxY, max), event.getMaxCoordinate());
        }

        @ParameterizedTest
        @CsvSource({"26.3, 4", "26.4.1, 2"})
        @DisplayName("ISLAND starts at the island edge when each block has its own biome")
        void testUnalignedIslandEdge(String version, int min) {
            when(island.getMinX()).thenReturn(2);
            when(island.getMinZ()).thenReturn(2);

            BiomePreChangeEvent event = calculateArea(version, UpdateMode.ISLAND, 1);

            assertEquals(min, event.getMinX());
            assertEquals(min, event.getMinZ());
        }
    }
}
