package com.workbalance.app;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

import static com.workbalance.app.Accounts.DEPTS;

/** Employee self-registration. The local SQLite account is created first; Firebase is synced on
 * the user's first sign-in, using the same email/password credentials. */
public final class SignUpActivity extends AppCompatActivity {
    private EditText name, title, email, skills, password, confirm;
    private Spinner department;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildForm();
    }

    private void buildForm() {
        int pad = (int) (getResources().getDisplayMetrics().density * 20);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        page.setBackgroundColor(getColor(R.color.wb_surface));
        scroll.addView(page);
        setContentView(scroll);

        TextView heading = new TextView(this);
        heading.setText("Create your WorkBalance account");
        heading.setTextColor(getColor(R.color.wb_teal));
        heading.setTextSize(24);
        heading.setGravity(Gravity.START);
        heading.setPadding(0, 0, 0, pad / 2);
        page.addView(heading);
        TextView intro = new TextView(this);
        intro.setText("Register as an employee to access your workload, duties and payslips.");
        intro.setTextColor(getColor(R.color.secondary_text));
        page.addView(intro);

        name = field(page, "Full name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        title = field(page, "Job title", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        email = field(page, "Email address", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        skills = field(page, "Skills (comma-separated)", InputType.TYPE_CLASS_TEXT);
        TextView deptLabel = new TextView(this);
        deptLabel.setText("Department");
        deptLabel.setPadding(0, pad / 2, 0, 4);
        page.addView(deptLabel);
        department = new Spinner(this);
        department.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, DEPTS));
        page.addView(department, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        password = field(page, "Password (at least 7 characters)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirm = field(page, "Confirm password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        Button create = new Button(this);
        create.setText("Create account");
        create.setOnClickListener(v -> register());
        LinearLayout.LayoutParams action = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        action.topMargin = pad;
        page.addView(create, action);
        Button back = new Button(this);
        back.setText("Back to sign in");
        back.setOnClickListener(v -> finish());
        page.addView(back);
    }

    private EditText field(LinearLayout parent, String hint, int type) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setInputType(type);
        parent.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return input;
    }

    private void register() {
        String fullName = value(name), job = value(title), address = value(email).toLowerCase(Locale.ROOT);
        String skillSet = value(skills), secret = password.getText().toString(), repeated = confirm.getText().toString();
        if (fullName.length() < 2) { name.setError("Enter your full name."); name.requestFocus(); return; }
        if (job.isEmpty()) { title.setError("Enter your job title."); title.requestFocus(); return; }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) { email.setError("Enter a valid email address."); email.requestFocus(); return; }
        if (skillSet.isEmpty()) { skills.setError("Enter at least one skill."); skills.requestFocus(); return; }
        if (secret.length() < 7) { password.setError("Use at least 7 characters."); password.requestFocus(); return; }
        if (!secret.equals(repeated)) { confirm.setError("Passwords do not match."); confirm.requestFocus(); return; }

        Database db = new Database(this);
        try {
            WorkspaceInstaller.prepare(this);
            db.getWritableDatabase();
            if (!db.first("SELECT id FROM accounts WHERE email=?", address).isEmpty()) {
                email.setError("An account already exists with this email.");
                email.requestFocus();
                return;
            }
            final int[] staffId = new int[1];
            db.transaction(() -> {
                db.exec("INSERT INTO staff(name,title,dept,skills,regular,capacity,prior,salary,away,untilDay) VALUES(?,?,?,?,40,40,0,0,'','')",
                        fullName, job, department.getSelectedItem().toString(), skillSet);
                staffId[0] = db.inserted();
                String salt = Accounts.salt();
                db.exec("INSERT INTO accounts(email,role,dept,staff,salt,digest) VALUES(?,'Employee',?,?,?,?)",
                        address, department.getSelectedItem().toString(), staffId[0], salt, Accounts.hash(secret, salt));
            });
            new Session(this).save("Employee", address);
            Toast.makeText(this, "Account created successfully. Welcome to WorkBalance!", Toast.LENGTH_LONG).show();
            setResult(RESULT_OK);
            finish();
        } catch (RuntimeException ex) {
            Toast.makeText(this, "Could not create account. Check your details and try again.", Toast.LENGTH_LONG).show();
            android.util.Log.e("WorkBalance", "Sign-up failed", ex);
        } finally {
            db.close();
        }
    }

    private String value(EditText input) { return input.getText().toString().trim(); }
}
