# Lab coverage (Lab 1 to Lab 12)

Where to point during the viva. Paths are under `app/src/main/`.

| Lab | Requirement | Where it is in WorkBalance |
| --- | --- | --- |
| 1 & 2 | OOP model classes, ArrayList/HashMap, try-catch | `Employee.java` (constructors, getters, setters), `CloudProfile.java`; `EmployeeDao.java` (ArrayList in `all()`, HashMap in `headcount()`); try-catch around database and Firebase calls in `Database.java`, `Cloud.java`, `EmployeeDetailActivity.java` |
| 3 | Project structure, XML layouts, TextView/EditText/Button, findViewById, setOnClickListener, Toast | `res/layout/*.xml`; `Screen.java` (`field`, `button`, `toast`); every screen shows Toasts |
| 4 | ImageView local and Glide online, Intent navigation, lifecycle, wave UI | Local vectors in `res/drawable`; Glide avatars in `Images.java` (list, detail and profile); `WaveView.java` on the splash and role screens; `MainActivity.onResume()` refreshes the notification bell |
| 5 | Splash, launcher icon, Intent data, SignUp and SignIn | `SignUpActivity.java` creates an Employee account with validation; `MainActivity.signIn()` validates login; `SplashActivity.java` animates and passes Intent extras; `MainActivity.startSession()` reads extras; `mipmap-*/ic_launcher` contains the custom icon |
| 6 | BottomNavigationView and 3+ fragments with FragmentManager | `activity_main.xml` (`bottom_nav`), `res/menu/bottom_nav.xml`, `PageFragment` and its five subclasses, `MainActivity.switchTo()` |
| 7 | RecyclerView, CardView, ScrollView | `EmployeeAdapter.java`, `res/layout/employee_row.xml` (CardView), `CloudProfileAdapter.java`; ScrollView in `fragment_page.xml` and detail screen |
| 8 | Intent passing and SharedPreferences | `MainActivity.openDetail()` sends the record, `EmployeeDetailActivity` reads it; `Session.java` stores the session and settings (Profile & settings tab) |
| 9 | Firebase Realtime Database | `FeedbackActivity.java` (feedback with live listener), `Cloud.logActivity()` (sign-in/out activity log) |
| 10 | Firestore, EditText data saved and read back, addSnapshotListener | `CloudProfilesActivity.java` (`addSnapshotListener`, add/edit dialog) |
| 11 | Firebase Authentication, auth-state check, logout, profile in Firestore | `Cloud.signIn()` (sign-in, automatic registration, `users/{uid}` profile), `SplashActivity.next()` (auth-state check), `MainActivity.signOut()` |
| 12 | Firestore CRUD, AlertDialog before delete, search or sort | `CloudProfilesActivity.java`: create, read, update, delete with confirmation, search box, Firestore `orderBy` sort spinner |

SQLite CRUD (A2): employees. Employee self-registration is available from the role-selection screen in `SignUpActivity.java`. Create/Update in `Coverage.profile()`, Read in `Coverage.directory()` and `EmployeeDetailActivity`, Delete in `EmployeeDao.delete()` behind an AlertDialog (`Screen.confirm()`).
