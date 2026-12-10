# IT2 – Auth (API keys), file integration, negative
- Requirements: R-12, R-13, R-14, R-20, R-24.
- Techniques: error guessing, contract, a two-step flow.
- The phase has 7 min, so only P1 cases are designed. The rest is deferred.
- Instance B for keys: `--load-only en,es --api-keys --req-limit 0` on `127.0.0.1:5002` (config `keys.base.uri`).

## Assumptions to confirm
| Case | Expected | Why |
|---|---|---|
| AUTH-01, AUTH-02 | 403 + error schema | /spec 403 "Banned" is the only auth code; docs say "To always require the use of an API key" |
| NEG-01 | 400 + error schema for an unsupported file type; 404 for an unknown download name | REST convention, /spec 400 |

## Cases
| ID | Title | Req | Type | Priority | Expected result | Source |
|---|---|---|---|---|---|---|
| AUTH-01 | Translate without an API key on a key-required instance is refused | R-24 | negative (auth) | P1 | 403, `application/json`, error schema; no `translatedText` | [docs/install "set --req-limit to 0 and add the --api-keys flag"] [spec 403] |
| AUTH-02 | Translate with an invalid (random) API key is refused | R-24 | negative (auth) | P1 | 403 + error schema; no `translatedText` | [spec 403] [assumption] |
| TRN-01 | /detect returns a list of {confidence 0..100, language} | R-12, R-20 | contract | P1 | 200; array ≥1; first `language` == "fr" for a French sentence | [docs/api detect] |
| INT-01 | translate_file → GET translatedFileUrl serves a non-empty translated file | R-13 | integration | P1 | 200 `{translatedFileUrl}`; GET on that URL 200, `text/plain`, body non-empty and different from the source text | [docs/api "Translated file url"] [observed] |
| NEG-01 | Unsupported file type and unknown download are refused (data provider) | R-14 | negative | P1 | `.exe` upload → 400 + error schema; GET `/download_file/<random>` → 404 | [assumption] |

## Not covered / deferred (time)
AUTH-03 settings show keys, TRN-02 html, TRN-03 alternatives (F-1), malformed JSON, wrong type, wrong method, valid key, 429.
