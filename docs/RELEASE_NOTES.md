# Core Keeper Save Editor v3.0.7

## 中文

### 更新內容

- 寵物額外詞條改為依增益種類分組, 每種增益固定一列, 可直接調整額外總筆數與啟用筆數, 未啟用筆數自動計算. 前 9 格仍維持個別控制.
- 寵物詞條上限提高至 4096 筆, 包含原有 9 格, 最多可有 4087 筆額外詞條. 可逐組更新, 或使用"更新全部筆數草稿"一次重新分配不同種類.
- 優化大量寫入: 純寵物批次共用解碼器與快取, 最後一次序列化. 分組變更先驗證整體容量再執行, 減量優先刪除未啟用項目, 保留其餘順序與附帶資料.
- 個別明細預設收合, 展開後每頁 50 筆, 仍能精確修改與啟用/停用單筆詞條. 更新後保留搜尋與明細頁數, 其他分組尚未更新的筆數輸入也會保留.
- 精簡寵物下方操作列, 僅保留"清空額外詞條". 清空需確認且保護前 9 格. 新增與刪減改由分組筆數處理, 其他區塊的批次與範圍操作維持原樣.
- 保留未知詞條與未知欄位, 無效或過期請求不留下部分修改. 分組計數與變更仍可透過修改清單檢查及還原.

### 使用方式

下載 CoreKeeperEditor-v3.0.7-windows-x64.zip, 完整解壓縮後執行 CoreKeeperEditor/CoreKeeperEditor.exe. 請保留 app/ 與 runtime/. 已附執行環境, 不需另裝 Java 或遊戲模組.

載入角色並啟用進階實驗後, 在寵物區調整分組筆數, 按"更新草稿"或"更新全部筆數草稿", 再檢查修改清單並匯出或套用. 升級時保留自己的 app/data/ 與 app/exports/.

### 驗證與限制

合成存檔測試中, 一次新增 4087 筆約需 0.27 秒, 同容量重分配約需 0.39 秒. 實際速度依存檔內容與電腦而定. 正式版通過 348 項自動檢查, 已驗證容量拒絕, 原 9 格與其他寵物資料保留, 匯出重載及還原. 4096 是編輯器上限, 遊戲仍決定效果疊加與回存結果. 非寵物或混合批次上限維持 128 筆.

## English

### Changes

- Group extra pet talents by bonus type, with one row per type. Set extra and active counts directly; inactive counts are calculated automatically. The original first 9 slots remain individually editable.
- Raise the pet talent limit to 4096, including the first 9 slots, for up to 4087 extras. Update one type or use Update all count drafts to redistribute several types together.
- Optimize large writes with shared decoding/caching and final serialization for pet-only batches. Validate final grouped capacity before applying changes, remove inactive extras first and retain surviving order and opaque data.
- Keep individual details collapsed until opened, with 50 entries per page and per-entry editing/activation. Preserve search queries, detail pages and pending count inputs for other groups after updates.
- Simplify the pet footer to Clear extra talents only, with confirmation and first-9 protection. Add or reduce entries through grouped counts. Other sections retain their existing batch and range operations.
- Preserve unknown talents and fields. Invalid or stale requests are atomic. Review and revert grouped changes through Changes.

### Usage

Extract the entire CoreKeeperEditor-v3.0.7-windows-x64.zip and run CoreKeeperEditor/CoreKeeperEditor.exe. Keep app/ and runtime/. The runtime is included; no separate Java installation or game mod is needed.

Load a character, enable Advanced editing and adjust grouped pet counts. Choose Update draft or Update all count drafts, review Changes, then export or apply. Retain your app/data/ and app/exports/ when upgrading.

### Verification and limits

Synthetic-save tests added 4087 entries in about 0.27 seconds and redistributed that capacity in about 0.39 seconds. Actual latency depends on save contents and hardware. The release passed 348 automated checks covering capacity rejection, first-9/other-pet preservation, export/reopen and undo. 4096 is an editor limit; game rules determine stacking and save persistence. Non-pet or mixed batches remain capped at 128.

## Assets

- CoreKeeperEditor-v3.0.7-windows-x64.zip
- CoreKeeperEditor-v3.0.7-source.zip
- SHA256SUMS.txt
