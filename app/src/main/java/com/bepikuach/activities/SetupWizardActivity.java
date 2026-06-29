package com.bepikuach.activities;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bepikuach.R;
import com.bepikuach.admin.DeviceAdminReceiver;
import com.bepikuach.utils.PrefManager;

public class SetupWizardActivity extends AppCompatActivity {

    private static final int STEP_WELCOME    = 0;
    private static final int STEP_ADB        = 1;
    private static final int STEP_PASSWORD   = 2;
    private static final int STEP_ACCESSIBLE = 3;
    private static final int STEP_DONE       = 4;

    private int currentStep = STEP_WELCOME;
    private PrefManager prefs;

    // Views per step
    private LinearLayout stepWelcome, stepAdb, stepPassword, stepAccessibility, stepDone;
    private Button btnNext;
    private TextView tvStepIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup_wizard);

        prefs = new PrefManager(this);

        stepWelcome      = findViewById(R.id.stepWelcome);
        stepAdb          = findViewById(R.id.stepAdb);
        stepPassword     = findViewById(R.id.stepPassword);
        stepAccessibility= findViewById(R.id.stepAccessibility);
        stepDone         = findViewById(R.id.stepDone);
        btnNext          = findViewById(R.id.btnNext);
        tvStepIndicator  = findViewById(R.id.tvStepIndicator);

        // כפתור בדוק Device Owner
        findViewById(R.id.btnCheckDeviceOwner).setOnClickListener(v -> checkDeviceOwner());

        // כפתור פתח הגדרות נגישות
        findViewById(R.id.btnOpenAccessibility).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        btnNext.setOnClickListener(v -> handleNext());

        showStep(STEP_WELCOME);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // עדכן סטטוס נגישות כשחוזרים מהגדרות
        if (currentStep == STEP_ACCESSIBLE) {
            updateAccessibilityStatus();
        }
    }

    private void showStep(int step) {
        currentStep = step;
        stepWelcome.setVisibility(step == STEP_WELCOME ? View.VISIBLE : View.GONE);
        stepAdb.setVisibility(step == STEP_ADB ? View.VISIBLE : View.GONE);
        stepPassword.setVisibility(step == STEP_PASSWORD ? View.VISIBLE : View.GONE);
        stepAccessibility.setVisibility(step == STEP_ACCESSIBLE ? View.VISIBLE : View.GONE);
        stepDone.setVisibility(step == STEP_DONE ? View.VISIBLE : View.GONE);

        switch (step) {
            case STEP_WELCOME:
                tvStepIndicator.setText("שלב 1 מתוך 4");
                btnNext.setText("בואו נתחיל ←");
                break;
            case STEP_ADB:
                tvStepIndicator.setText("שלב 1 מתוך 4 — הגדרת מנהל מכשיר");
                btnNext.setText("המשך ←");
                btnNext.setEnabled(false);
                btnNext.setAlpha(0.4f);
                updateDeviceOwnerStatus();
                break;
            case STEP_PASSWORD:
                tvStepIndicator.setText("שלב 2 מתוך 4 — סיסמת מנהל");
                btnNext.setText("המשך ←");
                btnNext.setEnabled(true);
                btnNext.setAlpha(1f);
                break;
            case STEP_ACCESSIBLE:
                tvStepIndicator.setText("שלב 3 מתוך 4 — הרשאת נגישות");
                btnNext.setText("המשך ←");
                btnNext.setEnabled(false);
                btnNext.setAlpha(0.4f);
                updateAccessibilityStatus();
                break;
            case STEP_DONE:
                tvStepIndicator.setText("שלב 4 מתוך 4 — סיום");
                btnNext.setText("הפעל הגנה ✓");
                btnNext.setEnabled(true);
                btnNext.setAlpha(1f);
                break;
        }
    }

    private void handleNext() {
        switch (currentStep) {
            case STEP_WELCOME:
                showStep(STEP_ADB);
                break;

            case STEP_ADB:
                if (isDeviceOwner()) showStep(STEP_PASSWORD);
                else Toast.makeText(this, "יש להגדיר Device Owner תחילה", Toast.LENGTH_SHORT).show();
                break;

            case STEP_PASSWORD:
                EditText p1 = findViewById(R.id.setupPassword);
                EditText p2 = findViewById(R.id.setupPasswordConfirm);
                String pass1 = p1.getText() != null ? p1.getText().toString() : "";
                String pass2 = p2.getText() != null ? p2.getText().toString() : "";
                if (pass1.length() < 4) {
                    Toast.makeText(this, "סיסמה חייבת להיות לפחות 4 תווים", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!pass1.equals(pass2)) {
                    Toast.makeText(this, "הסיסמאות אינן תואמות", Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.setPassword(pass1);
                showStep(STEP_ACCESSIBLE);
                break;

            case STEP_ACCESSIBLE:
                if (isAccessibilityEnabled()) showStep(STEP_DONE);
                else Toast.makeText(this, "יש להפעיל את שירות הנגישות תחילה", Toast.LENGTH_SHORT).show();
                break;

            case STEP_DONE:
                prefs.setSetupComplete(true);
                startActivity(new Intent(this, SelectAppsActivity.class));
                finish();
                break;
        }
    }

    private void checkDeviceOwner() {
        updateDeviceOwnerStatus();
        if (isDeviceOwner()) {
            Toast.makeText(this, "Device Owner מוגדר ✓", Toast.LENGTH_SHORT).show();
            btnNext.setEnabled(true);
            btnNext.setAlpha(1f);
        } else {
            Toast.makeText(this, "Device Owner עדיין לא מוגדר", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateDeviceOwnerStatus() {
        TextView status = findViewById(R.id.tvDeviceOwnerStatus);
        if (isDeviceOwner()) {
            status.setText("✓ Device Owner מוגדר");
            status.setTextColor(0xFF43A047);
            btnNext.setEnabled(true);
            btnNext.setAlpha(1f);
        } else {
            status.setText("✗ Device Owner לא מוגדר עדיין");
            status.setTextColor(0xFFD32F2F);
        }
    }

    private void updateAccessibilityStatus() {
        TextView status = findViewById(R.id.tvAccessibilityStatus);
        if (isAccessibilityEnabled()) {
            status.setText("✓ שירות נגישות פעיל");
            status.setTextColor(0xFF43A047);
            btnNext.setEnabled(true);
            btnNext.setAlpha(1f);
        } else {
            status.setText("✗ שירות נגישות לא פעיל עדיין");
            status.setTextColor(0xFFD32F2F);
        }
    }

    private boolean isDeviceOwner() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        return dpm != null && dpm.isDeviceOwnerApp(getPackageName());
    }

    private boolean isAccessibilityEnabled() {
        try {
            int enabled = Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED);
            if (enabled != 1) return false;
            String services = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return services != null && services.contains(getPackageName());
        } catch (Exception e) { return false; }
    }

    @Override public void onBackPressed() {
        if (currentStep > STEP_WELCOME) showStep(currentStep - 1);
        // אל תצא מהאשף בלחיצת back בשלב הראשון
    }
}
