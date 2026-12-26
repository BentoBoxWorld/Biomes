///
// Created by BONNe
// Copyright - 2022
///

package world.bentobox.biomes.panels.admin;


import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import lv.id.bonne.panelutils.PanelUtils;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.PanelListener;
import world.bentobox.bentobox.api.panels.builders.PanelBuilder;
import world.bentobox.bentobox.api.panels.builders.PanelItemBuilder;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.panels.CommonPanel;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.panels.util.*;
import world.bentobox.biomes.utils.Constants;
import world.bentobox.biomes.utils.Utils;


/**
 * This class contains methods that allows to edit specific biome object.
 */
public class BiomeEditPanel extends CommonPanel
{
    /**
     * Instantiates a new Edit biome panel.
     *
     * @param parentPanel the parent panel
     * @param biome the biome
     */
    private BiomeEditPanel(CommonPanel parentPanel, BiomesObject biome)
    {
        super(parentPanel);
        this.biome = biome;
        this.activeMenu = MenuType.PROPERTIES;
    }


    /**
     * This method builds all necessary elements in GUI panel.
     */
    @Override
    protected void build()
    {
        // PanelBuilder is a BentoBox API that provides ability to easily create Panels.
        PanelBuilder panelBuilder = new PanelBuilder().
            user(this.user).
            name(this.user.getTranslation(Constants.TITLE + "edit-biome",
                "[biome]", this.biome.getFriendlyName()));

        PanelUtils.fillBorder(panelBuilder, Material.PURPLE_STAINED_GLASS_PANE);

        panelBuilder.item(2, this.createMenuButton(MenuType.PROPERTIES));
        panelBuilder.item(4, this.createMenuButton(MenuType.UNLOCK_PROPERTIES));
        panelBuilder.item(6, this.createMenuButton(MenuType.CHANGE_PROPERTIES));

        switch (this.activeMenu)
        {
            case UNLOCK_PROPERTIES -> {
                panelBuilder.item(12, this.createButton(Action.UNLOCK_COST));
                panelBuilder.item(21, this.createButton(Action.UNLOCK_ITEMS));

                panelBuilder.item(14, this.createButton(Action.UNLOCK_LEVEL));
                panelBuilder.item(23, this.createButton(Action.UNLOCK_PERMISSIONS));
            }
            case CHANGE_PROPERTIES -> {
                panelBuilder.item(12, this.createButton(Action.CHANGE_COST));
                panelBuilder.item(21, this.createButton(Action.CHANGE_ITEMS));
                panelBuilder.item(10, this.createButton(Action.CHANGE_TYPE));

                if (BiomesObject.CostMode.PER_USAGE.equals(this.biome.getCostMode()))
                {
                    panelBuilder.item(19, this.createButton(Action.CHANGE_INCREMENT));
                }
            }
            case PROPERTIES -> {
                panelBuilder.item(19, this.createButton(Action.BIOME));
                panelBuilder.item(28, this.createButton(Action.ENVIRONMENT));

                panelBuilder.item(11, this.createButton(Action.NAME));
                panelBuilder.item(20, this.createButton(Action.ICON));
                panelBuilder.item(29, this.createButton(Action.DESCRIPTION));

                panelBuilder.item(21, this.createButton(Action.ORDER));

                panelBuilder.item(25, this.createButton(Action.DEPLOYED));

                panelBuilder.listener(new IconChanger());
            }
        }

        panelBuilder.item(44, this.returnButton);

        // Build panel.
        panelBuilder.build();
    }


    /**
     * This method returns button for edit panel of given type.
     *
     * @param button Type of button.
     * @return new panel button with requested type.
     */
    private PanelItem createButton(Action button)
    {
        final String reference = Constants.BUTTON + button.name().toLowerCase() + ".";
        String name = this.user.getTranslation(reference + "name");
        List<String> description = new ArrayList<>();
        description.add(this.user.getTranslationOrNothing(reference + "description"));

        PanelItemBuilder itemBuilder = new PanelItemBuilder().
            name(name).
            icon(Material.PAPER).
            clickHandler((panel, user1, clickType, slot) -> true);

        switch (button)
        {
            case BIOME -> this.fillBiome(itemBuilder, reference, description);
            case UNLOCK_PERMISSIONS -> this.fillUnlockPermissions(itemBuilder, reference, description);
            case UNLOCK_COST -> this.fillUnlockCost(itemBuilder, reference, description);
            case UNLOCK_ITEMS -> this.fillUnlockItems(itemBuilder, reference, description);
            case UNLOCK_LEVEL -> this.fillUnlockLevel(itemBuilder, reference, description);
            case ORDER -> this.fillOrder(itemBuilder, reference, description);
            case ENVIRONMENT -> this.fillEnvironment(itemBuilder, reference, description);
            case DESCRIPTION -> this.fillDescription(itemBuilder, reference, description);
            case ICON -> this.fillIcon(itemBuilder, description);
            case NAME -> this.fillName(itemBuilder, reference, description);
            case DEPLOYED -> this.fillDeployed(itemBuilder, reference, description);
            case CHANGE_COST -> this.fillChangeCost(itemBuilder, reference, description);
            case CHANGE_ITEMS -> this.fillChangeItems(itemBuilder, reference, description);
            case CHANGE_TYPE -> this.fillChangeType(itemBuilder, reference, description);
            case CHANGE_INCREMENT -> this.fillChangeIncrement(itemBuilder, reference, description);
            default -> {
                // Nothing to add.
            }
        }

        return itemBuilder.description(description).build();
    }


    /**
     * Fills the biome button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillBiome(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        // Biome can be missing for invalid objects.
        final String unknown = this.user.getTranslation(Constants.DESCRIPTIONS + "unknown");

        itemBuilder.name(this.user.getTranslation(reference + "name",
            Constants.PARAMETER_BIOME, this.biome.getBiome() == null ? unknown :
                Utils.prettifyObject(this.biome.getBiome(), this.user)));

        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_ID, this.biome.getBiome() == null ? unknown :
                this.biome.getBiome().getKey().getKey().toUpperCase(java.util.Locale.ROOT)));
        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));

        itemBuilder.icon(new ItemStack(Material.WATER_BUCKET)).amount(1);
        itemBuilder.clickHandler((panel, user1, clickType, slot) ->
        {
            this.selectedButton = null;

            BiConsumer<Boolean, Biome> biomeConsumer = (success, newBiome) ->
            {
                if (Boolean.TRUE.equals(success))
                {
                    this.biome.setBiome(newBiome);
                    // Save biome
                    this.manager.saveBiome(this.biome);
                }

                this.build();
            };

            BiomeSelector.open(this.user,
                this.biome.getBiome() == null ? Collections.emptySet() : Collections.singleton(this.biome.getBiome()),
                biomeConsumer);
            return true;
        });

        itemBuilder.glow(false);
    }


    /**
     * Fills the unlock permissions button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUnlockPermissions(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        if (this.biome.getUnlockPermissions().isEmpty())
        {
            description.add(this.user.getTranslation(reference + "none"));
        }
        else
        {
            description.add(this.user.getTranslation(reference + TITLE));

            this.biome.getUnlockPermissions().forEach(permission ->
                description.add(this.user.getTranslation(reference + ELEMENT,
                    "[permission]", permission)));
        }

        itemBuilder.icon(new ItemStack(Material.REDSTONE_LAMP)).amount(1);

        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            // Create consumer that process description change
            Consumer<List<String>> consumer = value ->
            {
                if (value != null)
                {
                    this.biome.setUnlockPermissions(new HashSet<>(value));
                    this.manager.saveBiome(this.biome);
                }

                this.build();
            };

            if (!this.biome.getUnlockPermissions().isEmpty() &&
                clickType.isShiftClick())
            {
                // Reset to the empty value
                consumer.accept(Collections.emptyList());
            }
            else
            {
                // start conversation
                ConversationUtils.createStringListInput(consumer,
                    user,
                    user.getTranslation(Constants.CONVERSATIONS + "write-permissions"),
                    user.getTranslation(Constants.CONVERSATIONS + "permissions-changed"),
                    this.biome.getUnlockPermissions().stream().sorted().toList());
            }

            return true;
        });

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));

        if (!this.biome.getUnlockPermissions().isEmpty())
        {
            description.add(this.user.getTranslation(Constants.TIPS + "shift-click-to-reset"));
        }

        itemBuilder.glow(false);
    }


    /**
     * Fills the unlock cost button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUnlockCost(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, Utils.formatDouble(this.biome.getUnlockCost())));

        itemBuilder.icon(new ItemStack(this.addon.isEconomyProvided() ? Material.GOLD_INGOT : Material.BARRIER)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.biome.setUnlockCost(number.doubleValue());
                this.manager.saveBiome(this.biome);
            }, 0, Double.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the unlock items button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUnlockItems(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        if (this.biome.getUnlockItems().isEmpty())
        {
            description.add(this.user.getTranslation(reference + "none"));
        }
        else
        {
            description.add(this.user.getTranslation(reference + TITLE));

            Utils.groupEqualItems(this.biome.getUnlockItems(), Collections.emptySet()).
                stream().
                sorted(Comparator.comparing(o -> o.getKey().getType())).
                forEach(itemAmountPair ->
                    description.add(this.user.getTranslationOrNothing(reference + ELEMENT,
                        "[number]", String.valueOf(itemAmountPair.getValue()),
                        "[item]", Utils.prettifyObject(itemAmountPair.getKey(), this.user))));
        }

        itemBuilder.icon(new ItemStack(Material.CHEST)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            ItemSelector.open(this.user,
                this.biome.getUnlockItems(),
                (status, value) ->
                {
                    if (Boolean.TRUE.equals(status))
                    {
                        this.biome.setUnlockItems(value);
                        this.manager.saveBiome(this.biome);
                    }

                    this.build();
                });
            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the unlock level button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillUnlockLevel(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, String.valueOf(this.biome.getUnlockLevel())));

        itemBuilder.icon(new ItemStack(this.addon.isLevelProvided() ? Material.BEACON : Material.BARRIER)).amount(1);
        itemBuilder.amount(Math.clamp(this.biome.getUnlockLevel(), 1, 64));
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.biome.setUnlockLevel(number.longValue());
                this.manager.saveBiome(this.biome);
            }, 0, Long.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the order button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillOrder(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, String.valueOf(this.biome.getOrder())));

        itemBuilder.icon(new ItemStack(Material.HOPPER)).amount(1);
        itemBuilder.amount(Math.clamp(this.biome.getOrder(), 1, 64));
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.biome.setOrder(number.intValue());
                this.manager.saveBiome(this.biome);
            }, 0, 2000);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the environment button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillEnvironment(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(this.biome.getEnvironment().equals(World.Environment.NORMAL) ?
            reference + ENABLED : reference + DISABLED) +
            Utils.prettifyObject(World.Environment.NORMAL, this.user));
        description.add(this.user.getTranslation(this.biome.getEnvironment().equals(World.Environment.NETHER) ?
            reference + ENABLED : reference + DISABLED) +
            Utils.prettifyObject(World.Environment.NETHER, this.user));
        description.add(this.user.getTranslation(this.biome.getEnvironment().equals(World.Environment.THE_END) ?
            reference + ENABLED : reference + DISABLED) +
            Utils.prettifyObject(World.Environment.THE_END, this.user));

        itemBuilder.icon(new ItemStack(Material.DROPPER)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            this.selectedButton = null;

            EnvironmentSelector.open(this.user,
                this.biome.getEnvironment(),
                (status, value) ->
                {
                    if (Boolean.TRUE.equals(status))
                    {
                        this.biome.setEnvironment(value);
                        this.manager.saveBiome(this.biome);
                    }

                    this.build();
                });

            return true;
        });
        itemBuilder.glow(false);
    }


    /**
     * Fills the description button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillDescription(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        itemBuilder.icon(new ItemStack(Material.WRITTEN_BOOK)).amount(1);

        if (this.biome.getDescription().isEmpty())
        {
            description.add(this.user.getTranslation(reference + "none"));
        }
        else
        {
            description.add(this.user.getTranslation(reference + VALUE));
            this.biome.getDescription().forEach(line -> description.add(Util.translateColorCodes(line)));
        }

        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            // Create consumer that process description change
            Consumer<List<String>> consumer = value ->
            {
                if (value != null)
                {
                    this.biome.setDescription(value);
                    this.manager.saveBiome(this.biome);
                }

                this.build();
            };

            if (!this.biome.getDescription().isEmpty() && clickType.isShiftClick())
            {
                // Reset to the empty value
                consumer.accept(Collections.emptyList());
            }
            else
            {
                // start conversation
                ConversationUtils.createStringListInput(consumer,
                    user,
                    user.getTranslation(Constants.CONVERSATIONS + "write-description"),
                    user.getTranslation(Constants.CONVERSATIONS + "description-changed"),
                    this.biome.getDescription());
            }

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));

        if (!this.biome.getDescription().isEmpty())
        {
            description.add(this.user.getTranslation(Constants.TIPS + "shift-click-to-reset"));
        }
    }


    /**
     * Fills the icon button.
     *
     * @param itemBuilder the builder of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillIcon(PanelItemBuilder itemBuilder, List<String> description)
    {
        itemBuilder.icon(this.biome.getIcon()).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.selectedButton = this.selectedButton == Action.ICON ? null : Action.ICON;
            this.build();
            return true;
        });
        itemBuilder.glow(this.selectedButton == Action.ICON);

        if (this.selectedButton != Action.ICON)
        {
            description.add("");
            description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
        }
        else
        {
            description.add("");
            description.add(this.user.getTranslation(Constants.TIPS + "click-on-item"));
        }
    }


    /**
     * Fills the name button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillName(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NAME, this.biome.getFriendlyName()));

        itemBuilder.icon(new ItemStack(Material.NAME_TAG)).amount(1);

        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.selectedButton = null;

            // Create consumer that process description change
            Consumer<String> consumer = value ->
            {
                if (value != null)
                {
                    this.biome.setFriendlyName(value);
                    this.manager.saveBiome(this.biome);
                }

                this.build();
            };

            // start conversation
            ConversationUtils.createStringInput(consumer,
                user,
                user.getTranslation(Constants.CONVERSATIONS + "write-name"),
                user.getTranslation(Constants.CONVERSATIONS + "name-changed"),
                this.biome.getFriendlyName());

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the deployed button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillDeployed(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference +
            (this.biome.isDeployed() ? ENABLED : DISABLED)));

        itemBuilder.icon(new ItemStack(Material.LEVER)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            this.selectedButton = null;

            if (this.biome.isValid())
            {
                this.biome.setDeployed(!this.biome.isDeployed());
            }
            else
            {
                Utils.sendMessage(this.user,
                    this.user.getTranslation(Constants.CONVERSATIONS + "invalid-biome",
                        "[biome]", this.biome.getFriendlyName()));
                this.biome.setDeployed(false);
            }

            this.manager.saveBiome(this.biome);

            this.build();
            return true;
        });
        itemBuilder.glow(this.biome.isDeployed());

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + "click-to-toggle"));
    }


    /**
     * Fills the change cost button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillChangeCost(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, Utils.formatDouble(this.biome.getCost())));

        itemBuilder.icon(new ItemStack(this.addon.isEconomyProvided() ? Material.GOLD_INGOT : Material.BARRIER)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.biome.setCost(number.doubleValue());
                this.manager.saveBiome(this.biome);
            }, 0, Double.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the change items button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillChangeItems(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        if (this.biome.getItemCost().isEmpty())
        {
            description.add(this.user.getTranslation(reference + "none"));
        }
        else
        {
            description.add(this.user.getTranslation(reference + TITLE));

            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).
                stream().
                sorted(Comparator.comparing(o -> o.getKey().getType())).
                forEach(itemAmountPair ->
                    description.add(this.user.getTranslationOrNothing(reference + ELEMENT,
                        "[number]", String.valueOf(itemAmountPair.getValue()),
                        "[item]", Utils.prettifyObject(itemAmountPair.getKey(), this.user))));
        }

        itemBuilder.icon(new ItemStack(Material.CHEST)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, slot) ->
        {
            ItemSelector.open(this.user,
                this.biome.getItemCost(),
                (status, value) ->
                {
                    if (Boolean.TRUE.equals(status))
                    {
                        this.biome.setItemCost(value);
                        this.manager.saveBiome(this.biome);
                    }

                    this.build();
                });
            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * Fills the change type button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillChangeType(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        String type = this.biome.getCostMode().name().toLowerCase();

        itemBuilder.name(this.user.getTranslation(reference + "name",
            "[type]", this.user.getTranslation(reference + type + ".name")));

        description.add(this.user.getTranslation(reference + type + ".description"));
        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));

        switch (this.biome.getCostMode())
        {
            case PER_BLOCK -> itemBuilder.icon(new ItemStack(Material.DIRT)).amount(1);
            case PER_USAGE -> itemBuilder.icon(new ItemStack(Material.OBSERVER)).amount(1);
            case STATIC -> itemBuilder.icon(new ItemStack(Material.OBSIDIAN)).amount(1);
            default -> itemBuilder.icon(new ItemStack(Material.PAPER)).amount(1);
        }

        itemBuilder.clickHandler((panel, user1, clickType, slot) ->
        {
            this.selectedButton = null;

            if (clickType.isLeftClick())
            {
                this.biome.setCostMode(Utils.getNextValue(
                    BiomesObject.CostMode.values(),
                    this.biome.getCostMode()));
            }
            else
            {
                this.biome.setCostMode(Utils.getPreviousValue(
                    BiomesObject.CostMode.values(),
                    this.biome.getCostMode()));
            }

            this.manager.saveBiome(this.biome);
            this.build();

            return true;
        });

        itemBuilder.glow(false);
    }


    /**
     * Fills the change increment button.
     *
     * @param itemBuilder the builder of the button
     * @param reference the locale section of the button
     * @param description the description lines, added to the button after this call
     */
    private void fillChangeIncrement(PanelItemBuilder itemBuilder, String reference, List<String> description)
    {
        description.add(this.user.getTranslation(reference + VALUE,
            Constants.PARAMETER_NUMBER, Utils.formatDouble(this.biome.getCostIncrement())));

        itemBuilder.icon(new ItemStack(Material.REDSTONE_TORCH)).amount(1);
        itemBuilder.clickHandler((panel, user, clickType, i) ->
        {
            this.askNumber(number ->
            {
                this.biome.setCostIncrement(number.doubleValue());
                this.manager.saveBiome(this.biome);
            }, 0, Double.MAX_VALUE);

            return true;
        });
        itemBuilder.glow(false);

        description.add("");
        description.add(this.user.getTranslation(Constants.TIPS + CLICK_TO_CHANGE));
    }


    /**
     * This method creates top menu buttons, that allows to switch "tabs".
     *
     * @param menuType Menu Type which button must be constructed.
     * @return PanelItem that represents given menu type.
     */
    private PanelItem createMenuButton(MenuType menuType)
    {
        final String reference = Constants.BUTTON + menuType.name().toLowerCase() + ".";

        Material icon = switch (menuType)
            {
                case PROPERTIES -> Material.CRAFTING_TABLE;
                case CHANGE_PROPERTIES -> Material.HOPPER;
                case UNLOCK_PROPERTIES -> Material.DROPPER;
            };

        return new PanelItemBuilder().
            icon(icon).
            name(this.user.getTranslation(reference + "name")).
            description(this.user.getTranslation(reference + "description")).
            description("").
            description(this.user.getTranslation(Constants.TIPS + "click-to-select")).
            glow(this.activeMenu == menuType).
            clickHandler((panel, user1, clickType, slot) ->
            {
                this.activeMenu = menuType;
                this.build();

                return true;
            }).
            build();
    }


    /**
     * This class allows changing icon for Generator Tier
     */
    private class IconChanger implements PanelListener
    {
        /**
         * Process inventory click. If generator icon is selected and user clicks on item in his inventory, then change
         * icon to the item from inventory.
         *
         * @param user the user
         * @param event the event
         */
        @Override
        public void onInventoryClick(User user, InventoryClickEvent event)
        {
            // Handle icon changing
            if (BiomeEditPanel.this.selectedButton == Action.ICON &&
                event.getCurrentItem() != null &&
                !event.getCurrentItem().getType().equals(Material.AIR) &&
                event.getRawSlot() > 44)
            {
                // set material and amount only. Other data should be removed.

                BiomeEditPanel.this.biome.setIcon(event.getCurrentItem().clone());
                BiomeEditPanel.this.manager.saveBiome(BiomeEditPanel.this.biome);
                // Deselect icon
                BiomeEditPanel.this.selectedButton = null;
                // Rebuild icon
                BiomeEditPanel.this.build();
            }
        }


        /**
         * On inventory close.
         *
         * @param event the event
         */
        @Override
        public void onInventoryClose(InventoryCloseEvent event)
        {
            // Do nothing
        }


        /**
         * Setup current listener.
         */
        @Override
        public void setup()
        {
            // Do nothing
        }
    }


    // ---------------------------------------------------------------------
    // Section: Classes
    // ---------------------------------------------------------------------


    /**
     * This method is used to open GeneratorManagePanel outside this class. It will be much easier to open panel with
     * single method call then initializing new object.
     *
     * @param parentPanel Parent Panel object.
     * @param biome Biome object.
     */
    public static void open(CommonPanel parentPanel, BiomesObject biome)
    {
        new BiomeEditPanel(parentPanel, biome).build();
    }


    // ---------------------------------------------------------------------
    // Section: Enums
    // ---------------------------------------------------------------------


    /**
     * The enum Menu type.
     */
    private enum MenuType
    {
        /**
         * Unlock properties menu type.
         */
        UNLOCK_PROPERTIES,
        /**
         * Change properties menu type.
         */
        CHANGE_PROPERTIES,
        /**
         * Properties menu type.
         */
        PROPERTIES
    }


    /**
     * This enum shows which button should be created.
     */
    private enum Action
    {
        /**
         * Biome action.
         */
        BIOME,
        /**
         * Order action.
         */
        ORDER,
        /**
         * Environment action.
         */
        ENVIRONMENT,
        /**
         * Description action.
         */
        DESCRIPTION,
        /**
         * Icon action.
         */
        ICON,
        /**
         * Name action.
         */
        NAME,
        /**
         * Deployed action.
         */
        DEPLOYED,
        /**
         * Unlock permissions action.
         */
        UNLOCK_PERMISSIONS,
        /**
         * Unlock cost action.
         */
        UNLOCK_COST,
        /**
         * Unlock items action.
         */
        UNLOCK_ITEMS,
        /**
         * Unlock level action.
         */
        UNLOCK_LEVEL,
        /**
         * Change cost action.
         */
        CHANGE_COST,
        /**
         * Change items action.
         */
        CHANGE_ITEMS,
        /**
         * Change type action.
         */
        CHANGE_TYPE,
        /**
         * Change increment action.
         */
        CHANGE_INCREMENT
    }


    // ---------------------------------------------------------------------
    // Section: Variable
    // ---------------------------------------------------------------------


    /**
     * Holds a biome object that is edited.
     */
    private final BiomesObject biome;

    /**
     * Action that allows to change icon.
     */
    private Action selectedButton;

    /**
     * MenuType that is currently active.
     */
    private MenuType activeMenu;
}
