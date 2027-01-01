# 坐船（`core/sailing`）

這些測試會畫出自己的水面，從上往下看。

## BoatTest

下一個 tick 之後船在哪裡。數字是從遊戲裡的船讀出來的。

| 測試 | 檢查什麼 |
|---|---|
| `getsFasterWithEachTickOfTheForwardKey` | 按 1、3、11 個 tick 的往前鍵後走了多遠 |
| `glidesOnWithoutAKey` | 不按鍵時滑多遠 |
| `comesToRestWhereItSays` | 它說會停在哪裡，200 個 tick 不按鍵後就在那裡 |
| `eachTickOfAKeyToTheSideTurnsItMore` | 左右鍵每個 tick 多轉 1 度，按一個 tick 最後總共轉 10 度 |
| `rowsForwardAndTurnsAtTheSameTime` | 同時按兩種鍵 |
| `hardlyMovesWithATurnAloneOrBackward` | 只轉向或往後時，速度是往前的八分之一 |
| `theShoreStopsItAndLetsItGoOnAlongIt` | 碰到岸時，失去朝向岸的速度，並沿著岸繼續走 |
| `theShoreBehindStopsItToo` | 往後和往西時也一樣 |
| `isInAllBlocksThatItReachesInto` | 船的中心在方塊角落時佔 4 格，在方塊中間時佔 9 格 |

## BoatClickTest

放船或上船的那一次點擊。

| 測試 | 檢查什麼 |
|---|---|
| `clicksOnceAndWaitsForWhatComesOfIt` | 點過之後不再點第二次，船出現就完成 |
| `givesUpWhenItCannotClick` | 3 秒內都沒辦法點就結束 |
| `givesUpWhenNothingComesOfIt` | 點了 5 秒都沒有結果就結束 |

## HelmsmanTest

該按哪些鍵。每個測試都用上面的計算划一艘船，船絕對不能進入不該去的地方。

| 測試 | 檢查什麼 |
|---|---|
| `straightOverARiver` | 幾乎和全程用最快速度一樣快 |
| `turnsAroundFirstWhenItLooksTheOtherWay` | 一開始朝後或朝旁邊時也一樣 |
| `aroundAnIsland` | 繞過島，到島後面的岸 |
| `throughTheBendsOfACanalOfTwoBlocks` | 穿過剛好塞得下船的水道，有三個彎 |
| `doesNotGlideIntoABubbleColumn` | 穿過氣泡柱之間 2 格寬的缺口 |
| `getsAwayFromTheEdgeOfOne` | 停得太靠近氣泡柱、必須先轉向時也離得開 |
| `comesToRestOnTheWaterAtTheTarget` | 不會滑過水上的目標 |
| `doesNotGlideOutOfWhatIsLoaded` | 停在已載入範圍的盡頭 |
| `rowsBackWhenItGlidesTooFar` | 被推得太快時往後划 |
| `findsItsWayOnAnyLake` | 在 60 個有島、氣泡柱和荷葉的湖上都到得了終點，每次都是同樣的湖 |
| `saysWhenItCannotGetBackOntoTheWay` | 被帶到另一片水時會說出來 |
| `getsOutOfOneInWhichItIsAlready` | 已經在船不該在的地方邊緣時，不管朝哪個方向都划得出來 |
| `goesBackToWhereItLeftTheWay` | 被推離路線時會回去 |
| `comesBackToTheShoreThatItWasPushedAwayFrom` | 頂著岸邊時被推開也一樣，也會說出正頂著岸 |
| `saysHowFarItStillIs` | 路線還剩幾格，而且最多往前看 16 格 |
| `getsOutOnlyWhereThatIsOnTheShore` | 船停了、夠近、在正確的方塊旁邊，而且沒有背對岸時才下船 |
| `getsOutBelowAHighBankOnlyWhereTheBoatTouchesIt` | 岸比水高一格時，船碰到岸才下船，而且不管船朝哪個方向都到得了那裡 |
| `aTargetOnTheWaterHasNoShore` | 目標在水上時不下船 |

## LaunchTest

從哪裡把船放到水上。

| 測試 | 檢查什麼 |
|---|---|
| `putsItOntoTheWaterBesideAPlaceOnEachSide` | 在站的位置的北、東、南、西邊 |
| `saysFromWhereAndHowLongItTakesToGetThere` | 附上位置和走過去要多久 |
| `walksOnlySoFar` | 走過去超過 593 tick 的位置不算 |
| `reachesDownFromUpToTwoBlocksAboveTheWater` | 從和水一樣高，到比水高 2 格都可以，3 格不行 |
| `whoIsUnderWaterComesUpFirst` | 在水面下的人，從正上方的水面開始 |
| `thereIsNoneInland` | 旁邊沒有水的位置不行 |
| `oneThatFloatsBeginsAtTheCornersAroundIt` | 已經浮著的船，從周圍 4 個角落之一開始 |

## RowProgressTest

| 測試 | 檢查什麼 |
|---|---|
| `rowsOnAsLongAsItGetsNearer` | 慢慢前進的船會繼續划 |
| `looksForAnotherWayWhenItGetsNoNearer` | 3 秒沒有前進半格就找別的路 |
| `givesUpWhenThatHasNotHelpedEither` | 再過 3 秒還是沒有前進就放棄 |
| `looksOnceMoreWhenItHasHelped` | 中間有前進過，就會再找一次 |
| `looksOnlyOnceWhenTheBoatDoesNotGetBackOntoItsWay` | 偏離路線時馬上找別條路，中間有前進過才會再找一次 |
| `aLongerWayIsNoStepBack` | 新的路可以比原本的長 |
| `whoGetsNoFartherDoesNotGetAwayEither` | 1.5 秒沒有前進半格就算被擋住，直到又前進 |
| `endsOnTheWayInTimeToGetOutAndTakeTheBoatAlong` | 89 秒後在水上結束 |

## SailReportTest

| 測試 | 檢查什麼 |
|---|---|
| `ashoreAtTheTarget` | 到了目標岸上的回傳內容 |
| `ashoreWithTheRestOnFoot` | 附上 `left` 和改用 `goto` 的提示 |
| `ashoreWithoutTheBoat` | 附上留下來的船和原因 |
| `onTheWater` | 附上 `riding`；還沒到時再附上 `left` 和再呼叫 `sail` 的提示 |
| `whyABoatIsLeftThere` | 有別人坐著、儲物箱可能是別人的、放不下，或沒有理由留下 |
| `onTheWayWhenSomethingHasHappened` | 半路就結束時的回傳，坐在船上和沒有船時 |

## ShoreTest

在哪裡下船。

| 測試 | 檢查什麼 |
|---|---|
| `getsOutOntoWhatIsAsHighAsTheWaterOrLower` | 和水一樣高、低一格，或高半格的地面可以，地面在很下面就不行 |
| `jumpsOntoABankThatIsOneBlockHigher` | 上面有雪也可以，但有半磚就不行，高兩格的岸也不行 |
| `needsRoomForTheBody` | 會撞到頭的地方不行 |
| `needsRoomAboveTheBoatForAJump` | 在船的任何一角上方會撞到頭都不行，除非不用跳就能下船 |
| `endsOnlyWhereAWalkMayEnd` | 會受傷的東西旁邊不行，例如熔岩 |
| `getsOutOverTheTopOfTheBoatOntoAHigherBank` | 只有岸高一格時才先站到船上面 |
| `holdsThePlayerFromWhenItBeginsToSink` | 船不低於靜止時的高度、也沒有往上浮時，才站得住人 |
| `picksUpWhatFloatsOnlyFromALowBank` | 地面比水高半格以內，或人在水裡，都撿得到船；土徑和高一格的岸撿不到 |

## SwimOutTest

船變成的物品會漂走，怎麼游過去。

| 測試 | 檢查什麼 |
|---|---|
| `swimsStraightToItOverOpenWater` | 直直游到它那一格的中間 |
| `alsoFromAShoreThatIsLowerThanTheWater` | 從低一格的地面也可以 |
| `goesAroundACorner` | 先到看得見的最後一個位置，再從那裡過去 |
| `firstGoesToTheMiddleOfItsOwnBlockWhereThatIsTooNarrow` | 會撞牆時，先離開牆邊 |
| `leavesItWhereNoWayLeadsThereAndBack` | 不穿過氣泡或牆，不進氣泡，也不去沒載入的地方 |
| `doesNotSwimIntoLilyPads` | 不穿過荷葉 |
| `leavesWhatIsTooFarAway` | 繞過轉角後最多 10 格 |

## VoyageTest

一次呼叫走路線的哪一段。

| 測試 | 檢查什麼 |
|---|---|
| `aShortOneIsTakenAsAWhole` | 128 格以內的路線不會切開 |
| `aLongOneEndsOnTheWay` | 更長的在 128 格後停在水上 |
| `aPartEndsNearerToTheTargetThanThePlayerWas` | 會繼續走到比出發時更接近目標的地方 |
| `oneThatIsCutShortEndsAtNoShore` | 往岸邊的途中時間到了，就停在水上 |

## WaterSearchTest

| 測試 | 檢查什麼 |
|---|---|
| `crossesARiverToTheShoreNearestToTheTarget` | 直接過河的路線，經過哪些角落、終點和岸 |
| `goesAroundAnIsland` | 穿過唯一的缺口 |
| `cutsNoCorners` | 斜著走的每一步，兩側都是水 |
| `doesNotFitThroughACanalOfOneBlock` | 遇到 1 格寬的水道時，在這一側上岸 |
| `takesALittleDetourAroundLilyPads` | 只多走一點時繞過荷葉，沒有別的路時穿過去 |
| `aTargetOnTheWaterIsTheEnd` | 目標在水上時，那裡就是終點 |
| `goesAsFarAsTheWorldIsLoaded` | 走到已載入範圍的盡頭 |
| `landsWhereThePlayerIsAtTheTargetSoonest` | 選水路加陸路最快的岸 |
| `goesAllTheWayToATargetThatIsTheShoreItself` | 目標就在岸邊時，船一直划到能直接下到目標上，不會提早 2 格下船 |
| `takesTheShortestWayToATargetOnTheWater` | 目標在水上時，划到那一格最近的角 |
| `whoIsOnLandGoesByBoatOnlyToGetNearer` | 人在陸地上時，岸或已載入範圍的盡頭要比現在更接近目標 |
| `whereTheyGetToOnFootTheyGoByBoatOnlyWhenThatIsQuicker` | 走路也到得了的岸，只有坐船比較快才算，路程以外算 80 tick |
| `whoSitsInABoatGetsOutSomewhereAlsoFartherAway` | 已經坐在船上時，岸可以比現在更遠 |
| `thereIsNoneWithoutWaterOrAShore` | 從陸地出發、在岸高兩格的池塘裡，或沒有起點時，都沒有路 |
| `landsOnABankOneBlockHigher` | 比水高一格的岸可以下船 |
| `ratherLandsWhereThePlayerKeepsTheBoatWhenThatIsAboutAsNear` | 沿著岸邊 16 格以內有比較低的岸時，選那裡 |
| `saysWhenNobodyGetsOutNearerToTheTarget` | 更接近目標的岸全都太高時會這樣說；找到路、走路比較快，或沒有更接近目標的岸時不會 |
| `beginsWhereItIsQuickest` | 從走路加水路最快的地方出發 |
| `aSearchHasALimit` | 到了上限時，停在離目標比較近、還不知道怎麼接下去的地方 |
| `onOpenSeaItGoesTowardTheTargetAsFarAsItHasLooked` | 在開闊的海上，不管目標在哪個方向，都比一次呼叫划得更遠 |

## WatersTest

| 測試 | 檢查什麼 |
|---|---|
| `aBoatNeedsTheFourBlocksAroundACorner` | 船浮在 4 格水之間的角落 |
| `aCornerOfLandIsEnoughToBeInTheWay` | 其中一格是陸地就不行 |
| `anyOfTheFourCanHaveALilyPad` | 其中任何一格有荷葉都算 |
| `looksAtEachBlockOnlyOnce` | 一次搜尋中，世界的每一格只讀一次 |

## WaterTest

船在一欄方塊裡會遇到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `stillWaterUnderTheSkyCarriesABoat` | 上方有 2 格空間的靜水可以 |
| `aBoatGetsThroughLilyPads` | 上面有荷葉也可以 |
| `landAndWhatIsBuiltStopsIt` | 和水一樣高或剛好在水面上的方塊只會擋住船 |
| `nobodyRowsWhereTheirHeadHits` | 天花板只在水面上方 2 格時不行 |
| `whatFlowsOrThrowsItUpOrIsNoWaterIsNoPlaceForIt` | 流動的水、瀑布和氣泡柱不行，邊緣外和水面下也不行 |
| `nobodyKnowsWhatIsNotLoaded` | 沒載入的地方是未知 |
