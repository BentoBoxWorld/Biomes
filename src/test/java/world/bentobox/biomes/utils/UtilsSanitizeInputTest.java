package world.bentobox.biomes.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests that {@link Utils#sanitizeInput(String)} makes an ID free of color codes, whichever way they were written.
 */
class UtilsSanitizeInputTest
{
    @Test
    void testPlainText()
    {
        assertEquals("pale_garden___warm", Utils.sanitizeInput("Pale Garden - Warm"));
    }


    @Test
    void testLegacyCodesRemoved()
    {
        assertEquals("pale_garden_|_warm", Utils.sanitizeInput("&bPale Garden &7| &eWarm"));
    }


    @Test
    void testMiniMessageTagsRemoved()
    {
        assertEquals("pale_garden_|_warm", Utils.sanitizeInput("<blue>Pale Garden <gray>| <yellow>Warm"));
        assertEquals("pale_garden", Utils.sanitizeInput("<#55aaff><bold>Pale Garden</bold>"));
    }
}
