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
