package world.bentobox.biomes.panels.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.biomes.panels.PanelTestSupport;

/**
 * Tests for {@link EnvironmentSelector}.
 */
class EnvironmentSelectorTest extends PanelTestSupport {

    private Boolean accepted;
    private World.Environment chosen;

    private Map<Integer, PanelItem> open(World.Environment current) {
        EnvironmentSelector.open(user, current, (ok, env) -> {
            accepted = ok;
            chosen = env;
        });
        return openPanel().getItems();
    }

    @Test
    void testButtonsAndSelectedGlow() {
        translate("biomes.gui.buttons.environment_element.name", "Env [environment]");

        Map<Integer, PanelItem> items = open(World.Environment.NETHER);

        assertEquals("biomes.gui.titles.environment-selector", openPanel().getName());
        assertEquals(Material.DIRT, items.get(0).getItem().getType());
        assertEquals(Material.NETHERRACK, items.get(1).getItem().getType());
        assertEquals(Material.END_STONE, items.get(2).getItem().getType());
        assertEquals(Material.IRON_DOOR, items.get(4).getItem().getType());
        assertTrue(items.get(0).getName().startsWith("Env "), items.get(0).getName());
        assertFalse(items.get(0).isGlow());
        assertTrue(items.get(1).isGlow());
        assertFalse(items.get(2).isGlow());
        assertTrue(items.get(0).getDescription().contains("biomes.gui.tips.click-to-choose"));
    }

    @Test
    void testChooseEnvironment() {
        Map<Integer, PanelItem> items = open(World.Environment.NORMAL);

        click(2, items.get(2), ClickType.LEFT);

        assertTrue(accepted);
        assertEquals(World.Environment.THE_END, chosen);
    }

    @Test
    void testCancel() {
        Map<Integer, PanelItem> items = open(World.Environment.NORMAL);

        click(4, items.get(4), ClickType.LEFT);

        assertFalse(accepted);
        assertNull(chosen);
    }
}
