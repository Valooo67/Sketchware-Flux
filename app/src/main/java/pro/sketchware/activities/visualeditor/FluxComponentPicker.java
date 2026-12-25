package pro.sketchware.activities.visualeditor;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ViewEditor;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import pro.sketchware.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Adds Flux design-system components to the regular Sketchware View Editor palette.
 * Dropped components are ordinary project ViewBeans, so the existing canvas and
 * bottom property inspector continue to work.
 */
public final class FluxComponentPicker {
    private static final String PREFS = "flux_component_palette";
    private static final int MAX_SAVED_ITEMS = 160;

    private FluxComponentPicker() {}

    public static void show(FragmentActivity activity, String projectId,
            String projectFileName, Runnable onPaletteChanged) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(activity, 18), dp(activity, 14),
                dp(activity, 18), dp(activity, 12));
        panel.setBackgroundColor(colorAttr(activity,
                com.google.android.material.R.attr.colorSurface, Color.WHITE));

        TextView heading = label(activity, activity.getString(R.string.flux_components_title),
                20, colorAttr(activity,
                        com.google.android.material.R.attr.colorOnSurface, 0xff20242c));
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(heading, lp(activity, -1, 34));

        TextView hint = label(activity,
                activity.getString(R.string.flux_components_hint), 12,
                colorAttr(activity, com.google.android.material.R.attr.colorOnSurfaceVariant,
                        0xff68758a));
        panel.addView(hint, lp(activity, -1, 38));

        EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setHint(activity.getString(R.string.flux_components_search));
        search.setPadding(dp(activity, 12), 0, dp(activity, 12), 0);
        search.setBackground(roundRect(activity,
                colorAttr(activity, com.google.android.material.R.attr.colorSurfaceVariant,
                        0xffeef1f6), 12));
        panel.addView(search, lp(activity, -1, 46));

        HorizontalScrollView filters = new HorizontalScrollView(activity);
        filters.setHorizontalScrollBarEnabled(false);
        LinearLayout filterRow = new LinearLayout(activity);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);
        filterRow.setPadding(0, dp(activity, 7), 0, dp(activity, 7));
        filters.addView(filterRow);
        panel.addView(filters, lp(activity, -1, 48));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        final String[] activeSource = {"Material 3"};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> populateList(activity, list, activeSource[0],
                search.getText().toString(), projectId, projectFileName,
                dialog, onPaletteChanged);

        for (String source : ComponentCatalog.BROWSE_FILTERS) {
            TextView chip = label(activity, shortSource(activity, source), 11,
                    source.equals(activeSource[0]) ? Color.WHITE
                            : colorAttr(activity,
                                    com.google.android.material.R.attr.colorOnSurface,
                                    0xff20242c));
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(activity, 11), 0, dp(activity, 11), 0);
            chip.setBackground(roundRect(activity,
                    source.equals(activeSource[0])
                            ? colorAttr(activity,
                                    androidx.appcompat.R.attr.colorPrimary,
                                    0xff315f9d)
                            : colorAttr(activity,
                                    com.google.android.material.R.attr.colorSurfaceVariant,
                                    0xffeef1f6), 18));
            LinearLayout.LayoutParams cp = lp(activity, -2, 32);
            cp.rightMargin = dp(activity, 6);
            filterRow.addView(chip, cp);
            chip.setOnClickListener(v -> {
                activeSource[0] = source;
                for (int i = 0; i < filterRow.getChildCount(); i++) {
                    TextView child = (TextView) filterRow.getChildAt(i);
                    boolean selected = shortSource(activity, source).equals(child.getText().toString());
                    child.setTextColor(selected ? Color.WHITE
                            : colorAttr(activity,
                                    com.google.android.material.R.attr.colorOnSurface,
                                    0xff20242c));
                    child.setBackground(roundRect(activity,
                            selected ? colorAttr(activity,
                                    androidx.appcompat.R.attr.colorPrimary,
                                    0xff315f9d)
                                    : colorAttr(activity,
                                            com.google.android.material.R.attr.colorSurfaceVariant,
                                            0xffeef1f6), 18));
                }
                refresh[0].run();
                scroll.smoothScrollTo(0, 0);
            });
        }

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                refresh[0].run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        refresh[0].run();
        dialog.setContentView(panel);
        dialog.show();
        View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottomSheet != null) {
            bottomSheet.getLayoutParams().height =
                    (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.84f);
            bottomSheet.requestLayout();
        }
    }

    /** Recreates the selected component presets whenever the native palette is rebuilt. */
    public static void populatePalette(ViewEditor editor, Context context,
            String projectId, String projectFileName) {
        List<PaletteItem> items = readItems(context, projectId, projectFileName);
        if (items.isEmpty()) return;
        editor.paletteWidget.extraTitle(
                context.getString(R.string.flux_components_title), 1);
        String activeSource = null;
        int position = 0;
        for (PaletteItem item : items) {
            if (!item.source.equals(activeSource)) {
                activeSource = item.source;
                editor.paletteWidget.extraTitle(shortSource(context, activeSource), 1);
            }
            HashMap<String, Object> map = toWidgetMap(context, item, position++);
            editor.createCustomWidget(map);
        }
    }

    /** Offers removal for a Flux palette entry dragged to the native delete target. */
    public static void showPaletteItemActions(FragmentActivity activity,
            String projectId, String projectFileName, int positionTag, Runnable onPaletteChanged) {
        int index = -positionTag - 1;
        List<PaletteItem> items = readItems(activity, projectId, projectFileName);
        if (positionTag >= 0 || index < 0 || index >= items.size()) return;
        PaletteItem item = items.get(index);
        String title = localComponent(activity, item.type) + " · "
                + shortSource(activity, item.source) + " · "
                + localVariant(activity, item.variant);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setMessage(R.string.flux_component_remove_hint)
                .setNegativeButton(R.string.common_word_cancel, null)
                .setPositiveButton(R.string.flux_component_remove, (dialog, which) -> {
                    items.remove(index);
                    writeItems(activity, projectId, projectFileName, items);
                    if (onPaletteChanged != null) onPaletteChanged.run();
                })
                .show();
    }

    private static void populateList(FragmentActivity activity, LinearLayout list,
            String source, String query, String projectId, String projectFileName,
            BottomSheetDialog dialog, Runnable onPaletteChanged) {
        list.removeAllViews();
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries(source, "");
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalizedQuery.isEmpty()) {
            entries.removeIf(entry ->
                    !entry.type.toLowerCase(java.util.Locale.ROOT).contains(normalizedQuery)
                    && !entry.source.toLowerCase(java.util.Locale.ROOT).contains(normalizedQuery)
                    && !entry.category.toLowerCase(java.util.Locale.ROOT).contains(normalizedQuery)
                    && !localComponent(activity, entry.type).toLowerCase(java.util.Locale.ROOT).contains(normalizedQuery)
                    && !localCategory(activity, entry.category).toLowerCase(java.util.Locale.ROOT).contains(normalizedQuery));
        }
        if (entries.isEmpty()) {
            TextView empty = label(activity,
                    activity.getString(R.string.flux_components_empty), 13,
                    colorAttr(activity,
                            com.google.android.material.R.attr.colorOnSurfaceVariant,
                            0xff68758a));
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, lp(activity, -1, 76));
            return;
        }

        String lastCategory = "";
        for (ComponentCatalog.Entry entry : entries) {
            if (!entry.category.equals(lastCategory)) {
                lastCategory = entry.category;
                TextView category = label(activity, localCategory(activity, lastCategory),
                        10, colorAttr(activity,
                                com.google.android.material.R.attr.colorOnSurfaceVariant,
                                0xff68758a));
                category.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                category.setPadding(dp(activity, 3), dp(activity, 9), 0, dp(activity, 3));
                list.addView(category, lp(activity, -1, 27));
            }

            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 10), dp(activity, 6),
                    dp(activity, 10), dp(activity, 6));
            row.setBackground(roundRect(activity,
                    colorAttr(activity,
                            com.google.android.material.R.attr.colorSurfaceVariant,
                            0xffeef1f6), 12));

            LinearLayout copy = new LinearLayout(activity);
            copy.setOrientation(LinearLayout.VERTICAL);
            TextView name = label(activity, localComponent(activity, entry.type),
                    14, colorAttr(activity,
                            com.google.android.material.R.attr.colorOnSurface,
                            0xff20242c));
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            copy.addView(name, lp(activity, -1, 24));
            copy.addView(label(activity, shortSource(activity, entry.source), 10,
                    colorAttr(activity,
                            com.google.android.material.R.attr.colorOnSurfaceVariant,
                            0xff68758a)), lp(activity, -1, 18));
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));

            if (!"All".equals(source) && entry.hasPreview) {
                String variant = ComponentCatalog.getVariants(entry.source, entry.type).get(0);
                View preview = ComponentRenderer.render(activity, entry.source, entry.type,
                        defaultText(activity, entry.type), variant, "None", null);
                preview.setClickable(false);
                preview.setFocusable(false);
                FrameLayout previewHost = new FrameLayout(activity);
                previewHost.setMinimumWidth(dp(activity, 100));
                previewHost.addView(preview, new FrameLayout.LayoutParams(
                        dp(activity, 96), "Image".equals(entry.type)
                                ? dp(activity, 48) : -2, Gravity.CENTER));
                row.addView(previewHost, lp(activity, 104, 52));
            }

            LinearLayout.LayoutParams rp = lp(activity, -1, -2);
            rp.bottomMargin = dp(activity, 5);
            list.addView(row, rp);
            row.setOnClickListener(v -> chooseVariant(activity, entry,
                    projectId, projectFileName, dialog, onPaletteChanged));
        }
    }

    private static void chooseVariant(FragmentActivity activity,
            ComponentCatalog.Entry entry, String projectId, String projectFileName,
            BottomSheetDialog dialog, Runnable onPaletteChanged) {
        List<String> variants = ComponentCatalog.getVariants(entry.source, entry.type);
        String[] options = variants.toArray(new String[0]);
        if ("ru".equals(activity.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            for (int i = 0; i < options.length; i++) options[i] = localVariant(activity, options[i]);
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(localComponent(activity, entry.type))
                .setItems(options, (d, which) -> {
                    String selectedVariant = variants.get(which);
                    PaletteItem item = new PaletteItem(entry.source, entry.type, selectedVariant);
                    addItem(activity, projectId, projectFileName, item);
                    if (onPaletteChanged != null) onPaletteChanged.run();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private static void addItem(Context context, String projectId,
            String projectFileName, PaletteItem item) {
        List<PaletteItem> items = readItems(context, projectId, projectFileName);
        for (PaletteItem existing : items) {
            if (existing.key().equals(item.key())) return;
        }
        if (items.size() >= MAX_SAVED_ITEMS) return;
        items.add(item);
        writeItems(context, projectId, projectFileName, items);
    }

    private static void writeItems(Context context, String projectId,
            String projectFileName, List<PaletteItem> items) {
        JSONArray array = new JSONArray();
        for (PaletteItem value : items) {
            JSONObject object = new JSONObject();
            try {
                object.put("source", value.source);
                object.put("type", value.type);
                object.put("variant", value.variant);
                array.put(object);
            } catch (JSONException ignored) {
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(preferenceKey(projectId, projectFileName), array.toString())
                .apply();
    }

    private static List<PaletteItem> readItems(Context context,
            String projectId, String projectFileName) {
        List<PaletteItem> result = new ArrayList<>();
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(preferenceKey(projectId, projectFileName), "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length() && i < MAX_SAVED_ITEMS; i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) continue;
                String source = object.optString("source");
                String type = object.optString("type");
                String variant = object.optString("variant", "Default");
                if (!ComponentCatalog.isKnownSource(source) || type.isEmpty()) continue;
                result.add(new PaletteItem(source, type, variant));
            }
        } catch (JSONException ignored) {
        }
        return result;
    }

    private static HashMap<String, Object> toWidgetMap(Context context, PaletteItem item, int position) {
        String className = viewClassFor(item.type);
        int type = ViewBean.getViewTypeByTypeName(className);
        HashMap<String, Object> map = new HashMap<>();
        map.put("Class", "Flux Components");
        map.put("title", localComponent(context, item.type) + " · " + shortSource(context, item.source)
                + " · " + localVariant(context, item.variant));
        map.put("name", className);
        map.put("componentText", defaultText(context, item.type));
        map.put("type", type);
        map.put("position", -position - 1);
        map.put("inject", buildInject(item, className));
        return map;
    }

    private static String viewClassFor(String component) {
        switch (component) {
            case "Text": case "Heading": case "List Item": case "Badge":
            case "Alert": case "Tooltip": case "Toast": case "Skeleton":
            case "Divider": case "Breadcrumb": case "Pagination":
                return "TextView";
            case "Icon": case "Image": case "Avatar":
                return "ImageView";
            case "Button": case "Icon Button": case "Floating Action Button":
            case "Menu": case "File Upload": case "Dialog": case "Bottom Sheet":
                return "MaterialButton";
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

    private static String buildInject(PaletteItem item, String className) {
        StringBuilder inject = new StringBuilder();
        append(inject, "android:tag", "flux|" + item.source + "|" + item.type + "|" + item.variant);
        boolean materialButton = "MaterialButton".equals(className);
        boolean input = "EditText".equals(className);
        boolean text = "TextView".equals(className);
        boolean darkBlue = "IBM Carbon".equals(item.source) || "Ant Design".equals(item.source)
                || "Microsoft Fluent 2".equals(item.source);
        String primary = "Material 3".equals(item.source) ? "?attr/colorPrimary"
                : "Apple HIG · iOS 18".equals(item.source) ? "#007AFF"
                : "Microsoft Fluent 2".equals(item.source) ? "#0F6CBD"
                : "IBM Carbon".equals(item.source) ? "#0F62FE"
                : "Ant Design".equals(item.source) ? "#1677FF" : "#6750A4";

        if (materialButton) {
            int height = "Apple HIG · iOS 18".equals(item.source) ? 44
                    : "IBM Carbon".equals(item.source) ? 48
                    : "Microsoft Fluent 2".equals(item.source)
                        || "Ant Design".equals(item.source) ? 32
                        : "Material 2".equals(item.source) ? 36 : 40;
            int radius = "IBM Carbon".equals(item.source) ? 0
                    : "Apple HIG · iOS 18".equals(item.source) ? 10
                    : "Microsoft Fluent 2".equals(item.source) ? 4
                    : "Ant Design".equals(item.source) ? 6
                    : "Material 2".equals(item.source) ? 4 : 20;
            append(inject, "android:minHeight", height + "dp");
            append(inject, "android:insetTop", "0dp");
            append(inject, "android:insetBottom", "0dp");
            append(inject, "android:textAllCaps", "false");
            append(inject, "android:backgroundTint", primary);
            append(inject, "app:cornerRadius", radius + "dp");
        } else if (input) {
            int height = "Apple HIG · iOS 18".equals(item.source) ? 44
                    : "Microsoft Fluent 2".equals(item.source)
                        || "Ant Design".equals(item.source) ? 32
                        : "IBM Carbon".equals(item.source) ? 40
                        : "Material 2".equals(item.source) ? 56 : 56;
            append(inject, "android:minHeight", height + "dp");
            append(inject, "android:paddingLeft", "12dp");
            append(inject, "android:paddingRight", "12dp");
            append(inject, "android:backgroundTint", primary);
        } else if ("Switch".equals(className) || "CheckBox".equals(className)
                || "RadioButton".equals(className)) {
            append(inject, "android:minHeight",
                    "Apple HIG · iOS 18".equals(item.source) ? "44dp" : "48dp");
            append(inject, "android:buttonTint", primary);
        } else if ("SeekBar".equals(className)) {
            append(inject, "android:minHeight", "48dp");
            append(inject, "android:progressTint", primary);
            append(inject, "android:thumbTint", primary);
        } else if ("CardView".equals(className)) {
            int radius = "IBM Carbon".equals(item.source) ? 0
                    : "Apple HIG · iOS 18".equals(item.source) ? 14
                    : "Microsoft Fluent 2".equals(item.source)
                        || "Ant Design".equals(item.source) ? 8
                        : "Material 2".equals(item.source) ? 4 : 12;
            append(inject, "app:cardCornerRadius", radius + "dp");
            append(inject, "app:cardElevation", "2dp");
        } else if (text) {
            int size = "Apple HIG · iOS 18".equals(item.source) ? 17
                    : "IBM Carbon".equals(item.source) ? 14 : 14;
            append(inject, "android:textSize", size + "sp");
        } else if ("ImageView".equals(className)) {
            append(inject, "android:contentDescription", item.type);
            append(inject, "android:scaleType", "centerInside");
        } else if ("ProgressBar".equals(className)) {
            append(inject, "android:indeterminateTint", primary);
            append(inject, "android:progressTint", primary);
        }

        return inject.toString();
    }

    private static void append(StringBuilder target, String name, String value) {
        if (target.length() > 0) target.append(' ');
        target.append(name).append("=\"")
                .append(value.replace("&", "&amp;").replace("\"", "&quot;"))
                .append("\"");
    }

    private static String preferenceKey(String projectId, String fileName) {
        return "palette:" + String.valueOf(projectId) + ":" + String.valueOf(fileName);
    }

    private static String shortSource(Context context, String source) {
        if ("Apple HIG · iOS 18".equals(source)) return "iOS 18";
        if ("Microsoft Fluent 2".equals(source)) return "Fluent 2";
        if ("Layout primitives".equals(source)
                && "ru".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return "Макет";
        }
        if ("Layout primitives".equals(source)) return "Layout";
        return source;
    }

    private static String defaultText(Context context, String type) {
        if (!"ru".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return ComponentCatalog.defaultText(type);
        }
        switch (type) {
            case "Text": return "Ваш текст";
            case "Heading": return "Заголовок раздела";
            case "Button": return "Продолжить";
            case "Icon Button": case "Floating Action Button": return "Добавить";
            case "Text Field": return "Введите текст";
            case "Text Area": return "Напишите сообщение";
            case "Password Field": return "Пароль";
            case "Number Input": return "0";
            case "Search Field": return "Поиск";
            case "Dropdown": case "Select": case "Combobox": return "Выберите вариант";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Вариант";
            case "Slider": return "Ползунок";
            case "Stepper": return "1";
            case "Segmented Control": return "День";
            case "Tabs": return "Главная";
            case "Card": return "Заголовок карточки";
            case "List Item": return "Элемент списка";
            case "Accordion": return "Дополнительная информация";
            case "Chip": return "Фильтр";
            case "Badge": return "Новое";
            case "Avatar": return "АВ";
            case "Progress": return "Прогресс";
            case "Circular Progress": case "Spinner": return "Загрузка";
            case "Skeleton": return "Загрузка содержимого";
            case "Alert": return "Важная информация";
            case "Dialog": return "Открыть диалог";
            case "Bottom Sheet": return "Открыть нижнюю панель";
            case "Toast": return "Изменения сохранены";
            case "Tooltip": return "Подробнее";
            case "Menu": return "Меню";
            case "Breadcrumb": return "Главная";
            case "Pagination": return "1";
            case "Table": return "Таблица";
            case "Date Picker": return "Выбрать дату";
            case "Time Picker": return "Выбрать время";
            case "Calendar": return "Открыть календарь";
            case "Image": return "Изображение";
            case "Carousel": return "Рекомендуемое";
            case "File Upload": return "Выбрать файл";
            case "Tree": return "Корневой элемент";
            case "Row": return "Строка";
            case "Column": return "Столбец";
            case "Container": return "Контейнер";
            case "Spacer": return "Пустое пространство";
            case "Top App Bar": return "Заголовок страницы";
            case "Bottom App Bar": return "Действия";
            case "Bottom Navigation": return "Главная";
            case "Navigation Rail": return "Навигация";
            default: return ComponentCatalog.defaultText(type);
        }
    }

    private static String localCategory(Context context, String category) {
        if (!"ru".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return category;
        }
        switch (category) {
            case "Actions": return "Действия";
            case "Input": return "Ввод";
            case "Navigation": return "Навигация";
            case "Feedback": return "Обратная связь";
            case "Layout": return "Макет";
            case "Data": return "Данные";
            case "Content": return "Содержимое";
            default: return category;
        }
    }

    private static String localComponent(Context context, String component) {
        if (!"ru".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return component;
        }
        switch (component) {
            case "Text": return "Текст";
            case "Heading": return "Заголовок";
            case "Icon": return "Значок";
            case "Button": return "Кнопка";
            case "Icon Button": return "Кнопка со значком";
            case "Floating Action Button": return "Плавающая кнопка действия";
            case "Text Field": return "Текстовое поле";
            case "Text Area": return "Многострочное поле";
            case "Password Field": return "Поле пароля";
            case "Number Input": return "Числовое поле";
            case "Search Field": return "Поле поиска";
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
            case "Progress": return "Индикатор прогресса";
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
            default: return component;
        }
    }

    private static String localVariant(Context context, String variant) {
        if (!"ru".equals(context.getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return variant;
        }
        switch (variant) {
            case "Default": return "По умолчанию";
            case "Filled": return "Залитый";
            case "Outlined": return "Контурный";
            case "Underlined": case "Underline": return "Подчёркнутый";
            case "Rounded": return "Скруглённый";
            case "Gray": return "Серый";
            case "Tinted": return "Тонированный";
            case "Plain": return "Простой";
            case "Primary": return "Основной";
            case "Secondary": return "Дополнительный";
            case "Subtle": return "Ненавязчивый";
            case "Transparent": return "Прозрачный";
            case "Tertiary": return "Третичный";
            case "Ghost": return "Призрачный";
            case "Danger": return "Опасный";
            case "Dashed": return "Пунктирный";
            case "Text": return "Текстовый";
            case "Link": return "Ссылка";
            case "Elevated": return "Приподнятый";
            case "Tonal": return "Тональный";
            case "Inset": return "Встроенный";
            case "Outline": return "Контур";
            case "Fluid": return "Плавный";
            case "Borderless": return "Без границ";
            case "Line": return "Линия";
            case "Pill": return "Капсула";
            case "Segmented": return "Сегментированный";
            case "Grouped": return "Сгруппированный";
            case "Hoverable": return "С наведением";
            case "Checkable": return "Выбираемый";
            case "Closable": return "Закрываемый";
            case "Action": return "Действие";
            case "Filter": return "Фильтр";
            case "Choice": return "Вариант выбора";
            case "Input": return "Ввод";
            case "Tag": return "Тег";
            case "Selection": return "Выбор";
            case "Suggestion": return "Предложение";
            case "Single line": return "Одна строка";
            case "Two lines": return "Две строки";
            case "Three lines": return "Три строки";
            case "One line": return "Одна строка";
            case "Meta": return "Метаданные";
            case "Actions": return "Действия";
            case "Selectable": return "Выбираемый";
            case "Crop": return "Обрезка";
            case "Fit": return "Вписать";
            case "Center": return "По центру";
            case "Stretch": return "Растянуть";
            case "Collapsed": return "Свернутый";
            case "Expanded": return "Развернутый";
            default: return variant;
        }
    }

    private static String localFilter(Context context, String source) {
        return shortSource(context, source);
    }

    private static int colorAttr(Context context, int attribute, int fallback) {
        android.util.TypedValue value = new android.util.TypedValue();
        if (!context.getTheme().resolveAttribute(attribute, value, true)) return fallback;
        if (value.resourceId != 0) {
            try {
                return androidx.core.content.ContextCompat.getColor(context, value.resourceId);
            } catch (Exception ignored) {
                return fallback;
            }
        }
        return value.data;
    }

    private static GradientDrawable roundRect(Context context, int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radius));
        return drawable;
    }

    private static TextView label(Context context, String value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private static LinearLayout.LayoutParams lp(Context context, int width, int height) {
        return new LinearLayout.LayoutParams(
                width < 0 ? width : dp(context, width),
                height < 0 ? height : dp(context, height));
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static final class PaletteItem {
        final String source;
        final String type;
        final String variant;
        PaletteItem(String source, String type, String variant) {
            this.source = source;
            this.type = type;
            this.variant = variant;
        }
        String key() {
            return source + "::" + type + "::" + variant;
        }
    }
}
