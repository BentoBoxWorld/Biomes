package world.bentobox.biomes.panels.util;


import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.builders.PanelItemBuilder;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.panels.ConversationUtils;
import world.bentobox.biomes.utils.Constants;


/**
 * The next, previous and search buttons of the paged panels and selectors.
 */
public final class PageButtons
{
    /**
     * Only static methods, no instances.
     */
    private PageButtons()
    {
        // Not used.
    }


    /**
     * Creates the button that opens the next page.
     *
     * @param user the user who sees the panel
     * @param pageIndex the index of the current page, starting from 0
     * @param onClick opens the next page
     * @return the button
     */
    public static PanelItem next(User user, int pageIndex, Runnable onClick)
    {
        return page(user, "next", pageIndex + 2, onClick);
    }


    /**
     * Creates the button that opens the previous page.
     *
     * @param user the user who sees the panel
     * @param pageIndex the index of the current page, starting from 0
     * @param onClick opens the previous page
     * @return the button
     */
    public static PanelItem previous(User user, int pageIndex, Runnable onClick)
    {
        return page(user, "previous", pageIndex, onClick);
    }


    /**
     * Creates a button that opens another page.
     *
     * @param user the user who sees the panel
     * @param direction next or previous, as used in the locale
     * @param pageNumber the number of the page that is opened, starting from 1
     * @param onClick opens the page
     * @return the button
     */
    private static PanelItem page(User user, String direction, int pageNumber, Runnable onClick)
    {
        final String reference = Constants.BUTTON + direction + ".";

        return new PanelItemBuilder().
            icon(new ItemStack(Material.OAK_SIGN, Math.max(1, pageNumber))).
            name(user.getTranslation(reference + "name")).
            description(user.getTranslation(reference + "description",
                Constants.PARAMETER_NUMBER, String.valueOf(pageNumber))).
            description("").
            description(user.getTranslation(Constants.TIPS + "click-to-" + direction)).
            clickHandler((panel, user1, clickType, slot) ->
            {
                onClick.run();
                return true;
            }).
            build();
    }


    /**
     * Creates the search button.
     *
     * @param user the user who sees the panel
     * @param searchString the current search text
     * @param onSearch receives the new search text, which is empty to clear it and {@code null} if the player
     * cancelled
     * @return the button
     */
    public static PanelItem search(User user, String searchString, Consumer<String> onSearch)
    {
        final String reference = Constants.BUTTON + "search.";
        final boolean isSearching = searchString != null && !searchString.isEmpty();

        List<String> description = new ArrayList<>();
        description.add(user.getTranslation(reference + "description"));

        if (isSearching)
        {
            description.add(user.getTranslation(reference + "search", Constants.PARAMETER_VALUE, searchString));
        }

        description.add("");
        description.add(user.getTranslation(Constants.TIPS + "left-click-to-edit"));

        if (isSearching)
        {
            description.add(user.getTranslation(Constants.TIPS + "right-click-to-clear"));
        }

        return new PanelItemBuilder().
            icon(Material.ANVIL).
            name(user.getTranslation(reference + "name")).
            description(description).
            clickHandler((panel, clicker, clickType, slot) ->
            {
                if (clickType.isRightClick())
                {
                    onSearch.accept("");
                }
                else
                {
                    ConversationUtils.createStringInput(onSearch,
                        clicker,
                        clicker.getTranslation(Constants.CONVERSATIONS + "write-search"),
                        clicker.getTranslation(Constants.CONVERSATIONS + "search-updated"));
                }

                return true;
            }).
            build();
    }
}
