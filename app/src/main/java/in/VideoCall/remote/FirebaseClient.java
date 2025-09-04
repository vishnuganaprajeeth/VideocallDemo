package in.VideoCall.remote;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;

import java.util.Objects;

import in.VideoCall.utils.DataModel;
import in.VideoCall.utils.ErrorCallBack;
import in.VideoCall.utils.NewEventCallBack;
import in.VideoCall.utils.SuccessCallBack;
import android.util.Log;

public class FirebaseClient {

    private final Gson gson = new Gson();
    private final DatabaseReference dbRef = FirebaseDatabase.getInstance().getReference("users").child("kath").child("ammu");
    private String currentUsername;
    private static final String LATEST_EVENT_FIELD_NAME = "latest_event";
    private static final String TAG = "FirebaseClient";

    public void login(String username, SuccessCallBack callBack) {
        Log.d(TAG, "login: Attempting to log in with username: " + username);
        dbRef.child(username).setValue("").addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                currentUsername = username;
                callBack.onSuccess();
                Log.d(TAG, "login: Successfully logged in as " + username);
            } else {
                Log.e(TAG, "login: Failed to log in", task.getException());
            }
        });
    }

    public void sendMessageToOtherUser(DataModel dataModel, ErrorCallBack errorCallBack) {
        Log.d(TAG, "sendMessageToOtherUser: Sending message to " + dataModel.getTarget());
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.child(dataModel.getTarget()).exists()) {
                    // Send the signal to the other user
                    dbRef.child(dataModel.getTarget()).child(LATEST_EVENT_FIELD_NAME)
                            .setValue(gson.toJson(dataModel));
                    Log.d(TAG, "sendMessageToOtherUser: Message sent to " + dataModel.getTarget());
                } else {
                    errorCallBack.onError();
                    Log.w(TAG, "sendMessageToOtherUser: Target user " + dataModel.getTarget() + " does not exist");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                errorCallBack.onError();
                Log.e(TAG, "sendMessageToOtherUser: Database error", error.toException());
            }
        });
    }

    public void observeIncomingLatestEvent(NewEventCallBack callBack) {
        Log.d(TAG, "observeIncomingLatestEvent: Observing latest events for user: " + currentUsername);
        dbRef.child(currentUsername).child(LATEST_EVENT_FIELD_NAME).addValueEventListener(
                new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        try {
                            String data = Objects.requireNonNull(snapshot.getValue()).toString();
                            DataModel dataModel = gson.fromJson(data, DataModel.class);
                            callBack.onNewEventReceived(dataModel);
                            Log.d(TAG, "observeIncomingLatestEvent: New event received for user " + currentUsername);
                        } catch (Exception e) {
                            Log.e(TAG, "observeIncomingLatestEvent: Error parsing incoming data", e);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "observeIncomingLatestEvent: Database error", error.toException());
                    }
                }
        );
    }
}
