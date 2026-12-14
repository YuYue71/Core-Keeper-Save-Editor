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

The public repository contains application source, build/package scripts, legal notices and technical documentation. Development test harnesses and local launchers are maintained separately in the development workspace. The historical counts above describe those recorded runs. A public source checkout can build and package without those files.
