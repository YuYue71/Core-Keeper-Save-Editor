# Third-party notices

The MIT license applies to original editor code only. Third-party components and game-related labels retain their applicable rights and terms.

## Java runtime

- Official release runtime: Eclipse Temurin 17.0.20.1+1, Windows x64, generated with jlink. The Java implementation was not modified.
- Requested modules: java.base, java.desktop, jdk.httpserver, with their required modules.
- Terms: GNU GPL version 2 with the Classpath Exception and component-specific terms supplied by the JDK.
- Keep the complete runtime/legal/ directory and any supplied runtime/NOTICE with the portable distribution.
- The original JDK release metadata is recorded in licenses/TEMURIN-JDK-RELEASE.txt. A locally rebuilt package may use a different installed JDK; its own runtime metadata and legal notices apply.
- Upstream implementation/source: https://github.com/adoptium/jdk17u
- Build tooling: https://github.com/adoptium/temurin-build
- Binary/source releases: https://github.com/adoptium/temurin17-binaries/releases

The source archive is the source of this editor, not the source of the JDK. It does not include a Java runtime. The portable release includes the runtime and its notices.

## Game names and metadata

Core Keeper and related names belong to their respective owners. This is an unofficial tool and is not affiliated with or endorsed by the game developers or publisher.

The interface contains limited name/ID mappings, selected condition-table flags and short localized effect descriptions used to identify save entries, inspected from an installed Core Keeper 1.3.1 copy. Some short labels are descriptive translations. These mappings and descriptions do not grant a license to the game or relicense game text under MIT. No game executable, DLL, asset bundle, artwork, audio or player save is included.

## Other dependencies

The editor has no third-party Java or frontend runtime library. Node.js and Python are optional development-test tools, not bundled editor dependencies. Diagnostic tools used during development are not part of the source or portable release.
