# 單元測試

放在 `src/test`，不需要開遊戲，執行 `./gradlew build` 就會跑。每個測試類別只檢查對應類別自己負責的規則。遊戲裡實際發生的事由遊戲測試檢查，寫在各[工具](tools/README.zh-TW.md)的頁面。

## 走路（`core/nav`）

### CellTest

哪些方塊能站、能穿過、要避開。

| 測試 | 檢查什麼 |
|---|---|
| `fullBlocksAreSolidAndEmptyOnesOpen` | 石頭是實心；空氣和矮草可以穿過 |
| `partialBlocksWithAFlatTopAreFloors` | 半磚是半格高的地面 |
| `farmlandIsAFloorOfItsOwn` | 耕地跟其他地面分得開 |
| `liquidsAndBlocksWithoutAFlatTopAreAvoided` | 儲物箱和含水的半磚要避開；水（裡面長著植物也一樣）和氣泡柱都跟它們分得開 |
| `waterInABlockWithAFullTopStaysBelowTheFeet` | 含水的紅樹林根等同完整方塊；打開的界伏盒比一格高，還是要避開 |
| `aFloorIsNoDeeperThanAStep` | 完整方塊、半磚、階梯和耕地都是不用跳就走得上旁邊的地板；更薄的、空氣和會傷人的都不是 |
| `aWaterfallIsWaterToo` | 在瀑布裡也是游泳，而且不能走過去 |
| `blocksHigherThanOneAreAvoided` | 打開的界伏盒高過自己那一格，要避開 |
| `hazardsAreAvoidedWhateverTheirShape` | 終界折躍門（沒有碰撞）和脆冰（完整方塊）都要避開 |
| `whatAPlayerWalksOutOfIsToldApartFromWhatIsAlwaysAvoided` | 地獄傳送門和蜘蛛網跟其他要避開的方塊分得開 |
| `aNetherPortalIsRoomOnTheWayIntoOne` | 玩家要走進地獄傳送門時，傳送門的方塊可以穿過 |
| `anEndPortalIsAFloorBetweenItsFramesOnTheWayIntoOne` | 玩家要走進終界傳送門時，傳送門是地面，周圍的框架是實心 |
| `everythingElseIsTheSameOnTheWayIntoAPortal` | 另一種傳送門和熔岩維持原本的意思 |
| `whoeverIsInLavaSwimsInIt` | 對在熔岩裡的玩家來說，熔岩和水一樣可以游，其他方塊不變 |
| `whatHurtsIsHarmfulWhateverItsShape` | 熔岩、火和岩漿塊會傷人，跟只是要避開的方塊分得出來 |

### GridTest

腳在哪一格，以及那裡要有多少空間。

| 測試 | 檢查什麼 |
|---|---|
| `theFeetAreAboveAFullBlockButInsideAPartialOne` | 站在完整方塊上時，腳在它上面那一格；站在半磚上時，腳在半磚那一格 |
| `aPartialBlockNeedsRoomForTheWholeBodyAboveItsTop` | 同樣高的天花板下，半磚上站不下，比較矮的方塊上站得下 |
| `whoLeansOutOverAnEdgeNeedsRoomThereAndNothingToStandOn` | 旁邊有身體的空間、又沒有東西可站的地方，才是能探出去的邊 |
| `otherBlocksChangeNothingElse` | 換掉一些方塊的世界，其他的都不變：路可以在哪裡結束、多花的時間、爬牆，以及玩家能掉多深。只有必須走得回來的人，才不會掉得更深 |
| `aPlayerInAPortalStandsThereButOthersDoNot` | 已經在地獄傳送門裡的玩家算是站在那裡，所以走得出來；傳送門的其他部分還是要避開 |
| `aPlayerInAFireStandsThereButOthersDoNot` | 已經在火裡的玩家也一樣；旁邊的火還是要避開 |
| `aPlayerInACobwebStandsThereButOthersDoNot` | 在蜘蛛網裡的玩家也一樣；旁邊和頭頂上方的蜘蛛網還是要避開 |
| `whatHurtsBelowTheFeetOrAboveTheHeadStaysAvoided` | 比腳低（例如坑裡的熔岩）和比頭高的，還是要避開 |
| `aPlayerOnAFullBlockThatHurtsStandsThereButOthersDoNot` | 已經站在岩漿塊上的玩家算是站在那裡，所以走得下來；旁邊的岩漿塊還是要避開 |
| `aPlayerHeldUpByABlockWithAFireOnItStandsInTheFire` | 被方塊撐著的玩家，不管身體中心在哪裡，都算在那塊上面的火裡，所以走得出來 |
| `whatHurtsAndIsNoFullBlockIsNoFloor` | 會傷人、但比較矮或沒有撐住玩家的方塊，不算地面 |
| `aPlayerStandsInADoorway` | 門板旁邊站得下人，但頭的高度也要有空間 |
| `aDoorwayIsNoPlaceForWhoLeadsAroundDoors` | 做路時要繞過門，所以門口要避開，旁邊那格不用 |
| `feetOnTheLowerHalfOfStairsBelongToThePlaceAboveThem` | 腳在階梯那一格時，算是站在它上面那一格 |
| `feetHeldUpBesideAPartialBlockBelongToIt` | 腳在半磚上面那一格時，算是站在半磚上；換成很矮的方塊就不算，因為往下超過一步的高度 |
| `aFloorMoreThanAStepBelowTheFeetDoesNotHoldThem` | 比腳低超過 0.6 格的地面，不是玩家站的地方 |
| `theWalkStartsOnTheBlockWhoseEdgeHoldsThePlayerUp` | 在半磚旁或懸空處被旁邊的方塊撐著時，從那個方塊開始走；站在半磚上、在空中，或旁邊是幾乎一樣高的土徑時，從腳所在的地方開始 |
| `theWalkStartsWhereThePlayerIsWhenItCannotStandOnWhatHoldsItUp` | 撐著玩家的方塊不能站（例如床）時，從旁邊的地面開始走 |
| `inWaterTheWalkStartsWhereThePlayerSwims` | 在水底或剛跳出水面時從水裡開始，踩在岸邊時從岸上開始 |
| `aBlockHoldsUpAPlayerAboveItOrInsideAPartialOne` | 被完整方塊或階梯撐著的玩家，算是在它上面那一格；被半磚撐著的，算是在半磚那一格 |
| `aGoalIsHalfABlockOffToo` | 目標是半磚上面那一格時，指的就是半磚；沒有填高度的目標維持不變 |
| `onTheWayIntoWaterItsSurfaceIsRoomAndTheRestHoldsThePlayerUp` | 要走進水裡的玩家，水面那一格有空間，下面的水當成地面 |
| `whoeverWantsToGetBackGoesNoFurtherDownThanUp` | 還要走回來的玩家，可以往下走一格，不能往下兩格 |
| `whoeverWantsToGetBackLeavesTheWaterWhereTheyCan` | 從水裡上岸則不受限 |

### GapTest

門板佔掉之後，那一格還剩下哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `withoutADoorAllOfABlockIsFree` | 沒有門時，整格都是空的 |
| `theLeafOfADoorTakesThreeSixteenthsOfItsSide` | 門板佔掉它那一側的 3/16 格 |
| `onlyTheSideOfTheLeafIsNotOpen` | 除了有門板的那一側，其他側都過得去 |
| `theLeavesOfTwoDoorsTakeBothTheirParts` | 有兩片門板時兩片都算，中間是剩下那一段的中間 |
| `aPlaceHasTheGapAtAnyHeightOfTheBody` | 只有上半身在門旁邊時，門也算數 |

### MovesTest

往旁邊一格的哪些動作走得過去，成本是多少。

| 測試 | 檢查什麼 |
|---|---|
| `stepsUpOneBlock` | 上一格只算一步 |
| `noStepUpWithoutHeadroomForTheJump` | 頭頂太低、沒有空間跳時，不會上一格 |
| `aPartialBlockCanBeSteppedOnto` | 從完整方塊走上半磚 |
| `whatCanBeClimbedDependsOnTheHeightOfTheFeet` | 同一個方塊，從半磚上去太高，從比較高的不完整方塊就上得去 |
| `whetherAJumpGetsBackUpDependsOnTheHeightsOfBothFloors` | 從完整方塊下到座標低兩格的靈魂砂，跳得回來；從靈魂砂下到座標低一格的完整方塊，就跳不回來 |
| `steppingUpHalfABlockNeedsRoomForTheHeadToo` | 頭會撞到天花板時，不會走上半磚 |
| `doesNotFallOntoFarmland` | 同高的耕地走得上去；低一格的不會掉上去 |
| `doesNotStepDownOntoFarmlandFromHalfABlock` | 也不會從半磚或階梯較低的那一側往下踩到耕地上 |
| `dropsLessThanFourBlocks` | 掉 3 格只算一步，掉 3.5 格落在半磚上也是；掉 4 格不行 |
| `doesNotStepOffALedgeWithoutHeadroom` | 走出邊緣時，頭的高度有方塊擋住就不行 |
| `doesNotFallIntoWhatItAvoids` | 不會往下穿過要避開的方塊 |
| `theLeafOfADoorBarsOneSideOnly` | 除了有門板的那一側，門口的每一側都能進出，四個方向的門板都測 |
| `theLeafBarsAlsoAboveTheFeet` | 站在靈魂砂上、腳比門低時也一樣 |
| `stepsUpIntoADoorwayButDoesNotDropIntoOne` | 可以往上跳進門口，不會往下掉進門口 |
| `stepsDownIntoADoorway` | 可以往下走半格進門口，例如從半磚上 |
| `whoIsNotHurtByFallsDropsAsDeepAsTheyLike` | 摔不傷的玩家可以往下掉 40 格，但半路上有火就不行 |
| `stairsAreTwoHalfStepsFromTheirLowSideOnly` | 從低的那側上下都是半格，從背面是一整格 |
| `walkingUpAStepCostsNoMoreThanFlatGround` | 往上半格的成本跟平走一樣 |
| `deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep` | 掉 1、2、3 格的成本越來越高，跳上去也比平走高 |
| `timesAddUpExactly` | 各個動作的時間不管照什麼順序加，總和都完全相同，沒有捨入誤差 |
| `blocksUnderTheFeetHelpUpAWall` | 有一塊方塊可以墊時爬得上 2 格高的牆，有兩塊時爬得上 3 格高的；4 格高的爬不上去 |
| `whereAJumpIsEnoughItTakesNoBlock` | 只有 1 格高時還是用跳的，時間照舊 |
| `howManyBlocksItTakesDependsOnTheHeightOfTheFeet` | 牆頂是半磚時，跳不到才多墊一塊；每塊都算時間 |
| `upAWallThereHasToBeRoomAboveBothPlaces` | 牆腳或牆頂上方被擋住時不能爬，也不會爬進門口 |
| `underARoofItGoesBothWays` | 旁邊有屋頂時，可以走到下面，也可以爬到上面 |
| `whereNoBlockCanBePlacedAWallIsOne` | 不能放方塊的地方不能爬 |

### FallTest

腳下的方塊不見時，直直往下掉安不安全。

| 測試 | 檢查什麼 |
|---|---|
| `lessThanFourBlocksDownIsSafe` | 掉 3.75 格安全，4 格不行 |
| `whoCanFallFartherIsHurtFromFartherUp` | 掉 5 格也不會受傷的玩家，從 6 格起才會受傷，4 格不會 |
| `aFallOntoStairsIsAsDeepAsToTheirLowerHalf` | 掉到階梯上時算到較低的那半邊，那裡有 4 格深就拒絕 |
| `withoutAnyFloorItIsTooDeep` | 這個距離內沒有地面，也是同樣的原因 |
| `whatIsNotToBeWalkedOnIsNotToBeFallenOnto` | 水、頂面不平的方塊、門、有害或還沒載入的方塊都拒絕，原因會寫出是什麼 |
| `aFallDestroysCropsButAStepDoesNot` | 不掉到耕地上，但落下不超過半格就可以 |
| `theHighestFloorUnderTheBodyStopsIt` | 身體在兩格上方時，停在比較高的地面，也只看那一格 |
| `somethingBadBesideTheFloorIsMetButNotWhatIsBelowIt` | 和地面同高的危險方塊會拒絕，更深的不管 |

### BodyTest

由原版物理算出的數字。

| 測試 | 檢查什麼 |
|---|---|
| `aJumpRisesJustOverOneBlock` | 跳躍最高 1.2522 格，所以能上 1 格 |
| `aJumpBoostRaisesTheJump` | 有跳躍提升 I 時跳 1.836 格高，II 是 2.517 格 |
| `movesTakeTheTimeVanillaPhysicsGives` | 走一格（4.633）、上一格（9）和掉 0 到 3 格（0、5、7、9）各要幾個 tick |
| `isLevelWhereAFallTakesOneTickAtMost` | 土徑和草地算一樣平，靈魂砂不算 |
| `keysPushLessOnIceAndLeastInTheAir` | 在一般地面、冰上和空中，按鍵每個 tick 加多少速度、保留多少速度 |

### MotionTest

身體在哪裡，以及不按任何鍵時，玩家會停在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `slidesOnUntilTheSpeedIsGone` | 直向和斜向各會滑幾格 |
| `restsInsideTheBlockUnlessItsBodySlidesOut` | 慢慢滑，整個身體會停在格子裡；往東、西、南、北滑快一點，就會有一部分停在外面 |
| `doesNotCountOnTheLastBitOfTheSlide` | 遊戲會把低於 0.003 的速度歸零，所以剛好滑進格子一點點的不算停在裡面，除非身體已經在裡面 |
| `theBodyIsInsideTheBlockFromHalfItsWidthOffEachSide` | 離格子任何一側不到 0.3 格，身體就有一部分在外面 |
| `restDepthIsMeasuredFromTheSideItCameThrough` | 從西、東、北、南進來時，各停在格子裡多深的地方 |
| `theBodyReachesOverASideWhenItIsCloserThanHalfItsWidth` | 身體寬 0.6 格，離路的側邊不到 0.3 格就算伸出去；前後兩側不算 |
| `theBodyTouchesABlockUpToHalfItsWidthBesideIt` | 稍微超出方塊的角落時，身體還碰得到它；往四側任何一邊超出 0.3 格以上就碰不到 |
| `excessIsTheSpeedThatTakesTheBodyOverTheSide` | 整個身體都在格子裡時是 0；否則是往超出那一側的速度，四側都測 |
| `theLeafOfADoorTakesAPartOfTheBlock` | 有門板的那一側會更早碰到、更早算滑出去，中間也改成門板以外那一段的中間 |
| `theFeetAreInTheBlockThatTheMiddleOfTheBodyIsOver` | 腳所在的格子，就是身體中心下方那一格 |
| `theDistanceToABlockIsMeasuredToItsMiddle` | 到一格的距離算到它的中心，只看水平 |
| `theSpeedAsideIsWhatDoesNotLeadToTheBlock` | 速度裡往旁邊偏、或離那一格越來越遠的部分 |
| `theSlideAsideIsTheOneOfThatSpeed` | 會往旁邊滑多遠 |

### KeysTest

按住走路鍵時往哪裡走。

| 測試 | 檢查什麼 |
|---|---|
| `leadWhereThePlayerLooksOrToASideOfIt` | 每個鍵各往視線的前、後、左、右 |
| `twoTogetherLeadInBetweenAndNoFarther` | 同時按兩個鍵往中間走，不會比較快 |
| `noneLeadsNowhere` | 沒按鍵就不動 |
| `tellWhichOnesToPress` | 每個方向要按哪些鍵 |

### GroundTest

不照格子走時，玩家周圍是什麼。

| 測試 | 檢查什麼 |
|---|---|
| `isFreeWhereTheyWalkOrFall` | 平地和不會受傷的落差可以走 |
| `isAClimbWhenTheyHaveToJump` | 高一格的要跳上去 |
| `isAWallWhenItIsTooHighOrThereIsNoRoom` | 高兩格，或沒有身體的空間，就是牆 |
| `isDangerWhenItHurtsOrIsTooDeep` | 熔岩和太深的落差是危險 |
| `isAvoidedWhenItDoesNotHurt` | 水之類的雖然不會受傷，也不走進去 |
| `findsThePlaceBelowOneInTheAir` | 在空中時看下方落腳的地方 |
| `followsTheFeetFromBlockToBlock` | 走到下一格後腳在哪裡；那裡是牆或太深時就沒有 |
| `whoIsThrownComesOverDangerUnlessAWallStopsThem` | 被打飛的人會不會飛到危險的地方；有牆擋住就不會 |
| `whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether` | 邊緣就在旁邊時，被打飛就算整個人都掉下去 |
| `whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid` | 被打飛時掉進水裡沒關係，熔岩和沒載入的地方才算 |
| `theBodyTouchesWhatIsWithinHalfItsWidth` | 身體碰得到 0.3 格內的東西 |
| `theBodyRunsIntoWhatIsHigherThanItsFeet` | 腳不夠高時會撞到方塊 |
| `theBodyLandsOnTheHighestFloorBelowIt` | 會落在下方最高的地面上 |
| `dangerIsThePartOfTheBodyOverIt` | 危險程度是身體有多少在上面 |
| `aWayIsClearWithoutAWallOrDangerBesideIt` | 整個身體都不會碰到牆或危險，直線才走得通 |
| `aWayIsClearOverStepsButNotToAnotherFloor` | 經過階梯走得通，但到不了上下另一層 |
| `aWayIsLevelWithoutAStepUpOrDown` | 不必上下、身體不會碰到牆或危險，才算平的；土徑不算要上下，靈魂砂算 |
| `aWayIsNotLevelOverWhatIsHardlyHigherAndHardlyLower` | 只有地毯時算平的，但同一條直線上又有土徑就不算 |
| `aWayIsNotLevelThroughTheCornerOfABlock` | 只有身體一角會碰到方塊，也不算平的 |
| `whatTheBodyIsOverNowBelongsToTheWay` | 出發時身體下方的東西也算，已經在終點時也一樣 |
| `aWayIsOpenWithoutDangerBesideIt` | 平的、旁邊也沒有危險，才算空曠 |
| `aWayIsOpenOnlyWithTheRoomThatItNeeds` | 兩側要有指定的空間才算空曠；後面和終點之後不需要 |
| `aWayAtAnAngleHasRoomOnBothSides` | 45 度的直線也一樣 |
| `theLeafOfADoorIsAWallAndTheRestOfItsColumnIsFree` | 身體碰到門板就像碰到牆，門板旁邊則什麼都碰不到 |
| `theLeafIsAWallOnWhicheverSideItIs` | 玩家站在門口、門板在任何一側時也一樣 |
| `aStraightWayLeadsThroughNoDoorway` | 穿過門口或從門口出來的直線都不算走得通、平的或空曠；從旁邊經過的算 |
| `aDoorwayKeepsNobodyOutOfWhatIsUnderIt` | 門下面的岩漿塊也算路邊的危險 |

### StrideTest

按住按鍵一陣子後會走到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `walksAndSprintsAsFastAsVanilla` | 每秒 4.3 格，衝刺 5.6 格 |
| `goesOnWithOtherKeys` | 先往一個方向走幾刻，再換另一個方向 |
| `slidesOnWithoutKeys` | 沒按鍵時會繼續滑 |
| `isStoppedByAWallButSlidesAlongIt` | 牆會擋住，但能沿著牆走 |
| `getsOutOfADoorwayButNotThroughItsLeaf` | 走出門口和在空地上一樣快，但穿不過門板和門框 |
| `getsOutOfAWall` | 貼進牆裡的走得出來 |
| `jumpsBeforeAStep` | 在階梯前會跳 |
| `aJumpOntoAStepTakesTime` | 跳上去比走平地久 |
| `walksUpALowStepWithoutAJump` | 半磚這種低的直接走上去 |
| `isSlowInTheAirUntilItLands` | 在空中時，按鍵要等落地後才有效果 |
| `fallsOffAStep` | 會從階梯落下 |
| `letsGoOfTheKeysBeforeADrop` | 快要滑下落差之前就放開按鍵 |
| `tellsOfTheDangerItCannotAvoid` | 不管怎麼按都會滑進危險時會說明 |
| `doesNotMindDangerThatIsThereAlready` | 已經在危險裡的可以走出來 |
| `staysOverADeepDrop` | 在深落差上空時一直是危險 |
| `tellsHowFarAwaySomethingIs` | 到某一點的距離 |

### GuideTest

沿著路線走時下一步往哪裡，不必走在格子正中央。

| 測試 | 檢查什麼 |
|---|---|
| `leadsAsFarAheadAsItIsClear` | 直接往後 6 格中走得通的最遠一格 |
| `doesNotCutACornerThatIsInTheWay` | 不會切過擋路的轉角 |
| `leadsThroughADoorwayStepByStep` | 先到門口前一格，再進門口、出門口，然後直直往前 |
| `leadsToTheNextPlaceInAnyCase` | 至少走到下一格 |
| `doesNotLookAheadFromHighAboveTheGround` | 離地面太高時只看下一格 |
| `aWayOfOnePlaceLeadsThere` | 只有一格的路線就走到那裡 |
| `looksSoManyStepsAheadOfWhereThePlayerIs` | 往後看幾步，就在那幾步裡選直線走得到的最遠一步；都不行就選下一步 |

### EdgeTest

玩家怎麼探出方塊邊緣，再退回來。

| 測試 | 檢查什麼 |
|---|---|
| `walksOutUntilItComesToRestPastTheEdge` | 往外走，滑得到眼睛超出邊緣的地方就放開按鍵 |
| `brakesBeforeItSlidesOffTheEdge` | 會滑到方塊撐不住的地方時，先煞車 |
| `walksBackUntilTheWholeBodyIsOnTheBlock` | 往回走，直到整個身體都在方塊上，或滑得到那裡 |
| `isBackOnlyWhenTheWholeBodyIsOnTheBlock` | 整個身體真的都在方塊上，才算退回來了 |
| `comesToRestAboutAsFarOutAsItSays` | 不管從哪裡出發，停下的位置和預估探出去的位置最多差 0.035 格 |

### CloserTest

玩家怎麼在站的那一格裡，盡量靠近一樣東西。

| 測試 | 檢查什麼 |
|---|---|
| `theClosestIsWhereTheWholeBodyIsStillInThePlace` | 最靠近的點，是身體還完全在那一格裡的地方，或東西的正前方 |
| `looksTowardTheClosestPointAndNotTowardTheThingItself` | 看向那個點，方向可能和東西本身不同 |
| `letsGoOnceItSlidesThere` | 滑得到那裡時就放開按鍵 |
| `isThereOnlyAtRest` | 夠近而且不再滑動，才算到了 |
| `comesToRestAsCloseAsItSaysAndInsideThePlace` | 不管從那一格的哪裡出發，都會停在找路時預估的距離內，而且不會離開那一格 |

### PathFinderTest

有哪些路，以及選哪一條。

| 測試 | 檢查什麼 |
|---|---|
| `walksStraightOnFlatGround` | 平地上的路線就是到目標為止的每一格 |
| `ofRoutesThatTakeEquallyLongItGoesForTheOneNearestToTheStraightLine` | 在空曠的平地上，每一步離直線最多 0.71 格（五種斜度、各個方向都測），而且搜尋試過的位置不會比路線的格數多 |
| `standingOnTheGoalIsAnEmptyRoute` | 已經站在目標上時，路線是空的 |
| `ofSeveralFloorsItGoesToTheOneAtTheHeightOfTheGoal` | 目標的位置上下有好幾層地面時，會走到指定高度的那一層 |
| `goesAroundAWallTooHighToClimb` | 2 格高的牆會繞過去，不會穿過去 |
| `goesThroughADoorway` | 牆上的門，門板在路的側邊時走得過去 |
| `doesNotGoThroughTheLeafOfADoor` | 門板擋住去路時沒有路；牆上有缺口就從缺口繞 |
| `prefersFlatGroundOverABumpOfTheSameNumberOfSteps` | 同樣是 3 步時，選平的那條 |
| `walksAroundADipWhenThatIsFaster` | 會選平走四步，不選「掉下去再爬上來」；後者步數少但比較慢 |
| `avoidedBlocksAreNotWalkedThroughOrOn` | 整排要避開的方塊，不管在腳下、腳的高度或頭的高度，都走不過去 |
| `keepsAwayFromWhatHurts` | 會傷人的方塊不管在地面、腳或頭的高度，路線都會繞開它旁邊 |
| `keepsAwayFromADropThatHurts` | 旁邊是 4 格深的坑時也一樣 |
| `walksAlongADropThatDoesNotHurt` | 旁邊是 3 格深的坑時照樣直走 |
| `walksAlongAnyDropWhenNoFallHurts` | 玩家摔不傷時，就算旁邊是 30 格深的坑，路線也直直過去 |
| `walksPastDangerWhenThereIsNoOtherWay` | 一格寬的路旁邊有會傷人的方塊，仍然找得到路 |
| `unloadedBlocksAreNotWalkedThroughOrOn` | 未載入的方塊跟要避開的方塊一樣走不過去 |
| `startAndGoalMustBePlacesToStand` | 起點或目標在半空中，或目標沒有頭的空間時，各有對應的錯誤 |
| `saysWhenTheGoalIsNotLoaded` | 目標在沒載入的區域時，有自己的原因 |
| `saysWhenThereIsNoWayOutOfWhereThePlayerIs` | 站在四周什麼都沒有的一格方塊上時，原因是走不出去 |
| `withoutARouteItNamesTheNearestPlaceItCanReach` | 路被擋住時，會寫出障礙前的最後一個位置 |
| `withoutAHeightItEndsOnTheGroundAtTheTarget` | 目標不填高度、在一段台階上時，路線會走到最上面 |
| `withoutAHeightItEndsOnTheFloorReachedSoonest` | 目標那裡有兩層時，選花時間比較少的那層 |
| `withoutAHeightTheNearestPlaceIsMeasuredHorizontally` | 目標旁邊那段台階的頂端，比台階底端近 |
| `givesUpAfterTheSearchLimit` | 搜尋到上限時，原因是到了上限，不會寫成沒有路 |
| `tooFarIsMeasuredHorizontally` | 剛好在距離上限的目標可以，高度差再大也行；再遠一點就不行 |
| `whoeverIsInWaterSwimsToTheShoreFromWhichTheyGetToTheGoal` | 從河裡出發，目標在比較遠的那一岸時，路線會往那一岸 |
| `whoeverIsInAWaterfallGetsUpOrDownItToTheGoal` | 從瀑布中間出發，目標在底下就往下，在上面就往上 |
| `whoeverStandsDoesNotGoIntoWater` | 從岸上沒有路可以過河 |
| `waterIsNoGoalAndNotTheNearestPlace` | 目標在水裡時，原因是那裡不能站；不填高度時，岸邊是最近的位置 |
| `ashoreIsTheNearestPlaceToStand` | 最近的能站的地方，不管在哪一側 |
| `ashoreIsThePlaceFromWhichTheyGoOnBestWhenThatIsKnown` | 知道從每個位置還剩多少路時，如果較遠的岸省下的時間比多游的時間多，就選較遠的岸 |
| `ashoreIsTheNearestPlaceWhereTheSeaGoesOnTowardTheTarget` | 海太大搜尋不完，目標又在海的另一邊時，選玩家背後的岸 |
| `saysWhenThereIsNoShore` | 整片海都沒有地面，或在搜尋上限內找不到時，有自己的原因 |
| `whoeverSwimsTakesTheShortestWayPastWhatHurts` | 游上岸時，不會為了避開旁邊會傷人的東西而繞路 |
| `awayIsTheNearestPlaceWithNothingBesideItThatHurts` | 從熔岩旁邊走一步就到安全的位置；已經在那裡就不用走 |
| `awayIsNoLongWalk` | 在熔岩上很長的堤道上，附近沒有這樣的位置 |
| `toWaterIsTheNearestPlaceInIt` | 從岸邊走進河裡；附近沒有水就沒有路 |
| `aSearchForMoreThanOnePlaceSetsOutOnlyFromAPlaceToStand` | 戰鬥用的搜尋不會從水裡開始 |
| `searchesForAnyPlaceThatWillDo` | 可以找到任何一個符合條件的地方 |
| `triesNoMorePlacesThanAllowed` | 試過指定的格數就放棄 |
| `searchesOnlyFromAPlaceToStand` | 只從站得住的地方開始找 |
| `aSearchInPartsFindsTheSame` | 分成好幾段找，結果和一次找完一樣 |
| `goesAroundWhatTakesLongerThanTheDetour` | 會耽擱的地方，比繞路快就穿過去；根本過不去時一定繞開 |
| `endsOnlyWhereARouteCanEnd` | 只能經過、不能停的地方不能當目標，也不會當成最近的位置 |
| `twoWaysMakeOneUnlessThereIsNone` | 兩段路可以接成一段；其中一段沒有路時，會說出原因 |
| `aRouteTellsHowLongItTakes` | 一段路要花多少刻、兩段接起來要多少刻，沒有路時是 0 |

### WalkerTest

單一 tick 該做什麼，以及走路什麼時候結束。

| 測試 | 檢查什麼 |
|---|---|
| `facesTheCenterOfTheNextStep` | 下一步在東、南、西、北時，各面向哪裡 |
| `movesOnWhenStandingInTheStep` | 站進一步就轉向下一步；站進最後一步就算到達 |
| `theWayLeadsFromTheStepReachedLastToTheGoal` | 要顯示的路線從最近走到的那一步開始，包含之後的每一步，高度是各自的地面 |
| `theWayStaysWhereAFloorHasGone` | 地面消失的那一步，還是顯示在原來的位置 |
| `aStepIsNotReachedInTheAir` | 在目標那一格裡，還要踩到地面才算到達 |
| `aRouteNeedsAStep` | 不接受空的路線 |
| `jumpsOnlyWhenBlockedOnTheGroundBeforeAHigherStep` | 還沒碰到方塊、在空中、剩下的高度一步就能走上去，或在平地被擋住時都不跳 |
| `goesToTheMiddleFirstWhenItStartsAtTheSideOfItsBlock` | 起步時身體伸出格子側邊，就先往中間走再前進 |
| `theStartIsAStepWhenItIsTheGoalOrThePlayerIsBesideItAndTheRoute` | 起點就是目標，或玩家站在起點旁邊時，路線從起點本身開始；第一步就在玩家正下方時則不會 |
| `goesOntoTheStartFirstWhenItsEdgeHoldsThePlayerUp` | 在起點旁邊時，先走向起點的中間，再走向下一步 |
| `theStartCanBeTheGoal` | 從起點旁邊走到起點本身；整個身體進到那一格才算到達 |
| `endsWhenTheStartNoLongerHoldsThePlayerUp` | 離起點太遠、起點撐不住玩家時，走路就結束 |
| `turnsOnlyWhenItsBodyIsInsideTheBlock` | 剛進入要轉彎的格子時繼續直走，到中間才轉 |
| `keepsTheFacingRightAboveTheStep` | 在一步的正上方時沒有方向可面對，所以不改面向 |
| `brakesBeforeFallingPastTheLanding` | 下落時快要落過頭，就面向移動方向按後退 |
| `slidesSlowlyOffALedgeBeforeADrop` | 下落前先走到邊緣，滑得過去就放開按鍵；如果停在邊緣、或被別的東西撐著，就再往前走 |
| `brakesBeforeSlidingOffTheSideOfTheRoute` | 往東走時往南滑、往南走時往東滑，都會煞車 |
| `brakesInTheGoalBeforeItsBodySlidesOut` | 在目標格裡，身體有一部分會滑出去時按後退；速度低於按一下鍵的一半，或自己就會停在格內時不按；還在滑時不算到達 |
| `brakesOnTheWayToWhereItMustNotSlidePast` | 在藍冰上，到目標、轉彎或落點的前一格就煞車；路線直直往前或速度夠慢時不煞車 |
| `brakesInAJumpOnlyOnceItIsOverTheBlock` | 跳上目標時一直往前按，到了那格上方才煞車 |
| `brakesInTheAirOnTheWayDown` | 往下到目標時，在空中也會煞車 |
| `arrivesOnlyIfItsBodyStaysInTheGoal` | 身體有一部分在目標格外（就算快要滑進去），或快要滑出去時，都不算到達 |
| `isStuckWhenAStepTakesTooLong` | 同一步超過 50 tick 就算卡住 |
| `whoFallsDeepIsNotStuck` | 往下掉 99 格比一步能用的時間還久，但不算卡住；`maxTicks` 也算進去 |
| `eachStepGetsItsOwnTimeAndTheWalkEndsWithinMaxTicks` | 每一步重新計時；一直停不下來的走路剛好在 `maxTicks` 結束 |
| `endsWhenMovedOffTheRoute` | 必須照著格子走的玩家，站到路線旁邊、前面、下面或上面，走路就結束 |
| `goesOnWhileItBouncesAboveTheRoute` | 人在路線上方的空中時繼續走，落地後也一樣 |
| `goesOnWhenABounceCarriesItOntoTheStepAfterTheNext` | 站在下下一步那塊較高方塊的邊緣時，直接往那一步走；高度一樣但沒碰到它時，走路結束 |
| `brakesBeforeAnsweringThatItWasMovedOffTheRoute` | 還在滑時會先煞車；這時就算回到路線上，走路還是會結束 |
| `landsBeforeAnsweringThatItWasMovedOffTheRoute` | 還在空中時會先等落地 |
| `stepsUpWithoutAJump` | 在階梯前不跳，就算被什麼擋住也一樣 |
| `walksDownAStepWithoutLandingFirstWhenTheRouteGoesStraightOn` | 往下半格時，路線直走就繼續走；要轉彎或到目標前，就先放開按鍵 |
| `arrivesOnlyWithItsFeetOnTheFloorOfTheGoal` | 人在土徑上方、但還被前一格撐著時，不算到達 |
| `endsWhenTheNextStepCanNoLongerBeMade` | 下一步腳下的方塊不見了，走路就結束 |
| `endsWhenThereIsNoLongerRoomToJumpOntoTheNextStep` | 要往上跳時，頭上多了一塊方塊也一樣 |
| `endsWhenTheStepIsGoneAlthoughTheBlockBehindHoldsThePlayerUp` | 玩家已經在那一格裡、但還被後面那格撐著時也一樣 |
| `theBlockBehindMayGoOnceThePlayerIsInTheStep` | 這時後面那格不見了就沒關係 |
| `walksOnOutOfAFireThatComesToWhereItIs` | 玩家所在的位置起火時繼續走，在起點或半路都一樣 |
| `endsWhenAFireComesToTheNextStep` | 下一步那一格起火時，走路就結束 |

### WalkerStraightTest

什麼時候不照格子、直直走過空曠的平地，什麼時候不行。

| 測試 | 檢查什麼 |
|---|---|
| `goesStraightAcrossOpenGround` | 在空曠的地方直直朝路線終點走 |
| `looksSixStepsAheadAtMost` | 最多朝第六步走 |
| `setsOutFromTheSideOfItsBlock` | 站在格子側邊時，不必先走到中間 |
| `facesTheSameWayUpToTheTarget` | 斜率 2:1 時，到目標之前每個位置都面向同一個方向 |
| `goesOnStraightFromWhereverItIs` | 走在路線旁邊時，照樣直直往前 |
| `keepsToTheStepsWhenItHasTo` | 必須照著格子走時（例如鋪路），不會走直線 |
| `goesFromStepToStepWhereTheGroundIsNotOpen` | 中間有牆、高一格、低一格、半磚、靈魂砂、深落差、火或水時，一格一格走 |
| `theGroundIsOpenWhereItIsHardlyLower` | 經過土徑時照樣走直線 |
| `keepsABlockAwayFromDangerBesideTheStraightWay` | 直線旁邊有深落差或火時，只朝「離它一格遠也走得到」的那一步走 |
| `setsOutOnlyWhereItsSlideHasRoom` | 正往牆滑時，會選離牆遠一點的直線 |
| `setsOutOnlyWithSomeRoomToSpare` | 就算站著不動，身體會從牆邊不到 0.1 格的地方經過時，也不走那條直線 |
| `brakesASlideTowardWhatIsBesideTheStraightWay` | 走直線時往旁邊滑，那邊有東西才煞車 |
| `doesNotGoStraightWhileItBounces` | 被史萊姆方塊彈起來時，一格一格走 |
| `goesPastWhatAppearsOnTheStraightWay` | 直線上出現牆時，改朝還能直直走到的最遠一步走 |
| `goesOnFromStepToStepWhenTheStraightWayEndsOverOne` | 路邊起火、玩家剛好在某一步上時，先停下往旁邊的滑動（只做一次），再一格一格走 |
| `doesNotJumpOnAStraightWayWhereTheRouteBesideItClimbs` | 走直線經過路線上高一格的那一步時，不會因此跳起來 |
| `getsBackOntoTheRouteWhenTheStraightWayEndsBesideIt` | 在路線旁邊時身旁出現火，就走回最近的一步 |
| `endsWhenTheRouteIsGoneWhereTheStraightWayEnds` | 整條路線的地面都不見時，走路結束，原因是方塊變了 |
| `endsWhenAWallComesBetweenItAndTheRoute` | 被牆和路線隔開時也一樣 |
| `walksOnOutOfAFireThatComesToWhereItIsBesideTheRoute` | 在路線旁邊時腳下起火，也會繼續走出去 |
| `goesOnWhenItIsPushedAsideOnOpenGround` | 在空曠的地方被推開時，直接從那裡繼續走 |
| `goesOnWhenItIsPushedIntoTheAirAboveOpenGround` | 被推到空中、還沒落地時也一樣 |
| `goesBackWhereItsSlideHasRoom` | 走回路線時，跳過走不到的那幾步，也跳過會滑進路邊火裡的那一步 |
| `brakesFirstWhenNoWayBackHasRoomForItsSlide` | 沒有別的選擇時，先停下滑動再走回去 |
| `endsRatherThanGoBackThroughTheCornerOfAFire` | 每條回去的直線都會讓身體一角碰到火時，走路結束 |
| `endsWhenItIsPushedToWhereNoStraightWayLeadsBack` | 被推到比較高的地方、低一格的地方、深落差上方、太遠的地方或牆後面時，走路結束，直線走到一半時也一樣 |
| `endsWhereOnlyAStepFartherAheadThanItLooksIsInReach` | 不會走回第七步 |
| `isStuckWhenItDoesNotGetOnOnAStraightWay` | 走直線時動不了，也是 50 tick 後算卡住 |
| `eachStepThatItPassesGetsItsOwnTimeOnAStraightWay` | 每經過一步就重新計時 |
| `theWayLeadsFromTheStepPassedLastToTheGoal` | 要顯示的路線從最近經過的那一步開始，玩家在旁邊也一樣 |
| `turnsTowardTheNextStepsAsSoonAsTheyAreOpen` | 往前一步後，就朝新看得到的那一步走 |
| `brakesAtTheEndOfAStraightWay` | 到目標時，快要滑出去就煞車；整個身體在格內才算到達 |
| `brakesEarlyOnIceBeforeTheEndOfAStraightWay` | 在藍冰上會滑過目標時，提早好幾格就煞車 |
| `doesNotBrakeOnIceWhereTheRouteGoesStraightOn` | 只是直線結束、路線還往同一個方向走時，不煞車 |

### WalkerSprintTest

玩家在路上的哪些地方衝刺。

| 測試 | 檢查什麼 |
|---|---|
| `sprintsStraightOverOpenGround` | 在空曠的平地上走直線時可以衝刺 |
| `walksFromStepToStep` | 一格一格走時不衝刺：經過火旁邊，或必須照格子走時 |
| `beginsNoShortSprint` | 前面夠衝兩格時才開始衝刺 |
| `walksTheEndOfAStraightWay` | 放開按鍵後會停在直線終點前一格以內時，就停止衝刺 |
| `slowsDownEarlierOnIce` | 在藍冰上會多滑 2.5 格，所以提早那麼多停止衝刺 |
| `walksBackToTheRouteAfterAPush` | 被推到火旁邊後，用走的回到路線上 |
| `walksOnWhereTheStraightWayEnds` | 路旁邊起火時就停止衝刺 |
| `touchesNothingAtASprint` | 照原版的方式移動，走過隨機擺了牆、火和深洞的地面，石頭和藍冰都有：都走得到，身體從來沒有碰到這些東西 |

### WalkerDoorwayTest

玩家怎麼穿過門口。

| 測試 | 檢查什麼 |
|---|---|
| `goesPastTheLeafInTheMiddleOfWhatIsFree` | 進出門口時，都面向門板以外那一段的中間 |
| `linesUpBeforeItGoesIn` | 身體會碰到門板時，先往旁邊移 |
| `brakesASlideTowardTheLeaf` | 會滑到門板上時才煞車，滑不到的不管 |
| `runsIntoNeitherLeafNorFrame` | 照原版的方式移動，從一側的 21 個位置走到另一側的 3 個位置，四個方向、兩種門板都測：都走得到，途中什麼都沒撞到 |
| `setsOutInADoorway` | 從門口裡面出發時也一樣 |
| `endsWhenTheDoorIsClosedInItsWay` | 門板轉過來擋住去路時，走路結束，原因是方塊變了 |

### BubblesTest

從氣泡柱裡出來的路，場景是石頭裡的一口豎井。

| 測試 | 檢查什麼 |
|---|---|
| `holdsWhoeverHasAPartOfTheBodyInIt` | 身體側面、頭或腳在裡面，就會被帶著走；緊貼在旁邊、下面或上面時不會 |
| `theWayOutLeadsIntoTheWaterBesideIt` | 出來到旁邊的水裡 |
| `theWayOutLeadsToAFloorBesideIt` | 從底部的開口出來 |
| `theWayOutLeadsOntoTheShoreAtTheSurface` | 在水面時上到旁邊的地面，更深的地方不行 |
| `theWayOutOfSeveralColumnsIsTheShortestOne` | 好幾格寬時從最近的一側出來 |
| `whoeverIsHeldAtASideGoesToTheMiddleOfTheirBlock` | 玩家在普通的水裡、只有側面碰到旁邊的氣泡柱時，回到自己那一格的正中間 |
| `whoeverStandsOnSoulSandIsInTheColumnAboveIt` | 靈魂砂比一格矮，站在上面時從它上方的氣泡柱開始找 |
| `thereIsNoWayOutBetweenWalls` | 四周都是牆時沒有路 |

### RegionTest

玩家走得到哪些地方。

| 測試 | 檢查什麼 |
|---|---|
| `itHasEveryPlaceThatOneCanWalkTo` | 地板上的每一格都算，牆裡面和牆頂不算 |
| `theNearestComeFirst` | 依走過去要多久排序，玩家所在的那一格排第一 |
| `itEndsAfterSoMany` | 還有沒看到的地方時會說 |
| `nobodyGetsAnywhereFromWhereNobodyCanStand` | 從半空中出發時一格都沒有 |

### AreaTest

彼此都走得過去也走得回來的地方，以及放上或拿走方塊之後它們怎麼變。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockOnTheGroundTakesOnePlaceAndBringsAnother` | 放了方塊的那一格沒了，多出它上面那一格 |
| `whatIsFarAwayChangesNothing` | 高高在上的方塊不影響 |
| `theLastGapInAWallPartsIt` | 牆上最後的缺口補起來後，要重新找 |
| `whereNothingIsLeftAroundItItIsLookedForAnew` | 方塊附近再也沒有地方可站時，要重新找 |
| `besideWaterItIsLookedForAnew` | 方塊附近有水，或原本是它擋住水時，要重新找 |
| `nobodyStandsInTheAir` | 從半空中出發時一格都沒有 |
| `itIsWhatALookAllAroundFinds` | 在 300 個隨機世界裡放上或拿走方塊，每個世界最多 60 次，結果都和全部重新找一遍一樣 |

### StepsTest

為了在同一個世界裡找很多次路而記住的東西。

| 測試 | 檢查什麼 |
|---|---|
| `aroundOtherBlocksTheyAreFoundAnewAndElsewhereTheyAreKnown` | 在 60 個隨機世界裡換掉幾個方塊之後，從每一格能走的每一步，都和把整個世界重看一遍找到的一樣；只算回得來的路時也一樣 |
| `whereTheWorldEndsNobodyGoesOnAndElsewhereAllIsTheSame` | 在 30 個只看到某個距離為止的隨機世界裡，從每一格能走的每一步，都和外面全部不能走的世界裡找到的一樣 |
| `aWorldThatRemembersLooksAtEachBlockOnce` | 在玩家四周找兩次路，沒有一個方塊看過兩次 |
| `withoutAnyOtherBlocksItIsTheSameWorld` | 沒有方塊改變時，不另外做一份 |

### SwimTest

玩家在水裡能去哪些地方，場景是一格寬的水道。

| 測試 | 檢查什麼 |
|---|---|
| `swimsAlongTheSurfaceAndOntoTheShore` | 沿著水道往兩個方向，以及上到兩側的地面 |
| `toRiseTakesLessTimeThanToSwimToASide` | 往上一格 5.7 tick，往旁邊一格 10.2 tick |
| `underWaterItOnlyRises` | 上面還是水時，只能往上 |
| `theFootOfAWaterfallHasAWayToASide` | 上面是水、旁邊那格水的上面是空氣時，也可以往旁邊 |
| `aWaterfallHasAWayDown` | 從上面的水流往下到瀑布裡，再從瀑布往下到底下的水面，但不會潛到水底 |
| `toDiveTakesLessTimeThanToRise` | 往下一格 4.4 tick |
| `underACeilingThereIsNoWay` | 水上面有方塊時，哪裡都去不了 |
| `doesNotSwimUnderACeiling` | 不會游進上面有方塊的水 |
| `aShoreHigherThanTheWaterIsAWall` | 比水高一格或半格的地面不算岸 |
| `aShoreCanBeLowerThanTheWater` | 比水低一點或低一格的地面算岸 |
| `theShoreNeedsRoomForTheBody` | 岸上要容得下頭，也不能有會傷人的東西 |
| `toGetOutItNeedsRoomAboveTheWater` | 水面上方第二格有方塊時不能從那裡上岸，但可以繼續游 |
| `inAFloodedTunnelThePlayerWalksOutOnTheBottom` | 天花板很低時，一格深的水可以走到跟水底一樣低的地面上，更深的水就不行 |
| `aDoorwayIsNoShore` | 有門的地方不算岸 |
| `whoeverStandsAshoreDoesNotGoIntoTheWater` | 從岸上沒有任何一步會走進水裡 |

### SwimmerTest

游泳時該按什麼，以及什麼時候結束。

| 測試 | 檢查什麼 |
|---|---|
| `risesFirst` | 只按跳躍，直到腳到了水面那一格，之後也往前 |
| `swimsToTheSideWhileRisingWhereNothingIsInTheWay` | 旁邊也是水時，一邊往上一邊往前；前面是岸時只往上 |
| `whoeverIsCarriedAsideWhileRisingSwimsBack` | 往上時被沖到旁邊，會游回路線上 |
| `holdsJumpAlongTheSurface` | 沿著水面時按住跳躍，但腳高過水面時不按 |
| `climbsOntoTheShoreAndWalksOn` | 往前並按跳躍，直到腳踩上岸邊，之後不再跳，照一般走路走到目標 |
| `walksOntoAShoreThatIsLowerThanTheWater` | 岸比水面低時，腳低於岸才跳 |
| `theFloorOfThePoolIsNoShore` | 站在池底的玩家到了岸邊還是會跳 |
| `whoeverIsCarriedOnGoesOnFromThere` | 被水流帶過某一格時，直接往下一格去 |
| `endsWhenTheShoreIsGone` | 岸上多了方塊時會結束 |
| `eachPartOfTheWayGetsItsOwnTime` | 每一段最多 50 tick，超過就是卡住；`maxTicks` 把每一段都算進去 |
| `theWayLeadsThroughTheWaterToTheGoal` | HUD 上的線和進度把游泳和走路算成同一條路 |
| `whoeverSetsOutAshoreOnlyWalks` | 從岸上出發時就是一般走路 |

### SwimmerWaterfallTest

同樣的事，但路線是沿著瀑布往下，瀑布底下的水池就在上面那道水流的正下方。

| 測試 | 檢查什麼 |
|---|---|
| `thePoolBelowDoesNotCountBeforeThePlayerIsThere` | 在水流正下方的位置，玩家還在上面時不算走到 |
| `divesInTheMiddleOfTheWaterfall` | 先往前越過邊緣，整個身體都在瀑布那一格裡之後才按潛行，而且只按潛行 |
| `fromTheFootItGoesOnToTheSide` | 到了最下面那一格就往旁邊游 |
| `whoeverSlipsOutHighUpGetsBackIn` | 在瀑布旁邊、又還沒到底時，會往瀑布回去，不按潛行 |
| `whoeverHasFallenBesideItGoesOnFromThere` | 已經落到水池裡時，直接往岸邊去，不回瀑布底下 |
| `eachBlockDownGetsItsOwnTime` | 往下每一格最多 50 tick，超過就是卡住 |

### GazeTest

走路時視線抬高或放低多少。

| 測試 | 檢查什麼 |
|---|---|
| `onLevelGroundThePlayerLooksStraightAhead` | 不抬頭也不低頭 |
| `upStairsTheyLookUpAndDownStairsDown` | 每步升降一格的階梯上，抬頭或低頭 45 度 |
| `whatIsFartherAwayDoesNotCountYet` | 7 步之後才往上的一階不影響 |
| `nearTheEndTheLookLevelsOut` | 只剩兩階往上時，抬得比一直往上的階梯少；到終點時平視 |
| `theLookTurnsSlowly` | 每 tick 轉 5 度，不會轉過頭 |

### WayTest

走到哪裡了。

| 測試 | 檢查什麼 |
|---|---|
| `progressIsWhatIsDoneOfAll` | 例如 `14/25` |

## 穿過門（`core/going`）

### DoorTest

路上關著的門。

| 測試 | 檢查什麼 |
|---|---|
| `itHasTwoHalves` | 門占自己那一格和上面一格，沒有別的 |
| `theLeafIsInTheWayOnItsSideInBothDirections` | 門板擋住它那一側的進出，從旁邊經過則不擋；門打開後，改成擋另一側 |
| `whoSetsOutInTheDoorwayComesFromNoSide` | 從門口裡面出發時，只看往哪裡出去 |
| `aPressurePlateOpensItOnlyForWhoStandsOnIt` | 鐵門從有壓力板的那一格打得開，從門後或門口裡面打不開；木門從哪裡都打得開 |
| `theWalkBreaksNothingThatHoldsOnToADoor` | 門上有火把時拒絕開門的錯誤；沒有東西時不拒絕。只有點了會開的門才會提到 `switch_block` |
| `aClosedDoorIsNoTarget` | 目標在關著的門裡時的錯誤 |

### DoorsTest

對會開門的玩家來說，世界是什麼樣子。

| 測試 | 檢查什麼 |
|---|---|
| `theLeafOfAClosedDoorIsInNobodysWay` | 點了會開或壓力板會打開的門，上下兩半每一側都過得去；旁邊的牆還是牆 |
| `otherDoorsAreAsTheyAre` | 沒有壓力板的鐵門和打開的門，門板維持原樣 |
| `oneThatDidNotOpenCountsAsClosedFromThenOn` | 沒打開的門，到呼叫結束前都算擋路，就算後來開了也一樣 |
| `noRouteEndsInAClosedDoor` | 路線可以停在打開的門裡，或關著的門前面，但不能停在關著的門裡 |
| `aDoorTakesTimeWhenItsLeafIsInTheWay` | 穿過關著的門要多花時間，從門板旁邊經過則不用 |
| `aDoorIsNoWayWhenItsLeafIsInTheWayOpenAndClosed` | 門打開後門板還是會擋住去路時，就不算路 |
| `aPressurePlateIsAWayOnlyFromItsSide` | 鐵門從有壓力板的那一側走得過去；從門後，或從門口往門板那一側，都走不過去 |
| `onlyWhatCanBeOpenedHasToBe` | 沒有壓力板的鐵門和沒打開的門，不會再去開 |
| `onSoulSandTheFeetAreBelowTheDoor` | 站在比整格稍低的地面上時，門在腳的上面一格也找得到 |

### RouteTest

一條路線、路上的門和要爬的牆。

| 測試 | 檢查什麼 |
|---|---|
| `aDoorIsOpenedFromThePlaceBeforeIt` | 找得出路上的門，並從門口前一格打開 |
| `fromItsDoorwayWhenThePlayerSetsOutThere` | 從門口出發時，就在門口裡面開門 |
| `aPressurePlateOpensADoorByItselfAndCanBeOnBothSides` | 門前有壓力板時不用點門，也會記下從門後打不打得開 |
| `aDoorWhoseLeafIsNotInTheWayStaysClosed` | 從沒有門板的那一側離開門口時，不用開門 |
| `aDoorThatIsOpenIsOnlyADoorway` | 打開的門不用再開，但那個門口還是不能拿來停下 |
| `behindDoorwaysThatFollowOneAnother` | 兩個門口緊接著時，門後的第一格是兩個都過了之後那一格 |
| `whereTheWayTurnsInADoorwayTheDoorsBeforeItAreClosedFromThere` | 三個門口緊接著、在第三個轉彎時，前兩扇門從那裡關，第三扇過去之後再關 |
| `whoSetsOutInADoorwayLeavesItFirst` | 新路線從門口裡出發時，之前打開的門要先離開門口才關 |
| `theLastDoorwayCanBeTheEnd` | 路線的終點在打開的門口時，就停在那裡 |
| `findsTheWallsThatAreTooHighForAJump` | 找得到路上的牆、牆腳在哪裡、要墊幾塊；一格高的台階不算 |
| `theWayOutOfWaterIsNoWall` | 從水裡上岸不算爬牆 |
| `eachDoorAddsTwoClicksAndTwoWalksToThem` | 有門和沒有門時，一條路線最多要多久 |
| `aDeepFallAddsItsTime` | 路線的時間會算進往下掉很深所花的時間 |
| `showsWhatIsAheadToTheEnd` | 畫面上顯示的內容：剩下的每一格、終點，以及走了多少 |

### RouteSearchTest

有門或要爬的牆時選哪條路，以及錯誤怎麼說明。

| 測試 | 檢查什麼 |
|---|---|
| `aShortDetourIsTakenInsteadOfADoorAndALongOneIsNot` | 多走 2 步就有缺口時走缺口，要多走 4 步時就走門 |
| `whatWouldComeOffKeepsADoorShut` | 上面有火把的門不會打開，錯誤會寫出門和火把 |
| `thenItGoesAroundOrThroughAnotherDoor` | 有缺口或另一扇門時，就走那裡 |
| `aDoorThatDidNotOpenIsAWallUntilTheCallEnds` | 沒打開的門不會再出現在路線上，錯誤會說明原因 |
| `whoWalksAroundForLongerOpensWhatAClickOpens` | 要來回走很多趟的工作裡，點一下就開的門是通路；要靠壓力板的、上面有火把的，和之前沒打開的都不是 |
| `withoutAWayTheNextStepIsToMakeOne` | 沒有路時，提示是用同一個目標呼叫 make_path；沒填高度時，會請 AI 補上 |
| `aDoorThatStaysClosedIsOpenedBeforeAWayIsMade` | 有門打不開時，提示先說 switch_block，再說 make_path |
| `anIronDoorThatStaysClosedTakesItsPlateOrALever` | 鐵門的提示是破壞門上的東西；壓力板沒把門打開時，則是用控制桿。如果還有一扇能用手開的門，提示就是開那一扇 |
| `anIronDoorIsAWallThatNobodyNames` | 沒有壓力板的鐵門會擋路，錯誤維持原樣 |
| `anIronDoorIsAWayOverItsPressurePlateAndNotBack` | 只有一側有壓力板時，從那一側有路、回來沒有路；關著的門不能當目標 |
| `whoIsShutInTheDoorwayOfAnIronDoorFindsNoWayPastItsLeaf` | 在關著的鐵門門口時，只有往沒有門板的那一側有路，就算兩側都有壓力板也一樣 |
| `tellsOfTheClosedDoorAtTheTarget` | 目標在關著的門的上半或下半時，跟目標在牆裡分得出來 |
| `withoutAHeightItDoesNotEndInTheDoorEither` | 不填高度時也不會走進關著的門裡，並且跟有填時一樣會指出那扇門；牆或門後面的位置不會當成門 |
| `whoStandsNowhereIsNotToldOfTheDoor` | 玩家所在的位置不能站時，原因就是這個，不會說是目標的門關著 |
| `climbsAWallWhereThatIsQuickerThanToGoAround` | 會爬牆；旁邊就有台階時不爬，台階很遠時還是爬 |
| `withoutEnoughBlocksAWallIsOne` | 3 格高的牆要兩塊方塊；4 格高的不管有幾塊都不爬 |
| `theBlocksHaveToBeEnoughForAllWalls` | 兩道牆各要一塊；只有一塊時完全不爬 |
| `aWallThatThePlayerDidNotGetUpIsClimbedFromSomewhereElse` | 沒爬上去之後，路線改從別的位置往上爬，錯誤會寫出原因 |

### JourneyTest

玩家下一步做什麼，以及哪些門還開著、哪些方塊還留著。

| 測試 | 檢查什麼 |
|---|---|
| `withoutADoorItIsOneWalk` | 沒有門時，一次走到底 |
| `opensADoorAndClosesItFromTheFirstPlaceBehindIt` | 走到門前、開門、穿過去、關門，再繼續走 |
| `leavesADoorThatSomebodyElseHasOpened` | 走到時已經打開的門不會去關，錯誤也不會提到 |
| `waitsForAPressurePlateAndLeavesTheDoorToIt` | 玩家在壓力板上等門打開，過了之後不去關 |
| `tellsOfADoorThatDoesNotOpenFromTheOtherSide` | 門後沒有壓力板的鐵門，過了之後會寫在回傳內容和錯誤裡 |
| `inTheDoorwayTheOtherSideIsStillToCome` | 玩家還在門口時，錯誤還不會提到它 |
| `looksForAnotherWayWhenAPressurePlateDoesNotOpenTheDoor` | 等 3 秒（每扇門重新算）之後當成沒打開的門，錯誤會說明原因 |
| `closesTheFirstDoorBeforeItOpensTheSecond` | 兩扇門中間有一格時，先關第一扇再開第二扇 |
| `withoutAPlaceBetweenTwoDoorsItClosesBothBehindTheSecond` | 兩扇門緊接著時，在第一扇的門口開第二扇，過去之後兩扇都關 |
| `looksForAnotherWayWhenADoorDoesNotOpen` | 門沒打開時，從玩家所在的位置換一條路 |
| `aDoorThatIsOpenAlthoughItWentWrongIsThePlayersToClose` | 開門出了問題、但門是開的，玩家會把它關上 |
| `onAnotherWayItClosesTheDoorOnceThePlayerIsOutOfItsDoorway` | 換路之前打開的門，離開門口後的第一格就會關 |
| `tellsOfADoorThatDidNotCloseAndGoesOn` | 關不上的門會寫在回傳內容和錯誤裡，並繼續走 |
| `namesEachDoorThatIsLeftOpen` | 有好幾扇時全都會寫出來，包括還沒去關的，但不包括現在已經關上的 |
| `aDoorThatIsClosedAllTheSameIsNotLeftOpen` | 關門出了問題、但門是關的，就不提 |
| `aDoorThatSomebodyElseHasClosedSinceIsNotLeftOpen` | 玩家看到已經關上的門，回傳內容和錯誤都不會提到；其他的照樣寫出來 |
| `aDoorThatItClosesLaterIsNoLongerLeftOpen` | 之後又開過並關上的門，不再提到 |
| `showsTheWholeWayAlsoInFrontOfADoor` | 顯示的路線會一直到門後面，也會說走了全部的多少 |
| `hasTimeForOtherWaysOnlyWhenThereIsADoor` | 最多要多少 tick：每一步需要的時間；路上有門時，就是一次呼叫最多能用的時間 |
| `takesNoLongerThanACallMayOnALongWay` | 沒有門但路很長時，也不會超過一次呼叫最多能用的時間 |
| `whenTheTimeIsUpItSaysWhichDoorsDidNotOpenAndHowToGoOn` | 時間到時的錯誤會寫出玩家在哪裡、哪些門沒打開，以及怎麼繼續走 |
| `stopsAtTheFootOfAWallToClimbItAndGoesOnFromTheTop` | 走到牆腳、爬上去、再從牆頂繼續走；有牆要爬時，時間上限就是一次呼叫的上限 |
| `looksForAnotherWayWhenThePlayerDoesNotGetUp` | 沒爬上去時，從玩家的位置改走別的路 |
| `tellsOfTheBlocksThatAreStillThere` | 拆不掉的方塊會寫在回傳內容和錯誤裡 |
| `closesADoorBeforeItClimbs` | 牆前面有門時，先把門關上再爬 |

## 世界裡的標示（`core/marks`）

### TrailTest

地面上沿著剩下路線的線。

| 測試 | 檢查什麼 |
|---|---|
| `theLineBeginsHalfAStepBeforeThePlayer` | 從玩家前方半步開始，再半步就完全顯示；稍微高過地面，在玩家附近每個地方都一樣寬 |
| `itEndsAtTheBlockOfTheGoal` | 目標那一格裡沒有線，因為它有自己的標示 |
| `itGoesOnToAGoalFarAwayWithoutFading` | 目標在 60 格外時，每個地方都一樣清楚；直走的地方只分成很少段 |
| `farAwayItFacesThePlayerAndIsWider` | 在玩家附近平放在地上；遠處的側邊和玩家的視線垂直，而且越遠越寬 |
| `itDoesNotTwistWhereItRisesOverTheEyes` | 從眼睛下方上升到眼睛上方時，線的兩側不會對調 |
| `nothingJumpsWhenThePlayerGetsToTheNextStep` | 走到下一步的前後，線上每個地方的深淺都一樣 |
| `itGoesAroundACornerInACurve` | 轉角的線比格子中央更靠內側 |
| `itRisesBeforeAHigherStepAndSinksAfterIt` | 上下一格時，線在邊緣之前或之後改變高度，不會跑進方塊裡 |
| `straightUpItStaysAsWide` | 在梯子上和走過去的路上一樣寬，從梯子底下開始走時也是 |
| `aRoadCanBeginWithTheSamePlaceTwice` | 第一步還在同一個地方也不會出錯 |

### FramesTest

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

### LingeringTest

只出現一下子的標示會留多久。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsThereForAMomentStaysForAWhile` | 從出現開始算，顯示 15 個 tick |
| `whatIsThereForLongerGoesAtOnce` | 超過 15 個 tick 的，結束的那個 tick 就消失 |
| `somethingNewIsShownAtOnceAndHasItsOwnTime` | 新的標示會取代還留著的，並重新算 15 個 tick |
| `afterClearingNothingStays` | 暫停或隱藏 HUD 時，還留著的也會消失 |

### OpeningTest

挖掉方塊後那個洞的各個面。淡橘色就畫在這些面上。

| 測試 | 檢查什麼 |
|---|---|
| `twoBlocksBesideEachOtherAreOneHole` | 相鄰的兩個方塊之間沒有面 |
| `withoutBlocksThereIsNoHole` | 沒有要挖的方塊時，什麼都不顯示 |
| `everySideFacesOutward` | 每一面的四個角都在方塊的那一側，順序讓它朝外 |

## 破壞方塊（`core/breaking`）

### BreakRulesTest

哪些方塊可以破壞，以及不能破壞時的原因。

| 測試 | 檢查什麼 |
|---|---|
| `blocksWithNothingAroundMayBeBroken` | 周圍沒有特別的東西，就可以破壞 |
| `blocksWithoutWhichThePlayerWouldFallWithOthersStay` | 少了它，腳下的礫石之類會跟著玩家一起掉的方塊不破壞，原因會寫出是哪個方塊 |
| `blocksWithoutWhichThePlayerWouldFallBadlyStay` | 少了它玩家會掉得不安全的方塊也不破壞，原因會寫出怎麼不安全 |
| `blocksThatHoldBackAFluidStay` | 裡面或旁邊有水或熔岩的不破壞；原因會寫出是哪一種 |
| `blocksThatKeepSomethingFromFallingOnThePlayerStay` | 破壞後會有東西掉到玩家身上的不破壞；原因會寫出是什麼 |
| `whoIsBuriedMayDigAlthoughMoreFalls` | 玩家卡在那個方塊裡時例外：就算會有更多東西掉下來，也可以破壞 |
| `theFirstRuleThatAppliesIsTheReason` | 同時符合好幾條時，原因是上面順序中的第一條 |
| `theHintIsAnotherPlaceToStandWhereThatHelps` | 會掉得不安全時，提示是用 make_path 或站到方塊旁邊；會有東西掉到玩家身上時，是站到它不會掉到的地方；有水或熔岩時，用原本的提示 |

### ToolChoiceTest

用帶著的哪一樣東西破壞。

| 測試 | 檢查什麼 |
|---|---|
| `theFastestIsTaken` | 同一種工具，選最快的 |
| `theWrongToolIsNotTakenHoweverFast` | 等級不夠的工具，只要有夠格的就不選，再快也一樣；也不會因此不用較慢的工具 |
| `theWrongToolIsTakenWhenThereIsNoRightOne` | 沒有夠格的工具時，還是會用它 |
| `aToolThatIsNoFasterThanTheHandIsSpared` | 不會損耗的東西一樣快時，不用工具 |
| `anOrdinaryToolIsTakenAlthoughAPreciousOneIsFaster` | 先用普通工具，再用珍貴的 |
| `silkTouchAndNearlyBrokenToolsAreTakenOnlyWhenNotEvenTheHandWillDo` | 先用手，再用絲綢之觸，最後才用快壞的好工具 |
| `aWeaponIsTakenOnlyWhenNotEvenTheHandWillDo` | 先用手，再用武器；普通的武器先，珍貴的後，兩者都在絲綢之觸前面 |
| `aBetterToolIsTakenWhenTheOthersWouldTakeTooLong` | 會超過時間上限的工具排在所有工具後面 |
| `ofEqualSlotsTheOneInHandIsKept` | 都一樣時，選已經在手上的 |
| `ofEqualSlotsNotInHandTheFirstIsTaken` | 否則選第一個；破壞不了這個方塊的不算 |
| `noSlotWillDo` | 沒有一格可用時回傳 -1 |
| `aToolIsSparedForItsMaterialAndForSilkTouch` | 絲綢之觸比珍貴的材質優先算；其他附魔不算 |
| `whatLosesMoreThanOneUseForABlockIsAWeapon` | 破壞一個方塊扣 2 點耐久的就算武器，不管材質珍不珍貴；絲綢之觸優先算 |
| `aToolIsSparedMostOfAllWhenItIsToBeRepaired` | 好工具快壞時，這點比絲綢之觸和材質優先算 |
| `theBlockDropsSomethingOnlyWithTheRightTool` | 方塊會不會掉東西，看有沒有帶夠好的工具 |
| `aGoodToolThatIsAboutToBreakIsToldOnlyWhenNothingElseWillDo` | 沒有別的夠好的工具時，才說只剩值得修的那一把 |

### BreakProgressTest

破壞方塊時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockTakesAsManyTicksAsItsPartsRoundedUp` | 由每個 tick 破壞多少，算出要幾個 tick |
| `blocksThatTakeLongerThanTheLimitAreTooSlow` | 超過時間上限的方塊不會開始 |
| `aBlockIsBrokenOnceTheServerConfirmsIt` | 敲到方塊不見，再等伺服器；伺服器回應後才算破壞 |
| `laterChangesDoNotDelayTheConfirmation` | 只等破壞方塊的那一次變更，不等後來的 |
| `hitsThatKeepMissingEndIt` | 一直打不到方塊，太久就結束 |
| `oneHitStartsTheWaitForMissesAgain` | 打到一次就重新計時 |
| `hittingForTooLongEndsIt` | 時間上限內沒破壞就結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束 |
| `aBlockTheServerBreaksLaterIsBroken` | 方塊回來後又不見，算破壞 |
| `aBlockTheServerPutsBackForGoodIsNotBroken` | 方塊回來後一直在，不算破壞 |
| `aServerMayPutTheBlockBackBeforeTheNextTick` | 在下一個 tick 之前就回來的方塊也一樣會等，不會再敲 |
| `anEarlyEndTellsOfALastHitWithoutAnAnswer` | 中途被打斷時，回傳會寫出伺服器還沒回應的最後一下 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

### DropsTest

比較動作前後附近的物品，看掉了什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aNewItemIsADrop` | 新出現的物品有一行，寫出現在的位置 |
| `whatLayThereBeforeIsNoDrop` | 原本就在的物品，數量和位置都不算 |
| `countsADropThatWentIntoAnItemLyingThereBefore` | 併進舊物品的掉落物，只算多出來的 |
| `whatIsPickedUpIsNotListed` | 玩家撿走的，不列在還在地上的裡面 |
| `namesEveryPlaceOfAKindOnce` | 同種物品共用一行，每一格只寫一次 |
| `aLineOfItsOwnTellsKindNumberAndPlaces` | `mine` 等工具用的那一行，寫出種類、數量和位置 |
| `thoseWithDifferentReasonsAreInDifferentLines` | 同種物品沒撿的原因不同時，每個原因一行 |
| `whatHasBurntIsToldApartFromWhatWasPickedUp` | 最後看到時在熔岩或火裡的，等到能確定不是玩家撿走後，另外寫一行並說明原因 |
| `whatThePlayerCatchesOverLavaHasNotBurnt` | 在熔岩上方消失、但背包裡多出來的，是撿到了；其餘的才算燒掉 |
| `whatIsAboutToBurnButStillThereHasNotBurnt` | 只要還在，就照樣寫位置 |

### AftermathTest

方塊不見後，要等多久才算沒有東西會再掉下來。

| 測試 | 檢查什麼 |
|---|---|
| `itIsOverWhenNothingHasComeForAWhile` | 會等幾個 tick，看有沒有晚到的 |
| `waitsWhileThereIsMoreToCome` | 還有東西在脫落時不算結束；之後再等一次晚到的物品 |
| `waitsUntilThePlayerHasLanded` | 玩家還在往下掉時不算結束 |
| `doesNotWaitLongerForWhatNeverEnds` | 但不會等超過時間上限 |

## 開路（`core/road`）

### NaturalBlocksTest

開路時哪些方塊可以自己挖。

| 測試 | 檢查什麼 |
|---|---|
| `whatPlayersBuildWithIsNotNatural` | 石頭在表上；鵝卵石、木材、黑曜石和鐵原礦方塊不在 |

### FloorBlocksTest

開路時會放哪些方塊。

| 測試 | 檢查什麼 |
|---|---|
| `onTheGroundTheNaturalOnesComeFirst` | 在地面上，天然的方塊排在兩種不是天然的前面，而且一種都沒少 |
| `whatTheFireballOfAGhastDestroysHangsOnlyWithoutAnyOther` | 懸空的地板，泥土和地獄石排在最後兩個 |
| `aBlockIsLikeWhatItDrops` | 鵝卵石算跟石頭同樣，泥土算跟草地同樣，閃長岩跟自己同樣 |

### FlooringTest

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

### HelperBlocksTest

只為了站上去而放、之後會拿掉的，要用哪一種方塊。

| 測試 | 檢查什麼 |
|---|---|
| `allKindsCountTogether` | 玩家放得出幾塊，不分種類 |
| `whatIsGoneTheSoonestIsTaken` | 鵝卵石、原木和泥土之中用泥土；沒有泥土就用原木 |
| `ofTwoThatTakeEquallyLongTheFirstIsTaken` | 鵝卵石和安山岩一樣久，用排在前面的鵝卵石 |
| `whatCannotBeSparedIsNotTaken` | 別處要用的泥土不動，沒有別的時也一樣 |
| `withoutAFittingBlockThereIsNone` | 不放木材 |

### DarknessTest

開路時哪裡要插火把。

| 測試 | 檢查什麼 |
|---|---|
| `aPlaceWithoutAnyLightNeedsATorch` | 沒有日光，也沒有方塊的光時，要插 |
| `theFaintestLightOfABlockIsEnough` | 還有另一支火把最後一點光時，不插 |
| `whereDaylightGetsToThereIsNone` | 有一點日光時，也不插 |
| `inTheNetherThereIsNone` | 在地獄也不插，因為那裡會生怪的方塊亮度上限比火把還高 |

### CaveInTest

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

### DiggingTest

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

### PavingTest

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

### StepTest

搜尋時一步算多少成本。

| 測試 | 檢查什麼 |
|---|---|
| `besideDangerOnlyTheWalkCountsForMore` | 旁邊有危險時，只有走路的時間會乘上倍數，挖的時間不變 |

### CorridorTest

路可以經過哪些位置（只看 x 和 z，不管高度）。

| 測試 | 檢查什麼 |
|---|---|
| `followsTheStraightLineOneBlockToASideAtATime` | 往斜對角的直線會經過哪些位置，往反方向也一樣 |
| `isAsWideAsItsRadiusOnEachSide` | 左右和兩端外 4 格以內算在裡面，5 格就不算 |
| `endsAfterItsLength` | 直線很長時只算開頭那一段 |
| `leadsFromOneEndOfTheWorldToTheOther` | 座標在世界邊緣時不會溢位 |

### SlopeTest

長的路怎麼維持合理的高度。

| 測試 | 檢查什麼 |
|---|---|
| `nearTheSlopeAStepCostsNoMore` | 離直線斜坡上下 4 格以內不加成本 |
| `eachBlockFartherOffCostsMore` | 超出的每一格都加一樣多，上下都算 |
| `theSlopeEndsWhereThePlayerSetOutAndAtTheTarget` | 到了目標就看目標的高度，在起點後面就看起點的高度 |
| `aSteepWayMayWindAtAnyHeight` | 每上下一格的水平距離不到 2 格時，什麼高度都不加成本 |
| `thereIsNoneForAPlayerWhoSetOutAtTheTarget` | 玩家就是從目標出發時，離開之後什麼高度都不加成本 |

### TripTest

去目標的路上要記住什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsLeftIsTheLongerOfTheWayToTheSideAndTheWayUpOrDown` | 剩下的步數是水平要走的步數；高度差比較大時算高度差，上下都一樣 |
| `aPlaceAboveOrBelowTheTargetCountsForMoreThanOneAtItsHeight` | 剩下的路算成走路時間的兩倍，每高或低一格，再加上往上或往下一步多花的時間 |
| `remembersHowCloseItHasCome` | 繞路時，曾經最接近目標的距離不會變 |

### RoadSearchTest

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
| `staysNearTheSlopeFromWhereThePlayerSetOut` | 從很高的地方出發的玩家會走上高台；從這裡出發的留在平地 |
| `doesNotCutThroughItselfOnTheWayUp` | 在岩石裡直直往上時，上下重疊的地方至少差 4 格 |
| `doesNotPlaceItsFloorIntoTheRoomOfAPlaceBefore` | 2×2 的直井上不去，因為繞一圈之後放的方塊會擋住起點；2×3 就可以 |
| `walksAroundASmallGap` | 3×3 的洞會繞過去，就算有方塊可以搭過去 |
| `bridgesAGapWithAllTheBlocksItNeedsOrNotAtAll` | 要 12 塊才過得去的缺口，有 12 塊就搭過去；只有 11 塊就沒有路，並寫明原因 |
| `countsNoSideWhereThePlaceBeforeHasItsRoom` | 在空中往上兩步要 12 塊，玩家剛剛站的地方不算在內 |
| `walksBesideADropWithTooFewBlocksForTheSides` | 本來就有的窄脊，身上只有 2 塊方塊也走得過去 |
| `doesNotLeadOutIntoTheAirHighAboveTheTarget` | 在山旁邊時，目標一樣高就搭橋過去；目標低很多就從山裡挖下去 |
| `crossesAShaftHighAboveTheTarget` | 路上遇到 2 格寬的深洞會搭橋過去，就算目標在很下面 |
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

### WideningSearchTest

什麼時候往更旁邊找。

| 測試 | 檢查什麼 |
|---|---|
| `looksFartherToTheSideOnlyWithoutAWay` | 空地上用最窄的範圍就夠；牆很寬時，到第三種寬度才找到繞過去的路 |
| `withoutAnyWayItAnswersForTheWidestCorridor` | 沒有路時，最近的位置是只有最寬的範圍才到得了的那個 |
| `doesNotMoveOnToTheNextBeforeOneIsDone` | 分次搜尋找到的路，跟一次找完的一樣 |

### RoadPlanTest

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

### CallTimeTest

一次呼叫做多久。

| 測試 | 檢查什麼 |
|---|---|
| `nothingIsBegunOnceTheTimeForWorkIsUp` | 工作時間的最後一個 tick 起，不再開始新的事 |
| `whatWouldTakeLongerThanAllIsNotBegunAndNothingAfterIt` | 剩下的時間不夠做完的事不會開始，之後的也不會 |
| `theLastTickIsTold` | 只有全部的最後一個 tick 會說是最後；也會算經過了幾個 tick |

### RoadProgressTest

還沒到目標時，什麼時候該結束，以及路是不是本來就能走。

| 測試 | 檢查什麼 |
|---|---|
| `beginsNothingNewOnceItsTimeIsUp` | 工作時間一到，就不再開始新的動作 |
| `whatIsGoingOnThenHasUntilTheLastTick` | 只有真正的最後一個 tick 才算最後 |
| `isOverBeforeTheWayBackIsTooLongForAWalk` | 離起點的直線距離超過 56 格就結束，高度不算 |
| `aWayWasOpenWhenThePlayerHasWalkedAllOfItWithoutBuilding` | 只有到達目標、什麼都沒挖沒放，而且不是一開始就在目標上，才算本來就能走 |
| `isStuckWhenSeveralThingsWentWrong` | 出 3 次差錯就停，2 次還不停 |
| `onlyGettingNearerThanEverMakesUpForWhatWentWrong` | 回到之前到過的地方，差錯次數不會歸零；再往前一步才會 |

### AttemptsTest

在哪些地方試過、挖不到。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockIsTriedOnceFromEachPlace` | 失敗後，同一塊只從別的地方再試；同一個地方還是可以試別塊 |
| `afterSomePlacesItIsLeft` | 換過三個地方就留下它，原因是最後一次的 |
| `aBlockCanBeLeftAtOnce` | 也可以直接留下一塊，並寫出原因 |

### AroundTest

在方塊附近找合適的地方。

| 測試 | 檢查什麼 |
|---|---|
| `theWalkEndsAtTheFirstPlaceThatFits` | 路線通到最近的合適地方 |
| `withoutAPlaceThatFitsTheNearestIsTold` | 沒有合適的地方時，會說出離方塊最近的位置 |
| `theWayThatIsLeftIsNeverTakenForLongerThanItIs` | 估計剩下的路時，只算到搆得到方塊為止；已經搆得到就是零 |

### PickUpTest

撿起掉落物之後，怎麼回報給 AI。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstReasonThatHoldsIsTold` | 先看裝不裝得下，再看有沒有路，最後看時間夠不夠 |
| `whatThePlayerHasGotIsToldApartFromWhatStillLiesThere` | 回傳內容分成兩段，並寫出玩家在哪裡 |
| `itSaysWhenNothingWasGot` | 什麼都沒撿到時寫 `got none=true` |
| `whatMakesNothingDropTellsOnlyWhereThePlayerIs` | 沒有讓東西掉出來時，兩段都沒有 |

## 挖礦和砍樹（`core/mining`）

### LodeTest

哪些方塊是礦石或原木、哪些算同一種、會掉什麼。

| 測試 | 檢查什麼 |
|---|---|
| `anOreIsTheSameInDeepslate` | 石頭裡和深板岩裡的鐵礦算同一種，金礦是另一種 |
| `theLogsOfATreeAreOfOneKind` | 橡木原木屬於樹，掉的是自己；樺木原木是另一種 |
| `everyNaturalOreAndLogIsOne` | 開路時可以挖的每一種礦石和原木，以及地獄金礦、遠古遺骸和緋紅蕈柄，都可以挖 |
| `otherBlocksAreNone` | 石頭、鐵原礦方塊、木材、剝皮的原木、蘑菇柄之類的不行 |
| `itGivesWhatIsInItOrWithSilkTouchItself` | 鑽石礦給鑽石或自己，不給鵝卵石 |

### VeinTest

哪些方塊屬於同一條礦脈或同一棵樹。

| 測試 | 檢查什麼 |
|---|---|
| `blocksThatTouchAtASideAnEdgeOrACornerAreConnected` | 一面、一邊或一角碰到的算在一起，隔了一格的不算 |
| `theNamedBlockComesFirstAndThenTheNearestSteps` | 從指定的那一塊往外列 |
| `thereIsAMostThatIsTaken` | 最多算 256 塊 |
| `whatBelongedToItCountsAlthoughItIsNoLongerConnected` | 上一條礦脈剩下的方塊，中間的挖掉後，還是算在一起 |

### MineRulesTest

哪些在挖第一塊之前就拒絕、哪些留在原地，以及錯誤怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `onlyOresAndLogsAreMined` | 用位置指定石頭會被拒絕，提示寫出只給 `block` 的呼叫方式，以及 `break_block` |
| `logsWithoutLeavesAreLeftAlone` | 沒有樹葉的原木會被拒絕，因為可能是建築 |
| `oreIsNotWastedAndTheToolItNeedsIsNamed` | 帶的東西都挖不出礦石的掉落物時拒絕；知道要用哪種鎬子時會寫出來 |
| `aGoodToolThatIsAboutToBreakIsKept` | 只剩值得修的工具挖得出來時拒絕 |
| `thereMustBeRoomForWhatDrops` | 物品欄放不下時拒絕 |
| `nobodyMinesInWater` | 在水裡時拒絕 |
| `whatWouldFallIntoLavaStays` | 熔岩上方的礦石要留著，其他的不用 |
| `aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelp` | 原木太高時，原因會寫出玩家有沒有帶可以墊腳的方塊 |

### MineProgressTest

什麼時候不再挖下一塊。

| 測試 | 檢查什麼 |
|---|---|
| `itGoesOnWhileThereIsATimeAToolAndRoom` | 有時間、有工具、放得下，就繼續 |
| `theLastTickIsTold` | 全部都要結束的那一刻會說出來 |
| `noBlockIsBegunLate` | 42 秒後不再開始挖 |
| `aBlockThatWouldTakeTooLongEndsTheCall` | 剩下的時間（到 55 秒為止）不夠挖的那一塊不會開始挖，之後的也不會 |
| `itStopsWithoutAToolThatMakesItDrop` | 沒有夠好的工具時停下 |
| `itStopsBeforeAGoodToolBreaks` | 只剩快壞又值得修的工具時停下 |
| `itStopsWithoutRoom` | 物品欄滿了就停下 |
| `itStopsWhenOneThingAfterAnotherGoesWrong` | 連續失敗三次就停下；中間成功一次就重新算 |

### MineReportTest

回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `allOfItIsMined` | 全部挖掉時，沒有 `left` 也沒有 `stopped` |
| `whatIsLeftIsListedByReason` | 留下的方塊按原因分行 |
| `theTorchesAreCounted` | 有插火把時才有 `torches` |
| `onlyTheFirstOfManyPlacesAreListed` | 最多列 6 個位置；`got none=true`、`stopped` 和 `drops` 在該出現時才有 |
| `withoutASingleBlockItIsAnErrorWithWhatKeptIt` | 一塊都沒挖到時，錯誤寫出第一個有原因的方塊為什麼留下；都沒有原因時，寫出為什麼結束 |
| `whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn` | 還沒挖到第一塊時間就到時，說還能試的最近一塊有多遠，並請 AI 用同樣的位置再呼叫 |
| `whatWouldEndInTheSameWayAgainIsNotTriedAgain` | 原因不會改變時（例如岩漿），下一步直接換一塊 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |

### GatherRulesTest

AI 沒有指定位置時，會採集哪些地面和岩石。

| 測試 | 檢查什麼 |
|---|---|
| `groundAndRockAreGathered` | 石頭、深板岩、泥土、沙子、礫石、黏土之類的會採集 |
| `oreAndTreesTakeThePlaceOfABlock` | 礦石和原木的提示是先找到一塊，再指定它的位置 |
| `otherBlocksAndThoseThatDropNothingAreNotGathered` | 其他方塊，以及沒有絲綢之觸就什麼都不掉的，會拒絕，提示寫出 `break_block` |
| `whatDropsTheSameIsTakenTogether` | 泥土、草方塊、灰壤和菌絲土一起採，石頭只有自己 |
| `forWhatRockDropsTheRockIsNamed` | 寫鵝卵石時提示寫出石頭，寫深板岩鵝卵石時寫出深板岩 |

### GatherReportTest

採集地面或岩石之後，回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aWholeStackNeedsNoReason` | 挖滿 64 塊時沒有 `stopped` |
| `whatLiesThereIsListedAndSoIsThatNothingCameIn` | `drops`、`got none=true` 和 `stopped` 在該出現時才有 |
| `whenThereAreTooFewItTellsWhereToGoForMore` | 找得到時，`nearest` 和 `dist` 寫出旁邊還有這種方塊的最近位置 |
| `withoutASingleBlockItIsAnErrorWithTheNextStep` | 一塊都沒挖到時，錯誤寫出最近的位置和怎麼過去，或寫沒有這種地方；其他情況寫為什麼結束 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |

## 放置方塊（`core/placing`）

### PlaceRulesTest

方塊可以放在哪裡，以及不能放時的原因。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockThatFitsMayBePlaced` | 原版放得下的就可以放 |
| `aPlaceThatIsTakenIsRefused` | 那裡有別的方塊就不行；原因會寫出是什麼 |
| `aPlaceOutsideTheWorldIsRefused` | 世界外面不行 |
| `aBlockGoesWhereThePlayerStandsOnceTheyJump` | 玩家站的那一格，跳起來能讓開就可以放 |
| `aPlaceThatThePlayerIsOnlyPartlyInIsRefused` | 身體中心不在那一格上方時拒絕 |
| `theHintLeadsOutOfAPlaceThatThePlayerIsPartlyInAndElseToAnother` | 這時的提示是用 goto 走出那一格；其他原因的提示都是換一個位置 |
| `aJumpThatIsTooLowIsRefused` | 跳起來也讓不開時拒絕 |
| `aJumpIntoSomethingIsRefused` | 會跳進上方的東西時拒絕，原因會寫出是什麼 |
| `aJumpOntoABlockThatIsNoFloorIsRefused` | 會落在不該站的方塊上時拒絕 |
| `aBlockThatDoesNotHoldIsRefused` | 放不住的位置不行 |
| `whatIsInTheWayOfTheOtherHalfIsNamedWithWhatToDo` | 床或門的另一半被擋住時也不行；原因會說出是什麼，提示會說床要怎麼轉向、門要多大的空位 |
| `theHintIsAboutTheReasonThatIsTold` | 先遇到別的原因時，提示講的是那個原因 |
| `aBlockThatWouldHurtThePlayerIsRefused` | 玩家在那一格裡、而方塊會傷到玩家時拒絕，原因會寫出是什麼 |
| `aMobInThePlaceMayGoAway` | 有生物站在那裡，不構成拒絕的原因 |
| `aBlockGoesWhereThePlayerSeesItsPlaceFromTheEdge` | 只有從邊緣才看得到的位置可以放 |
| `leaningOutIntoSomethingIsRefused` | 探出去會碰到別的東西時拒絕，原因會寫出是什麼 |
| `aBlockThatThePlayerWouldLeanIntoIsRefused` | 身體會擋住要放的方塊時拒絕 |
| `aFloorThatWouldGiveWayIsRefused` | 會讓腳下的地板掉下去就不行；原因會寫出是哪個方塊；同時有東西會掉到玩家身上時，也先回傳這個原因 |
| `whatWouldFallOnThePlayerIsRefused` | 會有東西掉到玩家身上就不行；原因會寫出是什麼 |
| `aJumpAndLeaningOutAreNoReasonToLetSomethingFall` | 要跳起來或探出邊緣時，也一樣會拒絕 |
| `theFirstRuleThatAppliesIsTheReason` | 同時符合好幾條時，原因是上面順序中的第一條 |

### CarriedBlocksTest

玩家沒有帶那種方塊時，告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `namesWhatThereIsInstead` | 列出帶著哪些方塊，以及各有幾個 |
| `saysWhenThereIsNoBlockAtAll` | 什麼方塊都沒有時，會直接說明 |
| `pointsToUseForWhatNoItemPlaces` | 要放水、熔岩、火，或拿它們的物品來放時，提示改用 `use`；其他方塊用平常的提示 |
| `whoCanTakeEveryBlockIsToldThatThereIsNoneOfThatName` | 創造模式寫錯 id 時算參數錯誤；要放水時提示改用 `use` |
| `aFullInventoryIsToldWithTheNextStep` | 新方塊沒有空位可放時，下一步是丟掉東西 |
| `asManyAsOneLikesIsNoNumber` | 到了上限就寫 `unlimited`，不到就寫數字 |

### WantedBlockTest

AI 怎麼指定方塊的擺法，做不到時又會看到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `readsABlockAsInCommands` | 只有 id、或帶屬性都讀得懂，有沒有 `minecraft:`、空格和大寫都可以 |
| `doesNotReadWhatIsWrittenInAnotherWay` | 其他寫法不算方塊 |
| `matchesOnlyByWhatItNames` | 只有指定的屬性必須符合 |
| `tellsOnlyWhatItNames` | 只列出指定的屬性，值是實際的值 |
| `saysThatABlockHasNoSuchProperty` | 方塊沒有的屬性會指出來，並列出它有哪些 |
| `aPropertyThatTheBlockHasIsKnown` | 方塊有的屬性不會被指出來 |
| `listsWhatThereIsToChooseFrom` | 列出能放成哪些樣子，每種只列一次 |
| `saysWhenThereIsNothingToChooseFrom` | 只在別的位置才有的屬性（例如牆上的火把），會說明這裡沒有 |

## 蓋建築（`core/building`）

### BlueprintTest

AI 寫下的內容裡，哪裡要放什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theBlocksComeLayerByLayerFromTheBottomUp` | 不管怎麼寫，都一層一層由下往上，每層由北到南、由西到東 |
| `whereTwoEntriesNameTheSamePlaceTheLaterOneCounts` | 寫在牆後面的玻璃會取代石頭，寫在前面的不會 |
| `openTakesPlacesOutOfTheEntriesBeforeIt` | 那裡不放東西，除非後面又寫到 |
| `itsBoxHasAllThatIsPlaced` | 包住全部方塊的最小範圍；後來拿掉的不算 |
| `aBoxCanHaveTheSecondHalvesInItAsWell` | 門的上半部和床頭只算在其中一種範圍裡 |
| `itsLinesCanBeReadAgain` | 寫過的內容，一項一行，讀回來是同樣的設計 |
| `twoAreEqualWhenTheSameBlocksGoToTheSamePlaces` | 寫法不同也算一樣；位置或方塊不同就不一樣 |
| `aDoorMakesRoomForItsUpperHalf` | 牆上的門也會占用上面那一格 |
| `aBedMakesRoomForItsHead` | 床會占用它朝向的那一格；沒有寫 `facing=` 時，周圍都不變 |
| `bothPlacesInOneRangeAreOneDoorOrBed` | 範圍包含兩格時算一扇門或一張床，不管朝哪邊，旁邊的方塊都不變 |
| `theSecondHalfIsLeftOutWhenTheFirstOneIsNamed` | 照 `inspect_area` 列出的兩半都寫，也是一扇門或一張床；朝北的床沒有寫出朝向，也一樣 |
| `theSecondHalfAloneIsRefused` | 只有門的上半或床頭，而另一半不在該在的位置時，會拒絕，提示會說要寫哪一半 |
| `aSecondHalfThatIsTakenOutAgainDoesNoHarm` | 後面的內容蓋過它時就沒關係 |
| `whatHasTheSamePropertiesWithoutTwoPlacesIsNoDoor` | 地板門只占一格 |
| `theSecondPlaceOfADoorOrABedIsTaken` | 另一半的那一格也算占用，其他方塊只占自己那一格 |
| `whatIsNamedLaterForTheSecondPlaceIsRefused` | 原因會寫出是哪兩個方塊、哪一格；兩張床的另一半在同一格時也一樣 |
| `aDoorOrABedOfWhichOnlyOneHalfIsLeftOpenIsRefused` | 後面的 `open` 只寫到另一半；提示會說要放和不要放各該怎麼寫 |
| `aDoorMayComeIntoADoorwayThatWasLeftOpenBefore` | `open` 寫在門前面沒關係；寫在後面而且兩格都寫，就不放門 |
| `aDesignThatPlacesNothingIsRefused` | 只寫了要空出的位置，或方塊全都被拿掉了 |
| `whatCannotBeReadIsRefused` | 讀不懂時，把拒絕的原因傳回去 |
| `aRefusalSaysWhichLineItIsAbout` | 讀不懂的是哪一行；牽涉到兩筆內容，或沒有錯時是 0 |
| `aDesignCanBeMoved` | 每個座標都會移動，留空的位置和門的上半也一樣，寫出來的內容可以再讀回來 |
| `aDesignIsNotMovedFartherThanItCouldBeReadAgain` | 遠一格就不行，就算那裡只是留空的位置 |

### AlikeTest

哪些方塊可以當成想要的那一種。

| 測試 | 檢查什麼 |
|---|---|
| `anItemDoesForItself` | 石頭就是石頭 |
| `dirtAndGrassDoForEachOther` | 泥土和草地算同一種，身上的和放好的都是 |
| `theBlockIsThereWithTheIdOfTheBlockOrOfItsItem` | 寫 `torch` 時牆上的火把也算；寫 `wall_torch` 時地上的火把不算 |
| `whatIsAskedForOfHowItStandsHasToBeSo` | 朝另一邊的階梯不算 |
| `theOtherHalfOfADoorIsNotTheDoor` | 門的上半和床頭都不算是那個方塊 |
| `aPlantThatHasGrownOnIsTheOneThatWasPlaced` | 藤蔓和海帶下面幾節，算是當初放的那一種 |

### NeedTest

一個設計要用多少方塊。

| 測試 | 檢查什麼 |
|---|---|
| `eachKindIsCountedWithWhatIsLeftAndCarried` | 依照放置的順序 |
| `whatTheSameItemPlacesIsOneKind` | 地上和牆上的火把一起算 |
| `dirtAndGrassAreOneKind` | 都算成泥土，要用的和身上的都是 |
| `twoSlabsInOnePlaceAreTwo` | 疊在同一格的兩塊半磚算 2 塊，已經放了一塊時還缺 1 塊 |
| `onlyWhatIsNotCarriedIsMissing` | 還沒放的減掉身上的，不會少於零 |
| `whatTheDesignStillTakesIsNotToSpare` | 多帶的才算有剩；設計用不到的種類，全部都算 |
| `ofDirtAndGrassTogetherTheRestIsToSpare` | 泥土和草地可以互相代替，所以兩種加起來多的才算有剩 |

### FillCommandsTest

把設計裡的方塊放到位置上的指令。

| 測試 | 檢查什麼 |
|---|---|
| `eachBoxOfTheDesignIsOneCommand` | 一個範圍用 `/fill`，單獨一格用 `/setblock`，照每一行的順序 |
| `whatALaterLineTakesOutIsInNoCommand` | 後面的行留空或換成別的方塊的格子，會把範圍拆開 |
| `aPlaceThatIsNamedTwiceComesOnce` | 同一種方塊的範圍互相重疊時 |
| `placesThatNeedNothingAreLeftOut` | 範圍會在那一格拆成兩個，每個指令都說得出自己填哪些格 |
| `blocksOfOneBoxThatStandInDifferentWaysAreNotOneCommand` | 地上的火把之間有一支在牆上 |
| `secondHalvesComeRightAfterTheFirstOnes` | 一排床：先放全部床尾，再放全部床頭 |
| `noMoreBoxesThanAskedFor` | 到了數量就停，在一行中間也一樣 |
| `aBlockIsTakenAwayWithAir` | 收掉墊腳方塊的指令 |

### HoldTest

設計裡哪些方塊有東西可以靠著放。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockOnAnyOfTheSixSidesHoldsAPlace` | 四周和上下都算；隔著邊角或更遠的不算 |
| `aRowBeginsWhereItIsHeld` | 一整排裡哪一塊要先放，不管順序 |
| `eachBelongsToTheNearestBeginning` | 兩頭都有東西可靠的一排 |
| `whatIsPartedFromThemFloats` | 中間隔著空格的沒有起點，連在它上面的也一樣 |
| `nobodyWaitsForALampThatNeedsThemFirst` | 整片天花板都在等燈時，燈不會比天花板先放；有別的方塊一路接到掛燈的那塊時就可以 |
| `theRowDoesNotLeadOverTheBlockItself` | 方塊不能當作自己要靠的那塊的支撐 |
| `aRowOfHelperBlocksLeadsAroundACorner` | 墊到柱子頂端那一格的旁邊；不能超過長度、每一格都要空著、起點要有東西可靠 |
| `aRowIsAsShortAsPossibleAndLeavesThePlaceFree` | 一塊就夠時只放一塊，而且不會占用那一格本身 |

### InVainTest

玩家為了哪些方塊白跑過哪些地方。

| 測試 | 檢查什麼 |
|---|---|
| `holdsForThatBlockFromThatPlaceOnly` | 換一塊方塊、或站高一格都不算 |
| `isForgottenWhenABlockInReachChanges` | 從那裡碰不到的方塊變了不算 |
| `canBeForgottenAsAWhole` | 一次忘掉所有地方 |

### PartTest

蓋東西時哪些方塊先放。

| 測試 | 檢查什麼 |
|---|---|
| `theShellComesFirstThenWhatIsInsideThenTheDoors` | 各部分的先後 |
| `eachBlockBelongsToOnePart` | 牆、搬進屋裡的東西、門和柵欄門；兩者都是的柵欄門算門 |
| `whatHangsFromALaterPartAloneComesWithIt` | 箱子上的半磚跟箱子一起放；牆也撐得住它時就不必等 |
| `whatNothingHoldsStaysWhereItIs` | 什麼都碰不到的方塊 |
| `aRowOfAWallWaitsForTheOneBelowIt` | 牆的一排要等正下方那一塊和它旁邊的 4 格；更遠的和同一排的不用等 |
| `aWallIsPlacedFromTheTopWhereNobodyGetsAtItsFoot` | 地窖的牆，最底下的從坑口搆不到，就從上面先放 |
| `aBlockOverNothingWaitsForAllAroundItOneLayerBelow` | 天花板要等下一層那 9 格，更遠的不用等 |
| `aCeilingWaitsForTheFloorUnderIt` | 天花板要等底下的地板，地板還搆不到時也一樣；地板已經在、中間隔著別的方塊，或不屬於這棟建築時就不用等 |

### AirTest

玩家的眼睛能不能和某一格在同一個空間裡。

| 測試 | 檢查什麼 |
|---|---|
| `itLeadsToWhereThePlayerHasTheirEyes` | 從房間中間到角落，以及那一格本身 |
| `itLeadsOutOfNoClosedRoom` | 牆上有缺口才通得出去 |
| `aSideThatIsShutFromWithinShutsAsWell` | 那一格自己的一面，例如半磚的 |
| `whatIsKnownIsNotAskedAgain` | 問一個房間裡的每一格時，每格只看一次 |
| `aPlaceBesideOneFromWhichItLeadsIsNotSearchedToTheEnd` | 知道一格的答案後，找下一格就比較快 |
| `aHallThatIsTooLargeCountsAsOneWithAWayOut` | 超過上限時，什麼都不排除 |

### NearbyTest

很多地方裡，哪些在一塊方塊附近。

| 測試 | 檢查什麼 |
|---|---|
| `noneInRangeIsLeftOut` | 對四周的每一塊方塊，搆得到它的地方一個都沒漏 |
| `whatIsFarAwayIsLeftOut` | 沒有一個比「搆得到的距離加一個方格」還遠；從很遠的外面問則一個都沒有 |
| `theyStayInTheirOrder` | 順序和原本給的一樣 |

### DirectionsTest

設計沒寫方塊朝哪邊時，`build` 怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `withoutSuchBlocksNothingIsRefused` | 沒有這種方塊就沒有錯誤 |
| `eachBlockIsNamedWithWhatItsDirectionMeans` | 一次全部寫出來，每種都有屬性、意思、可以寫的值和平常的值 |
| `blocksForWhichTheSameIsToBeSaidAreToldTogether` | 兩種階梯一句，箱子和熔爐一句 |
| `whatFacingMeansGoesByTheKindOfBlock` | 地板門、門、床、柵欄門、紅石中繼器、紅石比較器、合成器，其他的則是正面或尖端 |

### BuildRulesTest

`build` 在放第一塊之前拒絕什麼，以及為什麼有些沒放。

| 測試 | 檢查什麼 |
|---|---|
| `forgetStandsAlone` | `forget=true` 和其他參數一起寫時會拒絕 |
| `whatIsNoBlockIsRefused` | 不是方塊的 id 會一次全部寫出來 |
| `aBlockThatNoItemPlacesIsRefused` | 水會拒絕並說要改用什麼，傳送門則沒有替代的 |
| `whatIsMadeOfAPlacedBlockIsRefusedWithThatOne` | `water_cauldron`，並說要寫它原本的鍋釜 |
| `anItemThatIsUsedInsteadIsRefusedWithThat` | `water_bucket`，下一步跟 `water` 一樣 |
| `whatCanBePlacedIsNotRefused` | 由不同名稱的物品放置的方塊也可以 |
| `whatABlockCannotBeIsRefused` | 方塊沒有的屬性或值，並寫出有哪些 |
| `moreThanTheLimitCannotBeLeft` | 還沒放的最多 4,000 塊，多一塊就拒絕 |
| `eachReasonHasANextStep` | 擋住的、會掉下來的、搆不到的、四周沒有東西的，各有自己的說明；其他原因用一般的提示 |
| `whatCannotStandThereHasANextStep` | 沒有東西撐著的方塊，以及只能擺成別種樣子的方塊 |
| `whatOnlyTimeOrAnotherItemMakesOfABlockIsToBeNamedAsItIsPlaced` | 同一格三根蠟燭，旁邊多放方塊也沒用 |
| `aBlockThatWakesAGolemHasTwoNextSteps` | 想要雕像和想要傀儡的各一個 |
| `aBlockThatNoCommandBringsSaysSo` | 用一般的下一步 |
| `aBlockThatIsGoneAgainSaysSo` | 被水沖走時寫出怎麼辦，其他情況用一般的下一步 |
| `whatIsBehindAnotherBlockHasANextStep` | 在打不開的門後面的，以及放了會擋住缺料方塊的 |
| `whatIsOutOfSightHasANextStep` | 叫 AI 走過去，每次走 `goto` 走得到的距離 |
| `withTooFewHelperBlocksTheNextStepIsToGetSome` | 原因寫出本來有幾塊，提示寫出要拿幾塊 |
| `whatWouldStandRightAgainstAHelperBlockNeedsEnoughOfThem` | 原木因為墊腳方塊不夠而只能直立時會寫出來，蠟燭不會 |
| `aPlaceIsAsHighAsItIsAboveTheHighestOneNearIt` | 一格離地面多高，看玩家在它附近走得到的地方 |

### AimTest

往哪些方向看時，方塊的擺法會一樣，這些方向就只要問遊戲一次。

| 測試 | 檢查什麼 |
|---|---|
| `theHorizonHasSixteenPartsFromTheSouthTowardTheWest` | 南是 0、西 4、北 8、東 12，稍微偏一點還是同一份 |
| `howFarSomethingIsDoesNotMatter` | 同一個方向，看近的和看遠的都一樣 |
| `theOtherSideAndTheLongerWayMatter` | 往上看和往下看不同；上下差得比左右多時也不同 |

### ClicksTest

從玩家看出去的位置，方塊放得到哪些格子。

| 測試 | 檢查什麼 |
|---|---|
| `theLowestComeFirstAndOfThoseTheFarthest` | 放的先後順序 |
| `whatIsOutOfReachIsNotAmongThem` | 只有手搆得到的 |
| `whatIsTooFarIsToldWithoutLookingAtIt` | 不管站多高都搆不到的，只看距離就知道，四面、上面和下面都一樣 |
| `nothingIsInReachWhereNobodyCanStand` | 沒有地板的位置沒有視線高度，那裡什麼都不算 |
| `aSideThatFacesAwayCannotBeClicked` | 從下面點不到方塊的頂面，從後面點不到前面 |
| `thePlaceOfThePlayerAndWhatIsBelowThemWaitUntilTheyAreGone` | 玩家所在的格子不放，頭頂上的可以放 |
| `whoLeansOutOverAnEdgeGetsAtWhatIsBelowTheirFeet` | 探出邊緣的玩家，腳下是空的，所以放得了方塊；身體旁邊那一格不行 |
| `whatIsToBeDugNeedsNoSideToClickOn` | 植物只要搆得到就行 |
| `aPlaceTouchesNothingUntilThereIsABlockBesideIt` | 格子旁邊要先有方塊 |
| `theCountHasThoseThatFollowOthers` | 放在前一塊上面的也算進去，除非那一面看不到，或中間隔了一格 |
| `theCountIsNothingWhenThereIsNoneToBeginWith` | 沒有第一塊可放時是 0 |
| `theCountLeavesOutThePlaceOfThePlayer` | 玩家站的那一格不算 |
| `aBlockThatIsTurnedComesFromTheRightSideOnly` | 只有點下去會擺成要的樣子的地方才算 |
| `whoStillHasToWalkThereCanStandALittleAside` | 剛好在兩個方向交界的地方，只有已經站在那裡的玩家才算；還要走過去的不算 |
| `eachHalfOfASideCanMatter` | 側面的上半和下半分開看，例如放半磚時 |
| `whoStandsBesideThePlaceLooksPastTheMiddleOfASide` | 緊貼著格子站時，看一面的邊緣或最近的角落能把方塊轉對，看正中間不行 |
| `aSideOnWhichItCannotStandLikeThatIsNone` | 擺不成要的樣子時，算沒有地方可點 |
| `theOtherHalfComesToTheOneThatIsThere` | 點在第一塊半磚上，放第二塊 |
| `whatIsToBeDugHasNoSides` | 植物是用挖的，不用挑哪一面來點 |

### StandChoiceTest

接下來走到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `theLastBlockNearbyIsNotLeftBehindForManyFarAway` | 附近剩最後一塊時先放完，不先走去遠處能放很多塊的地方 |
| `ofTwoPlacesSideBySideTheOneForMoreBlocksIsTaken` | 多走一步能放更多塊時，值得多走 |
| `ofTwoThatAreEquallyGoodTheNearerOneIsTaken` | 一樣好時選近的 |
| `helperBlocksTakeTheirTime` | 要墊高的地方，得值得花時間放墊腳方塊再收回 |
| `aPlaceThatOnlySeemedGoodIsLeftOut` | 其實一塊都放不了的地方不選 |
| `theSearchTellsHowGoodTheBestOneIs` | 最好的地方要多少 tick，走過去的時間全算；還沒有找到時是無限大 |
| `thereIsNoneWhereNothingCanBePlaced` | 完全沒有可去的地方 |
| `theSearchEndsWhereNothingCanBeBetter` | 遠到不可能更好的地方就不看了 |
| `withoutTimeItLooksAtOnePlaceEachTime` | 可以分段找，找到的地方一樣 |

### StretchTest

建築的哪一部分要先蓋完，才換下一處。

| 測試 | 檢查什麼 |
|---|---|
| `whatHangsTogetherIsOneStretchAlsoOverACorner` | 面、邊或角相碰的方塊算同一處 |
| `whatStandsApartIsNot` | 中間有空隙的不算 |
| `aLongWallIsPartedOnEachSide` | 長牆往兩邊各只算到 16 格 |
| `aDeepWallIsPartedToo` | 另一個方向也一樣 |
| `aHighPierIsOneStretchFromTheGroundToItsTop` | 橋墩不管多高，整座都算在內 |
| `itBeginsWithTheFirstBlockWhateverThatIs` | 第一塊一定算在內，就算旁邊什麼都沒有 |

### VicinityTest

哪些地方離要處理的方塊夠近，值得仔細看。

| 測試 | 檢查什麼 |
|---|---|
| `wherePlayersReachABlockIsNeverLeftOut` | 不管方塊在哪裡，手搆得到它的地方全都算進去 |
| `whatIsFarFromAllOfThemIsLeftOut` | 離所有方塊都遠的地方不算 |

### WaysDownTest

蓋到一半被打斷的玩家，怎麼從建築上下來。

| 測試 | 檢查什麼 |
|---|---|
| `whoStandsOnAPillarGetsDownOverIt` | 玩家腳下的墊腳方塊，重新算成一根柱子 |
| `whoIsOnTheRoofGetsDownOverThePillarBesideIt` | 玩家站在屋頂上時，旁邊那根也算 |
| `fromTheGroundNoneIsAWayDown` | 人在地上時，柱子和其他墊腳方塊一樣收掉 |
| `whoCouldJumpDownGetsDownOverItAllTheSame` | 摔下去不會受傷的玩家也從柱子上下來，因為站在地上搆不到高處的方塊 |
| `whoGetsDownAndUpWithoutItNeedsNone` | 旁邊有樓梯可以上下時，柱子和其他墊腳方塊一樣收掉 |
| `aPillarThatNobodyGetsToIsNoWayDown` | 別棟旁邊的柱子不算 |
| `whatHoldsASlabIsNoWayDown` | 上面已經放了東西的柱子，和其他墊腳方塊一樣收掉，因為玩家會留在那樣東西上下不來 |
| `thoseOnTopOfEachOtherAreToldFromTheLowestOn` | 屋頂上還有一根柱子時，兩根都算，照搭起來的順序 |

### WaysOutTest

建築留下哪些通路。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockInTheOnlyGapPartsTheTwoSides` | 放在腳的高度或頭的高度都會隔開兩邊 |
| `aBlockThatOneCanWalkAroundPartsNothing` | 空地上，或還有另一個缺口時，不會隔開 |
| `theWayAroundCanBeAsLongAsALargeBuildingIsWide` | 牆的遠端有缺口就算繞得過去，不管離多遠 |
| `aBlockPartsNothingThatWasNotOneBefore` | 玩家本來就只到得了其中一邊，或兩邊都到不了 |
| `ofABlockInTwoPlacesBothAreInTheWay` | 門和床的任何一半都會擋住通路 |
| `aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow` | 挖掉通往岩石的最後一階，上下就會隔開；還有另一階、只是挖出一格凹洞，或根本沒有岩石時不會 |
| `theWorldHasTheBlockInItsPlaceAlone` | 世界的其他地方維持不變 |
| `whoeverGetsNoFartherThanTheBuildingIsClosedIn` | 在沒有門的房間裡算被關住；只要有一格在建築外面就不算，不管在哪一側 |
| `whoeverIsInTheSmallerPartIsClosedIn` | 牆封起來後，在比較小的那一邊算被關住；兩邊一樣大時不算 |
| `whoeverDoesNotStandIsNot` | 在游泳或在空中的玩家哪裡都走不到，但不算關在裡面 |
| `whoeverGetsFartherThanTheSearchIsNot` | 走得到的地方比會看的還多，就算有出路 |
| `whoTakesABridgeAwayCutsOffWhatIsBehindIt` | 拆掉一塊之後，旁邊哪些地方再也走不到；分別從橋上和從岸上看 |

### WorkProgressTest

一次呼叫什麼時候不再開始放下一塊。

| 測試 | 檢查什麼 |
|---|---|
| `itGoesOnWhileNothingStopsIt` | 一開始沒有停下的理由 |
| `theLastTickIsTold` | 全部都要結束的那一刻會說出來 |
| `noBlockIsBegunLate` | 2 分鐘後不再開始放 |
| `whatWouldTakeTooLongEndsTheCall` | 剩下的時間不夠做的事不會開始，之後的也不會 |
| `severalFailuresInARowEndIt` | 在同一個地方連續失敗三次就停下 |
| `aBlockThatWorksMakesUpForThem` | 中間成功一次就重新算 |
| `failuresFarApartAreNoRow` | 相隔超過 5 格的失敗不會加在一起，左右和高低都一樣 |
| `whatStopsOnlyThisWorkIsToldFirst` | 先說沒有方塊了，再說失敗，最後才說時間到 |
| `aPostponedPlaceComesAgainLater` | 有生物擋住的位置 5 秒後再試，其他的不受影響 |
| `aPlaceIsPostponedOnlySoOftenAndThatIsNoFailure` | 第三次就放棄，但不會讓呼叫結束 |

### BlockLinesTest

列出留下的方塊。

| 測試 | 檢查什麼 |
|---|---|
| `thereIsALineForEachKindAndReason` | 同一種方塊、同樣的原因寫在同一行 |
| `aLongLineIsCutAndSaysSo` | 最多列 6 個範圍，由下往上；還有更多時會寫 `cut=true` |

### BuildReportTest

`build` 的回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aFinishedBuildingTakesOneLine` | 沒有 `left` 也沒有 `stopped`，就算時間剛好到了也一樣；走不出去時有 `closed_in=true` |
| `whoeverIsClosedInIsToldTheWayOutAfterTheNextStep` | 蓋完時，下一步就是怎麼出去；還有沒放的時，接在那個下一步後面 |
| `whatWasThereAlreadyIsTold` | 沒有事要做時，`already_there=` 會寫出已經有幾塊 |
| `whatIsLeftIsToldWithWhyTheCallEnded` | `left=`、`stopped=`、下一步，以及一段寫出位置和原因 |
| `twoSlabsInOnePlaceAreCountedAsTwo` | `left=` 算的是還要放幾塊，不是幾格 |
| `theNextStepIsThatOfTheFirstBlockWithAReason` | 方塊或時間用完時除外，因為那跟全部都有關；原因沒有自己的提示時，用一般的 |
| `whatWaitsForAnotherBlockIsNoReasonOfItsOwn` | 下一步看其他方塊的原因；都沒有時，就是去拿缺的方塊 |
| `whatIsMissingAndHelperBlocksAreTold` | 各有自己的一段；帶得夠的不算缺少 |
| `helperBlocksThatThereWasNoTimeForTakeAnotherCall` | 方塊都不缺時，用 `stopped=time_up` 和下一步說明；搆不到的就不說 |
| `whoeverIsStillUpThereWhenTheTimeIsUpIsToldHowToGoOnAndHowToComeDown` | 提示裡兩種下一步都有，一個方塊都沒放時也一樣 |
| `doorsThatAreStillOpenAreNamed` | 關不回去的門在哪裡，回傳用 `left_open=` 寫，兩種錯誤裡也會寫 |
| `withoutBlocksItIsAnErrorWithWhatIsMissing` | 一塊能放的都沒帶時，錯誤會寫出每種還要拿幾個 |
| `withoutASingleBlockItIsAnErrorWithWhatKeptTheFirst` | 否則錯誤會寫出第一個原因、下一步，以及還留著的墊腳方塊 |
| `withoutAReasonOfItsOwnTheErrorSaysWhyTheCallEnded` | 沒有方塊有原因時，寫出為什麼結束，或一個都沒走到 |
| `anErrorTellsHowManyAreBuiltAndWhatIsStillThere` | 暫停的錯誤會寫出放了幾塊、還剩幾塊，以及墊腳方塊 |
| `countingTellsWhatIsNeededAndMissing` | 每種方塊寫出設計要幾塊、還沒放幾塊、身上有幾塊 |
| `countingTellsWhoCanTakeEveryBlockThatNoneIsMissing` | 創造模式寫 `carried=unlimited`，而且什麼都不缺 |
| `countingWhatIsRememberedAlsoTellsTheDesign` | 會寫出設計，照著就能再呼叫一次 |
| `countingTellsHowManyPlacesAreNotLoaded` | 有一部分遠到看不見時，會寫 `not_loaded=` |

### LevelAreaTest

`level_ground` 在哪裡做事。

| 測試 | 檢查什麼 |
|---|---|
| `bothCornersBelongToItAndTheFloorDoesNotCountAsHeight` | 兩個角落的先後不拘；地板在 63 時，往上三層是 64 到 66 |
| `whatIsAboveTheFloorGetsFree` | 從一個角落到另一個角落都算，地板和外面的不算 |
| `anAreaThatIsTooLongIsRefused` | 可以到 32 乘 32，任何一邊多一格就拒絕 |
| `aHeightOfNothingOrTooMuchIsRefused` | 1 到 32 格 |
| `moreThanTheLimitCannotBeLeft` | 還要挖和放的最多 4,000 塊，多一塊就拒絕 |

### DigOrderTest

挖很多方塊時的先後順序，以及站在哪裡挖。

| 測試 | 檢查什麼 |
|---|---|
| `nothingIsDugUnderThePlayerNorDeeperThanAStep` | 不挖腳下那一塊，也不挖比它低的 |
| `theHighestLayersComeFirst` | 剩下的最高一層和它下面 5 層一起挖 |
| `theHighestBlockComesFirstAndThenTheNearest` | 搆得到的方塊的先後順序 |

### ColumnsTest

一塊疊一塊、都還沒挖的方塊有多高。

| 測試 | 檢查什麼 |
|---|---|
| `aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow` | 頂端比腳高 5 格以內的可以開始挖，更高的不行 |
| `whatIsAboveAGapIsNoPartOfTheColumn` | 中間隔著空格時，上面的太高，下面的還是可以開始挖 |
| `aBlockCarriesTheOneRightOnTopOfIt` | 最高的那一塊，以及不必挖的，都不算 |
| `itKnowsWhichBlocksAreLeft` | 哪些方塊算在內，以及還有沒有剩 |

### LevelRulesTest

`level_ground` 挖什麼、填什麼，以及為什麼有些方塊留在原地。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNaturalAboveTheFloorIsDug` | 石頭、草、花和原木；空的地方什麼都不做 |
| `whatIsNotNaturalStays` | 木板和箱子，在地板上方或地板裡都一樣 |
| `aLogWithoutLeavesStays` | 當作是蓋出來的 |
| `whatCarriesABuildingStaysDownToTheFloor` | 儲物箱底下的地面，以及更下面的，都留著；中間隔著空氣、水或樹的不算 |
| `whatIsBuiltRightAboveTheAreaIsCarriedByItsHighestLayer` | 緊貼在範圍上方的木材和沒有樹葉的原木；石頭、樹和水不算 |
| `waterAndLavaAboveTheFloorStay` | 原因會寫出是哪一種 |
| `whatHoldsWaterOrLavaBackStays` | 旁邊有水或熔岩的方塊，在地板上方或地板裡都一樣 |
| `whatWouldBeWastedStays` | 沒有夠好的鎬子時的礦石，並寫出要哪一種，或唯一夠好的那把快壞了；在地板裡的不影響 |
| `ofTheGroundOnlyWhatTakesAPickaxeIsNotWasted` | 沒有鎬子時石頭留著；沒有鏟子時雪照樣挖 |
| `torchesOnTheFloorAreInNobodysWay` | 緊貼地板上方的留著，也不提；更高的就會列出 |
| `whatTheGameDoesNotKnowStays` | 沒載入的地方不挖也不填 |
| `holesInTheFloorAreFilledAlsoThoseWithWater` | 空的、矮草和水都會填，熔岩不會 |
| `holesComeFirstWithEnoughBlocksForThem` | 身上的方塊夠填每一個洞，或洞更多但至少有 8 塊 |
| `aFloorThatIsThereStaysAsItIs` | 石頭和木板都留著；地板裡的花會先挖掉 |
| `whatIsOutOfReachTellsWhetherHelperBlocksAreMissing` | 玩家最高能站多高，以及身上的方塊不夠再墊高 |
| `aHoleBelowWaterTellsThatTheWaterIsInTheWay` | 池塘太寬、搆不到的池底有洞 |
| `whatIsInFrontOfABlockIsNamed` | 不會離開的畫，以及一直沒走開的生物 |
| `theNextStepFitsTheReason` | 每種原因有自己的下一步；其他原因用一般的提示 |

### DugItemsTest

挖天然方塊會得到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatAlwaysDropsTheSameIsKnown` | 石頭掉鵝卵石、草地掉泥土、鐵礦掉生鐵，沙子和原木掉自己 |
| `whatDropsNowThisAndNowThatIsNot` | 礫石、黏土、樹葉、草和花 |
| `whatSomebodyHasPlacedDropsTheItemThatPlacesIt` | `wall_torch` 掉火把；書架和種了東西的花盆不確定會掉什麼 |
| `glassDropsNothing` | 各種顏色的玻璃、玻璃片和蛋糕都不掉東西，`tinted_glass` 會掉 |
| `whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes` | 掉落物躺了一次呼叫那麼久就先撿，還沒那麼久的不先撿 |
| `someBlocksDropMoreThanOne` | 雙層半磚掉兩個，蠟燭和海鞘有幾個就掉幾個 |

### LevelReportTest

`level_ground` 的回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aLevelAreaTakesOneLineAndWhatCameOfIt` | 挖了幾塊、放了幾塊和用了什麼、上面還壓著幾塊、火把，以及得到什麼；沒有 `left` 也沒有 `stopped` |
| `anAreaThatIsLevelAlreadyIsNoError` | `already_level=true` |
| `whatIsLeftIsToldWithTheReasonAndTheNextStep` | 第一個原因的下一步、一段寫出位置，以及還留著的墊腳方塊 |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | 時間到、物品欄滿了，或沒有方塊可以填洞時；其他情況用原因的下一步，或一般的提示 |
| `whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst` | 第一個原因和它的方塊，或為什麼結束，或一個都沒走到 |
| `anErrorNamesAllThatStayForTheSameReason` | 剩下的裡面，因為同一個原因留著的有幾塊、在哪裡 |
| `anErrorTellsWhatWasDoneBeforeIt` | 暫停的錯誤會寫出挖了、放了和還剩幾塊，以及墊腳方塊 |

### TearListTest

`tear_down` 要拆什麼。

| 測試 | 檢查什麼 |
|---|---|
| `linesForTheSamePlaceAddUp` | 兩種方塊各用一個方框圍住整棟房子：兩種都可以拆，其他種類和框外的不拆 |
| `aBlockIsNamedByItsItemAsWellAndHoweverItStands` | 寫 `torch` 也包含 `wall_torch`，不管朝哪一面；反過來則不包含 |
| `openTakesPlacesOutOfTheLinesBefore` | 寫在 `open` 後面的那一行，會重新算進它的位置 |
| `whatIsLeftOpenIsToldApartFromWhatIsOnlyNotNamed` | 用 `open` 寫的那一半門，和沒有任何一行寫到的那一半不同 |
| `aLaterLineForOneHalfTakesTheOtherOneAsWell` | `open` 之後才寫的門會拆，寫哪一半都一樣；只占一格的方塊不影響旁邊 |
| `aListThatCannotBeReadOrNamesNothingIsRefused` | 空白的文字，以及每一格都被 `open` 留空的清單 |
| `theTwoHalvesOfADoorOrABedBelongTogether` | 哪一半會跟著另一半掉，以及怎麼找到另一半 |

### TearRulesTest

寫到的方塊裡哪些會留著、為什麼，以及下一步。

| 測試 | 檢查什麼 |
|---|---|
| `whatSomebodyHasPlacedGoes` | 木板，有沒有 `natural=true` 都會拆 |
| `whatTheWorldMakesStaysUnlessTheAiSaysSo` | 泥土要有 `natural=true` 才拆 |
| `whatCanHaveSomethingInItStaysAlways` | 儲物箱，有 `natural=true` 也不拆 |
| `waterAndLavaStayAndWhatHoldsThemBack` | 水本身、含水的階梯，以及熔岩旁邊的木板 |
| `whatWouldBeWastedStays` | 沒有鎬子時的鵝卵石 |
| `theLightOfAPortalGoesOnlyWithItsFrame` | 有自己的原因，寫 `natural=true` 也一樣留著 |
| `whatTheGameDoesNotKnowStays` | 沒載入的地方 |
| `theBlockUnderTheFeetGoesOnlyWithAFloorRightBelow` | 會掉兩格，或下面是會受傷的東西時，就不挖 |
| `anIdThatIsNoBlockIsRefused` | 會寫出每一個 |
| `moreThanTheLimitCannotBeTakenDownAtOnce` | 還沒拆的最多 4,000 塊，多一塊就拒絕 |
| `whatKeepsABlockThereIsToldFirstAndWhatStaysOnPurposeLast` | 最上面那一塊的原因排在它下面的前面，再來是可能裝著東西的，天然方塊排最後 |
| `theNextStepFitsTheReason` | 每種原因有自己的下一步；其他原因用一般的提示 |

### TearReportTest

`tear_down` 的回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whenAllIsGoneItTakesOneLineAndWhatCameOfIt` | 拆了幾塊、得到什麼、地上還有什麼；沒有 `left` 也沒有 `stopped` |
| `whereNothingOfItStandsIsNoError` | `none_there=true` |
| `whatStaysOnPurposeIsToldAfterTheRest` | `left` 底下的順序、第一個原因的下一步，以及還留著的墊腳方塊 |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | 時間到或物品欄滿了時；其他情況用原因的下一步，或一般的提示 |
| `whenNothingWasBrokenItIsAnErrorWithWhatKeptTheFirst` | 第一個原因和它的方塊，或為什麼結束 |
| `anErrorTellsWhatWasDoneBeforeIt` | 暫停的錯誤會寫出拆了幾塊、還剩幾塊，以及墊腳方塊 |

### UnfinishedTest

之後可以繼續蓋的建築。

| 測試 | 檢查什麼 |
|---|---|
| `onlyWhatIsStillToBePlacedIsLeft` | 全部放好的種類不會列出；都沒有剩就是蓋完了 |
| `withAHelperBlockThatAnotherCallCanTakeAwayItIsNotFinished` | 只有時間到了才算；玩家搆不到的就放棄，除非還缺方塊 |
| `theLineTellsWhereItIsAndWhatHasToBeGot` | 範圍、維度，以及還沒放的減掉現在身上的；帶得夠時沒有 `missing=` |
| `grassIsCarriedForDirt` | 還缺泥土時，草地也算 |
| `itIsCoveredByADesignThatNamesAllOfItsPlaces` | 不管寫什麼方塊或留空，也可以多蓋；少寫一格，或在別的維度，就不算 |
| `itTakesThePlaceOfTheOneBeforeInTheSamePlace` | 範圍和之前的重疊時就取代它；否則原因會寫出留下的是哪一個，以及怎麼換 |
| `inAnotherDimensionItIsRefused` | 在別的維度不能繼續蓋，原因會寫出它在哪裡 |
| `whenForgottenItsDesignIsTold` | 回傳內容有它的位置和設計，可以再寫一次 |
| `whenAnotherTakesItsPlaceItsBoxAndWhatWasLeftAreTold` | 寫成一行，不管玩家帶了什麼；只剩墊腳方塊時沒有 `left=` |
| `itsHelperBlocksGoWithADesignInTheSamePlace` | 設計改過也算；在旁邊的，或在別的維度的，就不算 |

### RememberedTest

有什麼可以繼續蓋。

| 測試 | 檢查什麼 |
|---|---|
| `aBuildingCanBeGoneOnWith` | 有的話，`get_status` 會有一行 |
| `withoutOneThereIsNoLine` | 沒有的話就沒有那一行，要繼續會被拒絕 |
| `oneThatCannotBeReadHasALineThatSaysSo` | 寫 `unreadable=true`，要繼續會被拒絕並說原因 |
| `itsHelperBlocksAreKnownInItsDimension` | 在別的維度或沒有記住建築時就沒有；拆掉它們時，回傳會說建築還記著 |
| `aBuildingIsStillRememberedWhenBlocksOfItWereTakenDown` | `tear_down` 的回傳會多一行，並寫出下一步；拆的是旁邊的方塊、在別的維度，或結果是錯誤時，就沒有那一行 |

### LastSeenTest

設計裡每一格最後一次看到時有什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsTooFarAwayIsAsItWasSeenLast` | 同一格先後有兩種方塊時，記得後來的那一種 |
| `whatWasNeverSeenIsUnknown` | 看過別的格子也一樣 |
| `otherPlacesThanThoseOfTheDesignAreForgotten` | 設計裡的格子留著 |

### KeptTest

回傳內容最後怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsRememberedNeedsNoWord` | 回傳內容不變 |
| `whatIsNotRememberedIsToldWithTheReason` | 成功時多一行，錯誤時寫在原因裡 |
| `whereADamagedFileIsKeptIsTold` | 寫出複製的檔案名稱 |
| `whatIsNoLongerRememberedIsTold` | 成功時自成一行，錯誤時寫在原因裡 |

## 檔案裡的設計（`core/designs`、`notes`）

### DesignFileTest

檔案的內容：分成哪幾段，以及寫了什麼說明。

| 測試 | 檢查什麼 |
|---|---|
| `aFileWithoutHeadingsIsOnePart` | 包含每一行 |
| `headingsDivideAFileIntoParts` | 分成三段，編號和行數都對；空白和換行寫法不同也一樣 |
| `theLinesInFrontSayWhatItIs` | 第一個標題前面以 `#` 開頭的行，是整個檔案的說明 |
| `theLinesOfAPartSayWhatThatIs` | 標題下面的說明和編號後面的字，是那一段的說明，不會當成方塊 |
| `withoutHeadingsAllSuchLinesAreAboutTheFile` | 寫在哪裡都一樣 |
| `whatOnlyLooksLikeAHeadingIsNone` | 沒有編號、寫成文字、`1st` 之類的，都只是說明 |
| `headingsAreNumberedOneAfterTheOther` | 少一個、重複，或不是從 1 開始；原因會寫出是哪一行 |
| `blocksInFrontOfTheFirstHeadingAreRefused` | 會寫出是哪一行 |
| `whatCannotBeReadIsToldWithItsLineInTheFile` | 從檔案開頭算起，說明也算一行；其他段還是讀得到 |
| `whatIsAboutSeveralLinesIsToldWithThoseOfThePart` | 沒有方塊的一段，以及門的上半和玻璃搶同一格 |
| `withoutAHintTheUserIsOnlyTold` | 下一步就只有告訴使用者 |

### DesignsTest

有哪些名稱，以及哪些參數不成立。

| 測試 | 檢查什麼 |
|---|---|
| `aFileCanBeBuiltWhereverItIs` | 單獨放或在資料夾裡都可以 |
| `anUnknownNameIsAnsweredWithThoseThatThereAre` | 少了副檔名或資料夾、大小寫不同，以及通往別處的路徑 |
| `ofVeryManyNamesOnlyTheFirstOnesAreTold` | 列 150 個，並說還有幾個 |
| `withoutAnyDesignTheUserIsToPutOneThere` | 提示會說檔名要怎麼結尾 |
| `aFolderIsNotBuiltAtOnce` | 提示會帶到其中一個檔案 |
| `allFoldersAndFilesCanBeLookedAt` | 看全部、看其中一個或看一段；沒有的會拒絕 |
| `onlyAFileHasParts` | 要看全部設計或資料夾的某一段會拒絕 |
| `ofSeveralPartsOneMustBeNamed` | 只有一段時可以不寫 |
| `aPartThatThereIsNotIsRefused` | 提示會寫出有哪些編號 |

### DesignReportTest

`read_design` 的回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `allDesignsAreListedFoldersFirst` | 資料夾寫有幾個檔案，檔案寫有多大 |
| `withoutDesignsTheReplySaysWhereTheyGo` | 寫出資料夾，以及檔名要怎麼結尾 |
| `theFilesOfAFolderAreToldTogether` | 全部的方塊數和範圍，並說要用同一個位置 |
| `aFileThatCannotBeReadDoesNotHideTheOthers` | 那一行會寫原因，大小不把它算進去 |
| `ofAFolderWithNothingToReadThereIsNoSize` | 只寫有幾個檔案 |
| `ofVeryManyFilesOnlyTheFirstOnesAreListed` | 列 150 個，並寫 `cut=true` |
| `thePartsOfAFileAreListedWithWhatTheyAreMadeOf` | 每一段的方塊數、範圍、種類和說明 |
| `ofManyKindsThoseWithTheMostBlocksAreNamed` | 列五種，不管怎麼擺都算同一種，並說還有幾種 |
| `aFileWithAPartThatCannotBeReadIsRefused` | 寫出是哪一行，以及使用者可以怎麼改 |
| `aPartIsToldBlockByBlock` | 寫法跟 `build` 的一樣 |
| `aPartThatCannotBeReadIsRefused` | 只看一段時也一樣 |
| `ofAVeryLongPartOnlyTheFirstLinesAreTold` | 最多 30,000 個字元，只列完整的行，並寫 `cut=true` |
| `whatALongTextSaysOfADesignIsCut` | 超過 2,000 個字元就截斷，在清單裡是 100 個；不會把一個字切成兩半 |
| `whatCannotBeSeenSaysNothing` | 這時沒有 `about` |

### DesignReplyTest

`build` 的回傳內容，改成給只說了設計名稱的 AI 看。

| 測試 | 檢查什麼 |
|---|---|
| `theLastLineSaysWhichPartItWas` | 寫出檔案、第幾段、共幾段 |
| `aPartThatIsFinishedLeadsToTheNextOne` | 最後一段就沒有 |
| `whenTheTimeIsUpItIsToBeCalledAgain` | 用同樣的參數再呼叫 `build_design`，只剩墊腳方塊時也一樣 |
| `whatIsInTheWayIsTakenAwayOrStays` | 不會提到 `open`，因為那要寫在檔案裡 |
| `whatTheFileDoesNotNameGoesToBuild` | AI 要補的東西，另外用 `build` 放 |
| `noNextStepLeadsToBuildWithTheArgumentsOfTheOther` | 每一種放不了的原因，和每一種停下來的原因 |
| `anErrorKeepsItsCode` | 原因和提示寫的是 `build_design` |
| `whenAnotherBuildingIsRememberedTheStepsLeadToThisOne` | 怎麼改成記住這一棟 |
| `whatIsWrongWithTheBlocksIsForTheUser` | 沒有這種方塊時，寫出那一段是第幾行到第幾行 |
| `whenThePlaceIsTooFarAwayThePlayerComesCloser` | `build` 的錯誤照原樣回傳，不會說是檔案的問題 |
| `aPlaceOutsideTheWorldIsAMatterOfTheNumbers` | 提示說的是 x、y、z，不是檔案 |

### DesignFolderTest

使用者的檔案，用真的資料夾檢查。

| 測試 | 檢查什麼 |
|---|---|
| `theFolderIsMadeSoThatTheUserFindsIt` | 只是讀取時不會建立資料夾；已經有的東西會留著 |
| `whenTheFolderCannotBeMadeTheGameGoesOn` | 已經有同名的檔案時，那個檔案不變 |
| `filesAndFoldersAreListedInTheOrderOfTheirNames` | 副檔名是大寫也可以 |
| `whatIsNoDesignIsPassedOver` | 其他副檔名、隱藏檔、資料夾裡的資料夾，以及名稱像檔案的資料夾 |
| `nothingOutsideOfTheFolderCanBeRead` | 含有 `..` 的路徑、完整的路徑，以及現有名稱的其他寫法 |
| `linksAreNotFollowed` | 連到檔案或資料夾的都一樣，放在資料夾裡面的也是 |
| `aNameCanBeWrittenInAnyLanguageAndWithSpaces` | 照回傳寫的名稱就找得到，引號被換掉也一樣 |
| `aFileIsReadWithItsPartsOrOneOfThem` | 沒有的那一段會拒絕 |
| `aChangedFileIsReadAnew` | 下一次呼叫就是新的內容 |
| `aPartIsFoundToBeBuilt` | 也知道共有幾段；只有一段時不用寫 |
| `whatCannotBeBuiltIsNotFound` | 沒寫第幾段、沒有這一段、沒有這個名稱，以及檔案寫錯 |
| `aMistakeInOnePartDoesNotKeepTheOthersFromBeingBuilt` | 看整個檔案時會拒絕，並寫出是哪一行 |
| `aFileThatIsNoTextIsToldWithItsReason` | 其他檔案照樣列出 |
| `aFileThatIsTooLargeIsNotRead` | 1 MiB 可以，多一個位元組就不行 |
| `whenTheFolderCannotBeReadTheErrorSaysSo` | 不會透露資料夾在這台電腦的哪裡 |

## 合成（`core/crafting`）

### RecipeTest

一種物品用哪個配方，材料都不夠時又告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aCraftThatMakesSeveralIsDoneAsOftenAsItTakes` | 要做幾份，不足一份算一份 |
| `aRecipeWithoutACraftingTableComesFirst` | 兩個配方的材料都夠時，用不需要工作台的 |
| `aRecipeWithTooLittleForAllCraftsIsNotTaken` | 材料要夠做完每一份，不是只夠第一份 |
| `thereIsNoRecipeToTakeWithoutEnough` | 每個配方的材料都不夠時，一個都不用 |
| `whatIsMissingIsCountedForAllCrafts` | 每種材料都寫出全部做完要幾個、玩家帶著幾個 |
| `whatEachCraftGivesBackIsCountedOnce` | 上一份會做出來給下一份用的東西，例如要複製的鍛造模板，只算一次 |
| `onlyWhatMakesMoreOfTheSameItemCopiesIt` | 配方要用掉一種物品又做出更多個，才算複製 |
| `whatIsDyedAlreadyMakesNothing` | 身上有紅色束口袋時，不能再染一個紅的 |
| `whatTheFirstCraftHasDyedMakesNothingInTheNext` | 也不能一次染兩個 |
| `anotherRecipeAlwaysMakesSomething` | 複製物品的配方，以及不會用掉同一種物品的配方，都不受這兩點限制 |
| `everyRecipeIsNamedWhenNoneHasEnough` | 有好幾個配方的物品，會全部列出 |
| `anIngredientOfAFewItemsNamesThemAll` | 三種以內的物品全部寫出 |
| `anIngredientOfManyItemsIsNamedByItsTag` | 超過三種就寫標籤，再舉一種當例子 |
| `anIngredientOfManyItemsWithoutATagNamesOne` | 沒有標籤時，寫出其中一種和其他還有幾種 |

### CraftProgressTest

合成時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `everyCraftIsLaidOutAndTakenOnce` | 擺好材料、拿出成品、等伺服器，再做下一份，直到全部做完 |
| `aCraftingTableIsOpenedFirst` | 需要工作台時，先點它，等它打開才做第一份 |
| `aGridThatCannotBeUsedEndsIt` | 被畫面或別的東西擋著，總共太久就結束，兩份之間的等待也算 |
| `aScreenOfThePlayerHoldsUpOnlyTheNextCraft` | 玩家打開畫面時，已經開始的那一份會做完，下一份再等；儲物箱也一樣 |
| `aClosedCraftingTableEndsIt` | 工作台太早關掉就結束 |
| `aCraftingTableThatClosesBeforeTheRecipeIsLaidOutEndsIt` | 配方還沒擺上去就關掉也一樣 |
| `anotherContainerEndsTheCraftThatHasBegun` | 不用工作台時，玩家在做一份的途中打開儲物箱就結束 |
| `whatWasTakenBeforeTheCraftingTableClosedCounts` | 在那之前已經拿出來的算做好 |
| `whatIsNotThereWhenTheCraftingTableClosesDoesNotCount` | 玩家身上沒有的話就不算 |
| `whatIsStillPutAwayIsWaitedFor` | 會等到合成格裡和滑鼠上都沒有東西，玩家已經拿到成品時也一樣 |
| `whatHasNoRoomAnyMoreIsMadeAndEndsIt` | 有一部分放不下時，還是算做好，而且不再做下一份 |
| `whatHasNoRoomAnyMoreIsToldAlsoWhenTheCraftingTableCloses` | 工作台在那一刻關掉時也一樣 |
| `whatTheServerHasNotToldMayBeMade` | 已經請伺服器做、但它還沒回報的，不算做好，只算可能做了 |
| `whatTheServerTakesBackIsNotMade` | 伺服器回應後過一陣子還是沒有的，不算做好 |
| `anAnswerToSomethingElseIsWaitedOut` | 伺服器先改了別的東西時，例如撿到物品，會繼續等 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束，每多一份就多等一些 |
| `aCraftingTableThatDoesNotOpenEndsIt` | 點了工作台卻一直沒打開時也一樣 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

## 熔煉（`core/smelting`）

### BurnTimesTest

用原版的時間名稱查燃料能燒多久。

| 測試 | 檢查什麼 |
|---|---|
| `aTimeIsFoundByItsName` | 煤炭能燒 8 個 |
| `aFasterFurnaceBurnsAFuelInHalfTheTimeRoundedDown` | 在高爐和煙燻爐裡是一半的時間，零頭捨去 |
| `aTimeOfADataPackIsNotKnown` | 其他名稱查不到時間 |

### FurnaceKindTest

熔爐、高爐和煙燻爐各自的差別。

| 測試 | 檢查什麼 |
|---|---|
| `aKindIsFoundByItsBlock` | 三種各有自己的方塊 id，其他方塊都不是熔爐 |
| `anItemTakesTenSecondsInAFurnaceAndFiveInTheOthers` | 每個物品要燒多久 |
| `whatAKindTakesIsNotRefused` | 這種熔爐能燒的物品不算錯誤 |
| `whatOnlyAnotherKindTakesIsRefusedWithThatKind` | 高爐不能燒食物；原因會寫出所有能燒的種類 |
| `whatNoKindTakesIsRefusedAsWell` | 完全不能燒的物品，不會寫出任何種類 |

### FurnaceTest

回傳內容怎麼描述一座熔爐，以及它還會燒多久。

| 測試 | 檢查什麼 |
|---|---|
| `theTimeLeftIsWithoutWhatIsSmeltedAlready` | 剩餘時間只算還沒燒完的部分 |
| `theTimeLeftIsOnlyForWhatThereIsFuelFor` | 燃料不夠時，剩餘時間只算有燃料的那幾個；完全沒有燃料時是 0 |
| `withTooLittleFuelItSaysForHowMany` | 燃料不夠時，寫出夠燒幾個 |
| `whatIsSmeltedAlreadyNeedsNoFuelAnyMore` | 燒到一半的物品只需要另一半的燃料；燃料的最後一個 tick 不算 |
| `fuelThatIsGoneWithoutAFireIsAboutToBurn` | 燃料少了、新的火卻還沒出現，就是正要點著，燒完會留下東西的（例如桶子）也一樣 |
| `aFurnaceThatBurnsOrHasAllItsFuelIsNotAboutTo` | 新的火已經出現，或燃料沒有變少，就不是 |
| `anEmptyFurnaceSmeltsNothing` | 沒有東西要燒時寫 `none`，就算火還沒熄 |
| `whatIsDoneAndStillInItIsTold` | 燒好還留在裡面的會寫出來，不管還有沒有東西要燒 |
| `aFasterFurnaceTakesHalfTheTime` | 在煙燻爐裡，要燒多久、燃料夠燒幾個和剩餘時間都用一半的時間算 |

### OrderTest

要放什麼進熔爐，或為什麼什麼都不放。

| 測試 | 檢查什麼 |
|---|---|
| `takesJustEnoughFuel` | 燒 8 個用一個煤炭，9 個用兩個 |
| `whatTheFurnaceHasIsCountedIn` | 燃料要夠燒原本的和新放的物品，再扣掉熔爐裡已有的燃料 |
| `aFurnaceThatBurnsForNothingBurnsOnUntilItIsFilled` | 沒有東西卻還在燒時，火要少算一秒 |
| `aLastItemThatIsNearlyDoneLeavesTheFurnaceBurningForNothing` | 最後一個快燒好時也一樣，但只補燃料時不用少算 |
| `anotherFuelIsTakenOutOnlyWhenMoreIsNeeded` | 熔爐裡的另一種燃料夠用就用它，不夠才拿出來，而且不再算進去 |
| `whatDoesNotBurnIsAlwaysTakenOut` | 燃料格裡的空鐵桶一定會拿出來，不管要做什麼 |
| `fuelAloneIsForWhatIsInTheFurnace` | 只寫燃料時，補到剛好夠燒裡面的物品；空的熔爐不放 |
| `takingOutNeedsNoFuel` | 只寫座標時，熔爐沒有燃料不算錯誤 |
| `withoutFuelNothingIsPutIn` | 沒有寫燃料時，錯誤會寫出現有的夠燒幾個，並列出玩家帶著的燃料 |
| `withTooLittleFuelTheChoicesAreNamed` | 燃料不夠時，寫出要幾個，以及每種燃料放一疊夠燒幾個 |
| `whatIsSmeltedCannotBurnAsWell` | 要拿去燒的原木不能又算成燃料 |
| `fuelThatDoesNotFitIsRefused` | 燃料超過一格的上限時拒絕 |
| `aFurnaceWithSomethingElseIsLeftAlone` | 不動熔爐裡別的東西；原因會寫是什麼，以及有沒有缺燃料 |
| `whatDoesNotFitIsNotPutIn` | 熔爐裡已有同樣的物品，剩下的空間放不下時拒絕；還放得下幾個時，提示會寫出數量 |
| `anEmptyFurnaceTakesNoMoreThanAStack` | 空的熔爐也不能一次放兩個不能堆疊的物品 |
| `whatThePlayerDoesNotCarryIsRefusedAtOnce` | 物品帶得不夠時，不打開熔爐就拒絕 |
| `whatDoesNotBurnIsNoFuel` | 指定的燃料不能燒時，不打開熔爐就拒絕 |
| `anErrorTellsWhatWasMoved` | 寫出拿出了什麼、放進了什麼，有動到的才寫 |
| `aFasterFurnaceTakesAsManyOfAFuelThatBurnsHalfAsLong` | 在高爐裡，一個煤炭也是燒 8 個，錯誤裡的數量也這樣算 |
| `theKindOfFurnaceIsNamed` | 用煙燻爐時，原因寫的是 `smoker` |

### FurnaceNewsTest

AI 什麼時候會知道熔爐燒完或停下。

| 測試 | 檢查什麼 |
|---|---|
| `whenEverythingIsSmeltedThatIsToldOnce` | 過了全部物品需要的時間就算完成；之後時間再過去，也只說一次 |
| `whatWasDoneAlreadyCountsAsWell` | 數量包括先前燒好的 |
| `aFurnaceThatGoesOutTooEarlyHasStopped` | 熄火超過一秒算停下；燒好和剩下的數量以熄火那時為準 |
| `aFurnaceCanBeOutForAMoment` | 剛開始或快結束時短暫沒有火，不算停下 |
| `whenTheFuelIsUsedUpItHasStopped` | 燃料只夠燒一部分時，燒完那些就算停下 |
| `aFurnaceThatIsGoneHasStopped` | 熔爐不見超過一秒算停下 |
| `aFurnaceThatIsGoneWhenItWouldBeDoneHasStoppedToo` | 等的這段時間剛好該燒完了也一樣，不會算完成 |
| `aFurnaceThatTheServerPutsBackIsNotGone` | 在那之前又回來的不算 |
| `farAwayItStandsStill` | 玩家離得很遠的時間不算 |
| `aFurnaceThatIsOutWhenThePlayerComesBackIsDone` | 可能有別的玩家在附近讓它繼續燒，所以算完成 |
| `aFurnaceThatIsGoneWhenThePlayerComesBackHasStopped` | 不見的不會算完成 |
| `usingTheFurnaceAgainReplacesWhatThereWasToTell` | 再次使用時，取消原本的事件或推算，重新計算 |
| `whatTheAiDidNotTakeOutStaysToBeTold` | 回傳錯誤之後，事件還是會說 |
| `aFurnaceThatWasBusyIsFollowedToo` | 回傳錯誤之後，還在燒的熔爐也會追蹤 |
| `eachFurnaceHasItsOwnNews` | 好幾座熔爐各有自己的事件 |
| `aFurnaceThatDoesNotBurnIsNoNews` | 沒有燃料或沒有東西要燒時，沒有事件 |
| `anotherWorldBeginsWithoutNews` | 離開世界後，事件和熔爐都不再記得 |
| `aFasterFurnaceIsDoneInHalfTheTime` | 高爐只要一半的時間就算完成 |
| `aFasterFurnaceThatGoesOutHasMadeTwiceAsMany` | 太早熄火時，燒好的數量用每個一半的時間算 |

## 釀造（`core/brewing`）

### BrewsTest

釀造台會釀出什麼的表。遊戲測試會拿它和遊戲的配方核對。

| 測試 | 檢查什麼 |
|---|---|
| `anIngredientChangesThePotionAndNotTheBottle` | 地獄疙瘩和熔岩球對藥水、飛濺藥水和滯留藥水的作用都一樣，瓶子的種類不變 |
| `gunpowderAndDragonBreathChangeTheBottleAndNotThePotion` | 火藥把它變成同一種的飛濺藥水，龍之吐息變成滯留藥水 |
| `whatAnIngredientDoesNotChangeStaysAsItIs` | 其他瓶子維持原樣，加泥土時全部都是 |
| `eachBottleBecomesOnlyOneThingWithAnIngredient` | 同一種瓶子加同一種材料，在表裡只出現一次 |
| `aBottleIsMeantByItsNameOrWithoutThePotion` | 寫 `potion[water]` 或 `potion` 都算是指 `potion[water]`，寫別種藥水或別種瓶子不算 |

### StandTest

回傳內容怎麼寫釀造台的情況。

| 測試 | 檢查什麼 |
|---|---|
| `whatBrewsIsToldWithWhatItBecomes` | 寫出瓶子、材料、會變成什麼，以及燃料 |
| `bottlesThatTheIngredientDoesNotChangeStayAsTheyAre` | 放著不同的瓶子時，只有能改變的會變成別的 |
| `whenNothingBrewsItSaysSo` | 空的釀造台寫 `brewing=none` |
| `whatIsStillInItIsTold` | 沒有在釀造時，列出放在裡面的瓶子和材料 |
| `theBlazePowderThatLiesThereCountsAsFuel` | 放在裡面的烈焰粉，每個多算 20 次 |
| `whatWasJustPutInCountsAsBrewing` | 伺服器還沒說開始釀造之前，就當作已經在釀造 |
| `eachNameIsCounted` | 每個名稱只寫一次，附上有幾個 |

### OrderTest

要放什麼進釀造台，或為什麼什麼都不放。

| 測試 | 檢查什麼 |
|---|---|
| `takingOutIsAlwaysPossibleAndPutsNothingIn` | 沒有寫材料時不會拒絕，也不放東西進去，正在釀造時也一樣 |
| `whatIsNoIngredientIsRefused` | 材料寫泥土時，不打開釀造台就拒絕 |
| `anIngredientThatDoesNotChangeTheBottlesSaysWhichItDoes` | 錯誤會列出它能改變的瓶子；AI 要的那種瓶子裡有的話，就列那一種 |
| `whatMakesAnotherBottleSaysOfWhichKind` | 火藥和龍之吐息只寫任何釀好的藥水或飛濺藥水，不會全部列出來 |
| `upToThreeBottlesGoIn` | 有兩個就放兩個，有四個只放三個 |
| `blazePowderIsAddedOnlyWithoutFuel` | 沒有燃料時才放一個烈焰粉；沒有烈焰粉時，錯誤會寫出怎麼取得 |
| `theBlazePowderThatBurnsIsTold` | 寫出放進去當燃料的烈焰粉，錯誤裡也會寫，並和當材料的那個分開 |
| `theBlazePowderToBrewWithDoesNotBurn` | 沒有燃料時拿烈焰粉當材料，需要兩個 |
| `aBrewingStandThatBrewsIsNotDisturbed` | 正在釀造時不放東西進去；原因會寫出正在釀什麼 |
| `bottlesThatThePlayerDoesNotCarryAreNamedWithThoseTheyDo` | 錯誤會列出玩家實際帶著的藥水，沒有就不寫 |
| `whatIsStillInTheBrewingStandIsNotSaidToBeCarried` | 關於瓶子的錯誤會把玩家帶著的和還在釀造台裡的分開寫 |
| `whatComesOutCanGoInAgain` | 釀造台裡的瓶子和玩家帶著的一起算 |
| `withoutThePotionTheOneKindThatTheIngredientChangesIsMeant` | 寫 `potion` 時選材料唯一能改變的那一種，一種都沒有就拒絕 |
| `ofSeveralKindsTheAiMustNameOne` | 有兩種這樣的藥水時，錯誤會寫出是哪兩種 |
| `withoutTheIngredientNothingIsPutIn` | 只有瓶子沒有材料時拒絕 |
| `anErrorTellsWhatWasMoved` | 寫出拿出了什麼、放進了什麼，有動到的才寫 |

### BrewNewsTest

AI 什麼時候會知道釀造台釀好或停下。

| 測試 | 檢查什麼 |
|---|---|
| `whenThePlayerHearsItThatIsToldOnce` | 玩家聽到聲音就算釀好，晚一點也一樣，只說一次 |
| `aBrewingStandThatIsNotHeardInTimeHasStopped` | 時間到了之後 5 秒都沒聽到，就是有東西被拿走了 |
| `whereItIsNotHeardItIsReckoned` | 遠到聽不到時，過了需要的時間就算釀好 |
| `whenThePlayerMayHaveMissedItItIsReckonedToo` | 玩家曾經離那麼遠時也一樣 |
| `farAwayItStandsStill` | 遠到釀造台會停住的那段時間不算 |
| `aBrewingStandThatIsGoneHasStopped` | 不見超過一秒就算停下 |
| `oneThatTheServerPutsBackIsNotGone` | 一秒內又出現就不算 |
| `usingItAgainReplacesWhatThereWasToTell` | 再用一次時，事件或原本的推算會取消，重新開始；空的不再追蹤 |
| `whatTheAiWasNotToldStaysToBeTold` | 回傳錯誤之後，事件還是會說 |
| `aBrewingStandThatWasBusyIsFollowedToo` | 回傳錯誤時，正在釀造的也會追蹤 |
| `eachBrewingStandHasItsOwnNews` | 好幾座釀造台各有自己的事件 |
| `anotherWorldBeginsWithoutNews` | 離開世界時，事件和追蹤的釀造台都會取消 |

## 使用儲物箱（`core/storing`）

### ChestRulesTest

放進儲物箱或拿出來的是什麼、什麼時候不行，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aChestThatOpensAndThatNobodyGuardsIsNotRefused` | 上面沒有東西，也沒有豬布林時，可以打開 |
| `aLidThatCannotOpenIsRefused` | 打不開時，原因會寫出是什麼壓著 |
| `piglinsThatWouldSeeItAreNamed` | 原因會列出會被激怒的豬布林 |
| `withoutANumberAllOfEachItemGoes` | 沒寫數量時，每種物品的每一疊都移動 |
| `withANumberJustSoManyGo` | 有寫數量時就移動那麼多，剛好是全部時也一樣 |
| `theWorstIsPutInAndTheBestIsTakenOut` | 兩把弓裡，放進去的是較差的，拿出來的是較好的 |
| `whatIsNotThereIsNamed` | 玩家沒有帶著或儲物箱裡沒有的物品，原因會全部寫出來 |
| `whenThereAreTooFewNoneGoes` | 不到指定的數量時什麼都不動，原因會寫出有幾個 |
| `whatAChestDoesNotTakeIsNamed` | 原因會寫出不能放進去的物品，例如把界伏盒放進另一個界伏盒 |
| `whatFitsIsNotRefused` | 全部放得下時沒有問題 |
| `withoutRoomTheReasonSaysHowMuchThereIs` | 原因會寫出儲物箱或物品欄每種放得下幾個，放得下的不列 |
| `anErrorAfterTheMoveSaysWhatWasMoved` | 伺服器確認之前就出錯時，會寫出放進去或拿出來了什麼；什麼都沒移動時不寫 |
| `aLookListsWhatIsInIt` | 只看裡面有什麼時的回傳內容，包括大型儲物箱的另一半，以及空的儲物箱 |
| `theReplyTellsWhatWasMovedAndWhatIsCarriedNow` | 放進去和拿出來之後的回傳內容 |
| `whatIsOnlyMissingOrTooManyOnOneSideIsNotPutBack` | 一邊少了、另一邊又多了的，才算伺服器放回去的；玩家撿到的、漏斗拿走的不算 |
| `whatWasTakenBeforeThePlayerCouldIsNotTakenOut` | 玩家真正拿到幾個，就算拿出來幾個 |
| `whatAHopperTakesOutOfTheChestWasPutInAllTheSame` | 放進去之後又被漏斗拿走的，還是算放進去了 |
| `anErrorSaysWhatIsPutBackAndWhatIsNot` | 錯誤會寫出伺服器放回了什麼、留下了什麼；全部放回時就直說 |

## 附魔（`core/enchanting`）

### EnchantRulesTest

放進附魔台的是哪一件物品、什麼時候不行、什麼時候不選某個選項，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `theLeastWornOneThatIsNotEnchantedYetIsChosen` | 有好幾把劍時，放進去的是沒附魔、磨損最少的，一樣時用第一把 |
| `aBookComesOutOfTheSmallestStack` | 有兩疊書時，從比較少的那疊拿 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `whatIsEnchantedAlreadyIsRefusedWithItsEnchantments` | 原因會列出有哪些附魔 |
| `whatNoTableEnchantsIsRefused` | 不能附魔的物品會拒絕，提示會說哪些東西要改用鐵砧附魔 |
| `theOffersAreListedWithWhatTheyNeedAndCost` | 回傳內容列出各個選項，沒有的不列 |
| `aLevelForWhichThereIsNoEnchantmentIsNoOffer` | 選了也沒有作用的選項不列；沒有別的選項時寫 `none=true` |
| `anOfferThatCostsTooMuchLapisLazuliIsRefused` | 青金石剛好夠就接受，少一個就拒絕；附魔台打開後才變少的也一樣 |
| `aBookOutOfAStackNeedsAFreeSlotOnceItIsEnchanted` | 好幾本書裡的一本需要空格，只有一本時不用 |
| `anOfferThatIsThereIsTakenFromItsLevelOn` | 剛好到需要的等級就可以，少一級就拒絕 |
| `anOfferThatIsNotThereIsRefusedWithThoseThatAre` | 原因會列出有哪些選項，或說都沒有；提示會說書櫃放在哪裡才算 |
| `inCreativeModeItCostsNothingAndNeedsNoLevel` | 創造模式沒有等級和青金石也可以選 |
| `theReplyNamesEveryEnchantmentAndWhatIsLeft` | 回傳內容列出附魔、等級和青金石 |
| `inCreativeModeTheLapisLazuliDoesNotTellWhetherItIsEnchanted` | 創造模式不花青金石，所以原因只說物品可能附魔了 |
| `anErrorAfterTheButtonSaysWhatIsKnown` | 原因會說物品可能附魔了，以及青金石有幾個時表示沒有；已經確認時說得到了哪些 |

### EnchantProgressTest

伺服器說完附魔台提供什麼了沒有，以及物品附魔了沒有。

| 測試 | 檢查什麼 |
|---|---|
| `theOffersAreThereOnceEachHasItsEnchantment` | 先等到等級，再等到每個選項的附魔 |
| `anOfferWithoutAnEnchantmentIsWaitedForOnlyASecond` | 附魔一直沒來時只等一秒 |
| `anItemThatTheServerPutsBackEndsIt` | 物品不在附魔台裡時結束 |
| `aServerThatTellsNoOffersEndsIt` | 5 秒都沒有選項時結束 |
| `theOffersComeOnlyOnceSoThatNoneIsTakenTwice` | 有了選項之後就只等物品附魔，不管附魔台顯示什麼 |
| `aServerThatDoesNotEnchantEndsIt` | 選了之後 5 秒物品還沒附魔時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

## 修理（`core/repairing`）

### AnvilRulesTest

放進鐵砧的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `anOrderNeedsSomethingToDo` | 要用掉的東西和名字都沒寫就拒絕，寫了一個就可以 |
| `aCountBelowOneIsRefused` | 0 會拒絕，1 不會 |
| `onlyABookIsChosenByAnEnchantment` | 不是用附魔書時寫了附魔就拒絕 |
| `aNameThatTheGameDoesNotAllowIsRefused` | 名字有遊戲會去掉的字元，或多了一個字元，都會拒絕 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `theMostEnchantedAndThenTheMostWornIsRepairedOutOfTheLargestStack` | 附魔更多但全新的劍不會動，改過名字的鐵錠也不會動 |
| `whatIsNotMeantStaysInTheInventory` | 磨損更多的鎬不會被拿去修，泥土不會被用掉，也不會被取名字 |
| `noMoreIsUsedThanItTakesOrIsThereOrIsAllowed` | 缺幾個四分之一就用幾個鐵錠，但不超過那一疊或 `count` 的數量 |
| `whatIsChangedGoesInFirst` | 先放劍再放鐵錠；命名牌單獨放 |
| `somethingThatLastsLessThanFourUsesIsRepairedOneByOne` | 這種東西一個鐵錠修好一次 |
| `whatIsNotWornIsNotRepaired` | 次數全滿的劍會拒絕 |
| `whatDoesNotFitIsRefused` | 拿泥土修劍會拒絕，把兩個不會磨損的東西合在一起也會拒絕 |
| `whatIsNotCarriedCannotBeUsedUp` | 原因會說缺的是鐵錠、第二把劍還是哪種附魔；有名字的不算 |
| `theBetterOfTwoIsKeptAndThePlainestIsUsedUp` | 三把劍裡留下附魔過的，用掉沒附魔、磨損最多的；附魔不同也不必選 |
| `theOneWithANameIsKept` | 改過名字的劍就算比較差也會留下；兩把都改過名字時不會合在一起 |
| `theOnlyKindOfBookIsUsed` | 兩本一樣的書不用選，改過名字的書不算 |
| `ofSeveralKindsOfBooksTheAiHasToSayWhich` | 原因會列出有哪些書，提示用第一本當例子；寫了附魔就放進對的那本，前面加上 `minecraft:` 也可以 |
| `ofBooksWithTheEnchantmentThePlainestIsUsed` | 三本都有這種附魔的書裡，放進去的是沒有別的附魔的那本 |
| `ofBooksThatAreAsPlainTheAiHasToSayWhich` | 同一種附魔有兩種等級時會拒絕並列出來；寫了等級就放進對的那本，沒有書是那個等級時拒絕 |
| `aBookCanBeNamedByAllThatItHolds` | 只寫一種附魔分不出是哪本書時，用逗號寫好幾種就可以 |
| `ofTwoBooksBothHaveTheEnchantment` | 把兩本書合在一起時，兩本都用附魔來選 |
| `whatHasNoNameYetIsNamedFirst` | 先用沒有名字的，再用叫別的名字的；會算出有幾個已經叫這個名字 |
| `whatHasTheNameAlreadyIsRefused` | 全部都已經叫這個名字時拒絕 |
| `theNameThatItHasStaysWithoutAnotherOne` | 告訴遊戲的是新名字，沒有的話是物品現在的名字，都沒有就是空的 |
| `whatIsTooExpensiveIsRefusedWithItsCost` | 原因會說要花幾級，提示會說怎麼改用另一件同種物品 |
| `aNameThatChangesNothingIsRefused` | 取的名字和物品原本的名稱一樣時拒絕，不一樣就可以 |
| `onlyMoreUsesOrOtherEnchantmentsAreAChange` | 不適合的書會拒絕，同時取名字也一樣；劍還是全新的時，合上另一把也會拒絕；多了附魔或次數才算有改變 |
| `twoBooksMakeABetterOneOrNothing` | 兩本書也一樣，書不會磨損 |
| `aLevelThatIsTooLowIsRefused` | 剛好夠花就可以，少一級就拒絕，創造模式除外。用掉好幾個時，提示才會提到 `count` |
| `theOfferTellsWhatComesOutAndWhatItTakes` | 不寫 `apply` 的回傳內容，修理和取名字各一個 |
| `theReplyTellsWhatWasDoneAndHowTheAnvilIs` | 做完之後的回傳內容，鐵砧和之前一樣、變舊，以及壞掉 |
| `whatComesOutNeedsRoom` | 沒有空位時的原因 |
| `anErrorAfterTakingItSaysWhatIsKnown` | 原因會說可能已經做了，以及哪個數字表示沒有；已經確認時說做出了什麼 |

### GrindstoneRulesTest

放進砂輪的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `theOneThatIsMissedLeastLosesItsEnchantments` | 有好幾把附魔過的劍時，放進去的是附魔最少、磨損最多的；沒附魔的、改過名字的、只有詛咒的和別種工具都不會動 |
| `betweenEqualOnesTheLowerLevelsAreMissedLess` | 三把劍其他都一樣時，放進去的是附魔等級最低的 |
| `oneWithANameLosesThemOnlyWhenThereIsNoOther` | 只有改過名字的劍有附魔時，才會放它進去 |
| `withoutEnchantmentsThereIsNothingToTakeOff` | 原因會說是沒有附魔，還是只有詛咒 |
| `theTwoMostWornPlainOnesAreJoined` | 兩把之中留下比較好的；附魔過的、改過名字的和別種工具都不會動 |
| `joiningNeedsTwoPlainOnes` | 附魔過的和改過名字的不算，提示會說可以改用鐵砧，附魔會留著 |
| `whatDoesNotWearOutIsNotJoined` | 兩疊泥土會拒絕 |
| `joiningHasToGiveMoreUsesThanTheBetterOneHas` | 多一次就可以；和之前一樣多，或什麼都做不出來時拒絕 |
| `anEnchantmentHasToBeGone` | 附魔都還在，或什麼都做不出來時拒絕 |
| `theReplyListsWhatIsTakenOffAndWhatStays` | 沒寫和有寫 `apply` 的回傳內容，用一把會留下詛咒的劍 |
| `theExperienceIsAtLeastHalfOfWhatTheyAreWorth` | 最少和最多的經驗，和原版一樣進位；兩個一樣時只寫一個數字 |
| `theReplyTellsWhatBecomesOfTwo` | 沒寫和有寫 `apply` 的回傳內容，用兩把劍 |

### SmithRulesTest

放進鍛造台的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatTheTableDoesNotTakeIsNamed` | 原因會寫出放不進去的物品、模板和材料，提示會說哪些東西要放在一起 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `whatIsNotCarriedCannotBeUsedUp` | 原因會寫出少了模板、材料還是兩個都少；有名字的不算 |
| `oneOfEachGoesInOutOfTheSmallestStacks` | 先放物品，再放材料和模板；改過名字的留著，也會說有幾個模板 |
| `whatIsInTheFirstSlotIsUsedUpToo` | 模板和材料放在第一格也算 |
| `theBestOneIsChanged` | 有好幾件時改附魔最多的，再來是磨損最少的；有別的紋飾沒關係 |
| `oneThatHasTheTrimAlreadyIsChangedLast` | 比較好但已經有這種紋飾的，排在普通的後面 |
| `whatChangesNothingIsRefused` | 什麼都做不出來，或和之前一樣時拒絕；已經有這種紋飾時原因會寫出來 |
| `theReplyTellsWhatBecomesOfTheTrim` | 沒寫和有寫 `apply` 的回傳內容，用有別種紋飾的盔甲，以及確認之後的原因 |
| `theReplyTellsWhatBecomesOfDiamondGear` | 沒寫和有寫 `apply` 的回傳內容，用一把變成獄髓的劍 |

## 切石頭（`core/cutting`）

### CutRulesTest

切石機能用一種方塊做什麼、什麼時候不切，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatAStonecutterDoesNotCutIsRefused` | 泥土會拒絕，有寫和沒寫要做成什麼都一樣 |
| `whatItDoesNotMakeOfTheBlockIsRefused` | 用石頭做橡木半磚會拒絕；石半磚和只看清單不會 |
| `theListIsInOrderAndTellsHowManyComeOutOfOne` | 可以做的東西照 id 排列，並寫出一個方塊能做幾個 |
| `fewerBlocksThanOrderedAreRefused` | 原因會說有幾個；剛好夠就沒問題 |
| `everythingThatComesOutNeedsRoom` | 原因會說放得下幾個；剛好放得下就沒問題 |
| `theReplyTellsWhatWasMadeAndWhatIsLeft` | 用五個石頭做出十個半磚後的回傳內容 |
| `whatTheServerHasNotCutIsTold` | 一個也沒切，和只切了一部分時的原因 |
| `whatFellOnTheGroundIsTold` | 算出做出來的東西玩家少拿到幾個，拿到一樣多或更多時是零個；原因會說掉了幾個 |
| `anErrorAfterTakingItSaysWhatIsKnown` | 原因會說可能已經做了、怎麼看出沒有做；確認之後則說切了什麼、有幾個掉在地上 |

## 交易（`core/trading`）

### OfferTest

商人的交易項目，以及可以交易幾次。

| 測試 | 檢查什麼 |
|---|---|
| `whatAPotionHoldsAndTheEnchantmentsAreInBrackets` | 藥水的名稱帶有效果，附魔書帶有附魔；其他的只有 id |
| `theIdOrOneOfTheEnchantmentsIsEnoughToNameIt` | 只寫 id、寫完整名稱，或寫好幾種附魔的其中一種，都是指這本書；寫別的附魔就不是 |
| `whatRunsOutFirstLimitsHowOftenItCanBePaid` | 要付兩種東西時，以先用完的為準 |
| `theSlotsLimitHowManyTradesAreDoneAtOnce` | 一次做的次數，不超過一格放得下的每種付出的東西，也不超過滑鼠拿得住的得到的東西 |
| `oneTradeIsAlwaysDone` | 交易一次得到的超過一疊時，還是會做一次 |
| `itIsAsGoodAsBeforeUnlessItCostsMoreOrIsAnotherOne` | 降價沒關係；漲價、要付別的東西或得到別的東西就不行 |

### TraderRulesTest

玩家和誰交易。

| 測試 | 檢查什麼 |
|---|---|
| `theNearestThatTradesIsTaken` | 選最近的，略過不交易的 |
| `oneThatThePlayerCannotClickOnIsPassedOver` | 在東西後面或搆不到的會略過，改選遠一點但點得到的 |
| `saysHowFarTheNextOneIs` | 最近的搆不到時的原因 |
| `saysWhatIsInFrontOfIt` | 前面有東西擋著時的原因 |
| `saysWhenThereIsNone` | 附近沒有人時的原因 |
| `countsWhyNoneTrades` | 原因會寫出小孩、傻子、沒有職業的和正在睡覺的各有幾個 |
| `tellsWhatHelpsToKnowAboutEachReason` | 提示會說傻子永遠不交易。村民怎麼得到職業，寫在去找別的村民之前 |

### TradeRulesTest

選哪一個交易項目、什麼時候不交易，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `theListIsInTheOrderOfTheTrader` | 交易項目的清單，有價錢、還能交易幾次、付得起幾次和附魔 |
| `aWanderingTraderHasNoLevel` | 流浪商人的回傳內容沒有等級 |
| `theOfferIsFoundByWhatItGives` | 選給這種物品的項目 |
| `whatItDoesNotGiveIsRefused` | 原因會列出商人給的所有東西，每種只寫一次 |
| `severalWaysToGetItAreListedAndNoneIsTaken` | 要付的東西不同或附魔不同時，原因會列出這些項目，提示會說怎麼區分 |
| `whatIsPaidTellsThemApart` | 用 `pay` 選出其中一個，寫第二種要付的東西也可以 |
| `whatItDoesNotTakeIsRefused` | 原因會說可以改付什麼 |
| `thePlainOneIsMeantWhenThereIsAnEnchantedOneAsWell` | 普通的和附魔過的都有時，只寫 id 是指普通的 |
| `ofThoseThatDifferOnlyInTheNumbersTheCheapestIsTaken` | 選最便宜的；只有比較貴的還能交易這麼多次時，選比較貴的 |
| `whatIsSoldOutIsRefused` | 原因會說賣完了，或還能交易幾次；剛好交易這麼多次就沒問題 |
| `tooLittleToPayWithIsRefused` | 原因會說缺的東西有幾個；剛好夠就沒問題 |
| `everythingThatComesOutNeedsRoom` | 原因會說放得下幾次交易的；剛好放得下就沒問題 |
| `theReplyTellsWhatCameInAndWhatWasPaid` | 交易五次後的回傳內容，以及付兩種東西交易一次後的 |
| `whatWasPaidIsNotReckonedFromThePrice` | 中間降價時，回傳內容寫的是真正付掉的數量 |
| `whyOnlyAPartWasTradedIsTold` | 伺服器拒絕、空位沒了或項目變了的原因，在第一次交易之前和做了幾次之後都試 |
| `whatFallsOnTheGroundIsTold` | 沒有空位可放的原因，在第一次交易之前和做了幾次之後都試 |
| `anErrorInBetweenSaysWhatIsKnown` | 原因會說完成了幾次、哪些可能已經完成，以及怎麼看出沒有完成 |

## 穿脫裝備（`core/equipping`）

### EquipRulesTest

穿上哪一件，以及哪些不能穿上或脫下。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsAskedForIsPutOn` | 選中指定的物品，不是別的 |
| `itChangesPlacesWithWhatIsWorn` | 那個位置穿著別的東西時，還是可以穿上，就算原本的比較好 |
| `ofSeveralTheOneWithTheMostEnchantmentsIsPutOn` | 附魔種類多的優先，比剩餘次數重要 |
| `ofThoseTheOneThatLastsLongestIsPutOn` | 再選剩餘次數最多的，一樣多時選第一件；不會磨損的最耐用 |
| `whatIsToBeRepairedIsPutOnOnlyWhenThereIsNoOther` | 快壞的好裝備排最後，沒有別件時才穿 |
| `whatIsWornIsChangedOnlyForABetterOne` | 帶著的和身上穿的一樣好時不換 |
| `whatIsWornNeedNotBeCarried` | 已經穿在身上，又沒有帶著別件時，算成功 |
| `whatIsNotCarriedCannotBePutOn` | 拒絕，原因會列出帶著哪些能穿的，每種只寫一次 |
| `whatCannotBeTakenOffAgainIsNotPutOn` | 有綁定詛咒的會拒絕；有別件時穿別件 |
| `whatIsCursedStaysOn` | 身上穿的有綁定詛咒時，不能換也不能脫 |
| `aStackCannotChangePlacesWithWhatIsWorn` | 疊了好幾個時，那個位置沒穿東西才能穿上 |
| `itIsOnOnceWhatIsWornHasChanged` | 穿著的換成另一種物品就算穿上，就算比原本的差；同一種物品時，要比原本的好 |
| `whatIsWornCanBeTakenOff` | 身上穿的可以脫下 |
| `whatIsNotWornCannotBeTakenOff` | 拒絕，原因會列出身上穿了什麼 |
| `theReplyNamesWhatWasTakenOffForIt` | 回傳內容有穿上的東西、剩餘次數和換下來的東西 |

## 選擇哪一疊、東西到了哪裡（`core/items`）

### StackTest

同一種物品有好幾疊時從哪一疊拿，`drop` 等工具會用到。

| 測試 | 檢查什麼 |
|---|---|
| `onlyTheItemItselfIsCounted` | 這種物品的每一疊都算進去，其他的不算 |
| `smallStacksGoFirstEitherWay` | 先拿最少的那疊，不夠的才從下一疊拿；送出去和拿進來都一樣 |
| `thePlainestAndMostWornIsMissedLeast` | 要送出去時：附魔最少的優先，再來是剩餘次數最少的，再來是排在前面的 |
| `theBestHasTheMostEnchantmentsAndThenTheMostUses` | 要拿進來時：附魔最多的優先，再來是剩餘次數最多的，再來是排在前面的 |
| `whatDoesNotWearOutLastsLongest` | 不會磨損的，當作剩餘次數最多 |
| `withTooFewAllOfThemGo` | 比要的少時，全部拿走 |

### ArrivalProgressTest

飛向玩家的東西（例如 `fish` 釣到的）要追蹤多久。

| 測試 | 檢查什麼 |
|---|---|
| `aCatchIsFollowedUntilThePlayerHasIt` | 東西一進到物品欄就結束 |
| `aLineWithoutACatchIsOverSoon` | 什麼都沒有時，半秒後結束 |
| `aCatchCanBeInTheInventoryBeforeItIsSeen` | 這段時間裡出現在物品欄的也算，就算沒有看到它飛過來 |
| `aCatchThatFloatsIsNotFollowedForever` | 一直在動的東西追蹤 3 秒 |
| `oneThatLiesOnTheGroundIsWatchedALittleLonger` | 躺著不動的再看 5 刻 |
| `oneThatBouncesIsNotFollowedForever` | 時而躺著、時而移動的，不會重新計算 |
| `theInventoryCanTakeSomeTicksToFollow` | 東西消失後，有半秒的時間可以出現在物品欄 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程，剛好在自己說的最長時間結束 |

### GainTest

物品欄多了什麼，用在客戶端沒看到東西飛過來的時候。

| 測試 | 檢查什麼 |
|---|---|
| `anItemInAnEmptySlotIsNew` | 出現在空格裡的東西 |
| `soIsMoreOfAStack` | 一疊多了一個，只說多的那一個 |
| `whatFillsUpAStackAndBeginsAnotherIsOne` | 10 個墨囊分進兩格，會說是 10 個 |
| `itIsToldAsItIsInItsSlot` | 原本就有一把弓時，新的那把會說它自己的附魔和剩餘次數 |
| `aRodThatIsCaughtIsNotTakenForTheOneInHand` | 手上的釣竿同時會損耗，但新的是另一支 |
| `whatOnlyChangesItsPlaceIsNotNew` | 玩家搬動的東西不算 |
| `norIsWhatIsUsedUp` | 變少的也不算 |
| `countsHowManyMoreThereAreOfAnItem` | 所有格子合計，某樣東西變多、變少或不變 |

## 丟東西（`core/dropping`）

### DropRulesTest

丟哪幾堆，往哪個方向丟。

| 測試 | 檢查什麼 |
|---|---|
| `withoutANumberAllOfItGoes` | 沒寫數量時，這種物品全部丟掉，其他的不動 |
| `smallStacksGoFirst` | 先丟最少的那堆，不夠的才從下一堆拿 |
| `theLastStackIsLeftAloneWhenTheOthersAreEnough` | 用不到的那堆不會動 |
| `anEnchantedToolStaysAsLongAsPossible` | 沒附魔的比附魔的先丟，即使附魔的更舊 |
| `ofToolsTheMostWornOneGoesFirst` | 都沒附魔時，先丟剩餘次數最少的 |
| `ofEqualStacksTheFirstOneGoes` | 條件都一樣時，先丟物品欄裡排在前面的那堆 |
| `whatIsNotCarriedCannotBeDropped` | 沒帶著時拒絕 |
| `exactlyAsManyAsAreCarriedCanGo` | 要丟的數量剛好等於帶著的數量時，全部丟掉 |
| `whenThereAreTooFewNoneGoes` | 帶的比要丟的少時拒絕，原因寫出有幾個 |
| `itIsThrownAsFarAwayAsPossible` | 沒有目標時，選最後離玩家最遠的方向 |
| `itIsThrownAsCloseToTheTargetAsPossible` | 有目標時，選最後離目標最近的方向 |
| `aWayOnWhichItComesBackIsNotTaken` | 會被撿回來的方向不選，即使落點比較遠 |
| `whereItAlwaysComesBackNothingIsThrown` | 每個方向都會被撿回來時拒絕，原因寫出會落在哪裡 |
| `nothingIsThrownTowardATargetTooClose` | 有目標時也一樣，原因會寫出目標 |

## 使用物品（`core/using`）

### UseRulesTest

`use` 能用哪些物品，其他的告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatThePlayerCarriesCanBeUsed` | 能用而且玩家帶著的物品，不會拒絕 |
| `usesAnItemOnAPlaceSeveralTimes` | 用在位置上時，`count` 可以是 1 到 64 |
| `needNotBeToldHowOften` | 可以省略 |
| `refusesToUseItNeverOrTooOften` | 0 和 65 會拒絕 |
| `usesItOnlyOnceOnAnAnimal` | 沒有給位置時會拒絕 |
| `tellsHowOftenItWasUsedBeforeItEndedEarly` | 提早結束時，錯誤會說已經用了幾次；一次都沒用就不提 |
| `tellsOfAUseThatTheServerMayStillCarryOut` | 伺服器還沒確認的那一次，也會說明 |
| `whatIsNotCarriedCannotBeUsed` | 沒有帶著就拒絕，原因列出帶著哪些能用的，每種一次 |
| `saysWhenThereIsNothingToUse` | 沒有任何能用的時，會直接說明，提示要先去取得 |
| `anItemItDoesNotWorkWithIsRefused` | 不能用的物品會拒絕，原因列出哪些能用 |
| `namesTheToolForSuchAnItem` | 該用別的工具時，提示會寫出是哪一個 |
| `whatAnimalsTakeCanBeUsed` | 只能用在動物上的物品，也不會拒絕 |
| `listsWhatAnimalsTakeToo` | 原因也會列出玩家帶著哪些能用在動物上的 |
| `knowsWhatIsForPlaces` | 分得出哪些物品能用在位置上 |
| `knowsWhatIsThrown` | 分得出哪些物品可以丟出去 |

### UseTargetTest

AI 是不是只給了一個目標，而且是這個物品能用的。

| 測試 | 檢查什麼 |
|---|---|
| `anItemForPlacesTakesAPosition` | 用在位置上的物品，可以給位置 |
| `anItemForAnimalsTakesAnAnimalOfThatKind` | 用在動物上的物品，可以給它能用的那種動物 |
| `theKindMayBeWrittenInFull` | 動物前面可以寫 `minecraft:` |
| `anItemForBothTakesEither` | 桶子兩種都可以給 |
| `anItemForPlacesTakesNoAnimal` | 用在位置上的物品，給動物會拒絕，提示會要求給位置 |
| `anItemForAnimalsTakesNoPosition` | 用在動物上的物品，給位置會拒絕，提示會列出能用在哪些動物上 |
| `anotherKindOfAnimalIsRefused` | 物品對那種動物沒有用時也會拒絕 |
| `namesTheToolThatDoesSomethingElseWithTheItem` | 物品還能用別的工具做別的事時，提示也會寫出是哪一個 |
| `withoutATargetTheHintNamesAllThatTheItemTakes` | 沒有給目標時，提示會列出這個物品能用在什麼上 |
| `whatIsThrownNeedsNoTarget` | 終界之眼可以不給目標 |
| `theHintSaysThatItCanBeThrown` | 給它動物而被拒絕時，提示會說它可以丟出去 |
| `anyPartOfATargetIsMoreThanNothing` | 只要給了一個座標或動物，就算有給目標，但不一定完整 |
| `onlyAWholePositionAloneIsAPlace` | 三個座標都給、又沒有給動物，才算是一個位置 |
| `twoTargetsAreRefused` | 位置和動物都給會拒絕，位置不完整時也一樣 |
| `aPartOfAPositionIsRefused` | 位置不完整會拒絕，原因會寫出少了什麼 |

### AnimalRulesTest

有好幾隻動物時，物品用在哪一隻上。

| 測試 | 檢查什麼 |
|---|---|
| `theNearestIsTaken` | 挑最近的 |
| `oneThatItDoesNothingToIsPassedOver` | 物品對牠沒有用的會跳過 |
| `oneThatThePlayerCannotClickOnIsPassedOver` | 玩家看不到或搆不到的也會跳過 |
| `aGrownOneComesBeforeAYoungOne` | 先挑成年的，就算幼年的比較近 |
| `aYoungOneIsTakenWhenThereIsNoOther` | 沒有成年的可以挑時，才挑幼年的 |
| `saysHowFarTheNextOneIs` | 搆不到時，原因會寫出物品對牠有用的最近一隻在哪裡、有多遠 |
| `saysWhatIsInFrontOfIt` | 夠近但被擋住時，原因會寫出前面是什麼 |
| `saysWhenThereIsNone` | 沒有這種動物時，會直接說明 |
| `countsWhyItDoesNothingToAny` | 對每一隻都沒有用時，原因會寫出各種理由有幾隻，提示會叫玩家去遠一點的地方找 |
| `tellsWhatHelpsToKnowAboutEachReason` | 提示也會附上每種理由有用的資訊，例如羊毛什麼時候長回來 |
| `tellsWhyAPiglinTakesNoGold` | 豬布林也一樣：豬布林蠻兵、正在追打別人的，以及手上已經有黃金的。什麼時候再呼叫一次，寫在去找別隻之前；只是有用的資訊寫在後面 |
| `namesAnotherOneWhenEnoughWereTried` | 試過的數量到上限時，提示會寫出一隻還沒試過的 |

### AnimalProgressTest

把物品用在動物上時，每個 tick 要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `itIsDoneOnceTheServerHasDoneIt` | 先點、再等，伺服器做了就完成 |
| `theServerCanAnswerBeforeTheNextTick` | 點完的下一個 tick 就可能完成 |
| `anotherAnimalIsTriedWhenNothingComesOfIt` | 沒有反應時換另一隻動物 |
| `onlySomeAnimalsAreTried` | 試過五隻就放棄 |
| `somethingThatStaysInTheWayEndsIt` | 太久都沒辦法點時會結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最長的過程剛好用完這個動作的 tick 上限 |

### BarterRulesTest

什麼時候不能和豬布林以物易物。

| 測試 | 檢查什麼 |
|---|---|
| `givesFromOneToAStack` | 1 到 64 個，或沒有寫，都可以；0 和 65 會拒絕 |
| `needsSomethingThatCalmsPiglins` | 沒有穿黃金裝備會拒絕，提示會寫出可以穿上的，或可以合成的 |
| `saysThatThereIsNoPiglin` | 附近沒有豬布林或豬布林蠻兵時，會直接說明 |
| `saysWhatKeepsThePlayerFromClicking` | 原因會寫出玩家在忙什麼，或有東西擋著 |
| `saysWhyAPiglinCanLeaveTheGold` | 豬布林沒有拿走金錠時，提示會說明只有伺服器才知道的原因 |
| `saysThatThePiglinKeepsLooking` | 牠一直不把金錠收起來時，原因會說明 |

### GiftProgressTest

從點擊到豬布林看完一個金錠，每一刻要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `isAnsweredOnceThePiglinHasPutTheGoldAway` | 點擊、等待、拿走、在牠拿著時等待，不再拿著時就有結果 |
| `theServerCanAnswerTheClickBeforeTheNextTick` | 可以馬上就被拿走 |
| `thePiglinCanBeSeenWithTheGoldALittleLater` | 有半秒的時間，可以等到看見豬布林拿著金錠 |
| `doesNotClickAgainWhenThePiglinTakesNothing` | 5 秒內沒有拿走就結束，不會再點一次 |
| `norWhenTheKeyIsNoLongerSeenAsPressed` | 按鍵看起來不再按下時，也不會再點一次 |
| `somethingThatStaysInTheWayEndsIt` | 3 秒內都沒辦法點就結束 |
| `doesNotWaitForeverForAPiglinThatKeepsLooking` | 豬布林看的時間到原版的兩倍時就結束 |
| `saysWhatIsNotKnownYet` | 點擊前沒有；之後是有沒有拿走；再來是會換到什麼 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程，剛好在自己說的最長時間結束 |

### BarterProgressTest

一次 `barter` 什麼時候結束。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnUntilThereAreEnough` | 一直到給完想要的數量 |
| `enoughIsNotStoppedByAnythingElse` | 給夠了就不寫 `stopped`，就算時間到了、金錠也沒了 |
| `givesNoMoreWhenTheTimeIsNearlyUp` | 再給一個可能來不及的那一刻起，就是 `stopped=time_up` |
| `withoutGoldItDoesNotBegin` | 沒有金錠是錯誤，會說怎麼取得 |
| `norGoOn` | 給了一個之後用完，是 `stopped=no_gold` |
| `theLastOneIsAnsweredInTime` | 最後一個金錠和換到的東西，都來得及在 140 秒內回傳 |

### BartersTest

回傳內容和錯誤怎麼寫給了幾個金錠、換到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `listsWhatThePlayerGotAndWhereTheRestIs` | 玩家拿到的每種一行，掉在別處的一行並寫 `pos` |
| `whatThePlayerGotOnlyAPartOfIsOneAllTheSame` | 一疊只拿到一部分時，拿到的和剩下的各寫一行，但只算換到一樣東西 |
| `whatBecameOfItCanBeToldAnew` | 之前說過的會清掉，不會重複計算 |
| `saysHowManyBroughtNothing` | `for_nothing` 是什麼都沒換到的金錠有幾個 |
| `anErrorBeforeAnythingWasGivenStaysAsItIs` | 還沒給第一個時的錯誤，不會多寫什麼 |
| `anErrorSaysWhatWasGivenAndThrown` | 之後的錯誤會說給了幾個、換到什麼，還在飛的也算 |
| `anErrorSaysThatThePiglinStillLooksAtTheLastOne` | 最後一個還可能換到東西時，會說明 |
| `anErrorSaysThatThePiglinMayHaveTakenOne` | 伺服器還沒說最後一個有沒有被拿走時，會說明；第一個也一樣 |

### BucketRulesTest

桶子和瓶子能裝什麼，水和熔岩能倒在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `whatFlowsFillsNoBucket` | 流動的水或熔岩不能舀 |
| `anythingElseFillsNoBucketEither` | 不是水也不是熔岩的東西也不能 |
| `aBottleTakesOnlyWater` | 玻璃瓶不裝熔岩，也不裝流動的水 |
| `namesTheSourcesThatThePlayerSees` | 提示會列出看得到的源頭 |
| `waterIsNotPouredWhereItEvaporates` | 在地獄不倒水 |
| `lavaDoesNotEvaporate` | 熔岩不會因此被拒絕 |
| `waterMayBePoured` | 水可以倒在空的位置 |
| `nothingIsPouredIntoASourceOfTheSame` | 不倒進同一種源頭 |
| `waterIsNotPouredIntoASourceOfLava` | 不把水倒進熔岩源頭，提示會說怎麼讓它變成黑曜石 |
| `lavaIsPouredWhereItHardens` | 熔岩可以倒在會變成黑曜石的位置，那裡原本是水也可以 |
| `lavaIsNotPouredWhereItWouldFlow` | 其他位置都不行，提示會說哪裡可以 |

### FireRulesTest

打火石能用在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `fireMayBeLitWhereNothingBurns` | 附近沒有會燒的東西時可以點火 |
| `fireIsNotLitWhereItWouldSpread` | 會燒到附近方塊的位置不行，原因會寫出是哪個方塊，提示會說要離多遠 |
| `soulFireDoesNotSpread` | 靈魂火可以點在那裡 |
| `aPortalMayBeLitBesideWhatBurns` | 地獄傳送門也可以 |

### TargetRulesTest

物品對哪些方塊有用。

| 測試 | 檢查什麼 |
|---|---|
| `saysWhatAToolIsForWhenItDoesNothing` | 鋤頭、蜂巢或剪刀對方塊沒有用時會拒絕，提示會說它能用在什麼上 |
| `anotherItemThatDoesNothingIsForAnotherBlock` | 表裡沒有的物品也一樣，提示會說用在別的方塊上 |
| `namesWhatLiesOnTheGround` | 只是被地面上的東西擋住時，原因會寫出是什麼，提示會說先破壞它 |
| `doesNotSendToBreakWhatThePlayerMayNot` | 玩家不能破壞它時，例如水，提示就不會這樣說 |
| `aToolThatDoesNothingFromBelowNeedsAnotherSide` | 除了底面幾乎看不到時，提示會說要走到看得到上面的地方 |
| `aComposterTakesPlants` | 堆肥桶收的物品可以用在上面 |
| `aComposterTakesNothingElse` | 別的物品不行，提示會說堆肥桶收什麼，以及滿了的可以用任何物品清空 |
| `boneMealMayBeUsedOnWhatGrows` | 骨粉能用在現在會長的植物上 |
| `boneMealIsNotUsedOnWhatNeverGrows` | 石頭不行，提示會說骨粉能用在什麼上 |
| `boneMealIsNotUsedOnWhatDoesNotGrowNow` | 現在不會長的植物不行，提示會說可能的原因 |
| `anEyeMayBePutIntoAnEmptyFrame` | 終界之眼能放進還沒有眼睛的終界傳送門框架 |
| `anEyeGoesOnlyIntoAFrame` | 別的方塊不行，提示會說框架在哪裡 |
| `aFrameTakesOneEye` | 已經有眼睛的框架不行 |

### EyeRulesTest

丟出終界之眼卻看不出方向的情況。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeMayBeThrownInTheOverworld` | 在主世界可以丟 |
| `aDimensionOfADataPackCanHaveStrongholds` | 在原版沒有的維度可以試試看 |
| `noEyeIsThrownInTheNetherOrTheEnd` | 在地獄和終界會拒絕 |
| `saysThatNoneWasUsedUpWhenNoneFlew` | 眼睛沒有飛出去時，錯誤會說沒有用掉，以及可能的原因 |
| `saysWhenTheEyeWasNotInSightForLongEnough` | 眼睛太早不見或一直沒出現時，錯誤會說已經丟出一顆 |

### EyeFlightTest

從終界之眼的飛行看出要塞在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeThatHasHardlyMovedTellsNothing` | 飛不到 1 格時還看不出什麼 |
| `afterABlockItTellsTheDirection` | 飛了 1 格就夠 |
| `anEyeThatDivesStraightDownIsClearToo` | 直直往下 1 格也夠 |
| `namesAPointFarAlongTheWay` | 回傳方位，以及那個方向 1000 格遠的一點，高度和玩家相同 |
| `theDirectionIsTheSameAfterTheFirstBlock` | 只飛 1 格和飛完全程，指出的是同一點 |
| `anEyeThatDivesIsNearTheStronghold` | 往下鑽代表很近，回傳要塞的起點 |
| `anEyeThatRisesFasterThanItFliesToTheSideIsNear` | 在 y=0 以下，往上飛得比往旁邊多，也代表很近 |
| `anEyeThatIsStillOnItsWayTellsTheSamePlace` | 還在飛的時候和飛到之後，說出的是同一個位置 |
| `anEyeRightAboveAStrongholdTellsThePlaceToo` | 完全沒有往旁邊飛時也一樣 |
| `anEyeThatRisesToTheCornerOfAChunkIsNear` | 從 y=0 以下飛向區塊的角落，就代表很近，不管停在多高 |
| `anEyeThatPassesACornerElsewhereIsNotNear` | 從 y=0 以上丟，或角落超過 12 格遠、在眼睛後方、不在路線上，都不算很近 |
| `withoutACornerOnItsWayAnEyeThatIsNotAtTheEndTellsOnlyThatItIsNear` | 往下鑽卻不是飛向角落時，還沒飛到之前只說 `near=true` 和方向 |
| `anEyeThatIsSeenLateIsNotNear` | 指路的眼睛就算前 3 格沒看到，也不會誤認成很近 |

### EyeWaysTest

兩顆終界之眼的路線在哪裡交叉。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstEyeTellsOnlyTheWay` | 一顆眼睛只說出方向和路上的一點 |
| `theSecondFromTheSideTellsWhereTheStrongholdBegins` | 從別的地方再丟一顆，就說出要塞的起點 |
| `itIsTheExactPlaceAlthoughTheEyesAreSeenALittleBesideTheirWay` | 兩顆看到的位置都偏了量到的最大誤差時，說出的位置還是準確的 |
| `anEyeFromNearlyTheSameWayTellsOnlyTheWay` | 從同一個地方、從路線前方，或只偏旁邊 30 格丟，都不會說出位置 |
| `anEyeThatWasNotFollowedFarIsLessExact` | 只看到它飛 1 格時，偏旁邊 80 格也不會說出位置 |
| `waysToTwoStrongholdsDoNotCrossAtTheCornerOfAChunk` | 交叉點不在區塊角落時不會說 |
| `waysThatCrossBehindTheEyesTellOnlyTheWay` | 交叉點在眼睛後方時也不會說 |
| `waysThatCrossBehindOnlyOneOfTheEyesTellOnlyTheWayToo` | 交叉點在一顆的前方、另一顆的後方時也不會說 |
| `anEyeIsComparedWithAllThatWereThrownBefore` | 會和之前每一顆比較，不只是上一顆 |
| `theMostExactCrossingCounts` | 有兩個交叉點時，說出比較準確的那個 |
| `theWaysAreForgottenWhenThePlayerLeavesTheWorld` | 忘掉之後，下一顆只說出方向 |
| `theyAreForgottenInAnotherDimension` | 換了維度也一樣 |
| `theyAreForgottenWhenAStrongholdIsFound` | 有一顆說很近之後，下一顆也一樣 |

### EyeProgressTest

終界之眼要看多久。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeIsFollowedUntilThePlayerHasItAgain` | 飛行和掉落時都繼續看，直到玩家撿回來 |
| `anEyeThatWasThrownCanTakeSecondsToAppear` | 用掉了一顆卻還沒看到時，最多等 5 秒 |
| `theItemCanTakeSomeTicksToArrive` | 眼睛不見後，等掉落物半秒 |
| `anEyeThatNeverStopsFlyingIsNotFollowedForever` | 一直在飛的，最多看 9 秒 |
| `norIsOneThatFallsVeryDeep` | 一直往下掉的，最多看 3 秒 |
| `anEyeOnTheGroundIsWatchedALittleLonger` | 躺在地上後再看半秒，因為火或仙人掌還可能毀掉它 |
| `theLongestCourseEndsWithinTheMostTicks` | 最久的情況也不會超過動作宣告的 tick 數 |

## 切換方塊（`core/switching`）

### SwitchRulesTest

點一下會讓門、控制桿、中繼器之類的方塊變成什麼狀態，什麼時候不點，以及怎麼回報。

| 測試 | 檢查什麼 |
|---|---|
| `eachKindHasItsOwnWords` | 門是 open 或 closed，控制桿和按鈕是 on 或 off，其他方塊也各有自己的說法 |
| `aClickGoesToTheNextState` | 每點一下，中繼器的延遲多一級，4 之後回到 1 |
| `aRepeaterTakesUpToThreeClicks` | 最多要點幾下，時間上限會用到 |
| `eachClickHasItsTimeAndWhatComesOffInTheEnd` | 切換一扇門和一個中繼器最多要多久 |
| `onlyWhatIsSetNeedsBuilding` | 冒險模式不能設定中繼器、比較器和日光感應器，但可以用門、控制桿和按鈕 |
| `aRepeaterHasToBeTold` | 中繼器沒有寫延遲，或寫了不存在的延遲，會拒絕 |
| `aDoorHasToBeTold` | 門沒有寫狀態會拒絕，錯誤會說它現在是什麼狀態 |
| `aLeverAndAButtonNeedNotBeTold` | 控制桿和按鈕寫不寫狀態都可以 |
| `theStateHasToFitTheBlock` | 別種方塊的狀態會拒絕，提示會說有哪些 |
| `aButtonCannotBeSwitchedOff` | 按鈕不接受 `off`，因為它會自己彈起來 |
| `whatTheAiWantsIsTheTarget` | 有寫狀態時，就是要變成那個狀態 |
| `withoutAWishALeverChangesAndAButtonGoesOn` | 沒有寫時，控制桿會換成另一個狀態；按鈕則要變成 on，已經是 on 也一樣 |
| `saysWhatThePlayerDoes` | 錯誤和畫面上的狀態列怎麼稱呼這個動作 |
| `clicksWhenTheStateIsAnotherOne` | 門在另一個狀態時，沒有理由不點 |
| `doesNotClickWhenTheStateIsRight` | 狀態已經對了就不點，鐵門也一樣 |
| `anIronDoorDoesNotOpenByHand` | 鐵門會拒絕，提示會說怎麼打開 |
| `nothingOpensUnderAPlayerWhoWouldGetHurt` | 玩家會掉太深時，腳下的地板門不打開 |
| `nothingIsSwitchedThatLetsGravelFallWhereThePlayerIs` | 礫石會因此掉到玩家身上，或讓玩家腳下垮掉時，不打開也不關上 |
| `tellsTheStateThatTheServerHasConfirmed` | 點下去之後的回傳內容 |
| `anErrorAfterTheFirstClicksTellsWhatTheyHaveDone` | 中繼器要點的次數沒有點完時，錯誤會說它到了哪一級 |
| `onlyAClickThatHasWorkedTellsOfAChange` | 點過之後的回傳內容表示有改變；不用點的回傳內容和錯誤都不算 |

## 釣魚（`core/fishing`）

### FishRulesTest

用哪一支釣竿、AI 可以要求釣幾次，以及錯誤怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `aCountOfOneTo64IsFine` | 可以要求釣 1 到 64 次，也可以不寫 |
| `anyOtherCountIsRefused` | 0 和 65 會拒絕 |
| `withoutARodThereIsNoFishing` | 沒有釣竿會拒絕，提示會說怎麼合成 |
| `theRodInHandIsTaken` | 一樣的釣竿有好幾支時，用手上的 |
| `otherwiseTheFirstOne` | 手上沒有時，用第一支 |
| `theOneWithTheMostEnchantmentsComesFirst` | 用附魔最多的，就算手上拿的是另一支 |
| `anEnchantedOneKeepsItsLastUses` | 有附魔的釣竿剩 10 次時留著等修理，剩 11 次時還能用 |
| `noRodIsUsedUntilItBreaks` | 普通釣竿剩 5 次時不用，因為浮標勾到生物時會消耗這麼多；剩 6 次時還能用。全部都快壞時會拒絕 |
| `oneThatDoesNotWearOutIsTaken` | 不會損壞的釣竿隨時能用 |
| `saysWhyNoCastIsPossible` | 沒有站穩、沒有水，以及不一定拋得進水裡時的錯誤 |
| `saysWhereTheBobberIsInstead` | 浮標落在方塊上或勾到生物時的錯誤 |

### BobberTest

浮標怎麼飛，用來決定拋的時候玩家要看哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `aLevelCastStartsAheadOfTheEyes` | 拋出時從哪裡開始、有多快 |
| `aSteepLookCastsNoSteeperThanVanilla` | 往正下方或正上方看時，拋出的角度不會比原版允許的更陡 |
| `chanceMakesItFasterOrSlower` | 隨機會讓速度差多少 |
| `itFallsAndSlowsDownInEveryTick` | 每一刻下墜多少、變慢多少 |
| `itFloatsOnForAWhile` | 浮標進到水裡後還會漂多遠 |
| `thePitchGetsItToTheWater` | 在平坦的岸邊，3 到 12 格外的水都拋得到，誤差在半格以內 |
| `alsoFromHighAbove` | 水在下方 12 格、距離 5 到 12 格時也一樣 |
| `nearerWaterNeedsALookFurtherDown` | 水越近，玩家要看得越低 |

### CastProgressTest

從拋出到收回，每一刻要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `castsWaitsForABiteAndReelsIn` | 拋出、等待、上鉤時收線，線收回後結束 |
| `aBiteMayTakeLong` | 浮標浮著時，等多久都可以 |
| `theKeyIsPressedAgainOnlyUntilItWorks` | 按鍵按成功之前會一直試，成功後不會再按，因為再按會有相反的效果 |
| `reelsInAlsoWhenTheBiteIsOver` | 魚在這時跑掉了，還是會收線 |
| `aLineThatIsOutAlreadyIsNotCastAgain` | 一開始線就在水裡時，直接用 |
| `aLineCanComeInByItselfWhileItIsReeledIn` | 還沒按鍵線就不見了，也算收回 |
| `whatTheBobberCatchesOnTheWayIsReeledIn` | 浮標勾到生物時會收回，並知道原因 |
| `aBobberThatStaysOnABlockIsReeledIn` | 浮標落在方塊上超過 10 刻時也會收回 |
| `alsoWhenItIsNotAlwaysSeenToLieThere` | 這幾刻不一定要連續 |
| `oneThatOnlyTouchesItIsNot` | 浮標進到水裡後，會重新計算 |
| `aBobberThatDoesNotComeDownIsReeledIn` | 過了 5 秒，浮標既不在水裡也不在方塊上，就會收回 |
| `oneThatWasInTheWaterMayBob` | 進過水裡的浮標，不必每一刻都在水裡 |
| `reelsInWhenItIsTime` | 該結束呼叫時，沒有魚上鉤也會收線 |
| `aLineThatIsGoneEndsIt` | 沒有人收線，浮標卻不見了，就結束 |
| `aPlayerWhoCannotPressTheKeyEndsIt` | 玩家太久不能拋竿就結束 |
| `alsoWhenTheLineIsOut` | 太久不能收線也一樣；上鉤之前等的時間不算 |
| `aServerThatDoesNotCastEndsIt` | 點擊後一直沒有浮標就結束 |
| `oneThatDoesNotReelInDoesToo` | 點擊後浮標一直還在也結束 |
| `theLongestCastIsOutWithinItsTicks` | 最慢的拋竿，剛好在自己說的最長時間結束 |
| `theLongestPullEndsWithinItsTicks` | 最慢的收線也是 |

### CatchesTest

回傳內容和錯誤怎麼說釣到的東西。

| 測試 | 檢查什麼 |
|---|---|
| `catchesOfAKindAreCountedTogether` | 每種一行；一次釣到 10 個墨囊算一次 |
| `whatThePlayerDoesNotHaveIsToldForEach` | 掉在某處的有 `pos`，不見的有 `lost=true` |
| `theReplySaysWhyItEndedEarly` | `stopped` 會說為什麼比要求的少 |
| `aRodThatDoesNotWearOutHasNoUses` | 釣竿不會損壞時省略 `uses` |
| `theReplySaysWhereThereIsNoTreasure` | 只有在沒有寶藏的水裡才寫 `treasure=false` |
| `anErrorTellsWhatWasCaughtBefore` | 錯誤會列出之前釣到的東西 |
| `itAlsoTellsWhatIsStillOnItsWay` | 被打斷時玩家還沒拿到的東西有 `coming=true` |
| `withoutACatchItStaysAsItIs` | 什麼都沒釣到時，就是原本的錯誤 |

### FishProgressTest

要不要再拋一次。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnUntilThereAreEnough` | 釣到要求的次數才停 |
| `enoughIsNotStoppedByAnythingElse` | 次數夠了就沒有 `stopped`，就算時間到了、釣竿也用完了 |
| `castsNoMoreWhenTheTimeIsNearlyUp` | 來不及收回時，不再拋 |
| `withoutRoomItDoesNotBegin` | 沒有空格會拒絕 |
| `norGoOn` | 最後一格被釣到的東西占用時，以 `inventory_full` 結束 |
| `withoutARodItDoesNotBegin` | 沒有可以用的釣竿會拒絕 |
| `norGoOnWithoutOne` | 最後一支釣竿在途中用完時，以 `no_rod` 結束 |
| `theLineComesInWhileThereIsTimeToAnswer` | 從什麼時候開始，還在水裡的線必須收回 |
| `theLongestCourseEndsWithinTheMostTicks` | 最後一次拋竿、收線和追蹤釣到的東西，合起來不超過 140 秒 |

## 攻擊（`core/attacking`）

### AttackRulesTest

打哪一隻，以及不能打時告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theNearestIsHit` | 打最近的 |
| `oneThatCannotBeClickedOnIsPassedOver` | 跳過看不到或搆不到的 |
| `oneThatIsSparedIsPassedOver` | 也跳過不能打的，例如已馴服的 |
| `ofTwoThatHitBackTheOneThatIsNotHurtYetIsHit` | 兩隻都會還手時，打現在推得開的那隻，即使牠比較遠 |
| `oneThatHitsBackComesBeforeAnAnimal` | 會還手的比已經打過的動物優先 |
| `anAnimalThatWasHitIsFinishedFirst` | 先殺死打過的動物，再打下一隻 |
| `aGrownAnimalComesBeforeAYoungOne` | 先打成年的，即使幼年的比較近 |
| `oneThatIsAngryIsWaitedFor` | 正在追玩家的還搆不到時，等牠過來 |
| `oneThatWasPushedAwayIsWaitedFor` | 被推開的也等牠回來 |
| `oneThatDoesNotComeIsOutOfReach` | 沒在追玩家的就是搆不到；原因會寫最近的在哪裡、有多遠 |
| `anAnimalThatRunsAwayIsNotWaitedFor` | 被打後逃走的動物不等 |
| `saysWhatIsInFrontOfIt` | 夠近但被擋住時，原因會寫是什麼擋住 |
| `saysWhenThereIsNoneOfTheKind` | 沒有這種生物時會說明，即使有別的生物在攻擊 |
| `countsWhyNoneMayBeHit` | 全都不能打時，依原因寫出各有幾隻 |
| `sendsNobodyToLookForAnotherOneThatNoToolCanHit` | 遇到終界龍時，提示會說去做別的事 |
| `anAnimalOutOfReachIsPrey` | 搆不到時，去追最近的成年動物 |
| `theOneThatWasHitIsFollowed` | 打過的比更近的優先 |
| `aYoungOneInReachIsLeftForAGrownOne` | 有成年的可以追時，不打範圍內的幼年動物 |
| `anotherOneInReachIsNot` | 範圍內有成年的就打，不去追別隻 |
| `theFightWithOneThatHitsBackIsNot` | 先打會還手的，再去追動物 |
| `oneThatThePlayerHasFoundNoWayToIsPassedOver` | 找不到路的動物不追，經過時也不打 |
| `whatHitsBackIsFarAwayOrSparedIsNoPrey` | 會還手的、太遠的和不能打的都不追 |
| `theFightGoesOnWhileOneIsAfterThePlayer` | 殺死一隻後，附近還有生氣的或打過的，就繼續打 |
| `theFightIsOverWhenNoneIsAfterThePlayer` | 動物、沒生氣的和不能打的，不會讓戰鬥繼續 |

### FightProgressTest

什麼時候再打，什麼時候放棄。

| 測試 | 檢查什麼 |
|---|---|
| `theNextHitWaitsForTheAnswerToTheLast` | 點擊後，等生物出現受傷反應才再打 |
| `theAnswerCanComeBeforeTheNextTick` | 反應可能在下一刻就到 |
| `withoutAnAnswerItIsTriedAgain` | 一秒內沒反應就再試 |
| `severalHitsWithoutAnEffectEndIt` | 連續 5 下沒反應就停止 |
| `onlyHitsInARowCount` | 有一下打中，就重新算 |
| `somethingThatStaysInTheWayEndsIt` | 3 秒都無法點擊就停止 |
| `aClickInBetweenStartsThatWaitAnew` | 中間有點擊成功，就重新算 |
| `whenNoneComesItIsGivenUp` | 等到時間到都沒有東西進入範圍，就停止 |
| `oneInReachStartsThatWaitAnew` | 有東西進入範圍，就重新算 |
| `beingShotAtEndsTheWait` | 走不到弓手那裡、也沒有地方躲時中箭，立刻停止 |
| `beingShotAtWhileOneComesDoesNot` | 有怪物正在過來，或玩家正走向牠或躲著牠時中箭，不會停止 |
| `beingShotAtWhileOneIsInReachDoesNot` | 範圍內有目標時中箭，不會停止 |
| `itEndsWithinTheMostTicks` | AI 要求的戰鬥不超過一分鐘 |
| `selfDefenseDoesNot` | 玩家自己還手時沒有這個限制 |

### WeaponTest

武器的效果，以及要用哪一件。

| 測試 | 檢查什麼 |
|---|---|
| `aHitBeforeTheFullChargeDoesLess` | 沒蓄滿時傷害較少，和原版一樣 |
| `mobsThatHitBackAreHitAsSoonAsItCounts` | 會還手的每 10 刻打一下，其他的等蓄滿 |
| `countsTheHitsUntilTheMobIsDead` | 要打幾下由血量、傷害和盔甲算出 |
| `theOneThatKillsTheSoonestIsTaken` | 用最快能殺死的武器 |
| `aSwordIsNotTakenWhenSomethingStandsBesideTheMob` | 旁邊有不能打的時不用劍 |
| `whatIsToBeRepairedComesLast` | 快壞掉的珍貴武器最後才用 |
| `whatHitsNothingIsNotTaken` | 不用長矛，因為它打的不是點擊的目標 |
| `ofEqualOnesWhatDoesNotWearOutIsTaken` | 條件一樣時，用不會損耗的 |
| `ofEqualOnesTheOneInHandIsTakenThenTheFirst` | 再來是手上的，最後是排在最前面的 |
| `theChargeOfAHitIsComparedToOneThatComesAsSoonAsItCounts` | 離上一下多久再打會有多強，和隔 10 刻的一下相比 |

### DifficultyTest

各種難度下每一下的傷害。

| 測試 | 檢查什麼 |
|---|---|
| `aHitDependsOnTheDifficulty` | 3 點傷害從和平到困難分別是 0、2.5、3、4.5 |
| `aSmallHitIsNotRaisedWhenItIsEasy` | 簡單模式下，很小的傷害不會變得比普通高 |
| `arrowsFlyStraighterWhenItIsHarder` | 難度越高，箭射得越準 |

### MobKindTest

同一種生物裡，每隻在原版還有哪些不同。

| 測試 | 檢查什麼 |
|---|---|
| `mostDoWhatAllOfTheirKindDo` | 大多數生物的傷害整種都一樣，幼年的也是 |
| `aWitherSkeletonDoesMoreThanOtherSkeletons` | 凋零骷髏不拿劍時的傷害是 4，不是 2 |
| `theBiggerOnesDoMore` | 夜魅、史萊姆和岩漿立方怪越大，傷害越高 |
| `theSmallestSlimesHurtNobody` | 最小的史萊姆不會傷人，大一點的和最小的岩漿立方怪會 |
| `hostileAndNeutralMobsHurtPlayers` | 敵對和中立生物都會傷人，沒有攻擊力屬性的界伏蚌也會 |
| `ofTheAnimalsOnlySomeHurtPlayers` | 動物裡山羊會傷人，牛不會，只獵食其他生物的青蛙和狐狸也不會 |
| `theYoungOfSomeDoLess` | 幼年的豬布獸、豬布屍獸和山羊，傷害比成年的低 |
| `someAttackFromAfarWhateverTheyHold` | 烈焰使者和界伏蚌不管手上拿什麼都會遠遠攻擊；骷髏、`frostbite` 和殭屍不是 |
| `someDoNotShowThatTheyAreAfterThePlayer` | 史萊姆和女巫看不出是不是在追人；殭屍和伏守者看得出來 |
| `whatIsNoArrowHasADamageOfItsOwn` | 火球和冰球各有自己的傷害，其他的都當成箭 |
| `mostComeAsFastAsTheirSpeedSays` | 大多數生物衝過來的速度，就是移動速度寫的那樣 |
| `aSkeletonWithoutABowComesFaster` | 沒拿弓的骷髏（例如凋零骷髏）衝過來時比較快，會射箭的不算 |
| `aPolarBearComesFasterAlsoBeforeItIsAngry` | 北極熊也比較快，不管已經生氣了沒 |
| `someGetFasterWhenTheyGetAngry` | 終界使者和成年的殭屍化豬布林還沒生氣時，用牠們生氣後的速度計算 |
| `aWardenComesFaster` | 伏守者也是，只比衝刺的玩家慢一點點 |

### FightOddsTest

一場戰鬥大約會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsPushedAwayCostsNothing` | 殭屍和衛道士來得及推開，不會損血 |
| `aLittleResistanceDoesNotMatter` | 有些殭屍有一點抗擊退，也一樣 |
| `whatIsFastOrHardlyPushedIsKeptOffAsWell` | 生氣的終界使者很快、豬布獸不太推得動，也不會損血 |
| `whatIsBackBeforeTheNextHitHitsAllTheTime` | 天花板很低時，終界使者在下一次打中前就回來了，每 20 刻打中一下 |
| `withoutRoomItHitsAllTheTime` | 在階梯這種沒有空間的地方，殭屍每 20 刻打中一下 |
| `whereThereIsRoomTheyAllHitAtOnce` | 在空曠處，兩隻推不開的會同時打 |
| `whereThereIsNoRoomTheyComeOneAfterTheOther` | 沒有空間時，兩隻會一隻一隻來 |
| `onlySoManyAreKeptOff` | 最多同時擋住 4 隻，每多一隻多挨一下 |
| `archersHitOnceEachAndOnceMore` | 每個弓手射中一次，總共再多一次 |
| `aCreeperExplodesOnlyWhereThereIsNoRoomAndNotWhenTheFirstHitKillsIt` | 沒有空間時才會被苦力怕炸到，除非一下就打死 |
| `aShieldStopsAnExplosionAndWhatOneMobDoesWhereThereIsNoRoom` | 有盾時，爆炸不會損血，單獨一隻殭屍只有提早出手才會打中 |
| `behindTheShieldAHitCostsOnlyWhatStrikesTooEarly` | 放下盾來打時，只會被提早出手的打中 |
| `archersDoNotMakeTheOthersCostMore` | 弓手不算在要擋在外面的裡面 |
| `theMoreMobsStrikeTheFewerGapsThereAreForAHit` | 三隻以內總找得到放下盾來打的空檔，越多隻越難找 |
| `howLikelyThereIsNoGap` | 有幾隻時，沒有空檔的機會各是多少 |
| `whatStrikesWithoutAPauseStrikesTheOneWhoHitsIt` | 像史萊姆這樣一直在攻擊的，每打牠一下就挨一下 |
| `whatStrikesSeldomCostsLess` | 每 40 刻才攻擊一次的，損血是每 20 刻一次的一半 |
| `aHitIsWorthWhatItSaves` | 打中一下的價值，是之後的戰鬥少損失多少血，不算箭 |
| `anExplosionIsWorseWithAWallBehindTheCreeper` | 背後有牆時離得比較近，炸得比較痛 |
| `beyondTwiceItsRadiusAnExplosionDoesNothing` | 超過爆炸半徑的兩倍就不會受傷，和原版一樣 |
| `thePlayerNeedsOneHitMoreThanTheFightCosts` | 血量要多過戰鬥的損失再加一下 |
| `thePlayerGetsAwayFromWhatIsSlower` | 跑得過豬布獸，跑不過終界使者、伏守者和弓手 |
| `aHungryPlayerGetsAwayFromFewer` | 太餓不能衝刺時，只跑得過殭屍 |
| `aFightThatThePlayerSurvivesIsNotRefused` | 血量夠時不會拒絕 |
| `aFightThatCouldKillThePlayerIsRefused` | 不夠時拒絕，並寫出兩個數字 |
| `namesTheBareHandAndHowManyOthersThereAre` | 原因會寫空手，以及還有幾隻在攻擊 |

### PursuitTest

生物怎麼走，挨打時怎麼飛。

| 測試 | 檢查什麼 |
|---|---|
| `walksAsFastAsInTheGame` | 每一刻走的距離和遊戲裡量到的一樣 |
| `theFirstTickAfterAHitMovesItAsInTheGame` | 殭屍、終界使者和豬布獸挨打後第一刻的移動也一樣 |
| `aHitThrowsItUpAndBackAndItComesAgain` | 挨打會往後上方飛，落地後再走過來 |
| `belowACeilingItIsThrownLessFar` | 天花板很低時比較早落地，所以推得比較近 |
| `aSecondHitInTheAirLiftsItNoFurther` | 在空中再挨打會被推遠，但不會更高 |
| `oneThatWasHitBeforeGoesOnFromWhereItIsShown` | 幾刻前挨打的，會接著飛完 |
| `stopsAtThePlayer` | 不會衝過頭 |
| `aSprintPushesItAwayOnlyWhenThePlayerLooksThere` | 衝刺時會往玩家面向的方向推 |
| `aHitChangesNothingForWhatFeelsNoPush` | 完全推不動的生物（例如伏守者）被打不會變慢；推得動一點的，速度會減半 |

### MeleeTest

玩家往某個方向走時，近戰的生物什麼時候會打到人。

| 測試 | 檢查什麼 |
|---|---|
| `onlyACreeperOrAnArcherDoesNotHurtByComingClose` | 苦力怕和弓手靠近本身不會讓人受傷，其他的會 |
| `theMiddleOfTheWindowIsHalfwayBetweenBothReaches` | 玩家比牠多搆得到的距離的一半 |
| `walksToWhereThePlayerWas` | 牠走向玩家剛才的位置 |
| `fliesOnWhenItWasHit` | 剛挨打的會先繼續飛 |
| `isInReachWithTheNearestPartOfItsBody` | 搆不搆得到，看牠身體最近的地方 |
| `strikesAsSoonAsItIsNearEnough` | 夠近就會打，可能比畫面上看到的早 |
| `strikesAgainAfterItsOwnInterval` | 隔多久再打，看牠是哪一種 |
| `strikesAllTheTimeWhenItNeedsNoPause` | 不用停頓的（例如史萊姆），只要夠近就每一刻都會打到 |
| `whatDoesNotStrikeOnlyComesClose` | 苦力怕靠近時不會打人 |
| `tellsWhenThePlayerRunsIntoIt` | 玩家什麼時候會撞上牠，因為穿不過去 |
| `whatIsKilledDoesNotStrikeAgain` | 被打死的不會再打人 |
| `whatIsCalmNeitherStrikesNorHasToBeKeptAway` | 沒有生氣的不會打人，也不用跟牠保持距離 |
| `onlyWhatStrikesOnceInARoundDoesSoTooEarly` | 只有每 20 刻打一次的種類才可能提早打 |
| `sometimesStrikesAgainBeforeItsTime` | 從第 6 刻起每刻都可能提早打，加起來的機會和實測的一樣 |
| `aHitPushesItAwayUnlessItDoesNotFeelIt` | 打中就能不讓牠靠近，推不動的除外 |
| `whatIsKeptFromMovingNeitherComesNorIsPushed` | 被困住的不會過來，沒有空間的推不開 |
| `whatTouchesThePlayerStillComesFromTheSameSide` | 貼在身上的不會穿到另一邊 |
| `aShieldStopsWhatItCanStop` | 盾牌擋不擋得住牠 |
| `whatHurlsThePlayerOverADropDoesSoBehindAShieldToo` | 會把人撞飛的，隔著盾也會撞飛；旁邊是深洞時等於失去全部血量 |
| `aRavagerThrowsThePlayerFarBehindAShieldEveryOtherTime` | 盾牌擋下劫毀獸時，人會被頂得比豬布獸遠很多，但兩次才有一次 |
| `theRoomIsTheLeastUntilThen` | 牠打得到人的期間，最近時離玩家還差多遠 |

### ShotTest

箭會不會射中。

| 測試 | 檢查什麼 |
|---|---|
| `oneInTheAirHitsWhoeverStandsInItsWay` | 飛行中的會射中站在路線上的 |
| `oneInTheAirMissesWhoeverGetsOutOfItsWay` | 走開就射不中 |
| `oneThatIsPastThePlayerDoesNotMatter` | 已經飛過去的不算 |
| `oneThatWillBeShotMostlyHitsWhoeverStandsOrWalksInItsLine` | 即將射出的多半會射中站著或沿著射線走的，但箭會偏 |
| `oneThatWillBeShotMissesWhoeverRunsAcross` | 來得及的話，橫著跑就射不中 |
| `oneThatMayBeShotAnyMomentIsAsLikelyInEach` | 不知道何時射出時，每一刻的機會都一樣 |
| `mostStrayByLittle` | 箭會往兩邊偏，大多只偏一點，和原版一樣 |
| `oneThatWasJustShotIsNarrower` | 剛射出的箭，旁邊能射中的範圍比較窄，和原版一樣 |
| `tellsWhenItIsAtThePlayer` | 再過幾刻會飛到玩家身邊 |
| `aCrossbowThatIsLoadedAtFirstSightCanShootAtOnce` | 第一次看到時弩就已經上好弦的，隨時會射；看著它上弦的，還要等一段時間 |

### SeenBlowsTest

玩家看到的，每隻生物上次是什麼時候攻擊的。

| 測試 | 檢查什麼 |
|---|---|
| `aMobStrikesWhenItBeginsToSwingAnArm` | 開始揮手的那一刻算攻擊，揮到一半不會再算一次 |
| `aMobOnItsHindLegsStrikesWhenItComesDown` | 北極熊站起來之後，放下來的那一刻算攻擊 |
| `whatHasRestedOrWasNotSeenMayStrikeAtAnyTime` | 休息夠久的，或沒看到牠攻擊過的，隨時都可能出手 |

### BlastTest

苦力怕爆炸會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `costsWhatItDoesWhereThePlayerIsThen` | 看爆炸時玩家離多遠，算損失多少血 |
| `doesNotComeToItWhenThePlayerHasGotAwayOrItIsDead` | 玩家先離開，或苦力怕先死了，就不會爆炸 |
| `whatIsLaterThanThePathGoesDoesNotMatterYet` | 比預測範圍還晚的先不管 |
| `itIsBetterToGetAwayAtOnceThanAtTheLastMoment` | 立刻離開比最後一刻才離開好 |

### RefugeTest

戰鬥時要走到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `besideAMobThePlayerReachesIt` | 走到搆得到生物的地方 |
| `theWayToAMobIsAtLeastTheStepsUntilItIsInReach` | 不會把過去的路估得太長 |
| `awayIsFarFromAllOfThem` | 離開是離每一隻都有 20 格 |
| `theWayAwayDoesNotLeadPastThem` | 離開的路不經過牠們旁邊 |
| `awayIsRatherWhereThePlayerWasGoing` | 盡量往原本要去的方向 |
| `hiddenIsWhereNobodySeesThem` | 躲起來是弓手都看不到的地方 |

### BlowTest

一次攻擊損失多少血，以及接連好幾次時。

| 測試 | 檢查什麼 |
|---|---|
| `theDirectionIsWhereThePlayerWouldHaveToLook` | 攻擊的方向就是要面對它時該看的方向 |
| `turnsTheShorterWayAround` | 轉身走比較近的那邊 |
| `aShieldStopsWhatComesFromTheHalfInFront` | 盾牌擋得住前面半圈來的 |
| `whatMayStrikeBesideItsDirectionIsStoppedInPart` | 箭可能從旁邊射進身體，沒有正對它時只擋得住一部分 |
| `ofTwoBlowsAtOnceOnlyTheWorseOneCounts` | 10 刻內只算最痛的那一下，和原版一樣 |
| `theLastHitStillCovers` | 玩家剛挨的那一下也算在內 |
| `whatTheShieldStopsNeitherCostsNorCovers` | 擋下的不損血，之後那一下照算 |
| `whatHardlyEverLandsCostsLittleAndDoesNotCover` | 很少打中的只算一點點，之後那一下照算 |
| `onlyWhatHitsThemAnewThrowsThem` | 10 刻內接著挨的那一下不會把人打飛 |
| `theyDieAsLikelyAsWhatIsLeftIsLost` | 失去剩下全部血量的機會有多大，就是死掉的機會 |

### FacingTest

舉盾時要面向哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `looksWhereItDidWhenNothingComesThatAShieldStops` | 沒有盾牌擋得住的攻擊時，不用轉 |
| `looksBetweenThoseThatAreAllInFrontThen` | 這樣全都在正面時，看向中間 |
| `looksAtWhatComesFirstAndThenAtTheNextOne` | 否則先看先來的，再看下一個 |
| `ofTwoThatComeTogetherItStopsTheWorseOne` | 從相反兩邊同時來時，擋比較痛的 |
| `directionsThatAreAboutTheSameCountAsOne` | 差不多的方向當成同一個 |
| `looksRightAtAnArrow` | 正對著箭，不然可能從旁邊射進來 |

### FallsTest

被打飛會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `aBlowFromTheOtherSideThrowsThemOverTheEdge` | 會把人打下深洞的攻擊，算失去全部血量 |
| `itDependsOnWhereTheyAreThen` | 看打中的時候人在哪裡 |
| `inAnyDirectionItCostsWhatItDoesOnAverage` | 可能往任何方向飛時，取各方向的平均 |
| `aRavagerThrowsThemFarther` | 劫毀獸會把人打得比其他生物遠 |
| `behindAShieldItDependsOnTheMobToo` | 盾牌擋下的攻擊還會不會把人打飛，要看是哪種生物：不會、往任何方向飛一點，或被頂得很遠 |
| `waterAndFencesAreNoFall` | 掉進水裡或撞到柵欄不會損血，掉進熔岩算失去全部血量 |
| `followsTheFeet` | 途中上下階梯時，會跟著算腳的高度 |

### FireballTest

烈焰使者的火球怎麼飛。

| 測試 | 檢查什麼 |
|---|---|
| `getsFasterWithEveryTick` | 每一刻都更快，和原版一樣 |
| `isAsFastAsWhatGetsThereAtTheSameTime` | 給以等速計算的規則用時，速度等於同時到達的箭 |
| `oneThatIsNotPushedNeverGetsFar` | 停著不動的速度是 0，而且計算會結束 |

### HitBackTest

玩家什麼時候把搆得到（3 格內）的火球打回去。

| 測試 | 檢查什麼 |
|---|---|
| `waitsForWhatIsTooFarAway` | 下一刻也還搆不到的，先不管 |
| `aimsATickBeforeItIsInReach` | 搆得到的前一刻，先看向射的那一隻 |
| `hitsAsSoonAsItIsInReach` | 一搆得到就在那一刻打 |
| `aimsFirstAtWhatIsInReachAllAtOnce` | 還沒看過去就已經搆得到的，先瞄準 |
| `hitsAtOnceWhenItIsThereInTheNextTick` | 下一刻就會到身上時，不瞄準直接打 |
| `leavesAloneWhatFliesAway` | 飛走的不管 |

### HitsTest

接下來打哪一隻、什麼時候打。

| 測試 | 檢查什麼 |
|---|---|
| `hitsAtOnceWhatIsInReach` | 搆得到就馬上打，2 刻後打中 |
| `waitsUntilItComesOrTheNextHitCounts` | 其他的等牠進入範圍，或等到打了有效 |
| `hitsTheNearestFirstAndTheNextOneInTheNextTick` | 先打最近的，下一刻再打下一隻 |
| `waitsForTheAnswerToTheLastHit` | 上一下還沒有結果時先不打 |
| `whatWasSentAlreadyLandsWithoutAnotherHit` | 已經送出的那一下會自己打中 |
| `whatIsBehindSomethingCannotBeHitNow` | 被擋住的現在打不到，之後也許可以 |
| `aHitSavesAsMuchAsItsChargeAllows` | 緊接著再打一下傷害很少，省下的血也少 |
| `oneHitAtSomeMomentOrNone` | 只在某一刻打一下，或都不打 |
| `tellsWhichHitKills` | 哪一下會打死牠；要蓄滿力的才算 |

### ForecastTest

走某個方向時會受到哪些傷害。

| 測試 | 檢查什麼 |
|---|---|
| `theFartherAheadTheServerIsTheMoreBlowsLand` | 伺服器比畫面快越多，攻擊來得越早 |
| `theBlowsOfAllAreInTheOrderInWhichTheyLand` | 近戰、箭和爆炸照打中的先後排好 |
| `theLossIsWhatItIsOnAverage` | 損血是各種可能的平均，盾牌擋下的不算 |
| `tellsHowLikelyItKillsThePlayer` | 失去全部血量的機會有多大 |
| `toBeThrownOverADropCostsAllOfTheirHealth` | 不管是被打還是中箭，掉進深洞都算失去全部血量 |
| `whatIsNearEnoughToTheGoalIsAsGood` | 離目的地夠近就算到了 |
| `whoLeavesDoesNotCareAboutHits` | 離開時不在乎打不打得到 |
| `whoHasWaitedLongEnoughHasToGetOn` | 等夠久之後，不是打就是往前走 |
| `aHitThatComesTooLateDoesNotGetThemOn` | 太晚才打中的不算 |
| `noHitMakesUpForACreeperThatExplodes` | 打中別的也抵不過讓苦力怕爆炸 |
| `whatIsKilledNeitherExplodesNorStrikes` | 被打死的不會再爆炸或攻擊 |
| `theFartherFromACreeperThatSwellsTheBetter` | 離膨脹中的苦力怕越遠越好 |
| `theMobHadBetterStayInTheMiddleOfTheWindow` | 生物離玩家遠一點比較好 |

### OutlookTest

兩種做法哪一種比較好。

| 測試 | 檢查什麼 |
|---|---|
| `whatMattersMoreIsComparedFirst` | 比較的順序：危險、會不會死、是不是一直沒進展、損血、下一次多快打中、距離、目的地 |
| `whatAHitSavesMakesUpForWhatItCosts` | 之後省下的血比現在損失的多，就值得打 |
| `aSmallRiskIsAsGoodAsNone` | 死掉的機會很小時當作沒有 |
| `nothingIsBetterThanAtBest` | 打中後不管怎麼走，都不會比事先算的最好結果更好 |
| `roundingDoesNotMatter` | 計算誤差不會影響選擇 |

### PatienceTest

等更好的時機要等多久。

| 測試 | 檢查什麼 |
|---|---|
| `isOverWhenAWholeRoundHasBroughtNothing` | 20 刻都沒有進展就不等了 |
| `thenOneMoreRoundIsLeftAndGetsShorter` | 之後還有一輪可以挑時機，時間會一直減少 |
| `aHitBeginsANewRound` | 打中一下就重新開始等 |
| `stepsMakeUpForWhatWasWaited` | 每走一步抵掉三刻 |
| `whoGoesOnNowAndThenMayWaitInBetween` | 有四分之一的時間在前進，中間就可以等 |

### FootworkTest

戰鬥時往哪個方向走。

| 測試 | 檢查什麼 |
|---|---|
| `standsWhenNothingIsToBeDone` | 周圍沒事時站著 |
| `sprintsToWhereThePlayerWantsToBe` | 衝刺到目的地，夠近就停 |
| `sprintsAllAlongARoute` | 沿著路線去比較遠的地方時，不管直走還是斜走，每個 tick 都在衝刺 |
| `takesASmallStepToAPlaceNearby` | 目的地很近、一直走會走過頭時，也會走一小步過去 |
| `walksWhenThePlayerMayNotSprint` | 不能衝刺時用走的 |
| `turnsAroundToSprint` | 會轉身衝刺 |
| `jumpsOntoAStep` | 會跳上階梯 |
| `waitsForWhatIsPushedFarEnoughAway` | 打中的殭屍離得夠遠時站著等 |
| `goesBackFromWhatIsHardlyPushed` | 打中豬布獸後往後退 |
| `waitsForWhatIsHardlyPushedBecauseTheyCanStepBackAfterTheHit` | 還沒打中豬布獸之前不會先退，因為打中後再退也來得及 |
| `waitsBehindTheShieldForWhatIsTooFastToGetAwayFrom` | 後退也沒有用時，站在盾牌後面 |
| `doesNotStandBehindTheShieldWhereARavagerThrowsThemOverADrop` | 會被劫毀獸頂下深洞的地方，不會站著舉盾 |
| `hitsWhatIsInReachAtOnce` | 搆得到就馬上打 |
| `behindTheShieldHitsRightAfterABlow` | 舉盾時，在擋下一擊之後打，快要挨打時不打 |
| `doesNotTryToRunThroughAMob` | 不會放下盾，想從擋路的生物身上穿過去 |
| `takesThatMomentAlsoWithLittleHealth` | 血量很少時也一樣 |
| `aWholeFightBehindTheShieldCostsNothing` | 一刻一刻算完整場舉盾的戰鬥：每擋一下就打一下，沒有一下打中玩家 |
| `aShieldStopsNothingUntilItIsUp` | 盾牌還沒舉好時什麼都擋不住 |
| `whoHasWaitedLongEnoughHitsAnyway` | 等夠久了就照打，挑剩下時間裡最好的時機 |
| `hitsRatherThanFleesWhatTheHitKills` | 一下就能打死的會直接打，就算牠下一擊會打死玩家 |
| `hitsACalmMobAtOnce` | 沒有生氣的就馬上打，舉著盾也一樣 |
| `staysWhereThereIsNoGroundToGoOn` | 周圍沒有地面時（例如在水裡）留在原地，挑時機打 |
| `whoLeavesDoesNotStandBehindTheShieldToHit` | 離開時不會停下來打 |
| `looksAtTheArrowBehindTheShield` | 舉盾時會轉向箭來的方向 |
| `goesToAMobToHitItSooner` | 不會損血又能早點打中時，靠上去 |
| `goesOutOfTheWayOfAnArrow` | 往旁邊閃開箭 |
| `anArcherMattersWhenItIsAboutToShoot` | 必須開始應付時才算進箭；有盾牌時要早一點 |
| `getsAwayFromACreeperThatSwells` | 離開正在膨脹的苦力怕，夠遠就停；有盾牌也一樣 |
| `ratherTakesABlowThanFallsIntoADrop` | 寧可挨打也不掉下去 |
| `aHitAfterASprintPushesAwayOnlyWhatThePlayerHasLookedAt` | 衝刺後只打剛才面向的，因為會往那個方向推 |

### HuntProgressTest

什麼時候重新找路去追動物，什麼時候放棄。

| 測試 | 檢查什麼 |
|---|---|
| `aWayIsLookedForAtOnce` | 第一個 tick 就找路，下一個繼續走 |
| `whenTheAnimalHasMovedANewWayIsLookedForButNotTooOften` | 動物移動後，每秒重新找一次路 |
| `whenItHasHardlyMovedTheWayIsStillGood` | 移動不超過 2 格時不用重找 |
| `afterTheWalkANewWayIsLookedFor` | 走到底之後重新找路 |
| `anAnimalThatIsTooFarAwayIsLeftAlone` | 離起點超過 16 格就放棄 |
| `itEndsWithinTheMostTicks` | 追了 30 秒也放棄 |
| `withoutAWaySeveralTimesInARowItIsLeftForAnother` | 連續 3 次找不到路就換一隻，新的那隻也有 3 次機會 |

### LootTest

戰鬥中生物掉了什麼、還在地上的有哪些。

| 測試 | 檢查什麼 |
|---|---|
| `waitsForWhatComesLate` | 最後一隻死後會等幾個 tick，就算什麼都還沒有 |
| `waitsUntilItLies` | 還有東西在空中時會繼續等 |
| `doesNotWaitForWhatWasThereBefore` | 不等戰鬥前就在的物品 |
| `doesNotWaitLongerForWhatNeverLies` | 也不會等超過上限，例如浮在水裡的物品 |
| `itNamesKindsAndPlaces` | 先列種類，再列位置，每個位置一次 |
| `whatWasThereBeforeIsLeftOut` | 只有開打前就在的東西時，事件兩樣都不寫 |

## 離開熔岩（`core/escaping`）

### EscapeProgressTest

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

### DugEdgeTest

熔岩的坑邊太高、爬不上去時，要挖哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `aWallIsDugForTheWholeBody` | 牆很高時，挖熔岩表面以上的 2 個方塊 |
| `anEdgeOneBlockTooHighIsLowered` | 只高一格時，只挖那一個 |
| `whatIsDugSoonerGoesFirst` | 遠一點但挖得比較快的地方優先 |
| `whatHasToStayIsAWall` | 有方塊不能挖的地方不選 |
| `aLowCeilingIsDugOverTheEdge` | 天花板太低時，爬上去的地方連頭上的方塊也挖 |
| `aCeilingRightAboveTheLavaIsDugOnTheWay` | 途中緊貼熔岩的天花板也挖 |
| `whoeverIsAtTheBottomDigsAboveTheSurface` | 在坑底時也一樣，先浮上來 |
| `nothingElseIsRoom` | 更低或更高的方塊、熔岩，還有沒載入的地方都維持原樣 |

### EscapeTriesTest

在熔岩裡的玩家什麼時候找路出去。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverGetsIntoLavaLooksAtOnce` | 一掉進去就馬上找 |
| `withoutAWayTheyLookAgainAfterAWhile` | 沒有路時，等一段時間才再找 |
| `whoeverIsStillInLavaAfterTryingWaitsFromThenOn` | 試過還是出不去時，從那次結束開始等 |
| `bobbingUpDoesNotEndTheWait` | 浮出熔岩到空中又落回去，要繼續等 |
| `whoeverWasOutLooksAtOnce` | 在外面站穩過，再掉進去就馬上找 |
| `whoeverGotOutByThemselvesLooksAtOnceToo` | 剛出來就又掉回去也一樣，從空中掉回去也算 |

### SplashTest

墜落的玩家什麼時候用水桶、怎麼用。

| 測試 | 檢查什麼 |
|---|---|
| `doesNothingWhenTheFallDoesNotHurt` | 不會受傷的墜落不管 |
| `getsReadyUntilTheGroundIsWithinReach` | 先拿好水桶，一搆得到落點就倒 |
| `takesTheWaterBackOnceTheyAreInIt` | 等落地才把水收回來，水不見了就結束 |
| `givesUpWaterThatStaysThere` | 試了 20 次還收不回來，就留著 |
| `triesAsOftenWithTheNextWater` | 下一次墜落又可以試 20 次 |
| `countsTheTriesAlsoWhenTheWaterIsGoneInBetween` | 伺服器每次都把水放回去時，也是試 20 次就結束 |

## 吃喝（`core/eating`）

### EatRulesTest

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

### HealRulesTest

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

### EatProgressTest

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

## 睡覺（`core/sleeping`）

### SleepRulesTest

按一下床會怎樣，以及怎麼回報。

| 測試 | 檢查什麼 |
|---|---|
| `tellsThatThePlayerHasSleptAndWhatTheBedIsNow` | 過了夜晚，床成為重生點；乾草床不會，而且會壞掉 |
| `byDayItOnlySetsTheSpawn` | 白天會說沒有睡，但重生點設好了 |
| `byDayABedThatSetsNoSpawnIsOfNoUse` | 白天的乾草床會拒絕，提示會說什麼時候再睡 |
| `wakingUpAtNightIsNoSleep` | 早上之前就醒來是錯誤，也會說床現在怎樣 |
| `whatEndsItSaysWhatTheBedIsNow` | 躺下之後被攻擊之類的事中斷時，也會說床現在怎樣；剛按下去就中斷時，只說可能怎樣 |
| `saysThatOthersKeepTheNight` | 夜晚過不去時的原因 |
| `saysThatTheNightNeverPassesInThisWorld` | 世界不能靠睡覺度過夜晚時的原因 |
| `wakingUpAtTheSameTimeMeansThatTheNightNeverPasses` | 醒來時時間完全沒有前進，原因也是這個 |
| `namesTheMonsters` | 列出附近的怪物，並說重生點設好了 |
| `monstersThatAreGoneAreNoReasonAnyMore` | 怪物已經不在時，提示會說再睡一次 |
| `namesWhatIsAboveTheBed` | 擋住床上方的方塊還在時，會寫出是哪一個 |
| `aBedForSomebodyElseIsRefused` | 有人在睡的床會拒絕 |
| `aBedTooFarAwayIsRefused` | 太遠而不能躺下的床會拒絕 |
| `aBedThatExplodesIsRefused` | 床會爆炸的地方會拒絕 |
| `aStrawBedBreaksWhereOthersExplode` | 在那裡也不能用乾草床，原因是它會壞掉 |
| `whereNobodyKnowsWhatABedDoesItIsRefusedAsWell` | 在其他模組的維度，原因只說可能會爆炸或壞掉 |

### SleepProgressTest

從按一下床到玩家醒來，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `thePlayerClicksOnTheBedAndSleepsUntilTheyAreAwake` | 按一下、等伺服器、躺著等，玩家醒來就結束 |
| `theReplyWaitsUntilTheNewTimeOfDayIsKnown` | 玩家醒來後再等一個 tick，事件才會說已經早上 |
| `remembersThatThePlayerHasLainInBed` | 玩家躺過床這件事會記住，起床之後也一樣 |
| `aRefusalEndsIt` | 伺服器不讓玩家睡時結束 |
| `aNightThatDoesNotPassEndsIt` | 躺了 10 秒就結束 |
| `whereTheNightAlwaysStaysThePlayerGetsUpAsSoonAsTheyLie` | 伺服器說夜晚過不去時，玩家一躺下就結束 |
| `aPlayerWhoCannotClickEndsIt` | 太久沒辦法按時結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

## 重生（`core/respawning`）

### RespawnProgressTest

從玩家死亡到可以繼續玩，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theServerIsAskedOnceAndTheWorldLoadsBeforeThePlayerGoesOn` | 只通知伺服器一次，先等玩家復活，再等世界載入 |
| `nobodyIsAskedWhenThePlayerIsAliveAlready` | 玩家在這期間自己重生了，就馬上完成 |
| `aServerThatDoesNotAnswerEndsIt` | 5 秒沒有回應就結束 |
| `dyingAgainWhileTheWorldLoadsEndsIt` | 世界載入前又死一次，就馬上結束 |
| `aWorldThatDoesNotLoadEndsIt` | 玩家已經復活，但周圍的世界 31 秒內沒有載入就結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

### DeathCauseTest

死亡畫面那則訊息的鍵，怎麼變成告訴 AI 的詞。

| 測試 | 檢查什麼 |
|---|---|
| `theKeyOfTheMessageIsShortened` | 鍵只留下傷害的部分，例如 `lava` |
| `itIsWrittenLikeAnId` | 大寫字母改成 `_` 加小寫 |
| `itIsTheSameWhoeverWasInvolvedAndWithWhatever` | 有誰牽涉、用了有名字的物品，以及床爆炸，這些結尾都去掉 |
| `everyFallIsAFall` | 不論多高、從哪裡摔、是誰害的，都是 `fall` |
| `anotherMessageDoesNotSayWhatItWas` | 沒有鍵、鍵與死亡無關，或鍵裡有空格（回傳內容不能有空格）時，不說死因 |
| `theKillerIsKept` | 兇手照給的說 |

### DeathNewsTest

`respawn` 沒有說過的死亡，什麼時候告訴 AI。

| 測試 | 檢查什麼 |
|---|---|
| `aDeathIsToldOnce` | 說一行，有死因、兇手和地點，下一次就沒有 |
| `itIsAlsoToldWithoutACause` | 不知道死因時，只說地點 |
| `onlyTheLastOfSeveralIsTold` | 死了兩次，只說第二次 |
| `nothingIsToldOnceItIsForgotten` | `respawn` 說過，或玩家離開世界之後，就不再說 |

## 穿過傳送門（`core/portal`）

### PortalProgressTest

玩家走進傳送門後，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theWorldOnTheOtherSideLoadsBeforeThePlayerGoesOn` | 先等玩家到另一邊，再等那邊的世界載入 |
| `leavingThePortalOnThisSideEndsIt` | 玩家離開傳送門就馬上結束 |
| `aPortalThatTakesNobodyAwayEndsIt` | 傳送門 30 秒內沒有把玩家送走就結束 |
| `aWorldThatDoesNotLoadEndsIt` | 另一邊的世界 31 秒內沒有載入就結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |
| `aWayThatTakesTooLongEndsSoThatTheRestFitsIntoTheLongestCall` | 走太久時會及時停下，留下的時間夠做完後面的事，合起來不超過一次呼叫的上限；路短時，上限就是兩段時間相加 |

## 筆記（`core/notes`、`notes`）

### NotesTest

AI 能寫下什麼，以及怎麼再告訴它。

| 測試 | 檢查什麼 |
|---|---|
| `eachNoteHasALineInTheOrderOfTheNames` | 先寫有幾則，再每則一行；沒有筆記時只有第一行 |
| `theSameNameReplacesTheText` | 同一個名稱只會有一則 |
| `withoutATextTheNoteIsGone` | 其他筆記留著，之前讀到的也不會跟著變 |
| `aTextCannotPassForAnotherPartOfTheReply` | 內容有引號、換行，以及看起來像另一則筆記或事件的文字時，還是引號裡的一行 |
| `aNameHasOnlySmallLettersDigitsAndUnderscores` | 大寫、空白、點、斜線、換行和其他文字都會拒絕，所以名稱不可能是路徑 |
| `aLongNameIsRefused` | 32 個字元可以，33 個不行 |
| `aLongTextIsRefused` | 500 個字元可以，在 Java 裡占兩個位置的字也算一個；501 個不行。連續的空白只算一個 |
| `aTextThatShowsNothingIsRefused` | 只有看不見的字元時會拒絕 |
| `allNotesTogetherAreLimitedByTheLengthOfTheReply` | 回傳內容 8000 個字元可以，8001 個不行；這時仍能取代或刪除其中一則 |
| `whatIsNotThereCannotBeRemoved` | 刪除不存在的筆記會拒絕 |
| `thereAreNotesOnlyInAWorldThatCanBeToldFromOthers` | 不在世界裡，以及遊戲不知道是哪一台伺服器時，都沒有筆記，原因各不相同 |

### ServerKeyTest

怎麼認出伺服器上的世界。

| 測試 | 檢查什麼 |
|---|---|
| `theSameWorldHasTheSameKeyAfterARestart` | 區域網路世界、Realm 和伺服器的資料夾名稱，每個字都要一樣 |
| `anotherWorldHasAnotherKey` | 玩家、世界、連接埠或位址不同，名稱就不同；同樣的文字用在不同種類也不同 |
| `capitalLettersInAnAddressDoNotCount` | 位址換成大寫，名稱還是一樣 |
| `aKeyCanBeTheNameOfAFolderWhateverIsInTheName` | 只有小寫字母、數字和 `-`，最多 43 個字元；世界名稱裡有斜線、`..`、中文或長達 300 個字也一樣 |

### NotesNewsTest

AI 什麼時候會知道有筆記。

| 測試 | 檢查什麼 |
|---|---|
| `theNotesOfAWorldAreToldOnce` | 說出有幾則，而且只說一次 |
| `aWorldWithoutNotesIsNoNews` | 沒有筆記時不說 |
| `notesThatCannotBeReadAreTold` | 讀不了時會說讀不了，不說有幾則，也只說一次 |
| `whatTheAiHasReadIsNotTold` | 用過 `read_notes` 之後不說 |
| `anAiThatConnectsLaterIsToldToo` | 會再說一次，雖然之前的 AI 已經讀過 |
| `outsideAWorldNothingIsTold` | 進入第一個世界之前和離開之後都不說，還沒說過的也一樣 |
| `eachWorldIsToldByItself` | 離開世界再進入一個，會再說一次 |
| `theGameDoesNotWaitWhileTheNotesAreCounted` | 讀檔案時，遊戲的執行緒可以繼續 |

### NotebookTest

在真的資料夾裡讀寫筆記的檔案。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAFileThereAreNoNotesAndNothingIsWritten` | 讀取，以及刪除不存在的筆記，都不會產生檔案 |
| `whatIsWrittenIsThereAfterARestart` | 重新開啟後讀到的一樣，包括符號和中文；只有一個檔案，而且人也看得懂 |
| `theReplyHasWhatWasThereBefore` | 取代和刪除時會寫出原本的內容 |
| `theNotesAreCounted` | 沒有檔案時是 0 則；檔案損壞或讀不了時沒有數字 |
| `whatIsRefusedChangesNothing` | 名稱不對或內容太長時，檔案維持原樣，也不會多出別的檔案 |
| `asManyNotesAsAllowedCanBeReadAgain` | 檔案大到上限時，不會被當成損壞 |
| `aDamagedFileIsToldAndLeftAlone` | 只有一半的檔案、結尾後面還有東西的檔案、空的檔案、其他 JSON、同一個名稱出現兩次、有註解、太大、不是文字，以及不符合規則的名稱和內容，各有自己的原因。讀取和刪除都不會改到它 |
| `writingKeepsACopyOfADamagedFile` | 舊的檔案會用下一個可用的名稱複製一份，並寫在回傳內容裡；筆記本身被拒絕時則不會 |
| `whatACrashLeftUnfinishedIsNotRead` | 只寫了一半的新檔案沒有影響，下一則筆記會取代它 |
| `whenItCannotBeWrittenTheOldNotesStay` | 錯誤會說明，之前的筆記都還讀得到 |
| `whenItCannotBeReadNothingIsWritten` | 每次呼叫都回傳錯誤，而且不會透露資料夾在這台電腦的哪裡 |
| `aWorldThatIsGoneIsNotMadeAnew` | 世界已經刪除時，不會重新建立它的資料夾 |
| `eachWorldOnAServerHasAFileOfItsOwnInTheFolderOfTheGame` | 兩個世界不會共用筆記，也不會和同一個位置的存檔資料夾共用；讀取不會產生資料夾 |
| `theUserIsToldWhereADamagedFileOfAServerIs` | 提示會寫出從遊戲資料夾開始的路徑，複製的檔案就在原本的檔案旁邊 |
| `notesWrittenAtTheSameTimeAreAllKept` | 同時呼叫 20 次，20 則都會寫進去 |

### BuildingMemoryTest

在真的資料夾裡，一個世界還沒蓋完的建築和它的檔案。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAFileNothingIsRememberedAndNothingIsWritten` | 繼續、忘記、蓋完，都不會產生檔案 |
| `whatIsUnfinishedIsThereAfterARestart` | 重新開啟後讀到的一樣；只有一個檔案，而且人也看得懂 |
| `helperBlocksThatAreStillThereAreKeptWithIt` | 每一塊的位置和 id 都在，不缺方塊時也一樣；沒有的話檔案裡就不寫 |
| `whatIsFinishedIsNoLongerRemembered` | 檔案會刪掉 |
| `soIsOneThatIsFoundFinished` | 世界裡已經有它的每一塊時，不管是怎麼放上去的；還有缺的或沒人知道時不算 |
| `soIsOneWhoseDesignWasChangedBeforeItWasFinished` | 多了一扇窗和一個門口 |
| `finishingSomethingElseLeavesItRemembered` | 就算是蓋在它裡面的，例如家具，也一樣 |
| `aChangedDesignInTheSamePlaceReplacesIt` | 記住的是後來的設計 |
| `ofADesignThatLeavesSomeOfItOutTheReplySaysWhatIsForgotten` | 例如家具取代了外面的房子；同一份設計再來一次時就不用說 |
| `oneInAnotherPlaceIsNotRememberedInstead` | 留下之前的，回傳內容會說明 |
| `forgettingTellsWhatItWas` | 回傳內容有它的位置和設計，檔案會刪掉 |
| `aDamagedFileIsToldAndLeftAlone` | 只有一半的檔案、空的檔案、太大、少了名稱、不認得的名稱或同一個出現兩次、值的種類不對，以及不符合規則的維度、方塊和數量，各有自己的原因 |
| `theNextBuildingReplacesADamagedFileThatIsKept` | 舊的檔案會複製一份，回傳內容寫出名稱；沒有東西要記時則不會 |
| `forgettingKeepsACopyOfADamagedFile` | 留下複製的，原本的刪掉 |
| `whenItCannotBeWrittenTheReplySaysSo` | 回傳內容還是成功，但有 `remembered=false`；之前的還讀得到 |
| `whenItCannotBeReadTheAnswerSaysSo` | 繼續和忘記都回傳錯誤，而且不會透露資料夾在這台電腦的哪裡 |
| `onAnUnknownServerNothingIsRemembered` | 回傳內容會說原因 |
| `whetherOneWillBeRememberedIsKnownBefore` | 記著另一個建築時，或在不明的伺服器上，就不會記住 |
| `eachWorldOnAServerHasABuildingOfItsOwn` | 檔案就在那個世界的筆記旁邊 |
| `ofSeveralAtTheSameTimeOneIsRemembered` | 同時呼叫 20 次、位置都不同時，只記住一個，其他的會說沒有記住 |

## 告示牌和書（`core/writing`）

### ReadTargetTest

AI 能指定要讀什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aWholePositionIsAPlaceAndNoneIsABook` | 有 x、y、z 時是某個地方，三個都沒有時是玩家帶著的書 |
| `aPartOfAPositionIsRefused` | x、y、z 少了其中一個 |
| `aBookIsOnlyChosenAmongThoseCarried` | 座標和書一起指定時會拒絕 |
| `pagesBeginWithOne` | 第一頁是 1，沒有指定時也是；0 會拒絕 |

### ReadingTest

怎麼把告示牌上和書裡的文字告訴 AI。

| 測試 | 檢查什麼 |
|---|---|
| `aSignHasALineForEachSide` | 它的 id、座標、有沒有上蠟，以及每一面的文字；各行接在一起，空的省略 |
| `aTextCannotPassForAnotherPartOfTheReply` | 告示牌、書頁、書名和作者名稱裡有引號、換行，以及看起來像另一面、事件或錯誤的文字時，都留在原本的位置 |
| `norCanOneThatEndsWithABackslash` | 告示牌上的，以及後面被截斷的書頁，最後的反斜線都換成 `/`，引號就在那裡結束 |
| `aBookHasALineForEachPage` | 已經簽名的有書名和作者；從 AI 想要的那一頁開始 |
| `aBookWithoutPagesIsNoError` | 一行都沒有；要讀第 2 頁時會拒絕 |
| `aPageThatIsNotThereIsRefused` | 原因會寫出總共有幾頁 |
| `aLongBookIsToldInParts` | 一次 8000 個字元可以，在 Java 裡占兩個位置的字也算一個；`next_page` 說明從哪裡接著讀 |
| `aPageThatIsTooLongIsCutAndSaysSo` | 一頁有 8001 個字元時會有 `cut=true` |
| `theOnlyBookIsReadWithoutSayingWhich` | 只有一本時直接讀，AI 指定的那一本也是 |
| `severalBooksAreListed` | 每本一行，寫出書名，沒有書名的就寫開頭的 60 個字元 |
| `aBookThatIsNotCarriedIsRefused` | 一本都沒有時，以及編號太小或太大時 |

### WriteOrderTest

AI 能要求寫什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theSideIsFrontOrBackOrLeftOut` | 其他的面都會拒絕 |
| `aSignNeedsATextAndHasNoTitle` | 沒有文字，或寫了書名 |
| `aBookNeedsATextOrATitleAndHasNoSide` | 文字和書名有一個就夠 |
| `aTitleThatNoPlayerCanTypeIsRefused` | 15 個字元可以，16 個不行 |
| `whereItIsComesFirst` | 座標只寫一部分時，最先拒絕 |
| `lineBreaksAndTabsAreAsTheGameTakesThem` | 各種換行都變成同一種，定位字元變成空格；書名裡的換行也變成空格 |
| `aCharacterThatTheGameDoesNotAllowIsRefused` | 文字或書名裡有這種字元時，例如用來改變顏色的 |

### LinesTest

文字怎麼排進告示牌的四行。

| 測試 | 檢查什麼 |
|---|---|
| `eachLineOfTheTextIsOneOfTheSign` | 空的行也算；頭尾的空格去掉，剩下的行留空 |
| `aLineThatIsTooWideGoesOnAfterASpace` | 剛好放得下的一行不會斷開 |
| `aWordThatIsTooWideIsBroken` | 在 Java 裡占兩個位置的字不會從中間斷開 |
| `aLetterThatIsWiderThanTheSignStillGetsALine` | 這樣才排得完 |
| `moreThanFourLinesAreRefused` | 文字本身的行和斷開後多出來的行都算；原因會寫出有幾行、放得下多少 |
| `aLineThatTheServerDoesNotTakeIsRefused` | 超過 384 個字元，不管多窄 |

### SignRulesTest

玩家能不能在告示牌上寫字，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `theSideIsTheOneThatThePlayerStandsBefore` | AI 沒有指定時；指定同一面也可以 |
| `theOtherSideIsOutOfReach` | 原因會寫出要往哪個方向走 |
| `aSignOnAWallHasOnlyAFront` | 從後面搆不到，寫背面會拒絕 |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | 沒有 `replace` 就拒絕 |
| `aTextThatIsThereAlreadyIsNotWrittenAgain` | 回傳 `already=true`，上了蠟的告示牌和另一面也是 |
| `nobodyWritesOnAWaxedSign` | 有 `replace` 也不行 |
| `whatOnlyCommandsMakeStays` | 有 `replace` 也一樣 |
| `theReplyTellsWhatTheServerHas` | 和 AI 想寫的不同時有 `altered=true` |

### PagesTest

文字怎麼排進書頁。

| 測試 | 檢查什麼 |
|---|---|
| `aShortTextIsOnePage` | 中間有一個空行 |
| `theTextGoesOnWhereThePageIsFull` | 剛好填滿一頁的文字不會多出一頁 |
| `emptyLinesAtTheTopAndAtTheBottomAreLeftOut` | 兩頁交接的地方也一樣 |
| `threeDashesBeginAPage` | 那一行沒有別的字時才算；連續兩行不會多出空白頁 |
| `aTextWithoutAnythingIsRefused` | 只有這種行和空行 |
| `aBookHasAHundredPages` | 多一頁就拒絕，原因會寫出需要幾頁 |
| `aPageThatTheServerDoesNotTakeIsRefused` | 超過 1024 個字元，不管多窄 |

### BookRulesTest

寫在哪一本書，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `aBlankBookIsTakenFirst` | 不管放在哪裡；只有空白頁的也算空白，有 `replace` 時也一樣 |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | 沒有 `replace` 就拒絕，AI 說了是哪一本也一樣 |
| `theAiSaysWhichOfSeveralItMeans` | 有兩本都有字時一定要說；沒有那個編號時會拒絕 |
| `nobodyWritesInASignedBook` | 有 `replace` 也不行；沒有 `writable_book` 時會告訴 AI 怎麼做一本 |
| `aBookIsSignedAsItIs` | 簽有字的那一本，不簽空白的 |
| `whatIsThereAlreadyIsNotWrittenAgain` | 文字和書名都一樣的書回傳 `already=true`；AI 指定另一本，或只有書名不同時，照樣寫 |
| `onlyTheBookThatWasChosenIsWrittenIn` | 到時候那個位置是另一本書，或沒有書了，就拒絕 |
| `itIsWrittenOnceTheServerHasAnotherBookThere` | 要簽名時，簽了名的書才算，文字和原本一樣也算 |
| `theReplyTellsWhatTheServerHas` | 和 AI 想寫的不同時有 `altered=true` |

### SignProgressTest

在告示牌上寫字的每一刻。

| 測試 | 檢查什麼 |
|---|---|
| `theTextIsWrittenOnceTheScreenIsOpen` | 點下去、等待、寫字、等伺服器、完成 |
| `anotherTextBeforeItIsWrittenIsNotTheOwnOne` | 寫字之前的改變不算 |
| `somethingStaysInTheWay` | 3 秒內點不到就放棄 |
| `theServerAnswersWithoutOpeningTheScreen` | 伺服器回應後過 1 秒就放棄 |
| `theServerDoesNotAnswerTheClick` | 5 秒後放棄 |
| `theServerDoesNotConfirmTheTextAndThatIsTheLongest` | 寫完 5 秒後放棄，而且不會超過它說的時間 |

## 觀察（`core/observe`）

### CompassTest

方位的名稱。

| 測試 | 檢查什麼 |
|---|---|
| `namesTheEightPointsWithNorthAsMinusZ` | 八個方位，北是 -z、東是 +x |
| `picksTheNearestPoint` | 介於兩個方位之間時，選比較近的 |
| `noHorizontalLengthIsHere` | 正上方或正下方是 `here` |

### CoordsTest

座標的寫法。

| 測試 | 檢查什麼 |
|---|---|
| `roundsDownLikeBlockPositions` | 無條件捨去到方塊，負數也一樣 |

### DayTimeTest

一天的時段。

| 測試 | 檢查什麼 |
|---|---|
| `eachPartFollowsTheOneBefore` | 每一段都從自己的第一個 tick 開始，前一個 tick 還算上一段 |
| `aNewDayGoesOnWithDay` | 換日、tick 重新算起時還是 `day` |
| `laterDaysAreLikeTheFirst` | 時鐘過了第一天會繼續往上加，結果一樣 |
| `countsTheDaysThatAreOver` | 一天的最後一個 tick 過了，才算過完一天 |
| `isWrittenInSmallLetters` | 回傳內容寫 `dusk`，不是 `DUSK` |

### KindIdsTest

AI 要找的方塊或生物種類，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `idsAreSeparatedByCommas` | 空白、`minecraft:` 和最後多出的逗號都沒關係 |
| `anIdOfAnotherModKeepsItsNamespace` | `other:stone` 不是 `stone` |
| `whatIsNamedTwiceCountsOnce` | 同一個 id 有沒有 `minecraft:` 都算同一種 |
| `asManyAsAllowedAreFine` | 8 種不會被拒絕 |
| `moreAreRefused` | 9 種會被拒絕 |
| `whatIsMissingComesLast` | 回傳內容最後寫出一個都沒有的種類 |
| `nothingIsSaidOfWhatIsMissingWhenAllAreThere` | 每一種都有找到時，沒有那一行 |

### MobIdsTest

AI 可以找哪些生物。

| 測試 | 檢查什麼 |
|---|---|
| `mobsAreFine` | 史萊姆和牛不會被拒絕 |
| `noneIsRefused` | 一個 id 都沒有會被拒絕 |
| `tooManyAreRefused` | 9 種也會 |
| `whatIsNoMobIsNamed` | 只要有一個 id 不是生物就拒絕，原因會列出所有這樣的 id；提示會說怎麼找其他玩家 |

### BlockIdsTest

AI 可以找哪些方塊。

| 測試 | 檢查什麼 |
|---|---|
| `blocksAreFine` | 8 種方塊不會被拒絕 |
| `moreAreRefused` | 9 種會被拒絕 |
| `noneIsRefused` | 一個 id 都沒有也會被拒絕 |
| `whatIsNoBlockIsNamed` | 只要有一個 id 不是方塊就拒絕，原因會列出所有這樣的 id |
| `airIsRefused` | 有空氣就拒絕，不管還有什麼 |

### BoxTest

AI 要看的範圍。

| 測試 | 檢查什麼 |
|---|---|
| `theCornersComeInAnyOrder` | 每個方向上，哪一個角比較低都可以 |
| `bothCornersBelongToIt` | 從 -1 到 1 是三格 |
| `asManyBlocksAsAllowedAreFine` | 1000 格不會被拒絕，不管是立方體還是排成一列 |
| `moreAreRefusedWithTheLimit` | 1100 格會被拒絕，原因會寫出三邊的長度和上限 |
| `theLargestThatCanBeAskedForIsRefused` | 從最小到最大的數字圍成的範圍也會被拒絕，雖然格數多到算不出來 |
| `itsPlacesGoFromTheBottomUp` | 由下往上一層一層，同一層由北到南，同一排由西到東 |
| `theLastPlaceThatCanBeAskedForIsOnlyOne` | 座標是最大的數字時，逐格看也會結束 |
| `severalStandInOneText` | 好幾個範圍之間用 `;` 隔開 |
| `twoOverlapWhenTheyHaveAPlaceInCommon` | 共用一個角、或一個在另一個裡面，都算重疊；緊鄰的不算 |
| `theBoxAroundTwoHasBothInIt` | 最小的那個，一個在另一個裡面時也對 |
| `aBoxCanBeMoved` | 往東、往上和往南 |
| `noNumberOfAMovedBoxBecomesTooLargeToBeReadAgain` | 每個方向最大到 99,999,999，很大的數字也不會變成很小的 |

### BlockKindTest

方塊和它的狀態怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockWithoutPropertiesIsItsId` | 石頭就是 `stone` |
| `whatIsNotAsUsualIsTold` | 朝東、打開的門是 `oak_door[facing=east,open=true]` |
| `whatIsAsUsualIsLeftOut` | 與預設狀態相同的門是 `oak_door` |
| `theDistanceOfLeavesIsNotTold` | 離原木近的和遠的樹葉都一樣 |

### AreaListTest

哪一格是什麼方塊的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `ofAirOnlyTheNumberIsTold` | 全是空氣時沒有任何行 |
| `aSingleBlockHasNoNumber` | 只有一格時只寫座標 |
| `equalNeighborsAreJoinedInAllDirections` | 整塊石頭是一個範圍，座標是負數也一樣 |
| `whatDoesNotFitIntoOneBoxTakesMore` | 石頭中間夾著一格泥土時，石頭分成好幾塊 |
| `noPlaceIsToldTwice` | 兩條交叉的地方只屬於其中一條 |
| `aBoxGrowsUpOnlyAsAWhole` | 缺一格的那層不會跟下面那層合併 |
| `kindsComeInTheOrderFromTheBottomUp` | 最低的種類在前，在更高處又出現的還是同一行 |
| `whatIsUnknownIsNoAirAndComesLast` | 沒有載入或在世界之外的不算空氣，排在方塊後面 |
| `theLongestReplyWithTwoKindsIsWhatTheLimitSays` | 1000 格相鄰的都不同，又離世界中心很遠時，大約 18,000 個字元 |
| `placesInAnyOrderAreJoined` | 一格一格的位置不管順序，都會由下往上合併成範圍；沒有位置就沒有範圍 |

### AreaReaderTest

讀同樣寫法的那幾行，AI 用它來指定哪裡放什麼。

| 測試 | 檢查什麼 |
|---|---|
| `anEntryIsABlockAndItsPlaces` | 一個 id，加上三個方向都有範圍的位置和一個單獨的位置 |
| `whatInspectAreaAnswersCanBeReadAsItIs` | 回傳內容的那幾行可以原樣讀回來，包括 `-`、`n=` 和狀態 |
| `anyWhiteSpaceIsBetweenTheWords` | 好幾項可以寫在同一行，一項也可以分成好幾行 |
| `whatDoesNoHarmIsPassedOver` | 橫線、`n=`、`minecraft:` 和多出的 `;` 都沒關係，`;` 單獨出現也一樣；其他模組的名稱會留著 |
| `bracketsHoldHowABlockStands` | 狀態的寫法和指令一樣，中間有空格或換行也可以 |
| `aRangeGoesInEitherDirection` | 由大到小和由小到大是一樣的範圍 |
| `openIsNoBlock` | `open` 和方塊分得開 |
| `thePlacesOfAnEntryComeOneByOne` | 一個範圍接一個範圍，每個都由下往上 |
| `aTextWithoutABlockIsRefused` | 沒有內容、只有空白、只有橫線、只有 `;` |
| `placesWithoutABlockAreRefused` | `at=` 寫在最前面，或同一個方塊後面有第二個 `at=` |
| `aBlockWithoutPlacesIsRefused` | 方塊在最後面、後面接著另一個方塊或不是 `at=` 的東西；原因會寫出是哪個方塊 |
| `positionsWithSpacesInBetweenAreRefused` | 單獨出現的位置會指出來，空格在 `;` 的哪一邊都一樣，提示會說要全部寫在一起 |
| `whatIsNoPositionIsRefused` | 數字太少或太多、小數、用橫線代替 `..`、`~`、大到世界放不下的數字，以及空的 `at=`；原因會寫出是哪個位置 |
| `whatIsNotWrittenLikeABlockIsRefused` | 大寫、不完整的括號、其他的鍵、逗號、引號和其他文字；原因會寫出是哪個詞 |
| `anIdHasNothingThatALineIsMadeOf` | id 只有小寫字母、數字、`_`、`.`、`:`、`/` 和 `-`；空格、換行、括號、引號和 `;` 都不行 |
| `airIsRefusedAndTheHintNamesOpen` | 提示會說怎麼把位置空出來，以及要拿掉東西時用哪些工具 |
| `asManyPlacesAsAllowedCanBeRead` | 全部加起來 32,768 格可以，`open` 的也算在內 |
| `moreAreRefusedBeforeTheyAreLookedAt` | 多一格就拒絕，多到算不出來的範圍也一樣 |
| `aLongTextIsReadInOneGo` | 20,000 個位置，以及長達五十萬個字母的詞 |
| `aRefusalSaysWhichLineItIsAbout` | 那個詞在哪一行，或沒寫位置的方塊在哪一行；說的是全部內容，或沒有錯時是 0 |

### NearbyListTest

附近有什麼的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `nothingGivesNoLines` | 附近什麼都沒有時沒有任何行 |
| `oneLinePerKindWithTheNearestFirst` | 兩隻豬合成一行，附數量、較近那隻和另一隻的座標；只有一隻的牛不寫數量，也沒有 others |
| `aPileCountsAsManyAsItHolds` | 20 支和 3 支的兩堆火把合計 23；只有一堆的 7 個煤炭會寫數量，但沒有 others |
| `nearerKindsComeFirst` | 近的種類排在前面 |
| `heightCountsInTheDistance` | 上方 6 格的生物比旁邊 3 格的遠 |
| `sameDistanceGoesByName` | 距離相同時照名稱排 |
| `ofAKindOnlyTheNearestFewAreListed` | 7 格原木只有最近 6 格寫座標，近的在前，數量則全部算 |
| `aKindOfWhichThereIsNoneHasNoLine` | 找了但沒有的種類不會列出 |
| `theFirstOfTwoAtTheSameDistanceComesFirst` | 同一種距離相同的，維持原來的順序 |

### ConditionTest

玩家的哪些狀況只在有得說時才寫。

| 測試 | 檢查什麼 |
|---|---|
| `fullAirAndNoExperienceAreNotTold` | 空氣是滿的、沒有經驗值時都不提 |
| `airIsToldInSecondsThatAreCertain` | 比 15 秒少一個 tick 是 `14s`，不到一秒是 `0s` |
| `belowNothingThereIsNoAirLeft` | 原版會數到 -20，也寫成 `0s` |
| `experienceIsToldWithWhatTheNextLevelNeeds` | `level=12 xp=14/31` |
| `eitherALevelOrAPointIsExperience` | 只有等級沒有點數時會寫，還沒到第一級但有點數時也會 |

### EffectTest

玩家身上的效果怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsLeftIsToldInWholeSeconds` | 1800 tick 是 `90s`，不滿一秒的四捨五入 |
| `whatDoesNotEndLastsForever` | 不會結束的是 `forever` |
| `eachHasALineByItsId` | 不管原本的順序，都依 id 排 |
| `onlyAStrongerOneHasALevel` | 速度 II 有 `level=2`，速度 I 沒有 |

### ItemListTest

玩家帶了什麼的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `stacksOfAKindShareALineInTheOrderOfTheFirst` | 兩疊同種物品加在一起算，只有一個時不寫數量 |
| `itemsThatWoreOutDifferentlyHaveTheirOwnLines` | 剩餘次數相同的鎬共用一行，不同的另外一行 |
| `whatIsInHandCountsWithTheInventory` | 手上的一疊和物品欄裡的一疊是同一行，並標示在手上 |
| `theOffHandAndWornItemsHaveTheirOwnLines` | 會標示出來，也不跟物品欄裡的同種物品一起算 |
| `detailsComeAfterWhatIsLeftOfIt` | 有附魔又有名稱的弓：附魔依 id 排，接著是名稱，最後是在哪裡 |
| `itemsWithOtherDetailsHaveTheirOwnLines` | 同一種藥水共用一行，不同種或有名稱的另外一行 |
| `aNameIsOnlyAWord` | 名稱裡有換行和 `worn=true` 時，還是只在自己的值裡 |

### DurabilityTest

會磨損的東西什麼時候該留著修。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsPreciousOrEnchantedIsToBeRepairedBeforeItBreaks` | 珍貴或附魔的剩幾次就壞時要留著，多一次就不用 |
| `anythingElseIsUsedUntilItBreaks` | 普通的東西不管剩幾次都照用 |

### WearNewsTest

AI 什麼時候會知道正在用的東西快壞了。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsAboutToBreakIsToldEachTimeItGetsLess` | 剩幾次就壞時通知；次數沒變就不再說，變少時再說 |
| `onlyWhatIsLeftNowIsTold` | 中間經過的次數不說 |
| `afterARepairItIsToldAgain` | 次數變多不通知，之後再變少才說 |
| `aShieldIsInTheOffHand` | 盾牌標示 `offhand=true` |
| `eachItemHasItsOwnLine` | 手上的和穿著的各一行，並標示出來 |
| `whatIsPutAwayIsNotToldUntilItIsUsedAgain` | 收起來時不說，原樣拿回來時也不說 |
| `whatDoesNotWearOutIsNoNews` | 不會磨損的東西不說 |
| `anotherWorldBeginsAnew` | 離開世界後沒有東西要說，說過的可以再說 |

### RoomNewsTest

AI 什麼時候會知道物品欄沒有空格了。

| 測試 | 檢查什麼 |
|---|---|
| `theLastEmptySlotIsToldOnce` | 還有一格時不說，沒有了才說，而且只說一次 |
| `itIsToldAgainAfterThereHasBeenRoom` | 中間有過一個空格就會再說 |
| `whatHasPassedByThenIsNotTold` | 已經又有空格時不說 |
| `anInventoryThatWasFullFromTheStartIsNoNews` | 之前沒有過空格就沒有事件 |
| `anotherWorldBeginsAnew` | 離開世界後，在那裡有過的空格不算數 |

### WearWarningTest

什麼時候警告玩家有東西快壞了。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsAboutToBreakIsToldOnce` | 剩 10 次時說一次，之後更少也不再說，收起來再拿出來也一樣 |
| `afterARepairItIsToldAgain` | 曾經回到 10 次以上，之後會再說 |
| `eachItemIsToldByItself` | 說過一樣東西之後，另一樣還是會說 |
| `whatThePlayerWouldNotSeeIsToldLater` | HUD 沒有位置顯示時先不說，有位置了才說；這段期間修好過也算 |
| `anotherWorldBeginsAnew` | 離開世界後，說過的會再說 |
| `whatDoesNotWearOutIsNotTold` | 沒有使用次數的東西不說 |

### FreezeNewsTest

AI 什麼時候會知道世界被 `/tick freeze` 停住了。

| 測試 | 檢查什麼 |
|---|---|
| `theBeginningAndTheEndAreToldOnce` | 停住時說一行，寫出哪些東西不會動；又動時再說一行 |
| `whatHasPassedByThenIsNotTold` | 到下一次回答時已經又動了，就不說 |
| `anAiThatConnectsHearsOfItToo` | 新連線的 AI 不知道這件事，所以會說 |
| `anotherWorldBeginsAnew` | 離開的那個世界的事不再說 |

### SkyNewsTest

跟上次回傳時相比，時段和天氣有什麼改變。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstAnswerHasNoNews` | 第一次沒有東西可以比，所以沒有事件 |
| `aChangeIsToldOnce` | 新的時段或天氣只說一次 |
| `timeAndWeatherHaveALineEach` | 兩個都變時，各有一行 |
| `onlyWhatItIsLikeNowIsTold` | 中間經過的不說，已經變回原樣的也不說 |
| `whatChangedInAnotherDimensionIsToldOnTheWayBack` | 沒有時段和天氣的維度裡沒有事件；回來後跟上次在那裡時比 |
| `anotherWorldBeginsWithoutNews` | 離開世界後重新開始比 |

## 回傳內容與暫停（`core/result`、`core/control`）

### KvTest

`key=value` 的寫法。

| 測試 | 檢查什麼 |
|---|---|
| `plainValuesAreWrittenAsIs` | 簡單的文字和整數照原樣寫出 |
| `nullValuesAreSkipped` | 沒有值的鍵會省略 |
| `wholeNumbersDropTheFractionAndOthersKeepOneDigit` | 20.0 寫成 `20`，19.34 寫成 `19.3`；很大的數字保留 `.0` |
| `textWithSpacesStandsBetweenQuotes` | 有空白的文字放在引號裡，裡面的引號和換行都不能讓它提早結束 |

### SectionTest

| 測試 | 檢查什麼 |
|---|---|
| `eachThingGetsALineBelowTheHead` | 一份清單是第一行，加上每樣東西各一行 |

### ForeignTextTest

別人寫的文字（例如物品的名稱）怎麼放進回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `spacesBecomeOneUnderscore` | 連續幾個空白換成一個 `_`，頭尾的空白去掉 |
| `lettersOfEveryScriptStay` | 中文、有重音的字母和印地文的符號照原樣寫出 |
| `nothingLooksLikeAnotherPartOfTheReply` | 換行、`=`、`\|`、`;` 和 `:` 都換成 `_` |
| `whatCannotBeSeenIsNotPassedOn` | 沒有寬度的字元、改變書寫方向的字元和半個字元也是 |
| `neitherAreLettersAndAccentsThatShowNothing` | 空白的字母，以及能藏文字的附加符號，都換成 `_`；整個名稱只有這些時就是 `_` |
| `nothingThatUnicodeSaysToIgnoreIsPassedOn` | Unicode 說可以忽略的每一個字元也一樣 |
| `aNameOfWhichNothingCanBeWrittenIsStillOne` | 只有符號或空白的名稱是 `_` |
| `aLongTextIsCut` | 只留 50 個字元，而且不會切在一個字元中間 |
| `aTextThatIsQuotedKeepsItsSigns` | 放在引號裡的文字保留符號和空白，只去掉頭尾的空白 |
| `aTextThatIsQuotedIsOneLineAndCannotEndTheQuotes` | 各種換行、定位字元和連續的空白都變成一個空白，`"` 換成 `'` |
| `norCanWhatLooksLikeQuotes` | Unicode 認為容易和 `"` 混淆的都換成 `'`，只有一個意第緒文字母例外；低位和中日文的引號也一樣 |
| `norCanABackslashAtTheEndMakeThemAPartOfTheText` | 最後面的反斜線，以及 Unicode 認為相同的符號，換成一個 `/`；其他位置的保留 |
| `aTextThatIsQuotedHidesNothing` | 看不見的字元都會去掉，包括 Unicode 說可以忽略的每一個字元 |

### ToolResultTest

成功和錯誤的文字。

| 測試 | 檢查什麼 |
|---|---|
| `okCarriesTheTextAndNoCode` | 成功時有文字，沒有錯誤碼 |
| `errorUsesTheCodesDefaultHint` | 錯誤最後附上該錯誤碼的預設提示 |
| `errorWithoutDefaultHintHasNoHint` | 錯誤碼沒有預設提示時就不附 |
| `explicitHintReplacesTheDefaultAndBlankRemovesIt` | 指定的提示會取代預設的；給空白就不附提示 |
| `errorIsAlwaysOneLine` | 原因和提示裡的換行會變成空白 |
| `anErrorKeepsItsReasonToBeSaidInOtherWords` | 可以單獨讀出原因，只有一行、不含提示；成功時沒有原因 |
| `anErrorCanTellMore` | 可以在原因的最後、提示之前多說一些；成功時維持原樣 |
| `theNextStepOfAnErrorCanBeSaidInOtherWords` | 可以單獨讀出提示，預設的提示也一樣；沒有提示或成功時就沒有 |
| `errorNeedsAReason` | 不接受沒有原因的錯誤 |

### CountTest

AI 給 `count` 這類數字時，可以給多少。

| 測試 | 檢查什麼 |
|---|---|
| `anyNumberFromOneToTheMostIsFine` | 1 和上限都可以 |
| `nothingHasToBeSaid` | 可以不說 |
| `anyOtherIsRefusedWithTheRange` | 0 和超過上限的都拒絕，原因會寫是哪個參數、範圍多少 |
| `withoutAMostOnlyLessThanOneIsRefused` | 沒有上限時，1 以上都可以 |

### WaitLimitsTest

一次呼叫最多可以多久。

| 測試 | 檢查什麼 |
|---|---|
| `theAiWaitsLongerThanTheLongestCallTakes` | 啟動腳本讓 AI 等的時間，比一次呼叫最多的 140 秒，加上先落地的 3 秒和遊戲忙碌時的 10 秒還長 |
| `aCallStaysInFrontForAsLongAsTheAiWaits` | 啟動腳本讓 Claude Code 等到 AI 不再等的時間，才把呼叫移到背景 |

### ClickProgressTest

點一下讓方塊改變時（例如放置方塊），依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockHasChangedOnceTheServerConfirmsIt` | 試到點得下去，再等伺服器；伺服器回應後才算完成 |
| `laterChangesDoNotDelayTheConfirmation` | 只等點下去的那一次變更，不等後來的 |
| `aBlockThatCannotBeClickedEndsIt` | 一直點不下去，太久就結束 |
| `aChangeTheServerTakesBackIsNone` | 伺服器回應時已經變回原樣，不算完成 |
| `aServerMayTakeTheChangeBackBeforeTheNextTick` | 伺服器在下一個 tick 之前就回應也一樣 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束 |
| `anEarlyEndTellsOfAClickWithoutAnAnswer` | 中途被打斷時，回傳會寫出伺服器還沒回應的那次點擊 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

### InventoryProgressTest

在物品欄裡移動物品時（例如 `equip` 和 `drop`），依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `itIsDoneOnceTheServerHasMovedTheItems` | 馬上向伺服器提出要求，等它移動物品後才算完成 |
| `nothingIsMovedWhileTheScreenIsOpen` | 玩家開著畫面時會等 |
| `aScreenThatOpensAfterwardsDoesNotMatter` | 提出要求之後才打開的畫面不影響 |
| `aScreenThatStaysOpenEndsIt` | 畫面開著太久時結束 |
| `aServerThatDoesNotMoveThemEndsIt` | 伺服器沒有移動物品時結束 |
| `onceTheServerHasBeenAskedItMayBeDone` | 途中被停下時，只有在已經請伺服器移動之後，才會在原因裡說可能已經移好了 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

### StationProgressTest

使用熔爐這類會打開畫面的方塊時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theItemsAreMovedOnceTheBlockIsOpen` | 點下去、等它打開、再等一個 tick，然後移動物品 |
| `theServerGetsATickMoreThanItTookToOpenTheBlock` | 會等伺服器這麼久，看它有沒有把東西放回去 |
| `theBlockWorksForAsLongAsItNeeds` | 方塊處理物品要多久就等多久，之後才開始等伺服器把東西放回去 |
| `aScreenThatIsClosedWhileTheBlockWorksEndsIt` | 方塊還在處理時畫面就關掉，就結束 |
| `whatTheServerPutsBackIsNotDone` | 東西被放回去時結束 |
| `aScreenThatIsClosedTooEarlyEndsIt` | 畫面太早關掉時結束 |
| `somethingInTheWayEndsIt` | 有東西擋著太久時結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有打開它時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

### AnswerTest

向伺服器要鐵砧這類有畫面的方塊裡的東西之後，等它回應。

| 測試 | 檢查什麼 |
|---|---|
| `theNumbersGetATickMoreThanTheItems` | 有回應的第一個跡象之後再等一個 tick，因為要花的等級比物品晚到 |
| `aServerThatDoesNotAnswerIsNotWaitedForAnyLonger` | 5 秒沒有回應時結束 |
| `anAnswerInTheLastTickStillCounts` | 還算數的最慢回應，剛好在它說的最多 tick 數結束 |

### LateScreenTest

點下方塊或生物的動作結束後，還要等它的畫面多久。

| 測試 | 檢查什麼 |
|---|---|
| `itIsClosedHoweverLateTheServerAnswers` | 伺服器還沒回應這次點擊時，打開的畫面會關掉 |
| `itIsClosedWhenItOpensALittleAfterTheAnswer` | 回應後的一秒內也一樣 |
| `aSecondAfterTheAnswerNoneIsExpected` | 過了這一秒就不再等 |
| `whatOpensAfterTheNextClickStaysOpen` | 回應之後玩家又點了一次時，下一個畫面屬於新的那一次，不會關掉 |
| `aNextClickBeforeTheAnswerChangesNothing` | 回應之前又點了一次時，和回應一起來的畫面還是會關掉 |
| `afterAClickThatIsNeverAnsweredItIsClosedForFiveSeconds` | 伺服器不會回應點在生物上的點擊；五秒內打開的畫面會關掉 |
| `fiveSecondsAfterAClickThatIsNeverAnsweredNoneIsExpected` | 過了這五秒就不再等 |
| `whatOpensAfterTheClickThatFollowsOneThatIsNeverAnsweredStaysOpen` | 玩家又點了一次生物時，下一個畫面屬於新的那一次，不會關掉 |

### AfloatTest

玩家在水裡什麼時候會自己按跳躍。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverSwimsPressesJump` | 在水面、水面下，以及頭在水裡站在水底時 |
| `whoeverHasTheHeadOutOnTheirFeetDoesNot` | 站在淺水裡、頭在外面時不按 |
| `onLandNobodyDoes` | 在陸地上不按 |
| `whoeverRidesOrFliesDoesNot` | 在船上、騎著動物或飛行時不按 |

### ControlTest

哪些工具能執行、最近執行的是哪個，以及 AI 是不是在玩。

| 測試 | 檢查什麼 |
|---|---|
| `everyToolRunsUntilPaused` | 玩家暫停之前，所有工具都能用 |
| `pausedAllowsOnlyStatus` | 暫停時只有 `get_status` 能用，其他回傳 `PAUSED` 錯誤 |
| `resumingAllowsEverythingAgain` | 恢復後所有工具又能用 |
| `theAiPlaysAfterACallUnlessItIsPaused` | 呼叫之後就算在玩，但玩家暫停它時不算 |
| `remembersTheLastToolThatRan` | 「最近的工具」是最後執行的那個，暫停時執行的也算 |
| `refusedCallsAreNotTheLastTool` | 被拒絕的呼叫不算 |

### HandoffTest

把工作交給 client thread 並等它做完。

| 測試 | 檢查什麼 |
|---|---|
| `answersWhatTheTaskReturns` | 呼叫的一方會拿到工作的結果 |
| `throwsWhatTheTaskThrows` | 呼叫的一方會收到工作本身的例外 |
| `aTaskThatDidNotStartInTimeNeverRuns` | 逾時之後，還在排隊的工作輪到時什麼都不做 |
| `aTaskThatStartedInTimeIsWaitedFor` | 已經開始的工作就算超過時限，還是會等到結果 |

### HudLineTest

HUD 的文字。

| 測試 | 檢查什麼 |
|---|---|
| `offWhenTheServerDidNotStart` | 伺服器沒啟動時顯示 AI 未連線，暫停中也一樣 |
| `nothingWhileTheAiDoesNotPlay` | 第一次呼叫之前，以及最後一次呼叫的 30 秒之後，都不顯示文字 |
| `showsTheLastToolWhileTheAiThinks` | 沒有動作在執行時，顯示最近的工具做了什麼 |
| `showsWhatThePlayerDoes` | 有動作在執行時，顯示動作的內容，而不是工具 |
| `whatHasJustHappenedComesBeforeWhatThePlayerDoes` | 失敗或警告會取代動作和最近用的工具，但不會取代戰鬥；AI 沒在玩時不顯示 |
| `aNoticeHasRoomOnlyWhenTheLineShowsIt` | 判斷能不能顯示失敗或警告的結果，和實際有沒有顯示一致：AI 正在玩時可以，戰鬥或暫停時不行 |
| `aNoticeFromRightBeforeAFightIsSeenAfterIt` | 戰鬥和暫停的時間不算在它的 4 秒裡 |
| `pausedNamesTheKeyToResume` | 暫停時顯示恢復要按的鍵 |
| `aFightNamesTheMobsAndTheKeyToStop` | 玩家自己還手時，顯示是哪些生物和停止要按的鍵 |
| `pausedComesBeforeAFight` | 戰鬥還沒結束就暫停時，顯示 AI 已暫停 |

### NoticeTest

HUD 短暫顯示的失敗或警告。

| 測試 | 檢查什麼 |
|---|---|
| `itIsShownForFourSeconds` | 顯示 4 秒，之後消失 |
| `onlyTheLastOneIsShownAndForItsWholeTime` | 新的會取代舊的，而且一樣顯示滿 4 秒 |
| `aFailureNamesTheToolAndTheKindOfError` | 工具要做的事，加上是哪一種錯誤 |
| `whatTheLineTellsByItselfIsLeftOut` | 暫停、被攻擊和碰到熔岩不算要顯示的失敗 |

### PlayingTest

AI 是不是正在玩，思考時也算。

| 測試 | 檢查什麼 |
|---|---|
| `theAiIsNotThereBeforeItsFirstCall` | 第一次呼叫之前不算在玩 |
| `aCallCountsBeforeTheNextTick` | 一呼叫就算在玩，不必等下一個 tick |
| `afterACallItMayThinkForAWhile` | 呼叫之後 30 秒內還算在玩 |
| `theTimeBeginsWhenTheActionEnds` | 從呼叫的動作結束時開始算 |
| `aCallThatIsRefusedDoesNotCount` | 暫停時被拒絕的呼叫不算 |

### ReflexNewsTest

玩家自己做的事要告訴 AI 什麼；這裡以不是 AI 發動的戰鬥為例。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAnAttackNothingIsToldOrRefused` | 沒被攻擊時沒有消息，動作也能開始 |
| `duringAFightNoActionStarts` | 戰鬥中拒絕所有動作，原因會寫是哪些生物 |
| `aFightThatGoesOnIsToldEachTime` | 還沒打完時，每次都說 |
| `afterAFightNoActionStartsUntilTheAiHasBeenTold` | 打完後，說明結果之前都拒絕動作；結果只說一次 |
| `aSecondFightIsToldWithTheFirst` | 上一場的結果和正在打的這場一起說 |
| `theWayOutOfLavaIsToldInTheSameWay` | 離開熔岩和戰鬥一樣會說明、會拒絕動作，但錯誤不同 |
| `whatIsNotFoughtDoesNotKeepTheAiFromGoingOn` | 沒有還手的生物也會說，但不拒絕動作 |
| `withoutAFightNobodyWaits` | 沒有戰鬥時，不用等 |
| `whoeverWaitsGoesOnWhenTheFightIsOver` | 戰鬥中會等到打完，這時已經有結果可以說 |
| `lavaDuringAFightKeepsTheAiWaitingUntilThePlayerIsOut` | 戰鬥因為碰到熔岩而結束時，會等到玩家離開熔岩。戰鬥的結果馬上就能說，動作則因為熔岩而拒絕 |
| `whoeverWaitsGoesOnAfterTheLongestTime` | 還沒打完，也不會等超過上限 |
| `whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft` | AI 取消呼叫，或玩家離開世界時，就不再等 |
| `anotherWorldBeginsAnew` | 離開世界後，之前的都不說，也不拒絕 |

## 給玩家看的文字（`core/hud`）

### HudTextTest

語言檔，玩家看到的文字都在裡面。

| 測試 | 檢查什麼 |
|---|---|
| `everyLanguageHasTheSameTextsAsEnglish` | 每種語言都不缺文字，也沒有多餘的 |
| `theirTextsHaveTheSamePlaces` | 每段文字裡放名稱和數字的位置，數量和英文一樣，順序可以不同 |
| `thereIsATextForEverythingThatTheLineSays` | HUD 的每一種文字都在語言檔裡，也沒有多餘的 |
| `thereIsATextForEveryToolAndNoOther` | 模組的每個工具也一樣 |
| `thereIsATextForEveryErrorThatIsShown` | 每種錯誤也一樣，暫停、被攻擊和碰到熔岩除外 |
| `severalThingsAreListed` | 只有一樣時單獨寫，多樣時照順序列出 |

## MCP 伺服器（`mcp`）

### ToolRegistryTest

註冊和執行工具。

| 測試 | 檢查什麼 |
|---|---|
| `pausedRefusesWithoutRunningTheHandler` | 暫停時工具完全不會執行 |
| `listsToolsInRegistrationOrder` | 工具照註冊的順序列出 |
| `theClientIsToldWhatAToolTakesAndWhetherItOnlyReads` | 只讀取的工具和會取代東西的工具，列出的完整內容：名稱、說明、參數和標示 |
| `rejectsBadOrDuplicateNames` | 名稱重複，或有大寫和連字號時會拒絕 |
| `rejectsADescriptionThatTheClientWouldCutOff` | 4,096 個字元的說明可以用，更長的會拒絕 |
| `callPassesTheArguments` | 工具會收到參數 |
| `anArgumentThatTheToolDoesNotKnowIsRefusedWithoutRunningTheHandler` | 把 `count` 寫成 `cout`：原因會指出它並列出有哪些參數，工具不會執行 |
| `badArgumentsAreInvalidArguments` | 參數錯誤變成 `INVALID_ARGUMENT` |
| `thePlayerIsToldOfAFailureUnlessTheAiCancelledTheCall` | 錯誤會顯示給玩家看；成功的呼叫，以及 AI 自己取消的呼叫，都不會 |
| `newsWaitsForASuccessAndEndsIt` | 錯誤不附事件；下一次成功最後會附上，再下一次就沒有 |
| `newsWaitsWhenNobodyReadsTheSuccess` | AI 已經取消的呼叫，成功了也不附事件；下一次成功最後會附上 |
| `timeoutsBecomeTimeoutErrors` | 逾時變成 `TIMEOUT`，附上原本的訊息或預設訊息 |
| `otherExceptionsBecomeInternalErrors` | 其他例外變成 `INTERNAL`，並附上類型 |

### ArgsTest

讀取工具參數。

| 測試 | 檢查什麼 |
|---|---|
| `readsWholeNumbers` | 讀得出整數，寫成 `2.0` 也可以 |
| `refusesWhatIsNotAWholeNumber` | 2.5、文字、太大的數字和物件都拒絕 |
| `namesTheMissingArgument` | 缺少參數或參數是 null 時，訊息會寫出是哪一個 |
| `readsText` | 讀得出文字，前後的空白會去掉 |
| `refusesWhatIsNotAText` | 數字、物件和空白文字都拒絕；缺少參數或參數是 null 時會寫出是哪一個 |
| `readsTextsSeparatedByCommas` | 讀得出用逗號分開的文字，前後的空白會去掉，重複的只算一次；沒有給時是空的 |
| `refusesACommaWithNothingBesideIt` | 逗號在開頭或結尾，或兩個逗號之間沒有東西時都拒絕 |
| `readsYesOrNo` | 讀得出 `true` 和 `false`；null 當成 `false` |
| `refusesWhatIsNeitherYesNorNo` | 數字、文字和物件都拒絕 |
| `anOptionalArgumentMayBeLeftOut` | 選填參數沒有給時，得到 null；是非參數得到 `false` |
| `schemaRequiresEveryPropertyThatIsNotOptional` | schema 裡的參數都是必填，標成選填的除外 |

### McpServerTest

HTTP 和 JSON-RPC 的部分，用真的本機連線測試。

| 測試 | 檢查什麼 |
|---|---|
| `rejectsMissingOrWrongToken` | 沒有 token、token 錯誤，或不是用 Bearer 送出時回傳 401 |
| `rejectsForeignOrigins` | 其他網站回 403，`localhost.evil.example` 也一樣；接受 `localhost`、`127.0.0.1` 和 `[::1]` |
| `initializeDescribesTheServer` | `initialize` 會回傳伺服器名稱和版本，並說明工具清單不會變 |
| `unknownOrMissingProtocolFallsBackToTheNewest` | 協定版本不認識或沒寫時，用最新的 |
| `malformedRequestsAreClientErrors` | JSON 壞掉、批次請求、欄位類型錯誤回傳 400；內容超過 1 MiB 回傳 413 |
| `requestsNeedTheCurrentSession` | 沒有 session 回傳 400；重新 `initialize` 會取代舊的 session，舊的之後回傳 404 |
| `theProtocolVersionHeaderMustBeSupported` | `MCP-Protocol-Version` 標頭接受所有支援的版本，其他版本回傳 400 |
| `deleteEndsTheSession` | DELETE 只會結束它指定的 session |
| `getIsNotAllowed` | GET 回傳 405，並附上可用的方法 |
| `notificationsAndClientResponsesAreAccepted` | 不需要回應的訊息回傳 202 |
| `repliesAreJsonRpcWithTheIdOfTheRequest` | `ping` 的空結果和不認識的方法得到的錯誤 -32601，都帶有 JSON-RPC 版本、請求的 id 和 JSON 的 Content-Type |
| `listsAndCallsTools` | 列出工具、帶參數呼叫工具；回傳的是文字，工具失敗時會標成錯誤 |
| `badToolCallsAreJsonRpcErrors` | 呼叫不認識的工具或沒給工具名稱，會回傳 JSON-RPC 錯誤 |
| `aBugInTheServerIsAnswered` | 處理呼叫時遇到程式錯誤，會回傳 500 和錯誤 -32603，不會完全沒有回應 |
| `aLongCallDoesNotBlockOthers` | 一個呼叫還在執行時，另一個呼叫照樣得到結果 |
| `cancellingStopsTheCallWithThatIdOnly` | 取消會送到編號相符、還在執行的呼叫；編號不明的取消會被忽略 |
| `aCallWithTheIdOfARunningOneIsRefused` | id 和執行中的呼叫相同時，回傳錯誤 -32600；原本的呼叫仍可取消，結束後 id 可以再用 |
| `anAiThatConnectsHearsOfTheNotes` | 每次 `initialize` 之後，第一次成功最後有筆記的事件，第二次就沒有 |
| `aNewSessionStopsTheCallsOfTheOldOne` | 新的 `initialize` 會取消還在執行的呼叫 |
| `aNewSessionStopsACallThatIsJustStarting` | 新的 `initialize` 之前剛通過 session 檢查的呼叫，也會取消 |
| `endingTheSessionStopsItsCalls` | DELETE 會取消還在執行的呼叫 |
| `otherComputersCannotConnect` | 用這台電腦在網路上的位址連線會失敗；電腦沒有連上網路時略過 |
| `startsOnTheNextFreePortAndOnlyOnce` | 連接埠被占用時改用後面的；不能啟動兩次 |
| `failsWhenEveryPortIsTaken` | 能試的連接埠都被占用時，啟動會失敗 |
| `tokensAreLongAndRandom` | 不接受太短或沒有的 token；新產生的有 64 個字元，而且每次不同 |
| `closeStopsTheServer` | 關閉後連不上 |

### RuntimeFileTest

告訴 AI 端怎麼連線的 `runtime.json`。

| 測試 | 檢查什麼 |
|---|---|
| `writesPortTokenAndUrlReadableOnlyByTheOwner` | 檔案裡有連接埠、token、網址和程序編號，而且只有擁有者能讀 |
| `deleteOnlyRemovesTheFileItStillOwns` | token 不同或屬於其他程序的檔案不會刪 |
| `deleteIgnoresMissingOrBrokenFiles` | 檔案不存在或讀不懂時不會出錯，壞掉的檔案會留著 |
| `homeComesOnlyFromTheSystemProperty` | 資料夾只由 `wayfarer.home` 決定；沒設定就沒有 |

## Designer（`designer/tests`）

在專案根目錄執行 `python3 -B -m unittest discover -s designer/tests -t designer`。

| 測試 | 檢查什麼 |
|---|---|
| `test_school` | 產生學園全部施工檔，核對段數、放置次數和專案說明 |
| `test_comment_reader` | 能讀註解、帶說明的標題與單段檔案，並拒絕跳號 |
| `test_translation` | 平移全部方塊、門洞與注水位置，比較單段和整批匯出 |
| `test_hole_survives_compression` | 座標壓縮成範圍再展開，門洞仍保留 |
| `test_unsupported` | 拒絕施工段內未連到支撐的方塊 |
| `test_plants_need_soil` | 拒絕種在木板上的花，接受種在苔蘚上的 |
| `test_cactus_stands_alone_on_sand` | 接受沙子上開花的仙人掌，拒絕種在石頭上的、旁邊有方塊的，以及底下懸空的沙子 |
| `test_lamps_stand_on_a_whole_block` | 接受放在木板上的燈籠、蠟燭和壓力板，拒絕放在半磚上的 |
| `test_text_of_signs_travels_in_comments` | 牌子的文字寫在每段前面後能讀回來，方塊不受影響 |
| `test_changed_text_of_a_sign_is_stale` | 施工檔裡牌子的文字和原始碼不同時會被拒絕 |
| `test_signs_fit_and_hang_on_a_wall` | 拒絕後面沒有牆的、放在方塊裡的、沒有文字的、有空行或太寬的行，以及有五行的牌子 |
| `test_signs_are_in_nobodys_way` | 穿過牌子的路算是走得通 |
| `test_what_lies_in_containers_travels_in_comments` | 容器裡的東西寫在每段前面後能讀回來，包括名字和關閉的格子，沒寫完整的會被拒絕 |
| `test_changed_contents_of_a_container_are_stale` | 施工檔裡容器的內容和原始碼不同時會被拒絕 |
| `test_contents_fit_into_the_container` | 拒絕沒有容器的、沒有寫任何格子的、容器沒有的格子、重複的格子、0 個或 65 個一疊的，以及合成器以外的關閉格子 |
| `test_redstone_needs_a_floor_or_a_wall` | 拒絕放在半磚上的紅石粉、火把、中繼器和比較器，以及後面沒有牆的火把和按鈕 |
| `test_bed_head` | 跨段保留床的另一半 |
| `test_opening` | 其他方塊不會占用預留門洞 |
| `test_bad_directions_and_ranges` | 拒絕漏填方向、空氣、顛倒範圍與重複格位 |
| `test_multiple_projects` | 找到兩個主題，各自產生施工資料和圖面，互不覆蓋 |
| `test_generation_failure_keeps_prior_files` | 生成失敗仍保留原先的檔案 |
| `test_city_delivery` | 重新產生折城，核對三軸範圍、施工檔說明、每段跨度並解析六張 SVG 圖面 |
| `test_needle_gap_and_streets` | 沿連續街面走過折彎，核對雙塔針間距、小屋床數、夾層和頂端標記 |
| `test_checkpoint_sequence` | 核對三站實測配置、紅石燈作為拉桿的唯一支撐、雙壓力板與最後安裝的預留門 |
| `test_dry_watercourse` | 檢查手動注水排、河床、落水淨空、兩岸與末端擋水牆，並將水域視為障礙再檢查通路 |
| `test_unseated_plate` | 石製壓力板只有側面接觸、腳下沒有地板時拒絕 |
| `test_rooms_are_not_copies` | 本館、教室大樓、社團大樓、科學館、藝術館和宿舍裡每種房間只出現一次，同一層同一側不會有兩間普通教室 |
| `test_homerooms_differ_in_their_furniture` | 12 間普通教室任兩間相比，至少一半的方塊不同 |
| `test_bedrooms_differ_in_their_furniture` | 宿舍的寢室任兩間相比，至少一半的方塊不同 |
| `test_rooms_of_clubs_science_and_arts_differ_in_their_furniture` | 社團大樓、科學館和藝術館的房間任兩間相比，至少一半的方塊不同 |
| `test_rooms_of_the_main_building_differ_in_their_furniture` | 本館的房間任兩間相比，至少一半的方塊不同 |
| `test_empty_sides_lie_above_a_hall` | 教學大樓某層空的一側，樓下一定是獨占同一側的一間房間 |
| `test_sides_of_the_main_building_are_full` | 本館每層每側的房間剛好填滿四個開間，空的一側樓下一定是填滿四個開間的大廳 |
| `test_beds_are_free_above` | 每間寢室都有床，而且床的兩半上方都是空的 |
| `test_floors_of_the_library_differ` | 圖書館任兩層樓相比，至少一半的方塊不同 |
| `test_models_in_the_exhibition_differ` | 展示館任兩座模型相比，至少一半的方塊不同 |
| `test_every_room_has_a_sign_on_its_floor` | 本館、教室大樓、社團大樓、科學館、藝術館和宿舍的每間房間，在它的樓層都有寫著名稱的牌子，挑高大廳的看台也有 |
| `test_marked_places_have_a_sign_with_their_name` | 圖書館、展示館和溫室裡每個標出的地方，在它的樓層都有寫著名稱的牌子 |
| `test_buildings_have_their_name_on_both_sides` | 每棟建築南北兩側都有名稱，棒球場在南側，庭園、步道和連通橋沒有牌子 |
| `test_settings` | 存檔帶有名稱、版本、玩家起點，以及 128 層的平坦地面 |
| `test_ground_continues_below_the_design` | 存檔裡設計的地板下方是草、泥土、石頭和基岩，上方是空氣 |
| `test_states_of_furniture` | 床有床頭，樹葉沒有樹幹也不會枯掉，箱子連同位置都有列出 |
| `test_sign_has_its_text_in_the_middle` | 存檔裡的牌子上了蠟，兩行字在兩個空行中間 |
| `test_containers_hold_what_the_design_says` | 存檔裡的漏斗裝著有名字的東西並先等一秒，合成器有關閉的格子 |
| `test_redstone_wakes_with_the_chunk` | 存檔裡的火把是熄的，遊戲載入時火把和比較器會各動一次 |
| `test_project_chooses_survival` | 主題可以是創造模式加和平，或生存模式加普通難度 |
| `test_game_completes_shapes_and_water` | 存檔請遊戲補完柵欄、樓梯、紅石粉和水，其他的不用 |
| `test_double_doors_open_from_the_middle` | 並排的兩扇門在四個方向都把鉸鏈放在外側，上下半都一樣 |
| `test_numbers_do_not_cross_words` | 把 5 位元的方塊編號打包，沒有編號跨越 64 位元的字組 |
| `test_player_starts_outside_the_entrance` | 不論入口在哪一側，玩家都從入口外面開始並面向入口 |
| `test_version_comes_from_the_checkout` | 從 gradle.properties 指定的遊戲讀出版本，沒有時說明該執行什麼 |
