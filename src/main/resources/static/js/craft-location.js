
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
    const searchButton = document.getElementById("location-search-button");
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
    let activeController = null;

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

    if (searchInput && searchButton && searchResults && searchStatus) {
        function submitSearch() {
            const query = searchInput.value.trim();
            searchResults.replaceChildren();
            if (query.length < 3) {
                searchStatus.textContent = "Enter at least 3 characters to search.";
                return;
            }
            searchLocations(query);
        }
        searchButton.addEventListener("click", submitSearch);
        searchInput.addEventListener("keydown", event => {
            if (event.key === "Enter" && !event.isComposing) {
                event.preventDefault();
                submitSearch();
            }
        });
        searchInput.addEventListener("input", () => {
            activeController?.abort();
            searchResults.replaceChildren();
            searchStatus.textContent = "";
        });
    }

    async function searchLocations(query) {
        activeController?.abort();
        const controller = new AbortController();
        activeController = controller;
        searchStatus.textContent = "Searching...";
        const params = new URLSearchParams({q: query});
        try {
            const response = await fetch(`${searchButton.dataset.geocodeUrl}?${params}`, {
                signal: controller.signal
            });
            if (!response.ok) throw new Error("Location search failed.");
            const results = await response.json();
            if (!controller.signal.aborted) displaySearchResults(results);
        } catch (error) {
            if (controller.signal.aborted) return;
            searchStatus.textContent = "Unable to search locations. Please try again.";
        } finally {
            if (activeController === controller) activeController = null;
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
            button.textContent = result.displayName;

            button.addEventListener("click", function () {

                const latitude = result.latitude;
                const longitude = result.longitude;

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

                searchInput.value = result.displayName;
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
