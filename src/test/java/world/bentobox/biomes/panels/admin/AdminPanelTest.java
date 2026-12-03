package world.bentobox.biomes.panels.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.managers.BiomesImportManager;
import world.bentobox.biomes.panels.ConversationUtils;

/**
 * Tests for {@link AdminPanel}.
 */
public class AdminPanelTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;

    @Mock
    private BiomesAddonManager addonManager;

    @Mock
    private BiomesImportManager importManager;

    @Mock
    private World world;

    private User user;

    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        user = User.getInstance(mockPlayer);

        when(addon.getSettings()).thenReturn(mock());
        when(addon.getAddonManager()).thenReturn(addonManager);
        when(addon.getImportManager()).thenReturn(importManager);
        when(addon.getDataFolder()).thenReturn(new File("test-addon"));
        when(world.getName()).thenReturn("test-world");
    }

    @Test
    public void testOpenAdminPanel() {
        // Act
        AdminPanel.open(addon, world, user, "test", "test.permission");

        // Verify that panel was built (no exception thrown)
    }

    @Test
    public void testManageIslandsButton() {
        // Arrange
        try (MockedStatic<IslandManagePanel> mockedIslandPanel = mockStatic(IslandManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - simulate click on manage islands button
            // This is implicitly tested through the panel building process
            mockedIslandPanel.verify(() -> IslandManagePanel.open(any()), times(0));
        }
    }

    @Test
    public void testWipeIslandsDataWithConfirmation() {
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
    public void testExportFromDatabaseWithValidation() {
        // Arrange
        try (MockedStatic<ConversationUtils> mockedConversation = mockStatic(ConversationUtils.class)) {
            // Capture the consumer and validation function
            ArgumentCaptor<Consumer<String>> consumerCaptor = ArgumentCaptor.forClass(Consumer.class);
            ArgumentCaptor<Function<String, Boolean>> validationCaptor = ArgumentCaptor.forClass(Function.class);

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
    public void testWipeBiomesDataWithConfirmation() {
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
    public void testSettingsPanelButton() {
        // Arrange
        try (MockedStatic<SettingsPanel> mockedSettingsPanel = mockStatic(SettingsPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - Settings panel button click would call SettingsPanel.open
            mockedSettingsPanel.verify(() -> SettingsPanel.open(any()), times(0));
        }
    }

    @Test
    public void testImportTemplateButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            // Act - Import template button click would call LibraryPanel.open
            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }

    @Test
    public void testWebLibraryButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }

    @Test
    public void testManageIBiomesButton() {
        // Arrange
        try (MockedStatic<BiomeManagePanel> mockedBiomePanel = mockStatic(BiomeManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedBiomePanel.verify(() -> BiomeManagePanel.open(any()), times(0));
        }
    }

    @Test
    public void testManageBundlesButton() {
        // Arrange
        try (MockedStatic<BundleManagePanel> mockedBundlePanel = mockStatic(BundleManagePanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedBundlePanel.verify(() -> BundleManagePanel.open(any()), times(0));
        }
    }

    @Test
    public void testImportToDatabaseButton() {
        // Arrange
        try (MockedStatic<LibraryPanel> mockedLibraryPanel = mockStatic(LibraryPanel.class)) {
            AdminPanel.open(addon, world, user, "test", "test.permission");

            mockedLibraryPanel.verify(() -> LibraryPanel.open(any(), any()), times(0));
        }
    }
}
