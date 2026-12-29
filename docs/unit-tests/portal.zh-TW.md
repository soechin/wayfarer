# 穿過傳送門（`core/portal`）

## PortalProgressTest

玩家走進傳送門後，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theWorldOnTheOtherSideLoadsBeforeThePlayerGoesOn` | 先等玩家到另一邊，再等那邊的世界載入 |
| `leavingThePortalOnThisSideEndsIt` | 玩家離開傳送門就馬上結束 |
| `aPortalThatTakesNobodyAwayEndsIt` | 傳送門 30 秒內沒有把玩家送走就結束 |
| `aWorldThatDoesNotLoadEndsIt` | 另一邊的世界 31 秒內沒有載入就結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |
| `aWayThatTakesTooLongEndsSoThatTheRestFitsIntoTheLongestCall` | 走太久時會及時停下，留下的時間夠做完後面的事，合起來不超過一次呼叫的上限；路短時，上限就是兩段時間相加 |
