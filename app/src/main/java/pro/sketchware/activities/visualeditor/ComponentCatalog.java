package pro.sketchware.activities.visualeditor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Component sources for the Flux Visual Editor.
 *
 * A source is a component family, not a project-wide theme. Each Entry is
 * placed independently, so a screen can freely combine components from
 * different design systems and visual languages.
 */
public final class ComponentCatalog {
    private ComponentCatalog() {}

    public static final String[] BROWSE_FILTERS = {
            "All", "Material 2", "Material 3", "Apple HIG · iOS 18",
            "Microsoft Fluent 2", "IBM Carbon", "Ant Design",
            "Liquid Glass", "Frosted Glass", "Neumorphism",
            "Skeuomorphism", "Flat Design", "Swiss Style",
            "Brutalism", "Minimalism", "Layout primitives"
    };

    public static final String[] SOURCES = {
            "Material 2",
            "Material 3",
            "Apple HIG · iOS 18",
            "Microsoft Fluent 2",
            "IBM Carbon",
            "Ant Design",
            "Liquid Glass",
            "Frosted Glass",
            "Neumorphism",
            "Skeuomorphism",
            "Flat Design",
            "Swiss Style",
            "Brutalism",
            "Minimalism",
            "Layout primitives"
    };

    private static final String[] COMMON_COMPONENTS = {
            "Text", "Button", "Icon Button", "Floating Action Button",
            "Text Field", "Search Field", "Dropdown",
            "Switch", "Checkbox", "Radio Button", "Slider",
            "Tabs", "Card", "List Item", "Chip", "Badge",
            "Avatar", "Progress", "Divider", "Top App Bar", "Bottom Navigation",
            "Image"
    };

    private static final String[] VISUAL_LANGUAGE_COMPONENTS = {
            "Text", "Button", "Icon Button", "Text Field", "Switch",
            "Tabs", "Card", "Chip", "Badge", "Top App Bar", "Image"
    };

    private static final String[] LAYOUT_COMPONENTS = {
            "Row", "Column", "Container", "Spacer"
    };

    public static final class Entry {
        public final String source;
        public final String type;
        public final String category;
        public final boolean hasPreview;

        private Entry(String source, String type, String category) {
            this.source = source;
            this.type = type;
            this.category = category;
            this.hasPreview = !"Row".equals(type)
                    && !"Column".equals(type)
                    && !"Spacer".equals(type)
                    && !"Container".equals(type);
        }

        public String getTitle() {
            return type;
        }

        public String getSubtitle() {
            return source;
        }

        public String getId() {
            return source + "::" + type;
        }
    }

    public static List<Entry> getEntries(String source, String query) {
        List<Entry> result = new ArrayList<>();
        String normalized = query == null ? "" : query.trim().toLowerCase();
        if (source == null || "All".equals(source)) {
            for (String family : SOURCES) {
                addEntries(result, family, normalized);
            }
        } else {
            addEntries(result, source, normalized);
        }
        return result;
    }

    private static void addEntries(List<Entry> target, String source, String query) {
        String[] types;
        if ("Layout primitives".equals(source)) {
            types = LAYOUT_COMPONENTS;
        } else if (isVisualLanguage(source)) {
            types = VISUAL_LANGUAGE_COMPONENTS;
        } else {
            types = COMMON_COMPONENTS;
        }

        for (String type : types) {
            String category = categoryFor(type);
            if (!query.isEmpty()
                    && !type.toLowerCase().contains(query)
                    && !source.toLowerCase().contains(query)
                    && !category.toLowerCase().contains(query)) {
                continue;
            }
            target.add(new Entry(source, type, category));
        }
    }

    private static boolean isVisualLanguage(String source) {
        return "Liquid Glass".equals(source)
                || "Frosted Glass".equals(source)
                || "Neumorphism".equals(source)
                || "Skeuomorphism".equals(source)
                || "Flat Design".equals(source)
                || "Swiss Style".equals(source)
                || "Brutalism".equals(source)
                || "Minimalism".equals(source);
    }

    public static String categoryFor(String type) {
        switch (type) {
            case "Button":
            case "Icon Button":
            case "Floating Action Button":
                return "Actions";
            case "Text Field":
            case "Search Field":
            case "Dropdown":
            case "Switch":
            case "Checkbox":
            case "Radio Button":
            case "Slider":
                return "Input";
            case "Tabs":
            case "Top App Bar":
            case "Bottom Navigation":
                return "Navigation";
            case "Row":
            case "Column":
            case "Container":
            case "Spacer":
                return "Layout";
            default:
                return "Content";
        }
    }

    public static boolean isKnownSource(String source) {
        if (source == null) return false;
        for (String candidate : SOURCES) {
            if (candidate.equals(source)) return true;
        }
        return false;
    }

    public static String defaultText(String type) {
        switch (type) {
            case "Text": return "Your text";
            case "Button": return "Continue";
            case "Icon Button": return "+";
            case "Floating Action Button": return "+";
            case "Text Field": return "Enter text";
            case "Search Field": return "Search";
            case "Dropdown": return "Select an option";
            case "Switch": return "Switch";
            case "Checkbox": return "Checkbox";
            case "Radio Button": return "Option";
            case "Slider": return "Slider";
            case "Tabs": return "Home";
            case "Card": return "Card title";
            case "List Item": return "List item";
            case "Chip": return "Filter";
            case "Badge": return "New";
            case "Avatar": return "JD";
            case "Progress": return "Progress";
            case "Divider": return "";
            case "Top App Bar": return "Page title";
            case "Bottom Navigation": return "Home";
            case "Image": return "Image";
            case "Row": return "Row";
            case "Column": return "Column";
            case "Container": return "Container";
            case "Spacer": return "Spacer";
            default: return type;
        }
    }

    public static List<String> getVariants(String type) {
        List<String> values = new ArrayList<>();
        if ("Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)) {
            Collections.addAll(values, "Filled", "Tonal", "Outlined", "Text", "Danger");
        } else if ("Card".equals(type)) {
            Collections.addAll(values, "Filled", "Elevated", "Outlined");
        } else if ("Text Field".equals(type) || "Search Field".equals(type)
                || "Dropdown".equals(type)) {
            Collections.addAll(values, "Outlined", "Filled", "Underlined");
        } else if ("Tabs".equals(type) || "Bottom Navigation".equals(type)) {
            Collections.addAll(values, "Pill", "Underline", "Plain");
        } else if ("Chip".equals(type)) {
            Collections.addAll(values, "Assist", "Filter", "Input");
        } else if ("List Item".equals(type)) {
            Collections.addAll(values, "One line", "Two lines", "Three lines");
        } else {
            values.add("Default");
        }
        return values;
    }

    public static String[] getTreatments() {
        return new String[] {
                "None", "Liquid Glass", "Frosted Glass", "Neumorphism",
                "Skeuomorphism", "Flat Design", "Swiss Style", "Brutalism", "Minimalism"
        };
    }
}
