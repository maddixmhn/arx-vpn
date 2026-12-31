import json
from pathlib import Path
import unittest
from urllib.parse import urlsplit


def validate(rows):
    if not 1 <= len(rows) <= 20:
        raise ValueError('catalog size')
    seen = set()
    for row in rows:
        url = row['url']
        parts = urlsplit(url)
        canonical = url.lower().rstrip('/')
        if (parts.scheme != 'https' or parts.netloc not in ('github.com', 'raw.githubusercontent.com')
                or parts.query or parts.fragment or not parts.path.strip('/') or canonical in seen
                or not row['name'].strip() or any(c.isspace() for c in url)):
            raise ValueError('invalid public source')
        seen.add(canonical)


class FeedTest(unittest.TestCase):
    def test_catalog(self):
        rows = json.loads(Path('content/feed.json').read_text())['sources']
        validate(rows)
        self.assertTrue(any(r.get('lowTrust') for r in rows))
        self.assertTrue(all(r.get('lowTrust') for r in rows if r['url'].endswith('/proxies.txt')))

    def test_local_and_ambiguous_urls(self):
        for url in ('http://github.com/x', 'https://localhost/x', 'https://127.0.0.1/x',
                    'https://github.com/x?q', 'https://github.com/x#fragment', 'https://github.com:80/x'):
            with self.assertRaises(ValueError):
                validate([dict(name='example', url=url)])

    def test_duplicates(self):
        with self.assertRaises(ValueError):
            validate([dict(name='example', url='https://github.com/x'+suffix) for suffix in ('','/')])
