# smith

用搆得到的鍛造台，把玩家帶著的鑽石裝備升級成獄髓，或在盔甲上加紋飾。不寫 `apply` 時只說會做出什麼。東西都拿回來後回傳結果。

## 參數

| 名稱 | 意思 |
|---|---|
| `x`、`y`、`z` | 鍛造台的座標，整數 |
| `item` | 要改的物品 id：`diamond_pickaxe`、`iron_chestplate`。前面的 `minecraft:` 可以省略，下面的也一樣 |
| `template` | 鍛造模板的 id：`netherite_upgrade_smithing_template`，或紋飾用的模板，例如 `coast_armor_trim_smithing_template` |
| `material` | 還要用掉的材料 id：升級用 `netherite_ingot`；紋飾用決定顏色的材料，例如 `gold_ingot` |
| `apply` | 寫 `true` 才真的做。不寫就不會用掉任何東西 |

## 回傳內容

不寫 `apply`：

```
OK done=false item=netherite_pickaxe uses=1970 enchantments=efficiency:3 uses_now=1500 takes=netherite_upgrade_smithing_template,netherite_ingot templates=2
```

寫了 `apply=true`：

```
OK done=true item=netherite_pickaxe uses=1970 enchantments=efficiency:3 took=netherite_upgrade_smithing_template,netherite_ingot
```

加紋飾時，沒寫和有寫 `apply`：

```
OK done=false item=iron_chestplate uses=220 trim=coast:redstone uses_now=220 trim_now=coast:gold takes=coast_armor_trim_smithing_template,redstone templates=7
OK done=true item=iron_chestplate uses=220 trim=coast:redstone took=coast_armor_trim_smithing_template,redstone
```

| 鍵 | 意思 |
|---|---|
| `done` | 已經做了，還是只說做了會怎樣 |
| `item`、`uses`、`enchantments` | 做出來的東西：還能用幾次、有哪些附魔。不會磨損或沒有附魔時不列 |
| `trim` | 紋飾的樣式和材料。沒有紋飾時不列 |
| `uses_now` | 物品現在還能用幾次。有好幾件時可以看出是哪一件 |
| `trim_now` | 物品現在的紋飾，會被新的換掉 |
| `takes`、`took` | 用掉什麼，各一個 |
| `templates` | 玩家帶著幾個這種模板。有名字的不算 |

## 怎麼使用鍛造台

### 用哪一個

- 用指定座標的那一個。生存模式搆得到離眼睛 4.5 格以內的；站的位置搆不到或被擋住時，會先[走到搆得到的地方](README.zh-TW.md#走到搆得到的地方)。
- 不會自己放一個。
- 玩家會看著鍛造台點下去。這段時間不會潛行，因為潛行時會變成放下手上的方塊。
- 鍛造台的畫面通常開著不到一秒就關掉。

### 用哪一件物品

一次改物品欄裡的一件：

- 先用還沒有這種紋飾的。再來是附魔最多的，然後是磨損最少的。
- 模板和材料從最小的那疊拿。有名字的絕對不會用掉。
- 穿著的和非慣用手拿著的不會動。要脫下裝備，或收回非慣用手的東西，就用 [equip](equip.zh-TW.md)。

### 會做出什麼

這些都是原版的規則：

- 鑽石工具、武器和盔甲，包括馬和鸚鵡螺的，用一個 `netherite_upgrade_smithing_template` 和一個 `netherite_ingot` 變成獄髓的。
- 任何材質的盔甲都能加紋飾，用一個紋飾模板和下面其中一種材料：`amethyst_shard`、`copper_ingot`、`diamond`、`emerald`、`gold_ingot`、`iron_ingot`、`lapis_lazuli`、`netherite_ingot`、`quartz`、`redstone` 或 `resin_brick`。紋飾只改變外觀。
- 升級時附魔、名字和紋飾都留著，已經磨損的次數也和之前一樣多。
- 新的紋飾會換掉舊的。
- 不花等級。

### 真的做的時候

- 放不進鍛造台那一格的東西，在打開之前就會拒絕。客戶端從伺服器那裡知道哪些可以放。
- 工具把東西放進去，由伺服器說會做出什麼。
- 只有寫了 `apply`，而且做出來的和之前不一樣時才會拿。否則把東西都拿回來，什麼都不會用掉。
- `done=true` 表示伺服器已經給了物品。工具向伺服器要這件物品，再問鍛造台和物品欄裡現在有什麼，不會用客戶端預期的結果來判斷。
- 只要一次，然後最多等 5 秒，直到伺服器給了或拒絕。這段時間有別的東西改變，例如玩家撿到物品，不算是回應。
- 做了就不能復原。

### 有東西擋著

下面的情況會等，最多 3 秒：

- 玩家開著畫面
- 生物擋在鍛造台前面
- 玩家正在使用物品，例如盾牌

### 結束

不管因為什麼原因結束：

- 鍛造台會關掉，伺服器在結束之後才打開它時也一樣。玩家自己把它關掉時，這次使用也會停下。
- 放進去的東西會回來。提早結束時由伺服器放回，這時可能在別的格子。
- 向伺服器要物品之後才停下時，原因會說做了什麼，或可能已經做了：

  ```
  ERR NOT_CHANGED | the smithing_table was closed; the user did it, or it is out of reach or gone; you took what came out, so it may be done already; it is not if smith without apply still says templates=2 | hint=call it again without apply to see what would come out
  ```

  之後不寫 `apply` 再呼叫一次就知道是哪一種。已經做了的話，數字會不一樣，或會說少了什麼。
- 滑鼠原本是釋放的就繼續釋放，玩家也可以重新用鍵盤控制。

## 限制

- **改哪一件**沒辦法指定。從 `uses_now` 可以看出是哪一件。想留下它，就先把它放進儲物箱。
- **模板可以做什麼**不會列出來。錯誤會說哪些東西要放在一起。
- **複製模板**不在這裡做。遊戲裡是在工作台上做的。
- **物品掉在地上**：玩家在這段時間撿到東西，而且呼叫提早停下時，放進去的東西可能掉在地上，回傳內容不會提到。

## 錯誤

- `INVALID_ARGUMENT`：缺 `x`、`y`、`z` 或它們不是整數，缺 `item`、`template`、`material` 或它們是空的，或沒有這種物品。
- `NOT_IN_WORLD`：不在世界裡，或使用到一半離開世界。
- `CANNOT_REACH`：[走不到搆得到的地方](README.zh-TW.md#走到搆得到的地方)、從附近哪裡看前面都有東西擋住，或那裡沒有鍛造台。
- `NO_ITEM`：物品欄裡沒有這種物品、模板或材料。有名字的模板和材料不算。
- `NOT_ALLOWED`
  - 物品、模板或材料放不進它那一格。原因會寫出是哪幾個。
  - 三樣東西不能放在一起，例如給劍加盔甲紋飾。
  - 物品欄裡的這種物品都已經有這種紋飾。
  - 玩家在這段時間撿到東西，沒有空位放做出來的東西。只有寫了 `apply` 才算錯誤。
  - 玩家在旁觀者模式。
- `NOT_CHANGED`
  - 玩家開著畫面、正在使用物品，或有東西擋在鍛造台前面，超過 3 秒。
  - 鍛造台 5 秒內沒有打開，或太早關掉。
  - 伺服器沒有給做出來的物品。
  - 過了 5 秒伺服器還沒有回應，或把東西放回去了。如果那時已經向它要做出來的物品，原因會說可能已經做了。
  - 玩家在這段時間撿到東西，放進去的東西沒有空位可放，會掉在地上。
  - 玩家重生或換了維度。
  - AI 取消了呼叫。AI 收不到這個結果。
- `DEAD`：玩家已經死亡，或使用到一半死亡。
- `BUSY`：已經有另一個動作在執行。
- `ATTACKED`：被生物[攻擊](README.zh-TW.md#自己還手)。
- `INTERRUPTED`：[其他玩家有狀況](README.zh-TW.md#其他玩家有狀況時)，而 AI 當時還不知道。
- `IN_LAVA`：玩家[碰到熔岩](README.zh-TW.md#離開熔岩)。
- `PAUSED`：玩家暫停了 AI，不論是使用之前還是使用到一半。
- `TIMEOUT`：沒有在最長時間內結束，例如單人遊戲一直暫停著。這次使用會被取消。

## 測試

### SmithGameTest

玩家帶著的東西，伺服器和客戶端都會核對。

只看和真的做：

- 磨損、改過名字、有附魔的鑽石劍，不寫 `apply` 連看兩次，什麼都沒用掉。接著變成獄髓劍，名字、附魔、磨損和所在的格子都不變。普通的劍、改過名字的模板和改過名字的獄髓錠都留著。
- 兩件鐵胸甲：先給有附魔的那件加紋飾，同樣的呼叫再給另一件加。第三次會拒絕，因為兩件都有了。換一種材料時，改的是比較好的那件的紋飾。

拒絕，寫不寫 `apply` 都一樣，東西都會回來：

- `NO_ITEM`：穿著的頭盔、非慣用手的斧、沒有模板，以及只有改過名字的獄髓錠。
- `NOT_ALLOWED`：哪一格都放不進去的鐵劍和泥土、給劍加盔甲紋飾、把鐵盔甲升級成獄髓，以及旁觀者模式。
- `CANNOT_REACH`：那裡沒有鍛造台。鍛造台搆不到時，玩家會走近。
- `INVALID_ARGUMENT`：不存在的材料。

停下：

- 伺服器不打開鍛造台時，會回傳這個原因。
- 鍛造台開著時按 B 會停下，在打開後 0 到 5 個 tick 各試一次，寫了 `apply` 時是 0 到 8 個 tick。東西每次都會回來，客戶端也知道它們在哪裡，回傳內容不會隱瞞劍已經升級這件事。
- 伺服器一給劍，鍛造台就被關掉時，回傳內容會說可能做了或已經做了，下一次呼叫會說沒有鑽石劍。

### 沒有在遊戲裡檢查的

- 不給做出來的東西、不回應或很慢的伺服器，以及撿到東西後沒有空位。做法和鐵砧共用，見 [anvil](anvil.zh-TW.md#anvilgametest)。
- 等待擋著的東西，以及太晚打開的鍛造台。做法和工作台、儲物箱共用，見 [craft](craft.zh-TW.md#craftgametest) 和 [chest](chest.zh-TW.md#chestgametest)。
