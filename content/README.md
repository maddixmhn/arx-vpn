# Signed catalog

Edit the English and Persian news and the source list in feed.json. Run `python3 -B -m unittest discover -s store`. Supply the raw Ed25519 public half as base64 in PUBLIC_PIN in SignedFeed.jvm.kt before building. An empty pin disables acceptance.

Run `node tools/sign-news.mjs` with the private PEM on standard input from a secure local source. Only feed.signed belongs beside the JSON. Never put signing material in the repository or workflow. The app verifies the original bytes before parsing the catalog. The signature covers the catalog URLs, not the changing contents supplied by those URLs.

`on: true` switches a source on for people who have never seen it. Each address is offered once; whoever deletes it does not get it back. Sources marked `lowTrust` always arrive switched off.

`catalogue.json` and `catalogue.signed` are for version 1 and later: a list to choose from, nothing is added by itself. Sign with `node tools/sign-news.mjs catalogue`. `feed.*` stays for 1.2.1 and older.
