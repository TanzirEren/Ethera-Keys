package com.ethera.keys;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import java.util.ArrayList;

/** Transparent helper that runs the system speech recognizer and hands the text to the keyboard. */
public class VoiceInputActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String lang = getIntent().getStringExtra("lang");
        String tag = "en-US";
        if ("bn".equals(lang) || "bl".equals(lang)) tag = "bn-BD";
        else if ("ar".equals(lang)) tag = "ar-SA";
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now");
        try {
            startActivityForResult(i, 5);
        } catch (Exception e) {
            Toast.makeText(this, "Voice typing is not available on this device", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) {
                String text = r.get(0);
                if (EtheraIME.instance != null) EtheraIME.instance.onVoiceResult(text);
                else EtheraIME.pendingVoice = text;
            }
        }
        finish();
    }
}
