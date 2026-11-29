package id.mentor.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Mesin suara Mentor: memaksa Layanan Suara Google (com.google.android.tts) bila terpasang,
 * jatuh ke mesin bawaan perangkat bila tidak ada / gagal, memilih voice terbaik dengan skor,
 * dan mengeluarkan audio lewat jalur ucapan (CONTENT_TYPE_SPEECH) dengan audio focus.
 */
@CapacitorPlugin(name = "NaturalTts")
public class NaturalTtsPlugin extends Plugin {
    private static final String GOOGLE = "com.google.android.tts";
    private TextToSpeech tts;
    private boolean ready = false, google = false, failed = false;
    private String engineName = "";
    private final List<Voice> voices = new ArrayList<>();
    private final Map<String, PluginCall> active = new HashMap<>();
    private final List<Runnable> waiting = new ArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private AudioFocusRequest focusReq;

    @Override
    public void load() {
        startEngine(true);
    }

    private boolean installed(String pkg) {
        try {
            getContext().getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void startEngine(final boolean preferGoogle) {
        final String eng = preferGoogle && installed(GOOGLE) ? GOOGLE : null;
        try {
            tts = new TextToSpeech(getContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    onEngineReady(status, eng);
                }
            }, eng);
        } catch (Exception e) {
            tts = null;
            if (eng != null) startEngine(false);
            else markFailed();
        }
    }

    private void markFailed() {
        failed = true;
        for (Runnable r : new ArrayList<>(waiting)) r.run();
        waiting.clear();
    }

    private void onEngineReady(int status, String eng) {
        if (status != TextToSpeech.SUCCESS) {
            try { if (tts != null) tts.shutdown(); } catch (Exception ignored) { }
            tts = null;
            if (eng != null) startEngine(false); /* cadangan otomatis: mesin bawaan perangkat */
            else markFailed();
            return;
        }
        google = GOOGLE.equals(eng);
        try {
            String d = tts.getDefaultEngine();
            engineName = eng != null ? eng : (d == null ? "" : d);
            if (!google && GOOGLE.equals(engineName)) google = true;
        } catch (Exception ignored) { }
        try {
            tts.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
        } catch (Exception ignored) { }
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { finish(id, null); }
            @Override @Deprecated public void onError(String id) { finish(id, "ERR"); }
            @Override public void onError(String id, int code) { finish(id, "ERR_" + code); }
            @Override public void onStop(String id, boolean interrupted) { finish(id, null); }
            @Override
            public void onRangeStart(String id, int start, int end, int frame) {
                JSObject o = new JSObject();
                o.put("start", start);
                o.put("end", end);
                notifyListeners("onRangeStart", o);
            }
        });
        refreshVoices();
        ready = true;
        for (Runnable r : new ArrayList<>(waiting)) r.run();
        waiting.clear();
    }

    private boolean online() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.getActiveNetworkInfo() != null && cm.getActiveNetworkInfo().isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private static String lang2(Locale l) {
        String x = l.getLanguage();
        return "in".equals(x) ? "id" : x;
    }

    private int score(Voice v, boolean online) {
        int s = v.getQuality(); /* 100..500 */
        boolean net = v.isNetworkConnectionRequired();
        String n = v.getName().toLowerCase(Locale.ROOT);
        if (net) s += online ? 40 : -300; /* suara jaringan (neural) hanya bila ada koneksi */
        else s += 20;
        if (n.contains("neural") || n.contains("wavenet") || n.contains("studio")) s += 15;
        if (n.contains("x-idc") || n.contains("x-idd") || n.contains("x-idb")) s += 1;
        return s;
    }

    private void refreshVoices() {
        voices.clear();
        try {
            Set<Voice> all = tts.getVoices();
            if (all == null) return;
            final boolean on = online();
            for (Voice v : all) {
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                voices.add(v);
            }
            Collections.sort(voices, new Comparator<Voice>() {
                @Override
                public int compare(Voice a, Voice b) {
                    int d = score(b, on) - score(a, on);
                    return d != 0 ? d : a.getName().compareTo(b.getName());
                }
            });
        } catch (Exception ignored) { }
    }

    private void whenReady(final PluginCall call, final Runnable r) {
        if (ready) { r.run(); return; }
        if (failed) { call.unavailable("Mesin suara native tidak tersedia."); return; }
        waiting.add(new Runnable() {
            @Override public void run() {
                if (ready) r.run(); else call.unavailable("Mesin suara native tidak tersedia.");
            }
        });
        main.postDelayed(new Runnable() {
            @Override public void run() { if (!ready && !failed) { failed = true; call.unavailable("Mesin suara native tidak merespons."); } }
        }, 9000);
    }

    private void finish(String id, String err) {
        PluginCall c;
        synchronized (active) { c = active.remove(id); }
        if (active.isEmpty()) abandonFocus();
        if (c == null) return;
        if (err == null) c.resolve(); else c.reject(err);
    }

    private void requestFocus() {
        try {
            AudioManager am = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                if (focusReq == null) {
                    focusReq = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                            .setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() {
                                @Override public void onAudioFocusChange(int change) { }
                            }).build();
                }
                am.requestAudioFocus(focusReq);
            }
        } catch (Exception ignored) { }
    }

    private void abandonFocus() {
        try {
            AudioManager am = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
            if (am != null && Build.VERSION.SDK_INT >= 26 && focusReq != null) am.abandonAudioFocusRequest(focusReq);
        } catch (Exception ignored) { }
    }

    @PluginMethod
    public void getInfo(final PluginCall call) {
        whenReady(call, new Runnable() {
            @Override public void run() {
                JSObject o = new JSObject();
                o.put("engine", engineName);
                o.put("google", google);
                o.put("googleInstalled", installed(GOOGLE));
                boolean id = false, en = false;
                for (Voice v : voices) { String l = lang2(v.getLocale()); if ("id".equals(l)) id = true; if ("en".equals(l)) en = true; }
                o.put("hasId", id);
                o.put("hasEn", en);
                o.put("count", voices.size());
                call.resolve(o);
            }
        });
    }

    @PluginMethod
    public void getSupportedVoices(final PluginCall call) {
        whenReady(call, new Runnable() {
            @Override public void run() {
                refreshVoices();
                JSArray arr = new JSArray();
                for (Voice v : voices) {
                    JSObject o = new JSObject();
                    o.put("voiceURI", v.getName());
                    o.put("name", v.getName());
                    o.put("lang", v.getLocale().toLanguageTag());
                    o.put("localService", !v.isNetworkConnectionRequired());
                    o.put("default", false);
                    o.put("quality", v.getQuality());
                    arr.put(o);
                }
                JSObject r = new JSObject();
                r.put("voices", arr);
                call.resolve(r);
            }
        });
    }

    @PluginMethod
    public void speak(final PluginCall call) {
        whenReady(call, new Runnable() {
            @Override public void run() { doSpeak(call); }
        });
    }

    private void doSpeak(PluginCall call) {
        String text = call.getString("text", "");
        String lang = call.getString("lang", "id-ID");
        Float rate = call.getFloat("rate", 1.0f), pitch = call.getFloat("pitch", 1.0f), vol = call.getFloat("volume", 1.0f);
        int idx = call.getInt("voice", -1);
        if (text == null || text.trim().isEmpty()) { call.resolve(); return; }
        try {
            Locale loc = Locale.forLanguageTag(lang.replace('_', '-'));
            Voice chosen = null;
            if (idx >= 0 && idx < voices.size()) chosen = voices.get(idx);
            if (chosen == null) {
                String want = lang2(loc);
                for (Voice v : voices) {
                    if (lang2(v.getLocale()).equals(want)) {
                        boolean exact = v.getLocale().getCountry().equalsIgnoreCase(loc.getCountry());
                        if (exact) { chosen = v; break; }
                        if (chosen == null) chosen = v;
                    }
                }
            }
            if (chosen != null) {
                tts.setVoice(chosen);
            } else {
                int r = tts.setLanguage(loc);
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    call.reject("LANG_MISSING_DATA");
                    return;
                }
            }
            tts.setSpeechRate(Math.max(0.3f, Math.min(2.0f, rate)));
            tts.setPitch(Math.max(0.3f, Math.min(2.0f, pitch)));
            Bundle params = new Bundle();
            params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, Math.max(0f, Math.min(1f, vol)));
            String id = call.getCallbackId();
            synchronized (active) { active.put(id, call); }
            requestFocus();
            int q = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
            if (q != TextToSpeech.SUCCESS) finish(id, "ERR_SPEAK");
        } catch (Exception e) {
            call.reject(e.getLocalizedMessage() == null ? "ERR" : e.getLocalizedMessage());
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        try { if (tts != null) tts.stop(); } catch (Exception ignored) { }
        abandonFocus();
        call.resolve();
    }

    private void launch(Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
    }

    /** Buka layar pemasangan data suara (ACTION_INSTALL_TTS_DATA); cadangan: pengaturan Teks-ke-ucapan. */
    @PluginMethod
    public void openInstall(PluginCall call) {
        try {
            launch(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));
        } catch (Exception e) {
            openSettingsInternal();
        }
        call.resolve();
    }

    private void openSettingsInternal() {
        try {
            launch(new Intent("com.android.settings.TTS_SETTINGS"));
        } catch (Exception e) {
            try { launch(new Intent(Settings.ACTION_SETTINGS)); } catch (Exception ignored) { }
        }
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        openSettingsInternal();
        call.resolve();
    }

    /** Buka halaman Layanan Suara Google di Play Store. */
    @PluginMethod
    public void installGoogle(PluginCall call) {
        try {
            launch(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + GOOGLE)));
        } catch (Exception e) {
            try { launch(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + GOOGLE))); } catch (Exception ignored) { }
        }
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) { }
        abandonFocus();
    }
}
