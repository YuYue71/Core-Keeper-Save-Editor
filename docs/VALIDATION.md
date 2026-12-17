# Validation

## v3.0.1 evidence

- Java regression groups: 77 basic, 72 expanded, 87 pet, 23 inventory-session and 24 release checks in the recorded run with local samples supplied read-only.
- Node metadata/localization checks: 17.
- Isolated HTTP checks: 66.
- Total in that recorded run: 366. Runs without optional real samples produce lower counts because sample checks are skipped.
- Real saves were read or edited only in memory. Writes used isolated synthetic data. No original player save was changed by these checks.
- Native x64 launcher was checked twice from a copied image under a non-ASCII path containing spaces and an unrelated working directory. Resource serving, language persistence across randomized origins and clean shutdown passed.
- Isolated browser interaction covered bilingual names, custom-name preservation, bulk pet additions/activation, talent/soul/condition edits, draft/tab/search preservation and full reversion. No JavaScript errors were observed in that run.
- API tests verify that maxHealth remains read-only and that direct edits are rejected. The health calculation path was inspected in the installed game.

The offline GitHub-preparation run passed 275 checks from a clean source copy without private samples: Java 33 + 42 + 70 + 23 + 24, Node 17 and HTTP 66. Two native startup checks passed again. This pass also checks that a clean source copy builds/tests without private files, package notices are included, archives contain only intended files, and published checksums match.

## Boundaries

These checks establish parsing, controlled mutations, transaction behavior, data preservation and startup behavior. They do not establish every final game effect, future game-version compatibility, mod compatibility or Steam Cloud re-synchronization behavior.

The game can recalculate or remove effects. Overspent character talent trees, extra pet talent display/stacking and world information versus terrain synchronization retain the limitations documented in the README.

## Publication scope

The public repository contains application source, build/package scripts, legal notices and technical documentation. The original development test harnesses have been removed during local cleanup. The application launcher is maintained only in the local development workspace. The historical counts above describe those recorded runs. A public source checkout can build and package without those files.

## v3.0.2 targeted verification

- 22 frontend checks: all 383 condition labels have Chinese text, English labels remain available, rendered bilingual bulk-condition dialogs, batch talent selection/type editing, preserved individual activation, explicit activation changes and empty-selection errors. All frontend scripts parse.
- 20 native HTTP checks from a copied image in a non-ASCII path containing spaces: two talent types changed atomically, activation and unselected entries preserved, invalid batch rejected without partial edits, complete group reversion and inventory marker restoration, new frontend resources served and clean shutdown. Only isolated synthetic saves were used and their source bytes were unchanged.
- Original test harnesses remain removed from the project. These checks ran from temporary verification files outside the delivered project. No game-effect or future-version claim is implied.

## v3.0.3 targeted verification

- 41 native HTTP checks: experimental gate, positive 32-bit IDs/amounts, malformed/overflow/zero/negative rejection, occupied-slot constraint, unchanged-ID preservation, no scalar bypass, dependent-data cleanup, lock/index/unknown metadata and unselected-slot preservation, atomic failed batch, returning to the original ID, complete grouped reversion and clean shutdown. Exported isolated drafts were inspected; source bytes were unchanged.
- 34 frontend checks: bilingual item-ID dialog, explicit amount, occupied-slot-only action, ID fallback display, experimental switch, payload mapping and prior localization/pet-bulk coverage. Four frontend scripts parse.
- Verification files remain outside the delivered project. No game-effect validation of arbitrary IDs is claimed.

## v3.0.4 targeted verification

- 24 condition UI checks execute the real operation-dialog builder: Infinity samples, valid initial selection, invalid retained-selection recovery, batch submit, empty-source handling, 382 definitions, scaling, permanent effects, catalog search and bilingual descriptions.
- 20 native HTTP checks verify strict-JSON condition metadata, adding two Infinity-duration samples with unchanged Value/Timer, experimental gate, atomic failed-batch rejection, full reversion, resource delivery and clean shutdown. Synthetic source bytes remain unchanged.
- 34 existing frontend checks cover prior translation, pet bulk and item-ID dialogs; Java compilation and native packaging pass.
- Desktop Chrome with a normally launched isolated copy visibly opened the add dialog, previewed Value 250 as 25.0 health/second, added two effects, searched the 382-entry catalog for ID 199, displayed saved permanent-health contribution 50, switched to English with the draft intact and exited. No browser JavaScript errors were reported. No real save was applied or exported.
- Metadata extraction was checked against 382 unique IDs 0..381 and complete consumption of the 25,268-byte ConditionsTable payload. Category and field order were checked against the installed ConditionInfo/ConditionsTable definitions; formatting/aliases were inspected in ConditionUI and aggregation in SummarizeConditionsSystem. These establish metadata and preview behavior, not every final game outcome.

## v3.0.5 targeted verification

- 81 native HTTP checks used an isolated copy of a newly created, empty format-18 character supplied for this task. The account contained no condition samples. All 381 catalog IDs were added in controlled batches and exported with exact IDs, integer values, fractional durations and Timer=0. Other character roots were compared and preserved. Integer overflow/non-integer/invalid ID and duration cases were rejected, failed batches left the draft unchanged, grouped reversion worked and the original source bytes were unchanged. Format-12 and unknown-format branches were also exercised with isolated fixtures.
- 22 UI checks execute the dialog builder and cover a sample-free catalog, all sorted IDs, Chinese/English/ID searches, no matches, live scaling/duration previews, 1..64 copy payloads and retained drafts. 34 existing frontend checks passed as well, for 137 total checks. All four scripts parse and Java/native packaging succeeds.
- Desktop Chrome loaded the empty-character copy, opened the 381-entry selector, searched Giant Mushroom, set Value=50/Duration=Infinity/count=2 and visibly added two ID-199 entries. ID-5 search previewed Value=250 as 25.0 health/second and Duration=12.5. English UI accepted Chinese search text, no JavaScript errors were reported, and the service exited normally. Both original and isolated source files were hash/byte checked unchanged.
- Verification artifacts remain outside the delivered project; no real save was applied and no game-effect simulation is claimed.

## v3.0.5 pet-limit iteration: 255 entries (earlier local build)

- 45 native HTTP checks: add 246 talents to a 9-entry synthetic pet in one transaction, expose all 255 entries, reject the 256th and reject a 247-add overshoot atomically, edit all 255 types/activation values, preserve the first 9 removal restriction, remove/re-add the last entry, retain auxiliary index/unknown metadata/locks/unrelated fields, export and reopen 255 entries, restore the full inventory group and original session marker. Non-pet and mixed batches over 128 remain rejected. The 246-add request took 0.875 seconds in this isolated run.
- 15 UI checks: remaining capacity, last free slot, disabled addition at 255, type/activation batches of all 255 entries, mixed/generic bounds and Chinese/English labels.
- 22 fixed-condition selector checks passed as regression coverage, for 82 checks total. Java compilation and native packaging passed; no new test files were delivered in the project.
- Only synthetic saves in copied native images were written. This verifies editor serialization and transaction behavior up to 255, not in-game acceptance, persistence or stacking of all 255 talents.

## v3.0.5 pet-limit iteration: 512 entries

The pet-limit iterations are consolidated under v3.0.5. The previous 255-entry limit was reported to work in-game; the 512-entry limit remains an editor-side verified experiment pending game testing.

- 45 native HTTP checks: add 503 entries to a 9-entry synthetic pet in one transaction, expose all 512, reject the 513th, reject a 504-add overshoot atomically, edit all 512 types/activation values, preserve original-slot removal protection, remove/re-add the last entry, preserve auxiliary index/unknown fields/locks, export and reopen all 512, restore the original inventory/session group, and keep unrelated/mixed requests over 128 rejected. The 503-add request took 3.125 seconds in this run.
- 15 pet UI checks passed for capacity, addition limits, all-512 batches and bilingual messages. 22 fixed-condition UI checks passed, for 82 checks total. Synthetic source bytes were unchanged and native startup/shutdown succeeded.
- Same-version packaging was built in a clean isolated source copy. The previous local v3.0.5 directory was retained under private-data/previous-builds before replacement; settings/backups/exports were copied and hash-checked separately, after creating clean distribution archives.

## v3.0.5 pet-limit iteration: 1024 entries

- The user reported the previous 512-entry version works in-game. This iteration raises the editor limit to 1024; in-game testing of 1024 remains pending.
- 45 native HTTP checks passed: add 1015 to an initial 9 entries (10.969 seconds), edit all 1024, reject entry 1025 and an overshooting 1016-add transaction atomically, protect original slots, remove/re-add the last entry, preserve metadata/locks/unknown fields, export/reopen and restore the original group. Other/mixed batches remain capped at 128. Only isolated synthetic saves were written.
- 15 pet UI and 22 fixed-condition selector checks passed, for 82 checks total. Native startup/shutdown and non-ASCII paths with spaces passed.
- Distribution is a clean same-version v3.0.5 rebuild. Existing private settings, backups and exports are retained separately from public archives.

## v3.0.5 pet cleanup verification

- The user reported the 1024-entry build works in-game. This cleanup change was verified with isolated synthetic saves, without writing real game saves.
- 81 native cleanup checks passed: sparse and all-1015 removal, clearing 1024 to 9 (0.062 seconds), invalid/duplicate/protected/out-of-range indices, Advanced editing and stale-revision guards, atomic failure, first-9/other-group/other-pet preservation, exact surviving encoded payloads, unknown fields, auxiliary indices, locks, export/reopen, grouped undo and no-op clearing at 9 entries.
- 30 cleanup UI checks passed: selected/range deletion, bounds, counts, cancellation, default unchecked entries, protected slots, unknown types, target pet, bilingual controls and pet/group/revision-scoped selection drafts.
- Existing capacity checks passed again: 45 native HTTP checks (9 to 1024 addition took 10.109 seconds), 15 pet UI checks and 22 fixed-condition selector checks. Total: 193 checks. Native launch/shutdown succeeded in a non-ASCII path with spaces. Test tooling stays outside the delivered project.

## Pending v3.0.6 shared range selection

- 44 UI checks exercised the real operation-dialog functions in a simulated DOM: every bulk target, sparse ID gaps, zero-based condition indices, one-based 1024 pet slots, inclusive ranges, replace/add/remove/all/none, invalid ranges without selection changes, API payloads, counts, manual selection, draft revision/pet/group isolation and bilingual labels.
- 71 native HTTP checks verified optional existing skill-ID subsets, duplicate/missing/invalid IDs, numeric validation, atomic failure, legacy all behavior, stale revisions, unknown metadata, export/reopen and undo.
- 81 native pet-cleanup regression checks, 30 cleanup UI checks, 15 capacity UI checks and 22 fixed-condition UI checks passed. Total: 263 checks. Tests used isolated synthetic saves. No real game saves were written.
- Native preview uses app version 3.0.5 for local review. v3.0.6 output and publication require the user's confirmation. No v3.0.6 directory, ZIP or tag is created by this preview step.

## v3.0.6 release verification

- Re-ran the release native build: 71 skill-subset HTTP checks, 81 pet-cleanup HTTP checks and 45 pet-capacity HTTP checks passed. Adding 1015 talents took 10.203 seconds; clearing 1015 extras took 0.062 seconds.
- 44 actual-dialog-function range checks, 30 cleanup UI checks, 15 capacity UI checks and 22 fixed-condition UI checks passed against the final frontend. Total: 308 automated checks. Test fixtures remained isolated synthetic saves and source bytes were preserved.
- Chrome visual/DOM verification covered skill XP, souls and pet type editing with 1024 target entries. Desktop 1920x957, short-window 1280x720 and narrow 390x844 viewports were checked in Chinese/English. Dialogs had no horizontal overflow, selection lists scrolled independently, checkboxes preceded their captions and action rows stayed visible. Final paired settings shared matching bottom edges (433px and 490px in the short-window check). The final narrow pet dialog was 359x828px and used a single target column. No browser console errors were recorded. Temporary viewport overrides were reset and the isolated test tab was closed.
- Full shared-dialog layout separates range controls, settings and targets. Existing selection/API semantics were retained. Native version, packaged frontend, archive hashes, source privacy and release metadata are checked before publication.

## Grouped pet count preview verification

- 108 native grouped-count checks passed: no-op preservation, one-entry activation adjustment, inactive-first shrink, preserved original 9 strings and opaque integers, matching templates, full-capacity redistribution with a growth request preceding the shrink, invalid/malformed/duplicate/unknown/oversized request atomicity, fewer-than-9 guard, other pets/groups, export/reopen and grouped undo. Redistributing 1015 entries took 0.125 seconds.
- 49 grouped UI checks passed: one row per catalog/observed type, 9 original rows, collapsed lazy details, 50-entry pagination, total/active/inactive values, row/all-group payloads, input validation, cancellation, search, pending-input preservation and baseline invalidation, bilingual labels.
- Legacy regressions passed: 81 native cleanup +45 native capacity +15 capacity UI +30 cleanup UI +44 range UI +22 condition UI checks. Total: 394 automated checks. Adding 1015 entries in the optimized pet-only batch took 0.109 seconds, versus 10.203 seconds in the prior recorded release test; this is a same-machine synthetic-fixture observation, not a universal latency guarantee.
- The work uses isolated synthetic saves and no real game saves are edited. The released v3.0.6 package remains unchanged; a local preview is delivered for user testing.

- Chrome verified the grouped UI with 1024 synthetic talents: 9 original rows, 37 type rows and zero per-entry detail rows initially. Expanding creates only 50 detail rows. Changed extra counts to 600/300 through the confirmation, paged details, and toggled an individual entry. Final interaction checks preserved the search query and detail page 2/21 while active count changed from 508 to 507. A 390x844 viewport had no page horizontal overflow, including readable 1015/507 number inputs. No browser console errors were recorded. Viewport overrides were reset and test tabs closed. English labels were covered by UI checks; no in-game effect behavior was inferred from browser tests.

## 4096 pet-preview verification

- 45 native capacity checks passed: add 4087 to the original 9, edit all 4096, reject entry 4097, reject overshooting additions atomically, preserve metadata/locks/unknown fields, export/reopen and undo. Addition took 0.265 seconds.
- 81 native cleanup checks passed: sparse removal, remove all 4087 extras, clear 4096 to the original 9, reject invalid/duplicate/protected indices, preserve other pets/groups, export/reopen and undo. Clear took 0.219 seconds.
- 108 native grouped-count checks passed at 4096, including inactive-first removal, minimal activation changes, protected original strings, large opaque integers, matching templates and full-capacity redistribution. Redistributing 4087 extras took 0.390 seconds.
- 15 capacity UI and 49 grouped UI checks passed, including bilingual upper-bound messages, the 4087 extra-count capacity, 4096-entry bulk requests and 50-entry lazy detail pages. Total: 298 targeted checks. All writes used isolated synthetic saves. Editor verification does not establish in-game compatibility at 4096.

## Pet footer simplification

- 9 focused footer UI checks passed: only Clear extra talents remains, grouped Update all count drafts is retained, original first-9 protection, confirmation/cancellation, correct pet/group target and bilingual labels.
- 49 grouped-count UI checks and 34 non-pet range/batch UI checks passed, for 92 checks total. Non-pet portions of features.js were compared byte-for-byte at the text level before/after and remained identical; only the pet renderer and its now-unused helper functions changed. No backend or save serialization changes were made in this iteration.

## v3.0.7 release verification

- The user confirmed the grouped/4096 preview works and authorized release. Re-ran the packaged v3.0.7 build: 45 native capacity checks, 81 native cleanup checks and 108 native grouped-count checks passed. Adding 4087 entries took 0.235 seconds, clearing took 0.250 seconds and redistribution took 0.375 seconds on the synthetic fixtures.
- Final frontend checks passed: 49 grouped UI, 9 pet-footer UI, 34 non-pet batch/range UI and 22 fixed-condition UI checks. Total: 348 checks in this release pass, without adding overlapping prior counts. No real game saves were edited.
- Backend class files and functional frontend assets are compared with the user-tested preview; the visible/app version is updated to v3.0.7. Native legal files, clean source/native archives, source/Repo equality, exclusions and SHA-256 digests are verified before publishing. Private data is migrated only after producing clean archives.


## v3.0.8 service lifetime

- 56 isolated HTTP/process checks: authenticated lifecycle requests, Host/Origin/session validation, invalid IDs, headless mode, refresh replacement, multiple documents, late-message ordering, missing-heartbeat cleanup, four concurrent duplicate launches, lock release/restart, explicit Exit, listener removal and in-flight request protection.
- 11 frontend event checks: heartbeat startup, background visibility, foreground reconnection, pagehide beacon and keepalive fallback, increasing sequences, back-forward-cache restoration and timer cleanup. beforeunload does not release a document.
- 11 lifecycle policy checks: browser startup timeout, deliberate headless mode, resume reconnect window, stale-message rejection, active-request guard, stopped-request rejection and duplicate-launch browser grace.
- 66 existing synthetic HTTP regression checks passed for the unchanged save/service interfaces and API boundaries.
- 14 native/archive checks passed with production grace periods, an unrelated working directory and a non-ASCII path containing spaces: duplicate launch reuse/exit, final-document timeout, explicit Exit/restart, record cleanup, untouched fixture, archive hashes, private/test data exclusion and runtime licenses.
- Total automated checks for this change: 158. Checks use isolated synthetic data, not real player saves.
- Actual Chrome/native verification: reload reconnects, a second tab remains usable after the first closes, editing an isolated world draft and canceling Exit retains that draft, reverting restores the baseline, and the final tab close removes both native parent/child processes, its listener and URL record. Browser console had no errors; the synthetic source remained unchanged. Native tests launched under an interactive command session initially became unreachable; using a detached hidden test process resolved the test-host issue. No user browser settings were changed.
- The 5-minute missing-heartbeat cleanup is a fallback, not an automatic save. Separate installation directories may still run independently. Previous releases must be stopped separately; this version does not terminate arbitrary old processes.
