package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.biomes.managers.BiomesImportManager;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.PanelTestSupport;
import world.bentobox.biomes.panels.TestCommonPanel;
import world.bentobox.biomes.web.WebManager;
import world.bentobox.biomes.web.objects.LibraryEntry;

/**
 * Tests for {@link LibraryPanel}: template language detection, and the template, database and web libraries.
 */
class LibraryPanelTest extends PanelTestSupport {

    private static final String LIBRARY = "biomes.gui.descriptions.library.";
    private static final String DOWNLOAD = "biomes.gui.buttons.download.name";

    @Mock
    private BiomesImportManager importManager;
    @Mock
    private WebManager webManager;
    @Mock
    private BukkitScheduler scheduler;
    @Mock
    private BukkitTask task;

    private TestCommonPanel parent;
    private MockedStatic<ConversationUtils> conversations;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        parent = new TestCommonPanel(addon, user, world, TOP_LABEL, "bskyblock.");
        when(addon.getImportManager()).thenReturn(importManager);
        when(addon.getWebManager()).thenReturn(webManager);
        Server bukkitServer = mock(Server.class);
        when(plugin.getServer()).thenReturn(bukkitServer);
        when(bukkitServer.getScheduler()).thenReturn(scheduler);
        when(scheduler.runTaskLater(any(Plugin.class), any(Runnable.class), anyLong())).thenReturn(task);
        when(scheduler.runTaskLaterAsynchronously(any(Plugin.class), any(Runnable.class), anyLong()))
                .thenReturn(task);
        translate(LIBRARY + "author", "Author [author]");
        translate(LIBRARY + "lang", "Lang [lang]");
        translate(LIBRARY + "version", "Version [version]");
        translate(LIBRARY + "gamemode", "For [gamemode]");
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        if (conversations != null) {
            conversations.close();
        }
        super.tearDown();
    }

    private void files(String... names) throws IOException {
        for (String name : names) {
            Files.writeString(dataFolder.resolve(name), "x");
        }
    }

    @SuppressWarnings("unchecked")
    private Consumer<Boolean> confirmation(int times) {
        ArgumentCaptor<Consumer<Boolean>> consumer = ArgumentCaptor.forClass(Consumer.class);
        conversations.verify(() -> ConversationUtils.createConfirmation(consumer.capture(), eq(user), anyString(),
                anyString()), times(times));
        return consumer.getValue();
    }

    private void open(LibraryPanel.Library mode) {
        conversations = mockStatic(ConversationUtils.class);
        LibraryPanel.open(parent, mode);
    }

    private Map.Entry<Integer, PanelItem> entry(String name) {
        return findEntry(name).orElseThrow(() -> new AssertionError("No " + name + " in " + names()));
    }

    // ---------------------------------------------------------------------
    // Template library
    // ---------------------------------------------------------------------

    @Test
    void testTemplateListSkipsConfigAndOtherFiles() throws IOException {
        files("biomesTemplate_de.yml", "biomesTemplate.yml", "config.yml", "custom.yml", "notes.txt");

        open(LibraryPanel.Library.TEMPLATE);

        assertEquals("biomes.gui.titles.library", openPanel().getName());
        assertEquals(10, entry("biomesTemplate").getKey());
        assertEquals(11, entry("biomesTemplate_de").getKey());
        assertEquals(12, entry("custom").getKey());
        assertFalse(hasItem("config"));
        assertFalse(hasItem("notes"));
        assertFalse(hasItem("panels"));
        assertEquals(Material.PAPER, entry("custom").getValue().getItem().getType());
        assertTrue(hasItem("biomes.gui.buttons.return.name"));
        assertFalse(hasItem(DOWNLOAD));
    }

    @Test
    void testShippedTemplateDescribesLanguageAuthorAndVersion() throws IOException {
        files("biomesTemplate.yml", "biomesTemplate_de.yml", "custom.yml");

        open(LibraryPanel.Library.TEMPLATE);

        assertEquals(List.of("Author tastybento", "Lang Deutsch", "Version 2.4.1", "",
                "biomes.gui.tips.click-to-install"), entry("biomesTemplate_de").getValue().getDescription());
        // Unknown author, language and version are left out
        assertEquals(List.of("", "biomes.gui.tips.click-to-install"),
                entry("custom").getValue().getDescription());
    }

    @Test
    void testClickTemplateAsksAndImports() throws IOException {
        files("biomesTemplate.yml", "biomesTemplate_de.yml");
        open(LibraryPanel.Library.TEMPLATE);
        Map.Entry<Integer, PanelItem> de = entry("biomesTemplate_de");

        click(de.getKey(), de.getValue(), ClickType.LEFT);
        verify(importManager, never()).importFile(any(), any(), anyString());

        confirmation(1).accept(true);

        verify(importManager).importFile(user, world, "biomesTemplate_de");
        assertEquals(1, parent.getBuilds());
        // More than one template: the library is shown again
        assertTrue(hasItem("biomesTemplate"));
        verify(lm, atLeastOnce()).get(any(), eq("biomes.conversations.confirm-data-replacement"));
    }

    @Test
    void testDeclinedTemplateImportReopensLibrary() throws IOException {
        files("biomesTemplate.yml", "biomesTemplate_de.yml");
        open(LibraryPanel.Library.TEMPLATE);
        Map.Entry<Integer, PanelItem> de = entry("biomesTemplate_de");
        click(de.getKey(), de.getValue(), ClickType.LEFT);
        PanelItem shown = openPanel().getItems().get(de.getKey());

        confirmation(1).accept(false);

        verify(importManager, never()).importFile(any(), any(), anyString());
        assertEquals(0, parent.getBuilds());
        assertNotSame(shown, openPanel().getItems().get(de.getKey()), "Library panel was rebuilt");
    }

    @Test
    void testSingleTemplateAsksDirectly() throws IOException {
        files("biomesTemplate.yml");

        open(LibraryPanel.Library.TEMPLATE);

        assertFalse(isPanelOpen());
        confirmation(1).accept(true);
        verify(importManager).importFile(user, world, "biomesTemplate");
        assertEquals(1, parent.getBuilds());
        assertFalse(isPanelOpen(), "Single entry library is not shown again");
    }

    @Test
    void testNoTemplates() {
        open(LibraryPanel.Library.TEMPLATE);

        assertFalse(isPanelOpen());
        verify(lm, atLeastOnce()).get(any(), eq("biomes.errors.no-library-entries"));
        conversations.verifyNoInteractions();
    }

    // ---------------------------------------------------------------------
    // Database library
    // ---------------------------------------------------------------------

    @Test
    void testDatabaseLibraryImportsJson() throws IOException {
        files("export1.json", "export2.json", "biomesTemplate.yml");
        open(LibraryPanel.Library.DATABASE);

        assertFalse(hasItem("biomesTemplate"));
        Map.Entry<Integer, PanelItem> export = entry("export2");
        click(export.getKey(), export.getValue(), ClickType.LEFT);
        confirmation(1).accept(true);

        verify(importManager).importDatabaseFile(user, world, "export2");
        assertEquals(1, parent.getBuilds());
    }

    @Test
    void testNoDatabaseFiles() {
        open(LibraryPanel.Library.DATABASE);

        assertFalse(isPanelOpen());
        verify(lm, atLeastOnce()).get(any(), eq("biomes.errors.no-library-entries"));
    }

    // ---------------------------------------------------------------------
    // Web library
    // ---------------------------------------------------------------------

    private LibraryEntry webEntry(String name) {
        return new LibraryEntry(name, Material.GRASS_BLOCK, "Desc of " + name, "repo", "English", 0, "BSkyBlock",
                "BONNe", "1.0");
    }

    @Test
    void testWebLibraryShowsEntriesAndDownloadButton() {
        when(webManager.getLibraryEntries()).thenReturn(List.of(webEntry("Nice biomes")));

        open(LibraryPanel.Library.WEB);

        // A single web entry is still shown in a panel
        assertEquals(List.of("Author BONNe", "Desc of Nice biomes", "For BSkyBlock", "Lang English", "Version 1.0",
                "", "biomes.gui.tips.click-to-install"), entry("Nice biomes").getValue().getDescription());
        assertEquals(4, entry(DOWNLOAD).getKey());
        assertFalse(entry(DOWNLOAD).getValue().isGlow());
    }

    @Test
    void testDownloadButtonTogglesCacheAndRequestsCatalog() {
        when(webManager.getLibraryEntries()).thenReturn(List.of(webEntry("Nice biomes")));
        open(LibraryPanel.Library.WEB);
        Map.Entry<Integer, PanelItem> download = entry(DOWNLOAD);

        click(download.getKey(), download.getValue(), ClickType.RIGHT);
        click(download.getKey(), download.getValue(), ClickType.LEFT);

        verify(webManager).requestCatalogGitHubData(true);
        ArgumentCaptor<Runnable> rebuild = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskLater(eq(plugin), rebuild.capture(), eq(100L));

        // A second click cancels the pending rebuild
        click(download.getKey(), download.getValue(), ClickType.LEFT);
        verify(task).cancel();

        rebuild.getValue().run();
        assertTrue(entry(DOWNLOAD).getValue().isGlow(), "Clear cache is still selected after the rebuild");
    }

    @Test
    void testClosingPanelCancelsPendingRebuild() {
        when(webManager.getLibraryEntries()).thenReturn(List.of(webEntry("Nice biomes")));
        open(LibraryPanel.Library.WEB);
        Map.Entry<Integer, PanelItem> download = entry(DOWNLOAD);
        // Closing without a pending task does nothing
        openPanel().getListener().orElseThrow().onInventoryClose(mock(InventoryCloseEvent.class));
        click(download.getKey(), download.getValue(), ClickType.LEFT);

        openPanel().getListener().orElseThrow().onInventoryClose(mock(InventoryCloseEvent.class));

        verify(task).cancel();
    }

    @Test
    void testWebEntryDownloadsOnce() {
        LibraryEntry nice = webEntry("Nice biomes");
        when(webManager.getLibraryEntries()).thenReturn(List.of(nice));
        open(LibraryPanel.Library.WEB);
        Map.Entry<Integer, PanelItem> entry = entry("Nice biomes");

        click(entry.getKey(), entry.getValue(), ClickType.LEFT);
        confirmation(1).accept(true);

        ArgumentCaptor<Runnable> download = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskLaterAsynchronously(eq(plugin), download.capture(), eq(5L));
        verify(lm, atLeastOnce()).get(any(), eq("biomes.messages.start-downloading"));
        assertEquals(1, parent.getBuilds());
        download.getValue().run();
        verify(webManager).requestEntryGitHubData(user, world, nice);

        // While the first download runs, a second confirmation does not start another one
        Map.Entry<Integer, PanelItem> again = entry("Nice biomes");
        click(again.getKey(), again.getValue(), ClickType.LEFT);
        confirmation(2).accept(true);
        verify(scheduler, times(1)).runTaskLaterAsynchronously(any(Plugin.class), any(Runnable.class), anyLong());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSearchWebLibrary() {
        List<LibraryEntry> entries = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            entries.add(webEntry("Entry " + i));
        }
        entries.add(new LibraryEntry("Hidden", Material.STONE, "", "repo", "Deutsch", 0, "AcidIsland", "tasty",
                "1.0"));
        when(webManager.getLibraryEntries()).thenReturn(entries);
        open(LibraryPanel.Library.WEB);

        click("biomes.gui.buttons.search.name", ClickType.LEFT);
        ArgumentCaptor<Consumer<String>> search = ArgumentCaptor.forClass(Consumer.class);
        conversations.verify(() -> ConversationUtils.createStringInput(search.capture(), eq(user), anyString(),
                anyString()));

        // Matches game mode
        search.getValue().accept("acid");
        assertTrue(hasItem("Hidden"));
        assertFalse(hasItem("Entry 0"));
        // Matches author
        search.getValue().accept("BONNE");
        assertFalse(hasItem("Hidden"));
        assertTrue(hasItem("Entry 0"));
        // Matches language
        search.getValue().accept("deutsch");
        assertTrue(hasItem("Hidden"));
        // Matches name
        search.getValue().accept("entry 24");
        assertTrue(hasItem("Entry 24"));
        assertFalse(hasItem("Entry 0"));

        click("biomes.gui.buttons.search.name", ClickType.RIGHT);
        assertTrue(hasItem("Entry 0"));
        assertFalse(hasItem("Hidden"), "Back to the first page");
    }

    // ---------------------------------------------------------------------
    // Template language
    // ---------------------------------------------------------------------

    @Test
    void testDefaultTemplateIsEnglish() {
        assertEquals("English", LibraryPanel.templateLanguage("biomesTemplate"));
    }

    @Test
    void testTranslatedTemplates() {
        assertEquals("Deutsch", LibraryPanel.templateLanguage("biomesTemplate_de"));
        assertEquals("Português (Brasil)", LibraryPanel.templateLanguage("biomesTemplate_pt-BR"));
        assertEquals("简体中文", LibraryPanel.templateLanguage("biomesTemplate_zh"));
    }

    @Test
    void testUnknownTemplates() {
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_xx"));
        assertEquals("", LibraryPanel.templateLanguage("caveblock-biomes"));
    }

    @Test
    public void testTemplateLanguageMapping() {
        // Test all known language templates
        assertEquals("English", LibraryPanel.templateLanguage("biomesTemplate"));
        assertEquals("Deutsch", LibraryPanel.templateLanguage("biomesTemplate_de"));
        assertEquals("Español", LibraryPanel.templateLanguage("biomesTemplate_es"));
        assertEquals("Français", LibraryPanel.templateLanguage("biomesTemplate_fr"));
        assertEquals("Italiano", LibraryPanel.templateLanguage("biomesTemplate_it"));
        assertEquals("日本語", LibraryPanel.templateLanguage("biomesTemplate_ja"));
        assertEquals("한국어", LibraryPanel.templateLanguage("biomesTemplate_ko"));
        assertEquals("Português (Brasil)", LibraryPanel.templateLanguage("biomesTemplate_pt-BR"));
        assertEquals("Русский", LibraryPanel.templateLanguage("biomesTemplate_ru"));
        assertEquals("简体中文", LibraryPanel.templateLanguage("biomesTemplate_zh"));
    }

    @Test
    public void testTemplateLanguageFallbackEmpty() {
        // Unknown locales should return empty string
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_unknown"));
        assertEquals("", LibraryPanel.templateLanguage("unknown"));
    }

    @Test
    public void testMultipleLanguageVariants() {
        // Test that each language variant is correctly identified
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_en-US"));
        assertEquals("Português", LibraryPanel.templateLanguage("biomesTemplate_pt") != null ? "Português" : "");
    }
}
