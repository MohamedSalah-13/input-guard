package com.hamzatech.inputguard.scan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.hamzatech.inputguard.scan.ScanReport.Finding;

/**
 * Adds the missing marker to the FXML fields of a report's {@link Finding#fixable() fixable} findings.
 *
 * <p>Only the {@code styleClass} attribute of the field's own tag is touched; everything else in the
 * file stays byte for byte as it was. Review the result with {@code git diff} before committing.
 */
public final class FxmlFixer {

    private static final Pattern FXML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

    private FxmlFixer() {
    }

    /** @return the fields that were changed */
    public static List<Finding> apply(ScanReport report) {
        Map<Path, List<Finding>> byFile = new LinkedHashMap<>();
        for (Finding finding : report.findings()) {
            if (finding.fixable()) {
                byFile.computeIfAbsent(finding.file(), k -> new ArrayList<>()).add(finding);
            }
        }
        List<Finding> fixed = new ArrayList<>();
        for (Map.Entry<Path, List<Finding>> entry : byFile.entrySet()) {
            String original = ProjectScanner.read(entry.getKey());
            String text = original;
            for (Finding finding : entry.getValue()) {
                String changed = addMarker(text, finding.fieldId(), finding.marker());
                if (changed != null) {
                    text = changed;
                    fixed.add(finding);
                }
            }
            if (!text.equals(original)) {
                try {
                    Files.write(entry.getKey(), text.getBytes(StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return fixed;
    }

    /** @return the new file text, or null when the field's tag was not found */
    static String addMarker(String text, String fieldId, String marker) {
        // Comments are blanked, not removed, so offsets in the searched text match the real one.
        Matcher tag = ProjectScanner.TAG.matcher(ProjectScanner.blank(FXML_COMMENT, text));
        while (tag.find()) {
            if (!ProjectScanner.simpleName(tag.group(1)).endsWith("TextField")) {
                continue;
            }
            int attributesStart = tag.start(2);
            Matcher attribute = ProjectScanner.ATTRIBUTE.matcher(tag.group(2));
            int idEnd = -1;
            int styleStart = -1;
            int styleEnd = -1;
            boolean idMatches = false;
            while (attribute.find()) {
                int group = attribute.group(2) != null ? 2 : 3;
                if (attribute.group(1).equals("fx:id")) {
                    idMatches = fieldId.equals(attribute.group(group));
                    idEnd = attributesStart + attribute.end();
                } else if (attribute.group(1).equals("styleClass")) {
                    styleStart = attributesStart + attribute.start(group);
                    styleEnd = attributesStart + attribute.end(group);
                }
            }
            if (!idMatches) {
                continue;
            }
            if (styleStart >= 0) {
                String current = text.substring(styleStart, styleEnd);
                // FXML separates the entries of a style class list with commas.
                String value = current.isBlank() ? marker : current + ", " + marker;
                return text.substring(0, styleStart) + value + text.substring(styleEnd);
            }
            return text.substring(0, idEnd) + " styleClass=\"" + marker + "\"" + text.substring(idEnd);
        }
        return null;
    }
}
