# MavReserve

**INSY 4325-004 · Group 4 · Farhan Munir and Shadman Rahman**

**Online:** [github.com/shadman-sketch/mavreserve](https://github.com/shadman-sketch/mavreserve) · **Submitted version:** [v1.2.1](https://github.com/shadman-sketch/mavreserve/releases/tag/v1.2.1) ([source at v1.2.1](https://github.com/shadman-sketch/mavreserve/tree/v1.2.1))

The GitHub link provides the source code and setup instructions. The desktop app runs locally with a compatible JDK and JavaFX setup.

MavReserve is a desktop app for booking University Center rooms at UTA. A student organization officer searches for a free room, requests it with the event's setup and AV needs, and a facility coordinator approves or denies it. The system blocks double bookings and closed rooms, and each approval generates a printable work order for the coordinator to hand to the setup crew.

It is written in **Java with JavaFX**, and stores its data in an embedded **Apache Derby** SQL database (12 tables). The database is included in the project, so there is no database server to install.

### Quick start

1. Install a **JDK 17+** and download the **JavaFX SDK 21** (links in [What you need](#1-what-you-need)).
2. Download this project: **Code → Download ZIP** at the top of this page, then unzip it.
3. Run `./run.sh` (macOS/Linux) or `run.bat` (Windows) inside the folder.
4. Sign in with `officer@mavreserve.test` / `demo1234` ([all demo accounts](#3-demo-accounts)).

### Screenshots

| Find a room (time-aware search) | Request form (event + setup in one place) |
|---|---|
| ![Find a room](docs/screenshots/find-room.png) | ![Request form](docs/screenshots/request-form.png) |
| **Coordinator queue (conflicts flagged)** | **Resolve a conflict (double booking blocked)** |
| ![Request queue](docs/screenshots/request-queue.png) | ![Resolve a conflict](docs/screenshots/resolve-conflict.png) |
| **Master calendar (exact times)** | **Printable work order** |
| ![Master calendar](docs/screenshots/master-calendar.png) | ![Work order](docs/screenshots/work-order.png) |
| **Reports** | **Officer's reservations and notifications** |
| ![Reports](docs/screenshots/reports.png) | ![My reservations](docs/screenshots/my-reservations.png) |
| **Room closed after the request was filed** | |
| ![Review: room closed](docs/screenshots/review-room-closed.png) | |

---

## 1. What you need

| Software | Version | Where to get it | Notes |
|---|---|---|---|
| Java JDK | 17 or newer (21 recommended) | <https://adoptium.net> | Check with `java -version` and `javac -version` |
| JavaFX SDK | 11 or newer; 21 (LTS) recommended | <https://gluonhq.com/products/javafx/> | Choose **SDK**, your OS and chip. On an Apple Silicon Mac choose **aarch64**; on an Intel Mac or Windows PC choose **x64** |
| Apache Derby | 10.14.2.0 | Already included: `lib/derby-10.14.2.0.jar` | Nothing to install |

**Tested setup:** the recorded test run ([`tests/results/test-results.txt`](tests/results/test-results.txt)) used OpenJDK 21 with JavaFX 11.0.11 on Linux. The code only uses JavaFX APIs that exist in 11, and JavaFX 21 is the current long-term release, so it is the recommended download, but no run with JavaFX 21, macOS or Windows has been recorded yet.

Unzip the JavaFX SDK somewhere easy, such as your home folder or Downloads. The run scripts look in those places automatically.

Once the JDK and JavaFX SDK are installed, no internet connection, account or server is needed to run the app.

---

## 2. Run it

Pick **one** of the four ways below.

### A. macOS or Linux (Terminal)

```bash
cd path/to/MavReserve
chmod +x run.sh           # first time only
./run.sh                  # finds javafx-sdk* in your home, Downloads or Desktop folder
```

If the JavaFX SDK is somewhere else, give its folder:

```bash
./run.sh /path/to/javafx-sdk-21.0.5
```

### B. Windows (Command Prompt)

```bat
cd path\to\MavReserve
run.bat
```

Or give the SDK folder: `run.bat C:\path\to\javafx-sdk-21.0.5`. You can also double-click `run.bat` in File Explorer.

Both scripts compile the code into `build/` and start the app. The first start creates the database and loads the demo data, which takes a few seconds.

### C. Eclipse (without Maven)

1. **File → New → Java Project.** Name it `MavReserve`, untick **Use default location**, and choose the unzipped `MavReserve` folder. Click **Next**.
2. On the **Source** tab, remove `src` if Eclipse added it, then add the folders **`src/main/java`** and **`src/main/resources`** as source folders.
3. On the **Libraries** tab:
   - select **Modulepath → Add External JARs…** and add every `.jar` in `javafx-sdk-21.x.x/lib`;
   - select **Classpath → Add JARs…** and add `MavReserve/lib/derby-10.14.2.0.jar`.
4. Click **Finish**.
5. Open `src/main/java/edu/uta/mavreserve/Main.java`, then **Run → Run Configurations… → Java Application → Main → Arguments**. Under **VM arguments** enter (with your own SDK path):

   ```
   --module-path "/path/to/javafx-sdk-21.0.5/lib" --add-modules javafx.controls
   ```

6. Click **Run**.

### D. Maven, IntelliJ IDEA, or Eclipse with Maven

The project includes a `pom.xml`, so Maven downloads JavaFX and Derby itself (internet needed the first time).

- Command line: `mvn javafx:run`
- IntelliJ IDEA: **File → Open** the `MavReserve` folder, then run `edu.uta.mavreserve.Main`.
- Eclipse: **File → Import → Maven → Existing Maven Projects**, choose the folder, then right-click `Main.java` → **Run As → Java Application**.

---

## 3. Demo accounts

All passwords are **`demo1234`**. The sign-in screen starts filled in with the officer account.

| Email | Role | What they can do |
|---|---|---|
| officer@mavreserve.test | Org officer (Farhan M., Bangladesh Student Organization) | Find a room, request it, see and cancel own reservations, master calendar |
| acm@mavreserve.test | Org officer (M. Okafor, ACM Student Chapter) | Same as above, for a second organization |
| coordinator@mavreserve.test | Facility coordinator (J. Alvarez) | Request queue, review and resolve conflicts, approve or deny, work orders, calendar, reports |
| admin@mavreserve.test | System administrator (S. Rahman) | Reports, all reservations, work orders, calendar |
| student@mavreserve.test | Student (T. Nguyen) | Master calendar |

The demo bookings are dated the day after the database is created, that is, the day after the first launch or the last reset, and they keep that date afterwards. If that day has passed, click **Reset demo data (demo build only)** on the sign-in screen or run with `--reset` to move them to tomorrow again.

---

## 4. Demo walkthrough (about 3 minutes)

1. **Sign in** as the officer. **Find a room** opens with tomorrow, 10:00 AM to 12:00 PM, 50 people. The Rio Grande Ballroom shows **Booked** and says which booking it conflicts with. San Saba shows **Too small**.
2. Change the time to 9:00 PM to 10:00 PM and search again. The ballroom is now available: back-to-back bookings do not conflict.
3. Search 10:00 AM to 12:00 PM again, click **Request this room** on Guadalupe Room 200, fill in the event and the setup, and **Submit request**. You get a reference number.
4. **Sign out**, then sign in as the coordinator. In the **Request queue**, Hackathon Kickoff is flagged **Conflict**.
5. Click **Review**, then **Approve**. The system refuses, because the ballroom is already approved for that time. Choose **Palo Duro Lounge** from the alternates and approve again.
6. Approve the officer's request, then open the **Master calendar**, the request's **Work order** (it can be printed), and **Reports**.
7. Sign in as the officer again: **My reservations** shows the approval notification.

To start the demo again from scratch, click **Reset demo data** on the sign-in screen, or start the app with `--reset` (`./run.sh --reset` or `run.bat --reset`).

---

## 5. How the code is organized

The layers match our architecture diagram: screens call services, services work on entities, and entities map to tables.

```
MavReserve/
├── README.md                     this file
├── docs/screenshots/             screenshots used in this README
├── docs/diagrams/                class diagram and database diagram
├── tests/                        automated tests and their saved results
├── run.sh / run.bat              build and run (macOS/Linux, Windows)
├── run-tests.sh / run-tests.bat  run the automated tests
├── pom.xml                       optional Maven build
├── lib/derby-10.14.2.0.jar       embedded SQL database (Apache License 2.0)
└── src/main/
    ├── java/edu/uta/mavreserve/
    │   ├── Main.java             entry point
    │   ├── MavReserveApp.java    JavaFX application: opens the database and the window
    │   ├── Fmt.java              date and time formats
    │   ├── ui/                   UI layer: one class per screen
    │   │   ├── AppShell.java         top bar, role-based menu, screen switching
    │   │   ├── LoginView.java        sign in (FR2)
    │   │   ├── FindRoomView.java     time-aware room search (FR6, FR7)
    │   │   ├── RequestFormView.java  event + setup request (FR9, FR10, FR14)
    │   │   ├── MyReservationsView.java   officer's reservations, notifications, cancel (FR12, FR13)
    │   │   ├── RequestQueueView.java     coordinator queue with conflict flags (FR15)
    │   │   ├── ReviewView.java       resolve a conflict, approve or deny (FR11, FR16, FR17)
    │   │   ├── WorkOrderView.java    printable work order (FR18)
    │   │   ├── MasterCalendarView.java   every room, one day, exact times (FR8)
    │   │   ├── ReportsView.java      counts, decision turnaround, utilization chart (FR22)
    │   │   └── Ui.java               shared styling helpers
    │   ├── service/              service layer: the business rules
    │   │   ├── AuthService.java          sign-in, PBKDF2 password hashing, role checks (FR1-FR5)
    │   │   ├── ConflictChecker.java      the overlap rule, closures, alternate rooms (FR11)
    │   │   ├── ReservationService.java   search, request, approve, deny, cancel, work orders
    │   │   ├── NotificationService.java  in-app notifications (FR14)
    │   │   ├── ReportGenerator.java      reports (FR22)
    │   │   └── ServiceException.java     a broken rule, shown to the user
    │   ├── model/                entity layer: the 11 classes from the class diagram
    │   │   User, Organization, Room, Equipment, RoomClosure, Reservation,
    │   │   SetupRequest, WorkOrder, Notification, Event, Rsvp
    │   └── db/Database.java      persistence: Derby connection, schema, demo data
    └── resources/edu/uta/mavreserve/
        ├── schema.sql            the 12 tables (SQL DDL)
        └── mavreserve.css        JavaFX styling
```

### Class diagram

Five service classes hold the rules; eleven entity classes hold the data. Role and Status are enumerations.

![Class diagram](docs/diagrams/class_diagram.png)

### The conflict rule

Two bookings overlap when each one starts before the other ends:

```
existing.start_time < new.end_time  AND  existing.end_time > new.start_time
```

It lives in one method, `ConflictChecker.checkConflict`. Room search, request submission, the queue's conflict flag, approval and the alternate-room list all use it, so a booking that ends at 2:00 PM and one that starts at 2:00 PM do not conflict.

### Booking policy

- **Only an approved booking holds a room.** Search shows the room as **Booked**, and submission and approval are refused.
- **A pending request does not hold the room.** Search shows the room as **Requested** and still lets another officer request it. Competing requests are both flagged in the coordinator's queue, and the coordinator approves one; the other can then only be moved to an alternate room or denied.
- **A closed room is never booked.** Closures are checked at search, at submission and again at approval, so a room that closes after a request is filed cannot be approved. The queue flags such a request as **Room closed**, and its review screen shows the closure reason with the open alternate rooms already offered, so the coordinator can move it or deny it. Closed rooms are never offered as alternates.
- **Decision notes** (approval notes and denial reasons) are limited to 400 characters so the notification that quotes them always fits.

---

## 6. The database

- **Engine:** Apache Derby 10.14, embedded. It runs inside the app, so there is no server, user name or password to set up.
- **Where the data is:** a `data/` folder created next to where the app is started (`data/mavreserve-db/`, plus Derby's log `data/derby.log`).
- **Schema:** `src/main/resources/edu/uta/mavreserve/schema.sql`. The app runs it once, on the first start, then loads the demo data.
- **Tables (12):** organizations, users, rooms, equipment, room_equipment, room_closures, reservations, setup_requests, work_orders, notifications, events, rsvps.
- **Reset:** delete the `data/` folder, click **Reset demo data (demo build only)** on the sign-in screen, or run with `--reset`. Reset is a demo control for graders, not a booking action, so it sits outside the role checks; a production build would remove it.
- Passwords are stored only as salted PBKDF2-SHA256 hashes.

![Database diagram: 12 tables](docs/diagrams/database_diagram.png)

---

## 7. Tests

Two automated test programs are in `tests/`. They use their own data folders under `build/`, so they never touch your demo data.

| Test | What it checks | Run it |
|---|---|---|
| `tests/ServiceTest.java` | 59 business-rule checks: sign-in and roles, room search, the conflict rule (including back-to-back bookings), capacity and lead-time limits, the double-booking block, the booking policy for competing pending requests, rooms that close after a request is filed (flagged in the queue, with alternates offered), alternate rooms, approve, deny, the 400-character note limit, cancel, notifications, work orders, reports, and data surviving a restart and a reset | `./run-tests.sh` or `run-tests.bat` |
| `tests/edu/uta/mavreserve/ui/UiTour.java` | Opens the real JavaFX window and clicks through the whole demo (officer request, coordinator conflict resolution, calendar, work order, reports, a room that closes after a request is filed, admin and student views), checking what each screen shows and saving a screenshot of each to `build/ui-tour/` | `./run-tests.sh --ui` or `run-tests.bat --ui` |

The output of the last full run is saved in [`tests/results/test-results.txt`](tests/results/test-results.txt): all 59 checks passed and the walkthrough completed, including approving a request out of a room that closed after it was filed (OpenJDK 21, JavaFX 11.0.11, Linux, virtual display). To record a run on your own machine: `./run-tests.sh --ui 2>&1 | tee my-test-run.txt`.

---

## 8. Troubleshooting

| Problem | Fix |
|---|---|
| `JavaFX SDK not found` | Download the SDK (not jmods) from gluonhq.com and pass its folder: `./run.sh ~/Downloads/javafx-sdk-21.0.5` |
| `javac: command not found` / `'javac' is not recognized` | Install a JDK (not just a JRE) from adoptium.net, then open a new terminal |
| `Error: JavaFX runtime components are missing` | The VM arguments are missing. Add `--module-path ".../javafx-sdk-21.x.x/lib" --add-modules javafx.controls` (see 2C) |
| `class file version 61` / `UnsupportedClassVersionError` | Your Java is older than 17. Install JDK 21 |
| macOS: `./run.sh: Permission denied` | Run `chmod +x run.sh` once |
| macOS: the app crashes right away on an M1/M2/M3/M4 Mac | You have the x64 JavaFX SDK. Download the **aarch64** SDK |
| `Could not open the MavReserve database` | Another copy of MavReserve is already open from the same folder. Close it and try again |
