# Core Keeper Save Editor v3.0.1

## 中文

Windows x64 可攜版, 已附執行環境, 不需安裝 Java 或遊戲模組. 請下載 CoreKeeperEditor-v3.0.1-windows-x64.zip, 全部解壓縮後執行 CoreKeeperEditor/CoreKeeperEditor.exe, 並保留 app/ 與 runtime/.

### 主要功能

- 中英介面與可辨識的技能, 天賦, 靈魂及狀態名稱.
- 既有物品屬性, 技能經驗, 天賦, 靈魂, 狀態效果與寵物詞條編輯.
- 寵物複數新增與批量切換, 天賦/靈魂/狀態效果原子批量操作.
- 草稿比對, 群組還原, 匯出, 自動備份與來源衝突檢查.

### 3.0.1 修正與限制

- 最大生命改為唯讀的上次保存值. 遊戲會重新計算實際上限, 不再提供無法可靠保留的直接編輯入口.
- 背包/寵物內容變更會同步更新載入記號, 避免匹配世界舊背包.
- 超額天賦, 額外寵物詞條及世界資訊仍受遊戲規則限制. 不新增背包物品或重建地形.
- 記錄的開發驗證共 366 項, 另完成雙語草稿介面與原生啟動檢查. 這不代表每個遊戲效果或 Steam Cloud 都已完成實測.

開始前請關閉遊戲/伺服器並暫停 Steam Cloud. 更新或搬移工具時保留自己的 app/data/ 與 app/exports/. 程式的乾淨發行附件不含玩家存檔或私人設定.

## English

Windows x64 portable build with its runtime included. No separate Java installation or game mod is needed. Download CoreKeeperEditor-v3.0.1-windows-x64.zip, extract all files and run CoreKeeperEditor/CoreKeeperEditor.exe. Keep app/ and runtime/ beside it.

### Features

- Bilingual UI and readable skill, talent, soul and condition names.
- Existing item properties, skill XP, talents, souls, conditions and pet talents.
- Multiple pet additions, bulk activation and atomic talent/soul/condition batches.
- Draft comparisons, group reversion, exports, automatic backups and source conflict checks.

### v3.0.1 fixes and limits

- Maximum health is a read-only last-saved calculation. The game recalculates the cap, so direct snapshot editing is unavailable.
- Inventory/pet edits synchronize the reload marker to avoid matching stale world inventory.
- Overspent trees, extra pet effects and world information remain subject to game rules. Inventory item creation and terrain regeneration are unavailable.
- The recorded development validation contains 366 checks, plus bilingual draft UI and native-startup checks. This does not establish every gameplay effect or Steam Cloud workflow.

Close the game/server and pause Steam Cloud before editing. Retain your app/data/ and app/exports/ when updating or moving the tool. The clean release assets contain no player saves or personal preferences.

## Assets

- CoreKeeperEditor-v3.0.1-windows-x64.zip: complete Windows portable application.
- CoreKeeperEditor-v3.0.1-source.zip: source code, tests, documentation and build scripts; no runtime.
- SHA256SUMS.txt: SHA-256 checksums for both archives.
