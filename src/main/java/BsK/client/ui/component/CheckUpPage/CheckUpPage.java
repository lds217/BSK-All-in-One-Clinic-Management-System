package BsK.client.ui.component.CheckUpPage;

import BsK.client.ui.component.common.DoctorColumn;
import BsK.client.ui.component.common.Assets;
import java.awt.Desktop;

import BsK.client.LocalStorage;
import BsK.client.UltrasoundFolder;
import BsK.client.network.handler.ClientHandler;
import BsK.client.network.handler.ResponseListener;
import BsK.client.ui.component.common.AddDialog.AddDialog;
import BsK.client.ui.component.common.HistoryViewDialog.HistoryViewDialog;
import BsK.client.ui.component.common.MedicineDialog.MedicineDialog;
import BsK.client.ui.component.common.ServiceDialog.ServiceDialog;
import BsK.client.ui.component.common.TemplateDialog.TemplateDialog;
import BsK.client.ui.component.MainFrame;
import BsK.client.ui.component.CheckUpPage.PrintDialog.PrenatalForm;
import BsK.client.ui.component.CheckUpPage.PrintDialog.MedicineInvoice;
import BsK.client.ui.component.CheckUpPage.PrintDialog.Preview;
import BsK.client.ui.component.CheckUpPage.PrintDialog.UltrasoundResult;
import BsK.client.ui.component.common.DateFields;
import BsK.client.ui.component.common.DateLabelFormatter;
import BsK.client.ui.component.common.Icons;
import BsK.client.ui.component.common.NavBar;
import BsK.client.ui.component.common.RoundedButtonUI;
import BsK.client.ui.component.common.RoundedPanel;
import BsK.client.ui.component.common.StatusCell;
import BsK.client.ui.component.common.Theme;
import BsK.client.ui.component.common.VideoPlayer;
import BsK.client.ui.component.common.Videos;
import BsK.client.ui.component.QueueViewPage.TvQueue;
import BsK.common.entity.DoctorItem;
import BsK.common.entity.Patient;
import BsK.common.entity.Status;
import BsK.common.entity.Template;
import BsK.common.packet.req.*;
import BsK.common.packet.res.*;
import BsK.common.util.network.NetworkUtil;
import BsK.common.util.text.CccdUtils;
import BsK.common.util.text.TextUtils;
import lombok.extern.slf4j.Slf4j;
import org.jdatepicker.impl.JDatePanelImpl;
import org.jdatepicker.impl.JDatePickerImpl;
import org.jdatepicker.impl.UtilDateModel;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.TableRowSorter;
import java.util.Comparator;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.plaf.basic.BasicTreeUI;
import javax.swing.text.View;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.ImageWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.datatransfer.*;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.awt.image.BufferedImage;

// Imports for new functionality
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.WatchService;
import java.nio.file.WatchKey;
import java.nio.file.WatchEvent;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.FileSystems;
import javax.swing.JColorChooser;

// Webcam imports
import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;

// JavaCV imports for video recording
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;

// Java imports for concurrent tasks
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.JTextPane;
import javax.swing.JToolBar;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.rtf.RTFEditorKit;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.Document;
import javax.swing.text.BadLocationException;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;
import BsK.client.ui.component.CheckUpPage.PrintDialog.ResultPdf;

// --- DateUtils Import ---
import BsK.common.util.MediaFiles;
import BsK.common.util.date.DateUtils;

// --- JasperReports Imports ---
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.swing.JRViewerToolbar;
import net.sf.jasperreports.view.JasperViewer;
// --- End JasperReports Imports ---

// Add new imports
import BsK.common.packet.req.GetPatientHistoryRequest;
import BsK.common.packet.res.GetPatientHistoryResponse;
import BsK.common.packet.req.SaveCheckupRequest;
import BsK.common.packet.req.UploadCheckupPdfRequest;
import BsK.common.packet.res.UploadCheckupImageResponse;
import BsK.common.packet.res.UploadCheckupPdfResponse;
import BsK.common.util.date.DateUtils;
import javax.swing.text.JTextComponent;
import javax.swing.undo.UndoManager;

import java.nio.file.DirectoryStream;
import java.util.Collections;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.nio.file.NoSuchFileException;
import java.nio.file.StandardCopyOption;


@Slf4j
public class CheckUpPage extends JPanel {

    /**
     * One scanner for the whole app. Every visit to this screen creates a new page, and two scanners would
     * compete for the same image and could file it under the patient of an earlier page.
     */
    private static ScheduledExecutorService folderScanExecutor;
    private static volatile boolean isScanning = false;
    /** The page whose patient gets the images: the last one on which a patient was opened, even while another screen is shown. */
    private static volatile CheckUpPage scanningPage;
    private static final int SCAN_INTERVAL_MILLISECONDS = 500; // Check every 1 
    private static final int MAX_FOLDERS_TO_SCAN = 12;

    /** The visit an ultrasound image belongs to. */
    private record ImageOwner(String checkupId, String patientName) {}

    /** The visit that is open for ultrasound images, null if none is. */
    private static volatile ImageOwner openVisit;
    /** The visit opened last, also after it is finished. */
    private static volatile ImageOwner lastVisit;

    /** The images in the ultrasound folder. Shared by all pages, so changing the screen does not forget who they belong to. */
    private static final Map<Path, WaitingImage> waitingImages = new ConcurrentHashMap<>();
    /** Images the doctor will decide on later: not asked about again until another patient is opened. */
    private static final Set<Path> postponedImages = ConcurrentHashMap.newKeySet();
    private static volatile boolean askingAboutImages;
    /** Whether the videos in the ultrasound folder are finished. */
    private static final Map<Path, VideoCheck> videoChecks = new ConcurrentHashMap<>();

    private record VideoCheck(boolean isComplete, long since, long nextTry, boolean isReported) {}

    /** An older video did not just arrive, so the doctor is asked whose it is. */
    private static final long NEW_VIDEO_MILLIS = TimeUnit.MINUTES.toMillis(10);

    /**
     * An image that is not filed yet. It belongs to the visit that was open when it was first seen, whoever is open
     * by the time it is complete. If none was open, owner is null until the doctor decides, and previous is the
     * visit opened before the image arrived.
     */
    private record WaitingImage(long size, FileTime lastModified, boolean isStable, ImageOwner owner, ImageOwner previous) {
        WaitingImage seen(long newSize, FileTime newTime) {
            return new WaitingImage(newSize, newTime, newSize == size && newTime.equals(lastModified), owner, previous);
        }

        WaitingImage ownedBy(ImageOwner newOwner) {
            return new WaitingImage(size, lastModified, isStable, newOwner, previous);
        }
    }

    // Letters as large as the screen has room for
    private static final int NAME_SIZE = Theme.isNarrowScreen() ? 16 : 18;
    private static final Font FIELD_FONT = Theme.font(Font.BOLD, Theme.isNarrowScreen() ? 16 : 17);
    private static final Dimension FIELD_SIZE = Theme.fieldSize(150); // the least; most fields get more
    private static final int ROW_SPACE = Theme.isLowScreen() ? 4 : 7; // above and below each row of fields
    private static final int SPACE = Theme.isLowScreen() ? 8 : 12; // between the parts of the page
    private static final Color WARNING = new Color(180, 83, 9);
    private static final String[] HISTORY_COLUMNS = {"Ngày khám", "Loại khám", "Kết luận", "Cao (cm)", "Nặng (kg)", "Nhịp tim", "Huyết áp"};


    private MainFrame mainFrame;
    private List<Patient> patientQueue = new ArrayList<>();
    private String[][] history;
    private DefaultTableModel historyModel;
    private JTable historyTable;
    private final ResponseListener<GetCheckUpQueueUpdateResponse> checkUpQueueUpdateListener = this::handleGetCheckUpQueueUpdateResponse;
    private final ResponseListener<GetCheckUpQueueResponse> checkUpQueueListener = this::handleGetCheckUpQueueResponse;
    private final ResponseListener<GetPatientHistoryResponse> patientHistoryListener = this::handleGetPatientHistoryResponse;
    private final ResponseListener<GetWardResponse> wardResponseListener = this::handleGetWardResponse;
    private final ResponseListener<GetOrderInfoByCheckupRes> orderInfoByCheckupListener = this::handleGetOrderInfoByCheckupResponse;
    private final ResponseListener<GetAllTemplatesRes> getAllTemplatesListener = this::handleGetAllTemplatesResponse;
    private final ResponseListener<UploadCheckupImageResponse> uploadImageResponseListener = this::handleUploadImageResponse;
    private final ResponseListener<UploadCheckupPdfResponse> uploadPdfResponseListener = this::handleUploadPdfResponse;
    private final ResponseListener<SyncCheckupImagesResponse> syncImagesResponseListener = this::handleSyncImagesResponse;
    private final ResponseListener<DeleteCheckupImageResponse> deleteImageResponseListener = this::handleDeleteImageResponse;
    private final ResponseListener<SaveCheckupRes> saveCheckupResponseListener = this::handleSaveCheckupResponse;
    private JTextField checkupIdField, queueNumberField, customerLastNameField, customerFirstNameField,customerAddressField, customerPhoneField, customerIdField, customerCccdDdcnField;
    private JTextArea suggestionField, diagnosisField, conclusionField; // Changed symptomsField to suggestionField
    private JTextPane notesField;
    private UndoManager notesUndoManager;
    private JComboBox<DoctorItem> doctorComboBox, ultrasoundDoctorComboBox;
    private JComboBox<String> statusComboBox, genderComboBox, provinceComboBox, wardComboBox, checkupTypeComboBox, templateComboBox, orientationComboBox; // Added orientationComboBox
    private JCheckBox needRecheckupCheckbox; // Checkbox to indicate if re-checkup is needed
    private JSpinner customerWeightSpinner, customerHeightSpinner, patientHeartRateSpinner, bloodPressureSystolicSpinner, bloodPressureDiastolicSpinner;
    private JDatePickerImpl datePicker, dobPicker, recheckupDatePicker;
    private JButton recheckupDatePickerButton;
    // null while a visit's lists are not loaded: saving then keeps what the server has stored
    private String[][] medicinePrescription = new String[0][0];
    private String[][] servicePrescription = new String[0][0];
    private MedicineDialog medDialog = null;
    private ServiceDialog serDialog = null;
    private AddDialog addDialog = null;
    private String selectedCheckupId = null; // Use checkupId to track selection instead of row index
    /** Checkup ID -> its last print that goes to Google Drive; only that one may report a failure. */
    private static final Map<String, Object> lastPrints = new ConcurrentHashMap<>();
    private Patient openedPatient; // as it was opened; an old visit is not in the queue
    /** What the form held when the visit was opened or last saved; null while no visit is open. See {@link #formContent()}. */
    private Map<String, String> savedForm;
    /** What was sent with the save the server has not answered yet. */
    private Map<String, String> pendingSaveForm;
    /** Checkup ID for an in-flight save — prevents applying save results to the wrong patient. */
    private String pendingSaveCheckupId = null;
    /** Status sent with the in-flight save — used to decide whether to clear the form after save. */
    private String pendingSaveStatus = null;
    /** Checkup ID for an in-flight order/prescription fetch. */
    private String pendingOrderInfoCheckupId = null;
    /** Customer ID for an in-flight history fetch. */
    private int pendingHistoryCustomerId = -1;
    /** Checkup ID that initiated the current ward load. */
    private String pendingWardLoadCheckupId = null;

    /** Controls post-save UI: keep form for print/view flows, avoid success popups that flicker. */
    private enum PendingSaveUiBehavior {
        DEFAULT,
        KEEP_FORM_SILENT
    }
    private PendingSaveUiBehavior pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;

    private DefaultComboBoxModel<String> wardModel;
    
    // Variables to store target ward and ward when loading patient address
    private String targetWard = null;
    private JButton callPatientButton;
    private final JLabel callingStatusLabel = Theme.label("", Font.BOLD, Theme.isNarrowScreen() ? 14 : 16, Theme.INK);
    private final JPanel statusPanel = new RoundedPanel(10, Theme.PAGE);
    private List<Template> allTemplates;
    private JButton openQueueButton;
    private JButton addPatientButton;
    private JButton[] actionButtons;
    private JButton driveButton;
    private JButton visitDriveButton;
    private JButton clearDriveButton; // removes what was sent for this visit
    private final Set<String> clearingVisits = new HashSet<>();
    private JButton prenatalFormButton;
    private JButton qrButton; // for this visit: share the images on Drive, with a QR code on the result
    
    // Template info labels
    private JLabel imageCountValueLabel;
    private JLabel genderValueLabel;

    private QueueManagementPage queueManagementPage; // The new queue window

    // New UI components for prescription display
    private JTree prescriptionTree;
    private DefaultTreeModel prescriptionTreeModel;
    private DefaultMutableTreeNode rootPrescriptionNode;
    private JLabel overallTotalCostLabel;
    private static final DecimalFormat df = new DecimalFormat("#,##0");

    private List<File> selectedImagesForPrint = new ArrayList<>();
    private final Set<File> driveOnlyImages = new LinkedHashSet<>(); // not on the result, but sent to Drive with it; never ticked as well

    // New member variables for Supersonic View
    private JPanel imageGalleryPanel; // Displays thumbnails
    private JScrollPane imageGalleryScrollPane;
    private JComboBox<String> webcamDeviceComboBox;
    private JButton webcamRefreshButton;
    private JButton takePictureButton;
    private JButton openFolderButton;
    private JButton recordVideoButton;
    private volatile String currentCheckupIdForMedia;
    private volatile Path currentCheckupMediaPath;
    private javax.swing.Timer imageRefreshTimer;
    // Using LocalStorage.checkupMediaBaseDir which is loaded at startup
    private static final int THUMBNAIL_WIDTH = Theme.isLowScreen() ? 84 : 100;
    private static final int THUMBNAIL_HEIGHT = THUMBNAIL_WIDTH;

    // Webcam-specific variables
    private Webcam selectedWebcam;
    private WebcamPanel webcamPanel;
    private volatile boolean isRecording = false;
    private Thread recordingThread;
    private final Object webcamLock = new Object();
    private JLabel recordingTimeLabel;
    private long recordingStartTime;
    private javax.swing.Timer recordingTimer;
    private boolean isWebcamInitialized = false;
    private JPanel webcamContainer;
    private final Object mediaStateLock = new Object();
    private final ScheduledExecutorService timeoutExecutor = Executors.newSingleThreadScheduledExecutor();
    private final Map<String, Future<?>> uploadTimeoutTasks = new ConcurrentHashMap<>();
    
    // Ultrasound folder monitoring
    private static final String ULTRASOUND_FOLDER_PATH = LocalStorage.ULTRASOUND_FOLDER_PATH;
    private WatchService watchService;
    private ExecutorService folderWatchExecutor;
    private volatile boolean isWatchingFolder = false;

    // Video recording components
    private FFmpegFrameRecorder recorder;
    private String recordingCheckupId;
    private Path recordingFile; // of the video that is being recorded, else null
    private Java2DFrameConverter frameConverter;

    boolean returnCell = false;

    // Template print setting
    private int photoNum = 0;
    private String printType = "";
    private String templateName = "";
    private String templateTitle = "";
    private Integer selectedTemplateId; // chosen since the visit was opened; 0 for "no template", null if nothing was chosen
    private int savedTemplateId; // of the open visit, as it was loaded; 0 if it has none
    private boolean fillingTemplateComboBox; // by the program: must not apply a template to the visit
    private String templateGender = "";
    private String templateContent = "";
    private String templateConclusion = "";
    private String templateSuggestion = "";
    

    public void updateQueue() {
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCheckUpQueueRequest(LocalStorage.currentShift));
    }


    public void getAllTemplates() {
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetAllTemplatesReq());
    }

    public void updateUpdateQueue() {
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetCheckUpQueueUpdateRequest(LocalStorage.currentShift));
    }

    private String[][] preprocessPatientDataForTable(List<Patient> patients) {
        if (patients == null) {
            return new String[][]{};
        }
        String[][] tableData = new String[patients.size()][7];
        
        for (int i = 0; i < patients.size(); i++) {
            Patient p = patients.get(i);
            tableData[i][0] = p.getQueueNumber(); // STT
            tableData[i][1] = p.getCheckupId(); // Mã Khám
            tableData[i][2] = p.getCustomerLastName() + " " + p.getCustomerFirstName(); // Họ và Tên
            tableData[i][3] = String.valueOf(DateUtils.extractYearFromTimestamp(p.getCustomerDob())); // Năm sinh
            tableData[i][4] = p.getDoctorName(); // Bác Sĩ
            tableData[i][5] = p.getCheckupType(); // Loại khám
            tableData[i][6] = p.getStatus(); // Trạng thái
        }
        return tableData;
    }

    private int findProvinceIndex(String province) {
        for (int i = 0; i < LocalStorage.provinces.length; i++) {
            if (TextUtils.removeAccents(LocalStorage.provinces[i]).equals(TextUtils.removeAccents(province))) {
                return i;
            }
        }
        return -1;
    }

    private int findWardIndex(String ward) {
        for (int i = 0; i < LocalStorage.wards.length; i++) {
            if (TextUtils.removeAccents(LocalStorage.wards[i]).equals(TextUtils.removeAccents(ward))) {
                return i;
            }
        }
        return -1;
    }

    public CheckUpPage(MainFrame mainFrame) {
        setLayout(new BorderLayout());

        // Ensure the base media directory exists
        try {
            Files.createDirectories(Paths.get(LocalStorage.checkupMediaBaseDir));
            log.info("Created or verified media directory at: {}", LocalStorage.checkupMediaBaseDir);
        } catch (IOException e) {
            log.error("Failed to create media directory: {}", e.getMessage(), e);
            JOptionPane.showMessageDialog(this,
                "Không thể tạo thư mục lưu trữ media: " + e.getMessage(),
                "Lỗi Khởi Tạo",
                JOptionPane.ERROR_MESSAGE);
        }

        registerResponseListeners();

        // Instantiate the new queue page but don't show it yet
        queueManagementPage = new QueueManagementPage();
        
        // Initialize ultrasound folder monitoring
        initializeUltrasoundFolderScanner();
        
        // Stop automatic webcam discovery to prevent background scanning
        try {
            Webcam.getDiscoveryService().stop();
            log.info("Stopped automatic webcam discovery service on startup");
        } catch (Exception e) {
            log.debug("Webcam discovery service stop on startup (non-critical): {}", e.getMessage());
        }

        updateQueue();
        getAllTemplates();

        add(new NavBar(mainFrame, "Thăm khám"), BorderLayout.NORTH);

        // Left: the waiting list and the visit. Right: its images and medicines, and what can be done with it.
        JPanel visitPanel = Theme.transparent(new BorderLayout(0, SPACE));
        visitPanel.add(buildTopPanel(mainFrame), BorderLayout.NORTH);
        visitPanel.add(buildVisitTabs(mainFrame), BorderLayout.CENTER);

        createImageRefreshTimer();
        JSplitPane imagePanels = createSplitPane(JSplitPane.VERTICAL_SPLIT, createWebcamControlPanel(), createImageDisplayPanel(), 0.6);
        JPanel toolPanel = Theme.transparent(new BorderLayout(0, SPACE));
        toolPanel.add(createSplitPane(JSplitPane.VERTICAL_SPLIT, imagePanels, buildPrescriptionPanel(), 0.7), BorderLayout.CENTER);
        toolPanel.add(buildActionPanel(), BorderLayout.SOUTH);

        JPanel content = Theme.page(new BorderLayout());
        content.add(createSplitPane(JSplitPane.HORIZONTAL_SPLIT, visitPanel, toolPanel, 0.85), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        setupShortcuts();
    }

    // ----- The parts of the page -----

    /** Two parts with a bar between them that can be moved. */
    private static JSplitPane createSplitPane(int direction, JComponent first, JComponent second, double weightOfFirst) {
        JSplitPane splitPane = new JSplitPane(direction, true, first, second);
        splitPane.setResizeWeight(weightOfFirst);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setOpaque(false);
        return splitPane;
    }

    /** A white card on the right side. On a low screen there is no room for its title; what is in it speaks for itself. */
    private static JPanel createToolCard(BorderLayout layout, String title, int height, int heightOnLowScreen) {
        JPanel card = Theme.card(new JPanel(layout), Theme.isLowScreen() ? null : title);
        card.setPreferredSize(new Dimension(0, Theme.isLowScreen() ? heightOnLowScreen : height));
        card.setMinimumSize(new Dimension(0, 80));
        return card;
    }

    private static JLabel createFieldName(String text) {
        return Theme.label(text, Font.BOLD, NAME_SIZE, Theme.INK);
    }

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(FIELD_FONT);
        field.setPreferredSize(FIELD_SIZE);
        addSelectAllOnFocus(field);
        return field;
    }

    private JSpinner createNumberField(SpinnerNumberModel model) {
        JSpinner spinner = new JSpinner(model);
        spinner.setFont(FIELD_FONT);
        spinner.setPreferredSize(FIELD_SIZE);
        JFormattedTextField field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        field.setFont(FIELD_FONT);
        field.setHorizontalAlignment(SwingConstants.LEFT); // close to its name
        addSelectAllOnFocus(field);
        return spinner;
    }

    private static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> comboBox = new JComboBox<>(items);
        comboBox.setFont(FIELD_FONT);
        comboBox.setPreferredSize(FIELD_SIZE);
        return comboBox;
    }

    private JDatePickerImpl createDatePicker() {
        Properties texts = new Properties();
        texts.put("text.month", "Tháng");
        texts.put("text.year", "Năm");
        // No "text.today", since these dates shouldn't default to today
        JDatePickerImpl picker = DateFields.style(new JDatePickerImpl(new JDatePanelImpl(new UtilDateModel(), texts), new DateLabelFormatter()));
        picker.setPreferredSize(FIELD_SIZE);
        picker.getJFormattedTextField().setFont(FIELD_FONT);
        picker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(picker);
        return picker;
    }

    /** Puts a field with its name in front of it into the form. The fields of a column share the width that is left. */
    private static void addField(JPanel form, int row, int column, int width, String name, JComponent field) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = column;
        cell.gridy = row;
        cell.anchor = GridBagConstraints.EAST;
        cell.insets = new Insets(ROW_SPACE, column == 0 ? 0 : 20, ROW_SPACE, 12);
        form.add(createFieldName(name), cell);

        cell.gridx = column + 1;
        cell.gridwidth = width;
        cell.weightx = width == 1 ? 1 : 0;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(ROW_SPACE, 0, ROW_SPACE, 0);
        form.add(field, cell);
    }

    /** Adds one more part at the end of a row. A field gets this share of the width that is left. */
    private static void addToRow(JPanel row, JComponent part, double share) {
        GridBagConstraints cell = new GridBagConstraints();
        cell.weightx = share;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(0, row.getComponentCount() == 0 ? 0 : 10, 0, 0);
        row.add(part, cell);
    }

    /** The two halves of the visit. */
    private JPanel buildVisitTabs(MainFrame mainFrame) {
        JPanel patientPanel = new JPanel(new BorderLayout(0, SPACE));
        patientPanel.add(buildPatientForm(), BorderLayout.NORTH);
        patientPanel.add(buildHistoryPanel(), BorderLayout.CENTER);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Theme.font(Font.BOLD, 15));
        tabbedPane.putClientProperty("JTabbedPane.tabHeight", 36);
        tabbedPane.putClientProperty("JTabbedPane.tabInsets", new Insets(2, 16, 2, 16));
        tabbedPane.addTab("Thông tin bệnh nhân", Icons.of("user", 16, Theme.ACCENT), createTabContent(patientPanel));
        tabbedPane.addTab("Thông tin khám bệnh", Icons.of("health-check", 16, Theme.ACCENT), createTabContent(buildCheckupPanel(mainFrame)));
        tabbedPane.putClientProperty("JTabbedPane.trailingComponent", createPatientLabel(tabbedPane));

        JPanel card = Theme.card(new JPanel(new BorderLayout()), null);
        card.add(tabbedPane, BorderLayout.CENTER);
        return card;
    }

    private static JScrollPane createTabContent(JPanel content) {
        content.setBorder(BorderFactory.createEmptyBorder(SPACE, 4, 0, 4));
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    /** Whose visit it is, beside the tabs while the half without the fields of the patient is open. */
    private JLabel createPatientLabel(JTabbedPane tabs) {
        JLabel label = Theme.label("", Font.BOLD, 17, Theme.ACCENT);
        label.putClientProperty("html.disable", true);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        label.setPreferredSize(new Dimension(60, 0)); // it gets what the tabs leave
        JTextField birthday = dobPicker.getJFormattedTextField();
        Runnable update = () -> {
            String name = (customerLastNameField.getText().trim() + " " + customerFirstNameField.getText().trim()).trim();
            String date = birthday.getText();
            String number = queueNumberField.getText();
            String text = tabs.getSelectedIndex() == 0 || name.isEmpty() ? "" : Stream.of(name,
                            java.util.Objects.toString(genderComboBox.getSelectedItem(), ""),
                            date.length() == 10 ? date.substring(6) : "", number.isEmpty() ? "" : "STT " + number)
                    .filter(part -> !part.isEmpty()).collect(Collectors.joining("  ·  "));
            label.setText(text);
            label.setToolTipText(text.isEmpty() ? null : text); // when there is no room for all of it
        };
        DocumentListener typed = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                update.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                update.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        };
        for (JTextField field : new JTextField[] {queueNumberField, customerLastNameField, customerFirstNameField, birthday}) {
            field.getDocument().addDocumentListener(typed);
        }
        genderComboBox.addItemListener(e -> update.run());
        tabs.addChangeListener(e -> update.run());
        return label;
    }

    private static JButton createDriveButton(String text, String toolTip) {
        JButton button = Theme.icon(Theme.plainButton(text), "google-drive", 20);
        button.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        button.setToolTipText(toolTip);
        button.setEnabled(false); // until a patient is open
        return button;
    }

    private void openDrive(String url) {
        try {
            Desktop.getDesktop().browse(new java.net.URI(url));
        } catch (Exception e) {
            log.error("Could not open drive URL: {}", url, e);
            JOptionPane.showMessageDialog(this, "Không thể mở liên kết Drive:\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Asks the server, as the folder is only created by the first print with the QR code. */
    private void openVisitDrive() {
        String checkupId = selectedCheckupId;
        if (checkupId == null) {
            return;
        }
        visitDriveButton.setEnabled(false); // until the answer
        VisitShare.find(checkupId).whenComplete((answer, error) -> SwingUtilities.invokeLater(() -> {
            if (!checkupId.equals(selectedCheckupId)) {
                return; // another patient is open now
            }
            visitDriveButton.setEnabled(true);
            if (error == null && answer.isSuccess() && !answer.getUrl().isBlank()) {
                openDrive(answer.getUrl());
            } else {
                JOptionPane.showMessageDialog(this, error != null ? "Máy chủ chưa trả lời." : answer.getMessage(),
                        "Google Drive", JOptionPane.INFORMATION_MESSAGE);
            }
        }));
    }

    /** Builds the form with the patient's data. */
    private JPanel buildPatientForm() {
        JPanel form = Theme.transparent(new GridBagLayout());

        customerCccdDdcnField = createTextField();
        addField(form, 0, 0, 1, "CCCD/DDCN", customerCccdDdcnField);

        driveButton = createDriveButton("Drive Bệnh nhân", "Mở thư mục Google Drive của bệnh nhân (tất cả các lượt khám)");
        driveButton.addActionListener(e -> {
            Patient currentPatient = getCurrentSelectedPatient();
            if (currentPatient != null && currentPatient.getDriveUrl() != null && !currentPatient.getDriveUrl().isEmpty()) {
                openDrive(currentPatient.getDriveUrl());
            } else {
                JOptionPane.showMessageDialog(this, "Bệnh nhân này không có liên kết Google Drive.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        visitDriveButton = createDriveButton("Drive Lượt khám", "Mở thư mục Google Drive của lượt khám đang mở");
        visitDriveButton.addActionListener(e -> openVisitDrive());
        JPanel driveButtons = Theme.transparent(new GridLayout(1, 2, 8, 0));
        driveButtons.setPreferredSize(FIELD_SIZE); // they share what the columns leave
        driveButtons.add(driveButton);
        driveButtons.add(visitDriveButton);
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = 2;
        cell.gridy = 0;
        cell.gridwidth = 2;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(ROW_SPACE, 20, ROW_SPACE, 0);
        form.add(driveButtons, cell);

        customerLastNameField = createTextField();
        customerFirstNameField = createTextField();
        addField(form, 1, 0, 1, "Họ", customerLastNameField);
        addField(form, 1, 2, 1, "Tên", customerFirstNameField);

        checkupIdField = new JTextField(8);
        checkupIdField.setFont(FIELD_FONT);
        checkupIdField.setEditable(false);
        queueNumberField = new JTextField(4); // to compare with the number called into the room
        queueNumberField.setFont(FIELD_FONT);
        queueNumberField.setEditable(false);
        queueNumberField.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel queueNumberPanel = Theme.transparent(new BorderLayout(8, 0));
        queueNumberPanel.add(createFieldName("STT"), BorderLayout.WEST);
        queueNumberPanel.add(queueNumberField, BorderLayout.CENTER);
        JPanel visitPanel = Theme.transparent(new BorderLayout(12, 0));
        visitPanel.setPreferredSize(FIELD_SIZE);
        visitPanel.add(checkupIdField, BorderLayout.CENTER);
        visitPanel.add(queueNumberPanel, BorderLayout.EAST);
        customerIdField = new JTextField(); // not shown
        customerPhoneField = createTextField();
        addField(form, 2, 0, 1, "Mã Khám", visitPanel);
        addField(form, 2, 2, 1, "SĐT", customerPhoneField);

        genderComboBox = createComboBox(new String[] {"Nam", "Nữ"});
        dobPicker = createDatePicker();
        addField(form, 3, 0, 1, "Giới tính", genderComboBox);
        addField(form, 3, 2, 1, "Ngày sinh", dobPicker);

        customerWeightSpinner = createNumberField(new SpinnerNumberModel(60, 0, 300, 0.5));
        customerHeightSpinner = createNumberField(new SpinnerNumberModel(170, 0, 230, 0.5));
        customerHeightSpinner.setEnabled(false); // temporarily
        addField(form, 4, 0, 1, "Cân nặng (kg)", customerWeightSpinner);
        addField(form, 4, 2, 1, "Chiều cao (cm)", customerHeightSpinner);

        patientHeartRateSpinner = createNumberField(new SpinnerNumberModel(80, 0, 250, 1));
        bloodPressureSystolicSpinner = createNumberField(new SpinnerNumberModel(120, 0, 300, 1));
        bloodPressureDiastolicSpinner = createNumberField(new SpinnerNumberModel(80, 0, 200, 1));
        JPanel bloodPressurePanel = Theme.transparent(null);
        bloodPressurePanel.setLayout(new BoxLayout(bloodPressurePanel, BoxLayout.X_AXIS));
        bloodPressurePanel.setPreferredSize(FIELD_SIZE);
        bloodPressurePanel.add(bloodPressureSystolicSpinner);
        bloodPressurePanel.add(createFieldName("  /  "));
        bloodPressurePanel.add(bloodPressureDiastolicSpinner);
        addField(form, 5, 0, 1, "Nhịp tim (l/p)", patientHeartRateSpinner);
        addField(form, 5, 2, 1, "Huyết áp (mmHg)", bloodPressurePanel);

        customerAddressField = createTextField();
        addField(form, 6, 0, 3, "Địa chỉ", customerAddressField);

        provinceComboBox = createComboBox(LocalStorage.provinces);
        wardComboBox = createComboBox(new String[]{"Xã/Phường"});
        wardModel = (DefaultComboBoxModel<String>) wardComboBox.getModel();
        wardComboBox.setEnabled(false);
        addField(form, 7, 0, 1, "Tỉnh/Thành phố", provinceComboBox);
        addField(form, 7, 2, 1, "Xã/Phường", wardComboBox);

        provinceComboBox.addActionListener(e -> {
            String selectedProvince = (String) provinceComboBox.getSelectedItem();
            if (selectedProvince != null && !selectedProvince.equals("Tỉnh/Thành phố")) {
                String provinceId = LocalStorage.provinceToId.get(selectedProvince);
                if (provinceId != null) {
                    NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetWardRequest(provinceId));
                    wardComboBox.setEnabled(false); 
                    wardModel.removeAllElements(); 
                    wardModel.addElement("Đang tải xã/phường...");
                }
            } else {
                wardComboBox.setEnabled(false); 
                wardModel.removeAllElements(); 
                wardModel.addElement("Xã/Phường");
            }
        });
        return form;
    }

    /** Builds the half with the examination: who and what kind, the template, the notes and the conclusion. */
    private JPanel buildCheckupPanel(MainFrame mainFrame) {
        datePicker = createDatePicker();
        statusComboBox = createComboBox(new String[]{"ĐANG KHÁM", "CHỜ KHÁM", "ĐÃ KHÁM"});
        checkupTypeComboBox = createComboBox(new String[]{"PHỤ KHOA", "THAI", "KHÁC"});
        JPanel dateRow = Theme.transparent(new GridBagLayout());
        addToRow(dateRow, datePicker, 1);
        addToRow(dateRow, createFieldName("Trạng thái"), 0);
        addToRow(dateRow, statusComboBox, 1);
        addToRow(dateRow, createFieldName("Loại khám"), 0);
        addToRow(dateRow, checkupTypeComboBox, 1);

        doctorComboBox = createComboBox(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        ultrasoundDoctorComboBox = createComboBox(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        JPanel doctorRow = Theme.transparent(new GridBagLayout());
        addToRow(doctorRow, doctorComboBox, 1);
        addToRow(doctorRow, createFieldName("Bác sĩ siêu âm"), 0);
        addToRow(doctorRow, ultrasoundDoctorComboBox, 1);

        templateComboBox = createComboBox(new String[]{
            "Không sử dụng mẫu",
            "Mẫu khám tổng quát",
            "Mẫu khám thai",
            "Mẫu khám nhi",
            "Mẫu khám tim mạch"
        });
        templateComboBox.addActionListener(e -> handleTemplateSelection());
        imageCountValueLabel = Theme.label("-", Font.BOLD, 15, Theme.INK);
        genderValueLabel = Theme.label("-", Font.BOLD, 15, Theme.INK);
        orientationComboBox = createComboBox(new String[]{"Ngang", "Dọc"});
        orientationComboBox.setPreferredSize(Theme.fieldSize(118));
        orientationComboBox.addActionListener(e -> {
            printType = (String) orientationComboBox.getSelectedItem();
        });
        JButton addTemplateButton = Theme.icon(Theme.button("Thêm mẫu", Theme.INDIGO), "plus", 18);
        addTemplateButton.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 14));
        addTemplateButton.setPreferredSize(Theme.fieldSize(addTemplateButton.getPreferredSize().width));
        addTemplateButton.addActionListener(e -> {
            log.info("Opening template dialog");
            TemplateDialog templateDialog = new TemplateDialog(mainFrame);
            templateDialog.setVisible(true);
        });
        JPanel templateRow = Theme.transparent(new GridBagLayout());
        addToRow(templateRow, templateComboBox, 1);
        addToRow(templateRow, Theme.label("SL ảnh:", Font.PLAIN, 15, Theme.MUTED), 0);
        addToRow(templateRow, imageCountValueLabel, 0);
        addToRow(templateRow, Theme.label("Giới:", Font.PLAIN, 15, Theme.MUTED), 0);
        addToRow(templateRow, genderValueLabel, 0);
        addToRow(templateRow, createFieldName("Hướng in"), 0);
        addToRow(templateRow, orientationComboBox, 0);
        addToRow(templateRow, addTemplateButton, 0);

        JPanel form = Theme.transparent(new GridBagLayout());
        addField(form, 0, 0, 1, "Đơn ngày", dateRow);
        addField(form, 1, 0, 1, "Bác sĩ chỉ định", doctorRow);
        addField(form, 2, 0, 1, "Chọn mẫu", templateRow);

        JSplitPane contentSplitPane = createSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildNotesEditorPanel(), buildSymptomsPanel(), 0.85);
        contentSplitPane.setOneTouchExpandable(true); // Add one-touch expand/collapse buttons

        JPanel checkupInfoPanel = new JPanel(new BorderLayout(0, SPACE));
        checkupInfoPanel.add(form, BorderLayout.NORTH);
        checkupInfoPanel.add(contentSplitPane, BorderLayout.CENTER);
        return checkupInfoPanel;
    }

    /** Builds the list of the visit's medicines and services with their prices. */
    private JPanel buildPrescriptionPanel() {
        rootPrescriptionNode = new DefaultMutableTreeNode("Đơn hiện tại");
        prescriptionTreeModel = new DefaultTreeModel(rootPrescriptionNode);
        prescriptionTree = new JTree(prescriptionTreeModel);
        prescriptionTree.setRootVisible(false);
        prescriptionTree.setShowsRootHandles(true);
        prescriptionTree.setRowHeight(0); // as high as the text needs
        prescriptionTree.setToggleClickCount(1); // a click on the line is enough, the arrow is small
        prescriptionTree.setCellRenderer(new PrescriptionLine());
        JScrollPane treeScrollPane = new JScrollPane(prescriptionTree, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        treeScrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                BasicTreeUI ui = (BasicTreeUI) prescriptionTree.getUI();
                ui.setLeftChildIndent(ui.getLeftChildIndent()); // makes the tree measure its lines again
            }
        });
        treeScrollPane.setBorder(BorderFactory.createEmptyBorder());

        overallTotalCostLabel = Theme.label("", Font.BOLD, 20, Theme.RED);
        JPanel totalCostPanel = Theme.transparent(new BorderLayout());
        totalCostPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(4, 2, 0, 2)));
        totalCostPanel.add(overallTotalCostLabel, BorderLayout.CENTER);
        updatePrescriptionTree(); // Initialize tree display

        JPanel card = createToolCard(new BorderLayout(0, 4), "Đơn thuốc và Dịch vụ (tham khảo)", 216, 136);
        card.add(treeScrollPane, BorderLayout.CENTER);
        card.add(totalCostPanel, BorderLayout.SOUTH);
        return card;
    }

    /** A line in the list of medicines and services. A long one goes on in the next line, so that the dose is never cut off. */
    private static final class PrescriptionLine extends DefaultTreeCellRenderer {
        private static final int HEIGHT = 26;

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
            int level = ((DefaultMutableTreeNode) value).getLevel();
            setFont(tree.getFont().deriveFont(level == 1 ? Font.BOLD : Font.PLAIN));
            super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
            BasicTreeUI ui = (BasicTreeUI) tree.getUI();
            int width = tree.getParent().getWidth() - level * (ui.getLeftChildIndent() + ui.getRightChildIndent()) - 12;
            String text = value.toString();
            if (width > 0 && getFontMetrics(getFont()).stringWidth(text) > width) {
                setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;"));
                ((View) getClientProperty(BasicHTML.propertyKey)).setSize(width, 0); // sets its height too
            }
            return this;
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(size.width, Math.max(HEIGHT, size.height));
        }
    }

    /** Builds the big buttons below the medicines. */
    private JPanel buildActionPanel() {
        Object[][] buttonData = { // name of the action, text, icon, colour, key
            {"medicine", "Thêm thuốc", "medicine", Theme.TEAL, null},
            {"service", "Thêm DV", "service", Theme.ORANGE, null},
            {"printer", "In toa thuốc", "printer", Theme.PURPLE, "F7"},
            {"save", "Lưu", "save", Theme.INDIGO, "F8"},
            {"loupe", "Lưu & Xem KQ", "search", Theme.CYAN, "F9"},
            {"ultrasound", "Lưu & In KQ", "ultrasound", Theme.ACCENT, "F10"}
        };

        // Create array to store action buttons for later access
        actionButtons = new JButton[buttonData.length];
        JPanel actions = Theme.transparent(new GridLayout(2, 3, SPACE, SPACE));
        for (int i = 0; i < buttonData.length; i++) {
            String name = (String) buttonData[i][0];
            JButton button = createActionButton((String) buttonData[i][1], (String) buttonData[i][2], (Color) buttonData[i][3], (String) buttonData[i][4]);
            button.setEnabled(false); // Disabled by default
            button.addActionListener(e -> handleActionPanelClick(name));
            actionButtons[i] = button;
            actions.add(button);
        }

        clearDriveButton = createUtilityButton("Xóa trên Drive", "trash-2", Theme.RED);
        clearDriveButton.setToolTipText("Xóa phiếu và ảnh của lượt khám này trên Google Drive. Ảnh trong phần mềm vẫn còn.");
        clearDriveButton.addActionListener(e -> clearDrive());
        qrButton = createUtilityButton("Drive + QR: TẮT", "upload-cloud", Theme.GRAY);
        qrButton.setToolTipText("BẬT: phiếu KQ có mã QR, và khi in, phiếu cùng ảnh đã chọn và ảnh có dấu Drive được gửi lên Google Drive, thay cho lần in trước. TẮT: không có mã QR, không gửi gì.");
        qrButton.addActionListener(e -> {
            LocalStorage.ultrasoundQrChoices.put(selectedCheckupId, !isQrWanted());
            updateQrButton();
            if (currentCheckupMediaPath != null) {
                loadAndDisplayImages(currentCheckupMediaPath); // the Drive marks show whether it is on
            }
        });
        prenatalFormButton = createUtilityButton("Phiếu khám thai", "clipboard", Theme.SLATE);
        prenatalFormButton.addActionListener(e -> openPrenatalForm());
        updateQrButton();
        JPanel utilities = Theme.transparent(new GridLayout(1, 3, SPACE, 0));
        utilities.add(clearDriveButton);
        utilities.add(qrButton);
        utilities.add(prenatalFormButton);

        JPanel actionPanel = Theme.transparent(new BorderLayout(0, SPACE));
        actionPanel.add(actions, BorderLayout.CENTER);
        actionPanel.add(utilities, BorderLayout.NORTH); // above, so that the big buttons stay where they always were
        return actionPanel;
    }

    private static JButton createActionButton(String text, String icon, Color color, String key) {
        boolean low = Theme.isLowScreen();
        JButton button = Theme.shortcut(Theme.iconAbove(Theme.button(text, color), icon, low ? 22 : 30), key);
        button.setIconTextGap(low ? 1 : 4);
        button.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        button.setPreferredSize(new Dimension(button.getPreferredSize().width, low ? 56 : 78));
        return button;
    }

    private static JButton createUtilityButton(String text, String icon, Color color) {
        JButton button = Theme.button(text, color);
        if (!Theme.isNarrowScreen()) {
            Theme.icon(button, icon, 18);
        }
        button.setFont(Theme.font(Font.BOLD, 14));
        button.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        button.setPreferredSize(Theme.fieldSize(button.getPreferredSize().width));
        return button;
    }

    /** Builds the top row: the waiting list, a new patient, and beside them what has just happened. */
    private JPanel buildTopPanel(MainFrame mainFrame) {
        openQueueButton = createTopButton("Danh sách chờ", "list", Theme.ORANGE, "F1");
        openQueueButton.addActionListener(e -> {
            // Always fetch the latest queue to avoid cross-client mismatch
            updateQueue();
            if (queueManagementPage != null) {
                queueManagementPage.restoreFilterFromStorage();
                queueManagementPage.applyFilters();
            }
            queueManagementPage.setVisible(true);
            queueManagementPage.toFront();
        });

        addPatientButton = createTopButton("THÊM BN", "user-plus", Theme.INDIGO, "F2");
        addPatientButton.addActionListener(e -> {
            // Unregister the listener from the parent page to avoid conflicts
            ClientHandler.deleteListener(GetWardResponse.class, wardResponseListener);

            // Dispose any existing dialog to ensure clean listener removal
            if (addDialog != null) {
                addDialog.dispose();
            }
            addDialog = new AddDialog(mainFrame) {
                @Override
                public void dispose() {
                    super.dispose();
                    addDialog = null;  // Clear the reference when dialog is disposed
                    // Re-register the listener after the dialog is actually disposed
                    ClientHandler.addResponseListener(GetWardResponse.class, wardResponseListener);
                    log.info("AddDialog disposed, re-registered ward listener for CheckUpPage.");
                }
            };
            
            // Show the dialog without blocking the main thread
            SwingUtilities.invokeLater(() -> {
                addDialog.setVisible(true);
                // The re-registration will now happen inside the dispose() override
            });

            updateUpdateQueue();
        });

        JPanel buttons = Theme.transparent(new BorderLayout(SPACE, 0));
        buttons.add(openQueueButton, BorderLayout.WEST);
        buttons.add(addPatientButton, BorderLayout.CENTER);
        buttons.add(createCallButtons(), BorderLayout.EAST);

        callingStatusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusPanel.setLayout(new BorderLayout());
        statusPanel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusPanel.add(callingStatusLabel, BorderLayout.CENTER);
        statusPanel.setVisible(false); // until there is something to tell

        JPanel topPanel = Theme.transparent(new BorderLayout(SPACE, 0));
        topPanel.add(buttons, BorderLayout.WEST);
        topPanel.add(statusPanel, BorderLayout.CENTER);
        return topPanel;
    }

    /** Calls the open patient into the room of this station; the arrow beside it chooses the room. */
    private JPanel createCallButtons() {
        callPatientButton = createTopButton("Gọi BN", "volume-2", Theme.ACCENT, "");
        callPatientButton.addActionListener(e -> handleCallPatient());
        showOwnRoom();
        JButton roomButton = createTopButton("", "chevron-down", Theme.ACCENT, null);
        roomButton.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        roomButton.setToolTipText("Chọn phòng của máy này");
        roomButton.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (int i = 1; i <= TvQueue.ROOMS; i++) {
                int room = i;
                JMenuItem item = new JCheckBoxMenuItem("Phòng " + room, room == TvQueue.ownRoom());
                item.setFont(FIELD_FONT);
                item.addActionListener(chosen -> {
                    TvQueue.setOwnRoom(room);
                    showOwnRoom();
                });
                menu.add(item);
            }
            menu.show(roomButton, 0, roomButton.getHeight() + 2);
        });
        JPanel buttons = Theme.transparent(new BorderLayout(3, 0));
        buttons.add(callPatientButton, BorderLayout.CENTER);
        buttons.add(roomButton, BorderLayout.EAST);
        return buttons;
    }

    private void showOwnRoom() {
        Theme.shortcut(callPatientButton, "P" + TvQueue.ownRoom());
        callPatientButton.setToolTipText("Gọi bệnh nhân đang mở vào Phòng " + TvQueue.ownRoom());
        callPatientButton.repaint();
    }

    private static JButton createTopButton(String text, String icon, Color color, String key) {
        boolean low = Theme.isLowScreen();
        JButton button = Theme.shortcut(Theme.icon(Theme.button(text, color), icon, 22), key);
        button.setFont(Theme.font(Font.BOLD, low ? 16 : 17));
        button.setBorder(BorderFactory.createEmptyBorder(low ? 7 : 11, 18, low ? 7 : 11, 14));
        return button;
    }

    /** Tells in the top row what has just happened. */
    private void showStatus(String text, Color color) {
        callingStatusLabel.setText(text);
        callingStatusLabel.setToolTipText(text); // a long one can be cut off
        callingStatusLabel.setForeground(RoundedButtonUI.shade(color, 0.25f));
        statusPanel.setBackground(Theme.tint(color));
        statusPanel.setVisible(true);
    }

    /** Registers all server response listeners used by this page. */
    private void registerResponseListeners() {
        ClientHandler.addResponseListener(GetCheckUpQueueResponse.class, checkUpQueueListener);
        ClientHandler.addResponseListener(GetCheckUpQueueUpdateResponse.class, checkUpQueueUpdateListener);
        ClientHandler.addResponseListener(GetPatientHistoryResponse.class, patientHistoryListener);
        ClientHandler.addResponseListener(GetOrderInfoByCheckupRes.class, orderInfoByCheckupListener);
        ClientHandler.addResponseListener(GetWardResponse.class, wardResponseListener);
        ClientHandler.addResponseListener(GetAllTemplatesRes.class, getAllTemplatesListener);
        ClientHandler.addResponseListener(UploadCheckupImageResponse.class, uploadImageResponseListener);
        ClientHandler.addResponseListener(UploadCheckupPdfResponse.class, uploadPdfResponseListener);
        ClientHandler.addResponseListener(SyncCheckupImagesResponse.class, syncImagesResponseListener);
        ClientHandler.addResponseListener(DeleteCheckupImageResponse.class, deleteImageResponseListener);
        ClientHandler.addResponseListener(SaveCheckupRes.class, saveCheckupResponseListener);
    }

    /** Builds the RTF notes editor ("Nội dung") panel including its formatting toolbar. */
    private JPanel buildNotesEditorPanel() {
        notesField = new JTextPane();
        notesField.setContentType("text/rtf");
        // addSelectAllOnFocus(notesField); // Do NOT select all for notes field
        
        // Set default font and size
        notesField.setFont(new Font("Arial", Font.PLAIN, 16));
        
        // Set up RTF editor kit with proper character encoding
        RTFEditorKit rtfKit = new RTFEditorKit();
        notesField.setEditorKit(rtfKit);
        
        // Set up document properties
        Document doc = notesField.getDocument();
        doc.putProperty("IgnoreCharsetDirective", Boolean.TRUE);
        
        // Set up empty default template
        String defaultTemplate = "{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1033{\\fonttbl{\\f0\\fnil\\fcharset163 Arial;}}\n" +
                               "{\\colortbl ;\\red0\\green0\\blue0;}\n" +
                               "\\viewkind4\\uc1\\pard\\cf1\\f0\\fs32\\par}";
        setRtfContentFromString(defaultTemplate);
        
        // Add tab support - 4 spaces per tab
        notesField.getInputMap().put(KeyStroke.getKeyStroke("TAB"), "insertTab");
        notesField.getActionMap().put("insertTab", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                notesField.replaceSelection("    ");
            }
        });

        // Set default RTF template with proper Vietnamese character support
        String defaultRtfTemplate = "{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1033{\\fonttbl{\\f0\\fnil\\fcharset163 Arial;}}\n" +
                                  "{\\colortbl ;\\red0\\green0\\blue0;}\n" +
                                  "\\viewkind4\\uc1\\pard\\cf1\\f0\\fs32\\par}";
        try {
            notesField.getDocument().remove(0, notesField.getDocument().getLength());
            new RTFEditorKit().read(new ByteArrayInputStream(defaultRtfTemplate.getBytes("UTF-8")), 
                                  notesField.getDocument(), 0);
        } catch (Exception e) {
            log.error("Error setting default RTF template", e);
        }
        
        // Undo/redo + copy/cut/paste key bindings
        notesUndoManager = new UndoManager();
        notesField.getDocument().addUndoableEditListener(notesUndoManager);
        setupNotesEditorKeyBindings();


        JButton boldButton = createToolButton(new StyledEditorKit.BoldAction(), "B", "In đậm (Ctrl+B)");
        JButton italicButton = createToolButton(new StyledEditorKit.ItalicAction(), "<html><i>I</i></html>", "In nghiêng (Ctrl+I)");
        JButton underlineButton = createToolButton(new StyledEditorKit.UnderlineAction(), "<html><u>U</u></html>", "Gạch chân (Ctrl+U)");

        // Font family selector
        String[] fontFamilies = {"Arial", "Arial", "Verdana", "Courier New", "Tahoma", "Calibri"};
        JComboBox<String> fontFamilyComboBox = new JComboBox<>(fontFamilies);
        fontFamilyComboBox.setSelectedItem("Arial"); // Match default font of notesField
        fontFamilyComboBox.setToolTipText("Phông chữ");
        fontFamilyComboBox.setPreferredSize(Theme.fieldSize(140));
        fontFamilyComboBox.addActionListener(e -> {
            String fontFamily = (String) fontFamilyComboBox.getSelectedItem();
            if (fontFamily != null) {
                MutableAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setFontFamily(attr, fontFamily);
                notesField.getStyledDocument().setCharacterAttributes(
                    notesField.getSelectionStart(),
                    notesField.getSelectionEnd() - notesField.getSelectionStart(),
                    attr, false);
            }
        });

        // Font size spinner
        SpinnerModel sizeModel = new SpinnerNumberModel(20, 8, 72, 2); // Default 20, min 8, max 72, step 2
        JSpinner sizeSpinner = new JSpinner(sizeModel);
        sizeSpinner.setToolTipText("Cỡ chữ (Cỡ chữ JasperReport = giá trị / 2)");
        sizeSpinner.setPreferredSize(Theme.fieldSize(80));
        sizeSpinner.addChangeListener(e -> {
            int size = (int) sizeSpinner.getValue();
            MutableAttributeSet attr = new SimpleAttributeSet();
            StyleConstants.setFontSize(attr, size);
            notesField.getStyledDocument().setCharacterAttributes(
                notesField.getSelectionStart(),
                notesField.getSelectionEnd() - notesField.getSelectionStart(),
                attr, false);
        });

        // Color chooser button
        JButton colorButton = createToolButton(null, "Màu", "Chọn màu chữ");
        colorButton.addActionListener(e -> {
            Color newColor = JColorChooser.showDialog(CheckUpPage.this, "Chọn màu chữ", notesField.getForeground());
            if (newColor != null) {
                MutableAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setForeground(attr, newColor);
                notesField.setCharacterAttributes(attr, false);
            }
        });

        JToolBar notesToolbar = new JToolBar(JToolBar.HORIZONTAL);
        notesToolbar.setFloatable(false);
        notesToolbar.setOpaque(true);
        notesToolbar.setBackground(Theme.HEADER);
        notesToolbar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 1, 0, 1, Theme.FIELD_LINE),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        for (JComponent tool : new JComponent[] {fontFamilyComboBox, sizeSpinner, boldButton, italicButton, underlineButton, colorButton}) {
            tool.setMaximumSize(tool.getPreferredSize());
            notesToolbar.add(tool);
            notesToolbar.add(Box.createHorizontalStrut(tool == sizeSpinner || tool == underlineButton ? 12 : 4));
        }

        // The toolbar lies directly on the text, so that both look like one part
        JScrollPane notesScrollPane = new JScrollPane(notesField);
        notesScrollPane.setPreferredSize(new Dimension(0, 240)); // or more, if there is room
        JPanel editor = Theme.transparent(new BorderLayout());
        editor.add(notesToolbar, BorderLayout.NORTH);
        editor.add(notesScrollPane, BorderLayout.CENTER);
        JPanel leftPanel = new JPanel(new BorderLayout(0, 4));
        leftPanel.add(createFieldName("Nội dung (chú thích)"), BorderLayout.NORTH);
        leftPanel.add(editor, BorderLayout.CENTER);
        return leftPanel;
    }

    private static JButton createToolButton(Action action, String text, String toolTip) {
        JButton button = Theme.paintPlain(new JButton(action));
        button.setText(text);
        button.setFont(Theme.font(Font.BOLD, 16));
        button.setBorder(BorderFactory.createEmptyBorder(2, 12, 2, 12));
        button.setPreferredSize(Theme.fieldSize(Math.max(42, button.getPreferredSize().width)));
        button.setToolTipText(toolTip);
        return button;
    }

    /** Builds the right-hand panel containing Đề nghị / Chẩn đoán / Kết luận and the re-checkup picker. */
    private JPanel buildSymptomsPanel() {
        suggestionField = createTextArea();
        diagnosisField = createTextArea();
        conclusionField = createTextArea();

        needRecheckupCheckbox = new JCheckBox("Tái khám:");
        needRecheckupCheckbox.setFont(Theme.font(Font.BOLD, 15));
        needRecheckupCheckbox.addActionListener(e -> {
            boolean selected = needRecheckupCheckbox.isSelected();
            recheckupDatePicker.setEnabled(selected);
            recheckupDatePicker.getJFormattedTextField().setEditable(selected);
            if(recheckupDatePickerButton != null) {
                recheckupDatePickerButton.setEnabled(selected);
            }
            if (!selected) {
                // Clear the date if checkbox is unchecked
                recheckupDatePicker.getModel().setValue(null);
            }
        });
        recheckupDatePicker = createDatePicker();
        // Find and store the button component
        for (Component comp : recheckupDatePicker.getComponents()) {
            if (comp instanceof JButton) {
                recheckupDatePickerButton = (JButton) comp;
                break;
            }
        }
        recheckupDatePicker.setEnabled(false); // Initially disabled until checkbox is checked
        recheckupDatePicker.getJFormattedTextField().setEditable(false);
        if (recheckupDatePickerButton != null) {
            recheckupDatePickerButton.setEnabled(false);
        }
        JPanel recheckupPanel = Theme.transparent(new BorderLayout(6, 0));
        recheckupPanel.add(needRecheckupCheckbox, BorderLayout.WEST);
        recheckupPanel.add(recheckupDatePicker, BorderLayout.CENTER);
        JPanel suggestionPanel = createTextPanel("Đề nghị", suggestionField);
        suggestionPanel.add(recheckupPanel, BorderLayout.SOUTH);

        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setPreferredSize(new Dimension(280, 0));
        rightPanel.setMinimumSize(new Dimension(230, 0));
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = 0;
        cell.weightx = 1;
        cell.weighty = 1;
        cell.fill = GridBagConstraints.BOTH;
        rightPanel.add(suggestionPanel, cell);
        cell.insets = new Insets(SPACE, 0, 0, 0);
        rightPanel.add(createTextPanel("Chẩn đoán", diagnosisField), cell);
        rightPanel.add(createTextPanel("Kết luận", conclusionField), cell);
        return rightPanel;
    }

    private JTextArea createTextArea() {
        JTextArea textArea = new JTextArea(2, 10);
        textArea.setFont(FIELD_FONT);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        setupTextAreaEditorKeyBindings(textArea);
        return textArea;
    }

    private static JPanel createTextPanel(String title, JTextArea textArea) {
        JPanel panel = Theme.transparent(new BorderLayout(0, 4));
        panel.add(createFieldName(title), BorderLayout.NORTH);
        panel.add(new JScrollPane(textArea), BorderLayout.CENTER);
        return panel;
    }

    /** Builds the "Lịch sử khám bệnh" (patient history) table panel. */
    private JPanel buildHistoryPanel() {
        historyModel = new DefaultTableModel(this.history, HISTORY_COLUMNS) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        historyTable = new JTable(historyModel);
        historyTable.setRowHeight(34);
        setHistoryColumnWidths();
        historyTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) { // Single click is enough
                    int selectedRow = historyTable.getSelectedRow();
                    // Check if the row index is valid for our data array
                    if (selectedRow >= 0 && history != null && selectedRow < history.length) {
                        String[] selectedHistory = history[selectedRow];
                        // Ensure the selected record has enough data fields (now need 15 for vitals)
                        if (selectedHistory != null && selectedHistory.length >= 15) {
                            String checkupId = selectedHistory[1];
                            String patientName = (customerLastNameField.getText().trim() + " " + customerFirstNameField.getText().trim()).trim();
                            String checkupDate = selectedHistory[0];
                            String suggestion = selectedHistory[2];
                            String diagnosis = selectedHistory[3];
                            String notes = selectedHistory[5];
                            String conclusion = selectedHistory[7];
                            String reCheckupDate = selectedHistory[8];
                            String doctorName = selectedHistory[9] + " " + selectedHistory[10];
                            String customerHeight = selectedHistory[11]; // customer_height
                            String customerWeight = selectedHistory[12]; // customer_weight
                            String heartRate = selectedHistory[13]; // heart_beat
                            String bloodPressure = selectedHistory[14]; // blood_pressure

                            openHistoryViewDialog(checkupId, patientName, checkupDate, suggestion, diagnosis, conclusion, notes, reCheckupDate, doctorName, customerHeight, customerWeight, heartRate, bloodPressure);
                        } else {
                            log.warn("Selected history record has incomplete data. Length: {}", (selectedHistory != null ? selectedHistory.length : "null"));
                        }
                    }
                }
            }
        });
        JPanel historyPanel = Theme.transparent(new BorderLayout(0, 6));
        historyPanel.add(createFieldName("Lịch sử khám bệnh"), BorderLayout.NORTH);
        historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        historyPanel.setPreferredSize(new Dimension(0, 175)); // or more, if there is room
        return historyPanel;
    }

    private void setHistoryColumnWidths() {
        int[] widths = {110, 110, 330, 85, 95, 90, 95};
        for (int i = 0; i < widths.length; i++) {
            historyTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void addSelectAllOnFocus(JTextComponent textComponent) {
        textComponent.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                SwingUtilities.invokeLater(textComponent::selectAll);
            }
        });
    }

    private void setupDateFieldForDirectInput(JDatePickerImpl datePicker) {
        JFormattedTextField textField = datePicker.getJFormattedTextField();
        
        // Make sure the field is editable
        textField.setEditable(true);
        
        addSelectAllOnFocus(textField);

        // Add key listener for better input handling
        textField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // Allow tab navigation
                if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    textField.transferFocus();
                }
            }
        });
    }

    /**
     * Creates a date comparator for table sorting that properly handles dd/MM/yyyy format dates
     * @return Comparator for date strings in dd/MM/yyyy format
     */
    private Comparator<String> createDateComparator() {
        return new Comparator<String>() {
            // Use Vietnam timezone (UTC+7) for consistent date comparison
            private final SimpleDateFormat dateFormat = DateUtils.createVietnamDateFormat("dd/MM/yyyy");
            
            @Override
            public int compare(String date1, String date2) {
                try {
                    if (date1 == null || date1.trim().isEmpty()) {
                        return date2 == null || date2.trim().isEmpty() ? 0 : 1;
                    }
                    if (date2 == null || date2.trim().isEmpty()) {
                        return -1;
                    }
                    
                    Date d1 = dateFormat.parse(date1.trim());
                    Date d2 = dateFormat.parse(date2.trim());
                    return d1.compareTo(d2);
                } catch (ParseException e) {
                    // If parsing fails, fall back to string comparison
                    return date1.compareTo(date2);
                }
            }
        };
    }

    /**
     * Helper method to get the patient of the open visit: from the queue, which is newer, or as it was opened
     * @return The currently selected Patient object, or null if none selected
     */
    private Patient getCurrentSelectedPatient() {
        if (selectedCheckupId == null) {
            return null;
        }
        
        // Find the patient in the queue by checkupId
        for (Patient patient : patientQueue) {
            if (patient != null && selectedCheckupId.equals(patient.getCheckupId())) {
                return patient;
            }
        }
        return openedPatient != null && selectedCheckupId.equals(openedPatient.getCheckupId()) ? openedPatient : null;
    }

    /** Whether the ultrasound result of the open visit carries the QR code: as chosen for this visit, else the default. */
    private boolean isQrWanted() {
        return LocalStorage.ultrasoundQrChoices.getOrDefault(selectedCheckupId, LocalStorage.printUltrasoundQr);
    }

    public void updateQrButton() {
        boolean on = isQrWanted();
        qrButton.setText(on ? "Drive + QR: BẬT" : "Drive + QR: TẮT");
        qrButton.setBackground(on ? Theme.GREEN : Theme.GRAY);
        qrButton.setEnabled(selectedCheckupId != null);
        boolean clearing = clearingVisits.contains(selectedCheckupId);
        clearDriveButton.setText(clearing ? "Đang xóa..." : "Xóa trên Drive");
        clearDriveButton.setEnabled(selectedCheckupId != null && !clearing);
        prenatalFormButton.setEnabled(selectedCheckupId != null);
    }

    /** After a warning, removes the result and images of the open visit from Google Drive, not from the program. */
    private void clearDrive() {
        String checkupId = selectedCheckupId;
        Patient patient = getCurrentSelectedPatient();
        String name = patient == null ? "" : " của " + patient.getCustomerLastName() + " " + patient.getCustomerFirstName();
        String[] options = {"Xóa", "Hủy"};
        int choice = JOptionPane.showOptionDialog(this,
                "Xóa phiếu siêu âm và ảnh trên Google Drive?\n\n"
                        + "Lượt khám " + checkupId + name + "\n\n"
                        + "Bệnh nhân quét mã QR sẽ không còn thấy kết quả.\n"
                        + "Ảnh trong phần mềm vẫn còn. Nếu in lại khi đang BẬT, kết quả sẽ được gửi lại.",
                "Xóa trên Google Drive", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        if (choice != 0 || !checkupId.equals(selectedCheckupId)) {
            return;
        }
        clearingVisits.add(checkupId);
        updateQrButton();
        CompletableFuture<VisitShareResponse> request;
        synchronized (lastPrints) {
            lastPrints.put(checkupId, new Object()); // a print that is still being sent must not come back
            request = VisitShare.clear(checkupId);
        }
        request.whenComplete((answer, error) -> SwingUtilities.invokeLater(() -> {
            clearingVisits.remove(checkupId);
            updateQrButton();
            boolean cleared = error == null && answer.isSuccess();
            if (!cleared) {
                log.error("Checkup {} was not cleared on Google Drive: {}", checkupId, answer, error);
            }
            String message = error != null ? "Máy chủ chưa trả lời." : answer.getMessage();
            JOptionPane.showMessageDialog(this, cleared
                            ? message.isEmpty() ? "Đã xóa phiếu và ảnh của lượt khám " + checkupId + " trên Google Drive." : message
                            : "Chưa xóa được kết quả của lượt khám " + checkupId + " trên Google Drive.\n" + message,
                    "Google Drive", cleared ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        }));
    }

    /** The link for the QR code of the result; empty for no QR code, null if the doctor does not want to go on. */
    private String qrUrlForResult() {
        if (!isQrWanted() || selectedCheckupId == null) {
            return "";
        }
        String checkupId = selectedCheckupId;
        VisitShareResponse answer = VisitShare.askLink(this, checkupId);
        if (!checkupId.equals(selectedCheckupId)) {
            return null; // the visit was closed meanwhile
        }
        if (answer.isSuccess() && answer.getUrl() != null && !answer.getUrl().isBlank()) {
            return answer.getUrl();
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Không có mã QR: " + answer.getMessage() + "\nTiếp tục mà không có mã QR?",
                "Mã QR", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION ? "" : null;
    }

    /** Sends the printed result of the open visit with its ticked and marked images to Google Drive; to be run once it is printed. */
    private Runnable shareOf(String qrUrl, JasperPrint result) {
        String checkupId = selectedCheckupId;
        List<String> images = Stream.concat(selectedImagesForPrint.stream(), driveOnlyImages.stream().filter(this::isOfOpenVisit))
                .map(File::getName).distinct().toList();
        return () -> {
            if (!qrUrl.isEmpty()) {
                Object print = new Object();
                lastPrints.put(checkupId, print);
                shareResult(checkupId, images, result, print);
            }
        };
    }

    private void shareResult(String checkupId, List<String> images, JasperPrint result, Object print) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return ResultPdf.of(result);
            } catch (JRException e) {
                throw new CompletionException(e);
            }
        }).thenCompose(pdf -> {
            synchronized (lastPrints) {
                return lastPrints.get(checkupId) == print ? VisitShare.share(checkupId, images, pdf)
                        : CompletableFuture.<VisitShareResponse>completedFuture(null);
            }
        }).whenComplete((answer, error) -> {
            if (lastPrints.get(checkupId) != print || error == null && answer.isSuccess()) {
                return; // the visit was printed again or cleared meanwhile, or it worked
            }
            log.error("The result of checkup {} was not sent to Google Drive: {}", checkupId, answer, error);
            Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
            String reason = cause == null ? answer.getMessage()
                    : cause instanceof TimeoutException ? "Máy chủ chưa trả lời." : "Không tạo được tệp PDF của phiếu.";
            SwingUtilities.invokeLater(() -> {
                String[] options = {"Thử lại", "Đóng"};
                int choice = JOptionPane.showOptionDialog(this,
                        "Chưa gửi được kết quả của lượt khám " + checkupId + " lên Google Drive.\n" + reason,
                        "Google Drive", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
                if (choice == 0 && lastPrints.get(checkupId) == print) {
                    shareResult(checkupId, images, result, print);
                }
            });
        });
    }

    /** Runs the task when the result is printed from its preview; only looking at it does nothing. */
    private void afterPrintFrom(JasperViewer viewer, JasperPrint result, Runnable task) throws ReflectiveOperationException {
        Field field = JRViewerToolbar.class.getDeclaredField("btnPrint");
        field.setAccessible(true);
        JButton print = (JButton) field.get(findToolbar(viewer.getContentPane()));
        for (ActionListener listener : print.getActionListeners()) {
            print.removeActionListener(listener); // it does not tell whether the result was printed or cancelled
        }
        print.addActionListener(e -> {
            print.setEnabled(false);
            new Thread(() -> {
                try {
                    if (JasperPrintManager.printReport(result, true)) {
                        task.run();
                    }
                } catch (JRException | RuntimeException ex) {
                    log.error("Error printing from the preview", ex);
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(viewer,
                            "Không thể in: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE));
                } finally {
                    SwingUtilities.invokeLater(() -> print.setEnabled(true));
                }
            }, "print-preview").start();
        });
    }

    private static JRViewerToolbar findToolbar(Container container) {
        for (Component child : container.getComponents()) {
            JRViewerToolbar toolbar = child instanceof JRViewerToolbar found ? found
                    : child instanceof Container inner ? findToolbar(inner) : null;
            if (toolbar != null) {
                return toolbar;
            }
        }
        return null;
    }

    private void requestOrderInfo(String checkupId) {
        pendingOrderInfoCheckupId = checkupId;
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetOrderInfoByCheckupReq(checkupId));
    }

    /** Medicines and services may only be changed or printed once the stored ones are known. */
    private boolean isPrescriptionLoaded() {
        if (medicinePrescription != null && servicePrescription != null) {
            return true;
        }
        requestOrderInfo(selectedCheckupId);
        JOptionPane.showMessageDialog(this, "Thuốc và dịch vụ của lượt khám này chưa tải xong. Vui lòng thử lại.",
                "Đang tải", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    /** A rare extra form, printed next to the ultrasound result. It takes the visit as it is on the screen and changes nothing. */
    private void openPrenatalForm() {
        if (checkupIdField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Hãy mở một lượt khám trước.", "Phiếu khám thai", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> address = new ArrayList<>(List.of(customerAddressField.getText().trim()));
        for (JComboBox<String> part : List.of(wardComboBox, provinceComboBox)) {
            if (part.getSelectedIndex() > 0) { // the first one is only the name of the list
                address.add(String.valueOf(part.getSelectedItem()));
            }
        }
        address.removeIf(String::isBlank);
        DoctorItem doctor = (DoctorItem) doctorComboBox.getSelectedItem();
        new PrenatalForm(mainFrame, new PrenatalForm.Visit(checkupIdField.getText(), customerIdField.getText(),
                (customerLastNameField.getText().trim() + " " + customerFirstNameField.getText().trim()).trim(),
                dobPicker.getJFormattedTextField().getText(), (String) genderComboBox.getSelectedItem(),
                String.join(", ", address), datePicker.getJFormattedTextField().getText(), diagnosisField.getText(),
                conclusionField.getText(), suggestionField.getText(), recheckupDatePicker.getJFormattedTextField().getText(),
                doctor == null ? "" : doctor.getName())).setVisible(true);
    }

    private void handleActionPanelClick(String name) {
        if (List.of("service", "medicine", "printer").contains(name) && !isPrescriptionLoaded()) {
            return;
        }
        switch (name) {
            case "service":
                serDialog = new ServiceDialog(mainFrame, this.servicePrescription);
                serDialog.setVisible(true);
                servicePrescription = serDialog.getServicePrescription();
                updatePrescriptionTree(); 
                log.info("Service prescription: {}", (Object) servicePrescription);
                break;
            case "save":
                int option = JOptionPane.showOptionDialog(null, "Bạn có muốn lưu các thay đổi?",
                        "Lưu thay đổi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                        null, null, null);
                if (option == JOptionPane.NO_OPTION) {
                    return;
                }

                String statusToSave = (String) statusComboBox.getSelectedItem();
                pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;
                handleSave();
                // UI feedback is handled when the server confirms in handleSaveCheckupResponse().
                break;
            case "medicine":
                medDialog = new MedicineDialog(mainFrame, this.medicinePrescription);
                medDialog.setVisible(true);
                medicinePrescription = medDialog.getMedicinePrescription();
                updatePrescriptionTree(); 
                log.info("Medicine prescription: {}", (Object) medicinePrescription);
                break;
            case "printer":
                if ((medicinePrescription == null || medicinePrescription.length == 0) &&
                    (servicePrescription == null || servicePrescription.length == 0)) {
                    // make a dialog saying that there are no medicine or service
                    JOptionPane.showMessageDialog(this, "Không có thuốc hoặc dịch vụ để in.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                // Separate regular medications and supplements
                List<String[]> regularMeds = new ArrayList<>();
                List<String[]> supplements = new ArrayList<>();
                
                if (medicinePrescription != null) {
                    for (String[] med : medicinePrescription) {
                        // The supplement flag is at index 10 (after returned from the med dialog)
                        if ("1".equals(med[10])) {
                            log.info("Supplement: {}", med[1]);
                            supplements.add(med);
                        } else {
                            log.info("Regular medicine: {}", med[1]);
                            regularMeds.add(med);
                        }
                    }
                }
                
                Patient printerPatient = getCurrentSelectedPatient();
                String printerPatientDriveUrl = (printerPatient != null) ? printerPatient.getDriveUrl() : "";

                DoctorItem selectedDoctor = (DoctorItem) doctorComboBox.getSelectedItem();
                String doctorName = (selectedDoctor != null) ? selectedDoctor.getName() : "";
                
                // Show papaer size dialog 
                String paperSize = (String) JOptionPane.showInputDialog(this, "Chọn kích thước giấy in:", "Chọn kích thước giấy in", JOptionPane.QUESTION_MESSAGE, null, new Object[] {"A4", "A5"}, "A4");
                if (paperSize == null) {
                    return;
                }

                MedicineInvoice medicineInvoice = new MedicineInvoice(checkupIdField.getText(),
                        customerLastNameField.getText() + " " + customerFirstNameField.getText(),
                        dobPicker.getJFormattedTextField().getText(), customerPhoneField.getText(),
                        genderComboBox.getSelectedItem().toString(),
                        customerAddressField.getText()  + ", " + (wardComboBox.getSelectedItem() != null ? wardComboBox.getSelectedItem().toString() : "") + ", " + (provinceComboBox.getSelectedItem() != null ? provinceComboBox.getSelectedItem().toString() : ""),
                        doctorName.toUpperCase(), 
                        diagnosisField.getText(),
                        conclusionField.getText(),
                        printerPatientDriveUrl,
                        regularMeds.toArray(new String[0][]),
                        servicePrescription,
                        supplements.toArray(new String[0][]), // Pass supplements
                        paperSize
                );
                // First, show the print preview to the user
                try {
                    medicineInvoice.showDirectJasperViewer(); 
                    medicineInvoice.generatePdfBytesAsync().thenAccept(pdfBytes -> {
                        if (pdfBytes != null && pdfBytes.length > 0) {
                            String checkupId = checkupIdField.getText();
                            String fileName = "medserinvoice.pdf";
                            String pdfType = "medserinvoice";

                            log.info("Uploading {} ({}) for checkupId: {}", fileName, pdfType, checkupId);

                            UploadCheckupPdfRequest request = new UploadCheckupPdfRequest(checkupId, pdfBytes, fileName, pdfType);
                            NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
                        }
                    }).exceptionally(ex -> {
                        log.error("Failed to generate or upload medicine invoice PDF", ex);
                        // Show error in the UI thread
                        SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(this, "Lỗi khi tạo hoặc tải lên file PDF hóa đơn: " + ex.getMessage(), "Lỗi PDF", JOptionPane.ERROR_MESSAGE)
                        );
                        return null;
                    });
                } catch (Exception e) {
                    log.error("Failed to show direct JasperViewer", e);
                    JOptionPane.showMessageDialog(this, "Lỗi khi hiển thị hộp thoại in: " + e.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
                }

                
                break;
            case "ultrasound": // This case now handles "Lưu & In"

                 if (photoNum != 0 && selectedImagesForPrint.size() > photoNum) {
                    JOptionPane.showMessageDialog(this,
                            "Số lượng ảnh đã chọn (" + selectedImagesForPrint.size() + ") nhiều hơn số lượng cho phép trong mẫu (" + photoNum + ").",
                            "Quá nhiều ảnh", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Step 2: Attempt to create the report object BEFORE saving anything.
                String printQrUrl = qrUrlForResult();
                if (printQrUrl == null) {
                    return;
                }
                
                DoctorItem selectedDoctorForPrint = (DoctorItem) doctorComboBox.getSelectedItem();
                String doctorNameForPrint = (selectedDoctorForPrint != null) ? selectedDoctorForPrint.getName() : "";
                
                DoctorItem selectedUltrasoundDoctorForPrint = (DoctorItem) ultrasoundDoctorComboBox.getSelectedItem();
                String ultrasoundDoctorNameForPrint = (selectedUltrasoundDoctorForPrint != null) ? selectedUltrasoundDoctorForPrint.getName() : "";
                
                UltrasoundResult ultrasoundResultPrint = new UltrasoundResult(
                        checkupIdField.getText(),
                        customerLastNameField.getText() + " " + customerFirstNameField.getText(),
                        dobPicker.getJFormattedTextField().getText(),
                        (String) genderComboBox.getSelectedItem(),
                        customerAddressField.getText() +  ", " + (wardComboBox.getSelectedItem() != null ? wardComboBox.getSelectedItem().toString() : "") + ", " + (provinceComboBox.getSelectedItem() != null ? provinceComboBox.getSelectedItem().toString() : ""),
                        doctorNameForPrint,
                        ultrasoundDoctorNameForPrint.toUpperCase(),
                        datePicker.getJFormattedTextField().getText(),
                        TextUtils.scaleRtfFontSize(getRtfContentAsString()),
                        conclusionField.getText() == null ? "" : conclusionField.getText(),
                        suggestionField.getText() == null ? "" : suggestionField.getText(),
                        diagnosisField.getText() == null ? "" : diagnosisField.getText(),
                        recheckupDatePicker.getJFormattedTextField().getText(),
                        selectedImagesForPrint,
                        (String) orientationComboBox.getSelectedItem(), // Use selected orientation
                        templateTitle,
                        customerHeightSpinner.getValue().toString(),
                        customerWeightSpinner.getValue().toString(),
                        patientHeartRateSpinner.getValue().toString(),
                        bloodPressureSystolicSpinner.getValue() + "/" + bloodPressureDiastolicSpinner.getValue(),
                        printQrUrl,
                        customerIdField.getText() // Patient ID
                );
                
                JasperPrint jasperPrintToPrint;
                try {
                    jasperPrintToPrint = ultrasoundResultPrint.createJasperPrint();
                    if (jasperPrintToPrint == null) {
                        throw new Exception("Báo cáo được tạo là null.");
                    }
                } catch (Exception ex) {
                    log.error("Failed to create JasperPrint for printing", ex);
                    JOptionPane.showMessageDialog(this, "Không thể tạo báo cáo để in: " + ex.getMessage(), "Lỗi Báo Cáo", JOptionPane.ERROR_MESSAGE);
                    return; // HALT if report creation fails.
                }

                // Step 3: If report creation is successful, commit by saving and printing.
                // When enabled in Settings, automatically mark the checkup as done ("ĐÃ KHÁM") on print.
                if (LocalStorage.autoChangeStatusToFinished) {
                    statusComboBox.setSelectedItem("ĐÃ KHÁM");
                }
                String statusToSavePrint = (String) statusComboBox.getSelectedItem();
                Runnable shareAfterPrint = shareOf(printQrUrl, jasperPrintToPrint); // now, because saving may close the visit
                pendingSaveUiBehavior = PendingSaveUiBehavior.KEEP_FORM_SILENT;
                handleSave();

                // Step 4: Finally, show print dialog with the pre-made object.
                try {
                    if (JasperPrintManager.printReport(jasperPrintToPrint, true)) { // true = show print dialog
                        shareAfterPrint.run();
                    }
                } catch (JRException e) {
                    log.error("Error showing print dialog", e);
                    JOptionPane.showMessageDialog(this, "Không thể hiển thị hộp thoại in: " + e.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
                }
                break;
            case "loupe": // This case now handles "Lưu & Xem"

                 if (photoNum != 0 && selectedImagesForPrint.size() > photoNum) {
                    JOptionPane.showMessageDialog(this,
                            "Số lượng ảnh đã chọn (" + selectedImagesForPrint.size() + ") nhiều hơn số lượng cho phép trong mẫu (" + photoNum + ").",
                            "Quá nhiều ảnh", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Step 2: Attempt to create the report object BEFORE saving anything.
                String viewQrUrl = qrUrlForResult();
                if (viewQrUrl == null) {
                    return;
                }
                
                DoctorItem selectedDoctorForView = (DoctorItem) doctorComboBox.getSelectedItem();
                String doctorNameForView = (selectedDoctorForView != null) ? selectedDoctorForView.getName() : "";
                
                DoctorItem selectedUltrasoundDoctorForView = (DoctorItem) ultrasoundDoctorComboBox.getSelectedItem();
                String ultrasoundDoctorNameForView = (selectedUltrasoundDoctorForView != null) ? selectedUltrasoundDoctorForView.getName() : "";
                
                UltrasoundResult ultrasoundResultView = new UltrasoundResult(
                        checkupIdField.getText(),
                        customerLastNameField.getText() + " " + customerFirstNameField.getText(),
                        dobPicker.getJFormattedTextField().getText(),
                        (String) genderComboBox.getSelectedItem(),
                        customerAddressField.getText() + ", " + (wardComboBox.getSelectedItem() != null ? wardComboBox.getSelectedItem().toString() : "") + ", " + (provinceComboBox.getSelectedItem() != null ? provinceComboBox.getSelectedItem().toString() : ""),
                        doctorNameForView,
                        ultrasoundDoctorNameForView.toUpperCase(),
                        datePicker.getJFormattedTextField().getText(),
                        TextUtils.scaleRtfFontSize(getRtfContentAsString()),
                        conclusionField.getText() == null ? "" : conclusionField.getText(),
                        suggestionField.getText() == null ? "" : suggestionField.getText(),
                        diagnosisField.getText() == null ? "" : diagnosisField.getText(),
                        recheckupDatePicker.getJFormattedTextField().getText(),
                        selectedImagesForPrint,
                        (String) orientationComboBox.getSelectedItem(), // Use selected orientation
                        templateTitle,
                        customerHeightSpinner.getValue().toString(),
                        customerWeightSpinner.getValue().toString(),
                        patientHeartRateSpinner.getValue().toString(),
                        bloodPressureSystolicSpinner.getValue() + "/" + bloodPressureDiastolicSpinner.getValue(),
                        viewQrUrl,
                        customerIdField.getText() // Patient ID
                );

                JasperPrint jasperPrintToView;
                try {
                    jasperPrintToView = ultrasoundResultView.createJasperPrint();
                    if (jasperPrintToView == null) {
                        throw new Exception("Báo cáo được tạo là null.");
                    }
                } catch (Exception ex) {
                    log.error("Failed to create JasperPrint for viewing", ex);
                    JOptionPane.showMessageDialog(this, "Không thể tạo báo cáo xem trước: " + ex.getMessage(), "Lỗi Báo Cáo", JOptionPane.ERROR_MESSAGE);
                    return; // HALT if report creation fails.
                }

                // Step 3: If report creation is successful, commit by saving and showing the view.
                Runnable shareAfterViewPrint = shareOf(viewQrUrl, jasperPrintToView); // now, because saving may close the visit
                pendingSaveUiBehavior = PendingSaveUiBehavior.KEEP_FORM_SILENT;
                handleSave();

                // Step 4: Finally, show the viewer with the pre-made object.
                JasperViewer viewer = Preview.of(jasperPrintToView);
                if (!viewQrUrl.isEmpty()) {
                    try {
                        afterPrintFrom(viewer, jasperPrintToView, shareAfterViewPrint);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        log.error("The preview cannot tell when it is printed, so its result is not sent", e);
                        JOptionPane.showMessageDialog(this, "In từ cửa sổ xem trước sẽ không gửi kết quả lên Google Drive. Hãy dùng nút Lưu & In KQ.",
                                "Google Drive", JOptionPane.WARNING_MESSAGE);
                    }
                }
                viewer.setVisible(true);
                break;
        }
    }
    
    /**
     * Updates the status label after a save-related action without clearing the form or opening dialogs.
     */
    private void showSaveStatusMessage(String message) {
        showStatus(message, Theme.GREEN);
    }

    /** Keeps the in-memory queue entry in sync with the form for the currently selected checkup. */
    private void syncCurrentPatientFromFormToQueue() {
        if (!isFormCheckupIdConsistent()) {
            log.warn("Skipping queue sync — form checkup ID does not match selected checkup {}", selectedCheckupId);
            return;
        }
        DoctorItem selectedDoctor = (DoctorItem) doctorComboBox.getSelectedItem();
        String doctorName = selectedDoctor != null ? selectedDoctor.getName() : "";

        for (Patient patient : patientQueue) {
            if (selectedCheckupId.equals(patient.getCheckupId())) {
                patient.setStatus((String) statusComboBox.getSelectedItem());
                patient.setSuggestion(suggestionField.getText());
                patient.setDiagnosis(diagnosisField.getText());
                patient.setConclusion(conclusionField.getText());
                patient.setCheckupType((String) checkupTypeComboBox.getSelectedItem());
                patient.setDoctorName(doctorName);
                patient.setCustomerLastName(customerLastNameField.getText());
                patient.setCustomerFirstName(customerFirstNameField.getText());
                break;
            }
        }
    }

    /** True when the form's checkup ID field matches the tracked selection. */
    private boolean isFormCheckupIdConsistent() {
        if (selectedCheckupId == null) {
            return false;
        }
        String formCheckupId = checkupIdField.getText();
        return formCheckupId != null && selectedCheckupId.equals(formCheckupId.trim());
    }

    /** True when the given checkup ID is still the active selection. */
    private boolean isStillSelectedCheckup(String checkupId) {
        return checkupId != null && checkupId.equals(selectedCheckupId) && isFormCheckupIdConsistent();
    }

    private void invalidatePendingPatientRequests() {
        pendingOrderInfoCheckupId = null;
        pendingHistoryCustomerId = -1;
        pendingWardLoadCheckupId = null;
    }

    private void refreshQueueKeepingSelection() {
        syncCurrentPatientFromFormToQueue();
        if (queueManagementPage != null) {
            queueManagementPage.updateQueueTable();
        }
        // Lightweight queue sync — avoids a full re-fetch flicker after save/view/print.
        updateUpdateQueue();
    }

    /** One line for each medicine and service. Its prices and its note open below it. */
    private void updatePrescriptionTree() {
        rootPrescriptionNode.removeAllChildren();
        double totalMedicineCost = 0;
        double totalServiceCost = 0;

        if (medicinePrescription != null && medicinePrescription.length > 0) {
            DefaultMutableTreeNode medicinesNode = new DefaultMutableTreeNode("Thuốc (" + medicinePrescription.length + ")");
            for (String[] med : medicinePrescription) {
                if (med == null || med.length < 10) continue; 
                // The \u00A0 keep a quantity and a dose together on one line.
                String medDisplay = String.format("%s · %s\u00A0%s · S%s\u00A0T%s\u00A0C%s", med[1], med[2], med[3], med[4], med[5], med[6]);
                DefaultMutableTreeNode medNode = new DefaultMutableTreeNode(medDisplay);
                medNode.add(new DefaultMutableTreeNode("Liều dùng: Sáng " + med[4] + " / Trưa " + med[5] + " / Chiều " + med[6]));
                try {
                     medNode.add(new DefaultMutableTreeNode("Đơn giá: " + df.format(Double.parseDouble(med[7])) + " VNĐ"));
                     medNode.add(new DefaultMutableTreeNode("Thành tiền: " + df.format(Double.parseDouble(med[8])) + " VNĐ"));
                     totalMedicineCost += Double.parseDouble(med[8]);
                } catch (NumberFormatException e) { 
                    log.error("Error parsing medicine cost: {}", med[7] + " or " + med[8]); 
                    medNode.add(new DefaultMutableTreeNode("Đơn giá: Lỗi"));
                    medNode.add(new DefaultMutableTreeNode("Thành tiền: Lỗi"));
                }
                if (med[9] != null && !med[9].isEmpty()) {
                    medNode.add(new DefaultMutableTreeNode("Ghi chú: " + med[9]));
                }
                medicinesNode.add(medNode);
            }
            medicinesNode.setUserObject(medicinesNode.getUserObject() + ": " + df.format(totalMedicineCost) + " VNĐ");
            rootPrescriptionNode.add(medicinesNode);
        }

        if (servicePrescription != null && servicePrescription.length > 0) {
            DefaultMutableTreeNode servicesNode = new DefaultMutableTreeNode("Dịch vụ (" + servicePrescription.length + ")");
            for (String[] ser : servicePrescription) {
                 if (ser == null || ser.length < 6) continue; 
                String serDisplay = String.format("%s · SL: %s", ser[1], ser[2]);
                DefaultMutableTreeNode serNode = new DefaultMutableTreeNode(serDisplay);
                try {
                    serNode.add(new DefaultMutableTreeNode("Đơn giá: " + df.format(Double.parseDouble(ser[3])) + " VNĐ"));
                    serNode.add(new DefaultMutableTreeNode("Thành tiền: " + df.format(Double.parseDouble(ser[4])) + " VNĐ"));
                    totalServiceCost += Double.parseDouble(ser[4]); 
                } catch (NumberFormatException e) { 
                    log.error("Error parsing service cost: {}", ser[3] + " or " + ser[4]);
                    serNode.add(new DefaultMutableTreeNode("Đơn giá: Lỗi"));
                    serNode.add(new DefaultMutableTreeNode("Thành tiền: Lỗi"));
                }
                 if (ser[5] != null && !ser[5].isEmpty()) {
                    serNode.add(new DefaultMutableTreeNode("Ghi chú: " + ser[5]));
                }
                servicesNode.add(serNode);
            }
            servicesNode.setUserObject(servicesNode.getUserObject() + ": " + df.format(totalServiceCost) + " VNĐ");
            rootPrescriptionNode.add(servicesNode);
        }
        
        overallTotalCostLabel.setText("TỔNG CỘNG: " + df.format(totalMedicineCost + totalServiceCost) + " VNĐ");

        prescriptionTreeModel.reload();
        for (int i = prescriptionTree.getRowCount() - 1; i >= 0; i--) {
            prescriptionTree.expandRow(i); // only the headings
        }
    }

    private void handleRowSelection(int selectedRowInQueue, Patient patient) {
        
        if ((selectedRowInQueue < 0 || selectedRowInQueue >= patientQueue.size()) && patient == null) {
            log.warn("Selected row index out of bounds: {}", selectedRowInQueue);
            return;
        }
        Patient selectedPatient;
        if (patient != null) {
            selectedPatient = patient;
        } else {
            selectedPatient = patientQueue.get(selectedRowInQueue);
        }

        
        // SAFETY: Clear previous patient IDs IMMEDIATELY when switching patients
        String previousPatientId = currentCheckupIdForMedia;
        log.info("=== SWITCHING PATIENT - SAFETY CLEARING ===");
        log.info("Previous patient ID: {}", previousPatientId);
        log.info("New patient ID: {}", selectedPatient.getCheckupId());
        
        // Clear immediately to prevent any ultrasound image mix-ups (atomically)
        synchronized (mediaStateLock) {
            currentCheckupIdForMedia = null;
            currentCheckupMediaPath = null;
        }
        scanningPage = this;
        openVisit = null; // until the new visit is on the form
        postponedImages.clear();
        invalidatePendingPatientRequests();
        this.selectedCheckupId = null;
        
        // Now set the new patient ID
        this.selectedCheckupId = selectedPatient.getCheckupId(); // Track selection by ID
        openedPatient = selectedPatient;

        // Enable all action buttons when a patient is selected
        for (JButton button : actionButtons) {
            button.setEnabled(true);
        }
        driveButton.setEnabled(true);
        visitDriveButton.setEnabled(true);
        updateQrButton();

        savedForm = null; // until the new visit is on the form
        pendingSaveForm = null;

        // Set checkupId field
        checkupIdField.setText(selectedPatient.getCheckupId());
        queueNumberField.setText(twoDigits(selectedPatient.getQueueNumber()));

        // == Supersonic View Reset & Setup ==
        if (imageRefreshTimer != null && imageRefreshTimer.isRunning()) {
            imageRefreshTimer.stop();
        }
        
        selectedImagesForPrint.clear();
        driveOnlyImages.clear();
        
        // Only stop recording if it's active, don't cleanup webcam
        if (isRecording) {
            stopRecording();
        }
        
        synchronized (mediaStateLock) {
            currentCheckupIdForMedia = null;
            currentCheckupMediaPath = null;
        }
        if (imageGalleryPanel != null) {
            imageGalleryPanel.removeAll();
            imageGalleryPanel.add(new JLabel("Đang tải hình ảnh (nếu có)..."));
            imageGalleryPanel.revalidate();
            imageGalleryPanel.repaint();
        }
        
        // Enable webcam controls for the new patient
        if (takePictureButton != null) takePictureButton.setEnabled(true);
        if (recordVideoButton != null) recordVideoButton.setEnabled(true);
        if (webcamDeviceComboBox != null) webcamDeviceComboBox.setEnabled(true);
        if (openFolderButton != null) openFolderButton.setEnabled(true);
        if (webcamPanel != null) {
            webcamPanel.start(); // Start webcam preview for new patient
        }
        // == End Supersonic View Reset ==

        medicinePrescription = null;
        servicePrescription = null;
        medDialog = null; 
        serDialog = null;
        updatePrescriptionTree(); 

        // Set checkup date using utility function
        Date checkupDate = DateUtils.convertToDate(selectedPatient.getCheckupDate());
        if (checkupDate != null) {
            // Use Vietnam timezone (UTC+7) for consistent date display
            Calendar calendar = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
            calendar.setTime(checkupDate);
            datePicker.getModel().setDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            datePicker.getModel().setSelected(true);
        } else {
            log.error("Invalid date format for checkup date: {}", selectedPatient.getCheckupDate());
            JOptionPane.showMessageDialog(null, "Định dạng ngày hoặc dấu thời gian không hợp lệ: " + selectedPatient.getCheckupDate(), "Lỗi định dạng ngày", JOptionPane.ERROR_MESSAGE);
        }
        
        // Check if re-checkup date is present and valid
        if (selectedPatient.getReCheckupDate() != null && !selectedPatient.getReCheckupDate().isEmpty() && 
            !selectedPatient.getReCheckupDate().equals("0") && !selectedPatient.getReCheckupDate().equals("null")) {
            needRecheckupCheckbox.setSelected(true);
            recheckupDatePicker.setEnabled(true);
            recheckupDatePicker.getJFormattedTextField().setEditable(true);
            if (recheckupDatePickerButton != null) {
                recheckupDatePickerButton.setEnabled(true);
            }
            // Parse and set the re-checkup date
            Date recheckupDate = DateUtils.convertToDate(selectedPatient.getReCheckupDate());
            if (recheckupDate != null) {
                // Use Vietnam timezone (UTC+7) for consistent date display
                Calendar calendar = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
                calendar.setTime(recheckupDate);
                recheckupDatePicker.getModel().setDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
                recheckupDatePicker.getModel().setSelected(true);
            } else {
                // If parsing fails, log it and keep the field clear
                log.warn("Could not parse re-checkup date: {}", selectedPatient.getReCheckupDate());
                recheckupDatePicker.getModel().setValue(null);
            }
        } else {
            needRecheckupCheckbox.setSelected(false);
            recheckupDatePicker.setEnabled(false);
            recheckupDatePicker.getJFormattedTextField().setEditable(false);
            if (recheckupDatePickerButton != null) {
                recheckupDatePickerButton.setEnabled(false);
            }
            recheckupDatePicker.getModel().setValue(null);
        }

        // Set DOB using utility function
        Date dobDate = DateUtils.convertToDate(selectedPatient.getCustomerDob());
        if (dobDate != null) {
            // Use Vietnam timezone (UTC+7) for consistent date display
            Calendar calendar = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
            calendar.setTime(dobDate);
            dobPicker.getModel().setDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dobPicker.getModel().setSelected(true);
        } else {
            log.error("Invalid date format for DOB (checkup {})", selectedPatient.getCheckupId());
            JOptionPane.showMessageDialog(null, "Định dạng ngày không hợp lệ cho ngày sinh: " + selectedPatient.getCustomerDob(), "Lỗi định dạng ngày", JOptionPane.ERROR_MESSAGE);
        }

        customerLastNameField.setText(selectedPatient.getCustomerLastName());
        customerFirstNameField.setText(selectedPatient.getCustomerFirstName());

        // Select doctor by name
        log.info("Selected patient's doctor name: {}", selectedPatient.getDoctorName());
        DoctorItem doctorToSelect = findDoctorByName(selectedPatient.getDoctorName());
        if (doctorToSelect != null) {
            doctorComboBox.setSelectedItem(doctorToSelect);
        } else if (doctorComboBox.getItemCount() > 0) {
            doctorComboBox.setSelectedIndex(0);
            log.warn("Doctor '{}' not found in the list for patient selection.", selectedPatient.getDoctorName());
        }

        DoctorItem ultrasoundDoctorToSelect = findDoctorById(selectedPatient.getDoctorUltrasoundId());
        if (ultrasoundDoctorToSelect != null) {
            ultrasoundDoctorComboBox.setSelectedItem(ultrasoundDoctorToSelect);
        } else if (ultrasoundDoctorComboBox.getItemCount() > 0) {
            // if no ultrasound doctor by default it se to the same doctor as the main doctor
            ultrasoundDoctorComboBox.setSelectedItem(doctorToSelect);
            log.warn("Ultrasound Doctor '{}' not found in the list for patient selection.", selectedPatient.getDoctorUltrasoundId());
        }

        suggestionField.setText(selectedPatient.getSuggestion()); // De nghi
        diagnosisField.setText(selectedPatient.getDiagnosis()); // Chuan doan
        conclusionField.setText(selectedPatient.getConclusion()); // Ket luan

        // Handle RTF notes content
        String savedTemplate = selectedPatient.getTemplateId();
        showSavedTemplate(savedTemplate == null || savedTemplate.isEmpty() ? 0 : Integer.parseInt(savedTemplate));
        String notes = selectedPatient.getNotes();
        if (notes != null && !notes.isEmpty()) {
            if (isValidRtfContent(notes)) {
                // If it's valid RTF, load it directly
                setRtfContentFromString(notes);
            } else {
                // If it's plain text, convert to RTF
                StringBuilder rtfContent = new StringBuilder();
                rtfContent.append("{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1033{\\fonttbl{\\f0\\fnil\\fcharset163 Arial;}}\n");
                rtfContent.append("{\\colortbl ;\\red0\\green0\\blue0;}\n");
                rtfContent.append("\\viewkind4\\uc1\\pard\\cf1\\f0\\fs32 ");
                rtfContent.append(notes.replace("\n", "\\par "));
                rtfContent.append("\\par}");
                setRtfContentFromString(rtfContent.toString());
            }
        } else {
            // Clear the notes field
            setRtfContentFromString("{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1033{\\fonttbl{\\f0\\fnil\\fcharset163 Arial;}}\\viewkind4\\uc1\\pard\\f0\\fs32\\par}");
        }
        
        statusComboBox.setSelectedItem(selectedPatient.getStatus());
        customerIdField.setText(selectedPatient.getCustomerId());
        customerPhoneField.setText(selectedPatient.getCustomerNumber());
        try { customerWeightSpinner.setValue(Double.parseDouble(selectedPatient.getCustomerWeight())); } catch (NumberFormatException e) {log.warn("Invalid weight: {}", selectedPatient.getCustomerWeight()); customerWeightSpinner.setValue(0.0);}
        try { customerHeightSpinner.setValue(Double.parseDouble(selectedPatient.getCustomerHeight())); } catch (NumberFormatException e) {log.warn("Invalid height: {}", selectedPatient.getCustomerHeight()); customerHeightSpinner.setValue(0.0);}
        try { patientHeartRateSpinner.setValue(Integer.parseInt(selectedPatient.getHeartBeat())); } catch (NumberFormatException e) {log.warn("Invalid heart beat: {}", selectedPatient.getHeartBeat()); patientHeartRateSpinner.setValue(0);}
        //blood pressure is format as string 0/0 so we will need to split it first
        String bloodPressure = selectedPatient.getBloodPressure();
        if (bloodPressure != null && bloodPressure.contains("/")) {
            String[] bloodPressureParts = bloodPressure.split("/");
            if (bloodPressureParts.length == 2) {
                try {
                    bloodPressureSystolicSpinner.setValue(Integer.parseInt(bloodPressureParts[0]));
                } catch (NumberFormatException e) {
                    log.warn("Invalid systolic blood pressure: {}", bloodPressureParts[0]);
                    bloodPressureSystolicSpinner.setValue(0);
                }
                try {
                    bloodPressureDiastolicSpinner.setValue(Integer.parseInt(bloodPressureParts[1]));
                } catch (NumberFormatException e) {
                    log.warn("Invalid diastolic blood pressure: {}", bloodPressureParts[1]);
                    bloodPressureDiastolicSpinner.setValue(0);
                }
            } else {
                 log.warn("Invalid blood pressure format: {}", bloodPressure);
                 bloodPressureSystolicSpinner.setValue(0);
                 bloodPressureDiastolicSpinner.setValue(0);
            }
        } else {
            log.warn("Blood pressure data is missing or in wrong format: {}", bloodPressure);
            bloodPressureSystolicSpinner.setValue(0);
            bloodPressureDiastolicSpinner.setValue(0);
        }
        genderComboBox.setSelectedItem(selectedPatient.getCustomerGender());
        checkupTypeComboBox.setSelectedItem(selectedPatient.getCheckupType());
        String normalizedCccd = CccdUtils.normalize(selectedPatient.getCccdDdcn());
        customerCccdDdcnField.setText(normalizedCccd != null ? normalizedCccd : "");


        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new GetPatientHistoryRequest(Integer.parseInt(selectedPatient.getCustomerId())));
        requestOrderInfo(selectedPatient.getCheckupId());
        // Sync images from server to client for consistency
        VisitImageSync.open(selectedPatient.getCheckupId(), this::onImagesChanged);
        pendingHistoryCustomerId = Integer.parseInt(selectedPatient.getCustomerId());
        pendingWardLoadCheckupId = selectedPatient.getCheckupId();
        String fullAddress = selectedPatient.getCustomerAddress();
        String[] addressParts = fullAddress.split(", ");
        
        // Reset target ward
        targetWard = null;
        
        if (addressParts.length >= 2) {
            // Last part is province, second last is ward, everything else is address
            String province = addressParts[addressParts.length - 1];
            targetWard = addressParts[addressParts.length - 2];
            log.info("Province: {}", province);
            log.info("Target ward: {}", targetWard);
            // Combine remaining parts as the detailed address
            StringBuilder detailedAddress = new StringBuilder();
            for (int i = 0; i < addressParts.length - 2; i++) {
                detailedAddress.append(addressParts[i]);
                if (i < addressParts.length - 3) {
                    detailedAddress.append(", ");
                }
            }
            
            customerAddressField.setText(detailedAddress.toString());
            
            int provinceIdx = findProvinceIndex(province);
            if (provinceIdx != -1) {
                provinceComboBox.setSelectedIndex(provinceIdx);
                // The province selection will trigger ward loading automatically
                // Ward will be set in the response handler using targetWard
            } else {
                log.warn("Province not found: {}", province);
                wardModel.removeAllElements(); wardModel.addElement("Xã/Phường"); wardComboBox.setEnabled(false);
                targetWard = null;
            }
        } else if (addressParts.length == 1) {
            // Handle case with only one part
            customerAddressField.setText(fullAddress);
            provinceComboBox.setSelectedIndex(0);
            wardModel.removeAllElements(); wardModel.addElement("Xã/Phường"); wardComboBox.setEnabled(false);
        } else {
            // Empty address case
            customerAddressField.setText("");
            provinceComboBox.setSelectedIndex(0);
            wardModel.removeAllElements(); wardModel.addElement("Xã/Phường"); wardComboBox.setEnabled(false);
        }

        // Setup for Supersonic View media for the NEWLY selected patient
        currentCheckupIdForMedia = selectedPatient.getCheckupId();
        if (selectedPatient.getCheckupId() != null && !selectedPatient.getCheckupId().trim().isEmpty()) {
            String newId = selectedPatient.getCheckupId().trim();
            ensureMediaDirectoryExists(newId);
            Path newPath = Paths.get(LocalStorage.checkupMediaBaseDir, newId);
            synchronized (mediaStateLock) {
                currentCheckupIdForMedia = newId;
                currentCheckupMediaPath = newPath;
            }
            openVisit = new ImageOwner(newId,
                    (selectedPatient.getCustomerLastName() + " " + selectedPatient.getCustomerFirstName()).trim());
            lastVisit = openVisit;
            
            if (Files.exists(currentCheckupMediaPath)) {
                loadAndDisplayImages(currentCheckupMediaPath); // Load initial images for this patient

                if (imageRefreshTimer != null && !imageRefreshTimer.isRunning()) {
                    imageRefreshTimer.start(); // Start/restart timer for this patient's media
                }
                if (takePictureButton != null) takePictureButton.setEnabled(true);
                if (recordVideoButton != null) recordVideoButton.setEnabled(true);
                if (webcamDeviceComboBox != null) webcamDeviceComboBox.setEnabled(true);
            } else {
                log.error("Media directory does not exist after creation attempt: {}", currentCheckupMediaPath);
                JOptionPane.showMessageDialog(this, 
                    "Không thể truy cập thư mục media cho bệnh nhân này.", 
                    "Lỗi Thư Mục", 
                    JOptionPane.ERROR_MESSAGE);
                currentCheckupMediaPath = null;
                if (takePictureButton != null) takePictureButton.setEnabled(false);
                if (recordVideoButton != null) recordVideoButton.setEnabled(false);
                if (openFolderButton != null) openFolderButton.setEnabled(false);
                if (webcamDeviceComboBox != null) webcamDeviceComboBox.setEnabled(false);
            }
        } else {
            log.warn("No Checkup ID available (or it is empty) for media operations for selected patient (Customer ID: {}). Disabling media features.", selectedPatient.getCustomerId());
            if (takePictureButton != null) takePictureButton.setEnabled(false);
            if (recordVideoButton != null) recordVideoButton.setEnabled(false);
            if (openFolderButton != null) openFolderButton.setEnabled(false);
            if (webcamDeviceComboBox != null) webcamDeviceComboBox.setEnabled(false);
            if(imageGalleryPanel != null) {
                imageGalleryPanel.removeAll();
                imageGalleryPanel.add(new JLabel("Không có ID khám để hiển thị media."));
                imageGalleryPanel.revalidate();
                imageGalleryPanel.repaint();
            }
        }

        savedForm = formContent();
    }

    private void handleGetWardResponse(GetWardResponse response) {
        SwingUtilities.invokeLater(() -> {
        if (pendingWardLoadCheckupId == null || !pendingWardLoadCheckupId.equals(selectedCheckupId)) {
            log.info("Ignoring stale ward response — selection changed");
            return;
        }
        log.info("Received ward data");
        LocalStorage.wards = response.getWards();
        boolean changedByUser = savedForm != null && !String.valueOf(wardComboBox.getSelectedItem()).equals(savedForm.get("ward"));
        wardModel.removeAllElements(); 
        for (String ward : LocalStorage.wards) { wardModel.addElement(ward); }
        wardComboBox.setEnabled(true); 
        
        // If we have a target ward to set, try to set it now
        if (targetWard != null) {
            int wardIdx = findWardIndex(targetWard);
            if (wardIdx != -1) {
                log.info("Setting target ward: {}", targetWard);
                wardComboBox.setSelectedIndex(wardIdx);
                // The ward selection will trigger ward loading automatically
            } else {
                log.warn("Target ward not found in loaded data: {}", targetWard);
                targetWard = null;
            }
        }
        if (!changedByUser) {
            markAsSaved("ward");
        }
        });
    }


    private void handleGetPatientHistoryResponse(GetPatientHistoryResponse response) {
        SwingUtilities.invokeLater(() -> {
            if (pendingHistoryCustomerId == -1) {
                return;
            }
            try {
                int currentCustomerId = Integer.parseInt(customerIdField.getText().trim());
                if (currentCustomerId != pendingHistoryCustomerId || !isFormCheckupIdConsistent()) {
                    log.info("Ignoring stale patient history for customer {}", pendingHistoryCustomerId);
                    return;
                }
            } catch (NumberFormatException e) {
                log.warn("Ignoring patient history — invalid customer ID on form");
                return;
            }
            log.info("Received patient history");
            this.history = response.getHistory(); // Keep original data for the dialog

            if (this.history != null && this.history.length > 0) {
                // Prepare data specifically for the 7-column table view
                String[][] tableData = new String[this.history.length][7];

                for (int i = 0; i < this.history.length; i++) {
                    if (this.history[i] != null && this.history[i].length >= 15) {
                        // 0: checkup_date, 1: checkup_id, 2: suggestion, 3: diagnosis, 4: prescription_id, 5: notes, 6: checkup_type, 
                        // 7: conclusion, 8: reCheckupDate, 9: doctor_last_name, 10: doctor_first_name, 11: customer_height, 12: customer_weight, 
                        // 13: heart_beat, 14: blood_pressure
                        tableData[i][0] = this.history[i][0];  // Ngày khám
                        tableData[i][1] = this.history[i][6];  // Loại khám
                        tableData[i][2] = this.history[i][7];  // Kết luận
                        tableData[i][3] = HistoryViewDialog.reading(this.history[i][11]); // Cao (cm)
                        tableData[i][4] = HistoryViewDialog.reading(this.history[i][12]); // Nặng (kg)
                        tableData[i][5] = HistoryViewDialog.reading(this.history[i][13]); // Nhịp tim
                        tableData[i][6] = HistoryViewDialog.reading(this.history[i][14]); // Huyết áp
                    }
                }
                historyModel.setDataVector(tableData, HISTORY_COLUMNS);
                setHistoryColumnWidths(); // the columns are new
            } else {
                // Clear the table if there is no history
                historyModel.setRowCount(0);
            }
        });
    }

    private  void handleGetDoctorGeneralInfoResponse(GetDoctorGeneralInfoResponse response) {
        log.info("Received doctor general info (though LocalStorage.doctorsName is typically used directly)");
    }

    private void handleGetCheckUpQueueUpdateResponse(GetCheckUpQueueUpdateResponse response) {
        SwingUtilities.invokeLater(() -> {
        if (response.getShift() != LocalStorage.currentShift) {
            return; // updates of both shifts are sent to every station
        }
        log.info("Received checkup update queue");
        this.patientQueue.clear();
        if (response.getQueue() != null) {
            for (String[] patientData : response.getQueue()) {
                this.patientQueue.add(new Patient(patientData));
            }
        }
        if (queueManagementPage != null) {
            queueManagementPage.updateQueueTable();
        }
        });
    }

    private void handleGetCheckUpQueueResponse(GetCheckUpQueueResponse response) {
        SwingUtilities.invokeLater(() -> {
        log.info("Received checkup queue");
        this.patientQueue.clear();
        if (response.getQueue() != null) {
            for (String[] patientData : response.getQueue()) {
                this.patientQueue.add(new Patient(patientData));
            }
        }
        if (queueManagementPage != null) {
            queueManagementPage.updateQueueTable();
        }
        });
    }

    /** As the rooms show it. The data window sends "5" where the queue sends "05". */
    private static String twoDigits(String queueNumber) {
        return queueNumber != null && queueNumber.length() == 1 ? "0" + queueNumber : queueNumber;
    }

    private void handleCallPatient() {
        if (selectedCheckupId == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một bệnh nhân từ danh sách chờ.", "Chưa chọn bệnh nhân", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Patient selectedPatient = null;
        for (Patient patient : patientQueue) {
            if (selectedCheckupId.equals(patient.getCheckupId())) {
                selectedPatient = patient;
                break;
            }
        }

        if (selectedPatient == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy thông tin chi tiết cho bệnh nhân đã chọn.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int roomId = TvQueue.ownRoom();
        int patientId = Integer.parseInt(selectedCheckupId);
        
        // Get queue number from patient DTO and format it to 2 digits with leading zero
        String queueNumber = selectedPatient.getQueueNumber();

        // Set status to PROCESSING when calling
        statusComboBox.setSelectedItem("ĐANG KHÁM");
        markAsSaved("status"); // set by the call, not a change the doctor could lose
        Status status = Status.PROCESSING;

        showStatus("Đang gọi STT " + twoDigits(queueNumber) + " vào Phòng " + roomId, Theme.ACCENT);
        
        CallPatientRequest request = new CallPatientRequest(roomId, patientId, queueNumber, status);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
    }

    private void handleGetOrderInfoByCheckupResponse(GetOrderInfoByCheckupRes response) {
        log.info("Received order info for checkup.");
        
        // Ensure UI updates are on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            // The history dialog asks for other visits, and their replies arrive here too.
            if (pendingOrderInfoCheckupId == null
                    || !pendingOrderInfoCheckupId.equals(response.getCheckupId())
                    || !isStillSelectedCheckup(pendingOrderInfoCheckupId)) {
                log.info("Ignoring order info for checkup {}, waiting for {}", response.getCheckupId(), pendingOrderInfoCheckupId);
                return;
            }
            pendingOrderInfoCheckupId = null; // a later reply must not replace what the doctor has changed since
            this.medicinePrescription = response.getMedicinePrescription();
            this.servicePrescription = response.getServicePrescription();
            markAsSaved("medicines");
            markAsSaved("services");
            
            // Pass the updated prescriptions to the dialogs if they exist
            if (medDialog != null) {
                // Assuming MedicineDialog has a method to update its data
                // medDialog.setPrescription(this.medicinePrescription);
            }
            if (serDialog != null) {
                // Assuming ServiceDialog has a method to update its data
                // serDialog.setPrescription(this.servicePrescription);
            }
            
            // Update the UI tree display
            updatePrescriptionTree();
            if (medicinePrescription == null || servicePrescription == null) { // the server could not read them
                JOptionPane.showMessageDialog(this, "Không tải được thuốc và dịch vụ của lượt khám này. "
                        + "Dữ liệu đã lưu vẫn được giữ nguyên.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * Handles the response from the server after saving a checkup.
     * CRITICAL: Only counts the form as saved if the server confirms success.
     * If the server fails, shows error message and keeps the form data.
     */
    private void handleSaveCheckupResponse(SaveCheckupRes response) {
        log.info("Received SaveCheckupResponse: success={}, message={}", response.isSuccess(), response.getMessage());
        
        SwingUtilities.invokeLater(() -> {
            String savedForCheckupId = pendingSaveCheckupId;
            pendingSaveCheckupId = null;
            Map<String, String> sentForm = pendingSaveForm;
            pendingSaveForm = null;

            if (savedForCheckupId == null || !isStillSelectedCheckup(savedForCheckupId)) {
                pendingSaveStatus = null;
                pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;
                log.warn("Ignoring save response for checkup {} — current selection is {}", savedForCheckupId, selectedCheckupId);
                return;
            }

            if (response.isSuccess()) {
                if (sentForm != null) { // null if the same visit was opened again meanwhile
                    savedForm = sentForm; // what was typed after sending is still unsaved
                }
                syncCurrentPatientFromFormToQueue();

                boolean keepForm = pendingSaveUiBehavior == PendingSaveUiBehavior.KEEP_FORM_SILENT;
                boolean markFinished = "ĐÃ KHÁM".equals(pendingSaveStatus);
                pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;
                pendingSaveStatus = null;

                if (markFinished) {
                    showSaveStatusMessage("Đã lưu. Sẵn sàng cho bệnh nhân tiếp theo.");
                    clearPatientDetails();
                    if (queueManagementPage != null) {
                        queueManagementPage.updateQueueTable();
                    }
                    updateUpdateQueue();
                } else {
                    if (keepForm) {
                        showSaveStatusMessage("Đã lưu.");
                    } else {
                        showSaveStatusMessage(response.getMessage() != null ? response.getMessage() : "Đã lưu thành công!");
                    }
                    refreshQueueKeepingSelection();
                }
            } else {
                pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;
                pendingSaveStatus = null;
                JOptionPane.showMessageDialog(this,
                    "Lưu thất bại: " + (response.getMessage() != null ? response.getMessage() : "Lỗi không xác định"),
                    "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void createImageRefreshTimer() {
        imageRefreshTimer = new javax.swing.Timer(2000, e -> { // Refresh every 2 seconds
            if (currentCheckupMediaPath != null && Files.exists(currentCheckupMediaPath)) {
                loadAndDisplayImages(currentCheckupMediaPath);
                VisitImageSync.uploadCopied(currentCheckupIdForMedia);
            }
        });
        imageRefreshTimer.setRepeats(true);
    }

    /** Builds the card with the images of the visit. */
    private JPanel createImageDisplayPanel() {
        imageGalleryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); // one row
        imageGalleryPanel.add(new JLabel("Chọn bệnh nhân để xem media."));
        imageGalleryScrollPane = new JScrollPane(imageGalleryPanel, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        imageGalleryScrollPane.getHorizontalScrollBar().setUnitIncrement(36); // the mouse wheel moves it, too
        imageGalleryScrollPane.setBorder(BorderFactory.createEmptyBorder());

        JPanel card = createToolCard(new BorderLayout(), "Thư viện Hình ảnh", 180, 124);
        card.add(imageGalleryScrollPane, BorderLayout.CENTER);
        return card;
    }

    /** Builds the card with the picture of the webcam and, below it, everything one can do with it. */
    private JPanel createWebcamControlPanel() {
        // Initialize with placeholder - no automatic device search
        String[] initialWebcamNames = {"Chọn thiết bị..."};
        webcamDeviceComboBox = new JComboBox<>(initialWebcamNames);
        webcamDeviceComboBox.addActionListener(e -> {
            String selectedDevice = (String) webcamDeviceComboBox.getSelectedItem();
            if (selectedDevice != null && !selectedDevice.equals("Chọn thiết bị...")) {
                initializeWebcam(selectedDevice);
            } else {
                cleanupWebcam();
                showWebcamPlaceholder("Chọn thiết bị webcam");
            }
        });
        webcamRefreshButton = Theme.icon(Theme.plainButton(""), "refresh-cw", 20);
        webcamRefreshButton.setBorder(BorderFactory.createEmptyBorder());
        webcamRefreshButton.setPreferredSize(Theme.fieldSize(42));
        webcamRefreshButton.setToolTipText("Tìm kiếm thiết bị webcam (thay vì tự động tìm)");
        webcamRefreshButton.addActionListener(e -> refreshWebcamDevices());
        JPanel devicePanel = Theme.transparent(new BorderLayout(6, 0));
        devicePanel.add(webcamDeviceComboBox, BorderLayout.CENTER);
        devicePanel.add(webcamRefreshButton, BorderLayout.EAST);

        webcamContainer = new JPanel(new BorderLayout());
        webcamContainer.setBackground(Theme.HEADER);
        showWebcamPlaceholder("Chọn thiết bị webcam");

        // Recording time label
        recordingTimeLabel = Theme.label("00:00:00", Font.BOLD, 20, Theme.RED);
        recordingTimeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        recordingTimeLabel.setVisible(false);

        // Initialize recording timer
        recordingTimer = new javax.swing.Timer(1000, e -> updateRecordingTime());

        takePictureButton = createWebcamButton("Chụp ảnh", "camera", "F5");
        takePictureButton.addActionListener(e -> handleTakePicture());
        recordVideoButton = createWebcamButton("Quay video", "video", "F6");
        recordVideoButton.addActionListener(e -> handleRecordVideo());
        openFolderButton = createWebcamButton("Mở thư mục ảnh", "folder", null);
        openFolderButton.addActionListener(e -> {
            if (currentCheckupMediaPath != null && Files.exists(currentCheckupMediaPath)) {
                try {
                    // This opens the folder in the system's file explorer
                    Desktop.getDesktop().open(currentCheckupMediaPath.toFile());
                } catch (IOException ex) {
                    log.error("Failed to open media folder: {}", currentCheckupMediaPath, ex);
                    JOptionPane.showMessageDialog(this,
                        "Không thể mở thư mục: " + ex.getMessage(),
                        "Lỗi",
                        JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this,
                    "Không có thư mục media cho bệnh nhân này hoặc chưa chọn bệnh nhân.",
                    "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
            }
        });

        JPanel previewPanel = Theme.transparent(new BorderLayout());
        previewPanel.add(webcamContainer, BorderLayout.CENTER);
        previewPanel.add(recordingTimeLabel, BorderLayout.SOUTH);
        JPanel buttonPanel = Theme.transparent(new GridLayout(1, 3, 6, 0));
        buttonPanel.add(takePictureButton);
        buttonPanel.add(recordVideoButton);
        buttonPanel.add(openFolderButton);

        JPanel card = createToolCard(new BorderLayout(8, 6), null, 256, 154);
        if (Theme.isLowScreen()) { // the picture needs the height more than the width
            devicePanel.setPreferredSize(Theme.fieldSize(200));
            JPanel devices = Theme.transparent(new BorderLayout());
            devices.add(devicePanel, BorderLayout.NORTH);
            card.add(devices, BorderLayout.EAST);
        } else {
            JPanel mark = new RoundedPanel(3, Theme.ACCENT); // the same as in the titles of the other cards
            mark.setPreferredSize(new Dimension(5, 0));
            JPanel markPanel = Theme.transparent(new BorderLayout());
            markPanel.setBorder(BorderFactory.createEmptyBorder(9, 0, 9, 0));
            markPanel.add(mark);
            JPanel header = Theme.transparent(new BorderLayout(8, 0));
            header.add(markPanel, BorderLayout.WEST);
            header.add(Theme.label("Webcam", Font.BOLD, 17, Theme.INK), BorderLayout.CENTER);
            devicePanel.setPreferredSize(Theme.fieldSize(300));
            header.add(devicePanel, BorderLayout.EAST);
            card.add(header, BorderLayout.NORTH);
        }
        card.add(previewPanel, BorderLayout.CENTER);
        card.add(buttonPanel, BorderLayout.SOUTH);
        return card;
    }

    private static JButton createWebcamButton(String text, String icon, String key) {
        JButton button = Theme.shortcut(Theme.plainButton(text), key);
        if (Theme.isNarrowScreen()) { // three of them fit in a row only without icons
            button.setFont(Theme.font(Font.BOLD, 13));
        } else {
            Theme.icon(button, icon, 20);
        }
        button.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        button.setPreferredSize(Theme.fieldSize(0));
        button.setEnabled(false); // until a visit is open
        return button;
    }

    /** While a video is recorded, its button is red and ends it. */
    private void showRecording(boolean recording) {
        Color textColor = recording ? Color.WHITE : Theme.INK;
        recordVideoButton.setText(recording ? "Dừng" : "Quay video");
        recordVideoButton.setIcon(Theme.isNarrowScreen() ? null : Icons.of(recording ? "square" : "video", 20, textColor));
        recordVideoButton.setForeground(textColor);
        recordVideoButton.setBackground(recording ? Theme.RED : Theme.CARD);
        recordingTimeLabel.setVisible(recording);
    }

    /** Shows a text in place of the picture of the webcam. */
    private void showWebcamPlaceholder(String text) {
        webcamContainer.removeAll();
        JLabel label = Theme.label(text, Font.PLAIN, 15, Theme.MUTED);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        webcamContainer.add(label);
        webcamContainer.revalidate();
        webcamContainer.repaint();
    }

    // Manual webcam device refresh
    private void refreshWebcamDevices() {
        log.info("Manual webcam device refresh requested");
        
        // Disable button and show searching state
        webcamRefreshButton.setEnabled(false);
        webcamRefreshButton.setIcon(Icons.of("clock", 20, Theme.INK));
        webcamDeviceComboBox.removeAllItems();
        webcamDeviceComboBox.addItem("Đang tìm thiết bị...");
        
        // Search for devices in background thread
        cleanupExecutor.submit(() -> {
            try {
                log.info("Searching for webcam devices...");
                
                // Manually trigger device discovery without continuous scanning
                final List<Webcam> webcams;
                try {
                    // Get devices list (this may start discovery service temporarily)
                    webcams = Webcam.getWebcams();
                    log.info("Found {} webcam devices", webcams.size());
                    
                    // Stop the discovery service immediately after getting the list
                    // to prevent continuous background scanning
                    try {
                        Webcam.getDiscoveryService().stop();
                        log.info("Stopped webcam discovery service to prevent background scanning");
                    } catch (Exception stopEx) {
                        log.debug("Discovery service stop during refresh (non-critical): {}", stopEx.getMessage());
                    }
                    
                } catch (Exception e) {
                    log.error("Failed to get webcam list: {}", e.getMessage());
                    throw e; // Re-throw to be caught by outer catch block
                }
                
                SwingUtilities.invokeLater(() -> {
                    // Update combobox with found devices
                    webcamDeviceComboBox.removeAllItems();
                    webcamDeviceComboBox.addItem("Chọn thiết bị...");
                    
                    for (Webcam webcam : webcams) {
                        webcamDeviceComboBox.addItem(webcam.getName());
                        log.info("Added webcam: {}", webcam.getName());
                    }
                    
                    // Restore button with icon
                    webcamRefreshButton.setEnabled(true);
                    webcamRefreshButton.setIcon(Icons.of("refresh-cw", 20, Theme.INK));
                    
                    if (webcams.isEmpty()) {
                        log.warn("No webcam devices found");
                    } else {
                        log.info("Webcam device refresh completed successfully");
                    }
                });
                
            } catch (Exception e) {
                log.error("Error refreshing webcam devices: {}", e.getMessage(), e);
                
                SwingUtilities.invokeLater(() -> {
                    webcamDeviceComboBox.removeAllItems();
                    webcamDeviceComboBox.addItem("Lỗi tìm thiết bị");
                    webcamRefreshButton.setEnabled(true);
                    // Restore reload icon on error
                    webcamRefreshButton.setIcon(Icons.of("refresh-cw", 20, Theme.INK));
                });
            }
        });
    }

    private ExecutorService cleanupExecutor = Executors.newSingleThreadExecutor();
    private Future<?> cleanupTask;
    private volatile boolean isCleaningUp = false;

    private void cleanupWebcam() {
        if (isCleaningUp) return; // Prevent multiple cleanup calls
        
        isCleaningUp = true;
        
        // Stop recording immediately if active
        if (isRecording) {
            stopRecording();
        }

        // Cancel any existing cleanup task
        if (cleanupTask != null && !cleanupTask.isDone()) {
            cleanupTask.cancel(true);
        }

        // Submit non-blocking cleanup
        cleanupTask = cleanupExecutor.submit(() -> {
            try {
                // Quick cleanup without waiting
                if (webcamPanel != null) {
                    SwingUtilities.invokeLater(() -> showWebcamPlaceholder("Webcam đã tắt"));
                    
                    // Stop webcam panel in background
                    try {
                        webcamPanel.stop();
                    } catch (Exception e) {
                        log.debug("Webcam panel stop error (non-critical): {}", e.getMessage());
                    }
                }
                
                // Close webcam in background without blocking
                if (selectedWebcam != null && selectedWebcam.isOpen()) {
                    try {
                        selectedWebcam.close();
                    } catch (Exception e) {
                        log.debug("Webcam close error (non-critical): {}", e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.debug("Non-critical cleanup error: {}", e.getMessage());
            } finally {
                isWebcamInitialized = false;
                selectedWebcam = null;
                webcamPanel = null;
                isCleaningUp = false;
            }
        });
    }

    // Fast, non-blocking cleanup for page switching
    public void fastCleanup() {
        // Stop timers immediately
        if (imageRefreshTimer != null && imageRefreshTimer.isRunning()) {
            imageRefreshTimer.stop();
        }
        if (recordingTimer != null && recordingTimer.isRunning()) {
            recordingTimer.stop();
        }
        
        // Stop recording immediately if active
        if (isRecording) {
            stopRecording(); // also finishes the file; without that it could not be played
        }
        
        // Quick webcam cleanup without blocking
        cleanupWebcam();
        
        // The ultrasound folder scanner keeps running: images that arrive while another screen is shown belong
        // to the patient that is still open here. See scanningPage.
        
        // Don't stop webcam discovery service here - let it run for other instances
    }

    // Full cleanup only when application is closing
    public void fullCleanup() {
        fastCleanup();
        
        // Stop ultrasound folder watcher
        stopUltrasoundFolderScanner();
        
        // Only stop discovery service on full shutdown
        try {
            Webcam.getDiscoveryService().stop();
        } catch (Exception e) {
            log.debug("Discovery service stop error (non-critical): {}", e.getMessage());
        }

        // Shutdown cleanup executor
        if (cleanupExecutor != null && !cleanupExecutor.isShutdown()) {
            cleanupExecutor.shutdown();
            // Don't wait for termination - let it finish in background
        }
    }

    @Override
    public void removeNotify() {
        // Use fast cleanup instead of full cleanup
        fastCleanup();
        super.removeNotify();
    }
    
    // === Ultrasound Folder Monitoring Methods ===
    // --- NEW METHOD: Replaces initializeUltrasoundFolderWatcher() ---
    private void initializeUltrasoundFolderScanner() {
        try {
            // Create the ultrasound folder if it doesn't exist
            Path ultrasoundPath = Paths.get(ULTRASOUND_FOLDER_PATH);
            log.info("Initializing ultrasound folder scanner for path: {}", ultrasoundPath.toAbsolutePath());
            
            if (!Files.exists(ultrasoundPath)) {
                Files.createDirectories(ultrasoundPath);
                log.info("Created ultrasound folder: {}", ultrasoundPath.toAbsolutePath());
            }
            
            if (scanningPage == null || scanningPage.currentCheckupIdForMedia == null) {
                scanningPage = this;
            }
            if (folderScanExecutor != null) {
                return; // already running
            }
            
            // Start scanning in a scheduled thread
            folderScanExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "UltrasoundScanner");
                t.setDaemon(true);
                return t;
            });
            isScanning = true;
            
            folderScanExecutor.scheduleWithFixedDelay(
                () -> scanningPage.scanUltrasoundFolders(),
                0, // Initial delay
                SCAN_INTERVAL_MILLISECONDS, 
                TimeUnit.MILLISECONDS
            );
            
            log.info("Started ultrasound folder scanner with {} milliseconds intervals", SCAN_INTERVAL_MILLISECONDS);
            
        } catch (Exception e) {
            log.error("Failed to initialize ultrasound folder scanner: {}", e.getMessage(), e);
        }
    }
    
    private void scanUltrasoundFolders() {
        if (!isScanning) {
            return;
        }
        
        try {
            Path ultrasoundPath = Paths.get(ULTRASOUND_FOLDER_PATH);
            
            if (!Files.exists(ultrasoundPath)) {
                return;
            }
            
            // Clean up tracking for files that no longer exist
            cleanupStaleFileTracking(ultrasoundPath);
            
            // LEVEL 0: Check for images directly in the root "ANH SIEU AM" folder
            scanDirectoryForImages(ultrasoundPath);
            
            // Get all first-level directories and sort by creation time (newest first)
            List<Path> firstLevelFolders = getFirstLevelFoldersSortedByDate(ultrasoundPath);
            
            // Take only the latest N folders for performance
            List<Path> foldersToScan = firstLevelFolders.stream()
                .limit(MAX_FOLDERS_TO_SCAN)
                .collect(Collectors.toList());
        
            // LEVEL 1: Check for images directly in each of the newest first-level folders
            for (Path folder : foldersToScan) {
                if (!isScanning) break;
                scanDirectoryForImages(folder);
            }
            
            // LEVEL 2+: Scan each of the newest folders deeply for images in subdirectories
            for (Path folder : foldersToScan) {
                if (!isScanning) break;
                scanSubdirectoriesForImages(folder);
            }
            
            askAboutImagesWithoutOwner();
            
        } catch (Exception e) {
            log.error("Error during ultrasound folder scan: {}", e.getMessage(), e);
        }
    }

    private boolean isImageFile(String fileName) {
        if (fileName == null) return false;
        String lowercaseName = fileName.toLowerCase();
        return lowercaseName.endsWith(".jpg") || 
               lowercaseName.endsWith(".jpeg") || 
               lowercaseName.endsWith(".png") || 
               lowercaseName.endsWith(".bmp") || 
               lowercaseName.endsWith(".tiff") || 
               lowercaseName.endsWith(".tif") ||
               MediaFiles.isVideo(fileName);
    }

    private List<Path> getFirstLevelFoldersSortedByDate(Path parentPath) {
        List<Path> folders = new ArrayList<>();
        
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(parentPath, Files::isDirectory)) {
            for (Path folder : stream) {
                folders.add(folder);
            }
        } catch (Exception e) {
            log.error("Error listing first-level folders in {}: {}", parentPath, e.getMessage(), e);
            return Collections.emptyList();
        }
        
        // Sort by last modified time (newest first)
        folders.sort((path1, path2) -> {
            try {
                FileTime time1 = Files.getLastModifiedTime(path1);
                FileTime time2 = Files.getLastModifiedTime(path2);
                return time2.compareTo(time1);
            } catch (Exception e) {
                log.warn("Error comparing last modified times for {} and {}: {}", path1, path2, e.getMessage());
                return 0;
            }
        });
        
        return folders;
    }
    
    private void cleanupStaleFileTracking(Path basePath) {
        waitingImages.keySet().removeIf(filePath -> !Files.exists(filePath) || !filePath.startsWith(basePath));
        postponedImages.retainAll(waitingImages.keySet());
        videoChecks.keySet().retainAll(waitingImages.keySet());
    }
    
    private void scanDirectoryForImages(Path directory) {
        if (!Files.exists(directory) || !Files.isDirectory(directory) || !isScanning) {
            return;
        }
        
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (!isScanning) break;
                
                // Only check files, not subdirectories in this method
                if (Files.isRegularFile(entry) && isImageFile(entry.getFileName().toString())) {
                    processImageFileCandidate(entry);
                }
            }
        } catch (Exception e) {
            log.error("Error scanning directory for images {}: {}", directory, e.getMessage(), e);
        }
    }
    
    private void scanSubdirectoriesForImages(Path directory) {
        if (!Files.exists(directory) || !Files.isDirectory(directory) || !isScanning) {
            return;
        }
        
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (!isScanning) break;
                
                // Only process subdirectories, skip files (already handled by scanDirectoryForImages)
                if (Files.isDirectory(entry)) {
                    scanFolderRecursively(entry);
                }
            }
        } catch (Exception e) {
            log.error("Error scanning subdirectories {}: {}", directory, e.getMessage(), e);
        }
    }
    
    private void scanFolderRecursively(Path directory) {
        if (!Files.exists(directory) || !Files.isDirectory(directory) || !isScanning) {
            return;
        }
        
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                if (!isScanning) break;
                
                if (Files.isDirectory(entry)) {
                    // Recursively scan subdirectories
                    scanFolderRecursively(entry);
                } else if (Files.isRegularFile(entry) && isImageFile(entry.getFileName().toString())) {
                    // Found an image file
                    processImageFileCandidate(entry);
                }
            }
        } catch (Exception e) {
            log.error("Error scanning directory {}: {}", directory, e.getMessage(), e);
        }
    }
    
    private void processImageFileCandidate(Path imagePath) {
        try {
            // Check if file exists and get its attributes atomically
            BasicFileAttributes attrs = Files.readAttributes(imagePath, BasicFileAttributes.class);
            if (attrs.size() == 0) {
                log.debug("Skipping empty file: {}", imagePath);
                return;
            }
            
            WaitingImage image = waitingImages.get(imagePath);
            boolean isVideo = MediaFiles.isVideo(imagePath.toString());
            if (image == null) {
                // First time seeing this file: it belongs to whoever is open now. File it once it is complete.
                ImageOwner open = openVisit;
                ImageOwner previous = open == null ? lastVisit : null;
                long age = System.currentTimeMillis()
                        - Math.max(attrs.creationTime().toMillis(), attrs.lastModifiedTime().toMillis());
                if (age > UltrasoundFolder.OLD_MILLIS && (isVideo || UltrasoundFolder.isClearing())) {
                    return;
                }
                // Old images are seen late when the folders above them in the list are cleared
                if (age > (isVideo ? NEW_VIDEO_MILLIS : UltrasoundFolder.OLD_MILLIS)) {
                    open = null;
                    previous = null;
                }
                waitingImages.put(imagePath, new WaitingImage(attrs.size(), attrs.lastModifiedTime(), false,
                        open, previous));
                return;
            }
            
            boolean wasStable = image.isStable();
            WaitingImage now = image.seen(attrs.size(), attrs.lastModifiedTime());
            if (!now.equals(image)) {
                videoChecks.remove(imagePath);
                waitingImages.computeIfPresent(imagePath, (path, latest) -> latest.seen(now.size(), now.lastModified()));
            }
            if (!wasStable || !now.isStable() || isVideo && !isVideoComplete(imagePath)) {
                return; // may still be being written
            }
            
            ImageOwner owner = now.owner();
            ImageOwner open = openVisit;
            if (owner == null && open != null && now.previous() != null
                    && open.checkupId().equals(now.previous().checkupId())) {
                owner = open; // the same visit was opened again
            }
            // If filing fails, the image keeps its owner and is tried again at the next scan.
            if (owner != null && fileUltrasoundImage(imagePath, owner)) {
                waitingImages.remove(imagePath);
            }
            
        } catch (NoSuchFileException e) {
            // File was deleted between directory scan and attribute read
            waitingImages.remove(imagePath);
            log.debug("File disappeared during scan: {}", imagePath);
        } catch (Exception e) {
            log.error("Error checking file attributes for {}: {}", imagePath, e.getMessage(), e);
        }
    }
    
    /** A video can have its full size long before the machine has finished it, so it must be possible to play it. */
    private boolean isVideoComplete(Path video) {
        long now = System.currentTimeMillis();
        VideoCheck last = videoChecks.get(video);
        if (last != null && (last.isComplete() || now < last.nextTry())) {
            return last.isComplete();
        }
        long since = last == null ? now : last.since();
        boolean isComplete = Videos.preview(video.toFile()) != null;
        boolean isReported = last != null && last.isReported();
        if (!isComplete && !isReported && now - since > 60_000) {
            isReported = true;
            log.warn("Ultrasound video {} cannot be played and stays where it is", video);
            SwingUtilities.invokeLater(() -> showStatus("Có video siêu âm không đọc được.", WARNING));
        }
        videoChecks.put(video, new VideoCheck(isComplete, since, now + (isReported ? 60_000 : 3_000), isReported));
        return isComplete;
    }

    /** Moves the image to the folder of the visit and uploads it. False if it could not be moved. */
    private boolean fileUltrasoundImage(Path imagePath, ImageOwner owner) {
        try {
            String originalFileName = imagePath.getFileName().toString();
            int lastDotIndex = originalFileName.lastIndexOf('.');
            String fileExtension = lastDotIndex > 0 ? originalFileName.substring(lastDotIndex) : "";
            
            Path mediaPath = Paths.get(LocalStorage.checkupMediaBaseDir, owner.checkupId());
            Files.createDirectories(mediaPath); // no message if it fails: this is tried again at every scan
            String newFileName;
            Path targetPath;
            do {
                // Use Vietnam timezone (UTC+7) for consistent timestamp in filenames
                String timestamp = DateUtils.createVietnamDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
                newFileName = "ultrasound_" + owner.checkupId() + "_" + timestamp + fileExtension;
                targetPath = mediaPath.resolve(newFileName);
            } while (Files.exists(targetPath)); // two images within one millisecond
            
            VisitImageSync.prepareUpload(targetPath);
            try {
                safeMoveWithRetry(imagePath, targetPath);
            } catch (IOException e) {
                VisitImages.unmark(targetPath);
                throw e;
            }
            log.info("Moved ultrasound image from {} to {}", imagePath, targetPath);
            
            VisitImageSync.upload(owner.checkupId(), targetPath, null);
            
            SwingUtilities.invokeLater(() -> {
                if (owner.checkupId().equals(currentCheckupIdForMedia)) {
                    loadAndDisplayImages(mediaPath);
                }
            });
            return true;
        } catch (Exception e) {
            log.error("Error filing ultrasound image {}: {}", imagePath, e.getMessage(), e);
            return false;
        }
    }
    
    /** Images that arrived while no patient was open: a late one of the previous patient, or an early one of the next. */
    private void askAboutImagesWithoutOwner() {
        ImageOwner open = openVisit;
        if (open == null || askingAboutImages) {
            return;
        }
        List<Path> images = new ArrayList<>();
        ImageOwner previous = null;
        for (Path path : new java.util.TreeSet<>(waitingImages.keySet())) {
            WaitingImage image = waitingImages.get(path);
            if (image == null || image.owner() != null || !image.isStable() || postponedImages.contains(path)
                    || MediaFiles.isVideo(path.toString()) && !isVideoComplete(path)) {
                continue;
            }
            if (images.isEmpty()) {
                previous = image.previous();
            }
            if (java.util.Objects.equals(previous, image.previous())) { // the others are asked about next
                images.add(path);
            }
        }
        if (images.isEmpty() || open.equals(previous)) {
            return;
        }
        
        JPanel pictures = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        for (Path path : images.subList(0, Math.min(3, images.size()))) {
            try {
                Videos.Preview video = MediaFiles.isVideo(path.toString()) ? Videos.preview(path.toFile()) : null;
                BufferedImage image = video != null ? video.picture() : ImageIO.read(path.toFile());
                if (image != null) {
                    pictures.add(new JLabel(new ImageIcon(image.getScaledInstance(240, -1, Image.SCALE_SMOOTH))));
                }
            } catch (Exception e) {
                log.warn("Could not show ultrasound image {}: {}", path, e.getMessage());
            }
        }
        
        final ImageOwner previousVisit = previous;
        askingAboutImages = true;
        SwingUtilities.invokeLater(() -> {
            try {
                boolean otherDialogOpen = Arrays.stream(Window.getWindows())
                        .anyMatch(window -> window.isShowing() && window instanceof Dialog dialog && dialog.isModal());
                if (open.equals(openVisit) && isShowing() && !otherDialogOpen) { // otherwise at a later scan
                    askWhoseImages(images, pictures, previousVisit, open);
                }
            } finally {
                askingAboutImages = false;
            }
        });
    }
    
    private void askWhoseImages(List<Path> images, JPanel pictures, ImageOwner previous, ImageOwner open) {
        String later = "Để sau";
        List<String> options = new ArrayList<>();
        if (previous != null) {
            options.add(previous.patientName() + " (vừa khám)");
        }
        options.add(open.patientName() + " (đang mở)");
        options.add(later);
        boolean videos = images.stream().anyMatch(path -> MediaFiles.isVideo(path.toString()));
        Object[] message = {"Có " + images.size() + (videos ? " ảnh/video siêu âm. Của ai?"
                : " ảnh siêu âm đến khi chưa mở bệnh nhân nào. Ảnh này của ai?"), pictures};
        // "Để sau" is preselected, so a key pressed while typing in the form cannot file the images.
        int answer = JOptionPane.showOptionDialog(this, message, "Ảnh siêu âm", JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options.toArray(), later);
        if (answer < 0 || options.get(answer).equals(later)) {
            postponedImages.addAll(images);
            return;
        }
        ImageOwner owner = previous != null && answer == 0 ? previous : open;
        for (Path path : images) {
            waitingImages.computeIfPresent(path, (key, image) -> image.ownedBy(owner));
        }
    }
    
    private void stopUltrasoundFolderScanner() {
        log.info("Stopping ultrasound folder scanner...");
        isScanning = false;
        
        if (folderScanExecutor != null) {
            folderScanExecutor.shutdown();
            try {
                if (!folderScanExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    folderScanExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                folderScanExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            folderScanExecutor = null;
        }
        
        log.info("Ultrasound folder scanner stopped");
    }

    // Robust move with retry to avoid transient AccessDenied on Windows
    private void safeMoveWithRetry(Path source, Path target) throws IOException {
        int attempts = 0;
        while (true) {
            try {
                try {
                    Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                }
                return;
            } catch (java.nio.file.FileSystemException e) {
                attempts++;
                if (attempts > 6) {
                    throw e;
                }
                try {
                    Thread.sleep(200L);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted during move retry", ie);
                }
            }
        }
    }

    private void initializeWebcam(String deviceName) {
        // Don't block if already cleaning up
        if (isCleaningUp) return;
        
        // Quick cleanup of existing webcam without waiting
        if (selectedWebcam != null && selectedWebcam.isOpen()) {
            cleanupWebcam();
        }

        // Initialize in background to avoid blocking UI
        cleanupExecutor.submit(() -> {
            try {
                // Find the selected webcam
                Webcam newWebcam = Webcam.getWebcams().stream()
                        .filter(webcam -> webcam.getName().equals(deviceName))
                        .findFirst()
                        .orElse(null);

                if (newWebcam != null && !isCleaningUp) {
                    selectedWebcam = newWebcam;
                    
                    // Set resolution quickly
                    Dimension bestResolution = WebcamResolution.VGA.getSize();
                    
                    try {
                        selectedWebcam.setViewSize(bestResolution);
                        selectedWebcam.open(true); // Non-blocking open

                        SwingUtilities.invokeLater(() -> {
                            if (!isCleaningUp && webcamContainer != null) {
                                // Create and add new webcam panel
                                webcamPanel = new WebcamPanel(selectedWebcam, false);
                                webcamPanel.setFPSDisplayed(false); // Disable FPS display for better performance
                                webcamPanel.setPreferredSize(new Dimension(180, 140));
                                webcamPanel.setFitArea(true);
                                webcamPanel.setFPSLimit(15); // Lower FPS for better performance

                                webcamContainer.removeAll();
                                webcamContainer.add(webcamPanel, BorderLayout.CENTER);
                                webcamContainer.revalidate();
                                webcamContainer.repaint();

                                webcamPanel.start();
                                isWebcamInitialized = true;

                                // Enable buttons
                                if (takePictureButton != null) takePictureButton.setEnabled(true);
                                if (recordVideoButton != null) recordVideoButton.setEnabled(true);
                            }
                        });
                    } catch (Exception e) {
                        log.error("Error initializing webcam: ", e);
                        SwingUtilities.invokeLater(() -> {
                            if (!isCleaningUp) {
                                JOptionPane.showMessageDialog(CheckUpPage.this,
                                    "Error initializing webcam: " + e.getMessage(),
                                    "Webcam Error",
                                    JOptionPane.ERROR_MESSAGE);
                            }
                        });
                    }
                }
            } catch (Exception e) {
                log.error("Error in webcam initialization thread: ", e);
            }
        });
    }

    private void updateRecordingTime() {
        if (!isRecording) return;
        
        long elapsedTime = System.currentTimeMillis() - recordingStartTime;
        long seconds = (elapsedTime / 1000) % 60;
        long minutes = (elapsedTime / (1000 * 60)) % 60;
        long hours = (elapsedTime / (1000 * 60 * 60)) % 24;
        
        recordingTimeLabel.setText(String.format("%02d:%02d:%02d", hours, minutes, seconds));
    }

    private void handleTakePicture() {
        // Atomically capture the media state to prevent race conditions
        final String capturedCheckupId;
        final Path capturedMediaPath;
        synchronized (mediaStateLock) {
            capturedCheckupId = currentCheckupIdForMedia;
            capturedMediaPath = currentCheckupMediaPath;
        }
        
        if (capturedMediaPath == null || capturedCheckupId == null || capturedCheckupId.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một lượt khám để lưu ảnh.", "Chưa chọn lượt khám", JOptionPane.WARNING_MESSAGE);
            return;
        }

        synchronized (webcamLock) {
            if (selectedWebcam == null || !selectedWebcam.isOpen()) {
                JOptionPane.showMessageDialog(this, "Webcam không khả dụng.", "Lỗi Webcam", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Use Vietnam timezone (UTC+7) for consistent timestamp in filenames
            String timestamp = DateUtils.createVietnamDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
            String fileName = "IMG_" + capturedCheckupId + "_" + timestamp + ".jpg";
            Path filePath = capturedMediaPath.resolve(fileName);
            
            log.info("Taking picture for checkup ID: {} with filename: {}", capturedCheckupId, fileName);

            try {
                BufferedImage image = selectedWebcam.getImage();
                if (image != null) {
                    // Save locally as JPG for consistency (compressed format for client storage)
                    VisitImageSync.prepareUpload(filePath);
                    ImageIO.write(image, "JPG", filePath.toFile());
                    log.info("Picture taken and saved locally as JPG at: {}", filePath);

                    // Refresh UI to show the new image immediately (use captured path, not currentCheckupMediaPath)
                    loadAndDisplayImages(capturedMediaPath);

                    // Now, upload in the background
                    VisitImageSync.upload(capturedCheckupId, filePath, image);

                } else {
                    throw new IOException("Không thể lấy ảnh từ webcam");
                }
            } catch (IOException ex) {
                log.error("Error capturing/saving image locally: {}", filePath, ex);
                JOptionPane.showMessageDialog(this,
                    "Lỗi khi lưu ảnh cục bộ: " + ex.getMessage(),
                    "Lỗi Lưu Ảnh",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    
    
    private void deleteImage(File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            log.warn("Cannot delete image - file does not exist or is null");
            return;
        }

        String fileName = imageFile.getName();
        
        // The visit is the folder the image is in. The name can still have the number of another visit, if somebody
        // copied the image from there, and must not decide: that would delete the other patient's image.
        String checkupId = imageFile.getParentFile().getName();

        log.info("Deleting image {} for checkup ID: {}", fileName, checkupId);

        // Deleted here at once. The server deletes it too and tells the other stations.
        try {
            VisitImageSync.delete(checkupId, imageFile.toPath());
        } catch (IOException e) {
            log.error("Error deleting local image file: {}", fileName, e);
        }
        if (currentCheckupMediaPath != null && Files.exists(currentCheckupMediaPath)) {
            loadAndDisplayImages(currentCheckupMediaPath);
        }
    }

    private void handleUploadImageResponse(UploadCheckupImageResponse response) {
        String fileName = response.getFileName();
        
        // A response was received, so find and cancel the timeout task.
        Future<?> timeoutTask = uploadTimeoutTasks.remove(fileName);
        if (timeoutTask != null) {
            timeoutTask.cancel(false); // Cancel the scheduled timeout
        }
        
        if (response.isSuccess()) {
            log.info("Successfully uploaded image: {}", response.getMessage());
        } else {
            log.error("Failed to upload image: {}", response.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi tải ảnh lên server: " + response.getMessage(),
                    "Lỗi Tải Ảnh",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteImageResponse(DeleteCheckupImageResponse response) {
        String fileName = response.getFileName();
        
        if (response.isSuccess()) {
            log.info("Successfully deleted image from server: {} - {}", fileName, response.getMessage());
            SwingUtilities.invokeLater(() -> {
                // Image already deleted locally, just log success
                showStatus("Đã xóa ảnh: " + fileName, Theme.GREEN);
            });
        } else {
            log.error("Failed to delete image from server: {} - {}", fileName, response.getMessage());
            if (currentCheckupIdForMedia != null) {
                VisitImageSync.refresh(currentCheckupIdForMedia); // it still exists, so show it again
            }
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this,
                        "Lỗi khi xóa ảnh trên server: " + response.getMessage(),
                        "Lỗi Xóa Ảnh",
                        JOptionPane.ERROR_MESSAGE);
            });
        }
    }

    private void handleUploadPdfResponse(UploadCheckupPdfResponse response) {
        if (response.isSuccess()) {
            log.info("Successfully uploaded PDF: {} - {}", response.getPdfType(), response.getMessage());
            SwingUtilities.invokeLater(() -> showStatus("Đã lưu PDF thành công: " + response.getPdfType(), Theme.GREEN));
        } else {
            log.error("Failed to upload PDF: {} - {}", response.getPdfType(), response.getMessage());
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this,
                        "Lỗi khi tải PDF lên server: " + response.getMessage(),
                        "Lỗi Tải PDF",
                        JOptionPane.ERROR_MESSAGE);
            });
        }
    }

    /** The images of the visit are up to date again, after a change on the server or on another station. */
    private void onImagesChanged(String checkupId, int downloading) {
        SwingUtilities.invokeLater(() -> {
            if (!isStillSelectedCheckup(checkupId) || currentCheckupMediaPath == null) {
                return;
            }
            loadAndDisplayImages(currentCheckupMediaPath);
            if (downloading > 0) {
                showStatus("Đang tải " + downloading + " hình ảnh từ server...", Theme.GREEN);
            }
        });
    }

    private void handleSyncImagesResponse(SyncCheckupImagesResponse response) {
        if (!response.isSuccess()) { // a list that could be read is handled by VisitImageSync
            log.warn("Image sync failed for checkup {}: {}", response.getCheckupId(), response.getMessage());
            SwingUtilities.invokeLater(() -> showStatus("Đồng bộ hình ảnh: " + response.getMessage(), WARNING));
        }
    }

    private void handleRecordVideo() {
        // Atomically capture the media state to prevent race conditions
        final String capturedCheckupId;
        final Path capturedMediaPath;
        synchronized (mediaStateLock) {
            capturedCheckupId = currentCheckupIdForMedia;
            capturedMediaPath = currentCheckupMediaPath;
        }
        
        if (capturedMediaPath == null || capturedCheckupId == null || capturedCheckupId.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một lượt khám để lưu video.", "Chưa chọn lượt khám", JOptionPane.WARNING_MESSAGE);
            return;
        }

        synchronized (webcamLock) {
            if (selectedWebcam == null || !selectedWebcam.isOpen()) {
                JOptionPane.showMessageDialog(this, "Webcam không khả dụng.", "Lỗi Webcam", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!isRecording) {
                // Start recording - Use Vietnam timezone (UTC+7) for consistent timestamp
                String timestamp = DateUtils.createVietnamDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
                String fileName = "VID_" + capturedCheckupId + "_" + timestamp + ".mp4";
                Path filePath = capturedMediaPath.resolve(fileName);
                
                log.info("Starting video recording for checkup ID: {} with filename: {}", capturedCheckupId, fileName);

                try {
                    // Check if JavaCV classes are available
                    try {
                        Class.forName("org.bytedeco.javacv.Java2DFrameConverter");
                        Class.forName("org.bytedeco.javacv.FFmpegFrameRecorder");
                    } catch (ClassNotFoundException e) {
                        throw new Exception("Không tìm thấy thư viện JavaCV cần thiết. Vui lòng kiểm tra cài đặt Maven.", e);
                    }
                
                    // Initialize frame converter
                    frameConverter = new Java2DFrameConverter();
                
                    // Get webcam's actual frame rate
                    double webcamFPS = selectedWebcam.getFPS();
                    // If webcam doesn't report FPS or reports an invalid value, default to a base value like 15
                    if (webcamFPS <= 0 || Double.isNaN(webcamFPS)) {
                        webcamFPS = 15.0;
                    }
                    
                    // FIX FOR TIMING ISSUE: We double the reported FPS to match the actual frame delivery speed.
                    final double recorderFrameRate = webcamFPS * 2.0;
                
                    // The capture loop will now also target this corrected frame rate to avoid missing frames.
                    final double captureRate = recorderFrameRate;
                
                    log.info("Setting recorder frame rate to: {} (Corrected from webcam's reported FPS of {})", String.format("%.2f", recorderFrameRate), String.format("%.2f", webcamFPS));
                
                    // Initialize the recorder with optimized settings
                    VisitImageSync.prepareUpload(filePath);
                    recordingCheckupId = capturedCheckupId;
                    recordingFile = filePath;
                    try {
                        Dimension size = selectedWebcam.getViewSize();
                        recorder = new FFmpegFrameRecorder(filePath.toString(), size.width, size.height);
                        
                        // Video format and codec settings
                        recorder.setVideoCodec(org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_H264);
                        recorder.setFormat("mp4");
                        
                        // Set the corrected frame rate
                        recorder.setFrameRate(recorderFrameRate); 
                        
                        // Pixel format
                        recorder.setPixelFormat(org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_YUV420P);
                        
                        // --- QUALITY SETTINGS ---
                        // Using CRF is the best way to control quality for H.264. 
                        // The setVideoQuality(0) call is removed to avoid conflicts.
                        recorder.setVideoOption("crf", "18"); // High quality
                        recorder.setVideoOption("preset", "slow"); // Better compression
                        recorder.setVideoOption("tune", "zerolatency");
                        
                        // Buffer size settings
                        recorder.setVideoOption("bufsize", "20000k");
                        recorder.setVideoOption("maxrate", "20000k");
                        
                        recorder.start();
                    } catch (Exception e) {
                        throw new Exception("Lỗi khởi tạo FFmpeg recorder: " + e.getMessage(), e);
                    }

                    recordingThread = new Thread(() -> {
                        try {
                            recordingStartTime = System.currentTimeMillis();
                            final long videoStartTimeNanos = System.nanoTime(); // For precise frame timestamps
                            // Use captureRate (original webcamFPS) for the loop's polling interval calculation
                            long frameInterval = (long) (1000.0 / captureRate); 
                            long lastFrameTime = System.currentTimeMillis();
                            long frameCount = 0;
                            long startTime = System.currentTimeMillis();

                            while (isRecording) {
                                if (selectedWebcam.isOpen()) {
                                    long currentTime = System.currentTimeMillis();
                                    long elapsedTime = currentTime - lastFrameTime;

                                    if (elapsedTime >= frameInterval) {
                                        BufferedImage image = selectedWebcam.getImage();
                                        if (image != null) {
                                            try {
                                                // Convert color space from BGR to RGB
                                                BufferedImage rgbImage = new BufferedImage(
                                                    image.getWidth(), image.getHeight(), 
                                                    BufferedImage.TYPE_3BYTE_BGR);
                                                
                                                Graphics2D g = rgbImage.createGraphics();
                                                g.drawImage(image, 0, 0, null);
                                                g.dispose();

                                                Frame frame = frameConverter.convert(rgbImage);
                                                // Set explicit timestamp in microseconds
                                                frame.timestamp = (System.nanoTime() - videoStartTimeNanos) / 1000L;
                                                recorder.record(frame);
                                                
                                                frameCount++;
                                                lastFrameTime = currentTime;

                                                // Calculate actual FPS every 30 frames
                                                if (frameCount % 30 == 0) {
                                                    long duration = System.currentTimeMillis() - startTime;
                                                    double actualFPS = (frameCount * 1000.0) / duration;
                                                    log.debug("Actual recording FPS: {}", String.format("%.2f", actualFPS));
                                                }
                                            } catch (Exception e) {
                                                throw new Exception("Lỗi ghi frame: " + e.getMessage(), e);
                                            }
                                        }
                                    } else {
                                        // Sleep for a shorter time to be more responsive
                                        Thread.sleep(Math.max(1, frameInterval - elapsedTime));
                                    }
                                } else {
                                    Thread.sleep(100);
                                }
                            }
                        } catch (Exception e) {
                            log.error("Error during video recording: {}", e.getMessage(), e);
                            SwingUtilities.invokeLater(() -> {
                                JOptionPane.showMessageDialog(CheckUpPage.this,
                                    "Lỗi trong quá trình ghi video: " + e.getMessage(),
                                    "Lỗi Ghi Video",
                                    JOptionPane.ERROR_MESSAGE);
                                stopRecording();
                            });
                        }
                    }, "VideoRecordingThread");

                    recordingThread.setPriority(Thread.MAX_PRIORITY);

                    isRecording = true;
                    showRecording(true);
                    recordingTimer.start();
                    recordingThread.start();

                    log.info("Started video recording to: {}", filePath);
                } catch (Exception e) {
                    log.error("Error initializing video recording: {}", e.getMessage(), e);
                    String errorMessage = e.getMessage();
                    if (e.getCause() != null) {
                        errorMessage += "\n\nChi tiết lỗi: " + e.getCause().getMessage();
                    }
                    JOptionPane.showMessageDialog(this,
                        "Lỗi khởi tạo ghi video:\n" + errorMessage,
                        "Lỗi Ghi Video",
                        JOptionPane.ERROR_MESSAGE);
                    stopRecording();
                }
            } else {
                stopRecording();
            }
        }
    }

    private void stopRecording() {
        isRecording = false;
        
        if (recordingThread != null) {
            try {
                recordingThread.join(1000); // Wait for recording thread to finish
            } catch (InterruptedException e) {
                log.warn("Interrupted while waiting for recording thread to finish");
            }
            recordingThread = null;
        }

        if (recorder != null) {
            try {
                recorder.stop();
                recorder.release();
            } catch (Exception e) {
                log.error("Error stopping recorder: {}", e.getMessage(), e);
            }
            recorder = null;
        }

        if (frameConverter != null) {
            frameConverter = null;
        }

        showRecording(false);
        recordingTimer.stop();

        if (recordingFile != null) {
            Path file = recordingFile;
            recordingFile = null;
            VisitImageSync.upload(recordingCheckupId, file, null);
            if (file.getParent().equals(currentCheckupMediaPath)) {
                loadAndDisplayImages(currentCheckupMediaPath);
            }
        }
        log.info("Stopped video recording");
    }

    private void loadAndDisplayImages(Path mediaPath) {
        if (imageGalleryPanel == null) {
            log.warn("imageGalleryPanel is null, cannot load images.");
            return;
        }
        // Ensure this runs on the EDT
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> loadAndDisplayImages(mediaPath));
            return;
        }

        imageGalleryPanel.removeAll(); // Clear existing images
        selectedImagesForPrint.removeIf(file -> !file.exists()); // deleted here or on another station
        driveOnlyImages.removeIf(file -> !file.exists());

        File mediaFolder = mediaPath.toFile();
        if (mediaFolder.exists() && mediaFolder.isDirectory()) {
            File[] files = mediaFolder.listFiles((dir, name) -> {
                String lowerName = name.toLowerCase();
                return lowerName.endsWith(".png") ||
                       lowerName.endsWith(".jpg") ||
                       lowerName.endsWith(".jpeg") ||
                       lowerName.endsWith(".gif") ||
                       MediaFiles.isVideo(name) && (recordingFile == null || !name.equals(recordingFile.getFileName().toString()));
            });

            if (files != null && files.length > 0) {
                for (File file : files) {
                    try {
                        boolean isVideo = MediaFiles.isVideo(file.getName());
                        Optional<Videos.Preview> video = isVideo ? Videos.previewLater(file, () -> {
                            if (isOfOpenVisit(file)) {
                                loadAndDisplayImages(mediaPath);
                            }
                        }) : null;
                        ImageIcon originalIcon = !isVideo ? new ImageIcon(file.toURI().toURL()) // Use URL to avoid caching issues
                                : new ImageIcon(video != null && video.isPresent() ? video.get().picture()
                                        : new BufferedImage(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT, BufferedImage.TYPE_INT_RGB));
                        Image image = originalIcon.getImage();

                        int originalWidth = originalIcon.getIconWidth();
                        int originalHeight = originalIcon.getIconHeight();
                        int newWidth = THUMBNAIL_WIDTH;
                        int newHeight = THUMBNAIL_HEIGHT;

                        if (originalWidth > 0 && originalHeight > 0) {
                            double aspectRatio = (double) originalWidth / originalHeight;
                            if (originalWidth > originalHeight) { // Landscape or square
                                newHeight = (int) (THUMBNAIL_WIDTH / aspectRatio);
                            } else { // Portrait
                                newWidth = (int) (THUMBNAIL_HEIGHT * aspectRatio);
                            }
                             // Ensure new dimensions are at least 1x1
                            newWidth = Math.max(1, newWidth);
                            newHeight = Math.max(1, newHeight);
                        } else {
                             // Fallback for invalid image dimensions
                            log.warn("Image {} has invalid dimensions ({}x{})", file.getName(), originalWidth, originalHeight);
                            newWidth = THUMBNAIL_WIDTH / 2; newHeight = THUMBNAIL_HEIGHT / 2;
                        }


                        Image scaledImage = image.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
                        JLabel imageLabel = new JLabel(new ImageIcon(scaledImage));
                        imageLabel.setToolTipText(file.getName() + (isTooLarge(file) ? " (trên 30 MB)" : ""));
                        // These are important to center the image if it's smaller than the thumbnail bounds
                        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
                        imageLabel.setVerticalAlignment(SwingConstants.CENTER);

                        JCheckBox selectCheckBox = new JCheckBox(""); // "box only"
                        selectCheckBox.setToolTipText("Chọn để in");
                        selectCheckBox.setOpaque(false); // Make it transparent to see the image behind
                        
                        // Check if the file is already in the list to maintain state on refresh
                        if (selectedImagesForPrint.contains(file)) {
                            selectCheckBox.setSelected(true);
                        }
                        frameImage(imageLabel, selectCheckBox.isSelected());

                        final File imageFile = file;
                        selectCheckBox.addActionListener(e -> {
                            if (selectCheckBox.isSelected()) {
                                if (!selectedImagesForPrint.contains(imageFile)) {
                                    selectedImagesForPrint.add(imageFile);
                                }
                                if (driveOnlyImages.remove(imageFile)) { // it goes to Drive with the result now
                                    loadAndDisplayImages(currentCheckupMediaPath);
                                }
                            } else {
                                selectedImagesForPrint.remove(imageFile);
                            }
                            frameImage(imageLabel, selectCheckBox.isSelected());
                            if (log.isInfoEnabled()) {
                                log.info("Selected images for printing: {}", selectedImagesForPrint.stream().map(File::getName).collect(Collectors.toList()));
                            }
                        });
                        
                        // Use a JLayeredPane to overlay checkbox on the image
                        JLayeredPane layeredPane = new JLayeredPane();
                        layeredPane.setPreferredSize(new Dimension(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT));
                        layeredPane.setCursor(new Cursor(Cursor.HAND_CURSOR)); // Set the hand cursor

                        // Create popup menu for right-click
                        JPopupMenu imagePopupMenu = new JPopupMenu();
                        JMenuItem deleteMenuItem = new JMenuItem("Xoá");
                        deleteMenuItem.setIcon(Icons.of("trash-2", 20, Theme.RED));
                        deleteMenuItem.addActionListener(ev -> {
                            int confirm = JOptionPane.showConfirmDialog(
                                CheckUpPage.this,
                                "Bạn có chắc chắn muốn xoá " + (isVideo ? "video" : "ảnh") + " này không?\n" + imageFile.getName(),
                                "Xác nhận xoá",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE);
                            
                            if (confirm == JOptionPane.YES_OPTION) {
                                deleteImage(imageFile);
                            }
                        });
                        JMenuItem driveMenuItem = new JMenuItem();
                        driveMenuItem.addActionListener(ev -> toggleDriveOnly(imageFile));
                        imagePopupMenu.add(driveMenuItem);
                        imagePopupMenu.add(deleteMenuItem);

                        // Add the click listener directly to the image label
                        imageLabel.addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                if (SwingUtilities.isRightMouseButton(e)) {
                                    showDriveChoice(driveMenuItem, imageFile);
                                    imagePopupMenu.show(e.getComponent(), e.getX(), e.getY());
                                } else if (SwingUtilities.isLeftMouseButton(e)) {
                                    if (isVideo) {
                                        VideoPlayer.show(mainFrame, imageFile);
                                    } else {
                                        showFullImageDialog(imageFile);
                                    }
                                }
                            }
                        });

                        // The label will fill the entire pane
                        imageLabel.setBounds(0, 0, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT);

                        // Position the checkbox at the top-right corner
                        int checkboxSize = 32; // larger than its picture, so that it is easy to hit
                        selectCheckBox.setHorizontalAlignment(SwingConstants.CENTER);
                        selectCheckBox.setBounds(THUMBNAIL_WIDTH - checkboxSize, 0, checkboxSize, checkboxSize);

                        layeredPane.add(imageLabel, JLayeredPane.DEFAULT_LAYER);
                        if (isVideo) { // it cannot be printed
                            JComponent mark = new VideoMark(video == null ? "..." : video.isEmpty() ? "Lỗi video"
                                    : isTooLarge(file) ? "Chỉ máy này" : Videos.time(video.get().micros()));
                            mark.setBounds(0, 0, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT);
                            layeredPane.add(mark, JLayeredPane.PALETTE_LAYER);
                        } else {
                            layeredPane.add(selectCheckBox, JLayeredPane.PALETTE_LAYER); // PALETTE_LAYER is on top of DEFAULT_LAYER
                        }
                        if (driveOnlyImages.contains(file)) {
                            JPanel mark = createDriveMark(isQrWanted());
                            mark.setBounds(5, 5, 26, 26);
                            layeredPane.add(mark, JLayeredPane.PALETTE_LAYER);
                        }

                        imageGalleryPanel.add(layeredPane);
                    } catch (Exception ex) {
                        log.error("Error loading image thumbnail: {}", file.getAbsolutePath(), ex);
                        JLabel errorLabel = new JLabel("<html><center>Lỗi ảnh<br>" + file.getName().substring(0, Math.min(file.getName().length(),10)) + "...</center></html>");
                        errorLabel.setPreferredSize(new Dimension(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT));
                        errorLabel.setHorizontalAlignment(SwingConstants.CENTER);
                        errorLabel.setOpaque(true);
                        errorLabel.setForeground(Theme.RED);
                        errorLabel.setBackground(Theme.FIELD_OFF);
                        imageGalleryPanel.add(errorLabel);
                    }
                }
            } else {
                JLabel noImagesLabel = new JLabel("Không có hình ảnh trong thư mục.");
                noImagesLabel.setHorizontalAlignment(SwingConstants.CENTER);
                // Make label take up some space if gallery is empty
                noImagesLabel.setPreferredSize(new Dimension(imageGalleryScrollPane.getViewport().getWidth() - 20 > 0 ? imageGalleryScrollPane.getViewport().getWidth() - 20 : 150, THUMBNAIL_HEIGHT));
                imageGalleryPanel.add(noImagesLabel);
            }
        } else {
            JLabel noFolderLabel = new JLabel("Thư mục media không tồn tại hoặc không thể truy cập.");
           noFolderLabel.setHorizontalAlignment(SwingConstants.CENTER);
            noFolderLabel.setPreferredSize(new Dimension(imageGalleryScrollPane.getViewport().getWidth() - 20 > 0 ? imageGalleryScrollPane.getViewport().getWidth() - 20 : 200, THUMBNAIL_HEIGHT));
            imageGalleryPanel.add(noFolderLabel);
            log.warn("Media path does not exist or is not a directory: {}", mediaPath);
        }
        imageGalleryPanel.revalidate();
        imageGalleryPanel.repaint();
    }

    /** Such a video cannot be sent to the server. */
    private static boolean isTooLarge(File file) {
        return MediaFiles.isVideo(file.getName()) && file.length() > MediaFiles.MAX_VIDEO_BYTES;
    }

    /** A play sign and the length, over the first picture of a video. Clicks go through it to the picture. */
    private static final class VideoMark extends JComponent {
        private final String text;

        VideoMark(String text) {
            this.text = text;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int x = getWidth() / 2;
            int y = getHeight() / 2;
            g.setColor(new Color(0, 0, 0, 150));
            g.fillOval(x - 17, y - 17, 34, 34);
            g.setColor(Color.WHITE);
            g.fillPolygon(new int[] {x - 5, x - 5, x + 9}, new int[] {y - 9, y + 9, y}, 3);
            g.setFont(Theme.font(Font.BOLD, 12));
            int width = g.getFontMetrics().stringWidth(text) + 8;
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRoundRect(getWidth() - width - 5, getHeight() - 22, width, 17, 6, 6);
            g.setColor(Color.WHITE);
            g.drawString(text, getWidth() - width - 1, getHeight() - 9);
            g.dispose();
        }
    }

    // ----- Images and videos that go to Google Drive without being on the result -----

    private void showDriveChoice(JMenuItem item, File image) {
        boolean ticked = selectedImagesForPrint.contains(image);
        boolean marked = driveOnlyImages.contains(image);
        boolean tooLarge = isTooLarge(image);
        item.setText(ticked ? "Ảnh trên phiếu luôn được gửi kèm" : tooLarge ? "Video quá lớn" : marked ? "Bỏ gửi lên Drive" : "Gửi kèm lên Drive");
        item.setIcon(Icons.of(marked ? "x" : "upload-cloud", 20, ticked || tooLarge ? Theme.GRAY : Theme.INK));
        item.setEnabled(!ticked && !tooLarge);
    }

    private void toggleDriveOnly(File image) {
        if (!isOfOpenVisit(image) || !image.exists() || selectedImagesForPrint.contains(image)) {
            return; // the visit was closed or the image deleted while the menu was open
        }
        if (!driveOnlyImages.remove(image)) {
            driveOnlyImages.add(image);
            if (!isQrWanted()) {
                showSaveStatusMessage("Bật Drive + QR để gửi khi in.");
            }
        }
        log.info("Images only for Google Drive: {}", driveOnlyImages.stream().map(File::getName).toList());
        loadAndDisplayImages(currentCheckupMediaPath);
    }

    /** So that an image can never be sent with the result of another patient. */
    private boolean isOfOpenVisit(File image) {
        Path folder = currentCheckupMediaPath;
        return folder != null && folder.toFile().equals(image.getParentFile());
    }

    /** Green while the next print sends to Drive, else gray. Clicks go through it to the image. */
    private static JPanel createDriveMark(boolean on) {
        JPanel mark = new RoundedPanel(6, on ? Theme.GREEN : Theme.GRAY);
        mark.setLayout(new BorderLayout());
        mark.add(new JLabel(Icons.of("upload-cloud", 18, Color.WHITE), SwingConstants.CENTER));
        return mark;
    }

    /** The images that will be printed have a thick blue frame. */
    private static void frameImage(JLabel image, boolean chosen) {
        image.setBorder(BorderFactory.createLineBorder(chosen ? Theme.ACCENT : Theme.LINE, chosen ? 4 : 1));
    }

    private void showFullImageDialog(File imageFile) {
        try {
            BufferedImage fullImage = ImageIO.read(imageFile);
            if (fullImage == null) {
                JOptionPane.showMessageDialog(this, "Không thể tải hình ảnh.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
    
            // Create a dialog to show the image
            JDialog imageDialog = new JDialog(mainFrame, "Xem ảnh - " + imageFile.getName(), true);
            imageDialog.setLayout(new BorderLayout());
            
            // Scale image to fit screen dimensions
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            int maxWidth = (int) (screenSize.width * 0.9);
            int maxHeight = (int) (screenSize.height * 0.9);
    
            int imgWidth = fullImage.getWidth();
            int imgHeight = fullImage.getHeight();
            
            double scale = Math.min(1.0, Math.min((double) maxWidth / imgWidth, (double) maxHeight / imgHeight));
            
            int scaledWidth = (int) (imgWidth * scale);
            int scaledHeight = (int) (imgHeight * scale);
            
            Image scaledImage = fullImage.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
            JLabel imageLabel = new JLabel(new ImageIcon(scaledImage));
            
            // Add label to a scroll pane in case it's still large
            JScrollPane scrollPane = new JScrollPane(imageLabel);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            imageDialog.add(scrollPane, BorderLayout.CENTER);
            
            // Add Escape key listener to close dialog
            JRootPane rootPane = imageDialog.getRootPane();
            InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ESCAPE");
            ActionMap actionMap = rootPane.getActionMap();
            actionMap.put("ESCAPE", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    imageDialog.dispose();
                }
            });
            
            // Set dialog size and position
            imageDialog.setSize(scaledWidth + 20, scaledHeight + 45); // Add padding for borders and title bar
            imageDialog.setLocationRelativeTo(this);
            imageDialog.setVisible(true);
            
        } catch (IOException e) {
            log.error("Error opening full image view for {}", imageFile.getAbsolutePath(), e);
            JOptionPane.showMessageDialog(this, "Lỗi khi mở ảnh: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ensureMediaDirectoryExists(String checkupId) {
        try {
            // First ensure base directory exists
            Path baseDir = Paths.get(LocalStorage.checkupMediaBaseDir);
            if (!Files.exists(baseDir)) {
                Files.createDirectories(baseDir);
                log.info("Created base media directory at: {}", baseDir);
            }

            // Then create patient-specific directory
            if (checkupId != null && !checkupId.trim().isEmpty()) {
                Path patientDir = baseDir.resolve(checkupId.trim());
                if (!Files.exists(patientDir)) {
                    Files.createDirectories(patientDir);
                    log.info("Created patient media directory at: {}", patientDir);
                }
                return;
            }
        } catch (IOException e) {
            log.error("Error creating media directories for checkup {}: {}", checkupId, e.getMessage(), e);
            JOptionPane.showMessageDialog(null,
                "Không thể tạo thư mục lưu trữ media: " + e.getMessage(),
                "Lỗi Thư Mục",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * A separate window (JFrame) to manage and display the patient queue.
     * It communicates with the main CheckUpPage to handle patient selection.
     */
    private class QueueManagementPage extends JDialog {
        private JTable queueTable;
        private DefaultTableModel queueTableModel;
        private JComboBox<String> checkupTypeFilter;
        private List<Patient> filteredPatients;

        public QueueManagementPage() {
            super(mainFrame, "Danh sách chờ khám", true); // Set as modal dialog
            
            setIconImage(Assets.icon("database.png").getImage());
            Theme.size(this, 1400, 700);
            setContentPane(Theme.page(new BorderLayout(0, 12)));
            
            // Add window listener to handle minimize/restore events with parent
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowIconified(WindowEvent e) {
                    if (mainFrame != null) {
                        mainFrame.setState(java.awt.Frame.ICONIFIED);
                    }
                }
                
                @Override
                public void windowDeiconified(WindowEvent e) {
                    if (mainFrame != null && mainFrame.getState() == java.awt.Frame.ICONIFIED) {
                        mainFrame.setState(java.awt.Frame.NORMAL);
                    }
                }
                
                @Override
                public void windowClosing(WindowEvent e) {
                    LocalStorage.checkupQueueTypeFilter = (String) checkupTypeFilter.getSelectedItem();
                    applyFilters();
                    // Hide instead of closing to maintain state
                    setVisible(false);
                }
            });

            // Initialize filtered patients list
            filteredPatients = new ArrayList<>(patientQueue);

            // Create filter panel
            JPanel filterPanel = createFilterPanel();
            add(filterPanel, BorderLayout.NORTH);

            String[] columns = {"STT", "Mã Khám", "Họ và Tên", "Năm sinh", "Bác Sĩ", "Loại khám", "Trạng thái"};
            queueTableModel = new DefaultTableModel(preprocessPatientDataForTable(filteredPatients), columns) {
                @Override
                public boolean isCellEditable(int row, int column) { return false; }
            };
            
            queueTable = new JTable(queueTableModel);
            queueTable.setPreferredScrollableViewportSize(new Dimension(1000, 400)); // Increased width for new column
            queueTable.getTableHeader().setFont(Theme.font(Font.BOLD, 18));
            queueTable.setFont(Theme.font(Font.BOLD, 19));
            queueTable.setRowHeight(46);
            queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            

            int[] widths = {68, 104, 330, 104, 330, 124, 136}; // the names get most of the space
            for (int i = 0; i < widths.length; i++) {
                queueTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
            queueTable.getColumnModel().getColumn(6).setCellRenderer(new StatusCell());
            // Create a row sorter for the table
            TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(queueTableModel);
            queueTable.setRowSorter(sorter);
            
            // Set custom comparator for STT column to sort as integers
            sorter.setComparator(0, new Comparator<String>() {
                @Override
                public int compare(String s1, String s2) {
                    try {
                        Integer i1 = Integer.parseInt(s1);
                        Integer i2 = Integer.parseInt(s2);
                        return i1.compareTo(i2);
                    } catch (NumberFormatException e) {
                        return s1.compareTo(s2); // Fallback to string comparison
                    }
                }
            });
            
            // Sort by "STT" (queue number) column in ascending order
            List<RowSorter.SortKey> sortKeys = new ArrayList<>();
            sortKeys.add(new RowSorter.SortKey(0, SortOrder.ASCENDING));
            sorter.setSortKeys(sortKeys);

            queueTable.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 1) {
                        SwingUtilities.invokeLater(() -> {
                            int selectedRow = queueTable.getSelectedRow();
                            if (selectedRow != -1) {
                                // Convert view index to model index to handle sorting
                                int modelRow = queueTable.convertRowIndexToModel(selectedRow);
                                String newlySelectedCheckupId = (String) queueTableModel.getValueAt(modelRow, 1); // Column 1 is Checkup ID

                                // Check for unsaved changes before switching
                                if (!confirmDiscardChanges(QueueManagementPage.this)) {
                                    // Reselect the previous row visually to avoid confusion
                                    int previousRow = findRowByCheckupId(selectedCheckupId);
                                    if (previousRow != -1) {
                                        int viewRow = queueTable.convertRowIndexToView(previousRow);
                                        if (viewRow != -1) {
                                            queueTable.setRowSelectionInterval(viewRow, viewRow);
                                        }
                                    }
                                    return;
                                }
                                // Resolve the selected patient by Checkup ID to avoid index mismatch after filtering/sorting
                                Patient selected = patientQueue.stream()
                                        .filter(p -> newlySelectedCheckupId.equals(p.getCheckupId()))
                                        .findFirst().orElse(null);
                                if (selected != null) {
                                    CheckUpPage.this.handleRowSelection(-1, selected);
                                }
                                applyFilters();
                                // Hide the dialog after selection
                                QueueManagementPage.this.setVisible(false);
                            }
                        });
                    }
                }
            });

            add(new JScrollPane(queueTable), BorderLayout.CENTER);
            setLocationRelativeTo(mainFrame);
            setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
            
            // Add key bindings for Enter key to select patient
            queueTable.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "selectPatient");
            queueTable.getActionMap().put("selectPatient", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int selectedRow = queueTable.getSelectedRow();
                    if (selectedRow != -1) {
                        // Simulate the mouse click logic
                        SwingUtilities.invokeLater(() -> {
                            // Convert view index to model index to handle sorting
                            int modelRow = queueTable.convertRowIndexToModel(selectedRow);
                            String newlySelectedCheckupId = (String) queueTableModel.getValueAt(modelRow, 1); // Column 1 is Checkup ID

                            // Check for unsaved changes before switching
                            if (!confirmDiscardChanges(QueueManagementPage.this)) {
                                // Reselect the previous row visually to avoid confusion
                                int previousRow = findRowByCheckupId(selectedCheckupId);
                                if (previousRow != -1) {
                                    int viewRow = queueTable.convertRowIndexToView(previousRow);
                                    if (viewRow != -1) {
                                        queueTable.setRowSelectionInterval(viewRow, viewRow);
                                    }
                                }
                                return;
                            }
                            // Resolve patient by Checkup ID to avoid index mismatch
                            Patient selected = patientQueue.stream()
                                    .filter(p -> newlySelectedCheckupId.equals(p.getCheckupId()))
                                    .findFirst().orElse(null);
                            if (selected != null) {
                                CheckUpPage.this.handleRowSelection(-1, selected);
                            }
                            applyFilters();
                            // Hide the dialog after selection
                            QueueManagementPage.this.setVisible(false);
                        });
                    }
                }
            });

            // Add Escape key listener to close dialog
            JRootPane rootPane = this.getRootPane();
            InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ESCAPE");
            ActionMap actionMap = rootPane.getActionMap();
            actionMap.put("ESCAPE", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    LocalStorage.checkupQueueTypeFilter = (String) checkupTypeFilter.getSelectedItem();
                    applyFilters();
                    setVisible(false);
                }
            });

            restoreFilterFromStorage();
            applyFilters();
        }

        

        private JPanel createFilterPanel() {
            checkupTypeFilter = new JComboBox<>(new String[]{"Tất cả", "PHỤ KHOA", "THAI", "KHÁC"});
            checkupTypeFilter.setFont(Theme.font(Font.BOLD, 17));
            checkupTypeFilter.setPreferredSize(Theme.fieldSize(180));
            checkupTypeFilter.addActionListener(e -> {
                LocalStorage.checkupQueueTypeFilter = (String) checkupTypeFilter.getSelectedItem();
                applyFilters();
            });
            JLabel hint = Theme.label("Bấm vào bệnh nhân để mở hồ sơ", Font.PLAIN, 16, Theme.MUTED);
            hint.setHorizontalAlignment(SwingConstants.RIGHT);
            JPanel filterPanel = Theme.transparent(new BorderLayout(10, 0));
            filterPanel.add(Theme.label("Loại khám:", Font.BOLD, 17, Theme.INK), BorderLayout.WEST);
            JPanel filterHolder = Theme.transparent(new BorderLayout());
            filterHolder.add(checkupTypeFilter, BorderLayout.WEST);
            filterHolder.add(hint, BorderLayout.CENTER);
            filterPanel.add(filterHolder, BorderLayout.CENTER);
            return filterPanel;
        }

        private void restoreFilterFromStorage() {
            String saved = LocalStorage.checkupQueueTypeFilter;
            if (saved == null || saved.isEmpty()) {
                saved = "Tất cả";
            }
            for (int i = 0; i < checkupTypeFilter.getItemCount(); i++) {
                if (saved.equals(checkupTypeFilter.getItemAt(i))) {
                    checkupTypeFilter.setSelectedIndex(i);
                    return;
                }
            }
            checkupTypeFilter.setSelectedItem("Tất cả");
            LocalStorage.checkupQueueTypeFilter = "Tất cả";
        }

        private void applyFilters() {
            String selectedCheckupType = (String) checkupTypeFilter.getSelectedItem();
        
            // 1. Filter your master list into a temporary list
            filteredPatients = patientQueue.stream()
                .filter(patient -> {
                    // Checkup type filter with normalized comparison (accent-insensitive, case-insensitive)
                    if (!"Tất cả".equals(selectedCheckupType)) {
                        String normalizedSelected = TextUtils.removeAccents(selectedCheckupType).trim().toUpperCase();
                        String patientType = patient.getCheckupType();
                        String normalizedPatientType = TextUtils.removeAccents(patientType == null ? "" : patientType).trim().toUpperCase();
                        if (!normalizedSelected.equals(normalizedPatientType)) {
                            return false;
                        }
                    }

                    return true;
                })
                .collect(Collectors.toList());
        
            // 2. Clear the table model's rows (this doesn't affect columns)
            queueTableModel.setRowCount(0);
        
            // 3. Add the new, filtered data row by row
            Object[][] filteredData = preprocessPatientDataForTable(filteredPatients);
            for (Object[] rowData : filteredData) {
                queueTableModel.addRow(rowData);
            }
            DoctorColumn.fit(queueTable, 4);
            
            // NOTE: You don't need to call `setRowSorter` again if you're just updating rows.
            // The existing sorter will work correctly.
        
            // Keep the current checkup selected when filters/sort refresh the table.
            if (CheckUpPage.this.selectedCheckupId != null) {
                int rowToSelect = findRowByCheckupId(CheckUpPage.this.selectedCheckupId);
                if (rowToSelect != -1) {
                    int viewRow = queueTable.convertRowIndexToView(rowToSelect);
                    if (viewRow != -1) {
                        queueTable.setRowSelectionInterval(viewRow, viewRow);
                        queueTable.scrollRectToVisible(queueTable.getCellRect(viewRow, 0, true));
                        return;
                    }
                }
                // Current checkup is hidden by filters — keep form as-is, don't highlight another row.
                queueTable.clearSelection();
                return;
            }

            // No active checkup — never auto-select another patient (prevents false correlation with the form).
            queueTable.clearSelection();
        }

        private int findRowByCheckupId(String checkupId) {
            // Find the patient in the patientQueue
            if (checkupId == null) return -1;
            for (int i = 0; i < queueTableModel.getRowCount(); i++) {
                if (checkupId.equals(queueTableModel.getValueAt(i, 1))) {
                    return i;
                }
            }
            return -1; // Not found
        }

        /**
         * Updates the data in the queue table. This should be called when the patient queue changes.
         */
        public void updateQueueTable() {
            SwingUtilities.invokeLater(() -> {
                filteredPatients = new ArrayList<>(patientQueue);
                // applyFilters respects the user's chosen filter and selectedCheckupId — never auto-changes filter.
                applyFilters();
                queueTable.requestFocusInWindow();
            });
        }

    }

    private void setupTextAreaEditorKeyBindings(JTextArea textArea) {
        UndoManager undoManager = new UndoManager();
        textArea.getDocument().addUndoableEditListener(undoManager);

        int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        InputMap inputMap = textArea.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = textArea.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutMask), "textArea-undo");
        actionMap.put("textArea-undo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performUndo(undoManager);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, shortcutMask), "textArea-redo");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutMask | KeyEvent.SHIFT_DOWN_MASK), "textArea-redo");
        actionMap.put("textArea-redo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performRedo(undoManager);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, shortcutMask), "textArea-copy");
        actionMap.put("textArea-copy", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleTextAreaCopy(textArea);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_X, shortcutMask), "textArea-cut");
        actionMap.put("textArea-cut", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleTextAreaCut(textArea);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, shortcutMask), "textArea-paste");
        actionMap.put("textArea-paste", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleTextAreaPaste(textArea);
            }
        });
    }

    private void handleTextAreaCopy(JTextArea textArea) {
        int start = textArea.getSelectionStart();
        int end = textArea.getSelectionEnd();
        if (start == end) {
            return;
        }

        try {
            String selected = textArea.getSelectedText();
            if (selected == null) {
                selected = textArea.getDocument().getText(start, end - start);
            }
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(new StringSelection(selected), null);
        } catch (Exception e) {
            log.warn("Custom text area copy failed, falling back to default", e);
            textArea.copy();
        }
    }

    private void handleTextAreaCut(JTextArea textArea) {
        if (textArea.getSelectionStart() == textArea.getSelectionEnd()) {
            return;
        }
        handleTextAreaCopy(textArea);
        textArea.replaceSelection("");
    }

    private void handleTextAreaPaste(JTextArea textArea) {
        try {
            int insertPos = preparePasteInsertionPoint(textArea);

            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            Transferable content = clipboard.getContents(null);
            if (content == null) {
                return;
            }

            if (content.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                String text = (String) content.getTransferData(DataFlavor.stringFlavor);
                if (text != null) {
                    insertPlainTextAtPosition(textArea, insertPos, text);
                    return;
                }
            }

            if (content.isDataFlavorSupported(DataFlavor.allHtmlFlavor)) {
                String html = (String) content.getTransferData(DataFlavor.allHtmlFlavor);
                insertPlainTextAtPosition(textArea, insertPos, htmlToPlainText(html));
                return;
            }
        } catch (Exception e) {
            log.warn("Custom text area paste failed, falling back to default", e);
        }

        try {
            int insertPos = preparePasteInsertionPoint(textArea);
            textArea.setCaretPosition(insertPos);
            textArea.paste();
        } catch (Exception e) {
            log.warn("Default text area paste failed", e);
        }
    }

    /**
     * Returns the document offset where pasted content should be inserted.
     * Removes any current selection first and moves the caret to that point.
     */
    private int preparePasteInsertionPoint(JTextComponent component) throws BadLocationException {
        if (!component.hasFocus()) {
            component.requestFocusInWindow();
        }

        int start = component.getSelectionStart();
        int end = component.getSelectionEnd();
        if (start > end) {
            int temp = start;
            start = end;
            end = temp;
        }

        Document doc = component.getDocument();
        if (start != end) {
            doc.remove(start, end - start);
        } else {
            start = component.getCaretPosition();
        }

        component.setCaretPosition(start);
        return start;
    }

    private void insertPlainTextAtPosition(JTextComponent component, int position, String text)
            throws BadLocationException {
        if (text == null || text.isEmpty()) {
            return;
        }
        component.getDocument().insertString(position, text, null);
        component.setCaretPosition(position + text.length());
    }

    private void performUndo(UndoManager undoManager) {
        if (undoManager == null || !undoManager.canUndo()) {
            return;
        }
        try {
            undoManager.undo();
        } catch (Exception e) {
            log.warn("Undo failed", e);
        }
    }

    private void performRedo(UndoManager undoManager) {
        if (undoManager == null || !undoManager.canRedo()) {
            return;
        }
        try {
            undoManager.redo();
        } catch (Exception e) {
            log.warn("Redo failed", e);
        }
    }

    private void setupNotesEditorKeyBindings() {
        int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        InputMap inputMap = notesField.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = notesField.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutMask), "notes-undo");
        actionMap.put("notes-undo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performNotesUndo();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, shortcutMask), "notes-redo");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcutMask | KeyEvent.SHIFT_DOWN_MASK), "notes-redo");
        actionMap.put("notes-redo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                performNotesRedo();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, shortcutMask), "notes-copy");
        actionMap.put("notes-copy", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleNotesCopy();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_X, shortcutMask), "notes-cut");
        actionMap.put("notes-cut", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleNotesCut();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, shortcutMask), "notes-paste");
        actionMap.put("notes-paste", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleNotesPaste();
            }
        });
    }

    private void performNotesUndo() {
        performUndo(notesUndoManager);
    }

    private void performNotesRedo() {
        performRedo(notesUndoManager);
    }

    private void handleNotesCopy() {
        int start = notesField.getSelectionStart();
        int end = notesField.getSelectionEnd();
        if (start == end) {
            return;
        }

        try {
            ByteArrayOutputStream rtfOut = new ByteArrayOutputStream();
            notesField.getEditorKit().write(rtfOut, notesField.getDocument(), start, end - start);
            byte[] rtfBytes = rtfOut.toByteArray();
            String plainText = notesField.getSelectedText();
            if (plainText == null) {
                plainText = notesField.getDocument().getText(start, end - start);
            }

            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(new RtfTransferable(rtfBytes, plainText), null);
        } catch (Exception e) {
            log.warn("Custom notes copy failed, falling back to default", e);
            notesField.copy();
        }
    }

    private void handleNotesCut() {
        if (notesField.getSelectionStart() == notesField.getSelectionEnd()) {
            return;
        }
        handleNotesCopy();
        notesField.replaceSelection("");
    }

    private void handleNotesPaste() {
        try {
            int insertPos = preparePasteInsertionPoint(notesField);

            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            Transferable content = clipboard.getContents(null);
            if (content == null) {
                return;
            }

            if (tryPasteRtfAtPosition(content, insertPos)) {
                return;
            }

            if (content.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                String text = (String) content.getTransferData(DataFlavor.stringFlavor);
                if (text != null) {
                    insertPlainTextAtPosition(notesField, insertPos, text);
                    return;
                }
            }

            if (content.isDataFlavorSupported(DataFlavor.allHtmlFlavor)) {
                String html = (String) content.getTransferData(DataFlavor.allHtmlFlavor);
                insertPlainTextAtPosition(notesField, insertPos, htmlToPlainText(html));
                return;
            }
        } catch (Exception e) {
            log.warn("Custom notes paste failed, falling back to default", e);
        }

        try {
            int insertPos = preparePasteInsertionPoint(notesField);
            notesField.setCaretPosition(insertPos);
            notesField.paste();
        } catch (Exception e) {
            log.warn("Default notes paste failed", e);
        }
    }

    private boolean tryPasteRtfAtPosition(Transferable content, int insertPos) throws Exception {
        byte[] rtfBytes = extractRtfBytes(content);
        if (rtfBytes == null || rtfBytes.length == 0) {
            return false;
        }

        // Read RTF into a temporary pane first, then insert the fragment at the caret.
        // Reading a full RTF document directly into the main pane often appends at the end.
        JEditorPane tempPane = new JEditorPane();
        tempPane.setContentType("text/rtf");
        tempPane.setEditorKit(new RTFEditorKit());
        tempPane.read(new ByteArrayInputStream(rtfBytes), null);

        Document tempDoc = tempPane.getDocument();
        int tempLen = tempDoc.getLength();
        if (tempLen <= 0) {
            return false;
        }

        // DefaultStyledDocument always ends with a newline; exclude it from pasted fragment.
        int fragmentLen = tempLen;
        if (fragmentLen > 0 && "\n".equals(tempDoc.getText(fragmentLen - 1, 1))) {
            fragmentLen--;
        }
        if (fragmentLen <= 0) {
            return false;
        }

        ByteArrayOutputStream fragmentOut = new ByteArrayOutputStream();
        tempPane.getEditorKit().write(fragmentOut, tempDoc, 0, fragmentLen);

        notesField.setCaretPosition(insertPos);
        RTFEditorKit kit = (RTFEditorKit) notesField.getEditorKit();
        int lengthBefore = notesField.getDocument().getLength();
        kit.read(new ByteArrayInputStream(fragmentOut.toByteArray()), notesField.getDocument(), insertPos);
        int insertedLength = notesField.getDocument().getLength() - lengthBefore;
        notesField.setCaretPosition(insertPos + insertedLength);
        return true;
    }

    private byte[] extractRtfBytes(Transferable content) throws Exception {
        DataFlavor[] flavors = content.getTransferDataFlavors();
        for (DataFlavor flavor : flavors) {
            if (flavor == null || !flavor.isMimeTypeEqual("text/rtf")) {
                continue;
            }

            Object data = content.getTransferData(flavor);
            if (data instanceof byte[]) {
                return (byte[]) data;
            }
            if (data instanceof InputStream) {
                return readAllBytes((InputStream) data);
            }
            if (data instanceof String) {
                return ((String) data).getBytes("ISO-8859-1");
            }
            if (data instanceof Reader) {
                char[] buffer = new char[4096];
                StringBuilder sb = new StringBuilder();
                Reader reader = (Reader) data;
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    sb.append(buffer, 0, read);
                }
                return sb.toString().getBytes("ISO-8859-1");
            }
        }
        return null;
    }

    private byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private String htmlToPlainText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        String text = html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n")
                .replaceAll("(?i)</div>", "\n")
                .replaceAll("<[^>]+>", "");
        return text
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("\r\n", "\n")
                .trim();
    }

    /** Clipboard payload that exposes both RTF and plain text for copy/paste interoperability. */
    private static final class RtfTransferable implements Transferable {
        private static final DataFlavor RTF_BYTES_FLAVOR;

        static {
            DataFlavor flavor = null;
            try {
                flavor = new DataFlavor("text/rtf;class=\"[B\"");
            } catch (Exception ignored) {
                // Fallback handled at runtime via supported flavors list.
            }
            RTF_BYTES_FLAVOR = flavor;
        }

        private final byte[] rtfBytes;
        private final String plainText;

        private RtfTransferable(byte[] rtfBytes, String plainText) {
            this.rtfBytes = rtfBytes;
            this.plainText = plainText != null ? plainText : "";
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            if (RTF_BYTES_FLAVOR != null) {
                return new DataFlavor[]{RTF_BYTES_FLAVOR, DataFlavor.stringFlavor};
            }
            return new DataFlavor[]{DataFlavor.stringFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            for (DataFlavor supported : getTransferDataFlavors()) {
                if (supported.equals(flavor)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (DataFlavor.stringFlavor.equals(flavor)) {
                return plainText;
            }
            if (RTF_BYTES_FLAVOR != null && RTF_BYTES_FLAVOR.equals(flavor)) {
                return rtfBytes;
            }
            throw new UnsupportedFlavorException(flavor);
        }
    }

    /**
     * Converts the current RTF content in the notesField to a string for database storage
     * @return String representation of the RTF content
     */
    private String getRtfContentAsString() {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            notesField.getEditorKit().write(out, notesField.getDocument(), 0, notesField.getDocument().getLength());
            // Return raw RTF content
            return out.toString("ISO-8859-1");
        } catch (Exception e) {
            log.error("Error getting RTF content", e);
            return "";
        }
    }

    /**
     * Sets the RTF content from a string (loaded from database)
     * @param rtfContent The RTF content as string
     */
    private void setRtfContentFromString(String rtfContent) {
        if (rtfContent == null || rtfContent.isEmpty()) {
            return;
        }

        try {
            // Clear existing content
            notesField.getDocument().remove(0, notesField.getDocument().getLength());
            
            // Load RTF content directly without any conversion
            notesField.getEditorKit().read(new ByteArrayInputStream(rtfContent.getBytes("ISO-8859-1")), 
                                         notesField.getDocument(), 0);
                                         
            // Clear undo history after loading new content
            if (notesUndoManager != null) {
                notesUndoManager.discardAllEdits();
            }
        } catch (Exception e) {
            log.error("Error setting RTF content from string", e);
        }
    }

    /**
     * Gets plain text content from the RTF editor
     * @return Plain text content without RTF formatting
     */
    private String getPlainTextContent() {
        try {
            return notesField.getDocument().getText(0, notesField.getDocument().getLength());
        } catch (Exception e) {
            log.error("Error getting plain text content", e);
            return "";
        }
    }

    /**
     * Checks if the RTF content is valid
     * @param rtfContent The RTF content to validate
     * @return true if content is valid RTF
     */
    private boolean isValidRtfContent(String rtfContent) {
        return rtfContent != null && rtfContent.startsWith("{\\rtf");
    }



    // Update the save method to get RTF content
    private void handleSave() {
        if (checkupIdField.getText().isEmpty() || selectedCheckupId == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn bệnh nhân.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        commitTypedValue();

        DoctorItem selectedDoctor = (DoctorItem) doctorComboBox.getSelectedItem();
        String doctorIdStr = (selectedDoctor != null) ? selectedDoctor.getId() : null;
        DoctorItem selectedUltrasoundDoctor = (DoctorItem) ultrasoundDoctorComboBox.getSelectedItem();
        String ultrasoundDoctorIdStr = (selectedUltrasoundDoctor != null) ? selectedUltrasoundDoctor.getId() : null;

        if (doctorIdStr == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn bác sĩ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Date checkupDate = (Date) datePicker.getModel().getValue();
        Date dob = (Date) dobPicker.getModel().getValue();
        Date recheckupDate = (Date) recheckupDatePicker.getModel().getValue();
    
        // Add validation for the required dates
        if (checkupDate == null) {
            JOptionPane.showMessageDialog(this, "Ngày khám không được để trống.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (dob == null) {
            JOptionPane.showMessageDialog(this, "Ngày sinh không được để trống.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (needRecheckupCheckbox.isSelected() && recheckupDate == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn ngày tái khám.", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // CRITICAL FIX: Convert all dates to UTC+7 timezone to ensure consistency with server
        // This fixes the issue where checkups disappear from queue when saved from different timezones
        
        // Convert checkupDate to start-of-day in Vietnam timezone (UTC+7)
        Calendar checkupCal = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
        checkupCal.set(datePicker.getModel().getYear(), datePicker.getModel().getMonth(), datePicker.getModel().getDay(), 0, 0, 0);
        checkupCal.set(Calendar.MILLISECOND, 0);
        long checkupTimestamp = checkupCal.getTimeInMillis();
        
        // Convert DOB to start-of-day in Vietnam timezone (UTC+7)
        Calendar dobCal = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
        dobCal.set(dobPicker.getModel().getYear(), dobPicker.getModel().getMonth(), dobPicker.getModel().getDay(), 0, 0, 0);
        dobCal.set(Calendar.MILLISECOND, 0);
        long dobTimestamp = dobCal.getTimeInMillis();
        
        // Convert recheckupDate to start-of-day in Vietnam timezone (UTC+7) if present
        Long recheckupTimestamp = null;
        if (recheckupDate != null) {
            Calendar recheckupCal = Calendar.getInstance(DateUtils.VIETNAM_TIMEZONE);
            recheckupCal.set(recheckupDatePicker.getModel().getYear(), recheckupDatePicker.getModel().getMonth(), recheckupDatePicker.getModel().getDay(), 0, 0, 0);
            recheckupCal.set(Calendar.MILLISECOND, 0);
            recheckupTimestamp = recheckupCal.getTimeInMillis();
        }

        try {
        String checkupIdToSave = checkupIdField.getText().trim();
        if (!checkupIdToSave.equals(selectedCheckupId)) {
            JOptionPane.showMessageDialog(this,
                "Mã khám trên form không khớp với bệnh nhân đang chọn. Vui lòng chọn lại bệnh nhân.",
                "Lỗi an toàn dữ liệu", JOptionPane.ERROR_MESSAGE);
            return;
        }
        pendingSaveCheckupId = checkupIdToSave;
        pendingSaveStatus = (String) statusComboBox.getSelectedItem();
        SaveCheckupRequest request = new SaveCheckupRequest(
                Integer.parseInt(checkupIdToSave),
                Integer.parseInt(customerIdField.getText()),
                Integer.parseInt(doctorIdStr),
                ultrasoundDoctorIdStr != null ? Integer.parseInt(ultrasoundDoctorIdStr) : null,
                checkupTimestamp,
                suggestionField.getText(),
                diagnosisField.getText(),
                getRtfContentAsString(),
                (String) statusComboBox.getSelectedItem(),
                (String) checkupTypeComboBox.getSelectedItem(),
                conclusionField.getText(),
                recheckupTimestamp,
                needRecheckupCheckbox.isSelected(),
                customerFirstNameField.getText(),
                customerLastNameField.getText(),
                dobTimestamp,
                (String) genderComboBox.getSelectedItem(),
                customerAddressField.getText() + ", " + (wardComboBox.getSelectedItem() != null ? wardComboBox.getSelectedItem().toString() : "") + ", " + (provinceComboBox.getSelectedItem() != null ? provinceComboBox.getSelectedItem().toString() : ""),
                customerPhoneField.getText(),
                (Double) customerWeightSpinner.getValue(),
                (Double) customerHeightSpinner.getValue(),
                CccdUtils.normalize(customerCccdDdcnField.getText()),
                (Integer) patientHeartRateSpinner.getValue(),
                bloodPressureSystolicSpinner.getValue() + "/" + bloodPressureDiastolicSpinner.getValue(),
            medicinePrescription,
            servicePrescription,
            LocalStorage.currentShift,
            selectedTemplateId
        );
        pendingSaveForm = formContent(); // becomes savedForm only when the server confirms the save
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), request);
        } catch (Exception e) {
            pendingSaveCheckupId = null;
            pendingSaveStatus = null;
            pendingSaveForm = null;
            log.error("Failed to create or send SaveCheckupRequest", e);
            JOptionPane.showMessageDialog(this, "Lỗi khi lưu dữ liệu: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Shows the template a visit was saved with and uses its print settings. The texts of the visit are not
     * touched. Replaces everything left over from the previous visit.
     */
    private void showSavedTemplate(int templateId) {
        selectedTemplateId = null;
        savedTemplateId = templateId;
        Template template = findTemplate(templateId);
        showInTemplateComboBox(template);
        templateTitle = template == null ? null : template.getTemplateTitle();
        photoNum = template == null ? 0 : Integer.parseInt(template.getPhotoNum());
        orientationComboBox.setSelectedItem(template == null || template.getPrintType() == null ? "Ngang" : template.getPrintType());
    }

    private Template findTemplate(int templateId) {
        return allTemplates == null ? null
                : allTemplates.stream().filter(t -> t.getTemplateId() == templateId).findFirst().orElse(null);
    }

    private void showInTemplateComboBox(Template template) {
        fillingTemplateComboBox = true;
        try {
            templateComboBox.setSelectedItem(template == null ? "Không sử dụng mẫu" : template.getTemplateName());
        } finally {
            fillingTemplateComboBox = false;
        }
    }

    private void handleTemplateSelection() {
        if (fillingTemplateComboBox) {
            return;
        }
        String selectedTemplateName = (String) templateComboBox.getSelectedItem();

        if (selectedTemplateName == null || allTemplates == null || selectedTemplateName.equals("Không sử dụng mẫu")) {
            // Reset orientation to landscape when no template is selected
            orientationComboBox.setSelectedItem("Ngang");
            selectedTemplateId = 0;
            templateTitle = null;
            photoNum = 0;
            // Clear template info when no template is selected
            imageCountValueLabel.setText("-");
            genderValueLabel.setText("-");
            return;
        }

        allTemplates.stream()
            .filter(t -> t.getTemplateName().equals(selectedTemplateName))
            .findFirst()
            // Choosing the template the visit already has must not replace the text the doctor wrote with it.
            .filter(t -> selectedTemplateId != null || t.getTemplateId() != savedTemplateId)
            .ifPresent(this::applyTemplate);
    }

    private void applyTemplate(Template template) {
        if (template == null) return;
        
        // Set the print orientation from the template
        if (template.getPrintType() != null) {
            orientationComboBox.setSelectedItem(template.getPrintType());
        }

        templateTitle = template.getTemplateTitle();
        selectedTemplateId = template.getTemplateId();
        photoNum = Integer.parseInt(template.getPhotoNum());
        
        // Use a try-catch for the RTF content to prevent application crashes
        try {
            RTFEditorKit rtfEditorKit = (RTFEditorKit) notesField.getEditorKit();
            // First clear the document to ensure we're not appending content
            notesField.getDocument().remove(0, notesField.getDocument().getLength());
            
            if (template.getContent() != null && !template.getContent().isEmpty()) {
                rtfEditorKit.read(new StringReader(template.getContent()), notesField.getDocument(), 0);
            }
            
            // Clear undo history after loading template
            if (notesUndoManager != null) {
                notesUndoManager.discardAllEdits();
            }
        } catch (Exception e) {
            log.error("Failed to apply RTF content from template '{}'", template.getTemplateName(), e);
            // Fallback to plain text or show an error
            notesField.setText("Lỗi khi tải nội dung mẫu.");
        }

        // Only set fields if they have content in the template
        if (template.getDiagnosis() != null && !template.getDiagnosis().isEmpty()) {
            diagnosisField.setText(template.getDiagnosis());
        }
        
        if (template.getConclusion() != null && !template.getConclusion().isEmpty()) {
            conclusionField.setText(template.getConclusion());
        }
        
        if (template.getSuggestion() != null && !template.getSuggestion().isEmpty()) {
            suggestionField.setText(template.getSuggestion());
        }
        
        showStatus("Đã áp dụng mẫu '" + template.getTemplateName() + "'.", Theme.ACCENT);
    }

    private void handleGetAllTemplatesResponse(GetAllTemplatesRes response) {
        log.info("Get all templates response");
        this.allTemplates = response.getTemplates();
        List<Template> templates = response.getTemplates();
        
        // Sort templates by STT first (ascending), then by name (alphabetical)
        templates.sort((t1, t2) -> {
            // First compare by STT (smaller numbers first)
            int sttCompare = Integer.compare(t1.getStt(), t2.getStt());
            if (sttCompare != 0) {
                return sttCompare;
            }
            // If STT is the same, compare by template name alphabetically
            return t1.getTemplateName().compareToIgnoreCase(t2.getTemplateName());
        });
        
        SwingUtilities.invokeLater(() -> {
            fillingTemplateComboBox = true;
            try {
                templateComboBox.removeAllItems();
                templateComboBox.addItem("Không sử dụng mẫu");
                for (Template template : templates) {
                    templateComboBox.addItem(template.getTemplateName());
                }
            } finally {
                fillingTemplateComboBox = false;
            }
            // The visit that is open keeps its template.
            if (selectedTemplateId != null) {
                showInTemplateComboBox(findTemplate(selectedTemplateId));
            } else {
                showSavedTemplate(savedTemplateId);
            }
        });

        // No need to delete listener here because it will be called again when user click refresh button
    }

    /**
     * Opens the history view dialog for the selected checkup
     */
    private void openHistoryViewDialog(String checkupId, String patientName, String checkupDate, String suggestion, String diagnosis, String conclusion, String notes, String reCheckupDate, String doctorName, String customerHeight, String customerWeight, String heartRate, String bloodPressure) {
        try {
            // Pass all the necessary details to the dialog including vitals
            HistoryViewDialog historyDialog = new HistoryViewDialog(mainFrame, checkupId, patientName, checkupDate, suggestion, diagnosis, conclusion, notes, reCheckupDate, doctorName, customerHeight, customerWeight, heartRate, bloodPressure);
            historyDialog.setVisible(true);
        } catch (Exception e) {
            log.error("Error opening history view dialog", e);
            JOptionPane.showMessageDialog(this, 
                "Không thể mở chi tiết lịch sử khám: " + e.getMessage(), 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearPatientDetails() {
        Runnable clearTask = () -> {
            log.info("=== CLEARING PATIENT DETAILS FOR SAFETY ===");

            invalidatePendingPatientRequests();
            if (imageRefreshTimer != null && imageRefreshTimer.isRunning()) {
                imageRefreshTimer.stop();
            }
            selectedImagesForPrint.clear();
            driveOnlyImages.clear();
            if (isRecording) {
                stopRecording(); // the button is off until the next visit
            }

            // SAFETY: Clear patient IDs FIRST to prevent ultrasound image mix-ups
            String previousPatientId = currentCheckupIdForMedia;
            synchronized (mediaStateLock) {
                currentCheckupIdForMedia = null;
                currentCheckupMediaPath = null;
            }
            if (scanningPage == this) {
                openVisit = null;
                VisitImageSync.close();
            }
            selectedCheckupId = null;

            log.info("Cleared patient IDs - Previous ID: {}, Now: NULL", previousPatientId);
            
            // Reset all fields to default values
            checkupIdField.setText("");
            queueNumberField.setText("");
            customerLastNameField.setText("");
            customerFirstNameField.setText("");
            customerAddressField.setText("");
            customerPhoneField.setText("");
            customerIdField.setText("");
            suggestionField.setText("");
            diagnosisField.setText("");
            conclusionField.setText("");
            setRtfContentFromString("{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1033{\\fonttbl{\\f0\\fnil\\fcharset163 Arial;}}\\viewkind4\\uc1\\pard\\f0\\fs32\\par}"); // Clear notes
            customerCccdDdcnField.setText("");
            
            // Clear target address values
            targetWard = null;

            // if (doctorComboBox.getItemCount() > 0) doctorComboBox.setSelectedIndex(0);
            statusComboBox.setSelectedIndex(0);
            genderComboBox.setSelectedIndex(0);
            if (provinceComboBox.getItemCount() > 0) provinceComboBox.setSelectedIndex(0);
            // ward and ward will be cleared by province selection listener
            checkupTypeComboBox.setSelectedIndex(0);
            showSavedTemplate(0);

            customerWeightSpinner.setValue(0);
            customerHeightSpinner.setValue(0);
            patientHeartRateSpinner.setValue(80);
            bloodPressureSystolicSpinner.setValue(120);
            bloodPressureDiastolicSpinner.setValue(80);

            datePicker.getModel().setValue(null);
            dobPicker.getModel().setValue(null);
            recheckupDatePicker.getModel().setValue(null);
            needRecheckupCheckbox.setSelected(false);
            recheckupDatePicker.setEnabled(false);
            recheckupDatePicker.getJFormattedTextField().setEditable(false);
            if (recheckupDatePickerButton != null) {
                recheckupDatePickerButton.setEnabled(false);
            }


            medicinePrescription = new String[0][0];
            servicePrescription = new String[0][0];
            updatePrescriptionTree();

            historyModel.setRowCount(0); // Clear history table

            // Disable all action buttons
            for (JButton button : actionButtons) {
                button.setEnabled(false);
            }
        driveButton.setEnabled(false);
        visitDriveButton.setEnabled(false);
        if (takePictureButton != null) takePictureButton.setEnabled(false);
        if (recordVideoButton != null) recordVideoButton.setEnabled(false);
        if (openFolderButton != null) openFolderButton.setEnabled(false);
            // Clear media view
            if (imageGalleryPanel != null) {
                imageGalleryPanel.removeAll();
                imageGalleryPanel.add(new JLabel("Chọn bệnh nhân để xem media."));
                imageGalleryPanel.revalidate();
                imageGalleryPanel.repaint();
            }

            selectedCheckupId = null;
            updateQrButton();
            savedForm = null;
            pendingSaveForm = null;
        };

        if (SwingUtilities.isEventDispatchThread()) {
            clearTask.run();
        } else {
            SwingUtilities.invokeLater(clearTask);
        }
    }

    /**
     * Sets up keyboard shortcuts for the entire page.
     */
    private void setupShortcuts() {
        InputMap inputMap = this.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = this.getActionMap();

        // F1: Open Queue
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "openQueue");
        actionMap.put("openQueue", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (openQueueButton != null && openQueueButton.isEnabled()) {
                    openQueueButton.doClick();
                }
            }
        });

        // F2: Add New Patient
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "addPatient");
        actionMap.put("addPatient", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (addPatientButton != null && addPatientButton.isEnabled()) {
                    addPatientButton.doClick();
                }
            }
        });

        // F5: Take Picture
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "takePicture");
        actionMap.put("takePicture", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (takePictureButton != null && takePictureButton.isEnabled()) {
                    takePictureButton.doClick();
                }
            }
        });

        // F6: Record Video
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F6, 0), "recordVideo");
        actionMap.put("recordVideo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (recordVideoButton != null && recordVideoButton.isEnabled()) {
                    recordVideoButton.doClick();
                }
            }
        });

        // F7: Print Invoice
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F7, 0), "printInvoice");
        actionMap.put("printInvoice", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actionButtons[2] != null && actionButtons[2].isEnabled()) {
                    handleActionPanelClick("printer");
                }
            }
        });

        // F8: Save
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F8, 0), "saveAction");
        actionMap.put("saveAction", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actionButtons[3] != null && actionButtons[3].isEnabled()) {
                    pendingSaveUiBehavior = PendingSaveUiBehavior.DEFAULT;
                    handleSave();
                }
            }
        });

        // F9: Save and View
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0), "saveAndView");
        actionMap.put("saveAndView", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actionButtons[4] != null && actionButtons[4].isEnabled()) {
                    handleActionPanelClick("loupe");
                }
            }
        });

        // F10: Save and Print
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F10, 0), "saveAndPrint");
        actionMap.put("saveAndPrint", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actionButtons[5] != null && actionButtons[5].isEnabled()) {
                    handleActionPanelClick("ultrasound");
                }
            }
        });
    }

    private DoctorItem findDoctorByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        for (DoctorItem item : LocalStorage.doctorsName) {
            if (item.getName().equalsIgnoreCase(name.trim())) {
                return item;
            }
        }
        return null;
    }

    /**
     * Finds a DoctorItem in the LocalStorage list by their ID.
     * @param id The ID of the doctor to find.
     * @return The matching DoctorItem, or null if not found.
     */
    private DoctorItem findDoctorById(String id) {
        // Return null if the ID is invalid or the doctor list is not available
        if (id == null || id.isEmpty() || id.equals("0") || LocalStorage.doctorsName == null) {
            return null;
        }
        // Loop through the doctors and compare by ID
        for (DoctorItem doctor : LocalStorage.doctorsName) {
            if (doctor.getId().equals(id)) {
                return doctor; // Found a match
            }
        }
        return null; // No match found
    }

    /** Everything a save sends, as shown on the form, so that comparing two of these tells what was changed. */
    private Map<String, String> formContent() {
        Map<String, String> form = new HashMap<>();
        form.put("lastName", customerLastNameField.getText());
        form.put("firstName", customerFirstNameField.getText());
        form.put("dob", dobPicker.getJFormattedTextField().getText());
        form.put("gender", String.valueOf(genderComboBox.getSelectedItem()));
        form.put("address", customerAddressField.getText());
        form.put("ward", String.valueOf(wardComboBox.getSelectedItem()));
        form.put("province", String.valueOf(provinceComboBox.getSelectedItem()));
        form.put("phone", customerPhoneField.getText());
        form.put("cccd", customerCccdDdcnField.getText());
        form.put("weight", shownText(customerWeightSpinner));
        form.put("height", shownText(customerHeightSpinner));
        form.put("heartRate", shownText(patientHeartRateSpinner));
        form.put("systolic", shownText(bloodPressureSystolicSpinner));
        form.put("diastolic", shownText(bloodPressureDiastolicSpinner));
        form.put("doctor", selectedDoctorId(doctorComboBox));
        form.put("ultrasoundDoctor", selectedDoctorId(ultrasoundDoctorComboBox));
        form.put("checkupDate", datePicker.getJFormattedTextField().getText());
        form.put("checkupType", String.valueOf(checkupTypeComboBox.getSelectedItem()));
        form.put("status", String.valueOf(statusComboBox.getSelectedItem()));
        form.put("suggestion", suggestionField.getText());
        form.put("diagnosis", diagnosisField.getText());
        form.put("conclusion", conclusionField.getText());
        form.put("recheckupDate", needRecheckupCheckbox.isSelected() ? recheckupDatePicker.getJFormattedTextField().getText() : "none");
        form.put("notes", getRtfContentAsString());
        form.put("template", String.valueOf(selectedTemplateId != null ? selectedTemplateId : savedTemplateId));
        form.put("medicines", Arrays.deepToString(medicinePrescription));
        form.put("services", Arrays.deepToString(servicePrescription));
        return form;
    }

    private static String shownText(JSpinner spinner) {
        return ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().getText();
    }

    private static String selectedDoctorId(JComboBox<DoctorItem> comboBox) {
        DoctorItem doctor = (DoctorItem) comboBox.getSelectedItem();
        return doctor == null ? "" : doctor.getId();
    }

    /** The form changed this field by itself, for example because its data arrived after the visit was opened. */
    private void markAsSaved(String field) {
        if (savedForm != null) {
            String value = formContent().get(field);
            savedForm.put(field, value);
            if (pendingSaveForm != null) {
                pendingSaveForm.put(field, value);
            }
        }
    }

    /** Dates and numbers take over what was typed only when the field loses the focus, which a save by shortcut key does not cause. */
    private void commitTypedValue() {
        Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (focused instanceof JFormattedTextField field && SwingUtilities.isDescendingFrom(field, this)) {
            try {
                field.commitEdit();
            } catch (ParseException e) {
                log.warn("Typed value is not valid and was not used: {}", field.getText());
            }
        }
    }

    /**
     * Asks before unsaved changes are lost. Call it before anything that replaces or closes this form.
     * @return true if there is nothing to lose or the user agreed to lose it
     */
    public boolean confirmDiscardChanges(Component parent) {
        if (savedForm == null || savedForm.equals(formContent())) {
            return true;
        }
        String[] options = {"Có", "Không"};
        return JOptionPane.showOptionDialog(parent,
                "Các thay đổi chưa được lưu sẽ bị mất. Bạn có chắc chắn muốn tiếp tục không?",
                "Thay đổi chưa được lưu",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null, options, options[1]) == JOptionPane.YES_OPTION; // Enter must not lose anything
    }

    public void loadPatientByCheckupId(Patient patient) {
        handleRowSelection(-1, patient);
    }
}
