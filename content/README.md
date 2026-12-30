# Signed catalog

Edit the English and Persian news and the source list in feed.json. Run `python3 -B -m unittest discover -s store`. Supply the raw Ed25519 public half as base64 in PUBLIC_PIN in SignedFeed.jvm.kt before building. An empty pin disables acceptance.

Run `node tools/sign-news.mjs` with the private PEM on standard input from a secure local source. Only feed.signed belongs beside the JSON. Never put signing material in the repository or workflow. The app verifies the original bytes before parsing the catalog. The signature covers the catalog URLs, not the changing contents supplied by those URLs.
