package BsK.client.ui.component.common;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.InsetsUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;

/**
 * The look of the whole program: its colours and letters, and the parts every window is made of. Letters are large
 * and strong on purpose, because many of the staff are older.
 */
public final class Theme {

    // Surfaces and lines
    public static final Color PAGE = new Color(236, 240, 246);
    public static final Color CARD = Color.WHITE;
    public static final Color LINE = new Color(211, 218, 229);
    public static final Color FIELD_LINE = new Color(125, 138, 158);
    /** Fields that cannot be changed. */
    public static final Color FIELD_OFF = new Color(240, 243, 248);
    public static final Color HEADER = new Color(227, 233, 243);
    public static final Color SELECTED = new Color(204, 222, 251);

    // Text
    public static final Color INK = new Color(31, 41, 55);
    public static final Color MUTED = new Color(75, 85, 99);

    // Buttons: one colour for each kind of work. The text on them is white or dark, see textOn(); contrast is at least 4.5
    public static final Color ACCENT = new Color(29, 95, 204);
    public static final Color GREEN = new Color(27, 127, 60);
    public static final Color ORANGE = new Color(255, 152, 0);
    public static final Color RED = new Color(198, 40, 40);
    public static final Color PURPLE = new Color(126, 58, 190);
    public static final Color TEAL = new Color(0, 121, 107);
    public static final Color CYAN = new Color(0, 124, 145);
    public static final Color INDIGO = new Color(63, 81, 181);
    public static final Color GOLD = new Color(255, 193, 7);
    public static final Color SLATE = new Color(71, 85, 105);
    public static final Color GRAY = new Color(100, 110, 125);

    private static final String FAMILY = "Segoe UI";
    private static boolean installed;

    private Theme() {
    }

    // ----- Setup -----

    /** To be called before the first window is made. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        System.setProperty("flatlaf.uiScale.enabled", "false"); // Windows already scales; the sizes below are final
        System.setProperty("flatlaf.useNativeLibrary", "false"); // would unpack a DLL on every PC
        FlatLaf.setGlobalExtraDefaults(Map.of("@background", hex(CARD), "@foreground", hex(INK), "@accentColor", hex(ACCENT),
                "@disabledForeground", hex(MUTED)));
        FlatLightLaf.setup();
        keepKeys();
        setLook();
        translate();
        installed = true;
    }

    /** Every key does what it did before the new look: only the painting of the components is new. */
    private static void keepKeys() {
        UIDefaults before = new MetalLookAndFeel().getDefaults();
        for (Object key : before.keySet().toArray()) {
            String name = String.valueOf(key);
            if (name.contains("InputMap") || name.toLowerCase().endsWith("bindings")) {
                UIManager.put(key, before.get(key));
            }
        }
        UIManager.put("TextComponent.selectAllOnFocusPolicy", "never");
        UIManager.put("Table.editorSelectAllOnStartEditing", false);
        UIManager.put("Table.consistentHomeEndKeyBehavior", false);
        UIManager.put("FileChooser.useSystemExtensionHiding", false);
        UIManager.put("OptionPaneUI", MessageBoxUI.class.getName());
    }

    private static void setLook() {
        int pad = isLowScreen() ? 4 : 6;
        Insets field = new InsetsUIResource(pad, 10, pad, 10);
        UIManager.put("defaultFont", new FontUIResource(font(Font.PLAIN, 15)));

        UIManager.put("Component.arc", 10);
        UIManager.put("Component.borderColor", color(FIELD_LINE));
        UIManager.put("Component.disabledBorderColor", color(LINE));
        UIManager.put("Component.focusedBorderColor", color(ACCENT));
        UIManager.put("Component.focusColor", color(ACCENT));
        UIManager.put("Component.innerFocusWidth", 1f);
        UIManager.put("Component.arrowType", "triangle");

        for (String type : new String[] {"TextField", "FormattedTextField", "PasswordField", "TextArea", "EditorPane", "TextPane", "ComboBox", "Spinner"}) {
            UIManager.put(type + ".background", color(CARD));
            UIManager.put(type + ".disabledBackground", color(FIELD_OFF));
            UIManager.put(type + ".inactiveBackground", color(FIELD_OFF));
            UIManager.put(type + ".disabledForeground", color(MUTED));
            UIManager.put(type + ".inactiveForeground", color(INK));
            UIManager.put(type + ".margin", field);
            UIManager.put(type + ".padding", field);
            UIManager.put(type + ".selectionBackground", color(SELECTED));
            UIManager.put(type + ".selectionForeground", color(INK));
        }
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("TextField.placeholderForeground", color(GRAY));
        // Notes are stored and printed with the colour of their editor, so it must stay as it was
        UIManager.put("TextPane.foreground", color(new Color(51, 51, 51)));
        UIManager.put("EditorPane.foreground", color(new Color(51, 51, 51)));
        UIManager.put("ComboBox.maximumRowCount", 12);
        UIManager.put("ComboBox.buttonArrowColor", color(INK));
        UIManager.put("ComboBox.buttonDisabledArrowColor", color(new Color(160, 170, 185)));
        UIManager.put("Spinner.buttonArrowColor", color(INK));
        UIManager.put("Spinner.buttonDisabledArrowColor", color(new Color(160, 170, 185)));
        UIManager.put("CheckBox.icon", new CheckIcon());
        UIManager.put("CheckBox.iconTextGap", 8);

        UIManager.put("Button.arc", 16);
        UIManager.put("Button.font", new FontUIResource(font(Font.BOLD, 15)));
        UIManager.put("Button.margin", new InsetsUIResource(8, 20, 8, 20));
        UIManager.put("Button.borderColor", color(FIELD_LINE));
        UIManager.put("Button.default.background", color(ACCENT));
        UIManager.put("Button.default.foreground", color(Color.WHITE));
        UIManager.put("Button.default.focusedBackground", color(ACCENT));
        UIManager.put("Button.default.hoverBackground", color(RoundedButtonUI.shade(ACCENT, 0.14f)));
        UIManager.put("Button.default.pressedBackground", color(RoundedButtonUI.shade(ACCENT, 0.28f)));
        UIManager.put("Button.default.borderWidth", 1);
        UIManager.put("Button.default.focusColor", color(RoundedButtonUI.shade(ACCENT, 0.5f)));

        UIManager.put("Label.font", new FontUIResource(font(Font.PLAIN, 15)));
        UIManager.put("ToolTip.font", new FontUIResource(font(Font.PLAIN, 14)));
        UIManager.put("ToolTip.background", color(INK));
        UIManager.put("ToolTip.foreground", color(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));

        UIManager.put("TableHeaderUI", ColumnNamesUI.class.getName());
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.gridColor", color(LINE));
        int side = isNarrowScreen() ? 6 : 10;
        UIManager.put("Table.cellMargins", new InsetsUIResource(2, side, 2, side));
        UIManager.put("TableHeader.cellMargins", new InsetsUIResource(2, side, 2, side));
        UIManager.put("TableHeader.height", 38);
        UIManager.put("TableHeader.font", new FontUIResource(font(Font.BOLD, 15)));
        UIManager.put("TableHeader.background", color(HEADER));
        UIManager.put("TableHeader.separatorColor", color(HEADER));
        UIManager.put("TableHeader.bottomSeparatorColor", color(LINE));
        for (String type : new String[] {"Table", "List", "Tree"}) { // a chosen row stays blue when another field is used
            UIManager.put(type + ".selectionBackground", color(SELECTED));
            UIManager.put(type + ".selectionForeground", color(INK));
            UIManager.put(type + ".selectionInactiveBackground", color(SELECTED));
            UIManager.put(type + ".selectionInactiveForeground", color(INK));
        }
        UIManager.put("Table.cellFocusColor", color(SELECTED)); // the row is marked, not one cell of it
        UIManager.put("Tree.rowHeight", 28);
        UIManager.put("ScrollPane.border", new FrameBorder());
        UIManager.put("Table.scrollPaneBorder", new FrameBorder());
        UIManager.put("ScrollPane.arc", 10);
        UIManager.put("ScrollPane.Table.arc", 6);
        UIManager.put("ScrollPane.background", color(CARD));

        UIManager.put("TabbedPane.font", new FontUIResource(font(Font.BOLD, 16)));
        UIManager.put("TabbedPane.tabHeight", isLowScreen() ? 40 : 46);
        UIManager.put("TabbedPane.tabInsets", new InsetsUIResource(4, 20, 4, 20));
        UIManager.put("TabbedPane.textIconGap", 8);
        UIManager.put("TabbedPane.tabSelectionHeight", 4);
        UIManager.put("TabbedPane.underlineColor", color(ACCENT));
        UIManager.put("TabbedPane.inactiveUnderlineColor", color(ACCENT));
        UIManager.put("TabbedPane.selectedForeground", color(ACCENT));
        UIManager.put("TabbedPane.selectedBackground", color(new Color(232, 240, 254)));
        UIManager.put("TabbedPane.focusColor", color(new Color(232, 240, 254)));
        UIManager.put("TabbedPane.hoverColor", color(HEADER));
        UIManager.put("TabbedPane.contentAreaColor", color(LINE));

        UIManager.put("ScrollBar.width", 16);
        UIManager.put("ScrollBar.thumbArc", 16);
        UIManager.put("ScrollBar.thumbInsets", new InsetsUIResource(3, 3, 3, 3));
        UIManager.put("ScrollBar.minimumThumbSize", new Dimension(36, 36));
        UIManager.put("ScrollBar.track", color(new Color(244, 246, 250)));
        UIManager.put("ScrollBar.hoverTrackColor", color(new Color(244, 246, 250)));
        UIManager.put("ScrollBar.thumb", color(new Color(155, 167, 185)));
        UIManager.put("ScrollBar.hoverThumbColor", color(new Color(120, 134, 155)));
        UIManager.put("ScrollBar.pressedThumbColor", color(new Color(100, 114, 136)));
        UIManager.put("SplitPane.dividerSize", 10);
        UIManager.put("SplitPaneDivider.gripColor", color(new Color(140, 152, 172)));
        UIManager.put("SplitPaneDivider.gripDotCount", 5);
        UIManager.put("SplitPaneDivider.gripDotSize", 4);

        UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(22, 24, 20, 24));
        UIManager.put("OptionPane.font", new FontUIResource(font(Font.PLAIN, 16)));
        UIManager.put("OptionPane.messageFont", new FontUIResource(font(Font.PLAIN, 16)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(font(Font.BOLD, 16)));
        UIManager.put("OptionPane.buttonMinimumWidth", 120);
        UIManager.put("OptionPane.buttonPadding", 12);
        UIManager.put("OptionPane.buttonAreaBorder", BorderFactory.createEmptyBorder(22, 0, 0, 0));
        UIManager.put("OptionPane.iconMessageGap", 18);
        UIManager.put("OptionPane.maxCharactersPerLine", 90);

        for (String type : new String[] {"MenuItem", "Menu", "CheckBoxMenuItem"}) {
            UIManager.put(type + ".font", new FontUIResource(font(Font.PLAIN, 16)));
            UIManager.put(type + ".margin", new InsetsUIResource(8, 14, 8, 20));
        }
        UIManager.put("PopupMenu.font", new FontUIResource(font(Font.PLAIN, 16)));
        UIManager.put("MenuItem.selectionBackground", color(SELECTED));
        UIManager.put("MenuItem.selectionForeground", color(INK));
    }

    /** The buttons of the standard windows, which Java only has in English. */
    private static void translate() {
        String[][] texts = {
                {"OptionPane.yesButtonText", "Có"}, {"OptionPane.noButtonText", "Không"}, {"OptionPane.okButtonText", "Đồng ý"},
                {"OptionPane.cancelButtonText", "Hủy"}, {"OptionPane.titleText", "Chọn"}, {"OptionPane.messageDialogTitle", "Thông báo"},
                {"OptionPane.inputDialogTitle", "Nhập"},
                {"FileChooser.openButtonText", "Mở"}, {"FileChooser.saveButtonText", "Lưu"}, {"FileChooser.cancelButtonText", "Hủy"},
                {"FileChooser.directoryOpenButtonText", "Mở"}, {"FileChooser.openDialogTitleText", "Mở"}, {"FileChooser.saveDialogTitleText", "Lưu"},
                {"FileChooser.lookInLabelText", "Tìm trong:"}, {"FileChooser.saveInLabelText", "Lưu vào:"}, {"FileChooser.fileNameLabelText", "Tên tệp:"},
                {"FileChooser.folderNameLabelText", "Tên thư mục:"}, {"FileChooser.filesOfTypeLabelText", "Loại tệp:"},
                {"FileChooser.acceptAllFileFilterText", "Tất cả các tệp"}, {"FileChooser.upFolderToolTipText", "Lên một cấp"},
                {"FileChooser.homeFolderToolTipText", "Thư mục chính"}, {"FileChooser.newFolderToolTipText", "Tạo thư mục mới"},
                {"FileChooser.listViewButtonToolTipText", "Danh sách"}, {"FileChooser.detailsViewButtonToolTipText", "Chi tiết"},
                {"FileChooser.fileNameHeaderText", "Tên"}, {"FileChooser.fileSizeHeaderText", "Kích thước"}, {"FileChooser.fileTypeHeaderText", "Loại"},
                {"FileChooser.fileDateHeaderText", "Ngày sửa"}, {"FileChooser.openButtonToolTipText", "Mở tệp đã chọn"},
                {"FileChooser.saveButtonToolTipText", "Lưu tệp"}, {"FileChooser.cancelButtonToolTipText", "Đóng, không chọn gì"},
                {"ColorChooser.okText", "Chọn"}, {"ColorChooser.cancelText", "Hủy"}, {"ColorChooser.resetText", "Đặt lại"},
                {"ColorChooser.previewText", "Xem trước"}, {"ColorChooser.swatchesNameText", "Bảng màu"}, {"ColorChooser.swatchesRecentText", "Đã dùng:"}};
        for (String[] text : texts) {
            UIManager.put(text[0], text[1]);
        }
    }

    // ----- Letters and sizes -----

    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    /** Less height than a full HD screen has: rows are then a little closer together. */
    public static boolean isLowScreen() {
        return screen().height < 940;
    }

    /** Less width than the navigation bar and the check-up page need in full. */
    public static boolean isNarrowScreen() {
        return screen().width < 1530;
    }

    /** The part of the screen that a window can use. */
    public static Rectangle screen() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    }

    /** Gives the window this size, or less if the screen is smaller. */
    public static void size(Window window, int width, int height) {
        Rectangle screen = screen();
        window.setSize(Math.min(width, screen.width), Math.min(height, screen.height));
    }

    // ----- Parts of a window -----

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    /** The name of a field, in front of it or above it. */
    public static JLabel fieldLabel(String text) {
        return label(text, Font.BOLD, 15, INK);
    }

    /** The colour for text and icons on this background. */
    public static Color textOn(Color background) {
        return RoundedButtonUI.isLight(background) ? INK : Color.WHITE;
    }

    /** A very light shade of this colour, for an area with text in the same colour. */
    public static Color tint(Color color) {
        return new Color(255 - (255 - color.getRed()) / 7, 255 - (255 - color.getGreen()) / 7, 255 - (255 - color.getBlue()) / 7);
    }

    /** A button with this colour. */
    public static JButton button(String text, Color color) {
        return paint(new JButton(text), color);
    }

    /** A white button for whatever is not the main thing to do, such as "Hủy". */
    public static JButton plainButton(String text) {
        return paintPlain(new JButton(text));
    }

    public static <B extends AbstractButton> B paint(B button, Color color) {
        button.setUI(new RoundedButtonUI(color, textOn(color), 9));
        button.setFont(font(Font.BOLD, 15));
        return button;
    }

    public static <B extends AbstractButton> B paintPlain(B button) {
        button.setUI(new RoundedButtonUI(CARD, INK, FIELD_LINE, 9));
        button.setFont(font(Font.BOLD, 15));
        return button;
    }

    /** Puts one of the {@link Icons} in front of the text, in the colour of the text. */
    public static <B extends AbstractButton> B icon(B button, String name, int size) {
        button.setIcon(Icons.of(name, size, button.getForeground()));
        return button;
    }

    /** The same above the text. */
    public static <B extends AbstractButton> B iconAbove(B button, String name, int size) {
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        return icon(button, name, size);
    }

    /** Shows the key that does the same as the button, e.g. "F8". */
    public static <B extends AbstractButton> B shortcut(B button, String key) {
        button.putClientProperty(RoundedButtonUI.SHORTCUT, key);
        return button;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    /** What a window is filled with: the soft gray on which its cards lie. */
    public static JPanel page(LayoutManager layout) {
        JPanel page = new JPanel(layout);
        page.setBackground(PAGE);
        int space = isLowScreen() ? 10 : 16;
        page.setBorder(BorderFactory.createEmptyBorder(space, space, space, space));
        return page;
    }

    /** Makes the panel a white card with round corners. The title may be null. */
    public static <C extends JComponent> C card(C panel, String title) {
        panel.setOpaque(false);
        panel.setBorder(new CardBorder(title));
        return panel;
    }

    /** The same with more space between the edge and the contents. */
    public static <C extends JComponent> C card(C panel, String title, int top, int left, int bottom, int right) {
        card(panel, title);
        panel.setBorder(BorderFactory.createCompoundBorder(panel.getBorder(), BorderFactory.createEmptyBorder(top, left, bottom, right)));
        return panel;
    }

    /** Lets the contents scroll up and down, without a frame or background of their own. */
    public static JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6)); // keeps text off the scroll bar
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }

    /** Marks a field in which one searches. The hint is only seen while the field is empty. */
    public static <F extends JTextField> F search(F field, String hint) {
        field.putClientProperty("JTextField.leadingIcon", Icons.of("search", 18, MUTED));
        field.putClientProperty("JTextField.placeholderText", hint);
        return field;
    }

    /** Height for a field or button in a row with fields. */
    public static int fieldHeight() {
        return isLowScreen() ? 32 : 36;
    }

    public static Dimension fieldSize(int width) {
        return new Dimension(width, fieldHeight());
    }

    private static ColorUIResource color(Color color) {
        return new ColorUIResource(color);
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }
}
