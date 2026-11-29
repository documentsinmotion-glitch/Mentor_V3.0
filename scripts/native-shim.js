/* Mentor · jembatan Android
   WebView Android tidak punya Web Speech Recognition. Berkas ini (hanya disisipkan pada build Android)
   memasangkan antarmuka webkitSpeechRecognition ke plugin native @capacitor-community/speech-recognition,
   sehingga kuis lisan (jawab dengan suara) tetap berfungsi tanpa mengubah kode aplikasi.
   Juga mengganti speechSynthesis WebView (daftar suaranya sering kosong di APK) dengan mesin teks-ke-ucapan
   native Android lewat @capacitor-community/text-to-speech. */
(function () {
  var C = window.Capacitor;
  if (!C || !C.isNativePlatform || !C.isNativePlatform() || !C.registerPlugin) return;
  var P = C.registerPlugin('SpeechRecognition');
  function NativeSR() { this.lang = 'id-ID'; this.interimResults = false; this.continuous = false; this.onresult = this.onerror = this.onend = null; this._on = false; }
  NativeSR.prototype.start = function () {
    var self = this; self._on = true;
    var fail = function (code) { if (self._on && self.onerror) self.onerror({ error: code }); };
    var done = function () { var was = self._on; self._on = false; if (was && self.onend) self.onend(); };
    P.requestPermissions().then(function (perm) {
      if (!self._on) return;
      if (perm && perm.speechRecognition === 'denied') { fail('not-allowed'); return done(); }
      return P.start({ language: self.lang || 'id-ID', maxResults: 1, partialResults: false, popup: false }).then(function (r) {
        var t = r && r.matches && r.matches[0];
        if (self._on && t && self.onresult) { var item = [{ transcript: t, confidence: 1 }]; item.isFinal = true; self.onresult({ resultIndex: 0, results: [item] }); }
        done();
      });
    }).catch(function (e) {
      var m = String((e && e.message) || e || '');
      fail(/permission|denied/i.test(m) ? 'not-allowed' : 'no-speech'); done();
    });
  };
  NativeSR.prototype.stop = function () { try { P.stop(); } catch (e) { /* noop */ } };
  NativeSR.prototype.abort = function () { this._on = false; try { P.stop(); } catch (e) { /* noop */ } };
  window.SpeechRecognition = window.webkitSpeechRecognition = NativeSR;
})();

/* ---- teks-ke-ucapan native ---- */
(function () {
  var C = window.Capacitor;
  if (!C || !C.isNativePlatform || !C.isNativePlatform() || !C.registerPlugin) return;
  var T = C.registerPlugin('TextToSpeech');
  var NT = null; try { if (C.isPluginAvailable && C.isPluginAvailable('NaturalTts')) NT = C.registerPlugin('NaturalTts'); } catch (e) { /* noop */ }
  var useNT = !!NT, swapped = false;
  function fallbackToCommunity() { if (!useNT) return; useNT = false; swapped = true; T = C.registerPlugin('TextToSpeech'); try { T.addListener('onRangeStart', onRange); } catch (e) { /* noop */ } load(); }
  function P() { return useNT ? NT : T; }
  var voices = [], cur = null, tries = 0;
  function Utt(t) { this.text = t == null ? '' : String(t); this.lang = ''; this.voice = null; this.rate = 1; this.pitch = 1; this.volume = 1; this.onstart = this.onend = this.onerror = this.onboundary = this.onpause = this.onresume = null; }
  var syn = {
    speaking: false, pending: false, paused: false, onvoiceschanged: null,
    getVoices: function () { return voices; },
    speak: function (u) {
      cur = u; syn.speaking = true;
      var idx = voices.indexOf(u.voice);
      var lang = (u.voice && u.voice.lang) || u.lang || 'id-ID';
      var opts = { text: u.text, lang: lang, rate: Math.min(2, Math.max(.3, u.rate || 1)), pitch: Math.min(2, Math.max(.3, u.pitch || 1)), volume: u.volume == null ? 1 : u.volume, category: 'playback', queueStrategy: 0 };
      if (idx >= 0) opts.voice = idx;
      setTimeout(function () { if (cur === u && u.onstart) u.onstart({}); }, 0);
      P().speak(opts).then(function () {
        if (cur !== u) return; cur = null; syn.speaking = false; if (u.onend) u.onend({});
      }).catch(function (err) {
        if (cur !== u) return;
        if (useNT && /unavailable|not implemented|tidak tersedia/i.test(String((err && err.message) || err))) { fallbackToCommunity(); cur = null; syn.speaking = false; if (u.onerror) u.onerror({ error: 'synthesis-failed' }); return; }
        cur = null; syn.speaking = false; if (u.onerror) u.onerror({ error: String((err && err.message) || err).indexOf('LANG_MISSING_DATA') >= 0 ? 'language-unavailable' : 'synthesis-failed' });
      });
    },
    cancel: function () { cur = null; syn.speaking = false; try { P().stop(); } catch (e) { /* noop */ } },
    pause: function () { syn.paused = true; }, resume: function () { syn.paused = false; },
    addEventListener: function () {}, removeEventListener: function () {}
  };
  function onRange(i) { if (cur && cur.onboundary) cur.onboundary({ name: 'word', charIndex: i.start, charLength: i.end - i.start }); }
  try { if (NT) NT.addListener('onRangeStart', onRange); } catch (e) { /* noop */ }
  try { T.addListener('onRangeStart', onRange); } catch (e) { /* noop */ }
  function load() {
    P().getSupportedVoices().then(function (r) {
      var list = (r && r.voices) || [];
      if (list.length) { voices = list; if (typeof syn.onvoiceschanged === 'function') syn.onvoiceschanged({}); }
      else if (++tries < 12) setTimeout(load, 700);
    }).catch(function () { if (useNT && tries > 3) return fallbackToCommunity(); if (++tries < 12) setTimeout(load, 700); });
  }
  /* diagnosis Google TTS untuk antarmuka (kartu 'Suara perangkat' di Pengaturan) */
  window.__nativeTts = NT ? { info: function () { return NT.getInfo(); }, openInstall: function () { return NT.openInstall(); }, openSettings: function () { return NT.openSettings(); }, installGoogle: function () { return NT.installGoogle(); } } : null;
  if (NT) setTimeout(function () { NT.getInfo().then(function (i) { window.dispatchEvent(new CustomEvent('nativetts', { detail: i })); window.__nativeInfo = i; }).catch(function () { }); }, 1200);
  Object.defineProperty(window, 'speechSynthesis', { configurable: true, value: syn });
  window.SpeechSynthesisUtterance = Utt;
  load();
})();
