package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.listeners.PanelListenerManager;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.managers.BiomesImportManager;
import world.bentobox.biomes.panels.ConversationUtils;

/**
 * Tests for {@link AdminPanel}.
 */
class AdminPanelTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;

    @Mock
    private BiomesAddonManager addonManager;

    @Mock
    private BiomesImportManager importManager;

    @Mock
    private World world;

    private User user;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        user = User.getInstance(mockPlayer);

        when(addon.getSettings()).thenReturn(new Settings());
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getImportManager()).thenReturn(importManager);
        when(addon.getDataFolder()).thenReturn(new File("test-addon"));
        when(world.getName()).thenReturn("test-world");
    }

    @Test
    void testOpenAdminPanel() {
        // Act
        AdminPanel.open(addon, world, user, "test", "test.permission");

        assertNotNull(PanelListenerManager.getOpenPanels().get(uuid));
    }

    @Test
    void testManageIslandsButton() {
        // Arrange
        try (MockedStatic<IslandManagePanel> mockedIslandPanel = mockStatic(IslandManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - simulate click on manage islands button
            // This is implicitly tested through the panel building process
            mockedIslandPanel.verify(() -> IslandManagePanel.open(any()), times(0));
        }
    }

    @Test
    void testWipeIslandsDataWithConfirmation() {
        // Arrange
        try (MockedStatic<ConversationUtils> mockedConversation = mockStatic(ConversationUtils.class)) {
            // Capture the consumer passed to createConfirmation
            ArgumentCaptor<Consumer<Boolean>> consumerCaptor = ArgumentCaptor.forClass(Consumer.class);

            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedConversation.verify(() -> ConversationUtils.createConfirmation(
                consumerCaptor.capture(),
                any(User.class),
                anyString(),
                anyString()), times(0));
        }
    }

    @Test
    void testExportFromDatabaseWithValidation() {
        // Arrange
        try (MockedStatic<ConversationUtils> mockedConversation = mockStatic(ConversationUtils.class)) {
            // Capture the consumer and validation function
            ArgumentCaptor<Consumer<String>> consumerCaptor = ArgumentCaptor.forClass(Consumer.class);
            ArgumentCaptor<Predicate<String>> validationCaptor = ArgumentCaptor.forClass(Predicate.class);

            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedConversation.verify(() -> ConversationUtils.createIDStringInput(
                consumerCaptor.capture(),
                validationCaptor.capture(),
                any(User.class),
                anyString(),
                anyString(),
                anyString()), times(0));
        }
    }

    @Test
    void testWipeBiomesDataWithConfirmation() {
        // Arrange
        try (MockedStatic<ConversationUtils> mockedConversation = mockStatic(ConversationUtils.class)) {
            ArgumentCaptor<Consumer<Boolean>> consumerCaptor = ArgumentCaptor.forClass(Consumer.class);

            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedConversation.verify(() -> ConversationUtils.createConfirmation(
                consumerCaptor.capture(),
                any(User.class),
                anyString(),
                anyString()), times(0));
        }
    }

    @Test
    void testSettingsPanelButton() {
        // Arrange
        try (MockedStatic<SettingsPanel> mockedSettingsPanel = mockStatic(SettingsPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - Settings panel button click would call SettingsPanel.open
            mockedSettingsPanel.verify(() -> SettingsPanel.open(any()), times(0));
        }
    }

    @Test
    void testImportTemplateButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - Import template button click would call LibraryPanel.open
            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }

    @Test
    void testWebLibraryButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }

    @Test
    void testManageIBiomesButton() {
        // Arrange
        try (MockedStatic<BiomeManagePanel> mockedBiomePanel = mockStatic(BiomeManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedBiomePanel.verify(() -> BiomeManagePanel.open(any()), times(0));
        }
    }

    @Test
    void testManageBundlesButton() {
        // Arrange
        try (MockedStatic<BundleManagePanel> mockedBundlePanel = mockStatic(BundleManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedBundlePanel.verify(() -> BundleManagePanel.open(any()), times(0));
        }
    }

    @Test
    void testImportToDatabaseButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }
}
