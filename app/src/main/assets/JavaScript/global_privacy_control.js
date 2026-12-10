(function () {
    /* Clint MuseCompat: skip on muse.ai - Muse spaces must run unmodified. */
    if (typeof location !== 'undefined' && location.hostname && (location.hostname === 'muse.ai' || location.hostname.endsWith('.muse.ai'))) return;
    try {
        Object.defineProperty(Navigator.prototype, 'globalPrivacyControl', {
            get: function () { return true; },
            configurable: true,
            enumerable: true
        });
    } catch (e) {}
})();
