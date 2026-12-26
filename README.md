# Flossy MiniMap

**v0.1.0 community preview — experimental, simulation-only.** A transparent street-map HUD and route rehearsal tool for OBS and IRL streaming layouts. Made for feedback from streamers and overlay developers. No real GPS is collected or transmitted by this release.

| Day | Night |
|:--:|:--:|
| ![Day map](docs/images/day.png) | ![Night map](docs/images/night.png) |
| **Water** | **City** |
| ![Water map](docs/images/water.png) | ![City map](docs/images/city.png) |

Illustrative map locations, not a live streamer's position. Maps by [OpenFreeMap](https://openfreemap.org/) and [OpenMapTiles](https://openmaptiles.org/) using data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright). Screenshots are from the original development snapshot and may show features not in this beta.

## Preview features

- Rotating vector streets under a fixed marker, day/night/water/city themes, simulated heading and motion, keyboard rehearsal and loop simulation.
- Studio, transparent OBS overlay and phone preview sender using an index into a fixed synthetic route.
- Private random pairing codes, local tab transport and optional HTTPS WebRTC connection.
- Receiver validates the preview messages, throttles updates, and returns to an offline preview when data stops.
- Balanced rendering by default, with an optional high-quality mode.

**Not included:** actual GPS, live routes and search, live weather, or native Android transmission. The earlier development implementation is retained in a private development archive; it is not part of this public release. The native sender service is disabled in this preview because real-device privacy and lifecycle behavior have not been verified.

## Try it

1. Download source from this repository. Open `web/index.html` in a WebGL-capable browser to try Studio. Keep internet access enabled for map tiles and fonts. Expand Tracking & privacy and choose Play to rehearse a loop, or use keyboard controls. No device permissions are needed.
2. To test phone pairing, host the unchanged `web/index.html` on your own HTTPS static site. In Studio enter that URL, choose New ID, and copy the generated OBS URL. Keep room links and QR codes out of recordings; the QR stays hidden until explicitly revealed.
3. In OBS add a Browser source, paste the OBS URL, and start with 800 × 600 at 30 FPS. Crop excess transparent area, leaving attribution visible. Use `quality=high` only if performance allows (put query parameters before the room fragment).
4. Copy the phone link or reveal and scan the QR privately. Open the phone link, press Start simulated route, and check for the SIMULATED/PREVIEW label in the overlay. The sender transmits only a fictional movement index, never coordinates from the phone.
5. Press Stop or H to hide the preview; start a fresh room if its code has been exposed. A room code is not identity verification.

For a local pairing test, open the generated OBS and phone URLs in separate tabs on the same HTTP (localhost) origin; local browser messages do not require PeerJS. External map services may still be required to draw the map. Cross-device pairing needs HTTPS and working PeerJS signaling/STUN; some networks need a TURN relay, not included.

## Known limitations and testing

- Real phone + OBS connectivity, hotspot/NAT behavior and OBS frame rate have not been verified in this environment.
- The native Android code is retained for future development, not supported or distributed as an APK.
- Public map/style/font services can be unavailable; offline display may be limited.
- The free weather provider and public route/search endpoints are not called in this release. Review provider terms and dependency integrity before any future integration.
- This is a visual rehearsal tool, **not a navigation or safety tool**.

Run `node tests/core.cjs` and `node tests/preview.cjs` with Node.js 22.15+. They check movement math, synthetic protocol validation, mocked sender/receiver integration, rate limiting, hide behavior and GPS exclusion. For browser checks run `node tests/browser.cjs` with `BROWSER_PATH` pointing to Chrome/Chromium/Edge. Browser/device tests are separate from unit tests.

## Community feedback

Please share reproducible feedback in [GitHub Issues](https://github.com/da0ri1/flossy-minimap/issues): device and browser, OBS version, performance, visibility, readability, and what would make the overlay useful. Use only simulated locations and redact room links and QR codes. Feature requests and contributions are welcome; adoption or usage claims are not made at this early stage.

See [SECURITY.md](SECURITY.md) for reporting security issues and [THIRD_PARTY.md](THIRD_PARTY.md) for service and license restrictions.

## License

[MIT](LICENSE) for original code; [third-party notices](THIRD_PARTY.md) apply separately. Independent project inspired by game navigation displays. No affiliation with Rockstar Games, OBS Project or OpenAI.
