# On-premises access and sync audit — 14 October 2026

## Live-instance findings

The public customer server and the development machine are different instances. Do not apply the development machine's diagnosis to the customer server.

- Customer server `http://157.20.214.173:165`: the reported customer account is active and Admin. The license API reports ACTIVE, 100 licensed users and 32 managed accounts. A separate diagnostic system-admin session retained authentication through repeated page/API requests. The customer's repeated logout was reported but has not been reproduced with that customer's browser session.
- Customer sync status reports a legacy CSV user-import failure: row 5 has no unique Area master match; four dependent files were not imported. This demonstrates a deployed sync flow older than the recovered JSON/API implementation in this worktree. No sync run or data changes were initiated during diagnosis.
- Customer sync configuration points to the same host on port 8080. Its login endpoint timed out during two checks. The on-premises server issues `PMS_SESSION_165`; the cloud cookie name could not be verified. A shared cookie collision is a possibility, not a confirmed customer root cause.
- Development instance `127.0.0.1:165`, PID 23252 at inspection: runs `dist/runtime/onprem-ffbe904/app.jar`. Its license reports BIOS mismatch and 25 managed accounts against a limit of 10. Its scheduled sync log records failure to decrypt the saved cloud password with the current secret. These are separate configuration problems requiring the appropriate license and original secret or re-entered cloud password.

## Source fixes

- Shared landing-page selection now redirects a denied page/dashboard to an assigned page, rather than sending users without dashboard access to another denial. Plant-only users land on Plant settings. Accounts with no page grants see an access explanation while remaining signed in.
- Legacy Findings grants remain usable through the existing Reporting redirect.
- Missing/revoked sessions return structured JSON errors for APIs and a usable login redirect for pages. Sync distinguishes missing sessions from missing permissions. Encryption-key failures tell the administrator to re-enter the saved cloud password, without exposing credentials.
- Default session-cookie names use the on-premises-specific prefix `PMS_ONPREM_SESSION_` and follow the effective `server.port`, including command-line overrides, while preserving `SESSION_COOKIE_NAME` overrides. Previously only `SERVER_PORT` controlled the suffix, allowing two ports to use the same cookie name when launched with command-line port overrides. The distinct prefix also isolates on-premises sessions from older cloud defaults on the same host. Users must sign in once after deployment; explicit cookie-name overrides must be distinct for each instance.
- The broken `/home` template route redirects through the permission-aware dashboard route.

Following the user's clarification, Admins and normal users can sync supported pages they can view. Normal users submit an explicit page dataset; the server checks every requested dataset against fresh page permissions and resolves its trusted dependencies. The full saved sync plan remains Admin/system-only. Peer exports, attachment transfer and cloud credentials remain restricted; page sync does not grant those capabilities. License checks and cloud-managed write restrictions remain enforced.

The Priya test on port 166 exposed a transient BIOS lookup failure. Every request previously launched a separate PowerShell CIM query with a five-second timeout. The provider now serializes the first lookup and retains a successfully normalized hardware ID for the process lifetime. Failed reads can be retried; license dates, user limits and binding comparisons are still evaluated normally.

## Verification and remaining work

The full Java suite after the access changes passed 164 tests with the two documented historical-fixture skips. The frontend suite passed 21 tests. Tests cover each single page grant's landing route, view/edit/admin access, revoked sessions, repeated customer navigation and sync through MockMvc, denied sync without session invalidation, credential transfer and normal JSON/API sync. The final cookie configuration test also passed, covering the on-premises prefix, effective-port overrides and explicit cookie names.

Full-suite XML is retained in ignored `dist/access-audit-20261014/full-suite-results`. No interactive browser validation was available, and customer-specific logout remains unconfirmed. A private-window customer test was requested to isolate browser cookie interference.

Follow-up verification for page Sync and BIOS caching: the full suite plus corrected cookie-expectation/rendering reruns yielded 168 passing tests and two documented fixture skips; consolidated XML is in `dist/access-audit-20261014/page-sync-suite`. The 21 frontend tests passed. Both recovery-source fingerprints still match the reviewed baseline, with no new source files in those snapshots.

Local port 166 now runs `dist/runtime/onprem-priya-pagesync-20261014/app.jar` (SHA-256 `36F463D944296C5171A4780F3465DB087CBF156726B4E8AF4E0A709D19D3CD00`), using the original Priya test runtime working directory and database. Priya retained its USER role and 26 view/edit grants across 34 concurrent HTTP requests; every response was 200, and all ten supported pages included the updated Sync script. Evidence is `dist/runtime/onprem-priya-pagesync-20261014/live-verification.json`. This is HTTP/template validation, not interactive browser visual validation. The test instance's cloud connection is not configured; no end-to-end live cloud transfer is claimed.

No customer deployment, license alteration, password change or data repair was performed. A separate loopback-only local test instance was created on port 166 using `brewery_pms_priya_test_20261014`, a development license and the user-requested Priya account with all 26 page view/edit grants. It does not inherit the old instance's data or cloud sync credentials. Release preflight blocks on existing uncommitted cloud release inputs; the required exact-commit browser review is also outstanding. Follow `release-workflow.md` before packaging. Both deployed sync peers must be checked for compatible JSON/API support before updating the customer's installation.
