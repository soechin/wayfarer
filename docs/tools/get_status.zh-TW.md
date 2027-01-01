# get_status

AI 是否被暫停、玩家是否在世界裡；在世界裡的話，玩家在哪裡、狀況如何、帶了什麼。暫停時也能用。

## 回傳內容

在標題畫面：

```
OK in_world=false hint="ask the user to open a world, then call get_status"
```

在世界裡：

```
OK in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=2 mode=survival difficulty=normal
equipment
- main_hand=iron_pickaxe
- off_hand=torch n=5
- head=iron_helmet uses=160
- chest=none
- legs=none
- feet=none
items free=33
- iron_pickaxe uses=112
- cobblestone n=87
```

物品除了 id 還有別的特點時：

```
items free=32
- diamond_sword uses=1561 enchantments=sharpness:5,unbreaking:3 name=Bob's_sword
- potion n=2 kind=healing
- potion kind=water
- enchanted_book enchantments=mending:1
```

有些事只在有得說的時候才寫。例如在水裡、有經驗值、身上有兩種效果時：

```
OK in_world=true dim=minecraft:overworld pos=12,58,-5 health=20 food=20 armor=0 air=7s level=12 xp=14/31 mode=survival difficulty=normal
effects
- night_vision left=forever
- speed level=2 left=90s
equipment
- main_hand=none
- off_hand=none
- head=none
- chest=none
- legs=none
- feet=none
items free=36
```

暫停時，最前面多一個 `paused=true`：

```
OK paused=true in_world=true dim=minecraft:overworld pos=12,64,-5 health=20 food=20 armor=0 mode=survival difficulty=normal
equipment
- main_hand=none
- off_hand=none
- head=none
- chest=none
- legs=none
- feet=none
items free=36
```

## 戰鬥中、在熔岩裡或暫停時

玩家[自己還手](README.zh-TW.md#自己還手)時，AI 除了看，什麼也做不了。所以 `get_status` 會等到戰鬥結束、玩家也[撿完掉落物](README.zh-TW.md#撿起掉落物)，再說結果，AI 不必一直重複呼叫：實際遊玩時，這樣的呼叫占了全部的三分之一以上。

- 最多等 20 秒。到時還沒打完，就回傳 `fighting=true`，AI 再呼叫一次。
- 玩家離開世界時，戰鬥就結束了，所以會馬上回傳。
- 玩家[離開熔岩](README.zh-TW.md#離開熔岩)或[龍之吐息](README.zh-TW.md#龍之吐息)時也一樣會等，只是回傳的是 `escaping=true`。
- 使用者暫停 AI 時也一樣會等，一恢復就回傳。到時還沒恢復，就回傳 `paused=true`，AI 再呼叫一次。戰鬥中暫停時，戰鬥就結束了，經過會寫在同一次回傳裡。
- 所以使用者在暫停時問 AI 事情，例如身上有什麼，可能要等這 20 秒才有回答。
- [get_surroundings](get_surroundings.zh-TW.md) 不會等，AI 想知道現在的狀況時可以用。

## 第一行

| 鍵 | 意思 | 怎麼來的 |
|---|---|---|
| `paused` | 玩家暫停 AI 時是 `true`；沒暫停時省略 | 暫停鍵（B） |
| `in_world` | 玩家是否在世界裡；是 `true` 時才有下面的鍵 | 客戶端有沒有玩家和世界 |
| `dim` | 維度 id，例如 `minecraft:the_nether` | 客戶端世界的維度 |
| `pos` | 玩家腳的方塊座標 `x,y,z` | 玩家的方塊座標 |
| `health` | 目前血量；一般玩家 20 是滿的。可能有小數，例如 `19.5` | 原版 `getHealth()` |
| `food` | 飢餓值，0 到 20 | 原版的飢餓資料 |
| `armor` | 盔甲值，和畫面上的盔甲條一樣；沒穿盔甲是 0，整條滿是 20。是 0 時畫面上沒有盔甲條，但這裡還是會寫 | 原版 `getArmorValue()` |
| `air` | 在水裡還能撐幾秒，無條件捨去；滿的是 15。到 `0s` 就開始溺水。有「水中呼吸」附魔時能撐更久。空氣是滿的時省略 | 原版 `getAirSupply()` |
| `level` | 經驗等級，附魔和用鐵砧時會消耗。完全沒有經驗值時，和 `xp` 一起省略 | 客戶端的經驗值 |
| `xp` | 升到這一級之後拿到的點數，和到下一級總共需要的點數，例如 `14/31` | 客戶端的經驗值 |
| `mode` | `survival`、`creative`、`adventure` 或 `spectator` | 客戶端的遊戲模式。`creative` 時，工具會[自己拿要放的方塊](README.zh-TW.md#創造模式的方塊) |
| `difficulty` | `peaceful`、`easy`、`normal` 或 `hard`。越高時生物打得越痛；只有 `hard` 會餓死 | 客戶端世界的難度 |
| `riding` | 玩家坐著或騎著什麼，例如 `oak_boat` 或 `pig`。沒有時省略。坐在船上時，用 [sail](sail.zh-TW.md#玩家坐在船上時) 從那裡繼續 | 客戶端的玩家 |
| `frozen` | 有人下了 `/tick freeze`，世界停住時是 `true`：水、作物、紅石、熔爐、生物、掉落物、天氣和時段都不動，只有玩家還會動。沒停住就省略 | 客戶端世界的 `TickRateManager`，由伺服器更新 |

## 沒蓋完的建築

這個世界記住了 [build](build.zh-TW.md#沒蓋完的建築) 沒蓋完的東西時，第二行會寫出來：

```
unfinished_build at=0..19,64..74,0..14 dim=minecraft:overworld missing=oak_planks:770,glass:44
```

| 鍵 | 意思 |
|---|---|
| `at` | 它的範圍：`x,y,z`，每個是範圍或一個數字 |
| `dim` | 它在哪個維度 |
| `missing` | 每種方塊還要再拿到幾塊：上次 `build` 結束時還沒放的，減掉玩家現在身上有的。夠用時省略 |
| `unreadable` | 存它的檔案壞掉時，只寫 `true` 和 `hint`，沒有別的：不寫 `blocks` 呼叫 `build`，會說怎麼繼續 |

內容只來自那個檔案，不看世界，因為它可能在很遠的地方。

## 效果

玩家身上有效果時才有 `effects` 這行，好的壞的都算。下面每種效果一行，依 id 排序：

| 鍵 | 意思 |
|---|---|
| `level` | 有多強，和物品欄裡顯示的一樣：速度 II 是 2。最弱的省略 |
| `left` | 還持續幾秒，或 `forever`（不會結束） |

吃下或喝下的東西帶來什麼效果，由 [eat](eat.zh-TW.md) 說明。

## 裝備

`equipment` 這行下面，玩家能拿東西或穿東西的每個部位各一行，每次都全部列出，順序固定。空的寫 `none`：

| 鍵 | 那裡有什麼 |
|---|---|
| `main_hand` | 慣用手拿著的。它也是物品欄的一部分，所以這裡只寫物品 id，其他的寫在[下面](#物品)它自己那一行 |
| `off_hand` | 非慣用手拿著的，例如盾牌或不死圖騰 |
| `head`、`chest`、`legs`、`feet` | 頭、胸、腿、腳穿著的，例如盔甲、鞘翅或雕刻過的南瓜 |

物品後面接的鍵跟[物品](#物品)那裡一樣，例如 `n` 和 `uses`。除了慣用手，這裡的東西都不算在物品欄裡：會用到物品的工具，都只用物品欄裡的。要換這些部位的東西，用 [equip](equip.zh-TW.md)，它的回傳內容也用同樣的名稱。

## 物品

`items` 這行的 `free` 是物品欄 36 格裡的空格數，不含裝備欄和非慣用手。最後一個空格沒了時，有[事件](README.zh-TW.md#事件)通知。

接著每種物品一行，寫出物品 id（省略 `minecraft:`）：

| 鍵 | 意思 |
|---|---|
| `n` | 總共幾個，所有堆疊加起來；只有一個時省略 |
| `uses` | 還能用幾次才會壞；只有工具、武器、裝備這類會磨損的才有。有「耐久」附魔時能用更久。穿著的裝備或手上的工具快壞時，有[事件](README.zh-TW.md#事件)通知 |
| `kind` | 是哪一種藥水，例如 `healing`、`strong_healing`、`long_swiftness`；`water` 是水瓶。飛濺藥水、滯留藥水和藥水箭也會寫 |
| `enchantments` | 有哪些附魔、各是幾級，詛咒也算。附魔書寫的是鐵砧能從它身上拿到的附魔 |
| `name` | 有人替它取的名稱，見[下面](#名稱) |

- 磨損程度不同的工具各列一行，附魔、名稱或藥水種類不同的物品也是。
- 順序跟物品欄一樣，快捷欄在最前面。

### 名稱

名稱是某個玩家寫的文字，不是遊戲本身的字。為了不讓它看起來像回傳內容的其他部分：

- 各種文字的字母、數字和 `'`、`.`、`!`、`?`、`-` 照原樣寫出。其他的，例如空白、換行、`=` 和看不見的字元，都換成 `_`。
- 只寫前 50 個字元。鐵砧最多也只能取這麼長，用指令才能更長。

### 限制

- 不顯示其他細節，例如書名（用 [read_text](read_text.zh-TW.md) 讀）、裝備的紋飾、煙火的效果，以及 `suspicious_stew` 有什麼效果（遊戲本身也不顯示）。
- 不顯示地圖等物品由遊戲本身給的名稱。
- 不顯示界伏盒或束口袋裡的東西。

## 錯誤

- `TIMEOUT`：遊戲忙碌時，例如正在載入世界。

## 測試

沒蓋完的建築那一行，由 [BuildStopsGameTest](build.zh-TW.md#buildstopsgametest) 檢查。

### GetStatusGameTest

- 在標題畫面，回傳內容完全等於 `OK in_world=false hint="ask the user to open a world, then call get_status"`。
- 在新世界傳送到固定位置並落地後，回傳內容完全等於預期的一行：主世界、那個位置、滿血、滿飢餓值、沒有盔甲、客戶端的遊戲模式和難度，裝備的每個部位都是 `none`，沒有物品。
- 手上拿著用過的鎬、物品欄有兩疊鵝卵石、非慣用手拿火把、戴著用過的頭盔時，回傳內容完全符合預期：各自列在所在的部位，鎬也列在物品裡，盔甲值就是那頂頭盔的。
- 在水裡、12 級又多 14 點、中毒、還有不會結束的速度 II 時，第一行有 `air=7s level=12 xp=14/31`，每種效果各一行。沒有這些時（如上面幾項）完全不提。
- 有附魔又有名稱的劍和普通的劍、兩種藥水、附魔書，以及名稱裡有換行和 `n=64` 的木棒，每一行都完全符合預期。
- 下 `/tick freeze` 之後，第一行有 `frozen=true`，事件只說一次。下 `/tick unfreeze` 之後，回傳會說一次世界又動了。

### PauseGameTest

- 暫停時，回傳內容以 `OK paused=true in_world=true` 開頭。測試讓它不等就回傳。
- 暫停時送出的呼叫會等，再按一次 B 就馬上回傳，以 `OK in_world=true` 開頭。
- 暫停前和恢復後以 `OK in_world=true` 開頭。
