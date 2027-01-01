package BsK.client;

import BsK.client.ui.component.SummaryPage.DateRange;
import BsK.common.entity.DoctorItem;
import BsK.server.network.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@AllArgsConstructor
@Data
public class LocalStorage {
    public static String sessionId;
    public static String username;
    public static Role role;
    public static int userId;

    /** Only hides what the account may not use; the server checks every request itself. */
    public static boolean isAdmin() {
        return role == Role.ADMIN;
    }
    
    
    public static List<String> chatHistory = new ArrayList<>();
    public static String pathToProject = "";
    
    public static int currentMaxQueueNumber = 0;
    public static int currentShift = 0; // 0 for morning, 1 for afternoon
    public static String dataDialogSearchTerm = "";
    public static DateRange dataDialogRange = DateRange.ALL;
    public static String dataDialogDoctorName = "Tất cả";
    public static String dataDialogIdSearchTerm = "";
    public static String dataDialogNameSearch = "";
    public static String dataDialogPatientIdSearch = "";
    public static String dataDialogPhoneSearch = "";
    public static String checkupQueueTypeFilter = "Tất cả";
    public static int unreadMessageCnt = 0;

    public static List<DoctorItem> doctorsName = new ArrayList<>();
    public static String[] provinces = new String[]{};
    public static String[] wards = new String[]{};
    public static Map<String, String> provinceToId = new java.util.HashMap<>();
    public static HashMap<String, String[]> cachedWards;
    public static HashMap<String, String[][]> medUnitConversion;

    // --- Settings managed in the SettingsDialog ---

    // these variable can be changed by settings page
    // need restart
    public static String checkupMediaBaseDir = "image/checkup_media";
    public static String ULTRASOUND_FOLDER_PATH = "ANH SIEU AM";
    // The clinic is the same on all computers: the server sends it from the database at the login
    public static String ClinicName = "Phòng khám BSK";
    public static String ClinicAddress = "Số ABC, Đường XYZ, Quận 1, TP.HCM";
    public static String ClinicPhone = "0123456789";
    public static String ClinicPrefix = "BSK";
    public static String serverAddress = "127.0.0.1";
    public static String serverPort = "1999";
    public static boolean googleDriveEnabled = true;
    public static String googleDriveRootFolder = "BSK_Clinic_Patient_Files";

    // public static int defaultDoctorId = 0;

    
    // does not need restart
    public static Boolean autoChangeStatusToFinished = false;
    /** Whether ultrasound results carry a QR code of the patient's Google Drive folder, unless chosen otherwise for a visit. */
    public static boolean printUltrasoundQr = false;
    /** Checkup ID -> QR code or not, for the visits where the button on the check-up page was used. */
    public static final Map<String, Boolean> ultrasoundQrChoices = new HashMap<>();
    
}