# Core Keeper Save Editor v3.0.5

## 中文

### 更新內容

- 新增狀態效果改為固定選擇器, 提供 ID 1..381, 不再依賴角色既有效果或其他角色樣本. 支援依 ID 或中英文名稱搜尋.
- 新增效果可設定原始整數數值, 持續秒數或 Infinity, 以及每次 1..64 筆新增數量. 即時預覽作用屬性, 數值換算與效果規則, 新效果的計時值從 0 開始.
- 寵物詞條上限提高至每隻 1024 筆. 純寵物批量新增, 修改增益種類及切換啟用狀態可一次處理最多 1024 筆. 前 9 格保留刪除保護, 非寵物或混合批次仍最多 128 筆.
- 後端驗證效果 ID, 數值範圍, 持續時間及支援的存檔格式. 超量或無效批次整批拒絕, 不留下部分修改.
- 保留中英介面, 既有物品 ID 與屬性修改, 修改比對, 群組還原, 自動備份及匯出功能. 寵物詞條上限調整統一納入 v3.0.5.

### 使用方式

下載 CoreKeeperEditor-v3.0.5-windows-x64.zip, 全部解壓縮後執行 CoreKeeperEditor/CoreKeeperEditor.exe. 隨附執行環境, 不需另外安裝 Java 或遊戲模組. 保留 app/ 與 runtime/ 資料夾.

載入角色後開啟進階實驗, 即可使用新增狀態效果及寵物額外詞條等功能. 更新工具時保留自己的 app/data/ 與 app/exports/.

### 注意事項與驗證

- 固定狀態效果新增支援角色格式 12/18. 新增選單排除無效果項目 ID 0 與列舉邊界 382.
- 1024 是編輯器上限. 已完成 82 項相關檢查, 包含全量寵物編輯, 超量拒絕, 匯出重載及固定效果選擇器. 遊戲內載入, 回存及實際增益仍需確認, 重複效果是否疊加依遊戲規則.
- 遊戲介面只顯示前 9 個寵物天賦格. 狀態觸發, 唯一效果與天賦重設仍受遊戲規則限制.
- 修改前請關閉遊戲或伺服器, 並暫停 Steam Cloud 同步. 發行附件不含玩家存檔或私人設定.

### 附件

- CoreKeeperEditor-v3.0.5-windows-x64.zip: Windows x64 可攜版, 含執行環境.
- CoreKeeperEditor-v3.0.5-source.zip: 原始碼, 文件及建置腳本, 不含測試用檔案或私人資料.
- SHA256SUMS.txt: 兩份 ZIP 的 SHA-256 檢查碼.

## English

### Changes

- Replace source-sampled condition addition with a fixed selector for IDs 1..381, independent of conditions on any character. Search by ID or Chinese/English name.
- Set raw integer values, seconds/Infinity durations and 1..64 copies per addition. Preview attributes, value scaling and effect rules. New condition timers start at 0.
- Raise the per-pet talent limit to 1024. Pet-only addition, effect-type editing and activation batches support up to 1024 operations. Protect the original first 9 slots from removal; other or mixed batches remain capped at 128.
- Validate condition IDs, numeric ranges, durations and supported save formats on the server. Reject invalid or oversized batches atomically without partial changes.
- Retain the bilingual UI, existing item ID/property editing, change review, grouped restoration, automatic backups and export. Pet-limit iterations are consolidated under v3.0.5.

### Usage

Extract the entire CoreKeeperEditor-v3.0.5-windows-x64.zip and run CoreKeeperEditor/CoreKeeperEditor.exe. The runtime is included; no separate Java installation or game mod is needed. Keep app/ and runtime/.

Load a character and enable Advanced editing to add conditions or extra pet talents. Retain your app/data/ and app/exports/ when updating the tool.

### Notes and verification

- Fixed condition addition supports character formats 12/18. The addition selector excludes None (ID 0) and sentinel 382.
- 1024 is an editor limit. All 82 related checks passed, covering full pet batches, overshoot rejection, export/reopen and the fixed condition selector. In-game loading, saving and final effects still require verification; game rules determine stacking.
- The game UI displays only the first 9 pet talent slots. Game rules still determine condition activation, unique effects and talent resets.
- Close the game/server and pause Steam Cloud synchronization before editing. Distribution assets contain no player saves or private settings.

### Assets

- CoreKeeperEditor-v3.0.5-windows-x64.zip: Windows x64 portable application with its runtime.
- CoreKeeperEditor-v3.0.5-source.zip: source code, documentation and build scripts, without test files or private data.
- SHA256SUMS.txt: SHA-256 checksums for both ZIP archives.
