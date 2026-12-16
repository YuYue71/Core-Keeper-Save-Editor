# Pet talents

Pet talent entries store an exact petTalentID asset address and a Points activation value. The editor supports known effect types, 0/1 activation, extra entries and bulk operations. Original slots 1-9 cannot be removed; extra slots can. The editor's experimental limit is 1024 entries per pet, not a claimed game engine maximum.

The 37 built-in identifiers were inspected from Core Keeper 1.3.1. Character version 18 can use this catalog; other versions rely on same-version observed entries. Unknown names retain an explicit fallback instead of an invented meaning.

## Reload behavior

StartGameRPCSystem can skip importing the character inventory when lastActiveSession matches the world's valid session marker. In that branch, world inventory can overwrite an otherwise correctly edited character file.

Inventory/pet content edits therefore clear a recognized uint4 session marker using the game's own default(Hash128) semantics. The next login imports the complete character inventory. Check that the loaded character file is the version to retain. This changes no character GUID or world terrain file. The marker reverts and backs up together with inventory data.

## Gameplay limits

The inspected effect calculation iterates the actual talent buffer length; the game talent UI reads the first 9 entries. Extra talents can therefore lack a visible slot. Some effects work only for specific pet types, have zero or overridden strengths, or obey stacking limits. Resetting talents in the game may clear activation.

Strength and condition definitions belong to game assets, not per-entry save values. The editor does not invent arbitrary effects or expose a fake multiplier field. Serialization and inventory-import checks do not replace in-game effect verification.

## Bulk editing

Select Bulk edit talent types for an existing pet talent group. Select entries and a known bonus type. Activation is preserved for each entry unless Change activation state is selected. The existing controlled multi operation validates the whole batch before updating the draft; reverting the inventory group restores related session markers as well.

## 1024-entry editor limit

The backend exposes a 1024-entry limit to the interface. Addition and type/activation bulk editing support all 1024 entries in one pet-only transaction; unrelated or mixed batches retain the 128-operation limit. The original first 9 entries remain protected from removal. This change increases the editor limit and is not a claim that all 1024 entries work or stack in the game.

## Removing extra talents

Bulk delete supports selected entries or an inclusive displayed slot range (1-based, starting at slot 10). The backend validates all original zero-based indices, rejects duplicates, protects slots 1-9 and deletes from highest to lowest in one transaction. Clear extra talents removes all entries after slot 9 without modifying the types/activation of the first 9. Both actions target only the selected pet and talent group, preserve unknown payloads and require Advanced editing. A confirmation displays the removal count. Deletion drafts are scoped by pet, group and revision so a shifted list cannot reuse stale selections. Revert the inventory group in Changes to undo an unsaved cleanup draft.
