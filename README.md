# BSK – All-in-One Clinic Management System

BSK is a desktop clinic management system for small Vietnamese clinics, built in Java Swing with a client–server setup. One machine runs the **server** (SQLite database + dashboard). The reception desk, the doctor's room and the waiting-room TV each run a **client** and connect over the clinic's LAN.

It covers the whole visit: registering the patient, the waiting queue, the TV call-out screen, the exam and ultrasound report, prescriptions and services, printing and invoicing, follow-up reminders, and an Excel export at the end of the day.

![Dashboard](docs/screenshots/dashboard.png)

> The UI is in Vietnamese. **No real patient data is shown in this README:** all screenshots come from a demo database with made-up patients, doctors and clinic details, and the report in the photo below is a test print.

<p align="center">
  <img src="docs/screenshots/clinic-in-use.jpg" width="640" alt="BSK running next to an ultrasound machine in a real clinic, with a printed ultrasound report in front">
  <br><em>BSK in daily use at a clinic: the check-up screen next to the ultrasound machine, and a printed report (a test print with fake data, not a real patient).</em>
</p>

---

## Features

**Front desk**
- Register new patients or look up returning ones by name, phone or patient ID. Province and ward come from the built-in Vietnamese administrative-unit tables.
- Each patient gets a queue number per shift (*Ca sáng* / *Ca chiều*), and the queue updates live on every connected client.
- A **TV waiting-room screen** (*Màn hình TV*) shows the number called into each exam room (*Phòng 1 / 2 / 3*) and reads it out loud. It shows no patient details. **Toàn màn hình** (F11) fills the second monitor, and the other windows stay usable. Its small buttons only show while the mouse moves over it. A PC that only shows the TV needs no login: click **Chỉ mở màn hình TV** on the first page.

**Exam room**
- One check-up screen holds patient info, vitals (weight, height, heart rate, blood pressure) and the visit history.
- Rich-text exam notes with **report templates** (*mẫu*): general, gynecology, pregnancy trimesters, NT, 4D, thyroid, breast, and more. You can add your own templates from the app.
- **Imaging:** take photos or record video from a webcam or capture card (JavaCV/OpenCV/FFmpeg). The app also scans the ultrasound machine's export folder (`ANH SIEU AM`) and picks up new images and videos automatically. Videos are shared between the PCs like images and play inside the app; one over 30 MB stays on the PC it was made on. A file is moved out of the folder when it is filed under a patient. Each time the client starts, it clears what is older than 8 hours from the folder: empty exam folders are deleted, and files that were never filed go to the Windows Recycle Bin. Use the folder for the ultrasound machine only.
- Prescriptions (*Đơn thuốc*) with morning/noon/evening dosing, plus billable services (*Dịch vụ*). Totals are calculated as you go.
- *Gọi BN* calls the open patient into the room of this PC and updates the TV screen. The arrow beside it chooses the room.
- Follow-up dates (*Tái khám*), with a recheck list on the dashboard.

**Printing**
- JasperReports templates for the **ultrasound result** (landscape or portrait) and the **medicine/service invoice** (A4 or A5).
- Each printout carries a Code-128 barcode of the visit ID. The ultrasound result can also carry a QR code that links to this visit's Google Drive folder (default in **Cài đặt**, changed per visit with **Drive + QR** above the print buttons).

**Admin & data**
- Manage visits, medicines, services, users and doctors (*Quản Lý Dữ Liệu*), with filtering and **Excel export** (Apache POI).
- Reports (*Báo cáo*, admins only) for any date range: visits, doctor activity per ultrasound type and per day, new and returning patients, services and medicines.
- Settings dialog for clinic name, address, phone, server address and storage paths.
- An emergency button (*Khẩn cấp*) that alerts every client, and a simple chat between stations.

**Server**
- A live dashboard: connected clients, RAM/CPU, DB size, logs, and quick access to the data folders. **Sao lưu dữ liệu** backs up the database when wanted to Google Drive.
- Optional **Google Drive** integration: the ultrasound result (PDF) and its ticked images go to the folder of the visit only when the result is printed with the QR code. To send a video, or an image that is not on the result, as well, right-click it in the gallery and choose **Gửi kèm lên Drive** before printing. Printing again replaces them. **Xóa trên Drive** moves what was sent for the open visit to the trash of Drive. Also, the server can back up the database to Drive in one click.
- SQLite in WAL mode with `synchronous=EXTRA` and a periodic checkpoint, so a power cut at the clinic doesn't lose data.
- Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes. Any old plain-text passwords are converted automatically the first time the server starts.

## Screenshots

| | |
|---|---|
| ![Waiting list](docs/screenshots/waiting-list.png) <br>**Waiting list** (*Danh sách chờ khám*) | ![Patient info](docs/screenshots/checkup-patient.png) <br>**Check-up: patient information** |
| ![Exam](docs/screenshots/checkup-exam.png) <br>**Check-up: exam with a template and a prescription** | ![Prescription](docs/screenshots/prescription.png) <br>**Prescription dialog** with search-as-you-type |
| ![TV queue](docs/screenshots/tv-queue.png) <br>**Waiting-room TV screen** | ![Data management](docs/screenshots/data-management.png) <br>**Data management** with filters and Excel export |
| ![Settings](docs/screenshots/settings.png) <br>**Settings** | ![Server dashboard](docs/screenshots/server-dashboard.png) <br>**Server dashboard** |

## Architecture

```
 ┌──────────────┐   ┌──────────────┐   ┌──────────────┐
 │ Client       │   │ Client       │   │ Client       │   Java Swing desktop apps
 │ (reception)  │   │ (exam room)  │   │ (TV screen)  │   BsK.client.Client
 └──────┬───────┘   └──────┬───────┘   └──────┬───────┘
        │   WebSocket ws://<server>:1999/ (JSON packets)
        └──────────────────┼──────────────────┘
                    ┌──────┴───────┐
                    │ Server       │  Netty + dashboard UI     BsK.server.Server
                    │              │  HikariCP → SQLite (WAL)  database/BSK.db
                    └──────┬───────┘
                           │ optional
                    ┌──────┴───────┐
                    │ Google Drive │  patient folders, DB backups
                    └──────────────┘
```

- **Protocol:** every message is a `Packet` subclass (`common/packet/req`, `common/packet/res`), serialized by Gson with the class name as a type tag (`PacketSerializer`). The server dispatches packets in `server/network/handler/ServerHandler.java`; the client routes responses to listeners via `ClientHandler` / `ResponseListener`.
- **Real-time updates:** queue changes, room calls, emergencies and chat messages are broadcast to every connected session.

### Tech stack

| Area | Library |
|---|---|
| Language / build | Java 21, Maven, Lombok |
| Networking | Netty 4 (WebSocket) |
| Database | SQLite (`sqlite-jdbc`) + HikariCP |
| UI | Swing with FlatLaf, SwingX, JDatePicker |
| Imaging | webcam-capture, JavaCV (OpenCV + FFmpeg) |
| Reports | JasperReports 7, Barcode4J, ZXing (QR) |
| Export | Apache POI (Excel) |
| Cloud | Google Drive API v3 (OAuth 2.0) |
| Logging | SLF4J + Log4j2 |

## Getting started

### Requirements

- **JDK 21** and **Maven 3.9+**
- Windows is the main target (the clinic machines run Windows), but the code is plain Java.
- A BSK SQLite database at `database/BSK.db`. The server opens this file directly and **does not create the schema**, so you need an existing BSK database. The database is git-ignored because it holds patient data.

### 1. Build

```bash
mvn compile
```

`mvn package` builds the installation in `target/release/`:

| File | Size | What it is |
|---|---|---|
| `bsk.jar` | ~7 MB | The application. Changes with every release. |
| `client.jar`, `server.jar` | ~5 KB | Launchers (double-clickable). They only name the main class and list `bsk.jar` + `lib/*.jar` on the class path. |
| `lib/` | ~150 MB | Dependencies. Native OpenCV/FFmpeg/OpenBLAS are Windows x64 only (`javacpp.platform.classifier` in `pom.xml`). |
| `bsk_update.ps1` | | The updater (see [Deployment and updates](#deployment-and-updates)). |

Run with `java -jar target/release/server.jar` or `java -jar target/release/client.jar` from a folder that has `config/`.

### 2. Configure

Copy `config/config.properties.example` to `config/config.properties` and adjust it. The clinic's name, address and phone are not in this file: they are in the database, an admin changes them in **Cài đặt**, and the server sends them to all clients. The real file is git-ignored so clinic details never get committed. The server and the client both read it from the working directory:

| Key | Meaning | Example |
|---|---|---|
| `server.address` | Server IP that clients connect to | `127.0.0.1` or `192.168.1.10` |
| `server.port` | WebSocket port | `1999` |
| `google.drive.enabled` | Turn the Drive integration on or off | `false` for local testing |
| `google.drive.root.folder` | Root folder name on Drive | `BSK_Clinic_Patient_Files` |
| `storage.checkup_media_base_dir` | Where photos and videos are stored | `image/checkup_media` |
| `storage.ultrasound_folder_path` | Folder the ultrasound machine exports to | `ANH SIEU AM` |
| `app.auto_change_status_to_finished` | Mark the visit as done after printing | `false` |
| `app.print_ultrasound_qr` | Print the Google Drive QR code on the ultrasound result by default | `false` |

Most of these can also be changed from the client's **Cài đặt** (Settings) dialog.

### 3. Run: server first, then client

Run both from the **repository root**. Paths such as `database/` and `config/` are resolved relative to the working directory. UI images live in `src/main/resources/assets/` and are loaded from inside `bsk.jar`.

From an IDE, use the included run configurations **BSK Server** and **BSK Client** (IntelliJ: `.idea/runConfigurations`, VS Code: `.vscode/launch.json`).

From a terminal (PowerShell):

```powershell
mvn -q dependency:build-classpath "-Dmdep.outputFile=cp.txt"
$cp = "target/classes;" + (Get-Content cp.txt)

java -cp $cp BsK.server.Server     # 1. starts the server dashboard on port 1999
java -cp $cp BsK.client.Client     # 2. in a second terminal (or on another PC)
```

Or with the packaged JARs:

```bash
java -jar server.jar
java -jar client.jar
```

### 4. First login

When the server starts, it checks the `User` table:

- Any plain-text passwords are converted to PBKDF2 hashes.
- If there is **no active admin**, it creates (or restores) the `admin` account with a random 16-character password. The password is shown **once** in a dialog on the server. Write it down before you close the dialog.

Then, on the client, click **Đăng nhập**, enter the username and password, choose a shift (**Ca sáng** or **Ca chiều**) and log in. You can add more users and doctors under **Dữ liệu → Quản Lý Người Dùng / Quản Lý Bác Sĩ**.

### Calling numbers from a PC without the client

A room whose PC cannot run the client (Windows 7, for example) can call numbers from a browser: Internet Explorer 11, Chrome or Firefox.

Open `http://<server IP>:1999/goi` on that PC and choose the room. The small button **Trang gọi số** at the bottom of the server window shows this address and its QR code. The browser remembers it. Nothing has to be set up on the server.

The page is `web/goi.html`, answered by `CallPage.java` on the server's normal port. It uses the same calls as the client, so the TV shows and reads them as usual. It gets room and ticket numbers only, never patient details. It has no password: everybody in the clinic's network who knows the address can call numbers, so keep patients on a separate guest Wi-Fi. Addresses outside the local network are refused.

## Google Drive integration (optional)

1. Create an OAuth 2.0 *Desktop app* client in Google Cloud Console with the Drive API enabled.
2. Save the downloaded client secret as `google-oauth-credentials.json` in the working directory.
3. Set `google.drive.enabled=true`. On the first start, a browser window opens for consent and the token is cached in `tokens/`.

If Drive is unavailable, the server still starts and runs without it. The dashboard shows the Drive status, with buttons to retry the connection or back up the database. `google-oauth-credentials.json` and `tokens/` are git-ignored, so never commit them.

## Print templates

The report layouts live in `src/main/resources/print_forms/`:

| File | Used for |
|---|---|
| `ultrasoundresult.jrxml` / `ultrasoundresult_potrait.jrxml` | Ultrasound result (landscape / portrait) |
| `medserinvoice.jrxml` / `medserinvoice_A5.jrxml` | Medicine + service invoice (A4 / A5) |
| `prenatalcheckup.jrxml` | Prenatal check-up form for an employer (**Phiếu khám thai**); what is typed in its window is only printed, not saved |

You can edit them with **Jaspersoft Studio**. Times New Roman is bundled as a JasperReports font extension so Vietnamese text renders correctly in PDFs.

<p align="center"><img src="docs/screenshots/jasper-template-design.jpg" width="720" alt="Editing the invoice template in Jaspersoft Studio"></p>

## Deployment and updates

Each clinic PC has one folder with `bsk.jar`, `client.jar`, `server.jar`, `lib/`, `config/`, the version files and these scripts:

| Script | Who uses it | What it does |
|---|---|---|
| `start_client.bat` / `start_server.bat` | Everybody, every day (desktop shortcut) | Installs a new version if there is one, then starts the program. Add `rollback` to go back to the previous version (see [Rolling back](#rolling-back)). |

`bsk_update.ps1` reads `bsk-manifest.json` from the **latest GitHub release**. The manifest lists every file with its SHA-256, so the PC only downloads files that changed: usually just `bsk.jar` (~7 MB). Dependency JARs are downloaded from Maven Central, and only when a dependency changes. Every download is checked against its SHA-256, and files are only replaced once all of them have downloaded. The replaced files go to `update_backup/`, which holds only the last version: the older backup is deleted once the new version is in place.

The program always starts, even if updating is not possible: with no internet, a failed download, or the files in use (for example, the client on the server PC while the server runs), it starts the installed version. Each run is logged in `logs/update.log`.

### Publishing a release

Double-click `make_release.bat`. It asks for the version and what changed, builds, and opens the files and the GitHub page. The same from a terminal:

```powershell
powershell -ExecutionPolicy Bypass -File tools\make_release.ps1 -Version 1.6.0 -Notes "What changed"
```

This builds `target/release`, writes `bsk-manifest.json` and checks that every dependency can be downloaded from Maven Central. Then create a GitHub release with tag `v1.6.0`, published as **Latest** (not a draft or pre-release), and upload the seven files the script lists: `bsk.jar`, `client.jar`, `server.jar`, `bsk_update.ps1`, `bsk-manifest.json`, `start_client.bat` and `start_server.bat`. The version comes from `bsk-manifest.json`, not from the tag, so build again for every new version. PCs pick it up the next time the program is started. The script also runs on macOS with PowerShell 7 (`pwsh`).

Update the server PC first, then the clients. When a packet change would break a client or server that does not have it, raise `Protocol.VERSION` (`src/main/java/BsK/common/Protocol.java`): mismatched clients are then told to update instead of failing in the middle of a visit.

To test a release before the clinic gets it, publish it as a **pre-release** and point a separate test folder at it:

```bat
set BSK_MANIFEST_URL=https://github.com/lds217/BSK-All-in-One-Clinic-Management-System/releases/download/v1.6.0/bsk-manifest.json
start_client.bat
```

### Rolling back

- **All PCs:** mark the older release as **Latest** on GitHub. Each PC goes back the next time the program is started. This works for releases made with `make_release.ps1`.
- **One PC:** open a command window in the BSK folder and run `.\start_client.bat rollback` (or `.\start_server.bat rollback`). It offers to close the running BSK programs first. Daily starts then skip the version that was removed until a different one is released; to install it again anyway, delete `update_skip.txt`. Do not copy files out of `update_backup/` by hand: the next start would install the new version again.

A rollback does not undo database changes, so back up the database before a release that changes it. If the versions have a different `Protocol.VERSION`, roll back the server and all clients together.

### Moving an existing PC to the new updater (once per PC)

PCs that still have the old single `client.jar` / `server.jar` (~650 MB) need one manual step:

1. Copy `bsk_update.ps1` and `start_client.bat` (or `start_server.bat` on the server PC) into the BSK folder. They are in `target/release` after `make_release.ps1`; attach them to the first release so they can be downloaded on the PC. Delete the old `update_*.bat` and `update_*_script.ps1` files.
2. Close BSK and run `start_client.bat` (or `start_server.bat`). It downloads the full installation once (~160 MB) and keeps the old JAR in `update_backup/`.
3. Point the desktop shortcut at `start_client.bat` (or `start_server.bat`). On the server PC, a shortcut in `shell:startup` makes the server start and update with Windows.

## Project layout

```
src/main/java/BsK/
├── server/                 Server entry point, dashboard, Netty handler, DB pool,
│   ├── security/           password hashing + account bootstrap
│   └── service/            Google Drive (OAuth) service
├── client/                 Client entry point, LocalStorage (session/config state)
│   ├── network/            WebSocket client, connection manager, response routing
│   └── ui/component/       Swing pages: Landing, Login, Dashboard, CheckUp, QueueView,
│                           DataDialog (management + Excel), Settings, print dialogs
└── common/                 Shared entities, request/response packets, utilities
src/main/resources/         Fonts, icons, JasperReports templates, log4j2 config
config/config.properties    Runtime configuration
src/assembly/release.xml    Layout of target/release
tools/make_release.ps1      Builds a release and its update manifest
bsk_update.ps1              Updater used by start_*.bat on clinic PCs
```

## Authors

Made by **lds217** and **miti99**.
