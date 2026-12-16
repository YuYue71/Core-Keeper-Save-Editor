# Core Keeper Save Editor v3.0.6

## 中文

### 更新內容

- 技能經驗, 天賦樹配點, 靈魂, 狀態效果, 寵物詞條種類/啟用切換與紀錄勾選新增範圍選擇器. 可只選此範圍, 加入或取消範圍, 全選與全不選.
- 範圍依畫面顯示的 ID 或序號, 包含起訖值, 只選取清單中已有項目. 保留逐項勾選, 顯示目前選取筆數.
- 技能經驗批次可只修改指定既有技能. 後端會先驗證完整 ID 清單, 無效或重複 ID 不會留下部分修改.
- 寵物詞條迭代整合至本版, 上限 1024 筆. 新增批量刪除及清空額外詞條, 保留前 9 格. 支援勾選與格號範圍刪除, 操作前確認筆數.
- 批量勾選依草稿版本隔離, 寵物操作另依物品格與詞條群組區分, 避免沿用其他寵物或刪改前的選取.

- 優化批量視窗排版, 將範圍控制, 操作設定與目標清單分區. 勾選框統一置前, 長名稱換行, 長清單獨立捲動, 窄視窗自動單欄並保留操作按鈕.

### 使用與限制

下載 CoreKeeperEditor-v3.0.6-windows-x64.zip, 完整解壓縮後執行 CoreKeeperEditor/CoreKeeperEditor.exe. Windows x64 可攜版已附執行環境, 不需另裝 Java 或遊戲模組. 更新工具時保留自己的 app/data/ 與 app/exports/.

寵物上限維持 1024, 其他/混合批次上限維持 128. 狀態效果沿用畫面顯示的 #0 起序號, 寵物詞條沿用 #1 起格號. 遊戲仍決定增益疊加, 天賦重設與回存結果. 已完成 308 項相關自動檢查, 使用隔離合成存檔, 本輪未修改真實遊戲存檔.

## English

### Changes

- Add range selection to skill XP, talent-tree allocation, souls, conditions, pet talent type/activation and record lists. Replace, add or remove a range, select all or deselect all.
- Use displayed IDs/indices with inclusive endpoints and select only existing options. Retain individual checkboxes and display the selection count.
- Skill-XP batches can target selected existing skills. Validate the complete ID list before changing values; invalid or duplicate IDs leave no partial changes.
- Consolidate pet talent iterations in this release with a 1024-entry limit. Add selected/range deletion and clearing of extra pet talents, retaining the first 9 slots and confirming the removal count.
- Isolate bulk selection drafts by revision and pet slot/talent group to prevent stale or cross-pet selections.

- Improve batch dialogs with separate range controls, settings and target lists. Align checkboxes before labels, wrap long names, scroll long lists independently and use a single column on narrow windows while keeping action buttons accessible.

### Usage and limits

Extract the entire CoreKeeperEditor-v3.0.6-windows-x64.zip and run CoreKeeperEditor/CoreKeeperEditor.exe. This Windows x64 portable build includes its runtime; no separate Java installation or game mod is needed. Retain your app/data/ and app/exports/ when updating.

The pet limit remains 1024; other/mixed batches remain capped at 128. Conditions use displayed indices starting at #0, while pet talents use slots starting at #1. Game rules determine stacking, talent resets and save persistence. All 308 related automated checks passed using isolated synthetic saves; no real game saves were written in this iteration.

## Assets

- CoreKeeperEditor-v3.0.6-windows-x64.zip
- CoreKeeperEditor-v3.0.6-source.zip
- SHA256SUMS.txt
