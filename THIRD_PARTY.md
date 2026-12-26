# Third-party notices

The [MIT license](LICENSE) covers original Flossy MiniMap code. The following works and hosted services have separate terms.

## Shipped with the source

- [MapLibre GL JS 4.7.1](https://github.com/maplibre/maplibre-gl-js/tree/v4.7.1) JS and CSS are embedded in web/index.html. Keep [the full BSD and dependency notices](licenses/MapLibre.txt) with copies. These are also in the HTML.
- The Gradle 8.7 wrapper and startup scripts are distributed under [Apache 2.0](licenses/Apache-2.0.txt). The build uses Kotlin 1.9.24, Android Gradle Plugin 8.5.2 and AndroidX Core 1.13.1. See [Kotlin](https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt) and [Android Open Source Project](https://source.android.com/docs/setup/about/licenses). The repository contains no APK. Review packaged dependencies and include their notices before binary distribution.
- Preview images and map screenshots use [OpenFreeMap](https://openfreemap.org/), [OpenMapTiles](https://openmaptiles.org/) and map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), ODbL 1.0. Keep map attribution visible, including in recordings. The screenshots are illustrative renders, not an OSM database.

## Loaded at runtime

- [PeerJS 1.5.4](https://github.com/peers/peerjs/blob/v1.5.4/LICENSE) and [QRCode.js 1.0.0](https://github.com/davidshimjs/qrcodejs/blob/master/LICENSE) are MIT licensed and fetched from CDNs. [Inter](https://github.com/rsms/inter/blob/master/LICENSE.txt) is served by Google Fonts under SIL OFL 1.1.
- Forecasts by [Open-Meteo](https://open-meteo.com/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), rounded to Fahrenheit with custom icons. Its [free hosted API terms](https://open-meteo.com/en/terms) restrict use to non-commercial projects. Check eligibility before using on monetized streams. Use an appropriate provider or proxy if needed. Never put billing credentials in the page.
- [Nominatim](https://operations.osmfoundation.org/policies/nominatim/) and [OSRM](https://github.com/Project-OSRM/osrm-backend/wiki/Api-usage-policy) are shared public services. Search is user initiated. Nominatim limits apply across the whole application, not just per browser. Use your own endpoint for wider deployment, with caching and rate limits. Replace the service URLs in web/index.html before deploying. Do not send confidential addresses to public endpoints.
- PeerJS Cloud and Google STUN provide connection setup. Their availability and policies are independent of this repository.

No Rockstar or OBS branding assets are included. Product names belong to their owners.

## v0.1.0 preview scope

The weather, routing and search integrations described above were part of the original development snapshot. They are disabled/removed from the current preview. External map tiles, fonts, PeerJS, QRCode.js and STUN remain. Runtime CDN integrity and packaged dependency provenance still need independent verification before a production release. Keep the existing attribution visible.
