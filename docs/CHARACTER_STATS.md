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

These IDs identify types, not guaranteed units or safe unlimited ranges. Use known same-version effect sources and retain backups. Duration=Infinity does not bypass death, dispel or other removal rules. The editor does not silently convert a requested maximum-health value into a different effect.

Skill XP and talents produce condition bonuses, but levels remain capped by the game and overspent talent trees may reset. Soul powers and suitable support-pet effects can also influence the character. Item variation is not a general damage/armor multiplier and should not be treated as one.

Character conditions, skills, talents, souls, coins and character mode are loaded separately from the same-session inventory-skip branch. Successful import does not guarantee that later gameplay systems retain every saved value.
