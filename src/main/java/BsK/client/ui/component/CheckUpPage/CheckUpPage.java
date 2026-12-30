package BsK.client.ui.component.CheckUpPage;

import BsK.client.ui.component.common.Assets;
import java.awt.Desktop;

import BsK.client.LocalStorage;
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
import BsK.client.ui.component.CheckUpPage.PrintDialog.UltrasoundResult;
import BsK.client.ui.component.common.DateLabelFormatter;
import BsK.client.ui.component.common.NavBar;
import BsK.client.ui.component.common.RoundedPanel;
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
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.TableRowSorter;
import java.util.Comparator;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.ImageWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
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
import java.util.List;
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

    private final JPanel[] roomStatusPanels = new JPanel[TvQueue.ROOMS];
    private final JLabel[] roomStatusLabels = new JLabel[TvQueue.ROOMS];

    private MainFrame mainFrame;
    private List<Patient> patientQueue = new ArrayList<>();
    private String[][] history;
    private DefaultTableModel historyModel;
    private JTable historyTable;
    private final ResponseListener<GetCheckUpQueueUpdateResponse> checkUpQueueUpdateListener = this::handleGetCheckUpQueueUpdateResponse;
    private final ResponseListener<GetCheckUpQueueResponse> checkUpQueueListener = this::handleGetCheckUpQueueResponse;
    private final ResponseListener<GetPatientHistoryResponse> patientHistoryListener = this::handleGetPatientHistoryResponse;
    private final ResponseListener<GetWardResponse> wardResponseListener = this::handleGetWardResponse;
    private final ResponseListener<CallPatientResponse> callPatientResponseListener = this::handleCallPatientResponse;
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
    private JComboBox<String> callRoomComboBox;
    private JButton callPatientButton;
    private JLabel callingStatusLabel;
    private JPanel rightContainer; // Add this field
    private List<Template> allTemplates;
    private JButton openQueueButton;
    private JButton addPatientButton;
    private JButton[] actionButtons;
    private JButton driveButton;
    private JButton clearDriveButton; // removes what was sent for this visit
    private final Set<String> clearingVisits = new HashSet<>();
    private JButton qrButton; // for this visit: share the images on Drive, with a QR code on the result
    
    // Template info labels
    private JLabel imageCountValueLabel;
    private JLabel genderValueLabel;

    private QueueManagementPage queueManagementPage; // The new queue window

    // New UI components for prescription display
    private JPanel prescriptionDisplayPanel;
    private JTree prescriptionTree;
    private DefaultTreeModel prescriptionTreeModel;
    private DefaultMutableTreeNode rootPrescriptionNode;
    private JLabel totalMedCostLabel;
    private JLabel totalSerCostLabel;
    private JLabel overallTotalCostLabel;
    private static final DecimalFormat df = new DecimalFormat("#,##0");

    private List<File> selectedImagesForPrint = new ArrayList<>();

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
    private static final int THUMBNAIL_WIDTH = 100;
    private static final int THUMBNAIL_HEIGHT = 100;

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

        // --- Navigation Bar ---
        NavBar navBar = new NavBar(mainFrame, "Thăm khám");
        add(navBar, BorderLayout.NORTH);

        // --- Central Control Panel (New) ---
        JPanel controlPanel = buildTopControlPanel(mainFrame);

        // --- Status Label ---
        callingStatusLabel = new JLabel(" ", SwingConstants.CENTER);
        callingStatusLabel.setFont(new Font("Arial", Font.BOLD, 13));
        callingStatusLabel.setForeground(new Color(0, 100, 0));
        callingStatusLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            BorderFactory.createEmptyBorder(2, 10, 2, 10)
        ));
        callingStatusLabel.setOpaque(true);
        callingStatusLabel.setBackground(new Color(230, 255, 230));

        // --- Main UI Panels ---
        // These are the main building blocks for the new layout
        RoundedPanel rightTopPanel = new RoundedPanel(20, Color.WHITE, false); // History Panel
        prescriptionDisplayPanel = new JPanel(new BorderLayout(5,5)); // New Prescription Panel
        RoundedPanel rightBottomPanel = new RoundedPanel(20, Color.WHITE, false); // Details/Actions Panel
        JPanel imageGalleryViewPanel = createImageGalleryViewPanel(); // Image Gallery View Panel
        JPanel webcamControlContainer = createWebcamControlPanel(); // Webcam controls are now separate

        // Configure Details/Actions Panel (now on the left)
        rightBottomPanel.setLayout(new BorderLayout());
        rightBottomPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(3, 5, 3, 5), // Reduced top/bottom from 5 to 3
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Chi tiết và Thao tác",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
                )
        ));

        // Configure rightTopPanel for gallery
        rightTopPanel.setLayout(new BorderLayout());
        rightTopPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 10, 3, 10), // Reduced bottom from 5 to 3
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Thư viện Hình ảnh",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
                )
        ));
        
        // Add image gallery to rightTopPanel
        JPanel imageDisplayPanel = createImageDisplayPanel();
        rightTopPanel.add(imageDisplayPanel, BorderLayout.CENTER);

        // Configure Prescription Display Panel (prescriptionDisplayPanel)
        prescriptionDisplayPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(3, 10, 3, 10), // Reduced top/bottom from 5 to 3
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                "Đơn thuốc và Dịch vụ (tham khảo)",
                TitledBorder.LEADING, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
            )
        ));
        rootPrescriptionNode = new DefaultMutableTreeNode("Đơn hiện tại");
        prescriptionTreeModel = new DefaultTreeModel(rootPrescriptionNode);
        prescriptionTree = new JTree(prescriptionTreeModel);
        prescriptionTree.setFont(new Font("Arial", Font.PLAIN, 13));
        prescriptionTree.setRowHeight(20);
        JScrollPane treeScrollPane = new JScrollPane(prescriptionTree);
        prescriptionDisplayPanel.add(treeScrollPane, BorderLayout.CENTER);

        JPanel totalCostPanel = new JPanel(new GridLayout(0,1, 5,5));
        totalCostPanel.setBorder(BorderFactory.createEmptyBorder(5,5,5,5));
        totalMedCostLabel = new JLabel("Tổng tiền thuốc: 0 VNĐ");
        totalMedCostLabel.setFont(new Font("Arial", Font.BOLD, 13));
        totalSerCostLabel = new JLabel("Tổng tiền dịch vụ: 0 VNĐ");
        totalSerCostLabel.setFont(new Font("Arial", Font.BOLD, 13));
        overallTotalCostLabel = new JLabel("TỔNG CỘNG: 0 VNĐ");
        overallTotalCostLabel.setFont(new Font("Arial", Font.BOLD, 14));
        overallTotalCostLabel.setForeground(Color.RED);
        totalCostPanel.add(totalMedCostLabel);
        totalCostPanel.add(totalSerCostLabel);
        totalCostPanel.add(new JSeparator());
        totalCostPanel.add(overallTotalCostLabel);
        prescriptionDisplayPanel.add(totalCostPanel, BorderLayout.SOUTH);
        updatePrescriptionTree(); // Initialize tree display


        // Configure the Details/Actions Panel (rightBottomPanel)
        rightBottomPanel.setLayout(new BorderLayout());
        rightBottomPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 5, 5, 5), 
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Chi tiết và Thao tác",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
                )
        ));

        // Main input panel with BorderLayout
        JPanel inputPanel = new JPanel(new BorderLayout(10, 5)); // Reduced vertical gap from 10 to 5
        inputPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10)); // Reduced top/bottom from 10 to 5

        // Patient Info Section (Top)
        JPanel patientInfoInnerPanel = new JPanel(new GridBagLayout());
        patientInfoInnerPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Thông tin bệnh nhân",
                TitledBorder.LEADING, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 16), new Color(50, 50, 50)
        ));

        // Set up a larger, more readable font for labels and fields
        Font labelFont = new Font("Arial", Font.BOLD, 18); // Increased from 14 to 18
        Font fieldFont = new Font("Arial", Font.BOLD, 16); // Increased from 14 to 16

        GridBagConstraints gbcPatient = new GridBagConstraints();
        gbcPatient.insets = new Insets(5, 8, 5, 8); // Reduced vertical insets from 8 to 5
        gbcPatient.fill = GridBagConstraints.HORIZONTAL;
        gbcPatient.anchor = GridBagConstraints.WEST;

        // Row 0: CCCD/DDCN
        gbcPatient.gridx = 0; gbcPatient.gridy = 0; gbcPatient.weightx = 0.1;
        JLabel cccdLabel = new JLabel("CCCD/DDCN", SwingConstants.RIGHT);
        cccdLabel.setFont(labelFont);
        patientInfoInnerPanel.add(cccdLabel, gbcPatient);

        gbcPatient.gridx = 1; gbcPatient.weightx = 0.4; gbcPatient.gridwidth = 2; // <-- MODIFIED from 3 to 2
        customerCccdDdcnField = new JTextField(15);
        customerCccdDdcnField.setFont(fieldFont);
        addSelectAllOnFocus(customerCccdDdcnField);
        patientInfoInnerPanel.add(customerCccdDdcnField, gbcPatient);
        gbcPatient.gridwidth = 1; // Reset gridwidth

        // --- START: ADD THE NEW DRIVE BUTTON HERE ---
        gbcPatient.gridx = 3; gbcPatient.weightx = 0.2; // Add to the right
        driveButton = new JButton("Drive Bệnh nhân");
        driveButton.setFont(new Font("Arial", Font.BOLD, 14));
        driveButton.setBackground(new Color(26, 115, 232)); // Google Blue color
        driveButton.setForeground(Color.WHITE);
        driveButton.setFocusPainted(false);
        driveButton.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));

        // Load and set the icon
        try {
            driveButton.setIcon(Assets.icon("google-drive.png", 20));
        } catch (Exception e) {
            log.error("Failed to load Google Drive icon", e);
        }

        // Add action listener to open the URL
        driveButton.addActionListener(e -> {
            Patient currentPatient = getCurrentSelectedPatient();
            if (currentPatient != null && currentPatient.getDriveUrl() != null && !currentPatient.getDriveUrl().isEmpty()) {
                try {
                    Desktop.getDesktop().browse(new java.net.URI(currentPatient.getDriveUrl()));
                } catch (Exception ex) {
                    log.error("Could not open patient drive URL: {}", currentPatient.getDriveUrl(), ex);
                    JOptionPane.showMessageDialog(this, "Không thể mở liên kết Drive:\n" + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Bệnh nhân này không có liên kết Google Drive.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        patientInfoInnerPanel.add(driveButton, gbcPatient);
        // --- END: NEW DRIVE BUTTON CODE ---

        // Row 1: Name
        gbcPatient.gridx = 0; gbcPatient.gridy = 1; gbcPatient.weightx = 0.1;
        JLabel hoLabel = new JLabel("Họ", SwingConstants.RIGHT);
        hoLabel.setFont(labelFont);
        patientInfoInnerPanel.add(hoLabel, gbcPatient);

        gbcPatient.gridx = 1; gbcPatient.weightx = 0.4;
        customerLastNameField = new JTextField(20);
        customerLastNameField.setFont(fieldFont);
        addSelectAllOnFocus(customerLastNameField);
        patientInfoInnerPanel.add(customerLastNameField, gbcPatient);

        gbcPatient.gridx = 2; gbcPatient.weightx = 0.1;
        JLabel tenLabel = new JLabel("Tên", SwingConstants.RIGHT);
        tenLabel.setFont(labelFont);
        patientInfoInnerPanel.add(tenLabel, gbcPatient);

        gbcPatient.gridx = 3; gbcPatient.weightx = 0.4;
        customerFirstNameField = new JTextField(15);
        customerFirstNameField.setFont(fieldFont);
        addSelectAllOnFocus(customerFirstNameField);
        patientInfoInnerPanel.add(customerFirstNameField, gbcPatient);

        // Row 2: ID and Phone
        gbcPatient.gridx = 0; gbcPatient.gridy = 2; gbcPatient.weightx = 0.1;
        JLabel idLabel = new JLabel("Mã Khám", SwingConstants.RIGHT);
        idLabel.setFont(labelFont);
        patientInfoInnerPanel.add(idLabel, gbcPatient);

        gbcPatient.gridx = 1; gbcPatient.weightx = 0.4;
        checkupIdField = new JTextField(8);
        checkupIdField.setFont(fieldFont);
        checkupIdField.setEditable(false);
        queueNumberField = new JTextField(4); // to compare with the number called into the room
        queueNumberField.setFont(fieldFont);
        queueNumberField.setEditable(false);
        queueNumberField.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel queueNumberLabel = new JLabel("STT");
        queueNumberLabel.setFont(labelFont);
        JPanel queueNumberPanel = new JPanel(new BorderLayout(8, 0));
        queueNumberPanel.setOpaque(false);
        queueNumberPanel.add(queueNumberLabel, BorderLayout.WEST);
        queueNumberPanel.add(queueNumberField, BorderLayout.CENTER);
        JPanel visitPanel = new JPanel(new BorderLayout(12, 0));
        visitPanel.setOpaque(false);
        visitPanel.add(checkupIdField, BorderLayout.CENTER);
        visitPanel.add(queueNumberPanel, BorderLayout.EAST);
        patientInfoInnerPanel.add(visitPanel, gbcPatient);

        customerIdField = new JTextField(15);
        customerIdField.setFont(fieldFont);
        customerIdField.setEditable(false);
        

        // Initialize checkupIdField
        

        gbcPatient.gridx = 2; gbcPatient.weightx = 0.1;
        JLabel phoneLabel = new JLabel("SĐT", SwingConstants.RIGHT);
        phoneLabel.setFont(labelFont);
        patientInfoInnerPanel.add(phoneLabel, gbcPatient);

        gbcPatient.gridx = 3; gbcPatient.weightx = 0.4;
        customerPhoneField = new JTextField(15);
        customerPhoneField.setFont(fieldFont);
        addSelectAllOnFocus(customerPhoneField);
        patientInfoInnerPanel.add(customerPhoneField, gbcPatient);

        // Row 3: Gender and DOB
        gbcPatient.gridx = 0; gbcPatient.gridy = 3;
        JLabel genderLabel = new JLabel("Giới tính", SwingConstants.RIGHT);
        genderLabel.setFont(labelFont);
        patientInfoInnerPanel.add(genderLabel, gbcPatient);

        gbcPatient.gridx = 1;
        String[] genderOptions = {"Nam", "Nữ"};
        genderComboBox = new JComboBox<>(genderOptions);
        genderComboBox.setFont(fieldFont);
        patientInfoInnerPanel.add(genderComboBox, gbcPatient);

        gbcPatient.gridx = 2;
        JLabel dobLabel = new JLabel("Ngày sinh", SwingConstants.RIGHT);
        dobLabel.setFont(labelFont);
        patientInfoInnerPanel.add(dobLabel, gbcPatient);

        gbcPatient.gridx = 3;
        UtilDateModel dobModel = new UtilDateModel();
        Properties dobProperties = new Properties();
        dobProperties.put("text.month", "Tháng");
        dobProperties.put("text.year", "Năm");
        // Remove "text.today" since these dates shouldn't default to today
        JDatePanelImpl dobPanel = new JDatePanelImpl(dobModel, dobProperties);
        dobPicker = new JDatePickerImpl(dobPanel, new DateLabelFormatter());
        dobPicker.getJFormattedTextField().setFont(fieldFont);
        dobPicker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(dobPicker);
        patientInfoInnerPanel.add(dobPicker, gbcPatient);

        // Row 4: Weight and Height
        gbcPatient.gridx = 0; gbcPatient.gridy = 4;
        JLabel weightLabel = new JLabel("Cân nặng (kg)", SwingConstants.RIGHT);
        weightLabel.setFont(labelFont);
        patientInfoInnerPanel.add(weightLabel, gbcPatient);

        gbcPatient.gridx = 1;
        SpinnerModel weightModel = new SpinnerNumberModel(60, 0, 300, 0.5);
        customerWeightSpinner = new JSpinner(weightModel);
        customerWeightSpinner.setFont(fieldFont);
        JComponent weightEditor = customerWeightSpinner.getEditor();
        if (weightEditor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) weightEditor).getTextField();
            tf.setFont(fieldFont);
            addSelectAllOnFocus(tf);
        }
        patientInfoInnerPanel.add(customerWeightSpinner, gbcPatient);
        // customerWeightSpinner.setEnabled(false);


        gbcPatient.gridx = 2;
        JLabel heightLabel = new JLabel("Chiều cao (cm)", SwingConstants.RIGHT);
        heightLabel.setFont(labelFont);
        patientInfoInnerPanel.add(heightLabel, gbcPatient);

        gbcPatient.gridx = 3;
        SpinnerModel heightModel = new SpinnerNumberModel(170, 0, 230, 0.5);
        customerHeightSpinner = new JSpinner(heightModel);
        customerHeightSpinner.setFont(fieldFont);
        JComponent heightEditor = customerHeightSpinner.getEditor();
        if (heightEditor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) heightEditor).getTextField();
            tf.setFont(fieldFont);
            addSelectAllOnFocus(tf);
        }
        patientInfoInnerPanel.add(customerHeightSpinner, gbcPatient);
        // temporarily disable height spinner
        customerHeightSpinner.setEnabled(false);

        // Row 5: Heart Rate and Blood Pressure
        gbcPatient.gridy++;
        gbcPatient.gridx = 0;
        JLabel heartRateLabel = new JLabel("Nhịp tim (l/p)", SwingConstants.RIGHT);
        heartRateLabel.setFont(labelFont);
        patientInfoInnerPanel.add(heartRateLabel, gbcPatient);

        gbcPatient.gridx = 1;
        SpinnerModel heartRateModel = new SpinnerNumberModel(80, 0, 250, 1);
        patientHeartRateSpinner = new JSpinner(heartRateModel);
        patientHeartRateSpinner.setFont(fieldFont);
        JComponent heartRateEditor = patientHeartRateSpinner.getEditor();
        if (heartRateEditor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) heartRateEditor).getTextField();
            tf.setFont(fieldFont);
            addSelectAllOnFocus(tf);
        }
        patientInfoInnerPanel.add(patientHeartRateSpinner, gbcPatient);

        gbcPatient.gridx = 2;
        JLabel bloodPressureLabel = new JLabel("Huyết áp (mmHg)", SwingConstants.RIGHT);
        bloodPressureLabel.setFont(labelFont);
        patientInfoInnerPanel.add(bloodPressureLabel, gbcPatient);

        gbcPatient.gridx = 3;
        JPanel bloodPressurePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bloodPressurePanel.setOpaque(false);

        SpinnerModel systolicModel = new SpinnerNumberModel(120, 0, 300, 1);
        bloodPressureSystolicSpinner = new JSpinner(systolicModel);
        bloodPressureSystolicSpinner.setFont(fieldFont);
        JComponent systolicEditor = bloodPressureSystolicSpinner.getEditor();
        if (systolicEditor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) systolicEditor).getTextField();
            tf.setFont(fieldFont);
            addSelectAllOnFocus(tf);
        }

        SpinnerModel diastolicModel = new SpinnerNumberModel(80, 0, 200, 1);
        bloodPressureDiastolicSpinner = new JSpinner(diastolicModel);
        bloodPressureDiastolicSpinner.setFont(fieldFont);
        JComponent diastolicEditor = bloodPressureDiastolicSpinner.getEditor();
        if (diastolicEditor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) diastolicEditor).getTextField();
            tf.setFont(fieldFont);
            addSelectAllOnFocus(tf);
        }

        JLabel slashLabel = new JLabel(" / ");
        slashLabel.setFont(fieldFont);

        bloodPressurePanel.add(bloodPressureSystolicSpinner);
        bloodPressurePanel.add(slashLabel);
        bloodPressurePanel.add(bloodPressureDiastolicSpinner);
        patientInfoInnerPanel.add(bloodPressurePanel, gbcPatient);

        // Row 6: Address (full width)
        gbcPatient.gridx = 0; gbcPatient.gridy = 6;
        JLabel addressLabel = new JLabel("Địa chỉ", SwingConstants.RIGHT);
        addressLabel.setFont(labelFont);
        patientInfoInnerPanel.add(addressLabel, gbcPatient);

        gbcPatient.gridx = 1; gbcPatient.gridwidth = 3;
        customerAddressField = new JTextField(40);
        customerAddressField.setFont(fieldFont);
        addSelectAllOnFocus(customerAddressField);
        patientInfoInnerPanel.add(customerAddressField, gbcPatient);

        // Row 7: Location dropdowns
        gbcPatient.gridx = 0; gbcPatient.gridy = 7;
        gbcPatient.gridwidth = 1; // Reset gridwidth
        JLabel provinceLabel = new JLabel("Tỉnh/Thành phố", SwingConstants.RIGHT);
        provinceLabel.setFont(labelFont);
        patientInfoInnerPanel.add(provinceLabel, gbcPatient);

        gbcPatient.gridwidth = 1; // Reset gridwidth
        gbcPatient.gridx = 1; gbcPatient.gridy = 7;
        provinceComboBox = new JComboBox<>(LocalStorage.provinces);
        provinceComboBox.setFont(fieldFont);
        patientInfoInnerPanel.add(provinceComboBox, gbcPatient);
        
        // Add Xã/Phường label before wardComboBox
        gbcPatient.gridx = 2; gbcPatient.gridy = 7;
        JLabel wardLabel = new JLabel("Xã/Phường", SwingConstants.RIGHT);
        wardLabel.setFont(labelFont);
        patientInfoInnerPanel.add(wardLabel, gbcPatient);

        gbcPatient.gridx = 3;
        wardModel = new DefaultComboBoxModel<>(new String[]{"Xã/Phường"});
        wardComboBox = new JComboBox<>(wardModel);
        wardComboBox.setFont(fieldFont);
        wardComboBox.setEnabled(false);
        patientInfoInnerPanel.add(wardComboBox, gbcPatient);

        // Add Room Selection Panel
        JPanel roomControlPanel = buildRoomControlPanel(labelFont, fieldFont);

        // --- Add the completed panel to your main layout ---
        // This part remains the same
        gbcPatient.gridx = 0; gbcPatient.gridy = 8; gbcPatient.gridwidth = 4; // Adjust gridwidth if needed
        patientInfoInnerPanel.add(roomControlPanel, gbcPatient);

        // Add back the event listeners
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



        // Checkup Info Section
        JPanel checkupInfoPanel = new JPanel(new BorderLayout(10, 5)); // Reduced vertical gap from 10 to 5
        checkupInfoPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Thông tin khám bệnh",
                TitledBorder.LEADING, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14), new Color(50, 50, 50)
        ));

        // Top Row Panel (Doctor, Status, Type)
        JPanel topRowPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbcTop = new GridBagConstraints();
        gbcTop.insets = new Insets(1, 5, 1, 5); // Reduced vertical insets for density
        gbcTop.fill = GridBagConstraints.HORIZONTAL;

        // Initialize datePicker
        UtilDateModel dateModel = new UtilDateModel();
        Properties p = new Properties();
        p.put("text.month", "Tháng");
        p.put("text.year", "Năm");
        // Remove "text.today" since these dates shouldn't default to today
        JDatePanelImpl datePanel = new JDatePanelImpl(dateModel, p);
        datePicker = new JDatePickerImpl(datePanel, new DateLabelFormatter());
        datePicker.setPreferredSize(new Dimension(120, 30));
        datePicker.getJFormattedTextField().setFont(fieldFont);
        datePicker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(datePicker);

        gbcTop.gridx = 0; gbcTop.gridy = 0;
        JLabel dateLabel = new JLabel("Đơn Ngày:");
        dateLabel.setFont(labelFont);
        topRowPanel.add(dateLabel, gbcTop);

        gbcTop.gridx = 1; gbcTop.weightx = 0.3;
        topRowPanel.add(datePicker, gbcTop);

        gbcTop.gridx = 2; gbcTop.weightx = 0;
        JLabel statusLabel = new JLabel("Trạng thái");
        statusLabel.setFont(labelFont);
        topRowPanel.add(statusLabel, gbcTop);

        gbcTop.gridx = 3; gbcTop.weightx = 0.3;
        statusComboBox = new JComboBox<>(new String[]{"ĐANG KHÁM", "CHỜ KHÁM", "ĐÃ KHÁM"});
        statusComboBox.setFont(fieldFont);
        topRowPanel.add(statusComboBox, gbcTop);

        gbcTop.gridx = 4; gbcTop.weightx = 0;
        JLabel typeLabel = new JLabel("Loại khám");
        typeLabel.setFont(labelFont);
        topRowPanel.add(typeLabel, gbcTop);

        gbcTop.gridx = 5; gbcTop.weightx = 0.3;
        checkupTypeComboBox = new JComboBox<>(new String[]{"PHỤ KHOA", "THAI", "KHÁC"});
        checkupTypeComboBox.setFont(fieldFont);
        topRowPanel.add(checkupTypeComboBox, gbcTop);

        // Doctor Selection Row
        JPanel doctorPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbcDoctor = new GridBagConstraints();
        gbcDoctor.insets = new Insets(1, 5, 1, 5); // Reduced vertical insets for density
        gbcDoctor.fill = GridBagConstraints.HORIZONTAL;

        gbcDoctor.gridx = 0; gbcDoctor.gridy = 0;
        JLabel doctorLabel = new JLabel("Bác sĩ chỉ định");
        doctorLabel.setFont(labelFont);
        doctorPanel.add(doctorLabel, gbcDoctor);

        gbcDoctor.gridx = 1; gbcDoctor.weightx = 0.4;
        doctorComboBox = new JComboBox<>(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        doctorComboBox.setFont(fieldFont);
        doctorPanel.add(doctorComboBox, gbcDoctor);

        gbcDoctor.gridx = 2; gbcDoctor.weightx = 0;
        JLabel ultrasoundDoctorLabel = new JLabel("Bác sĩ siêu âm");
        ultrasoundDoctorLabel.setFont(labelFont);
        doctorPanel.add(ultrasoundDoctorLabel, gbcDoctor);

        gbcDoctor.gridx = 3; gbcDoctor.weightx = 0.4;
        ultrasoundDoctorComboBox = new JComboBox<>(LocalStorage.doctorsName.toArray(new DoctorItem[0]));
        ultrasoundDoctorComboBox.setFont(fieldFont);
        doctorPanel.add(ultrasoundDoctorComboBox, gbcDoctor);

        // Template Selection Row
        JPanel templatePanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbcTemplate = new GridBagConstraints();
        gbcTemplate.insets = new Insets(3, 5, 3, 5); // Reduced vertical insets from 5 to 3
        gbcTemplate.fill = GridBagConstraints.HORIZONTAL;

        gbcTemplate.gridx = 0; gbcTemplate.gridy = 0;
        JLabel templateLabel = new JLabel("Chọn mẫu:");
        templateLabel.setFont(labelFont);
        templatePanel.add(templateLabel, gbcTemplate);

        gbcTemplate.gridx = 1; gbcTemplate.weightx = 1.0;
        templateComboBox = new JComboBox<>(new String[]{
            "Không sử dụng mẫu",
            "Mẫu khám tổng quát",
            "Mẫu khám thai",
            "Mẫu khám nhi",
            "Mẫu khám tim mạch"
        });
        templateComboBox.setFont(fieldFont);
        templateComboBox.addActionListener(e -> handleTemplateSelection());
        templatePanel.add(templateComboBox, gbcTemplate);

        // Add template info labels between template selection and orientation
        gbcTemplate.gridx = 2; gbcTemplate.weightx = 0.0;
        JLabel imageCountInfoLabel = new JLabel("SL ảnh:");
        imageCountInfoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        imageCountInfoLabel.setForeground(new Color(100, 100, 100));
        templatePanel.add(imageCountInfoLabel, gbcTemplate);

        gbcTemplate.gridx = 3;
        imageCountValueLabel = new JLabel("-");
        imageCountValueLabel.setFont(new Font("Arial", Font.BOLD, 12));
        imageCountValueLabel.setForeground(new Color(63, 81, 181));
        templatePanel.add(imageCountValueLabel, gbcTemplate);

        gbcTemplate.gridx = 4;
        JLabel genderInfoLabel = new JLabel("Giới:");
        genderInfoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        genderInfoLabel.setForeground(new Color(100, 100, 100));
        templatePanel.add(genderInfoLabel, gbcTemplate);

        gbcTemplate.gridx = 5;
        genderValueLabel = new JLabel("-");
        genderValueLabel.setFont(new Font("Arial", Font.BOLD, 12));
        genderValueLabel.setForeground(new Color(63, 81, 181));
        templatePanel.add(genderValueLabel, gbcTemplate);

        
        // Add "Thêm mẫu" button next to template combobox
        // Add orientation dropdown
        gbcTemplate.gridx = 6; gbcTemplate.weightx = 0.0;
        JLabel orientationLabel = new JLabel("Hướng in:");
        orientationLabel.setFont(labelFont);
        templatePanel.add(orientationLabel, gbcTemplate);

        gbcTemplate.gridx = 7;
        orientationComboBox = new JComboBox<>(new String[]{"Ngang", "Dọc"});
        orientationComboBox.setFont(fieldFont);
        orientationComboBox.setPreferredSize(new Dimension(80, 25));
        orientationComboBox.addActionListener(e -> {
            printType = (String) orientationComboBox.getSelectedItem();
        });
        templatePanel.add(orientationComboBox, gbcTemplate);

        // Add template button
        gbcTemplate.gridx = 8; gbcTemplate.weightx = 0.0;
        JButton addTemplateButton = new JButton("Thêm mẫu");
        addTemplateButton.setFont(fieldFont);
        addTemplateButton.setBackground(new Color(63, 81, 181));
        addTemplateButton.setForeground(Color.WHITE);
        addTemplateButton.setFocusPainted(false);
        addTemplateButton.setPreferredSize(new Dimension(100, 25));
        addTemplateButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(45, 63, 163)),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)
        ));
        addTemplateButton.addActionListener(e -> {
            log.info("Opening template dialog");
            TemplateDialog templateDialog = new TemplateDialog(mainFrame);
            templateDialog.setVisible(true);
        });
        templatePanel.add(addTemplateButton, gbcTemplate);

        // Main Content Panel with split layout
        JPanel mainContentPanel = new JPanel(new BorderLayout(10, 5)); // Reduced vertical gap from 10 to 5
        mainContentPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 3, 5)); // Reduced top from 10 to 5, bottom from 5 to 3

        // Create left panel for Nội dung (larger)
        JPanel leftPanel = buildNotesEditorPanel();

        // Create right panel for Triệu chứng and Chẩn đoán
        JPanel rightPanel = buildSymptomsPanel(fieldFont);

        // Create split pane for left and right panels
        JSplitPane contentSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        contentSplitPane.setResizeWeight(0.85); // Give maximum weight to the left panel
        contentSplitPane.setDividerSize(3); // Make divider even smaller
        contentSplitPane.setBorder(null);
        contentSplitPane.setOneTouchExpandable(true); // Add one-touch expand/collapse buttons

        // Add to main content panel
        mainContentPanel.add(templatePanel, BorderLayout.NORTH);
        mainContentPanel.add(contentSplitPane, BorderLayout.CENTER);

        // Create a container panel to hold the top rows with vertical layout
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.add(topRowPanel);
        topContainer.add(doctorPanel);

        // Assemble checkup info panel
        checkupInfoPanel.add(topContainer, BorderLayout.NORTH);
        checkupInfoPanel.add(mainContentPanel, BorderLayout.CENTER);

                // Create tabbed pane for patient info and checkup info
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        tabbedPane.setBackground(Color.WHITE);
        tabbedPane.setForeground(new Color(63, 81, 181));
        
        // Add tabs with icons
        ImageIcon patientIcon = Assets.icon("user.png");
        ImageIcon checkupIcon = Assets.icon("health-check.png");
        
        // Scale icons if needed
        if (patientIcon.getIconWidth() > 20) {
            Image scaledImage = patientIcon.getImage().getScaledInstance(20, 20, Image.SCALE_SMOOTH);
            patientIcon = new ImageIcon(scaledImage);
        }
        if (checkupIcon.getIconWidth() > 20) {
            Image scaledImage = checkupIcon.getImage().getScaledInstance(20, 20, Image.SCALE_SMOOTH);
            checkupIcon = new ImageIcon(scaledImage);
        }

        // Create a container for patient info and history
        JPanel patientInfoContainer = new JPanel(new BorderLayout(0, 10));
        patientInfoContainer.add(patientInfoInnerPanel, BorderLayout.CENTER);

        // Add history panel to the bottom of patient info
        JPanel historyPanel = buildHistoryPanel();
        patientInfoContainer.add(historyPanel, BorderLayout.SOUTH);

        // Create scroll panes for each panel
        JScrollPane patientScrollPane = new JScrollPane(patientInfoContainer);
        patientScrollPane.setBorder(BorderFactory.createEmptyBorder());
        patientScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        JScrollPane checkupScrollPane = new JScrollPane(checkupInfoPanel);
        checkupScrollPane.setBorder(BorderFactory.createEmptyBorder());
        checkupScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        // Add tabs with icons
        tabbedPane.addTab("Thông tin bệnh nhân", patientIcon, patientScrollPane);
        tabbedPane.addTab("Thông tin khám bệnh", checkupIcon, checkupScrollPane);

        // Style the tabs
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            tabbedPane.setBackgroundAt(i, new Color(245, 245, 245));
        }

        // Add some padding around the tabbed pane
        JPanel tabbedPaneContainer = new JPanel(new BorderLayout());
        tabbedPaneContainer.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        tabbedPaneContainer.add(tabbedPane, BorderLayout.CENTER);

        // New panel to hold controls at the top of the details panel
        JPanel topActionPanel = new JPanel(new BorderLayout(20, 0)); // Horizontal gap
        topActionPanel.add(controlPanel, BorderLayout.WEST);
        topActionPanel.add(callingStatusLabel, BorderLayout.CENTER);
        
        rightBottomPanel.add(topActionPanel, BorderLayout.NORTH);
        rightBottomPanel.add(tabbedPaneContainer, BorderLayout.CENTER);
        
        // --- Assemble New Layout ---
        UIManager.getDefaults().put("SplitPane.border", BorderFactory.createEmptyBorder());

        // Main Split Pane (Horizontal): Details on left, Right Panel on right
        JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, rightBottomPanel, rightContainer);
        mainSplitPane.setResizeWeight(0.7); // Left side gets 70% of space
        mainSplitPane.setDividerSize(5); // Reduced from 8 to 5
        mainSplitPane.setContinuousLayout(true);
        mainSplitPane.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        // Configure webcam container
        webcamControlContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 10, 3, 5), // Reduced top from 10 to 5, bottom from 5 to 3
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Webcam",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
                )
        ));
        webcamControlContainer.setPreferredSize(new Dimension(0, 280)); // Reduced height from 300 to 280

        // New Right Split Pane (Vertical): Webcam on top, Gallery in middle, Prescription on bottom
        JSplitPane topRightSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, webcamControlContainer, rightTopPanel);
        topRightSplitPane.setResizeWeight(0.4); // Webcam gets 40% of space
        topRightSplitPane.setDividerSize(3); // Reduced from 5 to 3
        
        JSplitPane newRightSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topRightSplitPane, prescriptionDisplayPanel);
        newRightSplitPane.setResizeWeight(0.7); // Top part gets 70% of space
        newRightSplitPane.setDividerSize(3); // Reduced from 5 to 3

        // Create a container for the right side that includes the split pane and action buttons
        rightContainer = new JPanel(new BorderLayout());
        rightContainer.add(newRightSplitPane, BorderLayout.CENTER);

        // Create a more modern action panel
        JPanel iconPanel = new JPanel(new GridBagLayout()); // 2x3 grid, and the Drive buttons below
        iconPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5)); // with the insets: 5 px outside, 10 px between
        iconPanel.setBackground(Color.WHITE);

        // Define button properties
        Object[][] buttonData = {
            {"medicine", "Thêm thuốc", new Color(0, 150, 136)},
            {"service", "Thêm DV", new Color(255, 152, 0)},
            {"printer", "<html><center>In toa thuốc<br><font color='red'>(F7)</font></center></html>", new Color(156, 39, 176)},
            {"save", "<html><center>Lưu<br><font color='red'>(F8)</font></center></html>", new Color(63, 81, 181)},
            {"loupe", "<html><center>Lưu & Xem KQ<br><font color='red'>(F9)</font></center></html>", new Color(0, 172, 193)},
            {"ultrasound", "<html><center>Lưu & In KQ<br><font color='red'>(F10)</font></center></html>", new Color(21, 101, 192)}
        };

        // Create array to store action buttons for later access
        actionButtons = new JButton[buttonData.length];

        for (int i = 0; i < buttonData.length; i++) {
            String name = (String) buttonData[i][0];
            String text = (String) buttonData[i][1];
            Color color = (Color) buttonData[i][2];

            JButton button = createActionButton(name, text, color);
            button.setEnabled(false); // Disabled by default
            button.addActionListener(e -> handleActionPanelClick(name));
            actionButtons[i] = button;
        }

        int buttonWidth = Arrays.stream(actionButtons).mapToInt(button -> button.getPreferredSize().width).max().orElse(0);
        int buttonHeight = Arrays.stream(actionButtons).mapToInt(button -> button.getPreferredSize().height).max().orElse(0);
        GridBagConstraints cell = new GridBagConstraints();
        cell.fill = GridBagConstraints.BOTH;
        cell.insets = new Insets(5, 5, 5, 5);
        cell.weightx = 1;
        for (int i = 0; i < actionButtons.length; i++) {
            cell.gridx = i % 3;
            cell.gridy = i / 3;
            actionButtons[i].setPreferredSize(new Dimension(buttonWidth, buttonHeight)); // columns of equal width
            iconPanel.add(actionButtons[i], cell);
        }

        qrButton = new JButton();
        qrButton.setFont(new Font("Arial", Font.BOLD, 12));
        qrButton.setForeground(Color.WHITE);
        qrButton.setFocusPainted(false);
        qrButton.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        qrButton.setToolTipText("BẬT: phiếu KQ có mã QR, và khi in, phiếu cùng ảnh đã chọn được gửi lên Google Drive, thay cho lần in trước. TẮT: không có mã QR, không gửi gì.");
        qrButton.addActionListener(e -> {
            LocalStorage.ultrasoundQrChoices.put(selectedCheckupId, !isQrWanted());
            updateQrButton();
        });
        clearDriveButton = new JButton();
        clearDriveButton.setFont(new Font("Arial", Font.BOLD, 12));
        clearDriveButton.setForeground(Color.WHITE);
        clearDriveButton.setBackground(new Color(198, 40, 40));
        clearDriveButton.setFocusPainted(false);
        clearDriveButton.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        clearDriveButton.setToolTipText("Xóa phiếu và ảnh của lượt khám này trên Google Drive. Ảnh trong phần mềm vẫn còn.");
        clearDriveButton.addActionListener(e -> clearDrive());
        updateQrButton();
        JButton prenatalFormButton = new JButton("Phiếu khám thai");
        prenatalFormButton.setFont(new Font("Arial", Font.BOLD, 12));
        prenatalFormButton.setForeground(Color.WHITE);
        prenatalFormButton.setBackground(new Color(84, 110, 122));
        prenatalFormButton.setFocusPainted(false);
        prenatalFormButton.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        prenatalFormButton.addActionListener(e -> openPrenatalForm());

        JPanel extraPanel = new JPanel(new GridLayout(1, 3, 6, 0));
        extraPanel.setOpaque(false);
        extraPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true), "Tiện ích",
                        TitledBorder.LEADING, TitledBorder.TOP, new Font("Arial", Font.BOLD, 13), new Color(63, 81, 181)),
                BorderFactory.createEmptyBorder(0, 2, 2, 2)));
        extraPanel.add(clearDriveButton);
        extraPanel.add(qrButton);
        extraPanel.add(prenatalFormButton);
        cell.gridx = 0;
        cell.gridy = 2;
        cell.gridwidth = 3;
        cell.insets = new Insets(0, 2, 3, 2);
        iconPanel.add(extraPanel, cell);

        rightContainer.add(iconPanel, BorderLayout.SOUTH);

        // Main Split Pane (Horizontal)
        mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, rightBottomPanel, rightContainer);
        mainSplitPane.setResizeWeight(0.7); // Left side gets 70% of space
        mainSplitPane.setDividerSize(5); // Reduced from 8 to 5
        mainSplitPane.setContinuousLayout(true);
        mainSplitPane.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        // --- Add components to the main panel ---
        JPanel centerContentPanel = new JPanel(new BorderLayout(0, 3)); // Reduced vertical gap from 5 to 3
        centerContentPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 5, 10)); // Reduced bottom from 10 to 5

        centerContentPanel.add(mainSplitPane, BorderLayout.CENTER);

        add(centerContentPanel, BorderLayout.CENTER);

        setupShortcuts();
        
    }

    /** Builds the "Điều khiển phòng khám" panel with room selection, call/free buttons and status panels. */
    private JPanel buildRoomControlPanel(Font labelFont, Font fieldFont) {
        JPanel roomControlPanel = new JPanel(new GridBagLayout());
        roomControlPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Điều khiển phòng khám",
                TitledBorder.LEADING, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14),
                new Color(50, 50, 50)
        ));

        GridBagConstraints gbcRoom = new GridBagConstraints();
        gbcRoom.insets = new Insets(5, 8, 5, 8);

        // --- Left Side: Controls ---

        // Room Selection Label
        gbcRoom.fill = GridBagConstraints.HORIZONTAL;
        gbcRoom.gridx = 0; gbcRoom.gridy = 0;
        JLabel roomLabel = new JLabel("Phòng khám:", SwingConstants.RIGHT);
        roomLabel.setFont(labelFont);
        roomControlPanel.add(roomLabel, gbcRoom);

        // Room Selection ComboBox
        gbcRoom.gridx = 1;
        callRoomComboBox = new JComboBox<>();
        for (int room = 1; room <= TvQueue.ROOMS; room++) {
            callRoomComboBox.addItem("Phòng " + room);
        }
        callRoomComboBox.setFont(fieldFont);
        callRoomComboBox.setSelectedIndex(TvQueue.ownRoom() - 1);
        callRoomComboBox.addActionListener(e -> TvQueue.setOwnRoom(callRoomComboBox.getSelectedIndex() + 1));
        roomControlPanel.add(callRoomComboBox, gbcRoom);

        // Call Patient Button
        gbcRoom.gridx = 2;
        callPatientButton = new JButton("Gọi bệnh nhân");
        callPatientButton.setFont(fieldFont);
        callPatientButton.setBackground(new Color(33, 150, 243));
        callPatientButton.setForeground(Color.WHITE);
        callPatientButton.setFocusPainted(false);
        callPatientButton.addActionListener(e -> handleCallPatient()); // Ensure this method updates the panels
        roomControlPanel.add(callPatientButton, gbcRoom);

        // Free Room Button (spans the width of the controls)
        gbcRoom.gridx = 0; gbcRoom.gridy = 1; gbcRoom.gridwidth = 3;
        JButton freeRoomButton = new JButton("Đánh dấu phòng trống");
        freeRoomButton.setFont(fieldFont);
        freeRoomButton.setBackground(new Color(46, 204, 113));
        freeRoomButton.setForeground(Color.WHITE);
        freeRoomButton.setFocusPainted(false);
        freeRoomButton.addActionListener(e -> handleFreeRoom()); // Ensure this method updates the panels
        roomControlPanel.add(freeRoomButton, gbcRoom);


        // --- Right Side: Status Panels ---

        // Reset constraints for status panels
        gbcRoom.gridwidth = 1;
        gbcRoom.gridheight = 2; // Make panels span 2 rows vertically
        gbcRoom.fill = GridBagConstraints.BOTH; // Fill available space

        for (int i = 0; i < TvQueue.ROOMS; i++) {
            gbcRoom.gridx = 3 + i; gbcRoom.gridy = 0;
            roomStatusPanels[i] = new JPanel(new BorderLayout());
            roomStatusPanels[i].setPreferredSize(new Dimension(90, 0)); // Set width, height is controlled by layout
            roomStatusLabels[i] = new JLabel("", SwingConstants.CENTER);
            roomStatusLabels[i].putClientProperty("baseText", "PHÒNG " + (i + 1)); // Store base text for reuse
            roomStatusPanels[i].add(roomStatusLabels[i], BorderLayout.CENTER);
            roomControlPanel.add(roomStatusPanels[i], gbcRoom);
        }
        showRoomStatus();
        return roomControlPanel;
    }

    /** Builds the top control bar (queue list / add patient buttons). */
    private JPanel buildTopControlPanel(MainFrame mainFrame) {
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5)); // Reduced vertical gap from 10 to 5
        controlPanel.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5)); // Reduced top/bottom from 5 to 3
        controlPanel.setBackground(Color.WHITE);

        openQueueButton = new JButton("<html>Danh sách chờ <font color='red'><b>(F1)</b></font></html>");
        openQueueButton.setBackground(new Color(255, 152, 0)); // Amber
        openQueueButton.setForeground(Color.WHITE);
        openQueueButton.setFocusPainted(false);
        openQueueButton.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15)); // Reduced vertical padding from 10 to 8
        openQueueButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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

        addPatientButton = new JButton("<html>THÊM BN <font color='red'><b>(F2)</b></font></html>");
        addPatientButton.setBackground(new Color(63, 81, 181));
        addPatientButton.setForeground(Color.WHITE);
        addPatientButton.setFocusPainted(false);
        addPatientButton.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20)); // Reduced vertical padding from 10 to 8
        addPatientButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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

        controlPanel.add(openQueueButton);
        controlPanel.add(addPatientButton);
        return controlPanel;
    }

    /** Registers all server response listeners used by this page. */
    private void registerResponseListeners() {
        ClientHandler.addResponseListener(GetCheckUpQueueResponse.class, checkUpQueueListener);
        ClientHandler.addResponseListener(GetCheckUpQueueUpdateResponse.class, checkUpQueueUpdateListener);
        ClientHandler.addResponseListener(GetPatientHistoryResponse.class, patientHistoryListener);
        ClientHandler.addResponseListener(GetOrderInfoByCheckupRes.class, orderInfoByCheckupListener);
        ClientHandler.addResponseListener(GetWardResponse.class, wardResponseListener);
        ClientHandler.addResponseListener(CallPatientResponse.class, callPatientResponseListener);
        ClientHandler.addResponseListener(GetAllTemplatesRes.class, getAllTemplatesListener);
        ClientHandler.addResponseListener(UploadCheckupImageResponse.class, uploadImageResponseListener);
        ClientHandler.addResponseListener(UploadCheckupPdfResponse.class, uploadPdfResponseListener);
        ClientHandler.addResponseListener(SyncCheckupImagesResponse.class, syncImagesResponseListener);
        ClientHandler.addResponseListener(DeleteCheckupImageResponse.class, deleteImageResponseListener);
        ClientHandler.addResponseListener(SaveCheckupRes.class, saveCheckupResponseListener);
    }

    /** Builds the RTF notes editor ("Nội dung") panel including its formatting toolbar. */
    private JPanel buildNotesEditorPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        leftPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            "Nội dung (chú thích)",
            TitledBorder.LEADING, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 18), // Increased font size for title
            new Color(63, 81, 181) // Match the blue theme
        ));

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
        
        // Set preferred size for notes field
        notesField.setPreferredSize(new Dimension(0, 400)); // Make it tall

        // Undo/redo + copy/cut/paste key bindings
        notesUndoManager = new UndoManager();
        notesField.getDocument().addUndoableEditListener(notesUndoManager);
        setupNotesEditorKeyBindings();


        // Enhanced Toolbar for notes with more formatting options
        JToolBar notesToolbar = new JToolBar(JToolBar.HORIZONTAL);
        notesToolbar.setFloatable(false);
        notesToolbar.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        notesToolbar.setBackground(new Color(245, 245, 245));
        // Style buttons with better visual appearance
        JButton boldButton = new JButton(new StyledEditorKit.BoldAction());
        boldButton.setText("B");
        boldButton.setFont(new Font("Arial", Font.BOLD, 14));
        boldButton.setFocusPainted(false);
        boldButton.setToolTipText("In đậm (Ctrl+B)");
        
        JButton italicButton = new JButton(new StyledEditorKit.ItalicAction());
        italicButton.setText("I");
        italicButton.setFont(new Font("Arial", Font.ITALIC, 14));
        italicButton.setFocusPainted(false);
        italicButton.setToolTipText("In nghiêng (Ctrl+I)");
        
        JButton underlineButton = new JButton(new StyledEditorKit.UnderlineAction());
        underlineButton.setText("U");
        underlineButton.setFont(new Font("Arial", Font.PLAIN, 14));
        underlineButton.setFocusPainted(false);
        underlineButton.setToolTipText("Gạch chân (Ctrl+U)");

        // Font family selector
        String[] fontFamilies = {"Arial", "Arial", "Verdana", "Courier New", "Tahoma", "Calibri"};
        JComboBox<String> fontFamilyComboBox = new JComboBox<>(fontFamilies);
        fontFamilyComboBox.setSelectedItem("Arial"); // Match default font of notesField
        fontFamilyComboBox.setFont(new Font("Arial", Font.PLAIN, 14));
        fontFamilyComboBox.setToolTipText("Phông chữ");
        fontFamilyComboBox.setPreferredSize(new Dimension(140, 25));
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
        sizeSpinner.setFont(new Font("Arial", Font.PLAIN, 14));
        sizeSpinner.setToolTipText("Cỡ chữ (Cỡ chữ JasperReport = giá trị / 2)");
        sizeSpinner.setPreferredSize(new Dimension(60, 25));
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
        JButton colorButton = new JButton("Màu");
        colorButton.setFont(new Font("Arial", Font.PLAIN, 14));
        colorButton.setFocusPainted(false);
        colorButton.setToolTipText("Chọn màu chữ");
        colorButton.addActionListener(e -> {
            Color newColor = JColorChooser.showDialog(CheckUpPage.this, "Chọn màu chữ", notesField.getForeground());
            if (newColor != null) {
                MutableAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setForeground(attr, newColor);
                notesField.setCharacterAttributes(attr, false);
            }
        });

        // Add buttons to toolbar with separators and styling
        notesToolbar.add(Box.createHorizontalStrut(5));
        notesToolbar.add(fontFamilyComboBox);
        notesToolbar.addSeparator(new Dimension(5, 0));
        notesToolbar.add(sizeSpinner);
        notesToolbar.addSeparator(new Dimension(10, 0));
        notesToolbar.add(boldButton);
        notesToolbar.addSeparator(new Dimension(5, 0));
        notesToolbar.add(italicButton);
        notesToolbar.addSeparator(new Dimension(5, 0));
        notesToolbar.add(underlineButton);
        notesToolbar.addSeparator(new Dimension(10, 0));
        notesToolbar.add(colorButton);
        notesToolbar.add(Box.createHorizontalStrut(5));

        // Style the toolbar buttons
        for (Component c : notesToolbar.getComponents()) {
            if (c instanceof JButton) {
                JButton b = (JButton) c;
                b.setBackground(new Color(250, 250, 250));
                b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(200, 200, 200)),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)
                ));
            }
        }

        leftPanel.add(notesToolbar, BorderLayout.NORTH);
        JScrollPane notesScrollPane = new JScrollPane(notesField);
        notesScrollPane.setPreferredSize(new Dimension(0, 400)); // Set scroll pane size too
        leftPanel.add(notesScrollPane, BorderLayout.CENTER);
        return leftPanel;
    }

    /** Builds the right-hand panel containing Đề nghị / Chẩn đoán / Kết luận and the re-checkup picker. */
    private JPanel buildSymptomsPanel(Font fieldFont) {
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setPreferredSize(new Dimension(250, 0)); // Set a smaller fixed width for right panel
        rightPanel.setMinimumSize(new Dimension(200, 0)); // Set minimum size to prevent it from shrinking too much
        rightPanel.setMaximumSize(new Dimension(280, Integer.MAX_VALUE)); // Set maximum width to limit expansion

        // Suggestion Panel - more compact
        JPanel suggestionPanel = new JPanel(new BorderLayout(3, 3)); // Reduced spacing
        suggestionPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            "Đề nghị",
            TitledBorder.LEADING, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 16), 
            new Color(50, 50, 50)
        ));
        suggestionField = new JTextArea(2, 10); // Further reduced to 2 rows
        suggestionField.setFont(fieldFont);
        suggestionField.setLineWrap(true);
        suggestionField.setWrapStyleWord(true);
        setupTextAreaEditorKeyBindings(suggestionField);
        // addSelectAllOnFocus(suggestionField);
        JScrollPane suggestionScrollPane = new JScrollPane(suggestionField);
        suggestionScrollPane.setPreferredSize(new Dimension(0, 50)); // Reduced height
        suggestionPanel.add(suggestionScrollPane, BorderLayout.CENTER);
        suggestionPanel.setMinimumSize(new Dimension(200, 90)); // Reduced height
        suggestionPanel.setPreferredSize(new Dimension(280, 90)); // Reduced height

        // Add Re-checkup date picker - even more compact layout
        JPanel recheckupPanel = new JPanel();
        recheckupPanel.setLayout(new BoxLayout(recheckupPanel, BoxLayout.X_AXIS)); // More compact layout
        recheckupPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0)); // No border
        recheckupPanel.setBackground(Color.WHITE);
        JLabel recheckupLabel = new JLabel("Tái khám:");
        recheckupLabel.setFont(new Font("Arial", Font.BOLD, 12)); // Even smaller font
        recheckupPanel.add(recheckupLabel);
        recheckupPanel.add(Box.createHorizontalStrut(2)); // Minimal spacing
        
        // Add checkbox for re-checkup needed - ultra compact
        needRecheckupCheckbox = new JCheckBox();
        needRecheckupCheckbox.setFont(new Font("Arial", Font.PLAIN, 11)); // Even smaller font
        needRecheckupCheckbox.setBackground(Color.WHITE);
        needRecheckupCheckbox.setSelected(false);
        needRecheckupCheckbox.setMargin(new Insets(0, 0, 0, 0)); // Remove margin
        needRecheckupCheckbox.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0)); // No border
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
        recheckupPanel.add(needRecheckupCheckbox);
        
        UtilDateModel recheckupModel = new UtilDateModel();
        Properties recheckupProps = new Properties();
        recheckupProps.put("text.month", "Tháng");
        recheckupProps.put("text.year", "Năm");
        // Remove "text.today" since these dates shouldn't default to today
        JDatePanelImpl recheckupDatePanel = new JDatePanelImpl(recheckupModel, recheckupProps);
        recheckupDatePicker = new JDatePickerImpl(recheckupDatePanel, new DateLabelFormatter());
        // Find and store the button component
        for (Component comp : recheckupDatePicker.getComponents()) {
            if (comp instanceof JButton) {
                recheckupDatePickerButton = (JButton) comp;
                break;
            }
        }
        recheckupDatePicker.getJFormattedTextField().setFont(new Font("Arial", Font.PLAIN, 12)); // Smaller font
        recheckupDatePicker.getJFormattedTextField().setToolTipText("Nhập ngày theo định dạng dd/mm/yyyy");
        setupDateFieldForDirectInput(recheckupDatePicker);
        recheckupDatePicker.setPreferredSize(new Dimension(120, 25)); // Even smaller dimensions
        recheckupDatePicker.setEnabled(false); // Initially disabled until checkbox is checked
        recheckupDatePicker.getJFormattedTextField().setEditable(false);
        if (recheckupDatePickerButton != null) {
            recheckupDatePickerButton.setEnabled(false);
        }
        recheckupPanel.add(recheckupDatePicker);
        
        // Adjust the layout to make room for the new checkbox
        suggestionPanel.setPreferredSize(new Dimension(280, 200)); // Increased width from 250 to 280
        rightPanel.setPreferredSize(new Dimension(280, 0)); // Increased width from 250 to 280
        rightPanel.setMinimumSize(new Dimension(230, 0)); // Increased minimum width from 200 to 230
        
        suggestionPanel.add(recheckupPanel, BorderLayout.SOUTH);

        suggestionPanel.setMinimumSize(new Dimension(200, 200));
        suggestionPanel.setPreferredSize(new Dimension(250, 200));

        // Diagnosis Panel - more compact
        JPanel diagnosisPanel = new JPanel(new BorderLayout(3, 3)); // Reduced spacing
        diagnosisPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            "Chẩn đoán",
            TitledBorder.LEADING, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 16), 
            new Color(50, 50, 50)
        ));
        diagnosisField = new JTextArea(3, 20); // Reduced rows
        diagnosisField.setFont(new Font("Arial", Font.BOLD, 16)); // Slightly smaller font
        diagnosisField.setLineWrap(true);
        diagnosisField.setWrapStyleWord(true);
        setupTextAreaEditorKeyBindings(diagnosisField);
        // addSelectAllOnFocus(diagnosisField);
        diagnosisPanel.add(new JScrollPane(diagnosisField), BorderLayout.CENTER);

        // Conclusion Panel - more compact
        JPanel conclusionPanel = new JPanel(new BorderLayout(3, 3)); // Reduced spacing
        conclusionPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            "Kết luận",
            TitledBorder.LEADING, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 16), 
            new Color(50, 50, 50)
        ));
        conclusionField = new JTextArea(3, 20); // Reduced rows
        conclusionField.setFont(new Font("Arial", Font.BOLD, 16)); // Slightly smaller font
        conclusionField.setLineWrap(true);
        conclusionField.setWrapStyleWord(true);
        setupTextAreaEditorKeyBindings(conclusionField);
        // addSelectAllOnFocus(conclusionField);
        conclusionPanel.add(new JScrollPane(conclusionField), BorderLayout.CENTER);

        rightPanel.add(suggestionPanel);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 5))); // Reduced from 10 to 5
        rightPanel.add(diagnosisPanel);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 5))); // Reduced from 10 to 5
        rightPanel.add(conclusionPanel);
        return rightPanel;
    }

    /** Builds the "Lịch sử khám bệnh" (patient history) table panel. */
    private JPanel buildHistoryPanel() {
        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 5, 5, 5),
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Lịch sử khám bệnh",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181)
                )
        ));
        String historyColumns[] = {"Ngày khám", "Loại khám", "Kết luận", "Cao (cm)", "Nặng (kg)", "Nhịp tim", "Huyết áp"};
        historyModel = new DefaultTableModel(this.history, historyColumns) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        historyTable = new JTable(historyModel);
        historyTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        historyTable.setFont(new Font("Arial", Font.PLAIN, 12));
        historyTable.setRowHeight(25);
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
        JScrollPane tableScroll2 = new JScrollPane(historyTable);
        tableScroll2.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        historyPanel.add(tableScroll2, BorderLayout.CENTER);
        historyPanel.setPreferredSize(new Dimension(0, 200)); // Set fixed height for history panel
        return historyPanel;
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
        
        // Improve focus behavior for better tab navigation
        textField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                SwingUtilities.invokeLater(() -> {
                    if (textField.getText().isEmpty()) {
                        textField.setForeground(Color.BLACK);
                    }
                    textField.selectAll();
                });
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (textField.getText().isEmpty()) {
                    textField.setForeground(Color.GRAY);
                }
            }
        });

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

    private JButton createActionButton(String iconName, String text, Color bgColor) {
        JButton button = new JButton(text);
        try {
            ImageIcon icon = Assets.icon(iconName + ".png", 24);
            if (icon == null) {
                 // Create a placeholder icon if the file is missing
                 BufferedImage placeholder = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
                 Graphics2D g = placeholder.createGraphics();
                 g.setPaint(Color.GRAY);
                 g.fillRect(0, 0, 24, 24);
                 g.dispose();
                 icon = new ImageIcon(placeholder);
            }
            button.setIcon(icon);
        } catch (Exception e) {
            log.error("Failed to load icon for button: {}", iconName, e);
        }
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setFont(new Font("Arial", Font.BOLD, 11));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Non-flickering hover effect
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(bgColor.darker());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(bgColor);
                }
            }
        });

        return button;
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
        qrButton.setBackground(on ? new Color(46, 125, 50) : new Color(117, 117, 117));
        qrButton.setEnabled(selectedCheckupId != null);
        boolean clearing = clearingVisits.contains(selectedCheckupId);
        clearDriveButton.setText(clearing ? "Đang xóa..." : "Xóa trên Drive");
        clearDriveButton.setEnabled(selectedCheckupId != null && !clearing);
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

    /** Sends the printed result of the open visit and its ticked images to Google Drive; to be run once it is printed. */
    private Runnable shareOf(String qrUrl, JasperPrint result) {
        String checkupId = selectedCheckupId;
        List<String> images = selectedImagesForPrint.stream().map(File::getName).toList();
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
                JasperViewer viewer = new JasperViewer(jasperPrintToView, false);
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
        callingStatusLabel.setText(message);
        callingStatusLabel.setBackground(new Color(230, 255, 230));
        callingStatusLabel.setForeground(new Color(0, 100, 0));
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

    private void updatePrescriptionTree() {
        rootPrescriptionNode.removeAllChildren();
        double totalMedicineCost = 0;
        double totalServiceCost = 0;

        if (medicinePrescription != null && medicinePrescription.length > 0) {
            DefaultMutableTreeNode medicinesNode = new DefaultMutableTreeNode("Thuốc (" + medicinePrescription.length + ")");
            for (String[] med : medicinePrescription) {
                if (med == null || med.length < 10) continue; 
                String medDisplay = String.format("%s - SL: %s %s", med[1], med[2], med[3]);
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
            rootPrescriptionNode.add(medicinesNode);
        }

        if (servicePrescription != null && servicePrescription.length > 0) {
            DefaultMutableTreeNode servicesNode = new DefaultMutableTreeNode("Dịch vụ (" + servicePrescription.length + ")");
            for (String[] ser : servicePrescription) {
                 if (ser == null || ser.length < 6) continue; 
                String serDisplay = String.format("%s - SL: %s", ser[1], ser[2]);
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
            rootPrescriptionNode.add(servicesNode);
        }
        
        totalMedCostLabel.setText("Tổng tiền thuốc: " + df.format(totalMedicineCost) + " VNĐ");
        totalSerCostLabel.setText("Tổng tiền dịch vụ: " + df.format(totalServiceCost) + " VNĐ");
        overallTotalCostLabel.setText("TỔNG CỘNG: " + df.format(totalMedicineCost + totalServiceCost) + " VNĐ");

        prescriptionTreeModel.reload();
        for (int i = 0; i < prescriptionTree.getRowCount(); i++) {
            prescriptionTree.expandRow(i);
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
        for (Component comp : ((JPanel)((JPanel)rightContainer.getComponent(1))).getComponents()) {
            if (comp instanceof JButton) {
                comp.setEnabled(true);
            }
        }
        driveButton.setEnabled(true); // <-- ADD THIS LINE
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
            JLabel loadingMsg = new JLabel("Đang tải hình ảnh (nếu có)...");
            loadingMsg.setFont(new Font("Arial", Font.ITALIC, 12));
            imageGalleryPanel.add(loadingMsg);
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
        if (selectedPatient.getReCheckupDate() != null) {
            recheckupDatePicker.getJFormattedTextField().setText(DateUtils.convertToDisplayFormat(selectedPatient.getReCheckupDate()));
        } else {
            recheckupDatePicker.getJFormattedTextField().setText("");
        }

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
                String[] historyColumns = {"Ngày khám", "Loại khám", "Kết luận", "Cao (cm)", "Nặng (kg)", "Nhịp tim", "Huyết áp"};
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
                historyModel.setDataVector(tableData, historyColumns);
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

    private void handleCallPatientResponse(CallPatientResponse response) {
        log.info("Received call patient response: Room {}, Patient ID {}, Queue Number {}, Status {}",
                response.getRoomId(), response.getPatientId(), response.getQueueNumber(), response.getStatus());
        SwingUtilities.invokeLater(this::showRoomStatus);
    }

    /** As the rooms show it. The data window sends "5" where the queue sends "05". */
    private static String twoDigits(String queueNumber) {
        return queueNumber != null && queueNumber.length() == 1 ? "0" + queueNumber : queueNumber;
    }

    private void showRoomStatus() {
        for (int i = 0; i < TvQueue.ROOMS; i++) {
            showRoomStatus(i + 1, roomStatusPanels[i], roomStatusLabels[i]);
        }
    }

    private void showRoomStatus(int room, JPanel panel, JLabel label) {
        CallPatientResponse call = TvQueue.inRoom(room);
        if (call == null) {
            styleRoomStatusPanel(panel, label, Color.GREEN.darker(), "TRỐNG");
        } else {
            styleRoomStatusPanel(panel, label, Color.RED.darker(), "STT: " + call.getQueueNumber());
        }
    }

    private void handleFreeRoom() {
        int selectedRoomIndex = callRoomComboBox.getSelectedIndex();
        if (selectedRoomIndex == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một phòng để đánh dấu là trống.", "Chưa chọn phòng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String selectedRoomName = callRoomComboBox.getSelectedItem().toString();
        int roomId = selectedRoomIndex + 1; 
        String freeText = "<html><b>Trạng thái phòng:</b> Phòng " + selectedRoomName + " hiện đang trống</html>";
        callingStatusLabel.setText(freeText);
        callingStatusLabel.setForeground(new Color(0, 100, 0));
        callingStatusLabel.setBackground(new Color(230, 255, 230)); 
        JOptionPane.showMessageDialog(this, "Phòng " + selectedRoomName + " đã được đánh dấu là trống.", "Cập nhật trạng thái phòng", JOptionPane.INFORMATION_MESSAGE);
        log.info("Room {} marked as free", selectedRoomName);
        NetworkUtil.sendPacket(ClientHandler.ctx.channel(), new CallPatientRequest(roomId, -1, "", Status.EMPTY));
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

        int roomId = callRoomComboBox.getSelectedIndex() + 1;
        int patientId = Integer.parseInt(selectedCheckupId);
        
        // Get queue number from patient DTO and format it to 2 digits with leading zero
        String queueNumber = selectedPatient.getQueueNumber();

        // Set status to PROCESSING when calling
        statusComboBox.setSelectedItem("ĐANG KHÁM");
        markAsSaved("status"); // set by the call, not a change the doctor could lose
        Status status = Status.PROCESSING;

        callingStatusLabel.setText("Đang gọi bệnh nhân " + selectedPatient.getCustomerFirstName() + " (STT: " + queueNumber + ") vào phòng " + roomId);
        callingStatusLabel.setForeground(Color.BLUE);
        callingStatusLabel.setBackground(new Color(220, 230, 255));
        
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

    private JPanel createImageGalleryViewPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 0, 0, 0), // Top margin for this section
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(new Color(63, 81, 181), 1, true),
                        "Thư viện Hình ảnh & Video",
                        TitledBorder.LEADING, TitledBorder.TOP,
                        new Font("Arial", Font.BOLD, 16), new Color(63, 81, 181))));
        panel.setMinimumSize(new Dimension(300, 200)); // Ensure it has some minimum height
        panel.setPreferredSize(new Dimension(450, 200)); // Give it a decent preferred size

        JPanel imageDisplayContainer = createImageDisplayPanel();

        panel.add(imageDisplayContainer, BorderLayout.CENTER);

        // Initialize image refresh timer (if not already)
        if (imageRefreshTimer == null) {
            imageRefreshTimer = new javax.swing.Timer(2000, e -> { // Refresh every 2 seconds
                if (currentCheckupMediaPath != null && Files.exists(currentCheckupMediaPath)) {
                    loadAndDisplayImages(currentCheckupMediaPath);
                    VisitImageSync.uploadCopied(currentCheckupIdForMedia);
                }
            });
            imageRefreshTimer.setRepeats(true);
        }
        return panel;
    }

    private JPanel createImageDisplayPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        // Remove inner title to avoid duplicate "Thư viện Hình ảnh" header and save vertical space
        panel.setBorder(BorderFactory.createEmptyBorder());

        imageGalleryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10)); // Added more spacing
        imageGalleryPanel.setBackground(Color.WHITE); // Set a background for the gallery

        imageGalleryScrollPane = new JScrollPane(imageGalleryPanel);
        imageGalleryScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        imageGalleryScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        imageGalleryScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        imageGalleryScrollPane.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY)); // Border for scroll pane

        panel.add(imageGalleryScrollPane, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(250, 0)); // Width preference, height will be determined by split
        return panel;
    }

    private JPanel createWebcamControlPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 10));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Điều khiển Webcam",
                TitledBorder.CENTER, TitledBorder.TOP,
                new Font("Arial", Font.ITALIC, 14), new Color(50, 50, 50)));
        panel.setBackground(Color.WHITE);

        // Initialize with placeholder - no automatic device search
        String[] initialWebcamNames = {"Chọn thiết bị..."};

        // Panel for device selection
        JPanel devicePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        devicePanel.setOpaque(false);
        devicePanel.add(new JLabel("Thiết bị:"));
        
        webcamDeviceComboBox = new JComboBox<>(initialWebcamNames);
        webcamDeviceComboBox.setPreferredSize(new Dimension(150, 25));
        webcamDeviceComboBox.addActionListener(e -> {
            String selectedDevice = (String) webcamDeviceComboBox.getSelectedItem();
            if (selectedDevice != null && !selectedDevice.equals("Chọn thiết bị...")) {
                initializeWebcam(selectedDevice);
            } else {
                cleanupWebcam();
                showWebcamPlaceholder("Chọn thiết bị webcam");
            }
        });
        devicePanel.add(webcamDeviceComboBox);
        
        // Add refresh button with reload icon
        webcamRefreshButton = new JButton();
        applyRefreshButtonIcon();
        webcamRefreshButton.setPreferredSize(new Dimension(30, 25));
        webcamRefreshButton.setToolTipText("Tìm kiếm thiết bị webcam (thay vì tự động tìm)");
        webcamRefreshButton.setFocusPainted(false);
        webcamRefreshButton.addActionListener(e -> refreshWebcamDevices());
        devicePanel.add(webcamRefreshButton);

        // Create webcam container panel
        webcamContainer = new JPanel(new BorderLayout());
        webcamContainer.setPreferredSize(new Dimension(180, 140));
        JLabel initialLabel = new JLabel("Chọn thiết bị webcam", SwingConstants.CENTER);
        initialLabel.setPreferredSize(new Dimension(180, 140));
        webcamContainer.add(initialLabel, BorderLayout.CENTER);
        panel.add(webcamContainer, BorderLayout.CENTER);

        // Recording time label
        recordingTimeLabel = new JLabel("00:00:00", SwingConstants.CENTER);
        recordingTimeLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        recordingTimeLabel.setForeground(Color.RED);
        recordingTimeLabel.setVisible(false);

        // Initialize recording timer
        recordingTimer = new javax.swing.Timer(1000, e -> updateRecordingTime());

        // Panel for buttons
        JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 5, 5));
        buttonPanel.setOpaque(false);
        
        takePictureButton = new JButton("<html>Chụp ảnh <font color='red'><b>(F5)</b></font></html>");
        takePictureButton.setIcon(Assets.icon("camera.png"));
        takePictureButton.addActionListener(e -> handleTakePicture());
        takePictureButton.setEnabled(false);
        
        recordVideoButton = new JButton("<html>Quay video <font color='red'><b>(F6)</b></font></html>");
        recordVideoButton.setIcon(Assets.icon("video-camera.png"));
        recordVideoButton.addActionListener(e -> handleRecordVideo());
        recordVideoButton.setEnabled(false);

        openFolderButton = new JButton("Mở thư mục ảnh");
        openFolderButton.setIcon(Assets.icon("folder.png"));
        openFolderButton.setEnabled(false); // Initially disabled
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
        
        buttonPanel.add(takePictureButton);
        buttonPanel.add(recordVideoButton);
        buttonPanel.add(openFolderButton);

        // Layout for webcam controls
        JPanel southControls = new JPanel(new BorderLayout(5,5));
        southControls.setOpaque(false);
        southControls.add(devicePanel, BorderLayout.NORTH);
        southControls.add(recordingTimeLabel, BorderLayout.CENTER);
        southControls.add(buttonPanel, BorderLayout.SOUTH);
        panel.add(southControls, BorderLayout.SOUTH);

        panel.setPreferredSize(new Dimension(200,0));
        return panel;
    }
    
    // Helper method to load and scale the reload icon
    private ImageIcon getReloadIcon() {
        try {
            return Assets.icon("reload.png", 16);
        } catch (Exception e) {
            log.debug("Could not load reload icon: {}", e.getMessage());
            return null;
        }
    }

    // Applies the reload icon to the webcam refresh button, falling back to an emoji.
    private void applyRefreshButtonIcon() {
        ImageIcon reloadIcon = getReloadIcon();
        if (reloadIcon != null) {
            webcamRefreshButton.setText("");
            webcamRefreshButton.setIcon(reloadIcon);
        } else {
            webcamRefreshButton.setText("🔄"); // Fallback to emoji
            webcamRefreshButton.setIcon(null);
            log.warn("Failed to load reload icon, using emoji fallback");
        }
    }

    // Shows a centered placeholder message in the webcam preview area.
    private void showWebcamPlaceholder(String text) {
        if (webcamContainer == null) return;
        webcamContainer.removeAll();
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setPreferredSize(new Dimension(180, 140));
        webcamContainer.add(label);
        webcamContainer.revalidate();
        webcamContainer.repaint();
    }
    
    // Manual webcam device refresh
    private void refreshWebcamDevices() {
        log.info("Manual webcam device refresh requested");
        
        // Disable button and show searching state
        webcamRefreshButton.setEnabled(false);
        webcamRefreshButton.setText("⏳");
        webcamRefreshButton.setIcon(null); // Remove icon during search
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
                    applyRefreshButtonIcon();
                    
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
                    applyRefreshButtonIcon();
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
            isRecording = false; // Stop recording flag immediately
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
               lowercaseName.endsWith(".tif");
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
            if (image == null) {
                // First time seeing this file: it belongs to whoever is open now. File it once it is complete.
                ImageOwner open = openVisit;
                waitingImages.put(imagePath, new WaitingImage(attrs.size(), attrs.lastModifiedTime(), false,
                        open, open == null ? lastVisit : null));
                return;
            }
            
            boolean wasStable = image.isStable();
            WaitingImage now = image.seen(attrs.size(), attrs.lastModifiedTime());
            if (!now.equals(image)) {
                waitingImages.computeIfPresent(imagePath, (path, latest) -> latest.seen(now.size(), now.lastModified()));
            }
            if (!wasStable || !now.isStable()) {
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
            if (image == null || image.owner() != null || !image.isStable() || postponedImages.contains(path)) {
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
                BufferedImage image = ImageIO.read(path.toFile());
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
        Object[] message = {"Có " + images.size() + " ảnh siêu âm đến khi chưa mở bệnh nhân nào. Ảnh này của ai?", pictures};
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
                if (callingStatusLabel != null) {
                    callingStatusLabel.setText("Đã xóa ảnh: " + fileName);
                    callingStatusLabel.setForeground(new Color(0, 150, 0)); // Green color
                }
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
            SwingUtilities.invokeLater(() -> {
                callingStatusLabel.setText("Đã lưu PDF thành công: " + response.getPdfType());
                callingStatusLabel.setForeground(new Color(0, 100, 0));
            });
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
            if (downloading > 0 && callingStatusLabel != null) {
                callingStatusLabel.setText("Đang tải " + downloading + " hình ảnh từ server...");
                callingStatusLabel.setForeground(new Color(0, 100, 0));
            }
        });
    }

    private void handleSyncImagesResponse(SyncCheckupImagesResponse response) {
        if (!response.isSuccess()) { // a list that could be read is handled by VisitImageSync
            log.warn("Image sync failed for checkup {}: {}", response.getCheckupId(), response.getMessage());
            SwingUtilities.invokeLater(() -> {
                if (callingStatusLabel != null) {
                    callingStatusLabel.setText("Đồng bộ hình ảnh: " + response.getMessage());
                    callingStatusLabel.setForeground(new Color(200, 100, 0)); // Orange for warning
                }
            });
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
                String timestamp = DateUtils.createVietnamDateFormat("yyyyMMdd_HHmmss").format(new Date());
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
                    recordVideoButton.setText("<html>Dừng <font color='red'><b>(F6)</b></font></html>");
                    recordVideoButton.setBackground(Color.RED);
                    recordingTimeLabel.setVisible(true);
                    recordingTimeLabel.setForeground(Color.RED);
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

        recordVideoButton.setText("<html>Quay video <font color='red'><b>(F6)</b></font></html>");
        recordVideoButton.setBackground(null);
        recordingTimeLabel.setVisible(false);
        recordingTimer.stop();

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

        File mediaFolder = mediaPath.toFile();
        if (mediaFolder.exists() && mediaFolder.isDirectory()) {
            File[] files = mediaFolder.listFiles((dir, name) -> {
                String lowerName = name.toLowerCase();
                return lowerName.endsWith(".png") ||
                       lowerName.endsWith(".jpg") ||
                       lowerName.endsWith(".jpeg") ||
                       lowerName.endsWith(".gif");
            });

            if (files != null && files.length > 0) {
                for (File file : files) {
                    try {
                        ImageIcon originalIcon = new ImageIcon(file.toURI().toURL()); // Use URL to avoid caching issues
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
                        imageLabel.setToolTipText(file.getName());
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

                        final File imageFile = file;
                        selectCheckBox.addActionListener(e -> {
                            if (selectCheckBox.isSelected()) {
                                if (!selectedImagesForPrint.contains(imageFile)) {
                                    selectedImagesForPrint.add(imageFile);
                                }
                            } else {
                                selectedImagesForPrint.remove(imageFile);
                            }
                            if (log.isInfoEnabled()) {
                                log.info("Selected images for printing: {}", selectedImagesForPrint.stream().map(File::getName).collect(Collectors.toList()));
                            }
                        });
                        
                        // Use a JLayeredPane to overlay checkbox on the image
                        JLayeredPane layeredPane = new JLayeredPane();
                        layeredPane.setPreferredSize(new Dimension(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT));
                        layeredPane.setBorder(BorderFactory.createLineBorder(Color.GRAY));
                        layeredPane.setCursor(new Cursor(Cursor.HAND_CURSOR)); // Set the hand cursor

                        // Create popup menu for right-click
                        JPopupMenu imagePopupMenu = new JPopupMenu();
                        JMenuItem deleteMenuItem = new JMenuItem("Xoá");
                        deleteMenuItem.setIcon(UIManager.getIcon("FileView.fileIcon")); // Optional icon
                        deleteMenuItem.addActionListener(ev -> {
                            int confirm = JOptionPane.showConfirmDialog(
                                CheckUpPage.this,
                                "Bạn có chắc chắn muốn xoá ảnh này không?\n" + imageFile.getName(),
                                "Xác nhận xoá",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE);
                            
                            if (confirm == JOptionPane.YES_OPTION) {
                                deleteImage(imageFile);
                            }
                        });
                        imagePopupMenu.add(deleteMenuItem);

                        // Add the click listener directly to the image label
                        imageLabel.addMouseListener(new MouseAdapter() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                if (SwingUtilities.isRightMouseButton(e)) {
                                    imagePopupMenu.show(e.getComponent(), e.getX(), e.getY());
                                } else if (SwingUtilities.isLeftMouseButton(e)) {
                                    showFullImageDialog(imageFile);
                                }
                            }
                        });

                        // The label will fill the entire pane
                        imageLabel.setBounds(0, 0, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT);

                        // Position the checkbox at the top-right corner
                        int checkboxSize = 20;
                        selectCheckBox.setBounds(THUMBNAIL_WIDTH - checkboxSize - 2, 2, checkboxSize, checkboxSize); // 2px padding

                        layeredPane.add(imageLabel, JLayeredPane.DEFAULT_LAYER);
                        layeredPane.add(selectCheckBox, JLayeredPane.PALETTE_LAYER); // PALETTE_LAYER is on top of DEFAULT_LAYER
                        
                        imageGalleryPanel.add(layeredPane);
                    } catch (Exception ex) {
                        log.error("Error loading image thumbnail: {}", file.getAbsolutePath(), ex);
                        JLabel errorLabel = new JLabel("<html><center>Lỗi ảnh<br>" + file.getName().substring(0, Math.min(file.getName().length(),10)) + "...</center></html>");
                        errorLabel.setPreferredSize(new Dimension(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT));
                        errorLabel.setHorizontalAlignment(SwingConstants.CENTER);
                        errorLabel.setOpaque(true);
                        errorLabel.setForeground(Color.RED);
                        errorLabel.setBackground(Color.LIGHT_GRAY);
                        imageGalleryPanel.add(errorLabel);
                    }
                }
            } else {
                JLabel noImagesLabel = new JLabel("Không có hình ảnh trong thư mục.");
                noImagesLabel.setFont(new Font("Arial", Font.ITALIC, 12));
                noImagesLabel.setHorizontalAlignment(SwingConstants.CENTER);
                // Make label take up some space if gallery is empty
                noImagesLabel.setPreferredSize(new Dimension(imageGalleryScrollPane.getViewport().getWidth() - 20 > 0 ? imageGalleryScrollPane.getViewport().getWidth() - 20 : 150, THUMBNAIL_HEIGHT));
                imageGalleryPanel.add(noImagesLabel);
            }
        } else {
            JLabel noFolderLabel = new JLabel("Thư mục media không tồn tại hoặc không thể truy cập.");
            noFolderLabel.setFont(new Font("Arial", Font.ITALIC, 12));
           noFolderLabel.setHorizontalAlignment(SwingConstants.CENTER);
            noFolderLabel.setPreferredSize(new Dimension(imageGalleryScrollPane.getViewport().getWidth() - 20 > 0 ? imageGalleryScrollPane.getViewport().getWidth() - 20 : 200, THUMBNAIL_HEIGHT));
            imageGalleryPanel.add(noFolderLabel);
            log.warn("Media path does not exist or is not a directory: {}", mediaPath);
        }
        imageGalleryPanel.revalidate();
        imageGalleryPanel.repaint();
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
            setSize(1200, 700); // Increased size to accommodate filters and new column
            setLayout(new BorderLayout());
            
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
            queueTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 18));
            queueTable.setFont(new Font("Arial", Font.BOLD, 20));
            queueTable.setRowHeight(35);
            queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            

            queueTable.getColumnModel().getColumn(0).setPreferredWidth(50);
            queueTable.getColumnModel().getColumn(1).setPreferredWidth(90);
            queueTable.getColumnModel().getColumn(2).setPreferredWidth(250);
            queueTable.getColumnModel().getColumn(3).setPreferredWidth(80);
            queueTable.getColumnModel().getColumn(4).setPreferredWidth(220);
            queueTable.getColumnModel().getColumn(5).setPreferredWidth(120);
            queueTable.getColumnModel().getColumn(6).setPreferredWidth(120);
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

            JScrollPane scrollPane = new JScrollPane(queueTable);
            scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            add(scrollPane, BorderLayout.CENTER);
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
            JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            filterPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Bộ lọc",
                TitledBorder.LEADING, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 16),
                new Color(63, 81, 181)
            ));
            filterPanel.setBackground(Color.WHITE);

            // Checkup Type Filter
            JLabel checkupTypeLabel = new JLabel("Loại khám:");
            checkupTypeLabel.setFont(new Font("Arial", Font.BOLD, 14));
            filterPanel.add(checkupTypeLabel);

            checkupTypeFilter = new JComboBox<>(new String[]{"Tất cả", "PHỤ KHOA", "THAI", "KHÁC"});
            checkupTypeFilter.setFont(new Font("Arial", Font.PLAIN, 14));
            checkupTypeFilter.setPreferredSize(new Dimension(120, 30));
            checkupTypeFilter.addActionListener(e -> {
                LocalStorage.checkupQueueTypeFilter = (String) checkupTypeFilter.getSelectedItem();
                applyFilters();
            });
            filterPanel.add(checkupTypeFilter);

            // Separator
            filterPanel.add(Box.createHorizontalStrut(20));

            // Clear Filter Button
            filterPanel.add(Box.createHorizontalStrut(20));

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
        
        callingStatusLabel.setText("Đã áp dụng mẫu '" + template.getTemplateName() + "'.");
        callingStatusLabel.setBackground(new Color(220, 230, 255));
        callingStatusLabel.setForeground(new Color(0, 0, 139));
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
            for (Component comp : ((JPanel)((JPanel)rightContainer.getComponent(1))).getComponents()) {
                            if (comp instanceof JButton) {
                comp.setEnabled(false);
            }
        }
        driveButton.setEnabled(false); // <-- ADD THIS LINE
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
        return JOptionPane.showConfirmDialog(parent,
                "Các thay đổi chưa được lưu sẽ bị mất. Bạn có chắc chắn muốn tiếp tục không?",
                "Thay đổi chưa được lưu",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public void loadPatientByCheckupId(Patient patient) {
        handleRowSelection(-1, patient);
    }

    /**
     * Styles the room status panels with appropriate background color, border, and text.
     * @param panel The JPanel to style.
     * @param label The JLabel inside the panel.
     * @param bgColor The background color (e.g., red for busy, green for free).
     * @param statusText The text to display below the room name (e.g., "TRỐNG" or "STT: 123").
     */
    private void styleRoomStatusPanel(JPanel panel, JLabel label, Color bgColor, String statusText) {
        // Retrieves the base room name (e.g., "PHÒNG 1") stored in the label's properties
        String baseRoomText = (String) label.getClientProperty("baseText");

        label.setFont(new Font("Arial", Font.BOLD, 12));
        label.setForeground(Color.WHITE);
        // Uses HTML to center text and create a line break
        label.setText("<html><div style='text-align: center;'>" + baseRoomText + "<br>" + statusText + "</div></html>");
        panel.setBackground(bgColor);
        panel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
    }
}


