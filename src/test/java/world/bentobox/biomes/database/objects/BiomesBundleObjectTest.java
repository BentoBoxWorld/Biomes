package world.bentobox.biomes.database.objects;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.biomes.CommonTestSetup;

/**
 * Tests for {@link BiomesBundleObject}.
 */
class BiomesBundleObjectTest extends CommonTestSetup {

    private BiomesBundleObject bundle;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        bundle = new BiomesBundleObject();
    }

    @Test
    void testDefaultConstructor() {
        assertNotNull(bundle);
    }

    @Test
    void testGetSetUniqueId() {
        bundle.setUniqueId("bundle-id-1");
        assertEquals("bundle-id-1", bundle.getUniqueId());
    }

    @Test
    void testGetSetFriendlyName() {
        bundle.setFriendlyName("My Bundle");
        assertEquals("My Bundle", bundle.getFriendlyName());
    }

    @Test
    void testGetSetDescription() {
        List<String> desc = Arrays.asList("Line 1", "Line 2");
        bundle.setDescription(desc);
        assertEquals(desc, bundle.getDescription());
    }

    @Test
    void testGetDescriptionDefaultEmpty() {
        assertTrue(bundle.getDescription().isEmpty());
    }

    @Test
    void testGetSetBundleIcon() {
        ItemStack icon = new ItemStack(Material.DIAMOND);
        bundle.setBundleIcon(icon);

        ItemStack retrieved = bundle.getBundleIcon();
        assertNotNull(retrieved);
        assertEquals(Material.DIAMOND, retrieved.getType());
    }

    @Test
    void testGetBundleIconReturnsClone() {
        ItemStack icon = new ItemStack(Material.DIAMOND, 5);
        bundle.setBundleIcon(icon);

        ItemStack retrieved1 = bundle.getBundleIcon();
        ItemStack retrieved2 = bundle.getBundleIcon();

        // Should be different objects (clones)
        assertNotSame(retrieved1, retrieved2);
        assertEquals(retrieved1.getType(), retrieved2.getType());
    }

    @Test
    void testGetSetBiomeObjects() {
        Set<String> biomes = new HashSet<>(Arrays.asList("biome1", "biome2", "biome3"));
        bundle.setBiomeObjects(biomes);

        assertEquals(biomes, bundle.getBiomeObjects());
    }

    @Test
    void testGetBiomeObjectsDefaultEmpty() {
        assertTrue(bundle.getBiomeObjects().isEmpty());
    }

    @Test
    void testCopy() {
        bundle.setUniqueId("original-id");
        bundle.setFriendlyName("Original Bundle");
        bundle.setDescription(Arrays.asList("Desc 1", "Desc 2"));
        bundle.setBundleIcon(new ItemStack(Material.GOLD_BLOCK));
        bundle.setBiomeObjects(new HashSet<>(Arrays.asList("biome1", "biome2")));

        BiomesBundleObject copy = bundle.copy();

        assertEquals(bundle.getUniqueId(), copy.getUniqueId());
        assertEquals(bundle.getFriendlyName(), copy.getFriendlyName());
        assertEquals(bundle.getDescription(), copy.getDescription());
        assertEquals(bundle.getBundleIcon().getType(), copy.getBundleIcon().getType());
        assertEquals(bundle.getBiomeObjects(), copy.getBiomeObjects());
    }

    @Test
    void testCopyIsIndependent() {
        bundle.setUniqueId("original-id");
        bundle.setFriendlyName("Original");
        bundle.setBiomeObjects(new HashSet<>(Arrays.asList("biome1")));

        BiomesBundleObject copy = bundle.copy();

        // Modify the copy
        copy.setUniqueId("copy-id");
        copy.setFriendlyName("Copy");
        copy.getBiomeObjects().add("biome2");

        // Original should be unchanged
        assertEquals("original-id", bundle.getUniqueId());
        assertEquals("Original", bundle.getFriendlyName());
        assertEquals(1, bundle.getBiomeObjects().size());
        assertTrue(bundle.getBiomeObjects().contains("biome1"));
    }

    @Test
    void testCopyDescription() {
        List<String> originalDesc = new ArrayList<>(Arrays.asList("Line 1", "Line 2"));
        bundle.setDescription(originalDesc);

        BiomesBundleObject copy = bundle.copy();

        // Modify copy's description
        copy.getDescription().add("Line 3");

        // Original should be unchanged
        assertEquals(2, bundle.getDescription().size());
    }

    @Test
    void testCopyIcon() {
        ItemStack icon = new ItemStack(Material.IRON_BLOCK, 2);
        bundle.setBundleIcon(icon);

        BiomesBundleObject copy = bundle.copy();

        // Icon should be a clone, not the same instance
        assertNotSame(bundle.getBundleIcon(), copy.getBundleIcon());
    }

    @Test
    void testDummyBundle() {
        BiomesBundleObject dummy = BiomesBundleObject.dummyBundle;

        assertNotNull(dummy);
        assertNull(dummy.getUniqueId());
        assertEquals("<white><bold> No Bundle", dummy.getFriendlyName());
        assertEquals(Material.STRUCTURE_VOID, dummy.getBundleIcon().getType());
        assertFalse(dummy.getDescription().isEmpty());
    }

    @Test
    void testDummyBundleDescription() {
        BiomesBundleObject dummy = BiomesBundleObject.dummyBundle;

        List<String> desc = dummy.getDescription();
        assertTrue(desc.stream().anyMatch(line -> line.contains("not an actual")));
        assertTrue(desc.stream().anyMatch(line -> line.contains("bundle")));
    }

    @Test
    void testDummyBundleImmutable() {
        // The dummy bundle is public static, verify it's properly initialized
        assertNotNull(BiomesBundleObject.dummyBundle);
        assertEquals(Material.STRUCTURE_VOID, BiomesBundleObject.dummyBundle.getBundleIcon().getType());
    }

    @Test
    void testEmptyBundle() {
        BiomesBundleObject empty = new BiomesBundleObject();

        assertNull(empty.getUniqueId());
        assertNull(empty.getFriendlyName());
        assertTrue(empty.getDescription().isEmpty());
        assertNotNull(empty.getBundleIcon());
        assertTrue(empty.getBiomeObjects().isEmpty());
    }

    @Test
    void testBundleWithMultipleBiomes() {
        Set<String> biomes = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            biomes.add("biome" + i);
        }

        bundle.setBiomeObjects(biomes);
        assertEquals(10, bundle.getBiomeObjects().size());
    }

    @Test
    void testCopyWithEmptyBundle() {
        BiomesBundleObject copy = bundle.copy();

        assertNull(copy.getUniqueId());
        assertNull(copy.getFriendlyName());
        assertTrue(copy.getDescription().isEmpty());
        assertTrue(copy.getBiomeObjects().isEmpty());
    }

    @Test
    void testCopyPreservesAllData() {
        bundle.setUniqueId("test-bundle");
        bundle.setFriendlyName("Test Name");
        bundle.setDescription(new ArrayList<>(Arrays.asList("Test Desc")));
        bundle.setBundleIcon(new ItemStack(Material.EMERALD_BLOCK, 3));
        bundle.setBiomeObjects(new HashSet<>(Arrays.asList("b1", "b2", "b3")));

        BiomesBundleObject copy = bundle.copy();

        assertEquals(bundle.getUniqueId(), copy.getUniqueId());
        assertEquals(bundle.getFriendlyName(), copy.getFriendlyName());
        assertEquals(bundle.getDescription().size(), copy.getDescription().size());
        assertEquals(bundle.getBundleIcon().getType(), copy.getBundleIcon().getType());
        assertEquals(bundle.getBundleIcon().getAmount(), copy.getBundleIcon().getAmount());
        assertEquals(bundle.getBiomeObjects().size(), copy.getBiomeObjects().size());
    }

    @Test
    void testDefaultIconMaterial() {
        assertEquals(Material.STONE, bundle.getBundleIcon().getType());
    }

    @Test
    void testIconCloneIsNewInstance() {
        ItemStack icon1 = bundle.getBundleIcon();
        ItemStack icon2 = bundle.getBundleIcon();

        assertNotSame(icon1, icon2);
    }
}
