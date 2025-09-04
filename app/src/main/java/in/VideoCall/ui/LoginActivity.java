package in.VideoCall.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.permissionx.guolindev.PermissionX;

import in.VideoCall.databinding.ActivityLoginBinding;
import in.VideoCall.repository.MainRepository;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding views;
    private MainRepository mainRepository;
    private static final String TAG = "LoginActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        views = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Log.d(TAG, "onCreate: Activity created");
        init();
    }

    private void init() {
        mainRepository = MainRepository.getInstance();
        Log.d(TAG, "init: MainRepository initialized");
        views.enterBtn.setOnClickListener(v -> {
            Log.d(TAG, "onClick: Enter button clicked");
            PermissionX.init(this)
                    .permissions(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)
                    .request((allGranted, grantedList, deniedList) -> {
                        if (allGranted) {
                            Log.d(TAG, "onRequestPermissionsResult: All permissions granted");
                            mainRepository.login(
                                    views.username.getText().toString(), getApplicationContext(), () -> {
                                        Log.d(TAG, "login: Login successful, starting CallActivity");
                                        startActivity(new Intent(LoginActivity.this, CallActivity.class));
                                    }
                            );
                        } else {
                            Log.d(TAG, "onRequestPermissionsResult: Permissions denied: " + deniedList.toString());
                        }
                    });
        });
    }
}
