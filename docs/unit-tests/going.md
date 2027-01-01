# Going through doors (`core/going`)

## DoorTest

A closed door on the way.

| Test | What it checks |
|---|---|
| `itHasTwoHalves` | A door is in its block and the one above it, and in no other |
| `theLeafIsInTheWayOnItsSideInBothDirections` | The leaf bars the way in and out on its side, and not past it; once the door is open, it does so on another side |
| `whoSetsOutInTheDoorwayComesFromNoSide` | From inside the doorway only the way out counts |
| `aPressurePlateOpensItOnlyForWhoStandsOnIt` | An iron door opens from the place with the plate, not from behind it or from the doorway; a wooden one opens from everywhere |
| `theWalkBreaksNothingThatHoldsOnToADoor` | The refusal to open a door with a torch on it, and none without; only for a door that a click opens it names `switch_block` |
| `aClosedDoorIsNoTarget` | The error for a target in a closed door |

## DoorsTest

The world as it is for a player who opens doors.

| Test | What it checks |
|---|---|
| `theLeafOfAClosedDoorIsInNobodysWay` | Both halves of a door that a click or a pressure plate opens are room to every side; the wall beside it is a wall |
| `otherDoorsAreAsTheyAre` | An iron door without a pressure plate and an open door keep their leaf |
| `whatHurtsBesideThemIsSeen` | What hurts there and is no block, such as the head of a dragon or its breath, does so in a world with doors, too |
| `oneThatDidNotOpenCountsAsClosedFromThenOn` | A door that did not open bars the way until the call ends, also when it is open by then |
| `noRouteEndsInAClosedDoor` | A route can end in an open door and in front of a closed one, but in no closed one |
| `noRouteEndsOnAFloorThatBurns` | No route ends on a magma block |
| `whoHasNoHealthToSpareHasNoneBehindDoorsEither` | Whether the player has health to spare is the same with doors as without |
| `aDoorTakesTimeWhenItsLeafIsInTheWay` | To go through a closed door costs extra, but not past its leaf |
| `aDoorIsNoWayWhenItsLeafIsInTheWayOpenAndClosed` | Where the leaf of the open door would bar the way as well, there is none |
| `aPressurePlateIsAWayOnlyFromItsSide` | An iron door is a way from the side with the plate, and none from behind it or out of the doorway past its leaf |
| `whoTurnsRoundBehindADoorThatAPressurePlateOpensCountsTheTimeUntilItCloses` | To go back into the doorway of such a door counts 20 ticks more, also from the doorway of the next door; to go on does not, and neither does turning round behind a door that the player closes |
| `onlyWhatCanBeOpenedHasToBe` | Iron doors without a pressure plate and doors that did not open are not to be opened |
| `onSoulSandTheFeetAreBelowTheDoor` | On a floor hardly lower than a block, the door is found above the feet |
| `aFireIsInNobodysWayAndTakesTime` | In a place with a fire one can stand and end, and to get into it counts the time to put it out, once |
| `everyFireWhereTheBodyPassesIsPutOut` | At the feet and at the head, and above the head before a jump or on a ladder, but none over the head |
| `aFireThatThePlayerDoesNotSeeIsInTheWay` | On top of a wall to climb and 3 blocks below a ledge a fire bars the way, and 2 blocks below one it does not |

## TrapdoorsTest

A closed trapdoor above a ladder, which is a door for whoever climbs.

| Test | What it checks |
|---|---|
| `theTrapdoorIsOneBlock` | It is in one block, unlike a door |
| `upwardsItIsOpenedFromTheLadderAndClosedFromBesideIt` | Up, it is opened from two blocks below and closed from the first place beside it, whichever half of its block it is in |
| `downwardsItIsOpenedFromBesideItAndClosedFromTheLadder` | Down, it is the other way round |
| `thePlayerStopsToOpenItAndToCloseIt` | The steps of the walk: to the place below it, open, through it, close, on |
| `theLadderUpToItAndTheTrapdoorAreTwoHurdles` | In a fight the player climbs up to the trapdoor first, and then opens it |
| `whoeverWalksOverItLeavesItClosed` | The way across it is straight and opens nothing |
| `whoeverStandsOnItStepsOffFirst` | From the top of it the way down leads to a place beside it first |
| `theLadderCanGoOnAboveIt` | In the middle of a long ladder, with a floor beside it: past it in both directions, and to and from that floor. It is closed from two blocks above it then |
| `oneCanComeRightAfterAnother` | Two of them in a shaft, so near that the player waits in the same place for both: up and down through one after the other |
| `whoeverWalksPastSuchALadderLeavesItClosed` | Across that floor, the way opens nothing |
| `theFloorsBesideItCanBeOfDifferentHeights` | A floor as high as the trapdoor on one side and a block higher on the other: up to and down from both |
| `whereNobodyCanWaitForItToOpenThereIsNoWay` | No way through with water two blocks below it, up or down |
| `theWayCanEndOnIt` | From below onto it, after closing it from beside it. Without a height in the target, the player walks onto it and does not climb into the cellar |
| `noPartOfAWayEndsInIt` | A call that goes only a part of the way does not end where the trapdoor is open around the player |
| `whoeverHangsRightBelowTheUpperHalfClimbsDownFirst` | The way can begin right below one in the upper half of its block, but not below a full block. It leads down a block first |
| `whoeverWalksAroundForLongerGoesAroundIt` | For tools that walk around for longer, it is only a floor |
| `whatStaysClosedOnTheWayIsNamed` | One of iron is named with the reason, and the hint is a lever |
| `withItsHingeOnAnotherSideItIsNoWayAlsoWhenItIsOpen` | One in which nobody could climb on is named, and the hint is not to open it |
| `withoutALadderBelowItIsAFloorLikeAnyOther` | One with nothing to climb below is no reason why there is no way, and a place to end on |
| `whatIsNotOnTheWayIsNotNamed` | A trapdoor that stays closed is not named when the target is out of reach without it, too |
| `theSearchForAPlaceAmongManyAsksOnlyForThoseThatThePlayerGetsTo` | A search for a place from which something works asks for no place behind such a trapdoor |
| `whatTheyWouldOpenOnThatWayIsNotNamed` | Of two trapdoors on the way, only the one that stays closed is named |
| `aDoorWithAPressurePlateOnThatWayIsNotNamed` | An iron door with a pressure plate on the way to it is not named, and stays a way |
| `whatWouldComeOffKeepsItShut` | One with a torch on it stays closed, and the hint is `switch_block` |
| `oneThatDidNotOpenIsAFloorFromThenOn` | After it did not open, no way leads through it, and one can end on it |

## RouteTest

A route with the doors and the walls to climb on it.

| Test | What it checks |
|---|---|
| `aDoorIsOpenedFromThePlaceBeforeIt` | The door is found on the route, and is opened from the place before its doorway |
| `aPartOfItHasOnlyTheDoorsAndWallsUpToItsEnd` | A part of a route keeps the places, doors and walls up to its end, and knows how much is left |
| `fromItsDoorwayWhenThePlayerSetsOutThere` | A player who sets out in the doorway opens it from there |
| `aPressurePlateOpensADoorByItselfAndCanBeOnBothSides` | A door with a pressure plate in front needs no click, and it is told whether it opens from behind as well |
| `aDoorWhoseLeafIsNotInTheWayStaysClosed` | A player who leaves the doorway past the leaf need not open the door |
| `aDoorThatIsOpenIsOnlyADoorway` | An open door is not to be opened, but its doorway is no place to stop in |
| `behindDoorwaysThatFollowOneAnother` | The first place behind two doorways in a row is the one after both |
| `whereTheWayTurnsInADoorwayTheDoorsBeforeItAreClosedFromThere` | With a turn in the third of three doorways, the first two doors are closed from there, and the third from behind it |
| `whoSetsOutInADoorwayLeavesItFirst` | A door from an earlier route is not closed from the doorway in which the new one begins |
| `theLastDoorwayCanBeTheEnd` | When the route ends in an open doorway, the player stops there |
| `findsTheWallsThatAreTooHighForAJump` | A wall is found on the route with its foot and the blocks it takes, and a step of one block is none |
| `theWayOutOfWaterIsNoWall` | Out of the water onto the shore there is no climb |
| `aLadderIsNoWallAndTheWalkAfterItHasItsOwnTime` | A ladder on the way is no wall to climb with blocks, and the walk after it can begin with a step into the middle |
| `theFirstHurdleIsADoorAndBehindItTheNextWall` | In a fight the way ends at the first closed door, and once that is open, at the first wall to climb |
| `anOpenDoorwayIsPassedFromPlaceToPlace` | An open doorway is passed from place to place, from in front of it or from inside |
| `withoutAHurdleItGoesToTheEnd` | Without any of these it goes to the end, also when the player is there already |
| `aLadderIsOneHurdleUpToTheFloorAboveAndDownAgain` | A ladder is climbed in one go, up to the floor above it, down to the one below, and from its foot or its highest rung |
| `eachDoorAddsTwoClicksAndTwoWalksToThem` | How long a route can take at most, with a door and without |
| `aDeepFallAddsItsTime` | The time for a route counts how long a deep fall on it takes |
| `showsWhatIsAheadToTheEnd` | What is shown of it: all places that are left, where it ends, how much is done and how far the player sprints |
| `aFireIsPutOutFromThePlaceBeforeIt` | Each fire is found on the route with the place before it, a part of the route has those up to its end, and behind them they are out |
| `aFireIsAHurdle` | In a fight the way ends in front of a fire, also right behind a doorway |

## RouteSearchTest

Which way is chosen when there are doors or walls to climb, and what an error says about them.

| Test | What it checks |
|---|---|
| `aShortDetourIsTakenInsteadOfADoorAndALongOneIsNot` | A gap 2 steps farther is taken instead of the door, one 4 steps farther is not |
| `whatWouldComeOffKeepsADoorShut` | A door with a torch on it is not opened, and the error names both |
| `thenItGoesAroundOrThroughAnotherDoor` | With a gap or another door, that is the way |
| `aDoorThatDidNotOpenIsAWallUntilTheCallEnds` | A door that did not open is on no route any more, and the error says why |
| `theWayLeadsStraightThroughAFire` | On open ground the way leads through a fire in the middle |
| `aFireThatWasNotPutOutIsAWallUntilTheCallEnds` | A fire that was not put out is on no route any more, and the error says why; where there is a way around, it is that |
| `saysWhenOnlyDragonsBreathIsInTheWay` | When there would be a way without dragon's breath, the error says that it is in the way. When a door is in the way as well, the error names the door |
| `whoWalksAroundForLongerOpensWhatAClickOpens` | For work with many walks a closed door is a way when a click opens it, but not with a pressure plate, with a torch on it, or when it did not open before |
| `withoutAWayTheNextStepIsToMakeOne` | When there is no way, the hint is make_path with the same target; when no height was given, it asks for one |
| `theNearestPlaceThatFitsIsFoundThroughADoorAndOverNoWall` | To the nearest place that fits it leads through a closed door, and not over a wall, although there are blocks to climb it. When the door did not open or the player stands nowhere, there is a reason |
| `theNearestPlaceThatFitsIsFoundOverAWallWithinSoManyPlaces` | In a fight it also leads over a wall, and a way that is too long does not count |
| `aDoorThatStaysClosedIsOpenedBeforeAWayIsMade` | With a door that stays closed, the hint names switch_block first, and make_path after it |
| `aFenceGateOnTheWayIsOpenedBeforeAWayIsMade` | The same with a closed fence gate, and the error says where it is; with a gap in the wall, that is the way |
| `twoFenceGatesAboveEachOtherAreBothNamed` | One at the height of the head is in the way as well |
| `aFenceGateIsNamedAlsoWhenTheGoalIsFarAway` | Where the goal is not loaded, the gate is named behind which they get nearer to it |
| `aFenceGateThatLeadsNowhereIsNotNamed` | One that is not on a way to the goal is no reason |
| `anIronDoorThatStaysClosedTakesItsPlateOrALever` | For an iron door the hint is to break what it holds, or to use a lever when its plate did not open it; with one more door that opens by hand, it is that one |
| `anIronDoorIsAWallThatNobodyNames` | An iron door without a pressure plate bars the way, and the error stays as it is |
| `anIronDoorIsAWayOverItsPressurePlateAndNotBack` | With a plate on one side there is a route from there and none back, and the closed door is no target |
| `whoIsShutInTheDoorwayOfAnIronDoorGetsPastItsLeafFromThePlateBehind` | From the doorway of a closed iron door the route to the side of the leaf leads back onto the plate on the other side first; without a plate there is none |
| `whereTheOpenLeafIsInTheWayItTurnsRoundBehindTheDoor` | To a place beside the doorway, where the open leaf is in the way, the route leads through the door and back into the doorway, and the same way back |
| `itGoesAroundRatherThanBackPastADoorThatAPressurePlateHasOpened` | Behind such a door the route goes around to the other side when that takes as long or 4 steps longer, and back into the doorway when it takes 6 longer; past a door that the player closes it goes back at once |
| `tellsOfTheClosedDoorAtTheTarget` | A target in either half of a closed door is told apart from one in a wall |
| `withoutAHeightItDoesNotEndInTheDoorEither` | Without a height there is no route into a closed door either; the door is named as with a height, and a wall or a place behind it is not taken for it |
| `whoStandsNowhereIsNotToldOfTheDoor` | When the player is in no place to stand, that is the reason, and not the closed door at the target |
| `climbsAWallWhereThatIsQuickerThanToGoAround` | A wall is climbed, but not with a step right beside it; with one far away it is |
| `withoutEnoughBlocksAWallIsOne` | A wall of 3 takes two blocks, and one of 4 is not climbed with any number |
| `theBlocksHaveToBeEnoughForAllWalls` | Two walls take a block each; with only one there is no climb at all |
| `aWallThatThePlayerDidNotGetUpIsClimbedFromSomewhereElse` | After a climb that failed, the route leads up from another place, and the error says why |

## PartWayTest

Where one call ends on the way to a far target, or to one where a slip kills.

| Test | What it checks |
|---|---|
| `whatIsNearEnoughIsReachedInOneCallAndTheRestInParts` | 64 blocks away it is one call; 40 blocks farther the first ends after 64 with 40 steps left, and the second at the target |
| `thePlaceToStopIsOneWhereNothingHappensToThePlayer` | No stop in a doorway, beside something that hurts, on a magma block, in water or on vines, but at their foot |
| `theWayGoesOnToTheNextPlaceToStop` | With a doorway 64 blocks away the call ends right behind it, also when that is the target |
| `whereTheWayLeadsAwayAtFirstEachCallStillEndsNearerToTheGoal` | Around a long wall, each call ends nearer to the target than it began, and at most three get there |
| `towardWhatIsNotLoadedItLeadsAsNearAsIsKnown` | To the edge of what is loaded, with and without a height, but no farther than 64 blocks; from the edge there is no route |
| `whereNobodyKnowsTheWayItEndsAtTheLastPlaceToStop` | When what hurts lies along that edge, the player stops before it |
| `whoCannotGetOutOrHasNoShoreHearsThat` | From a closed pit and from the open sea the reason is the same as for a near target |
| `atTheSearchLimitOnlyAFarGoalIsApproached` | When the search stops at its limit, a far target is approached, and one within 64 blocks is not |
| `whatIsKnownToHaveNoWayIsNotApproached` | When all places were tried, there is no route, however far the target is |
| `theWayEndsBeforeAPlaceWhereASlipKills` | A walk to a place beside lava or at the edge of a deep drop ends one block before it with the reason; the next one is refused, and with `anyway` it gets there. Whoever is there already stays |
| `aPlaceWhereASlipOnlyHurtsIsAGoalLikeAnyOther` | To the edge of a drop that does not kill the player walks as always |
| `onALongBridgeACallEndsOnlyWhenItIsTo` | Over a narrow bridge longer than 64 blocks a call goes on to its other end; with `anyway` it ends on the bridge, and the hint says to give that again |
| `nobodyIsLedToTheEdgeOfTheVoidWhereNoWayGoesOn` | Toward a target beyond the void the player stops one block before the edge of the island; from there there is no route, and the error says what the nearest place is beside |
| `aDoorThatStaysClosedOnTheWayThereIsNamed` | A door with a torch on it is not opened on the way to a target that is not loaded, and the error names it |
| `aFireThatIsOutByThenKeepsNobodyFromStoppingThere` | In the place of a fire and right behind it the player stops, because it is out by then, but not in front of one that goes on burning |

## JourneyTest

What the player does next on the way, and which doors and blocks they have left.

| Test | What it checks |
|---|---|
| `withoutADoorItIsOneWalk` | Without a door it is one walk to the end |
| `onAPartOfTheWayTheReplySaysHowMuchIsLeftAndHowToGoOn` | At the end of a part the reply has `left` and the hint to call it again |
| `opensADoorAndClosesItFromTheFirstPlaceBehindIt` | Walk up to the door, open it, walk through, close it, and go on |
| `leavesADoorThatSomebodyElseHasOpened` | A door that was open when the player came is not closed, and no error tells of it |
| `waitsForAPressurePlateAndLeavesTheDoorToIt` | The player waits on the plate until the door is open, and does not close it behind them |
| `tellsOfADoorThatDoesNotOpenFromTheOtherSide` | An iron door without a plate behind it is in the reply and in errors, once the player is through |
| `inTheDoorwayTheOtherSideIsStillToCome` | While the player is in its doorway, no error tells of it yet |
| `looksForAnotherWayWhenAPressurePlateDoesNotOpenTheDoor` | After 3 seconds, counted anew for each door, the door counts as one that did not open, and the error says why |
| `closesTheFirstDoorBeforeItOpensTheSecond` | With one place between two doors, the first is closed before the second is opened |
| `withoutAPlaceBetweenTwoDoorsItClosesBothBehindTheSecond` | The second is opened from the doorway of the first, and both are closed behind it |
| `aroundTheLeafItClosesTheDoorBehindItAndGoesBackIntoTheDoorway` | The player closes the door from behind before they go back into its doorway, and on the way back they open it from there |
| `fromTheDoorwayOfAnIronDoorItGoesBackOntoThePlate` | Out of the doorway onto the plate, wait there, and through the door |
| `looksForAnotherWayWhenADoorDoesNotOpen` | After a door that did not open comes another route, from where the player is |
| `aDoorThatIsOpenAlthoughItWentWrongIsThePlayersToClose` | When the click went wrong but the door is open, the player closes it |
| `onAnotherWayItClosesTheDoorOnceThePlayerIsOutOfItsDoorway` | A door that was opened before the route changed is closed from the first place out of a doorway |
| `tellsOfADoorThatDidNotCloseAndGoesOn` | A door that did not close is in the reply and in errors, and the walk goes on |
| `namesEachDoorThatIsLeftOpen` | Several doors are all named, also one that the player has yet to close, and none that is closed by now |
| `aDoorThatIsClosedAllTheSameIsNotLeftOpen` | When the click went wrong but the door is closed, nothing is told |
| `aDoorThatSomebodyElseHasClosedSinceIsNotLeftOpen` | Neither the reply nor an error names a door that the player sees closed by then; the others are still named |
| `aDoorThatItClosesLaterIsNoLongerLeftOpen` | A door that is opened and closed once more is no longer told of |
| `showsTheWholeWayAlsoInFrontOfADoor` | The way that is shown goes on behind the door, and tells how much of all is done |
| `showsWhereTheySprintBetweenTheDoors` | The way that is shown tells to which place the player sprints in the part that they walk now |
| `looksForAnotherWayWhenDragonsBreathComesOntoTheRestOfIt` | When dragon's breath comes onto what is left of the way up to the next door, a new search is due, but not when it is behind the player or behind that door |
| `looksForAnotherWayWhenTheyDoNotGetBackAfterSteppingAside` | When the walk ends after the player has stepped aside and before they have got to another step, a new search is due; later, or on the way found then, it is not |
| `looksForAnotherWayWhenTheyHaveSteppedAsideBeforeTheWalk` | The same when they step aside before they begin to walk, or while they open a door; once they have walked on, it is not |
| `hasTimeForOtherWaysOnlyWhenThereIsADoor` | The most ticks it can take: what the steps need, and with a door as many as a call may take |
| `takesNoLongerThanACallMayOnALongWay` | On a long way without a door it is no more than that either |
| `whenTheTimeIsUpItSaysWhichDoorsDidNotOpenAndHowToGoOn` | The error when they are over says where the player is, which doors did not open, and how to go on |
| `stopsAtTheFootOfAWallToClimbItAndGoesOnFromTheTop` | Walk to the foot, climb, and walk on from the top; such a way has the time of a whole call |
| `looksForAnotherWayWhenThePlayerDoesNotGetUp` | After a climb that failed comes another route, from where the player is |
| `tellsOfTheBlocksThatAreStillThere` | Blocks that could not be taken away again are in the reply and in errors |
| `closesADoorBeforeItClimbs` | A door right before a wall is closed first |
| `putsOutAFireFromThePlaceBeforeIt` | Walk up to the fire, put it out, and go on, also when it has gone out by itself meanwhile |
| `opensAndClosesTheDoorBeforeItPutsOutTheFireBehindIt` | With a fire two blocks behind a door, the door is opened and closed first |
| `looksForAnotherWayWhenAFireIsNotPutOut` | When it still burns afterwards, the next route leads around it |
| `looksAgainWhenAFireComesOntoTheRestOfTheWalk` | A fire that comes to the feet or the head on the rest of the walk is put out on the next route; one behind the player does not matter |
| `hasTimeForOtherWaysWhenThereIsAFire` | With a fire on the route the call has all of its time |
| `onTheWayItCanEndUnlessADoorIsStillToBeClosed` | On the way the walk can end, but not before a door that it has opened is closed; the reply says how much is left and how to go on |

## LeftoversTest

How a reply tells of the doors that a fight has left open and of the blocks that were placed to climb.

| Test | What it checks |
|---|---|
| `aReplyNamesThemInItsFirstLine` | A reply names them at the end of its first line, whether it has one line or several |
| `anErrorNamesThemInItsReason` | An error names them at the end of its reason, before the hint |
| `withoutAnyAReplyStaysAsItIs` | Without any, a reply and an error stay as they are |

## ApproachTest

How one call brings the player to where they reach something, and what the reply says of it.

| Test | What it checks |
|---|---|
| `allWalksOfACallTogetherHaveOneLimit` | How many blocks are left for the next walk, also for a number as large as there is |
| `aCallSetsOutThreeTimes` | After three walks there is no further one |
| `afterAMobThatWalksAwayLaterItSetsOutAsOftenAgain` | Once the player has arrived, three more walks are possible, but no more blocks in all |
| `theReplyOfWhoDidNotWalkStaysAsItIs` | Without a walk nothing is added |
| `theReplySaysWhereThePlayerHasWalkedTo` | After a walk the first line has `you`, and an error says it in its reason |
| `whoHasOnlyComeDownToTheGroundIsSomewhereElseToo` | A player who was in the air and has come down hears it as well, and has all blocks left to walk |
| `whatSaysSoAlreadyDoesNotSayItTwice` | A reply that has `you` gets no second one; the same word in a text between quotes does not count |
| `whereTheDeadAreIsOfNoUse` | Nothing is added for a player who is dead |
| `theDoorsThatStayOpenAreTold` | The doors that the walks left open, or that do not open from behind, are in the reply and in an error |
| `saysHowFarItIsWhenThatIsTooMuch` | The reason when the way is too long, with its length and the limit |
| `namesThePlaceWhereItWorksWhenTheWayThereIsTooLong` | The reason and the hint name the place when only the way around something is too long |
| `whereNothingElseHelpsTheNextStepIsThatOfTheTool` | When it works from nowhere near, the hint stays the one of the tool |
| `withoutAWayTheNextStepIsGoto` | The reason when there is no way, and the hint to go there with `goto` |
| `saysWhatElseIsInTheWayThere` | The reason and the hint when something is in front of it from everywhere near it |
| `saysWhyThePlayerCannotWalk` | The reason when the player rides something |
| `whatEndsTheWalkSaysThatNothingIsDone` | What ended the walk keeps its code and hint, and says that the call has done nothing else |
| `whatEndsALaterWalkSaysWhatWasDoneBefore` | Or what it had done before that walk |
