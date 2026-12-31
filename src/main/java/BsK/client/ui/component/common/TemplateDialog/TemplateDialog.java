package BsK.client.ui.component.common.TemplateDialog;

import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.RoundedButtonUI;
import BsK.client.ui.component.common.Theme;
import BsK.common.packet.req.AddTemplateReq;
import BsK.common.packet.res.AddTemplateRes;
import BsK.common.packet.req.DeleteTemplateReq;
import BsK.common.packet.res.DeleteTemplateRes;
import BsK.common.packet.req.EditTemplateReq;
import BsK.common.packet.res.EditTemplateRes;
import BsK.common.packet.req.GetAllTemplatesReq;
import BsK.common.packet.res.GetAllTemplatesRes;
import BsK.common.util.network.NetworkUtil;
import lombok.extern.slf4j.Slf4j;
import BsK.common.entity.Template;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.rtf.RTFEditorKit;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.Path2D;
import java.io.ByteArrayOutputStream;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import java.io.StringReader;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.SpinnerModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.JColorChooser;
import java.awt.event.KeyEvent;
import javax.swing.text.Document;

@Slf4j
public class TemplateDialog extends JDialog {
    private final ResponseListener<AddTemplateRes> addTemplateResListener;
    private final ResponseListener<GetAllTemplatesRes> getAllTemplatesResListener;
    private final ResponseListener<EditTemplateRes> editTemplateResListener;
    private final ResponseListener<DeleteTemplateRes> deleteTemplateResListener;
    private List<Template> templates;
    
    // RTF Enhancement components
    private UndoManager undoManager;
    private static List<Color> recentColors = new ArrayList<>();
    private static final Color[] COMMON_COLORS = {
        Color.BLACK, Color.RED, Color.BLUE, Color.GREEN,
        Color.ORANGE, Color.MAGENTA, new Color(128, 0, 128), // Purple
        new Color(165, 42, 42), // Brown
        new Color(0, 128, 128), // Teal
        new Color(128, 128, 0), // Olive
        new Color(255, 20, 147), // Deep Pink
        new Color(30, 144, 255)  // Dodger Blue
    };
    
    // Left panel components
    private JTextField idField;
    private JComboBox<String> genderComboBox;
    private JTextField templateNameField;
    private JTextField titleField;
    private JTextArea diagnosisArea;
    private JComboBox<String> imageCountComboBox;
    private JComboBox<String> printTypeComboBox;
    private JTextField sttField;
    private JCheckBox visibleCheckBox;
    private JTable templateTable;
    private DefaultTableModel tableModel;
    
    // Right panel components
    private JTextPane contentRTFField;
    private JTextArea conclusionField;
    private JTextArea suggestionField;
    
    // Buttons
    private JButton addNewButton;
    private JButton cancelButton;
    private JButton saveButton;
    private JButton deleteButton;

    public TemplateDialog(MainFrame mainFrame) {
        super(mainFrame, "Quản lý mẫu", true);
        
        this.getAllTemplatesResListener = this::handleGetAllTemplatesResponse;
        this.addTemplateResListener = this::handleAddTemplateResponse;
        this.editTemplateResListener = this::handleEditTemplateResponse;
        this.deleteTemplateResListener = this::handleDeleteTemplateResponse;
        
        ClientHandler.addResponseListener(GetAllTemplatesRes.class, getAllTemplatesResListener);
        ClientHandler.addResponseListener(AddTemplateRes.class, addTemplateResListener);
        ClientHandler.addResponseListener(EditTemplateRes.class, editTemplateResListener);
        ClientHandler.addResponseListener(DeleteTemplateRes.class, deleteTemplateResListener);
        
        // Ensure modal behavior and proper parent relationship
        setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
        setAlwaysOnTop(false); // Don't force always on top, let modal behavior handle this
        
        // Add window listener to handle minimize/restore events with parent
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowIconified(WindowEvent e) {
                if (mainFrame != null) {
                    mainFrame.setState(Frame.ICONIFIED);
                }
            }
            
            @Override
            public void windowDeiconified(WindowEvent e) {
                if (mainFrame != null && mainFrame.getState() == Frame.ICONIFIED) {
                    mainFrame.setState(Frame.NORMAL);
                }
            }

            @Override
            public void windowOpened(WindowEvent e) {
                loadTemplates();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                ClientHandler.deleteListener(AddTemplateRes.class, addTemplateResListener);
                ClientHandler.deleteListener(GetAllTemplatesRes.class, getAllTemplatesResListener);
                ClientHandler.deleteListener(EditTemplateRes.class, editTemplateResListener);
                ClientHandler.deleteListener(DeleteTemplateRes.class, deleteTemplateResListener);
            }
        });
        
        initializeComponents();
        setupLayout();
        setupListeners();
        
        Theme.size(this, 1280, 860);
        setLocationRelativeTo(mainFrame);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    }
    
    private void initializeComponents() {
        // Left panel components
        idField = new JTextField(5);
        idField.setEditable(false);
        
        genderComboBox = new JComboBox<>(new String[]{"Chung", "Nam", "Nữ"});
        
        templateNameField = new JTextField(20);
        titleField = new JTextField(20);
        
        diagnosisArea = createTextArea(3);
        
        imageCountComboBox = new JComboBox<>(new String[]{"0", "1", "2", "3", "4"});
        printTypeComboBox = new JComboBox<>(new String[]{"Ngang", "Dọc"});
        
        sttField = new JTextField(5);
        sttField.setToolTipText("Số thứ tự để sắp xếp mẫu (0 = mặc định)");
        
        visibleCheckBox = new JCheckBox("Ẩn");
        visibleCheckBox.setToolTipText("Đánh dấu để ẩn mẫu này khỏi danh sách hiển thị");
        
        // Table for template list
        String[] columnNames = {"ID", "STT", "Tên mẫu"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        templateTable = new JTable(tableModel);
        templateTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (int i = 0; i < 2; i++) { // the numbers need little space, the names get the rest
            templateTable.getColumnModel().getColumn(i).setMinWidth(56);
            templateTable.getColumnModel().getColumn(i).setMaxWidth(64);
        }
        
        // Initialize recent colors if empty
        if (recentColors.isEmpty()) {
            recentColors.add(Color.BLACK);
            recentColors.add(Color.RED);
            recentColors.add(Color.BLUE);
        }
        
        // Right panel components
        contentRTFField = new JTextPane();
        contentRTFField.setContentType("text/rtf");
        contentRTFField.setEditorKit(new RTFEditorKit());
        contentRTFField.setFont(new Font("Times New Roman", Font.PLAIN, 16)); // Set default font
        contentRTFField.setForeground(new Color(51, 51, 51)); // stored and printed with the text, so it must stay as it was
        
        // Set up undo manager
        undoManager = new UndoManager();
        Document doc = contentRTFField.getDocument();
        doc.addUndoableEditListener(undoManager);
        
        // Add keyboard shortcuts for formatting and undo/redo
        setupRTFKeyboardShortcuts();
        
        conclusionField = createTextArea(5);
        suggestionField = createTextArea(5);
        
        // Buttons
        addNewButton = Theme.icon(Theme.button("Thêm mới", Theme.GREEN), "plus", 18);
        cancelButton = Theme.icon(Theme.plainButton("Làm mới"), "refresh-cw", 18);
        saveButton = Theme.icon(Theme.button("Lưu", Theme.ACCENT), "save", 18);
        deleteButton = Theme.icon(Theme.button("Xoá", Theme.RED), "trash-2", 18);
        saveButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }
    
    private static JTextArea createTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
    
    private void setupLayout() {
        JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, createLeftPanel(), createRightPanel());
        mainSplitPane.setResizeWeight(0.3);
        mainSplitPane.setOpaque(false);
        
        JPanel page = Theme.page(new BorderLayout());
        page.add(mainSplitPane, BorderLayout.CENTER);
        setContentPane(page);

        // Add Escape key listener to close dialog
        JRootPane rootPane = this.getRootPane();
        InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ESCAPE");
        ActionMap actionMap = rootPane.getActionMap();
        actionMap.put("ESCAPE", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }
    
    private JPanel createLeftPanel() {
        JPanel infoPanel = Theme.card(new JPanel(new GridBagLayout()), "Thông tin mẫu");
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        infoPanel.add(createButtonPanel(), gbc);
        
        addField(infoPanel, "ID:", idField, 0, 1, 1);
        addField(infoPanel, "Giới:", genderComboBox, 2, 1, 1);
        addField(infoPanel, "Tên mẫu:", templateNameField, 0, 2, 3);
        addField(infoPanel, "Tiêu đề:", titleField, 0, 3, 3);
        addField(infoPanel, "Chẩn đoán:", new JScrollPane(diagnosisArea), 0, 4, 3);
        addField(infoPanel, "Số lượng hình:", imageCountComboBox, 0, 5, 1);
        addField(infoPanel, "Kiểu in:", printTypeComboBox, 2, 5, 1);
        addField(infoPanel, "STT:", sttField, 0, 6, 1);
        gbc.gridx = 2;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 14, 0, 0);
        infoPanel.add(visibleCheckBox, gbc);
        
        JScrollPane tableScrollPane = new JScrollPane(templateTable);
        tableScrollPane.setPreferredSize(new Dimension(0, 150));
        JPanel tablePanel = Theme.card(new JPanel(new BorderLayout()), "Danh sách mẫu");
        tablePanel.add(tableScrollPane, BorderLayout.CENTER);
        
        JPanel leftPanel = Theme.transparent(new BorderLayout(0, 12));
        leftPanel.add(infoPanel, BorderLayout.NORTH);
        leftPanel.add(tablePanel, BorderLayout.CENTER);
        return leftPanel;
    }
    
    private JPanel createButtonPanel() {
        JPanel buttonPanel = Theme.transparent(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        for (JButton button : List.of(addNewButton, cancelButton, saveButton, deleteButton)) {
            button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            buttonPanel.add(button, gbc);
            gbc.insets = new Insets(0, 8, 0, 0);
        }
        return buttonPanel;
    }
    
    /** The name in this column, and beside it the field, which is one or three columns wide. */
    private static void addField(JPanel panel, String name, JComponent field, int column, int row, int width) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = column;
        gbc.gridy = row;
        gbc.anchor = field instanceof JScrollPane ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        gbc.insets = new Insets(field instanceof JScrollPane ? 14 : 8, column == 0 ? 0 : 14, 0, 8);
        panel.add(Theme.fieldLabel(name), gbc);
        gbc.gridx = column + 1;
        gbc.gridwidth = width;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 0, 0);
        panel.add(field, gbc);
    }
    
    private JPanel createRightPanel() {
        JPanel contentPanel = Theme.card(new JPanel(new BorderLayout(0, 8)), "Nội dung");
        contentPanel.add(createContentToolbar(), BorderLayout.NORTH);
        contentPanel.add(new JScrollPane(contentRTFField), BorderLayout.CENTER);
        contentPanel.add(Theme.label("Chú thích: Nên dùng font từ 20 đến 24, font chữ Times New Roman.", Font.BOLD, 14, Theme.RED),
                BorderLayout.SOUTH);
        
        // Bottom: Conclusion and Suggestion side by side
        JPanel bottomPanel = Theme.transparent(new GridLayout(1, 2, 12, 0));
        bottomPanel.add(createTextPanel("Kết luận", conclusionField));
        bottomPanel.add(createTextPanel("Đề nghị", suggestionField));
        
        JPanel rightPanel = Theme.transparent(new BorderLayout(0, 12));
        rightPanel.add(contentPanel, BorderLayout.CENTER);
        rightPanel.add(bottomPanel, BorderLayout.SOUTH);
        return rightPanel;
    }
    
    private static JPanel createTextPanel(String title, JTextArea area) {
        JPanel panel = Theme.card(new JPanel(new BorderLayout()), title);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        return panel;
    }
    
    private JToolBar createContentToolbar() {
        // Font family selector
        String[] fontFamilies = {"Arial", "Times New Roman", "Verdana", "Courier New", "Tahoma", "Calibri"};
        JComboBox<String> fontFamilyComboBox = new JComboBox<>(fontFamilies);
        fontFamilyComboBox.setSelectedItem("Times New Roman");
        fontFamilyComboBox.setToolTipText("Phông chữ");
        fontFamilyComboBox.setPreferredSize(Theme.fieldSize(190));
        fontFamilyComboBox.addActionListener(e -> {
            String fontFamily = (String) fontFamilyComboBox.getSelectedItem();
            if (fontFamily != null) {
                MutableAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setFontFamily(attr, fontFamily);
                contentRTFField.getStyledDocument().setCharacterAttributes(
                    contentRTFField.getSelectionStart(),
                    contentRTFField.getSelectionEnd() - contentRTFField.getSelectionStart(),
                    attr, false);
            }
        });

        // Font size spinner
        SpinnerModel sizeModel = new SpinnerNumberModel(20, 8, 72, 2); // Default 20, min 8, max 72, step 2
        JSpinner sizeSpinner = new JSpinner(sizeModel);
        sizeSpinner.setToolTipText("Cỡ chữ (Cỡ chữ JasperReport = giá trị / 2)");
        sizeSpinner.addChangeListener(e -> {
            int size = (int) sizeSpinner.getValue();
            MutableAttributeSet attr = new SimpleAttributeSet();
            StyleConstants.setFontSize(attr, size);
            contentRTFField.getStyledDocument().setCharacterAttributes(
                contentRTFField.getSelectionStart(),
                contentRTFField.getSelectionEnd() - contentRTFField.getSelectionStart(),
                attr, false);
        });
        
        // Style buttons
        JButton boldButton = createLetterButton(new StyledEditorKit.BoldAction(), "B", Map.of(), "In đậm (Ctrl+B)");
        JButton italicButton = createLetterButton(new StyledEditorKit.ItalicAction(), "I",
                Map.of(TextAttribute.POSTURE, TextAttribute.POSTURE_OBLIQUE), "In nghiêng (Ctrl+I)");
        JButton underlineButton = createLetterButton(new StyledEditorKit.UnderlineAction(), "U",
                Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON), "Gạch chân (Ctrl+U)");

        // Undo and Redo buttons
        JButton undoButton = createToolButton(new JButton(new TurnArrow(true)), "Hoàn tác (Ctrl+Z)");
        undoButton.addActionListener(e -> {
            if (undoManager.canUndo()) {
                undoManager.undo();
            }
        });

        JButton redoButton = createToolButton(new JButton(new TurnArrow(false)), "Làm lại (Ctrl+Y)");
        redoButton.addActionListener(e -> {
            if (undoManager.canRedo()) {
                undoManager.redo();
            }
        });

        // Color chooser button
        JButton colorButton = createToolButton(new JButton("Màu", Icons.of("edit-3", 18, Theme.RED)), "Chọn màu chữ");
        colorButton.setPreferredSize(Theme.fieldSize(86));
        colorButton.addActionListener(e -> {
            Color newColor = showCustomColorChooser();
            if (newColor != null) {
                MutableAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setForeground(attr, newColor);
                contentRTFField.setCharacterAttributes(attr, false);
                addToRecentColors(newColor);
            }
        });

        JToolBar contentToolbar = new JToolBar();
        contentToolbar.setFloatable(false);
        contentToolbar.setOpaque(false);
        contentToolbar.setBorder(null);
        addTools(contentToolbar, undoButton, redoButton);
        addTools(contentToolbar, fontFamilyComboBox, sizeSpinner);
        addTools(contentToolbar, boldButton, italicButton, underlineButton);
        addTools(contentToolbar, colorButton);
        return contentToolbar;
    }
    
    /** Tools that belong together, with a wider gap after them. */
    private static void addTools(JToolBar toolbar, JComponent... tools) {
        for (JComponent tool : tools) {
            tool.setMinimumSize(tool.getPreferredSize()); // otherwise the bar squeezes or stretches it
            tool.setMaximumSize(tool.getPreferredSize());
            toolbar.add(tool);
            if (tool instanceof JButton) {
                tool.setFocusable(true); // the bar has just taken it out of the Tab order
            }
            toolbar.add(Box.createHorizontalStrut(6));
        }
        toolbar.add(Box.createHorizontalStrut(10));
    }
    
    private static JButton createToolButton(JButton button, String toolTip) {
        Theme.paintPlain(button);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setPreferredSize(Theme.fieldSize(40));
        button.setToolTipText(toolTip);
        return button;
    }
    
    /** The letter looks like what the button does to the text. In Times New Roman also a slanted I can be recognized. */
    private static JButton createLetterButton(Action action, String letter, Map<TextAttribute, ?> style, String toolTip) {
        JButton button = createToolButton(new JButton(action), toolTip);
        button.setText(letter);
        button.setFont(new Font("Times New Roman", Font.BOLD, 22).deriveFont(style));
        return button;
    }
    
    /** A bent arrow: to the left for undo, to the right for redo. */
    private record TurnArrow(boolean left) implements Icon {
        private static final int SIZE = 22;
        
        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(8, 3);
            arrow.lineTo(3, 8);
            arrow.lineTo(8, 13);
            arrow.moveTo(3, 8);
            arrow.lineTo(13.5, 8);
            arrow.curveTo(20.8, 8, 20.8, 19, 13.5, 19);
            arrow.lineTo(9, 19);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(left ? x : x + SIZE, y);
            g.scale(left ? 1 : -1, 1);
            g.setColor(c.getForeground());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(arrow);
            g.dispose();
        }
        
        @Override
        public int getIconWidth() {
            return SIZE;
        }
        
        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }
    
    private void setupRTFKeyboardShortcuts() {
        InputMap inputMap = contentRTFField.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = contentRTFField.getActionMap();
        
        // Undo/Redo shortcuts
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, KeyEvent.CTRL_DOWN_MASK), "undo");
        actionMap.put("undo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (undoManager.canUndo()) {
                    undoManager.undo();
                }
            }
        });
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, KeyEvent.CTRL_DOWN_MASK), "redo");
        actionMap.put("redo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (undoManager.canRedo()) {
                    undoManager.redo();
                }
            }
        });
        
        // Format shortcuts - Bold, Italic, Underline
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_B, KeyEvent.CTRL_DOWN_MASK), "bold");
        actionMap.put("bold", new StyledEditorKit.BoldAction());
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_I, KeyEvent.CTRL_DOWN_MASK), "italic");
        actionMap.put("italic", new StyledEditorKit.ItalicAction());
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_U, KeyEvent.CTRL_DOWN_MASK), "underline");
        actionMap.put("underline", new StyledEditorKit.UnderlineAction());
    }
    
    private Color showCustomColorChooser() {
        JDialog colorDialog = new JDialog(this, "Chọn màu chữ", true);
        Theme.size(colorDialog, 460, 440);
        colorDialog.setLocationRelativeTo(this);
        colorDialog.setResizable(false);
        
        final Color[] selectedColor = new Color[1];
        
        JPanel recentPanel = Theme.card(new JPanel(new GridLayout(1, Math.min(recentColors.size(), 6), 8, 8)), "Màu gần đây");
        for (Color color : recentColors) {
            recentPanel.add(createColorButton(color, selectedColor, colorDialog));
        }
        
        JPanel commonPanel = Theme.card(new JPanel(new GridLayout(3, 4, 8, 8)), "Màu thông dụng");
        for (Color color : COMMON_COLORS) {
            commonPanel.add(createColorButton(color, selectedColor, colorDialog));
        }
        
        JButton moreColorsBtn = Theme.plainButton("Màu khác...");
        moreColorsBtn.addActionListener(e -> {
            Color customColor = JColorChooser.showDialog(colorDialog, "Chọn màu tùy chỉnh", Color.BLACK);
            if (customColor != null) {
                selectedColor[0] = customColor;
                colorDialog.dispose();
            }
        });
        JButton cancelBtn = Theme.icon(Theme.plainButton("Hủy"), "x", 18);
        cancelBtn.addActionListener(e -> {
            selectedColor[0] = null;
            colorDialog.dispose();
        });
        JPanel buttonPanel = Theme.transparent(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttonPanel.add(moreColorsBtn);
        buttonPanel.add(cancelBtn);
        
        JPanel mainPanel = Theme.page(new BorderLayout(12, 12));
        mainPanel.add(recentPanel, BorderLayout.NORTH);
        mainPanel.add(commonPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        colorDialog.setContentPane(mainPanel);
        colorDialog.setVisible(true);
        
        return selectedColor[0];
    }
    
    private JButton createColorButton(Color color, Color[] selectedColor, JDialog parentDialog) {
        JButton colorBtn = new JButton();
        colorBtn.setUI(new RoundedButtonUI(color, Theme.textOn(color), Theme.FIELD_LINE, 9)); // with a line around light colours
        colorBtn.setPreferredSize(new Dimension(40, 40));
        colorBtn.setToolTipText(getColorName(color));
        colorBtn.addActionListener(e -> {
            selectedColor[0] = color;
            parentDialog.dispose();
        });
        return colorBtn;
    }
    
    private String getColorName(Color color) {
        if (color.equals(Color.BLACK)) return "Đen";
        if (color.equals(Color.RED)) return "Đỏ";
        if (color.equals(Color.BLUE)) return "Xanh dương";
        if (color.equals(Color.GREEN)) return "Xanh lá";
        if (color.equals(Color.ORANGE)) return "Cam";
        if (color.equals(Color.MAGENTA)) return "Tím hồng";
        return String.format("RGB(%d,%d,%d)", color.getRed(), color.getGreen(), color.getBlue());
    }
    
    private void addToRecentColors(Color newColor) {
        // Remove if already exists
        recentColors.remove(newColor);
        // Add to front
        recentColors.add(0, newColor);
        // Keep only last 6 colors
        if (recentColors.size() > 6) {
            recentColors.remove(recentColors.size() - 1);
        }
    }
    
    private void setupListeners() {
        // TODO: Add listeners for all buttons and table selection
        
        addNewButton.addActionListener(e -> {
            // TODO: Implement add new template functionality
            String templateName = templateNameField.getText();
            String templateTitle = titleField.getText();
            String templateDiagnosis = diagnosisArea.getText();
            String templateConclusion = conclusionField.getText();
            String templateSuggestion = suggestionField.getText();
            String templateImageCount = imageCountComboBox.getSelectedItem().toString();
            String templateContent = "";
            try {
                RTFEditorKit rtfEditorKit = (RTFEditorKit) contentRTFField.getEditorKit();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                rtfEditorKit.write(baos, contentRTFField.getDocument(), 0, contentRTFField.getDocument().getLength());
                templateContent = baos.toString();
            } catch (Exception ex) {
                log.error("Could not get RTF text from contentRTFField", ex);
            }
            String templatePrintType = printTypeComboBox.getSelectedItem().toString();
            String templateGender = genderComboBox.getSelectedItem().toString();
            int templateStt = Integer.parseInt(sttField.getText().trim().isEmpty() ? "0" : sttField.getText().trim());
            log.info("Template name: {}", templateName);
            log.info("Template title: {}", templateTitle);
            log.info("Template diagnosis: {}", templateDiagnosis);
            log.info("Template conclusion: {}", templateConclusion);
            log.info("Template suggestion: {}", templateSuggestion);
            log.info("Template image count: {}", templateImageCount);
            log.info("Template print type: {}", templatePrintType);
            log.info("Template gender: {}", templateGender);
            log.info("Template content: {}", templateContent);
            log.info("Template STT: {}", templateStt);

            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new AddTemplateReq(templateName, templateTitle, templateDiagnosis, templateConclusion,
                        templateSuggestion, templateImageCount, templatePrintType, templateGender, templateContent, !visibleCheckBox.isSelected(), templateStt));
            
        });
        
        cancelButton.addActionListener(e -> {
            clearFields();
        });
        
        saveButton.addActionListener(e -> {
            saveTemplate();
        });
        
        deleteButton.addActionListener(e -> {
            deleteTemplate();
        });
        
        templateTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                // TODO: Implement template selection functionality
                int selectedRow = templateTable.getSelectedRow();
                if (selectedRow >= 0) {
                    log.info("Template selected: row {}", selectedRow);
                    int templateId = (int) templateTable.getValueAt(selectedRow, 0);
                    templates.stream()
                        .filter(t -> t.getTemplateId() == templateId)
                        .findFirst()
                        .ifPresent(this::populateFieldsFromTemplate);
                }
            }
        });
    }
    
    // TODO: Add methods for backend communication
    private void loadTemplates() {
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetAllTemplatesReq());
    }

    private void handleGetAllTemplatesResponse(GetAllTemplatesRes response) {
        this.templates = response.getTemplates();
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            for (Template template : templates) {
                tableModel.addRow(new Object[]{template.getTemplateId(), template.getStt(), template.getTemplateName()});
            }
        });
    }

    private void populateFieldsFromTemplate(Template template) {
        idField.setText(String.valueOf(template.getTemplateId()));
        genderComboBox.setSelectedItem(template.getTemplateGender());
        templateNameField.setText(template.getTemplateName());
        titleField.setText(template.getTemplateTitle());
        diagnosisArea.setText(template.getDiagnosis());
        imageCountComboBox.setSelectedItem(template.getPhotoNum());
        printTypeComboBox.setSelectedItem(template.getPrintType());
        sttField.setText(String.valueOf(template.getStt()));
        visibleCheckBox.setSelected(!template.isVisible()); // Checkbox is "Ẩn" so inverted logic
        conclusionField.setText(template.getConclusion());
        suggestionField.setText(template.getSuggestion());
        
        // Update button states
        addNewButton.setEnabled(false);
        saveButton.setEnabled(true);
        deleteButton.setEnabled(true);
        
        try {
            contentRTFField.setText(""); // Clear previous content
            RTFEditorKit rtfEditorKit = (RTFEditorKit) contentRTFField.getEditorKit();
            StringReader reader = new StringReader(template.getContent());
            rtfEditorKit.read(reader, contentRTFField.getDocument(), 0);
            
            // Reset undo manager after loading new content
            undoManager.discardAllEdits();
        } catch (Exception ex) {
            log.error("Failed to load RTF content for template ID {}", template.getTemplateId(), ex);
            contentRTFField.setText(template.getContent()); // Fallback to plain text
            
            // Reset undo manager even in fallback case
            undoManager.discardAllEdits();
        }
    }
    
    private void saveTemplate() {
        if (idField.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn mẫu cần sửa.", "Chưa chọn mẫu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String templateContent = "";
        try {
            RTFEditorKit rtfEditorKit = (RTFEditorKit) contentRTFField.getEditorKit();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            rtfEditorKit.write(baos, contentRTFField.getDocument(), 0, contentRTFField.getDocument().getLength());
            templateContent = baos.toString();
        } catch (Exception ex) {
            log.error("Could not get RTF text from contentRTFField", ex);
        }

        int templateStt = Integer.parseInt(sttField.getText().trim().isEmpty() ? "0" : sttField.getText().trim());
        
        Template template = new Template(
            Integer.parseInt(idField.getText()),
            genderComboBox.getSelectedItem().toString(),
            templateNameField.getText(),
            titleField.getText(),
            imageCountComboBox.getSelectedItem().toString(),
            printTypeComboBox.getSelectedItem().toString(),
            templateContent,
            conclusionField.getText(),
            suggestionField.getText(),
            diagnosisArea.getText(),
            !visibleCheckBox.isSelected(),  // Checkbox is "Ẩn" so inverted logic
            templateStt
        );

        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new EditTemplateReq(template));
    }
    
    private void deleteTemplate() {
        if (idField.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn mẫu cần xóa.", "Chưa chọn mẫu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int response = JOptionPane.showConfirmDialog(this, "Bạn có chắc chắn muốn xóa mẫu này không?", "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (response == JOptionPane.YES_OPTION) {
            int templateId = Integer.parseInt(idField.getText());

            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new DeleteTemplateReq(templateId));
        }
    }
    
    private void handleAddTemplateResponse(AddTemplateRes response) {
        SwingUtilities.invokeLater(() -> {
            // The server only has this message in English
            showResult(response.isSuccess(), response.isSuccess() ? "Thêm mẫu thành công." : response.getMessage());
            if (response.isSuccess()) {
                loadTemplates();
            }
        });
    }

    private void handleEditTemplateResponse(EditTemplateRes response) {
        SwingUtilities.invokeLater(() -> {
            showResult(response.isSuccess(), response.getMessage());
            if (response.isSuccess()) {
                loadTemplates();
            }
        });
    }

    private void handleDeleteTemplateResponse(DeleteTemplateRes response) {
        SwingUtilities.invokeLater(() -> {
            showResult(response.isSuccess(), response.getMessage());
            if (response.isSuccess()) {
                loadTemplates();
                clearFields();
            }
        });
    }

    private void showResult(boolean success, String message) {
        JOptionPane.showMessageDialog(this, message, success ? "Thành công" : "Lỗi", success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    private void clearFields() {
        idField.setText("");
        genderComboBox.setSelectedIndex(0);
        templateNameField.setText("");
        titleField.setText("");
        diagnosisArea.setText("");
        imageCountComboBox.setSelectedIndex(0);
        printTypeComboBox.setSelectedIndex(0);
        sttField.setText("0"); // Default STT to 0
        visibleCheckBox.setSelected(false); // Default to visible (not hidden)
        contentRTFField.setText("");
        conclusionField.setText("");
        suggestionField.setText("");
        
        // Reset undo manager when clearing fields
        if (undoManager != null) {
            undoManager.discardAllEdits();
        }
        
        // Reset button states
        addNewButton.setEnabled(true);
        saveButton.setEnabled(false);
        deleteButton.setEnabled(false);
        
        // Clear table selection
        templateTable.clearSelection();
    }
} 