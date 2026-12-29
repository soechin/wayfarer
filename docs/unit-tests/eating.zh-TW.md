# 吃喝（`core/eating`）

## EatRulesTest

玩家現在能吃或喝什麼，以及怎麼回報效果。

| 測試 | 檢查什麼 |
|---|---|
| `aHungryPlayerEatsWhatIsAskedFor` | 選中指定的東西，不是別的 |
| `aPlayerWhoIsNotHungryCannotEat` | 玩家不餓時，大部分食物會拒絕 |
| `someThingsCanBeHadAnyTime` | 隨時都能吃的不會拒絕 |
| `whatIsNotCarriedCannotBeEaten` | 拒絕，原因會列出帶著哪些能吃能喝的，每種只寫一次 |
| `whatIsHarmfulIsNotOffered` | 原因不會列出會拒絕的東西；沒有別的可吃時，提示要先去取得 |
| `whatIsNoFoodCannotBeEaten` | 不能吃也不能喝的會拒絕，提示會看玩家有沒有帶著能吃的 |
| `whatCanDoHarmIsRefused` | 可能帶來有害效果的會拒絕，原因會寫出是什麼效果 |
| `hungerIsWorthIt` | 只可能帶來飢餓效果的可以吃 |
| `hungerIsNotNamedAsTheHarm` | 還有其他有害效果時，原因只寫那些 |
| `whatTeleportsIsRefused` | 會傳送玩家的會拒絕 |
| `whatHidesItsEffectIsRefused` | 看不出有什麼效果的會拒絕 |
| `ofSeveralKindsOneMustBeNamed` | 同一種物品有好幾類時，會問是哪一類，不列出有害的 |
| `oneOfSeveralKindsCanBeNamed` | 選中指定的那一類 |
| `theOnlyKindThatIsNotHarmfulNeedNotBeNamed` | 只有一類無害時，就選那一類 |
| `tellsTheEffectsThatCame` | 照固定順序列出新的效果，各附上秒數；身上有別的更久的效果時也一樣 |
| `anEffectCountsAgainWhenItIsLongerOrStronger` | 原本就有的效果，變久或變強時也會列出 |
| `tellsNothingWhenNoEffectCame` | 沒有新的效果時不列 |

## HealRulesTest

身上著火的玩家要吃什麼、喝什麼才能活下來。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverWillLiveEatsWhatFillsMost` | 血量足夠時，吃飽和度最高的食物 |
| `whoeverWillLiveKeepsWhatIsGoodForMore` | 會活下來就留著金蘋果和藥水，靠自然回血才活下來也一樣 |
| `whoeverWouldDieHasWhatIsJustEnough` | 從夠用的裡面挑補得最少的 |
| `whatComesBackByItselfIsNotWhatARemedyGives` | 本來就會自然回復的血量，不算是藥水補的 |
| `somethingOrdinaryGoesFirstIfItIsEnough` | 牛排也救得了時，先吃牛排，不吃金蘋果 |
| `ifNothingIsEnoughWhatGivesMostGoesFirst` | 都不夠時吃補最多的；吃了還不飽的食物暫時不算有補血 |
| `foodThatDoesNotMakeThemFullIsBetterThanNothing` | 但沒有別的東西時還是會吃 |
| `anEffectThatTheyHaveDoesNotCountTwice` | 金蘋果的效果還在時，不會再吃一個；身上有別的效果則沒關係 |
| `inLavaTheyDrinkWhatKeepsItFromHurting` | 在熔岩裡喝抗火藥水，沒有就吃附魔金蘋果；效果還在時不用 |
| `whatIsHarmfulOrCannotBeEatenIsNotForLavaEither` | 有害的、或不是隨時能吃的就不行 |
| `whatDoesNotHelpStaysInTheInventory` | 有害的、對血量沒有幫助的、現在吃不下的，都不吃 |

## EatProgressTest

吃東西時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theKeyIsHeldUntilItIsEaten` | 按下按鍵、按住，伺服器說吃完了就放開 |
| `theRestOfTheAnswerIsWaitedFor` | 等效果也送到之後才算完成 |
| `whatTheServerGivesBackIsNotEaten` | 最後和原本一樣多時，就是沒有吃到 |
| `whatWasEatenBeforeTheFirstBiteDoesNotCount` | 還沒開始吃就聽說吃完了，指的是別的，不算 |
| `thePlayerMaySeemToStopForAMoment` | 晚一點才知道已經吃完時，會繼續等 |
| `aPlayerWhoStopsEndsIt` | 玩家不再吃時結束 |
| `aPlayerWhoCannotStartEndsIt` | 太久沒辦法開始時結束 |
| `aServerThatDoesNotConfirmItEndsIt` | 伺服器沒有確認時結束 |
| `knowsWhetherItIsEaten` | 伺服器說吃完了之後，才算吃完 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |
