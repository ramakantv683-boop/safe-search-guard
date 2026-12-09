package com.safesearch.guard;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_ENABLE_ADMIN = 101;
    private TextView tvStatus;
    private boolean isUnlocked = false;
    private Runnable pendingAction = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        Button btnUnlock = findViewById(R.id.btnUnlock);
        Button btnAccessibility = findViewById(R.id.btnAccessibility);
        Button btnDeviceAdmin = findViewById(R.id.btnDeviceAdmin);

        btnUnlock.setOnClickListener(v -> authenticateOwner(() -> {
            isUnlocked = true;
            updateStatusText();
            Toast.makeText(this, "Owner verified", Toast.LENGTH_SHORT).show();
        }));

        btnAccessibility.setOnClickListener(v -> runProtectedAction(() -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
        }));

        btnDeviceAdmin.setOnClickListener(v -> runProtectedAction(() -> {
            ComponentName adminComponent = new ComponentName(this, GuardDeviceAdminReceiver.class);
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    getString(R.string.device_admin_description));
            startActivityForResult(intent, REQUEST_ENABLE_ADMIN);
        }));

        updateStatusText();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatusText();
    }

    private void runProtectedAction(Runnable action) {
        if (isUnlocked) {
            action.run();
        } else {
            pendingAction = action;
            authenticateOwner(() -> {
                isUnlocked = true;
                updateStatusText();
                if (pendingAction != null) {
                    Runnable toRun = pendingAction;
                    pendingAction = null;
                    toRun.run();
                }
            });
        }
    }

    private void authenticateOwner(Runnable onSuccess) {
        BiometricManager biometricManager = BiometricManager.from(this);
        int authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

        int canAuth = biometricManager.canAuthenticate(authenticators);
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Set fingerprint or PIN/pattern lock on your phone first", Toast.LENGTH_LONG).show();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        onSuccess.run();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        Toast.makeText(MainActivity.this, "Auth cancelled: " + errString, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Toast.makeText(MainActivity.this, "Authentication failed", Toast.LENGTH_SHORT).show();
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Owner Verification")
                .setSubtitle("Use fingerprint or device PIN/pattern")
                .setAllowedAuthenticators(authenticators)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void updateStatusText() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName adminComponent = new ComponentName(this, GuardDeviceAdminReceiver.class);
        boolean adminActive = dpm != null && dpm.isAdminActive(adminComponent);

        String lockState = isUnlocked ? "Unlocked (Owner)" : "Locked";
        String adminState = adminActive ? "Active" : "Inactive";

        tvStatus.setText("Status: " + lockState
                + "\nDevice Admin: " + adminState
                + "\nAccessibility: Enable in Accessibility Settings");
    }
}
