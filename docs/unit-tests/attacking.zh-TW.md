# 攻擊（`core/attacking`）

## AttackRulesTest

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
| `oneThatHitsBackButDoesNotComeIsPrey` | 會還手但沒在追玩家的，玩家會去追，前面有東西擋住時也一樣 |
| `anAnimalThatRunsAwayIsNotWaitedFor` | 被打後逃走的動物不等，而是去追 |
| `saysWhenThereIsNoneOfTheKind` | 沒有這種生物時會說明，即使有別的生物在攻擊 |
| `countsWhyNoneMayBeHit` | 全都不能打時，依原因寫出各有幾隻 |
| `anAnimalOutOfReachIsPrey` | 搆不到時，去追最近的成年動物 |
| `theOneThatWasHitIsFollowed` | 打過的比更近的優先 |
| `aYoungOneInReachIsLeftForAGrownOne` | 有成年的可以追時，不打範圍內的幼年動物 |
| `anotherOneInReachIsNot` | 範圍內有成年的就打，不去追別隻 |
| `theFightWithOneThatHitsBackIsNot` | 先打會還手的，再去追動物 |
| `oneThatThePlayerHasFoundNoWayToIsPassedOver` | 找不到路的不追，經過時也不打 |
| `whatComesIsFarAwayOrSparedIsNoPrey` | 會自己過來的、太遠的和不能打的都不追 |
| `theOneThatIsHuntedStaysPreyHoweverFarAwayItIs` | 已經在追的動物跑到 32 格外也繼續追，但不會去追一開始就這麼遠的 |
| `saysHowFarAwayOneMayBe` | 最近的一隻太遠時，不管會不會還手，原因會寫最遠可以多遠 |
| `theFightGoesOnWhileOneIsAfterThePlayer` | 殺死一隻後，附近還有生氣的或打過的，就繼續打 |
| `theFightIsOverWhenNoneIsAfterThePlayer` | 動物、沒生氣的和不能打的，不會讓戰鬥繼續 |

## FightProgressTest

什麼時候再打，什麼時候放棄。

| 測試 | 檢查什麼 |
|---|---|
| `theNextHitWaitsForTheAnswerToTheLast` | 點擊後，等生物出現受傷反應才再打 |
| `theAnswerCanComeBeforeTheNextTick` | 反應可能在下一刻就到 |
| `withoutAnAnswerItIsTriedAgain` | 一秒內沒反應就再試 |
| `severalHitsWithoutAnEffectEndIt` | 連續 3 下沒反應就停止 |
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

## WeaponTest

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

## DifficultyTest

各種難度下每一下的傷害。

| 測試 | 檢查什麼 |
|---|---|
| `aHitDependsOnTheDifficulty` | 3 點傷害從和平到困難分別是 0、2.5、3、4.5 |
| `aSmallHitIsNotRaisedWhenItIsEasy` | 簡單模式下，很小的傷害不會變得比普通高 |
| `arrowsFlyStraighterWhenItIsHarder` | 難度越高，箭射得越準 |

## MobKindTest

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
| `endermenAndBreezesFeelNoArrows` | 箭傷不到終界使者和旋風使者，但傷得到地獄幽靈 |
| `someDoNotShowThatTheyAreAfterThePlayer` | 史萊姆和女巫看不出是不是在追人；殭屍和伏守者看得出來 |
| `whatIsNoArrowHasADamageOfItsOwn` | 火球和冰球各有自己的傷害，其他的都當成箭 |
| `mostComeAsFastAsTheirSpeedSays` | 大多數生物衝過來的速度，就是移動速度寫的那樣 |
| `aSkeletonWithoutABowComesFaster` | 沒拿弓的骷髏（例如凋零骷髏）衝過來時比較快，會射箭的不算 |
| `aPolarBearComesFasterAlsoBeforeItIsAngry` | 北極熊也比較快，不管已經生氣了沒 |
| `someGetFasterWhenTheyGetAngry` | 終界使者和成年的殭屍化豬布林還沒生氣時，用牠們生氣後的速度計算 |
| `slimesAndMagmaCubesAreSlowerThanTheirSpeedSays` | 史萊姆和岩漿立方怪照實測的速度過來，比牠們的速度數字慢得多 |
| `whatShootsWithABowDoesSoMoreOftenOnHard` | 用弓的在困難難度射得比較頻繁，其他的不管難度都一樣 |
| `aWardenComesFaster` | 伏守者也是，只比衝刺的玩家慢一點點 |

## FightOddsTest

一場戰鬥大約會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsPushedAwayCostsNothing` | 殭屍和衛道士來得及推開，不會損血 |
| `aLittleResistanceDoesNotMatter` | 有些殭屍有一點抗擊退，也一樣 |
| `whatIsFastOrHardlyPushedIsKeptOffAsWell` | 生氣的終界使者很快、豬布獸不太推得動，也不會損血 |
| `whatIsFastAndReachesFarIsNotKeptOff` | 和生氣的終界使者一樣快、又搆得更遠的生物就擋不開，每 20 刻打中一下 |
| `aChargeCostsMoreWithEachWholeBlockASecond` | 用矛衝鋒時，每秒多接近一格就多痛一點，小數捨去；太慢就沒有傷害 |
| `aHitCostsWhatItDoesToWhoStandsStill` | 一下多痛，是以玩家站著、生物過來的情況算的，矛才有差別 |
| `whatIsBackBeforeTheNextHitHitsAllTheTime` | 天花板很低時，終界使者在下一次打中前就回來了，每 20 刻打中一下 |
| `withoutRoomItHitsAllTheTime` | 在階梯這種沒有空間的地方，殭屍每 20 刻打中一下 |
| `whereThereIsRoomTheyAllHitAtOnce` | 在空曠處，兩隻推不開的會同時打 |
| `whereThereIsNoRoomTheyComeOneAfterTheOther` | 沒有空間時，兩隻會一隻一隻來 |
| `onlySoManyAreKeptOff` | 最多同時擋住 4 隻，每多一隻多挨一下 |
| `archersHitOnceEachAndOnceMore` | 每個弓手射中一次，總共再多一次 |
| `aCreeperExplodesOnlyWhereThereIsNoRoomAndNotWhenTheFirstHitKillsIt` | 沒有空間時才會被苦力怕炸到，除非一下就打死 |
| `aShieldStopsAnExplosionAndWhatOneMobDoesWhereThereIsNoRoom` | 有盾時，爆炸不會損血，單獨一隻殭屍只有提早出手才會打中 |
| `behindTheShieldAHitCostsOnlyWhatStrikesTooEarly` | 放下盾來打時，只會被提早出手的打中 |
| `behindTheShieldNobodyLeavesACreeperThatTheyWouldNotSurviveWithoutIt` | 沒盾會被苦力怕炸死時，有盾就留下來打 |
| `archersDoNotMakeTheOthersCostMore` | 弓手不算在要擋在外面的裡面 |
| `theMoreMobsStrikeTheFewerGapsThereAreForAHit` | 三隻以內總找得到放下盾來打的空檔，越多隻越難找 |
| `howLikelyThereIsNoGap` | 有幾隻時，沒有空檔的機會各是多少 |
| `whatStrikesWithoutAPauseStrikesTheOneWhoHitsIt` | 像史萊姆這樣一直在攻擊的，每打牠一下就挨一下 |
| `whatStrikesSeldomCostsLess` | 每 40 刻才攻擊一次的，損血是每 20 刻一次的一半 |
| `aHitIsWorthWhatItSaves` | 打中一下的價值，是之後的戰鬥少損失多少血，不算箭 |
| `aHitSavesWhatAllThatAreLeftDoMeanwhile` | 有好幾隻時，打中一下省下牠和排在牠後面的在下一次打中前造成的損失；打死牠的那一下，還省下打前面那幾隻時牠會造成的損失 |
| `toKillOneOfMoreThanAreKeptOffSavesABlow` | 超過 4 隻時，打死一隻就少挨一下；沒超過就不省 |
| `anExplosionIsWorseWithAWallBehindTheCreeper` | 背後有牆時離得比較近，炸得比較痛 |
| `beyondTwiceItsRadiusAnExplosionDoesNothing` | 超過爆炸半徑的兩倍就不會受傷，和原版一樣 |
| `thePlayerNeedsOneHitMoreThanTheFightCosts` | 血量要多過戰鬥的損失再加一下 |
| `whomTheFightWouldKillLeavesWhatIsSlower` | 會被打死時，離開豬布獸，但不會想逃離終界使者和伏守者；撐得過就留下來打 |
| `anArcherIsNoReasonToStayWithWhatKillsThem` | 比較慢的生物裡有弓手，而會打死玩家的是近戰攻擊時，會離開；光是箭就會射死時不會 |
| `aHungryPlayerGetsAwayFromFewer` | 太餓不能衝刺時，只跑得過殭屍 |
| `aFightThatThePlayerSurvivesIsNotRefused` | 血量夠時不會拒絕 |
| `aFightThatCouldKillThePlayerIsRefused` | 不夠時拒絕，並寫出兩個數字 |
| `namesTheBareHandAndHowManyOthersThereAre` | 原因會寫空手，以及還有幾隻在攻擊 |

## PursuitTest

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

## MeleeTest

玩家往某個方向走時，近戰的生物什麼時候會打到人。

| 測試 | 檢查什麼 |
|---|---|
| `onlyACreeperOrAnArcherDoesNotHurtByComingClose` | 苦力怕和弓手靠近本身不會讓人受傷，其他的會 |
| `theMiddleOfTheWindowIsHalfwayBetweenBothReaches` | 玩家比牠多搆得到的距離的一半 |
| `walksToWhereThePlayerWas` | 牠走向玩家剛才的位置 |
| `fliesOnWhenItWasHit` | 剛挨打的會先繼續飛 |
| `isInReachWithTheNearestPartOfItsBody` | 搆不搆得到，看牠身體最近的地方 |
| `isInReachFromAsHighAsThePlayerIsThen` | 搆不搆得到，看玩家那一刻有多高 |
| `strikesAsSoonAsItIsNearEnough` | 夠近就會打，可能比畫面上看到的早 |
| `strikesOnlyWhoeverIsAsHighUp` | 打不到比牠高或低太多的玩家 |
| `strikesAgainAfterItsOwnInterval` | 隔多久再打，看牠是哪一種 |
| `aSpearHurtsMoreTheFasterTheyGetCloserToEachOther` | 玩家迎向拿矛的生物時會更痛，後退得比牠快時就沒有傷害 |
| `strikesAllTheTimeWhenItNeedsNoPause` | 不用停頓的（例如史萊姆），只要夠近就每一刻都會打到 |
| `whatDoesNotStrikeOnlyComesClose` | 苦力怕靠近時不會打人 |
| `tellsWhenThePlayerRunsIntoIt` | 玩家什麼時候會撞上牠，因為穿不過去 |
| `whatIsFarBelowIsNotInTheWay` | 和玩家差不多高的生物才算擋路 |
| `whatIsKilledDoesNotStrikeAgain` | 被打死的不會再打人 |
| `whatIsCalmNeitherStrikesNorHasToBeKeptAway` | 沒有生氣的不會打人，也不用跟牠保持距離 |
| `whatIsNotToHitStillStrikes` | 玩家不去打的生物照樣會打人 |
| `onlyWhatStrikesOnceInARoundDoesSoTooEarly` | 只有每 20 刻打一次的種類才可能提早打 |
| `sometimesStrikesAgainBeforeItsTime` | 從第 6 刻起每刻都可能提早打，加起來的機會和實測的一樣 |
| `aHitPushesItAwayUnlessItDoesNotFeelIt` | 打中就能不讓牠靠近，推不動的除外 |
| `whatIsKeptFromMovingNeitherComesNorIsPushed` | 被困住的不會過來，沒有空間的推不開 |
| `whatTouchesThePlayerStillComesFromTheSameSide` | 貼在身上的不會穿到另一邊 |
| `aShieldStopsWhatItCanStop` | 盾牌擋不擋得住牠 |
| `whatHurlsThePlayerOverADropDoesSoBehindAShieldToo` | 會把人撞飛的，隔著盾也會撞飛；旁邊是深洞時等於失去全部血量 |
| `aRavagerThrowsThePlayerFarBehindAShieldEveryOtherTime` | 盾牌擋下劫毀獸時，人會被頂得比豬布獸遠很多，但兩次才有一次 |
| `theRoomIsTheLeastUntilThen` | 牠打得到人的期間，最近時離玩家還差多遠 |

## ShotTest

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
| `oneInTheAirIsNearerLater` | 飛行中的過幾刻之後會在哪裡 |
| `anArcherShootsLaterAtWhereThePlayerStands` | 即將射出的，過幾刻之後更接近射出，或已經飛向玩家站的地方 |
| `oneThatHasGotToThePlayerByThenIsNoneToGetAwayFrom` | 到那時已經飛到玩家身上的，就來不及閃了 |
| `aCrossbowThatIsLoadedAtFirstSightCanShootAtOnce` | 第一次看到時弩就已經上好弦的，隨時會射；看著它上弦的，還要等一段時間 |

## SeenBlowsTest

玩家看到的，每隻生物上次是什麼時候攻擊的。

| 測試 | 檢查什麼 |
|---|---|
| `aMobStrikesWhenItBeginsToSwingAnArm` | 開始揮手的那一刻算攻擊，揮到一半不會再算一次 |
| `aMobOnItsHindLegsStrikesWhenItComesDown` | 北極熊站起來之後，放下來的那一刻算攻擊 |
| `whatHasRestedOrWasNotSeenMayStrikeAtAnyTime` | 休息夠久的，或沒看到牠攻擊過的，隨時都可能出手 |

## BlastTest

苦力怕爆炸會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `costsWhatItDoesWhereThePlayerIsThen` | 看爆炸時玩家離多遠，算損失多少血 |
| `doesNotComeToItWhenThePlayerHasGotAwayOrItIsDead` | 玩家先離開，或苦力怕先死了，就不會爆炸 |
| `whatIsLaterThanThePathGoesDoesNotMatterYet` | 比預測範圍還晚的先不管 |
| `itIsBetterToGetAwayAtOnceThanAtTheLastMoment` | 立刻離開比最後一刻才離開好 |

## RefugeTest

戰鬥時要走到哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `besideAMobThePlayerReachesIt` | 走到搆得到生物、中間也沒有玻璃之類的東西擋住的地方 |
| `fromAboveThePlayerGetsCloserToALowMob` | 站在高處時，矮的生物要走得更近，或下去才打得到 |
| `theWayToAMobIsAtLeastTheStepsUntilItIsInReach` | 不會把過去的路估得太長 |
| `awayIsFarFromAllOfThem` | 離開是離每一隻都有 20 格 |
| `theWayAwayDoesNotLeadPastThem` | 離開的路不經過牠們旁邊 |
| `awayIsRatherWhereThePlayerWasGoing` | 盡量往原本要去的方向 |
| `whoeverGetsAwayTurnsBackFromAMobOnTheirWay` | 生物擋在原本要去的方向時，先往反方向離開 |
| `hiddenIsWhereNobodySeesThem` | 躲起來是弓手都看不到的地方 |
| `aroundAPlaceThePlayerIsNeitherTooNearNorTooFar` | 在某處周圍是離它不太近也不太遠，高度不限，也不會把過去的路估得太長 |
| `aroundAPlaceNothingHurtsWhereThePlayerStands` | 只停在適合、又不會受傷的地方，路上也盡量不經過會受傷的地方 |
| `safestIsWhereTheLeastHappens` | 去最近的一個不會出事的位置；都沒有時，去受害最少的位置裡最近的那個，而且絕不選不能停留的位置 |
| `anyOfSeveralPlacesWillDo` | 有好幾個地方可去時，以最近的為準，也不會把過去的路估得太長 |

## BlowTest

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
| `whatMayLandCoversAsOftenAsItDoes` | 十次只打中一次的攻擊，也只有一成的機會讓 10 刻內的下一下少損血 |
| `whetherOneLandsMattersForAllThatComeAfterIt` | 連續三下時，第一下有沒有打中，決定後面哪一下算數 |
| `aBlowThatMayLandKeepsTheNextOneFromThrowingThemAsOftenAsItDoes` | 會把玩家打飛摔死的一下，前面那下沒打中的機會有多大，就有多大的機會摔死 |
| `isWhatAllWaysComeToTogether` | 500 組隨機的連續攻擊，結果等於把每一下打中或沒打中的所有可能逐一算過 |
| `onlyWhatHitsThemAnewThrowsThem` | 10 刻內接著挨的那一下不會把人打飛 |
| `theyDieAsLikelyAsWhatIsLeftIsLost` | 失去剩下全部血量的機會有多大，就是死掉的機會 |
| `aFallIsTheirEndAsLikelyAsItCostsAllThatIsLeft` | 被打飛有三成機會摔死，就是三成機會會死，而不是少三成的血 |

## FacingTest

舉盾時要面向哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `looksWhereItDidWhenNothingComesThatAShieldStops` | 沒有盾牌擋得住的攻擊時，不用轉 |
| `looksBetweenThoseThatAreAllInFrontThen` | 這樣全都在正面時，看向中間 |
| `looksAtWhatComesFirstAndThenAtTheNextOne` | 否則先看先來的，再看下一個 |
| `ofTwoThatComeTogetherItStopsTheWorseOne` | 從相反兩邊同時來時，擋比較痛的 |
| `directionsThatAreAboutTheSameCountAsOne` | 差不多的方向當成同一個 |
| `looksRightAtAnArrow` | 正對著箭，不然可能從旁邊射進來 |

## FallsTest

被打飛會損失多少血。

| 測試 | 檢查什麼 |
|---|---|
| `aBlowFromTheOtherSideThrowsThemOverTheEdge` | 會把人打進無底洞的攻擊，算失去全部血量 |
| `itDependsOnWhereTheyAreThen` | 看打中的時候人在哪裡 |
| `inAnyDirectionItIsAsLikelyAsThereAreWaysToIt` | 可能往任何方向飛時，有多少方向會掉下去，就有多大機會掉下去 |
| `costsAsMuchAsItIsDeep` | 摔傷和原版一樣，看從被打飛的最高點往下有多深 |
| `reckonsWithTheWorstOnTheWay` | 中間有窄台可能落腳時，後面更深的地方照樣算進去 |
| `aRavagerThrowsThemFarther` | 劫毀獸會把人打得比其他生物遠 |
| `behindAShieldItDependsOnTheMobToo` | 盾牌擋下的攻擊還會不會把人打飛，要看是哪種生物：不會、往任何方向飛一點，或被頂得很遠 |
| `waterAndFencesAreNoFall` | 掉進水裡或撞到柵欄不會損血，掉進熔岩算失去全部血量 |
| `followsTheFeet` | 途中上下階梯時，會跟著算腳的高度 |

## FireballTest

烈焰使者的火球怎麼飛。

| 測試 | 檢查什麼 |
|---|---|
| `getsFasterWithEveryTick` | 每一刻都更快，和原版一樣 |
| `isAsFastAsWhatGetsThereAtTheSameTime` | 給以等速計算的規則用時，速度等於同時到達的箭 |
| `oneThatIsNotPushedNeverGetsFar` | 停著不動的速度是 0，而且計算會結束 |

## HitBackTest

玩家什麼時候把搆得到（3 格內）的火球打回去。

| 測試 | 檢查什麼 |
|---|---|
| `waitsForWhatIsTooFarAway` | 下一刻也還搆不到的，先不管 |
| `aimsATickBeforeItIsInReach` | 搆得到的前一刻，先看向射的那一隻 |
| `hitsAsSoonAsItIsInReach` | 一搆得到就在那一刻打 |
| `aimsFirstAtWhatIsInReachAllAtOnce` | 還沒看過去就已經搆得到的，先瞄準 |
| `hitsAtOnceWhenItIsThereInTheNextTick` | 下一刻就會到身上時，不瞄準直接打 |
| `leavesAloneWhatFliesAway` | 飛走的不管 |

## HitsTest

接下來打哪一隻、什麼時候打。

| 測試 | 檢查什麼 |
|---|---|
| `hitsAtOnceWhatIsInReach` | 搆得到就馬上打，2 刻後打中 |
| `waitsUntilItComesOrTheNextHitCounts` | 其他的等牠進入範圍，或等到打了有效 |
| `hitsTheNearestFirstAndTheNextOneInTheNextTick` | 先打最近的，下一刻再打下一隻 |
| `waitsForTheAnswerToTheLastHit` | 上一下還沒有結果時先不打 |
| `whatWasSentAlreadyLandsWithoutAnotherHit` | 已經送出的那一下會自己打中 |
| `whatIsBehindSomethingCannotBeHitNow` | 被擋住的現在打不到，之後也許可以 |
| `doesNotForeseeAHitFromWhereABlockIsInBetween` | 只有在跟生物之間沒有方塊擋住的位置，才預估打得到 |
| `aHitSavesAsMuchAsItsChargeAllows` | 緊接著再打一下傷害很少，省下的血也少 |
| `oneHitAtSomeMomentOrNone` | 只在某一刻打一下，或都不打 |
| `tellsWhichHitKills` | 哪一下會打死牠；要蓄滿力的才算 |

## ForecastTest

走某個方向時會受到哪些傷害。

| 測試 | 檢查什麼 |
|---|---|
| `theFartherAheadTheServerIsTheMoreBlowsLand` | 伺服器比畫面快越多，攻擊來得越早 |
| `theBlowsOfAllAreInTheOrderInWhichTheyLand` | 近戰、箭和爆炸照打中的先後排好 |
| `theLossIsWhatItIsOnAverage` | 損血是各種可能的平均，盾牌擋下的不算 |
| `tellsHowLikelyItKillsThePlayer` | 失去全部血量的機會有多大 |
| `aFallOnTheWayCostsWhatItDoesUnlessSomethingHoldsThemUpBefore` | 途中會摔下去時算入摔傷，除非之前就被生物擋住 |
| `toBeThrownOverADropCostsAllOfTheirHealth` | 不管是被打還是中箭，掉進深洞都算失去全部血量 |
| `whatIsNearEnoughToTheGoalIsAsGood` | 離目的地夠近就算到了 |
| `whoLeavesDoesNotCareAboutHits` | 離開時不在乎打不打得到 |
| `whoHasWaitedLongEnoughHasToGetOn` | 等夠久之後，不是打就是往前走 |
| `aHitThatComesTooLateDoesNotGetThemOn` | 太晚才打中的不算 |
| `noHitMakesUpForACreeperThatExplodes` | 打中別的也抵不過讓苦力怕爆炸 |
| `whatIsKilledNeitherExplodesNorStrikes` | 被打死的不會再爆炸或攻擊 |
| `theFartherFromACreeperThatSwellsTheBetter` | 離膨脹中的苦力怕越遠越好 |
| `theMobHadBetterStayInTheMiddleOfTheWindow` | 生物離玩家遠一點比較好 |

## OutlookTest

兩種做法哪一種比較好。

| 測試 | 檢查什麼 |
|---|---|
| `whatMattersMoreIsComparedFirst` | 比較的順序：危險、會不會死、是不是一直沒進展、損血、下一次多快打中、距離、目的地 |
| `whatAHitSavesMakesUpForWhatItCosts` | 之後省下的血比現在損失的多，就值得打 |
| `aSmallRiskIsAsGoodAsNone` | 死掉的機會很小時當作沒有 |
| `nothingIsBetterThanAtBest` | 打中後不管怎麼走，都不會比事先算的最好結果更好 |
| `roundingDoesNotMatter` | 計算誤差不會影響選擇 |

## EvasionTest

拿弓射的時候有東西射過來，要怎麼做。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnWithTheBowWhenNothingComes` | 沒有東西飛來時繼續拉弓 |
| `stepsAsideFromAnArrow` | 有箭飛來時閃開，不先舉盾 |
| `shootsFirstWhenThereIsTimeToStepAsideAfterwards` | 射完再閃也來得及時，先射 |
| `takesTheShieldWhereThereIsNoRoom` | 閃了也沒用時舉盾，前提是有盾，而且來得及舉起來 |
| `shootsWhateverComesAfterTheyHaveWaitedForLong` | 5 秒都沒射箭就算一直沒機會，下一支箭不管有什麼飛過來都射 |

## DodgeTest

玩家在做別的事時，怎麼應付沒有在打的生物。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnWhenNothingComes` | 沒有東西射來時繼續做事，被別的東西推開時也一樣 |
| `stepsAsideFromAnArrowAndGoesBack` | 閃開箭，之後走回去 |
| `goesOnFromWhereTheyAreWhenTheyDoNotGetBack` | 一秒內回不去時，從現在的位置繼續 |
| `theTimeToGetBackBeginsAfterTheLastArrow` | 又有箭射來時，那一秒重新算 |
| `takesTheShieldWhereToStepAsideDoesNotHelp` | 閃了沒用時才舉盾，而且留在原地 |
| `goesOnWhenNothingHelps` | 閃和擋都沒有比較好時，照常繼續 |
| `whoOnlyStopsIsNotAway` | 只是停一下的，不用走回去 |

## UnbeatenTest

上一場沒打死的生物，什麼時候再打。

| 測試 | 檢查什麼 |
|---|---|
| `whatNoFightHasLeftAliveIsFought` | 不是上一場留下來的，會打 |
| `whatIsOutOfReachIsLeftAloneUntilThereIsAWayToIt` | 搆不到的先不打，直到有路過去 |
| `theAiHasTimeToGetAwayBeforeTheNextFight` | 10 秒內就算有路也不開打 |
| `whatComesIntoReachIsFoughtAtOnce` | 一搆得到就馬上打 |
| `looksForAWayOnlyNowAndThen` | 一秒才找一次路 |
| `whatHitsDoNothingToIsLeftAloneUntilSomethingHurtsIt` | 怎麼打都不會受傷的先不打，直到有東西傷了牠 |

## PatienceTest

等更好的時機要等多久。

| 測試 | 檢查什麼 |
|---|---|
| `isOverWhenAWholeRoundHasBroughtNothing` | 20 刻都沒有進展就不等了 |
| `thenOneMoreRoundIsLeftAndGetsShorter` | 之後還有一輪可以挑時機，時間會一直減少 |
| `aHitBeginsANewRound` | 打中一下就重新開始等 |
| `stepsMakeUpForWhatWasWaited` | 每走一步抵掉三刻 |
| `whoGoesOnNowAndThenMayWaitInBetween` | 有四分之一的時間在前進，中間就可以等 |
| `nobodyHurriesWhileItPassesByItself` | 苦力怕膨脹時不急，這段時間也不算在等 |

## FootworkTest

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
| `getsDownToWhatTheyReachOnlyFromBelow` | 從上面幾乎搆不到、往下跳的途中才搆得到的生物，會跳下去打 |
| `doesNotGetDownToWhereABlowThrowsThemIntoTheDeep` | 生物在很窄的平台上、會把玩家打落深處時，不下去打 |
| `getsDownToWhereABlowThrowsThemOnlyALittleDeeper` | 窄台旁邊的地面只再低 5 格時，會下去打 |
| `whoHasWaitedLongEnoughGoesTheShortestWay` | 目的地有生物時會停在牠搆不到的地方，等夠久之後就直接過去 |
| `whoHasWaitedLongEnoughDoesNotWaitForAHitToGoOnAfterIt` | 等夠久之後，不會還在等一下永遠打不到的攻擊（例如隔著地板）才肯走 |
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
| `foreseesWhatComesOfGoingOn` | 站在箭前面會損血，閃開就不會 |
| `anArcherMattersWhenItIsAboutToShoot` | 必須開始應付時才算進箭；有盾牌時要早一點 |
| `isUnderFireOfWhatIsShotNowOrExplodesButNotOfBlows` | 馬上要射到的箭和正在膨脹的苦力怕算在攻擊範圍內；比較晚的箭和近身攻擊的生物不算 |
| `aStepLeadsToWhatIsAheadOfItAndNotToTheSide` | 不管按哪些鍵，這一步都算是走向前方或斜前方的東西，不算走向旁邊或後面的 |
| `getsAwayFromACreeperThatSwells` | 離開正在膨脹的苦力怕，夠遠就停；有盾牌也一樣 |
| `ratherTakesABlowThanFallsIntoADrop` | 寧可挨打，也不掉進看不到底的地方 |
| `ratherGoesDownADropThanBeStruckWhenThatCostsLess` | 背後是牆、挨打損失比較多時，會自己往下跳 4 格；摔傷比較重或下面是熔岩時不會 |
| `aHitAfterASprintPushesAwayOnlyWhatThePlayerHasLookedAt` | 衝刺後只打剛才面向的，因為會往那個方向推 |

## HuntProgressTest

什麼時候重新找路去追動物，什麼時候放棄。

| 測試 | 檢查什麼 |
|---|---|
| `aWayIsLookedForAtOnce` | 第一個 tick 就找路，下一個繼續走 |
| `whenTheAnimalHasMovedANewWayIsLookedForButNotTooOften` | 動物移動後，每秒重新找一次路 |
| `whenItHasHardlyMovedTheWayIsStillGood` | 移動不超過 2 格時不用重找 |
| `afterTheWalkANewWayIsLookedFor` | 走到底之後重新找路 |
| `pastADoorOrUpAWallANewWayIsLookedForAtOnce` | 過了門或上了牆，馬上重新找路 |
| `onlyTheTimeEndsIt` | 不管跑多遠，追了 30 秒才放棄 |
| `withoutAWaySeveralTimesInARowItIsLeftForAnother` | 連續 3 次找不到路就換一隻，新的那隻也有 3 次機會 |

## PenTest

走不到的動物，是不是可能被關在別人的圍欄裡。

| 測試 | 檢查什麼 |
|---|---|
| `aFenceShutsItIn` | 在關著的圍欄裡，算被關住 |
| `anOpenGateDoesNot` | 圍欄有缺口就不算 |
| `aLedgeFromWhichItCanJumpDownDoesNot` | 在玩家上不去的高台上，但牠跳得下來，也不算 |
| `whereAPlayerHasNoRoomItIsAboutThePlaceBesideIt` | 頭上太矮、玩家站不進去時，看牠旁邊那一格有沒有路 |
| `outOfAHollowItCanStepDown` | 在 1 格高的凹洞裡，或只踩著洞口邊緣時，前面低 1 格的地面也算；那裡圍著柵欄時，算被關住 |
| `fromTooHighUpItDoesNotStepDown` | 往下踩 3 格可以，4 格不行 |
| `inTheMiddleOfAJumpItIsAboutTheGroundBelow` | 跳到一半時，看牠下面的地面 |
| `withFencesRightAroundItItIsShutIn` | 四面都是圍欄、旁邊沒有這種位置時，算被關住 |

## ApproachTest

是真的在靠近，還是只是在動。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverIsNearerThanEverBeforeComes` | 比之前任何時候都近，才算靠近 |
| `whoeverStandsOrGoesAwayDoesNot` | 站著或走遠都不算 |
| `whoeverGoesBackAndForthDoesNot` | 退後再走回來也不算 |
| `whoeverComesBackAfterAWhileDoes` | 走開之後又回來，只要比前一小段時間都近，就算靠近 |
| `whoeverStandsDoesNotWhereverTheOtherGoes` | 自己站著、對方走過來，不算自己在靠近 |
| `whoeverFollowsComes` | 對方走開、自己追過去，離對方現在的位置更近時算靠近 |
| `whoeverWasThrownAwayComesAgainFromThere` | 被打飛之後，從落點重新算 |
| `whoeverAHitDoesNotMoveDoesNotCome` | 挨打但沒有被推動，不算靠近 |
| `countsForHowLongTheyHaveNotCome` | 計算有多少刻沒有靠近 |
| `whoeverAHitThrowsDoesNotStand` | 被打飛的那幾刻不算，不當成靠近，也不當成站著不動 |

## DragonFlightTest

龍衝過來時會怎麼飛，跟一隻真的龍的紀錄比對。

| 測試 | 檢查什麼 |
|---|---|
| `fliesAsARealOneDid` | 20、40、60 刻之後，跟真的龍當時的位置最多差一格 |
| `goesOnStraightWhereNobodyKnowsWhereItWantsToGo` | 沒有目標時照直線飛 |
| `turnsAndClimbsNoFasterThanItCan` | 一刻只能轉一點、升一點，目標在正後方或正上方時也一樣 |
| `whereItWantsToGoItHardlyMoves` | 已經在目標上時，沒有方向可以飛 |
| `aDirectionIsTheSameAfterAWholeTurn` | 方向都換算成 -180 到 180 度 |

## SweepTest

玩家站著或走過去時，龍會不會碰到。

| 測試 | 檢查什麼 |
|---|---|
| `aChargeTouchesWhoeverStays` | 真的龍衝過來時，站著不動的人會被碰到，時間跟實際最多差 2 刻 |
| `whoeverRunsFarEnoughToTheSideInTimeIsNotTouched` | 往旁邊跑 14 格就夠，5 格不夠；到牠來之前 10 刻才跑就來不及 |
| `aChargeGoesOnBehindThePlayer` | 站在牠的目標後面的人也會被碰到 |
| `aChargeThatNeverGetsThereEndsToo` | 目標非常遠時，只往後算一段時間 |
| `oneThatFliesOnTouchesWhatIsInItsWay` | 照直線飛的龍，會碰到所看時間內路上的人，不會碰到在旁邊、上面或下面的人 |
| `whereItIsOrWillBeItIsNotAway` | 牠現在的位置和接下來會到的地方都不算離開，就算照預測那時已經飛過了 |
| `hitsTheLessTheFartherFromItsMiddle` | 每個碰到玩家的部位每一刻都算一次；那時已經在旁邊的人一次都不算 |
| `whoeverRaisesTheShieldStopsOnTheWay` | 太晚才想穿過牠的路線時，要算在停下來舉盾的位置被打到；往回退一點的人就不算。不舉盾、一路跑過去的人被打到的次數比較少 |
| `goesAlongTheWayAtTheirSpeed` | 路有轉彎時，看的是玩家走路或衝刺到那時在哪裡 |

## DragonProgressTest

打終界龍時，玩家接下來做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theyWaitUntilItSitsAndHitItThen` | 牠在飛和降落時等著，停下來時打牠 |
| `withTooLittleHealthTheyGoAwayWhateverItDoesAndStopThere` | 血太少時，不管牠在做什麼都離開，到了就停 |
| `whenTheyHaveHealedOnTheWayTheyGoOn` | 途中血又夠了，就繼續打 |
| `afterAWhileTheyGoAwayOnceItFliesAndStopThere` | 打了一陣子之後，等牠飛起來才停，牠正在降落或停著時不停 |
| `noCallTakesLongerThanTheAiWaits` | 不管牠在做什麼，都在一次呼叫的時間內結束 |
| `whatTheyNeedToGetOutOfItsWayCountsToo` | 躲開牠花的時間也算在裡面 |
| `whenItIsDeadTheyWaitForTheWayBack` | 牠死的時候，不管血剩多少，都等到牠消失後再一秒；牠完全沒血了才靠近 |
| `theyDoNotWaitForTheWayBackLongerThanTheAiWaits` | 但不會超過一次呼叫的時間 |
| `oneThatIsGoneForAMomentComesBack` | 不知道牠在哪裡時，等牠 10 秒 |

## DragonRulesTest

終界龍對玩家造成什麼傷害，以及怎麼向 AI 說明這場戰鬥。

| 測試 | 檢查什麼 |
|---|---|
| `aPassIsAllThatItDoesAtOnce` | 牠過來一次的傷害，是被頭撞一下加上在吐息裡待一秒 |
| `whomAPassCouldKillDoesNotBegin` | 這樣就可能會死時不開打；錯誤會寫傷害多少、在哪裡休息 |
| `whoCannotGetThereIsToldWhereItLands` | 沒有路時，錯誤會寫牠降落在哪裡 |
| `whenItGoesOnTheReplySaysHowItIs` | 還沒打完就結束呼叫時，回傳會寫雙方各剩多少血 |
| `endCrystalsComeFirst` | 有終界水晶時不打，提示會說先射掉水晶，沒有弓就徒手炸 |
| `whoeverStopsWithLittleHealthIsToldHowMuchIsEnough` | 血太少而停下來時，會說在哪裡休息、血要回到多少 |
| `whomEvenFullHealthDoesNotSaveIsToldToWearBetterArmor` | 滿血也不夠時，提示會說先換更好的盔甲 |
| `oneThatIsOutOfSightIsLookedForInTheMiddle` | 看不到牠時，提示到終界中央找；那裡也看不到就是死了 |
| `afterItsDeathTheReplyNamesTheWayBack` | 牠死後，回傳會寫回去的門在哪裡；還沒打開時會說怎麼找 |

## CrystalSpotTest

從哪裡徒手打終界水晶，以及怎麼上去，柱子和原版一樣。

| 測試 | 檢查什麼 |
|---|---|
| `besideASmallPillarThePlayerGetsStraightUpToWhereTheyHitIt` | 在窄柱子旁邊，直接疊到打水晶的位置 |
| `besideALargerOneTheyStepOntoIt` | 在寬柱子旁邊，沿著邊緣疊上去，再走上柱子 |
| `thereIsOneToEachSide` | 四面都可以上去 |
| `whoeverIsOnThePillarNeedsOneBlockUnderTheirFeet` | 已經在柱子上時，腳下只要再墊一塊 |
| `theFootIsOnWhateverIsBelow` | 從下面現有的東西上開始疊，例如之前留下的方塊 |
| `sidesWithoutRoomOrAFloorAreLeftOut` | 沒有空間，或沒有地方可以站的那一面不算 |
| `aCrystalOnSomethingElseHasNone` | 平地上的水晶沒有這種上去的路 |
| `whatHidesThePlayerIsPlacedOnAnotherBlock` | 擋爆炸的方塊要放在另一塊上面，沒有時先放那一塊 |
| `theCageIsOpenedWhereThePlayerLooksThrough` | 有鐵柵欄時，只拆擋路的兩塊 |
| `theWayUpIsAboveItsFoot` | 只有起點正上方的位置才算在上去的路上 |

## CrystalRulesTest

什麼時候不爬上去打終界水晶，以及給 AI 看的文字。

| 測試 | 檢查什麼 |
|---|---|
| `saysThatThereIsNone` | 沒有終界水晶時的文字 |
| `whoeverIsAlmostDeadDoesNotTryIt` | 只剩 2 點血以下時拒絕 |
| `saysWhatIsMissingForTheWayUp` | 沒有空間、方塊不夠、方塊用完，以及會花太久時的文字 |
| `aFallThatWouldKillThemIsNotRisked` | 龍在的時候，被牠打一下再摔下來會失去全部血量的高度就拒絕，低一格則可以 |
| `saysWhereTheWayUpBegins` | 沒有路或太遠時，錯誤會寫從哪裡開始往上疊 |
| `whatWentWrongOnTheWayUpLeadsBackToAttack` | 途中某一步沒成功時，例如放方塊，下一步是 `attack`，不是那一步的工具 |
| `saysWhereDragonsBreathIsInTheWay` | 龍之吐息擋住上去或下來的路時，錯誤會這樣說，也會說它過一陣子就散掉 |
| `saysWhyItDidNotExplode` | 沒有東西擋住玩家、沒有爆炸、被別的東西引爆，以及被移走時的文字 |
| `anErrorSaysWhatIsStillThere` | 錯誤會寫有沒有爆炸、還留著哪些方塊 |
| `tellsOfTheExplosion` | 回到地面、被推下來，以及還在上面時的回傳內容 |
