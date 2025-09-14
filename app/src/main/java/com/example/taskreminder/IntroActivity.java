package com.example.taskreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.VideoView;
import androidx.appcompat.app.AppCompatActivity;

public class IntroActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "TaskReminderPrefs";
    private static final String PREF_INTRO_SHOWN = "introShown";
    private static final String TAG = "IntroActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        VideoView videoView = findViewById(R.id.video_view_intro);
        // Ensure you have intro.mp4 in your res/raw folder
        String videoPath = "android.resource://" + getPackageName() + "/" + R.raw.intro;
        Uri uri = Uri.parse(videoPath);
        videoView.setVideoURI(uri);

        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer mp) {
                markIntroAsShown();
                startMainActivity();
            }
        });

        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                Log.e(TAG, "VideoView Error: what=" + what + ", extra=" + extra);
                // Fallback: mark intro as shown and go to MainActivity
                // This prevents users from getting stuck if the video fails
                markIntroAsShown();
                startMainActivity();
                return true; // True indicates the error was handled
            }
        });

        // Request focus and start playback
        videoView.requestFocus();
        videoView.start();
    }

    private void markIntroAsShown() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(PREF_INTRO_SHOWN, true);
        editor.apply();
    }

    private void startMainActivity() {
        Intent intent = new Intent(IntroActivity.this, MainActivity.class);
        startActivity(intent);
        finish(); // Close IntroActivity so it's not in the back stack
    }
}