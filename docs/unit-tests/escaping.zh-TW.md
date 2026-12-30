# 離開熔岩（`core/escaping`）

## EscapeProgressTest

在熔岩裡的玩家接下來要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverIsInLavaLeavesIt` | 只有在熔岩裡的玩家才會動 |
| `whoeverRidesOrFliesDoesNot` | 騎乘、坐船或飛行時不會 |
| `ashoreFirstAndThenAwayFromTheEdge` | 先游上岸，再離開岸邊，然後就結束 |
| `whoeverGetsBackIntoItBeginsAnew` | 途中又掉進熔岩時，重新游上岸 |
| `whoeverDoesNotGetOutGivesUp` | 游了 5 次還是出不去就停止 |
| `withoutAShoreTheyDrinkAndDig` | 沒有岸時，先喝能擋住熔岩的東西，再挖，然後游上岸 |
| `whoeverDigsInVainGivesUp` | 挖了 5 次都沒用就停止；每次挖之前，能喝就再喝 |
| `whereTheShoreIsTooFarTheyDrinkFirst` | 離岸 3 步以上時，先喝一次再游 |
| `whoeverBurnsPoursWaterAndTakesItBack` | 離開岸邊後身上還著火，就倒水再收回來 |
| `whoeverStillBurnsAfterThatWalksIntoWater` | 這樣還沒熄掉就走進水裡，之後就結束 |
| `withoutWaterTheyEatAndThenLookForItAgain` | 走不到水裡就吃東西，每吃完一樣再找一次水，火熄了就停 |
| `theFireTakesOneHealthASecondForFifteenSeconds` | 從最後一次碰到熔岩算起，知道火還會扣多少血 |
| `whatBurnsLongerIsNoReasonToEat` | 過了這段時間還在燒，就不再為了火吃東西 |
| `waterIsNearEnoughIfTheyGetThereAlive` | 血量撐得到水邊，才算來得及 |

## DugEdgeTest

熔岩的坑邊太高、爬不上去時，要挖哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `aWallIsDugForTheWholeBody` | 牆很高時，挖熔岩表面以上的 2 個方塊 |
| `anEdgeOneBlockTooHighIsLowered` | 只高一格時，只挖那一個 |
| `whatIsDugSoonerGoesFirst` | 遠一點但挖得比較快的地方優先 |
| `whatHasToStayIsAWall` | 有方塊不能挖的地方不選 |
| `whatElseHurtsStaysThere` | 會傷人、但不是方塊的東西，在假設挖開的世界裡也還在 |
| `aLowCeilingIsDugOverTheEdge` | 天花板太低時，爬上去的地方連頭上的方塊也挖 |
| `aCeilingRightAboveTheLavaIsDugOnTheWay` | 途中緊貼熔岩的天花板也挖 |
| `whoeverIsAtTheBottomDigsAboveTheSurface` | 在坑底時也一樣，先浮上來 |
| `nothingElseIsRoom` | 更低或更高的方塊、熔岩，還有沒載入的地方都維持原樣 |

## EscapeTriesTest

在熔岩裡的玩家什麼時候找路出去。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverGetsIntoLavaLooksAtOnce` | 一掉進去就馬上找 |
| `withoutAWayTheyLookAgainAfterAWhile` | 沒有路時，等一段時間才再找 |
| `whoeverIsStillInLavaAfterTryingWaitsFromThenOn` | 試過還是出不去時，從那次結束開始等 |
| `bobbingUpDoesNotEndTheWait` | 浮出熔岩到空中又落回去，要繼續等 |
| `whoeverWasOutLooksAtOnce` | 在外面站穩過，再掉進去就馬上找 |
| `whoeverGotOutByThemselvesLooksAtOnceToo` | 剛出來就又掉回去也一樣，從空中掉回去也算 |

## SplashTest

墜落的玩家什麼時候用水桶、怎麼用。

| 測試 | 檢查什麼 |
|---|---|
| `doesNothingWhenTheFallDoesNotHurt` | 不會受傷的墜落不管 |
| `getsReadyUntilTheGroundIsWithinReach` | 先拿好水桶，一搆得到落點就倒 |
| `takesTheWaterBackOnceTheyAreInIt` | 等落地才把水收回來，水不見了就結束 |
| `givesUpWaterThatStaysThere` | 試了 20 次還收不回來，就留著 |
| `triesAsOftenWithTheNextWater` | 下一次墜落又可以試 20 次 |
| `countsTheTriesAlsoWhenTheWaterIsGoneInBetween` | 伺服器每次都把水放回去時，也是試 20 次就結束 |
