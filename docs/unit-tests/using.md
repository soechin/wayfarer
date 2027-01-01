# Using items (`core/using`)

## UseRulesTest

Which items `use` works with, and what the AI is told about the others.

| Test | What it checks |
|---|---|
| `whatThePlayerCarriesCanBeUsed` | An item that it works with and that the player carries is not refused |
| `usesAnItemOnAPlaceSeveralTimes` | `count` may be 1 to 64 with a position |
| `needNotBeToldHowOften` | It may be left out |
| `refusesToUseItNeverOrTooOften` | 0 and 65 are refused |
| `usesItOnlyOnceOnAnAnimal` | It is refused without a position |
| `tellsHowOftenItWasUsedBeforeItEndedEarly` | The error for a call that ends early says after how many uses, or nothing when there was none |
| `tellsOfAUseThatTheServerMayStillCarryOut` | It also tells of a use that the server has not confirmed yet |
| `anErrorThatComesAfterSomeUsesSaysSo` | An error that comes after some uses says how many there were |
| `whatIsNotCarriedCannotBeUsed` | One they do not carry is refused, and the reason names each item to use once |
| `saysWhenThereIsNothingToUse` | Or it says that there is none, and to get something first |
| `anItemItDoesNotWorkWithIsRefused` | An item that it does not work with is refused, and the reason names those it works with |
| `namesTheToolForSuchAnItem` | When another tool is for that item, the hint names it |
| `whatAnimalsTakeCanBeUsed` | An item that is only for animals is not refused either |
| `listsWhatAnimalsTakeToo` | The reason names what the player carries for animals, too |
| `knowsWhatIsForPlaces` | It tells items for a place from others |
| `knowsWhatIsThrown` | It tells items that can be thrown from others |
| `whenTheBlockStaysAsItWasTheNextStepDependsOnTheBlock` | After an unchanged composter or grass block the hint names the next step; for a sapling there is none |

## UseTargetTest

Whether the AI has named one target, and one that the item takes.

| Test | What it checks |
|---|---|
| `anItemForPlacesTakesAPosition` | An item for places may be used on a position |
| `anItemForAnimalsTakesAnAnimalOfThatKind` | An item for animals may be used on a kind that it is for |
| `theKindMayBeWrittenInFull` | The kind may have `minecraft:` in front |
| `anItemForBothTakesEither` | A bucket may be used on either |
| `anItemForPlacesTakesNoAnimal` | An item for places is refused for an animal; the hint asks for a position |
| `anItemForAnimalsTakesNoPosition` | An item for animals is refused for a position; the hint lists the kinds |
| `anotherKindOfAnimalIsRefused` | So is a kind that the item is not for |
| `namesTheToolThatDoesSomethingElseWithTheItem` | When another tool uses the item in another way, the hint names it, too |
| `withoutATargetTheHintNamesAllThatTheItemTakes` | Without a target, the hint names all that the item takes |
| `whatIsThrownNeedsNoTarget` | An ender eye may be used without a target |
| `theHintSaysThatItCanBeThrown` | When it is refused for an animal, the hint says that it can be thrown |
| `anyPartOfATargetIsMoreThanNothing` | One coordinate or an animal is enough for a target, though not for a complete one |
| `onlyAWholePositionAloneIsAPlace` | A place is all three coordinates and no animal |
| `twoTargetsAreRefused` | A position and an animal together are refused, also when the position is incomplete |
| `aPartOfAPositionIsRefused` | An incomplete position is refused; the reason names what is missing |

## AnimalRulesTest

Which of several animals an item is used on.

| Test | What it checks |
|---|---|
| `theNearestIsTaken` | The nearest one is taken |
| `oneThatItDoesNothingToIsPassedOver` | One that the item does nothing to is passed over |
| `oneThatThePlayerCannotClickOnIsPassedOver` | So is one that the player cannot see or reach |
| `aGrownOneComesBeforeAYoungOne` | A grown one is taken before a young one that is nearer |
| `aYoungOneIsTakenWhenThereIsNoOther` | A young one is taken when no grown one is left |
| `saysHowFarTheNextOneIs` | Out of reach, the reason names the nearest one that the item does something to, and how far away it is |
| `allThatThePlayerCannotClickOnFromHereAreWorthTheWay` | All that are too far away or behind something are told, the nearest first: no young one beside a grown one, and none when the player can click on one from where they stand |
| `saysWhatIsInFrontOfIt` | Near enough but hidden, the reason names what is in front of it |
| `saysWhenThereIsNone` | Without any of the kind, it says so |
| `countsWhyItDoesNothingToAny` | When the item does nothing to any, the reason counts them by why, and the hint sends the player to others farther away |
| `tellsWhatHelpsToKnowAboutEachReason` | The hint also tells what helps to know about each reason, such as when the wool comes back |
| `tellsWhyAnAnimalIsNotTamed` | The same for one that is tame already, and for a wolf that is angry, with when to call it again |
| `tellsWhyAPetIsNotHealed` | The same for a pet that is not hurt, and for one that is somebody else's |
| `saysHowAShyOneComesToThePlayer` | Too far away from one that runs away from players, the reason says when it comes by itself |
| `saysWhenNoShyOneComes` | When none has come, the reason says for how long the player stood still |
| `tellsWhyAPiglinTakesNoGold` | The same for piglins: a brute, one that is after somebody, and one that holds gold already. When to call it again comes before the search for others, and what is only good to know after it |
| `namesAnotherOneWhenEnoughWereTried` | After as many as are tried, the hint names one that was not |

## AnimalProgressTest

What to do in each game tick of using an item on an animal.

| Test | What it checks |
|---|---|
| `itIsDoneOnceTheServerHasDoneIt` | It clicks, waits, and is done when the server has done it |
| `theServerCanAnswerBeforeTheNextTick` | That can be in the tick after the click |
| `anotherAnimalIsTriedWhenNothingComesOfIt` | When nothing comes of it, it goes on to another animal |
| `onlySomeAnimalsAreTried` | After five of them it gives up |
| `somethingThatStaysInTheWayEndsIt` | It ends when no click was possible for too long |
| `itGoesOnWithAnotherUse` | After it is done, it clicks again for the next use, and counts them |
| `theWaitsBeforeAllUsesCountTogether` | The waits before all uses together have one limit |
| `theLongestCourseEndsWithinTheMostTicks` | The longest course takes as many ticks as the action has at most |

## PetOrderTest

What the player can tell their pets, and which one.

| Test | What it checks |
|---|---|
| `takesWhatItCanTellToAPet` | `sit` and `stand` are orders |
| `refusesWhatNeverSits` | A kind that never sits is refused, and the hint names those that do |
| `refusesAnythingElseToDo` | Any other order is refused, and the hint names the two |
| `theNearestIsToldAlsoWhenItIsYoung` | The nearest one is told, be it young or grown, also when the player has to go there |
| `nothingIsToBeDoneWhenAllOfTheirOwnDoSo` | When all of the player's own do so already it is a success with `changed=false`, whatever wild ones and pets of others are around |
| `saysWhyNoneCanBeTold` | When none can be told, the reason counts them by why |
| `oneThatCannotNowIsNotTakenForOneThatDoesSo` | One of their own in water is no reason for `changed=false`, and the hint says when to call it again |
| `saysHowManyMoreThereAre` | The reply says how many others do not do so yet, and nothing when there is none |
| `saysWhatKeptItFromThat` | The errors for a pet that did not obey, for one that is gone, and for full hands |
| `saysWhenTheServerMayStillDoIt` | The error for a call that ends after the click says that there was one |

## OrderProgressTest

What to do in each game tick of telling a pet to sit down or to get up.

| Test | What it checks |
|---|---|
| `isDoneWhenThePetDoesIt` | It clicks, waits, and is done when the pet does it |
| `clicksOnceMoreWhenThePetHadThatOrderAlready` | When nothing is to be seen after a click, it clicks once more |
| `givesUpAfterTheSecondClick` | After the second one it gives up |
| `waitsLongerForOneThatIsToSitDown` | It waits 6 seconds for a pet to sit down, because its owner can have been hurt |
| `givesUpWhenNoClickIsPossible` | It ends when no click was possible for 3 seconds |
| `endsWithinItsTime` | The longest course takes no longer than the action may |

## BarterRulesTest

When the player does not barter with piglins.

| Test | What it checks |
|---|---|
| `givesFromOneToAStack` | 1 to 64 ingots, or none said, are fine; 0 and 65 are refused |
| `needsSomethingThatCalmsPiglins` | Without gold armor it is refused, and the hint names a piece to equip, or one to craft |
| `saysThatThereIsNoPiglin` | Without a piglin or a brute near, it says so |
| `saysWhatKeepsThePlayerFromClicking` | The reason names what the player is busy with, or that something is in the way |
| `saysWhyAPiglinCanLeaveTheGold` | When the piglin does not take the ingot, the hint tells the reasons that only the server knows |
| `saysThatThePiglinKeepsLooking` | When it never puts the ingot away, the reason says so |

## GiftProgressTest

What to do in each tick with one gold ingot, from the click until the piglin has looked at it.

| Test | What it checks |
|---|---|
| `isAnsweredOnceThePiglinHasPutTheGoldAway` | Click, wait, taken, wait while the piglin holds it, and answered when it does not any more |
| `theServerCanAnswerTheClickBeforeTheNextTick` | It can be taken at once |
| `thePiglinCanBeSeenWithTheGoldALittleLater` | The piglin has half a second to be seen with the ingot |
| `doesNotClickAgainWhenThePiglinTakesNothing` | When it is not taken for 5 seconds, it ends without another click |
| `norWhenTheKeyIsNoLongerSeenAsPressed` | Nor is there another one when the key no longer looks pressed |
| `somethingThatStaysInTheWayEndsIt` | When no click is possible for 3 seconds, it ends |
| `doesNotWaitForeverForAPiglinThatKeepsLooking` | It ends when the piglin looks for twice as long as in vanilla |
| `saysWhatIsNotKnownYet` | Nothing before the click, then whether it is taken, then what comes for it |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## BarterProgressTest

When a call to `barter` ends.

| Test | What it checks |
|---|---|
| `goesOnUntilThereAreEnough` | It goes on until as many are given as asked for |
| `enoughIsNotStoppedByAnythingElse` | With enough given, the reply has no `stopped`, also when the time is up and no gold is left |
| `givesNoMoreWhenTheTimeIsNearlyUp` | `stopped=time_up` from the tick on in which one more could take too long |
| `withoutGoldItDoesNotBegin` | Without an ingot, it is an error that says how to get one |
| `norGoOn` | When they run out after the first, it is `stopped=no_gold` |
| `theLastOneIsAnsweredInTime` | The last ingot and what comes for it fit into the 140 seconds |
| `whenSomethingHasHappenedItGivesNoMore` | When the work is to wind up, it gives no further ingot, and the reply says what to decide first |

## BartersTest

What the reply and the errors say of the ingots and of what came for them.

| Test | What it checks |
|---|---|
| `listsWhatThePlayerGotAndWhereTheRestIs` | One line per kind that the player got, and one with `pos` for what lies somewhere |
| `whatThePlayerGotOnlyAPartOfIsOneAllTheSame` | When the player got a part of a stack, that part and the rest have a line each, but count as one thing that came |
| `whatBecameOfItCanBeToldAnew` | What was told before is forgotten, and does not count twice |
| `saysHowManyBroughtNothing` | `for_nothing` counts the ingots for which nothing came |
| `anErrorBeforeAnythingWasGivenStaysAsItIs` | An error before the first ingot adds nothing |
| `anErrorSaysWhatWasGivenAndThrown` | One after that tells how many were given and what came, also what still flies |
| `anErrorSaysThatThePiglinStillLooksAtTheLastOne` | It says when something can still come for the last one |
| `anErrorSaysThatThePiglinMayHaveTakenOne` | It says when the server has not told yet whether the last one was taken, also when it is the first |

## BucketRulesTest

What a bucket and a bottle may take, and where water and lava may be poured.

| Test | What it checks |
|---|---|
| `whatFlowsFillsNoBucket` | Water or lava that flows is not taken |
| `anythingElseFillsNoBucketEither` | Neither is anything that is no water or lava |
| `aBottleTakesOnlyWater` | A glass bottle takes no lava and no water that flows |
| `namesTheSourcesThatThePlayerSees` | The hint names the sources in sight |
| `waterIsNotPouredWhereItEvaporates` | No water in the nether |
| `lavaDoesNotEvaporate` | Lava is not refused for that |
| `waterMayBePoured` | Water may be poured into an empty place |
| `nothingIsPouredIntoASourceOfTheSame` | Not into a source of the same |
| `waterIsNotPouredIntoASourceOfLava` | No water into a source of lava; the hint says how it becomes obsidian |
| `lavaIsPouredWhereItHardens` | Lava may be poured where it becomes obsidian, also in place of water |
| `lavaIsNotPouredWhereItWouldFlow` | Nowhere else; the hint says where |

## FireRulesTest

Where flint and steel may be used.

| Test | What it checks |
|---|---|
| `fireMayBeLitWhereNothingBurns` | Fire may be lit with nothing near that burns |
| `fireIsNotLitWhereItWouldSpread` | Not where it would spread to a block; the reason names that, and the hint says how far away is enough |
| `soulFireDoesNotSpread` | Soul fire may be lit there |
| `aPortalMayBeLitBesideWhatBurns` | So may a nether portal |
| `whatBurnsByItselfMayBeLit` | A candle may be lit |
| `whatBurnsAlreadyIsNotLit` | Not one that burns already |
| `nothingIsLitInWater` | Nor a campfire that is full of water; the hint says to place one elsewhere |
| `nothingIsLitThatWouldHurtThePlayer` | Nor one that the player stands in; the hint sends them beside it |

## CampfireRulesTest

When food can be cooked on a campfire.

| Test | What it checks |
|---|---|
| `foodCooksOnACampfireThatBurns` | On a campfire that burns and has room it can |
| `foodCooksOnNothingElse` | On another block it cannot; the hint says to name a campfire |
| `nothingCooksWithoutAFire` | Nor on one that does not burn; the hint says to light it |
| `aFullOneTakesNoMore` | Nor on a full one; the hint says after how long there is room again |

## HoneyRulesTest

When something can be taken out of a beehive or a bee nest.

| Test | What it checks |
|---|---|
| `aFullHiveInSmokeGivesHoney` | Out of a full one with smoke it can |
| `anotherBlockGivesNone` | Out of another block it cannot; the hint says which ones there are |
| `oneThatIsNotFullGivesNone` | Nor out of one that is not full; the reason says how full it is |
| `theBeesWouldAttackWithoutSmoke` | Nor without smoke; the hint says where a campfire has to be |

## TargetRulesTest

Which blocks an item does something to.

| Test | What it checks |
|---|---|
| `saysWhatAToolIsForWhenItDoesNothing` | A hoe, honeycomb or shears that do nothing to a block are refused; the hint says what it is for |
| `anotherItemThatDoesNothingIsForAnotherBlock` | The same for an item that the table does not know; the hint says to use it on another block |
| `namesWhatLiesOnTheGround` | When only what lies on the ground is in the way, the reason names it, and the hint says to break it |
| `doesNotSendToBreakWhatThePlayerMayNot` | The hint does not say so when the player may not break it, such as water |
| `aToolThatDoesNothingFromBelowNeedsAnotherSide` | When too little but the bottom is in sight, the hint says to go where the top is |
| `aComposterTakesPlants` | An item may be used on a composter that takes it |
| `aComposterTakesNothingElse` | Not another item; the hint says what a composter takes, and that a full one is emptied with any item |
| `boneMealMayBeUsedOnWhatGrows` | Bone meal may be used on a plant that can grow now |
| `boneMealIsNotUsedOnWhatNeverGrows` | Not on stone; the hint says what it is for |
| `boneMealIsNotUsedOnWhatDoesNotGrowNow` | Not on a plant that cannot grow now; the hint says what the reason can be |
| `anEyeMayBePutIntoAnEmptyFrame` | An ender eye may be put into an end portal frame without one |
| `anEyeGoesOnlyIntoAFrame` | Not into another block; the hint says where frames are |
| `aFrameTakesOneEye` | Not into a frame that has one |

## EyeRulesTest

When an ender eye that is thrown shows no way.

| Test | What it checks |
|---|---|
| `anEyeMayBeThrownInTheOverworld` | One may be thrown in the overworld |
| `aDimensionOfADataPackCanHaveStrongholds` | It may be tried in a dimension that vanilla does not have |
| `noEyeIsThrownInTheNetherOrTheEnd` | It is refused in the nether and in the end |
| `saysThatNoneWasUsedUpWhenNoneFlew` | When none flew, the error says that none was used up, and why that can be |
| `saysWhenTheEyeWasNotInSightForLongEnough` | When the eye was gone too soon or never seen, the error says that one was thrown |

## EyeFlightTest

What the flight of an ender eye tells of the stronghold.

| Test | What it checks |
|---|---|
| `anEyeThatHasHardlyMovedTellsNothing` | Less than a block of flight tells nothing |
| `afterABlockItTellsTheDirection` | A block is enough |
| `anEyeThatDivesStraightDownIsClearToo` | So is a block straight down |
| `namesAPointFarAlongTheWay` | The reply has the compass direction and a point 1000 blocks that way, at the height of the player |
| `theDirectionIsTheSameAfterTheFirstBlock` | The point is the same after 1 block and after the whole flight |
| `anEyeThatDivesIsNearTheStronghold` | An eye that dives is near, and the reply has where the stronghold begins |
| `anEyeThatRisesFasterThanItFliesToTheSideIsNear` | So is one below y=0 that rises more than it flies to the side |
| `anEyeThatIsStillOnItsWayTellsTheSamePlace` | The place is the same while the eye flies there and when it has arrived |
| `anEyeRightAboveAStrongholdTellsThePlaceToo` | Also when it has not flown to the side at all |
| `anEyeThatRisesToTheCornerOfAChunkIsNear` | One from below y=0 is near when it flies to a corner of a chunk, at any height that it stops |
| `anEyeThatPassesACornerElsewhereIsNotNear` | Not from above y=0, and not when the corner is more than 12 blocks away, behind the eye or beside its way |
| `withoutACornerOnItsWayAnEyeThatIsNotAtTheEndTellsOnlyThatItIsNear` | An eye that dives to no corner has `near=true` and the direction, until it is there |
| `anEyeThatIsSeenLateIsNotNear` | One that shows the way is not taken for near when its first 3 blocks were not seen |

## EyeWaysTest

Where the ways of two ender eyes cross.

| Test | What it checks |
|---|---|
| `theFirstEyeTellsOnlyTheWay` | One eye tells the direction and a point on the way |
| `theSecondFromTheSideTellsWhereTheStrongholdBegins` | One from another place tells where the stronghold begins |
| `itIsTheExactPlaceAlthoughTheEyesAreSeenALittleBesideTheirWay` | The place is exact even when both eyes are seen as far off as was measured |
| `anEyeFromNearlyTheSameWayTellsOnlyTheWay` | One from the same place, from farther along the way or from 30 blocks beside it does not tell the place |
| `anEyeThatWasNotFollowedFarIsLessExact` | One that was followed for only a block does not either, 80 blocks to the side |
| `waysToTwoStrongholdsDoNotCrossAtTheCornerOfAChunk` | A crossing that is not at the corner of a chunk is not told |
| `waysThatCrossBehindTheEyesTellOnlyTheWay` | Nor is one behind the eyes |
| `waysThatCrossBehindOnlyOneOfTheEyesTellOnlyTheWayToo` | Nor is one ahead of one eye and behind the other |
| `anEyeIsComparedWithAllThatWereThrownBefore` | An eye is compared with all earlier ones, and not only with the last |
| `theMostExactCrossingCounts` | Of two crossings, the more exact one is told |
| `theWaysAreForgottenWhenThePlayerLeavesTheWorld` | After forgetting, an eye tells only the way |
| `theyAreForgottenInAnotherDimension` | So does one in another dimension |
| `theyAreForgottenWhenAStrongholdIsFound` | So does the next one after an eye that was near |
| `whileThePlaceIsNotKnownTheNextEyeIsToBeThrownToTheSide` | As long as only the way is known, the next step is to throw one at `side` |
| `whereTheEyeSendsThePlayerTheNextOneTellsThePlaceUpToTheFarthestOfTheNearestStrongholds` | From `side`, the next eye tells the place of a stronghold 2848 blocks away |
| `whenThePlaceIsKnownTheNextStepIsToGoThereAndToSearch` | Once the place is known, the next step is to go there and look for the portal, and with `near` only to look |

## EyeProgressTest

How long an ender eye is followed.

| Test | What it checks |
|---|---|
| `anEyeIsFollowedUntilThePlayerHasItAgain` | It is followed while it flies and falls, until the player has picked it up |
| `anEyeThatWasThrownCanTakeSecondsToAppear` | When one was used up but is not in sight, it is waited for 5 seconds |
| `theItemCanTakeSomeTicksToArrive` | When it is gone, the item is waited for half a second |
| `anEyeThatNeverStopsFlyingIsNotFollowedForever` | One that keeps flying is followed for 9 seconds |
| `norIsOneThatFallsVeryDeep` | One that keeps falling is followed for 3 seconds |
| `anEyeOnTheGroundIsWatchedALittleLonger` | One that lies on the ground is watched for half a second, because fire or a cactus can still destroy it |
| `theLongestCourseEndsWithinTheMostTicks` | The longest course ends within the number of ticks that the action states |
