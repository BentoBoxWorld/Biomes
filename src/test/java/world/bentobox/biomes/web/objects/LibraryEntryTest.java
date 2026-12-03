package world.bentobox.biomes.web.objects;

import static org.junit.jupiter.api.Assertions.*;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

/**
 * Tests for {@link LibraryEntry}.
 */
class LibraryEntryTest {

    @Test
    void testFromJsonValidEntry() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test Biomes");
        json.addProperty("icon", "GRASS_BLOCK");
        json.addProperty("description", "A test biome set");
        json.addProperty("repository", "test-repo");
        json.addProperty("language", "en");
        json.addProperty("slot", 1);
        json.addProperty("for", "SkyBlock");
        json.addProperty("author", "TestAuthor");
        json.addProperty("version", "1.0.0");

        LibraryEntry entry = LibraryEntry.fromJson(json);

        assertNotNull(entry);
        assertEquals("Test Biomes", entry.name());
        assertEquals(Material.GRASS_BLOCK, entry.icon());
        assertEquals("A test biome set", entry.description());
        assertEquals("test-repo", entry.repository());
        assertEquals("en", entry.language());
        assertEquals(1, entry.slot());
        assertEquals("SkyBlock", entry.gameMode());
        assertEquals("TestAuthor", entry.author());
        assertEquals("1.0.0", entry.version());
    }

    @Test
    void testFromJsonInvalidMaterial() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test");
        json.addProperty("icon", "INVALID_MATERIAL_NAME");
        json.addProperty("description", "Test");
        json.addProperty("repository", "test");
        json.addProperty("language", "en");
        json.addProperty("slot", 0);
        json.addProperty("for", "CaveBlock");
        json.addProperty("author", "Author");
        json.addProperty("version", "1.0");

        LibraryEntry entry = LibraryEntry.fromJson(json);

        // Should default to PAPER when material is invalid
        assertEquals(Material.PAPER, entry.icon());
    }

    @Test
    void testFromJsonDifferentMaterials() {
        String[] materials = {"DIAMOND_BLOCK", "IRON_ORE", "SAND", "SNOW_BLOCK", "BOOKSHELF"};

        for (String materialName : materials) {
            JsonObject json = new JsonObject();
            json.addProperty("name", "Test");
            json.addProperty("icon", materialName);
            json.addProperty("description", "Test");
            json.addProperty("repository", "test");
            json.addProperty("language", "en");
            json.addProperty("slot", 0);
            json.addProperty("for", "Test");
            json.addProperty("author", "Author");
            json.addProperty("version", "1.0");

            LibraryEntry entry = LibraryEntry.fromJson(json);
            assertEquals(Material.valueOf(materialName), entry.icon());
        }
    }

    @Test
    void testFromJsonMultipleSlots() {
        for (int slot = 0; slot < 54; slot++) {
            JsonObject json = new JsonObject();
            json.addProperty("name", "Entry " + slot);
            json.addProperty("icon", "GLASS");
            json.addProperty("description", "Test");
            json.addProperty("repository", "test");
            json.addProperty("language", "en");
            json.addProperty("slot", slot);
            json.addProperty("for", "Test");
            json.addProperty("author", "Author");
            json.addProperty("version", "1.0");

            LibraryEntry entry = LibraryEntry.fromJson(json);
            assertEquals(slot, entry.slot());
        }
    }

    @Test
    void testFromJsonDifferentLanguages() {
        String[] languages = {"en", "de", "fr", "es", "it", "pl", "pt", "ru", "zh"};

        for (String lang : languages) {
            JsonObject json = new JsonObject();
            json.addProperty("name", "Test");
            json.addProperty("icon", "STONE");
            json.addProperty("description", "Test");
            json.addProperty("repository", "test");
            json.addProperty("language", lang);
            json.addProperty("slot", 0);
            json.addProperty("for", "Test");
            json.addProperty("author", "Author");
            json.addProperty("version", "1.0");

            LibraryEntry entry = LibraryEntry.fromJson(json);
            assertEquals(lang, entry.language());
        }
    }

    @Test
    void testFromTemplateWithNameAndIcon() {
        LibraryEntry entry = LibraryEntry.fromTemplate("my-template", Material.EMERALD_BLOCK);

        assertEquals("my-template", entry.name());
        assertEquals(Material.EMERALD_BLOCK, entry.icon());
        assertEquals("", entry.description());
        assertEquals("", entry.repository());
        assertEquals("", entry.language());
        assertEquals(0, entry.slot());
        assertEquals("", entry.gameMode());
        assertEquals("", entry.author());
        assertEquals("", entry.version());
    }

    @Test
    void testFromTemplateFullParameters() {
        LibraryEntry entry = LibraryEntry.fromTemplate("template-name", Material.GOLD_BLOCK,
                "en", "TemplateAuthor", "2.1.0");

        assertEquals("template-name", entry.name());
        assertEquals(Material.GOLD_BLOCK, entry.icon());
        assertEquals("en", entry.language());
        assertEquals("TemplateAuthor", entry.author());
        assertEquals("2.1.0", entry.version());
    }

    @Test
    void testRecordComponentAccess() {
        LibraryEntry entry = LibraryEntry.fromTemplate("test", Material.DIAMOND_ORE,
                "de", "TestAuthor", "1.5.0");

        // Test all record component accessors
        assertNotNull(entry.name());
        assertNotNull(entry.icon());
        assertNotNull(entry.description());
        assertNotNull(entry.repository());
        assertNotNull(entry.language());
        assertTrue(entry.slot() >= 0);
        assertNotNull(entry.gameMode());
        assertNotNull(entry.author());
        assertNotNull(entry.version());
    }

    @Test
    void testFromJsonWithSpecialCharacters() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test & Special <Chars>");
        json.addProperty("icon", "GLASS");
        json.addProperty("description", "Description with <red>colors</red>");
        json.addProperty("repository", "test-repo/special");
        json.addProperty("language", "en");
        json.addProperty("slot", 5);
        json.addProperty("for", "GameMode-123");
        json.addProperty("author", "Author Name");
        json.addProperty("version", "1.0.0-beta");

        LibraryEntry entry = LibraryEntry.fromJson(json);

        assertEquals("Test & Special <Chars>", entry.name());
        assertEquals("Description with <red>colors</red>", entry.description());
    }

    @Test
    void testFromJsonEmptyStrings() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "");
        json.addProperty("icon", "PAPER");
        json.addProperty("description", "");
        json.addProperty("repository", "");
        json.addProperty("language", "");
        json.addProperty("slot", 0);
        json.addProperty("for", "");
        json.addProperty("author", "");
        json.addProperty("version", "");

        LibraryEntry entry = LibraryEntry.fromJson(json);

        assertEquals("", entry.name());
        assertEquals("", entry.description());
        assertEquals("", entry.repository());
    }

    @Test
    void testFromJsonLargeSlotNumber() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test");
        json.addProperty("icon", "STONE");
        json.addProperty("description", "Test");
        json.addProperty("repository", "test");
        json.addProperty("language", "en");
        json.addProperty("slot", 999);
        json.addProperty("for", "Test");
        json.addProperty("author", "Author");
        json.addProperty("version", "1.0");

        LibraryEntry entry = LibraryEntry.fromJson(json);
        assertEquals(999, entry.slot());
    }

    @Test
    void testFromTemplateMultipleCalls() {
        LibraryEntry entry1 = LibraryEntry.fromTemplate("template1", Material.STONE);
        LibraryEntry entry2 = LibraryEntry.fromTemplate("template2", Material.DIRT);

        assertNotEquals(entry1.name(), entry2.name());
        assertNotEquals(entry1.icon(), entry2.icon());
    }

    @Test
    void testFromJsonCaseInsensitiveMaterial() {
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test");
        json.addProperty("icon", "grass_block"); // lowercase
        json.addProperty("description", "Test");
        json.addProperty("repository", "test");
        json.addProperty("language", "en");
        json.addProperty("slot", 0);
        json.addProperty("for", "Test");
        json.addProperty("author", "Author");
        json.addProperty("version", "1.0");

        LibraryEntry entry = LibraryEntry.fromJson(json);
        // matchMaterial is case-insensitive
        assertEquals(Material.GRASS_BLOCK, entry.icon());
    }

    @Test
    void testRecordEquality() {
        LibraryEntry entry1 = LibraryEntry.fromTemplate("test", Material.STONE, "en", "Author", "1.0");
        LibraryEntry entry2 = LibraryEntry.fromTemplate("test", Material.STONE, "en", "Author", "1.0");

        assertEquals(entry1, entry2);
    }

    @Test
    void testRecordInequality() {
        LibraryEntry entry1 = LibraryEntry.fromTemplate("test1", Material.STONE, "en", "Author", "1.0");
        LibraryEntry entry2 = LibraryEntry.fromTemplate("test2", Material.STONE, "en", "Author", "1.0");

        assertNotEquals(entry1, entry2);
    }

    @Test
    void testRecordToString() {
        LibraryEntry entry = LibraryEntry.fromTemplate("test", Material.STONE);
        String str = entry.toString();

        assertNotNull(str);
        assertTrue(str.length() > 0);
        assertTrue(str.contains("test") || str.contains("LibraryEntry"));
    }

    @Test
    void testFromJsonNullSafety() {
        // If any property is missing, it should throw
        JsonObject json = new JsonObject();
        json.addProperty("name", "Test");
        // Missing icon should cause exception when matchMaterial is called on null

        assertThrows(NullPointerException.class, () -> {
            LibraryEntry.fromJson(json);
        });
    }
}
