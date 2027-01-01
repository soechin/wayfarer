# 世界裡的標示（`core/marks`）

## TrailTest

地面上沿著剩下路線的線。

| 測試 | 檢查什麼 |
|---|---|
| `theLineBeginsHalfAStepBeforeThePlayer` | 從玩家前方半步開始，再半步就完全顯示；稍微高過地面，在玩家附近每個地方都一樣寬 |
| `itTellsWhereThePlayerSprints` | 玩家會衝刺到哪裡，衝刺的顏色就畫到哪裡，並在半格內變回原來的顏色；用走的就只有原來的顏色 |
| `itEndsAtTheBlockOfTheGoal` | 目標那一格裡沒有線，因為它有自己的標示 |
| `itGoesOnToAGoalFarAwayWithoutFading` | 目標在 60 格外時，每個地方都一樣清楚；直走的地方只分成很少段 |
| `farAwayItFacesThePlayerAndIsWider` | 在玩家附近平放在地上；遠處的側邊和玩家的視線垂直，而且越遠越寬 |
| `itDoesNotTwistWhereItRisesOverTheEyes` | 從眼睛下方上升到眼睛上方時，線的兩側不會對調 |
| `nothingJumpsWhenThePlayerGetsToTheNextStep` | 走到下一步的前後，線上每個地方的深淺都一樣 |
| `itGoesAroundACornerInACurve` | 轉角的線比格子中央更靠內側 |
| `itRisesBeforeAHigherStepAndSinksAfterIt` | 上下一格時，線在邊緣之前或之後改變高度，不會跑進方塊裡 |
| `straightUpItStaysAsWide` | 在梯子上和走過去的路上一樣寬，從梯子底下開始走時也是 |
| `aRoadCanBeginWithTheSamePlaceTwice` | 第一步還在同一個地方也不會出錯 |

## FramesTest

要挖、要放或要使用的方塊的外框。

| 測試 | 檢查什麼 |
|---|---|
| `allSidesOfABlockMakeTwelveLines` | 要挖的方塊會畫出全部的邊，從哪裡看都一樣 |
| `theSidesThatAreSeenAreThoseTowardThePlayer` | 其他外框從正面看是一個方框，從角落上方看是三個面，人在方塊裡時沒有外框 |
| `blocksThatTouchHaveOneFrameTogether` | 不管相鄰或前後相疊，方塊之間都沒有線 |
| `theFrameFollowsTheShapeOfTheBlocks` | 排成 L 形的三個方塊，只在每個轉角有線，其他地方沒有 |
| `blocksThatDoNotTouchHaveAFrameEach` | 只共用一條邊時也一樣，共用的邊只畫一次 |
| `theLinesFaceThePlayerAndLookEquallyWide` | 每條線都和玩家的視線垂直，而且越遠越寬 |
| `theLinesGoPastTheCornersByHalfOfTheirWidth` | 相接的線會組成完整的轉角 |
| `anEdgeThatPointsAtTheEyesIsNotSeen` | 正對著眼睛的邊沒有寬度 |

## LingeringTest

只出現一下子的標示會留多久。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsThereForAMomentStaysForAWhile` | 從出現開始算，顯示 15 個 tick |
| `whatIsThereForLongerGoesAtOnce` | 超過 15 個 tick 的，結束的那個 tick 就消失 |
| `somethingNewIsShownAtOnceAndHasItsOwnTime` | 新的標示會取代還留著的，並重新算 15 個 tick |
| `afterClearingNothingStays` | 暫停或隱藏 HUD 時，還留著的也會消失 |

## OpeningTest

挖掉方塊後那個洞的各個面。淡橘色就畫在這些面上。

| 測試 | 檢查什麼 |
|---|---|
| `twoBlocksBesideEachOtherAreOneHole` | 相鄰的兩個方塊之間沒有面 |
| `withoutBlocksThereIsNoHole` | 沒有要挖的方塊時，什麼都不顯示 |
| `everySideFacesOutward` | 每一面的四個角都在方塊的那一側，順序讓它朝外 |
