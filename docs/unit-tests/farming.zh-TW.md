# 照顧農田（`core/farming`）

## CropTest

`farm` 照顧哪些作物。

| 測試 | 檢查什麼 |
|---|---|
| `aCropIsKnownByItsBlockAndByWhatPlantsIt` | `carrots` 是方塊，`carrot` 是物品；西瓜莖不算 |
| `eachStandsOnItsOwnGround` | 耕地要犁出來；地獄疙瘩種在靈魂沙上，不用犁 |
| `onlyWhatACropDropsIsPickedUp` | 收成的東西、種子和毒馬鈴薯，但不撿西瓜種子和泥土 |

## FieldAreaTest

在哪裡做。

| 測試 | 檢查什麼 |
|---|---|
| `theCropsStandOnTopOfTheGroundBetweenTheCorners` | 兩個角誰先誰後都行；作物比地面高一格 |
| `whoStandsInTheRowAroundTheAreaIsStillBesideIt` | 站在範圍裡，或站在外圍那一圈，不管多高都算；每一邊再遠一格就不算 |
| `aFieldThatIsTooLongIsRefused` | 32 乘 32 可以，多一格就拒絕 |

## WishTest

參數 `plant` 和 `leave_ripe` 是什麼意思。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAnItemOnlyWhatIsHarvestedIsPlantedAgain` | 省略 `plant` 時 |
| `anItemIsPlantedWhereverTheGroundIsEmpty` | 前面有 `minecraft:`，或成熟的作物要留著時也一樣 |
| `noneLeavesTheGroundEmpty` | 什麼都不種，也不補種 |
| `whatAnEarlierCallHasHarvestedGivesWayToWhatIsNamedNowWhenItsSeedsAreGone` | 還有種子，或沒寫要種別的時，照樣補種原本那一種；寫 `none` 時絕不補種 |
| `whatLeavesNothingToDoIsRefused` | 寫了 `leave_ripe`，卻沒有要種的東西 |
| `whatIsNoCropIsRefusedAndACropIsNamedByItsItem` | 寫 `carrots` 時提示寫出 `carrot`；寫別的就列出全部能種的 |

## FieldRulesTest

田裡的每一格要做什麼，以及為什麼有些維持原樣。

| 測試 | 檢查什麼 |
|---|---|
| `onlyARipeCropIsHarvested` | 還沒成熟的繼續長，不管 AI 想種什麼 |
| `ripeCropsStayWhenTheAiWantsSo` | 有寫 `leave_ripe` 時 |
| `whatWasHarvestedIsPlantedAgainAlsoWithAnotherCropNamed` | 種回同一種作物，但寫 `none` 時不種 |
| `farmlandThatHasTurnedBackIsTilledAgain` | 收成過的地方變成泥土時 |
| `theGroundIsTilledAndPlantedForTheCropThatIsNamed` | 耕地直接種，泥土和草地先犁，靈魂沙種地獄疙瘩 |
| `groundForAnotherCropAndPathsAreNoPartOfTheField` | 石頭、泥土小徑，種胡蘿蔔時的靈魂沙，以及種地獄疙瘩時的耕地和泥土 |
| `withoutACropOnlyEmptyFarmlandIsTold` | 泥土，以及長著西瓜莖的耕地都不算 |
| `whatStandsOnTheGroundStays` | 地面適合種時的西瓜莖和罌粟；在石頭上的就不管 |
| `wildGrassGivesWayOnlyWhereSomethingIsPlanted` | 每一種野草，在泥土和耕地上；沒寫 `plant`、在泥土小徑上或太暗時就留著 |
| `whatSomebodyMayWantToKeepIsNoWildGrass` | 例如向日葵、樹苗、蘑菇、落葉、南瓜、雪、地毯和火把 |
| `inTheDarkNothingIsTilledNorPlantedButNetherWart` | 並寫出原因 |
| `whatIsNotLoadedStays` | 並寫出原因 |
| `aCropIsHarvestedOnlyWithRoomForWhatItDrops` | 不需要種子和鋤頭 |
| `plantingTakesOneOfIt` | 不需要鋤頭和空位 |
| `groundIsTilledOnlyForTheSeedsThatAreLeftAfterThePlacesThatAreReady` | 三顆種子、兩格已經可以種：只再犁一格 |
| `tillingTakesAHoeThatIsNotWorthARepairWhenItIsAboutToBreak` | 沒有鋤頭，或只有一把快壞的 |
| `seedsInTheOffHandAreNamedWhenThereAreNoOthers` | 並寫出怎麼拿回來；物品欄裡還有一顆時，就什麼都不缺 |
| `whereThereIsNothingToDoNothingIsMissing` | 還在長的作物 |
| `anAreaWithoutAFieldTellsWhatWasLookedForAndWhereItIs` | 寫出哪個 y 有田，或怎麼找；每種作物要什麼地面 |
| `theNextStepFitsTheReason` | 每種原因有自己的下一步，其他原因用一般的那一句 |
| `whereNoWayLeadsAClosedGateIsNamed` | 有柵欄門和沒有時，各有自己的下一步 |

## FieldTest

一塊田現在的樣子。

| 測試 | 檢查什麼 |
|---|---|
| `whatCanBeDoneIsApartFromWhatIsLeft` | 放不下小麥、只有一顆種子時，只有耕地能種；成熟的小麥和泥土算還沒做完 |
| `groundIsTilledWithMoreSeedsThanThereIsFarmlandWaiting` | 兩顆種子，一格等著種的耕地 |
| `noSeedsAreKeptForFarmlandThatIsGivenUp` | 只有一顆種子時，要兩格耕地都放棄了才會去犁泥土 |
| `theReasonIsWhatIsMissingAndOtherwiseWhatWentWrong` | 各自寫出位置：作物那一格，或要種的地面 |
| `whatIsCarriedIsLookedAtOnceForAllOfAKind` | 三株成熟的小麥只看一次物品欄 |
| `whatStandsOnTheGroundIsNamed` | 寫的是地面上方那一格 |
| `wildGrassGoesFirstWhereSomethingIsTilledOrPlanted` | 在泥土和耕地上；空著的地、花和作物都不算 |
| `groundBelowWildGrassTakesTheSameAsBareGround` | 只有一顆種子時，只有耕地能種；泥土算還沒做完，寫出原因，列的是地面那一格 |
| `placesAreCountedAlsoForOneCrop` | 某一種狀態有幾格，其中某一種作物有幾格 |
| `groundWithSomethingElseOnItIsNotYetAField` | 有作物或有地可以種才是田，長著草的也算；花底下的泥土不是，但也不算什麼都沒有 |

## LanesTest

玩家照什麼順序走過一塊田。

| 測試 | 檢查什麼 |
|---|---|
| `oneLaneGoesUpAndTheNextOneDown` | 9 乘 9，分成一塊一塊的 3 乘 3 |
| `itBeginsInTheCornerWhereThePlayerIs` | 玩家在對面的角落時，全部反過來 |
| `theLanesGoAlongTheLongerSide` | 6 乘 9 |
| `whatIsLeftOverIsAtTheFarEnd` | 一排 4 格，從哪一頭開始都一樣 |
| `aPatchHasTheGroundAroundItsMiddle` | 四個角都算，任何一邊的外面都不算 |
| `whatIsBehindComesWhenNothingIsAheadTheNearestFirst` | 先往前，再回頭做最近的 |

## FarmReportTest

`farm` 回傳的內容。

| 測試 | 檢查什麼 |
|---|---|
| `aFieldThatIsDoneTakesOneLineAndWhatCameOfIt` | 所有的數量、每種作物一行、撿到什麼和還躺著什麼；沒有 `left` 和 `stopped` |
| `aFieldInWhichNothingIsRipeIsNoError` | `growing=` |
| `ripeCropsThatAreToStayAreNotLeft` | `ripe=` |
| `whatStandsOnTheGroundIsToldWithTheNextStep` | `not_empty=` 和位置 |
| `whatIsLeftComesFirstWithItsReasonAndNextStep` | 它的下一步比「地上有別的東西」優先 |
| `afterAStopTheNextStepIsToCallAgain` | 時間到的時候；卡住時用一般的那一句 |
| `whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst` | 第一個原因和它的位置 |
| `whatWasOnlyPickedUpIsToldTogetherWithWhatIsLeft` | 不是錯誤；寫出 `got` 和 `drops`，以及還沒做的、原因和下一步 |
| `groundThatWasOnlyTilledIsSomethingDone` | 只種了東西時也一樣 |
| `anErrorTellsWhatWasDoneBeforeIt` | 暫停的錯誤會寫出收成、種下、犁了幾格，還剩幾格 |
