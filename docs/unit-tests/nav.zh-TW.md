# 走路（`core/nav`）

## CellTest

哪些方塊能站、能穿過、要避開。

| 測試 | 檢查什麼 |
|---|---|
| `fullBlocksAreSolidAndEmptyOnesOpen` | 石頭是實心；空氣和矮草可以穿過 |
| `partialBlocksWithAFlatTopAreFloors` | 半磚是半格高的地面 |
| `farmlandIsAFloorOfItsOwn` | 耕地跟其他地面分得開 |
| `liquidsAndBlocksWithoutAFlatTopAreAvoided` | 儲物箱和含水的半磚要避開；水（裡面長著植物也一樣）和氣泡柱都跟它們分得開 |
| `waterInABlockWithAFullTopStaysBelowTheFeet` | 含水的紅樹林根等同完整方塊；打開的界伏盒比一格高，還是要避開 |
| `whatNobodyGetsThroughOrOntoAnyLowerClosesAsFull` | 完整方塊、上半部關著的地板門和漏斗，擋路的程度跟整塊方塊一樣；半磚、階梯、水、門和空氣不是 |
| `aFloorIsNoDeeperThanAStep` | 完整方塊、半磚、階梯和耕地都是不用跳就走得上旁邊的地板；更薄的、空氣和會傷人的都不是 |
| `aClosedTrapdoorIsAFloorWithAHinge` | 關著的地板門是地板，但跟完整方塊、階梯等其他地板分得開 |
| `aWaterfallIsWaterToo` | 在瀑布裡也是游泳，而且不能走過去 |
| `blocksHigherThanOneAreAvoided` | 打開的界伏盒高過自己那一格，要避開 |
| `hazardsAreAvoidedWhateverTheirShape` | 終界折躍門（沒有碰撞）和脆冰（完整方塊）都要避開 |
| `whatAPlayerWalksOutOfIsToldApartFromWhatIsAlwaysAvoided` | 地獄傳送門和蜘蛛網跟其他要避開的方塊分得開 |
| `aNetherPortalIsRoomOnTheWayIntoOne` | 玩家要走進地獄傳送門時，傳送門的方塊可以穿過 |
| `anEndPortalIsAFloorBetweenItsFramesOnTheWayIntoOne` | 玩家要走進終界傳送門時，傳送門是地面，周圍的框架是實心 |
| `everythingElseIsTheSameOnTheWayIntoAPortal` | 另一種傳送門和熔岩維持原本的意思 |
| `whoeverIsInLavaSwimsInIt` | 對在熔岩裡的玩家來說，熔岩和水一樣可以游，其他方塊不變 |
| `whatHurtsIsHarmfulWhateverItsShape` | 熔岩、火和岩漿塊會傷人，跟只是要避開的方塊分得出來 |
| `whoPutsOutFiresIsToldOfThemAndStillAvoidsThem` | 會打火的人分得出火和靈魂火，營火不算；打熄之前一樣會傷人，在路線上則算是容得下身體 |
| `aMagmaBlockIsAHotFloorForWhoSneaks` | 對潛行的人來說，岩漿塊是可以站、但會燙人的整格方塊，挖地道時不算要留著的地板；其他方塊不變 |
| `whatIsClimbedIsRoomAndScaffoldingAFloorAsWell` | 梯子、藤蔓和鷹架都容得下身體，鷹架頂端還能站；底下懸空的鷹架只能站 |

## GridTest

腳在哪一格，以及那裡要有多少空間。

| 測試 | 檢查什麼 |
|---|---|
| `theFeetAreAboveAFullBlockButInsideAPartialOne` | 站在完整方塊上時，腳在它上面那一格；站在半磚上時，腳在半磚那一格 |
| `aPartialBlockNeedsRoomForTheWholeBodyAboveItsTop` | 同樣高的天花板下，半磚上站不下，比較矮的方塊上站得下 |
| `whoLeansOutOverAnEdgeNeedsRoomThereAndNothingToStandOn` | 旁邊有身體的空間、又沒有東西可站的地方，才是能探出去的邊 |
| `otherBlocksChangeNothingElse` | 換掉一些方塊的世界，其他的都不變：還有什麼會傷人、龍之吐息、路可以在哪裡結束、多花的時間、爬牆、玩家能掉多深，以及血夠不夠。只有必須走得回來的人，才不會掉得更深 |
| `aPlayerInAPortalCanStandInAllOfItButNotInAnother` | 已經在地獄傳送門裡的玩家，整個傳送門都能站，所以走得出來；別的傳送門還是要避開，人在門外時這一個也要避開 |
| `theWayOutOfAPortalCanLeadThroughItsOtherHalf` | 四周都是牆、只有另一半的前面空著時，會從另一半走出去 |
| `aPlayerInAFireStandsThereButOthersDoNot` | 已經在火裡的玩家也一樣；旁邊的火還是要避開 |
| `soDoesWhoPutsOutTheFiresInTheWay` | 會在路上打火的人也一樣 |
| `onARouteWithoutTheFiresInTheWayThereIsRoomWhereTheyAre` | 在會打熄火的路線上，起火的格子容得下身體，其他會傷人的格子則不行 |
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
| `pushedAgainstAFenceTheWalkStartsBesideIt` | 身體中心在柵欄那一格裡時，從旁邊最近、身體有碰到又能站的那一格開始走；沒有這樣的格子時，從腳所在的地方開始 |
| `inACornerOfTheFenceTheWalkStartsInTheBlockAcross` | 在柵欄轉角的內側時，從斜對面那一格開始 |
| `besideAFenceTheWalkCanStartOnALowerFloor` | 也可以是稍微低一點的土徑 |
| `besideAFloorTheWalkStartsWhereThePlayerSwimsOrHangs` | 旁邊有可以站的方塊時，在水裡或梯子上的玩家還是從原地開始走 |
| `inWaterTheWalkStartsWhereThePlayerSwims` | 在水底或剛跳出水面時從水裡開始，踩在岸邊時從岸上開始 |
| `aBlockHoldsUpAPlayerAboveItOrInsideAPartialOne` | 被完整方塊或階梯撐著的玩家，算是在它上面那一格；被半磚撐著的，算是在半磚那一格 |
| `aGoalIsHalfABlockOffToo` | 目標是半磚上面那一格時，指的就是半磚；沒有填高度的目標維持不變 |
| `onTheWayIntoWaterItsSurfaceIsRoomAndTheRestHoldsThePlayerUp` | 要走進水裡的玩家，水面那一格有空間，下面的水當成地面 |
| `whoeverWantsToGetBackGoesNoFurtherDownThanUp` | 還要走回來的玩家，可以往下走一格，不能往下兩格 |
| `whoeverWantsToGetBackLeavesTheWaterWhereTheyCan` | 從水裡上岸則不受限 |
| `onALadderTheWalkStartsWhereThePlayerHangs` | 掛在梯子上的玩家從那裡出發，被旁邊方塊撐著的從那個方塊出發；在梯子底部站著，或頭上沒空間時，不算掛著 |
| `onTheUpperEdgeOfALadderTheWalkStartsOnItsHighestRung` | 只靠梯子頂端的邊緣撐著的玩家，從梯子最上面一格出發；撐著的東西不能爬時，就從原地出發 |
| `aPlaceBurnsWhereItsFloorIsHot` | 地板會燙人的位置才算會燙；旁邊、上面，或上面墊了半磚的都不算 |

## GapTest

門板或梯子佔掉之後，那一格還剩下哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `withoutADoorAllOfABlockIsFree` | 沒有門時，整格都是空的 |
| `theLeafOfADoorTakesThreeSixteenthsOfItsSide` | 門板佔掉它那一側的 3/16 格 |
| `onlyTheSideOfTheLeafIsNotOpen` | 除了有門板的那一側，其他側都過得去 |
| `theLeavesOfTwoDoorsTakeBothTheirParts` | 有兩片門板時兩片都算，中間是剩下那一段的中間 |
| `aPlaceHasTheGapAtAnyHeightOfTheBody` | 只有上半身在門旁邊時，門也算數 |
| `aLadderTakesAsMuchAsADoorAndVinesTakeNothing` | 梯子佔掉它那一側的 3/16 格，藤蔓和鷹架不佔 |

## MovesTest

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
| `aMoveTellsWhetherItLeadsIntoADoorway` | 走進門口的那一步分得出來；門在靈魂沙上、腳比門低時也一樣 |
| `whoIsNotHurtByFallsDropsAsDeepAsTheyLike` | 摔不傷的玩家可以往下掉 40 格，但半路上有火就不行 |
| `stairsAreTwoHalfStepsFromTheirLowSideOnly` | 從低的那側上下都是半格，從背面是一整格 |
| `walkingUpAStepCostsNoMoreThanFlatGround` | 往上半格的成本跟平走一樣 |
| `deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep` | 掉 1、2、3 格的成本越來越高，跳上去也比平走高 |
| `timesAddUpExactly` | 各個動作的時間不管照什麼順序加，總和都完全相同，沒有捨入誤差 |
| `acrossAHotFloorItTakesAsLongAsSneaking` | 在會燙人的地板上走一步，時間照 0.3 倍的速度算；只有一頭會燙時，只有一半的路這樣算 |
| `aStepDownFromAHotFloorCountsTheTimeToHeal` | 從會燙人的地板往下超過 0.6 格，多算 80 tick；只下半格、往上，或往下踩到它上面都不會 |
| `whoHasNoHealthToSpareDoesNotStepDownFromAHotFloor` | 血很少時不會這樣往下走；從其他地板往下，或走平的，都可以 |
| `blocksUnderTheFeetHelpUpAWall` | 有一塊方塊可以墊時爬得上 2 格高的牆，有兩塊時爬得上 3 格高的；4 格高的爬不上去 |
| `whereAJumpIsEnoughItTakesNoBlock` | 只有 1 格高時還是用跳的，時間照舊 |
| `howManyBlocksItTakesDependsOnTheHeightOfTheFeet` | 牆頂是半磚時，跳不到才多墊一塊；每塊都算時間 |
| `upAWallThereHasToBeRoomAboveBothPlaces` | 牆腳或牆頂上方被擋住時不能爬，也不會爬進門口 |
| `underARoofItGoesBothWays` | 旁邊有屋頂時，可以走到下面，也可以爬到上面 |
| `whereNoBlockCanBePlacedAWallIsOne` | 不能放方塊的地方不能爬 |

## FallTest

腳下的方塊不見時，直直往下掉安不安全。

| 測試 | 檢查什麼 |
|---|---|
| `lessThanFourBlocksDownIsSafe` | 掉 3.75 格安全，4 格不行 |
| `whoCanFallFartherIsHurtFromFartherUp` | 掉 5 格也不會受傷的玩家，從 6 格起才會受傷，4 格不會 |
| `costsAHealthForEachBlockBeyondWhatIsSafe` | 超過前 3 格後，每掉一整格扣一滴血 |
| `aFallOntoStairsIsAsDeepAsToTheirLowerHalf` | 掉到階梯上時算到較低的那半邊，那裡有 4 格深就拒絕 |
| `withoutAnyFloorItIsTooDeep` | 這個距離內沒有地面，也是同樣的原因 |
| `whatIsNotToBeWalkedOnIsNotToBeFallenOnto` | 水、頂面不平的方塊、門、有害或還沒載入的方塊都拒絕，原因會寫出是什麼 |
| `aFallDestroysCropsButAStepDoesNot` | 不掉到耕地上，但落下不超過半格就可以 |
| `theHighestFloorUnderTheBodyStopsIt` | 身體在兩格上方時，停在比較高的地面，也只看那一格 |
| `somethingBadBesideTheFloorIsMetButNotWhatIsBelowIt` | 和地面同高的危險方塊會拒絕，更深的不管 |

## BodyTest

由原版物理算出的數字。

| 測試 | 檢查什麼 |
|---|---|
| `aJumpRisesJustOverOneBlock` | 跳躍最高 1.2522 格，所以能上 1 格 |
| `aJumpBoostRaisesTheJump` | 有跳躍提升 I 時跳 1.836 格高，II 是 2.517 格 |
| `movesTakeTheTimeVanillaPhysicsGives` | 走一格（4.633）、上一格（9）和掉 0 到 3 格（0、5、7、9）各要幾個 tick |
| `isLevelWhereAFallTakesOneTickAtMost` | 土徑和草地算一樣平，靈魂砂不算 |
| `keysPushLessOnIceAndLeastInTheAir` | 在一般地面、冰上和空中，按鍵每個 tick 加多少速度、保留多少速度 |

## MotionTest

身體在哪裡，以及不按任何鍵時，玩家會停在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `slidesOnUntilTheSpeedIsGone` | 直向和斜向各會滑幾格 |
| `comesToRestAsFarAsItSlides` | 會停在離某個位置多遠的地方 |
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

## KeysTest

按住走路鍵時往哪裡走。

| 測試 | 檢查什麼 |
|---|---|
| `leadWhereThePlayerLooksOrToASideOfIt` | 每個鍵各往視線的前、後、左、右 |
| `twoTogetherLeadInBetweenAndNoFarther` | 同時按兩個鍵往中間走，不會比較快 |
| `noneLeadsNowhere` | 沒按鍵就不動 |
| `tellWhichOnesToPress` | 每個方向要按哪些鍵 |

## GroundTest

不照格子走時，玩家周圍是什麼。

| 測試 | 檢查什麼 |
|---|---|
| `isFreeWhereTheyWalkOrFall` | 平地和不會受傷的落差可以走 |
| `isAClimbWhenTheyHaveToJump` | 高一格的要跳上去 |
| `isAWallWhenItIsTooHighOrThereIsNoRoom` | 高兩格，或沒有身體的空間，就是牆 |
| `isDangerWhenItHurtsOrIsTooDeep` | 熔岩和太深的落差是危險 |
| `isADropWhereTheFallHurtsAndTheFloorDoesNot` | 摔傷照深度算時，會受傷的落差和危險分開：下面是熔岩或水，或深到 20 滴血都不夠摔的，才算危險 |
| `theEdgeHoldsThemUpUntilAllOfTheBodyIsOverTheDrop` | 往下跳時，整個身體都離開邊緣才會掉下去 |
| `theEdgeHoldsThemUpAboveAStepDownToo` | 只往下 1 到 3 格時也一樣 |
| `isDangerWhereThereIsNoWayBackUp` | 還要回來的人，跳不回來的落差算危險 |
| `isDangerWhereSomethingElseHurts` | 會傷人的不是方塊時，那裡也是危險；已經在裡面的玩家除外，這樣才走得出來 |
| `isDangerWhereDragonsBreathIsUnlessTheyAreInItAlready` | 有龍之吐息的地方是危險；已經在裡面的玩家除外 |
| `isAvoidedWhenItDoesNotHurt` | 水之類的雖然不會受傷，也不走進去 |
| `findsThePlaceBelowOneInTheAir` | 在空中時看下方落腳的地方 |
| `followsTheFeetFromBlockToBlock` | 走到下一格後腳在哪裡；那裡是牆或太深時就沒有 |
| `whoIsThrownFallsOverAnEdgeUnlessAWallStopsThem` | 被打飛的人會不會掉出邊緣；有牆擋住就不會 |
| `whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether` | 邊緣就在旁邊時，被打飛就算整個人都掉下去 |
| `whoIsThrownFallsWithAsMuchOfTheBodyAsIsOverIt` | 旁邊有落差時，身體有多少在那上面就算多少 |
| `whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid` | 被打飛時掉進水裡沒關係，熔岩和沒載入的地方才算 |
| `aFallCostsAsMuchAsItIsDeep` | 超過 3 格後每多一格扣一滴血；掉進水裡或梯子上不扣，掉進熔岩算全部 |
| `whomNoFallHurtsCanBeThrownAnywhere` | 創造模式不會摔傷 |
| `whoIsThrownOntoAStepFliesOnFromThere` | 飛過一格高的台階再掉下去時，從被打飛的高度算起 |
| `theBodyTouchesWhatIsWithinHalfItsWidth` | 身體碰得到 0.3 格內的東西 |
| `theBodyRunsIntoWhatIsHigherThanItsFeet` | 腳不夠高時會撞到方塊 |
| `theBodyLandsOnTheHighestFloorBelowIt` | 會落在下方最高的地面上 |
| `dangerIsThePartOfTheBodyOverIt` | 危險程度是身體有多少在上面 |
| `aWayIsClearWithoutAWallOrDangerBesideIt` | 整個身體都不會碰到牆或危險，直線才走得通 |
| `aWayIsClearOverStepsButNotToAnotherFloor` | 經過階梯走得通，但到不了上下另一層 |
| `aWayIsLevelWithoutAStepUpOrDown` | 不必上下、身體不會碰到牆或危險，才算平的；土徑不算要上下，靈魂砂算；會燙人的地板也可以是平的 |
| `aWayIsNotLevelOverWhatIsHardlyHigherAndHardlyLower` | 只有地毯時算平的，但同一條直線上又有土徑就不算 |
| `aWayIsNotLevelThroughTheCornerOfABlock` | 只有身體一角會碰到方塊，也不算平的 |
| `whatTheBodyIsOverNowBelongsToTheWay` | 出發時身體下方的東西也算，已經在終點時也一樣 |
| `aWayIsOpenWithoutDangerBesideIt` | 平的、旁邊也沒有危險、底下也沒有會燙人的地板，才算空曠 |
| `aWayIsOpenOnlyWithTheRoomThatItNeeds` | 兩側要有指定的空間才算空曠；後面和終點之後不需要 |
| `aWayAtAnAngleHasRoomOnBothSides` | 45 度的直線也一樣 |
| `theLeafOfADoorIsAWallAndTheRestOfItsColumnIsFree` | 身體碰到門板就像碰到牆，門板旁邊則什麼都碰不到 |
| `theLeafIsAWallOnWhicheverSideItIs` | 玩家站在門口、門板在任何一側時也一樣 |
| `aStraightWayLeadsThroughNoDoorway` | 穿過門口或從門口出來的直線都不算走得通、平的或空曠；從旁邊經過的算 |
| `aDoorwayKeepsNobodyOutOfWhatIsUnderIt` | 門下面的岩漿塊也算路邊的危險 |

## StrideTest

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
| `fallsOffAStep` | 會從階梯落下，之後的高度也跟著變低 |
| `letsGoOfTheKeysBeforeADrop` | 快要滑下落差之前就放開按鍵 |
| `goesDownADropOnlyWhenItMeansTo` | 會受傷的落差，除非是故意要下去，否則會在前面停住 |
| `tellsWhatAFallCostsThatItCannotAvoid` | 不管怎麼按都會滑下去時，會說什麼時候落地、損失多少血 |
| `doesNotGoDownIntoWhatHurts` | 下面是熔岩或看不到底時，不會故意下去 |
| `tellsOfTheDangerItCannotAvoid` | 不管怎麼按都會滑進危險時會說明 |
| `doesNotMindDangerThatIsThereAlready` | 已經在危險裡的可以走出來 |
| `staysOverADeepDrop` | 在深落差上空時一直是危險 |
| `tellsHowFarAwaySomethingIs` | 到某一點的距離 |

## HotFloorTest

什麼時候要因為地板會燙人而潛行。

| 測試 | 檢查什麼 |
|---|---|
| `burnsUnderAnyPartOfTheBody` | 身體邊緣一到這種地板上方就算，剛好在旁邊不算 |
| `burnsWhereTheBodyIsInTheNextTick` | 下一個 tick 會到的位置也算 |
| `burnsWhereTheyGetOntoItWithoutAJump` | 比腳高或低半格都算；站在它上方一格的邊上，或它是面前的牆時，不算 |
| `burnsInTheAirOnceTheyLandWithinTwoTicks` | 在空中時，兩個 tick 內會落到上面才算，往上跳時不算 |

## GuideTest

沿著路線走時下一步往哪裡，不必走在格子正中央。

| 測試 | 檢查什麼 |
|---|---|
| `leadsAsFarAheadAsItIsClear` | 直接往後 6 格中走得通的最遠一格 |
| `doesNotCutACornerThatIsInTheWay` | 不會切過擋路的轉角 |
| `leadsThroughADoorwayStepByStep` | 先到門口前一格，再進門口、出門口，然後直直往前 |
| `leadsToTheNextPlaceInAnyCase` | 至少走到下一格 |
| `doesNotLookAheadFromHighAboveTheGround` | 離地面太高時只看下一格 |
| `aWayOfOnePlaceLeadsThere` | 只有一格的路線就走到那裡 |
| `leadsBackOntoTheWayFromWhereTheNextPlaceIsTooFarDown` | 被推到路線旁邊、只到得了最近那一格時，先走回那一格 |
| `looksSoManyStepsAheadOfWhereThePlayerIs` | 往後看幾步，就在那幾步裡選直線走得到的最遠一步；都不行就選下一步 |

## EdgeTest

玩家怎麼探出方塊邊緣，再退回來。

| 測試 | 檢查什麼 |
|---|---|
| `walksOutUntilItComesToRestPastTheEdge` | 往外走，滑得到眼睛超出邊緣的地方就放開按鍵 |
| `brakesBeforeItSlidesOffTheEdge` | 會滑到方塊撐不住的地方時，先煞車 |
| `walksBackUntilTheWholeBodyIsOnTheBlock` | 往回走，直到整個身體都在方塊上，或滑得到那裡 |
| `isBackOnlyWhenTheWholeBodyIsOnTheBlock` | 整個身體真的都在方塊上，才算退回來了 |
| `comesToRestAboutAsFarOutAsItSays` | 不管從哪裡出發，停下的位置和預估探出去的位置最多差 0.035 格 |

## CloserTest

玩家怎麼在站的那一格裡，盡量靠近一樣東西。

| 測試 | 檢查什麼 |
|---|---|
| `theClosestIsWhereTheWholeBodyIsStillInThePlace` | 最靠近的點，是身體還完全在那一格裡的地方，或東西的正前方 |
| `looksTowardTheClosestPointAndNotTowardTheThingItself` | 看向那個點，方向可能和東西本身不同 |
| `letsGoOnceItSlidesThere` | 滑得到那裡時就放開按鍵 |
| `isThereOnlyAtRest` | 夠近而且不再滑動，才算到了 |
| `comesToRestAsCloseAsItSaysAndInsideThePlace` | 不管從那一格的哪裡出發，都會停在找路時預估的距離內，而且不會離開那一格 |

## DangerTest

旁邊有多危險：站在熔岩海上的一塊方塊上，以及旁邊只有一直排方塊的時候。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsBelowTheGuardsIsNoDanger` | 地板四邊都有方塊時沒有危險，斜角也沒有；沒有方塊時算 10 倍 |
| `aSideWithoutAGuardIsAsBadAsBefore` | 四邊少了任何一塊，就算 10 倍 |
| `guardsAreTooLowForWhatIsBesideTheBody` | 跟腳或頭同高的熔岩照樣算 10 倍，比頭高的不算 |
| `guardsAreTooLowForWhatHurtsThatIsNoBlock` | 腳邊會傷人的東西不是方塊時也一樣，例如龍的頭 |
| `lavaIsAsBadHoweverDeepItIs` | 旁邊的熔岩從腳下第 1 格到第 21 格，都算 10 倍 |
| `aFireOnlyCountsLessForWhoPutsItOutWhenItIsInTheWay` | 對會打火的人，路旁邊或下方的火和只會受傷的落差一樣算；對其他人和熔岩一樣算；在地板底下的不算 |
| `aFallCountsByWhatItCosts` | 摔 3 格不算危險，4 格和 22 格算 2 倍，23 格和虛空算 10 倍 |
| `whoeverMayFlyIsHurtByNoFall` | 摔不傷的玩家，23 格不算危險，但虛空算 |
| `waterEndsAFallWithoutHarm` | 往下掉很深但下面是水時，不算危險 |
| `whatIsNotToBeWalkedOnIsAFloorToFallOnto` | 摔到柵欄之類的東西上，也照深度算 |
| `whoeverStandsBesideADeepDropIsNotBesideHarm` | 站在虛空上的一塊方塊時，走一步算 10 倍，但可以停在那裡 |
| `harmIsWhatOneGetsIntoWithoutADeepFall` | 要不要停下來，只看腳下 4 格以內的熔岩；上面有地板或水擋著就不算 |
| `whatHurtsAndIsNoBlockIsHarmToo` | 會傷人的東西不是方塊時（例如龍的頭），也不停在裡面或旁邊 |
| `dragonsBreathBesideTheWayIsAsBadAsLava` | 在龍之吐息旁邊走一步算 10 步，也不停在那裡 |
| `whereASlipKillsIsDeadlyAndToldApartFromWhatHurts` | 虛空旁邊和熔岩旁邊都算會死的地方，說明文字不同；只會摔傷的落差旁邊不算 |

## PathFinderTest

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
| `keepsAwayFromWhereSomethingElseHurts` | 會傷人的不是方塊時（例如龍頭），路線也會繞開它旁邊 |
| `goesAroundDragonsBreathAndKeepsABlockAway` | 路線會繞開龍之吐息，並離它一格遠 |
| `hasNoWayThroughDragonsBreathAlsoWithoutAnotherOne` | 沒有別的路時也不會穿過龍之吐息，而且分得出是不是只有它擋著 |
| `whoeverIsInDragonsBreathGetsOutAndNotIntoTheNextOne` | 已經在龍之吐息裡的玩家走得出來，但不會走進下一片 |
| `swimsToAShoreWithoutDragonsBreath` | 在水裡的玩家會游到沒有龍之吐息的岸，就算另一岸比較近 |
| `walksThroughWhereSomethingElseHurtsWithoutAnotherWay` | 寧可多走 30 格也不穿過那裡；沒有別的路時才穿過去 |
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
| `theStepsToAGoalCountTheHeightOnlyWhenItIsNamed` | 還剩幾步：往旁邊要走的步數；有填高度、而且高度差更大時，算高度差 |
| `whoeverIsInWaterSwimsToTheShoreFromWhichTheyGetToTheGoal` | 從河裡出發，目標在比較遠的那一岸時，路線會往那一岸 |
| `whoeverIsInAWaterfallGetsUpOrDownItToTheGoal` | 從瀑布中間出發，目標在底下就往下，在上面就往上 |
| `whoeverStandsDoesNotGoIntoWater` | 從岸上沒有路可以過河 |
| `waterIsNoGoalAndNotTheNearestPlace` | 目標在水裡時，原因是那裡不能站；不填高度時，岸邊是最近的位置 |
| `ashoreIsTheNearestPlaceToStand` | 最近的能站的地方，不管在哪一側 |
| `ashoreIsThePlaceFromWhichTheyGoOnBestWhenThatIsKnown` | 知道從每個位置還剩多少路時，如果較遠的岸省下的時間比多游的時間多，就選較遠的岸 |
| `ashoreIsTheNearestPlaceWhereTheSeaGoesOnTowardTheTarget` | 海太大搜尋不完，目標又在海的另一邊時，選玩家背後的岸 |
| `saysWhenThereIsNoShore` | 整片海都沒有地面，或在搜尋上限內找不到時，有自己的原因 |
| `whoLooksForAnyPlaceSetsOutFromTheWaterOnlyWhenThatIsAllowed` | 在河裡時，只有可以游泳出發的搜尋才有路；在空中時都沒有 |
| `whoeverSwimsTakesTheShortestWayPastWhatHurts` | 游上岸時，不會為了避開旁邊會傷人的東西而繞路 |
| `awayIsTheNearestPlaceWithNothingBesideItThatHurts` | 從熔岩旁邊走一步就到安全的位置；已經在那裡就不用走。站在會傷人、但不是方塊的東西裡時，要走兩步 |
| `awayIsNoLongWalk` | 在熔岩上很長的堤道上，附近沒有這樣的位置 |
| `toWaterIsTheNearestPlaceInIt` | 從岸邊走進河裡；附近沒有水就沒有路 |
| `aSearchForMoreThanOnePlaceSetsOutOnlyFromAPlaceToStand` | 戰鬥用的搜尋不會從水裡開始 |
| `searchesForAnyPlaceThatWillDo` | 可以找到任何一個符合條件的地方 |
| `triesNoMorePlacesThanAllowed` | 試過指定的格數就放棄 |
| `searchesOnlyFromAPlaceToStand` | 只從站得住的地方開始找 |
| `aSearchInPartsFindsTheSame` | 分成好幾段找，結果和一次找完一樣 |
| `goesAroundWhatTakesLongerThanTheDetour` | 會耽擱的地方，比繞路快就穿過去；根本過不去時一定繞開 |
| `whereOneCannotGoOnFromADoorwayItComesInFromAnotherSide` | 從最近的那一側進門口之後走不下去，或走得很慢時，路線改從另一側進去 |
| `itTurnsRoundBehindADoorwayWhenThatIsTheOnlyWay` | 只有先走出門口再走回來才能繼續時，路線就這樣走；沒有地方可以轉身時就沒有路 |
| `endsOnlyWhereARouteCanEnd` | 只能經過、不能停的地方不能當目標，也不會當成最近的位置 |
| `twoWaysMakeOneUnlessThereIsNone` | 兩段路可以接成一段；其中一段沒有路時，會說出原因 |
| `aRouteTellsHowLongItTakes` | 一段路要花多少刻、兩段接起來要多少刻，沒有路時是 0 |

## WalkerTest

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
| `sneaksWhereTheFloorBurns` | 身體邊緣一到會燙人的地板上方就開始潛行，直到整個離開；同時繼續走 |
| `sneaksOnAHotFloorAlsoWhileItStops` | 走路要結束、在那裡煞車時，也會潛行 |
| `letsGoOfSneakAtTheEdgeOfAHotFloor` | 要往下走時，到了邊緣就放開潛行；只下半格時不放 |
| `endsAsSoonAsDragonsBreathComesAnywhereOntoTheWay` | 還沒走的任何一格出現龍之吐息時就結束，不只看下一格 |
| `walksOnOutOfDragonsBreathThatComesToWhereItIs` | 玩家在龍之吐息裡時，會繼續走出去 |

## WalkerStraightTest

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

## WalkerSprintTest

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
| `theWayTellsToWhichStepItSprints` | 要顯示的路線會說衝刺到哪一步，也就是正在前往的那一步的前一步；出發前和改用走的之後都沒有 |
| `theWayTellsOfNoSprintAfterAWalkThatFailed` | 因為龍息而停下來時，路線上沒有衝刺 |
| `touchesNothingAtASprint` | 照原版的方式移動，走過隨機擺了牆、火和深洞的地面，石頭和藍冰都有：都走得到，身體從來沒有碰到這些東西 |

## WalkerDoorwayTest

玩家怎麼穿過門口。

| 測試 | 檢查什麼 |
|---|---|
| `goesPastTheLeafInTheMiddleOfWhatIsFree` | 進出門口時，都面向門板以外那一段的中間 |
| `linesUpBeforeItGoesIn` | 身體會碰到門板時，先往旁邊移 |
| `brakesASlideTowardTheLeaf` | 會滑到門板上時才煞車，滑不到的不管 |
| `runsIntoNeitherLeafNorFrame` | 照原版的方式移動，從一側的 21 個位置走到另一側的 3 個位置，四個方向、兩種門板都測：都走得到，途中什麼都沒撞到 |
| `setsOutInADoorway` | 從門口裡面出發時也一樣 |
| `endsWhenTheDoorIsClosedInItsWay` | 門板轉過來擋住去路時，走路結束，原因是方塊變了 |

## StepDownTest

站在不能當地板的東西上（例如柵欄），或只踩著它的邊緣時，先走到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `goesToTheNearestPlaceBesideThem` | 走到旁邊最近的一格 |
| `comesDownRightThereFromTheEdgeOfSomething` | 只有儲物箱、完整方塊或柵欄的邊緣把玩家撐在地板上方時，直接下到那塊地板 |
| `doesNotComeDownIntoWhatHoldsThemUp` | 不會往不是方塊的東西裡面下，例如撐著玩家的界伏蚌：改去旁邊的位置 |
| `ratherGoesWhereItIsHigher` | 有比較高的就選高的，最多比腳高一個階梯 |
| `keepsAwayFromDanger` | 優先選旁邊沒有危險的，本身會傷人的絕不選 |
| `doesNotGoWhereThereIsNoRoomOrItIsTooDeep` | 不往牆裡走，也不往下超過 3 格 |
| `isDownWhenTheyStandThere` | 在那裡站穩了才算下來 |
| `looksThere` | 要面向哪裡走 |

## BubblesTest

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

## RegionTest

玩家走得到哪些地方。

| 測試 | 檢查什麼 |
|---|---|
| `itHasEveryPlaceThatOneCanWalkTo` | 地板上的每一格都算，牆裡面和牆頂不算 |
| `theNearestComeFirst` | 依走過去要多久排序，玩家所在的那一格排第一 |
| `itEndsAfterSoMany` | 還有沒看到的地方時會說 |
| `aDoorwayIsOnePlace` | 搜尋會從每一側走進門口，但門口還是只算一個地方，記的是最短的那條路 |
| `nobodyGetsAnywhereFromWhereNobodyCanStand` | 從半空中出發時一格都沒有 |

## LastSeenTest

只載入四周時，玩家還記得世界的哪些部分。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsOutOfSightIsAsItWasSeenLast` | 看得見的照現在的樣子，看不見的照最後一次看到的樣子 |
| `whatNobodyHasSeenIsNotKnown` | 從來沒看過的還是不知道 |

## WaysTest

從某一格走得到哪裡，又從哪裡走得回來。

| 測試 | 檢查什麼 |
|---|---|
| `theyLeadToWhatOneCanWalkToAndBack` | 平地上走得過去也走得回來，但上不了牆 |
| `oneSideOfAWallIsCutFromTheOtherWithoutAGapInIt` | 牆上沒有缺口時兩邊不通，不管哪一邊比較小；遠端有缺口就通 |
| `outOfAFieldTheyDoNotLeadBack` | 從田裡上得到旁邊的方塊，但沒有人會從那裡往下跳回田裡 |
| `whereTheyLeadFromADoorwayDependsOnTheSideFromWhichOneComesIn` | 一個不能由西往東穿過的門口：只能往西走，而且走不回來；門口旁邊有地方可以折回時，往東也走得到 |
| `nobodyGetsBackIntoADoorwayAsIfTheySetOutThere` | 從門口出發可以走到兩側，但從兩側走回來都不算回到起點 |
| `overAPlaceThatIsLeftOutTheyGoOnFromTheSideFromWhichOneComes` | 門口這一格不列入時，跨過它之後的下一格：從東邊過得到西邊，從西邊只回得到起點 |
| `theyEndAfterSoManyPlaces` | 平原很大時找不到最遠的角落，近一點的還是找得到 |

## AreasTest

把彼此都走得過去也走得回來的地方歸成一區一區，以及放上或拿走方塊之後它們怎麼變。

| 測試 | 檢查什麼 |
|---|---|
| `nobodyStandsInTheAirNorInTheGround` | 半空中和地底下一格都沒有 |
| `theLastGapInAWallPartsThemAndAnotherOneJoinsThemAgain` | 補上最後的缺口後兩邊各成一區，大的那邊照舊；另開一個缺口就又合成一區 |
| `whatIsFarAwayChangesNothing` | 高高在上的方塊自成一區，地上那一區不變 |
| `theyAreFoundByWhereTheyAre` | 找得到兩個角落之間的地方，不會多也不會少 |
| `aStepThatDoesNotLeadBackPartsThem` | 從田裡上得到旁邊的方塊，卻不會再跳回田裡，所以算兩區 |
| `theyAreWhatALookAtAllOfItFinds` | 在 60 個隨機世界裡各改 60 次，每次放上或拿走最多 3 格方塊、門口、田或水，結果都和全部重新找一遍一樣，而且每一格換到哪一區都有通知 |
| `whatHungTogetherOnlyThroughAPartThatIsCutOffIsPartedToo` | 一條路同時在兩處被封住時，兩頭各成一區：它們原本只靠中間那段相連 |
| `theyAreWhereThePlayerGetsTo` | 在 300 個沒有田和門口的隨機世界裡，從每一格走得到的，剛好就是它那一整區 |
| `aBlockTakesNoLongerInALargeBuildingThanInASmallOne` | 建築大約 9 倍時，在房間裡放一塊、或封掉兩個房間之間的一條路，要看的方塊數完全一樣 |
| `aBlockOnTopOfAWallTakesNoLongerWhereTheWayAroundItIsLong` | 一道只在盡頭有缺口的牆，往上放一塊時，缺口遠 4 倍，要看的方塊數也一樣：兩邊照舊是同一區 |
| `toPartARoomFromTheRestTakesNoLongerInALargeBuilding` | 封掉一個房間最後的出入口也一樣，建築大約 15 倍時要看的方塊數不變 |

## StepsTest

為了在同一個世界裡找很多次路而記住的東西。

| 測試 | 檢查什麼 |
|---|---|
| `aroundOtherBlocksTheyAreFoundAnewAndElsewhereTheyAreKnown` | 在 60 個隨機世界裡換掉幾個方塊之後，從每一格能走的每一步，都和把整個世界重看一遍找到的一樣；只算回得來的路時也一樣 |
| `betweenOtherBlocksThatAreFarApartTheyAreKnown` | 在離得很遠的兩處各放一個方塊之後，中間那些格子能走的步就是原本已知的那些；方塊旁邊的才不同 |
| `whatIsFarBelowMattersForWhoeverCanSlipDownThere` | 站在 6 格和 22 格高的牆上，牆腳多了岩漿之後，上面每一步都算最危險 |
| `whereTheWorldEndsNobodyGoesOnAndElsewhereAllIsTheSame` | 在 30 個只看到某個距離為止的隨機世界裡，從每一格能走的每一步，都和外面全部不能走的世界裡找到的一樣 |
| `aWorldThatRemembersLooksAtEachBlockOnce` | 在玩家四周找兩次路，沒有一個方塊看過兩次 |
| `aWorldThatIsRememberedWhileItChangesIsWhatItIsNow` | 20 個隨機世界各變動 20 次，每次都沿用之前記住的東西：每一格的方塊和能走的每一步，都和把整個世界重看一遍一樣；手上還拿著變動前那一份的，看到的仍是當時看過的樣子 |
| `whatIsRememberedIsLookedAtAgainOnlyWhereSomethingHasChanged` | 多了一個方塊之後再找路，在大的世界裡要看的方塊和在小的世界裡一樣少 |
| `whatIsFartherAwayIsLookedAtAnewWithoutAWord` | 超出「有變動就會通知」的那塊範圍時，沒有通知就多出來的方塊也看得到 |
| `oneMoreCanLeadFartherThanToANeighbor` | 在從某處出發的走法之外多加一個，通往比隔壁更遠的地方 |
| `alongSeveralPlacesTheTicksAddUp` | 沿著好幾個位置走要花的時間；其中一段走不通時就沒有 |
| `withoutAnyOtherBlocksItIsTheSameWorld` | 沒有方塊改變時，不另外做一份 |

## SwimTest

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
| `aLadderAboveTheWaterIsAWayOut` | 水面上方有梯子、頭也有空間時，可以爬上去 |
| `vinesAboveTheWaterAreInNobodysWay` | 水面上方的藤蔓不妨礙在下面游泳，也不妨礙上岸 |

## SwimmerTest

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
| `endsWhenDragonsBreathComesToTheShore` | 岸上出現龍之吐息時也會結束 |
| `eachPartOfTheWayGetsItsOwnTime` | 每一段最多 50 tick，超過就是卡住；`maxTicks` 把每一段都算進去 |
| `theWayLeadsThroughTheWaterToTheGoal` | HUD 上的線和進度把游泳和走路算成同一條路 |
| `theWayTellsToWhichStepTheySprintAshore` | 線上會標出在陸地上衝刺的路段，在水裡沒有 |
| `whoeverSetsOutAshoreOnlyWalks` | 從岸上出發時就是一般走路 |
| `climbsUpALadderAboveTheWater` | 從水裡爬上梯子，再到頂端的地面；梯子不見時就結束 |

## SwimmerWaterfallTest

同樣的事，但路線是沿著瀑布往下，瀑布底下的水池就在上面那道水流的正下方。

| 測試 | 檢查什麼 |
|---|---|
| `thePoolBelowDoesNotCountBeforeThePlayerIsThere` | 在水流正下方的位置，玩家還在上面時不算走到 |
| `divesInTheMiddleOfTheWaterfall` | 先往前越過邊緣，整個身體都在瀑布那一格裡之後才按潛行，而且只按潛行 |
| `fromTheFootItGoesOnToTheSide` | 到了最下面那一格就往旁邊游 |
| `whoeverSlipsOutHighUpGetsBackIn` | 在瀑布旁邊、又還沒到底時，會往瀑布回去，不按潛行 |
| `whoeverHasFallenBesideItGoesOnFromThere` | 已經落到水池裡時，直接往岸邊去，不回瀑布底下 |
| `eachBlockDownGetsItsOwnTime` | 往下每一格最多 50 tick，超過就是卡住 |

## ClimbTest

會攀爬的玩家去得了哪裡，場景是牆上一座 4 格高的梯子。

| 測試 | 檢查什麼 |
|---|---|
| `leadsUpAndDownBlockByBlock` | 一次往上或往下一格，越過頂端的邊緣到牆上，再回來 |
| `upTakesALittleLongerThanDown` | 往上一格 8.5 tick，往下一格 6.67 tick，越過邊緣多算一步 |
| `theBodyNeedsRoomAllTheWayUp` | 梯子上方有方塊或關著的地板門時，只能爬到低一格的地方 |
| `nobodyGetsUpAcrossAGap` | 中間少一格時上不去 |
| `downAcrossAGapTheyAreCaughtByWhatComesNext` | 往下時路會越過缺口，並算進掉下去的時間 |
| `theyLetGoOnlyWhereTheFallIsSafe` | 最下面一格離地 3 格時放手，4 格時不放，除非摔不傷；也說得出會不會一路滑到地面 |
| `theyDoNotLetGoAboveWhatIsNoFloor` | 下面是會傷人的東西，或會被踩壞的耕地時不放手；下面是另一座梯子時會 |
| `aJumpReachesTheRungAboveTheFloorAndNotTheOneAfterIt` | 離地一格的梯子跳得上去，兩格的不行 |
| `theyGetOnFromALedgeBesideItAndOffToIt` | 從同樣高和低一格的地方都能到旁邊的平台上，也能回來 |
| `ontoTheLowestRungNobodyStepsFromTheSide` | 平台跟最下面一格的底部一樣高時，不會從旁邊踩上去，除非那一格裡有地面；從那一格下到平台則可以 |
| `aLowWallAtTheTopIsSteppedOntoFromTheEdgeOfTheLadder` | 從梯子的邊緣可以再走高半格，藤蔓不行 |
| `whatHangsOnASideIsInTheWayThere` | 不會穿過梯子到另一側，藤蔓則可以 |
| `nobodyClimbsRightIntoADoorwayOrOutOfIt` | 不會從梯子直接進門口，也不會從門口直接上梯子 |
| `whereTheFloorGoesOnTheyWalkPastIt` | 梯子底部有地面時直接走過去，也分得出哪些動作是攀爬 |
| `scaffoldingIsStoodOnInEachBlock` | 在鷹架裡上下，任何高度都能從旁邊走出去 |
| `ontoScaffoldingNobodyJumps` | 從旁邊任何比較低的地方都上不了鷹架頂端，也穿不過懸空鷹架的底 |
| `fromVinesNobodyGetsDownIntoScaffolding` | 藤蔓正下方是鷹架時，只能往上 |
| `aHoleWithNoFloorInItIsClimbedIntoFromEverySideButThatOfTheLadder` | 越過洞口的邊緣，爬上洞裡的梯子 |
| `theRouteEndsOnAFloorAndNotOnTheLadder` | 半空中的那一格梯子不能當目標，梯子底部可以 |
| `whoeverHangsSetsOutFromThere` | 從梯子中間往上和往下都有路 |
| `whoeverHangsWithNoWayOutIsTold` | 掛在哪裡都到不了的梯子上時，沒有路 |
| `dangerBesideALadderCountsAsAnywhere` | 梯子旁邊有火時，改爬比較遠的另一座 |
| `aShaftWithALadderIsNoDeepDrop` | 洞裡有梯子時，經過洞口不會多算成本 |

## ClimberTest

在梯子上該按什麼，以及什麼時候結束。

| 測試 | 檢查什麼 |
|---|---|
| `getsUpWithJumpAndLooksAtTheLadder` | 面向梯子按跳躍往上，偏掉時回到空著那一段的中間 |
| `keepsTheHeadAwayFromTheEdgeOnTheWayUp` | 往上時，身體快超出另一側的邊緣前就先回到中間；往下時不要緊 |
| `slidesDownWithoutAKey` | 往下時什麼都不按 |
| `stepsOverTheEdgeToTheFloorOnTopOfTheWall` | 到頂端時往前，腳高過邊緣之前也按跳躍 |
| `thePartsOfTheWayCountAsOne` | HUD 上的線和進度把攀爬和走路算成同一條路 |
| `endsWhereTheLadderEndsNow` | 下面的梯子不見、掉下去會受傷時結束 |
| `endsWhenDragonsBreathComesToWhereTheyClimbTo` | 要爬去的地方出現龍之吐息時結束 |
| `endsWhenAFloorIsGoneWhileTheyAreOnTheWayToIt` | 頂端的地面不見時結束 |
| `endsWhenSomethingPushesThemOff` | 被推到梯子旁邊，或低了一格時結束 |
| `endsWhenItGetsThemNoFurther` | 每一格最多 50 tick |
| `endsInTheMiddleOfTheLadderWhereTheyAreToHang` | 可以停在梯子中間，從下面和從上面來都行，頭要離開上面第二格 |
| `whoHangsThereAlreadyIsThere` | 已經掛在那一格的人不用做什麼 |
| `whereNothingIsClimbedTheyOnlyWalk` | 沒有梯子時就是一般走路 |

## LegsTest

玩家能不能照這種路線走到。模擬的玩家在梯子、藤蔓和鷹架上的動作跟原版一樣。

| 測試 | 檢查什麼 |
|---|---|
| `climbsALadderToAFloorThroughAHoleAndDownAgain` | 梯子貼在每一側，從四周出發，也到四周去 |
| `climbsVinesOnAWallAndSuchThatHangFree` | 換成藤蔓也一樣，後面有牆和沒牆都試 |
| `climbsScaffoldingAndStandsOnIt` | 從每一側爬上鷹架頂端，再穿過鷹架下來 |
| `walksOverScaffoldingThatHasNothingBelow` | 爬上去，走過懸空的一段到盡頭，再從那裡下來 |
| `getsOffToALedgeInTheMiddle` | 從下面和上面到每一側的完整方塊和半磚上，天花板只高 2 格時也可以 |
| `jumpsUpToTheLowestRungAndLetsGoOfIt` | 離地一格的梯子上下都行，離地兩格的只能下 |
| `goesOnFromWhereverTheyHang` | 從梯子中間出發，在一格裡的任何高度都可以 |
| `endsWhereTheyAreToHang` | 從下面和從上面爬到梯子中間，頭都離開上面第二格 |
| `climbsTwoLaddersOneAfterTheOther` | 兩座梯子之間有地面 |
| `theWayTellsToWhichStepTheySprintToALadder` | 走向梯子的路上，標出的是正確的那一步；一開始要先走到所在那格的中間時也一樣 |
| `everyRouteThatClimbsCanBeWalked` | 20,000 個隨機世界：只要路線有攀爬，玩家都能準時走到底，也不會摔傷 |

## GazeTest

走路時視線抬高或放低多少。

| 測試 | 檢查什麼 |
|---|---|
| `onLevelGroundThePlayerLooksStraightAhead` | 不抬頭也不低頭 |
| `upStairsTheyLookUpAndDownStairsDown` | 每步升降一格的階梯上，抬頭或低頭 45 度 |
| `whatIsFartherAwayDoesNotCountYet` | 7 步之後才往上的一階不影響 |
| `nearTheEndTheLookLevelsOut` | 只剩兩階往上時，抬得比一直往上的階梯少；到終點時平視 |
| `theLookTurnsSlowly` | 每 tick 轉 5 度，不會轉過頭 |

## WayTest

走到哪裡了。

| 測試 | 檢查什麼 |
|---|---|
| `progressIsWhatIsDoneOfAll` | 例如 `14/25` |
| `whoWalksDoesNotSprintWhereThereIsRoomForIt` | 玩家只用走的時候，路線上沒有衝刺 |

## AstrayTest

玩家離開路線後，要不要重新找路。

| 測試 | 檢查什麼 |
|---|---|
| `looksAgainAfterSteppingAside` | 自己閃開時會，還沒走第一步時也會 |
| `doesNotLookAgainWhenSomethingElseHasMovedThem` | 不是自己閃開時不會 |
| `doesNotLookAgainOnceTheyHaveGotToAnotherStep` | 閃開後已經走到下一步時不會 |
| `doesNotLookAgainOnceTheyAreBack` | 換了新路線、還沒走第一步時不會 |
