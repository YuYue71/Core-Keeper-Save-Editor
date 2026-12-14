# 本機開發與 GitHub 發布 / Local development and publishing

## 目錄分工

- 根目錄保留可維護的原始碼, 測試, 腳本及內部 PROJECT_CONTEXT.md.
- Repo/ 是可放到 GitHub repository 根目錄的乾淨原始碼副本. 上傳其內容, 不要再包一層 Repo/. 不包含內部交接文件或歷史研究資料.
- Releases/v3.0.1/ 保存 CoreKeeperEditor/ 可攜程式, Windows/source ZIP, SHA256SUMS.txt 與發布文案.
- data/, exports/ 及 private-data/ 為私人資料, 不提交 GitHub. 發布使用指定 ZIP, 不要壓縮已使用過的程式資料夾.

## 更新流程

1. 在根目錄修改原始碼並執行必要檢查.
2. 同步介面版本, README, CHANGELOG 與封裝版本.
3. 執行 package-release.ps1 建立 Windows 原生可攜版. 同版本既有附件不會被自動覆寫; 已發布附件應保留原雜湊.
4. 封裝腳本會自動呼叫 prepare-github.ps1, 更新受控 Repo 副本並建立 source ZIP, 發布文案與 SHA256SUMS. 不需再次執行; 原始碼包不含 runtime.
5. 檢查來源/附件的私人資料排除, 名稱, 版本, 相對連結與檢查碼, 再提交並推送 main; GitHub Release 附件另行發布.

## 首次 GitHub 發布

公開儲存庫: [YuYue71/Core-Keeper-Save-Editor](https://github.com/YuYue71/Core-Keeper-Save-Editor). 原始碼使用 main 分支, 本機 Repo/ 是 Git checkout. 發行附件目前仍在本機, 尚未發布 GitHub Release.

- Repository: YuYue71/Core-Keeper-Save-Editor.
- Repository 描述及 topics 可複製 docs/GITHUB_ABOUT.md.
- 將 Repo/ 的內容上傳至 repository 根目錄. 不上傳整個工作專案, Releases/, 個人存檔或內部歷史.
- 建立 tag v3.0.1, Release title 使用 Core Keeper Save Editor v3.0.1.
- Release body 使用 Releases/v3.0.1/RELEASE_NOTES.md.
- 上傳附件: CoreKeeperEditor-v3.0.1-windows-x64.zip, CoreKeeperEditor-v3.0.1-source.zip, SHA256SUMS.txt.
- Discord 文案位於 Releases/v3.0.1/DISCORD_POST.txt. 發布 Release 時再將實際 repository, 版本下載與 Releases 連結附於文末; 下載與 tag URL 用角括號包住.

發布素材, 原始碼 ZIP 與可攜版不應包含實際玩家資料. 保留回歸測試原始碼, 清除的是可重建產物與過期執行版本.

## English

The root is the development workspace. Repo/ is a clean publication copy; upload its contents as the repository root. Releases/vVERSION/ holds portable/source archives, checksums and release copy. Internal context, private data, exports, build output and historical research are excluded from Repo and source archives.

Build with build.cmd; package with package-release.ps1; prepare the source copy and release materials with prepare-github.ps1. Update all version references together. Existing same-version assets are not overwritten automatically.

Repository: [YuYue71/Core-Keeper-Save-Editor](https://github.com/YuYue71/Core-Keeper-Save-Editor). Source uses main; the local Repo/ directory is a Git checkout. Release assets remain local and no GitHub Release has been published. For a later release, create tag v3.0.1 and use the prepared body and three named assets. Add download links only after publishing the assets.
