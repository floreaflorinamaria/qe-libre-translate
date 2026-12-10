# Task
System under test: LibreTranslate – https://github.com/LibreTranslate/LibreTranslate (tag: v1.10.0, latest release)
Spec (only these count as spec):
- README.md of the repo
- API docs: https://docs.libretranslate.com (Quickstart, Usage Instructions)
- OpenAPI served by the running app: GET /spec (Swagger UI at /docs)
Code review in scope: no – black box, public HTTP API only.
How to run: Docker image `libretranslate/libretranslate:v1.10.0`, e.g.
`docker run -ti --rm -p 5000:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de`
(`--load-only` keeps the model download small); base URL http://localhost:5000.
Deliverables: automated API tests + README (approach, how to run, results, defects).
