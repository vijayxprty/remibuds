# Remibuds

Official landing page for **Remibuds** — a free, private reminder app for medicines, creams and daily routines (Android).

- **Website:** served from this repository via GitHub Pages (`index.html`)
- **App:** `remibuds-2.0.4.apk` (v2.0.4, Android, free, no ads, no account, on-device only)

Made with ♥ by Vijay Mamta Sahani — [@momentswithvms](https://www.instagram.com/momentswithvms/) on Instagram.

- **Source code:** `source/` — the full Remibuds source (Android app + web UI + tests). The app signing key is kept offline and is not in this repository.

The `fix/reminder-actions-and-buddy-care` branch prepares **2.3.0**: native alarm actions and bounded snooze, personal water care, a buddy garden, routine search, and a complete day/night UI refresh. It keeps the original app name and package. A same-certificate signed update requires the original offline signing key; no replacement signing identity is published. See [current validation](docs/remibuds-2.3-validation.md) and [source/build instructions](source/README.md).
