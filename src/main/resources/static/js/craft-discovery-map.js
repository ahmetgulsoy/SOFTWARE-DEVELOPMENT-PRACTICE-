document.addEventListener("DOMContentLoaded", () => {
    const mapElement = document.getElementById("craft-map");
    if (!mapElement || !window.L) return;

    const form = document.getElementById("discovery-form");
    const status = document.getElementById("map-status");
    const locationInput = document.getElementById("location-search");
    const locationButton = document.getElementById("location-search-button");
    const map = L.map(mapElement).setView([20, 0], 2);
    L.tileLayer(form.dataset.tileUrl, {
        attribution: form.dataset.tileAttribution,
        maxZoom: 19
    }).addTo(map);

    const markerCluster = L.markerClusterGroup({
        showCoverageOnHover: false,
        zoomToBoundsOnClick: true,
        spiderfyOnMaxZoom: true,
        chunkedLoading: true
    });
    map.addLayer(markerCluster);
    let activeController;
    let requestNumber = 0;
    let refreshTimer;

    function searchParameters() {
        const params = new URLSearchParams();
        const query = form.querySelector("[name='q']");
        if (query && query.value.trim()) params.set("q", query.value.trim());
        form.querySelectorAll(".category-filter:checked").forEach(input =>
            params.append("categoryIds", input.value));

        const selected = new Map();
        form.querySelectorAll("input[type=hidden][name^='pv.']").forEach(input => {
            if (!selected.has(input.name)) selected.set(input.name, []);
            selected.get(input.name).push(input.value);
        });
        if (selected.size === 0) {
            for (const [name, value] of new URLSearchParams(window.location.search)) {
                if (/^pv\.\d+$/.test(name)) {
                    if (!selected.has(name)) selected.set(name, []);
                    selected.get(name).push(value);
                }
            }
        }
        selected.forEach((values, name) => values.forEach(value => params.append(name, value)));

        const numericNames = new Set();
        form.querySelectorAll("[name^='pn.'], [name^='po.'], [name^='pu.']").forEach(input => {
            numericNames.add(input.name);
            if (input.value !== "") params.append(input.name, input.value);
        });
        for (const [name, value] of new URLSearchParams(window.location.search)) {
            if (/^(pn|po|pu)\.\d+$/.test(name) && !numericNames.has(name)) {
                params.append(name, value);
            }
        }
        return params;
    }

    function makeMarker(craft) {
        const icon = craft.imageUrl
            ? L.icon({ iconUrl: craft.imageUrl, iconSize: [48, 48], iconAnchor: [24, 24],
                popupAnchor: [0, -22], className: "craft-map-marker" })
            : L.divIcon({ className: "craft-map-marker-placeholder", html: "<span>✦</span>",
                iconSize: [42, 42], iconAnchor: [21, 21] });
        const marker = L.marker([craft.latitude, craft.longitude], { icon });
        const popup = document.createElement("div");
        popup.className = "craft-map-popup";
        if (craft.imageUrl) {
            const image = document.createElement("img");
            image.src = craft.imageUrl;
            image.alt = craft.title;
            image.loading = "lazy";
            image.style.cssText = "width:180px;height:120px;object-fit:cover;display:block;margin-bottom:8px";
            popup.appendChild(image);
        }
        const title = document.createElement("strong");
        title.textContent = craft.title;
        popup.appendChild(title);
        const details = document.createElement("a");
        details.className = "btn btn-sm btn-primary d-block mt-2";
        details.href = `/crafts/${encodeURIComponent(craft.craftId)}`;
        details.textContent = "View Details";
        popup.appendChild(details);
        marker.bindPopup(popup);
        return marker;
    }

    async function refreshMarkers() {
        if (activeController) activeController.abort();
        activeController = new AbortController();
        const currentRequest = ++requestNumber;
        const bounds = map.getBounds();
        const params = searchParameters();
        params.set("south", String(Math.max(-90, bounds.getSouth())));
        params.set("north", String(Math.min(90, bounds.getNorth())));
        const rawWest = bounds.getWest();
        const rawEast = bounds.getEast();
        const normalizeLongitude = value => {
            const normalized = ((value + 180) % 360 + 360) % 360 - 180;
            return normalized === -180 && value > 0 ? 180 : normalized;
        };
        params.set("west", String(rawEast - rawWest >= 360 ? -180 : normalizeLongitude(rawWest)));
        params.set("east", String(rawEast - rawWest >= 360 ? 180 : normalizeLongitude(rawEast)));
        status.textContent = "Loading crafts in this map area...";
        try {
            const response = await fetch(`${mapElement.dataset.craftsEndpoint}?${params}`, {
                signal: activeController.signal,
                headers: { "Accept": "application/json" }
            });
            if (!response.ok) throw new Error("Could not load map results.");
            const result = await response.json();
            if (currentRequest !== requestNumber) return;
            markerCluster.clearLayers();
            if (result.limitExceeded) {
                status.textContent = "Too many crafts in this area to display. Zoom in or apply more filters.";
                return;
            }
            result.markers.forEach(craft => markerCluster.addLayer(makeMarker(craft)));
            status.textContent = `${result.totalCount} craft(s) in this map area.`;
        } catch (error) {
            if (error.name === "AbortError" || currentRequest !== requestNumber) return;
            status.textContent = "Unable to load crafts for this map area. Please try again.";
        }
    }

    function scheduleRefresh() {
        clearTimeout(refreshTimer);
        refreshTimer = setTimeout(refreshMarkers, 250);
    }
    map.on("moveend", scheduleRefresh);
    form.querySelectorAll(".category-filter").forEach(input => input.addEventListener("change", scheduleRefresh));
    form.querySelector("[name='q']")?.addEventListener("change", scheduleRefresh);
    form.addEventListener("submit", event => {
        if (document.getElementById("view-parameter").value === "map") {
            event.preventDefault();
            scheduleRefresh();
        }
    });

    async function findLocation() {
        const query = locationInput.value.trim();
        if (!query) {
            status.textContent = "Enter a country, city or district to search.";
            return;
        }
        locationButton.disabled = true;
        status.textContent = "Searching for location...";
        try {
            const response = await fetch(`${mapElement.dataset.geocodeEndpoint}?q=${encodeURIComponent(query)}`,
                { headers: { "Accept": "application/json" } });
            if (response.status === 404) {
                status.textContent = "Location not found. Try a different name.";
                return;
            }
            if (!response.ok) throw new Error("Location search failed.");
            const place = await response.json();
            if ([place.south, place.north, place.west, place.east].every(Number.isFinite)
                    && place.south <= place.north) {
                map.fitBounds([[place.south, place.west], [place.north, place.east]], { maxZoom: 13 });
            } else {
                map.setView([place.latitude, place.longitude], 12);
            }
            status.textContent = `Showing crafts near ${place.displayName}.`;
        } catch (error) {
            status.textContent = "Unable to search this location right now. Please try again.";
        } finally {
            locationButton.disabled = false;
        }
    }
    locationButton.addEventListener("click", findLocation);
    locationInput.addEventListener("keydown", event => {
        if (event.key === "Enter") {
            event.preventDefault();
            findLocation();
        }
    });
    setTimeout(() => map.invalidateSize(), 0);
    refreshMarkers();
});
