# Defects
LIM-03 (the char limit is counted per batch item) is a spec gap, not a defect: see Q-2 in drill/it1/run-log.md.

## DEF-001 – Downloading an unknown or expired translated file returns 500 instead of 404
**Severity:** Medium (server error for user input; it pollutes 5xx alerting and hides the real cause) · **Priority:** P2 · **Status:** Open
**Found by:** NEG-01 (`DetectAndFileTests.unknownDownloadReturns404`), iteration 2 · **Requirement:** R-13, R-15
**Steps to reproduce**
```bash
curl -si http://127.0.0.1:5001/download_file/missing-1234.txt
```
**Expected:** 404 for a resource that does not exist [assumption: REST convention]. In any case not 5xx: a server error for client input is always a defect.
**Actual:** `HTTP/1.1 500 INTERNAL SERVER ERROR`, `{"error":"The server encountered an internal error and was unable to complete your request. Either the server is overloaded or there is an error in the application."}`
**Notes:**
- Likely an unhandled file-not-found on the download path.
- In a multi-replica deployment, file storage is local to the replica that produced the file. A download routed to another pod would hit this same 500.
- Relevant to the "intermittent 500s while CI is green" question in the brief.
