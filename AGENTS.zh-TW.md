# Wayfarer 開發指引

> 正式版本是 [AGENTS.md](AGENTS.md)。兩者不一致時以英文版為準。

Wayfarer 讓 AI（Claude Code 或 Codex）透過 MCP 以一般玩家身分玩 Minecraft Java。專案**一小段一小段**成長：每一段都是一個從頭到尾能用、驗證過的功能，完成後才開始下一段。

## 環境

- Minecraft 26.4.1、Fabric Loader 0.20.1、Fabric API 0.170.0+26.4.1、Loom 1.20.2、Gradle 9.9.4、Java 25
- 版本號只寫在 `gradle.properties`，其他地方不重複。
- 26.x 的 Minecraft 不混淆：沒有 mappings，相依套件用 `implementation`，不用 `modImplementation`。

## 新增功能

1. **一次一個能用的功能**：選一個 AI 用得到的功能，只加它需要的東西和它的測試。不加「以後可能會用到」的東西。
2. **知識放簡單的表，流程拆成小塊**：遊戲知識（怪物、作物、掉落、工作站）放在單純的資料表。行為流程（導航、戰鬥、任務）由小類別組成，不寫成一個大類別。
3. **註明出處**：程式是從現有程式改來的，commit 訊息寫出來源。

### 路線圖

1. MCP 伺服器與 `ping`/`get_status` 工具，確認 AI 端連得上。
2. 觀察摘要。
3. 暫停與接手（玩家隨時能停下 AI）、HUD 狀態。
4. 簡單動作：走到某處、破壞一格。
5. 安全規則跟著對應的工具一起做：走路時遠離危險、破壞方塊時哪些可以破壞，放置、互動、攻擊也一樣。**會改變世界的工具，要有第 3 步和它自己的規則才能上線。**
6. 複雜玩法（戰鬥、龍、開路、畜牧）最後才做，而且要真的需要。

已完成：第 1 到 4 步，以及第 5 步中走路、破壞和放置方塊的規則，還有合成、熔煉、釀造、使用儲物箱、附魔、使用鐵砧、砂輪、鍛造台和切石機、和村民交易、穿脫裝備、丟東西、使用桶子、瓶子、打火石、骨粉、終界之眼、堆肥桶和能改變方塊的工具，種植，開關門、控制桿和按鈕，剪羊毛、擠奶和餵動物，釣魚，和豬布林以物易物，攻擊，穿過傳送門，吃喝、睡覺、重生，寫下重新啟動後還在的筆記，以及讀寫告示牌和書；第 6 步的戰鬥會用盾牌、會去獵動物，被怪物攻擊時也會自己還手（`attack`），開路則會走、會挖，也會放方塊（`make_path`）。下一步：看真正的 AI 用這些工具玩的時候缺什麼，再決定。

## 架構

- `wayfarer.core`：純邏輯、知識表、結果與錯誤碼。**不引用 `net.minecraft`**，用 JUnit 驗證：每條規則、每個拒絕或停止的原因都有測試。任何類別的行覆蓋率或任何套件的分支覆蓋率低於 90%，建置就失敗；`core.breaking`、`core.placing`、`core.crafting`、`core.smelting`、`core.brewing`、`core.storing`、`core.enchanting`、`core.repairing`、`core.cutting`、`core.trading`、`core.equipping`、`core.dropping`、`core.items`、`core.using`、`core.attacking`、`core.eating`、`core.sleeping`、`core.switching`、`core.fishing`、`core.road`、`core.going`、`core.notes`、`core.writing`、`core.control.Answer`、`core.control.ClickProgress`、`core.control.InventoryProgress` 和 `core.control.StationProgress` 兩者都要 100%。
- 其他 `wayfarer` 套件：讀世界、動作、任務、工具，可以用 Minecraft。
- 只往下引用：工具 → 行為 → 動作/導航 → 讀世界 → `core`。同層套件不互相引用，共用的東西往下放一層。
- 客戶端專用程式放 `src/client`，共用程式放 `src/main`。
- 每一種判斷只有一個出處：要用就呼叫它，不複製一份自己改。

## 程式碼限制

- 一個檔案最好只做一件事。超過 1000 行左右時，可以考慮拆開。
- 不留死碼、註解掉的程式碼、沒用到的參數。`./gradlew build` 遇到任何編譯警告、沒用到的 import（`./gradlew spotlessApply` 會自動刪掉），沒用到的區域變數、私有成員、參數，或沒關閉的 `AutoCloseable` 區域變數（PMD，`config/pmd/rules.xml`）就會失敗。語法上必須有、但程式沒用到的名稱寫成 `_`。
- 執行緒：MCP 的 HTTP 執行緒不直接讀寫遊戲狀態，一律轉到 client thread。
- 規則數值（距離、時間、上限）一律是具名常數，註解寫出來源：原版、推導、實測或設計取捨。
  - 原版：用 `javap` 從 `.gradle/loom-cache` 裡的 Minecraft jar 讀出來，不憑記憶，並寫出類別和欄位。能使用 Minecraft 的程式直接引用原版欄位，不要另抄數字。
  - 推導：寫出算式。實測：寫出量了什麼、怎麼量、結果。設計取捨：寫出代價。
  - 沒量過的估計要寫明沒量過。
  - 測試場地的擺設（座標、尺寸）不算規則數值：只在數值有特別理由時才寫註解，並寫出理由。

## 測試與驗收

以下都成立，一段功能才算完成：

- `./gradlew build` 通過（含 JUnit）。
- `core` 新增或修改的邏輯有單元測試，而且通過。
- 有遊戲內行為的功能，附一到兩個遊戲情境。
- 不收會偶發失敗的情境：拆成穩定的小情境，或拿掉。不建立待審清單、偶發失敗表之類的制度。
- 不為了讓測試通過而改斷言；斷言改了要在 commit 訊息說明理由。

## Commit

- 用英文，遵守 Conventional Commits（`feat`、`fix`、`refactor`、`test`、`docs`、`chore`）。
- 一個 commit 只做一件事。

## 文件

- 本檔是唯一的開發規範，保持精簡。新增規則前，先想能不能用測試或建置檢查守住。
- 不另開計畫、已知問題、驗收紀錄等文件；待辦用 issue 或在對話中處理。
- `docs/tools/` 每個工具一頁（用途、回傳範例、錯誤、測試檢查了什麼），共用規則寫在 README；改了工具就要更新它那一頁。
- `docs/unit-tests.md` 用一行寫出每個單元測試檢查什麼；改了單元測試就要更新它那一行。
- 進版控的內容一律用英文：程式碼、註解、commit 訊息與文件。
- 唯一的例外是繁體中文版 `*.zh-TW.md`：`README.md`、本檔和 `docs/` 的每一頁都有一份。改了其中一種語言，另一種就要一起更新；兩者不一致時以英文版為準。
