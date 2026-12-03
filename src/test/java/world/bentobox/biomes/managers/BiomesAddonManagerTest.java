package world.bentobox.biomes.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import com.google.common.collect.ImmutableSet;

import net.milkbowl.vault.economy.EconomyResponse;
import world.bentobox.bank.Bank;
import world.bentobox.bank.BankManager;
import world.bentobox.bank.BankResponse;
import world.bentobox.bank.data.Money;
import world.bentobox.bank.data.TxType;
import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.bentobox.hooks.VaultHook;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.events.BiomePurchasedEvent;
import world.bentobox.biomes.events.BiomeUnlockedEvent;
import world.bentobox.biomes.tasks.BiomeUpdateTask;
import world.bentobox.biomes.tasks.UpdateQueue;
import world.bentobox.greenhouses.Greenhouses;
import world.bentobox.level.Level;

/**
 * Tests for {@link BiomesAddonManager}: biome and bundle caches, island data handling, unlocking and purchasing.
 * The JSON database is real (BentoBox is disabled in tests, so saves are synchronous) and writes under
 * {@code database/}, which {@link CommonTestSetup#tearDown()} removes.
 */
class BiomesAddonManagerTest extends CommonTestSetup {

    private static final String GM = "bskyblock";

    @Mock
    private BiomesAddon addon;
    @Mock
    private GameModeAddon gameModeAddon;
    @Mock
    private VaultHook vaultHook;
    @Mock
    private Level level;
    @Mock
    private Bank bank;
    @Mock
    private BankManager bankManager;

    private Settings settings;
    private BiomesAddonManager manager;
    private User user;
    private String islandId;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        settings = new Settings();
        settings.setNotifyUnlockedBiomes(false);
        settings.setUseBankAccount(false);

        // Game mode used by Utils.getGameMode and Utils.getPermissionString
        when(gameModeAddon.getDescription()).thenReturn(new AddonDescription.Builder("main", "BSkyBlock", "1.0").build());
        when(gameModeAddon.getPermissionPrefix()).thenReturn("bskyblock.");
        when(iwm.getAddon(any())).thenReturn(Optional.of(gameModeAddon));
        when(iwm.getPermissionPrefix(any())).thenReturn("bskyblock.");

        when(addon.getPlugin()).thenReturn(plugin);
        when(addon.getLogger()).thenReturn(Logger.getLogger("Biomes-test"));
        when(addon.getSettings()).thenReturn(settings);
        when(addon.getIslands()).thenReturn(im);
        when(addon.getIslandsManager()).thenReturn(im);
        when(addon.getVaultHook()).thenReturn(vaultHook);
        when(addon.getLevelAddon()).thenReturn(level);
        when(addon.getBankAddon()).thenReturn(bank);
        when(bank.getBankManager()).thenReturn(bankManager);
        when(vaultHook.format(anyDouble())).thenAnswer(i -> String.valueOf(i.getArgument(0, Double.class)));

        islandId = "BSkyBlock" + UUID.randomUUID();
        when(island.getUniqueId()).thenReturn(islandId);
        when(island.getWorld()).thenReturn(world);
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(mockPlayer.isOnline()).thenReturn(true);

        // Real item factory, so ItemStack#isSimilar works on MockBukkit inventories.
        mockedBukkit.when(org.bukkit.Bukkit::getItemFactory).thenReturn(server.getItemFactory());
        // Unknown UUIDs are offline players, not deep-stubbed mocks.
        mockedBukkit.when(() -> org.bukkit.Bukkit.getPlayer(any(UUID.class))).thenReturn(null);
        // Tests run on the "main" thread unless a test says otherwise.
        mockedBukkit.when(org.bukkit.Bukkit::isPrimaryThread).thenReturn(true);

        user = User.getInstance(mockPlayer);
        manager = new BiomesAddonManager(addon);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private BiomesObject biome(String id, Biome biome, boolean deployed) {
        BiomesObject b = new BiomesObject();
        b.setUniqueId(id);
        b.setFriendlyName(id);
        b.setBiome(biome);
        b.setEnvironment(World.Environment.NORMAL);
        b.setDeployed(deployed);
        return b;
    }

    private BiomesObject loaded(String id, Biome biome, boolean deployed) {
        BiomesObject b = biome(id, biome, deployed);
        assertTrue(manager.loadBiomes(b, false, null, true));
        return b;
    }

    private BiomesBundleObject bundle(String id, String... biomes) {
        BiomesBundleObject bundle = new BiomesBundleObject();
        bundle.setUniqueId(id);
        bundle.setFriendlyName(id);
        bundle.setBiomeObjects(Set.of(biomes));
        return bundle;
    }

    private void levelIs(long value) {
        when(addon.isLevelProvided()).thenReturn(true);
        when(level.getIslandLevel(any(), any())).thenReturn(value);
    }

    private void economy() {
        when(addon.isEconomyProvided()).thenReturn(true);
    }

    private <T extends Event> List<T> firedEvents(Class<T> type) {
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(pim, org.mockito.Mockito.atLeast(0)).callEvent(captor.capture());
        return captor.getAllValues().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private PlayerMock playerWith(ItemStack... items) {
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        for (ItemStack item : items) {
            player.getInventory().addItem(item);
        }
        return player;
    }

    private int count(PlayerMock player, Material material) {
        return Arrays.stream(player.getInventory().getContents())
            .filter(i -> i != null && i.getType() == material)
            .mapToInt(ItemStack::getAmount).sum();
    }

    private static void assertMessage(User target, String fragment) {
        String key = target.getLastMessageKey();
        assertNotNull(key, "no message sent, expected " + fragment);
        assertTrue(key.contains(fragment), "expected message containing " + fragment + " but was " + key);
    }

    private EconomyResponse response(boolean success) {
        return new EconomyResponse(0, 0,
            success ? EconomyResponse.ResponseType.SUCCESS : EconomyResponse.ResponseType.FAILURE,
            success ? "" : "boom");
    }

    // ---------------------------------------------------------------------
    // Biome cache
    // ---------------------------------------------------------------------

    @Test
    void testCreateBiomeDefaultsAndCaches() {
        BiomesObject created = manager.createBiome(GM + "_new");

        assertNotNull(created);
        assertEquals(GM + "_new", created.getFriendlyName());
        assertEquals(Biome.THE_VOID, created.getBiome());
        assertEquals(World.Environment.NORMAL, created.getEnvironment());
        assertEquals(BiomesObject.CostMode.STATIC, created.getCostMode());
        assertSame(created, manager.getBiomeByID(GM + "_new"));
    }

    @Test
    void testCreateBiomeDuplicateReturnsNull() {
        assertNotNull(manager.createBiome(GM + "_dup"));
        assertNull(manager.createBiome(GM + "_dup"));
    }

    @Test
    void testCreatedBiomeIsPersistedAndReloadedByNewManager() {
        manager.createBiome(GM + "_persisted");

        BiomesAddonManager other = new BiomesAddonManager(addon);

        BiomesObject loaded = other.getBiomeByID(GM + "_persisted");
        assertNotNull(loaded);
        assertEquals(Biome.THE_VOID, loaded.getBiome());
    }

    @Test
    void testContainsBiomeLoadsFromDatabaseWhenNotCached() {
        BiomesObject b = biome(GM + "_db", Biome.DESERT, true);
        manager.saveBiome(b);

        assertNull(manager.getBiomeByID(GM + "_db"));
        assertTrue(manager.containsBiome(GM + "_db"));
        assertEquals(Biome.DESERT, manager.getBiomeByID(GM + "_db").getBiome());
    }

    @Test
    void testContainsBiomeIsCaseInsensitiveAndFalseWhenMissing() {
        loaded(GM + "_plains", Biome.PLAINS, true);

        assertTrue(manager.containsBiome("BSKYBLOCK_PLAINS"));
        assertFalse(manager.containsBiome(GM + "_missing"));
    }

    @Test
    void testLoadBiomesNullBiomeSkippedSilently() {
        BiomesObject b = biome(GM + "_bad", null, true);

        assertFalse(manager.loadBiomes(b, true, null, true));
        assertNull(manager.getBiomeByID(GM + "_bad"));
    }

    @Test
    void testLoadBiomesNullBiomeTellsUser() {
        BiomesObject b = biome(GM + "_bad", null, true);

        assertFalse(manager.loadBiomes(b, true, user, false));
        assertMessage(user, "skipping");
    }

    @Test
    void testLoadBiomesSetsDefaultEnvironment() {
        BiomesObject b = biome(GM + "_env", Biome.PLAINS, true);
        b.setEnvironment(null);

        assertTrue(manager.loadBiomes(b, false, null, true));
        assertEquals(World.Environment.NORMAL, manager.getBiomeByID(GM + "_env").getEnvironment());
    }

    @Test
    void testLoadBiomesNewTellsUserImported() {
        assertTrue(manager.loadBiomes(biome(GM + "_a", Biome.PLAINS, true), false, user, false));
        assertMessage(user, "imported");
    }

    @Test
    void testLoadBiomesExistingWithoutOverwriteKeepsOriginal() {
        BiomesObject original = loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject replacement = biome(GM + "_a", Biome.DESERT, true);

        assertFalse(manager.loadBiomes(replacement, false, user, false));
        assertSame(original, manager.getBiomeByID(GM + "_a"));
        assertMessage(user, "skipping");
    }

    @Test
    void testLoadBiomesExistingWithOverwriteReplaces() {
        loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject replacement = biome(GM + "_a", Biome.DESERT, true);

        assertTrue(manager.loadBiomes(replacement, true, user, false));
        assertSame(replacement, manager.getBiomeByID(GM + "_a"));
        assertMessage(user, "overwriting");
    }

    @Test
    void testRemoveBiomeRemovesFromCacheAndDatabase() {
        BiomesObject created = manager.createBiome(GM + "_gone");

        manager.removeBiome(created);

        assertNull(manager.getBiomeByID(GM + "_gone"));
        assertFalse(manager.containsBiome(GM + "_gone"));
    }

    @Test
    void testRemoveBiomeNotCachedDoesNothing() {
        BiomesObject b = biome(GM + "_db_only", Biome.PLAINS, true);
        manager.saveBiome(b);

        manager.removeBiome(b);

        // Still in database, because removeBiome only acts on cached biomes.
        assertTrue(manager.containsBiome(GM + "_db_only"));
    }

    @Test
    void testReloadPicksUpBiomesAndBundlesSavedToDatabase() {
        manager.saveBiome(biome(GM + "_late", Biome.SWAMP, true));
        manager.saveBundle(bundle(GM + "_late_bundle", GM + "_late"));

        manager.reload();

        assertEquals(Biome.SWAMP, manager.getBiomeByID(GM + "_late").getBiome());
        assertNotNull(manager.getBundleById(GM + "_late_bundle"));
    }

    @Test
    void testGetBiomesFiltersByGameModeAndSorts() {
        BiomesObject b1 = biome(GM + "_b", Biome.PLAINS, true);
        b1.setOrder(2);
        BiomesObject b2 = biome(GM + "_a", Biome.DESERT, false);
        b2.setOrder(1);
        manager.loadBiomes(b1, false, null, true);
        manager.loadBiomes(b2, false, null, true);
        loaded("acidisland_x", Biome.PLAINS, true);

        List<BiomesObject> list = manager.getBiomes(world);

        assertEquals(List.of(b2, b1), list);
    }

    @Test
    void testGetBiomesNonGameModeWorldIsEmpty() {
        loaded(GM + "_a", Biome.PLAINS, true);
        when(iwm.getAddon(any())).thenReturn(Optional.empty());

        assertTrue(manager.getBiomes(world).isEmpty());
        assertFalse(manager.hasAnyBiome(world));
        assertTrue(manager.getBundles(world).isEmpty());
    }

    @Test
    void testHasAnyBiome() {
        assertFalse(manager.hasAnyBiome(world));
        loaded("acidisland_x", Biome.PLAINS, true);
        assertFalse(manager.hasAnyBiome(world));
        loaded(GM + "_a", Biome.PLAINS, true);
        assertTrue(manager.hasAnyBiome(world));
    }

    @Test
    void testGetBiomesForUserFiltersEnvironmentDeploymentAndPermission() {
        BiomesObject visible = loaded(GM + "_visible", Biome.PLAINS, true);
        loaded(GM + "_undeployed", Biome.DESERT, false);
        BiomesObject nether = biome(GM + "_nether", Biome.NETHER_WASTES, true);
        nether.setEnvironment(World.Environment.NETHER);
        manager.loadBiomes(nether, false, null, true);
        BiomesObject permitted = biome(GM + "_permitted", Biome.FOREST, true);
        permitted.setUnlockPermissions(Set.of("perm.ok"));
        manager.loadBiomes(permitted, false, null, true);
        BiomesObject forbidden = biome(GM + "_forbidden", Biome.JUNGLE, true);
        forbidden.setUnlockPermissions(Set.of("perm.ok", "perm.no"));
        manager.loadBiomes(forbidden, false, null, true);
        when(mockPlayer.hasPermission("perm.ok")).thenReturn(true);

        List<BiomesObject> list = manager.getBiomes(world, user);

        assertEquals(2, list.size());
        assertTrue(list.contains(visible));
        assertTrue(list.contains(permitted));
    }

    @Test
    void testWipeGameModeBiomesRemovesOnlyThatGameMode() {
        manager.createBiome(GM + "_a");
        loaded("acidisland_b", Biome.PLAINS, true);

        manager.wipeGameModeBiomes(Optional.of(gameModeAddon));

        assertNull(manager.getBiomeByID(GM + "_a"));
        assertFalse(manager.containsBiome(GM + "_a"));
        assertNotNull(manager.getBiomeByID("acidisland_b"));
        verify(addon).log(contains("All biomes for bskyblock are removed"));
    }

    @Test
    void testWipeGameModeBiomesRemovesThatGameModeBundles() {
        BiomesBundleObject mine = bundle(GM + "_tier1");
        manager.saveBundle(mine);
        manager.loadBundle(mine, false, null);
        BiomesBundleObject theirs = bundle("acidisland_tier1");
        manager.saveBundle(theirs);
        manager.loadBundle(theirs, false, null);

        manager.wipeGameModeBiomes(Optional.of(gameModeAddon));

        assertNull(manager.getBundleById(GM + "_tier1"));
        assertSame(theirs, manager.getBundleById("acidisland_tier1"));
        // Removed from the database too.
        BiomesAddonManager other = new BiomesAddonManager(addon);
        assertNull(other.getBundleById(GM + "_tier1"));
        assertNotNull(other.getBundleById("acidisland_tier1"));
    }

    @Test
    void testWipeGameModeBiomesEmptyOptionalDoesNothing() {
        loaded(GM + "_a", Biome.PLAINS, true);

        manager.wipeGameModeBiomes(Optional.empty());

        assertNotNull(manager.getBiomeByID(GM + "_a"));
        verify(addon, never()).log(any());
    }

    // ---------------------------------------------------------------------
    // Bundle cache
    // ---------------------------------------------------------------------

    @Test
    void testLoadBundleNewTellsUser() {
        BiomesBundleObject b = bundle(GM + "_tier1");

        assertTrue(manager.loadBundle(b, false, user));
        assertSame(b, manager.getBundleById(GM + "_tier1"));
        assertMessage(user, "bundle-loaded");
    }

    @Test
    void testLoadBundleOverwriteAndNoOverwrite() {
        BiomesBundleObject first = bundle(GM + "_tier1");
        BiomesBundleObject second = bundle(GM + "_tier1");
        manager.loadBundle(first, false, null);

        assertFalse(manager.loadBundle(second, false, null));
        assertSame(first, manager.getBundleById(GM + "_tier1"));

        assertTrue(manager.loadBundle(second, true, null));
        assertSame(second, manager.getBundleById(GM + "_tier1"));
    }

    @Test
    void testGetBundlesFiltersByGameMode() {
        BiomesBundleObject mine = bundle(GM + "_tier1");
        manager.loadBundle(mine, false, null);
        manager.loadBundle(bundle("acidisland_tier1"), false, null);

        assertEquals(List.of(mine), manager.getBundles(world));
    }

    @Test
    void testGetBundleByIdMissingIsNull() {
        assertNull(manager.getBundleById("nope"));
    }

    @Test
    void testWipeBundleRemovesFromCacheAndDatabase() {
        BiomesBundleObject b = bundle(GM + "_tier1");
        manager.saveBundle(b);
        manager.loadBundle(b, false, null);

        manager.wipeBundle(b);

        assertNull(manager.getBundleById(GM + "_tier1"));
        manager.reload();
        assertNull(manager.getBundleById(GM + "_tier1"));
    }

    @Test
    void testWipeBundleNotCachedLeavesDatabase() {
        BiomesBundleObject b = bundle(GM + "_tier1");
        manager.saveBundle(b);

        manager.wipeBundle(b);
        manager.reload();

        assertNotNull(manager.getBundleById(GM + "_tier1"));
    }

    // ---------------------------------------------------------------------
    // Island data
    // ---------------------------------------------------------------------

    @Test
    void testGetIslandDataNullInputs() {
        assertNull(manager.getIslandData((Island) null));
        assertNull(manager.getIslandData(null, user));
        assertNull(manager.getIslandData(world, null));
    }

    @Test
    void testGetIslandDataCreatesAndCachesNewData() {
        BiomesIslandDataObject data = manager.getIslandData(island);

        assertNotNull(data);
        assertEquals(islandId, data.getUniqueId());
        assertNull(data.getIslandBundle());
        assertNull(data.getOwnerBundle());
        assertSame(data, manager.getIslandData(island));
    }

    @Test
    void testGetIslandDataByWorldAndUser() {
        when(im.getIsland(world, user)).thenReturn(island);

        BiomesIslandDataObject data = manager.getIslandData(world, user);

        assertNotNull(data);
        assertEquals(islandId, data.getUniqueId());
    }

    @Test
    void testNewIslandDataGetsOwnerBundleFromPermission() {
        PermissionAttachmentInfo pai = new PermissionAttachmentInfo(mockPlayer, "bskyblock.biomes.bundle.tier2", null, true);
        when(mockPlayer.getEffectivePermissions()).thenReturn(Set.of(pai));

        BiomesIslandDataObject data = manager.getIslandData(island);

        assertEquals("tier2", data.getOwnerBundle());
    }

    @Test
    void testIslandDataWithoutOwnerHasNoOwnerBundle() {
        when(island.getOwner()).thenReturn(null);

        BiomesIslandDataObject data = manager.getIslandData(island);

        assertNotNull(data);
        assertNull(data.getOwnerBundle());
    }

    @Test
    void testIslandDataIsPersistedAndLoadedByNewManager() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        data.unlockBiome(GM + "_plains");
        data.increaseBiomeChangeCounter(GM + "_plains");
        data.increaseBiomeChangeCounter(GM + "_plains");
        manager.saveIslandData(data);

        BiomesAddonManager other = new BiomesAddonManager(addon);
        BiomesIslandDataObject reloaded = other.getIslandData(island);

        assertNotSame(data, reloaded);
        assertTrue(reloaded.isUnlocked(GM + "_plains"));
        assertEquals(2, reloaded.getBiomeChangeCounter(GM + "_plains"));
    }

    @Test
    void testWipeIslandDataByIdRemovesCacheAndDatabase() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        data.unlockBiome(GM + "_plains");
        manager.saveIslandData(data);

        manager.wipeIslandData(islandId);

        BiomesIslandDataObject fresh = manager.getIslandData(island);
        assertNotSame(data, fresh);
        assertFalse(fresh.isUnlocked(GM + "_plains"));
    }

    @Test
    void testWipeIslandDataByIsland() {
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.wipeIslandData(island);

        assertNotSame(data, manager.getIslandData(island));
    }

    @Test
    void testWipeIslandDataByGameMode() {
        BiomesIslandDataObject mine = manager.getIslandData(island);
        Island otherIsland = mock(Island.class);
        when(otherIsland.getUniqueId()).thenReturn("AcidIsland" + UUID.randomUUID());
        when(otherIsland.getWorld()).thenReturn(world);
        BiomesIslandDataObject theirs = manager.getIslandData(otherIsland);

        manager.wipeIslandData(Optional.of(gameModeAddon));

        assertNotSame(mine, manager.getIslandData(island));
        assertSame(theirs, manager.getIslandData(otherIsland));
        verify(addon).log(contains("BSkyBlock"));
    }

    @Test
    void testWipeIslandDataByEmptyGameModeDoesNothing() {
        BiomesIslandDataObject mine = manager.getIslandData(island);

        manager.wipeIslandData(Optional.<GameModeAddon>empty());

        assertSame(mine, manager.getIslandData(island));
    }

    @Test
    void testValidateIslandDataNullAndOwnerless() {
        assertNull(manager.validateIslandData(null));
        when(island.getOwner()).thenReturn(null);
        assertNull(manager.validateIslandData(island));
    }

    @Test
    void testValidateIslandDataUnlocksReachableBiomes() {
        levelIs(50);
        BiomesObject low = loaded(GM + "_low", Biome.PLAINS, true);
        low.setUnlockLevel(10L);
        BiomesObject high = loaded(GM + "_high", Biome.DESERT, true);
        high.setUnlockLevel(100L);
        loaded(GM + "_undeployed", Biome.FOREST, false);

        BiomesIslandDataObject data = manager.validateIslandData(island, user);

        assertEquals(Set.of(GM + "_low"), data.getUnlockedBiomes());
        List<BiomeUnlockedEvent> events = firedEvents(BiomeUnlockedEvent.class);
        assertEquals(1, events.size());
        assertSame(low, events.get(0).getBiomesObject());
    }

    @Test
    void testLoadUserIslandsValidatesOwnedAndAddsMemberIslands() {
        World w2 = mock(World.class);
        when(iwm.getWorlds()).thenReturn(Set.of(world, w2));
        Island memberIsland = mock(Island.class);
        String memberId = "BSkyBlock" + UUID.randomUUID();
        when(memberIsland.getUniqueId()).thenReturn(memberId);
        when(memberIsland.getOwner()).thenReturn(UUID.randomUUID());
        when(memberIsland.getWorld()).thenReturn(w2);
        when(im.getIsland(world, uuid)).thenReturn(island);
        when(im.getIsland(w2, uuid)).thenReturn(memberIsland);
        loaded(GM + "_free", Biome.PLAINS, true);

        manager.loadUserIslands(uuid);

        // Owner island was validated, so the free biome got unlocked.
        assertTrue(manager.getIslandData(island).isUnlocked(GM + "_free"));
        // Member island was only added.
        assertFalse(manager.getIslandData(memberIsland).isUnlocked(GM + "_free"));
    }

    // ---------------------------------------------------------------------
    // checkBiomesUnlockStatus / getIslandBiomes
    // ---------------------------------------------------------------------

    @Test
    void testCheckBiomesUnlockStatusIgnoresNullOrOwnerless() {
        manager.checkBiomesUnlockStatus(null, user, 0L);
        when(island.getOwner()).thenReturn(null);
        manager.checkBiomesUnlockStatus(island, user, 0L);

        assertTrue(firedEvents(BiomeUnlockedEvent.class).isEmpty());
    }

    @Test
    void testCheckBiomesUnlockStatusUsesGivenLevel() {
        BiomesObject b = loaded(GM + "_lvl", Biome.PLAINS, true);
        b.setUnlockLevel(20L);

        manager.checkBiomesUnlockStatus(island, user, 19L);
        assertFalse(manager.getIslandData(island).isUnlocked(b));

        manager.checkBiomesUnlockStatus(island, user, 20L);
        assertTrue(manager.getIslandData(island).isUnlocked(b));
    }

    @Test
    void testCheckBiomesUnlockStatusPermissionsNeedOnlineOwner() {
        BiomesObject b = loaded(GM + "_perm", Biome.PLAINS, true);
        b.setUnlockPermissions(Set.of("biome.perm"));

        manager.checkBiomesUnlockStatus(island, user, 0L);
        assertFalse(manager.getIslandData(island).isUnlocked(b));

        when(mockPlayer.hasPermission("biome.perm")).thenReturn(true);
        when(mockPlayer.isOnline()).thenReturn(false);
        manager.checkBiomesUnlockStatus(island, user, 0L);
        assertFalse(manager.getIslandData(island).isUnlocked(b));

        when(mockPlayer.isOnline()).thenReturn(true);
        manager.checkBiomesUnlockStatus(island, user, 0L);
        assertTrue(manager.getIslandData(island).isUnlocked(b));
    }

    @Test
    void testCheckBiomesUnlockStatusDoesNotRefireForUnlocked() {
        loaded(GM + "_a", Biome.PLAINS, true);

        manager.checkBiomesUnlockStatus(island, user, 0L);
        manager.checkBiomesUnlockStatus(island, user, 0L);

        assertEquals(1, firedEvents(BiomeUnlockedEvent.class).size());
    }

    @Test
    void testGetIslandBiomesWithoutDataReturnsDeployedValid() {
        BiomesObject a = loaded(GM + "_a", Biome.PLAINS, true);
        loaded(GM + "_b", Biome.DESERT, false);

        assertEquals(List.of(a), manager.getIslandBiomes(world, null));
    }

    @Test
    void testGetIslandBiomesIslandBundle() {
        BiomesObject a = loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject b = loaded(GM + "_b", Biome.DESERT, true);
        manager.loadBundle(bundle("island_bundle", a.getUniqueId()), false, null);
        BiomesIslandDataObject data = new BiomesIslandDataObject();

        assertEquals(2, manager.getIslandBiomes(world, data).size());

        data.setIslandBundle("island_bundle");
        assertEquals(List.of(a), manager.getIslandBiomes(world, data));

        data.setIslandBundle("unknown_bundle");
        assertEquals(List.of(a, b).size(), manager.getIslandBiomes(world, data).size());
    }

    @Test
    void testGetIslandBiomesOwnerBundleBeatsIslandBundle() {
        BiomesObject a = loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject b = loaded(GM + "_b", Biome.DESERT, true);
        manager.loadBundle(bundle("island_bundle", a.getUniqueId()), false, null);
        manager.loadBundle(bundle("owner_bundle", b.getUniqueId()), false, null);
        BiomesIslandDataObject data = new BiomesIslandDataObject();
        data.setIslandBundle("island_bundle");
        data.setOwnerBundle("owner_bundle");

        assertEquals(List.of(b), manager.getIslandBiomes(world, data));

        data.setOwnerBundle("missing");
        assertEquals(List.of(a), manager.getIslandBiomes(world, data));
    }

    // ---------------------------------------------------------------------
    // canUnlockBiome
    // ---------------------------------------------------------------------

    @Test
    void testCanUnlockBiomeInvalidOrUndeployed() {
        BiomesIslandDataObject data = manager.getIslandData(island);

        assertFalse(manager.canUnlockBiome(data, island, loaded(GM + "_u", Biome.PLAINS, false)));
        assertFalse(manager.canUnlockBiome(data, island, biome(GM + "_null", null, true)));
    }

    @Test
    void testCanUnlockBiomeNotInIslandList() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject notCached = biome(GM + "_not_cached", Biome.PLAINS, true);
        assertFalse(manager.canUnlockBiome(data, island, notCached));

        BiomesObject a = loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject b = loaded(GM + "_b", Biome.DESERT, true);
        manager.loadBundle(bundle("only_a", a.getUniqueId()), false, null);
        data.setIslandBundle("only_a");
        assertTrue(manager.canUnlockBiome(data, island, a));
        assertFalse(manager.canUnlockBiome(data, island, b));
    }

    @Test
    void testCanUnlockBiomeOwnerBundlePermissionRestricts() {
        BiomesObject a = loaded(GM + "_a", Biome.PLAINS, true);
        BiomesObject b = loaded(GM + "_b", Biome.DESERT, true);
        manager.loadBundle(bundle("vip", b.getUniqueId()), false, null);
        BiomesIslandDataObject data = manager.getIslandData(island);
        assertTrue(manager.canUnlockBiome(data, island, a));

        // Owner gains a bundle permission afterwards; canUnlockBiome refreshes it.
        PermissionAttachmentInfo pai = new PermissionAttachmentInfo(mockPlayer, "bskyblock.biomes.bundle.vip", null, true);
        when(mockPlayer.getEffectivePermissions()).thenReturn(Set.of(pai));

        assertFalse(manager.canUnlockBiome(data, island, a));
        assertTrue(manager.canUnlockBiome(data, island, b));
        assertEquals("vip", data.getOwnerBundle());
    }

    @Test
    void testCanUnlockBiomeLevel() {
        BiomesObject b = loaded(GM + "_a", Biome.PLAINS, true);
        b.setUnlockLevel(100L);
        BiomesIslandDataObject data = manager.getIslandData(island);

        levelIs(99);
        assertFalse(manager.canUnlockBiome(data, island, b));
        levelIs(100);
        assertTrue(manager.canUnlockBiome(data, island, b));
    }

    @Test
    void testCanUnlockBiomeNoLevelAddonMeansAnyLevel() {
        BiomesObject b = loaded(GM + "_a", Biome.PLAINS, true);
        b.setUnlockLevel(1_000_000L);
        when(addon.isLevelProvided()).thenReturn(false);

        assertTrue(manager.canUnlockBiome(manager.getIslandData(island), island, b));
    }

    @Test
    void testCanUnlockBiomePermissions() {
        BiomesObject b = loaded(GM + "_a", Biome.PLAINS, true);
        b.setUnlockPermissions(Set.of("p.one", "p.two"));
        BiomesIslandDataObject data = manager.getIslandData(island);

        when(mockPlayer.hasPermission("p.one")).thenReturn(true);
        assertFalse(manager.canUnlockBiome(data, island, b));

        when(mockPlayer.hasPermission("p.two")).thenReturn(true);
        assertTrue(manager.canUnlockBiome(data, island, b));

        when(mockPlayer.isOnline()).thenReturn(false);
        assertFalse(manager.canUnlockBiome(data, island, b));
    }

    @Test
    void testCanUnlockBiomePermissionsOpBypasses() {
        BiomesObject b = loaded(GM + "_a", Biome.PLAINS, true);
        b.setUnlockPermissions(Set.of("p.one"));
        when(mockPlayer.isOp()).thenReturn(true);

        assertTrue(manager.canUnlockBiome(manager.getIslandData(island), island, b));
    }

    @Test
    void testCanUnlockBiomePermissionsWithoutOwner() {
        BiomesObject b = loaded(GM + "_a", Biome.PLAINS, true);
        b.setUnlockPermissions(Set.of("p.one"));
        BiomesIslandDataObject data = new BiomesIslandDataObject();
        when(island.getOwner()).thenReturn(null);

        assertFalse(manager.canUnlockBiome(data, island, b));
    }

    // ---------------------------------------------------------------------
    // unlockBiome
    // ---------------------------------------------------------------------

    @Test
    void testUnlockBiomeUndeployedTellsUserAndDoesNothing() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, false);

        manager.unlockBiome(data, user, island, b);

        assertFalse(data.isUnlocked(b));
        assertMessage(user, "biome-cannot-be-unlocked");
        assertTrue(firedEvents(BiomeUnlockedEvent.class).isEmpty());
    }

    @Test
    void testUnlockBiomeInvalidWithoutUserIsSilent() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", null, true);

        manager.unlockBiome(data, null, island, b);

        assertFalse(data.isUnlocked(b));
        assertNull(user.getLastMessageKey());
    }

    @Test
    void testUnlockBiomeFiresEventAndPersists() {
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);

        manager.unlockBiome(data, user, island, b);

        assertTrue(data.isUnlocked(b));
        BiomeUnlockedEvent event = firedEvents(BiomeUnlockedEvent.class).get(0);
        assertSame(user, event.getUser());
        assertSame(island, event.getIsland());
        assertTrue(new BiomesAddonManager(addon).getIslandData(island).isUnlocked(b));
        verify(spigot, never()).sendMessage(any(net.md_5.bungee.api.chat.BaseComponent.class));
    }

    @Test
    void testUnlockBiomeCancelledEvent() {
        doAnswer(i -> {
            if (i.getArgument(0) instanceof BiomeUnlockedEvent e) {
                e.setCancelled(true);
            }
            return null;
        }).when(pim).callEvent(any());
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);

        manager.unlockBiome(data, user, island, b);

        assertFalse(data.isUnlocked(b));
    }

    @Test
    void testUnlockBiomeNotifiesMembersAvailableToSet() {
        settings.setNotifyUnlockedBiomes(true);
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);

        manager.unlockBiome(data, user, island, b);

        ArgumentCaptor<net.md_5.bungee.api.chat.BaseComponent> captor =
            ArgumentCaptor.forClass(net.md_5.bungee.api.chat.BaseComponent.class);
        verify(spigot).sendMessage(captor.capture());
        assertTrue(captor.getValue().toPlainText().contains("click-text-to-set"));
    }

    @Test
    void testUnlockBiomeNotifiesMembersAvailableToPurchase() {
        settings.setNotifyUnlockedBiomes(true);
        economy();
        BiomesIslandDataObject data = manager.getIslandData(island);
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);
        b.setUnlockCost(10.0);

        manager.unlockBiome(data, user, island, b);

        ArgumentCaptor<net.md_5.bungee.api.chat.BaseComponent> captor =
            ArgumentCaptor.forClass(net.md_5.bungee.api.chat.BaseComponent.class);
        verify(spigot).sendMessage(captor.capture());
        assertTrue(captor.getValue().toPlainText().contains("click-text-to-purchase"));
    }

    // ---------------------------------------------------------------------
    // canPurchaseBiome
    // ---------------------------------------------------------------------

    private BiomesObject purchasable() {
        BiomesObject b = loaded(GM + "_shop", Biome.PLAINS, true);
        when(island.isAllowed(BiomesAddon.BIOMES_ISLAND_PROTECTION)).thenReturn(true);
        return b;
    }

    @Test
    void testCanPurchaseAlreadyPurchased() {
        BiomesObject b = purchasable();
        BiomesIslandDataObject data = manager.getIslandData(island);
        data.purchaseBiome(b);

        assertFalse(manager.canPurchaseBiome(user, island, data, b));
        assertMessage(user, "biome-already-purchased");
    }

    @Test
    void testCanPurchaseInsufficientRank() {
        BiomesObject b = loaded(GM + "_shop", Biome.PLAINS, true);
        world.bentobox.bentobox.managers.RanksManager rm = mock(world.bentobox.bentobox.managers.RanksManager.class);
        when(plugin.getRanksManager()).thenReturn(rm);
        when(rm.getRank(any(Integer.class))).thenReturn("ranks.visitor");
        when(island.isAllowed(BiomesAddon.BIOMES_ISLAND_PROTECTION)).thenReturn(false);

        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        assertMessage(user, "general.errors.insufficient-rank");
    }

    @Test
    void testCanPurchaseLevelNotReached() {
        BiomesObject b = purchasable();
        b.setUnlockLevel(10L);
        levelIs(9);

        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        assertMessage(user, "island-level-not-reached");

        levelIs(10);
        assertTrue(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
    }

    @Test
    void testCanPurchaseMissingPermission() {
        BiomesObject b = purchasable();
        b.setUnlockPermissions(Set.of("p.buy"));

        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        assertMessage(user, "missing-permission");

        when(mockPlayer.hasPermission("p.buy")).thenReturn(true);
        assertTrue(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
    }

    @Test
    void testCanPurchaseMissingPermissionNoOwner() {
        BiomesObject b = purchasable();
        b.setUnlockPermissions(Set.of("p.buy"));
        when(mockPlayer.hasPermission("p.buy")).thenReturn(true);
        when(island.getOwner()).thenReturn(null);

        assertFalse(manager.canPurchaseBiome(user, island, new BiomesIslandDataObject(), b));
        assertMessage(user, "missing-permission");
    }

    @Test
    void testCanPurchaseFreeWithoutEconomy() {
        BiomesObject b = purchasable();
        b.setUnlockCost(500.0);
        when(addon.isEconomyProvided()).thenReturn(false);

        assertTrue(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        verify(vaultHook, never()).has(any(User.class), anyDouble());
    }

    @Test
    void testCanPurchaseVaultMoney() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();

        when(vaultHook.has(user, 100.0)).thenReturn(false);
        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        assertMessage(user, "no-credits-buy");

        when(vaultHook.has(user, 100.0)).thenReturn(true);
        assertTrue(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
    }

    @Test
    void testCanPurchaseBankMoney() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        settings.setUseBankAccount(true);
        when(addon.isBankProvided()).thenReturn(true);

        when(bankManager.getBalance(island)).thenReturn(new Money(99.0));
        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        assertMessage(user, "no-credits-buy-bank");

        when(bankManager.getBalance(island)).thenReturn(new Money(100.0));
        assertTrue(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        verify(vaultHook, never()).has(any(User.class), anyDouble());
    }

    @Test
    void testCanPurchaseBankSettingWithoutBankFallsBackToVault() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        settings.setUseBankAccount(true);
        when(addon.isBankProvided()).thenReturn(false);
        when(vaultHook.has(user, 100.0)).thenReturn(false);

        assertFalse(manager.canPurchaseBiome(user, island, manager.getIslandData(island), b));
        verify(vaultHook).has(user, 100.0);
    }

    @Test
    void testCanPurchaseItemsUsingRealInventory() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.DIAMOND, 50), new ItemStack(Material.DIAMOND, 50)));

        PlayerMock poor = playerWith(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 35));
        User poorUser = User.getInstance(poor);
        assertFalse(manager.canPurchaseBiome(poorUser, island, manager.getIslandData(island), b));
        assertMessage(poorUser, "no-items-buy");

        PlayerMock rich = playerWith(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36));
        assertTrue(manager.canPurchaseBiome(User.getInstance(rich), island, manager.getIslandData(island), b));
    }

    // ---------------------------------------------------------------------
    // purchaseBiome
    // ---------------------------------------------------------------------

    @Test
    void testPurchaseWithoutTakingItems() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(user, island, data, b, false);

        assertTrue(data.isPurchased(b));
        verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
        BiomePurchasedEvent event = firedEvents(BiomePurchasedEvent.class).get(0);
        assertSame(b, event.getBiomesObject());
        assertSame(user, event.getUser());
        assertMessage(user, "biome-purchased");
        assertTrue(new BiomesAddonManager(addon).getIslandData(island).isPurchased(b));
    }

    @Test
    void testPurchaseWithdrawsVaultMoney() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        when(vaultHook.withdraw(user, 100.0)).thenReturn(response(true));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(user, island, data, b);

        verify(vaultHook).withdraw(user, 100.0);
        assertTrue(data.isPurchased(b));
        assertEquals(1, firedEvents(BiomePurchasedEvent.class).size());
    }

    @Test
    void testPurchaseVaultFailureDoesNotPurchaseOrTakeItems() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        economy();
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 5));
        User buyer = User.getInstance(player);
        when(vaultHook.withdraw(buyer, 100.0)).thenReturn(response(false));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);

        assertFalse(data.isPurchased(b));
        assertEquals(5, count(player, Material.EMERALD));
        assertTrue(firedEvents(BiomePurchasedEvent.class).isEmpty());
        verify(addon).logError("boom");
    }

    @Test
    void testPurchaseWithdrawsFromBank() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        settings.setUseBankAccount(true);
        when(addon.isBankProvided()).thenReturn(true);
        when(bankManager.withdraw(any(), any(), any(), any()))
            .thenReturn(CompletableFuture.completedFuture(BankResponse.SUCCESS));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(user, island, data, b);

        ArgumentCaptor<Money> money = ArgumentCaptor.forClass(Money.class);
        verify(bankManager).withdraw(eq(user), eq(island), money.capture(), eq(TxType.WITHDRAW));
        assertEquals(100.0, money.getValue().getValue());
        verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
        assertTrue(data.isPurchased(b));
    }

    @Test
    void testPurchaseBankFailureDoesNotPurchase() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        settings.setUseBankAccount(true);
        when(addon.isBankProvided()).thenReturn(true);
        when(bankManager.withdraw(any(), any(), any(), any()))
            .thenReturn(CompletableFuture.completedFuture(BankResponse.FAILURE_LOW_BALANCE));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(user, island, data, b);

        assertFalse(data.isPurchased(b));
        assertMessage(user, "could-not-remove-money");
    }

    private CompletableFuture<BankResponse> pendingBank(BiomesObject b) {
        b.setUnlockCost(100.0);
        economy();
        settings.setUseBankAccount(true);
        when(addon.isBankProvided()).thenReturn(true);
        CompletableFuture<BankResponse> pending = new CompletableFuture<>();
        when(bankManager.withdraw(any(), any(), any(), any())).thenReturn(pending);
        return pending;
    }

    @Test
    void testPurchaseWaitsForBankAndFailsWithoutTakingItems() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        CompletableFuture<BankResponse> pending = pendingBank(b);
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 5));
        User buyer = User.getInstance(player);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);

        // Nothing happens until the bank answers.
        assertFalse(data.isPurchased(b));
        assertEquals(5, count(player, Material.EMERALD));

        pending.complete(BankResponse.FAILURE_LOW_BALANCE);

        assertFalse(data.isPurchased(b));
        assertEquals(5, count(player, Material.EMERALD));
        assertTrue(firedEvents(BiomePurchasedEvent.class).isEmpty());
        assertMessage(buyer, "could-not-remove-money");
    }

    @Test
    void testPurchaseWaitsForBankAndSucceeds() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        CompletableFuture<BankResponse> pending = pendingBank(b);
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 7));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(User.getInstance(player), island, data, b);
        assertFalse(data.isPurchased(b));
        assertEquals(7, count(player, Material.EMERALD));

        pending.complete(BankResponse.SUCCESS);

        assertTrue(data.isPurchased(b));
        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(1, firedEvents(BiomePurchasedEvent.class).size());
    }

    @Test
    void testPurchaseBankCompletedOffMainThreadRunsOnSchedulerTask() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        CompletableFuture<BankResponse> pending = pendingBank(b);
        when(addon.getPlugin()).thenReturn(plugin);
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 7));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(User.getInstance(player), island, data, b);

        // Bank answers on its database thread.
        mockedBukkit.when(org.bukkit.Bukkit::isPrimaryThread).thenReturn(false);
        pending.complete(BankResponse.SUCCESS);

        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(sch).runTask(eq(plugin), task.capture());
        // Nothing has happened until the main thread task runs.
        assertFalse(data.isPurchased(b));
        assertEquals(7, count(player, Material.EMERALD));
        assertTrue(firedEvents(BiomePurchasedEvent.class).isEmpty());

        mockedBukkit.when(org.bukkit.Bukkit::isPrimaryThread).thenReturn(true);
        task.getValue().run();

        assertTrue(data.isPurchased(b));
        assertEquals(2, count(player, Material.EMERALD));
        assertEquals(1, firedEvents(BiomePurchasedEvent.class).size());
    }

    /**
     * The player drops the items while the bank withdrawal is pending: the money is given back, no items are
     * taken and the biome is not purchased.
     */
    @Test
    void testPurchaseRefundsBankWhenItemsGoneAfterWithdrawal() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        CompletableFuture<BankResponse> pending = pendingBank(b);
        when(bankManager.deposit(any(), any(), any(), any()))
            .thenReturn(CompletableFuture.completedFuture(BankResponse.SUCCESS));
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 7));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(User.getInstance(player), island, data, b);
        // Items leave the inventory before the bank answers.
        player.getInventory().clear();
        player.getInventory().addItem(new ItemStack(Material.EMERALD, 3));
        pending.complete(BankResponse.SUCCESS);

        verify(bankManager).deposit(any(User.class), eq(island), any(Money.class), eq(TxType.DEPOSIT));
        assertEquals(3, count(player, Material.EMERALD));
        assertFalse(data.isPurchased(b));
        assertTrue(firedEvents(BiomePurchasedEvent.class).isEmpty());
    }

    /**
     * A bank withdrawal that fails with an exception is reported to the player and buys nothing.
     */
    @Test
    void testPurchaseBankExceptionalFailure() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.EMERALD, 5)));
        CompletableFuture<BankResponse> pending = pendingBank(b);
        PlayerMock player = playerWith(new ItemStack(Material.EMERALD, 5));
        User buyer = User.getInstance(player);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);
        pending.completeExceptionally(new IllegalStateException("database down"));

        assertFalse(data.isPurchased(b));
        assertEquals(5, count(player, Material.EMERALD));
        assertMessage(buyer, "could-not-remove-money");
    }

    @Test
    void testPurchaseVaultOnMainThreadDoesNotUseScheduler() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        economy();
        when(vaultHook.withdraw(user, 100.0)).thenReturn(response(true));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(user, island, data, b);

        assertTrue(data.isPurchased(b));
        verify(sch, never()).runTask(any(org.bukkit.plugin.Plugin.class), any(Runnable.class));
    }

    @Test
    void testPurchaseMissingItemsTakesNoMoney() {
        BiomesObject b = purchasable();
        b.setUnlockCost(100.0);
        b.setUnlockItems(List.of(new ItemStack(Material.DIAMOND, 10)));
        economy();
        PlayerMock player = playerWith(new ItemStack(Material.DIAMOND, 4));
        User buyer = User.getInstance(player);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);

        verify(vaultHook, never()).withdraw(any(User.class), anyDouble());
        assertEquals(4, count(player, Material.DIAMOND));
        assertFalse(data.isPurchased(b));
        assertMessage(buyer, "could-not-remove-items");
    }

    @Test
    void testPurchaseRemovesItemsAcrossStacks() {
        BiomesObject b = purchasable();
        // 100 diamonds required, given as two entries, plus some dirt.
        b.setUnlockItems(List.of(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 36),
            new ItemStack(Material.DIRT, 3)));
        PlayerMock player = playerWith(new ItemStack(Material.DIAMOND, 64), new ItemStack(Material.DIAMOND, 64),
            new ItemStack(Material.DIRT, 10));
        User buyer = User.getInstance(player);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);

        assertEquals(28, count(player, Material.DIAMOND));
        assertEquals(7, count(player, Material.DIRT));
        assertTrue(data.isPurchased(b));
    }

    @Test
    void testPurchaseNotEnoughItemsFails() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.DIAMOND, 10)));
        PlayerMock player = playerWith(new ItemStack(Material.DIAMOND, 4));
        User buyer = User.getInstance(player);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(buyer, island, data, b);

        assertFalse(data.isPurchased(b));
        verify(addon).logError(contains("Could not remove 10 of DIAMOND"));
        assertTrue(firedEvents(BiomePurchasedEvent.class).isEmpty());
    }

    @Test
    void testPurchaseCreativeKeepsItems() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.DIAMOND, 10)));
        PlayerMock player = playerWith(new ItemStack(Material.DIAMOND, 4));
        player.setGameMode(GameMode.CREATIVE);
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(User.getInstance(player), island, data, b);

        assertEquals(4, count(player, Material.DIAMOND));
        assertTrue(data.isPurchased(b));
    }

    @Test
    void testPurchaseIgnoresMetaForTropicalFishBucket() {
        BiomesObject b = purchasable();
        b.setUnlockItems(List.of(new ItemStack(Material.TROPICAL_FISH_BUCKET, 2)));
        ItemStack fancy = new ItemStack(Material.TROPICAL_FISH_BUCKET, 1);
        org.bukkit.inventory.meta.ItemMeta meta = fancy.getItemMeta();
        meta.setDisplayName("Nemo");
        fancy.setItemMeta(meta);
        PlayerMock player = playerWith(fancy, new ItemStack(Material.TROPICAL_FISH_BUCKET, 1));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.purchaseBiome(User.getInstance(player), island, data, b);

        assertEquals(0, count(player, Material.TROPICAL_FISH_BUCKET));
        assertTrue(data.isPurchased(b));
    }

    // ---------------------------------------------------------------------
    // isPurchased / hasPriceSet
    // ---------------------------------------------------------------------

    @Test
    void testHasPriceSet() {
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);
        assertFalse(manager.hasPriceSet(b));

        b.setUnlockCost(5.0);
        assertFalse(manager.hasPriceSet(b), "cost is ignored without economy");
        economy();
        assertTrue(manager.hasPriceSet(b));

        b.setUnlockCost(0.0);
        assertFalse(manager.hasPriceSet(b));
        b.setUnlockItems(List.of(new ItemStack(Material.STONE)));
        assertTrue(manager.hasPriceSet(b));
    }

    @Test
    void testIsPurchased() {
        BiomesObject b = biome(GM + "_a", Biome.PLAINS, true);
        BiomesIslandDataObject data = new BiomesIslandDataObject();
        assertFalse(manager.isPurchased(data, b));

        data.unlockBiome(b);
        assertTrue(manager.isPurchased(data, b), "unlocked and free counts as purchased");

        b.setUnlockItems(List.of(new ItemStack(Material.STONE)));
        assertFalse(manager.isPurchased(data, b), "unlocked but priced is not purchased");

        data.purchaseBiome(b);
        assertTrue(manager.isPurchased(data, b));
    }

    // ---------------------------------------------------------------------
    // Island level
    // ---------------------------------------------------------------------

    @Test
    void testGetIslandLevel() {
        when(addon.isLevelProvided()).thenReturn(false);
        assertEquals(Long.MAX_VALUE, manager.getIslandLevel(island));
        assertEquals(Long.MAX_VALUE, manager.getIslandLevel(user));

        when(addon.isLevelProvided()).thenReturn(true);
        when(level.getIslandLevel(world, uuid)).thenReturn(42L);
        assertEquals(42L, manager.getIslandLevel(island));
        assertEquals(42L, manager.getIslandLevel(user));
    }

    // ---------------------------------------------------------------------
    // Greenhouses
    // ---------------------------------------------------------------------

    @Test
    void testHasGreenhouseInLocation() {
        assertFalse(manager.hasGreenhouseInLocation(world, 1, 2, 3));

        Greenhouses greenhouses = mock(Greenhouses.class, RETURNS_DEEP_STUBS);
        when(addon.isGreenhousesProvided()).thenReturn(true);
        when(addon.getGreenhouses()).thenReturn(greenhouses);
        when(greenhouses.getManager().getMap().inGreenhouse(any(Location.class))).thenReturn(true);

        assertTrue(manager.hasGreenhouseInLocation(world, 1, 2, 3));
        ArgumentCaptor<Location> loc = ArgumentCaptor.forClass(Location.class);
        verify(greenhouses.getManager().getMap()).inGreenhouse(loc.capture());
        assertEquals(2, loc.getValue().getBlockY());
    }

    // ---------------------------------------------------------------------
    // Migration
    // ---------------------------------------------------------------------

    @Test
    void testMigrateNothingToDoPlayer() {
        manager.createBiome(GM + "_a");

        manager.migrateDatabase(user, world);

        assertMessage(user, "migrate-valid");
    }

    @Test
    void testMigrateConsoleWithLegacyFields() {
        BiomesObject legacy = biome(GM + "_legacy", Biome.PLAINS, true);
        legacy.setRequiredLevel(5L);
        manager.saveBiome(legacy);
        User console = mock(User.class);
        when(console.isPlayer()).thenReturn(false);

        manager.migrateDatabase(console, world);

        verify(addon).log("Starting migration to new data format.");
        verify(addon).log("Migration to new data format completed.");
    }

    @Test
    void testMigrateConsoleValidData() {
        User console = mock(User.class);
        when(console.isPlayer()).thenReturn(false);

        manager.migrateDatabase(console, world);

        verify(addon).log("All data is valid. Migration is not necessary.");
    }

    @Test
    void testMigrateNonGameModeWorldIsValid() {
        when(iwm.getAddon(any())).thenReturn(Optional.empty());
        BiomesObject legacy = biome(GM + "_legacy", Biome.PLAINS, true);
        legacy.setRequiredLevel(5L);
        manager.saveBiome(legacy);

        manager.migrateDatabase(user, world);

        assertMessage(user, "migrate-valid");
    }

    @Test
    void testMigrateLowercasesUppercaseIds() {
        BiomesObject upper = biome("BSkyBlock_Upper", Biome.PLAINS, true);
        manager.saveBiome(upper);

        manager.migrateDatabase(user, world);

        BiomesAddonManager other = new BiomesAddonManager(addon);
        List<String> ids = other.getBiomes(world).stream().map(BiomesObject::getUniqueId).toList();
        assertEquals(List.of("bskyblock_upper"), ids);
    }

    @Test
    void testMigrateLegacyFieldsAreSavedAndCached() {
        BiomesObject legacy = biome(GM + "_legacy", Biome.PLAINS, true);
        legacy.setRequiredLevel(5L);
        legacy.setRequiredCost(25.0);
        legacy.setRequiredPermissions(Set.of("legacy.perm"));
        manager.saveBiome(legacy);

        manager.migrateDatabase(user, world);

        assertMessage(user, "migrate-finish");
        BiomesObject cached = manager.getBiomeByID(GM + "_legacy");
        assertEquals(5L, cached.getUnlockLevel());
        assertEquals(25.0, cached.getCost());
        assertEquals(Set.of("legacy.perm"), cached.getUnlockPermissions());

        BiomesObject stored = new BiomesAddonManager(addon).getBiomeByID(GM + "_legacy");
        assertEquals(5L, stored.getUnlockLevel());
        assertNull(stored.getRequiredLevel());
        assertEquals(25.0, stored.getCost());
        assertEquals(BiomesObject.CostMode.STATIC, stored.getCostMode());
        assertNull(stored.getRequiredCost());
        assertEquals(Set.of("legacy.perm"), stored.getUnlockPermissions());
        assertNull(stored.getRequiredPermissions());
    }

    @Test
    void testMigrateUppercaseIdReportsFinished() {
        manager.saveBiome(biome("BSkyBlock_Upper", Biome.PLAINS, true));

        manager.migrateDatabase(user, world);

        assertMessage(user, "migrate-finish");
        assertEquals("bskyblock_upper", manager.getBiomeByID("bskyblock_upper").getUniqueId());
    }

    // ---------------------------------------------------------------------
    // Queues
    // ---------------------------------------------------------------------

    @Test
    void testClearQueuesRemovesTasksOfGameModeWorlds() {
        World nether = mock(World.class);
        World end = mock(World.class);
        World other = mock(World.class);
        when(gameModeAddon.getOverWorld()).thenReturn(world);
        when(gameModeAddon.getNetherWorld()).thenReturn(nether);
        when(gameModeAddon.getEndWorld()).thenReturn(end);
        when(iwm.isNetherGenerate(world)).thenReturn(true);
        when(iwm.isNetherIslands(world)).thenReturn(true);
        when(iwm.isEndGenerate(world)).thenReturn(true);
        when(iwm.isEndIslands(world)).thenReturn(false);

        ConcurrentLinkedQueue<BiomeUpdateTask> queue = new ConcurrentLinkedQueue<>();
        List<BiomeUpdateTask> tasks = new ArrayList<>();
        for (World w : List.of(world, nether, end, other)) {
            BiomeUpdateTask t = mock(BiomeUpdateTask.class);
            when(t.getWorld()).thenReturn(w);
            tasks.add(t);
        }
        queue.addAll(tasks);
        UpdateQueue updateQueue = mock(UpdateQueue.class);
        when(updateQueue.getProcessQueue()).thenReturn(queue);
        when(addon.getUpdateQueue()).thenReturn(updateQueue);
        when(lm.get(any(), argThat((String s) -> s != null && s.endsWith("queue.clear")))).thenReturn("cleared [gamemode]");

        manager.clearQueues(user, world);

        assertEquals(List.of(tasks.get(2), tasks.get(3)), new ArrayList<>(queue));
        assertMessage(user, "cleared BSkyBlock");
    }

    @Test
    void testClearQueuesNoGameModeDoesNothing() {
        when(iwm.getAddon(any())).thenReturn(Optional.empty());

        manager.clearQueues(user, world);

        verify(addon, never()).getUpdateQueue();
    }

    // Every member is notified; offline members are skipped by Utils.sendUnlockMessage.
    @Test
    void testUnlockNotifiesEveryMemberOnlyOnline() {
        settings.setNotifyUnlockedBiomes(true);
        UUID offline = UUID.randomUUID();
        when(island.getMemberSet()).thenReturn(ImmutableSet.of(uuid, offline));
        BiomesIslandDataObject data = manager.getIslandData(island);

        manager.unlockBiome(data, user, island, biome(GM + "_a", Biome.PLAINS, true));

        verify(spigot).sendMessage(any(net.md_5.bungee.api.chat.BaseComponent.class));
        verify(pim).callEvent(argThat(e -> e instanceof BiomeUnlockedEvent));
    }
}
