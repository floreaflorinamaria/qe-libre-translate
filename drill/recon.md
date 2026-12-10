# Recon – LibreTranslate v1.10.0

Sources:
- `[task]` = input/task.md.
- `[README]` = repo README @v1.10.0. It has only a tagline, links, credits and the licence: no endpoints, no flags.
- `[docs/usage]`, `[docs/api]`, `[docs/install]` = docs.libretranslate.com. These are live, unversioned docs; the API reference is labelled "LibreTranslate (1.10.0)".
- `[spec]` = `GET /spec` (Swagger 2.0, `info.version` "1.10.0").

## 1. Summary
LibreTranslate is a self-hosted machine-translation HTTP API. It translates text, HTML and files between the loaded languages, detects the language of a text, and lists the languages and their targets. In the setup under test, API keys, rate limits and character limits are all off by default `[observed GET /frontend/settings]`.

## 2. Deliverables
The primary input is `input/QE_Take_Home_Assignment_one_page.pdf` `[pdf]`. `input/task.md` adds the version and the run command. Context: an internal, multi-tenant translation gateway; the evaluation looks at QE strategy, risk and CI/CD thinking `[pdf "multi-tenant AI translation gateway"]`.

| Id | What | Form | Source |
|---|---|---|---|
| D-1 | Decoupled black-box HTTP test script covering one critical enterprise gap. It asserts status codes and schemas, never exact translated text | code | [pdf "covers a critical enterprise gap (e.g., rate limits, invalid API keys, payload boundary validation)"] |
| D-2 | Environment, prerequisites and run steps documented. Model init time is handled in setup and strategy | document | [pdf "Account for initialization time"] |
| D-3 | Brief: production deployment risks and safeguards (K8s replicas behind an LB: shared state, API-key and rate-limit enforcement, model init, routing, resource contention) | README | [pdf "Production Deployment"] |
| D-4 | Brief: the single app-code change that would most improve testability, and why | README | [pdf "Testability"] |
| D-5 | Brief: a CI pipeline that removes the 5-min model download from PR builds | README | [pdf "CI/CD"] |
| D-6 | Brief: telemetry and logs to check first for intermittent 500s while CI is green | README | [pdf "Production Troubleshooting"] |
| D-7 | Execution proof: terminal output of a passing run | README | [pdf "Execution Proof"] |
| D-8 | At least 3 incremental commits, no credentials committed | git | [pdf "at least 3 incremental commits"] |
| D-9 | Public link to the raw AI chat session | QE (link) | [pdf "public link to your raw AI chat session"]. The QE exports and links it; Claude can't produce it |
| D-10 | README with approach, how to run, results, defects | document | [task "README (approach, how to run, results, defects)"] |

Enterprise gap, requirements added from the pdf:
| Id | Requirement | Source |
|---|---|---|
| R-21 | With `--char-limit N`, a text of N chars is accepted and N+1 is rejected with an error body | [docs/install "Set character limit"] [assumption: 400 `{"error"}`, status undocumented] |
| R-22 | With `--batch-limit N`, a batch of N texts is accepted and N+1 is rejected | [docs/install "maximum number of texts to translate in a batch request"] [assumption: 400] |
| R-23 | With `--req-limit N`, the request after N per minute per client gets 429 `{"error"}` | [docs/install "maximum number of requests per minute per client"] [spec 429 "Slow down"] |
| R-24 | With `--api-keys` and `--req-limit 0`, a missing or invalid `api_key` is refused (403 or 400 `{"error"}`) | [docs/install "set --req-limit to 0 and add the --api-keys flag"] [spec 403 "Banned"] |
| R-25 | `/frontend/settings` reports the active `charLimit` and `apiKeys`/`keyRequired` | [spec frontend-settings] [observed] |

Note: creating a *valid* API key needs `ltmanage` inside the container. That breaks the black-box rule (no `docker exec`), so only the missing and invalid key paths are testable.

## 3. System inventory (API, no auth by default)
| Method | Path | Request | Response 200 | Stated codes |
|---|---|---|---|---|
| GET | /languages | – | `[{code, name, targets[]}]` | 200 [spec] |
| POST | /translate | q (string or string[], req), source (code or `auto`, req), target (req), format `text`/`html` (default text), alternatives int (default 0), api_key, glossary object | `{translatedText: string or [], alternatives?, detectedLanguage?{confidence ≤100, language}}` | 200/400/403/429/500, error `{"error": string}` [spec][docs/api] |
| POST | /detect | q (req), api_key | `[{confidence, language}]` | 200/400/403/429/500 [spec] |
| POST | /translate_file | multipart file (req), source, target (req), api_key, glossary | `{translatedFileUrl}` | 200/400/403/429/500 [spec] |
| GET | /download_file/{name} | – | the translated file | not in spec [observed] |
| POST | /suggest | q, s, source, target (all req) | – | 200/403 [spec]. Suggestions are disabled by default [observed settings `suggestions:false`] |
| GET | /frontend/settings | – | `{apiKeys, charLimit, filesTranslation, keyRequired, language{source,target}, suggestions, supportedFilesFormat[]}` | 200 [spec] |
| GET | /health | – | `{"status":"ok"}` | 200 [spec] |

Auth: the `api_key` param is optional when self-hosting [docs/usage "can be optional with self-hosting"]. This instance has `apiKeys:false, keyRequired:false` [observed]. Requests are accepted as JSON and as form-urlencoded [observed].

## 4. Requirements
| Id | Requirement | Source |
|---|---|---|
| R-01 | GET /languages lists the loaded languages with `code`, `name` (English) and `targets` | [docs/api "Human-readable language name (in English)"] |
| R-02 | With `--load-only en,es,fr,de` only those 4 languages are available | [docs/install "Set available languages"] [observed] |
| R-03 | POST /translate with valid source and target returns 200 with `translatedText` | [docs/usage example `{"translatedText": "¡Hola!"}`] |
| R-04 | `source:"auto"` detects the language and adds `detectedLanguage{confidence, language}` | [docs/api "Source language code or "auto" for auto detection"] |
| R-05 | `q` as an array translates each item and returns `translatedText` as an array in the same order | [docs/api schema "string or array"] |
| R-06 | `format:"html"` translates the text and keeps the markup | [docs/usage HTML example] |
| R-07 | `format` defaults to `text`; any value other than `text` or `html` is invalid | [spec enum text, html] [assumption: an unknown value gives 400] |
| R-08 | `alternatives:N` returns up to N alternative translations | [docs/api "Preferred number of alternative translations"] |
| R-09 | `glossary` forces term translations: ≤200 entries, ≤200 chars per entry, case ignored | [docs/usage glossary] |
| R-10 | Missing or invalid required params give 400 with `{"error": string}` | [spec 400 "Invalid request"] |
| R-11 | An unsupported or not-loaded source or target language gives 400 | [assumption: covered by "Invalid request"] |
| R-12 | POST /detect returns a list of `{confidence ≤100, language}` | [docs/api detect] |
| R-13 | POST /translate_file returns 200 `translatedFileUrl`; the URL serves the translated file | [docs/api "Translated file url"] [observed] |
| R-14 | Only the formats in `supportedFilesFormat` are accepted for file translation | [observed settings] [assumption: other formats give 400] |
| R-15 | Responses are `application/json`; errors share the `{"error"}` shape | [spec error-response] |
| R-16 | GET /health returns `{"status":"ok"}` | [spec health-response] |
| R-17 | GET /frontend/settings reflects the server config (charLimit -1 means no limit; apiKeys, filesTranslation, suggestions) | [spec] [observed] |
| R-18 | `--char-limit`, `--batch-limit` and `--req-limit` (429) are enforced when set; all are off by default | [docs/install defaults "No limit"] |
| R-19 | POST /suggest is refused (403) when suggestions are disabled | [spec 403] [assumption: disabled means 403] |
| R-20 | Detection confidence stays within 0..100 | [docs/api "<= 100"] |

## 5. Environment
| Item | Status |
|---|---|
| JDK 21 | ok, at `/usr/libexec/java_home -v 21`. The default `java` is 1.8, so always set `JAVA_HOME` |
| Maven deps (mirror) | ok, `dependency:go-offline` took 3 s (already cached) |
| gh | ok, logged in |
| Docker | ok, 29.9 on arm64. Image `v1.10.0` is arm64, so it runs natively |
| Port 5000 | problem: macOS AirPlay Receiver owns it (answers `Server: AirTunes` 403). Fix: host port **5001** |
| SUT | `docker run -d --name libretranslate -p 5001:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de`. Ready in 21 s on first start and 4 s after a restart [observed] |
| Persistence | A translated file is still downloadable after `docker restart` [observed]. The SUT has no other user-created state |

## 6. Findings
**Contradictions**
- F-1 `[observed]` `alternatives:3` for "Hello" en→fr returned `["Allô ","Allô"]`: a duplicate, one with a trailing space. The docs example also returns fewer than requested (2 of 3). Whether this is a defect is open (Q-2).
- F-2 The README the task names as spec has no API or flag content. All flag facts come from the unversioned docs `[README]`.

**Ambiguities / silent areas**
- No status is documented for char-limit or batch-limit rejection, for an unknown language code, for a source equal to the target, for empty `q`, or for an empty array.
- No file size limit is documented. `/download_file` is not in the spec. File URLs have no stated lifetime.
- `alternatives` has no stated maximum and no stated behaviour for negative values or `format:html`.
- Confidence is a float from 0 to 100. The docs example shows 90.0; 100.0 was observed.

**Hidden state / order risks**
- Limits are server-wide config. Testing `--char-limit`, `--batch-limit` or `--req-limit` needs a second container with flags, which shared tests can't do. Rate-limit tests would interfere with the other tests.
- The translated file store is shared, but its names are unique (UUID).

## 7. Invalid and edge cases
| Area | Case | Expected | Source |
|---|---|---|---|
| translate | missing q / source / target | 400 `{"error"}` | [spec 400] |
| translate | empty q `""` | 400 or `""` | [assumption] |
| translate | unknown target `xx`, not-loaded target `it` | 400 | [assumption] |
| translate | `format:"pdf"` | 400 | [assumption] |
| translate | batch `[]`, batch with an empty item | 400 / item `""` | [assumption] |
| translate | alternatives negative or non-integer | 400 | [assumption] |
| translate | glossary over 200 entries | 400 or ignored | [docs/usage limit] |
| translate | unicode, emoji, very long text | 200, characters kept | [assumption] |
| translate | `source:"auto"` with gibberish or digits only | 200 with some language, or 400 | [assumption] |
| detect | missing q | 400 | [spec] |
| translate_file | no file, unsupported extension `.exe` | 400 | [assumption] |
| download_file | unknown name | 404 | [assumption] |
| any | wrong method (GET /translate) | 405 | [assumption] |
| suggest | suggestions disabled | 403 | [spec 403] |

## 8. Questions for the PO
1. Q-1 What status and message should be returned for an unsupported or not-loaded language, and for empty `q`? Assumption: 400 `{"error"}`.
2. Q-2 Must `alternatives` be distinct, trimmed and different from `translatedText`? Assumption: yes, distinct and trimmed.
3. Q-3 Are limit flags (char, batch, req) in scope? They need a separately configured instance. Assumption: out of scope for 40 m; checked via `/frontend/settings` only.
4. Q-4 Is the README of the repo the intended spec, given it has no API content? Assumption: the docs site plus `/spec` carry the spec.

## 9. Risks
| Risk | Impact | Likelihood | R |
|---|---|---|---|
| Weak input validation (wrong codes / 500s for bad input) | H | M | R-10, R-11, R-07 |
| Batch order or shape mismatch | H | L | R-05 |
| HTML markup broken or injected | M | M | R-06 |
| Alternatives quality (duplicates, whitespace) | M | H (seen) | R-08 |
| File translation: format checks, URL lifecycle | M | M | R-13, R-14 |

## 10. Testability notes
- Translation output is non-deterministic in wording across models. Assert on structure, type, non-emptiness, language-level hints and markup preservation, not exact text, except for stable short phrases (Hello→¡Hola!) and with care.
- Each call is synchronous at ~0.15 s; no poller is needed apart from a startup readiness wait.
- Base URL from config with default `http://127.0.0.1:5001`. Use 127.0.0.1, not `localhost`: `localhost` may resolve to AirPlay on port 5000.
- Limit features need separate server config. They are out of reach from the shared instance.

## Observed (2026-12-10 11:25, base http://127.0.0.1:5001)
Every response had the same headers: `200`, `Content-Type: application/json`, `Server: gunicorn`, and CORS `Access-Control-Allow-Origin: *`.

| Request | Response body |
|---|---|
| `GET /languages` | `[{"code":"en","name":"English","targets":["de","en","es","fr"]},…fr,de,es]`. Each language lists itself as a target |
| `POST /translate {"q":"Hello!","source":"en","target":"es"}` | `{"translatedText":"¡Hola!"}` (0.16 s) |
| `POST /translate` form `q=Hello!&source=en&target=fr` | `{"translatedText":"Bonjour !"}` |
| `POST /translate {"q":"Bonjour, comment allez-vous?","source":"auto","target":"en"}` | `{"detectedLanguage":{"confidence":100.0,"language":"fr"},"translatedText":"Hello, how are you?"}` |
| `POST /translate {"q":["Hello","Good morning"],"source":"en","target":"de"}` | `{"translatedText":["Hallo","Guten Morgen"]}` |
| `POST /translate format html <p class="green">Hello!</p>` en→es | `{"translatedText":"<p class=\"green\">¡Hola!</p>"}` |
| `POST /translate {"q":"Hello","source":"en","target":"fr","alternatives":3}` | `{"alternatives":["Allô ","Allô"],"translatedText":"Bonjour"}` |
| `POST /detect {"q":"Bonjour, comment allez-vous?"}` | `[{"confidence":100.0,"language":"fr"}]` |
| `GET /frontend/settings` | `{"apiKeys":false,"charLimit":-1,"filesTranslation":true,"frontendTimeout":500,"keyRequired":false,"language":{"source":{"code":"auto",…},"target":{"code":"fr",…}},"suggestions":false,"supportedFilesFormat":[".txt",".odt",".odp",".docx",".pptx",".epub",".html",".srt",".pdf"]}` |
| `GET /health` | `{"status":"ok"}` |
| `GET /spec` | Swagger 2.0, version 1.10.0, paths /detect /frontend/settings /health /languages /suggest /translate /translate_file |
| `POST /translate_file` file=hello.txt ("Hello world") en→es | `{"translatedFileUrl":"http://127.0.0.1:5001/download_file/<uuid>.hello_es.txt"}`. GET on the URL: 200 `text/plain`, "Hola mundo"; still 200 after `docker restart` |
