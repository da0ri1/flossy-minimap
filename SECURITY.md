# Security and privacy

## Community preview scope

This release is deliberately simulation-only. Its sender sends a bounded step number from a fictional route; the receiver rejects arbitrary coordinates, geometry and unsupported messages, generates coordinates itself, rate limits moving updates, and hides stale preview data. No browser geolocation, weather, address search or routing requests are made. The native Android sender and location permissions are disabled.

The original development snapshot is retained in a private development archive and is not recommended for deployment. Future real-location development needs a separate threat model and independent testing; do not rely on the old home shield as a guarantee of anonymity.

## Pairing and third parties

Pairing uses random 128-bit room codes passed in URL fragments, not query strings. Room codes are not strong peer authentication; anyone with the code can disrupt the preview. Generate a fresh room if exposed. Keep QR and copy links private, and never share room data in issues. Preview telemetry is non-sensitive synthetic data.

External CDN scripts, tile/font providers and signaling/STUN services remain dependencies. Their supply chain, policies, and availability are not independently audited; no complete security certification is implied. The browser sets a no-referrer policy, but services can still observe network metadata. Do not run an untrusted modified copy.

## Reporting

Use GitHub private vulnerability reporting if enabled; otherwise request a private reporting channel in an issue. Include minimal reproduction steps using simulated data. Never attach real GPS data, home addresses, room links, QR codes, account secrets or unredacted logs. Do not test against other users' rooms.
