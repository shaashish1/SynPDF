package stirling.software.common.util;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import lombok.extern.slf4j.Slf4j;

/**
 * Utility class to sanitize Office Open XML files (PPTX, DOCX, XLSX) by removing escaped control
 * characters that appear as _xNNNN_ patterns.
 *
 * <p>These patterns occur when control characters (ASCII 0x00-0x1F, excluding tab, newline, and
 * carriage return) are present in the source document (often from PDF text extraction) and get
 * escaped according to the Office Open XML specification.
 */
@Slf4j
public class OfficeXmlSanitizer {

    /**
     * Pattern to match Office Open XML escaped control characters. Matches _xNNNN_ where NNNN is a
     * hex code for control characters (0x0000-0x001F excluding 0x0009, 0x000A, 0x000D which are
     * tab, newline, carriage return).
     */
    private static final Pattern ESCAPED_CONTROL_CHAR_PATTERN =
            Pattern.compile("_x00(0[0-8BCEF]|1[0-9A-F])_", Pattern.CASE_INSENSITIVE);

    /**
     * Sanitizes an Office Open XML file by removing escaped control character patterns from all XML
     * files within the archive.
     *
     * @param file The Office Open XML file to sanitize (PPTX, DOCX, XLSX)
     * @throws IOException if an I/O error occurs
     */
    public static void sanitizeFile(File file) throws IOException {
        if (file == null || !file.exists()) {
            return;
        }

        String fileName = file.getName().toLowerCase();
        if (!fileName.endsWith(".pptx")
                && !fileName.endsWith(".docx")
                && !fileName.endsWith(".xlsx")) {
            // Only process Office Open XML formats
            return;
        }

        File tempFile = new File(file.getParent(), file.getName() + ".tmp");
        boolean modified = false;

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(file));
                ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(tempFile))) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String entryName = entry.getName();
                ZipEntry newEntry = new ZipEntry(entryName);

                // Copy entry properties
                if (entry.getComment() != null) {
                    newEntry.setComment(entry.getComment());
                }
                if (entry.getExtra() != null) {
                    newEntry.setExtra(entry.getExtra());
                }

                zos.putNextEntry(newEntry);

                if (!entry.isDirectory()) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        baos.write(buffer, 0, len);
                    }
                    byte[] content = baos.toByteArray();

                    // Only process XML files
                    if (entryName.endsWith(".xml") || entryName.endsWith(".rels")) {
                        String xmlContent = new String(content, StandardCharsets.UTF_8);
                        String sanitizedContent = sanitizeXmlContent(xmlContent);

                        if (!xmlContent.equals(sanitizedContent)) {
                            modified = true;
                            log.debug(
                                    "Sanitized control characters from {} in {}",
                                    entryName,
                                    file.getName());
                        }

                        zos.write(sanitizedContent.getBytes(StandardCharsets.UTF_8));
                    } else {
                        zos.write(content);
                    }
                }

                zos.closeEntry();
                zis.closeEntry();
            }
        }

        if (modified) {
            // Replace original file with sanitized version
            if (!file.delete()) {
                log.warn("Failed to delete original file: {}", file.getAbsolutePath());
            }
            if (!tempFile.renameTo(file)) {
                log.warn("Failed to rename temp file to: {}", file.getAbsolutePath());
            }
            log.info("Sanitized escaped control characters from: {}", file.getName());
        } else {
            // No modifications needed, delete temp file
            if (!tempFile.delete()) {
                log.warn("Failed to delete temp file: {}", tempFile.getAbsolutePath());
            }
        }
    }

    /**
     * Removes escaped control character patterns from XML content.
     *
     * @param content The XML content to sanitize
     * @return The sanitized XML content
     */
    public static String sanitizeXmlContent(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        return ESCAPED_CONTROL_CHAR_PATTERN.matcher(content).replaceAll("");
    }
}
