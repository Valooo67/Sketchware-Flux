package pro.sketchware.activities.visualeditor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Component catalog for native Sketchware View palette design systems.
 *
 * A source is a component family, not a project-wide theme. Each Entry is
 * placed independently, so a screen can freely combine components from
 * different design systems and visual languages.
 */
public final class ComponentCatalog {
    private ComponentCatalog() {}

    public static final String[] BROWSE_FILTERS = {
            "All", "Material 2", "Material 3", "Material 3 Expressive", "Compose Material 3",
            "Apple HIG · iOS 18", "Apple Liquid Glass · iOS 27", "Microsoft Fluent 2",
            "IBM Carbon", "Ant Design", "Neumorphism", "Neo-Brutalism",
            "Retro / Synthwave", "Glassmorphism", "Frosted Glass", "Layout primitives"
    };

    public static final String[] SOURCES = {
            "Material 2",
            "Material 3",
            "Material 3 Expressive",
            "Compose Material 3",
            "Apple HIG · iOS 18",
            "Apple Liquid Glass · iOS 27",
            "Microsoft Fluent 2",
            "IBM Carbon",
            "Ant Design",
            "Neumorphism",
            "Neo-Brutalism",
            "Retro / Synthwave",
            "Glassmorphism",
            "Frosted Glass",
            "Layout primitives"
    };

    private static final String[] COMMON_COMPONENTS = {
            "Text", "Heading", "Icon", "Button", "Icon Button", "Floating Action Button",
            "Text Field", "Text Area", "Password Field", "Number Input", "Search Field",
            "Dropdown", "Select", "Combobox",
            "Switch", "Checkbox", "Radio Button", "Slider", "Stepper",
            "Segmented Control", "Tabs",
            "Card", "List Item", "Accordion", "Chip", "Badge", "Avatar",
            "Progress", "Circular Progress", "Spinner", "Skeleton",
            "Divider", "Top App Bar", "Bottom App Bar", "Bottom Navigation", "Navigation Rail",
            "Dialog", "Bottom Sheet", "Alert", "Toast", "Tooltip", "Menu",
            "Breadcrumb", "Pagination", "Table",
            "Date Picker", "Time Picker", "Calendar",
            "Image", "Carousel", "File Upload", "Tree"
    };

    private static final String[] LAYOUT_COMPONENTS = {
            "Row", "Column", "Container", "Spacer"
    };

    private static final String[] ICON_NAMES = {
            "add", "home", "search", "settings", "star", "delete",
            "edit", "check", "close", "calendar", "camera", "folder",
            "image", "notifications", "circle_play", "circle_pause",
            "arrow_left", "arrow_right"
    };

    private static final String[] FONT_FAMILIES = {
            "Source default", "Sans Serif", "Serif", "Monospace", "Condensed", "Gilroy"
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

    public static String categoryFor(String type) {
        switch (type) {
            case "Button":
            case "Icon Button":
            case "Floating Action Button":
                return "Actions";
            case "Text Field":
            case "Text Area":
            case "Password Field":
            case "Number Input":
            case "Search Field":
            case "Dropdown":
            case "Select":
            case "Combobox":
            case "Switch":
            case "Checkbox":
            case "Radio Button":
            case "Slider":
            case "Stepper":
                return "Input";
            case "Segmented Control":
            case "Tabs":
            case "Top App Bar":
            case "Bottom App Bar":
            case "Bottom Navigation":
            case "Navigation Rail":
            case "Breadcrumb":
            case "Pagination":
                return "Navigation";
            case "Circular Progress":
            case "Spinner":
            case "Skeleton":
            case "Dialog":
            case "Bottom Sheet":
            case "Alert":
            case "Toast":
            case "Tooltip":
                return "Feedback";
            case "Row":
            case "Column":
            case "Container":
            case "Spacer":
                return "Layout";
            case "Table":
            case "Tree":
            case "File Upload":
                return "Data";
            default:
                return "Content";
        }
    }

    public static boolean prefersWrapContent(String type) {
        switch (type) {
            case "Button":
            case "Icon Button":
            case "Floating Action Button":
            case "Switch":
            case "Checkbox":
            case "Radio Button":
            case "Stepper":
            case "Chip":
            case "Badge":
            case "Avatar":
            case "Icon":
            case "Circular Progress":
            case "Spinner":
            case "Date Picker":
            case "Time Picker":
                return true;
            default:
                return false;
        }
    }

    public static boolean isKnownSource(String source) {
        if (source == null) return false;
        for (String candidate : SOURCES) {
            if (candidate.equals(source)) return true;
        }
        return false;
    }

    public static String[] getIconNames() {
        return ICON_NAMES.clone();
    }

    public static String[] getFontFamilies() {
        return FONT_FAMILIES.clone();
    }

    public static boolean isKnownFontFamily(String family) {
        if (family == null || family.isEmpty()) return true;
        for (String candidate : FONT_FAMILIES) {
            if (candidate.equals(family)) return true;
        }
        return false;
    }

    public static String defaultText(String type) {
        switch (type) {
            case "Text": return "Your text";
            case "Heading": return "Section title";
            case "Icon": return "star";
            case "Button": return "Continue";
            case "Icon Button": return "add";
            case "Floating Action Button": return "add";
            case "Text Field": return "Enter text";
            case "Text Area": return "Write a message";
            case "Password Field": return "Password";
            case "Number Input": return "0";
            case "Search Field": return "Search";
            case "Dropdown":
            case "Select":
            case "Combobox": return "Select an option";
            case "Switch": return "Switch";
            case "Checkbox": return "Checkbox";
            case "Radio Button": return "Option";
            case "Slider": return "Slider";
            case "Stepper": return "1";
            case "Segmented Control": return "Day";
            case "Tabs": return "Home";
            case "Card": return "Card title";
            case "List Item": return "List item";
            case "Accordion": return "More information";
            case "Chip": return "Filter";
            case "Badge": return "New";
            case "Avatar": return "JD";
            case "Progress": return "Progress";
            case "Circular Progress": return "Loading";
            case "Spinner": return "Loading";
            case "Skeleton": return "Loading content";
            case "Alert": return "Important information";
            case "Dialog": return "Open dialog";
            case "Bottom Sheet": return "Open bottom sheet";
            case "Toast": return "Changes saved";
            case "Tooltip": return "More information";
            case "Menu": return "Menu";
            case "Breadcrumb": return "Home";
            case "Pagination": return "1";
            case "Table": return "Table";
            case "Date Picker": return "Choose date";
            case "Time Picker": return "Choose time";
            case "Calendar": return "Open calendar";
            case "Carousel": return "Featured content";
            case "File Upload": return "Choose file";
            case "Tree": return "Root item";
            case "Divider": return "";
            case "Top App Bar": return "Page title";
            case "Bottom App Bar": return "Actions";
            case "Bottom Navigation": return "Home";
            case "Navigation Rail": return "Navigation";
            case "Image": return "Image";
            case "Row": return "Row";
            case "Column": return "Column";
            case "Container": return "Container";
            case "Spacer": return "Spacer";
            default: return type;
        }
    }

    public static List<String> getVariants(String type) {
        return getVariants("Material 3", type);
    }

    public static List<String> getVariants(String source, String type) {
        List<String> values = new ArrayList<>();

        if ("Compose Material 3".equals(source)) {
            if ("Button".equals(type)) Collections.addAll(values,
                    "Filled", "Tonal", "Outlined", "Elevated", "Text");
            else if ("Icon Button".equals(type)) Collections.addAll(values,
                    "Filled", "Tonal", "Outlined", "Standard");
            else if ("Floating Action Button".equals(type)) Collections.addAll(values,
                    "Default", "Large");
            else values.add("Default");
            return values;
        }

        if ("Material 3 Expressive".equals(source)) {
            if ("Button".equals(type)) Collections.addAll(values,
                    "Filled", "Tonal", "Outlined", "Elevated", "Text");
            else if ("Icon Button".equals(type)) Collections.addAll(values,
                    "Filled", "Tonal", "Outlined", "Standard");
            else if ("Floating Action Button".equals(type)) Collections.addAll(values,
                    "Default", "Medium", "Large");
            else if ("Bottom Navigation".equals(type)) Collections.addAll(values, "Expressive");
            else values.add("Default");
            return values;
        }

        // Optional native style packs are browsable per component; they do not
        // change the project theme and never borrow another system's variants.
        if ("Neumorphism".equals(source) || "Neo-Brutalism".equals(source)
                || "Retro / Synthwave".equals(source) || "Glassmorphism".equals(source)
                || "Frosted Glass".equals(source)) {
            if ("Button".equals(type) || "Icon Button".equals(type)
                    || "Floating Action Button".equals(type)) {
                if ("Neumorphism".equals(source)) Collections.addAll(values, "Raised", "Inset", "Flat");
                else if ("Neo-Brutalism".equals(source)) Collections.addAll(values, "Primary", "Secondary", "Outline", "Text");
                else if ("Retro / Synthwave".equals(source)) Collections.addAll(values, "Neon", "Outline", "Ghost");
                else if ("Glassmorphism".equals(source)) Collections.addAll(values, "Glass", "Tinted", "Clear");
                else Collections.addAll(values, "Frosted", "Clear Frost", "Tinted");
            } else if ("Card".equals(type)) {
                if ("Neumorphism".equals(source)) Collections.addAll(values, "Raised", "Inset", "Flat");
                else if ("Neo-Brutalism".equals(source)) Collections.addAll(values, "Hard Shadow", "Outline", "Flat");
                else if ("Retro / Synthwave".equals(source)) Collections.addAll(values, "Neon Panel", "Dark Panel", "Holo");
                else if ("Glassmorphism".equals(source)) Collections.addAll(values, "Glass", "Tinted Glass", "Clear");
                else Collections.addAll(values, "Frosted", "Dense Frost", "Clear Frost");
            } else if ("Text Field".equals(type) || "Text Area".equals(type)
                    || "Password Field".equals(type) || "Number Input".equals(type)
                    || "Search Field".equals(type) || "Dropdown".equals(type)
                    || "Select".equals(type) || "Combobox".equals(type)) {
                if ("Neumorphism".equals(source)) Collections.addAll(values, "Inset", "Raised", "Underline");
                else if ("Neo-Brutalism".equals(source)) Collections.addAll(values, "Outlined", "Filled", "Offset");
                else if ("Retro / Synthwave".equals(source)) Collections.addAll(values, "Neon Border", "Dark", "Holographic");
                else if ("Glassmorphism".equals(source)) Collections.addAll(values, "Glass", "Tinted", "Borderless");
                else Collections.addAll(values, "Frosted", "Dense Frost", "Borderless");
            } else if ("Switch".equals(type) || "Checkbox".equals(type)
                    || "Radio Button".equals(type) || "Slider".equals(type)) {
                if ("Neumorphism".equals(source)) Collections.addAll(values, "Soft", "Inset");
                else if ("Neo-Brutalism".equals(source)) Collections.addAll(values, "Bold", "Outline");
                else if ("Retro / Synthwave".equals(source)) Collections.addAll(values, "Neon", "Glow");
                else if ("Glassmorphism".equals(source)) Collections.addAll(values, "Glass", "Tinted");
                else Collections.addAll(values, "Frosted", "Tinted Frost");
            } else if ("Tabs".equals(type) || "Segmented Control".equals(type)
                    || "Bottom Navigation".equals(type) || "Navigation Rail".equals(type)) {
                if ("Neumorphism".equals(source)) Collections.addAll(values, "Pill", "Inset", "Flat");
                else if ("Neo-Brutalism".equals(source)) Collections.addAll(values, "Block", "Underline", "Pill");
                else if ("Retro / Synthwave".equals(source)) Collections.addAll(values, "Neon", "Holo", "Minimal");
                else if ("Glassmorphism".equals(source)) Collections.addAll(values, "Floating Glass", "Glass", "Clear");
                else Collections.addAll(values, "Frosted Bar", "Floating Frost", "Compact");
            } else {
                values.add("Default");
            }
            return values;
        }

        if ("Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)) {
            if ("Apple Liquid Glass · iOS 27".equals(source)) {
                Collections.addAll(values, "Glass", "Prominent Glass", "Clear Glass", "Tinted");
            } else if ("Apple HIG · iOS 18".equals(source)) {
                Collections.addAll(values, "Filled", "Gray", "Tinted", "Plain");
            } else if ("Microsoft Fluent 2".equals(source)) {
                Collections.addAll(values, "Primary", "Secondary", "Subtle", "Transparent");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "Primary", "Secondary", "Tertiary", "Ghost", "Danger");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Primary", "Default", "Dashed", "Text", "Link");
            } else if ("Material 2".equals(source)) {
                Collections.addAll(values, "Contained", "Outlined", "Text");
            } else {
                Collections.addAll(values, "Filled", "Tonal", "Outlined", "Text", "Elevated");
            }
        } else if ("Card".equals(type)) {
            if ("Apple Liquid Glass · iOS 27".equals(source)) {
                Collections.addAll(values, "Glass", "Clear Glass", "Inset");
            } else if ("Apple HIG · iOS 18".equals(source)) {
                Collections.addAll(values, "Grouped", "Inset", "Plain");
            } else if ("Microsoft Fluent 2".equals(source)) {
                Collections.addAll(values, "Filled", "Elevated", "Outline");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "Default", "Clickable", "Filled");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Default", "Bordered", "Hoverable");
            } else {
                Collections.addAll(values, "Filled", "Elevated", "Outlined");
            }
        } else if ("Text Field".equals(type) || "Search Field".equals(type)
                || "Dropdown".equals(type) || "Select".equals(type)
                || "Combobox".equals(type)) {
            if ("Apple Liquid Glass · iOS 27".equals(source)) {
                Collections.addAll(values, "Glass", "Clear Glass", "Tinted");
            } else if ("Apple HIG · iOS 18".equals(source)) {
                Collections.addAll(values, "Rounded", "Filled", "Underlined");
            } else if ("Microsoft Fluent 2".equals(source)) {
                Collections.addAll(values, "Outline", "Filled", "Underlined");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "Default", "Fluid", "Underlined");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Outlined", "Filled", "Borderless");
            } else {
                Collections.addAll(values, "Outlined", "Filled", "Underlined");
            }
        } else if ("Tabs".equals(type) || "Segmented Control".equals(type)
                || "Bottom Navigation".equals(type)) {
            if ("Apple Liquid Glass · iOS 27".equals(source)) {
                Collections.addAll(values, "Glass", "Floating", "Compact");
            } else if ("Apple HIG · iOS 18".equals(source)) {
                Collections.addAll(values, "Segmented", "Underline", "Plain");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "Contained", "Line", "Plain");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Card", "Line", "Pill");
            } else {
                Collections.addAll(values, "Pill", "Underline", "Plain");
            }
        } else if ("Image".equals(type)) {
            Collections.addAll(values, "Crop", "Fit", "Center", "Stretch");
        } else if ("Chip".equals(type)) {
            if ("Apple HIG · iOS 18".equals(source)) {
                Collections.addAll(values, "Filter", "Choice", "Input");
            } else if ("Microsoft Fluent 2".equals(source)) {
                Collections.addAll(values, "Choice", "Filter", "Suggestion");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "Filter", "Selection", "Tag");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Default", "Checkable", "Closable");
            } else if ("Material 2".equals(source)) {
                Collections.addAll(values, "Action", "Filter", "Input");
            } else {
                Collections.addAll(values, "Assist", "Filter", "Input");
            }
        } else if ("Alert".equals(type)) {
            Collections.addAll(values, "Info", "Success", "Warning", "Error");
        } else if ("Accordion".equals(type)) {
            Collections.addAll(values, "Collapsed", "Expanded");
        } else if ("List Item".equals(type)) {
            if ("Microsoft Fluent 2".equals(source)) {
                Collections.addAll(values, "Single line", "Two lines", "Three lines");
            } else if ("IBM Carbon".equals(source)) {
                Collections.addAll(values, "One line", "Two lines", "Selectable");
            } else if ("Ant Design".equals(source)) {
                Collections.addAll(values, "Default", "Meta", "Actions");
            } else {
                Collections.addAll(values, "One line", "Two lines", "Three lines");
            }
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

    public static String[] getTreatments(String type) {
        if ("Row".equals(type) || "Column".equals(type)
                || "Container".equals(type) || "Spacer".equals(type)
                || "Divider".equals(type)) {
            return new String[] {"None"};
        }

        if ("Text".equals(type) || "Heading".equals(type) || "Icon".equals(type)
                || "Progress".equals(type) || "Circular Progress".equals(type)
                || "Spinner".equals(type) || "Skeleton".equals(type)) {
            return new String[] {"None", "Flat Design", "Swiss Style",
                    "Brutalism", "Minimalism"};
        }

        if ("Image".equals(type) || "Avatar".equals(type)) {
            return new String[] {"None", "Liquid Glass", "Frosted Glass",
                    "Skeuomorphism", "Flat Design", "Minimalism"};
        }

        if ("Switch".equals(type) || "Checkbox".equals(type)
                || "Radio Button".equals(type) || "Slider".equals(type)
                || "Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type)
                || "Stepper".equals(type) || "Date Picker".equals(type)
                || "Time Picker".equals(type) || "Calendar".equals(type)
                || "File Upload".equals(type)) {
            return new String[] {"None", "Liquid Glass", "Frosted Glass",
                    "Neumorphism", "Skeuomorphism", "Flat Design", "Minimalism"};
        }

        if ("Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)
                || "Card".equals(type) || "List Item".equals(type)
                || "Accordion".equals(type) || "Chip".equals(type)
                || "Badge".equals(type) || "Alert".equals(type)
                || "Dialog".equals(type) || "Bottom Sheet".equals(type)
                || "Toast".equals(type) || "Tooltip".equals(type)
                || "Menu".equals(type) || "Breadcrumb".equals(type)
                || "Pagination".equals(type) || "Table".equals(type)
                || "Carousel".equals(type) || "Tree".equals(type)
                || "Top App Bar".equals(type) || "Bottom App Bar".equals(type)
                || "Bottom Navigation".equals(type) || "Navigation Rail".equals(type)
                || "Segmented Control".equals(type) || "Tabs".equals(type)) {
            return new String[] {"None", "Liquid Glass", "Frosted Glass",
                    "Neumorphism", "Skeuomorphism", "Flat Design", "Swiss Style",
                    "Minimalism"};
        }

        return new String[] {"None"};
    }
}
