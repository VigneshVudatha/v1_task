package com.example.taskreminder.service;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer; // Changed from Ringtone
// import android.media.RingtoneManager; // No longer needed for custom raw sound
// import android.net.Uri; // No longer needed for default ringtone URI
import android.os.Build;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.taskreminder.R; // Added for R.raw.audio11

public class RingtonePlayingService extends Service {

    private static final String TAG = "RingtoneService";
    public static final String ACTION_START_RINGTONE = "com.example.taskreminder.ACTION_START_RINGTONE";
    public static final String ACTION_STOP_RINGTONE = "com.example.taskreminder.ACTION_STOP_RINGTONE";

    private MediaPlayer mMediaPlayer; // Changed from Ringtone
    private Vibrator mVibrator;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            Log.d(TAG, "Intent or action is null, stopping service.");
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        Log.d(TAG, "onStartCommand received action: " + action);

        if (ACTION_START_RINGTONE.equals(action)) {
            if (mMediaPlayer != null && mMediaPlayer.isPlaying()) {
                Log.d(TAG, "MediaPlayer already playing.");
            } else {
                // Release any previous instance
                if (mMediaPlayer != null) {
                    mMediaPlayer.release();
                }
                mMediaPlayer = MediaPlayer.create(getApplicationContext(), R.raw.audio11); // Use custom sound

                if (mMediaPlayer != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build();
                        mMediaPlayer.setAudioAttributes(audioAttributes);
                    } else {
                        mMediaPlayer.setAudioStreamType(AudioManager.STREAM_ALARM);
                    }
                    mMediaPlayer.setLooping(true); // Make the alarm sound loop
                    Log.d(TAG, "Playing custom ringtone.");
                    mMediaPlayer.start();
                } else {
                    Log.e(TAG, "Failed to create MediaPlayer for custom ringtone.");
                }
            }

            // Vibrate (Vibration logic remains the same)
            if (mVibrator == null) {
                mVibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (mVibrator != null && mVibrator.hasVibrator()) {
                Log.d(TAG, "Starting vibration.");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    mVibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 500, 1000, 500, 1000, 500}, 0)); // 0 to repeat
                } else {
                    mVibrator.vibrate(new long[]{0, 500, 1000, 500, 1000, 500}, 0); // 0 to repeat
                }
            }

        } else if (ACTION_STOP_RINGTONE.equals(action)) {
            Log.d(TAG, "Received stop action.");
            stopRingtoneAndVibration();
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void stopRingtoneAndVibration() {
        if (mMediaPlayer != null) {
            if (mMediaPlayer.isPlaying()) {
                Log.d(TAG, "Stopping custom ringtone.");
                mMediaPlayer.stop();
            }
            mMediaPlayer.release(); // Release the MediaPlayer resource
            mMediaPlayer = null;
        }

        if (mVibrator != null) {
            Log.d(TAG, "Stopping vibration.");
            mVibrator.cancel();
            // mVibrator = null; // Don't nullify if you might reuse immediately, or re-get in start if nullified
        }
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "onDestroy called. Stopping ringtone and vibration.");
        stopRingtoneAndVibration();
        super.onDestroy();
    }
}
