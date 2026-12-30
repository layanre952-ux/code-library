MainActivity.java 
​
import android.content.ContentValues; // Holds values to insert or update in the database
import android.content.Context; // App context, required by the database
import android.content.SharedPreferences; // Saves the dark mode choice
import android.database.Cursor; // Reads query results
import android.database.sqlite.SQLiteDatabase; // SQLite database
import android.database.sqlite.SQLiteOpenHelper; // Creates and opens the database
import android.graphics.Color; // Colors
import android.graphics.drawable.ColorDrawable; // Reads background colors for dark mode
import android.os.Bundle; // Saved screen state
import android.view.Gravity; // Positions the dark mode button
import android.view.View; // Base UI class
import android.view.ViewGroup; // Layouts that contain other views
import android.widget.Button; // Buttons
import android.widget.EditText; // Borrower name input
import android.widget.FrameLayout; // Places the button if there is no header
import android.widget.LinearLayout; // The header layout
import android.widget.TextView; // Text on the screen
import android.widget.Toast; // Short pop-up message
​
import androidx.appcompat.app.AppCompatActivity; // Base class for the activity
​
import java.text.SimpleDateFormat; // Formats the date
import java.util.Calendar; // Calculates the due date
import java.util.Date; // Today's date
import java.util.Locale; // Date language (English)
​
public class MainActivity extends AppCompatActivity {
​
    private String EQUIPMENT = "";
    // الأجهزة المسجلة
    private final java.util.List<String> DEVICES = java.util.Arrays.asList(
            "phone01", "phone02", "phone03", "phone04", "phone05", "phone06",
            "tablet01", "tablet02", "tablet03", "tablet04");
    private DeviceDatabase database;
    private boolean isAvailable = true; // حالة الجهاز
​
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        database = new DeviceDatabase(this);
        showScannerScreen();
    }
​
    // 1. Load Scanner Screen (activity_main.xml)
    private void showScannerScreen() {
        setContentView(R.layout.activity_main);
        applyDarkMode();
        addDarkButton(this::showScannerScreen);
​
        findViewById(R.id.btnStartScan).setOnClickListener(v -> {
            Toast.makeText(this, "Equipment Scanned Successfully", Toast.LENGTH_SHORT).show();
​
            // Loading time
            long start = android.os.SystemClock.elapsedRealtime();
            showDetailsScreen();
            android.util.Log.d("TrackMe", "Details screen loaded in "
                    + (android.os.SystemClock.elapsedRealtime() - start) + " ms");
        });
    }
​
    // 2. Load Details Screen (activity_details.xml)
    private void showDetailsScreen() {
        setContentView(R.layout.activity_details);
​
        TextView tvEquipmentName = findViewById(R.id.tvEquipmentName);
        // "Phone 01" في XML تصير "phone01" مثل البيانات
        EQUIPMENT = tvEquipmentName.getText().toString().replace(" ", "").toLowerCase(Locale.ENGLISH);
​
        TextView tvCurrentDate = findViewById(R.id.tvCurrentDate);
        EditText etBorrowerName = findViewById(R.id.etBorrowerName);
        TextView tvAlertContent = findViewById(R.id.tvAlertContent);
        TextView tvStatus = findViewById(R.id.tvStatus);
        Button btnSignOut = findViewById(R.id.btnSignOut);
        Button btnCheckIn = findViewById(R.id.btnCheckIn);
​
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        tvCurrentDate.setText(currentDate);
​
        // نقرأ الحالة من قاعدة البيانات
        isAvailable = !database.isOut(EQUIPMENT);
        updateStatus(tvStatus, btnSignOut, btnCheckIn);
​
        // إذا الجهاز غير مسجل
        if (!DEVICES.contains(EQUIPMENT)) {
            tvEquipmentName.setText("Equipment not found");
            tvEquipmentName.setTextColor(Color.RED);
            tvStatus.setText("-");
            etBorrowerName.setEnabled(false);
            btnSignOut.setEnabled(false);
            btnSignOut.setAlpha(0.4f);
            btnCheckIn.setEnabled(false);
            btnCheckIn.setAlpha(0.4f);
        }
​
        btnSignOut.setOnClickListener(v -> {
            String borrower = etBorrowerName.getText().toString().trim();
            if (!borrower.isEmpty()) {
                // موعد الإرجاع بعد شهرين
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.MONTH, 2);
                String dueDate = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(calendar.getTime());
​
                database.signOut(EQUIPMENT, borrower, currentDate);
​
                String msg = "Success!\nBorrower: " + borrower + "\nDue date: " + dueDate;
                tvAlertContent.setText(msg);
                tvAlertContent.setVisibility(View.VISIBLE);
​
                isAvailable = false;
                updateStatus(tvStatus, btnSignOut, btnCheckIn);
            } else {
                Toast.makeText(this, "Please enter borrower name", Toast.LENGTH_SHORT).show();
            }
        });
​
        btnCheckIn.setOnClickListener(v -> {
            tvAlertContent.setText("Success: " + EQUIPMENT + " checked in on " + currentDate);
            tvAlertContent.setVisibility(View.VISIBLE);
            etBorrowerName.setText("");
​
            database.checkIn(EQUIPMENT, currentDate);
​
            isAvailable = true;
            updateStatus(tvStatus, btnSignOut, btnCheckIn);
        });
​
        findViewById(R.id.btnViewQuery).setOnClickListener(v -> showQueryScreen());
        applyDarkMode();
        addDarkButton(this::showDetailsScreen);
    }
​
    // 3. Load Query Screen (activity_query.xml)
    private void showQueryScreen() {
        setContentView(R.layout.activity_query);
​
        // الاستعلامات الثلاثة تطلع أول ما تفتح الصفحة
        ((TextView) findViewById(R.id.tvQuery1)).setText(database.query1());
        ((TextView) findViewById(R.id.tvQuery2)).setText(database.query2());
        ((TextView) findViewById(R.id.tvQuery3)).setText(database.query3());
​
        // الاستعلام الرابع: المستخدم يكتب اسم الجهاز
        EditText etDevice = findViewById(R.id.etDevice);
        TextView tvQuery4 = findViewById(R.id.tvQuery4);
        findViewById(R.id.btnEnter).setOnClickListener(v -> {
            String typed = etDevice.getText().toString().replace(" ", "");
            String result = "Equipment not found";
            for (String device : DEVICES) {
                if (device.equalsIgnoreCase(typed)) {
                    String history = database.getHistory(device);
                    result = history.isEmpty() ? "No records for " + device : history;
                }
            }
            tvQuery4.setText(result);
        });
​
        findViewById(R.id.btnBackToScanner).setOnClickListener(v -> showScannerScreen());
        applyDarkMode();
        addDarkButton(this::showQueryScreen);
    }
​
    // تحديث نص الحالة ولونها وتفعيل الأزرار
    private void updateStatus(TextView tvStatus, Button btnSignOut, Button btnCheckIn) {
        tvStatus.setText(isAvailable ? "Available" : "Not Available");
        tvStatus.setTextColor(Color.parseColor(isAvailable ? "#059669" : "#DC2626"));
​
        btnSignOut.setEnabled(isAvailable);
        btnSignOut.setAlpha(isAvailable ? 1f : 0.4f);
        btnCheckIn.setEnabled(!isAvailable);
        btnCheckIn.setAlpha(isAvailable ? 0.4f : 1f);
    }
​
    // زر الدارك مود في الهيدر، والعنوان على اليسار
    private void addDarkButton(Runnable refresh) {
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        boolean dark = prefs.getBoolean("dark", false);
        int size = (int) (56 * getResources().getDisplayMetrics().density);
​
        Button button = new Button(this);
        button.setText(dark ? "\u2600\uFE0E" : "\u263E\uFE0E"); // شمس أو قمر
        button.setTextSize(34);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(Color.TRANSPARENT); // بدون خلفية رمادية
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(dark ? "Turn off dark mode" : "Turn on dark mode");
        button.setOnClickListener(v -> {
            prefs.edit().putBoolean("dark", !dark).apply();
            refresh.run();
        });
​
        // الهيدر هو أول عنصر في الشاشة
        ViewGroup content = findViewById(android.R.id.content);
        View root = content.getChildAt(0);
        View header = root instanceof ViewGroup ? ((ViewGroup) root).getChildAt(0) : null;
​
        if (header instanceof LinearLayout
                && ((LinearLayout) header).getOrientation() == LinearLayout.HORIZONTAL) {
            LinearLayout bar = (LinearLayout) header;
            bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            // مساحة فاضية تدف الأيقونة لآخر الهيدر
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
            bar.addView(button, new LinearLayout.LayoutParams(size, size));
        } else {
            addContentView(button, new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.RIGHT));
        }
    }
​
    // تطبيق الدارك مود على الشاشة الحالية
    private void applyDarkMode() {
        boolean dark = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("dark", false);
        View root = findViewById(android.R.id.content);
        styleView(root, dark);
        root.setBackgroundColor(dark ? Color.parseColor("#0F172A") : Color.TRANSPARENT);
    }
​
    private void styleView(View view, boolean dark) {
        if (dark && view.getBackground() instanceof ColorDrawable) {
            int bg = ((ColorDrawable) view.getBackground()).getColor();
            double brightness = 0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg);
            if (Color.alpha(bg) > 0 && brightness > 200) {
                view.setBackgroundColor(Color.parseColor(view instanceof TextView ? "#1E293B" : "#0F172A"));
            }
        }
​
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            if (dark && !(view instanceof Button)) {
                float[] hsv = new float[3];
                Color.colorToHSV(text.getCurrentTextColor(), hsv);
                // نخلي الألوان القوية (الأخضر والأحمر) مثل ما هي
                if (hsv[1] < 0.7f) {
                    text.setTextColor(Color.parseColor("#F1F5F9"));
                }
                text.setHintTextColor(Color.parseColor("#94A3B8"));
            }
        }
​
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleView(group.getChildAt(i), dark);
            }
        }
    }
}
​
// قاعدة بيانات SQLite
class DeviceDatabase extends SQLiteOpenHelper {
​
    DeviceDatabase(Context context) {
        super(context, "trackme3.db", null, 1);
    }
​
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE userlist ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "Firstname TEXT, Surname TEXT, Equipment TEXT, "
                + "`date borrowed` TEXT, `length of loan (in months)` INTEGER, "
                + "`date returned` TEXT, status TEXT)");
​
        // البيانات
        String insert = "INSERT INTO userlist (Firstname, Surname, Equipment, "
                + "`date borrowed`, `length of loan (in months)`, `date returned`, status) VALUES ";
        db.execSQL(insert + "('Gafar', 'Shamoon', 'phone01', '2026-03-01', 4, '2026-04-14', 'returned')");
        db.execSQL(insert + "('Kamal', 'Totah', 'phone02', '2026-03-12', 4, NULL, 'out')");
        db.execSQL(insert + "('Zahra', 'Fakhoury', 'tablet01', '2026-03-13', 2, '2026-03-31', 'returned')");
        db.execSQL(insert + "('Bayan', 'Maalouf', 'tablet02', '2026-03-14', 2, '2026-04-02', 'returned')");
        db.execSQL(insert + "('Nadia', 'Nazari', 'phone03', '2026-03-19', 1, NULL, 'out')");
        db.execSQL(insert + "('Saad', 'Mifsud', 'tablet03', '2026-03-21', 1, '2026-03-24', 'returned')");
        db.execSQL(insert + "('Betul', 'Dagher', 'tablet04', '2026-03-22', 1, NULL, 'out')");
        db.execSQL(insert + "('Nura', 'Nassar', 'phone04', '2026-04-04', 2, NULL, 'out')");
        db.execSQL(insert + "('Abdul', 'Haddad', 'phone05', '2026-04-05', 1, NULL, 'out')");
        db.execSQL(insert + "('Faizah', 'Basara', 'phone06', '2026-04-12', 1, NULL, 'out')");
    }
​
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }
​
    // Query 1: من كان معه tablet02 بتاريخ 1 أبريل
    String query1() {
        return run("SELECT Firstname, Surname FROM userlist "
                + "WHERE Equipment = 'tablet02' AND `date borrowed` <= '2026-04-01' "
                + "AND (`date returned` > '2026-04-01' OR `date returned` IS NULL)");
    }
​
    // Query 2: الأجهزة المستعارة بتاريخ 1 مايو
    String query2() {
        return run("SELECT DISTINCT Equipment FROM userlist "
                + "WHERE `date borrowed` <= '2026-05-01' "
                + "AND (`date returned` > '2026-05-01' OR `date returned` IS NULL)");
    }
​
    // Query 3: الأجهزة اللي موعد إرجاعها في يوليو 2026
    String query3() {
        return run("SELECT Equipment, Firstname, Surname, "
                + "date(`date borrowed`, '+' || `length of loan (in months)` || ' months') AS Date_Due "
                + "FROM userlist WHERE strftime('%Y-%m', Date_Due) = '2026-07' "
                + "ORDER BY Date_Due");
    }
​
    // يشغل الاستعلام ويحول النتيجة إلى نص
    private String run(String sql) {
        StringBuilder result = new StringBuilder();
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        while (c.moveToNext()) {
            for (int i = 0; i < c.getColumnCount(); i++) {
                if (i > 0) result.append(" ");
                result.append(c.getString(i));
            }
            result.append("\n");
        }
        c.close();
        return result.length() == 0 ? "No results" : result.toString().trim();
    }
​
    // هل الجهاز مستعار الحين؟
    boolean isOut(String equipment) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM userlist WHERE Equipment = ? AND `date returned` IS NULL",
                new String[]{equipment});
        boolean out = c.moveToFirst();
        c.close();
        return out;
    }
​
    void signOut(String equipment, String borrower, String borrowed) {
        String[] name = borrower.split("\\s+", 2);
        ContentValues values = new ContentValues();
        values.put("Firstname", name[0]);
        values.put("Surname", name.length > 1 ? name[1] : "");
        values.put("Equipment", equipment);
        values.put("`date borrowed`", borrowed);
        values.put("`length of loan (in months)`", 2);
        values.put("status", "out");
        getWritableDatabase().insertOrThrow("userlist", null, values);
    }
​
    void checkIn(String equipment, String returned) {
        ContentValues values = new ContentValues();
        values.put("`date returned`", returned);
        values.put("status", "returned");
        getWritableDatabase().update("userlist", values,
                "Equipment = ? AND `date returned` IS NULL", new String[]{equipment});
    }
​
    // Query 4: سجل جهاز معين
    String getHistory(String equipment) {
        StringBuilder result = new StringBuilder();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT Firstname, Surname, `date borrowed`, `date returned` "
                        + "FROM userlist WHERE Equipment = ? ORDER BY id",
                new String[]{equipment});
        while (c.moveToNext()) {
            result.append("• ").append(c.getString(0)).append(" ").append(c.getString(1))
                    .append(" (").append(c.getString(2)).append(")");
            result.append(c.isNull(3) ? " - Out" : "\n  Returned: " + c.getString(3));
            result.append("\n");
        }
        c.close();
        return result.toString().trim();
    }
}
​
​
​


​
only for screen shots the import
​

build.gradle.kts (Module :app)
​
implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
​
​
package com.example.myapplication;
​
import android.content.ContentValues; // Holds values to insert or update in the database
import android.content.Context; // App context, required by the database
import android.content.SharedPreferences; // Saves the dark mode choice
import android.database.Cursor; // Reads query results
import android.database.sqlite.SQLiteDatabase; // SQLite database
import android.database.sqlite.SQLiteOpenHelper; // Creates and opens the database
import android.graphics.Color; // Colors
import android.graphics.drawable.ColorDrawable; // Reads background colors for dark mode
import android.os.Bundle; // Saved screen state
import android.os.SystemClock; // Measures loading time
import android.util.Log; // Writes to Logcat
import android.view.Gravity; // Positions the dark mode button
import android.view.View; // Base UI class
import android.view.ViewGroup; // Layouts that contain other views
import android.widget.Button; // Buttons
import android.widget.EditText; // Borrower name input
import android.widget.FrameLayout; // Places the button if there is no header
import android.widget.LinearLayout; // The header layout
import android.widget.TextView; // Text on the screen
import android.widget.Toast; // Short pop-up message
​
import androidx.appcompat.app.AppCompatActivity; // Base class for the activity
​
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning; // QR code scanner
​
import java.text.SimpleDateFormat; // Formats the date
import java.util.Calendar; // Calculates the due date
import java.util.Date; // Today's date
import java.util.Locale; // Date language (English)
​
public class MainActivity extends AppCompatActivity {
​
    private String EQUIPMENT = "";
    // الأجهزة المسجلة
    private final java.util.List<String> DEVICES = java.util.Arrays.asList(
            "phone01", "phone02", "phone03", "phone04", "phone05", "phone06",
            "tablet01", "tablet02", "tablet03", "tablet04");
    private DeviceDatabase database;
    private boolean isAvailable = true; // حالة الجهاز
​
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        database = new DeviceDatabase(this);
        showScannerScreen();
    }
​
    // 1. Load Scanner Screen (activity_main.xml)
    private void showScannerScreen() {
        setContentView(R.layout.activity_main);
        applyDarkMode();
        addDarkButton(this::showScannerScreen);
​
        // زر السكان يفتح الكاميرا
        findViewById(R.id.btnStartScan).setOnClickListener(v -> startQrScan());
    }
​
    // QR code scanner
    private void startQrScan() {
        GmsBarcodeScanning.getClient(this).startScan()
                .addOnSuccessListener(barcode -> {
                    long start = SystemClock.elapsedRealtime();
                    showDetailsScreen();
                    Log.d("TrackMe", "Details screen loaded in "
                            + (SystemClock.elapsedRealtime() - start) + " ms");
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Scan failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
​
    // 2. Load Details Screen (activity_details.xml)
    private void showDetailsScreen() {
        setContentView(R.layout.activity_details);
​
        TextView tvEquipmentName = findViewById(R.id.tvEquipmentName);
        // "Phone 01" في XML تصير "phone01" مثل البيانات
        EQUIPMENT = tvEquipmentName.getText().toString().replace(" ", "").toLowerCase(Locale.ENGLISH);
​
        TextView tvCurrentDate = findViewById(R.id.tvCurrentDate);
        EditText etBorrowerName = findViewById(R.id.etBorrowerName);
        TextView tvAlertContent = findViewById(R.id.tvAlertContent);
        TextView tvStatus = findViewById(R.id.tvStatus);
        Button btnSignOut = findViewById(R.id.btnSignOut);
        Button btnCheckIn = findViewById(R.id.btnCheckIn);
​
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        tvCurrentDate.setText(currentDate);
​
        // نقرأ الحالة من قاعدة البيانات
        isAvailable = !database.isOut(EQUIPMENT);
        updateStatus(tvStatus, btnSignOut, btnCheckIn);
​
        // إذا الجهاز غير مسجل
        if (!DEVICES.contains(EQUIPMENT)) {
            tvEquipmentName.setText("Equipment not found");
            tvEquipmentName.setTextColor(Color.RED);
            tvStatus.setText("-");
            etBorrowerName.setEnabled(false);
            btnSignOut.setEnabled(false);
            btnSignOut.setAlpha(0.4f);
            btnCheckIn.setEnabled(false);
            btnCheckIn.setAlpha(0.4f);
        }
​
        btnSignOut.setOnClickListener(v -> {
            String borrower = etBorrowerName.getText().toString().trim();
            if (!borrower.isEmpty()) {
                // موعد الإرجاع بعد شهرين
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.MONTH, 2);
                String dueDate = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(calendar.getTime());
​
                database.signOut(EQUIPMENT, borrower, currentDate);
​
                String msg = "Success!\nBorrower: " + borrower + "\nDue date: " + dueDate;
                tvAlertContent.setText(msg);
                tvAlertContent.setVisibility(View.VISIBLE);
​
                isAvailable = false;
                updateStatus(tvStatus, btnSignOut, btnCheckIn);
            } else {
                Toast.makeText(this, "Please enter borrower name", Toast.LENGTH_SHORT).show();
            }
        });
​
        btnCheckIn.setOnClickListener(v -> {
            tvAlertContent.setText("Success: " + EQUIPMENT + " checked in on " + currentDate);
            tvAlertContent.setVisibility(View.VISIBLE);
            etBorrowerName.setText("");
​
            database.checkIn(EQUIPMENT, currentDate);
​
            isAvailable = true;
            updateStatus(tvStatus, btnSignOut, btnCheckIn);
        });
​
        findViewById(R.id.btnViewQuery).setOnClickListener(v -> showQueryScreen());
        applyDarkMode();
        addDarkButton(this::showDetailsScreen);
    }
​
    // 3. Load Query Screen (activity_query.xml)
    private void showQueryScreen() {
        setContentView(R.layout.activity_query);
​
        // الاستعلامات الثلاثة تطلع أول ما تفتح الصفحة
        ((TextView) findViewById(R.id.tvQuery1)).setText(database.query1());
        ((TextView) findViewById(R.id.tvQuery2)).setText(database.query2());
        ((TextView) findViewById(R.id.tvQuery3)).setText(database.query3());
​
        // الاستعلام الرابع: المستخدم يكتب اسم الجهاز
        EditText etDevice = findViewById(R.id.etDevice);
        TextView tvQuery4 = findViewById(R.id.tvQuery4);
        findViewById(R.id.btnEnter).setOnClickListener(v -> {
            String typed = etDevice.getText().toString().replace(" ", "");
            String result = "Equipment not found";
            for (String device : DEVICES) {
                if (device.equalsIgnoreCase(typed)) {
                    String history = database.getHistory(device);
                    result = history.isEmpty() ? "No records for " + device : history;
                }
            }
            tvQuery4.setText(result);
        });
​
        findViewById(R.id.btnBackToScanner).setOnClickListener(v -> showScannerScreen());
        applyDarkMode();
        addDarkButton(this::showQueryScreen);
    }
​
    // تحديث نص الحالة ولونها وتفعيل الأزرار
    private void updateStatus(TextView tvStatus, Button btnSignOut, Button btnCheckIn) {
        tvStatus.setText(isAvailable ? "Available" : "Not Available");
        tvStatus.setTextColor(Color.parseColor(isAvailable ? "#059669" : "#DC2626"));
​
        btnSignOut.setEnabled(isAvailable);
        btnSignOut.setAlpha(isAvailable ? 1f : 0.4f);
        btnCheckIn.setEnabled(!isAvailable);
        btnCheckIn.setAlpha(isAvailable ? 0.4f : 1f);
    }
​
    // زر الدارك مود في الهيدر، والعنوان على اليسار
    private void addDarkButton(Runnable refresh) {
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        boolean dark = prefs.getBoolean("dark", false);
        int size = (int) (56 * getResources().getDisplayMetrics().density);
​
        Button button = new Button(this);
        button.setText(dark ? "\u2600\uFE0E" : "\u263E\uFE0E"); // شمس أو قمر
        button.setTextSize(34);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(Color.TRANSPARENT); // بدون خلفية رمادية
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(dark ? "Turn off dark mode" : "Turn on dark mode");
        button.setOnClickListener(v -> {
            prefs.edit().putBoolean("dark", !dark).apply();
            refresh.run();
        });
​
        // الهيدر هو أول عنصر في الشاشة
        ViewGroup content = findViewById(android.R.id.content);
        View root = content.getChildAt(0);
        View header = root instanceof ViewGroup ? ((ViewGroup) root).getChildAt(0) : null;
​
        if (header instanceof LinearLayout
                && ((LinearLayout) header).getOrientation() == LinearLayout.HORIZONTAL) {
            LinearLayout bar = (LinearLayout) header;
            bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            // مساحة فاضية تدف الأيقونة لآخر الهيدر
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1));
            bar.addView(button, new LinearLayout.LayoutParams(size, size));
        } else {
            addContentView(button, new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.RIGHT));
        }
    }
​
    // تطبيق الدارك مود على الشاشة الحالية
    private void applyDarkMode() {
        boolean dark = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("dark", false);
        View root = findViewById(android.R.id.content);
        styleView(root, dark);
        root.setBackgroundColor(dark ? Color.parseColor("#0F172A") : Color.TRANSPARENT);
    }
​
    private void styleView(View view, boolean dark) {
        if (dark && view.getBackground() instanceof ColorDrawable) {
            int bg = ((ColorDrawable) view.getBackground()).getColor();
            double brightness = 0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg);
            if (Color.alpha(bg) > 0 && brightness > 200) {
                view.setBackgroundColor(Color.parseColor(view instanceof TextView ? "#1E293B" : "#0F172A"));
            }
        }
​
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            if (dark && !(view instanceof Button)) {
                float[] hsv = new float[3];
                Color.colorToHSV(text.getCurrentTextColor(), hsv);
                // نخلي الألوان القوية (الأخضر والأحمر) مثل ما هي
                if (hsv[1] < 0.7f) {
                    text.setTextColor(Color.parseColor("#F1F5F9"));
                }
                text.setHintTextColor(Color.parseColor("#94A3B8"));
            }
        }
​
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleView(group.getChildAt(i), dark);
            }
        }
    }
}
​
// قاعدة بيانات SQLite
class DeviceDatabase extends SQLiteOpenHelper {
​
    DeviceDatabase(Context context) {
        super(context, "trackme3.db", null, 1);
    }
​
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE userlist ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "Firstname TEXT, Surname TEXT, Equipment TEXT, "
                + "`date borrowed` TEXT, `length of loan (in months)` INTEGER, "
                + "`date returned` TEXT, status TEXT)");
​
        // البيانات
        String insert = "INSERT INTO userlist (Firstname, Surname, Equipment, "
                + "`date borrowed`, `length of loan (in months)`, `date returned`, status) VALUES ";
        db.execSQL(insert + "('Gafar', 'Shamoon', 'phone01', '2026-03-01', 4, '2026-04-14', 'returned')");
        db.execSQL(insert + "('Kamal', 'Totah', 'phone02', '2026-03-12', 4, NULL, 'out')");
        db.execSQL(insert + "('Zahra', 'Fakhoury', 'tablet01', '2026-03-13', 2, '2026-03-31', 'returned')");
        db.execSQL(insert + "('Bayan', 'Maalouf', 'tablet02', '2026-03-14', 2, '2026-04-02', 'returned')");
        db.execSQL(insert + "('Nadia', 'Nazari', 'phone03', '2026-03-19', 1, NULL, 'out')");
        db.execSQL(insert + "('Saad', 'Mifsud', 'tablet03', '2026-03-21', 1, '2026-03-24', 'returned')");
        db.execSQL(insert + "('Betul', 'Dagher', 'tablet04', '2026-03-22', 1, NULL, 'out')");
        db.execSQL(insert + "('Nura', 'Nassar', 'phone04', '2026-04-04', 2, NULL, 'out')");
        db.execSQL(insert + "('Abdul', 'Haddad', 'phone05', '2026-04-05', 1, NULL, 'out')");
        db.execSQL(insert + "('Faizah', 'Basara', 'phone06', '2026-04-12', 1, NULL, 'out')");
    }
​
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }
​
    // Query 1: من كان معه tablet02 بتاريخ 1 أبريل
    String query1() {
        return run("SELECT Firstname, Surname FROM userlist "
                + "WHERE Equipment = 'tablet02' AND `date borrowed` <= '2026-04-01' "
                + "AND (`date returned` > '2026-04-01' OR `date returned` IS NULL)");
    }
​
    // Query 2: الأجهزة المستعارة بتاريخ 1 مايو
    String query2() {
        return run("SELECT DISTINCT Equipment FROM userlist "
                + "WHERE `date borrowed` <= '2026-05-01' "
                + "AND (`date returned` > '2026-05-01' OR `date returned` IS NULL)");
    }
​
    // Query 3: الأجهزة اللي موعد إرجاعها في يوليو 2026
    String query3() {
        return run("SELECT Equipment, Firstname, Surname, "
                + "date(`date borrowed`, '+' || `length of loan (in months)` || ' months') AS Date_Due "
                + "FROM userlist WHERE strftime('%Y-%m', Date_Due) = '2026-07' "
                + "ORDER BY Date_Due");
    }
​
    // يشغل الاستعلام ويحول النتيجة إلى نص
    private String run(String sql) {
        StringBuilder result = new StringBuilder();
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        while (c.moveToNext()) {
            for (int i = 0; i < c.getColumnCount(); i++) {
                if (i > 0) result.append(" ");
                result.append(c.getString(i));
            }
            result.append("\n");
        }
        c.close();
        return result.length() == 0 ? "No results" : result.toString().trim();
    }
​
    // هل الجهاز مستعار الحين؟
    boolean isOut(String equipment) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM userlist WHERE Equipment = ? AND `date returned` IS NULL",
                new String[]{equipment});
        boolean out = c.moveToFirst();
        c.close();
        return out;
    }
​
    void signOut(String equipment, String borrower, String borrowed) {
        String[] name = borrower.split("\\s+", 2);
        ContentValues values = new ContentValues();
        values.put("Firstname", name[0]);
        values.put("Surname", name.length > 1 ? name[1] : "");
        values.put("Equipment", equipment);
        values.put("`date borrowed`", borrowed);
        values.put("`length of loan (in months)`", 2);
        values.put("status", "out");
        getWritableDatabase().insertOrThrow("userlist", null, values);
    }
​
    void checkIn(String equipment, String returned) {
        ContentValues values = new ContentValues();
        values.put("`date returned`", returned);
        values.put("status", "returned");
        getWritableDatabase().update("userlist", values,
                "Equipment = ? AND `date returned` IS NULL", new String[]{equipment});
    }
​
    // Query 4: سجل جهاز معين
    String getHistory(String equipment) {
        StringBuilder result = new StringBuilder();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT Firstname, Surname, `date borrowed`, `date returned` "
                        + "FROM userlist WHERE Equipment = ? ORDER BY id",
                new String[]{equipment});
        while (c.moveToNext()) {
            result.append("• ").append(c.getString(0)).append(" ").append(c.getString(1))
                    .append(" (").append(c.getString(2)).append(")");
            result.append(c.isNull(3) ? " - Out" : "\n  Returned: " + c.getString(3));
            result.append("\n");
        }
        c.close();
        return result.toString().trim();
    }
}
​
