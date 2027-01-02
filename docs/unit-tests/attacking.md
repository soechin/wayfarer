# Attacking (`core/attacking`)

## AttackRulesTest

Which mob is hit, and what the AI is told when it is none.

| Test | What it checks |
|---|---|
| `theNearestIsHit` | The nearest one is hit |
| `oneThatCannotBeClickedOnIsPassedOver` | One that the player cannot see or reach is passed over |
| `oneThatIsSparedIsPassedOver` | So is one that is spared, such as a tame one |
| `ofTwoThatHitBackTheOneThatIsNotHurtYetIsHit` | Of two that hit back, the one that a hit pushes away now is taken, even if it is farther away |
| `oneThatHitsBackComesBeforeAnAnimal` | One that hits back comes before an animal that was hit already |
| `anAnimalThatWasHitIsFinishedFirst` | An animal that was hit is killed before another one is begun |
| `aGrownAnimalComesBeforeAYoungOne` | A grown animal is taken before a young one that is nearer |
| `oneThatIsAngryIsWaitedFor` | One that is after the player is waited for when it is out of reach |
| `oneThatWasPushedAwayIsWaitedFor` | So is one that a hit has pushed away |
| `oneThatHitsBackButDoesNotComeIsPrey` | The player goes after one that hits back but is not after them, also when something is in front of it |
| `anAnimalThatRunsAwayIsNotWaitedFor` | An animal that was hit and runs away is not waited for, but followed |
| `saysWhenThereIsNoneOfTheKind` | Without any of the kind it says so, even if another mob attacks |
| `countsWhyNoneMayBeHit` | When all are spared, the reason counts them by why |
| `anAnimalOutOfReachIsPrey` | The player goes after the nearest grown animal that is out of reach |
| `theOneThatWasHitIsFollowed` | One that was hit comes before a nearer one |
| `aYoungOneInReachIsLeftForAGrownOne` | A young one in reach is not hit when there is a grown one to go after |
| `anotherOneInReachIsNot` | A grown one in reach is hit, and nobody goes after another |
| `theFightWithOneThatHitsBackIsNot` | A mob that hits back is fought before the player goes after an animal |
| `oneThatThePlayerHasFoundNoWayToIsPassedOver` | One without a way to it is neither followed nor hit in passing |
| `whatComesIsFarAwayOrSparedIsNoPrey` | The player does not go after mobs that come by themselves, that are too far away or that are spared |
| `theOneThatIsHuntedStaysPreyHoweverFarAwayItIs` | The player stays after an animal that gets more than 32 blocks away, but does not set out for one that is so far away |
| `saysHowFarAwayOneMayBe` | When the nearest one is too far away, whether it hits back or not, the reason says how far away it may be |
| `theFightGoesOnWhileOneIsAfterThePlayer` | After a kill the fight goes on while an angry one, or one that was hit, is around |
| `theFightIsOverWhenNoneIsAfterThePlayer` | Animals, calm mobs and spared ones do not keep it going |

## FightProgressTest

When to hit again, and when to give a fight up.

| Test | What it checks |
|---|---|
| `theNextHitWaitsForTheAnswerToTheLast` | After a click, the next one waits until the mob shows that it is hurt |
| `theAnswerCanComeBeforeTheNextTick` | That can be in the very next tick |
| `withoutAnAnswerItIsTriedAgain` | Without a reaction for a second, it is tried again |
| `severalHitsWithoutAnEffectEndIt` | 3 hits in a row without a reaction end the fight |
| `onlyHitsInARowCount` | A hit that works starts that count anew |
| `somethingThatStaysInTheWayEndsIt` | When no click is possible for 3 seconds, it ends |
| `aClickInBetweenStartsThatWaitAnew` | A click in between starts that wait anew |
| `whenNoneComesItIsGivenUp` | When nothing is in reach for as long as the player waits, it ends |
| `oneInReachStartsThatWaitAnew` | One in reach starts that wait anew |
| `beingShotAtEndsTheWait` | An arrow or the like that hurts the player ends it at once when they get neither to the archer nor behind something |
| `beingShotAtWhileOneComesDoesNot` | While a mob comes, or the player goes to it or hides from it, it does not |
| `beingShotAtWhileOneIsInReachDoesNot` | While one is in reach it does not |
| `itEndsWithinTheMostTicks` | A fight that the AI has asked for takes no longer than a minute |
| `selfDefenseDoesNot` | One in which the player defends themselves goes on for as long as it takes |

## WeaponTest

What a weapon does, and which one is taken.

| Test | What it checks |
|---|---|
| `aHitBeforeTheFullChargeDoesLess` | A hit before the full charge does less, as in vanilla |
| `mobsThatHitBackAreHitAsSoonAsItCounts` | Mobs that hit back are hit every 10 ticks, others at full charge |
| `countsTheHitsUntilTheMobIsDead` | The number of hits follows from health, damage and armor |
| `theOneThatKillsTheSoonestIsTaken` | The weapon that kills the soonest is taken |
| `aSwordIsNotTakenWhenSomethingStandsBesideTheMob` | No sword when something beside the mob must not be hit |
| `whatIsToBeRepairedComesLast` | A precious weapon that is about to break comes last |
| `whatHitsNothingIsNotTaken` | A spear, which does not hit what is clicked on, is not taken |
| `ofEqualOnesWhatDoesNotWearOutIsTaken` | Of equal ones, what does not wear out is taken |
| `ofEqualOnesTheOneInHandIsTakenThenTheFirst` | Then the one in hand, then the first one |
| `theChargeOfAHitIsComparedToOneThatComesAsSoonAsItCounts` | How strong a hit is some ticks after the last one, as a part of one after 10 ticks |

## DifficultyTest

What a hit does on each difficulty.

| Test | What it checks |
|---|---|
| `aHitDependsOnTheDifficulty` | A hit of 3 does 0, 2.5, 3 and 4.5 from peaceful to hard |
| `aSmallHitIsNotRaisedWhenItIsEasy` | On easy a small hit does not do more than on normal |
| `arrowsFlyStraighterWhenItIsHarder` | Arrows spread the less the harder it is |

## MobKindTest

What vanilla makes of a mob beyond what all of its kind have.

| Test | What it checks |
|---|---|
| `mostDoWhatAllOfTheirKindDo` | Most do the damage of their kind, also the young |
| `aWitherSkeletonDoesMoreThanOtherSkeletons` | A wither skeleton does 4 without its sword, and not 2 |
| `theBiggerOnesDoMore` | Phantoms, slimes and magma cubes do more the bigger they are |
| `theSmallestSlimesHurtNobody` | The smallest slimes hurt nobody, but bigger ones and the smallest magma cubes do |
| `hostileAndNeutralMobsHurtPlayers` | Hostile and neutral mobs hurt players, also a shulker, which has no attack damage |
| `ofTheAnimalsOnlySomeHurtPlayers` | Of the animals a goat does, but a cow does not, nor a frog and a fox, which only hunt others |
| `theYoungOfSomeDoLess` | Young hoglins, zoglins and goats do less than the grown ones |
| `someAttackFromAfarWhateverTheyHold` | A blaze and a shulker attack from afar whatever they hold; a skeleton, a frostbite and a zombie do not |
| `endermenAndBreezesFeelNoArrows` | An arrow does nothing to an enderman and a breeze, but hurts a ghast |
| `someDoNotShowThatTheyAreAfterThePlayer` | A slime and a witch never show that they are after somebody; a zombie and a warden do |
| `whatIsNoArrowHasADamageOfItsOwn` | A fireball and an ice ball have a damage of their own, anything else counts as an arrow |
| `mostComeAsFastAsTheirSpeedSays` | Most come at the player as fast as their movement speed says |
| `aSkeletonWithoutABowComesFaster` | A skeleton without a bow, such as a wither skeleton, comes faster, but not one that shoots |
| `aPolarBearComesFasterAlsoBeforeItIsAngry` | So does a polar bear, whether it is angry already or not |
| `someGetFasterWhenTheyGetAngry` | For an enderman and a grown zombified piglin that are not angry yet, it counts how fast they are then |
| `slimesAndMagmaCubesAreSlowerThanTheirSpeedSays` | A slime and a magma cube come as fast as measured, which is much slower than their movement speed says |
| `whatShootsWithABowDoesSoMoreOftenOnHard` | What shoots with a bow does so more often on hard, and anything else as often at any difficulty |
| `aWardenComesFaster` | So does a warden, which is hardly slower than a player who sprints |

## FightOddsTest

How much health a fight will likely cost.

| Test | What it checks |
|---|---|
| `whatIsPushedAwayCostsNothing` | A zombie and a vindicator, which are pushed away in time, cost nothing |
| `aLittleResistanceDoesNotMatter` | Nor does a zombie with the little resistance that some have |
| `whatIsFastOrHardlyPushedIsKeptOffAsWell` | Neither do an angry enderman, which is fast, and a hoglin, which is hardly pushed |
| `whatIsFastAndReachesFarIsNotKeptOff` | One as fast as an angry enderman that reaches farther does, and hits every 20 ticks |
| `aChargeCostsMoreWithEachWholeBlockASecond` | A charge with a spear adds a part of each block a second, rounded down, and does nothing when it is too slow |
| `aHitCostsWhatItDoesToWhoStandsStill` | What a hit costs is reckoned for a player who stands while the mob comes, which matters for a spear |
| `whatIsBackBeforeTheNextHitHitsAllTheTime` | An enderman below a low ceiling is back before the next hit, so it hits every 20 ticks |
| `withoutRoomItHitsAllTheTime` | A zombie hits every 20 ticks where there is no room, as on a stairway |
| `whereThereIsRoomTheyAllHitAtOnce` | In the open, two that cannot be pushed hit at the same time |
| `whereThereIsNoRoomTheyComeOneAfterTheOther` | Without room, two come one after the other |
| `onlySoManyAreKeptOff` | 4 are kept off at once; each one more costs a hit |
| `archersHitOnceEachAndOnceMore` | Archers hit once each, and once more altogether |
| `aCreeperExplodesOnlyWhereThereIsNoRoomAndNotWhenTheFirstHitKillsIt` | A creeper costs its explosion only where there is no room, unless one hit kills it |
| `aShieldStopsAnExplosionAndWhatOneMobDoesWhereThereIsNoRoom` | Behind a shield an explosion costs nothing there, and a single zombie only what it strikes too early |
| `behindTheShieldAHitCostsOnlyWhatStrikesTooEarly` | A hit from behind a shield costs what strikes too early while it is down |
| `behindTheShieldNobodyLeavesACreeperThatTheyWouldNotSurviveWithoutIt` | With a shield they stay and fight a creeper whose explosion would kill them without one |
| `archersDoNotMakeTheOthersCostMore` | Archers do not count among those that are kept off |
| `theMoreMobsStrikeTheFewerGapsThereAreForAHit` | Up to three that strike leave a gap in which to hit from behind a shield, more leave one less often |
| `howLikelyThereIsNoGap` | How likely there is none, for a few mobs written out |
| `whatStrikesWithoutAPauseStrikesTheOneWhoHitsIt` | What strikes all the time, as a slime does, gets in a blow with each hit |
| `whatStrikesSeldomCostsLess` | A mob that strikes every 40 ticks costs half as much as one that does so every 20 |
| `aHitIsWorthWhatItSaves` | A hit is worth what the rest of the fight costs less after it, without the arrows |
| `aHitSavesWhatAllThatAreLeftDoMeanwhile` | Of several mobs, a hit saves what it and those behind it do until the next hit, and the last hit on one also what it does during the hits on those before it |
| `toKillOneOfMoreThanAreKeptOffSavesABlow` | With more than 4 around, to kill one saves a blow; with fewer nothing |
| `anExplosionIsWorseWithAWallBehindTheCreeper` | With a wall behind it, it is closer, and the explosion hurts more |
| `beyondTwiceItsRadiusAnExplosionDoesNothing` | Beyond twice its radius an explosion does nothing, as in vanilla |
| `thePlayerNeedsOneHitMoreThanTheFightCosts` | The player needs more health than the fight costs and one hit |
| `whomTheFightWouldKillLeavesWhatIsSlower` | Whom the fight would kill gets away from a hoglin, but not from an enderman or a warden, and whoever survives it stays |
| `anArcherIsNoReasonToStayWithWhatKillsThem` | With an archer among slower mobs whose blows are what kills, they leave; when the arrows alone kill, they stay |
| `aHungryPlayerGetsAwayFromFewer` | Too hungry to sprint, only from a zombie |
| `aFightThatThePlayerSurvivesIsNotRefused` | A fight for which the health is enough is not refused |
| `aFightThatCouldKillThePlayerIsRefused` | Another one is refused, with both numbers |
| `namesTheBareHandAndHowManyOthersThereAre` | The reason names the bare hand, and how many others attack |

## PursuitTest

How a mob walks, and flies when it is hit.

| Test | What it checks |
|---|---|
| `walksAsFastAsInTheGame` | It walks as far in a tick as was measured in the game |
| `theFirstTickAfterAHitMovesItAsInTheGame` | So does a zombie, an enderman and a hoglin that was hit |
| `aHitThrowsItUpAndBackAndItComesAgain` | A hit throws it up and back, and it comes again when it has landed |
| `belowACeilingItIsThrownLessFar` | Below a low ceiling it lands sooner, and so not as far away |
| `aSecondHitInTheAirLiftsItNoFurther` | In the air a hit pushes it on, but not up |
| `oneThatWasHitBeforeGoesOnFromWhereItIsShown` | One that was hit some ticks ago goes on as if that was seen |
| `stopsAtThePlayer` | It does not run past the player |
| `aSprintPushesItAwayOnlyWhenThePlayerLooksThere` | The push of a sprint goes where the player looks |
| `aHitChangesNothingForWhatFeelsNoPush` | A hit does not slow down what feels nothing of a push, such as a warden, but halves the speed of what feels a little |

## MeleeTest

When a mob strikes while the player goes one way.

| Test | What it checks |
|---|---|
| `onlyACreeperOrAnArcherDoesNotHurtByComingClose` | A creeper and an archer do not hurt by coming close, others do |
| `theMiddleOfTheWindowIsHalfwayBetweenBothReaches` | Half of how much farther the player reaches than the mob |
| `walksToWhereThePlayerWas` | It walks to where the player was a moment ago |
| `fliesOnWhenItWasHit` | One that was just hit flies on first |
| `isInReachWithTheNearestPartOfItsBody` | The nearest part of its body counts for whether the player reaches it |
| `isInReachFromAsHighAsThePlayerIsThen` | Whether it is in reach depends on how high up the player is at that moment |
| `strikesAsSoonAsItIsNearEnough` | It strikes when it is near enough, which may be sooner than it is seen there |
| `strikesOnlyWhoeverIsAsHighUp` | It does not strike a player who is above or below it |
| `strikesAgainAfterItsOwnInterval` | It strikes again after as many ticks as its kind needs |
| `aSpearHurtsMoreTheFasterTheyGetCloserToEachOther` | A spear hurts more when the player walks toward the mob, and does nothing when they walk away faster than it comes |
| `strikesAllTheTimeWhenItNeedsNoPause` | One that needs no pause, as a slime, strikes in every tick in which it is near enough |
| `whatDoesNotStrikeOnlyComesClose` | A creeper that comes close does not strike |
| `tellsWhenThePlayerRunsIntoIt` | When the player runs into it, because they do not get through |
| `whatIsFarBelowIsNotInTheWay` | A mob is in the way only where it is as high up as the player |
| `whatIsKilledDoesNotStrikeAgain` | One that is killed does not strike again |
| `whatIsCalmNeitherStrikesNorHasToBeKeptAway` | A calm one does not strike, and need not be kept away |
| `whatIsNotToHitStillStrikes` | One that the player does not hit strikes all the same |
| `onlyWhatStrikesOnceInARoundDoesSoTooEarly` | Only a kind that strikes every 20 ticks may do so too early |
| `sometimesStrikesAgainBeforeItsTime` | It may do so sooner, in each tick from the 6th on, and in all as often as was measured |
| `aHitPushesItAwayUnlessItDoesNotFeelIt` | A hit keeps it from the player, but not one that feels no push |
| `whatIsKeptFromMovingNeitherComesNorIsPushed` | One that is stuck stays, and one without room is not pushed |
| `whatTouchesThePlayerStillComesFromTheSameSide` | One that touches the player does not get past them to the other side |
| `aShieldStopsWhatItCanStop` | Whether a shield can stop its blows |
| `whatHurlsThePlayerOverADropDoesSoBehindAShieldToo` | A mob that hurls the player does so behind a shield, too, which costs all of their health at a deep drop |
| `aRavagerThrowsThePlayerFarBehindAShieldEveryOtherTime` | A ravager throws the player much farther than a hoglin when a shield stops its blow, but only every other time |
| `theRoomIsTheLeastUntilThen` | How far it stays out of its reach at least, as long as it can strike |

## ShotTest

Whether an arrow hits.

| Test | What it checks |
|---|---|
| `oneInTheAirHitsWhoeverStandsInItsWay` | One in the air hits who stands in its way |
| `oneInTheAirMissesWhoeverGetsOutOfItsWay` | But not who gets out of its way |
| `oneThatIsPastThePlayerDoesNotMatter` | One that has flown past does not matter |
| `oneThatWillBeShotMostlyHitsWhoeverStandsOrWalksInItsLine` | One about to be shot mostly hits who stands or walks along its line, but it strays |
| `oneThatWillBeShotMissesWhoeverRunsAcross` | It misses who runs across, if there is time for it |
| `oneThatMayBeShotAnyMomentIsAsLikelyInEach` | When it is not known when it is shot, each moment is as likely |
| `mostStrayByLittle` | Arrows stray to both sides, and mostly by little, as in vanilla |
| `oneThatWasJustShotIsNarrower` | One that was just shot hits less far beside it, as in vanilla |
| `tellsWhenItIsAtThePlayer` | In how many ticks it is at the player |
| `oneInTheAirIsNearerLater` | Where one in the air is some ticks later |
| `anArcherShootsLaterAtWhereThePlayerStands` | One about to be shot is nearer to that later, or in the air on its way to where the player stands |
| `oneThatHasGotToThePlayerByThenIsNoneToGetAwayFrom` | One that has got to the player by then is none to get away from any more |
| `aCrossbowThatIsLoadedAtFirstSightCanShootAtOnce` | A crossbow that is loaded when the player first sees it can shoot at once; one that they have seen being loaded needs its time |

## SeenBlowsTest

When a mob has struck last, as far as the player sees that.

| Test | What it checks |
|---|---|
| `aMobStrikesWhenItBeginsToSwingAnArm` | A mob strikes when it begins to swing an arm, not in each tick in which it does |
| `aMobOnItsHindLegsStrikesWhenItComesDown` | A polar bear strikes when it comes down from its hind legs |
| `whatHasRestedOrWasNotSeenMayStrikeAtAnyTime` | One that has rested long enough, or was not seen to strike, may do so at any time |

## BlastTest

What the blast of a creeper costs.

| Test | What it checks |
|---|---|
| `costsWhatItDoesWhereThePlayerIsThen` | It costs what it does at the distance at which the player is then |
| `doesNotComeToItWhenThePlayerHasGotAwayOrItIsDead` | None when the player has got away or the creeper is dead before |
| `whatIsLaterThanThePathGoesDoesNotMatterYet` | What is later than they look ahead does not matter yet |
| `itIsBetterToGetAwayAtOnceThanAtTheLastMoment` | It is better to get away at once than at the last moment |

## RefugeTest

Where the player goes in a fight.

| Test | What it checks |
|---|---|
| `besideAMobThePlayerReachesIt` | Beside a mob is where the player reaches it, with nothing like glass in between |
| `fromAboveThePlayerGetsCloserToALowMob` | From a ledge the player gets closer to a low mob than to a high one, or down to it |
| `theWayToAMobIsAtLeastTheStepsUntilItIsInReach` | The way there is never estimated too long |
| `awayIsFarFromAllOfThem` | Away is 20 blocks from all of them |
| `theWayAwayDoesNotLeadPastThem` | The way there does not lead past them |
| `awayIsRatherWhereThePlayerWasGoing` | It rather leads where the player was going |
| `whoeverGetsAwayTurnsBackFromAMobOnTheirWay` | With a mob between them and where they were going, they first go the other way |
| `hiddenIsWhereNobodySeesThem` | Hidden is where no archer sees the player |
| `aroundAPlaceThePlayerIsNeitherTooNearNorTooFar` | Around a place is between two distances from it, at any height, and the way there is never estimated too long |
| `aroundAPlaceNothingHurtsWhereThePlayerStands` | They stand there only where it fits and nothing hurts them, and rather do not walk where something does |
| `safestIsWhereTheLeastHappens` | The next place where nothing happens to them, or else the nearest of those where the least does, and never one where they may not stop |
| `anyOfSeveralPlacesWillDo` | Of several places, the nearest counts, and the way there is never estimated too long |

## BlowTest

What one blow costs, and several in a row.

| Test | What it checks |
|---|---|
| `theDirectionIsWhereThePlayerWouldHaveToLook` | The direction of a blow is where the player has to look to face it |
| `turnsTheShorterWayAround` | A turn goes the shorter way around |
| `aShieldStopsWhatComesFromTheHalfInFront` | A shield stops what comes from the half in front |
| `whatMayStrikeBesideItsDirectionIsStoppedInPart` | An arrow may enter the body beside its direction, so it is stopped in part unless the player faces it |
| `ofTwoBlowsAtOnceOnlyTheWorseOneCounts` | Within 10 ticks only the worst blow counts, as in vanilla |
| `theLastHitStillCovers` | So does the last hit that the player has taken |
| `whatTheShieldStopsNeitherCostsNorCovers` | What the shield stops costs nothing, and the next blow counts |
| `whatMayLandCoversAsOftenAsItDoes` | A blow that lands 1 time in 10 makes the next one cost less as often, for 10 ticks |
| `whetherOneLandsMattersForAllThatComeAfterIt` | Of three blows, whether the first one lands decides which of the others counts |
| `aBlowThatMayLandKeepsTheNextOneFromThrowingThemAsOftenAsItDoes` | A blow that would throw the player to their death does so as often as the one right before it misses |
| `isWhatAllWaysComeToTogether` | 500 random rows of blows come to what all ways in which they can land or miss come to, one by one |
| `onlyWhatHitsThemAnewThrowsThem` | A blow within 10 ticks after another one does not throw the player |
| `theyDieAsLikelyAsWhatIsLeftIsLost` | The player dies as likely as all that is left is lost |
| `aFallIsTheirEndAsLikelyAsItCostsAllThatIsLeft` | A blow that throws the player to their death one time in three is the end of them one time in three, not a third of their health |

## FacingTest

Where to look behind a shield.

| Test | What it checks |
|---|---|
| `looksWhereItDidWhenNothingComesThatAShieldStops` | Where it was, when nothing comes that a shield stops |
| `looksBetweenThoseThatAreAllInFrontThen` | Between all of them, when all are in front then |
| `looksAtWhatComesFirstAndThenAtTheNextOne` | Otherwise at what comes first, then at the next |
| `ofTwoThatComeTogetherItStopsTheWorseOne` | At the worse one when two come at once from opposite sides |
| `directionsThatAreAboutTheSameCountAsOne` | Directions that are about the same count as one |
| `looksRightAtAnArrow` | Right at an arrow, which could get past the shield otherwise |

## FallsTest

What it costs to be thrown.

| Test | What it checks |
|---|---|
| `aBlowFromTheOtherSideThrowsThemOverTheEdge` | A blow that throws the player over a drop without ground costs all of their health |
| `itDependsOnWhereTheyAreThen` | What counts is where they are when it lands |
| `inAnyDirectionItIsAsLikelyAsThereAreWaysToIt` | To be thrown in any direction leads over the edge as often as there are ways to it |
| `costsAsMuchAsItIsDeep` | A fall costs as much as in vanilla, by how deep it is from the highest point of the throw |
| `reckonsWithTheWorstOnTheWay` | A ledge on which they could land does not hide the drop behind it |
| `aRavagerThrowsThemFarther` | A blow of a ravager throws the player farther than others |
| `behindAShieldItDependsOnTheMobToo` | A blow that a shield stops still throws the player: not at all, a little in any direction, or far away from the mob |
| `waterAndFencesAreNoFall` | To be thrown into water or against a fence costs nothing, into lava all of their health |
| `followsTheFeet` | Their feet are followed over steps on the way |

## FireballTest

How the fireball of a blaze flies.

| Test | What it checks |
|---|---|
| `getsFasterWithEveryTick` | It gets faster with every tick, as in vanilla |
| `isAsFastAsWhatGetsThereAtTheSameTime` | For the rules that reckon with an even speed, it is as fast as an arrow that gets there at the same time |
| `oneThatIsNotPushedNeverGetsFar` | One that stands still has no speed, and to reckon that comes to an end |

## HitBackTest

When the player hits a fireball back that they reach from 3 blocks away.

| Test | What it checks |
|---|---|
| `waitsForWhatIsTooFarAway` | They do nothing about one that is not in reach in the next tick either |
| `aimsATickBeforeItIsInReach` | They look at who shot it a tick before it comes into reach |
| `hitsAsSoonAsItIsInReach` | They hit it in the tick in which it is in reach |
| `aimsFirstAtWhatIsInReachAllAtOnce` | One that is in reach before they have looked there is aimed at first |
| `hitsAtOnceWhenItIsThereInTheNextTick` | When it is at them in the next tick, they hit it without that |
| `leavesAloneWhatFliesAway` | One that flies away is left alone |

## HitsTest

Which mobs the player hits next, and when.

| Test | What it checks |
|---|---|
| `hitsAtOnceWhatIsInReach` | What is in reach is hit at once, and the hit lands 2 ticks later |
| `waitsUntilItComesOrTheNextHitCounts` | Anything else when it comes into reach or the hit counts |
| `hitsTheNearestFirstAndTheNextOneInTheNextTick` | The nearest first, and the next one in the next tick |
| `waitsForTheAnswerToTheLastHit` | Not before the last hit has been answered |
| `whatWasSentAlreadyLandsWithoutAnotherHit` | A hit that was sent already lands by itself |
| `whatIsBehindSomethingCannotBeHitNow` | What is behind something cannot be hit now, but maybe later |
| `doesNotForeseeAHitFromWhereABlockIsInBetween` | A hit is foreseen only from where no block is between the player and the mob |
| `aHitSavesAsMuchAsItsChargeAllows` | A hit right after another one does little, and saves as little |
| `oneHitAtSomeMomentOrNone` | A single hit at some moment, or none |
| `tellsWhichHitKills` | Which hit kills the mob, which only a charged one is trusted to do |

## ForecastTest

What hurts the player on one way.

| Test | What it checks |
|---|---|
| `theFartherAheadTheServerIsTheMoreBlowsLand` | The farther the server is ahead of what is shown, the sooner a blow lands |
| `theBlowsOfAllAreInTheOrderInWhichTheyLand` | Blows, arrows and explosions are in the order in which they land |
| `theLossIsWhatItIsOnAverage` | The loss is the average of what may happen, less what a shield stops |
| `tellsHowLikelyItKillsThePlayer` | How likely it is that the player loses all of their health |
| `aFallOnTheWayCostsWhatItDoesUnlessSomethingHoldsThemUpBefore` | A fall on the way costs its health, but not when a mob holds the player up before |
| `toBeThrownOverADropCostsAllOfTheirHealth` | To be thrown over a deep drop costs all of it, by a blow or an arrow |
| `whatIsNearEnoughToTheGoalIsAsGood` | Near enough to the goal is as good as there |
| `whoLeavesDoesNotCareAboutHits` | Who gets away does not mind hitting nothing |
| `whoHasWaitedLongEnoughHasToGetOn` | Who has waited long enough has to hit something or go on |
| `aHitThatComesTooLateDoesNotGetThemOn` | A hit that comes too late does not count for that |
| `noHitMakesUpForACreeperThatExplodes` | No hit makes up for a creeper that explodes |
| `whatIsKilledNeitherExplodesNorStrikes` | What the hit kills neither explodes nor strikes |
| `theFartherFromACreeperThatSwellsTheBetter` | The farther from a creeper that swells the better |
| `theMobHadBetterStayInTheMiddleOfTheWindow` | A mob had better stay well out of its reach |

## OutlookTest

Which of two ways to go on is better.

| Test | What it checks |
|---|---|
| `whatMattersMoreIsComparedFirst` | The order: danger, death, getting nowhere, health, the time of the next hit, room, the goal |
| `whatAHitSavesMakesUpForWhatItCosts` | A hit is worth it when it saves more health later than it costs now |
| `aSmallRiskIsAsGoodAsNone` | A small risk to die is as good as none |
| `nothingIsBetterThanAtBest` | No way after a hit turns out better than the best that is reckoned for it |
| `roundingDoesNotMatter` | Rounding makes no way better |

## EvasionTest

What the player does when they are shot at while they shoot with the bow.

| Test | What it checks |
|---|---|
| `goesOnWithTheBowWhenNothingComes` | They go on with the bow when nothing comes |
| `stepsAsideFromAnArrow` | They step aside from an arrow rather than to take the shield |
| `shootsFirstWhenThereIsTimeToStepAsideAfterwards` | They shoot first when they can still step aside after that |
| `takesTheShieldWhereThereIsNoRoom` | They take the shield where to step aside does not help, if they have one, and it is up in time |
| `shootsWhateverComesAfterTheyHaveWaitedForLong` | After 5 seconds without a shot they are held up, and shoot the next arrow whatever comes |

## DodgeTest

What the player does against mobs that they do not fight, while they do something else.

| Test | What it checks |
|---|---|
| `goesOnWhenNothingComes` | They go on when nothing comes, also when something else has moved them |
| `stepsAsideFromAnArrowAndGoesBack` | They step aside from an arrow and go back after it |
| `goesOnFromWhereTheyAreWhenTheyDoNotGetBack` | Who does not get back within a second goes on from where they are |
| `theTimeToGetBackBeginsAfterTheLastArrow` | Another arrow gives them that second again |
| `takesTheShieldWhereToStepAsideDoesNotHelp` | They take the shield only where to step aside does not help, and stay where they are |
| `goesOnWhenNothingHelps` | They go on when neither is any better |
| `whoOnlyStopsIsNotAway` | Who only stops for a moment has nothing to go back to |

## UnbeatenTest

When the player fights those again that a fight has left alive.

| Test | What it checks |
|---|---|
| `whatNoFightHasLeftAliveIsFought` | A mob that no fight has left alive is fought |
| `whatIsOutOfReachIsLeftAloneUntilThereIsAWayToIt` | One out of reach is left alone until there is a way to it |
| `theAiHasTimeToGetAwayBeforeTheNextFight` | For 10 seconds not even a way to it begins a fight |
| `whatComesIntoReachIsFoughtAtOnce` | One that comes into reach is fought at once |
| `looksForAWayOnlyNowAndThen` | A way to it is looked for once a second |
| `whatHitsDoNothingToIsLeftAloneUntilSomethingHurtsIt` | One that hits do nothing to is left alone until something hurts it |

## PatienceTest

How long the player waits for a better moment.

| Test | What it checks |
|---|---|
| `isOverWhenAWholeRoundHasBroughtNothing` | After 20 ticks without getting on, it is over |
| `thenOneMoreRoundIsLeftAndGetsShorter` | Then one more round is left to choose a moment, and it runs out |
| `aHitBeginsANewRound` | A hit begins anew |
| `stepsMakeUpForWhatWasWaited` | Each step makes up for three ticks |
| `whoGoesOnNowAndThenMayWaitInBetween` | Who goes on in a quarter of the time may wait in between |
| `nobodyHurriesWhileItPassesByItself` | There is no hurry while a creeper swells, and that time does not count |

## FootworkTest

Which way the player steps in a fight.

| Test | What it checks |
|---|---|
| `standsWhenNothingIsToBeDone` | They stand when nothing is around |
| `sprintsToWhereThePlayerWantsToBe` | They sprint to where they want to be, and stop near enough |
| `sprintsAllAlongARoute` | On a route to somewhere farther away, straight or at an angle, they sprint in every tick |
| `takesASmallStepToAPlaceNearby` | They also take a small step, when they could go past the place |
| `walksWhenThePlayerMayNotSprint` | They walk when they may not sprint |
| `turnsAroundToSprint` | They turn around to sprint |
| `jumpsOntoAStep` | They jump onto a step |
| `getsDownToWhatTheyReachOnlyFromBelow` | They go over an edge to a mob that they reach on the way down, but hardly from above |
| `doesNotGetDownToWhereABlowThrowsThemIntoTheDeep` | They do not get down to a mob on a narrow ledge that could throw them into the deep |
| `getsDownToWhereABlowThrowsThemOnlyALittleDeeper` | They do when the ground beside the ledge is only 5 blocks deeper |
| `whoHasWaitedLongEnoughGoesTheShortestWay` | They keep out of the reach of a mob at the goal, but go straight there once they have waited long enough |
| `whoHasWaitedLongEnoughDoesNotWaitForAHitToGoOnAfterIt` | And they do not wait for a hit that never comes, as through a floor, to go on after it |
| `waitsForWhatIsPushedFarEnoughAway` | They stand while a zombie that they have hit is far enough away |
| `goesBackFromWhatIsHardlyPushed` | They go back from a hoglin that they have hit |
| `waitsForWhatIsHardlyPushedBecauseTheyCanStepBackAfterTheHit` | They do not go back from a hoglin before the hit, because they can do so after it |
| `waitsBehindTheShieldForWhatIsTooFastToGetAwayFrom` | They stand behind a shield when going back does not help |
| `doesNotStandBehindTheShieldWhereARavagerThrowsThemOverADrop` | They do not stand behind a shield where a ravager would throw them over a drop |
| `hitsWhatIsInReachAtOnce` | They hit what is in reach at once |
| `behindTheShieldHitsRightAfterABlow` | Behind a shield they hit right after a blow, and not when one is coming |
| `doesNotTryToRunThroughAMob` | They do not lower the shield to run through a mob that is in their way |
| `takesThatMomentAlsoWithLittleHealth` | They also do so with little health left |
| `aWholeFightBehindTheShieldCostsNothing` | Tick by tick, a whole fight behind the shield: one hit after each blow, and none gets through |
| `aShieldStopsNothingUntilItIsUp` | A shield that is not up yet stops nothing |
| `whoHasWaitedLongEnoughHitsAnyway` | After waiting for long enough they hit all the same, at the best moment that is left |
| `hitsRatherThanFleesWhatTheHitKills` | They hit what the hit kills, although its next blow would kill them |
| `hitsACalmMobAtOnce` | They hit a calm mob at once, also from behind a shield |
| `staysWhereThereIsNoGroundToGoOn` | Without ground around them, as in water, they stay and choose the moment for a hit |
| `whoLeavesDoesNotStandBehindTheShieldToHit` | Who gets away does not stop to hit |
| `looksAtTheArrowBehindTheShield` | Behind a shield they turn to an arrow |
| `goesToAMobToHitItSooner` | They go to a mob when that costs nothing and the hit lands sooner |
| `goesOutOfTheWayOfAnArrow` | They step aside from an arrow |
| `foreseesWhatComesOfGoingOn` | To stand before an arrow costs health, and to step aside does not |
| `anArcherMattersWhenItIsAboutToShoot` | An arrow counts only when they have to begin with something against it, which is earlier with a shield |
| `isUnderFireOfWhatIsShotNowOrExplodesButNotOfBlows` | An arrow that comes now and a creeper that swells count as fire; a later arrow and a mob that strikes do not |
| `aStepLeadsToWhatIsAheadOfItAndNotToTheSide` | A step leads to what is ahead of it or half to the side, whichever keys it takes, and not to what is at the side or behind |
| `getsAwayFromACreeperThatSwells` | They get away from a creeper that swells until it is far enough, also with a shield |
| `ratherTakesABlowThanFallsIntoADrop` | They rather take a blow than fall down where there is no floor in sight |
| `ratherGoesDownADropThanBeStruckWhenThatCostsLess` | With a wall behind them they step down 4 blocks when the blow would cost more, but not when the fall would, nor into lava |
| `aHitAfterASprintPushesAwayOnlyWhatThePlayerHasLookedAt` | After a sprint they hit only what they have looked at, because the push goes that way |

## HuntProgressTest

When the player looks for a new way to an animal, and when they let it go.

| Test | What it checks |
|---|---|
| `aWayIsLookedForAtOnce` | The first tick looks for a way, the next goes on |
| `whenTheAnimalHasMovedANewWayIsLookedForButNotTooOften` | When the animal has moved, a new way is looked for once a second |
| `whenItHasHardlyMovedTheWayIsStillGood` | When it has moved at most 2 blocks, it is not |
| `afterTheWalkANewWayIsLookedFor` | At the end of the way, a new one is looked for |
| `pastADoorOrUpAWallANewWayIsLookedForAtOnce` | Past a door or up a wall, a new one is looked for at once |
| `onlyTheTimeEndsIt` | It is let go after 30 seconds, and not before, however far it runs |
| `withoutAWaySeveralTimesInARowItIsLeftForAnother` | Without a way 3 times in a row it is left for another, which gets as many tries |

## PenTest

Whether an animal to which there is no way may be in the fence of somebody.

| Test | What it checks |
|---|---|
| `aFenceShutsItIn` | An animal in a closed fence is shut in |
| `anOpenGateDoesNot` | With a gap in the fence it is not |
| `aLedgeFromWhichItCanJumpDownDoesNot` | Nor is one on a ledge that is too high for the player, from which it can jump down |
| `whereAPlayerHasNoRoomItIsAboutThePlaceBesideIt` | Under a low ceiling, it depends on whether there is a way from the place beside it |
| `outOfAHollowItCanStepDown` | In a hollow one block high, or held up only by its edge, the ground one block lower in front of it counts, and a fence around that shuts it in |
| `fromTooHighUpItDoesNotStepDown` | It steps down 3 blocks, and not 4 |
| `inTheMiddleOfAJumpItIsAboutTheGroundBelow` | In the middle of a jump, it depends on the ground below it |
| `withFencesRightAroundItItIsShutIn` | With a fence on each side and no such place, it is shut in |

## ApproachTest

Whether somebody comes, or only moves.

| Test | What it checks |
|---|---|
| `whoeverIsNearerThanEverBeforeComes` | Whoever is nearer than ever before comes |
| `whoeverStandsOrGoesAwayDoesNot` | Whoever stands or goes away does not |
| `whoeverGoesBackAndForthDoesNot` | Nor does whoever only makes up for what they went back |
| `whoeverComesBackAfterAWhileDoes` | Who has gone away and comes back does, once they are nearer than in the last ticks |
| `whoeverStandsDoesNotWhereverTheOtherGoes` | Nor whoever stands while the other one comes to them |
| `whoeverFollowsComes` | Whoever goes after somebody who goes away comes when they get nearer to where that one is now |
| `whoeverWasThrownAwayComesAgainFromThere` | After a blow, it counts from where that has thrown them |
| `whoeverAHitDoesNotMoveDoesNotCome` | A blow that does not move them does not make them come |
| `countsForHowLongTheyHaveNotCome` | It counts the ticks since they last came |
| `whoeverAHitThrowsDoesNotStand` | The ticks in which a blow throws them do not count, neither as coming nor as standing |

## DragonFlightTest

Where a dragon that charges flies, against what was written down of a real one.

| Test | What it checks |
|---|---|
| `fliesAsARealOneDid` | 20, 40 and 60 ticks later it is at most a block away from where the real one was |
| `goesOnStraightWhereNobodyKnowsWhereItWantsToGo` | Without a target it flies straight on |
| `turnsAndClimbsNoFasterThanItCan` | It turns and climbs only a little in a tick, also when the target is behind it or right above it |
| `whereItWantsToGoItHardlyMoves` | At its target there is no direction to fly to |
| `aDirectionIsTheSameAfterAWholeTurn` | Directions are told from -180 up to 180 degrees |

## SweepTest

Whether a dragon touches the player where they are or go.

| Test | What it checks |
|---|---|
| `aChargeTouchesWhoeverStays` | The charge of a real dragon touches whoever stays when it really did, give or take 2 ticks |
| `whoeverRunsFarEnoughToTheSideInTimeIsNotTouched` | 14 blocks to the side are enough, 5 are not, and 10 ticks before it comes it is too late |
| `aChargeGoesOnBehindThePlayer` | It also touches whoever stands behind the place that it charges at |
| `aChargeThatNeverGetsThereEndsToo` | A charge at something very far away is reckoned with only for a while |
| `oneThatFliesOnTouchesWhatIsInItsWay` | One that flies straight on touches what is in its way in the time that is looked at, and not who is beside, above or below it |
| `whereItIsOrWillBeItIsNotAway` | It is not away from where it is now or will be, also when it should be past by then |
| `hitsTheLessTheFartherFromItsMiddle` | Each part of it that touches the player counts in each tick, and nothing counts for who is beside it by then |
| `whoeverRaisesTheShieldStopsOnTheWay` | Who wants to cross its way too late counts as hit where they stop to raise the shield, and who goes back a little does not. Who runs on without a shield is hit less often |
| `goesAlongTheWayAtTheirSpeed` | On a way with corners, what counts is where the player is by then, walking or sprinting |

## DragonProgressTest

What the player does next in the fight with the ender dragon.

| Test | What it checks |
|---|---|
| `theyWaitUntilItSitsAndHitItThen` | While it flies and lands they wait, and when it sits they hit it |
| `withTooLittleHealthTheyGoAwayWhateverItDoesAndStopThere` | With too little health they go away, whatever it does, and the fight stops when they are there |
| `whenTheyHaveHealedOnTheWayTheyGoOn` | When they have enough again on the way, they go on |
| `afterAWhileTheyGoAwayOnceItFliesAndStopThere` | After a while the fight stops when it has flown up, not while it lands or sits |
| `noCallTakesLongerThanTheAiWaits` | A fight ends in the time that a call may take, whatever it does |
| `whatTheyNeedToGetOutOfItsWayCountsToo` | The time in which they get out of its way counts for that, too |
| `whenItIsDeadTheyWaitForTheWayBack` | When it dies, they wait until it is gone and a second longer, however little health they have. They go near only when it has no health left |
| `theyDoNotWaitForTheWayBackLongerThanTheAiWaits` | But no longer than a call may take |
| `oneThatIsGoneForAMomentComesBack` | When they do not know where it is, they wait 10 seconds for it |

## DragonRulesTest

What the ender dragon does to the player, and what the AI is told of the fight.

| Test | What it checks |
|---|---|
| `aPassIsAllThatItDoesAtOnce` | A pass costs a blow of its head and a second in its breath |
| `whomAPassCouldKillDoesNotBegin` | Whom that could kill does not begin; the error says how much it is and where to rest |
| `whoCannotGetThereIsToldWhereItLands` | Without a way, the error says where it lands |
| `whenItGoesOnTheReplySaysHowItIs` | When a call ends before the fight, the reply says how much health both have |
| `endCrystalsComeFirst` | With end crystals it is not fought, and the hint says to shoot them, or without a bow to let them explode by hand |
| `whoeverStopsWithLittleHealthIsToldHowMuchIsEnough` | Who stops with little health is told where to rest, and how much health is enough |
| `whomEvenFullHealthDoesNotSaveIsToldToWearBetterArmor` | When even full health is too little, the hint says to put on better armor |
| `oneThatIsOutOfSightIsLookedForInTheMiddle` | One that is out of sight is looked for in the middle of the end, and is dead when it is not there |
| `afterItsDeathTheReplyNamesTheWayBack` | After its death the reply names the way back, or says how to find it when it is not open yet |

## CrystalSpotTest

From where the player hits an end crystal by hand, and the way up to there, on pillars like those of vanilla.

| Test | What it checks |
|---|---|
| `besideASmallPillarThePlayerGetsStraightUpToWhereTheyHitIt` | Beside a narrow pillar they get straight up to where they hit it |
| `besideALargerOneTheyStepOntoIt` | Beside a wide one they get up at its rim and step onto it |
| `thereIsOneToEachSide` | There is a way up on each of the four sides |
| `whoeverIsOnThePillarNeedsOneBlockUnderTheirFeet` | On the pillar already, they need one block under their feet |
| `theFootIsOnWhateverIsBelow` | The way up begins on whatever is below, such as blocks from before |
| `sidesWithoutRoomOrAFloorAreLeftOut` | A side without room or without a floor to stand on is left out |
| `aCrystalOnSomethingElseHasNone` | On open ground there is no such way |
| `whatHidesThePlayerIsPlacedOnAnotherBlock` | The block that hides them lies on another one, which is placed first when it is missing |
| `theCageIsOpenedWhereThePlayerLooksThrough` | Of a cage they break the two iron bars in the way |
| `theWayUpIsAboveItsFoot` | Only places above its foot are on the way up |

## CrystalRulesTest

When not to climb up to an end crystal, and the texts for the AI.

| Test | What it checks |
|---|---|
| `saysThatThereIsNone` | The text when there is no end crystal |
| `whoeverIsAlmostDeadDoesNotTryIt` | With 2 health or less it is refused |
| `saysWhatIsMissingForTheWayUp` | The texts without room, with too few blocks, with none left, and when it would take too long |
| `aFallThatWouldKillThemIsNotRisked` | With the dragon around, a height from which its blow and the fall would together cost all of the health is refused, and one block less is not |
| `saysWhereTheWayUpBegins` | Without a way, or too far away, the error says where the way up begins |
| `whatWentWrongOnTheWayUpLeadsBackToAttack` | When a part of the way did not work, such as placing a block, the next step is `attack`, not the tool for that part |
| `saysWhereDragonsBreathIsInTheWay` | When dragon's breath is in the way up or down, the error says so, and that it is gone after a while |
| `saysWhyItDidNotExplode` | The texts when nothing hides the player, when it did not explode, when something else did it, and when they were moved off |
| `anErrorSaysWhatIsStillThere` | An error says whether it has exploded and which blocks are left |
| `tellsOfTheExplosion` | The reply on the ground, after they were pushed off, and when they are still up there |
