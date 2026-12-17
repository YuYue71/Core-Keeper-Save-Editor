# Architecture

Java 17 provides a loopback HTTP service. Plain HTML/CSS/JavaScript provides the editor. There are no third-party Java or frontend runtime libraries.

```mermaid
flowchart LR
    A[Local character/world JSON] --> B[Read-only source snapshot and hash]
    B --> C[Exact JSON and name/pet codecs]
    C <--> D[Draft service and controlled operations]
    D <--> E[Session-authenticated loopback API]
    E <--> F[Bilingual browser UI]
    D --> G[Reparse and validate output]
    G --> H[Export or backup and atomic apply]
```

## Responsibilities

- Json, NameCodec and PetCodec preserve exact numbers, unchanged root text, UTF-8 names and nested pet strings.
- SaveService owns the source snapshot, revision, draft groups, integrity checks, exports, backups and restoration.
- EditOperations defines permitted changes. Its multi operation evaluates a complete batch in memory before committing any draft changes.
- InventorySession clears recognized inventory session markers when inventory content changes, preventing the matching-world-session import skip. Marker and inventory drafts restore together.
- GameRules reads installed talent definitions without modifying game files. SaveLocations discovers valid local account folders.
- Preferences atomically merges language and source-folder preferences, independently of the randomized HTTP origin.
- Main binds only to 127.0.0.1 and requires the launch session token for APIs, with Host/Origin checks and a restrictive content policy.
- web/app.js handles document interaction; features.js handles dedicated editors; i18n.js and names.js contain translations and identifiers.

## Save model

Character JSON v12/v18, worldinfo v1 and world-generation JSON are the inspected formats. Unknown root fields are retained. Structural operations are limited to supported groups; output is reparsed and unchanged root text is compared.

Numbers use BigDecimal. Infinity/-Infinity/NaN are preserved where already supported by the save dialect. Asset IDs remain exact 64-bit integer text in browser controls. Related inventory/name/aux/lock roots and soul roots revert as groups.

maxHealth is a read-only saved calculation, not an editable permanent cap. World terrain/entity gzip content is not parsed or synchronized. Other gameplay constraints remain outside serialization guarantees.

## Native package

jlink supplies a private runtime; jpackage supplies the Windows x64 launcher. The native executable requires its app/ and runtime/ folders. The application resolves its default home beside the packaged JAR, independently of the launch working directory.

## Occupied-slot identity edits

The item-id operation requires Advanced editing, an existing nonempty slot, a positive 32-bit ID and amount. A changed identity resets variation, clears the previous custom name and auxiliary payload, and preserves locks, slot count, auxiliary index and unknown fields. Unchanged IDs retain their name/payload/variation. Inventory session clearing and grouped restoration use the existing transaction path. Numeric validity does not establish that the game recognizes an ID or that a special item can work without its required payload.

## Condition sample transport and descriptions

ReferenceLibrary exposes conditionId and conditionValues as strict-JSON-safe metadata. Save-dialect scalars, including Infinity, remain strings; the browser never JSON.parse()s a raw condition sample. Generic select fields select the first enabled option when no valid default or retained selection exists. The safe source metadata remains available for inspection; condition creation now uses ConditionCatalog and validates the complete transaction.

Selected condition-table metadata and descriptions live alongside GAME_NAMES in web/names.js as CONDITION_INFO. Formatting in features.js is display-only; it never changes saved Value/Duration/Timer. The catalog covers 382 actual definitions and leaves unsupported trigger/scaling details explicit.

## Fixed condition creation

ConditionCatalog owns the inspected contiguous ID range 1..381 and supported save-format versions 12/18. SaveService.options exposes conditionCatalogIds independently of ReferenceLibrary samples. The condition/add operation constructs Id, signed-int Value, nonnegative finite-or-Infinity Duration and Timer=0. The existing multi transaction applies 1..64 UI copies atomically and leaves unrelated roots unchanged.

The generic operation dialog supports searchable select fields. Filtering compares both localized names and the ID, prioritizes exact numeric matches, preserves a selection only while it remains available and refreshes the description from all current input values. The editor does not derive the selector from the active or other characters.

## Pet talent cleanup

pet-talent modes remove-many and clear are single atomic operations. PetCodec validates the whole original index set before descending removal; original slots 1-9 remain protected. The original encoded strings of surviving entries are retained. UI deletion selections use a pet/group/revision scope to prevent stale-index reuse.

## Pet talent and batch bounds

PetCodec.MAX_TALENTS is 4096 and is exposed by SaveService.options as petTalentLimit for the UI. Only multi requests whose children are all pet-talent operations can contain up to 4096 operations. Other or mixed batches retain the 128-operation limit, and nested batches remain forbidden. Both paths validate the complete working draft before committing any changes.

## Shared bulk range selection (v3.0.6)

Checkbox fields opt into the common selector with integer rangeValue and a rangeLabel. Values follow visible IDs/indices: skill/tree/soul/record IDs, zero-based condition indices, and one-based pet talent slots. Range endpoints are inclusive; sparse IDs select only existing options. Replace/add/remove range and select-all/none update only target checkboxes, leaving value-setting flags unchanged. Validation fails before selection changes. Bulk draft selection keys include revision, and pet edit/activation additionally include slot/group identity. Existing operation caps and atomic requests remain unchanged.

skill-all accepts an optional ids list. The server validates the entire nonempty, unique, existing-ID subset (up to 128) before setting XP. Omitting ids retains legacy all-existing-skills behavior. No sample is required for existing IDs, and this path never creates skills.

## Operation dialog layout

The shared dialog separates range controls, settings and selectable targets. Boolean labels place the input before a wrapping caption. Target lists have their own bounded scroll region; the dialog body scrolls while its header and action row stay outside the scroll region. Two-column settings/targets collapse to one column on narrow viewports. Selection values and API payloads are unchanged by layout.


## Service lifetime

SingleInstance locks app/data/.instance.lock per installation and publishes the randomized URL in app/data/.instance.url. A second launch validates that URL with a token-authenticated instance request, opens it and exits. The OS lock is authoritative; stale URL files do not establish ownership. Different installations remain independent.

BrowserLifetime tracks document IDs, monotonically increasing message sequences and heartbeats every 15 seconds. pagehide sends a JSON beacon with the session token, ID, sequence and close action. The endpoint requires the exact Origin and Host, a bounded JSON body and a valid token. Older messages cannot undo a newer close. beforeunload only handles the existing draft warning, so canceling that warning does not release the tab.

The last close starts a 10-second grace period for refresh/navigation. Missing heartbeats expire after 5 minutes, followed by the grace period. Visible and hidden tabs use the same leases; returning to the foreground sends a heartbeat. A watchdog pause longer than 30 seconds gives live tabs a fresh reconnect window after system resume. Browser launches without any attached UI expire after 2 minutes; explicit --no-browser service mode does not expire until a UI first attaches or Exit is requested.

Automatic shutdown does not start while a request is active. Explicit Exit drains the HTTP server and worker pool before System.exit, so AWT/runtime threads cannot keep the packaged process alive. The shutdown hook closes the timer, server and executor and releases the URL record and file lock. The empty lock file is retained to avoid lock-file replacement races. All singleton files remain private runtime data, excluded from source and release archives.
