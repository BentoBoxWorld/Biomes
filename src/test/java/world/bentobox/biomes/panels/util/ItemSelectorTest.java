package world.bentobox.biomes.panels.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.api.panels.Panel;
import world.bentobox.bentobox.api.panels.PanelItem;
import world.bentobox.bentobox.api.panels.PanelListener;
import world.bentobox.biomes.panels.PanelTestSupport;

/**
 * Tests for {@link ItemSelector}.
 */
class ItemSelectorTest extends PanelTestSupport {

    private Boolean saved;
    private List<ItemStack> result;

    private void open(List<ItemStack> items) {
        ItemSelector.open(user, items, (ok, list) -> {
            saved = ok;
            result = list;
        });
    }

    @Test
    void testOpenShowsButtonsAndGivenItems() {
        open(List.of(new ItemStack(Material.DIRT, 3), new ItemStack(Material.STONE)));

        Panel panel = openPanel();
        assertEquals("biomes.gui.titles.item-selector", panel.getName());
        assertEquals("biomes.gui.buttons.save.name", panel.getItems().get(0).getName());
        assertEquals(Material.COMMAND_BLOCK, panel.getItems().get(0).getItem().getType());
        for (int i = 1; i < 8; i++) {
            assertEquals(Material.BARRIER, panel.getItems().get(i).getItem().getType());
            assertFalse(panel.getItems().get(i).getClickHandler().isPresent());
        }
        assertEquals("biomes.gui.buttons.cancel.name", panel.getItems().get(8).getName());
        assertEquals(Material.DIRT, panel.getItems().get(9).getItem().getType());
        assertEquals(3, panel.getItems().get(9).getItem().getAmount());
        assertEquals(Material.STONE, panel.getItems().get(10).getItem().getType());
    }

    @Test
    void testGivenItemsIgnoreDecorations() {
        open(List.of(new ItemStack(Material.DIRT)));
        PanelItem dirt = openPanel().getItems().get(9);
        String name = dirt.getName();
        List<String> description = dirt.getDescription();

        dirt.setName("changed");
        dirt.setDescription(List.of("changed"));
        dirt.setGlow(true);
        dirt.setHead(new ItemStack(Material.PLAYER_HEAD));

        assertEquals(name, dirt.getName());
        assertEquals(description, dirt.getDescription());
        assertFalse(dirt.isGlow());
        assertEquals(Material.DIRT, dirt.getItem().getType());
    }

    @Test
    void testSaveReturnsItemsBelowFirstRow() {
        open(List.of());
        Panel panel = openPanel();
        Inventory inventory = mock(Inventory.class);
        ItemStack dirt = new ItemStack(Material.DIRT, 2);
        ItemStack stone = new ItemStack(Material.STONE, 5);
        when(inventory.getItem(anyInt())).thenReturn(null);
        when(inventory.getItem(0)).thenReturn(new ItemStack(Material.COMMAND_BLOCK));
        when(inventory.getItem(9)).thenReturn(dirt);
        when(inventory.getItem(44)).thenReturn(stone);
        panel.setInventory(inventory);

        click(0, panel.getItems().get(0), ClickType.LEFT);

        assertTrue(saved);
        assertEquals(List.of(dirt, stone), result);
    }

    @Test
    void testCancel() {
        open(List.of(new ItemStack(Material.DIRT)));

        click(8, openPanel().getItems().get(8), ClickType.LEFT);

        assertFalse(saved);
        assertTrue(result.isEmpty());
    }

    @Test
    void testListenerBlocksOnlyFirstRow() {
        open(List.of());
        PanelListener listener = openPanel().getListener().orElseThrow();
        listener.setup();
        listener.onInventoryClose(mock(InventoryCloseEvent.class));

        InventoryClickEvent buttonClick = mock(InventoryClickEvent.class);
        when(buttonClick.getRawSlot()).thenReturn(3);
        listener.onInventoryClick(user, buttonClick);
        verify(buttonClick).setCancelled(true);

        InventoryClickEvent itemClick = mock(InventoryClickEvent.class);
        when(itemClick.getRawSlot()).thenReturn(20);
        listener.onInventoryClick(user, itemClick);
        verify(itemClick).setCancelled(false);
    }
}
