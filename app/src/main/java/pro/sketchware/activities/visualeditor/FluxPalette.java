package pro.sketchware.activities.visualeditor;

import android.content.Context;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.CompoundButton;
import android.widget.TextView;
import com.google.android.material.tabs.TabLayout;
import androidx.cardview.widget.CardView;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ViewEditor;

import java.util.HashMap;
import java.util.List;

/**
 * Adds non-Material design-system widgets directly to Sketchware's existing
 * View palette. There is deliberately no second editor or picker screen.
 */
public final class FluxPalette {
    private FluxPalette() {}

    public static void populatePalette(ViewEditor editor, Context context) {
        String[] sources = {
                "Apple HIG · iOS 18",
                "Apple Liquid Glass · iOS 27",
                "Microsoft Fluent 2",
                "IBM Carbon",
                "Ant Design",
                "Layout primitives"
        };
        int position = 0;
        for (String source : sources) {
            editor.paletteWidget.extraTitle(localSource(context, source), 1);
            List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries(source, "");
            for (ComponentCatalog.Entry entry : entries) {
                List<String> variants = ComponentCatalog.getVariants(source, entry.type);
                String variant = variants.isEmpty() ? "Default" : variants.get(0);
                editor.createCustomWidget(createWidget(context, entry, variant, position++));
            }
        }
    }

    private static HashMap<String, Object> createWidget(Context context,
            ComponentCatalog.Entry entry, String variant, int position) {
        String className = viewClassFor(entry.source, entry.type);
        HashMap<String, Object> map = new HashMap<>();
        map.put("Class", "Flux Design Systems");
        map.put("title", localComponent(context, entry.type) + " · "
                + localSource(context, entry.source));
        map.put("name", className);
        map.put("componentText", defaultText(context, entry.type));
        map.put("type", ViewBean.getViewTypeByTypeName(className));
        map.put("position", -position - 1);
        map.put("inject", buildInject(entry.source, entry.type, variant, className));
        return map;
    }

    private static String viewClassFor(String source, String component) {
        boolean material = "Material 2".equals(source) || "Material 3".equals(source);
        switch (component) {
            case "Text": case "Heading": case "List Item": case "Badge":
            case "Alert": case "Tooltip": case "Toast": case "Skeleton":
            case "Divider": case "Breadcrumb": case "Pagination":
                return "TextView";
            case "Icon": case "Image": case "Avatar":
                return "ImageView";
            case "Button": case "Icon Button": case "Floating Action Button":
                return material ? "MaterialButton" : "Button";
            case "Menu": case "File Upload": case "Dialog": case "Bottom Sheet":
                return material ? "MaterialButton" : "Button";
            case "Text Field": case "Text Area": case "Password Field":
            case "Number Input": case "Search Field": case "Time Picker":
                return "EditText";
            case "Dropdown": case "Select": case "Combobox":
                return "Spinner";
            case "Switch": return "Switch";
            case "Checkbox": return "CheckBox";
            case "Radio Button": return "RadioButton";
            case "Slider": return "SeekBar";
            case "Card": case "Accordion": return "CardView";
            case "Tabs": case "Segmented Control": return "TabLayout";
            case "Bottom Navigation": case "Bottom App Bar":
            case "Navigation Rail": case "Top App Bar":
                return "BottomNavigationView";
            case "Date Picker": case "Calendar": return "CalendarView";
            case "Progress": case "Circular Progress": case "Spinner":
                return "ProgressBar";
            case "Carousel": case "Table": case "Tree":
                return "RecyclerView";
            case "Row": case "Column": case "Container": case "Spacer":
            case "Stepper":
                return "LinearLayout";
            default:
                return "TextView";
        }
    }

    private static String buildInject(String source, String type, String variant, String className) {
        StringBuilder out = new StringBuilder();
        append(out, "android:tag", "flux|" + source + "|" + type + "|" + variant);
        boolean ios = source.startsWith("Apple");
        boolean liquid = "Apple Liquid Glass · iOS 27".equals(source);
        boolean fluent = "Microsoft Fluent 2".equals(source);
        boolean carbon = "IBM Carbon".equals(source);
        boolean ant = "Ant Design".equals(source);
        String accent = liquid ? "#4C91E8" : ios ? "#007AFF"
                : fluent ? "#0F6CBD" : carbon ? "#0F62FE"
                : ant ? "#1677FF" : "#6750A4";

        if ("Button".equals(className) || "MaterialButton".equals(className)) {
            int height = liquid ? 48 : ios ? 44 : carbon ? 48 : fluent || ant ? 32 : 40;
            append(out, "android:minHeight", height + "dp");
            append(out, "android:textAllCaps", "false");
            if ("MaterialButton".equals(className)) {
                append(out, "android:insetTop", "0dp");
                append(out, "android:insetBottom", "0dp");
            }
            append(out, "android:backgroundTint", liquid ? "#DDEAF7FF"
                    : ios ? "#FF007AFF" : accent);
            if ("MaterialButton".equals(className)) {
                append(out, "app:cornerRadius", (liquid ? "26" : ios ? "12" : carbon ? "0" : fluent ? "4" : "6") + "dp");
            }
        } else if ("EditText".equals(className)) {
            int height = liquid ? 50 : ios ? 44 : fluent || ant ? 32 : carbon ? 40 : 56;
            append(out, "android:minHeight", height + "dp");
            append(out, "android:paddingLeft", "12dp");
            append(out, "android:paddingRight", "12dp");
            append(out, "android:backgroundTint", liquid ? "#B7D7F5" : accent);
        } else if ("Switch".equals(className) || "CheckBox".equals(className)
                || "RadioButton".equals(className)) {
            append(out, "android:minHeight", ios ? "44dp" : "48dp");
            append(out, "android:buttonTint", accent);
            if (liquid && "Switch".equals(className)) {
                append(out, "android:thumbTint", "#F2FFFFFF");
                append(out, "android:trackTint", "#8FAED0");
            }
        } else if ("SeekBar".equals(className)) {
            append(out, "android:minHeight", liquid ? "48dp" : ios ? "44dp" : "48dp");
            append(out, "android:progressTint", liquid ? "#4C91E8" : accent);
            append(out, "android:secondaryProgressTint", liquid ? "#80B8ED" : accent);
            append(out, "android:thumbTint", liquid ? "#F7FFFFFF" : ios ? "#FFFFFFFF" : accent);
        } else if ("CardView".equals(className)) {
            int radius = liquid ? 24 : ios ? 14 : carbon ? 0 : 8;
            append(out, "app:cardCornerRadius", radius + "dp");
            append(out, "app:cardElevation", liquid ? "1dp" : ios ? "0dp" : "2dp");
        } else if ("TextView".equals(className)) {
            append(out, "android:textSize", ios ? "17sp" : "14sp");
        } else if ("ImageView".equals(className)) {
            append(out, "android:contentDescription", type);
            append(out, "android:scaleType", "centerInside");
        } else if ("ProgressBar".equals(className)) {
            append(out, "android:indeterminateTint", accent);
            append(out, "android:progressTint", accent);
        }
        return out.toString();
    }

    /**
     * Gives the existing editor canvas a source-specific native preview.
     * The component remains a regular Android ViewBean in the project XML.
     */
    public static void applyEditorPreview(View view, ViewBean bean, Context context) {
        String marker = "android:tag=\"flux|";
        int start = bean.inject == null ? -1 : bean.inject.indexOf(marker);
        if (start < 0) return;
        start += marker.length();
        int end = bean.inject.indexOf('"', start);
        if (end < 0) return;
        String[] parts = bean.inject.substring(start, end).split("\\|", 3);
        if (parts.length < 3) return;
        String source = parts[0];
        boolean liquid = "Apple Liquid Glass · iOS 27".equals(source);
        boolean ios = source.startsWith("Apple");
        int density = Math.round(context.getResources().getDisplayMetrics().density);
        if (view instanceof SeekBar seekBar) {
            int track = liquid ? Color.argb(105, 230, 243, 255)
                    : Color.argb(90, 0, 122, 255);
            int progress = liquid ? Color.rgb(76, 145, 232) : Color.rgb(0, 122, 255);
            GradientDrawable background = new GradientDrawable();
            background.setColor(track);
            background.setCornerRadius(3 * density);
            GradientDrawable active = new GradientDrawable();
            active.setColor(progress);
            active.setCornerRadius(3 * density);
            ClipDrawable clipped = new ClipDrawable(active, Gravity.LEFT, ClipDrawable.HORIZONTAL);
            LayerDrawable layers = new LayerDrawable(new Drawable[]{background, clipped});
            layers.setId(0, android.R.id.background);
            layers.setId(1, android.R.id.progress);
            layers.setLayerHeight(0, 4 * density);
            layers.setLayerHeight(1, 4 * density);
            layers.setLayerGravity(0, Gravity.CENTER_VERTICAL);
            layers.setLayerGravity(1, Gravity.CENTER_VERTICAL);
            seekBar.setProgressDrawable(layers);
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(GradientDrawable.OVAL);
            thumb.setColor(liquid ? Color.argb(246, 255, 255, 255) : Color.WHITE);
            thumb.setStroke(density, liquid ? Color.argb(190, 255, 255, 255)
                    : Color.rgb(0, 122, 255));
            thumb.setSize((liquid ? 30 : 28) * density, (liquid ? 30 : 28) * density);
            seekBar.setThumb(thumb);
            seekBar.setSplitTrack(false);
            seekBar.setMinimumHeight(ios ? 44 * density : 48 * density);
            seekBar.setPadding(ios ? 14 * density : 8 * density, 0,
                    ios ? 14 * density : 8 * density, 0);
            return;
        }
        if (view instanceof Button button) {
            GradientDrawable face = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    liquid ? new int[]{0xEFFFFFFF, 0xBFE3F1FF}
                            : new int[]{0xFF1687FF, 0xFF006BE5});
            face.setCornerRadius((liquid ? 26 : 12) * density);
            if (liquid) face.setStroke(density, 0xD9FFFFFF);
            Drawable background = new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), face, null);
            button.setBackground(background);
            button.setTextColor(liquid ? 0xFF17436F : Color.WHITE);
            button.setAllCaps(false);
            button.setMinHeight((liquid ? 48 : 44) * density);
            button.setElevation((liquid ? 5 : 1) * density);
            return;
        }
        if (view instanceof Switch switchView && ios) {
            GradientDrawable track = new GradientDrawable();
            track.setShape(GradientDrawable.RECTANGLE);
            track.setCornerRadius(20 * density);
            track.setColor(liquid ? 0x99D7E9FA : 0xFFE5E5EA);
            GradientDrawable thumb = new GradientDrawable();
            thumb.setShape(GradientDrawable.OVAL);
            thumb.setColor(Color.WHITE);
            thumb.setStroke(density, liquid ? 0xCCFFFFFF : 0xFFE5E5EA);
            thumb.setSize(26 * density, 26 * density);
            switchView.setTrackDrawable(track);
            switchView.setThumbDrawable(thumb);
            switchView.setShowText(false);
            switchView.setMinHeight(44 * density);
            switchView.setThumbTintList(null);
            switchView.setTrackTintList(null);
            return;
        }
        if (view instanceof CompoundButton compound && ios) {
            compound.setButtonTintList(ColorStateList.valueOf(
                    liquid ? Color.rgb(76, 145, 232) : Color.rgb(0, 122, 255)));
        }
        if (view instanceof TabLayout tabs && liquid) {
            tabs.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xEFFFFFFF, 0xBFE7F2FF}));
            tabs.setSelectedTabIndicatorColor(0xFF4C91E8);
            tabs.setTabIndicatorFullWidth(false);
        }
        if (view instanceof EditText editText && ios) {
            GradientDrawable field = new GradientDrawable();
            field.setColor(liquid ? 0xBFFFFFFF : 0xFFF2F2F7);
            field.setCornerRadius((liquid ? 18 : 10) * density);
            field.setStroke(density, liquid ? 0xBFFFFFFF : 0xFFE0E0E5);
            editText.setBackground(field);
            editText.setPadding(14 * density, 0, 14 * density, 0);
            editText.setTextColor(0xFF1C1C1E);
            editText.setHintTextColor(0xFF8E8E93);
            editText.setMinHeight((liquid ? 50 : 44) * density);
            return;
        }
        if (view instanceof CardView card && ios) {
            card.setRadius((liquid ? 24 : 14) * density);
            card.setCardElevation((liquid ? 2 : 0) * density);
            card.setCardBackgroundColor(liquid ? 0xBFEAF4FF : 0xFFF2F2F7);
        }
        if (view instanceof TextView text && ios) {
            text.setTextSize(liquid ? 16 : 17);
            text.setTextColor(0xFF1C1C1E);
        }
    }

    private static void append(StringBuilder out, String name, String value) {
        if (out.length() > 0) out.append(' ');
        out.append(name).append("=\"")
                .append(value.replace("&", "&amp;").replace("\"", "&quot;"))
                .append("\"");
    }

    private static String localSource(Context c, String source) {
        if ("Apple Liquid Glass · iOS 27".equals(source)) return "iOS 27 · Liquid Glass";
        if ("Apple HIG · iOS 18".equals(source)) return "iOS 18";
        if ("Microsoft Fluent 2".equals(source)) return "Fluent 2";
        if ("Layout primitives".equals(source)) return "Макет";
        return source;
    }

    private static String defaultText(Context c, String type) {
        if (!"ru".equals(c.getResources().getConfiguration().getLocales().get(0).getLanguage()))
            return ComponentCatalog.defaultText(type);
        switch (type) {
            case "Text": return "Ваш текст";
            case "Heading": return "Заголовок";
            case "Button": return "Продолжить";
            case "Text Field": return "Введите текст";
            case "Text Area": return "Напишите сообщение";
            case "Password Field": return "Пароль";
            case "Number Input": return "0";
            case "Search Field": return "Поиск";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Вариант";
            case "Slider": return "Ползунок";
            case "Stepper": return "1";
            case "Tabs": return "Главная";
            case "Card": return "Карточка";
            case "Image": return "Изображение";
            default: return ComponentCatalog.defaultText(type);
        }
    }

    private static String localComponent(Context c, String type) {
        if (!"ru".equals(c.getResources().getConfiguration().getLocales().get(0).getLanguage()))
            return type;
        switch (type) {
            case "Text": return "Текст";
            case "Heading": return "Заголовок";
            case "Icon": return "Значок";
            case "Button": return "Кнопка";
            case "Icon Button": return "Кнопка со значком";
            case "Floating Action Button": return "Плавающая кнопка";
            case "Text Field": return "Текстовое поле";
            case "Text Area": return "Многострочное поле";
            case "Password Field": return "Поле пароля";
            case "Number Input": return "Числовое поле";
            case "Search Field": return "Поиск";
            case "Dropdown": return "Выпадающий список";
            case "Select": return "Выбор";
            case "Combobox": return "Комбинированный список";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Радиокнопка";
            case "Slider": return "Ползунок";
            case "Stepper": return "Счётчик";
            case "Segmented Control": return "Сегментированный переключатель";
            case "Tabs": return "Вкладки";
            case "Card": return "Карточка";
            case "List Item": return "Элемент списка";
            case "Accordion": return "Аккордеон";
            case "Chip": return "Чип";
            case "Badge": return "Метка";
            case "Avatar": return "Аватар";
            case "Progress": return "Прогресс";
            case "Circular Progress": return "Круговой индикатор";
            case "Spinner": return "Загрузка";
            case "Skeleton": return "Скелетон";
            case "Divider": return "Разделитель";
            case "Top App Bar": return "Верхняя панель";
            case "Bottom App Bar": return "Нижняя панель";
            case "Bottom Navigation": return "Нижняя навигация";
            case "Navigation Rail": return "Боковая навигация";
            case "Dialog": return "Диалог";
            case "Bottom Sheet": return "Нижняя панель";
            case "Alert": return "Уведомление";
            case "Toast": return "Сообщение";
            case "Tooltip": return "Подсказка";
            case "Menu": return "Меню";
            case "Breadcrumb": return "Навигационная цепочка";
            case "Pagination": return "Пагинация";
            case "Table": return "Таблица";
            case "Date Picker": return "Выбор даты";
            case "Time Picker": return "Выбор времени";
            case "Calendar": return "Календарь";
            case "Image": return "Изображение";
            case "Carousel": return "Карусель";
            case "File Upload": return "Загрузка файла";
            case "Tree": return "Дерево";
            case "Row": return "Строка";
            case "Column": return "Столбец";
            case "Container": return "Контейнер";
            case "Spacer": return "Пустое пространство";
            default: return type;
        }
    }
}
