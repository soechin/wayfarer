# 給玩家看的文字（`core/hud`）

## HudTextTest

語言檔，玩家看到的文字都在裡面。

| 測試 | 檢查什麼 |
|---|---|
| `everyLanguageHasTheSameTextsAsEnglish` | 每種語言都不缺文字，也沒有多餘的 |
| `theirTextsHaveTheSamePlaces` | 每段文字裡放名稱和數字的位置，數量和英文一樣，順序可以不同 |
| `thereIsATextForEverythingThatTheLineSays` | HUD 的每一種文字都在語言檔裡，也沒有多餘的 |
| `thereIsATextForEveryToolAndNoOther` | 模組的每個工具也一樣 |
| `thereIsATextForEveryErrorThatIsShown` | 每種錯誤也一樣，暫停、被攻擊和碰到熔岩除外 |
| `severalThingsAreListed` | 只有一樣時單獨寫，多樣時照順序列出 |
