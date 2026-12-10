(function() {
    /* Clint MuseCompat: skip on muse.ai - Muse spaces must run unmodified. */
    if (typeof location !== 'undefined' && location.hostname && (location.hostname === 'muse.ai' || location.hostname.endsWith('.muse.ai'))) return;
    var id = '__clint_dark_mode';
    var existing = document.getElementById(id);
    if (existing) { existing.remove(); return; }
    var s = document.createElement('style');
    s.id = id;
    s.textContent = 'html { filter: invert(100%) hue-rotate(180deg) !important; background: #fff !important; } img, video, canvas, picture, svg, iframe { filter: invert(100%) hue-rotate(180deg) !important; }';
    (document.head || document.documentElement).appendChild(s);
})();
