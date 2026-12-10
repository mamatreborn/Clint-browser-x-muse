(function () {
    /* Clint MuseCompat: skip on muse.ai - Muse spaces must run unmodified. */
    if (typeof location !== 'undefined' && location.hostname && (location.hostname === 'muse.ai' || location.hostname.endsWith('.muse.ai'))) return;
    'use strict';
    var proto = HTMLScriptElement.prototype;
    var nativeSetAttribute = Element.prototype.setAttribute;
    var srcDescriptor = Object.getOwnPropertyDescriptor(proto, 'src');

    try {
        if (srcDescriptor && srcDescriptor.configurable) {
            Object.defineProperty(proto, 'src', {
                configurable: true,
                enumerable: srcDescriptor.enumerable,
                get: srcDescriptor.get,
                set: function () {}
            });
        }
    } catch (e) {}

    try {
        Element.prototype.setAttribute = function (name, value) {
            if (this instanceof HTMLScriptElement && typeof name === 'string' && name.toLowerCase() === 'src') return;
            return nativeSetAttribute.call(this, name, value);
        };
    } catch (e) {}
})();
