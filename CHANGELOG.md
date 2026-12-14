# Changelog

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
