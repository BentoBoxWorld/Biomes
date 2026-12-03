package world.bentobox.biomes.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.World;
import org.bukkit.block.Biome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockito.Mock;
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

        org.mockito.Mockito.doAnswer(invocation -> null)
            .when(addonManager).loadBundle(any(BiomesBundleObject.class), any(Boolean.class), any());

        manager = new BiomesImportManager(addon);
    }

    @AfterEach
    public void tearDown() throws Exception {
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
        assertEquals(49, capturedBiomes.size(), "Expected 49 biomes in main template");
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
     * Test that all templates have the same number of biomes
     */
    @Test
    void testTemplateConsistency() throws Exception {
        String[] templates = {
            "biomesTemplate_de.yml",
            "biomesTemplate_es.yml",
            "biomesTemplate_fr.yml"
        };

        int firstCount = -1;

        for (String templateFile : templates) {
            File sourceFile = new File("src/main/resources/" + templateFile);
            if (!sourceFile.exists()) {
                System.out.println("Skipping " + templateFile + " - not found");
                continue;
            }

            File targetFile = new File(addon.getDataFolder(), templateFile);
            Files.copy(sourceFile.toPath(), targetFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            capturedBiomes.clear();
            capturedBundles.clear();

            manager.importFile(null, world, templateFile.replace(".yml", ""));

            if (firstCount == -1) {
                firstCount = capturedBiomes.size();
            } else {
                assertEquals(firstCount, capturedBiomes.size(),
                    "Template " + templateFile + " has different biome count");
            }
        }

        assertTrue(firstCount >= 40, "Expected at least 40 biomes in templates");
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
     * Test that invalid biomes are handled
     */
    @Test
    void testInvalidBiomeHandling() throws Exception {
        String yaml = "biomes:\n" +
            "  invalid_biome:\n" +
            "    biome: INVALID_BIOME_NAME\n" +
            "    environment: NORMAL\n" +
            "    name: 'Invalid'\n";

        File yamlFile = new File(addon.getDataFolder(), "test_invalid.yml");
        Files.write(yamlFile.toPath(), yaml.getBytes(StandardCharsets.UTF_8));

        capturedBiomes.clear();
        manager.importFile(null, world, "test_invalid");

        assertTrue(capturedBiomes.size() > 0, "Invalid biome should still be processed");
        BiomesObject biome = capturedBiomes.get(0);
        assertEquals(Biome.THE_VOID, biome.getBiome(), "Invalid biome should default to THE_VOID");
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
