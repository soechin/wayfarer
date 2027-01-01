# 穿過門（`core/going`）

## DoorTest

路上關著的門。

| 測試 | 檢查什麼 |
|---|---|
| `itHasTwoHalves` | 門占自己那一格和上面一格，沒有別的 |
| `theLeafIsInTheWayOnItsSideInBothDirections` | 門板擋住它那一側的進出，從旁邊經過則不擋；門打開後，改成擋另一側 |
| `whoSetsOutInTheDoorwayComesFromNoSide` | 從門口裡面出發時，只看往哪裡出去 |
| `aPressurePlateOpensItOnlyForWhoStandsOnIt` | 鐵門從有壓力板的那一格打得開，從門後或門口裡面打不開；木門從哪裡都打得開 |
| `theWalkBreaksNothingThatHoldsOnToADoor` | 門上有火把時拒絕開門的錯誤；沒有東西時不拒絕。只有點了會開的門才會提到 `switch_block` |
| `aClosedDoorIsNoTarget` | 目標在關著的門裡時的錯誤 |

## DoorsTest

對會開門的玩家來說，世界是什麼樣子。

| 測試 | 檢查什麼 |
|---|---|
| `theLeafOfAClosedDoorIsInNobodysWay` | 點了會開或壓力板會打開的門，上下兩半每一側都過得去；旁邊的牆還是牆 |
| `otherDoorsAreAsTheyAre` | 沒有壓力板的鐵門和打開的門，門板維持原樣 |
| `whatHurtsBesideThemIsSeen` | 會傷人、但不是方塊的東西（例如龍頭或龍之吐息），在有門的世界裡也看得到 |
| `oneThatDidNotOpenCountsAsClosedFromThenOn` | 沒打開的門，到呼叫結束前都算擋路，就算後來開了也一樣 |
| `noRouteEndsInAClosedDoor` | 路線可以停在打開的門裡，或關著的門前面，但不能停在關著的門裡 |
| `noRouteEndsOnAFloorThatBurns` | 路線不會停在岩漿塊上 |
| `whoHasNoHealthToSpareHasNoneBehindDoorsEither` | 血夠不夠，有門沒門都一樣 |
| `aDoorTakesTimeWhenItsLeafIsInTheWay` | 穿過關著的門要多花時間，從門板旁邊經過則不用 |
| `aDoorIsNoWayWhenItsLeafIsInTheWayOpenAndClosed` | 門打開後門板還是會擋住去路時，就不算路 |
| `aPressurePlateIsAWayOnlyFromItsSide` | 鐵門從有壓力板的那一側走得過去；從門後，或從門口往門板那一側，都走不過去 |
| `whoTurnsRoundBehindADoorThatAPressurePlateOpensCountsTheTimeUntilItCloses` | 穿過壓力板會打開的門之後再折回門口，要多算 20 tick，從下一扇門的門口折回來也一樣；繼續往前走不多算，玩家自己關上的門也不多算 |
| `onlyWhatCanBeOpenedHasToBe` | 沒有壓力板的鐵門和沒打開的門，不會再去開 |
| `onSoulSandTheFeetAreBelowTheDoor` | 站在比整格稍低的地面上時，門在腳的上面一格也找得到 |
| `aFireIsInNobodysWayAndTakesTime` | 起火的格子可以站、可以當終點，走進去要算一次打熄的時間 |
| `everyFireWhereTheBodyPassesIsPutOut` | 腳和頭的高度都算，往上跳之前和在梯子上也算頭頂那一格；比頭高、碰不到的不算 |
| `aFireThatThePlayerDoesNotSeeIsInTheWay` | 在要爬的牆頂上，以及 3 格落差底下的火會擋路；2 格落差底下的不會 |

## TrapdoorsTest

梯子上方關著的地板門，對要爬過去的人來說就是門。

| 測試 | 檢查什麼 |
|---|---|
| `theTrapdoorIsOneBlock` | 它只占一格，跟門不同 |
| `upwardsItIsOpenedFromTheLadderAndClosedFromBesideIt` | 往上時，從下面兩格打開，從旁邊第一個位置關上，不管它在方塊的哪一半 |
| `downwardsItIsOpenedFromBesideItAndClosedFromTheLadder` | 往下時反過來 |
| `thePlayerStopsToOpenItAndToCloseIt` | 走路的步驟：走到它下面、打開、穿過去、關上、繼續走 |
| `theLadderUpToItAndTheTrapdoorAreTwoHurdles` | 打鬥時，玩家先爬到活板門下面，再打開它 |
| `whoeverWalksOverItLeavesItClosed` | 從上面走過去是直的，什麼都不開 |
| `whoeverStandsOnItStepsOffFirst` | 從它上面往下走時，會先走到旁邊 |
| `theLadderCanGoOnAboveIt` | 在長梯子的中間、旁邊有地板時：往上往下都穿得過去，也能到那層地板、從那裡出發。這時從它上面兩格關上 |
| `oneCanComeRightAfterAnother` | 豎井裡有兩個，近到玩家在同一格等它們開關：往上往下都一個接一個穿過去 |
| `whoeverWalksPastSuchALadderLeavesItClosed` | 在那層地板上走過去時，什麼都不開 |
| `theFloorsBesideItCanBeOfDifferentHeights` | 一邊的地板跟地板門一樣高、另一邊高一格：兩邊都上得去、下得來 |
| `whereNobodyCanWaitForItToOpenThereIsNoWay` | 它下面兩格是水時，往上往下都過不去 |
| `theWayCanEndOnIt` | 從下面上去站在它上面，會先在旁邊關上。目標沒給高度時，直接走到它上面，不會爬進地下室 |
| `noPartOfAWayEndsInIt` | 只走一段路的呼叫，不會停在地板門打開著、玩家還在裡面的地方 |
| `whoeverHangsRightBelowTheUpperHalfClimbsDownFirst` | 可以從緊貼著上半部地板門的下方出發，會先往下爬一格；上面是完整方塊時則不行 |
| `whoeverWalksAroundForLongerGoesAroundIt` | 對要到處走比較久的工具來說，它只是地板 |
| `whatStaysClosedOnTheWayIsNamed` | 鐵製的會說出是哪一個、為什麼，提示是控制桿 |
| `withItsHingeOnAnotherSideItIsNoWayAlsoWhenItIsOpen` | 打開也爬不過去的會說出來，提示不會叫 AI 去打開 |
| `withoutALadderBelowItIsAFloorLikeAnyOther` | 下面沒有東西可爬的地板門，不會被說成過不去的原因，也可以停在上面 |
| `whatIsNotOnTheWayIsNotNamed` | 就算它開著也到不了目標時，不會提到它 |
| `theSearchForAPlaceAmongManyAsksOnlyForThoseThatThePlayerGetsTo` | 找一個能做某件事的位置時，不會問到這種地板門後面的位置 |
| `whatTheyWouldOpenOnThatWayIsNotNamed` | 路上有兩個地板門時，只說出打不開的那一個 |
| `aDoorWithAPressurePlateOnThatWayIsNotNamed` | 路上有壓力板的鐵門不會被說成原因，之後也還走得過 |
| `whatWouldComeOffKeepsItShut` | 上面有火把的不打開，提示是 `switch_block` |
| `oneThatDidNotOpenIsAFloorFromThenOn` | 打不開之後，路線不再穿過它，但可以停在它上面 |

## RouteTest

一條路線、路上的門和要爬的牆。

| 測試 | 檢查什麼 |
|---|---|
| `aDoorIsOpenedFromThePlaceBeforeIt` | 找得出路上的門，並從門口前一格打開 |
| `aPartOfItHasOnlyTheDoorsAndWallsUpToItsEnd` | 路線的一段只留下終點以前的位置、門和牆，也知道還剩多少 |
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
| `aLadderIsNoWallAndTheWalkAfterItHasItsOwnTime` | 路上的梯子不算要墊方塊的牆；下梯子後會多算走進格子中間的時間 |
| `theFirstHurdleIsADoorAndBehindItTheNextWall` | 打鬥時，路先走到第一扇關著的門；門開了以後，走到第一道要爬的牆 |
| `anOpenDoorwayIsPassedFromPlaceToPlace` | 開著的門一格一格走過去，從門前或門裡開始都一樣 |
| `withoutAHurdleItGoesToTheEnd` | 沒有這些東西時一路走到底，玩家已經在終點時也一樣 |
| `aLadderIsOneHurdleUpToTheFloorAboveAndDownAgain` | 梯子一次爬完：往上到上面的地板，往下到下面的地板，從梯腳或最高一格開始也一樣 |
| `eachDoorAddsTwoClicksAndTwoWalksToThem` | 有門和沒有門時，一條路線最多要多久 |
| `aDeepFallAddsItsTime` | 路線的時間會算進往下掉很深所花的時間 |
| `showsWhatIsAheadToTheEnd` | 畫面上顯示的內容：剩下的每一格、終點、走了多少，以及會衝刺到哪裡 |
| `aFireIsPutOutFromThePlaceBeforeIt` | 路線上的每一團火都找得到，並從前一格打熄；只走一段時，只算到那段終點為止的火，走過之後就當作已經熄了 |
| `aFireIsAHurdle` | 戰鬥時路線走到火前面就停，火緊接在門口後面時也一樣 |

## RouteSearchTest

有門或要爬的牆時選哪條路，以及錯誤怎麼說明。

| 測試 | 檢查什麼 |
|---|---|
| `aShortDetourIsTakenInsteadOfADoorAndALongOneIsNot` | 多走 2 步就有缺口時走缺口，要多走 4 步時就走門 |
| `whatWouldComeOffKeepsADoorShut` | 上面有火把的門不會打開，錯誤會寫出門和火把 |
| `thenItGoesAroundOrThroughAnotherDoor` | 有缺口或另一扇門時，就走那裡 |
| `aDoorThatDidNotOpenIsAWallUntilTheCallEnds` | 沒打開的門不會再出現在路線上，錯誤會說明原因 |
| `theWayLeadsStraightThroughAFire` | 在空地上，路線直直穿過正中間的火 |
| `aFireThatWasNotPutOutIsAWallUntilTheCallEnds` | 沒打熄的火不會再出現在路線上，錯誤會寫原因；繞得過去時就繞路 |
| `saysWhenOnlyDragonsBreathIsInTheWay` | 只差龍之吐息就有路時，錯誤會說是它擋住了；門也擋著時，寫的是門 |
| `whoWalksAroundForLongerOpensWhatAClickOpens` | 要來回走很多趟的工作裡，點一下就開的門是通路；要靠壓力板的、上面有火把的，和之前沒打開的都不是 |
| `withoutAWayTheNextStepIsToMakeOne` | 沒有路時，提示是用同一個目標呼叫 make_path；沒填高度時，會請 AI 補上 |
| `theNearestPlaceThatFitsIsFoundThroughADoorAndOverNoWall` | 去最近的合適位置時會穿過關著的門，但不翻牆，就算帶著可以墊的方塊也一樣。門打不開，或玩家沒有站在地上時，會有原因 |
| `theNearestPlaceThatFitsIsFoundOverAWallWithinSoManyPlaces` | 打鬥時路也會翻過牆，太長的路不算 |
| `aDoorThatStaysClosedIsOpenedBeforeAWayIsMade` | 有門打不開時，提示先說 switch_block，再說 make_path |
| `aFenceGateOnTheWayIsOpenedBeforeAWayIsMade` | 關著的柵欄門也一樣，錯誤會說它在哪裡；牆上有缺口時就走那裡 |
| `twoFenceGatesAboveEachOtherAreBothNamed` | 擋在頭部高度的那一道也算 |
| `aFenceGateIsNamedAlsoWhenTheGoalIsFarAway` | 目標還沒載入時，說出哪一道門後面能更靠近它 |
| `aFenceGateThatLeadsNowhereIsNotNamed` | 不在去目標的路上的柵欄門，不算原因 |
| `anIronDoorThatStaysClosedTakesItsPlateOrALever` | 鐵門的提示是破壞門上的東西；壓力板沒把門打開時，則是用控制桿。如果還有一扇能用手開的門，提示就是開那一扇 |
| `anIronDoorIsAWallThatNobodyNames` | 沒有壓力板的鐵門會擋路，錯誤維持原樣 |
| `anIronDoorIsAWayOverItsPressurePlateAndNotBack` | 只有一側有壓力板時，從那一側有路、回來沒有路；關著的門不能當目標 |
| `whoIsShutInTheDoorwayOfAnIronDoorGetsPastItsLeafFromThePlateBehind` | 在關著的鐵門門口時，要往有門板的那一側，路線會先退回另一側的壓力板上；那裡沒有壓力板就沒有路 |
| `whereTheOpenLeafIsInTheWayItTurnsRoundBehindTheDoor` | 目標在門口旁邊、被打開的門板擋住時，路線會先穿過門再走回門口；回程也走同一條 |
| `itGoesAroundRatherThanBackPastADoorThatAPressurePlateHasOpened` | 穿過這種門之後要到另一側時，繞過去一樣久或只多 4 步就繞路，多 6 步才走回門口；玩家自己會關上的門則直接走回門口 |
| `tellsOfTheClosedDoorAtTheTarget` | 目標在關著的門的上半或下半時，跟目標在牆裡分得出來 |
| `withoutAHeightItDoesNotEndInTheDoorEither` | 不填高度時也不會走進關著的門裡，並且跟有填時一樣會指出那扇門；牆或門後面的位置不會當成門 |
| `whoStandsNowhereIsNotToldOfTheDoor` | 玩家所在的位置不能站時，原因就是這個，不會說是目標的門關著 |
| `climbsAWallWhereThatIsQuickerThanToGoAround` | 會爬牆；旁邊就有台階時不爬，台階很遠時還是爬 |
| `withoutEnoughBlocksAWallIsOne` | 3 格高的牆要兩塊方塊；4 格高的不管有幾塊都不爬 |
| `theBlocksHaveToBeEnoughForAllWalls` | 兩道牆各要一塊；只有一塊時完全不爬 |
| `aWallThatThePlayerDidNotGetUpIsClimbedFromSomewhereElse` | 沒爬上去之後，路線改從別的位置往上爬，錯誤會寫出原因 |

## PartWayTest

目標很遠，或在目標那裡滑下去會死時，一次呼叫走到哪裡停。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNearEnoughIsReachedInOneCallAndTheRestInParts` | 64 格外一次走到；再遠 40 格時，第一次走 64 格、還剩 40 步，第二次走到 |
| `thePlaceToStopIsOneWhereNothingHappensToThePlayer` | 不停在門口、會傷人的東西旁邊、岩漿塊上、水裡或藤蔓上；藤蔓底部的地面可以 |
| `theWayGoesOnToTheNextPlaceToStop` | 64 格外剛好是門口時，過了門才停；門後就是目標時也一樣 |
| `whereTheWayLeadsAwayAtFirstEachCallStillEndsNearerToTheGoal` | 繞過很長的牆時，每次停下都比出發時離目標更近，最多三次就走到 |
| `towardWhatIsNotLoadedItLeadsAsNearAsIsKnown` | 走到已載入範圍的邊緣，有沒有填高度都一樣，但不超過 64 格；已經在邊緣時就沒有路 |
| `whereNobodyKnowsTheWayItEndsAtTheLastPlaceToStop` | 邊緣上都是會傷人的東西時，停在它前面 |
| `whoCannotGetOutOrHasNoShoreHearsThat` | 在封閉的坑裡或大海中時，原因和目標很近時一樣 |
| `atTheSearchLimitOnlyAFarGoalIsApproached` | 搜尋到了上限時，會往很遠的目標靠近，64 格以內的則不會 |
| `whatIsKnownToHaveNoWayIsNotApproached` | 所有位置都試過時，不管目標多遠，都是沒有路 |
| `theWayEndsBeforeAPlaceWhereASlipKills` | 走到熔岩旁邊或深谷邊緣的格子時，停在前一格並說明原因；再一次就拒絕，填 `anyway` 才走到。已經在那裡的人不動 |
| `aPlaceWhereASlipOnlyHurtsIsAGoalLikeAnyOther` | 摔下去只會受傷的邊緣，照常走過去 |
| `onALongBridgeACallEndsOnlyWhenItIsTo` | 超過 64 格的窄橋，一次走到另一頭；填 `anyway` 時會停在橋上，提示也會說再帶一次 |
| `nobodyIsLedToTheEdgeOfTheVoidWhereNoWayGoesOn` | 目標在虛空另一邊時，停在島的邊緣前一格；從那裡就沒有路，錯誤會說最近的位置旁邊是什麼 |
| `aDoorThatStaysClosedOnTheWayThereIsNamed` | 往還沒載入的目標走時，不會打開上面有火把的門，錯誤會寫出是哪扇門 |
| `aFireThatIsOutByThenKeepsNobodyFromStoppingThere` | 起火的格子和它正後方可以停，因為那時火已經熄了；還會繼續燒的火前面則不停 |

## JourneyTest

玩家下一步做什麼，以及哪些門還開著、哪些方塊還留著。

| 測試 | 檢查什麼 |
|---|---|
| `withoutADoorItIsOneWalk` | 沒有門時，一次走到底 |
| `onAPartOfTheWayTheReplySaysHowMuchIsLeftAndHowToGoOn` | 走完一段時，回傳會有 `left`，提示是再呼叫一次 |
| `opensADoorAndClosesItFromTheFirstPlaceBehindIt` | 走到門前、開門、穿過去、關門，再繼續走 |
| `leavesADoorThatSomebodyElseHasOpened` | 走到時已經打開的門不會去關，錯誤也不會提到 |
| `waitsForAPressurePlateAndLeavesTheDoorToIt` | 玩家在壓力板上等門打開，過了之後不去關 |
| `tellsOfADoorThatDoesNotOpenFromTheOtherSide` | 門後沒有壓力板的鐵門，過了之後會寫在回傳內容和錯誤裡 |
| `inTheDoorwayTheOtherSideIsStillToCome` | 玩家還在門口時，錯誤還不會提到它 |
| `looksForAnotherWayWhenAPressurePlateDoesNotOpenTheDoor` | 等 3 秒（每扇門重新算）之後當成沒打開的門，錯誤會說明原因 |
| `closesTheFirstDoorBeforeItOpensTheSecond` | 兩扇門中間有一格時，先關第一扇再開第二扇 |
| `withoutAPlaceBetweenTwoDoorsItClosesBothBehindTheSecond` | 兩扇門緊接著時，在第一扇的門口開第二扇，過去之後兩扇都關 |
| `aroundTheLeafItClosesTheDoorBehindItAndGoesBackIntoTheDoorway` | 玩家先在門後把門關上，才走回門口；回程則在那裡開門 |
| `fromTheDoorwayOfAnIronDoorItGoesBackOntoThePlate` | 從門口退到壓力板上，等門打開，再穿過門 |
| `looksForAnotherWayWhenADoorDoesNotOpen` | 門沒打開時，從玩家所在的位置換一條路 |
| `aDoorThatIsOpenAlthoughItWentWrongIsThePlayersToClose` | 開門出了問題、但門是開的，玩家會把它關上 |
| `onAnotherWayItClosesTheDoorOnceThePlayerIsOutOfItsDoorway` | 換路之前打開的門，離開門口後的第一格就會關 |
| `tellsOfADoorThatDidNotCloseAndGoesOn` | 關不上的門會寫在回傳內容和錯誤裡，並繼續走 |
| `namesEachDoorThatIsLeftOpen` | 有好幾扇時全都會寫出來，包括還沒去關的，但不包括現在已經關上的 |
| `aDoorThatIsClosedAllTheSameIsNotLeftOpen` | 關門出了問題、但門是關的，就不提 |
| `aDoorThatSomebodyElseHasClosedSinceIsNotLeftOpen` | 玩家看到已經關上的門，回傳內容和錯誤都不會提到；其他的照樣寫出來 |
| `aDoorThatItClosesLaterIsNoLongerLeftOpen` | 之後又開過並關上的門，不再提到 |
| `showsTheWholeWayAlsoInFrontOfADoor` | 顯示的路線會一直到門後面，也會說走了全部的多少 |
| `showsWhereTheySprintBetweenTheDoors` | 顯示的路線會說，在現在走的這一段裡，玩家正衝刺到哪一格 |
| `looksForAnotherWayWhenDragonsBreathComesOntoTheRestOfIt` | 龍之吐息來到下一扇門之前還沒走的路上時，要重新找路；在玩家後面或那扇門後面時不用 |
| `looksForAnotherWayWhenTheyDoNotGetBackAfterSteppingAside` | 玩家閃開後還沒走到下一步，路就走不下去時，要重新找路；走到之後，或已經改走新找的路時不用 |
| `looksForAnotherWayWhenTheyHaveSteppedAsideBeforeTheWalk` | 還沒開始走，或正在開門時閃開，也一樣；之後又走了一段就不用 |
| `hasTimeForOtherWaysOnlyWhenThereIsADoor` | 最多要多少 tick：每一步需要的時間；路上有門時，就是一次呼叫最多能用的時間 |
| `takesNoLongerThanACallMayOnALongWay` | 沒有門但路很長時，也不會超過一次呼叫最多能用的時間 |
| `whenTheTimeIsUpItSaysWhichDoorsDidNotOpenAndHowToGoOn` | 時間到時的錯誤會寫出玩家在哪裡、哪些門沒打開，以及怎麼繼續走 |
| `stopsAtTheFootOfAWallToClimbItAndGoesOnFromTheTop` | 走到牆腳、爬上去、再從牆頂繼續走；有牆要爬時，時間上限就是一次呼叫的上限 |
| `looksForAnotherWayWhenThePlayerDoesNotGetUp` | 沒爬上去時，從玩家的位置改走別的路 |
| `tellsOfTheBlocksThatAreStillThere` | 拆不掉的方塊會寫在回傳內容和錯誤裡 |
| `closesADoorBeforeItClimbs` | 牆前面有門時，先把門關上再爬 |
| `putsOutAFireFromThePlaceBeforeIt` | 走到火前面、打熄、繼續走；火在這期間自己熄了也一樣 |
| `opensAndClosesTheDoorBeforeItPutsOutTheFireBehindIt` | 火在門後兩格時，先開門、關門，再打熄 |
| `looksForAnotherWayWhenAFireIsNotPutOut` | 打了還在燒時，下一條路線會繞過它 |
| `looksAgainWhenAFireComesOntoTheRestOfTheWalk` | 還沒走的路上，腳或頭的高度起火時，在下一條路線上打熄它；在玩家背後的不影響 |
| `hasTimeForOtherWaysWhenThereIsAFire` | 路線上有火時，這次呼叫可以用完全部的時間 |
| `onTheWayItCanEndUnlessADoorIsStillToBeClosed` | 半路上可以停下，但打開的門還沒關好時不行；回傳會說還剩多少、怎麼接著走 |

## LeftoversTest

回傳怎麼寫出打鬥時還開著的門，以及為了爬牆墊的方塊。

| 測試 | 檢查什麼 |
|---|---|
| `aReplyNamesThemInItsFirstLine` | 回傳把它們寫在第一行最後，不管有一行還是好幾行 |
| `anErrorNamesThemInItsReason` | 錯誤把它們寫在原因最後，提示之前 |
| `withoutAnyAReplyStaysAsItIs` | 沒有這些時，回傳和錯誤都不變 |

## ApproachTest

一次呼叫怎麼把玩家帶到搆得到的地方，以及回傳怎麼說明。

| 測試 | 檢查什麼 |
|---|---|
| `allWalksOfACallTogetherHaveOneLimit` | 下一次還能走幾格，數字大到極限時也算得對 |
| `aCallSetsOutThreeTimes` | 走過三次就不再出發 |
| `afterAMobThatWalksAwayLaterItSetsOutAsOftenAgain` | 到了以後可以再走三次，但總格數的上限不變 |
| `theReplyOfWhoDidNotWalkStaysAsItIs` | 沒有走路時，回傳什麼都不加 |
| `theReplySaysWhereThePlayerHasWalkedTo` | 走過以後，第一行有 `you`；出錯時寫在原因裡 |
| `whoHasOnlyComeDownToTheGroundIsSomewhereElseToo` | 原本在空中、只是降落的玩家也會寫出來，而且還能走的格數沒有減少 |
| `whatSaysSoAlreadyDoesNotSayItTwice` | 本來就有 `you` 的回傳不會再加一次；引號裡的文字有同樣的字不算 |
| `whereTheDeadAreIsOfNoUse` | 玩家死亡時什麼都不加 |
| `theDoorsThatStayOpenAreTold` | 路上沒關的門，以及從後面打不開的門，會寫在回傳和錯誤裡 |
| `saysHowFarItIsWhenThatIsTooMuch` | 路太長時的原因，寫出多長和上限 |
| `namesThePlaceWhereItWorksWhenTheWayThereIsTooLong` | 只是要繞的路太長時，原因和提示會寫出那個位置 |
| `whereNothingElseHelpsTheNextStepIsThatOfTheTool` | 附近哪裡都不行時，提示維持工具自己的 |
| `withoutAWayTheNextStepIsGoto` | 沒有路時的原因，提示是用 `goto` 走過去 |
| `saysWhatElseIsInTheWayThere` | 在附近任何位置都被東西擋住時的原因和提示 |
| `saysWhyThePlayerCannotWalk` | 玩家騎著東西時的原因 |
| `whatEndsTheWalkSaysThatNothingIsDone` | 走到一半被打斷時，代碼和提示不變，並說明其他什麼都還沒做 |
| `whatEndsALaterWalkSaysWhatWasDoneBefore` | 走這一段之前已經做了什麼的話，改成說那些 |
