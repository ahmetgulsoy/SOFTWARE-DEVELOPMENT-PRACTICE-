# Map-Based Craft Discovery

## Overview

Map View is an alternate presentation of Discovery & Search. It shares the existing keyword, category and Craft-level attribute predicates with Grid View and does not alter the database schema. Only active Crafts with non-null coordinates inside the visible map bounds are returned.

## Request flow

- `GET /discovery?view=map` renders the existing Discovery page with Map View selected; `view=grid` selects the existing paginated grid.
- `GET /discovery/map/crafts` accepts `south`, `north`, `west`, `east`, `q`, repeated `categoryIds` and repeated `pv.<attributeId>` values. Longitude ranges that cross the antimeridian are supported.
- The map endpoint counts matching records before loading markers. If the configured maximum is exceeded, it returns an empty marker list with `limitExceeded=true`; the client asks the user to zoom in or add filters. It never returns a partial set with misleading cluster counts.
- `GET /discovery/map/geocode?q=...` performs an explicit location lookup and returns a display name, center and optional bounds. It does not reverse geocode Craft coordinates.

The marker response contains Craft ID, title, first ordered image URL and coordinates. The first image uses the same `position`, then image ID ordering as Grid View. The client uses Leaflet.markercluster; overlapping markers can be spiderfied at maximum zoom.

## Configuration

| Property | Environment variable | Default |
| --- | --- | --- |
| `map.tiles.url` | `MAP_TILE_URL` | `https://tile.openstreetmap.org/{z}/{x}/{y}.png` |
| `map.tiles.attribution` | `MAP_TILE_ATTRIBUTION` | `© OpenStreetMap contributors` |
| `discovery.map.max-results` | `DISCOVERY_MAP_MAX_RESULTS` | `1000` |
| `discovery.geocoding.url` | `GEOCODING_URL` | `https://nominatim.openstreetmap.org/search` |
| `discovery.geocoding.user-agent` | `GEOCODING_USER_AGENT` | `IndigenousCraftPlatform/1.0` |

The standard OpenStreetMap tile service is intended here only for development and low-volume use. The visible Leaflet attribution must remain enabled; the service has no SLA and prohibits bulk downloading/prefetching. See the [OSM tile usage policy](https://operations.osmfoundation.org/policies/tiles/).

Location lookup is initiated only after the user submits a location, then cached in process and serialized to at most one Nominatim request per second per application instance. Nominatim policy can change; deployments must review its current [usage policy](https://operations.osmfoundation.org/policies/nominatim/) and provide a meaningful identifying User-Agent. For multiple application instances, this in-process request throttle is not shared between instances.

## Operational notes

- No Flyway migration, spatial database extension, paid map service or new frontend framework is required.
- Result limiting is a configured hard cap, not a page window. A future server-side cluster endpoint can replace the marker response without changing the map's bounds and filter request semantics.
- OSM tile availability and Nominatim response availability depend on third-party services and their published policies.
