# 工具

AI 透過這些 MCP 工具玩遊戲。每一頁寫工具的用途、回傳範例和錯誤。

| 工具 | 告訴 AI 什麼 |
|---|---|
| [get_status](get_status.zh-TW.md) | 是否暫停、是否在世界裡；位置、血量、飢餓、盔甲值、遊戲模式、難度、物品 |
| [get_surroundings](get_surroundings.zh-TW.md) | 座標、腳下的方塊、時段、天氣、附近的生物、64 格內的動物、掉在附近的物品，以及附近值得知道的方塊 |
| [goto](goto.zh-TW.md) | 走到某個方塊座標；走到、卡住或被暫停時，才回傳結果 |
| [break_block](break_block.zh-TW.md) | 破壞搆得到的一格方塊，不管是哪一種；方塊消失後回傳掉落物，不准破壞或破壞不了時回傳原因 |
| [make_path](make_path.zh-TW.md) | 到某個方塊座標，多遠都可以：走不到的地方就挖穿天然的方塊，遇到空隙、水和熔岩就放方塊；到達、在長路上走完一段，或沒有路時回傳結果 |
| [place_block](place_block.zh-TW.md) | 把玩家帶著的一個方塊放到搆得到的位置；放好後回傳結果，放不了時回傳原因 |
| [craft](craft.zh-TW.md) | 用玩家帶著的材料和配方手冊裡的配方合成物品；做好後回傳結果，材料不夠時列出缺什麼 |
| [smelt](smelt.zh-TW.md) | 拿出熔爐裡燒好的東西，再放進物品和剛好夠用的燃料；馬上回傳結果，燒完時有事件通知 |
| [equip](equip.zh-TW.md) | 穿上玩家帶著的裝備、拿起盾牌，或把它們收起來；伺服器確認後回傳結果，換不了時回傳原因 |
| [drop](drop.zh-TW.md) | 把物品丟到不會又撿回來的地方；伺服器確認後回傳結果，丟不了時回傳原因 |
| [use](use.zh-TW.md) | 用桶子舀起或倒出水和熔岩，點火或點亮地獄傳送門，用骨粉催熟和放終界之眼，還有剪羊毛、擠奶和餵動物；伺服器確認後回傳結果，做不了時回傳原因 |
| [attack](attack.zh-TW.md) | 為了自衛或食物攻擊某種生物；牠死了，而且沒有別的生物在追玩家時回傳結果，打不成時回傳原因，很可能會打死玩家時也一樣 |
| [enter_portal](enter_portal.zh-TW.md) | 走進打開的地獄或終界傳送門；到了另一邊後回傳結果，過不去時回傳原因 |
| [eat](eat.zh-TW.md) | 吃掉或喝掉玩家帶著的一個東西：食物、牛奶或藥水；伺服器確認後回傳結果，不能吃時回傳原因 |
| [sleep](sleep.zh-TW.md) | 睡在床上直到早上，並把重生點設在那裡，白天則只設定重生點；玩家醒來後回傳結果，不能睡時回傳原因 |
| [respawn](respawn.zh-TW.md) | 玩家死亡後重生；可以繼續玩時回傳結果，包括現在在哪裡、死在哪裡 |

## 回傳內容

工具做完後，會回傳一段純文字給 AI。成功時以 `OK` 開頭，後面接 `key=value`；值照原樣寫出，不會有空白。有些工具會多幾行。

錯誤只有一行：

```
ERR CODE | 原因 | hint=下一步
```

| 錯誤碼 | 意思 | 提示 |
|---|---|---|
| `NOT_IN_WORLD` | 玩家不在世界裡，例如在標題畫面 | 等玩家開啟世界 |
| `PAUSED` | 玩家暫停了 AI | 等待，用 get_status 查看何時恢復 |
| `DEAD` | 玩家已經死亡時呼叫了 goto 之類的動作，或途中死亡，或 respawn 沒能讓玩家重生 | 呼叫 respawn |
| `NO_PATH` | goto 或 enter_portal 找不到走得過去的路，或 make_path 走路、挖掘、放方塊都用上了也到不了 | 換個目標，或用 get_surroundings 看看四周 |
| `STUCK` | goto、make_path 或 enter_portal 還沒到就停下：某一步走太久，或走路、挖掘、放方塊被干擾 | 再呼叫一次 goto，或換個目標 |
| `NOT_ALLOWED` | 玩家不該或不能這樣做；原因會寫出是哪條規則 | 換一個方塊 |
| `CANNOT_REACH` | 玩家從這裡看不到或搆不到那個方塊、位置或動物，或那裡沒有工具需要的東西 | 用 goto 走近一點 |
| `NOT_BROKEN` | break_block 在方塊真的消失之前就停了 | 再呼叫一次 break_block，或換一個方塊 |
| `NO_ITEM` | 玩家沒有帶著或穿著工具要用的物品，或帶得不夠；原因會列出帶著或穿著什麼 | 改用帶著的方塊，或先去拿一些 |
| `NOT_PLACED` | place_block 在方塊真的放好之前就停了 | 再呼叫一次 place_block，或換一個位置 |
| `NO_RECIPE` | 配方手冊裡沒有這種物品的配方，或這種物品不能用熔爐燒 | 先拿到它的材料，大部分的配方就會解鎖 |
| `NOT_CRAFTED` | craft 沒有全部做完就停了；原因會寫出做了幾個 | 再呼叫一次 craft，把剩下的做完 |
| `NOT_SMELTED` | 伺服器還沒確認對熔爐做的事，smelt 就停了 | 再呼叫一次 smelt，不寫物品，看看熔爐裡有什麼 |
| `NOT_EQUIPPED` | 伺服器還沒確認穿上或脫下，equip 就停了 | 再呼叫一次 equip，或用 get_status 查看身上穿了什麼 |
| `NOT_DROPPED` | 伺服器還沒確認東西丟掉了，drop 就停了 | 再呼叫一次 drop，或用 get_status 查看帶著什麼 |
| `NOT_USED` | 伺服器還沒確認有東西改變，use 就停了 | 再呼叫一次 use，或換一個位置 |
| `ATTACKED` | 動作進行中有生物攻擊玩家，玩家正在[自己還手](#自己還手)；或上次查看之後發生過這種事 | 一直呼叫 get_status 直到打完，看看四周再繼續 |
| `NOT_KILLED` | 還沒殺死生物，attack 就停了 | 呼叫 get_surroundings 看看附近有什麼 |
| `NOT_EATEN` | 伺服器還沒確認吃完或喝完，eat 就停了 | 再呼叫一次 eat |
| `NOT_SLEPT` | 還沒睡到早上，或伺服器還沒回應，sleep 就停了 | 再呼叫一次 sleep，或不睡覺繼續玩 |
| `BUSY` | goto 之類的動作還在執行時，又呼叫另一個 | 等目前的動作結束 |
| `TIMEOUT` | 遊戲沒有及時回應 | 再試一次 |
| `INVALID_ARGUMENT` | 參數錯誤 | — |
| `INTERNAL` | 模組的錯誤，不是 AI 做錯 | 換個做法 |

## 事件

上一次成功之後發生的事，會附在下一次成功的回傳內容最後，不管是哪個工具：

```
OK pos=12,64,-5
events
- time_changed time=dusk
- weather_changed weather=rain
- smelt_done pos=1,64,-3 smelted=raw_iron n=13
- wearing_out item=iron_helmet uses=8 worn=true
```

| 事件 | 值 |
|---|---|
| `time_changed` | `time`，跟 [get_surroundings](get_surroundings.zh-TW.md#時段) 相同 |
| `weather_changed` | `weather`，跟 [get_surroundings](get_surroundings.zh-TW.md#第一行) 相同 |
| `smelt_done`、`smelt_stopped` | 用 [smelt](smelt.zh-TW.md#事件) 開過的熔爐 |
| `attacked` | [攻擊玩家](#自己還手)的生物 |
| `wearing_out` | `item`、剩餘次數 `uses`，以及 `worn=true`、`in_hand=true`，盾牌則是 `offhand=true`，跟 [get_status](get_status.zh-TW.md#物品) 相同 |

- 每個事件只說一次。只有 `wearing_out` 會在次數變少時再說，`attacked` 在打完之前每次都說。
- 錯誤維持一行，事件留到下一次成功。

時段和天氣，說的都是主世界：

- 只說現在的樣子：`goto` 從白天走到晚上，只會有 `time=night`，沒有 `dusk`。
- 到那時已經變回原樣的，就不說。
- 進入世界後第一次成功不會說，因為還沒有東西可以比。
- 在地獄和終界不會說。回到主世界後，下一次成功會說出跟上次在主世界時有什麼不同。

`wearing_out` 說的是玩家穿著的裝備、非慣用手的盾牌和手上的工具快壞了。裝備拿在手上時不會磨損，所以不算：

- 剩 10 次以下時通知，之後只要比上次說的少，就再通知。
- 上次成功之後被打了好幾下時，只有一行，寫現在剩幾次。
- 修好之後，次數再變少時才又通知。
- 一下就壞掉，或在下一次成功之前就壞掉的不會說。`get_status` 裡會少了那一件。

## 自己還手

生物幾秒內就能打死玩家，AI 光是回應就要這麼久。所以被生物攻擊時，玩家會自己還手，打法和 [attack](attack.zh-TW.md#怎麼打) 一樣：

1. 正在執行的動作以 `ERR ATTACKED` 結束，同一刻就開打。
2. 在 AI 得知結果之前，其他動作也都回傳 `ERR ATTACKED`，因為已經送出的呼叫是開打前決定的。
3. 下一次成功時會說明結果，這時只有 [get_status](get_status.zh-TW.md) 和 [get_surroundings](get_surroundings.zh-TW.md) 會成功：

```
- attacked by=zombie fighting=true
- attacked by=zombie,spider killed=zombie n=2 with=stone_sword health=17
```

| 鍵 | 意思 |
|---|---|
| `by` | 一開始是哪些種類的生物 |
| `fighting` | 還在打時是 `true` |
| `killed`、`n` | 殺死的種類；總共超過一隻時寫幾隻 |
| `stopped` | 沒有正常打完的原因：附近已經沒有了是 `gone`，苦力怕爆炸是 `blew_up`，還有 `paused`、`died`，以及 [attack](attack.zh-TW.md#錯誤) 會停下來的原因，例如 `no_effect` |
| `with`、`health` | 和 attack 的回傳內容相同 |
| `fought` | 沒有還手、原本的動作繼續時是 `false` |
| `cost` | 因為太危險而沒打時，估計會損失多少血 |

什麼時候會開打：

- 敵對或中立生物近身打傷玩家。
- 敵對生物正在追玩家，看得到也搆得到，即使還沒打中。在懸崖或熔岩旁邊，等第一下就太遲了。

什麼時候不會：

- 箭、火、摔落等等，因為沒有對象可以打。
- [attack 不打的](attack.zh-TW.md#不打哪些)，以及[很可能會打死玩家的](attack.zh-TW.md#會打死玩家的戰鬥)。原本的動作會繼續，也許就能離開；事件會寫 `fought=false`，每隻只說一次。
- 剛才打不贏的生物，10 秒內不再還手，讓 AI 能用 `goto` 離開。
- 正在執行 `attack` 時，因為它本來就會打所有來攻擊的；還有 `respawn`。

沒有動作在執行、AI 在想下一步時也會還手，但要全部符合：

- 離 AI 上一次呼叫或動作結束不超過 30 秒。實際遊玩時，它最多想了 22 秒。
- AI 沒有暫停。
- 沒有人在操作：沒開著畫面、沒在使用物品，也沒按著走路、跳躍或攻擊的按鍵。

打的時候：

- HUD 顯示 `AI: fighting off zombie (B to stop)`。
- 玩家正探出懸崖邊時（例如在放方塊），會先退回來。
- 在空中時，等落地再打。
- 3 秒都沒有東西進入攻擊範圍，就算打完。

## 畫面上的顯示

玩家在畫面上看得到 AI 正在做什麼。這些都來自模組自己正在做的事，不需要 AI 提供任何資訊。

左上角的 HUD 是一行字：

| 文字 | 什麼時候 |
|---|---|
| `AI: walking to 120,64,-35` | 正在執行動作 |
| `AI: get_surroundings` | AI 正在想下一步，這是它最近用的工具 |
| `AI: fighting off zombie (B to stop)` | 玩家正在[自己還手](#自己還手) |
| `AI: paused (B to resume)` | 玩家[暫停](#暫停)了 AI |
| `AI: off` | AI 無法連線：沒有設定放連線資訊的資料夾，或伺服器沒有啟動，原因寫在記錄檔 |
| 不顯示 | AI 沒在玩：還沒呼叫過工具，或已經 30 秒沒有呼叫 |

## 暫停

玩家按 **B** 暫停或恢復 AI，按住不放只算一次。可以在「按鍵設定」的 Wayfarer 分類改按鍵。

暫停時：

- 除了 `get_status` 以外的工具都回傳 `ERR PAUSED`，什麼都不做。
- 正在執行的動作（例如 `goto`）會在原地停下，戰鬥也一樣。
- 左上角的 HUD 顯示 `AI: paused (B to resume)`。

開著畫面時，B 沒有作用，和原版的按鍵一樣。有三個例外，在那裡按 B 可以暫停，但不能恢復：

- AI 自己會打開的畫面，例如工作台。正在配方手冊的搜尋欄打字時，B 就只是一個字母。
- 原版在床上打開的聊天畫面，[sleep](sleep.zh-TW.md#在床上按鍵) 會用到；聊天欄還沒有字時才有效。
- 死亡畫面和載入畫面，因為 `respawn` 會經過它們。

## 滑鼠

玩家按**左 Alt** 釋放滑鼠，就能去用別的視窗，AI 會繼續玩；再按一次，滑鼠回到遊戲裡。可以在同一個地方改按鍵。

點一下遊戲畫面也能讓滑鼠回到遊戲裡，不過在原版裡，那一下也算攻擊。

## 取消

AI 取消呼叫時（MCP 的 `notifications/cancelled`）：

- 正在執行的動作（例如 `goto`）會在原地停下，下一個 tick 不會再做任何事。
- 還在等遊戲、沒開始的就不會開始。
- 其他工具會馬上回傳結果，沒有東西需要停下。

AI 結束連線或重新連上來時也一樣：舊連線還在做的事一律中止。

如果 AI 沒有結束連線就消失，伺服器要等它重新連上來才會發現。在那之前，正在執行的動作會做到結束，例如 `goto` 會繼續走到目標。

依照 MCP 的規定，每個呼叫都要有自己的 id。如果 id 和還在執行的呼叫相同，就會拒絕，否則執行中的那個會無法取消。

## 共用規則的測試

### PauseGameTest

- 按 B 暫停、再按一次恢復，透過 `get_status` 和 `get_surroundings` 檢查。
- 按住 B 只會暫停一次，不會又恢復。
- 在載入畫面按 B 會暫停，在畫面打開前的那一瞬間按也會。
- 遊戲測試不檢查 HUD 畫出來的樣子；文字內容由單元測試檢查。

### PlayerControlGameTest

- 動作裡有程式錯誤時會結束，呼叫的一方會收到那個例外，玩家可以重新用鍵盤控制，也能開始下一個動作。遊戲照常進行。
- 在開始之前或第一個 tick 之前就取消的動作什麼都不做，而且不用等一個 tick 就能開始下一個。
- 進行到一半取消的動作不會再做任何事，玩家可以重新用鍵盤控制。
- 進行到一半換了輸入的動作會改用新的輸入，結束後玩家可以重新用鍵盤控制。
- 玩家換維度或離開世界時，動作會結束，並回傳這個原因。
- 只有不受死亡影響的動作，例如 `respawn`，在玩家死亡和重生時會繼續。這段時間不能開始別的動作，暫停時它也會結束。
- 遊戲停住不動時，`get_status` 和走到一半的 `goto` 都回傳 `ERR TIMEOUT`，之後也不會繼續走。

### DefenseGameTest

- 玩家挖方塊時有屍殼過來，`break_block` 以 `ERR ATTACKED` 結束；戰鬥中和打完後呼叫 `goto` 也一樣。兩次 `get_status` 都會說明，之後 `goto` 就能用。
- 按 B 會立刻停止戰鬥，玩家可以重新用鍵盤控制。
- 仙人掌和豬布獸打傷玩家時，`break_block` 都不會中斷；回傳內容最後有豬布獸的事件，寫著 `fought=false`。
- 屍殼還手時，`attack` 不會中斷。
- 打不傷無敵的屍殼之後，即使牠再打傷玩家，`goto` 也走得掉。
- 玩家探出地板邊緣時，會退回地板上。
- 呼叫 `get_status` 之後，玩家會殺死來攻擊的屍殼，下一個 `goto` 回傳 `ERR ATTACKED`。
- 暫停時、開著物品欄時、按著走路鍵時，以及最後一次呼叫 30 秒之後，玩家都不會自己還手。

### GetSurroundingsGameTest

- 時段或天氣改變時，下一次 `get_status` 最後會附上事件，接著的 `get_surroundings` 就沒有。

### WearNewsGameTest

- 剩 11 次的頭盔不通知。受傷一次後通知，沒再受傷就不重複；再受傷兩次後只有一行，寫剩 8 次。
- `equip` 把快壞的頭盔換成新的時，回傳內容不會提到舊的那頂，雖然它就在手上。
- 剩 3 次的石鎬拿在手上時通知，用它破壞一格方塊後再通知一次。沒拿在手上的斧頭不通知。

### MouseKeyGameTest

- 按左 Alt 會釋放滑鼠，不會打開畫面或暫停遊戲。
- 再按一次，滑鼠會回到遊戲裡。

### GotoGameTest

- 走到一半按 B，會停下並回傳 `ERR PAUSED`，玩家可以重新用鍵盤控制。
- 取消呼叫時也一樣。
- 走到一半重新連上來後，新的 `goto` 馬上就能用。
