# 單元測試

放在 `src/test`，不需要開遊戲，執行 `./gradlew build` 就會跑。每個測試類別只檢查對應類別自己負責的規則。遊戲裡實際發生的事由遊戲測試檢查，寫在各[工具](../tools/README.zh-TW.md)的頁面。

頁面依測試所在的套件來分，每個測試用一行寫出它檢查什麼。

| 頁面 | 測試在 |
|---|---|
| [走路](nav.zh-TW.md) | `core/nav` |
| [穿過門](going.zh-TW.md) | `core/going` |
| [世界裡的標示](marks.zh-TW.md) | `core/marks` |
| [破壞方塊](breaking.zh-TW.md) | `core/breaking` |
| [開路](road.zh-TW.md) | `core/road` |
| [挖礦和砍樹](mining.zh-TW.md) | `core/mining` |
| [放置方塊](placing.zh-TW.md) | `core/placing` |
| [蓋建築](building.zh-TW.md) | `core/building` |
| [照顧農田](farming.zh-TW.md) | `core/farming` |
| [檔案裡的設計](designs.zh-TW.md) | `core/designs`、`notes` |
| [合成](crafting.zh-TW.md) | `core/crafting` |
| [熔煉](smelting.zh-TW.md) | `core/smelting` |
| [釀造](brewing.zh-TW.md) | `core/brewing` |
| [使用儲物箱](storing.zh-TW.md) | `core/storing` |
| [附魔](enchanting.zh-TW.md) | `core/enchanting` |
| [修理](repairing.zh-TW.md) | `core/repairing` |
| [切石頭](cutting.zh-TW.md) | `core/cutting` |
| [交易](trading.zh-TW.md) | `core/trading` |
| [穿脫裝備](equipping.zh-TW.md) | `core/equipping` |
| [選擇哪一疊、東西到了哪裡](items.zh-TW.md) | `core/items` |
| [丟東西](dropping.zh-TW.md) | `core/dropping` |
| [使用物品](using.zh-TW.md) | `core/using` |
| [切換方塊](switching.zh-TW.md) | `core/switching` |
| [牽動物進圍欄](penning.zh-TW.md) | `core/penning` |
| [釣魚](fishing.zh-TW.md) | `core/fishing` |
| [攻擊](attacking.zh-TW.md) | `core/attacking` |
| [射擊](shooting.zh-TW.md) | `core/shooting` |
| [離開熔岩](escaping.zh-TW.md) | `core/escaping` |
| [吃喝](eating.zh-TW.md) | `core/eating` |
| [睡覺](sleeping.zh-TW.md) | `core/sleeping` |
| [重生](respawning.zh-TW.md) | `core/respawning` |
| [穿過傳送門](portal.zh-TW.md) | `core/portal` |
| [坐船](sailing.zh-TW.md) | `core/sailing` |
| [用過的地點](places.zh-TW.md) | `core/places` |
| [筆記](notes.zh-TW.md) | `core/notes`、`notes` |
| [告示牌和書](writing.zh-TW.md) | `core/writing` |
| [觀察](observe.zh-TW.md) | `core/observe` |
| [拍照](picturing.zh-TW.md) | `core/picturing` |
| [其他玩家](others.zh-TW.md) | `core/others` |
| [聊天](chatting.zh-TW.md) | `core/chatting` |
| [回傳內容](result.zh-TW.md) | `core/result` |
| [控制與暫停](control.zh-TW.md) | `core/control` |
| [給玩家看的文字](hud.zh-TW.md) | `core/hud` |
| [MCP 伺服器](mcp.zh-TW.md) | `mcp` |
| [Designer](designer.zh-TW.md) | `designer/tests` |
