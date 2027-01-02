# 蓋建築（`core/building`）

## BlueprintTest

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

## AlikeTest

哪些方塊可以當成想要的那一種。

| 測試 | 檢查什麼 |
|---|---|
| `anItemDoesForItself` | 石頭就是石頭 |
| `dirtAndGrassDoForEachOther` | 泥土和草地算同一種，身上的和放好的都是 |
| `theBlockIsThereWithTheIdOfTheBlockOrOfItsItem` | 寫 `torch` 時牆上的火把也算；寫 `wall_torch` 時地上的火把不算 |
| `whatIsAskedForOfHowItStandsHasToBeSo` | 朝另一邊的階梯不算 |
| `theOtherHalfOfADoorIsNotTheDoor` | 門的上半和床頭都不算是那個方塊 |
| `aPlantThatHasGrownOnIsTheOneThatWasPlaced` | 藤蔓和海帶下面幾節，算是當初放的那一種 |
| `bambooIsThereFromWhenItIsPlanted` | 竹筍可以當竹子，反過來也行；竹塊不行 |

## NeedTest

一個設計要用多少方塊。

| 測試 | 檢查什麼 |
|---|---|
| `eachKindIsCountedWithWhatIsLeftAndCarried` | 依照放置的順序 |
| `whatTheSameItemPlacesIsOneKind` | 地上和牆上的火把一起算 |
| `dirtAndGrassAreOneKind` | 都算成泥土，要用的和身上的都是 |
| `twoSlabsInOnePlaceAreTwo` | 疊在同一格的兩塊半磚算 2 塊，已經放了一塊時還缺 1 塊 |
| `whatIsThereAndOnlyToBeSetIsLeftButTakesNoItem` | 只差延遲還沒設定的中繼器算是還沒完成，但不用再多準備一個 |
| `onlyWhatIsNotCarriedIsMissing` | 還沒放的減掉身上的，不會少於零 |
| `whatTheDesignStillTakesIsNotToSpare` | 多帶的才算有剩；設計用不到的種類，全部都算 |
| `ofDirtAndGrassTogetherTheRestIsToSpare` | 泥土和草地可以互相代替，所以兩種加起來多的才算有剩 |

## FillCommandsTest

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
| `onlyWhatIsChosenComes` | 沒有選到的格子不管那裡有什麼，都不在任何指令裡 |
| `theRestComesNextInTheOrderOfTheDesign` | 每次都從上次停的地方接下去，最後一次什麼都沒有 |
| `whatIsThereByNowIsLeftOutOfTheRest` | 上次放不下的範圍，輪到它時會再看一次，已經不需要方塊的那一格會把它拆開 |
| `noPlaceIsAskedAgainForEachCall` | 500 個範圍的棋盤，每次十個：每一格最多問兩次，不是每次都問 |
| `aBlockIsTakenAwayWithAir` | 收掉墊腳方塊的指令 |

## LargeChestsTest

設計裡哪些箱子會合成大箱子的兩半。

| 測試 | 檢查什麼 |
|---|---|
| `twoSideBySideBecomeOneWhicheverWayTheyFace` | 朝四個方向時，兩個裡哪一個是左半 |
| `ofARowEachTwoBecomeOneAndTheLastStaysAlone` | 一排三個，朝兩種方向；一排四個 |
| `whatDoesNotStandSideBySideStaysAlone` | 一前一後、一上一下、朝不同邊、不同種類，或不知道朝哪邊的，都不合 |
| `whatTheDesignSaysCounts` | 寫了 `type=single` 的，左右兩邊都不合；已經屬於別的箱子的一半，也不會再跟其他的合 |
| `aChestBecomesTheHalfThatIsMissingBesideOneThatIsSaidToBeAHalf` | 會跟寫了是一半的那個合，不跟另一邊的合 |

## HoldTest

設計裡哪些方塊有東西可以靠著放。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockOnAnyOfTheSixSidesHoldsAPlace` | 四周和上下都算；隔著邊角或更遠的不算 |
| `aRowBeginsWhereItIsHeld` | 一整排裡哪一塊要先放，不管順序 |
| `eachBelongsToTheNearestBeginning` | 兩頭都有東西可靠的一排 |
| `whatIsPartedFromThemFloats` | 中間隔著空格的沒有起點，連在它上面的也一樣 |
| `whatIsPlacedInARingAgainstTheNextOneIsNeverHeld` | 四塊互相等、另一塊等著它們；四塊裡只要有一塊有東西可靠，全部就都有 |
| `whatWaitsForARowThatIsHeldAtItsEndIsHeldInTheEnd` | 一排的最後一塊有東西可靠時不需要別的；只有錯的那一頭可靠時，其他的永遠等不到 |
| `nobodyWaitsForALampThatNeedsThemFirst` | 整片天花板都在等燈時，燈不會比天花板先放；有別的方塊一路接到掛燈的那塊時就可以 |
| `theRowDoesNotLeadOverTheBlockItself` | 方塊不能當作自己要靠的那塊的支撐 |
| `aRowOfHelperBlocksLeadsAroundACorner` | 墊到柱子頂端那一格的旁邊；不能超過長度、每一格都要空著、起點要有東西可靠 |
| `aRowIsAsShortAsPossibleAndLeavesThePlaceFree` | 一塊就夠時只放一塊，而且不會占用那一格本身 |

## InVainTest

玩家為了哪些方塊白跑過哪些地方。

| 測試 | 檢查什麼 |
|---|---|
| `holdsForThatBlockFromThatPlaceOnly` | 換一塊方塊、或站高一格都不算 |
| `isForgottenWhenABlockInReachChanges` | 從那裡碰不到的方塊變了不算 |
| `canBeForgottenAsAWhole` | 一次忘掉所有地方 |

## PartTest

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

## AirTest

玩家的眼睛能不能和某一格在同一個空間裡。

| 測試 | 檢查什麼 |
|---|---|
| `itLeadsToWhereThePlayerHasTheirEyes` | 從房間中間到角落，以及那一格本身 |
| `itLeadsOutOfNoClosedRoom` | 牆上有缺口才通得出去 |
| `aSideThatIsShutFromWithinShutsAsWell` | 那一格自己的一面，例如半磚的 |
| `whatIsKnownIsNotAskedAgain` | 問一個房間裡的每一格時，每格只看一次 |
| `aPlaceBesideOneFromWhichItLeadsIsNotSearchedToTheEnd` | 知道一格的答案後，找下一格就比較快 |
| `aHallThatIsTooLargeCountsAsOneWithAWayOut` | 超過上限時，什麼都不排除 |

## NearbyTest

很多固定不變的地方，以及其中哪些在一塊方塊附近。

| 測試 | 檢查什麼 |
|---|---|
| `noneIsLeftOutBetweenTwoCorners` | 對四周的每一組角落，找到的剛好就是夾在中間的那些；很遠的外面則一個都沒有 |
| `theyStayInTheirOrder` | 順序和原本給的一樣 |
| `theyAreTheSameInAnotherOrder` | 裝著同樣的地方就算相等，少一個就不算 |
| `theyStayAsTheyAre` | 沒給的地方不會有，之後也不會多出來 |

## ReachTest

玩家在一個世界裡走路和墊高能到哪裡，以及放上或拿走方塊之後怎麼變。

| 測試 | 檢查什麼 |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | 在 30 個隨機世界裡各放上或拿走方塊 60 次，結果都和把整棟建築重看一遍一樣；從別的地方出發、只是設想放上幾塊，或玩家被關住時也一樣。進不去的房間也是如此 |
| `onlyOverAPillarThePlayerGetsOntoARoof` | 輔助方塊夠多才上得去，墊高的那一格被擋住就上不去 |
| `onlyWhereAPlaceHasComeTheyHaveGrown` | 方塊上面新的那一格算新的，放了半磚的那一格也算，旁邊的地面不算 |
| `noPillarLeadsToADoorway` | 沒有人會從墊高的方塊踏進門口 |
| `noPillarLeadsToWhatIsNotAtTheBuilding` | 在建築的上方、下方和旁邊，只有從那裡出發的人才到得了 |
| `whoeverIsClosedInGetsToWhatIsThere` | 在沒有出路的房間裡，整個房間都到得了 |
| `aRoomUnderTheOpenSkyIsNotClosed` | 沒有門的小屋是進不去的房間；拿掉屋頂就不是，上方高處有一塊方塊時又算 |
| `aClosedRoomIsLookedAtAgainOnlyWhereSomethingHasChanged` | 兩間進不去的房間裡，放了地毯的那一格算新的，另一間的那一格不算；之後再問一次，沒有新的 |
| `aCaveThatTheBuildingClosesIsClosed` | 地板蓋住通往洞穴的階梯之後，整個洞穴都算進不去的房間 |
| `whoeverGetsAwayFromSomewhereIsNotElsewhere` | 可能在兩間關著的房間裡時，打開其中一間就只算那一間；再關起來又兩間都算 |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | 在 32 層的塔裡放一塊，要看的方塊數和 8 層的完全一樣，連同找進不去的房間要看的；放在牆頂時會隨底下的牆高增加，因為原本站在那裡的人現在到了牆頂 |
| `whoeverBeginsFarAwayTakesNoLongerBecauseTheTowerIsHigh` | 從塔的周圍以外的地方出發時，要看的方塊數，32 層樓和 8 層樓完全一樣 |

## FootingTest

建築裡外站得住的地方；方塊放上、拿掉時，這些地方會一直記著。

| 測試 | 檢查什麼 |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | 在 20 個隨機世界裡放上、拿掉方塊、半磚、柵欄和門，找到的地方和順序，都和每一格重看一遍一樣 |
| `whenNobodyKnowsWhatHasChangedAllIsLookedAtAgain` | 有東西變了但沒人知道在哪裡時，之後找到的仍然是對的 |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | 在 32 層樓的塔頂放一塊，要看的方塊數和在 8 層樓的塔頂完全一樣 |

## TurnsTest

輪到建築的每一層時，玩家能到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | 蓋 8 棟隨機建築，中間有漏掉的方塊和輔助方塊，每一層能到的地方和當時的世界，都和把底下還有東西沒放的每一層重看一遍一樣；方塊封住一條路時也一樣 |
| `withHigherPillarsTheyGetFartherUp` | 輔助方塊比上次多時，就上得了柱子 |
| `whatIsThereAndStillToBeSetIsSetByTheTurnOfTheNextLayer` | 已經在那裡、但還要再調整的方塊，例如開著的活板門，要輪到上面那一層時才站得上去 |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | 塔的最底層還缺一個方塊時，在塔頂放一塊，對各層當時的世界要問的次數，32 層樓和 8 層樓完全一樣 |
| `eachLayerThatIsStillMissingSomethingTakesAsMuchMore` | 每層樓都還有東西沒放時，多 8 層樓要多問的次數完全一樣，不管塔原本是 8 層還是 16 層；平均每層也不比在其他都蓋完的塔上放一塊更多 |

## WaysInTest

玩家從外面進得去哪裡，每次都從上次看到的接著算。

| 測試 | 檢查什麼 |
|---|---|
| `theyAreTheSamePlacesWhichChangeWithTheWorld` | 補上缺口後，後面就到不了；改從後面出發，到得了的就換成那一邊 |
| `aRoofBehindAClosedGapIsOverAClosedRoom` | 屋頂底下的那一格是進不去的房間，缺口重新打開後就不是 |
| `withHigherPillarsTheyAreLookedForAnew` | 輔助方塊比上次多就上得了柱子，變少就上不去 |
| `whatComesIsAskedForWithoutWaitingForIt` | 先問一塊放下去會封住什麼，問完之後什麼都沒變 |
| `whatIsReachedOverAPillarStaysSoWhenAWayIsClosed` | 還沒放的柱子，頂上要墊輔助方塊才上得去；別處的缺口被封住後，那裡仍然算到得了 |

## DirectionsTest

設計沒寫方塊朝哪邊時，`build` 怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `withoutSuchBlocksNothingIsRefused` | 沒有這種方塊就沒有錯誤 |
| `eachBlockIsNamedWithWhatItsDirectionMeans` | 一次全部寫出來，每種都有屬性、意思、可以寫的值和平常的值 |
| `blocksForWhichTheSameIsToBeSaidAreToldTogether` | 兩種階梯一句，箱子和熔爐一句 |
| `whatFacingMeansGoesByTheKindOfBlock` | 地板門、門、床、柵欄門、紅石中繼器、紅石比較器、合成器，其他的則是正面或尖端 |

## BuildRulesTest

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
| `eachReasonHasANextStep` | 擋住的、會掉下來的、搆不到的（包括在漏斗旁邊的）、四周沒有東西的，各有自己的說明；其他原因用一般的提示 |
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

## AimTest

往哪些方向看時，方塊的擺法會一樣，這些方向就只要問遊戲一次。

| 測試 | 檢查什麼 |
|---|---|
| `theHorizonHasSixteenPartsFromTheSouthTowardTheWest` | 南是 0、西 4、北 8、東 12，稍微偏一點還是同一份 |
| `howFarSomethingIsDoesNotMatter` | 同一個方向，看近的和看遠的都一樣 |
| `theOtherSideAndTheLongerWayMatter` | 往上看和往下看不同；上下差得比左右多時也不同 |

## ClicksTest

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

## StandChoiceTest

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
| `aPillarGoesWhereItGetsAtTheMostForItsTime` | 拆方塊時，柱子立在能拆到更多的地方，除非那裡很遠 |
| `aHigherOneHasToBeWorthIt` | 多拆到的方塊夠多，柱子才疊得更高 |
| `whoIsAtWorkSoonerOnFootNeedsNone` | 走到不用柱子的地方一樣快時就不立柱子，不管從柱子上能拆到多少 |
| `theSearchTellsHowSoonThePlayerIsAtWork` | 走過去、開始動手和疊墊腳方塊總共要多少時間 |
| `withoutTimeItLooksAtOnePlaceEachTime` | 可以分段找，找到的地方一樣 |

## StretchTest

建築的哪一部分要先蓋完，才換下一處。

| 測試 | 檢查什麼 |
|---|---|
| `whatHangsTogetherIsOneStretchAlsoOverACorner` | 面、邊或角相碰的方塊算同一處 |
| `whatStandsApartIsNot` | 中間有空隙的不算 |
| `aLongWallIsPartedOnEachSide` | 長牆往兩邊各只算到 16 格 |
| `aDeepWallIsPartedToo` | 另一個方向也一樣 |
| `allPlacesAreInOnePartEach` | 所有位置分成一處一處，連在一起的算同一處，每個位置只屬於一處 |
| `aWallThatIsLongerThanOnePartHasSeveral` | 48 塊長的牆分成三處，一塊都不漏 |
| `farIsWhereItWouldNotGoOnWhateverTheHeight` | 往旁邊超過 16 格才算遠，高度差不算 |
| `aHighPierIsOneStretchFromTheGroundToItsTop` | 橋墩不管多高，整座都算在內 |
| `theWorldAroundABlockEndsWhereItsStretchWould` | 找近路時，離那一塊超過 16 格的地方不算在內 |
| `itBeginsWithTheFirstBlockWhateverThatIs` | 第一塊一定算在內，就算旁邊什麼都沒有 |

## VicinityTest

哪些地方離要處理的方塊夠近，值得仔細看。

| 測試 | 檢查什麼 |
|---|---|
| `wherePlayersReachABlockIsNeverLeftOut` | 不管方塊在哪裡，手搆得到它的地方全都算進去 |
| `whatIsFarFromAllOfThemIsLeftOut` | 離所有方塊都遠的地方不算 |

## SpillTest

收回墊腳方塊時掉出來的東西，會不會掉到漏斗上。

| 測試 | 檢查什麼 |
|---|---|
| `itFallsIntoAHopperBesideTheBlockBelow` | 四邊、轉角和很下面的漏斗都會 |
| `whatIsUnderTheBlockTakesItAtOnce` | 正下方的漏斗會吸走 |
| `theRimOfOneAsHighKeepsItOut` | 跟方塊一樣高或更高的漏斗不會 |
| `aFullBlockOverTheHopperKeepsItOut` | 上面蓋著的漏斗吸不到 |
| `whatDoesNotFillThePlaceOverTheHopperKeepsItOutOnlyWhereItGetsNoFartherByThen` | 漏斗上面是泥巴時，躺在泥巴上的還是會被吸走；但從旁邊過來時，要還沒掉到低於泥巴的頂面才到得了 |
| `whatLiesOnSomethingFallsNoFarther` | 有地板或半磚地板擋著，就掉不進很下面的漏斗 |
| `aWallAllAroundKeepsItOut` | 穿不過整塊方塊 |
| `itGetsUnderAWallThatHangsBesideIt` | 旁邊的牆底下是空的時，會掉進牆後面的漏斗；漏斗上面隔著地板就不會 |
| `theDeeperItFallsTheFartherItGets` | 掉多深時能往旁邊飛幾格 |

## WaysDownTest

蓋到一半被打斷的玩家，怎麼從建築上下來。

| 測試 | 檢查什麼 |
|---|---|
| `whoStandsOnAPillarGetsDownOverIt` | 玩家腳下的墊腳方塊，重新算成一根柱子 |
| `whoIsOnTheRoofGetsDownOverThePillarBesideIt` | 玩家站在屋頂上時，旁邊那根也算 |
| `fromTheGroundNoneIsAWayDown` | 人在地上時，柱子和其他墊腳方塊一樣收掉 |
| `whoCouldJumpDownGetsDownOverItAllTheSame` | 摔下去不會受傷的玩家也從柱子上下來，因為站在地上搆不到高處的方塊 |
| `whoGetsDownAndUpWithoutItNeedsNone` | 旁邊有樓梯可以上下時，柱子和其他墊腳方塊一樣收掉 |
| `whatIsTooHighToBeTakenAwayFromItsFootGoesFromItsTopAllTheSame` | 旁邊有樓梯時，8 格高的柱子還是算，7 格高的不算 |
| `whatIsLeftOfAPillarInTheAirIsNoWayDown` | 下面沒有東西的方塊不算，沿著它下來會停在半空中 |
| `aPillarThatNobodyGetsToIsNoWayDown` | 別棟旁邊的柱子不算 |
| `whatHoldsASlabIsNoWayDown` | 上面已經放了東西的柱子，和其他墊腳方塊一樣收掉，因為玩家會留在那樣東西上下不來 |
| `thoseOnTopOfEachOtherAreToldFromTheLowestOn` | 屋頂上還有一根柱子時，兩根都算，照搭起來的順序 |

## PillarHeightsTest

要搆到一塊搆不到的方塊，玩家得墊幾塊方塊。

| 測試 | 檢查什麼 |
|---|---|
| `itTellsHowManyBlocksItTakesOnlyWhenTheyAreTooFew` | 比要用的少一塊，以及剛好夠 |
| `itIsEnoughForAllForWhichTheyAreTooFew` | 比較低的方塊也照最高的那一塊算，這樣玩家只要去拿一次 |
| `whereAPillarDoesNotHelpNoneIsAskedFor` | 太旁邊的、在天花板下面的，或沒有地方可以站的 |
| `thePlaceWithTheLowestPillarCounts` | 站在比較高的地方就少墊幾塊，不管先看哪一個地方 |
| `ofAColumnTheBlockCountsThatIsInReachFirst` | 一排裡先搆得到比較低的那一塊時，不必為了頂端墊得更高 |
| `whatIsReachedFromLowerDownIsNotLookedForAgain` | 每塊方塊只找到玩家搆得到它的高度為止 |

## WaysOutTest

建築留下哪些通路。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockInTheOnlyGapPartsTheTwoSides` | 放在腳的高度或頭的高度都會隔開兩邊 |
| `aBlockThatOneCanWalkAroundPartsNothing` | 空地上，或還有另一個缺口時，不會隔開 |
| `theWayAroundCanBeAsLongAsALargeBuildingIsWide` | 牆的遠端有缺口就算繞得過去，不管離多遠 |
| `aBlockPartsNothingThatWasNotOneBefore` | 玩家本來就只到得了其中一邊，或兩邊都到不了 |
| `whereThePlayerGetsToLessThanTwoOfThemNothingIsLookedFor` | 方塊旁邊玩家到得了的位置只有一格或一格都沒有時，只會看緊鄰的方塊，所以房間再大，要看的也一樣多 |
| `toPartASmallRoomTakesNoLongerBesideALargeField` | 補上小房間最後的缺口時，旁邊的空地寬約 4 倍，要看的方塊數也完全一樣 |
| `ofABlockInTwoPlacesBothAreInTheWay` | 門和床的任何一半都會擋住通路 |
| `aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow` | 挖掉通往岩石的最後一階，上下就會隔開；還有另一階、只是挖出一格凹洞，或根本沒有岩石時不會 |
| `aBlockOverTheHeadOfWhoeverJumpsFromASlabPartsAboveFromBelow` | 踩兩塊半磚往上跳時，頭會到比較低那塊上方三格：方塊放在那裡，岩石和地面就隔開了，在岩石上的人也下不到地面；再高一格就不會 |
| `whereAStepDoesNotLeadBackItIsTheSameWhereverTheFieldIs` | 田出得來，但沒有人會往下跳進去：在八個位置上，擋住進田或出田的路都算把田和旁邊的方塊隔開，兩條都沒擋住的方塊不算 |
| `whatDoesNotCountIsAWayAllTheSame` | 蓋到一半的牆上有台階，台階本身不列入，但把它封起來一樣會隔開平台和地面；只剩地面時不算隔開，本來就走不到的地方也不算 |
| `aDoorwayIsAWayOnlyForWhoComesFromTheRightSide` | 門口旁邊有一格，另一條通往那裡的路被方塊封起來時，如果打開的門板會擋路，那一格就跟外面隔開了；門板轉到另一側時不算隔開 |
| `itIsWhatALookFromEachPlaceTells` | 在 400 個有半磚、田和柵欄的隨機世界裡，從每一格各看一遍，只要有一格原本走得到、放了方塊後走不到，就算隔開，結果都一樣 |
| `theWorldHasTheBlockInItsPlaceAlone` | 世界的其他地方維持不變 |
| `whoeverGetsNoFartherThanTheBuildingIsClosedIn` | 在沒有門的房間裡算被關住；只要有一格在建築外面就不算，不管在哪一側 |
| `whoeverIsInTheSmallerPartIsClosedIn` | 牆封起來後，在比較小的那一邊算被關住；兩邊一樣大時不算 |
| `whoeverDoesNotStandIsNot` | 在游泳或在空中的玩家哪裡都走不到，但不算關在裡面 |
| `whoeverGetsFartherThanTheSearchIsNot` | 走得到的地方比會看的還多，就算有出路 |
| `whoTakesABridgeAwayCutsOffWhatIsBehindIt` | 拆掉一塊之後，旁邊哪些地方再也走不到；分別從橋上和從岸上看 |
| `aLongWayRoundIsNoneToTheRestOfABridge` | 在長橋中間拆掉一塊，就算能從一頭的樓梯下去、再從另一頭上來，也算切斷了剩下的部分；最後一塊不算，短的橋不算，本來就沒有近路上得去的人也不算 |

## WorkProgressTest

一次呼叫什麼時候不再開始放下一塊。

| 測試 | 檢查什麼 |
|---|---|
| `itGoesOnWhileNothingStopsIt` | 一開始沒有停下的理由 |
| `theLastTickIsTold` | 全部都要結束的那一刻會說出來 |
| `noBlockIsBegunLate` | 2 分鐘後不再開始放 |
| `whatWouldTakeTooLongEndsTheCall` | 剩下的時間不夠做的事不會開始，之後的也不會 |
| `whatIsHalfDoneIsFinishedWhenTheTimeIsUp` | 不再開始新的之後，做到一半的還是有時間做完，直到呼叫真的結束 |
| `severalFailuresInARowEndIt` | 在同一個地方連續失敗三次就停下 |
| `aBlockThatWorksMakesUpForThem` | 中間成功一次就重新算 |
| `failuresFarApartAreNoRow` | 相隔超過 5 格的失敗不會加在一起，左右和高低都一樣 |
| `whatStopsOnlyThisWorkIsToldFirst` | 先說沒有方塊了，再說失敗，最後才說時間到 |
| `aPostponedPlaceComesAgainLater` | 有生物擋住的位置 5 秒後再試，其他的不受影響 |
| `aPlaceIsPostponedOnlySoOftenAndThatIsNoFailure` | 第三次就放棄，但不會讓呼叫結束 |
| `whenSomethingHasHappenedWhatIsHalfDoneIsFinished` | 該收尾時以 `event` 停下，還有時間把做到一半的做完 |

## BlockLinesTest

列出留下的方塊。

| 測試 | 檢查什麼 |
|---|---|
| `thereIsALineForEachKindAndReason` | 同一種方塊、同樣的原因寫在同一行 |
| `aLongLineIsCutAndSaysSo` | 最多列 6 個範圍，由下往上；還有更多時會寫 `cut=true` |

## BuildReportTest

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

## LevelAreaTest

`level_ground` 在哪裡做事。

| 測試 | 檢查什麼 |
|---|---|
| `bothCornersBelongToItAndTheFloorDoesNotCountAsHeight` | 兩個角落的先後不拘；地板在 63 時，往上三層是 64 到 66 |
| `whatIsAboveTheFloorGetsFree` | 從一個角落到另一個角落都算，地板和外面的不算 |
| `anAreaThatIsTooLongIsRefused` | 可以到 32 乘 32，任何一邊多一格就拒絕 |
| `aHeightOfNothingOrTooMuchIsRefused` | 1 到 32 格 |
| `moreThanTheLimitCannotBeLeft` | 還要挖和放的最多 4,000 塊，多一塊就拒絕 |

## DigOrderTest

挖很多方塊時的先後順序，以及站在哪裡挖。

| 測試 | 檢查什麼 |
|---|---|
| `nothingIsDugUnderThePlayerNorDeeperThanAStep` | 不挖腳下那一塊，也不挖比它低的 |
| `theHighestLayersComeFirst` | 剩下的最高一層和它下面 5 層一起挖 |
| `theHighestBlockComesFirstAndThenTheNearest` | 搆得到的方塊的先後順序 |

## ColumnsTest

一塊疊一塊、都還沒挖的方塊有多高。

| 測試 | 檢查什麼 |
|---|---|
| `aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow` | 頂端比腳高 5 格以內的可以開始挖，更高的不行 |
| `whatIsAboveAGapIsNoPartOfTheColumn` | 中間隔著空格時，上面的太高，下面的還是可以開始挖 |
| `aBlockCarriesTheOneRightOnTopOfIt` | 最高的那一塊，以及不必挖的，都不算 |
| `theTopOfAColumnIsItsHighestBlock` | 從最低和最高的那一塊問都一樣；不在任何一排裡的，頂端就是它自己 |
| `whatIsAboveAGapIsLeftInTheAir` | 空格上方一塊疊一塊的那幾塊，再隔一個空格的不算 |
| `itKnowsWhichBlocksAreLeft` | 哪些方塊算在內，以及還有沒有剩 |

## LevelRulesTest

`level_ground` 挖什麼、填什麼，以及為什麼有些方塊留在原地。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNaturalAboveTheFloorIsDug` | 石頭、草、花和原木；空的地方什麼都不做 |
| `whatIsNotNaturalStays` | 木板和箱子，在地板上方或地板裡都一樣 |
| `aLogThatMayBeAPartOfABuildingStays` | 當作是蓋出來的 |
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
| `whatIsOutOfReachTellsHowManyHelperBlocksItTakes` | 玩家最高能站多高，以及身上的方塊不夠時，要墊幾塊 |
| `aHoleBelowWaterTellsThatTheWaterIsInTheWay` | 池塘太寬、搆不到的池底有洞 |
| `whatIsInFrontOfABlockIsNamed` | 不會離開的畫，以及一直沒走開的生物 |
| `theNextStepFitsTheReason` | 每種原因有自己的下一步；其他原因用一般的提示 |

## DugItemsTest

挖天然方塊會得到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatAlwaysDropsTheSameIsKnown` | 石頭掉鵝卵石、草地掉泥土、鐵礦掉生鐵，沙子和原木掉自己 |
| `whatDropsNowThisAndNowThatIsNot` | 礫石、黏土、樹葉、草和花 |
| `whatSomebodyHasPlacedDropsTheItemThatPlacesIt` | `wall_torch` 掉火把；書架和種了東西的花盆不確定會掉什麼 |
| `glassAndTheLightOfAPortalDropNothing` | 各種顏色的玻璃、玻璃片、蛋糕和傳送門的光都不掉東西，`tinted_glass` 會掉 |
| `whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes` | 掉落物躺了一次呼叫那麼久就先撿，還沒那麼久的不先撿 |
| `someBlocksDropMoreThanOne` | 雙層半磚掉兩個，蠟燭和海鞘有幾個就掉幾個 |

## LevelReportTest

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

## TearListTest

`tear_down` 要拆什麼。

| 測試 | 檢查什麼 |
|---|---|
| `linesForTheSamePlaceAddUp` | 兩種方塊各用一個方框圍住整棟房子：兩種都可以拆，其他種類和框外的不拆 |
| `oneBoxAroundAWholeHouseForEachOfItsKindsIsNotTooLarge` | 9 行都寫同一個 4,000 格的範圍，只算一次 |
| `moreDifferentPlacesThanCanBeLookedAtAreRefused` | 不同的位置最多 32,768 格，多一格就拒絕 |
| `aBlockIsNamedByItsItemAsWellAndHoweverItStands` | 寫 `torch` 也包含 `wall_torch`，不管朝哪一面；反過來則不包含 |
| `openTakesPlacesOutOfTheLinesBefore` | 寫在 `open` 後面的那一行，會重新算進它的位置 |
| `whatIsLeftOpenIsToldApartFromWhatIsOnlyNotNamed` | 用 `open` 寫的那一半門，和沒有任何一行寫到的那一半不同 |
| `aLaterLineForOneHalfTakesTheOtherOneAsWell` | `open` 之後才寫的門會拆，寫哪一半都一樣；只占一格的方塊不影響旁邊 |
| `aListThatCannotBeReadOrNamesNothingIsRefused` | 空白的文字，以及每一格都被 `open` 留空的清單 |
| `theTwoHalvesOfADoorOrABedBelongTogether` | 哪一半會跟著另一半掉，以及怎麼找到另一半 |

## TearRulesTest

寫到的方塊裡哪些會留著、為什麼，以及下一步。

| 測試 | 檢查什麼 |
|---|---|
| `whatSomebodyHasPlacedGoes` | 木板，有沒有 `natural=true` 都會拆 |
| `whatTheWorldMakesStaysUnlessTheAiSaysSo` | 泥土要有 `natural=true` 才拆 |
| `whatCanHaveSomethingInItStaysAlways` | 儲物箱，有 `natural=true` 也不拆 |
| `waterAndLavaStayAndWhatHoldsThemBack` | 水本身、含水的階梯、熔岩旁邊的木板，以及會變成水的冰 |
| `whatWouldBeWastedStays` | 沒有鎬子時的鵝卵石 |
| `theLightOfAPortalGoesOnlyWithItsFrame` | 有自己的原因，寫 `natural=true` 也一樣留著 |
| `whatTheGameDoesNotKnowStays` | 沒載入的地方 |
| `theBlockUnderTheFeetGoesOnlyWithAFloorRightBelow` | 會掉兩格，或下面是會受傷的東西時，就不挖 |
| `anIdThatIsNoBlockIsRefused` | 會寫出每一個 |
| `moreThanTheLimitCannotBeTakenDownAtOnce` | 還沒拆的最多 4,000 塊，多一塊就拒絕 |
| `whatKeepsABlockThereIsToldFirstAndWhatStaysOnPurposeLast` | 最上面那一塊的原因排在它下面的前面，再來是可能裝著東西的，天然方塊排最後 |
| `theNextStepFitsTheReason` | 每種原因有自己的下一步；其他原因用一般的提示 |

## TearReportTest

`tear_down` 的回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whenAllIsGoneItTakesOneLineAndWhatCameOfIt` | 拆了幾塊、得到什麼、地上還有什麼；沒有 `left` 也沒有 `stopped` |
| `whereNothingOfItStandsIsNoError` | `none_there=true` |
| `whatStaysOnPurposeIsToldAfterTheRest` | `left` 底下的順序、第一個原因的下一步，以及還留著的墊腳方塊 |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | 時間到或物品欄滿了時；其他情況用原因的下一步，或一般的提示 |
| `whenNothingWasBrokenItIsAnErrorWithWhatKeptTheFirst` | 第一個原因和它的方塊，或為什麼結束 |
| `anErrorTellsWhatWasDoneBeforeIt` | 暫停的錯誤會寫出拆了幾塊、還剩幾塊，以及墊腳方塊 |

## UnfinishedTest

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

## RememberedTest

有什麼可以繼續蓋。

| 測試 | 檢查什麼 |
|---|---|
| `aBuildingCanBeGoneOnWith` | 有的話，`get_status` 會有一行 |
| `withoutOneThereIsNoLine` | 沒有的話就沒有那一行，要繼續會被拒絕 |
| `oneThatCannotBeReadHasALineThatSaysSo` | 寫 `unreadable=true`，要繼續會被拒絕並說原因 |
| `itsHelperBlocksAreKnownInItsDimension` | 在別的維度或沒有記住建築時就沒有；拆掉它們時，回傳會說建築還記著 |
| `aBuildingIsStillRememberedWhenBlocksOfItWereTakenDown` | `tear_down` 的回傳會多一行，並寫出下一步；拆的是旁邊的方塊、在別的維度，或結果是錯誤時，就沒有那一行 |

## LastSeenTest

設計裡每一格最後一次看到時有什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsTooFarAwayIsAsItWasSeenLast` | 同一格先後有兩種方塊時，記得後來的那一種 |
| `whatWasNeverSeenIsUnknown` | 看過別的格子也一樣 |
| `otherPlacesThanThoseOfTheDesignAreForgotten` | 設計裡的格子留著 |

## KeptTest

回傳內容最後怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsRememberedNeedsNoWord` | 回傳內容不變 |
| `whatIsNotRememberedIsToldWithTheReason` | 成功時多一行，錯誤時寫在原因裡 |
| `whereADamagedFileIsKeptIsTold` | 寫出複製的檔案名稱 |
| `whatIsNoLongerRememberedIsTold` | 成功時自成一行，錯誤時寫在原因裡 |
