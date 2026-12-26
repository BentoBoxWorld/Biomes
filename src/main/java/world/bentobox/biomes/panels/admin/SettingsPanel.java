///
// Created by BONNe
// Copyright - 2022
///

package world.bentobox.biomes.panels.admin;


import java.util.ArrayList;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

import lv.id.bonne.panelutils.PanelUtils;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.builders.PanelBuilder;
import world.bentobox.bentobox.api.panels.builders.PanelItemBuilder;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.panels.CommonPanel;
import world.bentobox.biomes.utils.Constants;
import world.bentobox.biomes.utils.Utils;


/**
 * This class manages Addon Settings Editing Panel.
 */
public class SettingsPanel extends CommonPanel
{
    /**
     * Instantiates a new Edit settings panel.
     *
     * @param parentPanel the parent panel
     */
    private SettingsPanel(CommonPanel parentPanel)
    {
        super(parentPanel);
        this.settings = this.addon.getSettings();
    }


    /**
     * Instantiates a new Edit settings panel.
     *
     * @param addon the addon
     * @param world the world
     * @param user the user
     * @param topLabel the top label
     * @param permissionPrefix the permission prefix
     */
    private SettingsPanel(BiomesAddon addon,
        World world,
        User user,
        String topLabel,
        String permissionPrefix)
    {
        super(addon, user, world, topLabel, permissionPrefix);
        this.settings = this.addon.getSettings();
    }


    /**
     * This method builds all necessary elements in GUI panel.
     */
    @Override
    public void build()
    {
        PanelBuilder panelBuilder = new PanelBuilder().
            user(this.user).
            name(this.user.getTranslation(Constants.TITLE + "settings"));

        PanelUtils.fillBorder(panelBuilder, Material.PURPLE_STAINED_GLASS_PANE);

        panelBuilder.item(10, this.createButton(Action.DEFAULT_MODE));
        panelBuilder.item(11, this.createButton(Action.DEFAULT_SIZE));

        panelBuilder.item(28, this.createButton(Action.CHANGE_TIMEOUT));
        panelBuilder.item(29, this.createButton(Action.PARALLEL_UPDATES));

        panelBuilder.item(14, this.createButton(Action.COOL_DOWN));
        panelBuilder.item(15, this.createButton(Action.PROTECTION_RANGE));
        panelBuilder.item(16, this.createButton(Action.RESET));

        panelBuilder.item(23, this.createButton(Action.UNLOCK_NOTIFY));
        panelBuilder.item(24, this.createButton(Action.USE_BANK));

        panelBuilder.item(44, this.returnButton);

        panelBuilder.build();
    }


    /**
     * This method returns button for settings panel of given type.
     *
     * @param button Type of button.
     * @return new panel button with requested type.
     */
    private PanelItem createButton(Action button)
    {
        final String reference = Constants.BUTTON + button.name().toLowerCase() + ".";
        String name = this.user.getTranslation(reference + "name");
        List<String> description = new ArrayList<>();
        description.add(this.user.getTranslation(reference + "description"));

        PanelItemBuilder itemBuilder = new PanelItemBuilder().
            name(name).
            icon(Material.PAPER).
            clickHandler((panel, user1, clickType, slot) -> true);

        switch (button)
        {
            case DEFAULT_MODE -> this.fillDefaultMode(itemBuilder, reference, description);
            case DEFAULT_SIZE -> this.fillDefaultSize(itemBuilder, reference, description);
            case COOL_DOWN -> this.fillCoolDown(itemBuilder, reference, description);
            case PROTECTION_RANGE -> this.fillProtectionRange(itemBuilder, reference, description);
            case RESET -> this.fillReset(itemBuilder, reference, description);
            case UNLOCK_NOTIFY -> this.fillUnlockNotify(itemBuilder, reference, description);
            case CHANGE_TIMEOUT -> this.fillChangeTimeout(itemBuilder, reference, description);
            case PARALLEL_UPDATES -> this.fillParallelUpdates(itemBuilder, reference, description);
            case USE_BANK -> this.fillUseBank(itemBuilder, reference, description);
            default -> {
                // Nothing to add.
            }
        }

        return itemBuilder.description(description).build();
    }


    /**
     * Fills the default mode button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillDefaultMode(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.settings.getDefaultMode().equals(Settings.UpdateMode.ISLAND) ? ENABLED : DISABLED)) +
            this.user.getTranslation(Constants.DESCRIPTIONS + "update-mode.island"));
        description.add(this.user.getTranslation(reference +
            (this.settings.getDefaultMode().equals(Settings.UpdateMode.CHUNK) ? ENABLED : DISABLED)) +
            this.user.getTranslation(Constants.DESCRIPTIONS + "update-mode.chunk"));
        description.add(this.user.getTranslation(reference +
            (this.settings.getDefaultMode().equals(Settings.UpdateMode.RANGE) ? ENABLED : DISABLED)) +
            this.user.getTranslation(Constants.DESCRIPTIONS + "update-mode.range"));

        if (this.settings.getDefaultMode().equals(Settings.UpdateMode.ISLAND))
        {
            itemBuilder.icon(new ItemStack(Material.GRASS_BLOCK)).amount(1);
        }
        else if (this.settings.getDefaultMode().equals(Settings.UpdateMode.CHUNK))
        {
            itemBuilder.icon(new ItemStack(Material.DIRT)).amount(1);
        }
        else
        {
            itemBuilder.icon(new ItemStack(Material.GLASS)).amount(1);
        }

        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            if (clickType.isRightClick())
            {
                this.settings.setDefaultMode(Utils.getPreviousValue(Settings.UpdateMode.values(),
                    this.settings.getDefaultMode()));
            }
            else
            {
                this.settings.setDefaultMode(Utils.getNextValue(Settings.UpdateMode.values(),
                    this.settings.getDefaultMode()));
            }

            // Rebuild just this icon
            panel.getInventory().setItem(slot, this.createButton(Action.DEFAULT_MODE).getItem());
            this.addon.saveSettings();
            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + "left-click-to-cycle"));
        description.add(this.user.getTranslation(Constants.TIPS + "right-click-to-cycle"));
    }


    /**
     * Fills the default size button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillDefaultSize(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, String.valueOf(this.settings.getDefaultSize())));

        itemBuilder.icon(new ItemStack(Material.PISTON, Math.max(1, this.settings.getDefaultSize()))).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.settings.setDefaultSize(number.intValue());
                this.addon.saveSettings();
            }, 0, Integer.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the cool down button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillCoolDown(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        if (this.settings.getCoolDown() > 0)
        {
            description.add(this.user.getTranslation(reference + VALUE,
                Constants.PARAMETER_NUMBER, String.valueOf(this.settings.getCoolDown())));
        }
        else
        {
            description.add(this.user.getTranslation(reference + DISABLED));
        }

        itemBuilder.icon(new ItemStack(Material.DAYLIGHT_DETECTOR, Math.max(1, this.settings.getCoolDown()))).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.settings.setCoolDown(number.intValue());
                this.addon.saveSettings();
            }, 0, Integer.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the protection range button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillProtectionRange(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.settings.isUseProtectionRange() ? ENABLED : DISABLED)));

        itemBuilder.icon(new ItemStack(Material.FILLED_MAP)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            this.settings.setUseProtectionRange(!this.settings.isUseProtectionRange());
            this.addon.saveSettings();
            this.build();
            return true;
        });
        itemBuilder.glow(this.settings.isUseProtectionRange());

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_TOGGLE));
    }


    /**
     * Fills the reset button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillReset(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.settings.isResetBiomes() ? ENABLED : DISABLED)));

        itemBuilder.icon(new ItemStack(Material.DROPPER)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            this.settings.setResetBiomes(!this.settings.isResetBiomes());
            this.addon.saveSettings();
            this.build();
            return true;
        });
        itemBuilder.glow(this.settings.isResetBiomes());

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_TOGGLE));
    }


    /**
     * Fills the unlock notify button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUnlockNotify(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.settings.isNotifyUnlockedBiomes() ? ENABLED : DISABLED)));

        itemBuilder.icon(new ItemStack(Material.PAPER)).amount(1);

        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.settings.setNotifyUnlockedBiomes(!this.settings.isNotifyUnlockedBiomes());
            this.addon.saveSettings();
            // Update Action.UNLOCK_NOTIFY in panel
            this.build();

            return true;
        });

        itemBuilder.glow(this.settings.isNotifyUnlockedBiomes());

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_TOGGLE));
    }


    /**
     * Fills the change timeout button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillChangeTimeout(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, String.valueOf(this.settings.getChangeTimeout())));

        itemBuilder.icon(new ItemStack(Material.REDSTONE_LAMP, (int) Math.max(1, this.settings.getChangeTimeout()))).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.settings.setChangeTimeout(number.intValue());
                this.addon.saveSettings();
            }, 0, Integer.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the parallel updates button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillParallelUpdates(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, String.valueOf(this.settings.getConcurrentBiomeUpdates())));

        itemBuilder.icon(new ItemStack(Material.SUGAR_CANE, Math.max(1, this.settings.getConcurrentBiomeUpdates()))).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.settings.setConcurrentBiomeUpdates(number.intValue());
                this.addon.saveSettings();
            }, 1, Integer.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the use bank button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUseBank(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.settings.isUseBankAccount() ? ENABLED : DISABLED)));

        if (this.addon.isBankProvided())
        {
            itemBuilder.icon(new ItemStack(Material.DIAMOND)).amount(1);
        }
        else
        {
            itemBuilder.icon(new ItemStack(Material.BARRIER)).amount(1);
            description.add(this.user.getTranslation(reference + "missing"));
        }

        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.settings.setUseBankAccount(!this.settings.isUseBankAccount());
            this.addon.saveSettings();
            // Update Action.USE_BANK in panel
            this.build();

            return true;
        });

        itemBuilder.glow(this.settings.isUseBankAccount());

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_TOGGLE));
    }


    /**
     * This method opens new Edit Settings Panel based on parameters from ParentPanel.
     *
     * @param parentPanel the parent panel
     */
    public static void open(CommonPanel parentPanel)
    {
        new SettingsPanel(parentPanel).build();
    }


    /**
     * This method opens new Edit Settings Panel based on given parameters.
     *
     * @param addon the addon
     * @param world the world
     * @param user the user
     * @param topLabel the top label
     * @param permissionPrefix the permission prefix
     */
    public static void open(BiomesAddon addon,
        World world,
        User user,
        String topLabel,
        String permissionPrefix)
    {
        new SettingsPanel(addon, world, user, topLabel, permissionPrefix).build();
    }


    // ---------------------------------------------------------------------
    // Section: Variables
    // ---------------------------------------------------------------------


    /**
     * The enum Action.
     */
    private enum Action
    {
        /**
         * Default mode action.
         */
        DEFAULT_MODE,
        /**
         * Default size action.
         */
        DEFAULT_SIZE,
        /**
         * Cool down action.
         */
        COOL_DOWN,
        /**
         * Protection range action.
         */
        PROTECTION_RANGE,
        /**
         * Reset action.
         */
        RESET,
        /**
         * Notify Biome Unlock
         */
        UNLOCK_NOTIFY,
        /**
         * Change timeout action.
         */
        CHANGE_TIMEOUT,
        /**
         * Parallel biome updates action.
         */
        PARALLEL_UPDATES,
        /**
         * Use bank action.
         */
        USE_BANK
    }


    /**
     * The Settings object that stores all values.
     */
    private final Settings settings;
}
