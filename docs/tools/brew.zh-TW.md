# brew

使用搆得到的釀造台：拿出裡面的東西，放進最多三個瓶子和要加的材料，沒有燃料時再放烈焰粉，然後馬上回傳結果，不會等它釀完。釀好時會有事件告訴 AI。

## 參數

| 名稱 | 意思 |
|---|---|
| `x`、`y`、`z` | 釀造台的座標，整數 |
| `ingredient` | 要加的材料 id：`nether_wart`、`magma_cream`。前面的 `minecraft:` 可以省略，下面也一樣。整個省略時不放東西進去 |
| `bottles` | 要放哪種瓶子：`potion[water]`、`potion[awkward]`、`splash_potion[healing]`，寫法和 [eat](eat.zh-TW.md) 相同。玩家帶著的瓶子，加上會從釀造台拿出來的，裡面只有一種會被這個材料改變時，寫 `potion` 就夠了。要和 `ingredient` 一起用，缺一不可 |

寫了哪些參數，決定會做什麼：

| 寫了 | 正在釀造時 | 沒有在釀造時 |
|---|---|---|
| 只有座標 | 說出正在釀什麼 | 拿出燃料以外的所有東西 |
| `ingredient` 和 `bottles` | 拒絕 | 拿出燃料以外的所有東西，再放進瓶子和一個材料 |

剛拿出來的瓶子可以在同一次呼叫裡再放進去：釀好的 `potion[awkward]`，用 `ingredient=magma_cream bottles=potion[awkward]` 就會接著釀成抗火藥水。

## 回傳內容

```
OK fuel_added=blaze_powder:1 brewing=potion[water]:3 ingredient=nether_wart:1 makes=potion[awkward]:3 fuel=19
```

```
OK took=potion[fire_resistance]:3 brewing=none fuel=18
```

| 鍵 | 意思 |
|---|---|
| `took` | 拿出了什麼，各有幾個；什麼都沒拿時省略 |
| `fuel_added` | 放了多少烈焰粉當燃料；沒有放時省略。烈焰粉一放進去就用掉，只看 `fuel` 看不出來 |
| `brewing` | 正在改變的瓶子，沒有就是 `none` |
| `bottles` | 放在裡面但沒有在改變的瓶子；沒有時省略 |
| `ingredient` | 用什麼材料釀，裡面還有幾個 |
| `makes` | 瓶子會變成什麼。材料改變不了的瓶子會維持原樣 |
| `fuel` | 燃料還夠釀幾次 |

## 事件

呼叫不會等釀造台釀完，回傳內容也不會寫還要多久，讓 AI 這段時間去做別的事。釀完或停下之後，不管哪個工具，下一次成功時都會附上事件，見[事件](README.zh-TW.md#事件)：

```
brew_done pos=1,64,-3 made=potion[awkward]:3
brew_stopped pos=1,64,-3 brewing=potion[water]:3 ingredient=nether_wart reason=gone hint="go to pos= with goto, then call get_surroundings to see whether what was in it lies there"
```

| 事件 | 什麼時候 |
|---|---|
| `brew_done` | 瓶子釀好了，還在釀造台裡 |
| `brew_stopped` | 釀造台不見了（`reason=gone`），或裡面的東西被拿走，所以停下了（`reason=taken`）。`hint` 會說怎麼辦 |

- 玩家在 64 格以內時，會聽到釀造台釀好的聲音，`brew_done` 就是根據這個。時間到了之後 5 秒內都沒聽到，就是有東西被拿走了。
- 離得更遠，或中途曾經離那麼遠時，釀好的時間是推算的。
- 每座釀造台最多一個事件。再用 `brew` 開同一座時，還沒說的事件會取消，因為回傳內容已經寫出現在的情況。如果回傳的是錯誤而且什麼都沒動，事件還是會說。
- 只追蹤用 `brew` 打開過的釀造台，當時正在釀別的東西也算。離開世界後就不再追蹤。

## 怎麼使用釀造台

### 用哪一座

- 用指定座標的那一座。生存模式搆得到離眼睛 4.5 格以內的；站的位置搆不到或被擋住時，會先[走到搆得到的地方](README.zh-TW.md#走到搆得到的地方)。
- 不會自己放一座。
- 玩家會看著釀造台點下去。這段時間不會潛行，因為潛行時會變成放下手上的方塊。
- 釀造台的畫面會開著，等到伺服器開始釀造，或有時間反對之後才關掉。

### 能釀什麼

- 每種材料會釀出什麼，寫在模組的一張表裡，因為伺服器不會告訴客戶端。遊戲測試會拿這張表和遊戲的配方核對。
- 材料改變不了的瓶子會被拒絕，原因會寫出它能改變哪些：

  ```
  ERR NO_RECIPE | golden_carrot does not change potion[water]; it changes potion[awkward] | hint=name bottles that it changes, or another ingredient
  ```

- 幾乎所有藥水都要先用 `nether_wart` 和 `potion[water]` 釀成 `potion[awkward]`。工具的說明用兩句話寫明這件事，因為大部分的其他材料只會把水變成沒有用的 `potion[mundane]`，等到發現時材料已經用掉了。
- 用 [use](use.zh-TW.md) 把 `glass_bottle` 用在水上，就會得到 `potion[water]`。這個工具不會裝水。
- [get_status](get_status.zh-TW.md) 用 `kind=` 說是哪一種藥水。沒有 AI 指定的瓶子時，原因會列出玩家實際帶著哪幾種，還留在釀造台裡的會分開寫：

  ```
  ERR NO_ITEM | you carry no potion[healing]; you carry potion[water]:1; the brewing_stand still holds potion[awkward]:1 | hint=name bottles that you carry, or get some first; to get potion[water], call use with glass_bottle on water
  ```

下面都是原版的規則：

- 釀一次要 20 秒，一瓶和三瓶都一樣，會用掉一個材料。
- 一個烈焰粉夠釀 20 次。放進釀造台時如果沒有其他燃料，它會馬上用掉。

### 全部做，或都不做

有一點做不到，就什麼都不動：

- 沒有那種瓶子、沒有材料，或沒有燃料也沒有烈焰粉
- 物品欄放不下拿出來的東西
- 還在釀造

瓶子不到三個時，有幾個就釀幾個。

### 會用掉什麼

- 沒有燃料時才會放燃料，而且只放一個烈焰粉，回傳內容會寫成 `fuel_added`。在沒有燃料的釀造台裡拿烈焰粉當材料，需要兩個。
- 改過名的藥水、材料和烈焰粉不會用掉，非慣用手的東西也不會。

### 有東西擋著

下面的情況會等，最多 3 秒：

- 玩家開著畫面
- 生物擋在釀造台前面
- 玩家正在使用物品，例如盾牌

### 結束

不管因為什麼原因結束：

- 釀造台會關掉，伺服器在結束之後才打開它時也一樣。玩家自己把它關掉時，這次使用也會停下。
- 所有物品都在同一個 tick 裡移動，所以不是全部留在原處，就是全部放好。
- 如果在移動之後、伺服器確認之前結束，原因會寫出移動了什麼：

  ```
  ERR PAUSED | the user paused you while using the brewing_stand at 1,64,-3; before that you put in potion[water]:3,nether_wart:1 and blaze_powder:1 as fuel, which the server has not confirmed | hint=call get_status until it no longer says paused=true, then go on
  ```

- 滑鼠原本是釋放的就繼續釋放，玩家也可以重新用鍵盤控制。

## 限制

- **聽不到的時候**，事件是推算的：有東西被拿走時，還是會當成釀好了。
- **離太遠或在另一個維度時，釀造台會停住**，和原版一樣，推算也會跟著停，回來之後才會有事件。在模擬距離的邊緣，可能比 AI 知道的更早釀好。
- **只有部分瓶子被拿走時**，`made` 還是會把它們算進去。
- **資料包**：不知道資料包新增或改過的配方。新的配方會被工具拒絕。
- **物品欄滿了**時什麼都不動，就算放東西進釀造台之後會空出位置也一樣。
- **最多三個瓶子**，而且要同一種，加一個材料。這就是釀一次的量。
- **漏斗**在工具拿出成品的那一刻放東西進去時，可能會被說成伺服器把東西放回去。

## 錯誤

- `INVALID_ARGUMENT`
  - 缺 `x`、`y`、`z` 或它們不是整數，或 `ingredient`、`bottles` 不是文字。
  - `ingredient` 和 `bottles` 只寫了其中一個。
  - 沒有這種物品。
  - `bottles` 沒有寫是哪種藥水，而這個材料能改變的有好幾種。原因會寫出是哪幾種，以及哪些是玩家帶著的、哪些在釀造台裡。
- `NOT_IN_WORLD`：不在世界裡，或使用到一半離開世界。
- `CANNOT_REACH`：[走不到搆得到的地方](README.zh-TW.md#走到搆得到的地方)、從附近哪裡看前面都有東西擋住，或那裡沒有釀造台。
- `NO_RECIPE`：這種材料不能釀任何東西，或改變不了這種瓶子。
- `NO_ITEM`：玩家沒有帶那種瓶子或材料，釀造台裡也沒有，或釀造台沒有燃料，玩家也沒有烈焰粉。
- `NOT_ALLOWED`
  - 還在釀造；原因會寫出是什麼。
  - 玩家在旁觀者模式。
- `NOT_BREWED`
  - 玩家開著畫面、正在使用物品，或有東西擋在釀造台前面，超過 3 秒。
  - 釀造台 5 秒內沒有打開，或太早關掉。
  - 物品欄放不下。
  - 伺服器把東西放回去。
  - 5 秒內沒有開始釀造。原因會寫出移動了什麼，那些東西可能還在裡面。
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

### BrewGameTest

每次回傳的內容都要完全符合預期。玩家帶著的東西，伺服器和客戶端都會核對。

原版的數字：

- 每種瓶子加上每種材料，變成的東西都和伺服器相同，不會變的也一樣。只有烈焰粉能當燃料。

釀得成：

- 用 `use` 剛裝好的三瓶水加地獄疙瘩。
- 四瓶水裡的三瓶加地獄疙瘩，釀好之後在同一次呼叫裡加熔岩球再釀。畫面會關掉，滑鼠繼續釋放，玩家可以重新用鍵盤控制。最後拿出抗火藥水。
- 治療藥水加火藥，旁邊有改過名的治療藥水和烈焰粉，都不會被拿去用。
- 在沒有燃料的釀造台裡用 `potion[awkward]` 加烈焰粉，會用掉兩個。
- 釀造台裡放著糖時釀 `potion[awkward]`，糖會拿出來。
- 從沒有燃料的釀造台拿出兩個瓶子和蜘蛛眼。

事件：

- 三瓶釀好時有 `brew_done`，而且那時瓶子都在釀造台裡。
- 地獄疙瘩被拿走時，有 `brew_stopped` 和 `taken`；釀造台被拿掉時是 `gone`。
- 玩家在 1000 格外時沒有事件。在釀造台上方 80 格聽不到聲音的地方，會有 `brew_done`。

釀不成，而且什麼都沒動：

- `NO_ITEM`：沒有那種瓶子，而釀造台裡和玩家身上各有另一種藥水；沒有材料、沒有燃料，以及要拿烈焰粉當材料卻只有一個。
- `NO_RECIPE`：泥土、水加金胡蘿蔔，以及空瓶子。
- `INVALID_ARGUMENT`：只寫 `potion` 但有兩種藥水、不存在的物品，以及 `ingredient` 和 `bottles` 只寫其中一個。
- `NOT_ALLOWED`：正在釀造時，以及旁觀者模式。
- `NOT_BREWED`：物品欄滿了。
- `CANNOT_REACH`：沒有釀造台。釀造台太遠或在玻璃後面時，玩家會走過去。

停下：

- 伺服器不打開釀造台、把東西放回去，或一直不回應時，會回傳這個原因。
- 伺服器晚半秒才收到點擊時，工具會等。
- 釀造台開著時按 B 會停下，在打開後 0 到 5 個 tick 各試一次。東西不是全部在物品欄，就是全部在釀造台裡，回傳內容會寫出是哪一種。如果在釀造台裡，之後還是會有 `brew_done`。

### 沒有在遊戲裡檢查的

- 等待擋著的東西，以及玩家自己關掉釀造台。打開和關掉的做法和工作台共用，見 [craft](craft.zh-TW.md#craftgametest)。
- 沒有逐一釀飛濺藥水和滯留藥水。核對的那張表裡有它們。
