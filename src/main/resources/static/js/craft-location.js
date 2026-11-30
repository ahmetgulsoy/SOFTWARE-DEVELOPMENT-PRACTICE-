
document.addEventListener("DOMContentLoaded", function () {

    const mapElement = document.getElementById("craft-map");

    // This script is shared by Create and Edit pages.
    if (!mapElement) {
        return;
    }

    const latitudeInput = document.getElementById("latitude");
    const longitudeInput = document.getElementById("longitude");
    const clearButton = document.getElementById("clear-location-button");
    const coordinatesText = document.getElementById("location-coordinates");

    const searchInput = document.getElementById("location-search");
    const searchResults = document.getElementById("location-search-results");
    const searchStatus = document.getElementById("location-search-status");

    const defaultLatitude = 41.0082;
    const defaultLongitude = 28.9784;

    const map = L.map("craft-map").setView(
        [defaultLatitude, defaultLongitude],
        6
    );

    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution:
            '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(map);

    let marker = null;
    let searchTimeout = null;
    let activeController = null;

    // Cache previous searches to avoid unnecessary API requests.
    const searchCache = new Map();

    function updateLocation(latitude, longitude) {

        latitudeInput.value = latitude;
        longitudeInput.value = longitude;

        coordinatesText.textContent =
            `Latitude: ${latitude.toFixed(6)}, Longitude: ${longitude.toFixed(6)}`;

        if (marker) {
            marker.setLatLng([latitude, longitude]);
        } else {
            marker = L.marker([latitude, longitude]).addTo(map);
        }
    }

    function clearLocation() {

        latitudeInput.value = "";
        longitudeInput.value = "";

        coordinatesText.textContent = "No location selected.";

        if (marker) {
            map.removeLayer(marker);
            marker = null;
        }
    }

    // Select the exact Craft location by clicking on the map.
    map.on("click", function (event) {
        updateLocation(
            event.latlng.lat,
            event.latlng.lng
        );
    });

    clearButton.addEventListener("click", clearLocation);

    // Location search using the OpenStreetMap Nominatim service.
    if (searchInput && searchResults && searchStatus) {

        searchInput.addEventListener("input", function () {

            clearTimeout(searchTimeout);

            if (activeController) {
                activeController.abort();
                activeController = null;
            }

            const query = searchInput.value.trim();

            searchResults.innerHTML = "";
            searchStatus.textContent = "";

            if (query.length < 3) {
                searchStatus.textContent =
                    "Enter at least 3 characters to search.";
                return;
            }

            searchStatus.textContent = "Waiting for search...";

            // Debounce requests to respect Nominatim usage limits.
            searchTimeout = setTimeout(() => {
                searchLocations(query);
            }, 1000);
        });
    }

    async function searchLocations(query) {

        const cacheKey = query.toLowerCase();

        if (searchCache.has(cacheKey)) {
            displaySearchResults(searchCache.get(cacheKey));
            return;
        }

        activeController = new AbortController();

        searchStatus.textContent = "Searching...";

        const params = new URLSearchParams({
            q: query,
            format: "jsonv2",
            limit: "5",
            addressdetails: "1"
        });

        try {

            const response = await fetch(
                `https://nominatim.openstreetmap.org/search?${params.toString()}`,
                {
                    headers: {
                        "Accept": "application/json"
                    },
                    signal: activeController.signal
                }
            );

            if (!response.ok) {
                throw new Error("Location search failed.");
            }

            const results = await response.json();

            searchCache.set(cacheKey, results);

            displaySearchResults(results);

        } catch (error) {

            if (error.name === "AbortError") {
                return;
            }

            console.error("Location search error:", error);

            searchStatus.textContent =
                "Unable to search locations. Please try again.";

        } finally {
            activeController = null;
        }
    }

    function displaySearchResults(results) {

        searchResults.innerHTML = "";

        if (!results || results.length === 0) {
            searchStatus.textContent = "No locations found.";
            return;
        }

        searchStatus.textContent =
            `${results.length} location(s) found.`;

        results.forEach(result => {

            const button = document.createElement("button");

            button.type = "button";
            button.className = "location-search-result";
            button.textContent = result.display_name;

            button.addEventListener("click", function () {

                const latitude = Number(result.lat);
                const longitude = Number(result.lon);

                if (!Number.isFinite(latitude) ||
                    !Number.isFinite(longitude)) {
                    return;
                }

                // Move the map to the selected search result.
                // This does not select or save the Craft location.
                map.flyTo(
                    [latitude, longitude],
                    13
                );

                searchInput.value = result.display_name;
                searchResults.innerHTML = "";

                searchStatus.textContent =
                    "Area selected. Click the map to choose the exact Craft location.";
            });

            searchResults.appendChild(button);
        });
    }

    // Restore existing coordinates when editing a Craft.
    const initialLatitude = latitudeInput.value;
    const initialLongitude = longitudeInput.value;

    if (initialLatitude !== "" && initialLongitude !== "") {

        const latitude = Number(initialLatitude);
        const longitude = Number(initialLongitude);

        if (
            Number.isFinite(latitude) &&
            Number.isFinite(longitude) &&
            latitude >= -90 && latitude <= 90 &&
            longitude >= -180 && longitude <= 180
        ) {
            updateLocation(latitude, longitude);
            map.setView([latitude, longitude], 13);
        }
    }

});
