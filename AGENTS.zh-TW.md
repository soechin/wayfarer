# Wayfarer 開發指引

> 正式版本是 [AGENTS.md](AGENTS.md)。兩者不一致時以英文版為準。

Wayfarer 讓 AI（Claude Code）透過 MCP 以一般玩家身分玩 Minecraft Java。專案**一小段一小段**成長：每一段都是一個從頭到尾能用、驗證過的功能，完成後才開始下一段。

## 環境

- Java 25，設定在 `build.gradle`。
- Minecraft、Fabric、Loom 和測試工具的版本只寫在 `gradle.properties`，Gradle 的版本只寫在 `gradle/wrapper/gradle-wrapper.properties`，其他地方不重複。
- 26.x 的 Minecraft 不混淆：沒有 mappings，相依套件用 `implementation`，不用 `modImplementation`。

## 新增功能

1. **一次一個能用的功能**：選一個 AI 用得到的功能，只加它需要的東西和它的測試。不加「以後可能會用到」的東西。
2. **知識放簡單的表，流程拆成小塊**：遊戲知識（怪物、作物、掉落、工作站）放在單純的資料表。行為流程（導航、戰鬥、任務）由小類別組成，不寫成一個大類別。
3. **註明出處**：程式是從現有程式改來的，commit 訊息寫出來源。

### 下一步做什麼

一般玩家會做的事，AI 都要能做，包括蓋東西。目前能做什麼，列在 [docs/tools/README.zh-TW.md](docs/tools/README.zh-TW.md)。

依這個順序挑下一個功能：

1. AI 用這些工具玩的時候，會讓它卡住的事。
2. 一般玩家常做、AI 卻做不到的事。

**會改變世界的工具，要有自己的安全規則才能上線**，而且玩家隨時能暫停它。規則跟著對應的工具一起做：走路時遠離危險、破壞方塊時哪些可以破壞，放置、互動、攻擊也一樣。

## 架構

- `wayfarer.core`：純邏輯、知識表、結果與錯誤碼。**不引用 `net.minecraft`**，用 JUnit 驗證：每條規則、每個拒絕或停止的原因都有測試。任何類別的行覆蓋率或任何套件的分支覆蓋率低於 90%，建置就失敗。`build.gradle` 最後一條規則列出的套件和類別，兩者都要 100%，例如管「怎麼改變世界」和「玩家帶著什麼」的規則；新增這類規則的套件時也要加進去。
- `mcp`（伺服器）和 `notes`（存筆記的檔案）只引用 `core`。
- `wayfarer.client` 底下的套件：讀世界、動作、行為、工具，可以用 Minecraft。
- 只往下引用：`tools` → 行為（`attacking`、`escaping`、`going`、`mining`、`portal`）→ `road` → 動作（例如 `breaking`）和 `nav` → `control` → `world` → `core`。同層套件不互相引用，共用的東西往下放一層。
- `control` 一次只執行一個動作，並放各個動作共用的按鍵、點擊和畫面處理。
- `mixin` 不在這些層裡：它把其他套件接到 Minecraft 內部，也讓它們用到 Minecraft 不公開的東西。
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
- 有遊戲內行為的功能，單元測試檢查不到的部分要附遊戲情境。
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
- 有兩個例外，不一致時都以英文版為準：
  - 繁體中文版 `*.zh-TW.md`：`README.md`、本檔和 `docs/` 的每一頁都有一份。改了其中一種語言，另一種就要一起更新。
  - `src/main/resources/assets/wayfarer/lang/` 裡 `en_us.json` 以外的語言檔。玩家看到的文字都來自這些檔案，AI 收到的永遠是英文。
