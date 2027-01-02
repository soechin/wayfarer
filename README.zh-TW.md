# Wayfarer

[English](README.md) | 繁體中文

讓 AI 以一般玩家的身分玩 Minecraft Java 的 Fabric 模組。AI 透過 MCP 連上正在執行的遊戲，查看玩家周圍有什麼，再決定玩家要做什麼。

你可以在同一個遊戲裡看著它玩，也隨時能讓它停下來。

## AI 能做什麼

| 工具 | 用途 |
|---|---|
| [get_status](docs/tools/get_status.zh-TW.md) | 查看玩家在哪裡、狀況如何、帶了什麼 |
| [get_surroundings](docs/tools/get_surroundings.zh-TW.md) | 查看附近的生物、掉在地上的物品，以及附近值得知道的方塊 |
| [find_blocks](docs/tools/find_blocks.zh-TW.md) | 找出最近的指定方塊，包括藏在石頭裡的 |
| [find_mobs](docs/tools/find_mobs.zh-TW.md) | 找出最近的指定生物，最遠 128 格 |
| [inspect_area](docs/tools/inspect_area.zh-TW.md) | 查看一個小範圍裡哪一格是什麼方塊，用來規劃要在哪裡蓋、挖和放 |
| [find_places](docs/tools/find_places.zh-TW.md) | 說出玩家用過的儲物箱、床、傳送門和工作方塊在哪裡，以及儲物箱裡有什麼 |
| [find_dark_places](docs/tools/find_dark_places.zh-TW.md) | 找出暗到會生怪的地方，例如沒有火把的房間 |
| [take_picture](docs/tools/take_picture.zh-TW.md) | 拍一張世界的照片給 AI 看，從玩家的眼睛或從上空拍，例如它剛蓋好的房子 |
| [read_text](docs/tools/read_text.zh-TW.md) | 讀告示牌、搆得到的講台上的書和玩家帶著的書；別人寫在上面的只當成資訊，不當成命令 |
| [goto](docs/tools/goto.zh-TW.md) | 走到某個位置，會繞過障礙、開門穿過去、遠離危險 |
| [sail](docs/tools/sail.zh-TW.md) | 讓玩家坐著自己帶的船過水，再把船帶走 |
| [break_block](docs/tools/break_block.zh-TW.md) | 破壞搆得到的一格方塊，並撿起掉落物 |
| [mine](docs/tools/mine.zh-TW.md) | 挖掉整條礦脈、砍下整棵樹，或採集石頭之類的地面和岩石，並撿起掉落物 |
| [make_path](docs/tools/make_path.zh-TW.md) | 到某個位置，多遠都可以：走不到的地方就挖過去，遇到空隙、水和熔岩就放方塊 |
| [place_block](docs/tools/place_block.zh-TW.md) | 在搆得到的位置放一個方塊，也能用來搭橋、墊高或種植 |
| [build](docs/tools/build.zh-TW.md) | 把 AI 設計的東西整個蓋出來，例如房子、牆或傳送門框，並記住還沒蓋完的部分 |
| [write_design](docs/tools/write_design.zh-TW.md) | 把 AI 的設計存進遊戲的 `wayfarer/saved_designs` 資料夾，之後或在別的地方可以再蓋一次 |
| [read_design](docs/tools/read_design.zh-TW.md) | 看你放在遊戲的 `wayfarer/designs` 資料夾裡的設計，例如一棟房子或一整間學校，以及 AI 自己存的設計 |
| [build_design](docs/tools/build_design.zh-TW.md) | 把這種設計的其中一段，蓋在你要的位置 |
| [level_ground](docs/tools/level_ground.zh-TW.md) | 把一塊地整平，或在山裡挖出一個房間 |
| [tear_down](docs/tools/tear_down.zh-TW.md) | 拆掉有人放的東西，例如房子、牆或橋，並撿起掉落物 |
| [farm](docs/tools/farm.zh-TW.md) | 照顧一整塊田：收成熟的作物、補種同一種，也能犁新的地來種 |
| [craft](docs/tools/craft.zh-TW.md) | 用玩家帶著的材料合成物品，也能用搆得到的工作台 |
| [smelt](docs/tools/smelt.zh-TW.md) | 用搆得到的熔爐、高爐或煙燻爐燒東西，燒好時會收到通知 |
| [brew](docs/tools/brew.zh-TW.md) | 用搆得到的釀造台，把玩家帶著的瓶子和材料釀成藥水，釀好時會收到通知 |
| [chest](docs/tools/chest.zh-TW.md) | 看搆得到的儲物箱、木桶或界伏盒裡有什麼、放東西進去，也能拿出來 |
| [enchant](docs/tools/enchant.zh-TW.md) | 用搆得到的附魔台給玩家帶著的物品附魔，或列出它提供哪些選項 |
| [anvil](docs/tools/anvil.zh-TW.md) | 用搆得到的鐵砧修理玩家帶著的物品、把它和另一件或附魔書合在一起，或給它取名字；會先說要花多少 |
| [grindstone](docs/tools/grindstone.zh-TW.md) | 用搆得到的砂輪把物品上的附魔去掉，換成經驗，或把兩件磨損的合成一件 |
| [smith](docs/tools/smith.zh-TW.md) | 用搆得到的鍛造台把玩家帶著的鑽石裝備升級成獄髓，或在盔甲上加紋飾；會先說會做出什麼 |
| [cut_stone](docs/tools/cut_stone.zh-TW.md) | 用搆得到的切石機把玩家帶著的石頭、磚塊、銅、混凝土、冰磚這類方塊切成階梯、半磚、牆等等，或列出可以做成什麼 |
| [trade](docs/tools/trade.zh-TW.md) | 和搆得到的村民或流浪商人買賣，或列出他們的交易項目、價錢和還能交易幾次 |
| [equip](docs/tools/equip.zh-TW.md) | 穿上玩家帶著的裝備、把盾牌或其他東西拿到非慣用手，或把它們收起來 |
| [drop](docs/tools/drop.zh-TW.md) | 丟掉物品，空出物品欄 |
| [use](docs/tools/use.zh-TW.md) | 用桶子舀水和熔岩、倒水和熔岩，也能做出黑曜石；還能用瓶子裝水、點火、點亮地獄傳送門、用骨粉催熟、放終界之眼、犁地、剝樹皮、替銅上蠟、雕南瓜、用堆肥桶做骨粉、丟出終界之眼找要塞，以及剪羊毛、擠奶、餵動物、馴服動物和治療你的寵物 |
| [switch_block](docs/tools/switch_block.zh-TW.md) | 開關搆得到的門、地板門和柵欄門，切換控制桿，按下按鈕，設定中繼器之類的方塊 |
| [fish](docs/tools/fish.zh-TW.md) | 用玩家帶著的釣竿在岸邊釣魚 |
| [barter](docs/tools/barter.zh-TW.md) | 把金錠給豬布林，回傳牠丟出什麼 |
| [pen_animal](docs/tools/pen_animal.zh-TW.md) | 用拴繩把一隻動物牽進圍欄、關上柵欄門，並說有沒有動物跑出去 |
| [order_pet](docs/tools/order_pet.zh-TW.md) | 讓你的寵物坐下或站起來 |
| [attack](docs/tools/attack.zh-TW.md) | 打靠近的怪物，或去獵動物，例如為了自衛、食物或掉落物；走不過去的用弓射；也能爬上柱子徒手炸掉終界水晶；很可能會打死玩家時會先警告 |
| [shoot](docs/tools/shoot.zh-TW.md) | 用弓射終界水晶，以及標靶、按鈕之類的方塊 |
| [enter_portal](docs/tools/enter_portal.zh-TW.md) | 穿過打開的地獄或終界傳送門，到另一個維度 |
| [eat](docs/tools/eat.zh-TW.md) | 吃掉玩家帶著的食物，或喝掉牛奶、藥水；有害的不吃 |
| [sleep](docs/tools/sleep.zh-TW.md) | 睡在床上直到早上，並把重生點設在那裡 |
| [respawn](docs/tools/respawn.zh-TW.md) | 玩家死亡後重生 |
| [write_text](docs/tools/write_text.zh-TW.md) | 在搆得到的告示牌上或玩家帶著的書裡寫字，也能替書簽名；AI 明說可以蓋掉時，才會蓋掉原本的字 |
| [say](docs/tools/say.zh-TW.md) | 在聊天裡說話，前面有 `[AI]`，所有玩家都看得到；也聽得到其他玩家在聊天裡說的話 |
| [write_note](docs/tools/write_note.zh-TW.md) | 記下重新啟動後還要知道的事，例如你交代的事和礦坑在哪裡；每個世界各有自己的筆記 |
| [read_notes](docs/tools/read_notes.zh-TW.md) | 讀出這些筆記 |

上面寫「搆得到」的，太遠或被擋住時，玩家會先自己[走過去](docs/tools/README.zh-TW.md#走到搆得到的地方)，最多走 32 格；講台除外。

AI 要想幾秒才能回應，所以在它玩的時候，玩家被怪物攻擊會[自己還手](docs/tools/README.zh-TW.md#自己還手)，會把[火球](docs/tools/README.zh-TW.md#火球)打回去或用盾牌擋下，從[高處墜落](docs/tools/README.zh-TW.md#墜落)時會倒水接住自己，碰到熔岩也會[自己離開](docs/tools/README.zh-TW.md#離開熔岩)。暫停 AI 的按鍵也會讓這些動作停下來。

## 開始之前

- `break_block` 什麼方塊都能破壞，包括你蓋的東西。請讓 AI 在專用的世界裡玩，或先備份。
- `make_path` 只挖天然的方塊，但你用天然方塊蓋的東西也算，例如原木小屋或泥土牆。它也會放 AI 帶著的方塊，主要是鵝卵石，放了就留在那裡。
- `mine` 只砍長著樹葉的原木，所以不會動到原木小屋。去挖礦的路上，它跟 `make_path` 一樣會挖穿天然的方塊。要石頭、泥土之類的天然方塊時，它會在玩家附近挖一條寬 3 格、高 3 格的隧道，但不挖緊貼著其他建材的；你只用天然方塊蓋的東西會被當成天然的。
- `level_ground` 會挖掉一塊範圍裡所有天然的方塊，最大 32 乘 32 格，範圍以外不動。有人蓋的東西和它底下的地面會留著，但你用天然方塊蓋的東西，例如泥土牆，也會被挖掉。
- `tear_down` 會拆掉 AI 寫出的種類和範圍裡的每一塊，不管是誰放的。可能裝著東西的，例如儲物箱，會留著；天然的方塊也會留著，除非 AI 另外寫明要拆。
- `farm` 會收成一塊範圍裡所有成熟的作物，不管是誰種的，再補種同一種，範圍最大 32 乘 32 格。AI 寫出要種什麼時，它也會清掉那裡的野草，把泥土和草地犁成耕地。
- `attack` 會殺掉打得到的動物，包括你養的，除非已馴服、有命名或用拴繩牽著。它分不出哪些是野生的。
- `chest` 分不出儲物箱是誰的。請告訴 AI 哪些可以用。
- 需要 JDK，版本寫在 [AGENTS.zh-TW.md](AGENTS.zh-TW.md#環境)。
- 啟動腳本需要 macOS 或 Linux、[Claude Code](https://code.claude.com/docs) 和 `python3`。

## 開始使用

1. 啟動裝有模組的遊戲：

   ```bash
   ./gradlew runClient
   ```

2. 開啟一個世界。
3. 按**左 Alt** 釋放滑鼠，在終端機啟動 Claude Code：

   ```bash
   bin/wayfarer-claude
   ```

   第一次啟動時，它會請你選配色並登入；就算你已經登入過 Claude Code，也要再登入一次。
4. 告訴它你想做什麼，例如「去收集一些木頭」。只說「開始」的話，它會自己選目標，一直玩到你讓它停下來。

切到別的視窗時，遊戲會打開選單，單人世界會停住，和平常一樣。[Claude Code 一連上](docs/tools/README.zh-TW.md#切到別的視窗時)就會自己繼續，直到 Claude Code 結束。

它正在做事時，你也可以跟它說話。它會馬上讀到，也能停下手上的事。

腳本只給 Claude Code 這個模組的工具、一個用來停下它們的工具，以及[一段簡短的說明](prompts/how-to-play.md)。它不能讀你的檔案或執行指令，也不會用到你自己的 Claude Code 設定。

它有自己的登入，對話存在這個專案的 `run/claude-home`，不和你自己的放在一起，所以 Claude 桌面版不會列出這些對話。不要把這個資料夾交給別人。

## 按鍵

| 按鍵 | 用途 |
|---|---|
| **B** | 暫停 AI，或讓它繼續 |
| **左 Alt** | 釋放滑鼠去用別的視窗，或讓滑鼠回到遊戲裡；AI 會繼續玩 |

滑鼠在遊戲裡時，你可以在 AI 走路或做事時轉視角看四周，不會干擾它。停下 3 秒後，畫面會轉回來。

兩個按鍵都可以在遊戲「按鍵設定」的 Wayfarer 分類裡更改。畫面左上角會顯示 AI 正在做什麼，世界裡也會標示它走的路線和目的地、要挖和要放的方塊，以及正在打的生物。

## 裝到自己的遊戲

1. 執行 `./gradlew build` 建置模組。jar 檔在 `build/libs`，選檔名裡沒有 `sources` 的那一個。
2. 把它和 Fabric API 一起放進 `mods` 資料夾。也可以改放指向 `build/latest/wayfarer-fabric-<Minecraft 版本>.jar` 的連結：每次建置通過都會換掉那個檔案，下次啟動遊戲就會用新的。換了 Minecraft 版本後，檔名會不同，要重新放連結。適用的版本寫在 [gradle.properties](gradle.properties)。
3. 選一個資料夾來放連線資訊，加到遊戲的 JVM 參數：

   ```
   -Dwayfarer.home=/path/to/folder
   ```

   沒有設定時，AI 無法連線，畫面上會顯示 `AI：未連線`。
4. 用同一個資料夾啟動 Claude Code：

   ```bash
   WAYFARER_HOME=/path/to/folder bin/wayfarer-claude
   ```

## 使用其他 AI

支援 HTTP 的 MCP 用戶端都能連線。遊戲啟動時，會把 `runtime.json` 寫到上面選的資料夾；用 `./gradlew runClient` 啟動時，則寫到 `build/wayfarer-home`：

| 鍵 | 意思 |
|---|---|
| `url` | MCP 伺服器的位址 |
| `token` | 放進標頭 `Authorization: Bearer <token>`；每次啟動遊戲都會換新的 |

- 只有同一台電腦能連上伺服器。
- 一次只能有一個 AI 連線，新的會取代舊的。
- 一次呼叫最多要 140 秒，例如走很遠的 `goto`、`build`、睡一晚的 `sleep`，或用 `attack` 打終界龍。工具呼叫的時間上限要設得夠長，啟動腳本用的是 155 秒。Claude Code 還會在 120 秒後把呼叫移到背景，除非 `CLAUDE_CODE_MCP_AUTO_BACKGROUND_MS` 另外設定；啟動腳本把它也設成 155 秒。

## 開發

建置模組並執行單元測試：

```bash
./gradlew build
```

執行遊戲測試，會同時開三個遊戲分工：

```bash
./gradlew gameTests
```

只執行其中幾個，例如 `LavaGameTest` 和 `GotoMazeGameTest`：

```bash
./gradlew gameTests -Ptests=Lava,GotoMaze
```

一台電腦同時最多執行三個測試遊戲。其他工作目錄的測試會等到有空位才開始，並在記錄中說明。

| 文件 | 內容 |
|---|---|
| [AGENTS.zh-TW.md](AGENTS.zh-TW.md) | 開發指引：下一步做什麼、架構、程式碼與測試的規則 |
| [玩法](docs/gameplay.zh-TW.md) | 玩家在 Minecraft 裡會做的事，以及 AI 目前做得到哪些 |
| [工具](docs/tools/README.zh-TW.md) | 每個工具的回傳內容和錯誤，以及遊戲測試檢查了什麼 |
| [單元測試](docs/unit-tests/README.zh-TW.md) | 每個單元測試檢查什麼 |

## 授權

[MIT](LICENSE)
