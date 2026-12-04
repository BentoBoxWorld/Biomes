package world.bentobox.biomes.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.block.Biome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import world.bentobox.bentobox.BentoBox;
import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.addons.GameModeAddon;
import world.bentobox.bentobox.managers.IslandWorldManager;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.database.objects.BiomesBundleObject;

/**
 * Tests for {@link BiomesImportManager}.
 * Tests biome template importing, YAML parsing, and validation.
 */
class BiomesImportManagerTest {

    @Mock
    private BiomesAddon addon;

    @Mock
    private BentoBox bentoBox;

    @Mock
    private IslandWorldManager iwm;

    @Mock
    private BiomesAddonManager addonManager;

    @Mock
    private GameModeAddon gameModeAddon;

    @Mock
    private World world;

    private BiomesImportManager manager;
    private List<BiomesObject> capturedBiomes;
    private List<BiomesBundleObject> capturedBundles;
    private AutoCloseable closeable;
    private MockedStatic<Bukkit> mockedBukkit;

    @TempDir
    Path tempDir;

    @BeforeEach
    public void setUp() throws Exception {
        closeable = MockitoAnnotations.openMocks(this);
        MockBukkit.mock();

        capturedBiomes = new ArrayList<>();
        capturedBundles = new ArrayList<>();

        // Setup BentoBox first
        when(bentoBox.getIWM()).thenReturn(iwm);

        // Setup GameMode addon
        when(gameModeAddon.getDescription()).thenReturn(
            new AddonDescription.Builder("bentobox", "skyblock", "1.0.0").description("test").build()
        );
        when(iwm.getAddon(any(World.class))).thenReturn(java.util.Optional.of(gameModeAddon));

        // Setup addon - with plugin set first
        when(addon.getPlugin()).thenReturn(bentoBox);
        when(addon.getDataFolder()).thenReturn(tempDir.toFile());
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));
        when(addon.getDescription()).thenReturn(
            new AddonDescription.Builder("bentobox", "biomes", "2.3.0").description("test").build()
        );

        // Capture biomes and bundles
        when(addonManager.loadBiomes(any(BiomesObject.class), any(Boolean.class), any(), any(Boolean.class)))
            .thenAnswer(invocation -> {
                BiomesObject obj = invocation.getArgument(0);
                capturedBiomes.add(obj);
                return true;
            });

        // For void methods, use doAnswer
        org.mockito.Mockito.doAnswer(invocation -> null)
            .when(addonManager).saveBiome(any(BiomesObject.class));

        org.mockito.Mockito.doAnswer(invocation -> null)
            .when(addonManager).wipeGameModeBiomes(any());

        org.mockito.Mockito.doAnswer(invocation -> null)
            .when(addonManager).saveBundle(any(BiomesBundleObject.class));

        org.mockito.Mockito.doAnswer(invocation -> {
                capturedBundles.add(invocation.getArgument(0));
                return true;
            })
            .when(addonManager).loadBundle(any(BiomesBundleObject.class), any(Boolean.class), any());

        // MockBukkit's ItemFactory.createItemStack is not implemented and aborts the test (reported as skipped).
        // BentoBox's ItemParser falls back to its own parser on IllegalArgumentException, so make it throw that.
        ItemFactory itemFactory = mock(ItemFactory.class);
        when(itemFactory.createItemStack(any(String.class))).thenThrow(new IllegalArgumentException("test"));
        mockedBukkit = Mockito.mockStatic(Bukkit.class, Mockito.CALLS_REAL_METHODS);
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(itemFactory);

        manager = new BiomesImportManager(addon);
    }

    @AfterEach
    public void tearDown() throws Exception {
        mockedBukkit.close();
        MockBukkit.unmock();
        closeable.close();
    }

    /**
     * Test that import fails when file doesn't exist
     */
    @Test
    void testImportFileMissing() {
        boolean result = manager.importFile(null, world, "nonexistent");
        assertFalse(result);
    }

    /**
     * Test importing the default template
     */
    @Test
    void testImportDefaultTemplate() throws Exception {
        File sourceFile = new File("src/main/resources/biomesTemplate.yml");
        assertTrue(sourceFile.exists(), "Template file not found");

        File targetFile = new File(addon.getDataFolder(), "biomesTemplate.yml");
        Files.copy(sourceFile.toPath(), targetFile.toPath());

        capturedBiomes.clear();
        capturedBundles.clear();

        boolean result = manager.importFile(null, world, "biomesTemplate");
        assertTrue(result, "Failed to import default template");

        assertTrue(capturedBiomes.size() > 0, "No biomes loaded");
        assertEquals(46, capturedBiomes.size(), "Expected 46 biomes in main template");
        assertEquals(3, capturedBundles.size(), "Expected 3 bundles in main template");

        // Verify each biome has required properties
        for (BiomesObject biome : capturedBiomes) {
            assertNotNull(biome.getBiome(), "Biome type missing");
            assertNotNull(biome.getFriendlyName(), "Biome name missing");
            assertTrue(!biome.getFriendlyName().isEmpty(), "Biome name is empty");
            assertNotNull(biome.getEnvironment(), "Environment missing");
            assertNotNull(biome.getIcon(), "Icon missing");
        }
    }

    /**
     * @return every biome template shipped in the jar.
     */
    static Stream<String> shippedTemplates() throws Exception {
        try (Stream<Path> files = Files.list(Path.of("src/main/resources"))) {
            List<String> names = files.map(f -> f.getFileName().toString())
                .filter(n -> n.startsWith("biomesTemplate") && n.endsWith(".yml"))
                .sorted()
                .toList();
            return names.stream();
        }
    }


    /**
     * Imports a template from src/main/resources and returns the biomes it gives, by unique ID.
     */
    private Map<String, BiomesObject> importTemplate(String templateFile) throws Exception {
        Files.copy(Path.of("src/main/resources", templateFile), tempDir.resolve(templateFile),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        capturedBiomes.clear();
        capturedBundles.clear();

        assertTrue(manager.importFile(null, world, templateFile.replace(".yml", "")),
            templateFile + " did not import");

        Map<String, BiomesObject> byId = new TreeMap<>();
        capturedBiomes.forEach(b -> byId.put(b.getUniqueId(), b));
        return byId;
    }


    /**
     * Every shipped template imports and matches the English template in everything except the text: the same
     * biome IDs, biomes, environments, unlock levels, costs, cost modes and bundles. A translation that drifts from
     * the English template, or a template that no longer parses, fails here.
     */
    @ParameterizedTest
    @MethodSource("shippedTemplates")
    void testShippedTemplateMatchesEnglish(String templateFile) throws Exception {
        Map<String, BiomesObject> english = this.importTemplate("biomesTemplate.yml");
        Map<String, List<String>> englishBundles = new TreeMap<>();
        capturedBundles.forEach(b -> englishBundles.put(b.getUniqueId(), b.getBiomeObjects().stream().sorted().toList()));

        Map<String, BiomesObject> translated = this.importTemplate(templateFile);
        Map<String, List<String>> translatedBundles = new TreeMap<>();
        capturedBundles.forEach(b -> translatedBundles.put(b.getUniqueId(), b.getBiomeObjects().stream().sorted().toList()));

        assertEquals(english.keySet(), translated.keySet(), templateFile + ": biome IDs differ from the English template");
        assertEquals(englishBundles, translatedBundles, templateFile + ": bundles differ from the English template");

        for (BiomesObject expected : english.values()) {
            BiomesObject actual = translated.get(expected.getUniqueId());
            String id = templateFile + " " + expected.getUniqueId();

            assertEquals(expected.getBiome(), actual.getBiome(), id + ": biome");
            assertEquals(expected.getEnvironment(), actual.getEnvironment(), id + ": environment");
            assertEquals(expected.getUnlockLevel(), actual.getUnlockLevel(), id + ": unlock level");
            assertEquals(expected.getUnlockCost(), actual.getUnlockCost(), id + ": unlock cost");
            assertEquals(expected.getUnlockPermissions(), actual.getUnlockPermissions(), id + ": unlock permissions");
            assertEquals(expected.getCostMode(), actual.getCostMode(), id + ": cost mode");
            assertEquals(expected.getCost(), actual.getCost(), id + ": change cost");
            assertEquals(expected.getCostIncrement(), actual.getCostIncrement(), id + ": cost increment");
            assertEquals(expected.getIcon().getType(), actual.getIcon().getType(), id + ": icon");
            assertFalse(actual.getFriendlyName().isBlank(), id + ": name");
            assertNotEquals(Biome.THE_VOID, actual.getBiome(), id + ": biome did not parse");
        }
    }


    /**
     * Test parsing of name fallback to ID
     */
    @Test
    void testNameFallbackToId() throws Exception {
        String yaml = "biomes:\n" +
            "  my_biome:\n" +
            "    biome: PLAINS\n" +
            "    environment: NORMAL\n";

        File yamlFile = new File(addon.getDataFolder(), "test_name_fallback.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        manager.importFile(null, world, "test_name_fallback");

        assertTrue(capturedBiomes.size() > 0, "No biomes loaded");
        // Name should fall back to ID with underscores replaced by spaces
        assertEquals("my biome", capturedBiomes.get(0).getFriendlyName());
    }

    /**
     * Test parsing of permission key (singular)
     */
    @Test
    void testPermissionKey() throws Exception {
        String yaml = "biomes:\n" +
            "  perm_biome:\n" +
            "    biome: JUNGLE\n" +
            "    environment: NORMAL\n" +
            "    unlock:\n" +
            "      permission:\n" +
            "        - 'biomes.jungle'\n" +
            "        - 'admin.biomes'\n";

        File yamlFile = new File(addon.getDataFolder(), "test_permission.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        manager.importFile(null, world, "test_permission");

        assertTrue(capturedBiomes.size() > 0, "No biomes loaded");
        BiomesObject biome = capturedBiomes.get(0);
        assertEquals(2, biome.getUnlockPermissions().size());
        assertTrue(biome.getUnlockPermissions().contains("biomes.jungle"));
    }

    /**
     * A biome this server does not have, such as one from a newer Minecraft version, is skipped instead of being
     * imported as THE_VOID, and one line names it.
     */
    @Test
    void testInvalidBiomeIsSkipped() throws Exception {
        String yaml = "biomes:\n" +
            "  invalid_biome:\n" +
            "    biome: INVALID_BIOME_NAME\n" +
            "    environment: NORMAL\n" +
            "    name: 'Invalid'\n" +
            "    icon: NOT_A_REAL_ITEM\n" +
            "  plains:\n" +
            "    biome: PLAINS\n" +
            "    environment: NORMAL\n";

        File yamlFile = new File(addon.getDataFolder(), "test_invalid.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        manager.importFile(null, world, "test_invalid");

        assertEquals(1, capturedBiomes.size(), "Only the known biome should be imported");
        assertEquals(Biome.PLAINS, capturedBiomes.get(0).getBiome());
        verify(addon).log(contains("invalid_biome (INVALID_BIOME_NAME)"));
        // The skipped entry's items are never read
        verify(addon, never()).log(contains("NOT_A_REAL_ITEM"));
    }

    /**
     * Items this server does not have are left out quietly, with one line naming them, and the rest still load.
     */
    @Test
    void testUnknownItemsAreIgnored() throws Exception {
        String yaml = "biomes:\n" +
            "  plains:\n" +
            "    biome: PLAINS\n" +
            "    environment: NORMAL\n" +
            "    icon: NOT_A_REAL_ICON\n" +
            "    unlock:\n" +
            "      level: 1\n" +
            "      items:\n" +
            "        - NOT_A_REAL_ITEM:12\n" +
            "        - STONE:4\n" +
            "    change:\n" +
            "      cost: 10\n" +
            "      items:\n" +
            "        - NOT_A_REAL_ITEM:24\n";

        File yamlFile = new File(addon.getDataFolder(), "test_unknown_items.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        manager.importFile(null, world, "test_unknown_items");

        assertEquals(1, capturedBiomes.size());
        BiomesObject biome = capturedBiomes.get(0);
        assertEquals(Material.PAPER, biome.getIcon().getType(), "Unknown icon falls back to paper");
        assertEquals(1, biome.getUnlockItems().size());
        assertEquals(Material.STONE, biome.getUnlockItems().get(0).getType());
        assertTrue(biome.getItemCost().isEmpty(), "Unknown change item is left out");
        verify(addon).log(contains("NOT_A_REAL_ICON, NOT_A_REAL_ITEM"));
    }

    @Test
    void testUnknownMaterial() {
        assertEquals("NOT_A_REAL_ITEM", BiomesImportManager.unknownMaterial("NOT_A_REAL_ITEM"));
        assertEquals("NOT_A_REAL_ITEM", BiomesImportManager.unknownMaterial("NOT_A_REAL_ITEM:12"));
        assertNull(BiomesImportManager.unknownMaterial("STONE"));
        assertNull(BiomesImportManager.unknownMaterial("STONE:12"));
        // Formats other than a plain upper-case material are left to ItemParser
        assertNull(BiomesImportManager.unknownMaterial("minecraft:not_a_real_item"));
        assertNull(BiomesImportManager.unknownMaterial("NOT_A_REAL_ITEM[custom_name='x']"));
    }

    /**
     * Test bundle parsing
     */
    @Test
    void testBundleParsing() throws Exception {
        String yaml = "biomes:\n" +
            "  bundle_biome_1:\n" +
            "    biome: PLAINS\n" +
            "    environment: NORMAL\n" +
            "  bundle_biome_2:\n" +
            "    biome: FOREST\n" +
            "    environment: NORMAL\n" +
            "bundles:\n" +
            "  test_bundle:\n" +
            "    name: 'Test Bundle'\n" +
            "    icon: CHEST\n" +
            "    biomes:\n" +
            "      - bundle_biome_1\n" +
            "      - bundle_biome_2\n";

        File yamlFile = new File(addon.getDataFolder(), "test_bundle.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        capturedBundles.clear();
        manager.importFile(null, world, "test_bundle");

        assertEquals(2, capturedBiomes.size(), "Expected 2 biomes");
        assertEquals(1, capturedBundles.size(), "Expected 1 bundle");
        BiomesBundleObject bundle = capturedBundles.get(0);
        assertEquals("Test Bundle", bundle.getFriendlyName());
        assertEquals(2, bundle.getBiomeObjects().size());
    }
}
