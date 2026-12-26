package world.bentobox.biomes.utils;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Pair;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;

/**
 * Tests for {@link Utils}.
 */
class UtilsTest extends CommonTestSetup {

    @Mock
    private User nullUser;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        nullUser = null;
    }

    // ==================== groupEqualItems Tests ====================

    @Test
    void testGroupEqualItemsSimple() {
        ItemStack item1 = new ItemStack(Material.DIAMOND, 5);
        ItemStack item1Copy = new ItemStack(Material.DIAMOND, 1);
        item1Copy.setItemMeta(item1.getItemMeta());

        ItemStack item2 = new ItemStack(Material.DIAMOND, 3);
        item2.setItemMeta(item1Copy.getItemMeta());

        List<ItemStack> items = Arrays.asList(item1, item2);
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        // Items should be grouped if similar (same type and meta)
        assertTrue(result.size() >= 1);
        assertTrue(result.get(0).getValue() >= 5);
    }

    @Test
    void testGroupEqualItemsMixed() {
        ItemStack diamond = new ItemStack(Material.DIAMOND, 5);
        ItemStack emerald = new ItemStack(Material.EMERALD, 3);
        List<ItemStack> items = Arrays.asList(diamond, emerald);
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        assertEquals(2, result.size());
    }

    @Test
    void testGroupEqualItemsWithNull() {
        ItemStack item1 = new ItemStack(Material.DIAMOND, 5);
        List<ItemStack> items = Arrays.asList(null, item1, null);
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).getValue());
    }

    @Test
    void testGroupEqualItemsIgnoreMetaData() {
        ItemStack item1 = new ItemStack(Material.DIAMOND, 5);
        ItemStack item2 = new ItemStack(Material.DIAMOND, 3);
        List<ItemStack> items = Arrays.asList(item1, item2);
        Set<Material> ignore = new HashSet<>();
        ignore.add(Material.DIAMOND);

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        assertEquals(1, result.size());
        assertEquals(8, result.get(0).getValue());
    }

    @Test
    void testGroupEqualItemsEmptyList() {
        List<ItemStack> items = new ArrayList<>();
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        assertEquals(0, result.size());
    }

    @Test
    void testGroupEqualItemsLargeAmounts() {
        // Test that amounts above stack limit work correctly
        ItemStack item1 = new ItemStack(Material.DIAMOND, 64);
        ItemStack item2 = new ItemStack(Material.DIAMOND, 100); // Above normal stack limit
        List<ItemStack> items = Arrays.asList(item1, item2);
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        // Should have items with the amounts
        assertTrue(result.size() >= 1);
        int totalAmount = result.stream().mapToInt(Pair::getValue).sum();
        assertEquals(164, totalAmount);
    }

    // ==================== hasRequiredItem Tests ====================

    @Test
    void testHasRequiredItemCreativeMode() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.CREATIVE);

        ItemStack item = new ItemStack(Material.DIAMOND, 1);
        Pair<ItemStack, Integer> pair = new Pair<>(item, 100);
        Set<Material> ignore = new HashSet<>();

        assertTrue(Utils.hasRequiredItem(user, pair, ignore));
    }

    @Test
    void testHasRequiredItemNullUser() {
        ItemStack item = new ItemStack(Material.DIAMOND, 1);
        Pair<ItemStack, Integer> pair = new Pair<>(item, 1);
        Set<Material> ignore = new HashSet<>();

        assertFalse(Utils.hasRequiredItem(null, pair, ignore));
    }

    @Test
    void testHasRequiredItemSurvivalMode() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
        ItemStack[] inventory = {new ItemStack(Material.DIAMOND, 10), null, null};
        when(inv.getContents()).thenReturn(inventory);

        ItemStack required = new ItemStack(Material.DIAMOND, 5);
        Pair<ItemStack, Integer> pair = new Pair<>(required, 5);
        Set<Material> ignore = new HashSet<>();

        assertTrue(Utils.hasRequiredItem(user, pair, ignore));
    }

    @Test
    void testHasRequiredItemInsufficientAmount() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
        ItemStack[] inventory = {new ItemStack(Material.DIAMOND, 3), null};
        when(inv.getContents()).thenReturn(inventory);

        ItemStack required = new ItemStack(Material.DIAMOND, 5);
        Pair<ItemStack, Integer> pair = new Pair<>(required, 5);
        Set<Material> ignore = new HashSet<>();

        assertFalse(Utils.hasRequiredItem(user, pair, ignore));
    }

    @Test
    void testHasRequiredItemIgnoreMetaData() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
        ItemStack[] inventory = {new ItemStack(Material.STONE, 20), null};
        when(inv.getContents()).thenReturn(inventory);

        ItemStack required = new ItemStack(Material.STONE, 1);
        Pair<ItemStack, Integer> pair = new Pair<>(required, 15);
        Set<Material> ignore = new HashSet<>();
        ignore.add(Material.STONE);

        assertTrue(Utils.hasRequiredItem(user, pair, ignore));
    }

    // ==================== getPermissionValue Tests ====================

    @Test
    void testGetPermissionValueWithPermission() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.hasPermission("biomes.set.island.5")).thenReturn(true);
        when(mockPlayer.getEffectivePermissions()).thenReturn(new HashSet<>());

        String result = Utils.getPermissionValue(user, "biomes.set.island.", "default");

        assertEquals("default", result);
    }

    @Test
    void testGetPermissionValueWithoutPrefix() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.isOp()).thenReturn(false);
        when(mockPlayer.getEffectivePermissions()).thenReturn(new HashSet<>());

        String result = Utils.getPermissionValue(user, "biomes.set.island", "fallback");

        assertEquals("fallback", result);
    }

    // ==================== matchAllPermissions Tests ====================

    @Test
    void testMatchAllPermissionsEmpty() {
        User user = User.getInstance(mockPlayer);

        assertTrue(Utils.matchAllPermissions(user, new ArrayList<>()));
    }

    @Test
    void testMatchAllPermissionsOp() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.isOp()).thenReturn(true);

        List<String> perms = Arrays.asList("perm1", "perm2");
        assertTrue(Utils.matchAllPermissions(user, perms));
    }

    @Test
    void testMatchAllPermissionsWithPermissions() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.isOp()).thenReturn(false);
        when(mockPlayer.hasPermission("perm1")).thenReturn(true);
        when(mockPlayer.hasPermission("perm2")).thenReturn(true);

        List<String> perms = Arrays.asList("perm1", "perm2");
        assertTrue(Utils.matchAllPermissions(user, perms));
    }

    @Test
    void testMatchAllPermissionsMissingSome() {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.isOp()).thenReturn(false);
        when(mockPlayer.hasPermission("perm1")).thenReturn(true);
        when(mockPlayer.hasPermission("perm2")).thenReturn(false);

        List<String> perms = Arrays.asList("perm1", "perm2");
        assertFalse(Utils.matchAllPermissions(user, perms));
    }

    // ==================== hasUserUpdateModePermission Tests ====================

    @ParameterizedTest
    @CsvSource({"skyblock.biomes.set.island.*, true", "skyblock.biomes.set.island.plains, true",
        "skyblock.biomes.set.island.desert, false", "skyblock.biomes.set.chunk.*, false"})
    void testHasUserUpdateModePermission(String permission, boolean allowed) {
        User user = User.getInstance(mockPlayer);
        when(mockPlayer.hasPermission(permission)).thenReturn(true);

        assertEquals(allowed,
            Utils.hasUserUpdateModePermission(user, "skyblock.", Settings.UpdateMode.ISLAND, "Plains"));
    }

    // ==================== getGameMode Tests ====================

    @Test
    void testGetGameModeWithValidWorld() {
        when(iwm.getAddon(any(World.class))).thenReturn(java.util.Optional.empty());

        String result = Utils.getGameMode(world);

        assertEquals("", result);
    }

    // ==================== normalizeBy4 Tests ====================

    @Test
    void testNormalizeBy4Zero() {
        assertEquals(0, Utils.normalizeBy4(0));
    }

    @Test
    void testNormalizeBy4AlreadyNormalized() {
        assertEquals(4, Utils.normalizeBy4(4));
        assertEquals(8, Utils.normalizeBy4(8));
        assertEquals(0, Utils.normalizeBy4(0));
    }

    @Test
    void testNormalizeBy4NotNormalized() {
        assertEquals(0, Utils.normalizeBy4(1));
        assertEquals(0, Utils.normalizeBy4(2));
        assertEquals(0, Utils.normalizeBy4(3));
        assertEquals(4, Utils.normalizeBy4(5));
        assertEquals(4, Utils.normalizeBy4(6));
    }

    @Test
    void testNormalizeBy4Negative() {
        assertEquals(-4, Utils.normalizeBy4(-1));
        assertEquals(-4, Utils.normalizeBy4(-3));
        assertEquals(-4, Utils.normalizeBy4(-4));
    }

    // ==================== getNextValue Tests ====================

    @Test
    void testGetNextValue() {
        String[] values = {"A", "B", "C"};

        assertEquals("B", Utils.getNextValue(values, "A"));
        assertEquals("C", Utils.getNextValue(values, "B"));
        assertEquals("A", Utils.getNextValue(values, "C")); // Wraps around
    }

    @Test
    void testGetNextValueNotFound() {
        String[] values = {"A", "B", "C"};

        assertEquals("D", Utils.getNextValue(values, "D")); // Returns current if not found
    }

    @Test
    void testGetNextValueSingleElement() {
        String[] values = {"A"};

        assertEquals("A", Utils.getNextValue(values, "A"));
    }

    // ==================== getPreviousValue Tests ====================

    @Test
    void testGetPreviousValue() {
        String[] values = {"A", "B", "C"};

        assertEquals("C", Utils.getPreviousValue(values, "A")); // Wraps around
        assertEquals("A", Utils.getPreviousValue(values, "B"));
        assertEquals("B", Utils.getPreviousValue(values, "C"));
    }

    @Test
    void testGetPreviousValueNotFound() {
        String[] values = {"A", "B", "C"};

        assertEquals("D", Utils.getPreviousValue(values, "D")); // Returns current if not found
    }

    @Test
    void testGetPreviousValueSingleElement() {
        String[] values = {"A"};

        assertEquals("A", Utils.getPreviousValue(values, "A"));
    }

    // ==================== formatDouble Tests ====================

    @Test
    void testFormatDoubleWhole() {
        assertEquals("1", Utils.formatDouble(1.0));
        assertEquals("100", Utils.formatDouble(100.0));
    }

    @Test
    void testFormatDoubleDecimal() {
        assertEquals("1.5", Utils.formatDouble(1.5));
        assertEquals("2.25", Utils.formatDouble(2.25));
    }

    @Test
    void testFormatDoubleThreeDecimals() {
        assertEquals("1.234", Utils.formatDouble(1.2345)); // Rounds to 3 decimals
        assertEquals("3.142", Utils.formatDouble(3.14159));
    }

    @Test
    void testFormatDoubleTrailingZeros() {
        assertEquals("1.1", Utils.formatDouble(1.1)); // No trailing zeros
        assertEquals("1.12", Utils.formatDouble(1.120));
    }

    @Test
    void testFormatDoubleSmallDecimals() {
        assertEquals("0.03", Utils.formatDouble(0.03));
        assertEquals("0.001", Utils.formatDouble(0.001));
    }

    @Test
    void testFormatDoubleNegative() {
        assertEquals("-1.5", Utils.formatDouble(-1.5));
        assertEquals("-0.001", Utils.formatDouble(-0.001));
    }

    @Test
    void testFormatDoubleZero() {
        assertEquals("0", Utils.formatDouble(0.0));
    }

    // ==================== Biome Classification Tests ====================

    @Test
    void testIsSnowyBiome() {
        assertTrue(Utils.isSnowyBiome(Biome.SNOWY_PLAINS));
        assertTrue(Utils.isSnowyBiome(Biome.SNOWY_TAIGA));
        assertFalse(Utils.isSnowyBiome(Biome.PLAINS));
    }

    @Test
    void testIsColdBiome() {
        assertTrue(Utils.isColdBiome(Biome.TAIGA));
        assertTrue(Utils.isColdBiome(Biome.WINDSWEPT_HILLS));
        assertFalse(Utils.isColdBiome(Biome.PLAINS));
    }

    @Test
    void testIsTemperateBiome() {
        assertTrue(Utils.isTemperateBiome(Biome.PLAINS));
        assertTrue(Utils.isTemperateBiome(Biome.FOREST));
        assertFalse(Utils.isTemperateBiome(Biome.DESERT));
    }

    @Test
    void testIsWarmBiome() {
        assertTrue(Utils.isWarmBiome(Biome.DESERT));
        assertTrue(Utils.isWarmBiome(Biome.SAVANNA));
        assertFalse(Utils.isWarmBiome(Biome.PLAINS));
    }

    @Test
    void testIsAquaticBiome() {
        assertTrue(Utils.isAquaticBiome(Biome.OCEAN));
        assertTrue(Utils.isAquaticBiome(Biome.DEEP_OCEAN));
        assertFalse(Utils.isAquaticBiome(Biome.PLAINS));
    }

    @Test
    void testIsNeutralBiome() {
        assertTrue(Utils.isNeutralBiome(Biome.THE_VOID));
        assertFalse(Utils.isNeutralBiome(Biome.PLAINS));
    }

    @Test
    void testIsCaveBiome() {
        assertTrue(Utils.isCaveBiome(Biome.LUSH_CAVES));
        assertTrue(Utils.isCaveBiome(Biome.DRIPSTONE_CAVES));
        assertFalse(Utils.isCaveBiome(Biome.PLAINS));
    }

    @Test
    void testIsCaveBiomeIceCaves() {
        // Ice Caves (26.4) is not in the test server's API, so a mock stands in for it.
        Biome iceCaves = mock(Biome.class);
        when(iceCaves.getKey()).thenReturn(NamespacedKey.minecraft("ice_caves"));
        assertTrue(Utils.isCaveBiome(iceCaves));
    }

    @Test
    void testIsNetherBiome() {
        assertTrue(Utils.isNetherBiome(Biome.NETHER_WASTES));
        assertTrue(Utils.isNetherBiome(Biome.CRIMSON_FOREST));
        assertFalse(Utils.isNetherBiome(Biome.PLAINS));
    }

    @Test
    void testIsTheEndBiome() {
        assertTrue(Utils.isTheEndBiome(Biome.THE_END));
        assertTrue(Utils.isTheEndBiome(Biome.END_MIDLANDS));
        assertFalse(Utils.isTheEndBiome(Biome.PLAINS));
    }

    // ==================== prettifyObject Tests ====================

    @Test
    void testPrettifyObjectEnvironmentWithTranslation() {
        User user = mock(User.class);
        when(user.getTranslationOrNothing("biomes.environments.nether.name")).thenReturn("The Nether");

        assertEquals("The Nether", Utils.prettifyObject(World.Environment.NETHER, user));
    }

    // ==================== Biome names ====================

    @Test
    void testBiomeNames() {
        assertEquals("CHERRY_GROVE", Utils.getBiomeName(Biome.CHERRY_GROVE));
        assertEquals("CHERRY_GROVE", Utils.getBiomeName(Utils.matchBiome("cherry grove")));
        assertEquals("PLAINS", Utils.getBiomeName(Utils.matchBiome("PLAINS")));
        assertEquals("PLAINS", Utils.getBiomeName(Utils.matchBiome("minecraft:plains")));
        assertNull(Utils.matchBiome("not_a_biome"));
        assertNull(Utils.matchBiome("not/valid:key!"));
        assertTrue(Utils.getBiomeNameMap().containsKey("DESERT"));
    }

    @Test
    void testBiomeNameOfCustomBiomeIsTheWholeKey() {
        Biome biome = mock(Biome.class);
        when(biome.getKey()).thenReturn(NamespacedKey.fromString("terra:deep_forest"));

        assertEquals("terra:deep_forest", Utils.getBiomeName(biome));
    }

    // ==================== Potions ====================

    /**
     * Long and strong potions are translated as their base type, with a word for the variant.
     */
    @ParameterizedTest
    @CsvSource({"SWIFTNESS, speed--", "LONG_SWIFTNESS, speed--long", "STRONG_SWIFTNESS, speed-strong-"})
    void testPrettifyPotion(PotionType type, String expected) {
        String section = "biomes.item-stacks.";
        User user = mock(User.class);
        when(user.getTranslationOrNothing(section + "potion.swiftness")).thenReturn("speed");
        when(user.getTranslationOrNothing(section + "meta.upgraded")).thenReturn("strong");
        when(user.getTranslationOrNothing(section + "meta.extended")).thenReturn("long");
        when(user.getTranslationOrNothing(eq(section + "potion.name"), any(String[].class))).thenAnswer(i ->
            i.getArgument(2) + "-" + i.getArgument(4) + "-" + i.getArgument(6));
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.POTION);
        PotionMeta meta = mock(PotionMeta.class);
        when(meta.getBasePotionType()).thenReturn(type);

        assertEquals(expected, Utils.prettifyObject(item, meta, user));
    }

    @Test
    void testPrettifyPotionWithoutBaseType() {
        User user = mock(User.class);
        when(user.getTranslationOrNothing(any(), any(String[].class))).thenReturn("potion");
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.POTION);

        assertEquals("potion", Utils.prettifyObject(item, mock(PotionMeta.class), user));
    }

    @Test
    void testPrettifyObjectMaterialNull() {
        String result = Utils.prettifyObject((Material) null, mock(User.class));

        assertEquals("", result);
    }

    @Test
    void testPrettifyObjectBiomeNull() {
        String result = Utils.prettifyObject((Biome) null, mock(User.class));

        assertEquals("", result);
    }

    @Test
    void testPrettifyObjectItemStackNull() {
        String result = Utils.prettifyObject((ItemStack) null, mock(User.class));

        assertEquals("", result);
    }

    // ==================== getBiomeNameMap Tests ====================

    @Test
    void testGetBiomeNameMap() {
        java.util.Map<String, Biome> map = Utils.getBiomeNameMap();

        assertNotNull(map);
        assertTrue(map.size() > 0);
        assertTrue(map.containsKey("PLAINS"));
        assertEquals(Biome.PLAINS, map.get("PLAINS"));
    }

    // ==================== Enum Cycling with Integer Array ====================

    @Test
    void testGetNextValueIntArray() {
        Integer[] values = {1, 2, 3, 4, 5};

        assertEquals(2, Utils.getNextValue(values, 1));
        assertEquals(5, Utils.getNextValue(values, 4));
        assertEquals(1, Utils.getNextValue(values, 5)); // Wraps around
    }

    @Test
    void testGetPreviousValueIntArray() {
        Integer[] values = {1, 2, 3, 4, 5};

        assertEquals(5, Utils.getPreviousValue(values, 1)); // Wraps around
        assertEquals(1, Utils.getPreviousValue(values, 2));
        assertEquals(4, Utils.getPreviousValue(values, 5));
    }

    // ==================== Edge Cases ====================

    @Test
    void testGroupEqualItemsMultipleDifferentTypes() {
        ItemStack diamond = new ItemStack(Material.DIAMOND, 5);
        ItemStack emerald = new ItemStack(Material.EMERALD, 3);
        ItemStack gold = new ItemStack(Material.GOLD_INGOT, 10);
        List<ItemStack> items = Arrays.asList(diamond, emerald, gold);
        Set<Material> ignore = new HashSet<>();

        List<Pair<ItemStack, Integer>> result = Utils.groupEqualItems(items, ignore);

        // Should have 3 different types
        assertEquals(3, result.size(), "Expected 3 different item types");

        // Check that amounts are correct
        int totalAmount = result.stream().mapToInt(Pair::getValue).sum();
        assertEquals(5 + 3 + 10, totalAmount);
    }
}
