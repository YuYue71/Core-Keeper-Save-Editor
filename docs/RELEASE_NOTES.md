# Core Keeper Save Editor v3.0.8

## 中文

### 更新內容

- 修正關閉瀏覽器分頁後, 編輯器背景服務仍持續執行並在重複啟動後累積程序的問題.
- 同一安裝目錄重複啟動會重用既有服務並開啟介面, 不再啟動另一份常駐服務.
- 關閉最後一個編輯器分頁後約 10 秒自動退出. 重新整理有緩衝時間, 多分頁及背景分頁可持續使用.
- 瀏覽器異常結束且未送出關閉通知時, 最後一次介面回應約 5 分鐘後自動清理. 系統從暫停狀態恢復時, 會給既有分頁重新連線的時間.
- 保留未套用草稿的關閉提醒. 自動退出會等待進行中的請求結束, 手動結束會完整關閉服務及執行環境.

### 使用與升級

下載 CoreKeeperEditor-v3.0.8-windows-x64.zip, 完整解壓縮後執行 CoreKeeperEditor/CoreKeeperEditor.exe. 保留 app/ 與 runtime/. 升級時保留自己的 app/data/ 與 app/exports/, 先結束舊版服務再啟動新版. 舊版本不會因更新檔下載而自動退出.

關閉前請匯出或套用需要保留的草稿. 同一安裝目錄的分頁共用同一份服務與草稿; 任一分頁按下"結束編輯器"會停止整份服務.

## English

### Changes

- Fix background editor services remaining alive after browser tabs close and accumulating after repeated launches.
- Reuse the running service when launching the same installation again, opening its interface without another persistent service.
- Exit about 10 seconds after the last editor tab closes. Allow time for refreshes and retain support for multiple and background tabs.
- Clean up about 5 minutes after the last heartbeat when the browser disappears without notifying the service. Give existing tabs time to reconnect after system resume.
- Preserve the unsaved-draft close warning, wait for in-flight requests before automatic shutdown and fully terminate the service/runtime on explicit Exit.

### Usage and upgrading

Extract the entire CoreKeeperEditor-v3.0.8-windows-x64.zip and run CoreKeeperEditor/CoreKeeperEditor.exe. Keep app/ and runtime/. Retain your app/data/ and app/exports/ when upgrading, and stop old services before starting this version. Downloading an update does not stop older versions.

Export or apply drafts before closing. Tabs in the same installation share one service and draft; Exit in any tab stops that service.

## Assets

- CoreKeeperEditor-v3.0.8-windows-x64.zip
- CoreKeeperEditor-v3.0.8-source.zip
- SHA256SUMS.txt
