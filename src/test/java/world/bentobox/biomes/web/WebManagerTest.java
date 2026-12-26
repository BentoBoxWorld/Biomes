package world.bentobox.biomes.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import world.bentobox.bentobox.api.github.GitHubWebAPI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.managers.BiomesImportManager;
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

    /**
     * Makes the web library return the catalog with the given entries.
     */
    private GitHubWebAPI catalog(String... entries) throws Exception {
        GitHubWebAPI gitHub = mock(GitHubWebAPI.class, RETURNS_DEEP_STUBS);
        String json = "{\"biomes\": [" + String.join(",", entries) + "]}";
        String encoded = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        // GitHub splits the encoded content into lines
        when(gitHub.getRepository("BentoBoxWorld", "weblink").getContent("biomes/catalog.json").getContent())
            .thenReturn(encoded.substring(0, 10) + "\n" + encoded.substring(10) + "\n");
        when(plugin.getWebManager().getGitHub()).thenReturn(Optional.of(gitHub));
        return gitHub;
    }

    private static String entry(String name, int slot) {
        return "{\"name\": \"" + name + "\", \"slot\": " + slot + ", \"icon\": \"STONE\", \"repository\": \"" + name
            + "\", \"description\": \"\", \"author\": \"a\", \"language\": \"en-US\", \"version\": \"1\","
            + " \"for\": \"BSkyBlock\"}";
    }

    private List<String> names() {
        return webManager.getLibraryEntries().stream().map(LibraryEntry::name).toList();
    }

    @Test
    void testNoDownloadIsScheduledWhenDisabled() {
        assertTrue(webManager.getLibraryEntries().isEmpty());
        verify(plugin, never()).getServer();
    }

    @ParameterizedTest
    @CsvSource({"10, 72000", "120, 144000"})
    void testDownloadIsRepeatedAtMostHourly(int minutes, long ticks) {
        BukkitScheduler scheduler = enableDownload(minutes);

        new WebManager(addon);

        verify(scheduler).runTaskTimerAsynchronously(eq(plugin), any(Runnable.class), eq(600L), eq(ticks));
    }

    @Test
    void testDownloadRunsOnceWithoutInterval() {
        BukkitScheduler scheduler = enableDownload(0);

        new WebManager(addon);

        verify(scheduler).runTaskLaterAsynchronously(eq(plugin), any(Runnable.class), eq(600L));
    }

    private BukkitScheduler enableDownload(int minutes) {
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        Server pluginServer = mock(Server.class);
        when(pluginServer.getScheduler()).thenReturn(scheduler);
        when(plugin.getServer()).thenReturn(pluginServer);
        when(bentoBoxSettings.isGithubDownloadData()).thenReturn(true);
        when(bentoBoxSettings.getGithubConnectionInterval()).thenReturn(minutes);
        return scheduler;
    }

    @Test
    void testIsEnabledWhenGithubNotPresent() {
        assertFalse(WebManager.isEnabled());
    }

    @Test
    void testCatalogIsEmptyWithoutGitHub() {
        webManager.requestCatalogGitHubData(true);

        assertTrue(webManager.getLibraryEntries().isEmpty());
    }

    @Test
    void testCatalogEntriesAreSortedBySlot() throws Exception {
        catalog(entry("second", 2), entry("first", 1));

        webManager.requestCatalogGitHubData(false);

        assertEquals(List.of("first", "second"), names());
    }

    @ParameterizedTest
    @CsvSource({"true, 1", "false, 2"})
    void testCatalogRequestClearsCache(boolean clearCache, int entries) throws Exception {
        catalog(entry("biomes", 1));
        webManager.requestCatalogGitHubData(false);

        webManager.requestCatalogGitHubData(clearCache);

        assertEquals(entries, webManager.getLibraryEntries().size());
    }

    @Test
    void testGetLibraryEntriesReturnsNew() {
        assertNotSame(webManager.getLibraryEntries(), webManager.getLibraryEntries());
    }

    @Test
    void testEntryIsDownloadedAndImported() throws Exception {
        GitHubWebAPI gitHub = catalog(entry("biomes", 1));
        webManager.requestCatalogGitHubData(true);
        when(gitHub.getRepository("BentoBoxWorld", "weblink").getContent("biomes/library/biomes.json").getContent())
            .thenReturn(Base64.getEncoder().encodeToString("data".getBytes(StandardCharsets.UTF_8)) + "\n");
        BiomesImportManager importManager = mock(BiomesImportManager.class);
        when(addon.getImportManager()).thenReturn(importManager);

        webManager.requestEntryGitHubData(user, world, webManager.getLibraryEntries().getFirst());

        verify(importManager).processDownloadedFile(user, world, "data");
    }
}
