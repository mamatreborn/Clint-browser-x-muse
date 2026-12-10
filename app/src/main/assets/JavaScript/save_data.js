(function () {
    /* Clint MuseCompat: skip on muse.ai - Muse spaces must run unmodified. */
    if (typeof location !== 'undefined' && location.hostname && (location.hostname === 'muse.ai' || location.hostname.endsWith('.muse.ai'))) return;
    'use strict';
    try {
        if (typeof NetworkInformation === 'undefined') return;
        Object.defineProperty(NetworkInformation.prototype, 'saveData', {
            get: function () { return true; },
            configurable: true,
            enumerable: true
        });
    } catch (e) {}
})();
