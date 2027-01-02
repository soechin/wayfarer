# 牽動物進圍欄（`core/penning`）

## EnclosureTest

什麼算圍欄、誰在裡面，以及玩家在裡面的哪裡等動物、在哪裡解開拴繩。

| 測試 | 檢查什麼 |
|---|---|
| `isWhatIsInsideOfTheFence` | 柵欄裡面所有的位置都算，也找得到柵欄上的門 |
| `aGapInTheFenceMakesItNoPen` | 有缺口會拒絕，錯誤會說動物能跑到哪裡 |
| `alsoWhenThereIsAnotherFenceAroundAll` | 跑出去之後還有另一圈柵欄時也一樣：門前面那一格不能也在裡面 |
| `aCarpetOnTheFenceIsNoGap` | 玩家跳得上去的柵欄頂端，動物不會跳上去，從土徑上也一樣 |
| `aBlockRightBesideThatIsAStepOverTheFence` | 柵欄旁邊緊鄰一個方塊時，牠可以從那裡走過地毯，所以算缺口 |
| `whatIsNotLoadedIsUnknown` | 指定的位置或圍欄旁邊還沒載入時，各有自己的錯誤 |
| `thePlaceHasToBeOneToStandAt` | 指定柵欄所在的位置會拒絕 |
| `needsAGateThatLeadsIntoIt` | 沒有柵欄門會拒絕；門的方向和柵欄平行，或前面有東西擋住，也會拒絕。提示會說怎麼裝一個 |
| `aDirtPathCanLeadUpToTheGateAndBehindIt` | 門的任何一邊，能站的位置比門稍微低一點也算；比地面高一格的門不算 |
| `whoeverIsPastTheMiddleOfTheFenceIsIn` | 緊貼柵欄的雞，身體中心在柵欄那一格裡，仍然照牠在哪一側來算；半個身體在門裡的牛不算在裡面 |
| `whoeverHopsOrStandsOnASlabThereIsInAsWell` | 跳起來或低半格時也算在裡面，站在高處的不算 |
| `thePlayerWaitsWhereTheAnimalGetsClearOfTheGate` | 牽動物進來時站在旁邊，而且不會選讓動物停在門柱中間的位置 |
| `aSmallPenHasNoSuchPlace` | 3×3 的圍欄沒有這種位置，寬 1 格、深 4 格的有 |
| `thePlayerWaitsOnlyWhereTheyGetTo` | 在水裡的位置會跳過；每一個都走不到時就沒有 |
| `ofThoseThatTheyGetToThePlayerWaitsInTheBest` | 最好的位置被圍住時，選其他走得到的裡面最好的；玩家一開始在水裡也一樣 |
| `oneSearchTellsOfAllPlaces` | 930 個位置都走不到時，圍欄附近的每個方塊還是只看幾次 |
| `theLeadComesOffFarFromTheGate` | 在離門 6 格的地方解開拴繩，圍欄不夠深時就在最遠的地方 |
| `aPenCanHaveMoreThanOneGate` | 兩邊各有一個門時都找得到，也知道各自往哪裡進去 |

## DrawingTest

玩家站在圍欄裡的哪裡，拴繩才會把動物引到門邊；沒有這種位置時又該怎麼做。

| 測試 | 檢查什麼 |
|---|---|
| `fromAPlaceOnTheMiddleLineTheAnimalComesRightUpToTheGate` | 動物在門前時，站在門的正後方，遠到拴繩還鬆著的地方 |
| `thePlayerHasToSeeTheGateFromThere` | 這些位置裡，選一個能開門的 |
| `oneBesideTheGateIsDrawnFromTheOtherSide` | 動物站在門的一側時，玩家站到另一側 |
| `besideAGateInTheCornerItWouldGoAroundThatInstead` | 門在圍欄轉角時，對牠來說沒有這種位置 |
| `thePlayerLeadsThatOneStraightAwayFromTheGateFirst` | 先牽到那裡，玩家走回來時牠就會到門邊 |
| `oneThatFindsNoWayToTheGateComesFromNowhere` | 在另一道柵欄後面的，以及在空中的 |

## FootprintTest

從上方看，誰在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `isInTheBlockOfItsMiddle` | 身體在哪一格，離另一格多遠 |
| `aMobStopsBeforeTheMiddleOfTheBlockThatItGoesTo` | 會在中心之前多遠停下，寬的和窄的各一 |

## GateTest

沿著中線穿過柵欄門時的各種判斷。

| 測試 | 檢查什麼 |
|---|---|
| `hasAPlaceOnEachSide` | 門後在圍欄裡的是哪一格，門前的是哪一格 |
| `theDepthCountsFromItsMiddleIntoThePen` | 越過門的中間多遠，兩個方向都算 |
| `whoStandsInTheBlockBeforeItGetsStraightToIt` | 站在門前那一格、整個身體在兩根門柱之間、在對的一側，而且高度相同 |
| `nobodyGetsPastWhoTouchesItInItsMiddle` | 玩家貼著門，而且幾乎就在正中間 |
| `whoWalksUpToItStopsInTimeToStandBeforeThePlanks` | 走向門的玩家要在多遠就停下，才不會走進門板裡 |
| `itClosesOnWhoIsInItsPlanks` | 門關上時誰會擋到；只碰到門板，或站在旁邊的柵欄旁，都不算 |
| `whoComesTowardItIsInItSoonerThanItCloses` | 正在走過來、門關好之前就會到的，也算擋到 |
| `whomItClosesOnGetsBackIntoThePenFromItsInnerSide` | 站在門柱之間的動物，哪些不必讓門一直開著：身體有一角在門後那一格的，也要算到門關上的那一刻 |
| `whoStandsRightBehindItIsInTheWayIn` | 誰占住了動物進來時需要的門後空位 |
| `anAnimalRightBeforeItComesInAsSoonAsItOpens` | 哪一隻正好在門邊，不論是門前還是門裡 |
| `whoWalksAlongItsMiddleLineLooksPastTheGoal` | 玩家要看哪裡，才會回到中線並沿著它走 |

## LeadPaceTest

走得不比動物快。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnWhileTheLeadIsSlack` | 還沒到拴繩會拉動物的距離時，玩家繼續走 |
| `waitsForOneThatFallsBehind` | 超過時會等，拴繩鬆了再走 |
| `waitsForASlowOneAsLongAsItComes` | 3 秒內有靠近半格的，就繼續等 |
| `goesBackToOneThatDoesNotCome` | 沒有靠近的，玩家走回去，到 3 格以內再繼續 |
| `givesUpOneThatNeverComes` | 走回去 3 次後就放棄，不再改變 |
| `givesUpOneThatTheyDoNotGetBackTo` | 10 秒內沒有走回牠那裡，也算三次裡的一次 |
| `givesUpOneToWhichThereIsNoWay` | 沒有路走回去時也算一次 |

## LeadRulesTest

選哪一隻動物，以及錯誤怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `takesTheNearest` | 選最近的 |
| `leavesTheUnfitWhereTheyAre` | 更近但不適合的會略過 |
| `withoutAnyItSaysHowToFindOne` | 附近沒有這種動物時的錯誤 |
| `saysWhyNoneOfThemIsTaken` | 照每種原因計數，提示會說有用的資訊 |
| `doesNotSetOutForOneThatIsFarAway` | 32 格遠的可以，再遠就拒絕 |
| `saysWhyItPassesOverNearerOnesWhenTheNextIsTooFarAway` | 因為太遠而拒絕時，會說比較近的為什麼略過 |
| `goesOnWithOneOfTheKindThatThePlayerHoldsAlready` | 已經牽著一隻同種的，不會拒絕 |
| `leadsOneAnimalAtATime` | 牽著別種的，或牽著好幾隻，會拒絕 |
| `oneThatFitsThroughNoGateHasToComeOffTheLead` | 牽著馬時，提示不會叫 AI 改牽馬，因為那也會被拒絕 |

## PenPlanTest

照現在的狀況，玩家下一步做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `fetchesTheAnimalFirst` | 在關著的門外、還沒牽動物時，先去牽 |
| `closesAGateThatIsOpenBeforeThat` | 門開著時先關門 |
| `closesAGateThatIsOpenAlsoWithAnAnimalOnTheLead` | 已經牽著動物時也一樣，除非玩家就站在門前 |
| `goesInAloneWhileTheAnimalWaitsOnTheLead` | 走到門邊、貼著門、打開、進去 |
| `closesTheGateBehindThem` | 動物不在門邊時，把門關上 |
| `letsTheAnimalInOnceItIsAtTheGate` | 替動物開門，牠沒有來就關上 |
| `leadsAroundAnAnimalThatWouldNotComeToTheGate` | 在外面時，進去之前先做這件事；門開著就先關門 |
| `goesOutToOneThatDoesNotComeToTheGate` | 在圍欄裡的玩家會為此出去，除非動物其實已經進來 |
| `closesTheGateBehindTheAnimalBeforeItComesOffTheLead` | 動物進來後，先關門再解開拴繩 |
| `goesInToAnAnimalOnTheLeadThatIsInThePenAlready` | 玩家在外面時會進去解開拴繩，不會牽著牠繞 |
| `goesOutAndClosesTheGate` | 走出去的過程，直到沒有事要做 |
| `whoGivesUpOnlyClosesTheGate` | 放棄之後，只剩把開著的門關上 |

## PenReportTest

回傳內容和錯誤怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `saysWhereTheAnimalIsNow` | 沒有動物跑出去時的回傳內容 |
| `tellsOfThoseThatGotOutMeanwhile` | `escaped` 裡每隻一行 |
| `tellsOfALeadThatIsNotPickedUp` | 有拴繩掉在某處時才有 `lead_lies` |
| `anErrorSaysHowThingsAre` | 動物在哪裡、有沒有在拴繩上和圍欄裡、門是開是關、玩家和拴繩在哪裡，以及誰跑出去了 |
| `theLastClickOfACallIsNotConfirmed` | 剛剛才點下去的門，不會說已經關好 |

## PenRulesTest

不管是哪一隻動物，玩家不會開始或會放棄的原因。

| 測試 | 檢查什麼 |
|---|---|
| `refusesAnAnimalThatIsWiderThanAGate` | 1 格寬以內可以，馬會拒絕 |
| `refusesAPenWithSeveralOpenGates` | 錯誤會列出是哪些門 |
| `refusesAPenThatIsTooSmall` | 提示會說要多深 |
| `whenItDoesNotComeToTheGateItSaysHowToMakeRoom` | 提示會說是哪個門，以及要多少空地 |
| `withoutALeadItSaysWhereToGetOne` | 合成一條，或去撿附近掉著的那條 |
| `doesNotCloseTheGateOnSomebody` | 錯誤會說為什麼不關，提示會說怎麼照樣關上 |
