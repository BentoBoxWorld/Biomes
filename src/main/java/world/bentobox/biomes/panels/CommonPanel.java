///
// Created by BONNe
// Copyright - 2022
///


package world.bentobox.biomes.panels;


import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.eclipse.jdt.annotation.NonNull;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import world.bentobox.bentobox.api.commands.CompositeCommand;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.TemplatedPanel;
import world.bentobox.bentobox.api.panels.builders.PanelItemBuilder;
import world.bentobox.bentobox.api.panels.reader.ItemTemplateRecord;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Pair;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.database.objects.BiomesBundleObject;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.utils.Constants;
import world.bentobox.biomes.utils.Utils;


/**
 * This class contains common methods for all panels.
 */
public abstract class CommonPanel
{
    /**
     * Instantiates a new Common panel.
     *
     * @param addon the addon
     * @param user the user
     * @param world the world
     * @param topLabel the top label
     * @param permissionPrefix the permission prefix
     */
    protected CommonPanel(BiomesAddon addon, User user, World world, String topLabel, String permissionPrefix)
    {
        this.addon = addon;
        this.world = world;
        this.manager = addon.getAddonManager();
        this.user = user;

        this.topLabel = topLabel;
        this.permissionPrefix = permissionPrefix;

        this.parentPanel = null;

        this.returnButton = new PanelItemBuilder().
            name(this.user.getTranslation(Constants.BUTTON + "quit.name")).
            description(this.user.getTranslationOrNothing(Constants.BUTTON + "quit.description")).
            description("").
            description(this.user.getTranslationOrNothing(Constants.TIPS + "click-to-quit")).
            icon(Material.OAK_DOOR).
            clickHandler((panel, user1, clickType, i) ->
            {
                this.user.closeInventory();
                return true;
            }).build();
    }


    /**
     * This is default constructor for all classes that extends CommonPanel.
     *
     * @param parentPanel Parent panel of current panel.
     */
    protected CommonPanel(@NotNull CommonPanel parentPanel)
    {
        this.addon = parentPanel.addon;
        this.manager = parentPanel.manager;
        this.user = parentPanel.user;
        this.world = parentPanel.world;

        this.topLabel = parentPanel.topLabel;
        this.permissionPrefix = parentPanel.permissionPrefix;

        this.parentPanel = parentPanel;

        this.returnButton = new PanelItemBuilder().
            name(this.user.getTranslation(Constants.BUTTON + "return.name")).
            description(this.user.getTranslationOrNothing(Constants.BUTTON + "return.description")).
            description("").
            description(this.user.getTranslationOrNothing(Constants.TIPS + "click-to-return")).
            icon(Material.OAK_DOOR).
            clickHandler((panel, user1, clickType, i) ->
            {
                this.parentPanel.build();
                return true;
            }).build();
    }


    /**
     * This method allows building panel.
     */
    protected abstract void build();


// ---------------------------------------------------------------------
// Section: Biome Description generator
// ---------------------------------------------------------------------


    /**
     * This method generates biomesObject description.
     *
     * @param biome Biomes Object.
     * @param target User who is targeted with biomes object.
     * @return String that contains info about biomes object.
     */
    protected String generateBiomesDescription(BiomesObject biome, @Nullable User target)
    {
        final String reference = Constants.DESCRIPTIONS + "biome.";

        // Get description from custom translations
        String description = Utils.getCustomTranslation(this.addon, this.user,
            "biomes.custom-biome." + biome.getUniqueId() + ".description");

        if (description.isEmpty())
        {
            // Get data from object in single string.
            description = Util.translateColorCodes(String.join("\n", biome.getDescription()));
        }

        String originalBiome = this.user.getTranslationOrNothing(reference + "original",
            "[biome]", Utils.prettifyObject(biome.getBiome(), this.user));

        String unlockDescription = this.generateBiomesUnlockDescription(biome, target);

        String changeDescription;

        if (unlockDescription.isEmpty())
        {
            changeDescription = this.generateBiomesChangeDescription(biome, target);
        }
        else
        {
            changeDescription = "";
        }

        String returnString = this.user.getTranslationOrNothing(reference + "lore",
            "[description]", description,
            "[biome]", originalBiome,
            "[change]", changeDescription,
            "[unlock]", unlockDescription);

        // Remove empty lines and returns as a list.
        return returnString.
            replaceAll("(?m)^[ \\t]*\\r?\\n", "").
            replaceAll("(?<!\\\\)\\|", "\n").
            replace("\\|", "|");
    }


    /**
     * This method generates biomesObject unlock description.
     *
     * @param biome Biomes object.
     * @param target User who is targeted with biomes object.
     * @return String that contains unlock message.
     */
    private String generateBiomesUnlockDescription(BiomesObject biome, @Nullable User target)
    {
        final String reference = UNLOCK_SECTION;

        boolean unlocked = false;
        boolean purchased = false;

        if (target != null)
        {
            BiomesIslandDataObject islandData = this.addon.getAddonManager().getIslandData(this.world, target);

            if (islandData != null)
            {
                unlocked = islandData.isUnlocked(biome);
                purchased = this.addon.getAddonManager().isPurchased(islandData, biome);

                if (unlocked && purchased)
                {
                    // Do not generate message for unlocked biomes.
                    return "";
                }
            }
        }

        String items = purchased ? "" : this.generateUnlockItemPrice(biome);
        String price = purchased ? "" : this.generateUnlockPrice(biome);

        String level = unlocked ? "" : this.generateUnlockLevel(biome, target);
        String permissions = unlocked ? "" : this.generatePermissions(biome, target);

        return this.user.getTranslationOrNothing(reference + "lore",
            "[items]", items,
            "[money]", price,
            "[level]", level,
            "[permissions]", permissions);
    }


    /**
     * This method generates the description of the island level that is still missing.
     *
     * @param biome Biome that will be unlocked.
     * @param target User who is targeted.
     * @return Level description, empty if the level is reached or not needed.
     */
    private String generateUnlockLevel(BiomesObject biome, @Nullable User target)
    {
        if (!this.addon.isLevelProvided() || biome.getUnlockLevel() <= 0 ||
            target != null &&
                this.addon.getLevelAddon().getIslandLevel(this.world, target.getUniqueId()) >= biome.getUnlockLevel())
        {
            return "";
        }

        return this.user.getTranslationOrNothing(UNLOCK_SECTION + "level",
            Constants.PARAMETER_NUMBER, String.valueOf(biome.getUnlockLevel()));
    }


    /**
     * This method generates price description for changing biome.
     *
     * @param biome Biome that will be changed.
     * @return Price description.
     */
    private String generateUnlockPrice(BiomesObject biome)
    {
        final String reference = UNLOCK_SECTION;

        return !this.addon.isEconomyProvided() || biome.getUnlockCost() <= 0 ? "" :
            this.user.getTranslationOrNothing(reference + "money",
                Constants.PARAMETER_NUMBER, Utils.formatDouble(biome.getUnlockCost()));
    }


    /**
     * This method generates item price description for changing biome.
     *
     * @param biome Biome that will be changed.
     * @return Price description.
     */
    private String generateUnlockItemPrice(BiomesObject biome)
    {
        return this.generateItemList(UNLOCK_SECTION,
            Utils.groupEqualItems(biome.getUnlockItems(), Collections.emptySet()));
    }


    /**
     * This method lists the items that are needed and shows which of them the user has.
     *
     * @param reference the locale section of the list
     * @param items the items with their amounts
     * @return Item description, empty if there are no items.
     */
    private String generateItemList(String reference, List<Pair<ItemStack, Integer>> items)
    {
        if (items.isEmpty())
        {
            return "";
        }

        if (items.size() == 1)
        {
            return this.generateItem(reference, "item-single", items.getFirst());
        }

        StringBuilder itemBuilder = new StringBuilder();
        itemBuilder.append(this.user.getTranslationOrNothing(reference + "item-title"));
        items.forEach(item -> itemBuilder.append("\n").append(this.generateItem(reference, "item-list", item)));

        return itemBuilder.toString();
    }


    /**
     * This method generates the description of one needed item.
     *
     * @param reference the locale section of the item
     * @param key the locale key of the item
     * @param item the item with its amount
     * @return Item description.
     */
    private String generateItem(String reference, String key, Pair<ItemStack, Integer> item)
    {
        // A panel always has a user, while the item check also accepts none.
        User viewer = Objects.requireNonNull(this.user);
        boolean hasItem = Utils.hasRequiredItem(viewer, item, Collections.emptySet());

        return viewer.getTranslationOrNothing(reference + key,
            "[color]", viewer.getTranslationOrNothing(reference + (hasItem ? "has" : "missing")),
            Constants.PARAMETER_NUMBER, String.valueOf(item.getValue()),
            "[item]", Utils.prettifyObject(item.getKey(), viewer));
    }


    /**
     * This method generates permission description for changing biome.
     *
     * @param biome Biome that will be changed.
     * @param target User who is targeted.
     * @return Permission description.
     */
    private String generatePermissions(BiomesObject biome, @Nullable User target)
    {
        final String reference = UNLOCK_SECTION;

        if (!biome.getUnlockPermissions().isEmpty())
        {
            // Yes list duplication for complete menu.
            List<String> missingPermissions = biome.getUnlockPermissions().stream().
                filter(permission -> target == null || !target.hasPermission(permission)).
                sorted().
                toList();

            StringBuilder permissionBuilder = new StringBuilder();

            if (missingPermissions.size() == 1)
            {
                permissionBuilder.append(this.user.getTranslationOrNothing(reference + "permission-single",
                    Constants.PARAMETER_PERMISSION, missingPermissions.getFirst()));
            }
            else if (!missingPermissions.isEmpty())
            {
                permissionBuilder.append(this.user.getTranslationOrNothing(reference + "permissions-title"));
                missingPermissions.forEach(permission ->
                {
                    permissionBuilder.append("\n");
                    permissionBuilder.append(this.user.getTranslationOrNothing(reference + "permissions-list",
                        Constants.PARAMETER_PERMISSION, permission));
                });
            }

            return permissionBuilder.toString();
        }
        else
        {
            return "";
        }
    }


    /**
     * This method generates biomesObject change description.
     *
     * @param biome Biomes object.
     * @param target User who is targeted with biomes object.
     * @return String that contains change message.
     */
    private String generateBiomesChangeDescription(BiomesObject biome, @Nullable User target)
    {
        final String reference = CHANGE_SECTION;

        BiomesIslandDataObject islandData = this.addon.getAddonManager().getIslandData(this.world, target);

        if (islandData != null && !islandData.getUnlockedBiomes().contains(biome.getUniqueId()))
        {
            // Do not generate message for locked biomes.
            return "";
        }

        String mode = this.user.getTranslationOrNothing(reference + "mode." + biome.getCostMode().name().toLowerCase());
        String items = this.generateChangeItemPrice(biome, islandData);
        String price = this.generateChangePrice(biome, islandData);
        String usage = this.generateUsageText(biome, islandData);

        if (items.isEmpty() && price.isEmpty())
        {
            // Reset mode as items and price is empty too.
            mode = "";
        }

        return this.user.getTranslationOrNothing(reference + "lore",
            "[mode]", mode,
            "[items]", items,
            "[money]", price,
            "[usage]", usage);
    }


    /**
     * Generate usage text string.
     *
     * @param biome the biome
     * @param islandData the island data
     * @return the string
     */
    private String generateUsageText(BiomesObject biome, @Nullable BiomesIslandDataObject islandData)
    {
        final String reference = CHANGE_SECTION;

        if (islandData == null)
        {
            return "";
        }

        return this.user.getTranslation(reference + "number-of-usage",
            Constants.PARAMETER_NUMBER, String.valueOf(islandData.getBiomeChangeCounter(biome)));
    }


    /**
     * This method generates price description for changing biome.
     *
     * @param biome Biome that will be changed.
     * @param target island who is targeted.
     * @return Price description.
     */
    private String generateChangePrice(BiomesObject biome, @Nullable BiomesIslandDataObject target)
    {
        final String reference = CHANGE_SECTION;

        double cost = biome.getCost() + this.getUsageIncrement(biome, target);

        return !this.addon.isEconomyProvided() || cost <= 0 ? "" :
            this.user.getTranslationOrNothing(reference + "money",
                Constants.PARAMETER_NUMBER, this.addon.getVaultHook().format(cost));
    }


    /**
     * This method generates item description for changing biome.
     *
     * @param biome Biome that will be changed.
     * @param target island who is targeted.
     * @return Item description.
     */
    private String generateChangeItemPrice(BiomesObject biome, @Nullable BiomesIslandDataObject target)
    {
        int increment = (int) this.getUsageIncrement(biome, target);

        return this.generateItemList(CHANGE_SECTION,
            Utils.groupEqualItems(biome.getItemCost(), Collections.emptySet()).stream().
                map(item -> new Pair<>(item.getKey(), item.getValue() + increment)).
                toList());
    }


    /**
     * This method returns how much the usage count adds to the cost of changing biome.
     *
     * @param biome Biome that will be changed.
     * @param target island who is targeted.
     * @return the increment, 0 if the cost does not depend on the usage.
     */
    private double getUsageIncrement(BiomesObject biome, @Nullable BiomesIslandDataObject target)
    {
        if (target == null ||
            !BiomesObject.CostMode.PER_USAGE.equals(biome.getCostMode()) ||
            biome.getCostIncrement() <= 0)
        {
            return 0;
        }

        return biome.getCostIncrement() * target.getBiomeChangeCounter(biome.getUniqueId());
    }


// ---------------------------------------------------------------------
// Section: Bundle description
// ---------------------------------------------------------------------


    /**
     * Admin should see simplified view. It is not necessary to view all unnecessary things.
     *
     * @param bundle Bundle which description must be generated.
     * @return List of strings that describes bundle.
     */
    protected String generateBundleDescription(BiomesBundleObject bundle)
    {
        final String reference = Constants.DESCRIPTIONS + "bundle.";

        StringBuilder descriptionBuilder = new StringBuilder();
        bundle.getDescription().forEach(line ->
            descriptionBuilder.append(Util.translateColorCodes(line)).append("\n"));

        String permission;

        if (bundle != BiomesBundleObject.dummyBundle)
        {
            permission = this.user.getTranslation(reference + "permission",
                Constants.PARAMETER_ID, bundle.getUniqueId(),
                Constants.PARAMETER_GAMEMODE, Utils.getGameMode(this.world));
        }
        else
        {
            permission = "";
        }

        StringBuilder biomesBuilder = new StringBuilder();

        // Add missing permissions
        if (!bundle.getBiomeObjects().isEmpty())
        {
            biomesBuilder.append(this.user.getTranslation(reference + TITLE));

            bundle.getBiomeObjects().stream().
                map(this.manager::getBiomeByID).
                filter(Objects::nonNull).
                forEach(biome -> biomesBuilder.append("\n").
                    append(this.user.getTranslation(reference + VALUE,
                        Constants.PARAMETER_BIOME, biome.getFriendlyName())));
        }
        else
        {
            biomesBuilder.append(this.user.getTranslation(reference + "no-biomes"));
        }


        String returnString = this.user.getTranslationOrNothing(reference + "lore",
            "[description]", descriptionBuilder.toString(),
            "[biomes]", biomesBuilder.toString(),
            "[permission]", permission);

        // Remove empty lines and returns as a list.

        return returnString.replaceAll("(?m)^[ \\t]*\\r?\\n", "");
    }


// ---------------------------------------------------------------------
// Section: Methods
// ---------------------------------------------------------------------


    /**
     * This method finds and try to execute given sub command with given arguments.
     *
     * @param isPlayerCommand boolean that called command is player command.
     * @param subCommand Sub Command that need to be called.
     * @param arguments List of arguments for current command.
     */
    protected void callCommand(boolean isPlayerCommand, String subCommand, List<String> arguments)
    {
        // Close user inventory.
        this.user.closeInventory();

        CompositeCommand command = this.addon.getPlugin().getCommandsManager().getCommand(this.topLabel);

        if (command == null)
        {
            Utils.sendMessage(this.user, this.user.getTranslation(SOMETHING_WENT_WRONG));
            this.addon.logError("Could not find GameMode command that starts with: " + this.topLabel);
            return;
        }

        Optional<CompositeCommand> commandOptional;

        if (isPlayerCommand)
        {
            commandOptional = command.getSubCommand(this.addon.getSettings().getPlayerCommand().split(" ")[0]);
        }
        else
        {
            commandOptional = command.getSubCommand(this.addon.getSettings().getAdminCommand().split(" ")[0]);
        }

        if (commandOptional.isEmpty())
        {
            Utils.sendMessage(this.user, this.user.getTranslation(SOMETHING_WENT_WRONG));
            this.addon.logError("Could not find BiomesAddon main command that starts with: " +
                (
                    isPlayerCommand ? this.addon.getSettings().getPlayerCommand() :
                        this.addon.getSettings().getAdminCommand()));
            return;
        }

        commandOptional = commandOptional.get().getSubCommand(subCommand);

        if (commandOptional.isEmpty())
        {
            Utils.sendMessage(this.user, this.user.getTranslation(SOMETHING_WENT_WRONG));
            this.addon.logError("Could not find BiomesAddon SET command that starts with: " + subCommand);
            return;
        }

        command = commandOptional.get();

        if (command.canExecute(this.user, subCommand, arguments))
        {
            command.execute(this.user, subCommand, arguments);
        }
    }


    /**
     * This method reopens given panel.
     *
     * @param panel Panel that must be reopened.
     */
    public static void reopen(CommonPanel panel)
    {
        panel.build();
    }


    /**
     * Create a generic command button panel item.
     * The button executes commands defined in the template's action entries
     * when the player clicks it.
     *
     * @param template the template
     * @param slot the item slot
     * @return the panel item
     */
    @NonNull
    protected PanelItem createCommandButton(@NonNull ItemTemplateRecord template, TemplatedPanel.ItemSlot slot)
    {
        PanelItemBuilder builder = new PanelItemBuilder();

        if (template.icon() != null)
        {
            builder.icon(template.icon().clone());
        }

        if (template.title() != null)
        {
            builder.name(this.user.getTranslation(this.world, template.title()));
        }

        if (template.description() != null)
        {
            builder.description(this.user.getTranslation(this.world, template.description()));
        }

        // Add ClickHandler
        builder.clickHandler((panel, user, clickType, i) ->
        {
            for (ItemTemplateRecord.ActionRecords action : template.actions())
            {
                if (clickType == action.clickType() &&
                    COMMAND.equalsIgnoreCase(action.actionType()))
                {
                    this.executeCommand(action.content());
                }
            }

            return true;
        });

        this.addTooltips(builder, template.actions(), text -> this.user.getTranslation(this.world, text));

        return builder.build();
    }


    /**
     * Adds the tooltips of the template actions below the description, after an empty line.
     *
     * @param builder the builder of the button
     * @param actions the actions of the button
     * @param translator translates the tooltip
     */
    protected void addTooltips(PanelItemBuilder builder,
        List<ItemTemplateRecord.ActionRecords> actions,
        UnaryOperator<String> translator)
    {
        List<String> tooltips = actions.stream().
            map(ItemTemplateRecord.ActionRecords::tooltip).
            filter(Objects::nonNull).
            map(translator).
            filter(text -> !text.isBlank()).
            toList();

        if (!tooltips.isEmpty())
        {
            // Empty line and tooltips.
            builder.description("");
            builder.description(tooltips);
        }
    }


    /**
     * Asks the user for a number and reopens this panel afterwards.
     *
     * @param consumer receives the number, not called if the user cancelled
     * @param minValue the smallest number accepted
     * @param maxValue the largest number accepted
     */
    protected void askNumber(Consumer<Number> consumer, Number minValue, Number maxValue)
    {
        ConversationUtils.createNumericInput(number ->
            {
                if (number != null)
                {
                    consumer.accept(number);
                }

                // reopen panel
                this.build();
            },
            this.user,
            this.user.getTranslation(Constants.CONVERSATIONS + "input-number"),
            minValue,
            maxValue);
    }


    /**
     * Execute the given command as the player.
     * Closes the player's inventory before dispatching the command.
     *
     * @param command the command string to execute (without leading slash)
     */
    protected void executeCommand(@NonNull String command)
    {
        // User.getPlayer() throws for a non-player, so check isPlayer() first.
        if (!this.user.isPlayer())
        {
            return;
        }

        this.user.closeInventory();
        this.user.getPlayer().performCommand(command);
    }


// ---------------------------------------------------------------------
// Section: Variables
// ---------------------------------------------------------------------

    /**
     * Locale keys that the panels have in common.
     */
    protected static final String TITLE = "title";
    protected static final String DESCRIPTION = "description";
    protected static final String ELEMENT = "element";
    protected static final String VALUE = "value";
    protected static final String ENABLED = "enabled";
    protected static final String DISABLED = "disabled";

    /**
     * Locale keys of the tips that the panels have in common.
     */
    protected static final String CLICK_TO_CHANGE = "click-to-change";
    protected static final String CLICK_TO_OPEN = "click-to-open";
    protected static final String CLICK_TO_TOGGLE = "click-to-toggle";

    /**
     * Button and action types of the panel templates.
     */
    protected static final String BIOME_BUTTON = "BIOME";
    protected static final String COMMAND = "COMMAND";

    /**
     * Locale section of the unlock requirements.
     */
    private static final String UNLOCK_SECTION = Constants.DESCRIPTIONS + "biome.unlock.";

    /**
     * Locale section of the change requirements.
     */
    private static final String CHANGE_SECTION = Constants.DESCRIPTIONS + "biome.change.";

    /**
     * Locale key of the message for a command that cannot be found.
     */
    private static final String SOMETHING_WENT_WRONG = Constants.ERRORS + "something-went-wrong";

    /**
     * This variable stores parent gui.
     */
    @Nullable
    protected final CommonPanel parentPanel;

    /**
     * Variable stores Challenges addon.
     */
    protected final BiomesAddon addon;

    /**
     * Variable stores Challenges addon manager.
     */
    protected final BiomesAddonManager manager;

    /**
     * Variable stores world in which panel is referred to.
     */
    protected final World world;

    /**
     * Variable stores user who created this panel.
     */
    protected final User user;

    /**
     * Variable stores top label of command from which panel was called.
     */
    protected final String topLabel;

    /**
     * Variable stores permission prefix of command from which panel was called.
     */
    protected final String permissionPrefix;

    /**
     * This object holds PanelItem that allows to return to previous panel.
     */
    protected PanelItem returnButton;
}
