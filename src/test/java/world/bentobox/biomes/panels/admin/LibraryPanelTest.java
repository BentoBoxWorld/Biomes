package world.bentobox.biomes.panels.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests for template language detection in {@link LibraryPanel}.
 */
class LibraryPanelTest {

    @Test
    void testDefaultTemplateIsEnglish() {
        assertEquals("English", LibraryPanel.templateLanguage("biomesTemplate"));
    }

    @Test
    void testTranslatedTemplates() {
        assertEquals("Deutsch", LibraryPanel.templateLanguage("biomesTemplate_de"));
        assertEquals("Português (Brasil)", LibraryPanel.templateLanguage("biomesTemplate_pt-BR"));
        assertEquals("简体中文", LibraryPanel.templateLanguage("biomesTemplate_zh"));
    }

    @Test
    void testUnknownTemplates() {
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_xx"));
        assertEquals("", LibraryPanel.templateLanguage("caveblock-biomes"));
    }
}
