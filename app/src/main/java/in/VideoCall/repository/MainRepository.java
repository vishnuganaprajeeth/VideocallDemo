package in.VideoCall.repository;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;

import org.webrtc.IceCandidate;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceViewRenderer;

import in.VideoCall.remote.FirebaseClient;
import in.VideoCall.utils.DataModel;
import in.VideoCall.utils.DataModelType;
import in.VideoCall.utils.ErrorCallBack;
import in.VideoCall.utils.NewEventCallBack;
import in.VideoCall.utils.SuccessCallBack;
import in.VideoCall.webrtc.MyPeerConnectionObserver;
import in.VideoCall.webrtc.WebRTCClient;

public class MainRepository implements WebRTCClient.Listener {

    public Listener listener;
    private final Gson gson = new Gson();
    private final FirebaseClient firebaseClient;
    private WebRTCClient webRTCClient;
    private String currentUsername;
    private SurfaceViewRenderer remoteView;
    private String target;
    private static final String TAG = "MainRepository";

    private void updateCurrentUsername(String username) {
        this.currentUsername = username;
    }

    private MainRepository() {
        this.firebaseClient = new FirebaseClient();
    }

    private static MainRepository instance;

    public static MainRepository getInstance() {
        if (instance == null) {
            instance = new MainRepository();
        }
        return instance;
    }

    public void login(String username, Context context, SuccessCallBack callBack) {
        Log.d(TAG, "login: Attempting to log in with username: " + username);
        firebaseClient.login(username, () -> {
            updateCurrentUsername(username);
            this.webRTCClient = new WebRTCClient(context, new MyPeerConnectionObserver() {
                @Override
                public void onAddStream(MediaStream mediaStream) {
                    super.onAddStream(mediaStream);
                    try {
                        mediaStream.videoTracks.get(0).addSink(remoteView);
                        Log.d(TAG, "onAddStream: Media stream added and bound to remoteView");
                    } catch (Exception e) {
                        Log.e(TAG, "onAddStream: Error adding media stream", e);
                    }
                }

                @Override
                public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                    Log.d(TAG, "onConnectionChange: Connection state changed to " + newState);
                    super.onConnectionChange(newState);
                    if (newState == PeerConnection.PeerConnectionState.CONNECTED && listener != null) {
                        listener.webrtcConnected();
                    }

                    if (newState == PeerConnection.PeerConnectionState.CLOSED ||
                            newState == PeerConnection.PeerConnectionState.DISCONNECTED) {
                        if (listener != null) {
                            listener.webrtcClosed();
                        }
                    }
                }

                @Override
                public void onIceCandidate(IceCandidate iceCandidate) {
                    super.onIceCandidate(iceCandidate);
                    webRTCClient.sendIceCandidate(iceCandidate, target);
                    Log.d(TAG, "onIceCandidate: ICE candidate sent to " + target);
                }
            }, username);
            webRTCClient.listener = this;
            callBack.onSuccess();
            Log.d(TAG, "login: Successfully logged in and WebRTCClient initialized");
        });
    }

    public void initLocalView(SurfaceViewRenderer view) {
        webRTCClient.initLocalSurfaceView(view);
        Log.d(TAG, "initLocalView: Local view initialized");
    }

    public void initRemoteView(SurfaceViewRenderer view) {
        webRTCClient.initRemoteSurfaceView(view);
        this.remoteView = view;
        Log.d(TAG, "initRemoteView: Remote view initialized");
    }

    public void startCall(String target) {
        this.target = target;
        webRTCClient.call(target);
        Log.d(TAG, "startCall: Starting call with " + target);
    }

    public void switchCamera() {
        webRTCClient.switchCamera();
        Log.d(TAG, "switchCamera: Camera switched");
    }

    public void toggleAudio(Boolean shouldBeMuted) {
        webRTCClient.toggleAudio(shouldBeMuted);
        Log.d(TAG, "toggleAudio: Audio toggled, shouldBeMuted: " + shouldBeMuted);
    }

    public void toggleVideo(Boolean shouldBeMuted) {
        webRTCClient.toggleVideo(shouldBeMuted);
        Log.d(TAG, "toggleVideo: Video toggled, shouldBeMuted: " + shouldBeMuted);
    }

    public void sendCallRequest(String target, ErrorCallBack errorCallBack) {
        firebaseClient.sendMessageToOtherUser(
                new DataModel(target, currentUsername, null, DataModelType.StartCall), errorCallBack
        );
        Log.d(TAG, "sendCallRequest: Call request sent to " + target);
    }

    public void endCall() {
        webRTCClient.closeConnection();
        Log.d(TAG, "endCall: Call ended");
    }

    public void subscribeForLatestEvent(NewEventCallBack callBack) {
        firebaseClient.observeIncomingLatestEvent(model -> {
            Log.d(TAG, "subscribeForLatestEvent: New event received of type " + model.getType());
            switch (model.getType()) {
                case Offer:
                    this.target = model.getSender();
                    webRTCClient.onRemoteSessionReceived(new SessionDescription(
                            SessionDescription.Type.OFFER, model.getData()
                    ));
                    webRTCClient.answer(model.getSender());
                    Log.d(TAG, "subscribeForLatestEvent: Offer received and answered from " + model.getSender());
                    break;
                case Answer:
                    this.target = model.getSender();
                    webRTCClient.onRemoteSessionReceived(new SessionDescription(
                            SessionDescription.Type.ANSWER, model.getData()
                    ));
                    Log.d(TAG, "subscribeForLatestEvent: Answer received from " + model.getSender());
                    break;
                case IceCandidate:
                    try {
                        IceCandidate candidate = gson.fromJson(model.getData(), IceCandidate.class);
                        webRTCClient.addIceCandidate(candidate);
                        Log.d(TAG, "subscribeForLatestEvent: IceCandidate received and added");
                    } catch (Exception e) {
                        Log.e(TAG, "subscribeForLatestEvent: Error parsing IceCandidate", e);
                    }
                    break;
                case StartCall:
                    this.target = model.getSender();
                    callBack.onNewEventReceived(model);
                    Log.d(TAG, "subscribeForLatestEvent: StartCall event received from " + model.getSender());
                    break;
            }
        });
    }

    @Override
    public void onTransferDataToOtherPeer(DataModel model) {
        firebaseClient.sendMessageToOtherUser(model, () -> {});
        Log.d(TAG, "onTransferDataToOtherPeer: Data transferred to other peer");
    }

    public interface Listener {
        void webrtcConnected();
        void webrtcClosed();
    }
}
