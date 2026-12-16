# Pet talents (v3.0.7)

Pet entries store an exact petTalentID asset address and a Points activation value. The editor limit is 4096 entries including the original first 9 slots, allowing up to 4087 extras. This is not a claimed engine maximum. The 37 built-in IDs were inspected from Core Keeper 1.3.1 and apply to character format 18; other formats rely on same-version observed entries. Unknown IDs/names retain explicit fallbacks.

## Grouped management

The first 9 slots stay individually editable and cannot be removed. Extras are grouped by exact asset ID, with total and active counts; inactive count is derived. Set a type to zero to remove its extras, increase its total to add entries, or use Update all count drafts to redistribute multiple types. The pet footer contains only Clear extra talents, with confirmation and first-9 protection. Other sections retain their bulk/range controls.

Individual details are built only when expanded, at 50 entries per page. They retain original displayed slot numbers and per-entry editing/activation. Search queries and detail pages survive updates. Pending inputs for other types remain unless their baseline changes or the user explicitly reverts drafts.

## Atomic count changes

set-counts accepts one or more {id,total,activeCount} records for one pet/group. Counts apply only to index 9 onward. Validate all IDs/counts and final capacity before mutation, shrink before growth, remove inactive entries first from the end, minimize activation flips and append from a matching existing type template when possible. Keep surviving order and untouched encoded strings/unknown fields. Original first-9 strings and other pets/groups remain untouched. Extra-count growth requires all original 9 slots to exist. Invalid or stale requests leave no partial draft changes.

Pure pet batches share a decoded editor per slot, cache inner data and known IDs, and serialize at completion. Backend legacy operations remain compatible up to 4096 operations; other/mixed batches stay capped at 128. The grouped UI replaces the former pet bulk/add buttons.

## Inventory reload and undo

StartGameRPCSystem may skip importing character inventory when lastActiveSession matches the world's session marker. Inventory/pet edits therefore clear recognized uint4 markers using default(Hash128) semantics so the next login imports the complete character inventory. Check the loaded character is the version to retain. No character GUID or world terrain is changed. Reverting the inventory group restores the related marker too; backups preserve both.

## Gameplay limits

Inspected effect calculations iterate the talent buffer, while the game UI reads only the first 9 entries. Some effects work only for specific pets, have overridden strengths or obey stacking limits. In-game resets may clear activation. Strength/condition definitions belong to game assets, not per-entry save values. The editor does not invent effects or expose a fake multiplier. Serialization/import tests do not establish every gameplay effect; game rules determine activation and persistence.
