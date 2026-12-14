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
