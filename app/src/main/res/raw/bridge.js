(function () {
  if (window.__glBridge) return;
  window.__glBridge = true;

  var N = window.AndroidNative; // dipasang native lewat addJavascriptInterface

  function post(name, args) {
    try {
      if (N) N.post(String(name), JSON.stringify(Array.prototype.slice.call(args || [])));
    } catch (e) {}
  }

  // Tanpa SDK iklan: iklan reward langsung dianggap selesai dan hadiah diberikan.
  function grantReward(code) {
    setTimeout(function () {
      try {
        (0, eval)(String(code));
      } catch (e) {
        try { console.error('Reward callback gagal:', e); } catch (_) {}
      }
    }, 250);
  }

  var api = {
    gameLoaded: function () { post('gameLoaded', arguments); },
    levelStartInGame: function () { post('levelStart', arguments); },
    levelCompleteInGame: function () { post('levelComplete', arguments); },
    levelRestartInGame: function () { post('levelRestart', arguments); },
    levelLoseInGame: function () { post('levelLose', arguments); },
    levelClick: function () { post('levelClick', arguments); },
    scoreInGame: function () { post('score', arguments); },
    gameProgressEvent: function () { post('progress', arguments); },
    showInterstitialInGame: function () { post('interstitial', arguments); },
    showRewardedVideo: function (code) {
      post('rewarded', []);
      grantReward(code);
    }
  };

  // Method Android.* lain yang tidak dikenal dibuat no-op supaya game tidak error.
  if (typeof Proxy === 'function') {
    window.Android = new Proxy(api, {
      get: function (t, k) {
        if (k in t) return t[k];
        if (typeof k === 'symbol' || k === 'then' || k === 'toJSON') return undefined;
        return function () { post(k, arguments); };
      }
    });
  } else {
    window.Android = api;
  }

  // ---- Shim cordova minimal -------------------------------------------
  // Banyak game di-export dari Construct 2/3 dengan target "cordova" dan secara
  // opsional memanggil window.cordova.* / plugin cordova. Tanpa SDK cordova yang
  // sesungguhnya, pemanggilan itu bisa melempar ReferenceError/TypeError dan
  // menghentikan game. Sediakan objek tiruan yang aman (no-op / selalu berhasil)
  // supaya kode semacam itu tidak membuat game berhenti total.
  if (!window.cordova) {
    var alwaysGranted = function (perm, success) { if (success) success({ hasPermission: true }); };
    window.cordova = {
      platformId: 'android',
      exec: function (success) { if (typeof success === 'function') { try { success(); } catch (e) {} } },
      plugins: {
        permissions: {
          checkPermission: alwaysGranted,
          requestPermission: alwaysGranted,
          hasPermission: alwaysGranted,
          requestPermissions: function (perms, success) { if (success) success({ hasPermission: true }); }
        }
      },
      InAppBrowser: {
        open: function (url) { try { window.open(url, '_blank'); } catch (e) {} return { addEventListener: function () {}, close: function () {} }; }
      }
    };
  }
  if (typeof window.StatusBar === 'undefined') {
    window.StatusBar = { hide: function () {}, show: function () {}, overlaysWebView: function () {}, styleDefault: function () {}, styleLightContent: function () {} };
  }
  if (typeof window.AndroidFullScreen === 'undefined') {
    window.AndroidFullScreen = { immersiveMode: function (ok, fail) { if (ok) ok(); }, showSystemUI: function () {}, isImmersiveModeSupported: function (ok) { if (ok) ok(); } };
  }

  // ---- Lapor error JS yang tidak tertangani ke native (muncul di Logcat tag
  // GameConsole dan dipakai GameActivity untuk menampilkan layar error bila
  // game gagal total saat baru dimuat) --------------------------------------
  window.addEventListener('error', function (e) {
    try {
      var msg = e && e.message ? e.message : String(e);
      var src = e && e.filename ? e.filename + ':' + e.lineno + ':' + e.colno : '';
      post('jsError', [msg, src]);
    } catch (_) {}
  });
  window.addEventListener('unhandledrejection', function (e) {
    try {
      var reason = e && e.reason ? (e.reason.message || String(e.reason)) : 'unhandled rejection';
      post('jsError', [reason, '']);
    } catch (_) {}
  });

  // Beberapa game (hasil Construct 2 / Cordova) menunggu event ini.
  window.addEventListener('load', function () {
    setTimeout(function () {
      try {
        var ev = document.createEvent('Event');
        ev.initEvent('deviceready', true, true);
        document.dispatchEvent(ev);
      } catch (e) {}
    }, 100);
  });
})();
