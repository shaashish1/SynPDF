package stirling.software.common.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OfficeXmlSanitizerTest {

    @Test
    void testSanitizeXmlContent_withControlCharacters() {
        // Test various escaped control characters
        String input = "Hello_x0003_World";
        String expected = "HelloWorld";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_withMultipleControlCharacters() {
        String input = "Text_x0001_with_x0003_multiple_x001F_chars";
        String expected = "Textwithmultiplechars";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_withNullByte() {
        String input = "Before_x0000_After";
        String expected = "BeforeAfter";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_preservesTab() {
        // Tab character (0x09) should NOT be removed
        String input = "Hello_x0009_World";
        String expected = "Hello_x0009_World";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_preservesNewline() {
        // Newline (0x0A) should NOT be removed
        String input = "Hello_x000A_World";
        String expected = "Hello_x000A_World";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_preservesCarriageReturn() {
        // Carriage return (0x0D) should NOT be removed
        String input = "Hello_x000D_World";
        String expected = "Hello_x000D_World";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_caseInsensitive() {
        // Test lowercase hex codes
        String inputLower = "Text_x0003_here";
        String inputUpper = "Text_X0003_here";
        String expected = "Texthere";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(inputLower));
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(inputUpper));
    }

    @Test
    void testSanitizeXmlContent_withNoControlCharacters() {
        String input = "Normal text without control characters";
        assertEquals(input, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_withEmptyString() {
        assertEquals("", OfficeXmlSanitizer.sanitizeXmlContent(""));
    }

    @Test
    void testSanitizeXmlContent_withNull() {
        assertNull(OfficeXmlSanitizer.sanitizeXmlContent(null));
    }

    @Test
    void testSanitizeXmlContent_withXmlContent() {
        // Test with realistic PPTX XML content
        String input = "<a:t>Slide content_x0003_ with control char</a:t>";
        String expected = "<a:t>Slide content with control char</a:t>";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_preservesValidHexPatterns() {
        // Patterns like _x0020_ (space) and _x0041_ ('A') should NOT be matched
        // because they're above 0x001F
        String input = "Text_x0020_space_x0041_A";
        String expected = "Text_x0020_space_x0041_A";
        assertEquals(expected, OfficeXmlSanitizer.sanitizeXmlContent(input));
    }

    @Test
    void testSanitizeXmlContent_allControlCharacterRange() {
        // Test boundary characters that SHOULD be removed
        String[] shouldRemove = {
            "_x0000_",
            "_x0001_",
            "_x0002_",
            "_x0003_",
            "_x0004_",
            "_x0005_",
            "_x0006_",
            "_x0007_",
            "_x0008_", // 0x00-0x08
            "_x000B_",
            "_x000C_", // 0x0B, 0x0C (vertical tab, form feed)
            "_x000E_",
            "_x000F_", // 0x0E, 0x0F
            "_x0010_",
            "_x0011_",
            "_x0012_",
            "_x0013_",
            "_x0014_",
            "_x0015_",
            "_x0016_",
            "_x0017_",
            "_x0018_",
            "_x0019_",
            "_x001A_",
            "_x001B_",
            "_x001C_",
            "_x001D_",
            "_x001E_",
            "_x001F_" // 0x10-0x1F
        };

        for (String controlChar : shouldRemove) {
            String input = "A" + controlChar + "B";
            String result = OfficeXmlSanitizer.sanitizeXmlContent(input);
            assertEquals("AB", result, "Control character " + controlChar + " should be removed");
        }

        // Test characters that should NOT be removed
        String[] shouldKeep = {"_x0009_", "_x000A_", "_x000D_"}; // tab, newline, carriage return

        for (String validChar : shouldKeep) {
            String input = "A" + validChar + "B";
            String result = OfficeXmlSanitizer.sanitizeXmlContent(input);
            assertEquals(input, result, "Character " + validChar + " should be preserved");
        }
    }
}
