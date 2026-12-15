const map = L.map('map', {
    scrollWheelZoom: false,
    maxBounds: [[42.73, 74.44], [42.97, 74.76]],
    maxBoundsViscosity: 1
}).setView([42.866, 74.590], 12);

// Плитки OpenStreetMap; тёмными их делает CSS-фильтр (.leaflet-tile-pane в jolshare.css)
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; участники OpenStreetMap'
}).addTo(map);

const routeLayers = new Map();
const pickupMarkers = L.layerGroup().addTo(map);
const routeSelectionLayers = L.layerGroup().addTo(map);
const pickupIcon = L.divIcon({
    className: '',
    html: '<div class="map-pin"></div>',
    iconSize: [14, 14],
    iconAnchor: [7, 7]
});
let corridorCircle = null;
let routeSelectionActive = false;
let routeStart = null;
let routeEnd = null;

fetch('/api/routes')
    .then(response => {
        if (!response.ok) throw new Error('Не удалось загрузить маршруты');
        return response.json();
    })
    .then(routes => routes.forEach(addRoute))
    .catch(error => console.error(error));

fetch('/api/reservations')
    .then(response => {
        if (!response.ok) throw new Error('Не удалось загрузить точки посадки');
        return response.json();
    })
    .then(points => points.forEach(point => {
        L.marker([point.pickupLat, point.pickupLng], {icon: pickupIcon})
            .bindPopup(`Посадка · экономия ${point.passengerSavingSom} сом`)
            .addTo(pickupMarkers);
    }))
    .catch(error => console.error(error));

function addRoute(route) {
    const start = [route.originLat, route.originLng];
    const finish = [route.destLat, route.destLng];
    // Мягкое свечение под линией маршрута
    L.polyline([start, finish], {color: '#6ef2a6', weight: 14, opacity: .16, interactive: false}).addTo(map);
    const line = L.polyline([start, finish], {color: '#6ef2a6', weight: 4, opacity: .95}).addTo(map);
    L.circleMarker(start, {radius: 4, color: '#050d0a', weight: 2, fillColor: '#6ef2a6', fillOpacity: 1, interactive: false}).addTo(map);
    L.circleMarker(finish, {radius: 4, color: '#050d0a', weight: 2, fillColor: '#7cc8ff', fillOpacity: 1, interactive: false}).addTo(map);
    const badges = [
        route.idVerified ? 'ID: формат проверен ✓' : '',
        route.licenseVerified ? 'ВУ: формат проверен ✓' : ''
    ].filter(Boolean).join(' · ');
    const escapeHtml = value => String(value).replace(/[&<>"']/g, character => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[character]);
    line.bindPopup(`<strong>${escapeHtml(route.originDistrict)} → ${escapeHtml(route.destinationHub)}</strong><br>${escapeHtml(route.departureTime)} · ${escapeHtml(route.seatPriceSom)} сом<br>${escapeHtml(route.driverName)} · ${badges}`);
    line.on('click', () => highlightCorridor(start));
    routeLayers.set(String(route.id), {line, start});
}

function highlightCorridor(center) {
    if (corridorCircle) map.removeLayer(corridorCircle);
    corridorCircle = L.circle(center, {
        radius: 600, color: '#6ef2a6', weight: 1.5, fillColor: '#6ef2a6', fillOpacity: .1
    }).addTo(map);
}

window.focusRoute = function (id) {
    const route = routeLayers.get(String(id));
    if (!route) return;
    map.fitBounds(route.line.getBounds(), {padding: [50, 50], maxZoom: 14});
    route.line.openPopup();
    highlightCorridor(route.start);
};

function formatCoordinates(point) {
    return `${point.lat.toFixed(5)}, ${point.lng.toFixed(5)}`;
}

function placeRouteStart(point) {
    routeStart = point;
    document.getElementById('start-lat').value = point.lat.toFixed(6);
    document.getElementById('start-lng').value = point.lng.toFixed(6);
    document.getElementById('origin-label').value = `Точка А · ${formatCoordinates(point)}`;
    L.marker(point, {
        icon: L.divIcon({
            className: '',
            html: '<div class="map-tag map-tag-a">A · Откуда</div>',
            iconAnchor: [0, 0]
        })
    }).addTo(routeSelectionLayers);
    document.getElementById('route-map-status').textContent = 'Точка А выбрана · теперь выберите точку Б';
}

function placeRouteEnd(point) {
    routeEnd = point;
    document.getElementById('end-lat').value = point.lat.toFixed(6);
    document.getElementById('end-lng').value = point.lng.toFixed(6);
    document.getElementById('destination-label').value = `Точка Б · ${formatCoordinates(point)}`;
    L.marker(point, {
        icon: L.divIcon({
            className: '',
            html: '<div class="map-tag map-tag-b">B · Куда</div>',
            iconAnchor: [0, 0]
        })
    }).addTo(routeSelectionLayers);

    const distanceKm = routeStart.distanceTo(routeEnd) / 1000;
    L.polyline([routeStart, routeEnd], {color: '#ffb35c', weight: 4, dashArray: '8 7'}).addTo(routeSelectionLayers);
    document.getElementById('route-distance').textContent = `${distanceKm.toFixed(2)} км`;
    document.getElementById('route-map-status').textContent = `Маршрут выбран · ${formatCoordinates(routeStart)} → ${formatCoordinates(routeEnd)}`;
    document.getElementById('publish-route').disabled = false;
    routeSelectionActive = false;
}

function resetRoutePoints() {
    routeSelectionActive = false;
    routeStart = null;
    routeEnd = null;
    routeSelectionLayers.clearLayers();
    document.getElementById('start-lat').value = '';
    document.getElementById('start-lng').value = '';
    document.getElementById('end-lat').value = '';
    document.getElementById('end-lng').value = '';
    document.getElementById('origin-label').value = '';
    document.getElementById('destination-label').value = '';
    document.getElementById('route-distance').textContent = '—';
    document.getElementById('route-map-status').textContent = 'Точки маршрута не выбраны';
    document.getElementById('publish-route').disabled = true;
}

const chooseRoutePoints = document.getElementById('choose-route-points');
const resetRoutePointsButton = document.getElementById('reset-route-points');
if (chooseRoutePoints && resetRoutePointsButton) {
    chooseRoutePoints.addEventListener('click', () => {
        resetRoutePoints();
        routeSelectionActive = true;
        document.getElementById('route-map-status').textContent = 'Кликните по карте, чтобы поставить точку А';
    });
    resetRoutePointsButton.addEventListener('click', resetRoutePoints);
}

map.on('click', event => {
    if (routeSelectionActive) {
        if (!routeStart) placeRouteStart(event.latlng);
        else placeRouteEnd(event.latlng);
        return;
    }

    if (corridorCircle) map.removeLayer(corridorCircle);
    corridorCircle = L.circle(event.latlng, {
        radius: 600, color: '#ffb35c', weight: 1.5, fillColor: '#ffb35c', fillOpacity: .12
    }).addTo(map);
    L.marker(event.latlng, {icon: pickupIcon}).addTo(pickupMarkers).bindPopup('Выбранная точка посадки').openPopup();
    document.querySelectorAll('.pickup-lat').forEach(input => input.value = event.latlng.lat.toFixed(6));
    document.querySelectorAll('.pickup-lng').forEach(input => input.value = event.latlng.lng.toFixed(6));
    const status = document.getElementById('pickup-status');
    if (status) status.textContent = `Точка посадки · ${formatCoordinates(event.latlng)}`;
});
