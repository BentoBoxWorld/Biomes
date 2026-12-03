package world.bentobox.biomes.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import world.bentobox.bentobox.BentoBox;
import world.bentobox.bentobox.api.addons.AddonDescription;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.managers.LocalesManager;
import world.bentobox.biomes.BiomesAddon;

/**
 * Tests that {@link Utils#getCustomTranslation(BiomesAddon, User, String)} tells a missing key from a translated
 * one, also when the key holds color tags, which made {@link User#getTranslationOrNothing(String, String...)}
 * return the key itself.
 */
class UtilsCustomTranslationTest
{
    private static final String KEY = "biomes.custom-biome.bskyblock_<blue>pale_garden.description";

    private BiomesAddon addon;

    private User user;

    private LocalesManager locales;


    @BeforeEach
    void setUp()
    {
        this.addon = mock(BiomesAddon.class);
        this.user = mock(User.class);
        this.locales = mock(LocalesManager.class);
        BentoBox plugin = mock(BentoBox.class);
        AddonDescription description = new AddonDescription.Builder("main", "Biomes", "2.4.1").build();

        when(this.addon.getDescription()).thenReturn(description);
        when(this.addon.getPlugin()).thenReturn(plugin);
        when(plugin.getLocalesManager()).thenReturn(this.locales);
        // What getTranslation gives for a missing key with a tag: the key, with the tag turned into a color.
        when(this.user.getTranslation(KEY)).thenReturn("biomes.custom-biome.bskyblock_§9pale_garden.description");
    }


    @Test
    void testMissingKeyGivesEmptyString()
    {
        assertEquals("", Utils.getCustomTranslation(this.addon, this.user, KEY));
    }


    @Test
    void testKeyInLocale()
    {
        when(this.locales.get(this.user, KEY)).thenReturn("A pale garden.");
        when(this.user.getTranslation(KEY)).thenReturn("A pale garden.");

        assertEquals("A pale garden.", Utils.getCustomTranslation(this.addon, this.user, KEY));
    }


    @Test
    void testKeyWithAddonPrefix()
    {
        when(this.locales.get(this.user, "biomes." + KEY)).thenReturn("Overridden.");
        when(this.user.getTranslation(KEY)).thenReturn("Overridden.");

        assertEquals("Overridden.", Utils.getCustomTranslation(this.addon, this.user, KEY));
    }
}
