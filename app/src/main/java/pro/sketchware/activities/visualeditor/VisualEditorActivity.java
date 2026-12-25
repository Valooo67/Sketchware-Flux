package pro.sketchware.activities.visualeditor;

import pro.sketchware.R;

import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.graphics.Outline;
import android.view.Window;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import eightbitlab.com.blurview.BlurView;
import pro.sketchware.utility.theme.ThemeManager;
import pro.sketchware.utility.theme.FrostedGlassStyler;
import eightbitlab.com.blurview.BlurTarget;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.io.ByteArrayOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Mobile-first Visual Editor.
 *
 * The component library is a set of independent sources. A component keeps
 * the source it came from after insertion, so mixed-system screens are normal.
 */
public class VisualEditorActivity extends AppCompatActivity {
    private static final String PREFS = "flux_visual_editor";
    private static final String DOCUMENT_FORMAT = "flux.visual.document";
    private static final int MAX_MANIFEST_BYTES = 5 * 1024 * 1024;
    private static final int MAX_IMAGE_BYTES = 10 * 1024 * 1024;
    private static final int MAX_TOTAL_IMAGE_BYTES = 30 * 1024 * 1024;
    private static final int MAX_ARCHIVE_ENTRIES = 110;

    private final List<Node> nodes = new ArrayList<>();
    private int nextId = 1;
    private boolean showElementPreviews = true;
    private boolean testMode;
    private boolean frostedAppearance;
    private int uiBackground;
    private int uiSurface;
    private int uiSurfaceVariant;
    private int uiOnSurface;
    private int uiOnSurfaceVariant;
    private int uiPrimary;
    private int uiOutline;
    private int uiError;

    private BlurTarget blurTarget;
    private LinearLayout canvas;
    private TextView previewLabel;
    private TextView layersButton;
    private TextView propertiesButton;
    private Node selected;
    private Node pendingImageNode;
    private final Deque<String> undoHistory = new ArrayDeque<>();
    private final Deque<String> redoHistory = new ArrayDeque<>();
    private String lastSavedSnapshot;
    private TextView undoButton;
    private TextView redoButton;
    private String projectId;
    private String projectFileName;

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/zip"),
                    this::writeExportedDocument);
    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    this::readImportedDocument);

    private final ActivityResultLauncher<String[]> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                Node target = pendingImageNode;
                pendingImageNode = null;
                if (uri == null || target == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                    // The current activity may still read the temporary picker grant.
                }
                target.imageUri = uri.toString();
                saveDocument();
                renderCanvas();
            });

    private static final class Node {
        final int id;
        final String source;
        final String type;
        String text;
        String imageUri = "";
        String variant;
        String treatment;
        boolean enabled = true;
        boolean initialChecked;
        int progressValue;
        float fontSizeSp;
        String fontFamily = "";
        float letterSpacingEm = -999f;
        float lineHeightSp = -1f;
        boolean italic;
        int textColor = Color.TRANSPARENT;
        int paddingDp = -1;
        int minimumHeightDp = -1;
        int widthMode;
        int cornerRadiusDp = -1;
        int fontWeight;
        int textAlignment;
        int layoutGapDp = -1;
        int innerPaddingDp = -1;
        int layoutAlignment;
        String backgroundColorHex = "";
        String gradientEndColorHex = "";
        String borderColorHex = "";
        int borderWidthDp = -1;
        int elevationDp = -1;
        Node parent;
        final List<Node> children = new ArrayList<>();

        Node(int id, String source, String type) {
            this.id = id;
            this.source = source;
            this.type = type;
            this.text = ComponentCatalog.defaultText(type);
            this.widthMode = ComponentCatalog.prefersWrapContent(type) ? 1 : 0;
            List<String> variants = ComponentCatalog.getVariants(source, type);
            this.variant = variants.isEmpty() ? "Default" : variants.get(0);
            this.treatment = "None";
            this.initialChecked = "Checkbox".equals(type) || "Radio Button".equals(type);
            this.progressValue = "Slider".equals(type) ? 58 : 62;
        }

        String displayName() {
            return source + " · " + type;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle state) {
        ThemeManager.applyAppearance(this);
        super.onCreate(state);
        projectId = getIntent().getStringExtra("sc_id");
        projectFileName = getIntent().getStringExtra("project_file_name");
        if (projectId == null || projectId.trim().isEmpty()) {
            finish();
            return;
        }
        if (projectFileName == null || projectFileName.trim().isEmpty()) {
            projectFileName = "main.xml";
        }
        frostedAppearance = ThemeManager.getAppearance(this)
                == ThemeManager.APPEARANCE_FROSTED_GLASS;
        resolveEditorColors();
        getWindow().setStatusBarColor(uiBackground);
        getWindow().setNavigationBarColor(uiBackground);
        boolean lightChrome = (Color.red(uiBackground) * 299
                + Color.green(uiBackground) * 587 + Color.blue(uiBackground) * 114) / 1000 > 150;
        getWindow().getDecorView().setSystemUiVisibility(lightChrome
                ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                : 0);
        showElementPreviews = editorPreferences()
                .getBoolean("show_element_previews", true);
        restoreDocument();
        lastSavedSnapshot = currentSnapshot();
        buildScreen();
    }

    private int themeColor(int attribute, int fallback) {
        TypedValue value = new TypedValue();
        if (!getTheme().resolveAttribute(attribute, value, true)) return fallback;
        if (value.resourceId != 0) {
            try {
                return androidx.core.content.ContextCompat.getColor(this, value.resourceId);
            } catch (Exception ignored) {
                return fallback;
            }
        }
        return value.data;
    }

    private void resolveEditorColors() {
        uiBackground = themeColor(com.google.android.material.R.attr.colorSurface, 0xfff4f6fa);
        uiSurface = themeColor(com.google.android.material.R.attr.colorSurface, 0xffffffff);
        uiSurfaceVariant = themeColor(com.google.android.material.R.attr.colorSurfaceVariant, 0xffeef1f6);
        uiOnSurface = themeColor(com.google.android.material.R.attr.colorOnSurface, 0xff20242c);
        uiOnSurfaceVariant = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xff68758a);
        uiPrimary = themeColor(com.google.android.material.R.attr.colorPrimary, 0xff315f9d);
        uiOutline = themeColor(com.google.android.material.R.attr.colorOutline, 0xffdce2eb);
        uiError = 0xffb3261e;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(localize(value));
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private String localize(String value) {
        if (!"ru".equals(getResources().getConfiguration().getLocales().get(0).getLanguage())) {
            return value;
        }
        if (value.startsWith("Visual Editor  ·  ")) {
            return "Визуальный редактор  ·  " + value.substring("Visual Editor  ·  ".length());
        }
        if (value.startsWith("Adding a component inside ")) {
            return "Добавление компонента внутрь " + value.substring("Adding a component inside ".length());
        }
        if (value.startsWith("Adding a sibling inside ")) {
            return "Добавление соседнего компонента внутрь " + value.substring("Adding a sibling inside ".length());
        }
        switch (value) {
            case "Add components from the library below": return "Добавьте компоненты из библиотеки ниже";
            case "Background color · blank = source default": return "Цвет фона · пусто = цвет системы";
            case "Border color": return "Цвет границы";
            case "Border width · dp (-1 = automatic)": return "Толщина границы · dp (-1 = автоматически)";
            case "Child gap · dp (-1 = automatic)": return "Расстояние между дочерними элементами · dp (-1 = автоматически)";
            case "Children alignment": return "Выравнивание дочерних элементов";
            case "Clip radius · dp (-1 = source)": return "Радиус обрезки · dp (-1 = системный)";
            case "Component variant": return "Вариант компонента";
            case "Container width": return "Ширина контейнера";
            case "Divider color": return "Цвет разделителя";
            case "Elevation · dp (-1 = source default)": return "Высота · dp (-1 = системная)";
            case "Font family": return "Семейство шрифта";
            case "Font size · sp (0 = source default)": return "Размер шрифта · sp (0 = системный)";
            case "Font weight": return "Насыщенность шрифта";
            case "Gradient end color · blank = solid": return "Конечный цвет градиента · пусто = сплошной";
            case "Height · dp (-1 = default)": return "Высота · dp (-1 = по умолчанию)";
            case "Inner padding · dp (-1 = source default)": return "Внутренний отступ · dp (-1 = системный)";
            case "Layout & shape": return "Макет и форма";
            case "Letter spacing · em (blank = source default)": return "Межбуквенный интервал · em (пусто = системный)";
            case "Line height · sp (blank = source default)": return "Высота строки · sp (пусто = системная)";
            case "Minimum height · dp": return "Минимальная высота · dp";
            case "Minimum height · dp (-1 = automatic)": return "Минимальная высота · dp (-1 = автоматически)";
            case "Outer spacing · dp (-1 = default)": return "Внешний отступ · dp (-1 = по умолчанию)";
            case "Surface appearance": return "Внешний вид поверхности";
            case "Text alignment": return "Выравнивание текста";
            case "Visual treatment · this component only": return "Визуальный эффект · только для этого компонента";
            case "Width": return "Ширина";
            case "Add": return "Добавить";
            case "Button": return "Кнопка";
            case "Text": return "Текст";
            case "Heading": return "Заголовок";
            case "Icon Button": return "Кнопка со значком";
            case "Floating Action Button": return "Плавающая кнопка действия";
            case "Text Field": return "Текстовое поле";
            case "Text Area": return "Многострочное поле";
            case "Search Field": return "Поле поиска";
            case "Password Field": return "Поле пароля";
            case "Number Input": return "Числовое поле";
            case "Dropdown": return "Выпадающий список";
            case "Select": return "Выбор";
            case "Combobox": return "Комбинированный список";
            case "Switch": return "Переключатель";
            case "Checkbox": return "Флажок";
            case "Radio Button": return "Переключатель выбора";
            case "Slider": return "Ползунок";
            case "Card": return "Карточка";
            case "List Item": return "Элемент списка";
            case "Chip": return "Чип";
            case "Badge": return "Метка";
            case "Avatar": return "Аватар";
            case "Progress": return "Индикатор прогресса";
            case "Circular Progress": return "Круговой индикатор";
            case "Dialog": return "Диалог";
            case "Bottom Sheet": return "Нижняя панель";
            case "Image": return "Изображение";
            case "Tabs": return "Вкладки";
            case "Segmented Control": return "Сегментированный переключатель";
            case "Accordion": return "Аккордеон";
            case "Alert": return "Уведомление";
            case "Tooltip": return "Подсказка";
            case "Menu": return "Меню";
            case "Pagination": return "Пагинация";
            case "Table": return "Таблица";
            case "Date Picker": return "Выбор даты";
            case "Time Picker": return "Выбор времени";
            case "File Upload": return "Загрузка файла";
            case "Tree": return "Дерево";
            case "Typography": return "Типографика";
            case "Layout": return "Макет";
            case "Inputs": return "Поля ввода";
            case "Actions": return "Действия";
            case "Navigation": return "Навигация";
            case "Feedback": return "Обратная связь";
            case "Data display": return "Отображение данных";
            case "Basics": return "Основное";
            case "Containers": return "Контейнеры";
            case "Visual Editor": return "Визуальный редактор";
            case "Undo": return "Отменить";
            case "Redo": return "Повторить";
            case "Preview": return "Предпросмотр";
            case "Edit": return "Редактировать";
            case "Components": return "Компоненты";
            case "Layers": return "Слои";
            case "Properties": return "Свойства";
            case "Component library": return "Библиотека компонентов";
            case "Search components": return "Поиск компонентов";
            case "No matching components": return "Компоненты не найдены";
            case "Preview off": return "Предпросмотр выключен";
            case "The canvas is empty.": return "Рабочая область пуста.";
            case "Select a component on the canvas or in Layers.":
                return "Выберите компонент на холсте или в списке слоёв.";
            case "Enabled": return "Включён";
            case "Initially on / selected": return "Включён / выбран изначально";
            case "Apply": return "Применить";
            case "Delete component": return "Удалить компонент";
            case "Move up": return "Переместить вверх";
            case "Move down": return "Переместить вниз";
            case "Duplicate": return "Дублировать";
            case "Choose image…": return "Выбрать изображение…";
            case "Remove image": return "Удалить изображение";
            case "No image selected": return "Изображение не выбрано";
            case "Image selected · tap to replace": return "Изображение выбрано · нажмите для замены";
            case "Choose icon": return "Выбрать значок";
            case "Material icon": return "Значок Material";
            case "Icon tint": return "Цвет значка";
            case "Source default": return "По умолчанию системы";
            case "Custom color": return "Свой цвет";
            case "Primary": return "Основной";
            case "Secondary": return "Дополнительный";
            case "On surface": return "Цвет текста поверхности";
            case "Error": return "Ошибка";
            case "Success": return "Успех";
            case "Indicator color": return "Цвет индикатора";
            case "Canvas · mixed component sources": return "Холст · разные дизайн-системы";
            case "Interactive preview · tap controls": return "Интерактивный просмотр · нажимайте элементы";
            case "Each item keeps its own design source.":
                return "Каждый компонент сохраняет свою дизайн-систему.";
            case "Hierarchy": return "Иерархия";
            case "Settings": return "Настройки";
            case "Typography": return "Типографика";
            case "Appearance": return "Внешний вид";
            case "Layout": return "Макет";
            case "Spacing": return "Отступы";
            case "Corner radius": return "Радиус скругления";
            case "Font size": return "Размер шрифта";
            case "Font weight": return "Насыщенность шрифта";
            case "Text color": return "Цвет текста";
            case "Background color": return "Цвет фона";
            case "Border color": return "Цвет границы";
            case "Border width": return "Толщина границы";
            case "Minimum height": return "Минимальная высота";
            case "Padding": return "Внутренний отступ";
            case "Outer spacing": return "Внешний отступ";
            case "Value": return "Значение";
            case "Initial value · 0–100": return "Начальное значение · 0–100";
            case "Choose": return "Выбрать";
            case "Cancel": return "Отмена";
            case "Confirm": return "Подтвердить";
            case "Done": return "Готово";
            default: return value;
        }
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(
                width < 0 ? width : dp(width),
                height < 0 ? height : dp(height));
    }

    private void buildScreen() {
        LinearLayout root = column();
        root.setBackgroundColor(uiBackground);

        blurTarget = new BlurTarget(this);
        blurTarget.addView(root, new ViewGroup.LayoutParams(-1, -1));
        setContentView(blurTarget);
        FrostedGlassStyler.install(this);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(16), 0, dp(12), 0);
        toolbar.setBackgroundColor(frostedAppearance ? Color.TRANSPARENT : uiSurface);

        ImageView back = iconButton(R.drawable.ic_mtrl_arrow_left, "Back");
        toolbar.addView(back, lp(48, 56));
        back.setOnClickListener(v -> finish());

        TextView title = label("Visual Editor  ·  " + projectFileName, 18, uiOnSurface);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, dp(56), 1));

        ImageView settings = iconButton(R.drawable.ic_mtrl_settings, "Editor settings");
        toolbar.addView(settings, lp(48, 48));
        settings.setOnClickListener(v -> showEditorSettings());

        ImageView document = iconButton(R.drawable.ic_mtrl_export, "Import or export");
        toolbar.addView(document, lp(48, 48));
        document.setOnClickListener(v -> showDocumentActions());

        TextView preview = label(testMode ? "Edit" : "Preview", 13, uiPrimary);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(12), 0, dp(12), 0);
        preview.setBackground(shape(uiSurfaceVariant, 18, 0));
        toolbar.addView(preview, lp(-2, 36));
        preview.setOnClickListener(v -> {
            testMode = !testMode;
            preview.setText(testMode ? "Edit" : "Preview");
            if (previewLabel != null) {
                previewLabel.setText(testMode ? "Interactive preview · tap controls" : "Canvas · mixed component sources");
            }
            renderCanvas();
        });
        FrameLayout toolbarHost = new FrameLayout(this);
        if (frostedAppearance) {
            BlurView toolbarBlur = new BlurView(this);
            toolbarBlur.setOverlayColor(0x66f5f8ff);
            toolbarBlur.setBackgroundColor(Color.TRANSPARENT);
            toolbarBlur.setupWith(blurTarget).setBlurRadius(18f);
            toolbarHost.addView(toolbarBlur, new FrameLayout.LayoutParams(-1, -1));
        }
        toolbarHost.addView(toolbar, new FrameLayout.LayoutParams(-1, -1));
        root.addView(toolbarHost, lp(-1, 58));

        previewLabel = label("Canvas · mixed component sources", 12, uiOnSurfaceVariant);
        previewLabel.setPadding(dp(18), 0, dp(12), 0);
        root.addView(previewLabel, lp(-1, 28));

        ScrollView viewport = new ScrollView(this);
        viewport.setFillViewport(true);
        viewport.setClipToPadding(false);
        root.addView(viewport, new LinearLayout.LayoutParams(-1, 0, 1));

        FrameLayout stage = new FrameLayout(this);
        stage.setPadding(dp(16), dp(14), dp(16), dp(18));
        stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xffedf2fa, 0xffe5edf8, 0xfff2eaf3}));
        viewport.addView(stage, new ScrollView.LayoutParams(-1, -2));

        LinearLayout device = column();
        device.setBackground(shape(Color.WHITE, 28, 0xffcbd4e1));
        device.setClipToOutline(true);
        device.setElevation(dp(4));
        device.setPadding(dp(12), dp(12), dp(12), dp(18));
        device.setMinimumHeight(dp(560));
        int deviceWidth = Math.min(dp(390),
                getResources().getDisplayMetrics().widthPixels - dp(56));
        FrameLayout.LayoutParams deviceParams =
                new FrameLayout.LayoutParams(deviceWidth, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        stage.addView(device, deviceParams);

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(7), 0, dp(7), 0);
        TextView clock = label("9:41", 12, 0xff20242c);
        clock.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.addView(clock, new LinearLayout.LayoutParams(0, dp(28), 1));
        LinearLayout statusIcons = new LinearLayout(this);
        statusIcons.setGravity(Gravity.CENTER_VERTICAL);
        statusIcons.addView(iconView(R.drawable.ic_mtrl_wifi, 0xff20242c, "Wi-Fi"), lp(16, 16));
        statusIcons.addView(iconView(R.drawable.ic_mtrl_signal, 0xff20242c, "Signal"), lp(16, 16));
        statusIcons.addView(iconView(R.drawable.ic_mtrl_battery, 0xff20242c, "Battery"), lp(16, 16));
        status.addView(statusIcons);
        device.addView(status, lp(-1, 28));

        TextView appTitle = label("My Application", 20, 0xff20242c);
        appTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        appTitle.setPadding(dp(5), dp(8), dp(5), dp(12));
        device.addView(appTitle, lp(-1, 48));

        canvas = column();
        canvas.setTag("flux_component_preview_canvas");
        canvas.setPadding(dp(5), dp(8), dp(5), dp(12));
        device.addView(canvas, lp(-1, -2));

        View homeBar = new View(this);
        homeBar.setBackground(shape(0xffa4a9b2, 3, 0));
        LinearLayout.LayoutParams homeBarParams = lp(108, 4);
        homeBarParams.gravity = Gravity.CENTER_HORIZONTAL;
        homeBarParams.topMargin = dp(12);
        homeBarParams.bottomMargin = dp(4);
        device.addView(homeBar, homeBarParams);

        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(8), dp(6), dp(8), dp(6));
        dock.setBackgroundColor(frostedAppearance ? Color.TRANSPARENT : uiSurface);
        dock.setElevation(dp(8));

        TextView undo = dockItem(R.drawable.ic_mtrl_undo, "Undo");
        TextView redo = dockItem(R.drawable.ic_mtrl_redo, "Redo");
        undoButton = undo;
        redoButton = redo;
        undo.setContentDescription("Undo last change");
        redo.setContentDescription("Redo last change");
        undo.setOnClickListener(v -> undoDocument());
        redo.setOnClickListener(v -> redoDocument());
        dock.addView(undo, new LinearLayout.LayoutParams(0, dp(56), 1));
        dock.addView(redo, new LinearLayout.LayoutParams(0, dp(56), 1));

        TextView components = dockItem(R.drawable.ic_mtrl_component, "Components");
        TextView layers = dockItem(R.drawable.ic_mtrl_list, "Layers");
        TextView properties = dockItem(R.drawable.ic_mtrl_tune, "Properties");
        dock.addView(components, new LinearLayout.LayoutParams(0, dp(56), 1));
        dock.addView(layers, new LinearLayout.LayoutParams(0, dp(56), 1));
        dock.addView(properties, new LinearLayout.LayoutParams(0, dp(56), 1));
        components.setOnClickListener(v -> showComponentsSheet());
        layers.setOnClickListener(v -> showLayersSheet());
        properties.setOnClickListener(v -> showPropertiesSheet());
        layersButton = layers;
        propertiesButton = properties;
        FrameLayout dockHost = new FrameLayout(this);
        if (frostedAppearance) {
            BlurView dockBlur = new BlurView(this);
            dockBlur.setOverlayColor(0x66f5f8ff);
            dockBlur.setBackgroundColor(Color.TRANSPARENT);
            dockBlur.setupWith(blurTarget).setBlurRadius(18f);
            dockHost.addView(dockBlur, new FrameLayout.LayoutParams(-1, -1));
        }
        dockHost.addView(dock, new FrameLayout.LayoutParams(-1, -1));
        root.addView(dockHost, lp(-1, 68));

        renderCanvas();
        updateHistoryButtons();
    }

    private TextView dockItem(int iconRes, String title) {
        TextView item = label(title, 10, uiOnSurfaceVariant);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(3), dp(4), dp(3), dp(4));
        Drawable icon = getDrawable(iconRes);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(uiOnSurfaceVariant);
            item.setCompoundDrawablesWithIntrinsicBounds(null, icon, null, null);
            item.setCompoundDrawablePadding(dp(3));
        }
        item.setMinHeight(dp(56));
        item.setBackground(shape(uiSurfaceVariant, 12, 0));
        item.setClickable(true);
        item.setFocusable(true);
        return item;
    }

    private ImageView iconView(int drawableRes, int tint, String description) {
        ImageView icon = new ImageView(this);
        icon.setImageResource(drawableRes);
        icon.setColorFilter(tint);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setContentDescription(description);
        return icon;
    }

    private ImageView iconButton(int drawableRes, String description) {
        ImageView button = iconView(drawableRes, uiOnSurface, description);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setClickable(true);
        button.setFocusable(true);
        TypedValue selectable = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,
                selectable, true) && selectable.resourceId != 0) {
            button.setBackgroundResource(selectable.resourceId);
        }
        return button;
    }

    private android.content.SharedPreferences editorPreferences() {
        String project = (projectId == null ? "standalone" : projectId)
                .replaceAll("[^A-Za-z0-9_-]", "_");
        String layout = (projectFileName == null ? "main" : projectFileName)
                .replaceAll("[^A-Za-z0-9_-]", "_");
        String key = PREFS + "_" + Integer.toHexString((project + ":" + layout).hashCode());
        return getSharedPreferences(key, MODE_PRIVATE);
    }

    private boolean isContainerType(String type) {
        return "Row".equals(type) || "Column".equals(type) || "Container".equals(type);
    }

    private void addNode(String source, String type) {
        if (!ComponentCatalog.isKnownSource(source)) return;
        Node node = new Node(nextId++, source, type);
        Node parent = selected == null ? null
                : (isContainerType(selected.type) ? selected : selected.parent);
        if (parent == null) {
            nodes.add(node);
        } else {
            parent.children.add(node);
            node.parent = parent;
        }
        selected = node;
        saveDocument();
        renderCanvas();
    }

    private List<Node> siblingsOf(Node node) {
        return node.parent == null ? nodes : node.parent.children;
    }

    private void moveNode(Node node, int direction) {
        List<Node> siblings = siblingsOf(node);
        int current = siblings.indexOf(node);
        int target = current + direction;
        if (current < 0 || target < 0 || target >= siblings.size()) return;
        Collections.swap(siblings, current, target);
        selected = node;
        saveDocument();
        renderCanvas();
    }

    private Node copySubtree(Node original, Node parent) {
        Node copy = new Node(nextId++, original.source, original.type);
        copy.parent = parent;
        copy.text = original.text;
        copy.imageUri = original.imageUri;
        copy.variant = original.variant;
        copy.treatment = original.treatment;
        copy.enabled = original.enabled;
        copy.initialChecked = original.initialChecked;
        copy.progressValue = original.progressValue;
        copy.fontSizeSp = original.fontSizeSp;
        copy.fontFamily = original.fontFamily;
        copy.letterSpacingEm = original.letterSpacingEm;
        copy.lineHeightSp = original.lineHeightSp;
        copy.italic = original.italic;
        copy.textColor = original.textColor;
        copy.paddingDp = original.paddingDp;
        copy.minimumHeightDp = original.minimumHeightDp;
        copy.widthMode = original.widthMode;
        copy.cornerRadiusDp = original.cornerRadiusDp;
        copy.fontWeight = original.fontWeight;
        copy.textAlignment = original.textAlignment;
        copy.layoutGapDp = original.layoutGapDp;
        copy.innerPaddingDp = original.innerPaddingDp;
        copy.layoutAlignment = original.layoutAlignment;
        copy.backgroundColorHex = original.backgroundColorHex;
        copy.gradientEndColorHex = original.gradientEndColorHex;
        copy.borderColorHex = original.borderColorHex;
        copy.borderWidthDp = original.borderWidthDp;
        copy.elevationDp = original.elevationDp;
        for (Node child : original.children) {
            copy.children.add(copySubtree(child, copy));
        }
        return copy;
    }

    private void duplicateNode(Node node) {
        if (node == null) return;
        List<Node> siblings = siblingsOf(node);
        int index = siblings.indexOf(node);
        if (index < 0) return;
        Node copy = copySubtree(node, node.parent);
        siblings.add(index + 1, copy);
        selected = copy;
        saveDocument();
        renderCanvas();
    }

    private void removeNode(Node node) {
        if (node == null) return;
        if (node.parent == null) nodes.remove(node);
        else node.parent.children.remove(node);
        if (selected == node || isDescendant(node, selected)) {
            selected = node.parent != null ? node.parent
                    : (nodes.isEmpty() ? null : nodes.get(nodes.size() - 1));
        }
        saveDocument();
    }

    private boolean isDescendant(Node root, Node candidate) {
        if (root == null || candidate == null) return false;
        for (Node child : root.children) {
            if (child == candidate || isDescendant(child, candidate)) return true;
        }
        return false;
    }

    private boolean hasBackdropTreatment(List<Node> items) {
        for (Node node : items) {
            if ("Liquid Glass".equals(node.treatment)
                    || "Frosted Glass".equals(node.treatment)
                    || hasBackdropTreatment(node.children)) {
                return true;
            }
        }
        return false;
    }

    private void renderCanvas() {
        if (canvas == null) return;
        canvas.removeAllViews();
        if (hasBackdropTreatment(nodes)) {
            GradientDrawable glassBackdrop = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] {0xffdcecff, 0xffeee4f8, 0xffffeadb});
            glassBackdrop.setCornerRadius(dp(10));
            canvas.setBackground(glassBackdrop);
        } else {
            canvas.setBackgroundColor(Color.TRANSPARENT);
        }

        if (nodes.isEmpty()) {
            TextView empty = label("Add components from the library below", 14, 0xff778397);
            empty.setGravity(Gravity.CENTER);
            canvas.addView(empty, lp(-1, 120));
            return;
        }

        for (Node node : nodes) {
            View nodeView = renderNode(node);
            LinearLayout.LayoutParams row = lp(-1, -2);
            DesignTokens nodeTokens = DesignTokens.forSource(node.source,
                    (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
            row.bottomMargin = dp(nodeTokens.spacingScale.get(2));
            if ("Divider".equals(node.type) || "Spacer".equals(node.type)) {
                row.height = dp(node.minimumHeightDp > 0 ? node.minimumHeightDp
                        : ("Divider".equals(node.type) ? 1 : 28));
            }
            row.width = node.widthMode == 1 ? -2 : -1;
            row.gravity = Gravity.START;
            canvas.addView(nodeView, row);
        }
    }

    private View renderNode(Node node) {
        View rendered = ComponentRenderer.render(this, node.source, node.type,
                node.text, node.variant, node.treatment, blurTarget,
                node.initialChecked, node.progressValue, node.imageUri);

        if (isContainerType(node.type) && rendered instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) rendered;
            DesignTokens nodeTokens = DesignTokens.forSource(node.source,
                    (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
            int gap = node.layoutGapDp >= 0 ? dp(node.layoutGapDp)
                    : dp(nodeTokens.spacingScale.get(2));
            if (group instanceof LinearLayout) {
                LinearLayout layout = (LinearLayout) group;
                if ("Row".equals(node.type)) {
                    int vertical = node.layoutAlignment == 1 ? Gravity.CENTER_VERTICAL
                            : node.layoutAlignment == 2 ? Gravity.BOTTOM : Gravity.TOP;
                    layout.setGravity(vertical);
                } else {
                    int horizontal = node.layoutAlignment == 1 ? Gravity.CENTER_HORIZONTAL
                            : node.layoutAlignment == 2 ? Gravity.END : Gravity.START;
                    layout.setGravity(Gravity.TOP | horizontal);
                }
                if (node.innerPaddingDp >= 0) {
                    int inset = dp(node.innerPaddingDp);
                    layout.setPadding(inset, inset, inset, inset);
                }
            }
            for (int i = 0; i < node.children.size(); i++) {
                Node child = node.children.get(i);
                View childView = renderNode(child);
                boolean last = i == node.children.size() - 1;
                if (group instanceof LinearLayout) {
                    LinearLayout.LayoutParams childParams;
                    if ("Row".equals(node.type) && child.widthMode == 0) {
                        childParams = new LinearLayout.LayoutParams(0, -2, 1f);
                    } else {
                        childParams = new LinearLayout.LayoutParams(
                                child.widthMode == 1 ? -2 : -1, -2);
                    }
                    if (!last) {
                        if ("Row".equals(node.type)) childParams.setMarginEnd(gap);
                        else childParams.bottomMargin = gap;
                    }
                    group.addView(childView, childParams);
                } else {
                    int childGravity = node.layoutAlignment == 1 ? Gravity.TOP | Gravity.CENTER_HORIZONTAL
                            : node.layoutAlignment == 2 ? Gravity.TOP | Gravity.END
                            : Gravity.TOP | Gravity.START;
                    FrameLayout.LayoutParams childParams =
                            new FrameLayout.LayoutParams(child.widthMode == 1 ? -2 : -1,
                                    -2, childGravity);
                    childParams.leftMargin = gap;
                    childParams.rightMargin = gap;
                    childParams.topMargin = gap;
                    group.addView(childView, childParams);
                }
            }
        }

        applyNodeOverrides(node, rendered);
        FrameLayout holder = new FrameLayout(this);
        int outerPadding = node.paddingDp >= 0 ? dp(node.paddingDp) : 0;
        holder.setPadding(outerPadding, outerPadding, outerPadding, outerPadding);
        holder.setContentDescription(node.displayName());
        int selectionRadius = node.cornerRadiusDp >= 0 ? node.cornerRadiusDp : 8;
        holder.setBackground(!testMode && selected == node
                ? shape(0x1a2678d4, selectionRadius, 0xff2678d4)
                : shape(Color.TRANSPARENT, selectionRadius, 0));
        setEnabledRecursively(rendered, node.enabled);
        FrameLayout.LayoutParams contentParams = new FrameLayout.LayoutParams(
                node.widthMode == 1 ? -2 : -1, -2, Gravity.CENTER_VERTICAL);
        holder.addView(rendered, contentParams);
        View.OnClickListener select = v -> {
            selected = node;
            renderCanvas();
        };
        View.OnLongClickListener inspect = v -> {
            selected = node;
            showPropertiesSheet();
            return true;
        };
        if (!testMode) {
            holder.setOnClickListener(select);
            holder.setOnLongClickListener(inspect);
            rendered.setOnLongClickListener(inspect);
        }
        return holder;
    }

    private void showComponentsSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        LinearLayout panel = column();
        panel.setBackground(shape(uiSurface, 24, 0));
        panel.setPadding(dp(18), dp(14), dp(18), dp(12));

        TextView heading = label("Component library", 20, uiOnSurface);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(heading, lp(-1, 34));
        String addHint = selected != null && isContainerType(selected.type)
                ? "Adding a component inside " + selected.type + " #" + selected.id
                : selected != null && selected.parent != null
                    ? "Adding a sibling inside " + selected.parent.type + " #" + selected.parent.id
                    : "Each item keeps its own design source.";
        panel.addView(label(addHint, 12, 0xff68758a), lp(-1, 24));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setHint("Search components");
        search.setPadding(dp(12), 0, dp(12), 0);
        search.setBackground(shape(uiSurfaceVariant, 12, uiOutline));
        panel.addView(search, lp(-1, 46));

        HorizontalScrollView sourceScroll = new HorizontalScrollView(this);
        sourceScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout sourceRow = new LinearLayout(this);
        sourceRow.setGravity(Gravity.CENTER_VERTICAL);
        sourceRow.setPadding(0, dp(6), 0, dp(6));
        sourceScroll.addView(sourceRow);
        panel.addView(sourceScroll, lp(-1, 48));

        ScrollView listScroll = new ScrollView(this);
        listScroll.setFillViewport(false);
        LinearLayout list = column();
        listScroll.addView(list);
        panel.addView(listScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        final String[] activeSource = {"All"};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> populateComponentList(list, activeSource[0],
                search.getText().toString(), dialog);

        for (String source : ComponentCatalog.BROWSE_FILTERS) {
            TextView chip = label(shortSource(source), 11, source.equals(activeSource[0])
                    ? Color.WHITE : uiOnSurface);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(11), 0, dp(11), 0);
            chip.setBackground(shape(source.equals(activeSource[0])
                    ? uiPrimary : uiSurfaceVariant, 18, 0));
            LinearLayout.LayoutParams cp = lp(-2, 32);
            cp.rightMargin = dp(6);
            sourceRow.addView(chip, cp);
            chip.setOnClickListener(v -> {
                activeSource[0] = source;
                for (int i = 0; i < sourceRow.getChildCount(); i++) {
                    TextView child = (TextView) sourceRow.getChildAt(i);
                    boolean active = shortSource(source).equals(child.getText().toString());
                    child.setTextColor(active ? Color.WHITE : uiOnSurface);
                    child.setBackground(shape(active ? uiPrimary : uiSurfaceVariant, 18, 0));
                }
                refresh[0].run();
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
        sizeSheet(dialog, 0.82f);
    }

    private String shortSource(String source) {
        if ("Apple HIG · iOS 18".equals(source)) return "iOS 18";
        if ("Microsoft Fluent 2".equals(source)) return "Fluent 2";
        if ("Layout primitives".equals(source)) return "Layout";
        return source;
    }

    private void populateComponentList(LinearLayout list, String source,
            String query, BottomSheetDialog dialog) {
        list.removeAllViews();
        List<ComponentCatalog.Entry> entries = ComponentCatalog.getEntries(source, query);
        if (entries.isEmpty()) {
            TextView empty = label("No matching components", 13, uiOnSurfaceVariant);
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, lp(-1, 84));
            return;
        }

        String lastCategory = "";
        for (ComponentCatalog.Entry entry : entries) {
            if (!entry.category.equals(lastCategory)) {
                lastCategory = entry.category;
                TextView category = label(lastCategory.toUpperCase(), 10, uiOnSurfaceVariant);
                category.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                category.setPadding(dp(3), dp(10), 0, dp(3));
                list.addView(category, lp(-1, 28));
            }

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(7), dp(10), dp(7));
            row.setBackground(shape(uiSurfaceVariant, 12, uiOutline));

            LinearLayout copy = column();
            TextView name = label(entry.type, 14, uiOnSurface);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            copy.addView(name, lp(-1, 24));
            copy.addView(label(entry.source, 10, uiOnSurfaceVariant), lp(-1, 18));
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));

            if (showElementPreviews && entry.hasPreview) {
                View sample = ComponentRenderer.render(this, entry.source, entry.type,
                        ComponentCatalog.defaultText(entry.type),
                        ComponentCatalog.getVariants(entry.source, entry.type).get(0), "None", blurTarget);
                sample.setClickable(false);
                sample.setFocusable(false);
                FrameLayout previewWrap = new FrameLayout(this);
                previewWrap.setMinimumWidth(dp(104));
                previewWrap.setMinimumHeight(dp(48));
                int width = "Card".equals(entry.type) || "Image".equals(entry.type)
                        ? dp(110) : dp(104);
                previewWrap.addView(sample, new FrameLayout.LayoutParams(width,
                        "Image".equals(entry.type) ? dp(54) : -2, Gravity.CENTER));
                row.addView(previewWrap, lp(112, 58));
            } else if (entry.hasPreview) {
                TextView previewMark = label("Preview off", 10, uiOnSurfaceVariant);
                previewMark.setGravity(Gravity.CENTER);
                row.addView(previewMark, lp(88, 42));
            }

            LinearLayout.LayoutParams rp = lp(-1, -2);
            rp.bottomMargin = dp(6);
            list.addView(row, rp);
            row.setOnClickListener(v -> {
                addNode(entry.source, entry.type);
                dialog.dismiss();
            });
        }
    }

    private void showLayersSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        LinearLayout panel = column();
        panel.setPadding(dp(18), dp(14), dp(18), dp(14));
        panel.setBackgroundColor(uiSurface);
        TextView heading = label("Layers", 20, uiOnSurface);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(heading, lp(-1, 40));

        if (nodes.isEmpty()) {
            panel.addView(label("The canvas is empty.", 13, uiOnSurfaceVariant), lp(-1, 56));
        }
        for (int i = nodes.size() - 1; i >= 0; i--) {
            addLayerRow(panel, nodes.get(i), 0, dialog);
        }
        dialog.setContentView(panel);
        dialog.show();
        sizeSheet(dialog, 0.68f);
    }

    private void addLayerRow(LinearLayout panel, Node node, int depth, BottomSheetDialog dialog) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(12 + Math.min(depth, 5) * 12), 0, dp(12), 0);
        item.setBackground(shape(selected == node ? uiSurfaceVariant : Color.TRANSPARENT, 10, 0));
        if (depth > 0) {
            item.addView(iconView(R.drawable.ic_mtrl_chevron_right_24,
                    uiOnSurfaceVariant, "Nested component"), lp(18, 18));
        } else {
            item.addView(new View(this), lp(18, 18));
        }
        TextView itemName = label("#" + node.id + "  " + node.displayName(), 13,
                selected == node ? uiPrimary : uiOnSurface);
        item.addView(itemName, new LinearLayout.LayoutParams(0, -1, 1));
        panel.addView(item, lp(-1, 44));
        item.setOnClickListener(v -> {
            selected = node;
            renderCanvas();
            dialog.dismiss();
        });
        for (int i = node.children.size() - 1; i >= 0; i--) {
            addLayerRow(panel, node.children.get(i), depth + 1, dialog);
        }
    }

    private void showPropertiesSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        LinearLayout panel = column();
        panel.setPadding(dp(18), dp(14), dp(18), dp(18));
        panel.setBackgroundColor(uiSurface);

        TextView heading = label("Properties", 20, uiOnSurface);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(heading, lp(-1, 36));

        if (selected == null) {
            panel.addView(label("Select a component on the canvas or in Layers.", 13,
                    uiOnSurfaceVariant), lp(-1, 60));
            dialog.setContentView(panel);
            dialog.show();
            sizeSheet(dialog, 0.42f);
            return;
        }

        Node node = selected;
        TextView subheading = label("#" + node.id + "  ·  " + node.source + " / " + node.type,
                12, uiOnSurfaceVariant);
        panel.addView(subheading, lp(-1, 28));

        List<Node> siblings = siblingsOf(node);
        int nodeIndex = siblings.indexOf(node);
        LinearLayout ordering = new LinearLayout(this);
        ordering.setGravity(Gravity.CENTER_VERTICAL);
        TextView moveUp = inspectorActionWithIcon("Move up", R.drawable.ic_mtrl_arrow_up);
        TextView moveDown = inspectorActionWithIcon("Move down", R.drawable.ic_mtrl_arrow_down);
        TextView duplicate = inspectorAction("Duplicate");
        moveUp.setEnabled(nodeIndex > 0);
        moveDown.setEnabled(nodeIndex >= 0 && nodeIndex < siblings.size() - 1);
        moveUp.setAlpha(moveUp.isEnabled() ? 1f : 0.4f);
        moveDown.setAlpha(moveDown.isEnabled() ? 1f : 0.4f);
        for (TextView action : new TextView[] {moveUp, moveDown, duplicate}) {
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, dp(40), 1f);
            actionParams.rightMargin = dp(5);
            ordering.addView(action, actionParams);
        }
        panel.addView(ordering, lp(-1, 44));
        moveUp.setOnClickListener(v -> {
            moveNode(node, -1);
            dialog.dismiss();
        });
        moveDown.setOnClickListener(v -> {
            moveNode(node, 1);
            dialog.dismiss();
        });
        duplicate.setOnClickListener(v -> {
            duplicateNode(node);
            dialog.dismiss();
        });

        com.google.android.material.materialswitch.MaterialSwitch enabledSwitch = new com.google.android.material.materialswitch.MaterialSwitch(this);
        enabledSwitch.setText("Enabled");
        enabledSwitch.setChecked(node.enabled);
        if (supportsEnabledState(node.type)) panel.addView(enabledSwitch, lp(-1, 48));

        final com.google.android.material.materialswitch.MaterialSwitch[] initialState = {null};
        final EditText[] progressValue = {null};

        if (!"Divider".equals(node.type) && !"Spacer".equals(node.type)
                && !"Row".equals(node.type) && !"Column".equals(node.type)
                && !"Container".equals(node.type)) {
            EditText value = new EditText(this);
            value.setText(node.text);
            value.setSingleLine(!"Text Area".equals(node.type));
            if ("Text Area".equals(node.type)) {
                value.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                value.setMinLines(3);
                value.setMaxLines(5);
                value.setGravity(Gravity.TOP | Gravity.START);
            }
            value.setTextSize(14);
            value.setPadding(dp(12), dp("Text Area".equals(node.type) ? 8 : 0),
                    dp(12), dp("Text Area".equals(node.type) ? 8 : 0));
            value.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
            if (supportsTextContent(node.type) && !"Icon".equals(node.type)) {
                panel.addView(label(valueFieldLabel(node.type), 12, uiOnSurfaceVariant), lp(-1, 24));
                panel.addView(value, lp(-1, 46));
            }

            if ("Image".equals(node.type)) {
                TextView imageStatus = label(node.imageUri.isEmpty()
                        ? "No image selected" : "Image selected · tap to replace",
                        12, uiOnSurfaceVariant);
                panel.addView(imageStatus, lp(-1, 30));
                TextView chooseImage = inspectorAction("Choose image…");
                panel.addView(chooseImage, lp(-1, 42));
                chooseImage.setOnClickListener(v -> {
                    pendingImageNode = node;
                    dialog.dismiss();
                    imagePickerLauncher.launch(new String[] {"image/*"});
                });
                if (!node.imageUri.isEmpty()) {
                    TextView clearImage = inspectorAction("Remove image");
                    panel.addView(clearImage, lp(-1, 38));
                    clearImage.setOnClickListener(v -> {
                        node.imageUri = "";
                        saveDocument();
                        renderCanvas();
                        dialog.dismiss();
                    });
                }
            }

            if ("Icon".equals(node.type)) {
                panel.addView(label("Material icon", 12, uiOnSurfaceVariant), lp(-1, 24));
                String[] iconOptions = ComponentCatalog.getIconNames();
                TextView chooseIcon = optionButton(node.text);
                panel.addView(chooseIcon, lp(-1, 42));
                chooseIcon.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                        .setTitle("Choose icon")
                        .setItems(iconOptions, (d, which) -> {
                            node.text = iconOptions[which];
                            value.setText(node.text);
                            setOptionText(chooseIcon, node.text);
                            saveDocument();
                            renderCanvas();
                        }).show());

                panel.addView(label("Icon tint", 12, uiOnSurfaceVariant), lp(-1, 24));
                TextView iconTintPicker = optionButton(node.textColor == Color.TRANSPARENT
                        ? "Source default" : "Custom color");
                panel.addView(iconTintPicker, lp(-1, 40));
                iconTintPicker.setOnClickListener(v -> {
                    DesignTokens tokens = DesignTokens.forSource(node.source,
                            (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
                    String[] names = {"Source default", "Primary", "Secondary",
                            "On surface", "Error", "Success"};
                    int[] colors = {Color.TRANSPARENT, tokens.colors.primary,
                            tokens.colors.secondary, tokens.colors.onSurface,
                            tokens.colors.error, tokens.colors.success};
                    new MaterialAlertDialogBuilder(this).setTitle("Icon tint")
                            .setItems(names, (d, which) -> {
                                node.textColor = colors[which];
                                setOptionText(iconTintPicker, names[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });
            }

            if ("Switch".equals(node.type) || "Checkbox".equals(node.type)
                    || "Radio Button".equals(node.type)) {
                initialState[0] = new com.google.android.material.materialswitch.MaterialSwitch(this);
                initialState[0].setText("Initially on / selected");
                initialState[0].setChecked(node.initialChecked);
                panel.addView(initialState[0], lp(-1, 48));
            }

            if ("Slider".equals(node.type) || "Progress".equals(node.type)) {
                panel.addView(label("Initial value · 0–100", 12, uiOnSurfaceVariant), lp(-1, 22));
                progressValue[0] = numericField(node.progressValue, "Value");
                panel.addView(progressValue[0], lp(-1, 44));
            }

            if (supportsIndicatorColor(node.type)) {
                panel.addView(label("Indicator color", 12, uiOnSurfaceVariant), lp(-1, 22));
                TextView indicatorColor = optionButton(node.textColor == Color.TRANSPARENT
                        ? "Source default" : "Custom color");
                panel.addView(indicatorColor, lp(-1, 40));
                indicatorColor.setOnClickListener(v -> {
                    DesignTokens tokens = DesignTokens.forSource(node.source,
                            (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
                    String[] names = {"Source default", "Primary", "Secondary",
                            "Success", "Warning", "Error"};
                    int[] colors = {Color.TRANSPARENT, tokens.colors.primary,
                            tokens.colors.secondary, tokens.colors.success,
                            tokens.colors.warning, tokens.colors.error};
                    new MaterialAlertDialogBuilder(this).setTitle("Indicator color")
                            .setItems(names, (d, which) -> {
                                node.textColor = colors[which];
                                setOptionText(indicatorColor, names[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });
            }

            List<String> availableVariants = ComponentCatalog.getVariants(node.source, node.type);
            TextView variant = optionButton(node.variant);
            if (availableVariants.size() > 1
                    || (!availableVariants.isEmpty() && !"Default".equals(availableVariants.get(0)))) {
                panel.addView(label("Component variant", 12, uiOnSurfaceVariant), lp(-1, 28));
                panel.addView(variant, lp(-1, 42));
                variant.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                        .setTitle("Variant")
                        .setItems(availableVariants.toArray(new String[0]), (d, which) -> {
                            node.variant = availableVariants.get(which);
                            setOptionText(variant, node.variant);
                            saveDocument();
                            renderCanvas();
                        }).show());
            }

            boolean typography = supportsTypography(node.type);
            final EditText[] fontSize = {null};
            final EditText[] letterSpacing = {null};
            final EditText[] lineHeight = {null};
            final com.google.android.material.materialswitch.MaterialSwitch[] italic = {null};
            if (typography) {
                TextView typographyHeader = label("Typography", 13, uiOnSurface);
                typographyHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                panel.addView(typographyHeader, lp(-1, 30));
                panel.addView(label("Font size · sp (0 = source default)", 12, uiOnSurfaceVariant), lp(-1, 22));
                fontSize[0] = new EditText(this);
                fontSize[0].setSingleLine(true);
                fontSize[0].setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                        | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
                fontSize[0].setText(node.fontSizeSp > 0 ? String.valueOf(node.fontSizeSp) : "0");
                fontSize[0].setPadding(dp(12), 0, dp(12), 0);
                fontSize[0].setBackground(shape(uiSurfaceVariant, 10, uiOutline));
                panel.addView(fontSize[0], lp(-1, 44));

                panel.addView(label("Font family", 12, uiOnSurfaceVariant), lp(-1, 22));
                String[] fontFamilies = ComponentCatalog.getFontFamilies();
                TextView fontFamilyPicker = optionButton(fontFamilyName(node.fontFamily));
                panel.addView(fontFamilyPicker, lp(-1, 40));
                fontFamilyPicker.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                        .setTitle("Font family")
                        .setItems(fontFamilies, (d, which) -> {
                            node.fontFamily = which == 0 ? "" : fontFamilies[which];
                            setOptionText(fontFamilyPicker, fontFamilyName(node.fontFamily));
                            saveDocument();
                            renderCanvas();
                        }).show());

                panel.addView(label("Font weight", 12, uiOnSurfaceVariant), lp(-1, 22));
                TextView fontWeightPicker = optionButton(fontWeightName(node.fontWeight));
                panel.addView(fontWeightPicker, lp(-1, 40));
                fontWeightPicker.setOnClickListener(v -> {
                    String[] weights = {"Source default", "Regular", "Medium", "Bold"};
                    new MaterialAlertDialogBuilder(this).setTitle("Font weight")
                            .setItems(weights, (d, which) -> {
                                node.fontWeight = which;
                                setOptionText(fontWeightPicker, weights[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });

                panel.addView(label("Letter spacing · em (blank = source default)", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                letterSpacing[0] = decimalField(node.letterSpacingEm, -999f, "e.g. 0.02 or -0.02");
                panel.addView(letterSpacing[0], lp(-1, 42));

                panel.addView(label("Line height · sp (blank = source default)", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                lineHeight[0] = decimalField(node.lineHeightSp, -1f, "e.g. 24");
                panel.addView(lineHeight[0], lp(-1, 42));

                italic[0] = new com.google.android.material.materialswitch.MaterialSwitch(this);
                italic[0].setText("Italic");
                italic[0].setChecked(node.italic);
                panel.addView(italic[0], lp(-1, 44));

                panel.addView(label("Text alignment", 12, uiOnSurfaceVariant), lp(-1, 22));
                TextView alignmentPicker = optionButton(textAlignmentName(node.textAlignment));
                panel.addView(alignmentPicker, lp(-1, 40));
                alignmentPicker.setOnClickListener(v -> {
                    String[] alignments = {"Leading", "Center", "Trailing"};
                    new MaterialAlertDialogBuilder(this).setTitle("Text alignment")
                            .setItems(alignments, (d, which) -> {
                                node.textAlignment = which;
                                setOptionText(alignmentPicker, alignments[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });
                panel.addView(label("Text color", 12, uiOnSurfaceVariant), lp(-1, 22));
                TextView textColorPicker = optionButton(node.textColor == Color.TRANSPARENT
                        ? "Source default" : "Custom color");
                panel.addView(textColorPicker, lp(-1, 40));
                textColorPicker.setOnClickListener(v -> {
                    DesignTokens tokens = DesignTokens.forSource(node.source,
                            (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
                    String[] names = {"Source default", "Primary", "Secondary",
                            "On surface", "Error", "Success"};
                    int[] colors = {Color.TRANSPARENT, tokens.colors.primary,
                            tokens.colors.secondary, tokens.colors.onSurface,
                            tokens.colors.error, tokens.colors.success};
                    new MaterialAlertDialogBuilder(this).setTitle("Text color")
                            .setItems(names, (d, which) -> {
                                node.textColor = colors[which];
                                setOptionText(textColorPicker, names[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });
            }

            TextView layoutHeader = label("Layout & shape", 13, uiOnSurface);
            layoutHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            panel.addView(layoutHeader, lp(-1, 30));

            TextView widthLabel = label("Width", 12, uiOnSurfaceVariant);
            panel.addView(widthLabel, lp(-1, 22));
            TextView widthMode = optionButton(node.widthMode == 1 ? "Wrap content" : "Fill container");
            panel.addView(widthMode, lp(-1, 40));
            widthMode.setOnClickListener(v -> {
                String[] choices = {"Fill container", "Wrap content"};
                new MaterialAlertDialogBuilder(this).setTitle("Component width")
                        .setItems(choices, (d, which) -> {
                            node.widthMode = which;
                            setOptionText(widthMode, choices[which]);
                            saveDocument();
                            renderCanvas();
                        }).show();
            });

            EditText minimumHeight = numericField(node.minimumHeightDp, "Minimum height · dp (-1 = auto)");
            if (supportsMinimumHeight(node.type)) {
                panel.addView(label("Minimum height · dp (-1 = automatic)", 12, uiOnSurfaceVariant), lp(-1, 22));
                panel.addView(minimumHeight, lp(-1, 44));
            }

            EditText outerPadding = numericField(node.paddingDp, "Outer spacing · dp (-1 = default)");
            if (supportsOuterSpacing(node.type)) {
                panel.addView(label("Outer spacing · dp (-1 = default)", 12, uiOnSurfaceVariant), lp(-1, 22));
                panel.addView(outerPadding, lp(-1, 44));
            }

            EditText cornerRadius = numericField(node.cornerRadiusDp, "Corner radius · dp (-1 = source)");
            if (supportsCornerRadius(node.type)) {
                panel.addView(label("Clip radius · dp (-1 = source)", 12, uiOnSurfaceVariant), lp(-1, 22));
                panel.addView(cornerRadius, lp(-1, 44));
            }

            String[] treatmentOptions = ComponentCatalog.getTreatments(node.type);
            TextView treatment = optionButton(node.treatment);
            if (treatmentOptions.length > 1) {
                panel.addView(label("Visual treatment · this component only", 12, uiOnSurfaceVariant), lp(-1, 28));
                panel.addView(treatment, lp(-1, 42));
                treatment.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                        .setTitle("Component treatment")
                        .setItems(treatmentOptions, (d, which) -> {
                            node.treatment = treatmentOptions[which];
                            setOptionText(treatment, node.treatment);
                            saveDocument();
                            renderCanvas();
                        }).show());
            }

            if (supportsSurfaceAppearance(node.type)) {
                TextView surfaceHeader = label("Surface appearance", 13, uiOnSurface);
                surfaceHeader.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                panel.addView(surfaceHeader, lp(-1, 30));

                panel.addView(label("Background color · blank = source default", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                EditText backgroundColor = colorField(node.backgroundColorHex,
                        "#RRGGBB or #AARRGGBB");
                panel.addView(backgroundColor, lp(-1, 42));

                panel.addView(label("Gradient end color · blank = solid", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                EditText gradientEndColor = colorField(node.gradientEndColorHex,
                        "Second color for a diagonal gradient");
                panel.addView(gradientEndColor, lp(-1, 42));

                panel.addView(label("Border color", 12, uiOnSurfaceVariant), lp(-1, 22));
                EditText borderColor = colorField(node.borderColorHex, "Blank = no custom border");
                panel.addView(borderColor, lp(-1, 42));

                panel.addView(label("Border width · dp (-1 = automatic)", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                EditText borderWidth = numericField(node.borderWidthDp, "Border width");
                panel.addView(borderWidth, lp(-1, 42));

                panel.addView(label("Elevation · dp (-1 = source default)", 12,
                        uiOnSurfaceVariant), lp(-1, 22));
                EditText elevation = numericField(node.elevationDp, "Elevation");
                panel.addView(elevation, lp(-1, 42));

                TextView apply = label("Apply", 14, Color.WHITE);
                apply.setGravity(Gravity.CENTER);
                apply.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                apply.setBackground(shape(uiPrimary, 12, 0));
                LinearLayout.LayoutParams ap = lp(-1, 46);
                ap.topMargin = dp(12);
                panel.addView(apply, ap);
                apply.setOnClickListener(v -> {
                    String safeBackground = normalizeOptionalColor(backgroundColor.getText().toString());
                    String safeGradient = normalizeOptionalColor(gradientEndColor.getText().toString());
                    String safeBorder = normalizeOptionalColor(borderColor.getText().toString());
                    if (safeBackground == null) {
                        backgroundColor.setError("Enter a valid color");
                        return;
                    }
                    if (safeGradient == null) {
                        gradientEndColor.setError("Enter a valid color");
                        return;
                    }
                    if (safeBorder == null) {
                        borderColor.setError("Enter a valid color");
                        return;
                    }
                    if (supportsTextContent(node.type)) node.text = value.getText().toString();
                    if (supportsEnabledState(node.type)) node.enabled = enabledSwitch.isChecked();
                    if (initialState[0] != null) node.initialChecked = initialState[0].isChecked();
                    if (progressValue[0] != null) {
                        node.progressValue = parseIntInRange(
                                progressValue[0].getText().toString(), node.progressValue, 0, 100);
                    }
                    if (fontSize[0] != null) {
                        node.fontSizeSp = parseFloatInRange(fontSize[0].getText().toString(), 0f, 0f, 48f);
                    }
                    if (letterSpacing[0] != null) {
                        node.letterSpacingEm = parseFloatInRange(
                                letterSpacing[0].getText().toString(), -999f, -0.5f, 1.5f);
                    }
                    if (lineHeight[0] != null) {
                        node.lineHeightSp = parseFloatInRange(
                                lineHeight[0].getText().toString(), -1f, 1f, 96f);
                    }
                    if (italic[0] != null) node.italic = italic[0].isChecked();
                    if (supportsMinimumHeight(node.type)) {
                        node.minimumHeightDp = parseIntInRange(minimumHeight.getText().toString(), -1, -1, 600);
                    }
                    if (supportsOuterSpacing(node.type)) {
                        node.paddingDp = parseIntInRange(outerPadding.getText().toString(), -1, -1, 64);
                    }
                    if (supportsCornerRadius(node.type)) {
                        node.cornerRadiusDp = parseIntInRange(cornerRadius.getText().toString(), -1, -1, 64);
                    }
                    node.backgroundColorHex = safeBackground;
                    node.gradientEndColorHex = safeGradient;
                    node.borderColorHex = safeBorder;
                    node.borderWidthDp = parseIntInRange(borderWidth.getText().toString(), -1, -1, 24);
                    node.elevationDp = parseIntInRange(elevation.getText().toString(), -1, -1, 48);
                    saveDocument();
                    renderCanvas();
                    dialog.dismiss();
                });
            } else {
                TextView apply = label("Apply", 14, Color.WHITE);
                apply.setGravity(Gravity.CENTER);
                apply.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                apply.setBackground(shape(uiPrimary, 12, 0));
                LinearLayout.LayoutParams ap = lp(-1, 46);
                ap.topMargin = dp(12);
                panel.addView(apply, ap);
                apply.setOnClickListener(v -> {
                    if (supportsTextContent(node.type)) node.text = value.getText().toString();
                    if (supportsEnabledState(node.type)) node.enabled = enabledSwitch.isChecked();
                    if (initialState[0] != null) node.initialChecked = initialState[0].isChecked();
                    if (progressValue[0] != null) {
                        node.progressValue = parseIntInRange(
                                progressValue[0].getText().toString(), node.progressValue, 0, 100);
                    }
                    if (fontSize[0] != null) {
                        node.fontSizeSp = parseFloatInRange(fontSize[0].getText().toString(), 0f, 0f, 48f);
                    }
                    if (letterSpacing[0] != null) {
                        node.letterSpacingEm = parseFloatInRange(
                                letterSpacing[0].getText().toString(), -999f, -0.5f, 1.5f);
                    }
                    if (lineHeight[0] != null) {
                        node.lineHeightSp = parseFloatInRange(
                                lineHeight[0].getText().toString(), -1f, 1f, 96f);
                    }
                    if (italic[0] != null) node.italic = italic[0].isChecked();
                    if (supportsMinimumHeight(node.type)) {
                        node.minimumHeightDp = parseIntInRange(minimumHeight.getText().toString(), -1, -1, 600);
                    }
                    if (supportsOuterSpacing(node.type)) {
                        node.paddingDp = parseIntInRange(outerPadding.getText().toString(), -1, -1, 64);
                    }
                    if (supportsCornerRadius(node.type)) {
                        node.cornerRadiusDp = parseIntInRange(cornerRadius.getText().toString(), -1, -1, 64);
                    }
                    saveDocument();
                    renderCanvas();
                    dialog.dismiss();
                });
            }
        } else if (isContainerType(node.type)) {
            TextView widthLabel = label("Container width", 12, uiOnSurfaceVariant);
            panel.addView(widthLabel, lp(-1, 22));
            TextView widthMode = optionButton(node.widthMode == 1 ? "Wrap content" : "Fill container");
            panel.addView(widthMode, lp(-1, 40));
            widthMode.setOnClickListener(v -> {
                String[] choices = {"Fill container", "Wrap content"};
                new MaterialAlertDialogBuilder(this).setTitle("Container width")
                        .setItems(choices, (d, which) -> {
                            node.widthMode = which;
                            setOptionText(widthMode, choices[which]);
                            saveDocument();
                            renderCanvas();
                        }).show();
            });

            EditText minHeight = numericField(node.minimumHeightDp, "Minimum height · dp (-1 = default)");
            panel.addView(label("Minimum height · dp", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(minHeight, lp(-1, 44));
            EditText gap = numericField(node.layoutGapDp, "Gap · dp (-1 = automatic)");
            panel.addView(label("Child gap · dp (-1 = automatic)", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(gap, lp(-1, 44));
            EditText innerPadding = numericField(node.innerPaddingDp, "Inner padding · dp (-1 = source default)");
            panel.addView(label("Inner padding · dp (-1 = source default)", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(innerPadding, lp(-1, 44));

            String[] alignments = "Row".equals(node.type)
                    ? new String[] {"Top", "Center", "Bottom"}
                    : new String[] {"Leading", "Center", "Trailing"};
            TextView alignment = optionButton(alignments[Math.max(0,
                    Math.min(alignments.length - 1, node.layoutAlignment))]);
            panel.addView(label("Children alignment", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(alignment, lp(-1, 40));
            alignment.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setTitle("Children alignment")
                    .setItems(alignments, (d, which) -> {
                        node.layoutAlignment = which;
                        setOptionText(alignment, alignments[which]);
                        saveDocument();
                        renderCanvas();
                    }).show());

            TextView apply = label("Apply", 14, Color.WHITE);
            apply.setGravity(Gravity.CENTER);
            apply.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            apply.setBackground(shape(uiPrimary, 12, 0));
            LinearLayout.LayoutParams ap = lp(-1, 46);
            ap.topMargin = dp(12);
            panel.addView(apply, ap);
            apply.setOnClickListener(v -> {
                node.minimumHeightDp = parseIntInRange(minHeight.getText().toString(), -1, -1, 1200);
                node.layoutGapDp = parseIntInRange(gap.getText().toString(), -1, -1, 128);
                node.innerPaddingDp = parseIntInRange(innerPadding.getText().toString(), -1, -1, 128);
                saveDocument();
                renderCanvas();
                dialog.dismiss();
            });
        } else if ("Divider".equals(node.type) || "Spacer".equals(node.type)) {
            TextView widthLabel = label("Width", 12, uiOnSurfaceVariant);
            panel.addView(widthLabel, lp(-1, 22));
            TextView widthMode = optionButton(node.widthMode == 1 ? "Wrap content" : "Fill container");
            panel.addView(widthMode, lp(-1, 40));
            widthMode.setOnClickListener(v -> {
                String[] choices = {"Fill container", "Wrap content"};
                new MaterialAlertDialogBuilder(this).setTitle("Width")
                        .setItems(choices, (d, which) -> {
                            node.widthMode = which;
                            setOptionText(widthMode, choices[which]);
                            saveDocument();
                            renderCanvas();
                        }).show();
            });
            EditText height = numericField(node.minimumHeightDp,
                    "Height · dp (-1 = default)");
            panel.addView(label("Height · dp (-1 = default)", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(height, lp(-1, 44));
            EditText outerSpacing = numericField(node.paddingDp,
                    "Outer spacing · dp (-1 = default)");
            panel.addView(label("Outer spacing · dp", 12, uiOnSurfaceVariant), lp(-1, 22));
            panel.addView(outerSpacing, lp(-1, 44));
            if ("Divider".equals(node.type)) {
                TextView colorPicker = optionButton(node.textColor == Color.TRANSPARENT
                        ? "Source default" : "Custom color");
                panel.addView(label("Divider color", 12, uiOnSurfaceVariant), lp(-1, 22));
                panel.addView(colorPicker, lp(-1, 40));
                colorPicker.setOnClickListener(v -> {
                    DesignTokens tokens = DesignTokens.forSource(node.source,
                            (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES);
                    String[] names = {"Source default", "Primary", "Outline", "Secondary"};
                    int[] colors = {Color.TRANSPARENT, tokens.colors.primary,
                            tokens.colors.outline, tokens.colors.secondary};
                    new MaterialAlertDialogBuilder(this).setTitle("Divider color")
                            .setItems(names, (d, which) -> {
                                node.textColor = colors[which];
                                setOptionText(colorPicker, names[which]);
                                saveDocument();
                                renderCanvas();
                            }).show();
                });
            }
            TextView apply = label("Apply", 14, Color.WHITE);
            apply.setGravity(Gravity.CENTER);
            apply.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            apply.setBackground(shape(uiPrimary, 12, 0));
            LinearLayout.LayoutParams ap = lp(-1, 46);
            ap.topMargin = dp(12);
            panel.addView(apply, ap);
            apply.setOnClickListener(v -> {
                node.minimumHeightDp = parseIntInRange(height.getText().toString(), -1, -1, 1200);
                node.paddingDp = parseIntInRange(outerSpacing.getText().toString(), -1, -1, 128);
                saveDocument();
                renderCanvas();
                dialog.dismiss();
            });
        }

        if (supportsEnabledState(node.type)) {
            enabledSwitch.setOnCheckedChangeListener((button, checked) -> {
                node.enabled = checked;
                saveDocument();
                renderCanvas();
            });
        }

        TextView delete = label("Delete component", 14, 0xffb3261e);
        delete.setGravity(Gravity.CENTER);
        delete.setBackground(shape(0x22ff0000, 12, 0));
        LinearLayout.LayoutParams deleteParams = lp(-1, 44);
        deleteParams.topMargin = dp(10);
        panel.addView(delete, deleteParams);
        delete.setOnClickListener(v -> {
            removeNode(node);
            renderCanvas();
            dialog.dismiss();
        });

        ScrollView inspectorScroll = new ScrollView(this);
        inspectorScroll.setFillViewport(false);
        inspectorScroll.addView(panel);
        dialog.setContentView(inspectorScroll);
        dialog.show();
        sizeSheet(dialog, 0.82f);
    }


    private JSONObject buildDocumentJson() throws JSONException {
        JSONObject document = new JSONObject();
        JSONArray roots = new JSONArray();
        for (Node node : nodes) roots.put(serializeNode(node));
        document.put("format", DOCUMENT_FORMAT);
        document.put("version", 1);
        document.put("nextId", nextId);
        document.put("nodes", roots);
        return document;
    }

    private void saveDocument() {
        try {
            JSONObject document = buildDocumentJson();
            String snapshot = document.toString();
            if (lastSavedSnapshot != null && !lastSavedSnapshot.equals(snapshot)) {
                undoHistory.push(lastSavedSnapshot);
                while (undoHistory.size() > 50) undoHistory.removeLast();
                redoHistory.clear();
            }
            lastSavedSnapshot = snapshot;
            editorPreferences().edit()
                    .putString("document", snapshot)
                    .putInt("next_id", nextId)
                    .apply();
            updateHistoryButtons();
        } catch (JSONException ignored) {
            // Keep the last valid document if serialization fails.
        }
    }

    private String currentSnapshot() {
        try {
            return buildDocumentJson().toString();
        } catch (JSONException ignored) {
            return null;
        }
    }

    private void undoDocument() {
        if (undoHistory.isEmpty()) return;
        String current = currentSnapshot();
        if (current != null) redoHistory.push(current);
        restoreHistorySnapshot(undoHistory.pop());
    }

    private void redoDocument() {
        if (redoHistory.isEmpty()) return;
        String current = currentSnapshot();
        if (current != null) {
            undoHistory.push(current);
            while (undoHistory.size() > 50) undoHistory.removeLast();
        }
        restoreHistorySnapshot(redoHistory.pop());
    }

    private void restoreHistorySnapshot(String snapshot) {
        try {
            JSONObject document = new JSONObject(snapshot);
            JSONArray roots = extractDocumentNodes(snapshot);
            int restoredNextId = document.optInt("nextId", 1);
            restoreNodes(roots, restoredNextId);
            lastSavedSnapshot = snapshot;
            editorPreferences().edit()
                    .putString("document", snapshot)
                    .putInt("next_id", restoredNextId)
                    .apply();
            renderCanvas();
        } catch (Exception ignored) {
            // Snapshots are generated by this editor; keep the current document on failure.
        }
        updateHistoryButtons();
    }

    private void updateHistoryButtons() {
        if (undoButton != null) {
            undoButton.setEnabled(!undoHistory.isEmpty());
            undoButton.setAlpha(undoHistory.isEmpty() ? 0.42f : 1f);
        }
        if (redoButton != null) {
            redoButton.setEnabled(!redoHistory.isEmpty());
            redoButton.setAlpha(redoHistory.isEmpty() ? 0.42f : 1f);
        }
    }


    private void showDocumentActions() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Visual document")
                .setItems(new String[] {"Export .fluxui", "Import .fluxui"}, (dialog, which) -> {
                    if (which == 0) exportLauncher.launch("Flux-UI.fluxui");
                    else importLauncher.launch(new String[] {
                            "application/zip", "application/json",
                            "application/octet-stream", "text/plain"
                    });
                })
                .show();
    }

    private void writeExportedDocument(Uri uri) {
        if (uri == null) return;
        try {
            JSONObject manifest = buildDocumentJson();
            manifest.put("version", 2);
            Map<String, String> archiveAssets = new LinkedHashMap<>();
            rewriteImageUrisForExport(manifest.getJSONArray("nodes"), archiveAssets);

            OutputStream destination = getContentResolver().openOutputStream(uri, "wt");
            if (destination == null) throw new IOException("Unable to open the selected destination");
            try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(destination))) {
                zip.putNextEntry(new ZipEntry("manifest.json"));
                byte[] json = manifest.toString(2).getBytes(StandardCharsets.UTF_8);
                if (json.length > MAX_MANIFEST_BYTES) {
                    throw new IOException("The document structure is larger than 5 MB.");
                }
                zip.write(json);
                zip.closeEntry();

                long totalImageBytes = 0;
                for (Map.Entry<String, String> asset : archiveAssets.entrySet()) {
                    zip.putNextEntry(new ZipEntry(asset.getValue()));
                    try (InputStream image = getContentResolver().openInputStream(Uri.parse(asset.getKey()))) {
                        if (image == null) throw new IOException("An image asset could not be opened.");
                        long copied = copyLimited(image, zip, MAX_IMAGE_BYTES);
                        if (copied == 0) throw new IOException("An image asset is empty.");
                        totalImageBytes += copied;
                        if (totalImageBytes > MAX_TOTAL_IMAGE_BYTES) {
                            throw new IOException("Images in this document exceed the 30 MB export limit.");
                        }
                    }
                    zip.closeEntry();
                }
                zip.finish();
            }

            new MaterialAlertDialogBuilder(this)
                    .setTitle("Export complete")
                    .setMessage("The .fluxui file contains the document and its images.")
                    .setPositiveButton("OK", null)
                    .show();
        } catch (Exception error) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Export failed")
                    .setMessage(error.getMessage() == null ? "The file could not be written." : error.getMessage())
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private void rewriteImageUrisForExport(JSONArray nodes, Map<String, String> archiveAssets)
            throws JSONException {
        for (int i = 0; i < nodes.length(); i++) {
            JSONObject node = nodes.optJSONObject(i);
            if (node == null) continue;
            String imageUri = node.optString("imageUri", "");
            if (!imageUri.isEmpty()) {
                String archivePath = archiveAssets.get(imageUri);
                if (archivePath == null) {
                    archivePath = "assets/image_" + archiveAssets.size()
                            + "." + imageExtension(imageUri);
                    archiveAssets.put(imageUri, archivePath);
                }
                node.put("imageUri", "asset://" + archivePath);
            }
            JSONArray children = node.optJSONArray("children");
            if (children != null) rewriteImageUrisForExport(children, archiveAssets);
        }
    }

    private String imageExtension(String imageUri) {
        Uri parsed = Uri.parse(imageUri);
        String mime = getContentResolver().getType(parsed);
        if (mime == null) {
            String path = parsed.getPath();
            if (path != null) {
                int dot = path.lastIndexOf('.');
                if (dot >= 0 && dot < path.length() - 1) {
                    String extension = path.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
                    if (extension.matches("jpg|jpeg|png|webp|gif|bmp|heic|heif|avif")) {
                        return extension;
                    }
                }
            }
        }
        if ("image/jpeg".equals(mime)) return "jpg";
        if ("image/png".equals(mime)) return "png";
        if ("image/webp".equals(mime)) return "webp";
        if ("image/gif".equals(mime)) return "gif";
        if ("image/bmp".equals(mime)) return "bmp";
        if ("image/heic".equals(mime)) return "heic";
        if ("image/heif".equals(mime)) return "heif";
        if ("image/avif".equals(mime)) return "avif";
        return "bin";
    }

    private void readImportedDocument(Uri uri) {
        if (uri == null) return;
        try (InputStream source = getContentResolver().openInputStream(uri)) {
            if (source == null) throw new IOException("Unable to open the selected file");
            BufferedInputStream input = new BufferedInputStream(source);
            input.mark(4);
            int first = input.read();
            int second = input.read();
            input.reset();

            JSONObject archiveManifest = null;
            String serialized;
            if (first == 0x50 && second == 0x4b) {
                archiveManifest = readFluxArchive(input);
                serialized = archiveManifest.toString();
            } else {
                serialized = readDocumentText(input);
            }

            JSONArray roots = extractDocumentNodes(serialized);
            int requestedNextId = archiveManifest == null ? 1
                    : archiveManifest.optInt("nextId", 1);
            if (archiveManifest == null && serialized.trim().startsWith("{")) {
                requestedNextId = new JSONObject(serialized).optInt("nextId", 1);
            }
            restoreNodes(roots, requestedNextId);
            saveDocument();
            renderCanvas();
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Import complete")
                    .setMessage(archiveManifest == null
                            ? "The visual document was loaded successfully."
                            : "The document and its embedded images were imported.")
                    .setPositiveButton("OK", null)
                    .show();
        } catch (Exception error) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Import failed")
                    .setMessage(error.getMessage() == null
                            ? "The selected file is not a valid Flux document." : error.getMessage())
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private JSONObject readFluxArchive(InputStream input) throws Exception {
        File root = new File(getFilesDir(), "flux_assets");
        File importDirectory = new File(root, "import_" + UUID.randomUUID().toString());
        if (!importDirectory.mkdirs() && !importDirectory.isDirectory()) {
            throw new IOException("Unable to prepare image storage for this document.");
        }

        boolean imported = false;
        try {
            JSONObject manifest = null;
            Map<String, String> importedAssets = new HashMap<>();
            int entryCount = 0;
            long totalImageBytes = 0;

            try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(input))) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if (entry.isDirectory()) {
                        if (!"assets/".equals(entry.getName())) {
                            throw new IOException("The archive contains an unsupported directory.");
                        }
                        zip.closeEntry();
                        continue;
                    }
                    entryCount++;
                    if (entryCount > MAX_ARCHIVE_ENTRIES) {
                        throw new IOException("The archive contains too many files.");
                    }

                    String name = entry.getName();
                    if ("manifest.json".equals(name)) {
                        if (manifest != null) throw new IOException("The archive has more than one manifest.");
                        byte[] bytes = readLimitedBytes(zip, MAX_MANIFEST_BYTES);
                        manifest = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                    } else if (name.matches("assets/[A-Za-z0-9_-]{1,64}\\.(jpg|jpeg|png|webp|gif|bmp|heic|heif|avif|bin)")) {
                        if (importedAssets.containsKey(name)) {
                            throw new IOException("The archive contains a duplicate image asset.");
                        }
                        File outputFile = new File(importDirectory, UUID.randomUUID().toString());
                        long remaining = MAX_TOTAL_IMAGE_BYTES - totalImageBytes;
                        if (remaining <= 0) {
                            throw new IOException("Images in this document exceed the 30 MB import limit.");
                        }
                        long copied;
                        try (OutputStream output = new FileOutputStream(outputFile)) {
                            copied = copyLimited(zip, output, Math.min(MAX_IMAGE_BYTES, remaining));
                        }
                        if (copied == 0) {
                            outputFile.delete();
                            throw new IOException("An image asset in the archive is empty.");
                        }
                        totalImageBytes += copied;
                        importedAssets.put(name, Uri.fromFile(outputFile).toString());
                    } else {
                        throw new IOException("The archive contains an unsupported file: " + name);
                    }
                    zip.closeEntry();
                }
            }

            if (manifest == null) throw new IOException("The .fluxui archive has no manifest.json.");
            if (!DOCUMENT_FORMAT.equals(manifest.optString("format"))) {
                throw new IOException("This is not a Flux visual document.");
            }
            int version = manifest.optInt("version", 1);
            if (version > 2 || version < 1) {
                throw new IOException("This document version is not supported.");
            }
            JSONArray nodes = manifest.optJSONArray("nodes");
            if (nodes == null) throw new IOException("The Flux document has no component list.");
            rewriteImportedImageUris(nodes, importedAssets);
            imported = true;
            return manifest;
        } finally {
            if (!imported) deleteRecursively(importDirectory);
        }
    }

    private void rewriteImportedImageUris(JSONArray nodes, Map<String, String> importedAssets)
            throws JSONException, IOException {
        for (int i = 0; i < nodes.length(); i++) {
            JSONObject node = nodes.optJSONObject(i);
            if (node == null) continue;
            String imageUri = node.optString("imageUri", "");
            if (imageUri.startsWith("asset://")) {
                String path = imageUri.substring("asset://".length());
                String localUri = importedAssets.get(path);
                if (localUri == null) {
                    throw new IOException("A referenced image is missing from the archive.");
                }
                node.put("imageUri", localUri);
            }
            JSONArray children = node.optJSONArray("children");
            if (children != null) rewriteImportedImageUris(children, importedAssets);
        }
    }

    private byte[] readLimitedBytes(InputStream input, int limit) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        copyLimited(input, output, limit);
        return output.toByteArray();
    }

    private long copyLimited(InputStream input, OutputStream output, long limit) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > limit) throw new IOException("A document asset exceeds the allowed size.");
            output.write(buffer, 0, count);
        }
        return total;
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteRecursively(child);
        }
        file.delete();
    }

    private String readDocumentText(InputStream input) throws IOException {
        byte[] bytes = readLimitedBytes(input, MAX_MANIFEST_BYTES);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private JSONObject serializeNode(Node node) throws JSONException {
        JSONObject value = new JSONObject();
        value.put("id", node.id);
        value.put("source", node.source);
        value.put("type", node.type);
        value.put("text", node.text);
        value.put("imageUri", node.imageUri);
        value.put("variant", node.variant);
        value.put("treatment", node.treatment);
        value.put("enabled", node.enabled);
        value.put("initialChecked", node.initialChecked);
        value.put("progressValue", node.progressValue);
        value.put("fontSizeSp", node.fontSizeSp);
        value.put("fontFamily", node.fontFamily);
        value.put("letterSpacingEm", node.letterSpacingEm);
        value.put("lineHeightSp", node.lineHeightSp);
        value.put("italic", node.italic);
        value.put("textColor", node.textColor);
        value.put("paddingDp", node.paddingDp);
        value.put("minimumHeightDp", node.minimumHeightDp);
        value.put("widthMode", node.widthMode);
        value.put("cornerRadiusDp", node.cornerRadiusDp);
        value.put("fontWeight", node.fontWeight);
        value.put("textAlignment", node.textAlignment);
        value.put("layoutGapDp", node.layoutGapDp);
        value.put("innerPaddingDp", node.innerPaddingDp);
        value.put("layoutAlignment", node.layoutAlignment);
        value.put("backgroundColorHex", node.backgroundColorHex);
        value.put("gradientEndColorHex", node.gradientEndColorHex);
        value.put("borderColorHex", node.borderColorHex);
        value.put("borderWidthDp", node.borderWidthDp);
        value.put("elevationDp", node.elevationDp);
        JSONArray children = new JSONArray();
        for (Node child : node.children) children.put(serializeNode(child));
        value.put("children", children);
        return value;
    }

    private JSONArray extractDocumentNodes(String serialized) throws JSONException {
        String trimmed = serialized == null ? "" : serialized.trim();
        if (trimmed.startsWith("[")) return new JSONArray(trimmed);
        JSONObject document = new JSONObject(trimmed);
        if (!DOCUMENT_FORMAT.equals(document.optString("format"))) {
            throw new JSONException("Unsupported Flux document format");
        }
        int version = document.optInt("version", 1);
        if (version > 2) throw new JSONException("This document was created by a newer editor");
        return document.getJSONArray("nodes");
    }

    private void restoreNodes(JSONArray roots, int requestedNextId) throws JSONException {
        List<Node> restored = new ArrayList<>();
        int previousNextId = nextId;
        nextId = 1;
        int largestId = 0;
        try {
            for (int i = 0; i < roots.length(); i++) {
                Node node = restoreNode(roots.optJSONObject(i), null);
                if (node != null) {
                    restored.add(node);
                    largestId = Math.max(largestId, findLargestId(node));
                }
            }
        } catch (JSONException error) {
            nextId = previousNextId;
            throw error;
        }
        nodes.clear();
        nodes.addAll(restored);
        nextId = Math.max(largestId + 1, Math.max(1, requestedNextId));
        selected = nodes.isEmpty() ? null : nodes.get(nodes.size() - 1);
    }

    private void restoreDocument() {
        String saved = editorPreferences()
                .getString("document", null);
        if (saved == null || saved.isEmpty()) return;
        try {
            JSONArray roots = extractDocumentNodes(saved);
            int requestedNextId = editorPreferences()
                    .getInt("next_id", 1);
            if (saved.trim().startsWith("{")) {
                requestedNextId = new JSONObject(saved).optInt("nextId", requestedNextId);
            }
            restoreNodes(roots, requestedNextId);
        } catch (JSONException ignored) {
            nodes.clear();
            selected = null;
            nextId = 1;
        }
    }

    private Node restoreNode(JSONObject value, Node parent) throws JSONException {
        if (value == null) return null;
        String source = value.optString("source", "");
        String type = value.optString("type", "");
        String legacyTreatment = null;
        if (!ComponentCatalog.isKnownSource(source)) {
            for (String candidate : ComponentCatalog.getTreatments()) {
                if (!"None".equals(candidate) && candidate.equals(source)) {
                    legacyTreatment = candidate;
                    source = "Material 3";
                    break;
                }
            }
        }
        if (!ComponentCatalog.isKnownSource(source) || type.isEmpty()) return null;
        int savedId = value.optInt("id", -1);
        if (savedId < 1) savedId = nextId++;
        else nextId = Math.max(nextId, savedId + 1);
        Node node = new Node(savedId, source, type);
        node.parent = parent;
        node.text = value.optString("text", ComponentCatalog.defaultText(type));
        String savedImageUri = value.optString("imageUri", "");
        node.imageUri = isUsableImageUri(savedImageUri) ? savedImageUri : "";
        List<String> variants = ComponentCatalog.getVariants(source, type);
        String variant = value.optString("variant", node.variant);
        node.variant = variants.contains(variant) ? variant : node.variant;
        String treatment = value.optString("treatment", "None");
        if ("None".equals(treatment) && legacyTreatment != null) treatment = legacyTreatment;
        boolean validTreatment = false;
        for (String candidate : ComponentCatalog.getTreatments(type)) {
            if (candidate.equals(treatment)) validTreatment = true;
        }
        node.treatment = validTreatment ? treatment : "None";
        node.enabled = value.optBoolean("enabled", true);
        node.initialChecked = value.optBoolean("initialChecked", node.initialChecked);
        node.progressValue = parseIntInRange(value.optString("progressValue",
                String.valueOf(node.progressValue)), node.progressValue, 0, 100);
        node.fontSizeSp = parseFloatInRange(value.optString("fontSizeSp", "0"), 0f, 0f, 48f);
        String savedFontFamily = value.optString("fontFamily", "");
        node.fontFamily = isKnownFontFamily(savedFontFamily) ? savedFontFamily : "";
        node.letterSpacingEm = parseFloatInRange(
                value.optString("letterSpacingEm", "-999"), -999f, -999f, 1.5f);
        node.lineHeightSp = parseFloatInRange(
                value.optString("lineHeightSp", "-1"), -1f, -1f, 96f);
        node.italic = value.optBoolean("italic", false);
        node.textColor = value.optInt("textColor", Color.TRANSPARENT);
        node.paddingDp = parseIntInRange(value.optString("paddingDp", "-1"), -1, -1, 64);
        node.minimumHeightDp = parseIntInRange(value.optString("minimumHeightDp", "-1"), -1, -1, 600);
        node.widthMode = value.optInt("widthMode", 0) == 1 ? 1 : 0;
        node.cornerRadiusDp = parseIntInRange(value.optString("cornerRadiusDp", "-1"), -1, -1, 64);
        node.fontWeight = parseIntInRange(value.optString("fontWeight", "0"), 0, 0, 3);
        node.textAlignment = parseIntInRange(value.optString("textAlignment", "0"), 0, 0, 2);
        node.layoutGapDp = parseIntInRange(value.optString("layoutGapDp", "-1"), -1, -1, 128);
        node.innerPaddingDp = parseIntInRange(value.optString("innerPaddingDp", "-1"), -1, -1, 128);
        node.layoutAlignment = parseIntInRange(value.optString("layoutAlignment", "0"), 0, 0, 2);
        String backgroundHex = normalizeOptionalColor(value.optString("backgroundColorHex", ""));
        String gradientHex = normalizeOptionalColor(value.optString("gradientEndColorHex", ""));
        String borderHex = normalizeOptionalColor(value.optString("borderColorHex", ""));
        node.backgroundColorHex = backgroundHex == null ? "" : backgroundHex;
        node.gradientEndColorHex = gradientHex == null ? "" : gradientHex;
        node.borderColorHex = borderHex == null ? "" : borderHex;
        node.borderWidthDp = parseIntInRange(value.optString("borderWidthDp", "-1"), -1, -1, 24);
        node.elevationDp = parseIntInRange(value.optString("elevationDp", "-1"), -1, -1, 48);
        JSONArray children = value.optJSONArray("children");
        if (children != null && isContainerType(type)) {
            for (int i = 0; i < children.length(); i++) {
                Node child = restoreNode(children.optJSONObject(i), node);
                if (child != null) node.children.add(child);
            }
        }
        return node;
    }

    private int findLargestId(Node node) {
        int largest = node.id;
        for (Node child : node.children) largest = Math.max(largest, findLargestId(child));
        return largest;
    }

    private boolean isUsableImageUri(String value) {
        if (value == null || value.isEmpty()) return false;
        if (value.startsWith("content://")) return true;
        try {
            Uri uri = Uri.parse(value);
            if (!"file".equals(uri.getScheme()) || uri.getPath() == null) return false;
            File assetsRoot = new File(getFilesDir(), "flux_assets").getCanonicalFile();
            File candidate = new File(uri.getPath()).getCanonicalFile();
            String rootPath = assetsRoot.getPath() + File.separator;
            return candidate.isFile() && candidate.getPath().startsWith(rootPath);
        } catch (IOException ignored) {
            return false;
        }
    }


    private boolean supportsTextContent(String type) {
        return !"Row".equals(type) && !"Column".equals(type)
                && !"Container".equals(type) && !"Spacer".equals(type)
                && !"Divider".equals(type) && !"Icon".equals(type);
    }

    private String valueFieldLabel(String type) {
        if ("Text".equals(type)) return "Text content";
        if ("Heading".equals(type)) return "Heading text";
        if ("Image".equals(type)) return "Alternative text";
        if ("Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)) return "Button label";
        if ("Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type)) return "Placeholder / hint";
        if ("Card".equals(type)) return "Card title";
        if ("List Item".equals(type)) return "Primary text";
        if ("Chip".equals(type) || "Badge".equals(type)) return "Label";
        if ("Alert".equals(type) || "Dialog".equals(type)
                || "Bottom Sheet".equals(type)) return "Message";
        if ("Top App Bar".equals(type) || "Bottom App Bar".equals(type)) return "Title";
        return "Component text";
    }

    private boolean supportsEnabledState(String type) {
        return "Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)
                || "Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type)
                || "Switch".equals(type) || "Checkbox".equals(type)
                || "Radio Button".equals(type) || "Slider".equals(type)
                || "Stepper".equals(type) || "Segmented Control".equals(type)
                || "Tabs".equals(type) || "Chip".equals(type)
                || "List Item".equals(type) || "Accordion".equals(type)
                || "Dialog".equals(type) || "Bottom Sheet".equals(type)
                || "Menu".equals(type) || "Pagination".equals(type)
                || "Date Picker".equals(type) || "Time Picker".equals(type)
                || "Calendar".equals(type) || "Carousel".equals(type)
                || "File Upload".equals(type) || "Tree".equals(type);
    }

    private boolean supportsTypography(String type) {
        return "Text".equals(type) || "Heading".equals(type)
                || "Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)
                || "Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type)
                || "Switch".equals(type) || "Checkbox".equals(type)
                || "Radio Button".equals(type) || "Stepper".equals(type)
                || "Segmented Control".equals(type) || "Tabs".equals(type)
                || "Card".equals(type) || "List Item".equals(type)
                || "Accordion".equals(type) || "Chip".equals(type)
                || "Badge".equals(type) || "Avatar".equals(type)
                || "Alert".equals(type) || "Dialog".equals(type)
                || "Bottom Sheet".equals(type) || "Toast".equals(type)
                || "Tooltip".equals(type) || "Menu".equals(type)
                || "Breadcrumb".equals(type) || "Pagination".equals(type)
                || "Table".equals(type) || "Date Picker".equals(type)
                || "Time Picker".equals(type) || "Calendar".equals(type)
                || "Carousel".equals(type) || "File Upload".equals(type)
                || "Tree".equals(type) || "Top App Bar".equals(type)
                || "Bottom App Bar".equals(type) || "Bottom Navigation".equals(type)
                || "Navigation Rail".equals(type);
    }

    private boolean supportsIndicatorColor(String type) {
        return "Slider".equals(type) || "Progress".equals(type)
                || "Circular Progress".equals(type) || "Spinner".equals(type);
    }

    private boolean supportsMinimumHeight(String type) {
        return supportsEnabledState(type) || "Card".equals(type)
                || "List Item".equals(type) || "Accordion".equals(type)
                || "Avatar".equals(type) || "Alert".equals(type)
                || "Dialog".equals(type) || "Bottom Sheet".equals(type)
                || "Image".equals(type) || "Carousel".equals(type)
                || "Table".equals(type) || "Tree".equals(type);
    }

    private boolean supportsOuterSpacing(String type) {
        return supportsTextContent(type) && !"Progress".equals(type)
                && !"Circular Progress".equals(type) && !"Spinner".equals(type)
                && !"Skeleton".equals(type);
    }

    private boolean supportsCornerRadius(String type) {
        return "Button".equals(type) || "Icon Button".equals(type)
                || "Floating Action Button".equals(type)
                || "Text Field".equals(type) || "Text Area".equals(type)
                || "Password Field".equals(type) || "Number Input".equals(type)
                || "Search Field".equals(type) || "Dropdown".equals(type)
                || "Select".equals(type) || "Combobox".equals(type)
                || "Card".equals(type) || "List Item".equals(type)
                || "Accordion".equals(type) || "Chip".equals(type)
                || "Badge".equals(type) || "Avatar".equals(type)
                || "Alert".equals(type) || "Dialog".equals(type)
                || "Bottom Sheet".equals(type) || "Toast".equals(type)
                || "Tooltip".equals(type) || "Menu".equals(type)
                || "Image".equals(type) || "Carousel".equals(type)
                || "File Upload".equals(type) || "Tree".equals(type);
    }

    private boolean supportsSurfaceAppearance(String type) {
        return supportsCornerRadius(type) || "Switch".equals(type)
                || "Checkbox".equals(type) || "Radio Button".equals(type)
                || "Slider".equals(type) || "Stepper".equals(type)
                || "Segmented Control".equals(type) || "Tabs".equals(type)
                || "Bottom Navigation".equals(type)
                || "Navigation Rail".equals(type) || "Top App Bar".equals(type)
                || "Bottom App Bar".equals(type) || "Breadcrumb".equals(type)
                || "Pagination".equals(type) || "Table".equals(type)
                || "Date Picker".equals(type) || "Time Picker".equals(type)
                || "Calendar".equals(type) || "File Upload".equals(type);
    }

    private String fontFamilyName(String family) {
        return family == null || family.isEmpty() ? "Source default" : family;
    }

    private boolean isKnownFontFamily(String family) {
        return ComponentCatalog.isKnownFontFamily(family);
    }

    private EditText decimalField(float value, float sourceDefault, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setHint(hint);
        field.setText(Float.compare(value, sourceDefault) == 0 ? "" : String.valueOf(value));
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
        return field;
    }

    private EditText colorField(String value, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setHint(hint);
        field.setText(value == null ? "" : value);
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
        return field;
    }

    private String normalizeOptionalColor(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) return "";
        try {
            Color.parseColor(normalized);
            return normalized;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private EditText numericField(int value, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setHint(hint);
        field.setText(value >= 0 ? String.valueOf(value) : "-1");
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
        return field;
    }

    private int parseIntInRange(String value, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(value.trim())));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private float parseFloatInRange(String value, float fallback, float min, float max) {
        try {
            float parsed = Float.parseFloat(value.trim());
            if (Float.isNaN(parsed) || Float.isInfinite(parsed)) return fallback;
            return Math.max(min, Math.min(max, parsed));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void applyNodeOverrides(Node node, View view) {
        if (node.fontSizeSp > 0 || node.textColor != Color.TRANSPARENT
                || node.fontWeight != 0 || node.textAlignment != 0
                || !node.fontFamily.isEmpty() || node.letterSpacingEm > -999f
                || node.lineHeightSp > 0 || node.italic) {
            applyTypographyRecursively(view, node.fontSizeSp, node.textColor,
                    node.fontWeight, node.textAlignment, node.fontFamily,
                    node.letterSpacingEm, node.lineHeightSp, node.italic);
        }
        if (node.minimumHeightDp > 0) view.setMinimumHeight(dp(node.minimumHeightDp));
        if ("Divider".equals(node.type) && node.textColor != Color.TRANSPARENT) {
            view.setBackgroundColor(node.textColor);
        }
        if ("Icon".equals(node.type) && node.textColor != Color.TRANSPARENT) {
            applyIconTintRecursively(view, node.textColor);
        }
        if (supportsIndicatorColor(node.type) && node.textColor != Color.TRANSPARENT) {
            applyIndicatorTintRecursively(view, node.textColor);
        }

        boolean customSurface = !node.backgroundColorHex.isEmpty()
                || !node.gradientEndColorHex.isEmpty() || !node.borderColorHex.isEmpty();
        if (customSurface) {
            int startColor = node.backgroundColorHex.isEmpty()
                    ? backgroundColorOf(view.getBackground())
                    : Color.parseColor(node.backgroundColorHex);
            GradientDrawable surface;
            if (!node.gradientEndColorHex.isEmpty()) {
                surface = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[] {startColor, Color.parseColor(node.gradientEndColorHex)});
            } else {
                surface = new GradientDrawable();
                surface.setColor(startColor);
            }
            int radius = node.cornerRadiusDp >= 0 ? node.cornerRadiusDp : 12;
            surface.setCornerRadius(dp(radius));
            if (!node.borderColorHex.isEmpty()) {
                int borderWidth = node.borderWidthDp > 0 ? node.borderWidthDp : 1;
                surface.setStroke(dp(borderWidth), Color.parseColor(node.borderColorHex));
            }
            view.setBackground(view.isClickable()
                    ? new RippleDrawable(ColorStateList.valueOf(0x22000000), surface, null)
                    : surface);
        }

        if (node.elevationDp >= 0) view.setElevation(dp(node.elevationDp));
        if (node.cornerRadiusDp >= 0) {
            final int radius = dp(node.cornerRadiusDp);
            view.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View target, Outline outline) {
                    outline.setRoundRect(0, 0, target.getWidth(), target.getHeight(), radius);
                }
            });
            view.setClipToOutline(true);
        }
    }

    private int backgroundColorOf(Drawable drawable) {
        if (drawable == null) return Color.TRANSPARENT;
        if (drawable instanceof GradientDrawable) {
            ColorStateList color = ((GradientDrawable) drawable).getColor();
            return color == null ? Color.TRANSPARENT : color.getDefaultColor();
        }
        if (drawable instanceof ColorDrawable) return ((ColorDrawable) drawable).getColor();
        if (drawable instanceof RippleDrawable) {
            RippleDrawable ripple = (RippleDrawable) drawable;
            Drawable background = ripple.findDrawableByLayerId(android.R.id.background);
            if (background == null && ripple.getNumberOfLayers() > 0) {
                background = ripple.getDrawable(0);
            }
            return backgroundColorOf(background);
        }
        return Color.TRANSPARENT;
    }

    private void applyIndicatorTintRecursively(View view, int color) {
        if (view instanceof android.widget.ProgressBar) {
            android.widget.ProgressBar progress = (android.widget.ProgressBar) view;
            progress.setProgressTintList(ColorStateList.valueOf(color));
            progress.setIndeterminateTintList(ColorStateList.valueOf(color));
        }
        if (view instanceof android.widget.SeekBar) {
            android.widget.SeekBar slider = (android.widget.SeekBar) view;
            slider.setProgressTintList(ColorStateList.valueOf(color));
            slider.setThumbTintList(ColorStateList.valueOf(color));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyIndicatorTintRecursively(group.getChildAt(i), color);
            }
        }
    }

    private void applyIconTintRecursively(View view, int color) {
        if (view instanceof android.widget.ImageView) {
            ((android.widget.ImageView) view).setColorFilter(color);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyIconTintRecursively(group.getChildAt(i), color);
            }
        }
    }

    private Typeface resolveFontFamily(String family) {
        switch (family) {
            case "Sans Serif": return Typeface.create("sans-serif", Typeface.NORMAL);
            case "Serif": return Typeface.create("serif", Typeface.NORMAL);
            case "Monospace": return Typeface.create("monospace", Typeface.NORMAL);
            case "Condensed": return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
            case "Gilroy":
                Typeface gilroy = ResourcesCompat.getFont(this, pro.sketchware.R.font.gilroy);
                return gilroy == null ? Typeface.DEFAULT : gilroy;
            default: return Typeface.DEFAULT;
        }
    }

    private void applyTypographyRecursively(View view, float textSizeSp, int textColor,
            int fontWeight, int textAlignment, String fontFamily,
            float letterSpacingEm, float lineHeightSp, boolean italic) {
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            if (textSizeSp > 0) text.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
            if (textColor != Color.TRANSPARENT) text.setTextColor(textColor);

            Typeface current = text.getTypeface();
            if (!fontFamily.isEmpty()) {
                Typeface family = resolveFontFamily(fontFamily);
                int style = fontWeight == 1 ? Typeface.NORMAL
                        : (fontWeight == 2 || fontWeight == 3 ? Typeface.BOLD : family.getStyle());
                if (italic) style |= Typeface.ITALIC;
                text.setTypeface(Typeface.create(family, style));
            } else if (fontWeight != 0 || italic) {
                int style = current == null ? Typeface.NORMAL : current.getStyle();
                if (fontWeight == 1) style = Typeface.NORMAL;
                else if (fontWeight == 3) style = (style & Typeface.ITALIC) | Typeface.BOLD;
                if (italic) style |= Typeface.ITALIC;
                if (fontWeight == 2) {
                    text.setTypeface(Typeface.create("sans-serif-medium",
                            italic ? Typeface.ITALIC : Typeface.NORMAL));
                } else {
                    text.setTypeface(Typeface.create(current, style));
                }
            }

            if (letterSpacingEm > -999f) text.setLetterSpacing(letterSpacingEm);
            if (lineHeightSp > 0) {
                float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
                float currentSp = text.getTextSize() / scaledDensity;
                text.setLineSpacing((lineHeightSp - currentSp) * scaledDensity, 1f);
            }
            if (textAlignment >= 0 && textAlignment <= 2 && textAlignment != 0) {
                int horizontal = textAlignment == 1 ? Gravity.CENTER_HORIZONTAL : Gravity.END;
                text.setGravity((text.getGravity() & Gravity.VERTICAL_GRAVITY_MASK) | horizontal);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyTypographyRecursively(group.getChildAt(i), textSizeSp, textColor,
                        fontWeight, textAlignment, fontFamily, letterSpacingEm,
                        lineHeightSp, italic);
            }
        }
    }

    private String fontWeightName(int value) {
        String[] names = {"Source default", "Regular", "Medium", "Bold"};
        return names[Math.max(0, Math.min(names.length - 1, value))];
    }

    private String textAlignmentName(int value) {
        String[] names = {"Leading", "Center", "Trailing"};
        return names[Math.max(0, Math.min(names.length - 1, value))];
    }

    private void setEnabledRecursively(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.45f);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setEnabledRecursively(group.getChildAt(i), enabled);
            }
        }
    }

    private TextView inspectorActionWithIcon(String title, int iconRes) {
        TextView action = inspectorAction(title);
        Drawable icon = getDrawable(iconRes);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(uiOnSurfaceVariant);
            action.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
            action.setCompoundDrawablePadding(dp(5));
        }
        return action;
    }

    private TextView inspectorAction(String title) {
        TextView action = label(title, 11, uiOnSurface);
        action.setGravity(Gravity.CENTER);
        action.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
        action.setClickable(true);
        action.setFocusable(true);
        return action;
    }

    private void setOptionText(TextView view, String value) {
        view.setText(value);
        Drawable arrow = getDrawable(R.drawable.ic_mtrl_arrow_down);
        if (arrow != null) {
            arrow = arrow.mutate();
            arrow.setTint(uiOnSurfaceVariant);
            view.setCompoundDrawablesWithIntrinsicBounds(null, null, arrow, null);
            view.setCompoundDrawablePadding(dp(6));
        }
    }

    private TextView optionButton(String value) {
        TextView button = label(value, 13, uiOnSurface);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(shape(uiSurfaceVariant, 10, uiOutline));
        Drawable arrow = getDrawable(R.drawable.ic_mtrl_arrow_down);
        if (arrow != null) {
            arrow = arrow.mutate();
            arrow.setTint(uiOnSurfaceVariant);
            button.setCompoundDrawablesWithIntrinsicBounds(null, null, arrow, null);
            button.setCompoundDrawablePadding(dp(6));
        }
        return button;
    }

    private void showEditorSettings() {
        LinearLayout content = column();
        content.setPadding(dp(18), dp(8), dp(18), dp(8));
        com.google.android.material.materialswitch.MaterialSwitch previews = new com.google.android.material.materialswitch.MaterialSwitch(this);
        previews.setText("Show component previews");
        previews.setChecked(showElementPreviews);
        content.addView(previews, lp(-1, 52));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Editor settings")
                .setView(content)
                .setPositiveButton("Save", (dialog, which) -> {
                    showElementPreviews = previews.isChecked();
                    editorPreferences().edit()
                            .putBoolean("show_element_previews", showElementPreviews).apply();
                })
                .show();
    }

    private void sizeSheet(BottomSheetDialog dialog, float fraction) {
        Window window = dialog.getWindow();
        if (window != null) {
            int height = (int) (getResources().getDisplayMetrics().heightPixels * fraction);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, height);
        }
    }
}
