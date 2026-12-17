![Version](https://img.shields.io/badge/version-3.0.8-blue)
![License](https://img.shields.io/badge/license-MIT-green)
![Java](https://img.shields.io/badge/Java-17%2B-orange)
![UI](https://img.shields.io/static/v1?label=UI&message=HTML%20%2F%20CSS%20%2F%20JavaScript&color=blue)
![Windows](https://img.shields.io/badge/Windows-x64-blue)
![Core Keeper](https://img.shields.io/static/v1?label=Core%20Keeper&message=1.3.1%20rules%20reviewed&color=blue)
![Character v12](https://img.shields.io/static/v1?label=Character%20JSON&message=v12%20format%20checked&color=blue)
![Character v18](https://img.shields.io/static/v1?label=Character%20JSON&message=v18%20format%20checked&color=blue)

[中文](#中文) | [English](#english)

# Core Keeper Save Editor

- [中文](#中文): [關於](#關於) | [功能](#功能) | [安裝](#安裝) | [使用方式](#使用方式) | [授權](#授權)
- [English](#english): [About](#about) | [Features](#features) | [Installation](#installation) | [Usage](#usage) | [License](#license)

## 中文

### 關於

Core Keeper Save Editor 是 Windows x64 本機存檔編輯器, 以 Java 17 與 HTML/CSS/JavaScript 開發, 提供繁體中文與英文介面, 用來編輯現有角色與世界資訊.

目前版本為 v3.0.8. 已查核 Core Keeper 1.3.1 規則與角色 JSON v12/v18 格式, 世界資訊 v1 及生成參數 JSON. 這些查核不代表每個遊戲效果, 模組組合或雲端同步流程都已完成遊戲實測.

資料解析與修改在本機完成, 不上傳存檔. 本專案為非官方工具, 不附遊戲執行檔, DLL, 資源包或玩家存檔. 名稱與 ID 對照只用於辨識編輯項目.

### 功能

- **角色與世界資訊**: 編輯角色名稱, 古代金幣, 目前生命保存值, 角色模式與世界模式. 最大生命顯示為唯讀的上次保存值.
- **技能, 天賦與靈魂**: 編輯技能經驗, 天賦節點及靈魂擁有/啟用狀態, 顯示可辨識名稱與天賦剩餘點數估算.
- **批量範圍選擇**: 技能經驗, 天賦樹, 靈魂, 狀態效果, 紀錄清單可依顯示 ID 或序號選取範圍, 支援只選, 加入, 取消, 全選與全不選.
- **既有物品與寵物**: 修改物品數量, 變體與鎖定, 寵物皮膚及詞條種類/啟用狀態. 寵物詞條可複數新增, 每隻最多 4096 筆 (含原有 9 格), 額外詞條依種類調整總量與啟用筆數, 支援全部筆數更新, 清空及50筆分頁明細, 保留前 9 格; 可在進階實驗中直接修改既有物品格的 ID; 不在空格新增物品. 更換 ID 會清除舊名稱與附加資料並將變體歸零, 數量由使用者指定.
- **狀態效果與批量操作**: 從固定完整目錄依 ID 或名稱搜尋並新增狀態效果, 可設定原始數值、秒數或 Infinity 及 1..64 筆新增數量, 即使角色沒有任何狀態也可使用; 提供新增預覽、逐筆詳情及 382 項效果說明目錄, 顯示對應屬性、數值換算與定義規則; 寵物使用分組筆數管理; 天賦, 靈魂及狀態效果保留目前角色的批量操作. 整批驗證成功才更新草稿.
- **雙語與變更檢視**: 中英切換會保留目前草稿, 分頁及搜尋, 並保存語言偏好. 自訂名稱, 路徑與原始數值不翻譯.
- **資料保留與復原**: 未修改欄位保留原始文字及精確數值. 支援修改比對, 群組還原, 匯出副本, 原始檔 SHA-256 衝突檢查及自動備份.

### 安裝

適用 Windows 64 位元電腦. 可攜版已附執行環境, 不需另裝 Java 或遊戲模組.

1. 在本儲存庫的 **Releases** 頁取得 `CoreKeeperEditor-v3.0.8-windows-x64.zip`.
2. 一般使用者選 Windows x64 可攜版, 不需下載原始碼 ZIP.
3. 先將 ZIP **全部解壓縮**, 再開啟 `CoreKeeperEditor` 資料夾.
4. 執行 `CoreKeeperEditor.exe`. 編輯畫面會在預設瀏覽器開啟, 使用本機 `127.0.0.1` 網址.

請保留整個資料夾中的 `app/` 與 `runtime/`, 不要只移動 `.exe`. 如需桌面入口, 可建立執行檔捷徑. 發行附件的 SHA-256 位於 `SHA256SUMS.txt`.

<details>
<summary>開發者: 從原始碼建置</summary>

需要 Windows x64 與 JDK 17 以上, 沒有第三方 Java 或前端執行相依:

```powershell
.\build.ps1
java --add-modules jdk.httpserver -jar CoreKeeperEditor.jar
```

執行 `.\package-windows.ps1` 以 jlink/jpackage 建立完整 Windows 可攜版, 不需 WiX. 輸出位於 `Releases/v3.0.8/`. 技術邊界見 [架構](docs/ARCHITECTURE.md) 與 [驗證紀錄](docs/VALIDATION.md).

</details>

### 使用方式

同一安裝目錄重複啟動會重用既有服務. 關閉最後一個編輯器分頁後約 10 秒自動退出, 重新整理或關閉其中一個分頁不會立即結束服務. 若瀏覽器異常結束且未送出關閉通知, 最後一次介面回應約 5 分鐘後會自動清理. 請先匯出或套用需要保留的草稿.

1. 關閉遊戲與伺服器, 確認存檔同步完成後, 暫停此遊戲的 Steam Cloud.
2. 開啟修改器, 選擇帳號資料夾及角色/世界. 工具會偵測 Steam 本機帳號資料夾, 多帳號時請核對來源. 手動輸入的帳號資料夾應包含 `saves` 與 `worldinfos`.
3. 修改內容先保存在草稿. 透過 **修改清單** 檢查, 必要時還原單一資料群組或全部草稿.
4. 可先按 **匯出副本**, 或按 **備份並套用** 寫回原檔. 來源已被其他程式改寫時, 工具會拒絕套用.
5. 先保存需要保留的草稿. 使用 **結束編輯器** 立即結束服務, 或關閉所有編輯器分頁, 服務會在約 10 秒後自動退出. 關閉不會自動保存草稿.

頂部 **Language** 可切換繁體中文/English. 可攜版的備份與偏好位於 `app/data/`, 匯出位於 `app/exports/`. 搬移或更新工具前, 請保留自己的這兩個資料夾. 分享程式時使用乾淨發行 ZIP, 不要包含自己的資料.

**重要限制**:

- 背包或寵物修改後, 下次登入會以這份角色檔的完整背包為準, 避免世界內舊資料覆蓋. 請確認來源版本正確.
- 最大生命 `maxHealth` 是保存時的計算結果, 遊戲會依基礎生命與效果重算, 因此唯讀. 要改變實際能力, 請調整已知的加成來源, 詳見 [角色能力](docs/CHARACTER_STATS.md).
- 超額天賦可能在開啟天賦頁時被遊戲重設. 寵物額外詞條可能不顯示於前 9 格之外, 重複與跨類型效果依遊戲規則. 詳見 [寵物說明](docs/PET_TALENTS.md).
- 世界資訊或種子修改不會同步 `world.gzip` 地形/實體, 也不會重建世界或自動完成進度.
- 型別可接受的大數值不代表遊戲能安全使用. 發行前已完成解析, 往返, 交易與原生啟動檢查; 遊戲效果及 Steam Cloud 仍有獨立驗證範圍.

### 授權

本專案原創程式碼以 [MIT License](LICENSE) 授權. 隨附執行環境與其他第三方內容保留各自授權, 不改以 MIT 授權. Eclipse Temurin runtime 的法律文件位於可攜版的 `runtime/legal/`. 遊戲名稱, 識別碼與文字標示仍屬各自權利人. 詳見 [第三方說明](THIRD_PARTY_NOTICES.md).

## English

### About

Core Keeper Save Editor is a local Windows x64 save editor built with Java 17 and HTML/CSS/JavaScript. Its Traditional Chinese and English interfaces edit existing characters and world information.

The current version is v3.0.8. Core Keeper 1.3.1 rules, character JSON v12/v18 formats, world information v1 and generation-settings JSON have been inspected. This does not mean every gameplay effect, mod combination or cloud-sync workflow has been tested in-game.

Parsing and editing take place on your computer. Saves are not uploaded. This unofficial tool includes no game executable, DLL, resource bundle or player save. Name/ID mappings identify editable entries.

### Features

- **Character and world information**: Edit names, Ancient Coins, saved current health, character mode and world mode. Maximum health is shown as a read-only last-saved value.
- **Skills, talents and souls**: Edit skill XP, talent nodes and soul ownership/activation, with readable names and estimated talent balances.
- **Batch range selection**: Select displayed ID/index ranges for skill XP, talent trees, souls, conditions, record lists. Replace, add or remove a range, select all or deselect all.
- **Existing items and pets**: Edit item amounts, variations and locks, pet skins and talent types/activation. Add multiple pet talents up to 4096 per pet including the original 9 slots. Manage extra/active counts by type, update all count drafts, clear extras or expand 50-entry detail pages while retaining the first 9 slots. Advanced editing allows direct ID changes in occupied slots. Changing ID clears the old name and auxiliary data and resets variation; the amount is specified by the user. Empty-slot item creation is unavailable.
- **Conditions and bulk operations**: Search and add conditions by ID or name from the complete fixed catalog and configure raw values, seconds/Infinity durations and 1..64 copies, even on a character with no conditions. Addition previews, per-entry details and a 382-entry reference show attributes, value scaling and definition rules. Manage pet counts by type; retain bulk talent, soul and condition edits for the current character. The whole batch must validate before the draft changes.
- **Bilingual review**: Switching language preserves the draft, tab and search, and saves the preference. Custom names, paths and raw values are not translated.
- **Preservation and recovery**: Retain unchanged field text and exact numbers. Review differences, revert related groups, export copies and apply with source SHA-256 conflict checks and automatic backups.

### Installation

Requires 64-bit Windows. The portable build includes its runtime. No separate Java installation or game mod is needed.

1. Open this repository's **Releases** page and get `CoreKeeperEditor-v3.0.8-windows-x64.zip`.
2. Regular users should select the Windows x64 portable build rather than the source ZIP.
3. **Extract the entire ZIP** and open the `CoreKeeperEditor` folder.
4. Run `CoreKeeperEditor.exe`. Your default browser opens the editor at a local `127.0.0.1` address.

Keep `app/` and `runtime/` beside the executable. Do not move the `.exe` alone; create a shortcut if desired. Release SHA-256 checksums are in `SHA256SUMS.txt`.

<details>
<summary>Developers: Build from source</summary>

Requires Windows x64 and JDK 17 or newer. There are no third-party Java or frontend runtime dependencies:

```powershell
.\build.ps1
java --add-modules jdk.httpserver -jar CoreKeeperEditor.jar
```

Run `.\package-windows.ps1` to create a complete Windows portable build with jlink/jpackage, without WiX. Output is written to `Releases/v3.0.8/`. See [Architecture](docs/ARCHITECTURE.md) and [Validation](docs/VALIDATION.md) for technical boundaries.

</details>

### Usage

Launching the same installation again reuses its running service. Closing the last editor tab stops it after about 10 seconds; refreshing or closing one of several tabs does not immediately stop the service. If the browser disappears without a close notification, cleanup occurs about 5 minutes after its last heartbeat. Export or apply drafts you want to keep before closing.

1. Close the game/server, allow pending save synchronization to finish, then pause Steam Cloud for this game.
2. Open the editor and choose an account folder and character/world. Steam account folders are detected locally. Check the source when several accounts exist. A manually entered account folder must contain `saves` and `worldinfos`.
3. Changes remain in the draft. Review **Changes** and revert related groups or the entire draft if needed.
4. **Export copy** to keep the source untouched, or **Back up & apply** to write the original. If another program changed the source, applying is refused.
5. Save drafts you want to keep first. Use **Exit editor** to stop the service immediately, or close all editor tabs to exit automatically after about 10 seconds. Closing does not save drafts automatically.

Use **Language** to switch Traditional Chinese/English. Portable backups/preferences are under `app/data/`; exports are under `app/exports/`. Keep your two folders when moving or updating the tool. Share the clean release ZIP, not your personal data.

**Important limits**:

- After inventory or pet edits, the next login imports the complete inventory from this character file to avoid stale world data. Check that it is the correct source version.
- `maxHealth` is a saved calculation. The game recomputes the cap from base health and effects, so this field is read-only. Change known bonus sources instead; see [Character stats](docs/CHARACTER_STATS.md).
- Overspent talent trees may reset when opened. Extra pet talents may not appear beyond the first 9 game UI slots. Stacking and cross-type effects depend on the game; see [Pet talents](docs/PET_TALENTS.md).
- World information/seed edits do not synchronize `world.gzip` terrain or entities, regenerate worlds or automatically complete progress.
- Type-valid large numbers are not a guarantee of gameplay safety. Parsing, round trips, transactions and native startup have been checked; gameplay effects and Steam Cloud have separate validation limits.

### License

Original project code is licensed under the [MIT License](LICENSE). Bundled runtime and third-party content retain their own licenses and are not relicensed under MIT. Eclipse Temurin notices are retained in the portable build's `runtime/legal/`. Game names, identifiers and text labels remain with their respective rights holders. See [Third-party notices](THIRD_PARTY_NOTICES.md).
