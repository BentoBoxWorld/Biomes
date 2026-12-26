package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Stream;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.config.Settings.UpdateMode;
import world.bentobox.biomes.panels.ConversationUtils;

/**
 * Tests for {@link SettingsPanel}.
 */
class SettingsPanelTest extends AbstractAdminPanelTest {

    private static final int DEFAULT_MODE = 10;
    private static final int DEFAULT_SIZE = 11;
    private static final int COOL_DOWN = 14;
    private static final int PROTECTION_RANGE = 15;
    private static final int RESET = 16;
    private static final int UNLOCK_NOTIFY = 23;
    private static final int USE_BANK = 24;
    private static final int CHANGE_TIMEOUT = 28;
    private static final int PARALLEL_UPDATES = 29;

    private Settings settings;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        settings = new Settings();
        settings.setDefaultMode(UpdateMode.ISLAND);
        settings.setDefaultSize(50);
        settings.setCoolDown(60);
        settings.setChangeTimeout(5);
        settings.setConcurrentBiomeUpdates(2);

        when(addon.getSettings()).thenReturn(settings);
        when(addon.isBankProvided()).thenReturn(true);
    }

    private void open() {
        SettingsPanel.open(parent);
    }

    @Test
    void testOpenWithDirectParameters() {
        SettingsPanel.open(addon, panelWorld, user, "test", "test.permission");

        assertNotNull(openPanel());
        assertEquals(Material.GRASS_BLOCK, item(DEFAULT_MODE).getItem().getType());
    }

    @ParameterizedTest
    @CsvSource({"ISLAND, GRASS_BLOCK", "CHUNK, DIRT", "RANGE, GLASS"})
    void testDefaultModeShowsCurrentValue(UpdateMode mode, Material icon) {
        settings.setDefaultMode(mode);
        translation(button("default_mode.enabled"), "ON ");
        open();

        assertEquals(icon, item(DEFAULT_MODE).getItem().getType());
        assertTrue(description(DEFAULT_MODE).contains(
            "ON biomes.gui.descriptions.update-mode." + mode.name().toLowerCase()));
    }

    @ParameterizedTest
    @CsvSource({"LEFT, CHUNK", "RIGHT, RANGE"})
    void testDefaultModeClickCycles(ClickType clickType, UpdateMode expected) {
        settings.setDefaultMode(UpdateMode.ISLAND);
        open();

        assertTrue(click(DEFAULT_MODE, clickType));

        assertEquals(expected, settings.getDefaultMode());
        verify(addon).saveSettings();
    }

    static Stream<Arguments> numbers() {
        return Stream.of(
            number(DEFAULT_SIZE, "default_size", 50, 0, Settings::getDefaultSize),
            number(COOL_DOWN, "cool_down", 60, 0, Settings::getCoolDown),
            number(CHANGE_TIMEOUT, "change_timeout", 5, 0, Settings::getChangeTimeout),
            number(PARALLEL_UPDATES, "parallel_updates", 2, 1, Settings::getConcurrentBiomeUpdates));
    }

    private static Arguments number(int slot, String name, int value, int minimum, ToLongFunction<Settings> getter) {
        return Arguments.of(slot, name, value, minimum, getter);
    }

    @ParameterizedTest
    @MethodSource("numbers")
    void testNumberInput(int slot, String name, int value, int minimum, ToLongFunction<Settings> getter) {
        translation(button(name + ".value"), "Value: [number]");
        open();
        assertTrue(description(slot).contains("Value: " + value));

        try (MockedStatic<ConversationUtils> conversation = mockStatic(ConversationUtils.class)) {
            assertTrue(click(slot));

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Consumer<Number>> consumer = ArgumentCaptor.forClass(Consumer.class);
            conversation.verify(() -> ConversationUtils.createNumericInput(consumer.capture(), any(User.class),
                anyString(), eq(minimum), eq(Integer.MAX_VALUE)));

            // Cancelled: nothing changes
            consumer.getValue().accept(null);
            assertEquals(value, getter.applyAsLong(settings));
            verify(addon, never()).saveSettings();

            consumer.getValue().accept(7);
            assertEquals(7, getter.applyAsLong(settings));
            verify(addon).saveSettings();
            assertTrue(description(slot).contains("Value: 7"));
        }
    }

    @Test
    void testCoolDownZeroIsShownAsDisabled() {
        settings.setCoolDown(0);
        open();

        assertTrue(description(COOL_DOWN).contains(button("cool_down.disabled")));
    }

    static Stream<Arguments> toggles() {
        return Stream.of(
            toggle(PROTECTION_RANGE, "protection_range", Settings::isUseProtectionRange),
            toggle(RESET, "reset", Settings::isResetBiomes),
            toggle(UNLOCK_NOTIFY, "unlock_notify", Settings::isNotifyUnlockedBiomes),
            toggle(USE_BANK, "use_bank", Settings::isUseBankAccount));
    }

    private static Arguments toggle(int slot, String name, Predicate<Settings> getter) {
        return Arguments.of(slot, name, getter);
    }

    @ParameterizedTest
    @MethodSource("toggles")
    void testToggle(int slot, String name, Predicate<Settings> getter) {
        settings.setUseProtectionRange(true);
        settings.setResetBiomes(true);
        settings.setNotifyUnlockedBiomes(true);
        settings.setUseBankAccount(true);
        open();
        assertTrue(item(slot).isGlow());
        assertTrue(description(slot).contains(button(name + ".enabled")));

        assertTrue(click(slot));

        assertFalse(getter.test(settings));
        verify(addon).saveSettings();
        assertFalse(item(slot).isGlow());
        assertTrue(description(slot).contains(button(name + ".disabled")));
    }

    @ParameterizedTest
    @CsvSource({"true, DIAMOND", "false, BARRIER"})
    void testUseBankShowsIfBankIsMissing(boolean provided, Material icon) {
        when(addon.isBankProvided()).thenReturn(provided);
        open();

        assertEquals(icon, item(USE_BANK).getItem().getType());
        assertEquals(!provided, description(USE_BANK).contains(button("use_bank.missing")));
    }
}
