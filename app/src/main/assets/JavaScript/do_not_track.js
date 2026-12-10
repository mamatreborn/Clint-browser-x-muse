(function () {
    /* Clint MuseCompat: skip on muse.ai - Muse spaces must run unmodified. */
    if (typeof location !== 'undefined' && location.hostname && (location.hostname === 'muse.ai' || location.hostname.endsWith('.muse.ai'))) return;
    'use strict';
    try {
        Object.defineProperty(Navigator.prototype, 'doNotTrack', {
            get: function () { return '1'; },
            configurable: true,
            enumerable: true
        });
    } catch (e) {}
})();
