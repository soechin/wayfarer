# 開路（`core/road`）

## NaturalBlocksTest

開路時哪些方塊可以自己挖。

| 測試 | 檢查什麼 |
|---|---|
| `whatPlayersBuildWithIsNotNatural` | 石頭在表上；鵝卵石、木材、黑曜石和鐵原礦方塊不在 |

## TimberTest

怎麼分辨樹和用原木蓋的房子。

| 測試 | 檢查什麼 |
|---|---|
| `logsAreOfTreesWhenLeavesGrowOnThemAndNothingBuiltTouchesThem` | 沒有樹葉，或其中一塊碰到人蓋的東西，就可能是建築的一部分，原因會寫出是哪一種 |
| `whatTheWorldMakesAndWhatNobodyBumpsIntoIsNoSignOfABuilding` | 木材、玻璃和門表示有房子；泥土、樹葉、蜂窩、可可豆莢和火把不表示 |

## FloorBlocksTest

開路時會放哪些方塊。

| 測試 | 檢查什麼 |
|---|---|
| `onTheGroundTheNaturalOnesComeFirst` | 在地面上，天然的方塊排在兩種不是天然的前面，而且一種都沒少 |
| `whatTheFireballOfAGhastDestroysHangsOnlyWithoutAnyOther` | 懸空的地板，泥土和地獄石排在最後兩個 |
| `aBlockIsLikeWhatItDrops` | 鵝卵石算跟石頭同樣，泥土算跟草地同樣，閃長岩跟自己同樣 |

## FlooringTest

開路時要放其中哪一種；`mine` 補自己挖的洞時也一樣。

| 測試 | 檢查什麼 |
|---|---|
| `onTheGroundTheSameAsBelowComesFirst` | 下面是深板岩時用深板岩碎石，不管旁邊是什麼 |
| `thenTheSameAsBeside` | 沒有的話，旁邊是草地就用泥土 |
| `thenAnyNaturalOne` | 兩種都沒有時，凝灰岩排在鵝卵石前面 |
| `thenWhatIsLeft` | 沒有別的時放鵝卵石，不放木材 |
| `withoutAFittingBlockThereIsNone` | 不放木材和礫石 |
| `overADeepDropTheFirstOfAllIsPlaced` | 下方深到會摔傷時，鵝卵石排在跟旁邊同樣的泥土前面 |
| `overAPitItIsAsOnTheGround` | 下方是 2 格深的坑時，仍然用泥土 |
| `overLavaTheFirstOfAllIsPlaced` | 熔岩上方用鵝卵石 |
| `overWaterTheFirstOfAllIsPlaced` | 水上方用鵝卵石 |

## HelperBlocksTest

只為了站上去而放、之後會拿掉的，要用哪一種方塊。

| 測試 | 檢查什麼 |
|---|---|
| `allKindsCountTogether` | 玩家放得出幾塊，不分種類 |
| `whatIsGoneTheSoonestIsTaken` | 鵝卵石、原木和泥土之中用泥土；沒有泥土就用原木 |
| `ofTwoThatTakeEquallyLongTheFirstIsTaken` | 鵝卵石和安山岩一樣久，用排在前面的鵝卵石 |
| `whatCannotBeSparedIsNotTaken` | 別處要用的泥土不動，沒有別的時也一樣 |
| `withoutAFittingBlockThereIsNone` | 不放木材 |

## DarknessTest

開路時哪裡要插火把。

| 測試 | 檢查什麼 |
|---|---|
| `aPlaceWithoutAnyLightNeedsATorch` | 沒有日光，也沒有方塊的光時，要插 |
| `theFaintestLightOfABlockIsEnough` | 還有另一支火把最後一點光時，不插 |
| `whereDaylightGetsToThereIsNone` | 有一點日光時，也不插 |
| `inTheNetherThereIsNone` | 在地獄也不插，因為那裡會生怪的方塊亮度上限比火把還高 |

## CaveInTest

一塊接一塊挖的時候，周圍會發生什麼事。

| 測試 | 檢查什麼 |
|---|---|
| `allTheGravelAboveComesDown` | 正上方的礫石會全部落下，直到第一個不會掉的方塊為止 |
| `gravelThatFloatsBesideItComesDownWithItsNeighbors` | 旁邊的礫石底下是空氣或液體時會落下，並帶動隔壁懸空的礫石；底下是石頭就不會 |
| `itIsTheSameFarFromTheOrigin` | 在 12,0,-12 挖一塊時，旁邊懸空的礫石也會落下 |
| `doesNotLookFarToTheSide` | 玩家搆得到的懸空礫石要算，20 格外的不算 |
| `nothingComesDownTwice` | 已經落下的，或一開始就當作不在的，不會再落下一次 |
| `aFluidInOrOnAnySideOfTheBlockFlows` | 方塊裡面或六面任一面有水或熔岩，就會流出來 |
| `aFluidOnOrBesideWhatComesDownFlowsButNotFromBelow` | 落下的礫石上面或旁邊有液體也會流出來；在那塊礫石下面的不會 |
| `aBlockIsQuietWithoutAnythingLooseInOrAroundIt` | 礫石本身，和旁邊有礫石的方塊，都要另外處理；其他方塊不管別處挖掉什麼，結果都一樣 |

## DiggingTest

一步走不走得成、要挖掉哪些方塊，以及成本是多少。

| 測試 | 檢查什麼 |
|---|---|
| `whereNothingIsInTheWayItOnlyWalks` | 空地上不用挖，也不算挖的時間 |
| `theWalkTakesAsLongAsForGoto` | 上一格、走平、下一格的走路時間都跟 `goto` 算的一樣 |
| `digsTheRoomForTheBodyFromTheTopDown` | 走平的時候先挖頭的高度，再挖腳的高度；本來就空的不列 |
| `onTheWayUpItDigsAboveTheHeadFirst` | 往上一格時，先挖玩家自己頭頂要跳的空間 |
| `onTheWayDownItDigsRoomForTheBodyAtTheHeightOfTheStart` | 往下一格時，身體在原本的高度也要過得去，所以要挖三塊 |
| `aPartialFloorIsKept` | 靈魂砂拿來站，不挖掉；它上面要多留一格空間 |
| `goesUpAndDownAsFarAsAJump` | 站在完整方塊上時，可以上一格、走平、下一格 |
| `whatIsWithinAJumpDependsOnTheHeightOfTheFeet` | 站在靈魂砂上時，高度是往上 1.125、往上 0.125 和往下 0.875 |
| `goesDownOntoAPartialFloorAsFarAsAJump` | 可以往下 1.125 格，走到靈魂砂上 |
| `theLowSideOfStairsIsHalfABlockLower` | 從半磚走得上高一格、低的那側朝向自己的樓梯；從樓梯背面就上不去 |
| `aPartialFloorCanBeTooHighForAJump` | 靈魂砂的頂面高了 1.875 格時上不去 |
| `doesNotStepOffALedgeThatItCannotClimbAgain` | 不會往下走 2 格，因為走不回來 |
| `doesNotStepUpFromFarmlandThatTheWayBackWouldTrample` | 不從耕地往上走一格，因為 `goto` 不會再往下踩回耕地；高度差不多的地方可以走 |
| `withoutAFloorAndWithoutBlocksThereIsNoStep` | 下面是空氣、身上又沒有方塊時不能走過去，原因也會這樣寫 |
| `placesAFloorOnceTheRoomIsDug` | 有方塊可放就能走：先挖出空間，再放地板 |
| `aPlaceThatGetsAFloorNeedsAllOfItsSides` | 懸空的地方要 4 塊，地板 1 塊加旁邊 3 塊；只有 3 塊就不能走 |
| `ontoAFloorItGoesWithTooFewBlocksForTheSides` | 本來就有地板的地方，旁邊要 3 塊而身上只有 1 塊也能走 |
| `aPlaceThatGetsItsFloorOnTheWayHasSteps` | 起步的地方可以是前一步才會放好地板的地方 |
| `gravelOverOpenSpaceIsNoFloorWhereItDigs` | 石頭上的礫石是地面；懸空的礫石在要挖旁邊的方塊時不算，原因是它會掉下來；只是走過去則可以 |
| `stoneOverOpenSpaceIsAFloor` | 懸空的石頭在挖旁邊的方塊時仍然算地面 |
| `aPlaceWithoutAFloorHasNoSteps` | 原本的地面不見了，就哪裡都走不了 |
| `leavesOutTheColumnsThatAreNotAllowed` | 不會走到搜尋範圍以外的位置 |
| `doesNotDigWhereTheWorldIsNotLoaded` | 還沒載入的地方不能走，原因也會這樣寫 |
| `doesNotDigWhatAPlayerMayHaveBuilt` | 木材不挖；不能挖的每一種情況，都會記下各自的原因 |
| `doesNotDigWhatThePlayerCannotBreak` | 玩家挖不動或要挖太久的方塊也一樣；基岩這種又不是天然方塊的，原因寫挖不動 |
| `doesNotLetAFluidOut` | 熔岩旁邊的方塊也一樣 |
| `doesNotLetAnythingFallOnThePlayer` | 頭頂的方塊上面有礫石時也一樣 |
| `whatFallsOnThePlayerDependsOnWhereTheyDigFrom` | 上面有礫石的方塊，從旁邊可以挖，從正下方不行 |
| `whatComesDownBesideTheWayDoesNotMatter` | 掉在路旁邊的鐵砧不加成本 |
| `doesNotTakeTheFloorFromUnderThePlayer` | 挖掉後會讓玩家腳下的礫石落下的方塊也一樣 |
| `whatComesDownInTheWayMustBeAllowedToGoToo` | 鐵砧下面的石頭不挖，因為鐵砧會落下來擋路 |
| `whatIsLooseAboveAPlaceIsGoneWhenThePlayerGetsThere` | 從還沒挖開的地方起步時，那裡上面的礫石不算，因為前一步就會挖掉 |
| `whatFloatsInAPlaceIsGoneToo` | 懸在那個地方裡面的礫石也不算 |
| `aBlockThatTakesLongerCostsMore` | 多挖 7 個 tick，成本就多 7 |
| `eachBlockThatComesDownCostsMoreThanOneThatIsThereAlready` | 上面每多一塊礫石都加一樣多，而且比原本就在那裡的方塊貴 |
| `aFloorThatSomebodyCanStandOnCostsMore` | 上面有兩格空間的方塊，挖掉的成本比岩石裡面的高 |
| `aFloorInTheRoomAboveAnotherOneCostsMore` | 放地板的地方離下面能站的地面不到三格空間時，成本也比較高 |
| `doesNotStepIntoDragonsBreathButOutOfIt` | 不會走進龍之吐息，走在地上或挖過去都一樣；已經在裡面的玩家走得出來 |
| `goesOverAFloorThatBurnsButDownFromItOnlyWithHealthToSpare` | 路會經過岩漿塊，但比較花時間；血夠才會從岩漿塊往下走 |
| `whatMustStayInTheRoomAtATargetKeepsEveryRoadFromIt` | 目標那一格裡不是天然的或挖不掉的方塊，會說出最低的那一塊；水和岩漿、不滿一格的地面、還沒載入的都不算 |

## PavingTest

要放哪些方塊當地板，以及旁邊要不要放。

| 測試 | 檢查什麼 |
|---|---|
| `placesAFloorBesideTheOneThePlayerStandsOn` | 走平時放一塊，在玩家腳下那塊的旁邊 |
| `onTheWayUpItFirstPlacesABlockToPlaceTheFloorAgainst` | 往上一格、下面是空的時放兩塊，先放下面那塊；下面已經有方塊就只放上面的 |
| `placesNoFloorOnTheWayDown` | 往下一格時不放，就算下面有完整方塊也一樣 |
| `fromAPartialBlockItPlacesAFloorOnlyOnTopOfAFullOne` | 站在靈魂砂上時，懸空的地方放不了，下面是石頭就可以 |
| `placesAFloorIntoAStillFluidButNotIntoAFlowingOne` | 靜止的熔岩可以直接放下去；流動的不行，並記下原因 |
| `placesNoFloorWhereSomethingElseIs` | 有火把的地方不放，原因也不會寫成液體 |
| `placesNothingBesideAFloorThatWouldFallThen` | 站在懸空的礫石上時什麼都不放，地板和旁邊都一樣 |
| `eachSideWithADeepDropGetsABlock` | 站在空中的一塊方塊上時四邊都要放；下面一格就是地面的那邊不用 |
| `aSideWithSomethingThatHurtsGetsABlock` | 平地上只有熔岩那一邊要放 |
| `besideAWallItNeedsNone` | 有牆擋著、不會掉下去的那邊不用放 |
| `aBridgeOverStillWaterGetsSidesButABeachDoesNot` | 站在湖面的方塊上時，有水的每一邊都要放；腳下那塊的下面就是地面時（像岸邊）不用 |
| `aBridgeHigherAboveTheWaterGetsSidesAsWell` | 水面再低兩格也一樣要放 |
| `aSideWhereNoBlockCanBePlacedGetsNone` | 旁邊是流動的熔岩時不放 |
| `onAPartialBlockItCannotPlaceTheSides` | 站在懸空的靈魂砂上時，四邊都放不了 |
| `withoutBlocksThereAreNoSides` | 身上沒有方塊時也都不放 |

## StepTest

搜尋時一步算多少成本，以及哪些方塊跟它有關。

| 測試 | 檢查什麼 |
|---|---|
| `besideDangerOnlyTheWalkCountsForMore` | 旁邊有危險時，只有走路的時間會乘上倍數，挖的時間不變 |
| `whatIsDugAndPlacedMattersAndTheFloorItLeadsTo` | 跟一步有關的方塊，是它要挖和要放的，加上它走到的位置和那下面一格 |

## CorridorTest

路可以經過哪些位置（只看 x 和 z，不管高度）。

| 測試 | 檢查什麼 |
|---|---|
| `followsTheStraightLineOneBlockToASideAtATime` | 往斜對角的直線會經過哪些位置，往反方向也一樣 |
| `isAsWideAsItsRadiusOnEachSide` | 左右和兩端外 4 格以內算在裡面，5 格就不算 |
| `endsAfterItsLength` | 直線很長時只算開頭那一段 |
| `leadsFromOneEndOfTheWorldToTheOther` | 座標在世界邊緣時不會溢位 |

## SlopeTest

長的路怎麼維持合理的高度。

| 測試 | 檢查什麼 |
|---|---|
| `nearTheSlopeAStepCostsNoMore` | 離直線斜坡上下 4 格以內不加成本 |
| `eachBlockFartherOffCostsMore` | 超出的每一格都加一樣多，上下都算 |
| `theSlopeEndsWhereThePlayerSetOutAndAtTheTarget` | 到了目標就看目標的高度，在起點後面就看起點的高度 |
| `aSteepWayMayWindAtAnyHeight` | 每上下一格的水平距離不到 2 格時，什麼高度都不加成本 |
| `thereIsNoneForAPlayerWhoSetOutAtTheTarget` | 玩家就是從目標出發時，離開之後什麼高度都不加成本 |

## TripTest

去目標的路上要記住什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsLeftIsTheLongerOfTheWayToTheSideAndTheWayUpOrDown` | 剩下的步數是水平要走的步數；高度差比較大時算高度差，上下都一樣 |
| `aPlaceAboveOrBelowTheTargetCountsForMoreThanOneAtItsHeight` | 剩下的路算成走路時間的兩倍，每高或低一格，再加上往上或往下一步多花的時間 |
| `remembersHowCloseItHasCome` | 繞路時，曾經最接近目標的距離不會變 |

## TrailTest

一條很長的路上，哪些位置跟某些方塊有關。

| 測試 | 檢查什麼 |
|---|---|
| `findsEveryPlaceForWhichABlockMatters` | 路在小房間裡繞來繞去（隨機，種子固定），長度到 1000 個位置為止都一個不漏，而且從最後一個往回排 |
| `leavesOutWhatIsSomewhereElse` | 在 1000 個位置的直路上，旁邊的方塊找不到任何位置，路中間的方塊最多找到 10 個 |
| `severalGoOnFromTheSamePlace` | 從同一個位置分出去的兩條路，不會找到對方的位置 |

## RoadSearchTest

選哪一條路，以及為什麼沒有路。

| 測試 | 檢查什麼 |
|---|---|
| `walksStraightWhereItCan` | 平地上直走，不挖 |
| `digsStraightThroughRock` | 在岩石裡一直往前挖 |
| `walksAroundWhatTakesLongerToDigThrough` | 1 格厚的牆直接挖過去，5 格厚的繞過去 |
| `goesAroundWhatItMustNotDig` | 在岩石裡遇到木材會繞開 |
| `turnsOnlyOnceOnTheWayToACorner` | 目標在南邊 5 格、東邊 5 格時，只轉一次彎 |
| `goesOnInTheDirectionItCameFrom` | 兩條路一樣好時，選沿著上一步方向的那條 |
| `keepsAwayFromWhatHurts` | 會繞開熔岩旁邊 |
| `putsOutTheFiresInTheWayInsteadOfLeadingAroundThem` | 空地上的一團火，以及兩道牆之間連續的三團，都會直接打熄，不繞路，也不爬牆 |
| `staysNearTheSlopeFromWhereThePlayerSetOut` | 從很高的地方出發的玩家會走上高台；從這裡出發的留在平地 |
| `doesNotCutThroughItselfOnTheWayUp` | 在岩石裡直直往上時，上下重疊的地方至少差 4 格 |
| `doesNotPlaceItsFloorIntoTheRoomOfAPlaceBefore` | 2×2 的直井上不去，因為繞一圈之後放的方塊會擋住起點；2×3 就可以 |
| `walksAroundASmallGap` | 3×3 的洞會繞過去，就算有方塊可以搭過去 |
| `bridgesAGapWithAllTheBlocksItNeedsOrNotAtAll` | 要 12 塊才過得去的缺口，有 12 塊就搭過去；只有 11 塊就沒有路，並寫明原因 |
| `countsNoSideWhereThePlaceBeforeHasItsRoom` | 在空中往上兩步要 12 塊，玩家剛剛站的地方不算在內 |
| `walksBesideADropWithTooFewBlocksForTheSides` | 本來就有的窄脊，身上只有 2 塊方塊也走得過去 |
| `lavaBelowABridgeWithBlocksOnBothSidesIsNoDanger` | 2 格寬的熔岩湖會直接搭橋過去，不繞路；越過熔岩海、目標比較高時，橋不會為了離熔岩遠一點而往上搭 |
| `doesNotLeadOutIntoTheAirHighAboveTheTarget` | 在山旁邊時，目標一樣高就搭橋過去；目標低很多就從山裡挖下去 |
| `crossesAShaftHighAboveTheTarget` | 路上遇到 2 格寬的深洞會搭橋過去，就算目標在很下面 |
| `overASeaOfLavaItStaysAtTheHeightOfTheTarget` | 熔岩海看不到對岸時，橋停在跟目標一樣高的地方；目標跟岸邊一樣低，或比岸邊高 4 格、但近到這一段就走得到時，都一樣 |
| `getsDownFromACliffBeforeItLeadsOutOnABridge` | 從熔岩海邊 6 格高的懸崖出發時，會先往下挖到跟目標一樣高 |
| `leadsOutOnABridgeAboveTheTargetWhenThereIsNoOtherWay` | 同樣的懸崖改用不能挖的木材蓋成時，會從崖頂直接搭橋出去 |
| `staysLowWhenEveryBridgeIsAboveTheTarget` | 目標比熔岩海上最低的橋還低 1 格時，會走最低的那座橋，不會為了離熔岩遠一點而墊高 |
| `looksForNoHigherBridgeOnceOneLeadsOnAboveTheTarget` | 在同樣的熔岩海上，每座橋都比目標高時，看過的位置不到上限的一半就找完了 |
| `bridgesOverAWallInTheSeaThatItCannotGoAround` | 一道橫過整片海、比橋高 2 格的木板牆，會用一座跟牆一樣高的橋跨過去 |
| `doesNotClimbToALedgeFartherAboveTheTargetThanTheBridge` | 從比目標高很多的木材懸崖出發時，會搭一座跟懸崖一樣高的橋出去，不會爬到海上高出 16 格的岩架 |
| `doesNotDigUnderTheSeaFartherBelowTheTargetThanTheBridgeIsAbove` | 熔岩海底下有岩石時，會走比目標高 1 格的橋，不會挖比目標低 11 格以上的隧道 |
| `ratherEndsOnFirmGroundThanOnABridgeOfTheSameHeight` | 直線旁邊的海上有一塊岩石時，會停在岩石上，不會停在先找到、一樣高的橋上 |
| `getsRightAboveAndBelowTheStart` | 起點正上方和正下方 3 格的地方都有路 |
| `doesNotDigItsOwnFloorAwayToGetRightBelowTheStart` | 站在完整方塊上時，到不了正下方 2 格；站在靈魂砂上就可以，因為地面高了一格 |
| `turnsBeforeItIsRightBelowTheTarget` | 目標在前方 4 格、往上 5 格時不會一直直走，那樣會挖掉目標的地面 |
| `doesNotGoOnFromWhereTheTargetNeedsTheFloorForItsRoom` | 目標在前方 1 格、往下 2 格，而且一側是木板時，會從另一側找到路，不會從目標正上方那一格走過去，因為那一格的地面要挖掉，目標才站得下 |
| `findsOnlyTheNextPartOfALongRoad` | 目標很遠時，找到近了 24 步的地方就結束 |
| `onADetourItGoesOnPastTheClosestPlaceSoFar` | 玩家之前到過更近的地方時，24 步從那裡算起 |
| `staysInTheCorridor` | 要往旁邊 6 格才繞得過的牆，範圍加寬才找得到路 |
| `theStartMustBeAPlaceToStand` | 起點在半空中時，錯誤會寫明是起點站不住 |
| `withoutAWayItTellsHowFarItGotAndWhatIsInTheWay` | 被木材牆擋住時，會寫出牆前面的位置、擋路的不是天然方塊，以及身上沒有方塊可以墊高翻過去 |
| `givesUpAfterTheSearchLimit` | 搜尋到上限時，原因是到了上限，不會寫成沒有路 |
| `canBeDoneInPortions` | 只看一個地方時還沒有結果；分次做完的路跟一次做完的一樣 |
| `whatItDugCanBeWalkedThereAndBack` | 岩石裡有洞穴、熔岩和木材；路挖好之後，`goto` 的找路來回都走得通 |
| `namesThePlaceNearTheTargetThatWillDoWhenNoRoadLeadsToTheTargetItself` | 礦石上方第二格或上方那格旁邊有熔岩、上面壓著木材，或底下沒有地板時，如果到附近就好，會寫出礦石旁邊的位置；有路到礦石那一格時就不寫 |

## WideningSearchTest

什麼時候往更旁邊找。

| 測試 | 檢查什麼 |
|---|---|
| `looksFartherToTheSideOnlyWithoutAWay` | 空地上用最窄的範圍就夠；牆很寬時，到第三種寬度才找到繞過去的路 |
| `withoutAnyWayItAnswersForTheWidestCorridor` | 沒有路時，最近的位置是只有最寬的範圍才到得了的那個 |
| `doesNotMoveOnToTheNextBeforeOneIsDone` | 分次搜尋找到的路，跟一次找完的一樣 |

## RoadPlanTest

找到路之後，下一步做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `walksTheStepsBeforeTheFirstOneToDig` | 先走到需要挖的地方為止，從路的中間開始也一樣 |
| `digsOneBlockWhereTheStepBegins` | 到了要挖的那一步，就從上面開始一塊一塊挖 |
| `digsWhatHasComeDownAgain` | 後來才落到路上的礫石也會挖掉 |
| `walksToTheEndWhenNothingIsLeftToDig` | 沒有東西要挖時，把整條路走完 |
| `usesOnlyTheBeginningOfARoad` | 12 步的路只用前 8 步 |
| `onADetourItUsesTheRoadUntilItIsNearerThanEver` | 之前到過更近的地方時，會超過 8 步繼續走，直到比那裡更近，分兩次走 |
| `looksAgainWhenAStepIsNotPossibleAnyMore` | 地面不見時要重新找路 |
| `looksAgainWhenDragonsBreathComesOntoTheRoad` | 路上出現龍之吐息時也一樣 |
| `looksAgainWhenThePlayerIsAwayFromOrAtTheEndOfTheRoad` | 玩家離開了路，或已經走完時也一樣 |
| `whoLeanedOutToPlaceABlockWalksBackOntoTheRoad` | 玩家就在路旁邊時走回路上；要挖或要放方塊才回得去的地方不走 |
| `placesTheFloorAfterTheDigging` | 先挖掉擋路的方塊，再放它下面的地板 |
| `walksAsFarAsThereIsAFloor` | 走到缺地板的前一格為止 |
| `placesTheFloorAheadAfterTheOtherSides` | 橋的起點先放另外三邊，最後才放下一格的地板 |
| `placesWhatItSeesFromTheMiddleBeforeItLeansOut` | 在橋的盡頭，先放能靠著旁邊方塊放的兩側，最後才放要探身出去的那一塊 |
| `aBlockBelowIsSeenFromTheMiddleToo` | 下面有方塊可以靠著放的那一側也一樣先放，例如淺淺的水池 |
| `digsThePlantsThatHideWhereToPlace` | 放方塊前，先挖掉玩家所在的位置和探身出去的位置上的植物 |
| `placesTheBlockWhenAPlantCannotBeDug` | 植物挖不掉時，還是會試著放方塊 |
| `placesTheBlockIntoGrass` | 要放方塊的那一格有草時不用挖，方塊會直接取代它 |
| `keepsThePartialBlockItStandsOn` | 玩家腳下的靈魂砂不會被當成植物先挖掉 |
| `aWalkStopsWhereTheSidesNeedBlocks` | 走到第一個旁邊會掉下去的地方就停，在那裡放方塊 |
| `placesTheSidesAtTheEndOfTheRoad` | 最後一格的旁邊也要放 |
| `withoutBlocksItWalksOnBesideADrop` | 沒有方塊時直接走過這些地方 |
| `whatIsLeftToDigIsWhatIsStillThere` | 用來顯示：計畫要挖、現在還在的方塊，以及在它們之前走得到的步數；人在路旁時列出全部的方塊，但沒有步數 |
| `whatIsLeftToPlaceIsWhatIsNotThereYetAndEachPlaceOnce` | 用來顯示：計畫要放、現在還沒有方塊的地方，包括玩家所在位置的兩側，以及在它們之前走得到的步數 |
| `sidesThatWillNotBePlacedAreNotLeft` | 用來顯示：旁邊放不了方塊的地方不列出，身上沒有方塊時全都不列出；走得到的步數不會因此中斷 |
| `knowsThePlaceBefore` | 說得出某個位置的前一個位置；起點沒有前一個 |

## CallTimeTest

一次呼叫做多久。

| 測試 | 檢查什麼 |
|---|---|
| `nothingIsBegunOnceTheTimeForWorkIsUp` | 工作時間的最後一個 tick 起，不再開始新的事 |
| `whatWouldTakeLongerThanAllIsNotBegunAndNothingAfterIt` | 剩下的時間不夠做完的事不會開始，之後的也不會 |
| `theLastTickIsTold` | 只有全部的最後一個 tick 會說是最後；也會算經過了幾個 tick |
| `whenSomethingHasHappenedNothingMoreIsBegun` | 該收尾時就沒有時間再開始別的，但呼叫會繼續到整理好為止 |

## CallProgressTest

由許多小事組成的一次呼叫做到哪裡了。

| 測試 | 檢查什麼 |
|---|---|
| `itTakesItsTimeFromTheCall` | 會說哪個 tick 是最後一個、剩下的時間夠不夠做一件事，跟 `CallTime` 一樣 |
| `itIsStuckWhenOneThingAfterAnotherGoesWrong` | 連續失敗三次就算卡住；中間成功一次就重新算 |
| `itWindsUpWhenSomethingHasHappened` | 一件接一件做的工作也一樣 |

## RoadProgressTest

還沒到目標時，什麼時候該結束，以及路是不是本來就能走。

| 測試 | 檢查什麼 |
|---|---|
| `beginsNothingNewOnceItsTimeIsUp` | 工作時間一到，就不再開始新的動作 |
| `whatIsGoingOnThenHasUntilTheLastTick` | 只有真正的最後一個 tick 才算最後 |
| `isOverBeforeTheWayBackIsTooLongForAWalk` | 離起點的直線距離超過 56 格就結束，高度不算 |
| `aWayWasOpenWhenThePlayerHasWalkedAllOfItWithoutBuilding` | 只有到達目標、什麼都沒挖沒放，而且不是一開始就在目標上，才算本來就能走 |
| `isStuckWhenSeveralThingsWentWrong` | 出 3 次差錯就停，2 次還不停 |
| `onlyGettingNearerThanEverMakesUpForWhatWentWrong` | 回到之前到過的地方，差錯次數不會歸零；再往前一步才會 |
| `theRoadCanEndNearTheTarget` | 改成開到目標附近的另一個地方，之後就只認那個地方 |
| `isOverWhenSomethingHasHappened` | 該收尾時，路就開到玩家所在的地方為止 |

## AttemptsTest

在哪些地方試過、挖不到。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockIsTriedOnceFromEachPlace` | 失敗後，同一塊只從別的地方再試；同一個地方還是可以試別塊 |
| `afterSomePlacesItIsLeft` | 換過三個地方就留下它，原因是最後一次的 |
| `aBlockWithoutAWayToItIsStillTriedFromAPlaceOnTheWayToAnother` | 不再找路去那一塊，但玩家所在的地方搆得到時還是可以挖 |
| `aBlockCanBeLeftAtOnce` | 也可以直接留下一塊，並寫出原因 |
| `whatWentWrongStaysTheReasonWhenThereIsNowhereLeft` | 先前是牛擋著，後來又沒有路可以走到時，原因還是牛擋著；先前沒有原因時，才寫走不到 |

## AroundTest

在方塊附近找合適的地方。

| 測試 | 檢查什麼 |
|---|---|
| `theWalkEndsAtTheFirstPlaceThatFits` | 路線通到最近的合適地方 |
| `withoutAPlaceThatFitsTheNearestIsTold` | 沒有合適的地方時，會說出離方塊最近的位置 |
| `theWayThatIsLeftIsNeverTakenForLongerThanItIs` | 估計剩下的路時，只算到搆得到方塊為止；已經搆得到就是零 |
| `ofSeveralThingsTheNearestCounts` | 有好幾個方塊可以靠近時，距離和估計都照最近的那個算 |

## PickUpTest

撿起掉落物之後，怎麼回報給 AI。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstReasonThatHoldsIsTold` | 先看裝不裝得下，再看有沒有路，最後看時間夠不夠 |
| `whatThePlayerHasGotIsToldApartFromWhatStillLiesThere` | 回傳內容分成兩段，並寫出玩家在哪裡 |
| `itSaysWhenNothingWasGot` | 什麼都沒撿到時寫 `got none=true` |
| `theNewsNamesKindsAndPlacesInOneLine` | 戰鬥後的事件只用一行：撿到哪些種類、哪些還在地上，每個位置寫一次 |
| `whatMakesNothingDropTellsOnlyWhereThePlayerIs` | 沒有讓東西掉出來時，兩段都沒有 |
