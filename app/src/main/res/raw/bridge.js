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
