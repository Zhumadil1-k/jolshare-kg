const map = L.map('map', {
    scrollWheelZoom: false,
    maxBounds: [[42.73, 74.44], [42.97, 74.76]],
    maxBoundsViscosity: 1
}).setView([42.866, 74.590], 12);

L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; участники OpenStreetMap'
}).addTo(map);

const routeLayers = new Map();
const pickupMarkers = L.layerGroup().addTo(map);
const routeSelectionLayers = L.layerGroup().addTo(map);
const passengerPickupIcon = L.divIcon({
    className: '',
    html: '<div class="map-pin"></div>',
    iconSize: [16, 16],
    iconAnchor: [8, 8]
});
let corridorCircle = null;
let routeSelectionActive = false;
let pickupSelectionActive = false;
let routeStart = null;
let routeEnd = null;
let routeStartMarker = null;
let routeEndMarker = null;
let pickupMarker = null;
let routeLine = null;
let pickupManuallySet = false;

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
        L.marker([point.pickupLat, point.pickupLng], {icon: passengerPickupIcon})
            .bindPopup(`Посадка · экономия ${point.passengerSavingSom} сом`)
            .addTo(pickupMarkers);
    }))
    .catch(error => console.error(error));

function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, character => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    })[character]);
}

function addRoute(route) {
    const start = [route.originLat, route.originLng];
    const finish = [route.destLat, route.destLng];
    const line = L.polyline([start, finish], {color: '#2db8a3', weight: 5, opacity: 1}).addTo(map);
    const badges = [
        route.idVerified ? 'ID проверен ✓' : '',
        route.licenseVerified ? 'Права проверены ✓' : ''
    ].filter(Boolean).join(' · ');
    const photo = escapeHtml(route.driverPhotoUrl || '/images/driver-avatar.svg');
    const popup = `<div style="display:flex;align-items:center;gap:10px;min-width:220px">
        <img src="${photo}" alt="" onerror="this.onerror=null;this.src='/images/driver-avatar.svg'"
             style="width:48px;height:48px;object-fit:cover;border-radius:50%">
        <div><strong>${escapeHtml(route.driverName)}</strong><br>
        <span>★ ${escapeHtml(route.trustScore)}/100</span><br>
        <small>${badges}</small></div>
        </div><hr><strong>${escapeHtml(route.originDistrict)} → ${escapeHtml(route.destinationHub)}</strong>
        <br>${escapeHtml(route.departureTime)} · ${escapeHtml(route.seatPriceSom)} сом
        <br><small>Посадка: ${escapeHtml(route.pickupHint || 'у начальной точки маршрута')}</small>`;
    line.bindPopup(popup);
    line.on('click', () => highlightCorridor(start));
    routeLayers.set(String(route.id), {line, start});

    if (Number.isFinite(route.pickupLat) && Number.isFinite(route.pickupLng)) {
        L.marker([route.pickupLat, route.pickupLng], {icon: passengerPickupIcon})
            .bindPopup(popup)
            .addTo(pickupMarkers);
    }
}

function highlightCorridor(center) {
    if (corridorCircle) map.removeLayer(corridorCircle);
    corridorCircle = L.circle(center, {
        radius: 600, color: '#2db8a3', weight: 1.5, fillColor: '#2db8a3', fillOpacity: .08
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

function updateRouteLine() {
    if (!routeStart || !routeEnd) return;
    const points = [routeStart, routeEnd];
    if (!routeLine) {
        routeLine = L.polyline(points, {color: '#17806f', weight: 4, dashArray: '8 7'})
            .addTo(routeSelectionLayers);
    } else {
        routeLine.setLatLngs(points);
    }
    document.getElementById('route-distance').textContent =
        `${(routeStart.distanceTo(routeEnd) / 1000).toFixed(2)} км`;
}

function syncStartPoint(point) {
    routeStart = point;
    document.getElementById('start-lat').value = point.lat.toFixed(6);
    document.getElementById('start-lng').value = point.lng.toFixed(6);
    document.getElementById('origin-label').value = `Точка А · ${formatCoordinates(point)}`;
    updateRouteLine();
    if (pickupMarker && !pickupManuallySet) setPickupPoint(point, false);
}

function syncEndPoint(point) {
    routeEnd = point;
    document.getElementById('end-lat').value = point.lat.toFixed(6);
    document.getElementById('end-lng').value = point.lng.toFixed(6);
    document.getElementById('destination-label').value = `Точка Б · ${formatCoordinates(point)}`;
    updateRouteLine();
}

function setPickupPoint(point, manuallySet = true) {
    if (manuallySet) pickupManuallySet = true;
    document.getElementById('pickup-lat').value = point.lat.toFixed(6);
    document.getElementById('pickup-lng').value = point.lng.toFixed(6);
    const hint = document.getElementById('pickup-hint').value.trim();
    const popupContent = hint ? `Посадка пассажиров: ${escapeHtml(hint)}` : 'Точка посадки пассажиров';

    if (!pickupMarker) {
        pickupMarker = L.marker(point, {icon: passengerPickupIcon, draggable: true})
            .addTo(routeSelectionLayers);
        pickupMarker.on('dragend', () => setPickupPoint(pickupMarker.getLatLng(), true));
    } else {
        pickupMarker.setLatLng(point);
    }
    pickupMarker.bindPopup(popupContent);
    pickupMarker.bindTooltip('Точка посадки пассажиров', {permanent: true, direction: 'top'});
    document.getElementById('route-map-status').textContent =
        `Маршрут ${formatCoordinates(routeStart)} → ${formatCoordinates(routeEnd)} · посадка ${formatCoordinates(point)}`;
}

function placeRouteStart(point) {
    syncStartPoint(point);
    routeStartMarker = L.marker(point, {
        draggable: true,
        icon: L.divIcon({
            className: '',
            html: '<div class="map-tag map-tag-a">A · Старт</div>',
            iconAnchor: [0, 0]
        })
    }).addTo(routeSelectionLayers).bindPopup('Точка А · Старт маршрута');
    routeStartMarker.on('dragend', () => syncStartPoint(routeStartMarker.getLatLng()));
    document.getElementById('route-map-status').textContent = 'Точка А выбрана · выберите точку Б';
}

function placeRouteEnd(point) {
    syncEndPoint(point);
    routeEndMarker = L.marker(point, {
        draggable: true,
        icon: L.divIcon({
            className: '',
            html: '<div class="map-tag map-tag-a">B · Финиш</div>',
            iconAnchor: [0, 0]
        })
    }).addTo(routeSelectionLayers).bindPopup('Точка Б · Финиш маршрута');
    routeEndMarker.on('dragend', () => syncEndPoint(routeEndMarker.getLatLng()));

    setPickupPoint(routeStart, false);
    document.getElementById('publish-route').disabled = false;
    document.getElementById('route-map-status').textContent =
        'Маршрут готов · коралловый маркер посадки можно перетащить или задать третьим кликом';
    routeSelectionActive = false;
    pickupSelectionActive = true;
}

function clearRouteMap() {
    map.closePopup();
    routeSelectionActive = false;
    pickupSelectionActive = false;
    routeStart = null;
    routeEnd = null;
    routeStartMarker = null;
    routeEndMarker = null;
    pickupMarker = null;
    routeLine = null;
    pickupManuallySet = false;
    routeSelectionLayers.clearLayers();
    ['start-lat', 'start-lng', 'end-lat', 'end-lng', 'pickup-lat', 'pickup-lng',
        'origin-label', 'destination-label', 'pickup-hint'].forEach(id => {
        document.getElementById(id).value = '';
    });
    document.getElementById('route-distance').textContent = '—';
    document.getElementById('route-map-status').textContent = 'Точки не выбраны';
    document.getElementById('publish-route').disabled = true;
}

const chooseRoutePoints = document.getElementById('choose-route-points');
const clearRouteMapButton = document.getElementById('clear-route-map');
if (chooseRoutePoints && clearRouteMapButton) {
    chooseRoutePoints.addEventListener('click', () => {
        clearRouteMap();
        routeSelectionActive = true;
        document.getElementById('route-map-status').textContent = 'Кликните по карте, чтобы поставить точку А';
    });
    clearRouteMapButton.addEventListener('click', clearRouteMap);
}

const pickupHintInput = document.getElementById('pickup-hint');
if (pickupHintInput) {
    pickupHintInput.addEventListener('input', () => {
        if (!pickupMarker) return;
        const hint = pickupHintInput.value.trim();
        pickupMarker.setPopupContent(hint
            ? `Посадка пассажиров: ${escapeHtml(hint)}`
            : 'Точка посадки пассажиров');
    });
}

map.on('click', event => {
    if (routeSelectionActive) {
        if (!routeStart) placeRouteStart(event.latlng);
        else placeRouteEnd(event.latlng);
        return;
    }
    if (pickupSelectionActive) {
        setPickupPoint(event.latlng, true);
        return;
    }

    if (corridorCircle) map.removeLayer(corridorCircle);
    corridorCircle = L.circle(event.latlng, {
        radius: 600, color: '#ff8f70', weight: 1.5, fillColor: '#ff8f70', fillOpacity: .12
    }).addTo(map);
    L.marker(event.latlng, {icon: passengerPickupIcon})
        .addTo(pickupMarkers).bindPopup('Выбранная точка посадки').openPopup();
    document.querySelectorAll('.pickup-lat').forEach(input => input.value = event.latlng.lat.toFixed(6));
    document.querySelectorAll('.pickup-lng').forEach(input => input.value = event.latlng.lng.toFixed(6));
    const status = document.getElementById('pickup-status');
    if (status) status.textContent = `Точка посадки · ${formatCoordinates(event.latlng)}`;
});
