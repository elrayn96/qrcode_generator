'use strict';
const map = L.map('map', {minZoom:2, maxZoom:19, maxBounds:[[-85,-180],[85,180]], maxBoundsViscosity:1}).setView([-25.9692,32.5732],13);
const tiles = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
  attribution:'© OpenStreetMap contributors', maxZoom:19, noWrap:true, updateWhenIdle:true
}).addTo(map);
const offline = document.getElementById('offline');
tiles.on('tileerror', () => { offline.hidden = false; });
tiles.on('tileload', () => { offline.hidden = true; });
map.on('click', e => map.panTo(e.latlng));
window.gqrCenter = () => {const p=map.getCenter(); return [p.lat, p.lng];};
// WebView may create the document before Compose measures the dialog.
window.gqrResize = () => {
  const box = document.getElementById('map').getBoundingClientRect();
  if (box.width > 0 && box.height > 0) map.invalidateSize({pan:false,animate:false});
  return box.width > 0 && box.height > 0;
};
if (typeof ResizeObserver !== 'undefined') new ResizeObserver(window.gqrResize).observe(document.getElementById('map'));
window.addEventListener('resize', window.gqrResize);
requestAnimationFrame(window.gqrResize);
window.gqrMove = (lat, lon) => {
  if (Number.isFinite(lat) && Number.isFinite(lon) && Math.abs(lat)<=90 && Math.abs(lon)<=180)
    map.setView([Math.max(-85,Math.min(85,lat)),lon],15);
};
