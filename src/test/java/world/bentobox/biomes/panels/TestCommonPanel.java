package world.bentobox.biomes.panels;

import org.bukkit.World;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;

/**
 * Minimal concrete {@link CommonPanel} for tests. It counts how often it was built, so tests can check that a
 * child panel returns to it.
 */
public class TestCommonPanel extends CommonPanel {

    private int builds;

    public TestCommonPanel(BiomesAddon addon, User user, World world, String topLabel, String permissionPrefix) {
        super(addon, user, world, topLabel, permissionPrefix);
    }

    public TestCommonPanel(CommonPanel parent) {
        super(parent);
    }

    @Override
    protected void build() {
        builds++;
    }

    public int getBuilds() {
        return builds;
    }
}
