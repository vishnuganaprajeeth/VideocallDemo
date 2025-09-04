package in.VideoCall.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import in.VideoCall.R;
import in.VideoCall.databinding.ActivityCallBinding;
import in.VideoCall.repository.MainRepository;
import in.VideoCall.utils.DataModelType;

public class CallActivity extends AppCompatActivity implements MainRepository.Listener {

    private ActivityCallBinding views;
    private MainRepository mainRepository;
    private Boolean isCameraMuted = false;
    private Boolean isMicrophoneMuted = false;
    private static final String TAG = "CallActivity";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        views = ActivityCallBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Log.d(TAG, "onCreate: CallActivity created");

        init();
    }

    private void init() {
        mainRepository = MainRepository.getInstance();
        Log.d(TAG, "init: MainRepository initialized");

        views.callBtn.setOnClickListener(v -> {
            Log.d(TAG, "onClick: Call button clicked");
            // Start a call request here
            mainRepository.sendCallRequest(views.targetUserNameEt.getText().toString(), () -> {
                Toast.makeText(this, "Couldn't find the target", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "sendCallRequest: Target not found");
            });
        });

        // Initialize local and remote views for the call
        mainRepository.initLocalView(views.localView);
        mainRepository.initRemoteView(views.remoteView);
        mainRepository.listener = this;

        // Subscribe for the latest events from MainRepository
        mainRepository.subscribeForLatestEvent(data -> {
            if (data.getType() == DataModelType.StartCall) {
                Log.d(TAG, "subscribeForLatestEvent: StartCall event received");
                runOnUiThread(() -> {
                    views.incomingNameTV.setText(data.getSender() + " is Calling you");
                    views.incomingCallLayout.setVisibility(View.VISIBLE);

                    views.acceptButton.setOnClickListener(v -> {
                        Log.d(TAG, "onClick: Accept button clicked");
                        // Start the call here
                        mainRepository.startCall(data.getSender());
                        views.incomingCallLayout.setVisibility(View.GONE);
                    });

                    views.rejectButton.setOnClickListener(v -> {
                        Log.d(TAG, "onClick: Reject button clicked");
                        views.incomingCallLayout.setVisibility(View.GONE);
                    });
                });
            }
        });

        // Switch camera button click listener
        views.switchCameraButton.setOnClickListener(v -> {
            Log.d(TAG, "onClick: Switch camera button clicked");
            mainRepository.switchCamera();
        });

        // Microphone button click listener
        views.micButton.setOnClickListener(v -> {
            Log.d(TAG, "onClick: Microphone button clicked");
            if (isMicrophoneMuted) {
                views.micButton.setImageResource(R.drawable.ic_baseline_mic_off_24);
            } else {
                views.micButton.setImageResource(R.drawable.ic_baseline_mic_24);
            }
            mainRepository.toggleAudio(isMicrophoneMuted);
            isMicrophoneMuted = !isMicrophoneMuted;
            Log.d(TAG, "toggleAudio: Microphone muted state changed to " + isMicrophoneMuted);
        });

        // Video button click listener
        views.videoButton.setOnClickListener(v -> {
            Log.d(TAG, "onClick: Video button clicked");
            if (isCameraMuted) {
                views.videoButton.setImageResource(R.drawable.ic_baseline_videocam_off_24);
            } else {
                views.videoButton.setImageResource(R.drawable.ic_baseline_videocam_24);
            }
            mainRepository.toggleVideo(isCameraMuted);
            isCameraMuted = !isCameraMuted;
            Log.d(TAG, "toggleVideo: Camera muted state changed to " + isCameraMuted);
        });

        // End call button click listener
        views.endCallButton.setOnClickListener(v -> {
            Log.d(TAG, "onClick: End call button clicked");
            mainRepository.endCall();
            finish();
        });
    }

    @Override
    public void webrtcConnected() {
        Log.d(TAG, "webrtcConnected: WebRTC connection established");
        runOnUiThread(() -> {
            views.incomingCallLayout.setVisibility(View.GONE);
            views.whoToCallLayout.setVisibility(View.GONE);
            views.callLayout.setVisibility(View.VISIBLE);
        });
    }

    @Override
    public void webrtcClosed() {
        Log.d(TAG, "webrtcClosed: WebRTC connection closed");
        runOnUiThread(this::finish);
    }
}
