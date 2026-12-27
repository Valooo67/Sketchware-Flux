package pro.sketchware.project;

import java.io.File;
import java.io.StringReader;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.xml.sax.InputSource;

/**
 * Stores an optional raw AndroidManifest.xml override in the editable project data.
 * The override is consumed by source generation, not written only to a temporary build folder.
 */
public final class ManifestOverrideManager {
    private ManifestOverrideManager() {
    }

    public static File getOverrideFile(String projectId) {
        File data = new File(android.os.Environment.getExternalStorageDirectory(),
                ".sketchware/data/" + projectId + "/files");
        return new File(data, "AndroidManifest.xml");
    }

    /**
     * Returns null when the document is valid, otherwise a readable parser/validation message.
     */
    public static String validate(String xml) {
        if (xml == null || xml.trim().isEmpty()) {
            return "The manifest is empty.";
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            try {
                factory.setXIncludeAware(false);
            } catch (UnsupportedOperationException ignored) {
                // External entities are also blocked below by the parser features/resolver.
            }
            factory.setExpandEntityReferences(false);
            setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
            setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            setFeature(factory, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
            org.w3c.dom.Document document =
                    builder.parse(new InputSource(new StringReader(xml)));
            org.w3c.dom.Element root = document.getDocumentElement();
            if (root == null || !"manifest".equals(root.getLocalName() != null
                    ? root.getLocalName() : root.getTagName())) {
                return "The root element must be <manifest>.";
            }
            if (!root.hasAttribute("package") || root.getAttribute("package").trim().isEmpty()) {
                return "The manifest package attribute is missing.";
            }
            return null;
        } catch (Exception e) {
            String message = e.getMessage();
            return message == null || message.trim().isEmpty()
                    ? e.getClass().getSimpleName() : message;
        }
    }

    public static String applyOverride(String projectId, String generatedManifest) {
        File override = getOverrideFile(projectId);
        if (!override.isFile()) return generatedManifest;

        String content = pro.sketchware.utility.FileUtil.readFile(override.getAbsolutePath());
        String error = validate(content);
        if (error != null) {
            throw new IllegalStateException("Invalid custom AndroidManifest.xml: " + error);
        }
        return content;
    }

    private static void setFeature(DocumentBuilderFactory factory, String name, boolean value) {
        try {
            factory.setFeature(name, value);
        } catch (Exception ignored) {
            // Some Android XML parser implementations do not expose every optional feature.
        }
    }
}