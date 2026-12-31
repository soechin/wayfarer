# 射擊（`core/shooting`）

## AimTest

怎麼瞄準，箭才會到指定的位置。

| 測試 | 檢查什麼 |
|---|---|
| `getsAnArrowThereNearAndFarUpAndDown` | 照算出來的方向射，箭會經過那個位置，遠近、高低、各個方向都一樣 |
| `takesTheFlattestWay` | 兩條弧線裡選比較低的 |
| `shootsBesideTheMiddleOfWhatIsRightAboveOrBelow` | 目標在正上方或正下方時，瞄準中心旁邊一點 |
| `knowsWhatIsTooFarAway` | 箭到不了的地方，沒有答案 |

## DuelTest

血量夠不夠玩家站著和弓手對射。

| 測試 | 檢查什麼 |
|---|---|
| `eachArcherShootsUntilThePlayerHasKilledIt` | 每個弓手都一直射中，直到牠和排在前面的都死掉，總共再多算一次 |
| `aShotThatHasBegunCounts` | 在下一次射擊前就死掉的弓手，也算射中一次 |
| `whoShootsMoreOftenCostsMore` | 射得越頻繁的弓手，損失的血越多 |
| `whatDoesNotShootCostsNothing` | 沒有弓手就不會損失血量 |

## FlightTest

箭怎麼飛。

| 測試 | 檢查什麼 |
|---|---|
| `leavesTheBowWhereThePlayerLooks` | 一開始往玩家看的方向飛 |
| `movesOnAndThenGetsSlowerAndFalls` | 每個 tick 先前進，再變慢，並且越掉越快 |
| `getsMuchSlowerInWater` | 在水裡會慢很多 |

## MissesTest

什麼時候再射也沒有用。

| 測試 | 檢查什麼 |
|---|---|
| `severalArrowsInARowWithoutAnEffectAreEnough` | 連續 3 支箭都沒有效果就夠了，每個目標分開算 |
| `oneThatHurtsItStartsThatAnew` | 有一支傷到牠，就重新算起 |

## MotionTest

生物怎麼移動，即使用戶端看到的是一跳一跳的。

| 測試 | 檢查什麼 |
|---|---|
| `isEvenAlthoughTheClientShowsItInJumps` | 最近幾個 tick 的平均，就是牠真正的速度，以及一個 tick 前的位置 |
| `standsStillAsLongAsNothingElseIsKnown` | 看到牠的時間還不夠長時，當作站著不動 |

## ShotProgressTest

`shoot` 每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `waitsForEachArrowAndThenShootsAnother` | 每射一支就先等結果，沒中再射下一支 |
| `isOverWhenOneHasHit` | 箭讓目標改變了就馬上結束 |
| `waitsForWhatTheArrowThatSticksChanges` | 箭插住了但目標看起來沒變時會先等，一改變就結束 |
| `anArrowThatChangesNothingHasHitToo` | 過了一秒都沒變，插著的箭也算射中 |
| `anArrowThatIsGoneAgainHasHitToo` | 途中箭不見了（例如被撿走），一樣算射中 |
| `anArrowThatHitsLateCountsWhileTheNextShotIsDue` | 輪到射下一支時箭才插住，就不再射 |
| `whatChangesBeforeTheFirstShotIsNoHit` | 還沒射之前就變了或插著箭，不算射中 |
| `shootsAsManyArrowsAsItMay` | 能射的箭都沒中就結束，而且不超過宣稱的最多 tick 數 |
| `aCallWithTheMostArrowsEndsInTime` | 一次呼叫最多能射幾支，剛好是最長時間內射得完的數量 |
| `givesUpWhenSomethingStaysInTheWay` | 拉滿弓之後又過了 3 秒還不能射，就結束 |
| `waitsLongEnoughForTheFarthestArrow` | 等的時間夠箭飛到 64 格外，不管目標多高 |

## ShotRulesTest

什麼時候不射終界水晶或方塊，以及給 AI 看的文字。

| 測試 | 檢查什麼 |
|---|---|
| `needsABowAndAnArrow` | 沒有弓或箭時，原因和提示會說缺什麼、怎麼取得 |
| `letsACrystalExplodeOnlyFarAway` | 離玩家 12 格以內的終界水晶會拒絕 |
| `letsNoneExplodeBesideWhatIsNotToBeHurt` | 爆炸會傷到不該傷的對象時也拒絕 |
| `leavesTheCrystalsOfPlayersAlone` | 玩家放的也拒絕 |
| `byHandTheDistanceDoesNotMatter` | 徒手打時，就在玩家旁邊也可以；會傷到別人的還是拒絕 |
| `sparesBlocksThatAnArrowBreaksOrLights` | TNT 也拒絕，標靶則可以 |
| `saysThatThereIsNoCrystal` | 附近沒有終界水晶時的文字 |
| `saysThatTheTargetIsGone` | 第一支箭射出去之前目標就不見時的文字 |
| `saysWhyNoArrowGetsThere` | 太遠和被擋住時的文字；被鐵柵欄圍住時會說 `attack` 能拆開 |
| `tellsWhatCameOfIt` | 射中終界水晶、射中方塊，以及一支和好幾支都沒中時的回傳內容，還有箭和沒有箭的都有 |

## ShotTargetTest

AI 可以指定要射什麼。

| 測試 | 檢查什麼 |
|---|---|
| `takesACrystalOrABlock` | 終界水晶（前面有 `minecraft:` 也可以），或方塊的位置 |
| `sendsTheAiToAttackForAMob` | 寫的是生物時，提示會說改用 `attack` |
| `saysWhatIsMissingOrTooMuch` | 兩個都沒寫、兩個都寫，或位置不完整，都會拒絕 |
