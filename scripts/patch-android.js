/* Dijalankan setelah `npx cap add android`: izin mikrofon, visibilitas paket (TTS & pengenalan suara),
   dan pengaturan dasar aplikasi pada AndroidManifest.xml. */
const fs = require('fs'), path = require('path');
const f = path.join(__dirname, '..', 'android', 'app', 'src', 'main', 'AndroidManifest.xml');
let x = fs.readFileSync(f, 'utf8');
const perms = ['android.permission.RECORD_AUDIO', 'android.permission.MODIFY_AUDIO_SETTINGS'];
for (const p of perms) if (!x.includes(p)) x = x.replace('</manifest>', `    <uses-permission android:name="${p}" />\n</manifest>`);
if (!x.includes('<queries>')) x = x.replace('</manifest>', `    <queries>
        <intent><action android:name="android.speech.RecognitionService" /></intent>
        <intent><action android:name="android.intent.action.TTS_SERVICE" /></intent>
    </queries>
</manifest>`);
if (!x.includes('android:allowBackup="false"')) x = x.replace('android:allowBackup="true"', 'android:allowBackup="false"');
fs.writeFileSync(f, x);
console.log('AndroidManifest.xml dipatch');

/* ---- mesin suara native (NaturalTtsPlugin): pasang, atau cabut dengan --revert-native ---- */
const javaDir = path.join(__dirname, '..', 'android', 'app', 'src', 'main', 'java', 'id', 'mentor', 'app');
const mainAct = path.join(javaDir, 'MainActivity.java');
const plug = path.join(javaDir, 'NaturalTtsPlugin.java');
const MAIN_WITH = `package id.mentor.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(NaturalTtsPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
`;
const MAIN_PLAIN = `package id.mentor.app;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {}
`;
if (process.argv.includes('--revert-native')) {
  if (fs.existsSync(plug)) fs.rmSync(plug);
  fs.writeFileSync(mainAct, MAIN_PLAIN);
  console.log('Mesin suara native DICABUT (build tanpa plugin).');
} else {
  fs.mkdirSync(javaDir, { recursive: true });
  fs.copyFileSync(path.join(__dirname, 'native', 'NaturalTtsPlugin.java'), plug);
  fs.writeFileSync(mainAct, MAIN_WITH);
  let m = fs.readFileSync(f, 'utf8');
  if (!m.includes('com.google.android.tts')) m = m.replace('<queries>', '<queries>\n        <package android:name="com.google.android.tts" />');
  fs.writeFileSync(f, m);
  console.log('NaturalTtsPlugin dipasang + <queries> com.google.android.tts');
}
