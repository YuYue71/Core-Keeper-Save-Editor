# Changelog

## v3.0.8

- Stop the local service after the last browser document closes, with a 10-second refresh grace period and a 5-minute missing-heartbeat fallback. Preserve the unsaved-draft close warning and allow multiple/background tabs.
- Reuse the existing service when launching the same installation repeatedly, using an OS file lock and a session-authenticated instance check.
- Drain in-flight requests before automatic shutdown and terminate the JVM after explicit Exit. Release the instance record and lock so the editor can restart cleanly.
- Allow existing tabs to reconnect after system resume before expiring their heartbeat leases.



## v3.0.7

- Simplify the grouped-pet footer to Clear extra talents only. Retain grouped count updates and individual details; keep other sections' bulk controls unchanged.

- Raise the pet limit and pet-only batch bound to 4096 (4087 extra entries with the original 9 slots); keep other/mixed batches at 128.

- Group extra-pet talent counts with independent active counts, protected first-9 slots, lazy paginated details and retained per-type input drafts.
- Apply grouped count changes atomically and optimize pure pet batches with one shared decoded editor per slot.

## v3.0.6

- Add a shared range selector to skill XP, talent trees, souls, conditions, pet talent type/activation and record lists. Support replacing/adding/removing ranges, select all and deselect all.
- Allow skill-XP batches to target existing skill IDs, validating the complete subset before updating. Preserve legacy all-skills requests.
- Keep bulk selection drafts separate by revision and by pet/talent group.
- Consolidate pet management iterations in v3.0.6: a 1024-entry pet limit, type/activation editing, extra-talent clearing and selected/range deletion.
- Separate range controls, settings and selectable entries in responsive dialogs. Align checkboxes before labels, contain long lists and retain visible action buttons.

## v3.0.5



- Replace source-sampled condition addition with a fixed 381-ID selector for character formats 12/18.
- Add bilingual name/ID search, raw integer values, configurable seconds/Infinity duration, live previews and 1..64 additions.
- Validate catalog IDs and new-condition fields on the server; initialize Timer to zero without reading existing effects.


## v3.0.4

- Fix condition-add dialogs failing on Infinity and select fields lacking a default option.
- Expose strict-JSON-safe condition sample IDs and raw scalar strings.
- Add condition previews, per-entry details and a searchable 382-entry reference with inspected attribute/rule metadata and value scaling.


## v3.0.3

- Add direct positive item-ID changes for occupied slots with explicit amounts.
- Clear old item names/auxiliary data and reset variation on identity changes, preserving slot locks, array lengths and auxiliary indexes.


## v3.0.2

- Complete Traditional Chinese condition names and localize condition fields in bulk and single-entry dialogs.
- Add bulk pet talent type editing, preserving each activation state unless explicitly changed.


## v3.0.1

- Make the saved maximum-health snapshot read-only and explain the game's recalculation in both languages.
- Reject direct maxHealth edits in the API. Preserve the existing health-bonus condition editing path.
- Provide Windows x64 portable and source archives with SHA-256 checksums.

## v3.0.0

- Add Traditional Chinese/English UI and persistent language preferences.
- Add readable skill, talent-node, soul and condition names.
- Add atomic bulk operations for pet talents, talent allocation, souls and conditions.
- Package a native Windows executable with a bundled runtime.

## v2.4

- Synchronize the inventory reload marker with inventory/pet edits to avoid matching stale world-session inventory.
- Restore the marker together with inventory draft groups.

## Earlier development

- Add exact JSON handling, draft comparison/revert, exports, conflict checks and backups.
- Restrict inventory editing to existing items and remove cross-character/preset operations.
- Keep the editor independent from game-side mods.
