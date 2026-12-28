package com.silas.talkingghostface;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private GhostView ghost;
    private EditText input;
    private TextView speechBubble;
    private SeekBar pitchBar;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private boolean talking = false;
    private final String[] phrases = {
        "Hello... friend!", "I am the talking ghost face!", "You are doing great!",
        "Do you like my mask?", "High five, superstar!", "Boo! Only joking, giggle giggle!",
        "Time for a happy dance!", "You are my best buddy!"
    };

    static class GhostView extends View {
        boolean mouthOpen = false;
        boolean happy = true;
        float bob = 0f;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        GhostView(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, top = h * 0.06f + bob, gw = Math.min(w * 0.72f, h * 0.72f);
            float left = cx - gw / 2f, right = cx + gw / 2f, bottom = top + gw * 1.05f;
            // black hood
            p.setColor(Color.rgb(10, 10, 18));
            Path hood = new Path();
            hood.moveTo(cx - gw*0.52f, bottom + gw*0.08f);
            hood.lineTo(cx - gw*0.48f, top + gw*0.30f);
            hood.arcTo(new RectF(cx - gw*0.48f, top - gw*0.06f, cx + gw*0.48f, top + gw*0.70f), 180, 180);
            hood.lineTo(cx + gw*0.52f, bottom + gw*0.08f);
            hood.close();
            cv.drawPath(hood, p);
            // long white mask
            p.setColor(Color.WHITE);
            Path mask = new Path();
            mask.moveTo(cx, top + gw*0.02f);
            mask.cubicTo(cx + gw*0.34f, top + gw*0.02f, cx + gw*0.36f, top + gw*0.38f, cx + gw*0.28f, top + gw*0.66f);
            mask.cubicTo(cx + gw*0.20f, top + gw*0.92f, cx + gw*0.08f, bottom, cx, bottom);
            mask.cubicTo(cx - gw*0.08f, bottom, cx - gw*0.20f, top + gw*0.92f, cx - gw*0.28f, top + gw*0.66f);
            mask.cubicTo(cx - gw*0.36f, top + gw*0.38f, cx - gw*0.34f, top + gw*0.02f, cx, top + gw*0.02f);
            mask.close();
            cv.drawPath(mask, p);
            // droopy black eyes
            p.setColor(Color.rgb(10, 10, 18));
            cv.drawOval(new RectF(cx - gw*0.24f, top + gw*0.30f, cx - gw*0.07f, top + gw*0.52f), p);
            cv.drawOval(new RectF(cx + gw*0.07f, top + gw*0.30f, cx + gw*0.24f, top + gw*0.52f), p);
            // nose shadow
            cv.drawOval(new RectF(cx - gw*0.035f, top + gw*0.54f, cx + gw*0.035f, top + gw*0.64f), p);
            // long mouth, opens wider while talking
            float mouthH = mouthOpen ? gw*0.34f : gw*0.22f;
            cv.drawOval(new RectF(cx - gw*0.09f, top + gw*0.66f, cx + gw*0.09f, top + gw*0.66f + mouthH), p);
        }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tts = new TextToSpeech(this, this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(27, 16, 53));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Talking Ghost Face");
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("A friendly ghost who says your words. For everyone!");
        sub.setTextColor(Color.rgb(200, 190, 255));
        sub.setTextSize(15);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(4), 0, dp(8));
        root.addView(sub);

        ghost = new GhostView(this);
        ghost.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(320)));
        ghost.setOnClickListener(v -> speak(phrases[random.nextInt(phrases.length)]));
        root.addView(ghost);
        startBobbing();

        speechBubble = new TextView(this);
        speechBubble.setText("Tap me, or type below!");
        speechBubble.setTextColor(Color.rgb(27, 16, 53));
        speechBubble.setBackgroundColor(Color.WHITE);
        speechBubble.setTextSize(18);
        speechBubble.setGravity(Gravity.CENTER);
        speechBubble.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.setMargins(0, dp(8), 0, dp(14));
        speechBubble.setLayoutParams(bp);
        root.addView(speechBubble);

        input = new EditText(this);
        input.setHint("Type words for the ghost...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(170, 160, 220));
        input.setTextSize(18);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        root.addView(input);

        Button speakBtn = makeButton("Make the ghost talk!", Color.rgb(124, 92, 255));
        speakBtn.setOnClickListener(v -> {
            String s = input.getText().toString().trim();
            speak(s.isEmpty() ? phrases[random.nextInt(phrases.length)] : s);
        });
        root.addView(speakBtn);

        TextView pitchLabel = new TextView(this);
        pitchLabel.setText("Ghost voice: low  ←→  squeaky");
        pitchLabel.setTextColor(Color.rgb(200, 190, 255));
        pitchLabel.setGravity(Gravity.CENTER);
        pitchLabel.setPadding(0, dp(14), 0, 0);
        root.addView(pitchLabel);
        pitchBar = new SeekBar(this);
        pitchBar.setMax(100);
        pitchBar.setProgress(65);
        root.addView(pitchBar);

        TextView phrasesLabel = new TextView(this);
        phrasesLabel.setText("Tap a phrase:");
        phrasesLabel.setTextColor(Color.WHITE);
        phrasesLabel.setTextSize(17);
        phrasesLabel.setPadding(0, dp(16), 0, dp(6));
        root.addView(phrasesLabel);

        for (String phrase : phrases) {
            Button b = makeButton(phrase, Color.rgb(58, 42, 110));
            b.setOnClickListener(v -> speak(phrase));
            root.addView(b);
        }

        setContentView(scroll);
    }

    private Button makeButton(String text, int bg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(17);
        b.setBackgroundColor(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(5), 0, dp(5));
        b.setLayoutParams(lp);
        b.setPadding(dp(12), dp(12), dp(12), dp(12));
        return b;
    }

    private void startBobbing() {
        handler.postDelayed(new Runnable() {
            double t = 0;
            @Override public void run() {
                t += 0.12;
                ghost.bob = (float) (Math.sin(t) * dp(8));
                if (talking) ghost.mouthOpen = !ghost.mouthOpen;
                ghost.invalidate();
                handler.postDelayed(this, 140);
            }
        }, 140);
    }

    private void speak(String text) {
        speechBubble.setText(text);
        talking = true;
        if (ttsReady) {
            float pitch = 0.5f + (pitchBar.getProgress() / 100f) * 1.5f;
            tts.setPitch(pitch);
            tts.setSpeechRate(0.95f);
            Bundle params = new Bundle();
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "ghost");
        } else {
            handler.postDelayed(() -> { talking = false; ghost.mouthOpen = false; ghost.invalidate(); }, 1600);
        }
    }

    @Override public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int r = tts.setLanguage(Locale.UK);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US);
            }
            ttsReady = true;
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { }
                @Override public void onDone(String id) {
                    handler.post(() -> { talking = false; ghost.mouthOpen = false; ghost.invalidate(); });
                }
                @Override public void onError(String id) {
                    handler.post(() -> { talking = false; ghost.mouthOpen = false; ghost.invalidate(); });
                }
            });
        }
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
