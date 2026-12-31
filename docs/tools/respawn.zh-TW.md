# respawn

玩家死亡後讓他重生，等到可以繼續玩時才回傳結果。

沒有參數。

## 回傳內容

```
OK dim=minecraft:overworld pos=8,70,-3 died_dim=minecraft:the_nether died_pos=120,45,-60 died_of=mob killer=piglin hint="call get_status to see what you still have; the rest of what you carried lies at died_pos= in the dimension died_dim=, and disappears after 5 minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension"
```

| 鍵 | 意思 |
|---|---|
| `dim` | 玩家現在所在的維度 |
| `pos` | 玩家現在腳所在的方塊座標 `x,y,z` |
| `died_dim` | 玩家死在哪個維度 |
| `died_pos` | 玩家死在哪裡 |
| `died_of` | [死因](#死因) |
| `killer` | 殺死玩家的生物種類；死於熔岩之類的其他原因時，是玩家當時正在對付的生物。`player` 是別的玩家，`self` 是玩家自己造成的，例如自己點的 TNT。沒有牽涉到誰時不會出現，例如被掉下來的鐵砧砸死，或被發射器的箭射死 |
| `hint` | [身上的東西](#身上的東西)怎麼了：掉在哪裡；死因是 `lava` 或 `out_of_world` 時，說東西沒了 |

## 怎麼重生

### 什麼時候呼叫

AI 從這些地方知道玩家死了：

- `ERR DEAD`，所有會在世界裡做事的工具都會回傳
- [get_status](get_status.zh-TW.md) 的 `health=0`

### 在哪裡重生

由伺服器決定，和原版一樣：

- 上次使用的床或重生錨；床可以用 [sleep](sleep.zh-TW.md)，也可以是玩家自己睡的
- 沒有床或重生錨、被擋住，或重生錨沒有充能時，在世界的重生點

### 身上的東西

- 掉在玩家死亡的地方，也就是 `died_dim` 那個維度的 `died_pos`，還有一部分經驗值。`dim` 是另一個維度時，要先用 [enter_portal](enter_portal.zh-TW.md) 穿過傳送門才回得去。
- 5 分鐘後消失。附近沒有人時，時間不會前進。
- 遊戲規則 `keep_inventory` 開啟時，東西還在玩家身上。

### 死因

`died_of` 可以用來判斷值不值得回去撿東西。它是死亡畫面那則訊息的鍵的簡短寫法，所以可能出現下表以外的值：

| `died_of` | 發生什麼事 |
|---|---|
| `mob`、`arrow`、`explosion` | 被生物打死、射死，或炸死，例如苦力怕。`killer` 可能還在那裡 |
| `lava` | 死在熔岩裡。掉進熔岩的東西也會燒掉，獄髓製的除外 |
| `in_fire`、`on_fire` | 死在火裡，或離開火以後燒死。掉進火裡的東西也會燒掉 |
| `fall`、`fly_into_wall` | 摔死，不論從哪裡摔下來；或用鞘翅撞牆 |
| `drown`、`in_wall`、`starve`、`freeze` | 溺水、卡在方塊裡窒息、餓死、在粉雪裡凍死 |
| `out_of_world` | 掉出世界，身上的東西也一起掉出去 |
| `bad_respawn_point` | 在地獄或終界使用床，或在其他地方使用重生錨，因而爆炸 |
| `generic_kill` | 指令 `kill` |

伺服器沒有說的時候不會出現：

- 遊戲規則 `show_death_messages` 關閉時。這時也沒有 `killer`。
- 玩家死後離開世界，再回來時。

### 沒有用這個工具就重生

AI 呼叫之前，玩家可能就已經重生：自己按了「重生」，或遊戲規則 `immediate_respawn` 開啟，這時不會出現死亡畫面。這個工具會回傳 `NOT_ALLOWED`，而任何工具下一次成功時，最後會多一個[事件](README.zh-TW.md#事件)。玩家還沒重生時，[get_status](get_status.zh-TW.md) 也是這樣說出死因：

```
OK in_world=true dim=minecraft:overworld pos=8,70,-3 health=20 ...
events
- died of=mob killer=piglin dim=minecraft:the_nether pos=120,45,-60 hint="when health=0, call respawn first; call get_status to see what you still have; the rest of what you carried lies at pos= in the dimension dim=, and disappears after 5 minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension"
```

- `of` 和 `killer` 就是回傳內容裡的 `died_of` 和 `killer`，`dim` 和 `pos` 是玩家死在哪裡。`hint` 也相同，只是先叫 AI 用 `respawn`，因為玩家可能還沒重生。
- 只說一次，而且只說最後一次死亡。`respawn` 的回傳內容說過的，就不會再有事件。
- `immediate_respawn` 開啟時，正在執行的動作通常還是以 `ERR DEAD` 結束。如果玩家在同一個 tick 內就重生，則以該動作「玩家重生了」的錯誤結束。

### 等什麼

這個工具做的事和死亡畫面的「重生」按鈕一樣，接著會等：

1. 伺服器讓玩家重生，最多 5 秒
2. 周圍的世界載入。超過 30 秒，原版也會直接讓玩家進去

所以接著馬上就能用 `goto`。

### 死亡畫面

- 死亡畫面的按鈕要等 1 秒才能按，避免誤按。這個工具不等。
- 重生後，滑鼠會回到遊戲裡，和原版一樣。前面是別的視窗時不會。
- 在死亡畫面和接著的載入畫面按 **B**，可以暫停 AI，讓它停下來。要恢復的話，玩家先自己重生，再按一次 B。

## 限制

- **極限模式的世界**：什麼都不做。在那裡遊戲只會讓玩家變成旁觀者到處看，要不要這樣由玩家決定。
- **剛呼叫就暫停**，而且已經通知伺服器時：玩家還是會重生。

## 錯誤

- `NOT_IN_WORLD`：玩家不在世界裡，或重生到一半離開世界。
- `NOT_ALLOWED`
  - 玩家沒有死。可能[沒有用這個工具就重生了](#沒有用這個工具就重生)。
  - 這是極限模式的世界。
- `DEAD`
  - 伺服器 5 秒沒有回應。
  - 玩家重生了，但世界載入前又死一次。
  - AI 取消了呼叫。AI 收不到這個結果。
- `BUSY`：已經有另一個動作在執行。
- `PAUSED`：玩家暫停了 AI，不論是重生之前還是重生到一半。
- `TIMEOUT`
  - 玩家已經復活，但周圍的世界沒有載入。
  - 沒有在最長時間內結束。重生會被取消。

## 測試

### RespawnGameTest

每次回傳的內容都要完全符合預期。

- 在標題畫面回傳 `NOT_IN_WORLD`。
- 玩家活著時回傳 `NOT_ALLOWED`。
- 死在地獄後，`get_status` 顯示 `health=0`，玩家回到主世界的重生點。沒有打開任何畫面，接著馬上呼叫的 `goto` 也走得到。
- 死於熔岩、有名字的屍殼、玩家自己，以及掉下來的鐵砧之後，回傳的內容都說得出來；屍殼說的是種類，不是名字，鐵砧則不算 `killer`。關閉死亡訊息時，`died_of` 和 `killer` 都沒有。
- 玩家還沒重生時，`get_status` 會說出這次死亡，但只說一次；玩家自己重生之後也會說。`respawn` 說出死因時就沒有事件，不論是在同一個回傳內容，還是接下來的 `get_status`。
- 在立即重生的世界，`respawn` 回傳 `NOT_ALLOWED`，下一次 `get_status` 說出這次死亡，再下一次就沒有。
- 在死亡畫面按 B 後回傳 `PAUSED`，再按一次也一樣，玩家不會重生。玩家自己按下「重生」後，再按 B 就會恢復。
- 伺服器沒有回應時回傳 `DEAD`。
- 在極限模式的世界回傳 `NOT_ALLOWED`，玩家不會重生。

### 沒有在遊戲裡檢查

- 世界沒有載入，以及載入時又死一次的情形。什麼時候結束是獨立的規則，由 `RespawnProgressTest` 檢查。
- 重生到一半暫停。`PlayerControlGameTest` 對所有不受死亡影響的動作一起檢查。
- 其他的死因。除了真的掉下來的鐵砧，測試用的是指令 `damage`，產生的訊息和真的發生時一樣。用詞怎麼來的由 `DeathCauseTest` 檢查。
