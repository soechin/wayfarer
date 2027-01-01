# get_surroundings

玩家周圍有什麼，用幾行簡短的文字描述。

## 回傳內容

```
OK pos=12,251,-5 under=stone biome=plains time=day weather=clear
mobs r=16
- husk pos=8,251,-5 dir=w dist=4
animals r=64
- pig n=3 pos=15,251,-5 dir=e dist=3 others=16,251,-7;12,251,1
- sheep pos=55,248,-17 dir=e dist=45
drops r=16
- iron_boots pos=10,251,-5 dir=w dist=2
- torch n=23 pos=12,251,0 dir=s dist=5 others=12,251,1
blocks r=16
- oak_log n=5 pos=12,251,-11 dir=n dist=6 others=12,252,-11;12,253,-11;12,254,-11;12,255,-11
- crafting_table pos=12,251,11 dir=s dist=16
```

## 第一行

| 鍵 | 意思 | 怎麼來的 |
|---|---|---|
| `pos` | 玩家腳的方塊座標 `x,y,z`，跟 `get_status` 相同 | 玩家的位置，無條件捨去 |
| `under` | 撐住玩家的方塊 id（不含 `minecraft:`） | 原版 `Entity.getOnPos()` |
| `biome` | 玩家腳的位置是什麼生態域，寫 id（不含 `minecraft:`），例如 `cherry_grove`、`warped_forest`；由此可知會長什麼、會有哪些生物。幾格外或底下的洞穴裡可能就是另一種。那裡的世界還在載入時省略 | 原版 `getBiome()`，和除錯畫面相同 |
| `time` | `day`、`dusk`、`night` 或 `dawn`，見下。只在主世界出現，其他維度省略 | 客戶端看到的主世界時鐘 |
| `weather` | `clear`、`rain` 或 `thunder`。只在主世界出現，其他維度省略 | 客戶端看到的原版 `isThundering()`、`isRaining()` |

`under` 是哪一格：

- 站在半磚等不完整方塊上時，就是 `pos` 那一格本身。
- 站在懸空的邊緣時，是 `pos` 旁邊那一格。
- 沒有東西撐住時，是腳底那一格，例如跳起來時的 `air`，或 `water`。

### 時段

原版沒有這樣分四段。每一段（`DayTime`）都從遊戲規則改變的時候算起，看的是怪物在露天會怎樣，以及玩家能不能睡覺：

| `time` | 一天中的 tick | 從這時起 |
|---|---|---|
| `day` | 23460 到 12522 | 殭屍、骷髏等怪物會被太陽燒 |
| `dusk` | 12523 到 13178 | 天色夠暗，可以[睡覺](sleep.zh-TW.md) |
| `night` | 13179 到 22821 | 露天的地方會生怪 |
| `dawn` | 22822 到 23459 | 露天的地方不再生怪，但已經在的還不會被燒 |

- 這些 tick 以晴天為準。雨天會早一點變暗，`time` 不會反映。
- `time set night` 會把時鐘設成 13000，在這裡還算 `dusk`。
- 不會寫出離下一段還有多久。

## 玩家

有別人在同一場遊戲裡時，才有 `players` 清單。不管在哪裡，每個人都有一行，寫出名字，近的在前：

```
players
- Alex pos=15,251,-5 dir=e dist=3 health=20/20
- Sam pos=8,251,-7 dir=w dist=4 health=14/20 sleeping=true
- Robin near=12,-297 dir=n dist=292
- Kim dir=w far=true
- Chris where=unknown
```

一行能寫多少，要看伺服器告訴遊戲多少。近的是直接看到的，遠的來自原版的定位條：

| 對方在哪裡 | 那一行有 |
|---|---|
| 伺服器會讓玩家互相看到的範圍，最遠到視野距離 | `pos`、`dir`、`dist` 和 `health`；躺在床上時有 `sleeping=true` |
| 在遊戲有載入的區塊裡，但看不到人 | `pos`、`dir` 和 `dist` |
| 更遠，最遠 332 格 | `near=x,z` 是對方所在區塊的中央，誤差約 8 格，還有到那裡的 `dir` 和 `dist` |
| 比那更遠 | `dir` 和 `far=true` |
| 在別的維度；或離得遠，而且蹲著、隱形、戴著生物頭顱或雕刻過的南瓜；或遊戲規則 `locator_bar` 關著 | `where=unknown` |

- 清單上的人，就是玩家按 Tab 鍵看得到的那些人。
- 名字裡的空格和符號會變成 `_`，跟[玩家取的名稱](get_status.zh-TW.md#名稱)一樣。

## 生物

`mobs` 行寫出範圍 `r`（16 格）。範圍內沒有生物時，後面接 `none=true`。

符合下面條件的生物才列入：

- 是原版的 `Mob`，所以不含玩家、盔甲座和玩家模型
- 不是[動物](#動物)，動物另外列
- 活著
- 與玩家腳的位置直線距離（含上下）在 16 格內

只看得到客戶端知道的實體；16 格內的都看得到。AI 可以用 [find_mobs](find_mobs.zh-TW.md) 找任何一種生物，最遠到 128 格。

接著是清單，每種生物一行。村民每種職業一行，因為職業決定他們[交易](trade.zh-TW.md)什麼：`villager[farmer]`、`villager[nitwit]`，沒有職業的（例如小孩）是 `villager`。

## 動物

`animals` 行與生物相同，但範圍是 64 格，也就是一次 [goto](goto.zh-TW.md) 能走的距離，讓 AI 找得到值得走過去的食物和羊毛。

- 動物是指原版的 `Animal`，例如牛、羊、豬、雞、馬、狼和蜜蜂。
- 其中會攻擊玩家的怪物（例如 `hoglin`）改列在 `mobs`。
- 村民、魔像、魚和魷魚不是 `Animal`，也列在 `mobs`。
- 山丘後面或洞穴裡的動物也會列出。怎麼過去要靠 `goto`。
- 每種動物在 128 格以內，伺服器都會告訴客戶端。顯示距離不到 4 個區塊時，看到的會比較近。

### 馴服的動物

馴服的動物後面會多一個方括號，所以與同種的野生動物分開列，這裡和 [find_mobs](find_mobs.zh-TW.md) 都一樣：

```
- wolf n=2 pos=20,64,-5 dir=e dist=8 others=22,64,-5
- wolf[yours] pos=13,64,-5 dir=e dist=1
- wolf[yours,sitting,health=12/40] pos=12,64,-3 dir=s dist=2
- wolf[tame,sitting] pos=12,64,-15 dir=n dist=10
- horse[tame] pos=30,64,-5 dir=e dist=18
```

| 方括號裡 | 意思 |
|---|---|
| `yours` | 玩家自己的寵物 |
| `tame` | 已經馴服，但不確定是玩家的。狼、貓、鸚鵡的話就是別人的。馬、驢、騾、羊駝之類的，伺服器從來不告訴客戶端主人是誰（原版 `AbstractHorse.owner`），所以也可能是玩家的 |
| `sitting` | 牠坐著，會留在原地。沒坐著時省略 |
| `health` | 剩下的血量和滿血的血量。只有玩家自己的寵物受傷時才寫，這時牠自己一行 |

用 [order_pet](order_pet.zh-TW.md) 可以讓寵物坐下或站起來，用 [use](use.zh-TW.md#治療寵物) 可以治療。

## 掉落物

`drops` 行與生物相同，只是換成掉在附近的物品，不管是誰或什麼掉的。範圍內沒有物品時，後面接 `none=true`。

- 距離的算法跟生物一樣。
- 被方塊擋住、在水裡或還在空中的也會列出，寫的是當下的位置。
- `n` 是物品的個數，不是堆數：兩堆火把共 23 支就是 `n=23`。
- 不會寫出工具和裝備的附魔與耐久。玩家撿起來之後，[get_status](get_status.zh-TW.md#物品) 會寫。
- 不會寫出還有多久消失，因為伺服器不會告訴客戶端。原版的物品 5 分鐘後消失，附近有玩家時才計時。

站在死亡地點，16 格足以看到玩家在那裡掉的東西：平地上最遠散到約 7 格，冰上 15.5 格（由原版的速度推算）。藍冰上（例如冰山）最遠到 18 格；被水沖走或掉到深處時，可能更遠。

接著是清單，每種物品 id 一行。

## 方塊

`blocks` 行與生物相同，只是換成方塊。

### 列哪些方塊

只列 AI 可能想採集、使用或避開的方塊（`NotableBlocks`）：

- 原木、緋紅蕈柄與扭曲蕈柄
- 礦石、遠古遺骸
- 水、熔岩、火、黑曜石
- 工作台、床
- 熔爐、高爐和煙燻爐，也就是 [smelt](smelt.zh-TW.md) 能用的
- [enchant](enchant.zh-TW.md) 使用的附魔台、書櫃，以及用來做紙和書的甘蔗
- [anvil](anvil.zh-TW.md) 使用的鐵砧，包括變舊的兩種，以及 [grindstone](grindstone.zh-TW.md) 使用的砂輪
- [smith](smith.zh-TW.md) 使用的鍛造台，以及 [cut_stone](cut_stone.zh-TW.md) 使用的切石機
- [brew](brew.zh-TW.md) 使用的釀造台，以及幾乎所有藥水都要先用到的地獄疙瘩，不管熟了沒有：地獄要塞裡的都是剛種下的
- [chest](chest.zh-TW.md) 能打開的每一種儲物箱，包括木桶和界伏盒
- [read_text](read_text.zh-TW.md) 能讀的各種告示牌和講台
- 地獄傳送門、終界傳送門、終界折躍門
- 終界傳送門框架，不管有沒有放終界之眼
- [成熟的作物](#成熟的作物)、西瓜、南瓜

其他方塊，例如石頭、泥土、樹葉，都不列。AI 可以用 [find_blocks](find_blocks.zh-TW.md) 找任何一種方塊，最遠到 64 格。要看一個小範圍裡的每一格，用 [inspect_area](inspect_area.zh-TW.md)。

### 成熟的作物

`wheat`、`carrots`、`potatoes`、`beetroots`、`sweet_berry_bush` 和 `cocoa` 完全長成時才列出。還沒成熟就挖掉，最多只會拿回當初種下的東西。`sweet_berry_bush` 在成熟的前一個階段就有一些莓果，這不會說。

- 用 [break_block](break_block.zh-TW.md) 收成，用 [place_block](place_block.zh-TW.md#種植) 再種回去。
- 想知道一塊田長到哪裡，用 [inspect_area](inspect_area.zh-TW.md) 看其中一株。

### 怎麼算

- 被其他方塊擋住的也會列出，例如石頭裡的礦石；AI 可能要挖過去才拿得到。
- 距離是從玩家腳所在的方塊到那個方塊的直線距離（含上下），最多 16 格。
- 每一格都算：床和大型儲物箱各算兩格。
- 流動的水和熔岩跟源頭一樣算，那一行看不出哪些是源頭。只有源頭能用桶子裝，或變成黑曜石；`find_blocks` 只找源頭。

接著是清單，每種方塊 id 一行，所以 `coal_ore` 和 `deepslate_coal_ore` 各一行。

## 清單的每一行

| 部分 | 意思 |
|---|---|
| 第一個字 | 實體、物品或方塊的 id，不含 `minecraft:`，例如 `pig`；村民會在方括號裡加上職業 |
| `n` | 範圍內這一種有幾個，掉落物是各堆加起來；只有一個時省略 |
| `pos` | 最近那一個的方塊座標，掉落物是最近那一堆 |
| `dir` | 從玩家看最近那一個的方位；見下 |
| `dist` | 到最近那一個的直線距離，單位是格，四捨五入 |
| `others` | 接下來最近幾個的方塊座標，最多 5 個，近的在前，用 `;` 分隔；沒有其他的時省略 |

`dir` 是 `n`、`ne`、`e`、`se`、`s`、`sw`、`w`、`nw` 其中之一：

- 北是 -z，東是 +x。
- 每個方位涵蓋 45 度。
- 最近那一個在正上方或正下方時是 `here`。

各行的順序：

- 依每種最近那一個的距離排序，近的在前。
- 距離相同時依 id 排序。
- 範圍內的每一種都會列出。

## 錯誤

- `NOT_IN_WORLD`：不在世界裡。
- `PAUSED`：暫停時。
- `TIMEOUT`：遊戲忙碌時。

## 測試

### GetSurroundingsGameTest

- 在標題畫面，回傳的內容完全等於 `NOT_IN_WORLD` 錯誤。
- 正午晴天獨自站在 y=250 的石頭平台上時，`biome` 是 `plains`、`time` 是 `day`，四份清單都是 `none=true`。
- 完全長成的小麥、胡蘿蔔、馬鈴薯、甜菜根、甜莓灌木和可可，加上剛種下的地獄疙瘩、西瓜和南瓜，各有一行。同樣的作物差一個階段成熟、而且離得更近時，不列出。
- 東邊 3 格和 5 格各有一隻豬、64 格有一隻羊，西邊 4 格有一隻屍殼、6 格有一隻 `hoglin`（都沒有 AI），地上還有物品時，整段回傳內容完全等於預期：
  - 不列：盔甲座、石頭，以及兩軸各 12 格、直線距離 17 格的儲物箱和它上面的屍殼與煤炭。
  - 不列：第二隻羊，兩軸各 46 格、直線距離 65 格。
  - `hoglin` 列在生物，豬和羊列在動物。
  - 列出：鐵靴、兩堆火把（數量加在一起）、包在石頭裡的煤礦、兩格原木，和 16 格外的工作台。
- 站在半磚上時，`under` 是半磚。
- 站在平台邊緣、身體中心懸空時，`under` 是 `stone`。
- 只把玩家腳邊的幾格改成櫻花樹林時，`biome` 是 `cherry_grove`。
- `day`、`dusk`、`night`、`dawn` 都剛好從遊戲開始照表裡那樣做的那個 tick 算起，早一個 tick 都還不是。
- 下雨和雷雨時，`weather` 是 `rain` 和 `thunder`。在地獄沒有 `time`，也沒有 `weather`，`biome` 是 `nether_wastes`。

### FriendsGameTest

世界裡有第二個玩家，伺服器當他是從別台電腦連進來的：

- 只有自己時，以及對方離開之後，沒有 `players` 清單。
- 對方在 3 格外時，那一行有位置和血量，受傷時也對。
- 在 300 格外時寫的是區塊中央，1000 格外時只有方向，在那裡蹲下後是 `where=unknown`。

### ChestGameTest

- 列出陷阱儲物箱、銅儲物箱、木桶、界伏盒和終界箱。

### SmeltGameTest

- 列出高爐和煙燻爐。

### EnchantGameTest

- 列出附魔台、書櫃和甘蔗。

### AnvilGameTest

- 列出鐵砧、變舊的兩種鐵砧、砂輪、鍛造台和切石機。

### BrewGameTest

- 列出釀造台和地獄疙瘩。

### TradeGameTest

- 農夫、沒有職業的村民和流浪商人各有一行。

### PetGameTest

- 野生的狼，玩家自己站著的、坐著的和受傷的狼，別人的狼，以及馴服的馬，各有一行；`find_mobs` 也一樣。

### ReadTextGameTest

- 列出立著的、平貼在牆上的和懸掛式的告示牌，以及講台。

### PauseGameTest

- 暫停時，回傳內容以 `ERR PAUSED` 開頭。
- 恢復後以 `OK pos=` 開頭。
