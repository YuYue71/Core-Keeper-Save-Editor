# Character ability edits

The saved maxHealth value is a last-saved calculation. HealthCD.GetMaxHealthWithConditions recomputes the real cap from base health, fixed additions and percentage effects. UpdateHealthByMaxHealthSystem adjusts current health when that cap changes. Direct snapshot editing is therefore disabled in v3.0.1.

Existing condition editing is a separate route to modify known bonuses. conditionsList stores Id, Value, Duration and Timer and is imported into the player's conditions independently of the inventory import-skip branch.

| Condition ID | Inspected meaning |
| --- | --- |
| 4 | Movement speed increase |
| 10 / 22 | Physical melee / ranged damage increase |
| 11 / 48 | Armor / armor percentage increase |
| 12 / 15 | Critical / dodge chance |
| 51 / 52 | Melee / ranged attack speed |
| 99 | Critical damage percentage increase |
| 16 | Permanent maximum-health increase |
| 199 / 200 / 201 / 242 / 300 / 301 | Saved permanent-food-related effects |

These IDs identify types, not guaranteed units or safe unlimited ranges. Use the inspected condition catalog and retain backups. Duration=Infinity does not bypass death, dispel or other removal rules. The editor does not silently convert a requested maximum-health value into a different effect.

Skill XP and talents produce condition bonuses, but levels remain capped by the game and overspent talent trees may reset. Soul powers and suitable support-pet effects can also influence the character. Item variation is not a general damage/armor multiplier and should not be treated as one.

Character conditions, skills, talents, souls, coins and character mode are loaded separately from the same-session inventory-skip branch. Successful import does not guarantee that later gameplay systems retain every saved value.

Condition names use game localization where available and descriptive Traditional Chinese translations of the remaining internal names. All 383 known IDs have Chinese labels; raw IDs and saved values are unchanged. Value, Duration and Timer are displayed as localized labels in the editor.

## Condition reference and numerical preview

The editor includes 382 actual condition definitions (IDs 0..381); ID 382 is an enum boundary, not a playable condition. Each definition records its aggregate attribute mapping and permanent, negative, unique, additive and projectile-related flags. A zero aggregate mapping can mean separately handled trigger logic; it does not prove that the condition has no effect.

350 entries have a localized description, including the game's useSameDescAsId aliases. The remaining entries show the available name and mapping with an explicit unavailable-details message. Game formatting applies Value / 10 for 108 showDecimal definitions. For example, condition ID 5 with Value=250 is displayed as 25.0 health per second, while ID 199 maps to permanent maximum health and can show its saved contribution. These are saved-effect previews, not a simulation of every equipment/skill cap or trigger.

The add dialog uses a fixed catalog of 381 addable IDs (1..381), independently of existing character effects. Search by ID or Chinese/English name and configure a signed 32-bit integer Value, Duration in seconds (0..1e12 or Infinity) and 1..64 copies. Timer starts at zero. The backend constructs and validates the four-field condition; Infinity travels as input text and is emitted in the save dialect. Duration is shown separately from the original Timer, which is not presented as a remaining-time estimate. A permanent definition is distinct from an infinite duration.

The per-entry details, batch-selection hints and searchable catalog share the same metadata. The reference includes None (ID 0), while the addition selector excludes None and the enum sentinel. No source sample is required for addition. Character formats 12 and 18 are supported; unknown formats are rejected. Unique/additive flags describe table rules, not a promise that repeated entries stack in-game.
