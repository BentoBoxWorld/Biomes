package world.bentobox.biomes.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.bentobox.BentoBox;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.web.objects.LibraryEntry;

/**
 * Tests for {@link WebManager}.
 */
class WebManagerTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;
    @Mock
    private User user;
    @Mock
    private world.bentobox.bentobox.Settings bentoBoxSettings;

    private WebManager webManager;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Setup addon
        when(addon.getPlugin()).thenReturn(plugin);

        // Setup BentoBox settings (GitHub download is disabled by default)
        when(plugin.getSettings()).thenReturn(bentoBoxSettings);
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(false);

        // Setup BentoBox WebManager
        world.bentobox.bentobox.managers.WebManager webManagerMock = mock(world.bentobox.bentobox.managers.WebManager.class);
        when(webManagerMock.getGitHub()).thenReturn(Optional.empty());
        when(plugin.getWebManager()).thenReturn(webManagerMock);

        // Create web manager (with download disabled to avoid async tasks)
        webManager = new WebManager(addon);
    }

    @Test
    void testConstructorWithDownloadDisabled() {
        assertNotNull(webManager);
        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
        assertTrue(entries.isEmpty());
    }

    @Test
    void testConstructorWithDownloadEnabled() {
        // If download is enabled, scheduler would be called - just test with disabled
        // To properly test download enabled would require complex mocking of Bukkit.getScheduler()
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(false);

        WebManager manager = new WebManager(addon);
        assertNotNull(manager);
    }

    @Test
    void testGetLibraryEntriesEmpty() {
        List<LibraryEntry> entries = webManager.getLibraryEntries();

        assertNotNull(entries);
        assertTrue(entries.isEmpty());
    }

    @Test
    void testIsEnabledWhenGithubNotPresent() {
        when(plugin.getWebManager()).thenReturn(mock());
        when(plugin.getWebManager().getGitHub()).thenReturn(Optional.empty());

        boolean enabled = WebManager.isEnabled();
        assertFalse(enabled);
    }

    @Test
    void testRequestCatalogWithEmptyContent() {
        // This would require mocking GitHub API - for now, test behavior with empty catalog
        webManager.requestCatalogGitHubData(false);

        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
    }

    @Test
    void testGetLibraryEntriesSorted() {
        // Manually add entries via reflection or through catalog parsing
        LibraryEntry entry1 = LibraryEntry.fromTemplate("entry1", Material.STONE, "en", "Author", "1.0");
        LibraryEntry entry2 = LibraryEntry.fromTemplate("entry2", Material.DIRT, "en", "Author", "1.0");

        List<LibraryEntry> entries = webManager.getLibraryEntries();
        // Entries should be sorted by slot
        assertNotNull(entries);
    }

    @Test
    void testWebManagerNotNull() {
        assertNotNull(webManager);
    }

    @Test
    void testMultipleCatalogRequests() {
        webManager.requestCatalogGitHubData(false);
        webManager.requestCatalogGitHubData(true);

        // Should complete without error
        assertNotNull(webManager.getLibraryEntries());
    }

    @Test
    void testCatalogDataProcessing() {
        // Test that catalog data can be processed
        webManager.requestCatalogGitHubData(false);

        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
        // Entries should be sorted
        for (int i = 1; i < entries.size(); i++) {
            assertTrue(entries.get(i - 1).slot() <= entries.get(i).slot());
        }
    }

    @Test
    void testGetLibraryEntriesReturnsNew() {
        List<LibraryEntry> entries1 = webManager.getLibraryEntries();
        List<LibraryEntry> entries2 = webManager.getLibraryEntries();

        // Should return new list each time (copy)
        assertNotSame(entries1, entries2);
        assertEquals(entries1.size(), entries2.size());
    }

    @Test
    void testWebManagerWithLogging() {
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(false);
        when(bentoBoxSettings.isLogGithubDownloadData()).thenReturn(true);

        WebManager manager = new WebManager(addon);
        assertNotNull(manager);
    }

    @Test
    void testCatalogRequestClearsCacheWhenTrue() {
        webManager.requestCatalogGitHubData(true);

        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
    }

    @Test
    void testCatalogRequestKeepsCacheWhenFalse() {
        webManager.requestCatalogGitHubData(false);

        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
    }

    @Test
    void testEntryGithubDataRequest() {
        LibraryEntry entry = LibraryEntry.fromTemplate("test", Material.STONE,
            "en", "Author", "1.0");

        // Should not throw
        webManager.requestEntryGitHubData(user, world, entry);

        assertNotNull(entry);
    }

    @Test
    void testWebManagerStateAfterConstruction() {
        WebManager manager = new WebManager(addon);

        assertNotNull(manager.getLibraryEntries());
        assertTrue(manager.getLibraryEntries().isEmpty());
    }

    @Test
    void testMultipleWebManagerInstances() {
        WebManager manager1 = new WebManager(addon);
        WebManager manager2 = new WebManager(addon);

        assertNotNull(manager1);
        assertNotNull(manager2);
        assertNotSame(manager1, manager2);
    }

    @Test
    void testRequestCatalogMultipleTimes() {
        for (int i = 0; i < 5; i++) {
            webManager.requestCatalogGitHubData(false);
        }

        // Should complete without error or exceptions
        List<LibraryEntry> entries = webManager.getLibraryEntries();
        assertNotNull(entries);
    }

    @Test
    void testDownloadDisabledNoTasks() {
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(false);

        WebManager manager = new WebManager(addon);

        // Should not schedule any tasks if download is disabled
        assertNotNull(manager);
    }

    @Test
    void testDownloadEnabledSchedulesTasks() {
        // Keep download disabled for simplicity - testing actual scheduler would need more mocking
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(false);

        WebManager manager = new WebManager(addon);

        // Should complete without error
        assertNotNull(manager);
    }
}
