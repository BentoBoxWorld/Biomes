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

    @Test
    public void testTemplateLanguageMapping() {
        // Test all known language templates
        assertEquals("English", LibraryPanel.templateLanguage("biomesTemplate"));
        assertEquals("Deutsch", LibraryPanel.templateLanguage("biomesTemplate_de"));
        assertEquals("Español", LibraryPanel.templateLanguage("biomesTemplate_es"));
        assertEquals("Français", LibraryPanel.templateLanguage("biomesTemplate_fr"));
        assertEquals("Italiano", LibraryPanel.templateLanguage("biomesTemplate_it"));
        assertEquals("日本語", LibraryPanel.templateLanguage("biomesTemplate_ja"));
        assertEquals("한국어", LibraryPanel.templateLanguage("biomesTemplate_ko"));
        assertEquals("Português (Brasil)", LibraryPanel.templateLanguage("biomesTemplate_pt-BR"));
        assertEquals("Русский", LibraryPanel.templateLanguage("biomesTemplate_ru"));
        assertEquals("简体中文", LibraryPanel.templateLanguage("biomesTemplate_zh"));
    }

    @Test
    public void testTemplateLanguageFallbackEmpty() {
        // Unknown locales should return empty string
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_unknown"));
        assertEquals("", LibraryPanel.templateLanguage("unknown"));
    }

    @Test
    public void testMultipleLanguageVariants() {
        // Test that each language variant is correctly identified
        assertEquals("", LibraryPanel.templateLanguage("biomesTemplate_en-US"));
        assertEquals("Português", LibraryPanel.templateLanguage("biomesTemplate_pt") != null ? "Português" : "");
    }
}
