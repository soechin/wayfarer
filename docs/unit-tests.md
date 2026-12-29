# Unit tests

They live in `src/test`, need no game, and run with `./gradlew build`. Each class checks only the rules its own class is responsible for. What happens in the game is checked by the game tests, described on the page of each [tool](tools/README.md).

## Walking (`core/nav`)

### CellTest

Which blocks can be stood on, walked through, or have to be avoided.

| Test | What it checks |
|---|---|
| `fullBlocksAreSolidAndEmptyOnesOpen` | Stone is solid; air and short grass are open |
| `partialBlocksWithAFlatTopAreFloors` | A slab is a floor half a block high |
| `farmlandIsAFloorOfItsOwn` | Farmland is told apart from other floors |
| `liquidsAndBlocksWithoutAFlatTopAreAvoided` | A chest and a waterlogged slab are avoided; water, also with a plant in it, and a bubble column are told apart from them |
| `waterInABlockWithAFullTopStaysBelowTheFeet` | Mangrove roots with water in them are solid; an open shulker box, which is higher than its block, stays avoided |
| `aFloorIsNoDeeperThanAStep` | Full blocks, slabs, stairs and farmland are floors that one gets up from without a jump; thinner ones, air and what does harm are not |
| `aWaterfallIsWaterToo` | Whoever is in a waterfall swims, and nobody walks through it |
| `blocksHigherThanOneAreAvoided` | An open shulker box, higher than its block, is avoided |
| `hazardsAreAvoidedWhateverTheirShape` | End gateways, which have no shape, and brittle ice, which is a full block, are both avoided |
| `whatAPlayerWalksOutOfIsToldApartFromWhatIsAlwaysAvoided` | A nether portal and a cobweb are told apart from other blocks to avoid |
| `aNetherPortalIsRoomOnTheWayIntoOne` | For a player who is to get into a nether portal, its blocks are open |
| `anEndPortalIsAFloorBetweenItsFramesOnTheWayIntoOne` | For a player who is to get into an end portal, it is a floor, and the frames around it are solid |
| `everythingElseIsTheSameOnTheWayIntoAPortal` | The other kind of portal and lava stay what they are |
| `whoeverIsInLavaSwimsInIt` | For a player in lava, lava is like water, and nothing else changes |
| `whatHurtsIsHarmfulWhateverItsShape` | Lava, fire and magma blocks are told apart from blocks that are only avoided |

### GridTest

Where the feet are, and what room the body needs there.

| Test | What it checks |
|---|---|
| `theFeetAreAboveAFullBlockButInsideAPartialOne` | On a full block the feet are in the block above it, on a slab in the slab itself |
| `aPartialBlockNeedsRoomForTheWholeBodyAboveItsTop` | Under the same ceiling there is no room on a slab, but there is on a low block |
| `whoLeansOutOverAnEdgeNeedsRoomThereAndNothingToStandOn` | An edge is where the body has room beside the block and nothing holds it up there |
| `otherBlocksChangeNothingElse` | A world with some blocks exchanged keeps all else: where a way can end, delays, climbs and how deep the player can fall. Only who has to get back drops no farther than a player can climb |
| `aPlayerInAPortalStandsThereButOthersDoNot` | Whoever is in a nether portal can stand there and so walk out; the rest of the portal stays avoided |
| `aPlayerInAFireStandsThereButOthersDoNot` | So can whoever is in a fire; the fire beside it stays avoided |
| `aPlayerInACobwebStandsThereButOthersDoNot` | So can whoever is in a cobweb; the one beside it and the one above the head stay avoided |
| `whatHurtsBelowTheFeetOrAboveTheHeadStaysAvoided` | Below the feet, such as in a pit of lava, and above the head it stays avoided too |
| `aPlayerOnAFullBlockThatHurtsStandsThereButOthersDoNot` | Whoever is on a magma block can stand there and so walk off; the one beside it stays avoided |
| `aPlayerHeldUpByABlockWithAFireOnItStandsInTheFire` | Whoever is held up by a block is in the fire on it, wherever the middle of the body is, and can walk out |
| `whatHurtsAndIsNoFullBlockIsNoFloor` | A lower block that hurts, or one that does not hold the player up, is no floor |
| `aPlayerStandsInADoorway` | Beside the leaf of a door there is room to stand, if there is some for the head, too |
| `aDoorwayIsNoPlaceForWhoLeadsAroundDoors` | For a road, which leads around doors, a doorway is avoided, and the place beside it is not |
| `feetOnTheLowerHalfOfStairsBelongToThePlaceAboveThem` | Feet in the block of stairs belong to the place above |
| `feetHeldUpBesideAPartialBlockBelongToIt` | Feet above a slab belong to the slab; above a low block they do not, because it is more than a step down |
| `aFloorMoreThanAStepBelowTheFeetDoesNotHoldThem` | A floor more than 0.6 blocks below the feet is not what the player stands on |
| `theWalkStartsOnTheBlockWhoseEdgeHoldsThePlayerUp` | Held up by a block beside a slab or a drop, the walk starts on that block; on the slab, in the air, or beside a dirt path that is hardly lower, it starts where the feet are |
| `theWalkStartsWhereThePlayerIsWhenItCannotStandOnWhatHoldsItUp` | Held up by a block that is no place to stand, such as a bed, the walk starts on the floor beside it |
| `inWaterTheWalkStartsWhereThePlayerSwims` | On the bottom and leaping out of the water it starts in the water, on the edge of the shore on that |
| `aBlockHoldsUpAPlayerAboveItOrInsideAPartialOne` | A player held up by a full block or stairs belongs to the block above, on a slab to the slab |
| `aGoalIsHalfABlockOffToo` | The block above a slab as a goal means the slab; a goal without a height stays as it is |
| `onTheWayIntoWaterItsSurfaceIsRoomAndTheRestHoldsThePlayerUp` | For a player who is to get into water, there is room at its surface, and the water below holds them up |
| `whoeverWantsToGetBackGoesNoFurtherDownThanUp` | For whoever has to get back, a step of one block down is possible, and of two is not |
| `whoeverWantsToGetBackLeavesTheWaterWhereTheyCan` | Out of water they go anywhere |

### GapTest

What the leaf of a door leaves free of its block.

| Test | What it checks |
|---|---|
| `withoutADoorAllOfABlockIsFree` | Without a door, all of a block is free |
| `theLeafOfADoorTakesThreeSixteenthsOfItsSide` | The leaf takes 3/16 of the block on its side |
| `onlyTheSideOfTheLeafIsNotOpen` | Every side but the one with the leaf is open |
| `theLeavesOfTwoDoorsTakeBothTheirParts` | Of two leaves, both count, and the middle is that of what is left |
| `aPlaceHasTheGapAtAnyHeightOfTheBody` | A door counts also where only the upper part of the body is beside it |

### MovesTest

Which moves to a neighboring block are possible, and what they cost.

| Test | What it checks |
|---|---|
| `stepsUpOneBlock` | One block up is a single step |
| `noStepUpWithoutHeadroomForTheJump` | No step up under a ceiling that leaves no room to jump |
| `aPartialBlockCanBeSteppedOnto` | From a full block onto a slab |
| `whatCanBeClimbedDependsOnTheHeightOfTheFeet` | The same block is too high from a slab, but not from a higher partial block |
| `whetherAJumpGetsBackUpDependsOnTheHeightsOfBothFloors` | From a full floor down onto soul sand two positions lower, a jump gets back up, from soul sand onto a full floor one position lower it does not |
| `steppingUpHalfABlockNeedsRoomForTheHeadToo` | No step onto a slab under a ceiling that the head would hit |
| `doesNotFallOntoFarmland` | Farmland on the same level is walked onto; a block lower it is not |
| `doesNotStepDownOntoFarmlandFromHalfABlock` | Not from a slab or the low side of stairs down onto farmland either |
| `dropsLessThanFourBlocks` | A drop of 3 blocks is a single step, and so is one of 3.5 onto a slab; 4 blocks is too deep |
| `doesNotStepOffALedgeWithoutHeadroom` | No stepping off a ledge with a block at head height in the way |
| `doesNotFallIntoWhatItAvoids` | No drop through a block to avoid |
| `theLeafOfADoorBarsOneSideOnly` | In and out of a doorway on every side but the one with the leaf, whichever that is |
| `theLeafBarsAlsoAboveTheFeet` | The same on soul sand, where the feet are below the door |
| `stepsUpIntoADoorwayButDoesNotDropIntoOne` | A jump up into a doorway is possible, a drop into one is not |
| `stepsDownIntoADoorway` | Half a block down into a doorway, as from a slab, is possible |
| `whoIsNotHurtByFallsDropsAsDeepAsTheyLike` | A drop of 40 blocks is possible for a player whom no fall hurts, but not through a fire on the way |
| `stairsAreTwoHalfStepsFromTheirLowSideOnly` | Half a block up and down on the low side, a whole block from behind |
| `walkingUpAStepCostsNoMoreThanFlatGround` | Half a block up costs the same as a flat step |
| `deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep` | Drops of 1, 2 and 3 cost more and more, and a jump up costs more than a flat step |
| `timesAddUpExactly` | The times of moves add up to the same in any order, without rounding |
| `blocksUnderTheFeetHelpUpAWall` | With one block to place, up a wall of 2; with two, up one of 3; one of 4 is too high |
| `whereAJumpIsEnoughItTakesNoBlock` | Up a single block it stays a jump, at its usual cost |
| `howManyBlocksItTakesDependsOnTheHeightOfTheFeet` | A slab on top of a wall takes a block more only where the jump needs it, and each block costs its time |
| `upAWallThereHasToBeRoomAboveBothPlaces` | No climb under a ceiling on either side, nor into a doorway |
| `underARoofItGoesBothWays` | Beside a roof there is a move under it and one onto it |
| `whereNoBlockCanBePlacedAWallIsOne` | Where no block can be placed, there is no climb |

### FallTest

Which falls straight down are safe when the floor goes away.

| Test | What it checks |
|---|---|
| `lessThanFourBlocksDownIsSafe` | 3.75 blocks are safe, 4 are not |
| `whoCanFallFartherIsHurtFromFartherUp` | A player who can fall 5 blocks unhurt is hurt from 6 on, and not from 4 |
| `aFallOntoStairsIsAsDeepAsToTheirLowerHalf` | Onto stairs the lower half counts, 4 blocks down it is refused |
| `withoutAnyFloorItIsTooDeep` | The same reason when there is no floor within that distance |
| `whatIsNotToBeWalkedOnIsNotToBeFallenOnto` | Water, blocks without a flat top, doors, harmful blocks and unloaded ones are refused by name |
| `aFallDestroysCropsButAStepDoesNot` | Farmland is refused, but not when it is at most half a block down |
| `theHighestFloorUnderTheBodyStopsIt` | A body over two blocks stops at the higher floor, and only that one counts |
| `somethingBadBesideTheFloorIsMetButNotWhatIsBelowIt` | Something bad at the height of the floor is refused, and deeper it does not matter |

### BodyTest

The numbers calculated from vanilla physics.

| Test | What it checks |
|---|---|
| `aJumpRisesJustOverOneBlock` | A jump rises 1.2522 blocks, which climbs 1 |
| `aJumpBoostRaisesTheJump` | With Jump Boost I a jump rises 1.836 blocks, with II 2.517 |
| `movesTakeTheTimeVanillaPhysicsGives` | Ticks to walk a block (4.633), climb one (9) and fall 0 to 3 blocks (0, 5, 7, 9) |
| `isLevelWhereAFallTakesOneTickAtMost` | A dirt path is level with grass, soul sand is not |
| `keysPushLessOnIceAndLeastInTheAir` | How much speed the keys add and how much is kept each tick, on ordinary ground, on ice and in the air |

### MotionTest

Where the body is, and where the player comes to rest when no key is pressed.

| Test | What it checks |
|---|---|
| `slidesOnUntilTheSpeedIsGone` | How many blocks it slides, straight and diagonally |
| `restsInsideTheBlockUnlessItsBodySlidesOut` | A slow slide ends with the whole body in the block; a faster one to the east, west, south or north ends with a part of it outside |
| `doesNotCountOnTheLastBitOfTheSlide` | The game drops speeds below 0.003, so a slide that only just ends inside the block does not count, unless the body is inside already |
| `theBodyIsInsideTheBlockFromHalfItsWidthOffEachSide` | Less than 0.3 from any side of the block, a part of the body is outside |
| `restDepthIsMeasuredFromTheSideItCameThrough` | How deep in the block it stops, for a player coming from the west, east, north and south |
| `theBodyReachesOverASideWhenItIsCloserThanHalfItsWidth` | Closer than 0.3 to a side of the way, a body 0.6 wide reaches over it; the sides ahead and behind do not count |
| `theBodyTouchesABlockUpToHalfItsWidthBesideIt` | Past a corner of the block the body still touches it; more than 0.3 past any of the four sides it does not |
| `excessIsTheSpeedThatTakesTheBodyOverTheSide` | Zero while the whole body stays in the block; otherwise the speed toward the side it crosses, for all four sides |
| `theLeafOfADoorTakesAPartOfTheBlock` | With a leaf on one side, the body reaches over that side and slides out sooner, and the middle is that of what is free |
| `theFeetAreInTheBlockThatTheMiddleOfTheBodyIsOver` | The block of the feet is the one that the middle of the body is over |
| `theDistanceToABlockIsMeasuredToItsMiddle` | The distance to a block is the one to its middle, seen from above |
| `theSpeedAsideIsWhatDoesNotLeadToTheBlock` | Of the speed, the part to a side of the way to a block, or away from it |
| `theSlideAsideIsTheOneOfThatSpeed` | How far the player slides to that side |

### KeysTest

Which way the keys to walk lead.

| Test | What it checks |
|---|---|
| `leadWhereThePlayerLooksOrToASideOfIt` | Each key leads ahead, back or to a side of where the player looks |
| `twoTogetherLeadInBetweenAndNoFarther` | Two keys lead in between, and not faster |
| `noneLeadsNowhere` | Without a key there is no way |
| `tellWhichOnesToPress` | Which keys belong to a way |

### GroundTest

What is around a player who walks freely, not from block to block.

| Test | What it checks |
|---|---|
| `isFreeWhereTheyWalkOrFall` | A flat floor and a drop that does not hurt are free |
| `isAClimbWhenTheyHaveToJump` | A block higher is a climb |
| `isAWallWhenItIsTooHighOrThereIsNoRoom` | Two blocks higher, or without room for the body, is a wall |
| `isDangerWhenItHurtsOrIsTooDeep` | Lava and a deep drop are danger |
| `isAvoidedWhenItDoesNotHurt` | Water and the like are kept away from, although they do not hurt |
| `findsThePlaceBelowOneInTheAir` | For a player in the air, the place below counts |
| `followsTheFeetFromBlockToBlock` | Where the feet are after going on to the next block, unless a wall or a deep drop is there |
| `whoIsThrownComesOverDangerUnlessAWallStopsThem` | Whether a body that is thrown comes over danger, unless a wall stops it |
| `whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether` | Who is thrown over an edge right beside them is over it altogether |
| `whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid` | Water does not matter to who is thrown, but lava and what is not loaded do |
| `theBodyTouchesWhatIsWithinHalfItsWidth` | The body touches what is within 0.3 blocks |
| `theBodyRunsIntoWhatIsHigherThanItsFeet` | It runs into a block unless its feet are high enough |
| `theBodyLandsOnTheHighestFloorBelowIt` | It lands on the highest floor below it |
| `dangerIsThePartOfTheBodyOverIt` | Danger is how much of the body is over it |
| `aWayIsClearWithoutAWallOrDangerBesideIt` | A straight way is clear when neither a wall nor danger is in the way of the body |
| `aWayIsClearOverStepsButNotToAnotherFloor` | It is clear over steps, but not to a floor above or below |
| `aWayIsLevelWithoutAStepUpOrDown` | It is level without a step up or down, a wall or danger under the body; a dirt path is no step, soul sand is |
| `aWayIsNotLevelOverWhatIsHardlyHigherAndHardlyLower` | A carpet alone is level with the ground, but not with a dirt path on the same way |
| `aWayIsNotLevelThroughTheCornerOfABlock` | It is not level when only a corner of the body gets into a block |
| `whatTheBodyIsOverNowBelongsToTheWay` | What the body is over at the start counts, also when it is there already |
| `aWayIsOpenWithoutDangerBesideIt` | It is open when it is level and there is no danger beside it either |
| `aWayIsOpenOnlyWithTheRoomThatItNeeds` | It is open only when there is as much room on each side as asked for; none is needed behind it or past its end |
| `aWayAtAnAngleHasRoomOnBothSides` | The same on a way at 45 degrees |
| `theLeafOfADoorIsAWallAndTheRestOfItsColumnIsFree` | The body runs into the leaf like into a wall, and into nothing beside it |
| `theLeafIsAWallOnWhicheverSideItIs` | The same for a player in the doorway, with the leaf on each side |
| `aStraightWayLeadsThroughNoDoorway` | A way through or out of a doorway is neither clear nor level nor open; one beside it is |
| `aDoorwayKeepsNobodyOutOfWhatIsUnderIt` | A magma block under a door is danger beside the way |

### StrideTest

Where the player gets to when they hold keys for a while.

| Test | What it checks |
|---|---|
| `walksAndSprintsAsFastAsVanilla` | 4.3 blocks a second, and 5.6 in a sprint |
| `goesOnWithOtherKeys` | They go one way for some ticks and then another one |
| `slidesOnWithoutKeys` | Without keys the player slides on |
| `isStoppedByAWallButSlidesAlongIt` | A wall stops them, but not along it |
| `getsOutOfADoorwayButNotThroughItsLeaf` | From a doorway they get out as fast as on open ground, but not through the leaf or the frame |
| `getsOutOfAWall` | Who is pressed into a wall gets out of it |
| `jumpsBeforeAStep` | They jump in front of a step |
| `aJumpOntoAStepTakesTime` | That takes longer than to walk on flat ground |
| `walksUpALowStepWithoutAJump` | They walk up a low step such as a slab |
| `isSlowInTheAirUntilItLands` | In the air the keys do little until they land |
| `fallsOffAStep` | They fall off a step |
| `letsGoOfTheKeysBeforeADrop` | They let go of the keys before they would slide over a drop |
| `tellsOfTheDangerItCannotAvoid` | When they slide into danger whatever they do, it says so |
| `doesNotMindDangerThatIsThereAlready` | Who is in danger already may walk out of it |
| `staysOverADeepDrop` | In the air over a deep drop the danger stays |
| `tellsHowFarAwaySomethingIs` | The distance to a point |

### GuideTest

Where to walk next on a way, without keeping to the middle of the blocks.

| Test | What it checks |
|---|---|
| `leadsAsFarAheadAsItIsClear` | Straight to the farthest of the next 6 places to which it is clear |
| `doesNotCutACornerThatIsInTheWay` | Not across a corner that is in the way |
| `leadsThroughADoorwayStepByStep` | To the block before a doorway, into it, out of it, and straight on from there |
| `leadsToTheNextPlaceInAnyCase` | At least to the next place |
| `doesNotLookAheadFromHighAboveTheGround` | From high above the ground, only to the next place |
| `aWayOfOnePlaceLeadsThere` | A way of one place leads there |
| `looksSoManyStepsAheadOfWhereThePlayerIs` | Of the next steps, as many as the player looks ahead, the farthest one that is straight ahead, or else the next one |

### EdgeTest

How the player gets over the edge of a block and back.

| Test | What it checks |
|---|---|
| `walksOutUntilItComesToRestPastTheEdge` | It walks out, and lets go once the slide is enough to get the eyes past the edge |
| `brakesBeforeItSlidesOffTheEdge` | When it would slide further than the block holds it up, it brakes |
| `walksBackUntilTheWholeBodyIsOnTheBlock` | It walks back until the whole body is on the block, or slides there |
| `isBackOnlyWhenTheWholeBodyIsOnTheBlock` | It is back only once the whole body is there |
| `comesToRestAboutAsFarOutAsItSays` | From wherever it sets out, it comes to rest at most 0.035 blocks from where a body past the edge is taken to be |

### CloserTest

How the player gets as close to something as the block where they stand allows.

| Test | What it checks |
|---|---|
| `theClosestIsWhereTheWholeBodyIsStillInThePlace` | The closest point is where the body still fits into the block, or right in front of the thing |
| `looksTowardTheClosestPointAndNotTowardTheThingItself` | It looks toward that point, which can be another way than toward the thing |
| `letsGoOnceItSlidesThere` | It lets go once the slide is enough to get there |
| `isThereOnlyAtRest` | It is there only when it is close enough and no longer slides |
| `comesToRestAsCloseAsItSaysAndInsideThePlace` | From wherever in the block it sets out, it comes to rest as close as the search for a way counts on, and never leaves the block |

### PathFinderTest

Which routes there are and which one is chosen.

| Test | What it checks |
|---|---|
| `walksStraightOnFlatGround` | The route on flat ground is every block up to the target |
| `ofRoutesThatTakeEquallyLongItGoesForTheOneNearestToTheStraightLine` | On open ground every step is at most 0.71 blocks beside the straight line, at five slopes in every direction, and the search tries no more places than the route has |
| `standingOnTheGoalIsAnEmptyRoute` | Standing on the target already is a route without steps |
| `ofSeveralFloorsItGoesToTheOneAtTheHeightOfTheGoal` | With floors above each other at the target, it goes up to the one at the given height |
| `goesAroundAWallTooHighToClimb` | A wall 2 blocks high is walked around, not through |
| `goesThroughADoorway` | A door in a wall whose leaf is at the side of the way is walked through |
| `doesNotGoThroughTheLeafOfADoor` | With the leaf across the way there is no route, or one around through a gap |
| `prefersFlatGroundOverABumpOfTheSameNumberOfSteps` | Of two routes with 3 steps, the flat one is chosen |
| `walksAroundADipWhenThatIsFaster` | Four flat steps are chosen over a drop and a climb, which are fewer steps but take longer |
| `avoidedBlocksAreNotWalkedThroughOrOn` | A row of blocks to avoid stops the route when it is underfoot, at the feet or at the head |
| `keepsAwayFromWhatHurts` | The route goes around the places beside something that hurts, be it level with the floor, the feet or the head |
| `keepsAwayFromADropThatHurts` | The same beside a pit 4 blocks deep |
| `walksAlongADropThatDoesNotHurt` | Beside a pit 3 blocks deep the route stays straight |
| `walksAlongAnyDropWhenNoFallHurts` | Beside a pit of 30 blocks the route goes straight on when no fall hurts the player |
| `walksPastDangerWhenThereIsNoOtherWay` | On a path one block wide beside something that hurts, there still is a route |
| `unloadedBlocksAreNotWalkedThroughOrOn` | Unloaded blocks stop the route like blocks to avoid |
| `startAndGoalMustBePlacesToStand` | A start or target in the air, or a target without room for the head, gives its own error |
| `saysWhenTheGoalIsNotLoaded` | A target in an unloaded area has a reason of its own |
| `saysWhenThereIsNoWayOutOfWhereThePlayerIs` | On a single block with nothing around it, the reason is that there is no way out |
| `withoutARouteItNamesTheNearestPlaceItCanReach` | With the way blocked, the last place before the obstacle is named |
| `withoutAHeightItEndsOnTheGroundAtTheTarget` | Up a stairway to a target without a height, the route ends on top |
| `withoutAHeightItEndsOnTheFloorReachedSoonest` | Of two floors at the target, the one that takes less time is chosen |
| `withoutAHeightTheNearestPlaceIsMeasuredHorizontally` | The top of a stairway next to the target is nearer than its foot |
| `givesUpAfterTheSearchLimit` | A search that reaches its limit says so instead of claiming there is no route |
| `tooFarIsMeasuredHorizontally` | A target exactly at the distance limit is allowed however high it is; a little farther is not |
| `whoeverIsInWaterSwimsToTheShoreFromWhichTheyGetToTheGoal` | From a river it leads to the farther shore when the target is on that side |
| `whoeverIsInAWaterfallGetsUpOrDownItToTheGoal` | From the middle of a waterfall it leads down to a target at the foot, and up to one on top |
| `whoeverStandsDoesNotGoIntoWater` | From a shore there is no route over the river |
| `waterIsNoGoalAndNotTheNearestPlace` | A target in water has the reason that nobody can stand there; without a height, the shore is the nearest place |
| `ashoreIsTheNearestPlaceToStand` | The nearest place to stand, whichever side it is on |
| `ashoreIsThePlaceFromWhichTheyGoOnBestWhenThatIsKnown` | When it is told what is left to do from each place, it is the farther shore if that saves more than the longer swim takes |
| `ashoreIsTheNearestPlaceWhereTheSeaGoesOnTowardTheTarget` | On a sea too wide to search, with the target beyond it, it is the shore behind the player |
| `saysWhenThereIsNoShore` | On a sea without ground, or with none within the search limit, that is a reason of its own |
| `whoeverSwimsTakesTheShortestWayPastWhatHurts` | On the way ashore, no detour is made around what hurts beside it |
| `awayIsTheNearestPlaceWithNothingBesideItThatHurts` | From a bank beside lava it is one step away, and from there none |
| `awayIsNoLongWalk` | On a long causeway over lava there is none near enough |
| `toWaterIsTheNearestPlaceInIt` | From the bank into the river, and nowhere without water |
| `aSearchForMoreThanOnePlaceSetsOutOnlyFromAPlaceToStand` | The search that a fight uses does not begin in water |
| `searchesForAnyPlaceThatWillDo` | A search ends at any place that will do |
| `triesNoMorePlacesThanAllowed` | It gives up after the number of places it was given |
| `searchesOnlyFromAPlaceToStand` | It begins only where the player can stand |
| `aSearchInPartsFindsTheSame` | A search that is made a part at a time ends like one made at once |
| `goesAroundWhatTakesLongerThanTheDetour` | A place that holds the player up is gone through when that takes less time than the way around, and never when it is no way at all |
| `endsOnlyWhereARouteCanEnd` | A place that only leads somewhere else is no target, and not the nearest place either |
| `twoWaysMakeOneUnlessThereIsNone` | Two ways, one after the other, make one; when there is none for one of them, the reason is told |
| `aRouteTellsHowLongItTakes` | The ticks of a route, of two that make one, and 0 without a route |

### WalkerTest

What to do in one tick, and when the walk ends.

| Test | What it checks |
|---|---|
| `facesTheCenterOfTheNextStep` | The facing toward a step to the east, south, west and north |
| `movesOnWhenStandingInTheStep` | Standing in a step turns to the next one; standing in the last one arrives |
| `theWayLeadsFromTheStepReachedLastToTheGoal` | The way to show begins at the step reached last and has all that come after it, at the height of their floors |
| `theWayStaysWhereAFloorHasGone` | A step whose floor has gone is shown where it was |
| `aStepIsNotReachedInTheAir` | Being in the target block counts only on the ground |
| `aRouteNeedsAStep` | An empty route is refused |
| `jumpsOnlyWhenBlockedOnTheGroundBeforeAHigherStep` | No jump before touching the block, in the air, when what is left is only a step, or when blocked on flat ground |
| `goesToTheMiddleFirstWhenItStartsAtTheSideOfItsBlock` | Starting with its body over the side of the block, it heads for the middle before going on |
| `theStartIsAStepWhenItIsTheGoalOrThePlayerIsBesideItAndTheRoute` | The route begins with the start itself when that is the goal or the player is beside it, but not when the first step is right below the player |
| `goesOntoTheStartFirstWhenItsEdgeHoldsThePlayerUp` | Beside the start, it heads for the middle of the start, then for the next step |
| `theStartCanBeTheGoal` | From beside the start to the start itself; it arrives only when its whole body is in that block |
| `endsWhenTheStartNoLongerHoldsThePlayerUp` | Too far beside the start to be held up by it, the walk ends |
| `turnsOnlyWhenItsBodyIsInsideTheBlock` | Just inside the block where the route turns, it keeps going straight; in the middle it turns |
| `keepsTheFacingRightAboveTheStep` | Right above the step there is no direction to face, so the facing stays |
| `brakesBeforeFallingPastTheLanding` | In a drop it presses back, facing the way it moves, when it would land too far |
| `slidesSlowlyOffALedgeBeforeADrop` | Before a drop it walks to the edge, lets go once the slide is enough, and walks on if it stops on the ledge or something else holds it up |
| `brakesBeforeSlidingOffTheSideOfTheRoute` | It brakes when sliding south on the way east, and when sliding east on the way south |
| `brakesInTheGoalBeforeItsBodySlidesOut` | In the target it presses back when a part of the body would slide out, but not below half a push of speed, nor when it comes to rest inside by itself; it has not arrived while it still slides |
| `brakesOnTheWayToWhereItMustNotSlidePast` | On blue ice it brakes in the block before the target, a turn or a landing, but not when the route goes straight on or it is slow enough |
| `brakesInAJumpOnlyOnceItIsOverTheBlock` | Jumping up to the target it presses forward until it is over the block, and brakes then |
| `brakesInTheAirOnTheWayDown` | On the way down to the target it brakes in the air as well |
| `arrivesOnlyIfItsBodyStaysInTheGoal` | With a part of the body outside the target, even if it is about to slide in, or about to slide out, it has not arrived |
| `isStuckWhenAStepTakesTooLong` | After 50 ticks on one step the walk ends as stuck |
| `whoFallsDeepIsNotStuck` | A fall of 99 blocks takes longer than a step may, and the player is not stuck; `maxTicks` counts the fall |
| `eachStepGetsItsOwnTimeAndTheWalkEndsWithinMaxTicks` | The time starts again at each step, and a walk that never comes to rest ends exactly at `maxTicks` |
| `endsWhenMovedOffTheRoute` | Standing beside, past, below or above the route ends the walk of a player who has to keep to the steps |
| `goesOnWhileItBouncesAboveTheRoute` | In the air above the route the walk goes on, and so it does after landing |
| `goesOnWhenABounceCarriesItOntoTheStepAfterTheNext` | On the edge of the higher step after the next one it heads for that step; at that height but not touching it, the walk ends |
| `brakesBeforeAnsweringThatItWasMovedOffTheRoute` | While still sliding it brakes first; getting back on the route by then does not save the walk |
| `landsBeforeAnsweringThatItWasMovedOffTheRoute` | In the air it waits for the ground first |
| `stepsUpWithoutAJump` | No jump before stairs, even when something blocks the player |
| `walksDownAStepWithoutLandingFirstWhenTheRouteGoesStraightOn` | Half a block down it walks on when the route goes straight on, and lets go of the keys before a turn or the target |
| `arrivesOnlyWithItsFeetOnTheFloorOfTheGoal` | Over a dirt path but still held up by the block before is not an arrival |
| `endsWhenTheNextStepCanNoLongerBeMade` | Removing the block under the next step ends the walk |
| `endsWhenThereIsNoLongerRoomToJumpOntoTheNextStep` | The same when a block comes above the head of a player who has to jump up |
| `endsWhenTheStepIsGoneAlthoughTheBlockBehindHoldsThePlayerUp` | The same when the player is in that step already, but still held up by the block behind |
| `theBlockBehindMayGoOnceThePlayerIsInTheStep` | Removing the block behind does not matter any more then |
| `walksOnOutOfAFireThatComesToWhereItIs` | A fire that comes to where the player is does not end the walk, at the start or on the way |
| `endsWhenAFireComesToTheNextStep` | A fire in the step ahead does |

### WalkerStraightTest

When the player leaves the steps to walk straight over open ground, and when not.

| Test | What it checks |
|---|---|
| `goesStraightAcrossOpenGround` | Over open ground it heads straight for the end of the route |
| `looksSixStepsAheadAtMost` | It heads for the sixth step at most |
| `setsOutFromTheSideOfItsBlock` | At the side of its block, it does not go to the middle first |
| `facesTheSameWayUpToTheTarget` | At a slope of 2:1, it faces the same way at every place up to the target |
| `goesOnStraightFromWhereverItIs` | Beside the route it goes on straight |
| `keepsToTheStepsWhenItHasTo` | A walk that has to keep to the steps, as on a road, never goes straight |
| `goesFromStepToStepWhereTheGroundIsNotOpen` | With a wall, a step up or down, a slab, soul sand, a deep drop, fire or water in between, it goes from step to step |
| `theGroundIsOpenWhereItIsHardlyLower` | It goes straight across a dirt path |
| `keepsABlockAwayFromDangerBesideTheStraightWay` | With a deep drop or fire beside the straight way, it heads only for a step whose way stays a block away from it |
| `setsOutOnlyWhereItsSlideHasRoom` | Sliding toward a wall, it sets out on a way farther from it |
| `setsOutOnlyWithSomeRoomToSpare` | At rest, too, it does not set out where the body would pass less than 0.1 blocks beside a wall |
| `brakesASlideTowardWhatIsBesideTheStraightWay` | On a straight way it brakes a slide to a side only when there is something |
| `doesNotGoStraightWhileItBounces` | On slime that throws it up again, it goes from step to step |
| `goesPastWhatAppearsOnTheStraightWay` | When a wall appears on the straight way, it heads for the last step that it still gets straight to |
| `goesOnFromStepToStepWhenTheStraightWayEndsOverOne` | When fires appear beside the way and it is over a step, it stops its slide to a side once, and goes on from step to step |
| `doesNotJumpOnAStraightWayWhereTheRouteBesideItClimbs` | A step up that it passes on a straight way is no reason to jump |
| `getsBackOntoTheRouteWhenTheStraightWayEndsBesideIt` | When a fire appears next to it beside the route, it goes to the nearest step |
| `endsWhenTheRouteIsGoneWhereTheStraightWayEnds` | When the floor of the whole route goes, the walk ends because the blocks changed |
| `endsWhenAWallComesBetweenItAndTheRoute` | The same when a wall shuts it off from the route |
| `walksOnOutOfAFireThatComesToWhereItIsBesideTheRoute` | Beside the route, too, it walks on out of a fire that comes to where it is |
| `goesOnWhenItIsPushedAsideOnOpenGround` | After a push on open ground it goes straight on from there |
| `goesOnWhenItIsPushedIntoTheAirAboveOpenGround` | The same while it is still in the air |
| `goesBackWhereItsSlideHasRoom` | Back to the route, it skips steps that it does not get to, and one where it would slide into a fire beside the way |
| `brakesFirstWhenNoWayBackHasRoomForItsSlide` | When there is no other, it stops its slide first and then goes back |
| `endsRatherThanGoBackThroughTheCornerOfAFire` | The walk ends when each way back would take a corner of the body through a fire |
| `endsWhenItIsPushedToWhereNoStraightWayLeadsBack` | The walk ends after a push onto something higher, down a step, over a deep drop, too far away or behind a wall, also in the middle of a straight way |
| `endsWhereOnlyAStepFartherAheadThanItLooksIsInReach` | It does not go back to the seventh step |
| `isStuckWhenItDoesNotGetOnOnAStraightWay` | A player who does not move is stuck after 50 ticks on a straight way, too |
| `eachStepThatItPassesGetsItsOwnTimeOnAStraightWay` | The time starts anew with each step that it passes |
| `theWayLeadsFromTheStepPassedLastToTheGoal` | The way to show begins at the step passed last, also when the player is beside it |
| `turnsTowardTheNextStepsAsSoonAsTheyAreOpen` | One step on, it heads for the step that comes into reach |
| `brakesAtTheEndOfAStraightWay` | At the target it brakes when it would slide out, and arrives with the whole body inside |
| `brakesEarlyOnIceBeforeTheEndOfAStraightWay` | On blue ice it brakes blocks before the target when it would slide past it |
| `doesNotBrakeOnIceWhereTheRouteGoesStraightOn` | It does not when only the straight way ends, and the route goes on in the same direction |

### WalkerSprintTest

Where the player sprints on the way.

| Test | What it checks |
|---|---|
| `sprintsStraightOverOpenGround` | On a straight way over open ground there is room to sprint |
| `walksFromStepToStep` | Not from step to step: past fire, or when it has to keep to the steps |
| `beginsNoShortSprint` | It begins only with room for two blocks of it |
| `walksTheEndOfAStraightWay` | It stops sprinting where it would come to rest within a block of the end of the straight way |
| `slowsDownEarlierOnIce` | On blue ice, where it slides 2.5 blocks, it stops sprinting that much earlier |
| `walksBackToTheRouteAfterAPush` | Beside a fire after a push, it walks back to the route |
| `walksOnWhereTheStraightWayEnds` | It stops sprinting when fire appears beside the way |
| `touchesNothingAtASprint` | Moved as in vanilla, over random ground with walls, fires and deep holes, of stone and of blue ice, it arrives and its body never gets into any of them |

### WalkerDoorwayTest

How the player gets through a doorway.

| Test | What it checks |
|---|---|
| `goesPastTheLeafInTheMiddleOfWhatIsFree` | Into the doorway and out of it, it faces the middle of what the leaf leaves free |
| `linesUpBeforeItGoesIn` | Where the body would touch the leaf, it goes to the side first |
| `brakesASlideTowardTheLeaf` | It brakes a slide that would end at the leaf, and no slower one |
| `runsIntoNeitherLeafNorFrame` | Moved as in vanilla, from 21 places on one side to 3 on the other, in every direction and with either leaf, it arrives and nothing ever stops it |
| `setsOutInADoorway` | The same from inside the doorway |
| `endsWhenTheDoorIsClosedInItsWay` | When the leaf turns across the way, the walk ends because the blocks changed |

### BubblesTest

The way out of a bubble column, in a shaft in stone.

| Test | What it checks |
|---|---|
| `holdsWhoeverHasAPartOfTheBodyInIt` | It carries a player who is in it with a side, the head or the feet, and none right beside, below or above it |
| `theWayOutLeadsIntoTheWaterBesideIt` | Out into plain water |
| `theWayOutLeadsToAFloorBesideIt` | Out through an opening at the bottom |
| `theWayOutLeadsOntoTheShoreAtTheSurface` | At the surface onto the ground beside it, and not from farther down |
| `theWayOutOfSeveralColumnsIsTheShortestOne` | Several columns side by side are left on the nearest side |
| `whoeverIsHeldAtASideGoesToTheMiddleOfTheirBlock` | A player in plain water whom the column beside it touches goes to the middle of their block |
| `whoeverStandsOnSoulSandIsInTheColumnAboveIt` | On soul sand, which is lower than a block, the way out begins in the column above it |
| `thereIsNoWayOutBetweenWalls` | Between walls there is none |

### RegionTest

Where a player can walk to.

| Test | What it checks |
|---|---|
| `itHasEveryPlaceThatOneCanWalkTo` | Every place on a floor, but none in a wall or on top of it |
| `theNearestComeFirst` | They come in the order of how long the way takes, the place of the player first |
| `itEndsAfterSoMany` | It says when there are more than were looked at |
| `nobodyGetsAnywhereFromWhereNobodyCanStand` | From the middle of the air there are none |

### AreaTest

Places between which the player gets to and fro, and what becomes of them when a block comes or goes.

| Test | What it checks |
|---|---|
| `aBlockOnTheGroundTakesOnePlaceAndBringsAnother` | The place with the block is gone, and the one on top of it is new |
| `whatIsFarAwayChangesNothing` | A block high above them |
| `theLastGapInAWallPartsIt` | When it is closed, they are to be looked for anew |
| `whereNothingIsLeftAroundItItIsLookedForAnew` | So they are when nobody can stand any more where the block has come |
| `besideWaterItIsLookedForAnew` | So they are when there is water around the block, or when it held the water back |
| `nobodyStandsInTheAir` | From there, there are none |
| `itIsWhatALookAllAroundFinds` | In 300 random worlds in which up to 60 times some blocks come or go, they are the same as when all of them are looked for anew |

### StepsTest

What is remembered of a world for many searches in it.

| Test | What it checks |
|---|---|
| `aroundOtherBlocksTheyAreFoundAnewAndElsewhereTheyAreKnown` | In 60 random worlds, after some blocks have changed, the moves from every place are those that one finds who looks at the whole world again, also where only ways that lead back count |
| `whereTheWorldEndsNobodyGoesOnAndElsewhereAllIsTheSame` | In 30 random worlds that end at some distance, the moves from every place are those that one finds in a world with nothing to stand on beyond that |
| `aWorldThatRemembersLooksAtEachBlockOnce` | Two searches around a player look at no block twice |
| `withoutAnyOtherBlocksItIsTheSameWorld` | Nothing is made anew when no block has changed |

### SwimTest

Where a player in water can get to, in a channel one block wide.

| Test | What it checks |
|---|---|
| `swimsAlongTheSurfaceAndOntoTheShore` | Along the channel in both directions, and onto the ground on both sides |
| `toRiseTakesLessTimeThanToSwimToASide` | A block up takes 5.7 ticks and one to a side 10.2 |
| `underWaterItOnlyRises` | With water above it, the only way is up |
| `theFootOfAWaterfallHasAWayToASide` | With water above and air above the water beside it, there is a way to that side, too |
| `aWaterfallHasAWayDown` | From the stream above it into the waterfall, and from there into the water below, but not to the bottom of that |
| `toDiveTakesLessTimeThanToRise` | A block down takes 4.4 ticks |
| `underACeilingThereIsNoWay` | With a block above the water there is no way at all |
| `doesNotSwimUnderACeiling` | Water with a block above it is not swum into |
| `aShoreHigherThanTheWaterIsAWall` | Ground one or half a block higher than the water is no shore |
| `aShoreCanBeLowerThanTheWater` | Ground a little lower than the water, or a whole block, is one |
| `theShoreNeedsRoomForTheBody` | A shore needs room for the head, and nothing on it that hurts |
| `toGetOutItNeedsRoomAboveTheWater` | With a block two above the water, nobody gets out there, but they can swim on |
| `inAFloodedTunnelThePlayerWalksOutOnTheBottom` | Under a low ceiling, water one block deep has a way out onto a floor as low as its own, but deeper water has none |
| `aDoorwayIsNoShore` | A shore with a door on it is none |
| `whoeverStandsAshoreDoesNotGoIntoTheWater` | From the shore no step leads into the water |

### SwimmerTest

What to press while swimming, and when it ends.

| Test | What it checks |
|---|---|
| `risesFirst` | Only jump until the feet are in the water at the surface, then forward as well |
| `swimsToTheSideWhileRisingWhereNothingIsInTheWay` | Forward as well while rising where there is water beside them, but not against the shore |
| `whoeverIsCarriedAsideWhileRisingSwimsBack` | One who drifts off while rising swims back to the way |
| `holdsJumpAlongTheSurface` | Along the surface jump is held, but not while the feet are above the water |
| `climbsOntoTheShoreAndWalksOn` | Forward and jump until the feet are on the edge, then without jump, and as an ordinary walk to the target |
| `walksOntoAShoreThatIsLowerThanTheWater` | Onto a lower shore the player jumps only while the feet are below it |
| `theFloorOfThePoolIsNoShore` | A player on the floor of the pool still jumps at the shore |
| `whoeverIsCarriedOnGoesOnFromThere` | Whoever a current has carried past a place goes on to the next |
| `endsWhenTheShoreIsGone` | A block on the shore ends it |
| `eachPartOfTheWayGetsItsOwnTime` | Every part may take 50 ticks, then the player is stuck; `maxTicks` counts all parts |
| `theWayLeadsThroughTheWaterToTheGoal` | The line and the progress on the HUD count the water and the walk as one way |
| `whoeverSetsOutAshoreOnlyWalks` | From a shore the walk is an ordinary one |

### SwimmerWaterfallTest

The same on the way down a waterfall that ends right below the stream it comes from.

| Test | What it checks |
|---|---|
| `thePoolBelowDoesNotCountBeforeThePlayerIsThere` | A place that is right below the stream does not count as reached from above |
| `divesInTheMiddleOfTheWaterfall` | Forward over the edge, and only sneak once the whole body is in the column of the waterfall |
| `fromTheFootItGoesOnToTheSide` | In the lowest block they swim on to the side |
| `whoeverSlipsOutHighUpGetsBackIn` | Beside the waterfall and above its foot, they go back toward it, without sneak |
| `whoeverHasFallenBesideItGoesOnFromThere` | Down in the pool they go on to the shore, and not back to the foot |
| `eachBlockDownGetsItsOwnTime` | Every block down may take 50 ticks, then the player is stuck |

### GazeTest

How far up or down the player looks on a walk.

| Test | What it checks |
|---|---|
| `onLevelGroundThePlayerLooksStraightAhead` | Neither up nor down |
| `upStairsTheyLookUpAndDownStairsDown` | 45 degrees on stairs that go up or down one block with each step |
| `whatIsFartherAwayDoesNotCountYet` | A step up after 7 steps does not change it |
| `nearTheEndTheLookLevelsOut` | With two steps up left, less than on stairs that go on; at the end, straight ahead |
| `theLookTurnsSlowly` | By 5 degrees a tick, and not past where it belongs |

### WayTest

How far a walk has come.

| Test | What it checks |
|---|---|
| `progressIsWhatIsDoneOfAll` | Such as `14/25` |

## Going through doors (`core/going`)

### DoorTest

A closed door on the way.

| Test | What it checks |
|---|---|
| `itHasTwoHalves` | A door is in its block and the one above it, and in no other |
| `theLeafIsInTheWayOnItsSideInBothDirections` | The leaf bars the way in and out on its side, and not past it; once the door is open, it does so on another side |
| `whoSetsOutInTheDoorwayComesFromNoSide` | From inside the doorway only the way out counts |
| `aPressurePlateOpensItOnlyForWhoStandsOnIt` | An iron door opens from the place with the plate, not from behind it or from the doorway; a wooden one opens from everywhere |
| `theWalkBreaksNothingThatHoldsOnToADoor` | The refusal to open a door with a torch on it, and none without; only for a door that a click opens it names `switch_block` |
| `aClosedDoorIsNoTarget` | The error for a target in a closed door |

### DoorsTest

The world as it is for a player who opens doors.

| Test | What it checks |
|---|---|
| `theLeafOfAClosedDoorIsInNobodysWay` | Both halves of a door that a click or a pressure plate opens are room to every side; the wall beside it is a wall |
| `otherDoorsAreAsTheyAre` | An iron door without a pressure plate and an open door keep their leaf |
| `oneThatDidNotOpenCountsAsClosedFromThenOn` | A door that did not open bars the way until the call ends, also when it is open by then |
| `noRouteEndsInAClosedDoor` | A route can end in an open door and in front of a closed one, but in no closed one |
| `aDoorTakesTimeWhenItsLeafIsInTheWay` | To go through a closed door costs extra, but not past its leaf |
| `aDoorIsNoWayWhenItsLeafIsInTheWayOpenAndClosed` | Where the leaf of the open door would bar the way as well, there is none |
| `aPressurePlateIsAWayOnlyFromItsSide` | An iron door is a way from the side with the plate, and none from behind it or out of the doorway past its leaf |
| `onlyWhatCanBeOpenedHasToBe` | Iron doors without a pressure plate and doors that did not open are not to be opened |
| `onSoulSandTheFeetAreBelowTheDoor` | On a floor hardly lower than a block, the door is found above the feet |

### RouteTest

A route with the doors and the walls to climb on it.

| Test | What it checks |
|---|---|
| `aDoorIsOpenedFromThePlaceBeforeIt` | The door is found on the route, and is opened from the place before its doorway |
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
| `eachDoorAddsTwoClicksAndTwoWalksToThem` | How long a route can take at most, with a door and without |
| `aDeepFallAddsItsTime` | The time for a route counts how long a deep fall on it takes |
| `showsWhatIsAheadToTheEnd` | What is shown of it: all places that are left, where it ends and how much is done |

### RouteSearchTest

Which way is chosen when there are doors or walls to climb, and what an error says about them.

| Test | What it checks |
|---|---|
| `aShortDetourIsTakenInsteadOfADoorAndALongOneIsNot` | A gap 2 steps farther is taken instead of the door, one 4 steps farther is not |
| `whatWouldComeOffKeepsADoorShut` | A door with a torch on it is not opened, and the error names both |
| `thenItGoesAroundOrThroughAnotherDoor` | With a gap or another door, that is the way |
| `aDoorThatDidNotOpenIsAWallUntilTheCallEnds` | A door that did not open is on no route any more, and the error says why |
| `whoWalksAroundForLongerOpensWhatAClickOpens` | For work with many walks a closed door is a way when a click opens it, but not with a pressure plate, with a torch on it, or when it did not open before |
| `withoutAWayTheNextStepIsToMakeOne` | When there is no way, the hint is make_path with the same target; when no height was given, it asks for one |
| `aDoorThatStaysClosedIsOpenedBeforeAWayIsMade` | With a door that stays closed, the hint names switch_block first, and make_path after it |
| `anIronDoorThatStaysClosedTakesItsPlateOrALever` | For an iron door the hint is to break what it holds, or to use a lever when its plate did not open it; with one more door that opens by hand, it is that one |
| `anIronDoorIsAWallThatNobodyNames` | An iron door without a pressure plate bars the way, and the error stays as it is |
| `anIronDoorIsAWayOverItsPressurePlateAndNotBack` | With a plate on one side there is a route from there and none back, and the closed door is no target |
| `whoIsShutInTheDoorwayOfAnIronDoorFindsNoWayPastItsLeaf` | From the doorway of a closed iron door there is a route only to the side without the leaf, also with a plate on both sides |
| `tellsOfTheClosedDoorAtTheTarget` | A target in either half of a closed door is told apart from one in a wall |
| `withoutAHeightItDoesNotEndInTheDoorEither` | Without a height there is no route into a closed door either; the door is named as with a height, and a wall or a place behind it is not taken for it |
| `whoStandsNowhereIsNotToldOfTheDoor` | When the player is in no place to stand, that is the reason, and not the closed door at the target |
| `climbsAWallWhereThatIsQuickerThanToGoAround` | A wall is climbed, but not with a step right beside it; with one far away it is |
| `withoutEnoughBlocksAWallIsOne` | A wall of 3 takes two blocks, and one of 4 is not climbed with any number |
| `theBlocksHaveToBeEnoughForAllWalls` | Two walls take a block each; with only one there is no climb at all |
| `aWallThatThePlayerDidNotGetUpIsClimbedFromSomewhereElse` | After a climb that failed, the route leads up from another place, and the error says why |

### JourneyTest

What the player does next on the way, and which doors and blocks they have left.

| Test | What it checks |
|---|---|
| `withoutADoorItIsOneWalk` | Without a door it is one walk to the end |
| `opensADoorAndClosesItFromTheFirstPlaceBehindIt` | Walk up to the door, open it, walk through, close it, and go on |
| `leavesADoorThatSomebodyElseHasOpened` | A door that was open when the player came is not closed, and no error tells of it |
| `waitsForAPressurePlateAndLeavesTheDoorToIt` | The player waits on the plate until the door is open, and does not close it behind them |
| `tellsOfADoorThatDoesNotOpenFromTheOtherSide` | An iron door without a plate behind it is in the reply and in errors, once the player is through |
| `inTheDoorwayTheOtherSideIsStillToCome` | While the player is in its doorway, no error tells of it yet |
| `looksForAnotherWayWhenAPressurePlateDoesNotOpenTheDoor` | After 3 seconds, counted anew for each door, the door counts as one that did not open, and the error says why |
| `closesTheFirstDoorBeforeItOpensTheSecond` | With one place between two doors, the first is closed before the second is opened |
| `withoutAPlaceBetweenTwoDoorsItClosesBothBehindTheSecond` | The second is opened from the doorway of the first, and both are closed behind it |
| `looksForAnotherWayWhenADoorDoesNotOpen` | After a door that did not open comes another route, from where the player is |
| `aDoorThatIsOpenAlthoughItWentWrongIsThePlayersToClose` | When the click went wrong but the door is open, the player closes it |
| `onAnotherWayItClosesTheDoorOnceThePlayerIsOutOfItsDoorway` | A door that was opened before the route changed is closed from the first place out of a doorway |
| `tellsOfADoorThatDidNotCloseAndGoesOn` | A door that did not close is in the reply and in errors, and the walk goes on |
| `namesEachDoorThatIsLeftOpen` | Several doors are all named, also one that the player has yet to close, and none that is closed by now |
| `aDoorThatIsClosedAllTheSameIsNotLeftOpen` | When the click went wrong but the door is closed, nothing is told |
| `aDoorThatSomebodyElseHasClosedSinceIsNotLeftOpen` | Neither the reply nor an error names a door that the player sees closed by then; the others are still named |
| `aDoorThatItClosesLaterIsNoLongerLeftOpen` | A door that is opened and closed once more is no longer told of |
| `showsTheWholeWayAlsoInFrontOfADoor` | The way that is shown goes on behind the door, and tells how much of all is done |
| `hasTimeForOtherWaysOnlyWhenThereIsADoor` | The most ticks it can take: what the steps need, and with a door as many as a call may take |
| `takesNoLongerThanACallMayOnALongWay` | On a long way without a door it is no more than that either |
| `whenTheTimeIsUpItSaysWhichDoorsDidNotOpenAndHowToGoOn` | The error when they are over says where the player is, which doors did not open, and how to go on |
| `stopsAtTheFootOfAWallToClimbItAndGoesOnFromTheTop` | Walk to the foot, climb, and walk on from the top; such a way has the time of a whole call |
| `looksForAnotherWayWhenThePlayerDoesNotGetUp` | After a climb that failed comes another route, from where the player is |
| `tellsOfTheBlocksThatAreStillThere` | Blocks that could not be taken away again are in the reply and in errors |
| `closesADoorBeforeItClimbs` | A door right before a wall is closed first |

## Marks in the world (`core/marks`)

### TrailTest

The line on the floor along the rest of a walk.

| Test | What it checks |
|---|---|
| `theLineBeginsHalfAStepBeforeThePlayer` | It gets its full strength within half a step from there, lies just above the floor, and has the same width everywhere near the player |
| `itEndsAtTheBlockOfTheGoal` | Nothing of it is in the block of the target, which has a mark of its own |
| `itGoesOnToAGoalFarAwayWithoutFading` | To a target 60 blocks away it is as strong everywhere, and has few pieces where it goes straight on |
| `farAwayItFacesThePlayerAndIsWider` | Near the player it lies flat; far away its side is at right angles to where they look, and it gets wider with the distance |
| `itDoesNotTwistWhereItRisesOverTheEyes` | Up from below the eyes to above them, its sides do not change places |
| `nothingJumpsWhenThePlayerGetsToTheNextStep` | Each place on it is as strong right before a step is reached as right after |
| `itGoesAroundACornerInACurve` | At a corner it is nearer to the inside than the middle of the block |
| `itRisesBeforeAHigherStepAndSinksAfterIt` | Up and down a step it changes its height before the edge or after it, so that it is never inside a block |
| `straightUpItStaysAsWide` | On a ladder it is as wide as on the way there, also when the walk begins at its foot |
| `aRoadCanBeginWithTheSamePlaceTwice` | A first step to the same place does no harm |

### FramesTest

The frame around the blocks to dig, to place or to use.

| Test | What it checks |
|---|---|
| `allSidesOfABlockMakeTwelveLines` | A block to dig shows all of its edges, from wherever the player looks |
| `theSidesThatAreSeenAreThoseTowardThePlayer` | The other frames are one square from straight before a block and three sides from above a corner, and from inside the block there is none |
| `blocksThatTouchHaveOneFrameTogether` | There are no lines between them, beside each other or behind each other |
| `theFrameFollowsTheShapeOfTheBlocks` | Three blocks in the shape of an L have lines at each corner of it, and none elsewhere |
| `blocksThatDoNotTouchHaveAFrameEach` | Also when they only have an edge in common, which is drawn once |
| `theLinesFaceThePlayerAndLookEquallyWide` | Each line is at right angles to where the player looks, and gets wider with the distance |
| `theLinesGoPastTheCornersByHalfOfTheirWidth` | Lines that meet make a whole corner |
| `anEdgeThatPointsAtTheEyesIsNotSeen` | Such a line has no width |

### LingeringTest

How long a mark stays that is there only for a moment.

| Test | What it checks |
|---|---|
| `whatIsThereForAMomentStaysForAWhile` | It is shown for 15 ticks from its beginning |
| `whatIsThereForLongerGoesAtOnce` | After 15 ticks it is gone in the tick in which it ends |
| `somethingNewIsShownAtOnceAndHasItsOwnTime` | The next mark takes the place of one that stays, and has 15 ticks of its own |
| `afterClearingNothingStays` | A pause or a hidden HUD takes away what stays |

### OpeningTest

The sides of the hole that is left when the blocks are dug. These get the tint.

| Test | What it checks |
|---|---|
| `twoBlocksBesideEachOtherAreOneHole` | Two blocks beside each other have no side between them |
| `withoutBlocksThereIsNoHole` | With nothing to dig there is nothing to show |
| `everySideFacesOutward` | The corners of each side are on that side of the block, and in the order that makes it face outward |

## Breaking (`core/breaking`)

### BreakRulesTest

Which blocks may be broken, and the reason when one must stay.

| Test | What it checks |
|---|---|
| `blocksWithNothingAroundMayBeBroken` | A block with nothing special around it may be broken |
| `blocksWithoutWhichThePlayerWouldFallWithOthersStay` | A block stays when gravel or the like would fall with the player without it; the reason names it |
| `blocksWithoutWhichThePlayerWouldFallBadlyStay` | So does one without which the player would fall badly; the reason says how |
| `blocksThatHoldBackAFluidStay` | So does a block with water or lava in or beside it; the reason says which |
| `blocksThatKeepSomethingFromFallingOnThePlayerStay` | So does a block that keeps something from falling on the player; the reason names it |
| `whoIsBuriedMayDigAlthoughMoreFalls` | Except when the player is stuck in the block: then it may be broken although more falls |
| `theFirstRuleThatAppliesIsTheReason` | When several rules apply, the reason is the first, in the order above |
| `theHintIsAnotherPlaceToStandWhereThatHelps` | The hint for a bad fall is make_path or a place beside the block, for something that falls on the player a place that is not below it, and for water or lava the usual one |

### ToolChoiceTest

Which of the items the player carries to break a block with.

| Test | What it checks |
|---|---|
| `theFastestIsTaken` | Of tools of one kind, the fastest |
| `theWrongToolIsNotTakenHoweverFast` | A tool that is not good enough for the block is not taken when there is one that is, and does not keep a slower one from being used |
| `theWrongToolIsTakenWhenThereIsNoRightOne` | Without one that is good enough, it is taken after all |
| `aToolThatIsNoFasterThanTheHandIsSpared` | A tool is not used when something that does not wear out is as fast |
| `anOrdinaryToolIsTakenAlthoughAPreciousOneIsFaster` | Ordinary tools before precious ones |
| `silkTouchAndNearlyBrokenToolsAreTakenOnlyWhenNotEvenTheHandWillDo` | The hand before silk touch, and that before a good tool that is about to break |
| `aWeaponIsTakenOnlyWhenNotEvenTheHandWillDo` | The hand before a weapon, an ordinary one before a precious one, and both before silk touch |
| `aBetterToolIsTakenWhenTheOthersWouldTakeTooLong` | A tool that would be over the time limit comes after all others |
| `ofEqualSlotsTheOneInHandIsKept` | Of equal slots, the one in hand |
| `ofEqualSlotsNotInHandTheFirstIsTaken` | Otherwise the first; one that cannot break the block does not count |
| `noSlotWillDo` | -1 when no slot will do |
| `aToolIsSparedForItsMaterialAndForSilkTouch` | Silk touch counts more than a precious material; other enchantments do not count |
| `whatLosesMoreThanOneUseForABlockIsAWeapon` | Two uses for a block make it a weapon, precious or not; silk touch counts more |
| `aToolIsSparedMostOfAllWhenItIsToBeRepaired` | Few uses left of a good tool count more than silk touch and its material |
| `theBlockDropsSomethingOnlyWithTheRightTool` | Whether the block drops anything depends on whether a tool that is good enough is carried |
| `aGoodToolThatIsAboutToBreakIsToldOnlyWhenNothingElseWillDo` | That only a tool is left that is worth a repair is told when there is no other that is good enough |

### BreakProgressTest

What to do in each tick while breaking a block, from what the last tick brought.

| Test | What it checks |
|---|---|
| `aBlockTakesAsManyTicksAsItsPartsRoundedUp` | How many ticks a block takes, from how much of it breaks in one |
| `blocksThatTakeLongerThanTheLimitAreTooSlow` | A block over the time limit is not started on |
| `aBlockIsBrokenOnceTheServerConfirmsIt` | Hit it until it is gone, then wait for the server; broken only once the server has answered |
| `laterChangesDoNotDelayTheConfirmation` | Only the change that broke the block has to be answered, not later ones |
| `hitsThatKeepMissingEndIt` | Hits that miss the block for too long end it |
| `oneHitStartsTheWaitForMissesAgain` | One hit starts that wait from the beginning |
| `hittingForTooLongEndsIt` | It ends when the block is not broken within the time limit |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer |
| `aBlockTheServerBreaksLaterIsBroken` | A block that comes back and then goes away is broken |
| `aBlockTheServerPutsBackForGoodIsNotBroken` | A block that comes back and stays is not |
| `aServerMayPutTheBlockBackBeforeTheNextTick` | A block that is back before the next tick is waited for in the same way, not hit again |
| `anEarlyEndTellsOfALastHitWithoutAnAnswer` | When something ends the action early, the reply tells of a last hit that the server has not answered yet |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### DropsTest

What an action made drop, from the items around it before and after.

| Test | What it checks |
|---|---|
| `aNewItemIsADrop` | A new item gets a line with the place where it is now |
| `whatLayThereBeforeIsNoDrop` | Items that were there before count neither in the amount nor in the places |
| `countsADropThatWentIntoAnItemLyingThereBefore` | Of an older item that has grown, only what came on top counts |
| `whatIsPickedUpIsNotListed` | What the player has picked up is not among what still lies there |
| `namesEveryPlaceOfAKindOnce` | Several items of a kind share a line, with each block named once |
| `aLineOfItsOwnTellsKindNumberAndPlaces` | The line that `mine` and others use has the kind, the number and the places |
| `thoseWithDifferentReasonsAreInDifferentLines` | Items of a kind that stayed for different reasons have a line for each reason |
| `whatHasBurntIsToldApartFromWhatWasPickedUp` | What was in lava or fire when it was last seen gets a line of its own with the reason, once the inventory could have told that the player has it |
| `whatThePlayerCatchesOverLavaHasNotBurnt` | What is gone over lava but has come into the inventory was picked up; only the rest has burnt |
| `whatIsAboutToBurnButStillThereHasNotBurnt` | It has a place as long as it is there |

### AftermathTest

How long to wait for what comes off or down after a block is gone.

| Test | What it checks |
|---|---|
| `itIsOverWhenNothingHasComeForAWhile` | It waits a few ticks for something that comes late |
| `waitsWhileThereIsMoreToCome` | It is not over while something else still comes off, and then waits for a late item again |
| `waitsUntilThePlayerHasLanded` | It is not over while the player still falls |
| `doesNotWaitLongerForWhatNeverEnds` | But not longer than the time limit |

## Making roads (`core/road`)

### NaturalBlocksTest

Which blocks a road may dig without being asked.

| Test | What it checks |
|---|---|
| `whatPlayersBuildWithIsNotNatural` | Stone is on the list; cobblestone, planks, obsidian and raw iron blocks are not |

### FloorBlocksTest

Which blocks a road places.

| Test | What it checks |
|---|---|
| `onTheGroundTheNaturalOnesComeFirst` | On the ground the natural blocks come before the two that are not, and none is missing |
| `whatTheFireballOfAGhastDestroysHangsOnlyWithoutAnyOther` | Dirt and netherrack are the last two for a floor that hangs |
| `aBlockIsLikeWhatItDrops` | Cobblestone counts as like stone, dirt as like grass, and diorite as like itself |

### FlooringTest

Which of them a road places, and `mine` in the hole that it has dug.

| Test | What it checks |
|---|---|
| `onTheGroundTheSameAsBelowComesFirst` | Over deepslate it is cobbled deepslate, whatever is beside it |
| `thenTheSameAsBeside` | Without that, it is dirt beside grass |
| `thenAnyNaturalOne` | Without either, tuff comes before cobblestone |
| `thenWhatIsLeft` | Cobblestone is placed when there is nothing else, and planks are not |
| `withoutAFittingBlockThereIsNone` | Planks and gravel are not placed |
| `overADeepDropTheFirstOfAllIsPlaced` | Over a drop that hurts, cobblestone comes before the dirt that is like what is beside it |
| `overAPitItIsAsOnTheGround` | Over a pit 2 blocks deep it is still dirt |
| `overLavaTheFirstOfAllIsPlaced` | Cobblestone over lava |
| `overWaterTheFirstOfAllIsPlaced` | Cobblestone over water |

### HelperBlocksTest

Which block the player places only to stand on it, and takes away again.

| Test | What it checks |
|---|---|
| `allKindsCountTogether` | How many the player can place, of whatever kind |
| `whatIsGoneTheSoonestIsTaken` | Of cobblestone, a log and dirt it is the dirt, and without dirt the log |
| `ofTwoThatTakeEquallyLongTheFirstIsTaken` | Of cobblestone and andesite it is cobblestone, which comes first |
| `whatCannotBeSparedIsNotTaken` | Dirt that is needed elsewhere stays, also when there is nothing else |
| `withoutAFittingBlockThereIsNone` | Planks are not placed |

### DarknessTest

Where a road gets a torch.

| Test | What it checks |
|---|---|
| `aPlaceWithoutAnyLightNeedsATorch` | Without light from the sky or from a block, there is one |
| `theFaintestLightOfABlockIsEnough` | With the last bit of light of another torch, there is none |
| `whereDaylightGetsToThereIsNone` | Nor where the faintest daylight gets to |
| `inTheNetherThereIsNone` | Nor in the Nether, where the limit for the light of blocks is higher than that of a torch |

### CaveInTest

What happens around blocks that are dug one after another.

| Test | What it checks |
|---|---|
| `allTheGravelAboveComesDown` | All the gravel right above it comes down, up to the first block that stays |
| `gravelThatFloatsBesideItComesDownWithItsNeighbors` | Gravel beside it comes down when there is air or a fluid under it, and takes floating gravel next to it along; gravel on stone stays |
| `itIsTheSameFarFromTheOrigin` | Floating gravel beside a block at 12,0,-12 comes down, too |
| `doesNotLookFarToTheSide` | Floating gravel within reach of the player counts, 20 blocks away it does not |
| `nothingComesDownTwice` | What has come down already, or was gone from the beginning, does not come down again |
| `aFluidInOrOnAnySideOfTheBlockFlows` | Water or lava in the block or on one of its six sides flows out |
| `aFluidOnOrBesideWhatComesDownFlowsButNotFromBelow` | So does a fluid on top of or beside gravel that comes down, but not one below that gravel |
| `aBlockIsQuietWithoutAnythingLooseInOrAroundIt` | Gravel, and a block beside gravel, need a look of their own; digging any other block is the same whatever else is gone |

### DiggingTest

Whether one step is possible, which blocks have to go for it, and what that costs.

| Test | What it checks |
|---|---|
| `whereNothingIsInTheWayItOnlyWalks` | On open ground there is nothing to dig, and no time for it |
| `theWalkTakesAsLongAsForGoto` | A step up, level or down counts as much time to walk as it does for `goto` |
| `digsTheRoomForTheBodyFromTheTopDown` | On the same height, the block at the head goes first, then the one at the feet; what is open already is left out |
| `onTheWayUpItDigsAboveTheHeadFirst` | A block up, the room for the jump above the player's own head comes first |
| `onTheWayDownItDigsRoomForTheBodyAtTheHeightOfTheStart` | A block down, the body still needs room at the height it comes from, so three blocks go |
| `aPartialFloorIsKept` | Soul sand is stood on and not dug, and the room above it is a block higher |
| `goesUpAndDownAsFarAsAJump` | From a full block, one block up, level, and one block down |
| `whatIsWithinAJumpDependsOnTheHeightOfTheFeet` | From soul sand the heights are 1.125 up, 0.125 up and 0.875 down |
| `goesDownOntoAPartialFloorAsFarAsAJump` | Down 1.125 blocks onto soul sand |
| `theLowSideOfStairsIsHalfABlockLower` | From a slab up onto stairs a block higher that go down toward it, but not from behind them |
| `aPartialFloorCanBeTooHighForAJump` | Soul sand whose top is 1.875 higher cannot be got onto |
| `doesNotStepOffALedgeThatItCannotClimbAgain` | No step down 2 blocks, because there is no way back up |
| `doesNotStepUpFromFarmlandThatTheWayBackWouldTrample` | No step up from farmland, because `goto` would not come back down onto it; a level one is fine |
| `withoutAFloorAndWithoutBlocksThereIsNoStep` | No step to a place over air for a player without blocks, and that is the reason given |
| `placesAFloorOnceTheRoomIsDug` | With a block to place there is one: the room is dug first, then the floor placed |
| `aPlaceThatGetsAFloorNeedsAllOfItsSides` | A place over air needs 4 blocks, its floor and three sides; with 3 there is no step |
| `ontoAFloorItGoesWithTooFewBlocksForTheSides` | Where there is a floor already, 1 block is enough, although three sides need one |
| `aPlaceThatGetsItsFloorOnTheWayHasSteps` | A step can begin in a place whose floor is only placed by the step before |
| `gravelOverOpenSpaceIsNoFloorWhereItDigs` | Gravel on stone is a floor, gravel over air is not when a block beside it is dug, and the reason is that it is loose; walking over it is fine |
| `stoneOverOpenSpaceIsAFloor` | Stone over air stays a floor when a block beside it is dug |
| `aPlaceWithoutAFloorHasNoSteps` | From a place that has lost its floor there is no step at all |
| `leavesOutTheColumnsThatAreNotAllowed` | No step leads into a column that the search does not want |
| `doesNotDigWhereTheWorldIsNotLoaded` | Where the world is not loaded there is no step, and that is the reason given |
| `doesNotDigWhatAPlayerMayHaveBuilt` | Planks stay, with their own reason |
| `doesNotDigWhatThePlayerCannotBreak` | So does a block that the player cannot break in time; for one that is not natural either, such as bedrock, this is the reason given |
| `doesNotLetAFluidOut` | So does a block beside lava |
| `doesNotLetAnythingFallOnThePlayer` | So does a block above the head that has gravel on it |
| `whatFallsOnThePlayerDependsOnWhereTheyDigFrom` | A block below gravel may go from the side, but not from right below |
| `whatComesDownBesideTheWayDoesNotMatter` | An anvil that comes down beside the way costs nothing |
| `doesNotTakeTheFloorFromUnderThePlayer` | So does a block whose loss would bring down the gravel the player stands on |
| `whatComesDownInTheWayMustBeAllowedToGoToo` | A stone below an anvil stays, because the anvil would lie in the way |
| `whatIsLooseAboveAPlaceIsGoneWhenThePlayerGetsThere` | For a step that begins in a place still to be dug, the gravel above that place does not count |
| `whatFloatsInAPlaceIsGoneToo` | Neither does gravel that floats in that place itself |
| `aBlockThatTakesLongerCostsMore` | 7 ticks more to break cost 7 more |
| `eachBlockThatComesDownCostsMoreThanOneThatIsThereAlready` | Each gravel above adds the same, and more than a block that is there already |
| `aFloorThatSomebodyCanStandOnCostsMore` | Digging away a block with two open blocks above it costs more than one inside the rock |
| `aFloorInTheRoomAboveAnotherOneCostsMore` | So does placing a floor with less than three blocks of room above another one |

### PavingTest

Which blocks have to be placed for a floor, and beside it.

| Test | What it checks |
|---|---|
| `placesAFloorBesideTheOneThePlayerStandsOn` | On the same height it is one block, beside the one the player stands on |
| `onTheWayUpItFirstPlacesABlockToPlaceTheFloorAgainst` | A block up over air it is two, the lower one first; with one there already, only the upper one |
| `placesNoFloorOnTheWayDown` | A block down there is none, not even on top of a full block |
| `fromAPartialBlockItPlacesAFloorOnlyOnTopOfAFullOne` | From soul sand there is none over air, but there is one on stone |
| `placesAFloorIntoAStillFluidButNotIntoAFlowingOne` | Still lava is replaced; flowing lava is not, and is the reason given |
| `placesNoFloorWhereSomethingElseIs` | A torch stays, and is not called a fluid |
| `placesNothingBesideAFloorThatWouldFallThen` | From floating gravel nothing is placed, no floor and no sides |
| `eachSideWithADeepDropGetsABlock` | On a single block in the air all four sides get one; a side with ground one block down does not |
| `aSideWithSomethingThatHurtsGetsABlock` | On flat ground only the side with lava gets one |
| `besideAWallItNeedsNone` | A side where the player cannot fall off gets none |
| `aBridgeOverStillWaterGetsSidesButABeachDoesNot` | On a block in a lake all sides with water get one; on a block with ground right below it, as on a beach, none does |
| `aBridgeHigherAboveTheWaterGetsSidesAsWell` | The same with the water two blocks lower |
| `aSideWhereNoBlockCanBePlacedGetsNone` | A side with flowing lava gets none |
| `onAPartialBlockItCannotPlaceTheSides` | On soul sand in the air no side gets one |
| `withoutBlocksThereAreNoSides` | Neither does any for a player without blocks |

### StepTest

What a step counts for in the search.

| Test | What it checks |
|---|---|
| `besideDangerOnlyTheWalkCountsForMore` | Beside danger the time to walk is multiplied, the time to dig is not |

### CorridorTest

Which columns a road may use.

| Test | What it checks |
|---|---|
| `followsTheStraightLineOneBlockToASideAtATime` | The columns of the line to a target in one corner, and the same mirrored to the other corner |
| `isAsWideAsItsRadiusOnEachSide` | 4 blocks to each side and past both ends belong to it, 5 do not |
| `endsAfterItsLength` | Only the beginning of a long line counts |
| `leadsFromOneEndOfTheWorldToTheOther` | Coordinates near the edge of the world do not overflow |

### SlopeTest

How a long road keeps to a sensible height.

| Test | What it checks |
|---|---|
| `nearTheSlopeAStepCostsNoMore` | 4 blocks above or below the straight slope cost nothing |
| `eachBlockFartherOffCostsMore` | Every block beyond costs the same, above and below |
| `theSlopeEndsWhereThePlayerSetOutAndAtTheTarget` | At the target its height counts, and behind the start that of the start |
| `aSteepWayMayWindAtAnyHeight` | With less than 2 blocks to a side for each block up or down, no height costs more |
| `thereIsNoneForAPlayerWhoSetOutAtTheTarget` | Away from a target where the player set out, no height costs more |

### TripTest

What is remembered of the way to a target.

| Test | What it checks |
|---|---|
| `whatIsLeftIsTheLongerOfTheWayToTheSideAndTheWayUpOrDown` | The steps left are those to the side, or the height when that is more, up or down |
| `aPlaceAboveOrBelowTheTargetCountsForMoreThanOneAtItsHeight` | What is left counts as twice the time to walk it, and each block up or down adds what a step up or down takes longer |
| `remembersHowCloseItHasCome` | The closest it has been stays the same on a detour |

### RoadSearchTest

Which road is chosen, and why there is none.

| Test | What it checks |
|---|---|
| `walksStraightWhereItCan` | On flat ground it walks straight on, without digging |
| `digsStraightThroughRock` | Inside rock it digs straight on |
| `walksAroundWhatTakesLongerToDigThrough` | A wall 1 block thick is dug through, one of 5 blocks is walked around |
| `goesAroundWhatItMustNotDig` | Inside rock it digs around planks |
| `turnsOnlyOnceOnTheWayToACorner` | To a target 5 blocks to the south and 5 to the east there is one turn |
| `goesOnInTheDirectionItCameFrom` | Of two equal roads, the one that goes on in the direction of the last step is chosen |
| `keepsAwayFromWhatHurts` | It walks around the places beside lava |
| `staysNearTheSlopeFromWhereThePlayerSetOut` | A player who set out from high above goes on over a plateau; one who sets out here stays on the ground |
| `doesNotCutThroughItselfOnTheWayUp` | Straight up through rock, places above each other are at least 4 blocks apart |
| `doesNotPlaceItsFloorIntoTheRoomOfAPlaceBefore` | In a shaft of 2 by 2 blocks there is no way up, because after one turn the blocks would be in the way of the start; with 2 by 3 there is |
| `walksAroundASmallGap` | A gap of 3 by 3 blocks is walked around, although there are blocks to cross it |
| `bridgesAGapWithAllTheBlocksItNeedsOrNotAtAll` | A gap that needs 12 blocks is crossed with 12; with 11 there is no way, and that is the reason given |
| `countsNoSideWhereThePlaceBeforeHasItsRoom` | Two steps up through the air need 12 blocks, none of them where the player has just been |
| `walksBesideADropWithTooFewBlocksForTheSides` | On a ridge that is there already, 2 blocks do not end the way |
| `doesNotLeadOutIntoTheAirHighAboveTheTarget` | Beside a mountain it bridges to a target on the same height; to one far below it goes through the mountain |
| `crossesAShaftHighAboveTheTarget` | A shaft 2 blocks wide on the way is bridged, although the target is far below |
| `getsRightAboveAndBelowTheStart` | 3 blocks right above and right below the start there is a way |
| `doesNotDigItsOwnFloorAwayToGetRightBelowTheStart` | 2 blocks below there is none from a full block, but there is one from soul sand, whose floor is a block higher |
| `turnsBeforeItIsRightBelowTheTarget` | To a target 4 blocks ahead and 5 up it does not go straight on, which would take the floor from the target |
| `doesNotGoOnFromWhereTheTargetNeedsTheFloorForItsRoom` | To a target 1 block ahead and 2 down, with planks on one side, it finds the way from another side, and not over the place above it, whose floor has to be dug away for the target |
| `findsOnlyTheNextPartOfALongRoad` | A search for a far target ends 24 steps nearer to it |
| `onADetourItGoesOnPastTheClosestPlaceSoFar` | When the player has been nearer before, the 24 steps count from there |
| `staysInTheCorridor` | A way around a wall 6 blocks to the side is found only in a wider corridor |
| `theStartMustBeAPlaceToStand` | In the air there is an error of its own |
| `withoutAWayItTellsHowFarItGotAndWhatIsInTheWay` | Before a wall of planks, it names the place before the wall, that the blocks are not natural, and that there are none to climb over it |
| `givesUpAfterTheSearchLimit` | A search that reaches its limit says so instead of claiming there is no way |
| `canBeDoneInPortions` | After one place there is no result yet, and in the end the road is the same as in one go |
| `whatItDugCanBeWalkedThereAndBack` | Through rock with a cave, lava and planks, the path finder of `goto` finds the way in both directions once the road is dug |

### WideningSearchTest

When to look farther to the side.

| Test | What it checks |
|---|---|
| `looksFartherToTheSideOnlyWithoutAWay` | On open ground the narrow corridor is enough; a way around a wide wall is found in the third |
| `withoutAnyWayItAnswersForTheWidestCorridor` | Without a way, the nearest place is the one that only the widest corridor gets to |
| `doesNotMoveOnToTheNextBeforeOneIsDone` | A search in portions finds the same road as one in one go |

### RoadPlanTest

What to do next for a road that was found.

| Test | What it checks |
|---|---|
| `walksTheStepsBeforeTheFirstOneToDig` | It walks as far as nothing has to be dug, also from the middle of the road |
| `digsOneBlockWhereTheStepBegins` | Where the step begins, it digs one block after another, from the top |
| `digsWhatHasComeDownAgain` | Gravel that lies on the road later is dug, too |
| `walksToTheEndWhenNothingIsLeftToDig` | With nothing left to dig, it walks the whole road |
| `usesOnlyTheBeginningOfARoad` | Of a road of 12 steps it uses 8 |
| `onADetourItUsesTheRoadUntilItIsNearerThanEver` | A player who has been nearer before goes on past the 8 steps until that is beaten, in two walks |
| `looksAgainWhenAStepIsNotPossibleAnyMore` | When a floor is gone, a new search is due |
| `looksAgainWhenThePlayerIsAwayFromOrAtTheEndOfTheRoad` | So it is when the player is away from the road, or has walked all of it |
| `whoLeanedOutToPlaceABlockWalksBackOntoTheRoad` | A player right beside the road walks back onto it, but not where that needs digging or placing |
| `placesTheFloorAfterTheDigging` | A block in the way is dug first, then the floor below it placed |
| `walksAsFarAsThereIsAFloor` | It walks to the last place before a missing floor |
| `placesTheFloorAheadAfterTheOtherSides` | At the start of a bridge the three other sides come first, then the floor of the next place |
| `placesWhatItSeesFromTheMiddleBeforeItLeansOut` | At the end of a bridge, the two sides that can be placed against others come before the one that the player leans out for |
| `aBlockBelowIsSeenFromTheMiddleToo` | So does one with a block below it, as in a shallow pool |
| `digsThePlantsThatHideWhereToPlace` | Before it places a block, it digs the plants where the player stands and where they lean out to |
| `placesTheBlockWhenAPlantCannotBeDug` | A plant that could not be dug does not keep it from trying to place the block |
| `placesTheBlockIntoGrass` | Grass in the place itself is not dug, because the block replaces it |
| `keepsThePartialBlockItStandsOn` | Soul sand under the player is not taken for a plant and dug first |
| `aWalkStopsWhereTheSidesNeedBlocks` | It stops at the first place with a drop beside it, and places a block there |
| `placesTheSidesAtTheEndOfTheRoad` | The last place gets its sides, too |
| `withoutBlocksItWalksOnBesideADrop` | Without blocks it walks past all those places |
| `whatIsLeftToDigIsWhatIsStillThere` | To show it: the planned blocks that are still there, and the steps before them; beside the road all of the blocks, but no steps |
| `whatIsLeftToPlaceIsWhatIsNotThereYetAndEachPlaceOnce` | To show it: the planned places without a block, also at the sides of the place where the player is, and the steps up to them |
| `sidesThatWillNotBePlacedAreNotLeft` | To show it: no block at a side where none can be placed, and at no side without blocks; the steps go on past them |
| `knowsThePlaceBefore` | It names the place before another one, but none before the start |

### CallTimeTest

How long one call works.

| Test | What it checks |
|---|---|
| `nothingIsBegunOnceTheTimeForWorkIsUp` | From the last tick of the working time on nothing new begins |
| `whatWouldTakeLongerThanAllIsNotBegunAndNothingAfterIt` | Something that would take longer than what is left of the call is not begun, and nothing after it |
| `theLastTickIsTold` | Only the last tick of all is told as the last; how many have passed is counted |

### RoadProgressTest

When a call ends before the target, and whether the way there was open.

| Test | What it checks |
|---|---|
| `beginsNothingNewOnceItsTimeIsUp` | Nothing new begins from the last tick of the working time on |
| `whatIsGoingOnThenHasUntilTheLastTick` | Only the last tick of all is told as the last |
| `isOverBeforeTheWayBackIsTooLongForAWalk` | Farther than 56 blocks from the start in a straight line it is over; the height does not count |
| `aWayWasOpenWhenThePlayerHasWalkedAllOfItWithoutBuilding` | Only at the target, with nothing dug or placed, and not when the player set out there |
| `isStuckWhenSeveralThingsWentWrong` | 3 failures are too many, 2 are not |
| `onlyGettingNearerThanEverMakesUpForWhatWentWrong` | Coming back to where the player was before does not reset the failures, one step farther does |

### AttemptsTest

From which places a block was tried in vain.

| Test | What it checks |
|---|---|
| `aBlockIsTriedOnceFromEachPlace` | After a failure, the block is tried from other places only, and other blocks from the same place |
| `afterSomePlacesItIsLeft` | After three places it is left, with the last reason |
| `aBlockCanBeLeftAtOnce` | A block can be left at once with a reason |

### AroundTest

Looking for a place that fits, near a block.

| Test | What it checks |
|---|---|
| `theWalkEndsAtTheFirstPlaceThatFits` | The way leads to the nearest place that fits |
| `withoutAPlaceThatFitsTheNearestIsTold` | When none fits, the search tells the place nearest to the block |
| `theWayThatIsLeftIsNeverTakenForLongerThanItIs` | The estimate of what is left counts only the way to where the block is in reach, and nothing when it is |

### PickUpTest

What the AI is told of picking up what an action made drop.

| Test | What it checks |
|---|---|
| `theFirstReasonThatHoldsIsTold` | No room comes before no way, and that before the time |
| `whatThePlayerHasGotIsToldApartFromWhatStillLiesThere` | The reply has a section for each, and says where the player is |
| `itSaysWhenNothingWasGot` | Without anything, it says `got none=true` |
| `whatMakesNothingDropTellsOnlyWhereThePlayerIs` | After what made nothing drop, there is no such section |

## Mining (`core/mining`)

### LodeTest

Which blocks are ore or logs, what is one kind, and what it drops.

| Test | What it checks |
|---|---|
| `anOreIsTheSameInDeepslate` | Iron ore in stone and in deepslate is one kind, and gold ore another |
| `theLogsOfATreeAreOfOneKind` | Oak logs are of a tree and drop themselves, and birch logs are another kind |
| `everyNaturalOreAndLogIsOne` | Every ore and log that a road may dig, nether gold ore, ancient debris and crimson stems can be mined |
| `otherBlocksAreNone` | Stone, blocks of raw iron, planks, stripped logs, mushroom stems and the like cannot |
| `itGivesWhatIsInItOrWithSilkTouchItself` | Diamond ore gives diamonds or itself, not cobblestone |

### VeinTest

Which blocks belong to one vein or tree.

| Test | What it checks |
|---|---|
| `blocksThatTouchAtASideAnEdgeOrACornerAreConnected` | Blocks that touch at a side, an edge or a corner belong together, and one with a gap does not |
| `theNamedBlockComesFirstAndThenTheNearestSteps` | They are listed from the named block outward |
| `thereIsAMostThatIsTaken` | At most 256 are taken |
| `whatBelongedToItCountsAlthoughItIsNoLongerConnected` | Blocks that are left of the last vein belong together although what was between them is gone |

### MineRulesTest

What is refused before the first block or left where it is, and what the errors say.

| Test | What it checks |
|---|---|
| `onlyOresAndLogsAreMined` | A stone at a position is refused, and the hint names the call with only `block`, and `break_block` |
| `logsWithoutLeavesAreLeftAlone` | Logs without leaves are refused as a possible building |
| `oreIsNotWastedAndTheToolItNeedsIsNamed` | When nothing carried makes the ore drop, it is refused, and the error names the pickaxe if one is known |
| `aGoodToolThatIsAboutToBreakIsKept` | When the only tool that does is worth a repair, it is refused |
| `thereMustBeRoomForWhatDrops` | Without room in the inventory it is refused |
| `nobodyMinesInWater` | In water it is refused |
| `whatWouldFallIntoLavaStays` | Ore above lava has to stay, and other ore does not |
| `aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelp` | For a log that is too high, the reason says whether the player carried anything to stand on |

### MineProgressTest

When to begin no further block.

| Test | What it checks |
|---|---|
| `itGoesOnWhileThereIsATimeAToolAndRoom` | With time, a tool and room it goes on |
| `theLastTickIsTold` | The tick at which everything has to be over is told |
| `noBlockIsBegunLate` | After 42 seconds no block is begun |
| `aBlockThatWouldTakeTooLongEndsTheCall` | A block that would take longer than what is left of the 55 seconds is not begun, and nothing after it |
| `itStopsWithoutAToolThatMakesItDrop` | It stops when no tool is left that is good enough |
| `itStopsBeforeAGoodToolBreaks` | It stops when the only one left is about to break and worth a repair |
| `itStopsWithoutRoom` | It stops when the inventory is full |
| `itStopsWhenOneThingAfterAnotherGoesWrong` | It stops after three failures in a row, and a success in between starts the count again |

### MineReportTest

What the reply says.

| Test | What it checks |
|---|---|
| `allOfItIsMined` | When all is mined, neither `left` nor `stopped` is there |
| `whatIsLeftIsListedByReason` | Blocks that are left are in one line for each reason |
| `theTorchesAreCounted` | `torches` is there when any were put up |
| `onlyTheFirstOfManyPlacesAreListed` | At most 6 places are listed; `got none=true`, `stopped` and `drops` are there when they apply |
| `withoutASingleBlockItIsAnErrorWithWhatKeptIt` | When nothing is mined, the error names what kept the first block with a reason there, or else why the call ended |
| `whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn` | When the time was over before the first block, the error says how far the nearest one is that may still be tried, and to call again for the same block |
| `whatWouldEndInTheSameWayAgainIsNotTriedAgain` | After a reason that stays the same, such as lava, the next step is another block at once |
| `anErrorTellsHowManyAreMined` | The error of a pause says how many blocks are mined |

### GatherRulesTest

Which kinds of ground and rock are gathered when the AI names no place.

| Test | What it checks |
|---|---|
| `groundAndRockAreGathered` | Stone, deepslate, dirt, sand, gravel, clay and the like are gathered |
| `oreAndTreesTakeThePlaceOfABlock` | For ore and logs the hint is to find one and to name its place |
| `otherBlocksAndThoseThatDropNothingAreNotGathered` | Other blocks, and those that drop nothing without silk touch, are refused, and the hint names `break_block` |
| `whatDropsTheSameIsTakenTogether` | Dirt, grass blocks, podzol and mycelium are taken together, stone alone |
| `forWhatRockDropsTheRockIsNamed` | For cobblestone the hint names stone, and for cobbled deepslate deepslate |

### GatherReportTest

What the reply says after gathering ground or rock.

| Test | What it checks |
|---|---|
| `aWholeStackNeedsNoReason` | After 64 blocks `stopped` is not there |
| `whatLiesThereIsListedAndSoIsThatNothingCameIn` | `drops`, `got none=true` and `stopped` are there when they apply |
| `whenThereAreTooFewItTellsWhereToGoForMore` | `nearest` and `dist` tell of the nearest place beside more, if one was found |
| `withoutASingleBlockItIsAnErrorWithTheNextStep` | When nothing is mined, the error names the nearest place and the call that leads there, or that there is none, or else why the call ended |
| `anErrorTellsHowManyAreMined` | The error of a pause says how many blocks are mined |

## Placing (`core/placing`)

### PlaceRulesTest

Where a block may be placed, and the reason when it may not.

| Test | What it checks |
|---|---|
| `aBlockThatFitsMayBePlaced` | A block that vanilla would place may be placed |
| `aPlaceThatIsTakenIsRefused` | Not where another block is; the reason names it |
| `aPlaceOutsideTheWorldIsRefused` | Not outside the world |
| `aBlockGoesWhereThePlayerStandsOnceTheyJump` | A place with the player in it is allowed when a jump gets them out |
| `aPlaceThatThePlayerIsOnlyPartlyInIsRefused` | It is refused when the middle of the body is not over the place |
| `theHintLeadsOutOfAPlaceThatThePlayerIsPartlyInAndElseToAnother` | The hint for that is to step out of it with goto; for any other reason it is another place |
| `aJumpThatIsTooLowIsRefused` | So is a jump that does not get them out |
| `aJumpIntoSomethingIsRefused` | So is a jump into something above; the reason names it |
| `aJumpOntoABlockThatIsNoFloorIsRefused` | So is one with a block to come down on that the player must not stand on |
| `aBlockThatDoesNotHoldIsRefused` | Not where it does not hold |
| `whatIsInTheWayOfTheOtherHalfIsNamedWithWhatToDo` | Nor where something is in the place of the other half of a bed or door; the reason names it, and the hint says how to turn the bed, or what room a door takes |
| `theHintIsAboutTheReasonThatIsTold` | When another reason comes first, the hint is the one for that |
| `aBlockThatWouldHurtThePlayerIsRefused` | Not where the player is in it and it hurts them; the reason names it |
| `aMobInThePlaceMayGoAway` | A mob in the place is no reason to refuse |
| `aBlockGoesWhereThePlayerSeesItsPlaceFromTheEdge` | A place that is seen from the edge only is allowed |
| `leaningOutIntoSomethingIsRefused` | It is refused when the body would get into something there; the reason names it |
| `aBlockThatThePlayerWouldLeanIntoIsRefused` | So is a block that the body would be in the way of |
| `aFloorThatWouldGiveWayIsRefused` | Not when the floor would come down because of the block; the reason names it, also when something would fall on the player as well |
| `whatWouldFallOnThePlayerIsRefused` | Not when something would fall on the player; the reason names it |
| `aJumpAndLeaningOutAreNoReasonToLetSomethingFall` | They hold for a block below the player and for one over the edge as well |
| `theFirstRuleThatAppliesIsTheReason` | When several rules apply, the reason is the first, in the order above |

### CarriedBlocksTest

What the AI is told when the player does not carry the block.

| Test | What it checks |
|---|---|
| `namesWhatThereIsInstead` | The blocks there are instead, with how many of each |
| `saysWhenThereIsNoBlockAtAll` | Or that there are none |
| `pointsToUseForWhatNoItemPlaces` | For water, lava and fire, or the items for them, the next step is `use`; for other blocks it is the usual one |
| `whoCanTakeEveryBlockIsToldThatThereIsNoneOfThatName` | In creative mode a wrong id is an invalid argument, and for water the next step is `use` |
| `aFullInventoryIsToldWithTheNextStep` | Without room for a new block, the next step is to drop something |
| `asManyAsOneLikesIsNoNumber` | `unlimited` from the limit on, and a number below it |

### WantedBlockTest

How the AI says which way a block has to stand, and what it is told when that does not work.

| Test | What it checks |
|---|---|
| `readsABlockAsInCommands` | An id alone or with properties, with or without `minecraft:`, spaces and capitals |
| `doesNotReadWhatIsWrittenInAnotherWay` | Anything else is no block |
| `matchesOnlyByWhatItNames` | Only the properties that were named have to be right |
| `tellsOnlyWhatItNames` | The reply gives only those, with their real values |
| `saysThatABlockHasNoSuchProperty` | A property that the block does not have is named, with those it has |
| `aPropertyThatTheBlockHasIsKnown` | A property that the block has is not named |
| `listsWhatThereIsToChooseFrom` | The ways the block can stand are listed, each once |
| `saysWhenThereIsNothingToChooseFrom` | When it has the property only in other places, such as a torch on a wall, the reason says so |

## Building (`core/building`)

### BlueprintTest

Which block goes where, out of what the AI has written.

| Test | What it checks |
|---|---|
| `theBlocksComeLayerByLayerFromTheBottomUp` | From the bottom up, there from north to south and from west to east, in whatever order they are written |
| `whereTwoEntriesNameTheSamePlaceTheLaterOneCounts` | Glass after the wall replaces a stone, and glass before it does not |
| `openTakesPlacesOutOfTheEntriesBeforeIt` | Nothing is placed there, unless a later entry names it again |
| `itsBoxHasAllThatIsPlaced` | The smallest box around all blocks; what is taken out again does not count |
| `aBoxCanHaveTheSecondHalvesInItAsWell` | The upper half of a door and the head of a bed are in one of the two boxes only |
| `itsLinesCanBeReadAgain` | What was written, a line for each entry, gives the same design again |
| `twoAreEqualWhenTheSameBlocksGoToTheSamePlaces` | Written in another way it is the same; with another place or block it is not |
| `aDoorMakesRoomForItsUpperHalf` | A door in a wall takes the place above it as well |
| `aBedMakesRoomForItsHead` | A bed takes the place on the side to which it faces; without `facing=` nothing around it changes |
| `bothPlacesInOneRangeAreOneDoorOrBed` | A range over both places is one door or bed, whichever way it lies, and its neighbors stay |
| `theSecondHalfIsLeftOutWhenTheFirstOneIsNamed` | Both halves as `inspect_area` tells them are one door or bed, also a bed that faces north, of which it does not say so |
| `theSecondHalfAloneIsRefused` | An upper half or a head without the other half in the right place is refused, and the hint says which half to name |
| `aSecondHalfThatIsTakenOutAgainDoesNoHarm` | A later entry in its place makes up for it |
| `whatHasTheSamePropertiesWithoutTwoPlacesIsNoDoor` | A trapdoor takes one place |
| `theSecondPlaceOfADoorOrABedIsTaken` | A block takes the place of its second half as well, and any other block only its own |
| `whatIsNamedLaterForTheSecondPlaceIsRefused` | The reason names both blocks and the place, also when two beds end in the same one |
| `aDoorOrABedOfWhichOnlyOneHalfIsLeftOpenIsRefused` | A later `open` for the second place only; the hint says how to have it placed and how to leave it out |
| `aDoorMayComeIntoADoorwayThatWasLeftOpenBefore` | `open` before the door is fine, and after it for both places the door is left out |
| `aDesignThatPlacesNothingIsRefused` | Only places to leave alone, or all blocks taken out again |
| `whatCannotBeReadIsRefused` | The refusal of the reader is passed on |
| `aRefusalSaysWhichLineItIsAbout` | The line that cannot be read; 0 when it is about two entries, or when nothing is wrong |
| `aDesignCanBeMoved` | Every position moves, those that stay open and the upper half of a door as well, and the lines can be read again |
| `aDesignIsNotMovedFartherThanItCouldBeReadAgain` | One block too far is refused, also when only a place that stays open is there |

### AlikeTest

Which block does for one that is wanted.

| Test | What it checks |
|---|---|
| `anItemDoesForItself` | Stone is placed for stone and for nothing else |
| `dirtAndGrassDoForEachOther` | Dirt and grass blocks count as the same, carried and in place |
| `theBlockIsThereWithTheIdOfTheBlockOrOfItsItem` | A torch at a wall is there for `torch`, and one on the floor is none for `wall_torch` |
| `whatIsAskedForOfHowItStandsHasToBeSo` | Stairs that face another way are not there |
| `theOtherHalfOfADoorIsNotTheDoor` | Neither the upper half of a door nor the head of a bed is taken for the block itself |
| `aPlantThatHasGrownOnIsTheOneThatWasPlaced` | The lower parts of vines and kelp are what was placed there |

### NeedTest

How many blocks a design takes.

| Test | What it checks |
|---|---|
| `eachKindIsCountedWithWhatIsLeftAndCarried` | In the order in which they are placed |
| `whatTheSameItemPlacesIsOneKind` | Torches on the floor and at walls are counted together |
| `dirtAndGrassAreOneKind` | Both are counted as dirt, needed and carried |
| `twoSlabsInOnePlaceAreTwo` | A double slab takes two, and one when the first is there |
| `onlyWhatIsNotCarriedIsMissing` | What is left less what is carried, and never less than nothing |
| `whatTheDesignStillTakesIsNotToSpare` | Only what is carried besides it is, and all of a kind that it does not take |
| `ofDirtAndGrassTogetherTheRestIsToSpare` | Both are carried for either, so what is over of the two together is to spare |

### FillCommandsTest

The commands that bring the blocks of a design to their places.

| Test | What it checks |
|---|---|
| `eachBoxOfTheDesignIsOneCommand` | `/fill` for a box and `/setblock` for a single place, in the order of the lines |
| `whatALaterLineTakesOutIsInNoCommand` | A place that a later line leaves open or gives another block splits the box |
| `aPlaceThatIsNamedTwiceComesOnce` | Boxes of the same block that overlap |
| `placesThatNeedNothingAreLeftOut` | The box becomes two around such a place, and each command says which places it fills |
| `blocksOfOneBoxThatStandInDifferentWaysAreNotOneCommand` | A torch on a wall among torches on the floor |
| `secondHalvesComeRightAfterTheFirstOnes` | A row of beds: first all feet, then all heads |
| `noMoreBoxesThanAskedFor` | It ends after so many, also in the middle of a line |
| `aBlockIsTakenAwayWithAir` | The command for a helper block |

### HoldTest

Which blocks of a building have something to be placed against.

| Test | What it checks |
|---|---|
| `aBlockOnAnyOfTheSixSidesHoldsAPlace` | On each side, above and below, but not over an edge or farther away |
| `aRowBeginsWhereItIsHeld` | Which of a row has to come first, whatever their order |
| `eachBelongsToTheNearestBeginning` | A row that is held at both ends |
| `whatIsPartedFromThemFloats` | What a gap parts from them has no beginning, together with what hangs on it |
| `nobodyWaitsForALampThatNeedsThemFirst` | A lamp does not come before the ceiling whose blocks all wait for it, and does when a row of others leads to what holds it |
| `theRowDoesNotLeadOverTheBlockItself` | The block cannot hold what is to hold it |
| `aRowOfHelperBlocksLeadsAroundACorner` | To the side of a place on top of a post, when the row may be that long, its places are free, and it has something to begin with |
| `aRowIsAsShortAsPossibleAndLeavesThePlaceFree` | One block where one is enough, and never one in the place itself |

### InVainTest

For which blocks a player has gone to a place in vain.

| Test | What it checks |
|---|---|
| `holdsForThatBlockFromThatPlaceOnly` | Neither for another block, nor one block higher up |
| `isForgottenWhenABlockInReachChanges` | A block farther away than the player reaches from there changes nothing |
| `canBeForgottenAsAWhole` | All places at once |

### PartTest

Which blocks of a building come first.

| Test | What it checks |
|---|---|
| `theShellComesFirstThenWhatIsInsideThenTheDoors` | The order of the parts |
| `eachBlockBelongsToOnePart` | Walls, what is brought in, doors and gates; a gate that is both is a door |
| `whatHangsFromALaterPartAloneComesWithIt` | A slab on a chest comes with the chest, but not when a wall holds it as well |
| `whatNothingHoldsStaysWhereItIs` | One that touches nothing |
| `aRowOfAWallWaitsForTheOneBelowIt` | For the block right below and the 4 beside that one, and for none farther away or in the same row |
| `aWallIsPlacedFromTheTopWhereNobodyGetsAtItsFoot` | The wall of a cellar, whose lowest blocks are out of reach from the rim |
| `aBlockOverNothingWaitsForAllAroundItOneLayerBelow` | A ceiling waits for the 9 places under it, and for none farther away |
| `aCeilingWaitsForTheFloorUnderIt` | Also when nobody gets at the floor yet; not when it is there, something else is under the ceiling, or it is no part of the building |

### AirTest

Whether the eyes of the player can be in the same room as a place.

| Test | What it checks |
|---|---|
| `itLeadsToWhereThePlayerHasTheirEyes` | From the middle of a room to its corner, and to the place itself |
| `itLeadsOutOfNoClosedRoom` | Only through a gap in the wall |
| `aSideThatIsShutFromWithinShutsAsWell` | A side of the place itself, such as that of a slab |
| `whatIsKnownIsNotAskedAgain` | For all places of a room, each is looked at once |
| `aPlaceBesideOneFromWhichItLeadsIsNotSearchedToTheEnd` | The answer for one place shortens the search for the next |
| `aHallThatIsTooLargeCountsAsOneWithAWayOut` | Beyond the limit nothing is ruled out |

### NearbyTest

Which of many places are around a block.

| Test | What it checks |
|---|---|
| `noneInRangeIsLeftOut` | For blocks all around, every place within reach is among them |
| `whatIsFarAwayIsLeftOut` | None is farther away than the reach and a square, and from far outside there is none |
| `theyStayInTheirOrder` | They come in the order in which all of them were given |

### DirectionsTest

What `build` says about blocks of which the design does not say which way they stand.

| Test | What it checks |
|---|---|
| `withoutSuchBlocksNothingIsRefused` | There is no error then |
| `eachBlockIsNamedWithWhatItsDirectionMeans` | All of them at once, each with its property, what that means, its values and the usual one |
| `blocksForWhichTheSameIsToBeSaidAreToldTogether` | One sentence for two kinds of stairs, and one for a chest and a furnace |
| `whatFacingMeansGoesByTheKindOfBlock` | A trapdoor, a door, a bed, a gate, a repeater, a comparator and a crafter, and the front or tip of all others |

### BuildRulesTest

What `build` refuses before the first block, and why it leaves some out.

| Test | What it checks |
|---|---|
| `forgetStandsAlone` | `forget=true` with any other argument is refused |
| `whatIsNoBlockIsRefused` | All ids that are no block are named at once |
| `aBlockThatNoItemPlacesIsRefused` | Water is refused with what to use instead, and a portal without |
| `whatIsMadeOfAPlacedBlockIsRefusedWithThatOne` | `water_cauldron`, with the cauldron that it is made of |
| `anItemThatIsUsedInsteadIsRefusedWithThat` | `water_bucket`, with the same next step as `water` |
| `whatCanBePlacedIsNotRefused` | Ids of blocks that a differently named item places are fine |
| `whatABlockCannotBeIsRefused` | A property that it does not have, or a value, with those that there are |
| `moreThanTheLimitCannotBeLeft` | 4,000 blocks may be left to place, and one more is refused |
| `eachReasonHasANextStep` | For what is in the way, what would fall, what is out of reach and what touches nothing, each with its text; other reasons have the usual one |
| `whatCannotStandThereHasANextStep` | A block that nothing holds, and one that could only stand in another way |
| `whatOnlyTimeOrAnotherItemMakesOfABlockIsToBeNamedAsItIsPlaced` | Three candles in one place, for which no block beside them helps |
| `aBlockThatWakesAGolemHasTwoNextSteps` | One for the statue and one for the golem |
| `aBlockThatNoCommandBringsSaysSo` | With the usual next step |
| `aBlockThatIsGoneAgainSaysSo` | With what to do when water has washed it away, otherwise the usual next step |
| `whatIsBehindAnotherBlockHasANextStep` | What is behind a door that stays closed, and what would close the way to blocks that are missing |
| `whatIsOutOfSightHasANextStep` | To go there, in steps that `goto` can take |
| `withTooFewHelperBlocksTheNextStepIsToGetSome` | The reason names how many there were, and the hint how many to get |
| `whatWouldStandRightAgainstAHelperBlockNeedsEnoughOfThem` | A log that stands upright for want of helper blocks is told so, a candle is not |
| `aPlaceIsAsHighAsItIsAboveTheHighestOneNearIt` | How high a place is above the ground goes by where the player gets to right there |

### AimTest

Which looks turn a block in the same way, so that the game is asked only once for them.

| Test | What it checks |
|---|---|
| `theHorizonHasSixteenPartsFromTheSouthTowardTheWest` | South is 0, west 4, north 8 and east 12, and a little beside it is still the same part |
| `howFarSomethingIsDoesNotMatter` | A look at something near and at something far in the same direction |
| `theOtherSideAndTheLongerWayMatter` | A look up or down is another one, and so is one that goes farther up or down than to the side |

### ClicksTest

To which places a block can come from where the player looks.

| Test | What it checks |
|---|---|
| `theLowestComeFirstAndOfThoseTheFarthest` | The order in which they are placed |
| `whatIsOutOfReachIsNotAmongThem` | Only what the hand reaches |
| `whatIsTooFarIsToldWithoutLookingAtIt` | What is out of reach from every height is told by the distance alone, to each side, above and below |
| `nothingIsInReachWhereNobodyCanStand` | A place without a floor gives no height to look from, and counts for nothing |
| `aSideThatFacesAwayCannotBeClicked` | From below nobody clicks on the top of a block, and from behind not on its front |
| `thePlaceOfThePlayerAndWhatIsBelowThemWaitUntilTheyAreGone` | Nothing is placed where the player is, but above their head it is |
| `whoLeansOutOverAnEdgeGetsAtWhatIsBelowTheirFeet` | Below the feet nothing holds up who leans out, so a block can come there; beside the body none can |
| `whatIsToBeDugNeedsNoSideToClickOn` | A plant only has to be in reach |
| `aPlaceTouchesNothingUntilThereIsABlockBesideIt` | A place needs a block beside it |
| `theCountHasThoseThatFollowOthers` | A block on one that comes first counts too, unless its side is out of sight or there is a gap |
| `theCountIsNothingWhenThereIsNoneToBeginWith` | Without a first one there are none |
| `theCountLeavesOutThePlaceOfThePlayer` | Where the player stands does not count |
| `aBlockThatIsTurnedComesFromTheRightSideOnly` | Only from where a click turns it as wanted |
| `whoStillHasToWalkThereCanStandALittleAside` | From right between two ways that a block can face, it counts only for a player who stands there already |
| `eachHalfOfASideCanMatter` | The upper and the lower half of a side are looked at on their own, as for a slab |
| `whoStandsBesideThePlaceLooksPastTheMiddleOfASide` | From right beside a place, a look at the edge of a side, or at its nearest corner, turns the block where a look at its middle does not |
| `aSideOnWhichItCannotStandLikeThatIsNone` | It counts as a place with nothing to click on |
| `theOtherHalfComesToTheOneThatIsThere` | The second one of two slabs comes with a click on the first one |
| `whatIsToBeDugHasNoSides` | A plant is dug, not clicked on, so there is none to choose from |

### StandChoiceTest

Where to go next.

| Test | What it checks |
|---|---|
| `theLastBlockNearbyIsNotLeftBehindForManyFarAway` | The last block nearby comes before the way to where many can be placed |
| `ofTwoPlacesSideBySideTheOneForMoreBlocksIsTaken` | A step more is worth it for more blocks |
| `ofTwoThatAreEquallyGoodTheNearerOneIsTaken` | The nearer of two that are equally good |
| `helperBlocksTakeTheirTime` | Standing on helper blocks has to be worth the time to place them and to take them away |
| `aPlaceThatOnlySeemedGoodIsLeftOut` | A place from which nothing can be placed after all is not taken |
| `theSearchTellsHowGoodTheBestOneIs` | How many ticks the best place takes, with the way there in full, and infinitely many as long as there is none |
| `thereIsNoneWhereNothingCanBePlaced` | No place at all |
| `theSearchEndsWhereNothingCanBeBetter` | Places too far away to be better are not looked at |
| `withoutTimeItLooksAtOnePlaceEachTime` | The search can be made in parts, and finds the same |

### StretchTest

Which part of a building is finished before the next one.

| Test | What it checks |
|---|---|
| `whatHangsTogetherIsOneStretchAlsoOverACorner` | Blocks that touch at a side, an edge or a corner belong together |
| `whatStandsApartIsNot` | What has a gap in between does not |
| `aLongWallIsPartedOnEachSide` | A long wall belongs to it only up to 16 blocks to each side |
| `aDeepWallIsPartedToo` | The same along the other axis |
| `aHighPierIsOneStretchFromTheGroundToItsTop` | A pier belongs to it as a whole, however high it is |
| `itBeginsWithTheFirstBlockWhateverThatIs` | The first block belongs to it, also when nothing else does |

### VicinityTest

Which places are near enough to some blocks to look at them more closely.

| Test | What it checks |
|---|---|
| `wherePlayersReachABlockIsNeverLeftOut` | Wherever a block is, all places from which the hand gets there belong to it |
| `whatIsFarFromAllOfThemIsLeftOut` | Places far from all of the blocks do not |

### WaysDownTest

How a player who was stopped in the middle of a building gets down from it.

| Test | What it checks |
|---|---|
| `whoStandsOnAPillarGetsDownOverIt` | The helper blocks under the player are a pillar again |
| `whoIsOnTheRoofGetsDownOverThePillarBesideIt` | So are those beside the roof on which they stand |
| `fromTheGroundNoneIsAWayDown` | From below, a pillar is taken away as any other helper block |
| `whoCouldJumpDownGetsDownOverItAllTheSame` | So does a player whom no fall hurts, because the blocks high up are out of reach from below |
| `whoGetsDownAndUpWithoutItNeedsNone` | Beside a staircase, a pillar is taken away as any other helper block |
| `aPillarThatNobodyGetsToIsNoWayDown` | A pillar at another building does not count |
| `whatHoldsASlabIsNoWayDown` | With something on it, a pillar is taken away as any other helper block, because the player would stay up on that |
| `thoseOnTopOfEachOtherAreToldFromTheLowestOn` | A pillar on the roof to which another one leads: both, in the order in which they were put up |

### WaysOutTest

Which ways a building leaves open.

| Test | What it checks |
|---|---|
| `aBlockInTheOnlyGapPartsTheTwoSides` | At the feet and at the head |
| `aBlockThatOneCanWalkAroundPartsNothing` | On open ground, or when there is another gap |
| `theWayAroundCanBeAsLongAsALargeBuildingIsWide` | A gap at the far end of a wall is a way around, however far away it is |
| `aBlockPartsNothingThatWasNotOneBefore` | Where the player got to one side only, or to none |
| `ofABlockInTwoPlacesBothAreInTheWay` | A door or a bed closes a way with either half |
| `aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow` | The last step up to a rock parts it from the ground when it is dug; with another step, in a hollow, or without a rock it does not |
| `theWorldHasTheBlockInItsPlaceAlone` | The rest of the world stays as it is |
| `whoeverGetsNoFartherThanTheBuildingIsClosedIn` | In a room without a door, but not where one place is outside of the building, on any side |
| `whoeverIsInTheSmallerPartIsClosedIn` | On the smaller side of a closed wall, but not when both are equally large |
| `whoeverDoesNotStandIsNot` | Whoever swims or is in the air gets to no place, and is not closed in |
| `whoeverGetsFartherThanTheSearchIsNot` | Whoever gets to more places than are looked at has a way out |
| `whoTakesABridgeAwayCutsOffWhatIsBehindIt` | Which places at a block the player gets to no more once it is gone, from the bridge and from the land |

### WorkProgressTest

When one call begins with no further block.

| Test | What it checks |
|---|---|
| `itGoesOnWhileNothingStopsIt` | At first nothing stops it |
| `theLastTickIsTold` | The tick at which everything has to be over is told |
| `noBlockIsBegunLate` | After 2 minutes no block is begun |
| `whatWouldTakeTooLongEndsTheCall` | What does not fit into the time that is left is not begun, and nothing after it |
| `severalFailuresInARowEndIt` | It stops after three failures in the same place |
| `aBlockThatWorksMakesUpForThem` | A success in between starts the count again |
| `failuresFarApartAreNoRow` | Failures more than 5 blocks apart, to the side or in height, do not add up |
| `whatStopsOnlyThisWorkIsToldFirst` | That no blocks are left is told before failures, and these before the time |
| `aPostponedPlaceComesAgainLater` | A place with a mob in it is tried again after 5 seconds, and others meanwhile |
| `aPlaceIsPostponedOnlySoOftenAndThatIsNoFailure` | The third time it is given up, and it never ends the call |

### BlockLinesTest

The lines about blocks that are left.

| Test | What it checks |
|---|---|
| `thereIsALineForEachKindAndReason` | Blocks of one kind with the same reason are in one line |
| `aLongLineIsCutAndSaysSo` | At most 6 boxes are told, from the bottom up, and `cut=true` when there are more |

### BuildReportTest

What the reply of `build` says.

| Test | What it checks |
|---|---|
| `aFinishedBuildingTakesOneLine` | Neither `left` nor `stopped` is there, even when the time was just up; `closed_in=true` when no way leads out |
| `whoeverIsClosedInIsToldTheWayOutAfterTheNextStep` | The way out is the next step of a finished building, and otherwise comes after that of what is left |
| `whatWasThereAlreadyIsTold` | When there was nothing to do, `already_there=` says how many blocks stand |
| `whatIsLeftIsToldWithWhyTheCallEnded` | `left=`, `stopped=`, the next step and a section with the places and why |
| `twoSlabsInOnePlaceAreCountedAsTwo` | `left=` counts what is to be placed, and not the places |
| `theNextStepIsThatOfTheFirstBlockWithAReason` | Unless blocks or time ran out, which concerns all of them; the usual one where a reason has none of its own |
| `whatWaitsForAnotherBlockIsNoReasonOfItsOwn` | The reason of another block decides the next step; without one it is to get what is missing |
| `whatIsMissingAndHelperBlocksAreTold` | Each has a section of its own, and what they carry enough of is not missing |
| `helperBlocksThatThereWasNoTimeForTakeAnotherCall` | With no block missing, `stopped=time_up` and the next step say so; not when nobody gets at them |
| `whoeverIsStillUpThereWhenTheTimeIsUpIsToldHowToGoOnAndHowToComeDown` | Both next steps are in the hint, also when not a single block was placed |
| `doorsThatAreStillOpenAreNamed` | `left_open=` in the reply, and the same in both errors, say where doors are that could not be closed again |
| `withoutBlocksItIsAnErrorWithWhatIsMissing` | When they carry none of the blocks, the error says how many of each kind to get |
| `withoutASingleBlockItIsAnErrorWithWhatKeptTheFirst` | Otherwise the error names the first reason, its next step, and helper blocks that are still there |
| `withoutAReasonOfItsOwnTheErrorSaysWhyTheCallEnded` | When no block has a reason, it is why the call ended, or that none was reached |
| `anErrorTellsHowManyAreBuiltAndWhatIsStillThere` | The error of a pause says how many blocks are built and left, and names the helper blocks |
| `countingTellsWhatIsNeededAndMissing` | For each kind how many the design has, how many are left and how many are carried |
| `countingTellsWhoCanTakeEveryBlockThatNoneIsMissing` | In creative mode `carried=unlimited`, and nothing is missing |
| `countingWhatIsRememberedAlsoTellsTheDesign` | The design is there in the form in which it can be given again |
| `countingTellsHowManyPlacesAreNotLoaded` | `not_loaded=` when a part is too far away to see |

### LevelAreaTest

Where `level_ground` works.

| Test | What it checks |
|---|---|
| `bothCornersBelongToItAndTheFloorDoesNotCountAsHeight` | The two corners in any order; three layers above a floor at 63 are 64 to 66 |
| `whatIsAboveTheFloorGetsFree` | From corner to corner, but not the floor nor what is outside |
| `anAreaThatIsTooLongIsRefused` | 32 by 32 is allowed, and one more on either side is refused |
| `aHeightOfNothingOrTooMuchIsRefused` | From 1 to 32 blocks |
| `moreThanTheLimitCannotBeLeft` | 4,000 blocks may be left to dig and to place, and one more is refused |

### DigOrderTest

In which order many blocks are dug, and from where.

| Test | What it checks |
|---|---|
| `nothingIsDugUnderThePlayerNorDeeperThanAStep` | Not the block that holds them up, and nothing below the height of that one |
| `theHighestLayersComeFirst` | The highest layer that is left and the 5 below it are dug together |
| `theHighestBlockComesFirstAndThenTheNearest` | The order of what is in reach |

### ColumnsTest

How high the blocks reach that lie on top of each other and are still to be dug.

| Test | What it checks |
|---|---|
| `aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow` | A column that ends up to 5 above the feet can be begun, a higher one cannot |
| `whatIsAboveAGapIsNoPartOfTheColumn` | What is below the gap can be begun, although the blocks above it are too high |
| `aBlockCarriesTheOneRightOnTopOfIt` | Not the highest one, nor one that is not to be dug |
| `itKnowsWhichBlocksAreLeft` | Which ones are among them, and whether there are any |

### LevelRulesTest

What `level_ground` digs and fills, and why it leaves some blocks where they are.

| Test | What it checks |
|---|---|
| `whatIsNaturalAboveTheFloorIsDug` | Stone, grass, flowers and logs; where there is air, nothing is done |
| `whatIsNotNaturalStays` | Planks and chests, above the floor and in it |
| `aLogWithoutLeavesStays` | It counts as built |
| `whatCarriesABuildingStaysDownToTheFloor` | The ground below a chest and all below that, but not what is below air, water or a tree |
| `whatIsBuiltRightAboveTheAreaIsCarriedByItsHighestLayer` | Planks and logs without leaves right above the area, but not stone, a tree or water |
| `waterAndLavaAboveTheFloorStay` | Each with its name in the reason |
| `whatHoldsWaterOrLavaBackStays` | What they are beside, above the floor and in it |
| `whatWouldBeWastedStays` | Ore without a good enough pickaxe, with the one that it takes, or with one that is about to break; in the floor it does no harm |
| `ofTheGroundOnlyWhatTakesAPickaxeIsNotWasted` | Stone stays without a pickaxe, snow does not stay without a shovel |
| `torchesOnTheFloorAreInNobodysWay` | They stay without a word right above the floor, but not higher up |
| `whatTheGameDoesNotKnowStays` | What is not loaded is neither dug nor filled |
| `holesInTheFloorAreFilledAlsoThoseWithWater` | Air, short grass and water are filled, lava is not |
| `holesComeFirstWithEnoughBlocksForThem` | With a block for each hole, or with 8 for more of them |
| `aFloorThatIsThereStaysAsItIs` | Stone and planks; a flower in the floor is dug first |
| `whatIsOutOfReachTellsWhetherHelperBlocksAreMissing` | How high the player could stand, and that they carry too few blocks for more |
| `aHoleBelowWaterTellsThatTheWaterIsInTheWay` | A hole in the floor of a pond that is too wide to reach across |
| `whatIsInFrontOfABlockIsNamed` | A painting that stays, and a mob that has not gone away |
| `theNextStepFitsTheReason` | Each reason has its own next step; other reasons have the usual one |

### DugItemsTest

What comes of digging a natural block.

| Test | What it checks |
|---|---|
| `whatAlwaysDropsTheSameIsKnown` | Cobblestone from stone, dirt from grass, raw iron from its ore, and sand and logs themselves |
| `whatDropsNowThisAndNowThatIsNot` | Gravel, clay, leaves, grass and flowers |
| `whatSomebodyHasPlacedDropsTheItemThatPlacesIt` | A torch from a `wall_torch`; nothing certain for a bookshelf or a pot with a plant in it |
| `glassDropsNothing` | Glass and panes of every color and a cake, but not `tinted_glass` |
| `whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes` | An item that has lain there for as long as a call takes comes first, a younger one does not |
| `someBlocksDropMoreThanOne` | A double slab two, candles and sea pickles as many as there are |

### LevelReportTest

What the reply of `level_ground` says.

| Test | What it checks |
|---|---|
| `aLevelAreaTakesOneLineAndWhatCameOfIt` | How many are dug and placed, of what, the blocks on top, torches, and what has come of it; no `left` nor `stopped` |
| `anAreaThatIsLevelAlreadyIsNoError` | `already_level=true` |
| `whatIsLeftIsToldWithTheReasonAndTheNextStep` | The next step of the first reason, a section with the places, and helper blocks that are still there |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | When the time is over, the inventory is full or there are no blocks to fill holes with; otherwise that of the reason, or the usual one |
| `whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst` | The first reason with its block, or why the call ended, or that nothing was reached |
| `anErrorNamesAllThatStayForTheSameReason` | How many blocks they are and where, out of all that are left |
| `anErrorTellsWhatWasDoneBeforeIt` | The error of a pause says how much is dug, placed and left, and names the helper blocks |

### TearListTest

What `tear_down` is to take away.

| Test | What it checks |
|---|---|
| `linesForTheSamePlaceAddUp` | Two boxes around a house, one for each kind: either kind may go from there, no other one and nothing outside |
| `aBlockIsNamedByItsItemAsWellAndHoweverItStands` | `torch` also names a `wall_torch`, whichever way it faces, but not the other way around |
| `openTakesPlacesOutOfTheLinesBefore` | A line that comes after `open` names its places again |
| `whatIsLeftOpenIsToldApartFromWhatIsOnlyNotNamed` | A half of a door behind `open`, and one that no line names |
| `aLaterLineForOneHalfTakesTheOtherOneAsWell` | A door that is named after `open` goes, whichever half is named; a block with only one place changes nothing next to it |
| `aListThatCannotBeReadOrNamesNothingIsRefused` | An empty text, and one in which `open` takes every place |
| `theTwoHalvesOfADoorOrABedBelongTogether` | Which half comes off with the other one, and where each finds the other |

### TearRulesTest

Which of the named blocks stay, why, and what to do about it.

| Test | What it checks |
|---|---|
| `whatSomebodyHasPlacedGoes` | Planks, with and without `natural=true` |
| `whatTheWorldMakesStaysUnlessTheAiSaysSo` | Dirt goes only with `natural=true` |
| `whatCanHaveSomethingInItStaysAlways` | A chest, also with `natural=true` |
| `waterAndLavaStayAndWhatHoldsThemBack` | Water itself, stairs with water in them, and planks beside lava |
| `whatWouldBeWastedStays` | Cobblestone without a pickaxe |
| `theLightOfAPortalGoesOnlyWithItsFrame` | It stays with its own reason, also with `natural=true` |
| `whatTheGameDoesNotKnowStays` | A place that is not loaded |
| `theBlockUnderTheFeetGoesOnlyWithAFloorRightBelow` | Not over a drop of two blocks, nor over something that hurts |
| `anIdThatIsNoBlockIsRefused` | All of them are named |
| `moreThanTheLimitCannotBeTakenDownAtOnce` | 4,000 blocks may be left, and one more is refused |
| `whatKeepsABlockThereIsToldFirstAndWhatStaysOnPurposeLast` | The block at the top before those below it, then what can have something in it, and natural blocks at the end |
| `theNextStepFitsTheReason` | Each reason has its own next step; other reasons have the usual one |

### TearReportTest

What the reply of `tear_down` says.

| Test | What it checks |
|---|---|
| `whenAllIsGoneItTakesOneLineAndWhatCameOfIt` | How many are broken, what the player has got and what lies there; no `left` nor `stopped` |
| `whereNothingOfItStandsIsNoError` | `none_there=true` |
| `whatStaysOnPurposeIsToldAfterTheRest` | The order under `left`, the next step for the first one, and helper blocks that are still there |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | When the time is over or the inventory is full; otherwise that of the reason, or the usual one |
| `whenNothingWasBrokenItIsAnErrorWithWhatKeptTheFirst` | The first reason with its block, or why the call ended |
| `anErrorTellsWhatWasDoneBeforeIt` | The error of a pause says how many are broken and left, and names the helper blocks |

### UnfinishedTest

A building to go on with later.

| Test | What it checks |
|---|---|
| `onlyWhatIsStillToBePlacedIsLeft` | Kinds that are all placed are left out, and with none left it is finished |
| `withAHelperBlockThatAnotherCallCanTakeAwayItIsNotFinished` | Only when the time was up; one that the player did not get at is given up, unless blocks are missing, too |
| `theLineTellsWhereItIsAndWhatHasToBeGot` | The box, the dimension, and what is left less what is carried now; without `missing=` when they carry enough |
| `grassIsCarriedForDirt` | Grass blocks count where dirt is left to place |
| `itIsCoveredByADesignThatNamesAllOfItsPlaces` | With whatever blocks or left open, and more on top; not when one place is missing, nor in another dimension |
| `itTakesThePlaceOfTheOneBeforeInTheSamePlace` | It replaces the one before when their boxes overlap, and otherwise the reason says which one stays and how to change that |
| `inAnotherDimensionItIsRefused` | Nobody can go on with it from another dimension, and the reason says where it is |
| `whenForgottenItsDesignIsTold` | The reply has where it was and the design, to give it again |
| `whenAnotherTakesItsPlaceItsBoxAndWhatWasLeftAreTold` | In one line, whatever the player carries; without `left=` when only helper blocks were left |
| `itsHelperBlocksGoWithADesignInTheSamePlace` | Also with a changed one; not with one beside it, nor in another dimension |

### RememberedTest

What there is to go on with.

| Test | What it checks |
|---|---|
| `aBuildingCanBeGoneOnWith` | One that is there has a line for `get_status` |
| `withoutOneThereIsNoLine` | None has no line, and going on is refused |
| `oneThatCannotBeReadHasALineThatSaysSo` | `unreadable=true`, and going on is refused with the reason |
| `itsHelperBlocksAreKnownInItsDimension` | None in another dimension or without a building; when they are taken down, the reply says that the building is still remembered |
| `aBuildingIsStillRememberedWhenBlocksOfItWereTakenDown` | One more line in the reply of `tear_down`, with the next step; none for blocks beside it, in another dimension, or after an error |

### LastSeenTest

What was in the places of a design when the game last knew them.

| Test | What it checks |
|---|---|
| `whatIsTooFarAwayIsAsItWasSeenLast` | The last one of two blocks in the same place |
| `whatWasNeverSeenIsUnknown` | Also when another place was seen |
| `otherPlacesThanThoseOfTheDesignAreForgotten` | Those of the design stay |

### KeptTest

What the end of a reply says about it.

| Test | What it checks |
|---|---|
| `whatIsRememberedNeedsNoWord` | The reply stays as it is |
| `whatIsNotRememberedIsToldWithTheReason` | A line in a reply, or a part of the reason of an error |
| `whereADamagedFileIsKeptIsTold` | The name of the copy |
| `whatIsNoLongerRememberedIsTold` | A line of its own in a reply, or a part of the reason of an error |

## Designs in files (`core/designs`, `notes`)

### DesignFileTest

What is in a file: its parts, and what it says of itself.

| Test | What it checks |
|---|---|
| `aFileWithoutHeadingsIsOnePart` | All of its lines |
| `headingsDivideAFileIntoParts` | Three parts with their numbers and lines, with other spaces and line ends as well |
| `theLinesInFrontSayWhatItIs` | The lines with `#` before the first heading are about the file |
| `theLinesOfAPartSayWhatThatIs` | Those below a heading and the words behind its number are about the part, and are no blocks |
| `withoutHeadingsAllSuchLinesAreAboutTheFile` | Wherever they stand |
| `whatOnlyLooksLikeAHeadingIsNone` | No number, a word, `1st` and the like only say something about the design |
| `headingsAreNumberedOneAfterTheOther` | One that is missing, there twice, or does not begin with 1: the reason has the line |
| `blocksInFrontOfTheFirstHeadingAreRefused` | With the line |
| `whatCannotBeReadIsToldWithItsLineInTheFile` | Counted from the beginning of the file, with the lines about the design; the other parts can be read |
| `whatIsAboutSeveralLinesIsToldWithThoseOfThePart` | A part without blocks, and a door whose upper half is in the way of glass |
| `withoutAHintTheUserIsOnlyTold` | The next step ends there |

### DesignsTest

Which names there are, and what the AI cannot mean.

| Test | What it checks |
|---|---|
| `aFileCanBeBuiltWhereverItIs` | By itself or in a folder |
| `anUnknownNameIsAnsweredWithThoseThatThereAre` | Without the ending or the folder, with capitals, and paths that lead elsewhere |
| `ofVeryManyNamesOnlyTheFirstOnesAreTold` | 150, and how many more there are |
| `withoutAnyDesignTheUserIsToPutOneThere` | The hint says what the name must end in |
| `aFolderIsNotBuiltAtOnce` | The hint leads to one of its files |
| `allFoldersAndFilesCanBeLookedAt` | All of them, one of them, or a part; an unknown one is refused |
| `onlyAFileHasParts` | A part of all designs or of a folder is refused |
| `ofSeveralPartsOneMustBeNamed` | It may be left out for a single one |
| `aPartThatThereIsNotIsRefused` | The hint has the numbers that there are |

### DesignReportTest

The replies of `read_design`.

| Test | What it checks |
|---|---|
| `allDesignsAreListedFoldersFirst` | A folder with how many files it has, a file with its size |
| `withoutDesignsTheReplySaysWhereTheyGo` | The folder, and what the names must end in |
| `theFilesOfAFolderAreToldTogether` | The blocks of all of them and the box around them, and that they take the same place |
| `aFileThatCannotBeReadDoesNotHideTheOthers` | Its line has the reason; it does not count for the size |
| `ofAFolderWithNothingToReadThereIsNoSize` | Only how many files there are |
| `ofVeryManyFilesOnlyTheFirstOnesAreListed` | 150, with `cut=true` |
| `thePartsOfAFileAreListedWithWhatTheyAreMadeOf` | Each with its blocks, its box, its kinds and what is written about it |
| `ofManyKindsThoseWithTheMostBlocksAreNamed` | Five, however they stand, and how many more there are |
| `aFileWithAPartThatCannotBeReadIsRefused` | With the line and what the user can do |
| `aPartIsToldBlockByBlock` | In the form that `build` takes |
| `aPartThatCannotBeReadIsRefused` | The same for a single part |
| `ofAVeryLongPartOnlyTheFirstLinesAreTold` | Whole lines up to 30,000 characters, with `cut=true` |
| `whatALongTextSaysOfADesignIsCut` | After 2,000 characters, in a list after 100; no letter is cut in half |
| `whatCannotBeSeenSaysNothing` | Then there is no `about` |

### DesignReplyTest

The reply of `build`, for an AI that has only named the design.

| Test | What it checks |
|---|---|
| `theLastLineSaysWhichPartItWas` | The file, the part and how many there are |
| `aPartThatIsFinishedLeadsToTheNextOne` | Not after the last one |
| `whenTheTimeIsUpItIsToBeCalledAgain` | `build_design`, with the same arguments, also when only helper blocks are left |
| `whatIsInTheWayIsTakenAwayOrStays` | Without a word about `open`, which only the file could have |
| `whatTheFileDoesNotNameGoesToBuild` | What the AI adds goes into a call of `build` |
| `noNextStepLeadsToBuildWithTheArgumentsOfTheOther` | For each reason that keeps a block out, and each reason to stop |
| `anErrorKeepsItsCode` | Its reason and its hint name `build_design` |
| `whenAnotherBuildingIsRememberedTheStepsLeadToThisOne` | How to remember this one instead |
| `whatIsWrongWithTheBlocksIsForTheUser` | An unknown block: with the lines of the part |
| `whenThePlaceIsTooFarAwayThePlayerComesCloser` | The error of `build` stays as it is, and says nothing about the file |
| `aPlaceOutsideTheWorldIsAMatterOfTheNumbers` | The hint is about x, y and z and not about the file |

### DesignFolderTest

The files of the user, in a real folder.

| Test | What it checks |
|---|---|
| `theFolderIsMadeSoThatTheUserFindsIt` | Reading makes nothing, and what is there already stays |
| `whenTheFolderCannotBeMadeTheGameGoesOn` | A file with its name stays as it is |
| `filesAndFoldersAreListedInTheOrderOfTheirNames` | Also with the ending in capitals |
| `whatIsNoDesignIsPassedOver` | Other endings, hidden files, folders in a folder, and a folder that is named like a file |
| `nothingOutsideOfTheFolderCanBeRead` | Ways with `..`, whole paths, and other ways of writing a name that there is |
| `linksAreNotFollowed` | To a file and to a folder, also within a folder |
| `aNameCanBeWrittenInAnyLanguageAndWithSpaces` | It is found again as it was told, with quotes that have become others |
| `aFileIsReadWithItsPartsOrOneOfThem` | A part that there is not is refused |
| `aChangedFileIsReadAnew` | The next call has the new blocks |
| `aPartIsFoundToBeBuilt` | With how many parts there are; the only one need not be named |
| `whatCannotBeBuiltIsNotFound` | No part, a part or a name that there is not, and a file with a mistake |
| `aMistakeInOnePartDoesNotKeepTheOthersFromBeingBuilt` | Looking at the whole file is refused with the line |
| `aFileThatIsNoTextIsToldWithItsReason` | It does not hide the others |
| `aFileThatIsTooLargeIsNotRead` | 1 MiB is fine, and one byte more is not |
| `whenTheFolderCannotBeReadTheErrorSaysSo` | It does not tell where the folder is on this computer |

## Crafting (`core/crafting`)

### RecipeTest

Which recipe is taken for an item, and what the AI is told when there is not enough for any.

| Test | What it checks |
|---|---|
| `aCraftThatMakesSeveralIsDoneAsOftenAsItTakes` | How many crafts it takes, rounded up |
| `aRecipeWithoutACraftingTableComesFirst` | Of two recipes with enough for them, the one without a crafting table is taken |
| `aRecipeWithTooLittleForAllCraftsIsNotTaken` | What the player carries has to be enough for all crafts, not only the first |
| `thereIsNoRecipeToTakeWithoutEnough` | None is taken when there is not enough for any |
| `whatIsMissingIsCountedForAllCrafts` | Each ingredient is named with how many all crafts need, and how many the player carries |
| `whatEachCraftGivesBackIsCountedOnce` | What one craft makes for the next one, such as a smithing template to copy, is needed only once |
| `onlyWhatMakesMoreOfTheSameItemCopiesIt` | A recipe copies an item only if it uses it up and makes more of it |
| `whatIsDyedAlreadyMakesNothing` | A bundle is not to be dyed red while the player carries a red one |
| `whatTheFirstCraftHasDyedMakesNothingInTheNext` | Nor are two at once |
| `anotherRecipeAlwaysMakesSomething` | Neither holds for a recipe that copies the item or does not use it up |
| `everyRecipeIsNamedWhenNoneHasEnough` | An item with several recipes lists all of them |
| `anIngredientOfAFewItemsNamesThemAll` | Up to three items are all named |
| `anIngredientOfManyItemsIsNamedByItsTag` | More are named by their tag, with one of them |
| `anIngredientOfManyItemsWithoutATagNamesOne` | Without a tag, by one of them and how many others there are |

### CraftProgressTest

What to do in each tick while crafting, from what the last tick brought.

| Test | What it checks |
|---|---|
| `everyCraftIsLaidOutAndTakenOnce` | Lay out the recipe, take what it makes and wait for the server; then the next craft, until all are made |
| `aCraftingTableIsOpenedFirst` | With a crafting table, click on it and wait until it is open before the first craft |
| `aGridThatCannotBeUsedEndsIt` | It ends when a screen or something else is in the way for too long in all, also between two crafts |
| `aScreenOfThePlayerHoldsUpOnlyTheNextCraft` | When the player opens a screen, the craft that has begun is finished, and the next one waits, also for a chest |
| `aClosedCraftingTableEndsIt` | It ends when the crafting table closes too early |
| `aCraftingTableThatClosesBeforeTheRecipeIsLaidOutEndsIt` | The same before the recipe is laid out |
| `anotherContainerEndsTheCraftThatHasBegun` | Without a crafting table, it ends when the player opens a chest during a craft |
| `whatWasTakenBeforeTheCraftingTableClosedCounts` | What the player has taken out by then is made |
| `whatIsNotThereWhenTheCraftingTableClosesDoesNotCount` | It is not when the player does not carry it |
| `whatIsStillPutAwayIsWaitedFor` | It waits until nothing lies in the grid or on the mouse, also when the player has what was made |
| `whatHasNoRoomAnyMoreIsMadeAndEndsIt` | When there is no room for a part of it, it counts as made, and no other craft follows |
| `whatHasNoRoomAnyMoreIsToldAlsoWhenTheCraftingTableCloses` | The same when the crafting table closes in that moment |
| `whatTheServerHasNotToldMayBeMade` | What the server was asked for and has not told of is not made, but may be |
| `whatTheServerTakesBackIsNotMade` | What is still missing a while after the server has answered is not made |
| `anAnswerToSomethingElseIsWaitedOut` | When the server changes something else first, such as an item picked up, it waits on |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer, and waits longer for every craft |
| `aCraftingTableThatDoesNotOpenEndsIt` | The same when the crafting table was clicked on and stays closed |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## Smelting (`core/smelting`)

### BurnTimesTest

How long a fuel burns, from the name of its time in vanilla.

| Test | What it checks |
|---|---|
| `aTimeIsFoundByItsName` | Coal burns for 8 items |
| `aFasterFurnaceBurnsAFuelInHalfTheTimeRoundedDown` | In a blast furnace and a smoker it is half the time, rounded down |
| `aTimeOfADataPackIsNotKnown` | Another name has no time |

### FurnaceKindTest

What a furnace, a blast furnace and a smoker have to themselves.

| Test | What it checks |
|---|---|
| `aKindIsFoundByItsBlock` | Each of the three has its block id, and other blocks are no furnace |
| `anItemTakesTenSecondsInAFurnaceAndFiveInTheOthers` | How long each item takes |
| `whatAKindTakesIsNotRefused` | An item that the kind takes is no error |
| `whatOnlyAnotherKindTakesIsRefusedWithThatKind` | Food in a blast furnace is refused, and the reason names every kind that does take it |
| `whatNoKindTakesIsRefusedAsWell` | For an item that cannot be smelted at all, no kind is named |

### FurnaceTest

What a reply tells about a furnace, and how long it still burns.

| Test | What it checks |
|---|---|
| `theTimeLeftIsWithoutWhatIsSmeltedAlready` | The time left is for what is still to be done |
| `theTimeLeftIsOnlyForWhatThereIsFuelFor` | With too little fuel, the time left is for the items that have some; without any it is 0 |
| `withTooLittleFuelItSaysForHowMany` | With too little fuel it says for how many there is some |
| `whatIsSmeltedAlreadyNeedsNoFuelAnyMore` | A half smelted item needs fuel for the other half only, and the last tick of a fuel does not count |
| `fuelThatIsGoneWithoutAFireIsAboutToBurn` | Fuel that is gone while no new fire is there is about to burn, also when it leaves something, such as a bucket |
| `aFurnaceThatBurnsOrHasAllItsFuelIsNotAboutTo` | Not when the new fire is there, or when no fuel is gone |
| `anEmptyFurnaceSmeltsNothing` | Without anything to smelt it says `none`, also when it burns |
| `whatIsDoneAndStillInItIsTold` | What got done and is still in it is told, with or without more to smelt |
| `aFasterFurnaceTakesHalfTheTime` | In a smoker, the work, the items that have fuel and the time left go by half the time |

### OrderTest

What to put into a furnace, or why nothing is.

| Test | What it checks |
|---|---|
| `takesJustEnoughFuel` | One coal is for 8 items, two for 9 |
| `whatTheFurnaceHasIsCountedIn` | Fuel is added for what is in the furnace and what comes in, less the fuel it has |
| `aFurnaceThatBurnsForNothingBurnsOnUntilItIsFilled` | Of a fire with nothing to smelt, a second is not counted on |
| `aLastItemThatIsNearlyDoneLeavesTheFurnaceBurningForNothing` | The same when the last item is nearly done, but not when only fuel is added |
| `anotherFuelIsTakenOutOnlyWhenMoreIsNeeded` | Another fuel in the furnace is burned if it is enough, and else taken out and not counted |
| `whatDoesNotBurnIsAlwaysTakenOut` | An empty bucket in the place of the fuel is taken out, whatever else is asked for |
| `fuelAloneIsForWhatIsInTheFurnace` | With only a fuel, just enough is added for what is in there, and none to an empty furnace |
| `takingOutNeedsNoFuel` | With only a position, a furnace without fuel is no error |
| `withoutFuelNothingIsPutIn` | Without a fuel, the error says for how many there is some, and lists those the player carries |
| `withTooLittleFuelTheChoicesAreNamed` | With too little, it says how many are needed, and for how many items each fuel is enough in one stack |
| `whatIsSmeltedCannotBurnAsWell` | Logs that are smelted are not counted as fuel |
| `fuelThatDoesNotFitIsRefused` | More fuel than one slot holds is refused |
| `aFurnaceWithSomethingElseIsLeftAlone` | Something else in the furnace is not touched; the reason says what it is, and whether it lacks fuel |
| `whatDoesNotFitIsNotPutIn` | More items than there is room for next to the same ones are refused; the hint says how many fit, if any do |
| `anEmptyFurnaceTakesNoMoreThanAStack` | Two items that do not stack are refused also by an empty furnace |
| `whatThePlayerDoesNotCarryIsRefusedAtOnce` | Too few items are refused before the furnace is opened |
| `whatDoesNotBurnIsNoFuel` | A fuel that does not burn is refused before the furnace is opened |
| `anErrorTellsWhatWasMoved` | What came out and what went in are named, each only when there was something |
| `aFasterFurnaceTakesAsManyOfAFuelThatBurnsHalfAsLong` | In a blast furnace one coal is for 8 items, too, and the errors count the same way |
| `theKindOfFurnaceIsNamed` | The reasons say `smoker` for a smoker |

### FurnaceNewsTest

When the AI hears that a furnace is done or has stopped.

| Test | What it checks |
|---|---|
| `whenEverythingIsSmeltedThatIsToldOnce` | Done after the time that all items take, told once, also when more time passes |
| `whatWasDoneAlreadyCountsAsWell` | The number includes what was done before |
| `aFurnaceThatGoesOutTooEarlyHasStopped` | Out for more than a second, it has stopped; made and left are those of when it went out |
| `aFurnaceCanBeOutForAMoment` | Out for a moment at the start or at the end is no stop |
| `whenTheFuelIsUsedUpItHasStopped` | With fuel for some only, it has stopped after those |
| `aFurnaceThatIsGoneHasStopped` | A furnace that is gone for more than a second has stopped |
| `aFurnaceThatIsGoneWhenItWouldBeDoneHasStoppedToo` | The same when the time would be up meanwhile: it does not count as done |
| `aFurnaceThatTheServerPutsBackIsNotGone` | One that is back before that has not |
| `farAwayItStandsStill` | The time that the player is far away does not count |
| `aFurnaceThatIsOutWhenThePlayerComesBackIsDone` | It can have gone on for another player, so it counts as done |
| `aFurnaceThatIsGoneWhenThePlayerComesBackHasStopped` | One that is gone does not count as done |
| `usingTheFurnaceAgainReplacesWhatThereWasToTell` | Using it again drops the event, or the reckoning before it, and begins anew |
| `whatTheAiDidNotTakeOutStaysToBeTold` | After an error the event is still told |
| `aFurnaceThatWasBusyIsFollowedToo` | After an error, one that burns is followed |
| `eachFurnaceHasItsOwnNews` | Several furnaces each have their event |
| `aFurnaceThatDoesNotBurnIsNoNews` | Without fuel, or without anything to smelt, there is no event |
| `anotherWorldBeginsWithoutNews` | Leaving the world drops the events and the furnaces |
| `aFasterFurnaceIsDoneInHalfTheTime` | A blast furnace is done after half the time |
| `aFasterFurnaceThatGoesOutHasMadeTwiceAsMany` | Out too early, it has made as many as it can in half the time each |

## Brewing (`core/brewing`)

### BrewsTest

The table of what a brewing stand makes. A game test compares it with the recipes of the game.

| Test | What it checks |
|---|---|
| `anIngredientChangesThePotionAndNotTheBottle` | Nether wart and magma cream do the same to a potion, a splash potion and a lingering potion, which each stay what they are |
| `gunpowderAndDragonBreathChangeTheBottleAndNotThePotion` | Gunpowder makes a splash potion of the same kind, dragon breath a lingering one |
| `whatAnIngredientDoesNotChangeStaysAsItIs` | Any other bottle stays as it is, and with dirt every one does |
| `eachBottleBecomesOnlyOneThingWithAnIngredient` | No bottle is in the table twice with the same ingredient |
| `aBottleIsMeantByItsNameOrWithoutThePotion` | `potion[water]` is meant by that name and by `potion`, not by another potion or another bottle |

### StandTest

What the reply says about a brewing stand.

| Test | What it checks |
|---|---|
| `whatBrewsIsToldWithWhatItBecomes` | The bottles, the ingredient, what they become and the fuel |
| `bottlesThatTheIngredientDoesNotChangeStayAsTheyAre` | Among different bottles, only those that change become something else |
| `whenNothingBrewsItSaysSo` | An empty one says `brewing=none` |
| `whatIsStillInItIsTold` | Without brewing, the bottles and the ingredient that lie in it are listed |
| `theBlazePowderThatLiesThereCountsAsFuel` | Each blaze powder that lies there is 20 brews more |
| `whatWasJustPutInCountsAsBrewing` | Before the server says that it brews, it is told as if it did |
| `eachNameIsCounted` | Each name comes once, with how many there are |

### OrderTest

What to put into a brewing stand, or why nothing is.

| Test | What it checks |
|---|---|
| `takingOutIsAlwaysPossibleAndPutsNothingIn` | Without an ingredient nothing is refused and nothing goes in, also while it brews |
| `whatIsNoIngredientIsRefused` | Dirt is refused before the brewing stand is opened |
| `anIngredientThatDoesNotChangeTheBottlesSaysWhichItDoes` | The error lists the bottles that it does change, of the kind of bottle that was asked for if there are any |
| `whatMakesAnotherBottleSaysOfWhichKind` | For gunpowder and dragon breath it says any brewed potion or splash potion instead of listing all |
| `upToThreeBottlesGoIn` | Two of two, and three of four |
| `blazePowderIsAddedOnlyWithoutFuel` | One blaze powder goes in when there is no fuel; without any, the error says how to get it |
| `theBlazePowderThatBurnsIsTold` | The blaze powder that goes in as fuel is named, also in an error, and apart from the one to brew with |
| `theBlazePowderToBrewWithDoesNotBurn` | To brew with blaze powder without fuel takes two |
| `aBrewingStandThatBrewsIsNotDisturbed` | While it brews, nothing is put in; the reason says what it makes |
| `bottlesThatThePlayerDoesNotCarryAreNamedWithThoseTheyDo` | The error lists the potions that the player does carry, if any |
| `whatIsStillInTheBrewingStandIsNotSaidToBeCarried` | The errors about bottles tell what the player carries apart from what is still in the brewing stand |
| `whatComesOutCanGoInAgain` | Bottles from the brewing stand count together with those that the player carries |
| `withoutThePotionTheOneKindThatTheIngredientChangesIsMeant` | `potion` picks the only kind that the ingredient changes, and is refused when there is none |
| `ofSeveralKindsTheAiMustNameOne` | With two such kinds the error names them |
| `withoutTheIngredientNothingIsPutIn` | Bottles alone are refused |
| `anErrorTellsWhatWasMoved` | What came out and what went in are named, each only when there was something |

### BrewNewsTest

When the AI hears that a brewing stand is done or has stopped.

| Test | What it checks |
|---|---|
| `whenThePlayerHearsItThatIsToldOnce` | Done when the player hears it, also a moment late, and told once |
| `aBrewingStandThatIsNotHeardInTimeHasStopped` | Not heard for 5 seconds after its time, something was taken out |
| `whereItIsNotHeardItIsReckoned` | Too far away to be heard, it is done after its time |
| `whenThePlayerMayHaveMissedItItIsReckonedToo` | The same once the player has been that far away |
| `farAwayItStandsStill` | The time that the player is too far away for it to go on does not count |
| `aBrewingStandThatIsGoneHasStopped` | One that is gone for more than a second has stopped |
| `oneThatTheServerPutsBackIsNotGone` | One that is back before that has not |
| `usingItAgainReplacesWhatThereWasToTell` | Using it again drops the event, or the reckoning before it, and begins anew; an empty one is not followed |
| `whatTheAiWasNotToldStaysToBeTold` | After an error the event is still told |
| `aBrewingStandThatWasBusyIsFollowedToo` | After an error, one that brews is followed |
| `eachBrewingStandHasItsOwnNews` | Several brewing stands each have their event |
| `anotherWorldBeginsWithoutNews` | Leaving the world drops the events and the brewing stands |

## Using chests (`core/storing`)

### ChestRulesTest

What is put into a chest or taken out, why it is not, and what the replies say.

| Test | What it checks |
|---|---|
| `aChestThatOpensAndThatNobodyGuardsIsNotRefused` | With nothing on it and no piglins it may be opened |
| `aLidThatCannotOpenIsRefused` | The reason names what keeps it shut |
| `piglinsThatWouldSeeItAreNamed` | The reason lists the piglins that would get angry |
| `withoutANumberAllOfEachItemGoes` | Without a count, every stack of each item is moved |
| `withANumberJustSoManyGo` | With a count, just so many are moved, also when that is all of them |
| `theWorstIsPutInAndTheBestIsTakenOut` | Of two bows the worse one goes in, and the better one comes out |
| `whatIsNotThereIsNamed` | The reason names every item that the player does not carry or that is not in the chest |
| `whenThereAreTooFewNoneGoes` | With fewer than the count nothing is moved, and the reason says how many there are |
| `whatAChestDoesNotTakeIsNamed` | The reason names the items that may not go in, such as a shulker box into another one |
| `whatFitsIsNotRefused` | Nothing is wrong when there is room for everything |
| `withoutRoomTheReasonSaysHowMuchThereIs` | The reason says how many of each item fit into the chest or the inventory, and leaves out those that fit |
| `anErrorAfterTheMoveSaysWhatWasMoved` | An error that comes before the server has confirmed the move lists what was put in or taken out, and says nothing when nothing was |
| `aLookListsWhatIsInIt` | The reply after a look, with the other half of a large chest, and for an empty one |
| `theReplyTellsWhatWasMovedAndWhatIsCarriedNow` | The reply after putting in and taking out |
| `whatIsOnlyMissingOrTooManyOnOneSideIsNotPutBack` | The server has put back as many as are missing on one side and too many on the other; what the player picks up or a hopper takes does not count |
| `whatWasTakenBeforeThePlayerCouldIsNotTakenOut` | Only as many as the player really got count as taken out |
| `whatAHopperTakesOutOfTheChestWasPutInAllTheSame` | What was put in counts, also when a hopper has taken it out again |
| `anErrorSaysWhatIsPutBackAndWhatIsNot` | The error names what the server has put back and what it has left, or says that it is everything |

## Enchanting (`core/enchanting`)

### EnchantRulesTest

Which item goes into an enchanting table, why none does, why an offer is not taken, and what the replies say.

| Test | What it checks |
|---|---|
| `theLeastWornOneThatIsNotEnchantedYetIsChosen` | Of several swords, the least worn plain one goes in, and of equal ones the first |
| `aBookComesOutOfTheSmallestStack` | Of two stacks of books, the smaller one gives the book |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `whatIsEnchantedAlreadyIsRefusedWithItsEnchantments` | The reason lists the enchantments |
| `whatNoTableEnchantsIsRefused` | An item that cannot be enchanted is refused, and the hint tells what an anvil enchants instead |
| `theOffersAreListedWithWhatTheyNeedAndCost` | The reply lists the offers, and leaves out one that is not there |
| `aLevelForWhichThereIsNoEnchantmentIsNoOffer` | An offer that would do nothing is left out, and without any other the reply says `none=true` |
| `anOfferThatCostsTooMuchLapisLazuliIsRefused` | Exactly enough lapis lazuli is accepted and one too few refused, also when it went missing only after the table opened |
| `aBookOutOfAStackNeedsAFreeSlotOnceItIsEnchanted` | One of several books needs a free slot, and a single one does not |
| `anOfferThatIsThereIsTakenFromItsLevelOn` | Exactly the level it needs is enough, and one less is refused |
| `anOfferThatIsNotThereIsRefusedWithThoseThatAre` | The reason lists the offers there are, or says that there are none, and the hint tells where a bookshelf counts |
| `inCreativeModeItCostsNothingAndNeedsNoLevel` | Without level and lapis lazuli, an offer is taken in creative mode |
| `theReplyNamesEveryEnchantmentAndWhatIsLeft` | The reply lists the enchantments, the level and the lapis lazuli |
| `inCreativeModeTheLapisLazuliDoesNotTellWhetherItIsEnchanted` | The reason says only that the item may be enchanted, because creative mode takes no lapis lazuli |
| `anErrorAfterTheButtonSaysWhatIsKnown` | The reason says that the item may be enchanted and with how much lapis lazuli it is not, or once it is confirmed, with what |

### EnchantProgressTest

Whether the server has told what the table offers, and whether it has enchanted the item.

| Test | What it checks |
|---|---|
| `theOffersAreThereOnceEachHasItsEnchantment` | It waits for the levels, and then for the enchantment of each of them |
| `anOfferWithoutAnEnchantmentIsWaitedForOnlyASecond` | An enchantment that does not come is waited for a second |
| `anItemThatTheServerPutsBackEndsIt` | It ends when the item is not in the table any more |
| `aServerThatTellsNoOffersEndsIt` | It ends after 5 seconds without any offer |
| `theOffersComeOnlyOnceSoThatNoneIsTakenTwice` | After the offers it only waits until the item is enchanted, whatever the table shows |
| `aServerThatDoesNotEnchantEndsIt` | It ends 5 seconds after an offer was taken when the item is still not enchanted |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## Repairing (`core/repairing`)

### AnvilRulesTest

What goes into an anvil, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `anOrderNeedsSomethingToDo` | Neither something to use up nor a name is refused; one of them is enough |
| `aCountBelowOneIsRefused` | 0 is refused, and 1 is not |
| `onlyABookIsChosenByAnEnchantment` | An enchantment is refused without an enchanted book |
| `aNameThatTheGameDoesNotAllowIsRefused` | A name with a character that the game leaves out, and one with a character too many, are refused |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `theMostEnchantedAndThenTheMostWornIsRepairedOutOfTheLargestStack` | A new sword with more enchantments is left alone, and so are renamed ingots |
| `whatIsNotMeantStaysInTheInventory` | A pickaxe that is worn more is not repaired, dirt is not used up, and dirt is not named |
| `noMoreIsUsedThanItTakesOrIsThereOrIsAllowed` | As many ingots as quarters are missing, but no more than the stack or `count` has |
| `whatIsChangedGoesInFirst` | The sword goes in before the ingots, and a name tag alone |
| `somethingThatLastsLessThanFourUsesIsRepairedOneByOne` | Such a thing gets one use for each ingot |
| `whatIsNotWornIsNotRepaired` | A sword with all its uses is refused |
| `whatDoesNotFitIsRefused` | Dirt for a sword is refused, and so are two of something that does not wear out |
| `whatIsNotCarriedCannotBeUsedUp` | The reason names the ingots, the second sword or the enchantment that is missing; those with a name do not count |
| `theBetterOfTwoIsKeptAndThePlainestIsUsedUp` | Of three swords the enchanted one is kept, and the most worn plain one goes; different enchantments need no choice |
| `theOneWithANameIsKept` | A renamed sword is kept even if the other one is better, and two renamed ones are not joined |
| `theOnlyKindOfBookIsUsed` | Two equal books need no choice, and a renamed one does not count |
| `ofSeveralKindsOfBooksTheAiHasToSayWhich` | The reason lists the books, and the hint names the first as an example; with the enchantment, also with `minecraft:` in front, the right one goes in |
| `ofBooksWithTheEnchantmentThePlainestIsUsed` | Of three books with the enchantment the one that holds nothing else goes in |
| `ofBooksThatAreAsPlainTheAiHasToSayWhich` | Two levels of one enchantment are refused and listed; with the level the right one goes in, and a level that no book has is refused |
| `aBookCanBeNamedByAllThatItHolds` | When no single enchantment tells the books apart, several with commas in between do |
| `ofTwoBooksBothHaveTheEnchantment` | When two books are joined, the enchantment chooses both |
| `whatHasNoNameYetIsNamedFirst` | One without a name goes first, and then one with another name; the number of those with the name is told |
| `whatHasTheNameAlreadyIsRefused` | It is refused when all of them have the name |
| `theNameThatItHasStaysWithoutAnotherOne` | The game is told the new name, or else the one that the item has, or an empty one for none |
| `whatIsTooExpensiveIsRefusedWithItsCost` | The reason says how many levels it would cost, and the hint how to go on with another item of the kind |
| `aNameThatChangesNothingIsRefused` | The name that the item has by itself is refused, and another one is not |
| `onlyMoreUsesOrOtherEnchantmentsAreAChange` | A book that does not fit is refused, also when the item gets a name, and so is a second sword for a new one; an enchantment or more uses are a change |
| `twoBooksMakeABetterOneOrNothing` | The same for two books, which do not wear out |
| `aLevelThatIsTooLowIsRefused` | Exactly the level it costs is enough, and one less is refused; not in creative mode. The hint names `count` only when several are used up |
| `theOfferTellsWhatComesOutAndWhatItTakes` | The reply without `apply`, for a repair and for a name |
| `theReplyTellsWhatWasDoneAndHowTheAnvilIs` | The reply after it, with an anvil that is as before, worse, or broken |
| `whatComesOutNeedsRoom` | The reason when there is no room |
| `anErrorAfterTakingItSaysWhatIsKnown` | The reason says that it may be done and with which number it is not, or once it is confirmed, what came out |

### GrindstoneRulesTest

What goes into a grindstone, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `theOneThatIsMissedLeastLosesItsEnchantments` | Of several enchanted swords the one with the fewest enchantments and the most wear goes in; a plain, a renamed and a cursed one and another tool stay |
| `betweenEqualOnesTheLowerLevelsAreMissedLess` | Of three that differ in nothing else, the one whose enchantment has the lowest level goes in |
| `oneWithANameLosesThemOnlyWhenThereIsNoOther` | A renamed sword goes in when only that has enchantments |
| `withoutEnchantmentsThereIsNothingToTakeOff` | The reason says whether there are no enchantments or only curses |
| `theTwoMostWornPlainOnesAreJoined` | The better one of the two is kept; an enchanted and a renamed one and another tool stay |
| `joiningNeedsTwoPlainOnes` | An enchanted and a renamed one do not count, and the hint names the anvil, which keeps the enchantments |
| `whatDoesNotWearOutIsNotJoined` | Two stacks of dirt are refused |
| `joiningHasToGiveMoreUsesThanTheBetterOneHas` | One more use is enough; as many as before, or nothing at all, is refused |
| `anEnchantmentHasToBeGone` | It is refused when all of them stay, or when nothing comes out |
| `theReplyListsWhatIsTakenOffAndWhatStays` | The reply without and with `apply`, for a sword that keeps a curse |
| `theExperienceIsAtLeastHalfOfWhatTheyAreWorth` | The least and the most experience, rounded as in vanilla, and a single number when they are the same |
| `theReplyTellsWhatBecomesOfTwo` | The reply without and with `apply`, for two swords |

### SmithRulesTest

What goes into a smithing table, why nothing does, why the player does not take what comes out, and what the replies say.

| Test | What it checks |
|---|---|
| `whatTheTableDoesNotTakeIsNamed` | The reason names the item, the template and the material that do not fit their place, and the hint what goes together |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `whatIsNotCarriedCannotBeUsedUp` | The reason names the template, the material or both; those with a name do not count |
| `oneOfEachGoesInOutOfTheSmallestStacks` | The item goes in first, then the material and the template; renamed ones stay, and the number of templates is told |
| `whatIsInTheFirstSlotIsUsedUpToo` | The template and the material also count in the first slot |
| `theBestOneIsChanged` | Of several the most enchanted one is changed, and then the least worn; another trim does not matter |
| `oneThatHasTheTrimAlreadyIsChangedLast` | A better one that has this trim already comes after a plain one |
| `whatChangesNothingIsRefused` | It is refused when nothing comes out, or the same as before; the reason says when the trim is there already |
| `theReplyTellsWhatBecomesOfTheTrim` | The reply without and with `apply` for armor with another trim, and the reason after it is confirmed |
| `theReplyTellsWhatBecomesOfDiamondGear` | The reply without and with `apply` for a sword that becomes netherite |

## Cutting stone (`core/cutting`)

### CutRulesTest

What a stonecutter makes of a block, why nothing is cut, and what the replies say.

| Test | What it checks |
|---|---|
| `whatAStonecutterDoesNotCutIsRefused` | Dirt is refused, with and without a result |
| `whatItDoesNotMakeOfTheBlockIsRefused` | An oak slab out of stone is refused; a stone slab and the list are not |
| `theListIsInOrderAndTellsHowManyComeOutOfOne` | What can be made is listed by id, with how many come out of one block |
| `fewerBlocksThanOrderedAreRefused` | The reason says how many of them there are; exactly enough is no problem |
| `everythingThatComesOutNeedsRoom` | The reason says for how many there is room; exactly enough is no problem |
| `theReplyTellsWhatWasMadeAndWhatIsLeft` | The reply after ten slabs out of five stone |
| `whatTheServerHasNotCutIsTold` | The reason when nothing is cut, and when it is only a part |
| `whatFellOnTheGroundIsTold` | What came out and the player has not got is counted, and is none when they have as many or more; the reason says how many fell |
| `anErrorAfterTakingItSaysWhatIsKnown` | The reason says that it may be done and how to tell that it is not, or once it is confirmed, what was cut and what of it fell on the ground |

## Trading (`core/trading`)

### OfferTest

What a trader offers and how often it can be taken.

| Test | What it checks |
|---|---|
| `whatAPotionHoldsAndTheEnchantmentsAreInBrackets` | A potion is named with its effect and a book with its enchantments; anything else is only the id |
| `theIdOrOneOfTheEnchantmentsIsEnoughToNameIt` | The id alone, the full name and one of several enchantments mean the book; another enchantment does not |
| `whatRunsOutFirstLimitsHowOftenItCanBePaid` | With two things to pay, the one that runs out first counts |
| `theSlotsLimitHowManyTradesAreDoneAtOnce` | No more at once than one slot holds of each thing to pay, and the mouse of what comes out |
| `oneTradeIsAlwaysDone` | One trade is done even when it gives more than a stack |
| `itIsAsGoodAsBeforeUnlessItCostsMoreOrIsAnotherOne` | A lower price is fine; a higher one, something else to pay or something else to get is not |

### TraderRulesTest

Whom the player trades with.

| Test | What it checks |
|---|---|
| `theNearestThatTradesIsTaken` | The nearest is taken, and one that does not trade is passed over |
| `oneThatThePlayerCannotClickOnIsPassedOver` | One behind something or out of reach is passed over for one farther away that can be clicked on |
| `saysHowFarTheNextOneIs` | The reason when the nearest is out of reach |
| `saysWhatIsInFrontOfIt` | The reason when something is in front of it |
| `saysWhenThereIsNone` | The reason when nobody is around |
| `countsWhyNoneTrades` | The reason counts the babies, nitwits, those without a profession and those asleep |
| `tellsWhatHelpsToKnowAboutEachReason` | The hint says that a nitwit never trades. How a villager gets a profession comes before the search for others |

### TradeRulesTest

Which offer is taken, why nothing is traded, and what the replies say.

| Test | What it checks |
|---|---|
| `theListIsInTheOrderOfTheTrader` | The list of offers, with the price, how often it can be taken and paid for, and the enchantments |
| `aWanderingTraderHasNoLevel` | Its replies have no level |
| `theOfferIsFoundByWhatItGives` | The offer that gives the item is taken |
| `whatItDoesNotGiveIsRefused` | The reason names all that the trader gives, each once |
| `severalWaysToGetItAreListedAndNoneIsTaken` | With other things to pay or other enchantments, the reason lists the offers and the hint says how to tell them apart |
| `whatIsPaidTellsThemApart` | `pay` picks one of them, also by the second thing to pay |
| `whatItDoesNotTakeIsRefused` | The reason says what can be paid instead |
| `thePlainOneIsMeantWhenThereIsAnEnchantedOneAsWell` | The id alone means the plain one when there are both |
| `ofThoseThatDifferOnlyInTheNumbersTheCheapestIsTaken` | The cheapest is taken, or a dearer one when only that can be taken so often |
| `whatIsSoldOutIsRefused` | The reason says that it is sold out, or how often it can still be taken; exactly that often is no problem |
| `tooLittleToPayWithIsRefused` | The reason says how much of what is lacking; exactly enough is no problem |
| `everythingThatComesOutNeedsRoom` | The reason says for how many trades there is room; exactly enough is no problem |
| `theReplyTellsWhatCameInAndWhatWasPaid` | The reply after five trades, and after one for two things |
| `whatWasPaidIsNotReckonedFromThePrice` | When the price fell in between, the reply has what was really paid |
| `whyOnlyAPartWasTradedIsTold` | The reasons when the server refuses, the room is gone or the offer has changed, before the first trade and after some |
| `whatFallsOnTheGroundIsTold` | The reason when there is no room any more, before the first trade and after some |
| `anErrorInBetweenSaysWhatIsKnown` | The reason says how many trades are done, which may be, and how to tell that they are not |

## Equipping (`core/equipping`)

### EquipRulesTest

Which piece is put on, and what may not be put on or taken off.

| Test | What it checks |
|---|---|
| `whatIsAskedForIsPutOn` | The piece of that item is taken, not another one |
| `itChangesPlacesWithWhatIsWorn` | It is put on although the player wears something else there, even something better |
| `ofSeveralTheOneWithTheMostEnchantmentsIsPutOn` | The number of enchantments counts more than the uses left |
| `ofThoseTheOneThatLastsLongestIsPutOn` | Then the one with the most uses left is taken, then the first; one that does not wear out lasts longest |
| `whatIsToBeRepairedIsPutOnOnlyWhenThereIsNoOther` | A good piece that is about to break comes last, but is taken when there is no other |
| `whatIsWornIsChangedOnlyForABetterOne` | With one as good as the one worn, nothing is changed |
| `whatIsWornNeedNotBeCarried` | When it is worn already and no other one is carried, that is a success |
| `whatIsNotCarriedCannotBePutOn` | It is refused, and the reason names each item to wear once |
| `whatCannotBeTakenOffAgainIsNotPutOn` | One with the curse of binding is refused, or another one is taken |
| `whatIsCursedStaysOn` | With the curse, what is worn can be neither changed nor taken off |
| `aStackCannotChangePlacesWithWhatIsWorn` | One of a stack is put on only where nothing is worn |
| `itIsOnOnceWhatIsWornHasChanged` | Another item is worn than before, even a worse one; of the same item, a better one |
| `whatIsWornCanBeTakenOff` | What is worn may be taken off |
| `whatIsNotWornCannotBeTakenOff` | It is refused, and the reason names what is worn |
| `theReplyNamesWhatWasTakenOffForIt` | The reply has what is worn, its uses and what was taken off |

## Stacks, and items that come to the player (`core/items`)

### StackTest

Out of which of several stacks an item is taken, for `drop` and others.

| Test | What it checks |
|---|---|
| `onlyTheItemItselfIsCounted` | Every stack of the item counts, and nothing else |
| `smallStacksGoFirstEitherWay` | The smallest stack goes first, and only the rest comes from the next one, whether the player parts with it or gets it |
| `thePlainestAndMostWornIsMissedLeast` | To part with: fewest enchantments first, then fewest uses left, then the first |
| `theBestHasTheMostEnchantmentsAndThenTheMostUses` | To get: most enchantments first, then most uses left, then the first |
| `whatDoesNotWearOutLastsLongest` | One that does not wear out counts as having the most uses |
| `withTooFewAllOfThemGo` | When there are fewer than asked for, all are taken |

### ArrivalProgressTest

How long to follow an item that comes to the player, such as a catch of `fish`.

| Test | What it checks |
|---|---|
| `aCatchIsFollowedUntilThePlayerHasIt` | It is over as soon as the catch is in the inventory |
| `aLineWithoutACatchIsOverSoon` | When nothing comes, it is over after half a second |
| `aCatchCanBeInTheInventoryBeforeItIsSeen` | One that turns up in the inventory in that time counts, though it was never seen to fly |
| `aCatchThatFloatsIsNotFollowedForever` | A catch that keeps moving is followed for 3 seconds |
| `oneThatLiesOnTheGroundIsWatchedALittleLonger` | One that lies still is watched for 5 ticks |
| `oneThatBouncesIsNotFollowedForever` | One that lies and moves in turns does not begin the count anew |
| `theInventoryCanTakeSomeTicksToFollow` | A catch that is gone has half a second to turn up in the inventory |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### GainTest

What has come into the inventory, for an item that the client never saw.

| Test | What it checks |
|---|---|
| `anItemInAnEmptySlotIsNew` | An item in a slot that was empty |
| `soIsMoreOfAStack` | One more in a stack, and only that one is told |
| `whatFillsUpAStackAndBeginsAnotherIsOne` | 10 ink sacs that go into two slots are told as 10 |
| `itIsToldAsItIsInItsSlot` | A bow beside one that was there before is told with its own enchantments and uses |
| `aRodThatIsCaughtIsNotTakenForTheOneInHand` | The rod in hand wears out at the same time, but the other one is new |
| `whatOnlyChangesItsPlaceIsNotNew` | Items that the player moves do not count |
| `norIsWhatIsUsedUp` | Nor does a stack that gets smaller |
| `countsHowManyMoreThereAreOfAnItem` | More, fewer or as many of an item, over all slots |

## Dropping items (`core/dropping`)

### DropRulesTest

Which stacks are thrown away, and which way.

| Test | What it checks |
|---|---|
| `withoutANumberAllOfItGoes` | Without a count every stack of the item goes, and nothing else |
| `smallStacksGoFirst` | The smallest stack goes first, and only the rest comes from the next one |
| `theLastStackIsLeftAloneWhenTheOthersAreEnough` | No stack is touched that is not needed |
| `anEnchantedToolStaysAsLongAsPossible` | A plain tool goes before an enchanted one, even if that is more worn |
| `ofToolsTheMostWornOneGoesFirst` | Of plain tools, the one with the fewest uses left goes first |
| `ofEqualStacksTheFirstOneGoes` | Of stacks between which nothing decides, the first one in the inventory goes |
| `whatIsNotCarriedCannotBeDropped` | It is refused when the player does not carry it |
| `exactlyAsManyAsAreCarriedCanGo` | As many as they carry go |
| `whenThereAreTooFewNoneGoes` | It is refused when they carry fewer than asked for, and the reason says how many |
| `itIsThrownAsFarAwayAsPossible` | Without a target the way that ends farthest away is taken |
| `itIsThrownAsCloseToTheTargetAsPossible` | With a target the way that ends closest to it is taken |
| `aWayOnWhichItComesBackIsNotTaken` | A way on which the player would pick it up again is not taken, even if it ends farther away |
| `whereItAlwaysComesBackNothingIsThrown` | It is refused when every way is like that, and the reason says where it would land |
| `nothingIsThrownTowardATargetTooClose` | The same with a target, which the reason names |

## Using items (`core/using`)

### UseRulesTest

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
| `whatIsNotCarriedCannotBeUsed` | One they do not carry is refused, and the reason names each item to use once |
| `saysWhenThereIsNothingToUse` | Or it says that there is none, and to get something first |
| `anItemItDoesNotWorkWithIsRefused` | An item that it does not work with is refused, and the reason names those it works with |
| `namesTheToolForSuchAnItem` | When another tool is for that item, the hint names it |
| `whatAnimalsTakeCanBeUsed` | An item that is only for animals is not refused either |
| `listsWhatAnimalsTakeToo` | The reason names what the player carries for animals, too |
| `knowsWhatIsForPlaces` | It tells items for a place from others |
| `knowsWhatIsThrown` | It tells items that can be thrown from others |

### UseTargetTest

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

### AnimalRulesTest

Which of several animals an item is used on.

| Test | What it checks |
|---|---|
| `theNearestIsTaken` | The nearest one is taken |
| `oneThatItDoesNothingToIsPassedOver` | One that the item does nothing to is passed over |
| `oneThatThePlayerCannotClickOnIsPassedOver` | So is one that the player cannot see or reach |
| `aGrownOneComesBeforeAYoungOne` | A grown one is taken before a young one that is nearer |
| `aYoungOneIsTakenWhenThereIsNoOther` | A young one is taken when no grown one is left |
| `saysHowFarTheNextOneIs` | Out of reach, the reason names the nearest one that the item does something to, and how far away it is |
| `saysWhatIsInFrontOfIt` | Near enough but hidden, the reason names what is in front of it |
| `saysWhenThereIsNone` | Without any of the kind, it says so |
| `countsWhyItDoesNothingToAny` | When the item does nothing to any, the reason counts them by why, and the hint sends the player to others farther away |
| `tellsWhatHelpsToKnowAboutEachReason` | The hint also tells what helps to know about each reason, such as when the wool comes back |
| `tellsWhyAPiglinTakesNoGold` | The same for piglins: a brute, one that is after somebody, and one that holds gold already. When to call it again comes before the search for others, and what is only good to know after it |
| `namesAnotherOneWhenEnoughWereTried` | After as many as are tried, the hint names one that was not |

### AnimalProgressTest

What to do in each game tick of using an item on an animal.

| Test | What it checks |
|---|---|
| `itIsDoneOnceTheServerHasDoneIt` | It clicks, waits, and is done when the server has done it |
| `theServerCanAnswerBeforeTheNextTick` | That can be in the tick after the click |
| `anotherAnimalIsTriedWhenNothingComesOfIt` | When nothing comes of it, it goes on to another animal |
| `onlySomeAnimalsAreTried` | After five of them it gives up |
| `somethingThatStaysInTheWayEndsIt` | It ends when no click was possible for too long |
| `theLongestCourseEndsWithinTheMostTicks` | The longest course takes as many ticks as the action has at most |

### BarterRulesTest

When the player does not barter with piglins.

| Test | What it checks |
|---|---|
| `givesFromOneToAStack` | 1 to 64 ingots, or none said, are fine; 0 and 65 are refused |
| `needsSomethingThatCalmsPiglins` | Without gold armor it is refused, and the hint names a piece to equip, or one to craft |
| `saysThatThereIsNoPiglin` | Without a piglin or a brute near, it says so |
| `saysWhatKeepsThePlayerFromClicking` | The reason names what the player is busy with, or that something is in the way |
| `saysWhyAPiglinCanLeaveTheGold` | When the piglin does not take the ingot, the hint tells the reasons that only the server knows |
| `saysThatThePiglinKeepsLooking` | When it never puts the ingot away, the reason says so |

### GiftProgressTest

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

### BarterProgressTest

When a call to `barter` ends.

| Test | What it checks |
|---|---|
| `goesOnUntilThereAreEnough` | It goes on until as many are given as asked for |
| `enoughIsNotStoppedByAnythingElse` | With enough given, the reply has no `stopped`, also when the time is up and no gold is left |
| `givesNoMoreWhenTheTimeIsNearlyUp` | `stopped=time_up` from the tick on in which one more could take too long |
| `withoutGoldItDoesNotBegin` | Without an ingot, it is an error that says how to get one |
| `norGoOn` | When they run out after the first, it is `stopped=no_gold` |
| `theLastOneIsAnsweredInTime` | The last ingot and what comes for it fit into the 140 seconds |

### BartersTest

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

### BucketRulesTest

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

### FireRulesTest

Where flint and steel may be used.

| Test | What it checks |
|---|---|
| `fireMayBeLitWhereNothingBurns` | Fire may be lit with nothing near that burns |
| `fireIsNotLitWhereItWouldSpread` | Not where it would spread to a block; the reason names that, and the hint says how far away is enough |
| `soulFireDoesNotSpread` | Soul fire may be lit there |
| `aPortalMayBeLitBesideWhatBurns` | So may a nether portal |

### TargetRulesTest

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

### EyeRulesTest

When an ender eye that is thrown shows no way.

| Test | What it checks |
|---|---|
| `anEyeMayBeThrownInTheOverworld` | One may be thrown in the overworld |
| `aDimensionOfADataPackCanHaveStrongholds` | It may be tried in a dimension that vanilla does not have |
| `noEyeIsThrownInTheNetherOrTheEnd` | It is refused in the nether and in the end |
| `saysThatNoneWasUsedUpWhenNoneFlew` | When none flew, the error says that none was used up, and why that can be |
| `saysWhenTheEyeWasNotInSightForLongEnough` | When the eye was gone too soon or never seen, the error says that one was thrown |

### EyeFlightTest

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

### EyeWaysTest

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

### EyeProgressTest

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

## Switching blocks (`core/switching`)

### SwitchRulesTest

Which state a click brings a door, a lever, a repeater or the like into, when the player does not click, and what the replies say.

| Test | What it checks |
|---|---|
| `eachKindHasItsOwnWords` | A door is open or closed, a lever and a button are on or off, and so on for the others |
| `aClickGoesToTheNextState` | A click makes the delay of a repeater one longer, and after 4 comes 1 |
| `aRepeaterTakesUpToThreeClicks` | How many clicks it takes at most, which the time limit depends on |
| `eachClickHasItsTimeAndWhatComesOffInTheEnd` | How long it can take to switch a door and a repeater |
| `onlyWhatIsSetNeedsBuilding` | Adventure mode rules out repeaters, comparators and daylight detectors, and not doors, levers and buttons |
| `aRepeaterHasToBeTold` | A repeater without a delay, or with one that there is not, is refused |
| `aDoorHasToBeTold` | A door without a state is refused, and the error says what it is now |
| `aLeverAndAButtonNeedNotBeTold` | Levers and buttons work with a state and without |
| `theStateHasToFitTheBlock` | A state of another kind of block is refused, and the hint says which ones there are |
| `aButtonCannotBeSwitchedOff` | A button does not take `off`, because it goes off by itself |
| `whatTheAiWantsIsTheTarget` | A state that is given is the one to get |
| `withoutAWishALeverChangesAndAButtonGoesOn` | Without one, a lever changes, and a button is to be on, also when it is already |
| `saysWhatThePlayerDoes` | What errors and the HUD call it |
| `clicksWhenTheStateIsAnotherOne` | Nothing keeps the player from clicking on a door in another state |
| `doesNotClickWhenTheStateIsRight` | In the right state nothing is clicked, also on an iron door |
| `anIronDoorDoesNotOpenByHand` | An iron door is refused, and the hint says what opens it |
| `nothingOpensUnderAPlayerWhoWouldGetHurt` | A trapdoor stays closed under a player who would fall too far |
| `nothingIsSwitchedThatLetsGravelFallWhereThePlayerIs` | A block is not opened or closed when gravel would then fall on the player or give way under them |
| `tellsTheStateThatTheServerHasConfirmed` | The reply after a click |
| `anErrorAfterTheFirstClicksTellsWhatTheyHaveDone` | An error says how far a repeater has got when not all clicks were made |
| `onlyAClickThatHasWorkedTellsOfAChange` | A reply after a click tells of a change; one that nothing was clicked, and an error, do not |

## Fishing (`core/fishing`)

### FishRulesTest

Which rod is used, for how many catches the AI can ask, and what the errors say.

| Test | What it checks |
|---|---|
| `aCountOfOneTo64IsFine` | 1 to 64 catches can be asked for, and nothing has to be said |
| `anyOtherCountIsRefused` | 0 and 65 are refused |
| `withoutARodThereIsNoFishing` | Without a rod it is refused, and the hint says how to craft one |
| `theRodInHandIsTaken` | Of equal rods, the one in hand is taken |
| `otherwiseTheFirstOne` | When none is in hand, the first one is |
| `theOneWithTheMostEnchantmentsComesFirst` | The rod with the most enchantments is taken, also when another one is in hand |
| `anEnchantedOneKeepsItsLastUses` | An enchanted rod with 10 uses left is spared for a repair, and one with 11 is not |
| `noRodIsUsedUntilItBreaks` | A plain rod with 5 uses left is not used, because a mob in the way of the bobber takes as many, and one with 6 is. When all rods are about to break, it is refused |
| `oneThatDoesNotWearOutIsTaken` | An unbreakable rod can always be used |
| `saysWhyNoCastIsPossible` | The errors without a place to stand, without water, and with water that a cast does not get into for sure |
| `saysWhereTheBobberIsInstead` | The errors when the bobber is on a block or has caught a mob |

### BobberTest

How a bobber flies, which decides where the player looks for the cast.

| Test | What it checks |
|---|---|
| `aLevelCastStartsAheadOfTheEyes` | Where a cast starts, and how fast |
| `aSteepLookCastsNoSteeperThanVanilla` | Straight down and straight up, the cast is only as steep as vanilla lets it be |
| `chanceMakesItFasterOrSlower` | How much chance changes the speed |
| `itFallsAndSlowsDownInEveryTick` | Fall and drag in one tick |
| `itFloatsOnForAWhile` | How far the bobber still goes in the water |
| `thePitchGetsItToTheWater` | On a level shore, water 3 to 12 blocks away is hit to half a block |
| `alsoFromHighAbove` | So is water that is 12 blocks below, 5 to 12 blocks away |
| `nearerWaterNeedsALookFurtherDown` | The nearer the water, the further down the player looks |

### CastProgressTest

What to do in each tick from the cast until the line is in again.

| Test | What it checks |
|---|---|
| `castsWaitsForABiteAndReelsIn` | Cast, wait, reel in at the bite, and end when the line is in |
| `aBiteMayTakeLong` | A bobber that floats is waited for without a limit |
| `theKeyIsPressedAgainOnlyUntilItWorks` | The key is asked for until it could be pressed, and never twice, because that would do the opposite |
| `reelsInAlsoWhenTheBiteIsOver` | Reeling in goes on when the fish has let go meanwhile |
| `aLineThatIsOutAlreadyIsNotCastAgain` | A line that is out at the start is used |
| `aLineCanComeInByItselfWhileItIsReeledIn` | A line that is gone before the key was pressed counts as in |
| `whatTheBobberCatchesOnTheWayIsReeledIn` | A bobber in a mob comes in, and it is known why |
| `aBobberThatStaysOnABlockIsReeledIn` | So does one that lies on a block for more than 10 ticks |
| `alsoWhenItIsNotAlwaysSeenToLieThere` | These ticks need not follow each other |
| `oneThatOnlyTouchesItIsNot` | They begin anew when the bobber gets into the water |
| `aBobberThatDoesNotComeDownIsReeledIn` | A bobber that is neither in the water nor on a block after 5 seconds comes in |
| `oneThatWasInTheWaterMayBob` | One that was in the water does not have to be seen there all the time |
| `reelsInWhenItIsTime` | The line comes in without a bite when the call has to end |
| `aLineThatIsGoneEndsIt` | It ends when the bobber is gone and nobody has reeled it in |
| `aPlayerWhoCannotPressTheKeyEndsIt` | It ends when the player cannot cast for too long |
| `alsoWhenTheLineIsOut` | Or cannot reel in; what was waited for before the bite does not count |
| `aServerThatDoesNotCastEndsIt` | It ends when no bobber comes after the click |
| `oneThatDoesNotReelInDoesToo` | It ends when the bobber stays after the click |
| `theLongestCastIsOutWithinItsTicks` | The slowest possible cast ends exactly at the most ticks it says it can take |
| `theLongestPullEndsWithinItsTicks` | So does the slowest reeling in |

### CatchesTest

What the reply and the errors say of the catches.

| Test | What it checks |
|---|---|
| `catchesOfAKindAreCountedTogether` | One line for each kind, and 10 ink sacs at once are one catch |
| `whatThePlayerDoesNotHaveIsToldForEach` | A catch that lies somewhere has `pos`, and one that is gone has `lost=true` |
| `theReplySaysWhyItEndedEarly` | `stopped` says why there are fewer than asked for |
| `aRodThatDoesNotWearOutHasNoUses` | `uses` is left out for an unbreakable rod |
| `theReplySaysWhereThereIsNoTreasure` | `treasure=false` is there only for water without treasure |
| `anErrorTellsWhatWasCaughtBefore` | An error lists what was caught before it |
| `itAlsoTellsWhatIsStillOnItsWay` | A catch that the player does not have yet when the call is stopped has `coming=true` |
| `withoutACatchItStaysAsItIs` | Without a catch it is the plain error |

### FishProgressTest

Whether to cast once more.

| Test | What it checks |
|---|---|
| `goesOnUntilThereAreEnough` | It goes on until there are as many catches as asked for |
| `enoughIsNotStoppedByAnythingElse` | With enough catches there is no `stopped`, also when the time is up and the rod is used up |
| `castsNoMoreWhenTheTimeIsNearlyUp` | There is no new cast when there would not be time to bring it in |
| `withoutRoomItDoesNotBegin` | Without an empty slot it is refused |
| `norGoOn` | When the last slot is filled by a catch, it ends with `inventory_full` |
| `withoutARodItDoesNotBegin` | Without a rod to use it is refused |
| `norGoOnWithoutOne` | When the last rod is used up meanwhile, it ends with `no_rod` |
| `theLineComesInWhileThereIsTimeToAnswer` | From when on a line that is out has to come in |
| `theLongestCourseEndsWithinTheMostTicks` | The last cast, reeling in and following the catch fit into 140 seconds |

## Attacking (`core/attacking`)

### AttackRulesTest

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
| `oneThatDoesNotComeIsOutOfReach` | One that is not after the player is out of reach; the reason says where and how far away the nearest is |
| `anAnimalThatRunsAwayIsNotWaitedFor` | An animal that was hit and runs away is not waited for |
| `saysWhatIsInFrontOfIt` | Near enough but hidden, the reason names what is in front of it |
| `saysWhenThereIsNoneOfTheKind` | Without any of the kind it says so, even if another mob attacks |
| `countsWhyNoneMayBeHit` | When all are spared, the reason counts them by why |
| `sendsNobodyToLookForAnotherOneThatNoToolCanHit` | For the ender dragon, the hint says to go on with something else |
| `anAnimalOutOfReachIsPrey` | The player goes after the nearest grown animal that is out of reach |
| `theOneThatWasHitIsFollowed` | One that was hit comes before a nearer one |
| `aYoungOneInReachIsLeftForAGrownOne` | A young one in reach is not hit when there is a grown one to go after |
| `anotherOneInReachIsNot` | A grown one in reach is hit, and nobody goes after another |
| `theFightWithOneThatHitsBackIsNot` | A mob that hits back is fought before the player goes after an animal |
| `oneThatThePlayerHasFoundNoWayToIsPassedOver` | An animal without a way to it is neither followed nor hit in passing |
| `whatHitsBackIsFarAwayOrSparedIsNoPrey` | The player does not go after mobs that hit back, that are too far away or that are spared |
| `theFightGoesOnWhileOneIsAfterThePlayer` | After a kill the fight goes on while an angry one, or one that was hit, is around |
| `theFightIsOverWhenNoneIsAfterThePlayer` | Animals, calm mobs and spared ones do not keep it going |

### FightProgressTest

When to hit again, and when to give a fight up.

| Test | What it checks |
|---|---|
| `theNextHitWaitsForTheAnswerToTheLast` | After a click, the next one waits until the mob shows that it is hurt |
| `theAnswerCanComeBeforeTheNextTick` | That can be in the very next tick |
| `withoutAnAnswerItIsTriedAgain` | Without a reaction for a second, it is tried again |
| `severalHitsWithoutAnEffectEndIt` | 5 hits in a row without a reaction end the fight |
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

### WeaponTest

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

### DifficultyTest

What a hit does on each difficulty.

| Test | What it checks |
|---|---|
| `aHitDependsOnTheDifficulty` | A hit of 3 does 0, 2.5, 3 and 4.5 from peaceful to hard |
| `aSmallHitIsNotRaisedWhenItIsEasy` | On easy a small hit does not do more than on normal |
| `arrowsFlyStraighterWhenItIsHarder` | Arrows spread the less the harder it is |

### MobKindTest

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
| `someDoNotShowThatTheyAreAfterThePlayer` | A slime and a witch never show that they are after somebody; a zombie and a warden do |
| `whatIsNoArrowHasADamageOfItsOwn` | A fireball and an ice ball have a damage of their own, anything else counts as an arrow |
| `mostComeAsFastAsTheirSpeedSays` | Most come at the player as fast as their movement speed says |
| `aSkeletonWithoutABowComesFaster` | A skeleton without a bow, such as a wither skeleton, comes faster, but not one that shoots |
| `aPolarBearComesFasterAlsoBeforeItIsAngry` | So does a polar bear, whether it is angry already or not |
| `someGetFasterWhenTheyGetAngry` | For an enderman and a grown zombified piglin that are not angry yet, it counts how fast they are then |
| `aWardenComesFaster` | So does a warden, which is hardly slower than a player who sprints |

### FightOddsTest

How much health a fight will likely cost.

| Test | What it checks |
|---|---|
| `whatIsPushedAwayCostsNothing` | A zombie and a vindicator, which are pushed away in time, cost nothing |
| `aLittleResistanceDoesNotMatter` | Nor does a zombie with the little resistance that some have |
| `whatIsFastOrHardlyPushedIsKeptOffAsWell` | Neither do an angry enderman, which is fast, and a hoglin, which is hardly pushed |
| `whatIsBackBeforeTheNextHitHitsAllTheTime` | An enderman below a low ceiling is back before the next hit, so it hits every 20 ticks |
| `withoutRoomItHitsAllTheTime` | A zombie hits every 20 ticks where there is no room, as on a stairway |
| `whereThereIsRoomTheyAllHitAtOnce` | In the open, two that cannot be pushed hit at the same time |
| `whereThereIsNoRoomTheyComeOneAfterTheOther` | Without room, two come one after the other |
| `onlySoManyAreKeptOff` | 4 are kept off at once; each one more costs a hit |
| `archersHitOnceEachAndOnceMore` | Archers hit once each, and once more altogether |
| `aCreeperExplodesOnlyWhereThereIsNoRoomAndNotWhenTheFirstHitKillsIt` | A creeper costs its explosion only where there is no room, unless one hit kills it |
| `aShieldStopsAnExplosionAndWhatOneMobDoesWhereThereIsNoRoom` | Behind a shield an explosion costs nothing there, and a single zombie only what it strikes too early |
| `behindTheShieldAHitCostsOnlyWhatStrikesTooEarly` | A hit from behind a shield costs what strikes too early while it is down |
| `archersDoNotMakeTheOthersCostMore` | Archers do not count among those that are kept off |
| `theMoreMobsStrikeTheFewerGapsThereAreForAHit` | Up to three that strike leave a gap in which to hit from behind a shield, more leave one less often |
| `howLikelyThereIsNoGap` | How likely there is none, for a few mobs written out |
| `whatStrikesWithoutAPauseStrikesTheOneWhoHitsIt` | What strikes all the time, as a slime does, gets in a blow with each hit |
| `whatStrikesSeldomCostsLess` | A mob that strikes every 40 ticks costs half as much as one that does so every 20 |
| `aHitIsWorthWhatItSaves` | A hit is worth what the rest of the fight costs less after it, without the arrows |
| `anExplosionIsWorseWithAWallBehindTheCreeper` | With a wall behind it, it is closer, and the explosion hurts more |
| `beyondTwiceItsRadiusAnExplosionDoesNothing` | Beyond twice its radius an explosion does nothing, as in vanilla |
| `thePlayerNeedsOneHitMoreThanTheFightCosts` | The player needs more health than the fight costs and one hit |
| `thePlayerGetsAwayFromWhatIsSlower` | They get away from a hoglin, but not from an enderman, a warden or an archer |
| `aHungryPlayerGetsAwayFromFewer` | Too hungry to sprint, only from a zombie |
| `aFightThatThePlayerSurvivesIsNotRefused` | A fight for which the health is enough is not refused |
| `aFightThatCouldKillThePlayerIsRefused` | Another one is refused, with both numbers |
| `namesTheBareHandAndHowManyOthersThereAre` | The reason names the bare hand, and how many others attack |

### PursuitTest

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

### MeleeTest

When a mob strikes while the player goes one way.

| Test | What it checks |
|---|---|
| `onlyACreeperOrAnArcherDoesNotHurtByComingClose` | A creeper and an archer do not hurt by coming close, others do |
| `theMiddleOfTheWindowIsHalfwayBetweenBothReaches` | Half of how much farther the player reaches than the mob |
| `walksToWhereThePlayerWas` | It walks to where the player was a moment ago |
| `fliesOnWhenItWasHit` | One that was just hit flies on first |
| `isInReachWithTheNearestPartOfItsBody` | The nearest part of its body counts for whether the player reaches it |
| `strikesAsSoonAsItIsNearEnough` | It strikes when it is near enough, which may be sooner than it is seen there |
| `strikesAgainAfterItsOwnInterval` | It strikes again after as many ticks as its kind needs |
| `strikesAllTheTimeWhenItNeedsNoPause` | One that needs no pause, as a slime, strikes in every tick in which it is near enough |
| `whatDoesNotStrikeOnlyComesClose` | A creeper that comes close does not strike |
| `tellsWhenThePlayerRunsIntoIt` | When the player runs into it, because they do not get through |
| `whatIsKilledDoesNotStrikeAgain` | One that is killed does not strike again |
| `whatIsCalmNeitherStrikesNorHasToBeKeptAway` | A calm one does not strike, and need not be kept away |
| `onlyWhatStrikesOnceInARoundDoesSoTooEarly` | Only a kind that strikes every 20 ticks may do so too early |
| `sometimesStrikesAgainBeforeItsTime` | It may do so sooner, in each tick from the 6th on, and in all as often as was measured |
| `aHitPushesItAwayUnlessItDoesNotFeelIt` | A hit keeps it from the player, but not one that feels no push |
| `whatIsKeptFromMovingNeitherComesNorIsPushed` | One that is stuck stays, and one without room is not pushed |
| `whatTouchesThePlayerStillComesFromTheSameSide` | One that touches the player does not get past them to the other side |
| `aShieldStopsWhatItCanStop` | Whether a shield can stop its blows |
| `whatHurlsThePlayerOverADropDoesSoBehindAShieldToo` | A mob that hurls the player does so behind a shield, too, which costs all of their health at a deep drop |
| `aRavagerThrowsThePlayerFarBehindAShieldEveryOtherTime` | A ravager throws the player much farther than a hoglin when a shield stops its blow, but only every other time |
| `theRoomIsTheLeastUntilThen` | How far it stays out of its reach at least, as long as it can strike |

### ShotTest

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
| `aCrossbowThatIsLoadedAtFirstSightCanShootAtOnce` | A crossbow that is loaded when the player first sees it can shoot at once; one that they have seen being loaded needs its time |

### SeenBlowsTest

When a mob has struck last, as far as the player sees that.

| Test | What it checks |
|---|---|
| `aMobStrikesWhenItBeginsToSwingAnArm` | A mob strikes when it begins to swing an arm, not in each tick in which it does |
| `aMobOnItsHindLegsStrikesWhenItComesDown` | A polar bear strikes when it comes down from its hind legs |
| `whatHasRestedOrWasNotSeenMayStrikeAtAnyTime` | One that has rested long enough, or was not seen to strike, may do so at any time |

### BlastTest

What the blast of a creeper costs.

| Test | What it checks |
|---|---|
| `costsWhatItDoesWhereThePlayerIsThen` | It costs what it does at the distance at which the player is then |
| `doesNotComeToItWhenThePlayerHasGotAwayOrItIsDead` | None when the player has got away or the creeper is dead before |
| `whatIsLaterThanThePathGoesDoesNotMatterYet` | What is later than they look ahead does not matter yet |
| `itIsBetterToGetAwayAtOnceThanAtTheLastMoment` | It is better to get away at once than at the last moment |

### RefugeTest

Where the player goes in a fight.

| Test | What it checks |
|---|---|
| `besideAMobThePlayerReachesIt` | Beside a mob is where the player reaches it |
| `theWayToAMobIsAtLeastTheStepsUntilItIsInReach` | The way there is never estimated too long |
| `awayIsFarFromAllOfThem` | Away is 20 blocks from all of them |
| `theWayAwayDoesNotLeadPastThem` | The way there does not lead past them |
| `awayIsRatherWhereThePlayerWasGoing` | It rather leads where the player was going |
| `hiddenIsWhereNobodySeesThem` | Hidden is where no archer sees the player |

### BlowTest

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
| `whatHardlyEverLandsCostsLittleAndDoesNotCover` | What hardly ever lands costs as little, and the next blow counts |
| `onlyWhatHitsThemAnewThrowsThem` | A blow within 10 ticks after another one does not throw the player |
| `theyDieAsLikelyAsWhatIsLeftIsLost` | The player dies as likely as all that is left is lost |

### FacingTest

Where to look behind a shield.

| Test | What it checks |
|---|---|
| `looksWhereItDidWhenNothingComesThatAShieldStops` | Where it was, when nothing comes that a shield stops |
| `looksBetweenThoseThatAreAllInFrontThen` | Between all of them, when all are in front then |
| `looksAtWhatComesFirstAndThenAtTheNextOne` | Otherwise at what comes first, then at the next |
| `ofTwoThatComeTogetherItStopsTheWorseOne` | At the worse one when two come at once from opposite sides |
| `directionsThatAreAboutTheSameCountAsOne` | Directions that are about the same count as one |
| `looksRightAtAnArrow` | Right at an arrow, which could get past the shield otherwise |

### FallsTest

What it costs to be thrown.

| Test | What it checks |
|---|---|
| `aBlowFromTheOtherSideThrowsThemOverTheEdge` | A blow that throws the player over a deep drop costs all of their health |
| `itDependsOnWhereTheyAreThen` | What counts is where they are when it lands |
| `inAnyDirectionItCostsWhatItDoesOnAverage` | To be thrown in any direction costs the average of all of them |
| `aRavagerThrowsThemFarther` | A blow of a ravager throws the player farther than others |
| `behindAShieldItDependsOnTheMobToo` | A blow that a shield stops still throws the player: not at all, a little in any direction, or far away from the mob |
| `waterAndFencesAreNoFall` | To be thrown into water or against a fence costs nothing, into lava all of their health |
| `followsTheFeet` | Their feet are followed over steps on the way |

### FireballTest

How the fireball of a blaze flies.

| Test | What it checks |
|---|---|
| `getsFasterWithEveryTick` | It gets faster with every tick, as in vanilla |
| `isAsFastAsWhatGetsThereAtTheSameTime` | For the rules that reckon with an even speed, it is as fast as an arrow that gets there at the same time |
| `oneThatIsNotPushedNeverGetsFar` | One that stands still has no speed, and to reckon that comes to an end |

### HitBackTest

When the player hits a fireball back that they reach from 3 blocks away.

| Test | What it checks |
|---|---|
| `waitsForWhatIsTooFarAway` | They do nothing about one that is not in reach in the next tick either |
| `aimsATickBeforeItIsInReach` | They look at who shot it a tick before it comes into reach |
| `hitsAsSoonAsItIsInReach` | They hit it in the tick in which it is in reach |
| `aimsFirstAtWhatIsInReachAllAtOnce` | One that is in reach before they have looked there is aimed at first |
| `hitsAtOnceWhenItIsThereInTheNextTick` | When it is at them in the next tick, they hit it without that |
| `leavesAloneWhatFliesAway` | One that flies away is left alone |

### HitsTest

Which mobs the player hits next, and when.

| Test | What it checks |
|---|---|
| `hitsAtOnceWhatIsInReach` | What is in reach is hit at once, and the hit lands 2 ticks later |
| `waitsUntilItComesOrTheNextHitCounts` | Anything else when it comes into reach or the hit counts |
| `hitsTheNearestFirstAndTheNextOneInTheNextTick` | The nearest first, and the next one in the next tick |
| `waitsForTheAnswerToTheLastHit` | Not before the last hit has been answered |
| `whatWasSentAlreadyLandsWithoutAnotherHit` | A hit that was sent already lands by itself |
| `whatIsBehindSomethingCannotBeHitNow` | What is behind something cannot be hit now, but maybe later |
| `aHitSavesAsMuchAsItsChargeAllows` | A hit right after another one does little, and saves as little |
| `oneHitAtSomeMomentOrNone` | A single hit at some moment, or none |
| `tellsWhichHitKills` | Which hit kills the mob, which only a charged one is trusted to do |

### ForecastTest

What hurts the player on one way.

| Test | What it checks |
|---|---|
| `theFartherAheadTheServerIsTheMoreBlowsLand` | The farther the server is ahead of what is shown, the sooner a blow lands |
| `theBlowsOfAllAreInTheOrderInWhichTheyLand` | Blows, arrows and explosions are in the order in which they land |
| `theLossIsWhatItIsOnAverage` | The loss is the average of what may happen, less what a shield stops |
| `tellsHowLikelyItKillsThePlayer` | How likely it is that the player loses all of their health |
| `toBeThrownOverADropCostsAllOfTheirHealth` | To be thrown over a deep drop costs all of it, by a blow or an arrow |
| `whatIsNearEnoughToTheGoalIsAsGood` | Near enough to the goal is as good as there |
| `whoLeavesDoesNotCareAboutHits` | Who gets away does not mind hitting nothing |
| `whoHasWaitedLongEnoughHasToGetOn` | Who has waited long enough has to hit something or go on |
| `aHitThatComesTooLateDoesNotGetThemOn` | A hit that comes too late does not count for that |
| `noHitMakesUpForACreeperThatExplodes` | No hit makes up for a creeper that explodes |
| `whatIsKilledNeitherExplodesNorStrikes` | What the hit kills neither explodes nor strikes |
| `theFartherFromACreeperThatSwellsTheBetter` | The farther from a creeper that swells the better |
| `theMobHadBetterStayInTheMiddleOfTheWindow` | A mob had better stay well out of its reach |

### OutlookTest

Which of two ways to go on is better.

| Test | What it checks |
|---|---|
| `whatMattersMoreIsComparedFirst` | The order: danger, death, getting nowhere, health, the time of the next hit, room, the goal |
| `whatAHitSavesMakesUpForWhatItCosts` | A hit is worth it when it saves more health later than it costs now |
| `aSmallRiskIsAsGoodAsNone` | A small risk to die is as good as none |
| `nothingIsBetterThanAtBest` | No way after a hit turns out better than the best that is reckoned for it |
| `roundingDoesNotMatter` | Rounding makes no way better |

### PatienceTest

How long the player waits for a better moment.

| Test | What it checks |
|---|---|
| `isOverWhenAWholeRoundHasBroughtNothing` | After 20 ticks without getting on, it is over |
| `thenOneMoreRoundIsLeftAndGetsShorter` | Then one more round is left to choose a moment, and it runs out |
| `aHitBeginsANewRound` | A hit begins anew |
| `stepsMakeUpForWhatWasWaited` | Each step makes up for three ticks |
| `whoGoesOnNowAndThenMayWaitInBetween` | Who goes on in a quarter of the time may wait in between |

### FootworkTest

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
| `anArcherMattersWhenItIsAboutToShoot` | An arrow counts only when they have to begin with something against it, which is earlier with a shield |
| `getsAwayFromACreeperThatSwells` | They get away from a creeper that swells until it is far enough, also with a shield |
| `ratherTakesABlowThanFallsIntoADrop` | They rather take a blow than fall down |
| `aHitAfterASprintPushesAwayOnlyWhatThePlayerHasLookedAt` | After a sprint they hit only what they have looked at, because the push goes that way |

### HuntProgressTest

When the player looks for a new way to an animal, and when they let it go.

| Test | What it checks |
|---|---|
| `aWayIsLookedForAtOnce` | The first tick looks for a way, the next goes on |
| `whenTheAnimalHasMovedANewWayIsLookedForButNotTooOften` | When the animal has moved, a new way is looked for once a second |
| `whenItHasHardlyMovedTheWayIsStillGood` | When it has moved at most 2 blocks, it is not |
| `afterTheWalkANewWayIsLookedFor` | At the end of the way, a new one is looked for |
| `anAnimalThatIsTooFarAwayIsLeftAlone` | More than 16 blocks from the start it is let go |
| `itEndsWithinTheMostTicks` | So it is after 30 seconds |
| `withoutAWaySeveralTimesInARowItIsLeftForAnother` | Without a way 3 times in a row it is left for another, which gets as many tries |

### LootTest

What the mobs of a fight have dropped and still lies there.

| Test | What it checks |
|---|---|
| `waitsForWhatComesLate` | It waits a few ticks after the last death, also when nothing lies there |
| `waitsUntilItLies` | And as long as something still flies |
| `doesNotWaitForWhatWasThereBefore` | But not for an item from before the fight |
| `doesNotWaitLongerForWhatNeverLies` | Nor longer than the most ticks, as for one that floats in water |
| `itNamesKindsAndPlaces` | There are the kinds, then each place once |
| `whatWasThereBeforeIsLeftOut` | When only something from before the fight lies there, the event has neither |

## Getting out of lava (`core/escaping`)

### EscapeProgressTest

What a player who is in lava does next.

| Test | What it checks |
|---|---|
| `whoeverIsInLavaLeavesIt` | Only a player in lava does anything |
| `whoeverRidesOrFliesDoesNot` | But not on an animal or in a boat, nor in the air |
| `ashoreFirstAndThenAwayFromTheEdge` | Swims ashore, walks away from the edge, and is out |
| `whoeverGetsBackIntoItBeginsAnew` | Back in lava on the way, they swim ashore again |
| `whoeverDoesNotGetOutGivesUp` | After 5 swims that did not get them out they stop |
| `withoutAShoreTheyDrinkAndDig` | Without a shore they drink against the lava, dig, and swim ashore then |
| `whoeverDigsInVainGivesUp` | After digging 5 times in vain they stop; before each time they drink again if they can |
| `whereTheShoreIsTooFarTheyDrinkFirst` | From 3 steps off the shore they drink once before they swim |
| `whoeverBurnsPoursWaterAndTakesItBack` | Away from the edge, one who burns pours water and takes it back |
| `whoeverStillBurnsAfterThatWalksIntoWater` | If that has not helped, they walk into water, and after that they are done |
| `withoutWaterTheyEatAndThenLookForItAgain` | Eats when there is no way into water, looks for one again after each meal, and stops when the fire is out |
| `theFireTakesOneHealthASecondForFifteenSeconds` | Knows how much health the fire still takes, counted from the last time in lava |
| `whatBurnsLongerIsNoReasonToEat` | After that time they do not eat against a fire |
| `waterIsNearEnoughIfTheyGetThereAlive` | Water counts only if the health lasts for the way there |

### DugEdgeTest

What to dig when the edge of the lava is too high to climb.

| Test | What it checks |
|---|---|
| `aWallIsDugForTheWholeBody` | In a high wall, the 2 blocks above the height of the lava |
| `anEdgeOneBlockTooHighIsLowered` | Only the block that is there |
| `whatIsDugSoonerGoesFirst` | A place farther away where the blocks take less time |
| `whatHasToStayIsAWall` | Not where a block has to stay |
| `aLowCeilingIsDugOverTheEdge` | Also the block over the player's head, where they climb |
| `aCeilingRightAboveTheLavaIsDugOnTheWay` | And one that is right above the lava on the way |
| `whoeverIsAtTheBottomDigsAboveTheSurface` | From the bottom it is the same, after coming up |
| `nothingElseIsRoom` | What is lower or higher stays as it is, and so do lava and what is not loaded |

### EscapeTriesTest

When a player who is in lava looks for a way out.

| Test | What it checks |
|---|---|
| `whoeverGetsIntoLavaLooksAtOnce` | Looks at once after getting into it |
| `withoutAWayTheyLookAgainAfterAWhile` | When there is no way, they look again only after the wait |
| `whoeverIsStillInLavaAfterTryingWaitsFromThenOn` | After trying in vain, the wait begins when that is over |
| `bobbingUpDoesNotEndTheWait` | One who bobs up into the air and falls back goes on waiting |
| `whoeverWasOutLooksAtOnce` | One who stood outside and gets into lava again looks at once |
| `whoeverGotOutByThemselvesLooksAtOnceToo` | So does one who fell back in right after getting out, even from the air |

### SplashTest

What a player who falls does with a bucket of water, and when.

| Test | What it checks |
|---|---|
| `doesNothingWhenTheFallDoesNotHurt` | A fall that does not hurt is left alone |
| `getsReadyUntilTheGroundIsWithinReach` | They take the bucket in hand, and pour as soon as a click puts the water there |
| `takesTheWaterBackOnceTheyAreInIt` | They wait until they are down, take the water back, and are done when it is gone |
| `givesUpWaterThatStaysThere` | After 20 tries the water stays there |
| `triesAsOftenWithTheNextWater` | After the next fall they have 20 tries again |
| `countsTheTriesAlsoWhenTheWaterIsGoneInBetween` | When the server puts the water back each time, it is over after 20 tries, too |

## Eating (`core/eating`)

### EatRulesTest

What the player may eat or drink now, and what the reply says about its effects.

| Test | What it checks |
|---|---|
| `aHungryPlayerEatsWhatIsAskedFor` | What is asked for is taken, not something else |
| `aPlayerWhoIsNotHungryCannotEat` | Most food is refused when the player is not hungry |
| `someThingsCanBeHadAnyTime` | What can be eaten any time is not |
| `whatIsNotCarriedCannotBeEaten` | It is refused, and the reason names each thing to eat or drink once |
| `whatIsHarmfulIsNotOffered` | The reason does not name what would be refused; with nothing else, the hint is to get something first |
| `whatIsNoFoodCannotBeEaten` | What is nothing to eat or drink is refused; the hint depends on whether the player carries something that is |
| `whatCanDoHarmIsRefused` | What can give a harmful effect is refused, and the reason names the effect |
| `hungerIsWorthIt` | What can only give hunger may be eaten |
| `hungerIsNotNamedAsTheHarm` | With other harmful effects, the reason names only those |
| `whatTeleportsIsRefused` | What teleports the player is refused |
| `whatHidesItsEffectIsRefused` | What does not show its effect is refused |
| `ofSeveralKindsOneMustBeNamed` | With several kinds of an item it asks which one, without the harmful ones |
| `oneOfSeveralKindsCanBeNamed` | The kind that is named is taken |
| `theOnlyKindThatIsNotHarmfulNeedNotBeNamed` | With only one kind that is not harmful, that one is taken |
| `tellsTheEffectsThatCame` | The new effects in a fixed order, each with its seconds, also when another one lasts longer |
| `anEffectCountsAgainWhenItIsLongerOrStronger` | An effect that the player had already is told when it is longer or stronger now |
| `tellsNothingWhenNoEffectCame` | Without a new effect there is nothing to tell |

### HealRulesTest

What a player who burns eats or drinks to live.

| Test | What it checks |
|---|---|
| `whoeverWillLiveEatsWhatFillsMost` | One with enough health eats the food with the most saturation |
| `whoeverWillLiveKeepsWhatIsGoodForMore` | They keep golden apples and potions, also when they live only because health comes back |
| `whoeverWouldDieHasWhatIsJustEnough` | Of what is enough, the one that gives the least |
| `whatComesBackByItselfIsNotWhatARemedyGives` | The health that comes back anyway does not make a potion enough that is not |
| `somethingOrdinaryGoesFirstIfItIsEnough` | Beef before a golden apple if it saves them, too |
| `ifNothingIsEnoughWhatGivesMostGoesFirst` | Otherwise what gives the most; food that does not make them full gives nothing yet |
| `foodThatDoesNotMakeThemFullIsBetterThanNothing` | But without anything else they eat that |
| `anEffectThatTheyHaveDoesNotCountTwice` | No second golden apple while the first one works; another effect that the player has does not matter |
| `inLavaTheyDrinkWhatKeepsItFromHurting` | In lava a potion of fire resistance, or else an enchanted golden apple, unless it works already |
| `whatIsHarmfulOrCannotBeEatenIsNotForLavaEither` | But not when it is harmful or cannot be eaten at any time |
| `whatDoesNotHelpStaysInTheInventory` | Not what is harmful, does nothing for the health, or cannot be eaten now |

### EatProgressTest

What to do in each tick while the player eats, from what the last tick brought.

| Test | What it checks |
|---|---|
| `theKeyIsHeldUntilItIsEaten` | Press the key, hold it, and let go when the server has said that it is eaten |
| `theRestOfTheAnswerIsWaitedFor` | It is done only after the ticks in which the effects arrive |
| `whatTheServerGivesBackIsNotEaten` | It is not eaten when the player has as much as before in the end |
| `whatWasEatenBeforeTheFirstBiteDoesNotCount` | Something that was eaten before the first bite does not count |
| `thePlayerMaySeemToStopForAMoment` | It goes on when it hears only a moment later that it is eaten |
| `aPlayerWhoStopsEndsIt` | It ends when the player no longer eats |
| `aPlayerWhoCannotStartEndsIt` | It ends when the player cannot start for too long |
| `aServerThatDoesNotConfirmItEndsIt` | It ends when the server does not confirm it |
| `knowsWhetherItIsEaten` | It says that it is eaten from the tick on in which the server has said so |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## Sleeping (`core/sleeping`)

### SleepRulesTest

What a click on a bed brings, and what the replies say about it.

| Test | What it checks |
|---|---|
| `tellsThatThePlayerHasSleptAndWhatTheBedIsNow` | After the night a bed is the spawn; a straw bed is not, and is gone |
| `byDayItOnlySetsTheSpawn` | By day it says that the player did not sleep, but that the spawn is set |
| `byDayABedThatSetsNoSpawnIsOfNoUse` | By day a straw bed is refused, and the hint says when to sleep |
| `wakingUpAtNightIsNoSleep` | Waking up before the morning is an error, which also tells what the bed is now |
| `whatEndsItSaysWhatTheBedIsNow` | An attack or the like after the player lay down also tells what the bed is now, and right after the click what it may be |
| `saysThatOthersKeepTheNight` | The reason when the night does not pass |
| `saysThatTheNightNeverPassesInThisWorld` | The reason in a world in which nobody can sleep through the night |
| `wakingUpAtTheSameTimeMeansThatTheNightNeverPasses` | The same reason when the player wakes up and it is no later than before |
| `namesTheMonsters` | The monsters that are near are listed, and that the spawn is set |
| `monstersThatAreGoneAreNoReasonAnyMore` | When they are gone by then, the hint says to sleep again |
| `namesWhatIsAboveTheBed` | The block that leaves no room above the bed is named, as long as it is there |
| `aBedForSomebodyElseIsRefused` | A bed in which somebody sleeps is refused |
| `aBedTooFarAwayIsRefused` | A bed that is too far away to lie down in is refused |
| `aBedThatExplodesIsRefused` | A bed is refused where beds explode |
| `aStrawBedBreaksWhereOthersExplode` | A straw bed is refused there, too, because it breaks |
| `whereNobodyKnowsWhatABedDoesItIsRefusedAsWell` | In a dimension of another mod the reason says only that it may explode or break |

### SleepProgressTest

What to do in each tick from the click on the bed until the player is awake.

| Test | What it checks |
|---|---|
| `thePlayerClicksOnTheBedAndSleepsUntilTheyAreAwake` | Click, wait for the server, wait in bed, and end when the player is awake |
| `theReplyWaitsUntilTheNewTimeOfDayIsKnown` | It ends one tick after the player wakes up, so that the events tell of the morning |
| `remembersThatThePlayerHasLainInBed` | It is known that the player has lain in bed, also when they are up again |
| `aRefusalEndsIt` | It ends when the server does not let the player sleep |
| `aNightThatDoesNotPassEndsIt` | It ends after 10 seconds in bed |
| `whereTheNightAlwaysStaysThePlayerGetsUpAsSoonAsTheyLie` | When the server says that the night never passes, it ends once the player lies in bed |
| `aPlayerWhoCannotClickEndsIt` | It ends when the player cannot click for too long |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer the click |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## Respawning (`core/respawning`)

### RespawnProgressTest

What happens from tick to tick until a dead player can go on.

| Test | What it checks |
|---|---|
| `theServerIsAskedOnceAndTheWorldLoadsBeforeThePlayerGoesOn` | Ask the server once, wait until the player is alive, then until the world has loaded |
| `nobodyIsAskedWhenThePlayerIsAliveAlready` | A player who came back by themselves meanwhile is done at once |
| `aServerThatDoesNotAnswerEndsIt` | It ends after 5 seconds without an answer |
| `dyingAgainWhileTheWorldLoadsEndsIt` | It ends at once when the player dies again before the world has loaded |
| `aWorldThatDoesNotLoadEndsIt` | It ends when the world around the living player does not load within 31 seconds |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### DeathCauseTest

How the key of the message of the death screen becomes the word that the AI is told.

| Test | What it checks |
|---|---|
| `theKeyOfTheMessageIsShortened` | Only the damage is left of the key, such as `lava` |
| `itIsWrittenLikeAnId` | Capital letters become small ones after `_` |
| `itIsTheSameWhoeverWasInvolvedAndWithWhatever` | The endings for somebody involved, for an item with a name and for an exploding bed are left out |
| `everyFallIsAFall` | It is `fall` from any height, from whatever, and whoever helped |
| `anotherMessageDoesNotSayWhatItWas` | There is no word for no key, for a key that is not of a death, and for one with a space, which a reply cannot hold |
| `theKillerIsKept` | The killer is told as it was given |

### DeathNewsTest

When the AI is told of a death that `respawn` has not told of.

| Test | What it checks |
|---|---|
| `aDeathIsToldOnce` | There is one line with the cause, the killer and the place, and none the next time |
| `itIsAlsoToldWithoutACause` | A death without a cause is told with only the place |
| `onlyTheLastOfSeveralIsTold` | After two deaths there is only the line of the second |
| `nothingIsToldOnceItIsForgotten` | There is no line once `respawn` has told of it or the player has left the world |

## Going through portals (`core/portal`)

### PortalProgressTest

What happens from tick to tick once a player has got into a portal.

| Test | What it checks |
|---|---|
| `theWorldOnTheOtherSideLoadsBeforeThePlayerGoesOn` | Wait until the player is on the other side, then until the world there has loaded |
| `leavingThePortalOnThisSideEndsIt` | It ends at once when the player is not in the portal any more |
| `aPortalThatTakesNobodyAwayEndsIt` | It ends when the portal has not taken the player away within 30 seconds |
| `aWorldThatDoesNotLoadEndsIt` | It ends when the world on the other side does not load within 31 seconds |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
| `aWayThatTakesTooLongEndsSoThatTheRestFitsIntoTheLongestCall` | The way to the portal ends in time for the rest to fit into the longest call; with a short way the call takes no longer than both |

## Notes (`core/notes`, `notes`)

### NotesTest

What the AI can write down, and how it is told again.

| Test | What it checks |
|---|---|
| `eachNoteHasALineInTheOrderOfTheNames` | How many there are, then one line for each; without any there is only the first line |
| `theSameNameReplacesTheText` | There is only one note of a name |
| `withoutATextTheNoteIsGone` | The others stay, and what was read before does not change |
| `aTextCannotPassForAnotherPartOfTheReply` | A text with quotes, line breaks and what looks like another note and an event stays one line between quotes |
| `aNameHasOnlySmallLettersDigitsAndUnderscores` | Capitals, spaces, dots, slashes, line breaks and other letters are refused, so a name can be no path |
| `aLongNameIsRefused` | 32 characters are fine, 33 are not |
| `aLongTextIsRefused` | 500 characters are fine, also letters that take two in Java, and 501 are not; several spaces count as one |
| `aTextThatShowsNothingIsRefused` | One of only characters that cannot be seen |
| `allNotesTogetherAreLimitedByTheLengthOfTheReply` | A reply of 8000 characters is fine, 8001 are not; one note can still be replaced or removed then |
| `whatIsNotThereCannotBeRemoved` | Removing a note that does not exist is refused |
| `thereAreNotesOnlyInAWorldThatCanBeToldFromOthers` | Outside a world and on a server that the game does not know there are none, each with its reason |

### ServerKeyTest

How a world on a server is known again.

| Test | What it checks |
|---|---|
| `theSameWorldHasTheSameKeyAfterARestart` | The key of a LAN world, a Realm and a server, letter by letter |
| `anotherWorldHasAnotherKey` | Another player, world, port or address gives another one, and so does the same text of another kind |
| `capitalLettersInAnAddressDoNotCount` | The same address in capitals has the same key |
| `aKeyCanBeTheNameOfAFolderWhateverIsInTheName` | It has only small letters, digits and `-`, and at most 43 of them, also with slashes, `..`, Chinese or 300 letters in the name |

### NotesNewsTest

When the AI hears that there are notes.

| Test | What it checks |
|---|---|
| `theNotesOfAWorldAreToldOnce` | How many there are, and only once |
| `aWorldWithoutNotesIsNoNews` | Nothing is told when there are none |
| `notesThatCannotBeReadAreTold` | Then it says so instead of how many, once |
| `whatTheAiHasReadIsNotTold` | Nothing is told after `read_notes` |
| `anAiThatConnectsLaterIsToldToo` | It is told once more, although the one before it has read them |
| `outsideAWorldNothingIsTold` | Neither before the first world nor after leaving one, also when it was not told yet |
| `eachWorldIsToldByItself` | After leaving a world and entering one it is told again |
| `theGameDoesNotWaitWhileTheNotesAreCounted` | The client thread can go on while the file is read |

### NotebookTest

Reading and writing the file with the notes, in a real folder.

| Test | What it checks |
|---|---|
| `withoutAFileThereAreNoNotesAndNothingIsWritten` | Reading, and removing what is not there, make no file |
| `whatIsWrittenIsThereAfterARestart` | Another notebook reads the same, with signs and Chinese; there is only the one file, and a person can read it |
| `theReplyHasWhatWasThereBefore` | Replacing and removing tell the old text |
| `theNotesAreCounted` | None without a file, and no number when the file is damaged or cannot be read |
| `whatIsRefusedChangesNothing` | A bad name and a text that is too long leave the file as it is, and make no other |
| `asManyNotesAsAllowedCanBeReadAgain` | A file that is as large as it can get is not taken for a damaged one |
| `aDamagedFileIsToldAndLeftAlone` | Half a file, one with more after its end, an empty one, other JSON, the same name twice, a comment, one that is too large, no text, and names and texts against the rules: each with its reason. Reading and removing do not change it |
| `writingKeepsACopyOfADamagedFile` | The old file is copied under the next free name, which the reply tells; not when the note itself is refused |
| `whatACrashLeftUnfinishedIsNotRead` | A half-written new file changes nothing, and the next note replaces it |
| `whenItCannotBeWrittenTheOldNotesStay` | The error says so, and the notes from before can be read |
| `whenItCannotBeReadNothingIsWritten` | Every call gives the error, which does not tell where the folder is on this computer |
| `aWorldThatIsGoneIsNotMadeAnew` | The folder of a world that was deleted is not created again |
| `eachWorldOnAServerHasAFileOfItsOwnInTheFolderOfTheGame` | Two worlds do not share their notes, nor with a save folder in the same place; reading makes no folder |
| `theUserIsToldWhereADamagedFileOfAServerIs` | The hint has the way from the folder of the game, and the copy is next to the file |
| `notesWrittenAtTheSameTimeAreAllKept` | 20 calls at once write 20 notes |

### BuildingMemoryTest

The unfinished building of a world and its file, in a real folder.

| Test | What it checks |
|---|---|
| `withoutAFileNothingIsRememberedAndNothingIsWritten` | Going on, forgetting and finishing make no file |
| `whatIsUnfinishedIsThereAfterARestart` | Another one reads the same; there is only the one file, and a person can read it |
| `helperBlocksThatAreStillThereAreKeptWithIt` | Each with its place and its id, also when no block is missing; a file without any has none |
| `whatIsFinishedIsNoLongerRemembered` | The file is gone |
| `soIsOneThatIsFoundFinished` | When the world has all its blocks, by whatever they have come there; not when some are missing or nobody knows |
| `soIsOneWhoseDesignWasChangedBeforeItWasFinished` | With a window and a doorway more |
| `finishingSomethingElseLeavesItRemembered` | Also when that stands inside of it, such as furniture |
| `aChangedDesignInTheSamePlaceReplacesIt` | The later design is remembered |
| `ofADesignThatLeavesSomeOfItOutTheReplySaysWhatIsForgotten` | Furniture in place of the house around it; not when the same design comes again |
| `oneInAnotherPlaceIsNotRememberedInstead` | The one before stays, and the reply says so |
| `forgettingTellsWhatItWas` | The reply has its place and design, and the file is gone |
| `aDamagedFileIsToldAndLeftAlone` | Half a file, an empty one, one that is too large, names that are missing, unknown or there twice, values of another kind, and a dimension, blocks or numbers against the rules: each with its reason |
| `theNextBuildingReplacesADamagedFileThatIsKept` | The old file is copied, and the reply names the copy; not when there is nothing to remember |
| `forgettingKeepsACopyOfADamagedFile` | The copy stays, and the file is gone |
| `whenItCannotBeWrittenTheReplySaysSo` | The reply stays a success with `remembered=false`, and the one before can be read |
| `whenItCannotBeReadTheAnswerSaysSo` | Going on and forgetting give the error, which does not tell where the folder is on this computer |
| `onAnUnknownServerNothingIsRemembered` | The reply says why |
| `whetherOneWillBeRememberedIsKnownBefore` | Not when another one is remembered, or on an unknown server |
| `eachWorldOnAServerHasABuildingOfItsOwn` | The file is next to the notes of that world |
| `ofSeveralAtTheSameTimeOneIsRemembered` | Of 20 calls at once in different places, one is remembered and the others hear that they are not |

## Signs and books (`core/writing`)

### ReadTargetTest

What the AI can ask to read.

| Test | What it checks |
|---|---|
| `aWholePositionIsAPlaceAndNoneIsABook` | With x, y and z it is a place, without any of them a book that is carried |
| `aPartOfAPositionIsRefused` | Without one of x, y and z |
| `aBookIsOnlyChosenAmongThoseCarried` | A position and a book together are refused |
| `pagesBeginWithOne` | The first page is 1, also when none is named; 0 is refused |

### ReadingTest

How texts on signs and in books are told.

| Test | What it checks |
|---|---|
| `aSignHasALineForEachSide` | Its id, position, whether it is waxed, and the lines of each side, joined without the empty ones |
| `aTextCannotPassForAnotherPartOfTheReply` | On a sign, on a page, in a title and as the name of an author, a text with quotes, line breaks and what looks like another side, an event and an error stays in its place |
| `norCanOneThatEndsWithABackslash` | On a sign, and on a page of which the rest is cut off, it becomes `/`, so that the quotes end there |
| `aBookHasALineForEachPage` | With title and author when it is signed, and from the page on that the AI wants |
| `aBookWithoutPagesIsNoError` | It has no lines; asking for its second page is refused |
| `aPageThatIsNotThereIsRefused` | The reason says how many pages there are |
| `aLongBookIsToldInParts` | 8000 characters in one reply are fine, also letters that take two in Java; `next_page` says where to go on |
| `aPageThatIsTooLongIsCutAndSaysSo` | One of 8001 characters has `cut=true` |
| `theOnlyBookIsReadWithoutSayingWhich` | It is read at once, and so is one that the AI names |
| `severalBooksAreListed` | One line for each, with its title or the 60 characters that it begins with |
| `aBookThatIsNotCarriedIsRefused` | Without any book, and with a number below or above those there are |

### WriteOrderTest

What the AI can ask to write.

| Test | What it checks |
|---|---|
| `theSideIsFrontOrBackOrLeftOut` | Any other side is refused |
| `aSignNeedsATextAndHasNoTitle` | Without a text, and with a title |
| `aBookNeedsATextOrATitleAndHasNoSide` | One of the two is enough |
| `aTitleThatNoPlayerCanTypeIsRefused` | 15 characters are fine, 16 are not |
| `whereItIsComesFirst` | A part of a position is refused before anything else |
| `lineBreaksAndTabsAreAsTheGameTakesThem` | Every kind of line break becomes the same one, and a tab becomes a space; in a title a line break does, too |
| `aCharacterThatTheGameDoesNotAllowIsRefused` | Such as the one that begins a color, in a text and in a title |

### LinesTest

How a text is put on the four lines of a sign.

| Test | What it checks |
|---|---|
| `eachLineOfTheTextIsOneOfTheSign` | Also an empty one; spaces at both ends go, and the rest stays empty |
| `aLineThatIsTooWideGoesOnAfterASpace` | One that just fits stays whole |
| `aWordThatIsTooWideIsBroken` | Never in the middle of a letter that takes two characters in Java |
| `aLetterThatIsWiderThanTheSignStillGetsALine` | So that it ends |
| `moreThanFourLinesAreRefused` | Those of the text and those that it is broken into; the reason says how many there are, and how much fits |
| `aLineThatTheServerDoesNotTakeIsRefused` | More than 384 characters, however narrow they are |

### SignRulesTest

Whether the player can write on a sign, and what the replies say.

| Test | What it checks |
|---|---|
| `theSideIsTheOneThatThePlayerStandsBefore` | When the AI names none; naming that one is fine, too |
| `theOtherSideIsOutOfReach` | The reason says in which direction to go |
| `aSignOnAWallHasOnlyAFront` | From behind it is out of reach, and its back is refused |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | Without `replace` it is refused |
| `aTextThatIsThereAlreadyIsNotWrittenAgain` | `already=true`, also on a waxed sign and on the other side |
| `nobodyWritesOnAWaxedSign` | Also not with `replace` |
| `whatOnlyCommandsMakeStays` | Also with `replace` |
| `theReplyTellsWhatTheServerHas` | `altered=true` when it is not what the AI wanted |

### PagesTest

How a text is put on the pages of a book.

| Test | What it checks |
|---|---|
| `aShortTextIsOnePage` | With an empty line in it |
| `theTextGoesOnWhereThePageIsFull` | A text that just fills a page stays on it |
| `emptyLinesAtTheTopAndAtTheBottomAreLeftOut` | Also where one page ends and the next begins |
| `threeDashesBeginAPage` | Only when nothing else is in the line; two such lines in a row make no empty page |
| `aTextWithoutAnythingIsRefused` | Only such lines and empty ones |
| `aBookHasAHundredPages` | One more is refused, and the reason says how many there are |
| `aPageThatTheServerDoesNotTakeIsRefused` | More than 1024 characters, however narrow they are |

### BookRulesTest

Which book is written in, and what the replies say.

| Test | What it checks |
|---|---|
| `aBlankBookIsTakenFirst` | Wherever it is, also one that only has empty pages, and also with `replace` |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | Without `replace` it is refused, also when the AI says which book |
| `theAiSaysWhichOfSeveralItMeans` | With two that have a text it has to; a number that there is not is refused |
| `nobodyWritesInASignedBook` | Also not with `replace`; without a `writable_book` the AI hears how to get one |
| `aBookIsSignedAsItIs` | The one with a text, not a blank one |
| `whatIsThereAlreadyIsNotWrittenAgain` | `already=true` for a book with this text and title; not when the AI names another book, or when only the title is new |
| `onlyTheBookThatWasChosenIsWrittenIn` | When another book, or none, is in its place by then, it is refused |
| `itIsWrittenOnceTheServerHasAnotherBookThere` | A signed book counts only when it is to be signed, and then also with the text that it had |
| `theReplyTellsWhatTheServerHas` | `altered=true` when it is not what the AI wanted |

### SignProgressTest

Writing on a sign, tick by tick.

| Test | What it checks |
|---|---|
| `theTextIsWrittenOnceTheScreenIsOpen` | Click, wait, write, wait for the server, done |
| `anotherTextBeforeItIsWrittenIsNotTheOwnOne` | A change before that does not count |
| `somethingStaysInTheWay` | It gives up after 3 seconds without a click |
| `theServerAnswersWithoutOpeningTheScreen` | It gives up a second after the answer |
| `theServerDoesNotAnswerTheClick` | It gives up after 5 seconds |
| `theServerDoesNotConfirmTheTextAndThatIsTheLongest` | It gives up 5 seconds after writing, and never takes longer than it says |

## Observation (`core/observe`)

### CompassTest

The names of directions.

| Test | What it checks |
|---|---|
| `namesTheEightPointsWithNorthAsMinusZ` | All eight points, with north as -z and east as +x |
| `picksTheNearestPoint` | A direction between two points gets the nearer one |
| `noHorizontalLengthIsHere` | Straight above or below is `here` |

### CoordsTest

How positions are written.

| Test | What it checks |
|---|---|
| `roundsDownLikeBlockPositions` | Positions round down to the block, also below zero |

### DayTimeTest

The parts of the day.

| Test | What it checks |
|---|---|
| `eachPartFollowsTheOneBefore` | Each part begins on its first tick, and the tick before still belongs to the one before |
| `aNewDayGoesOnWithDay` | It stays `day` when the count of the ticks begins anew |
| `laterDaysAreLikeTheFirst` | The clock goes on counting after the first day |
| `countsTheDaysThatAreOver` | A day is over with its last tick |
| `isWrittenInSmallLetters` | Replies have `dusk`, not `DUSK` |

### KindIdsTest

The kinds that the AI looks for, of blocks or of mobs, and the reply.

| Test | What it checks |
|---|---|
| `idsAreSeparatedByCommas` | Spaces, `minecraft:` and a comma at the end do not matter |
| `anIdOfAnotherModKeepsItsNamespace` | `other:stone` is not `stone` |
| `whatIsNamedTwiceCountsOnce` | The same id with and without `minecraft:` is one kind |
| `asManyAsAllowedAreFine` | 8 kinds are not refused |
| `moreAreRefused` | 9 are |
| `whatIsMissingComesLast` | The reply ends with the kinds of which there are none |
| `nothingIsSaidOfWhatIsMissingWhenAllAreThere` | That line is left out when there is something of each kind |

### MobIdsTest

Which kinds of mobs the AI can look for.

| Test | What it checks |
|---|---|
| `mobsAreFine` | Slimes and cows are not refused |
| `noneIsRefused` | A list without any id is |
| `tooManyAreRefused` | So are 9 kinds |
| `whatIsNoMobIsNamed` | One id without a mob is enough to refuse, and the reason has all of them; the hint tells how to find another player |

### BlockIdsTest

Which kinds of blocks the AI can look for.

| Test | What it checks |
|---|---|
| `blocksAreFine` | 8 kinds of blocks are not refused |
| `moreAreRefused` | 9 are |
| `noneIsRefused` | So is a list without any id |
| `whatIsNoBlockIsNamed` | One id without a block is enough to refuse, and the reason has all of them |
| `airIsRefused` | Air is refused, whatever else is named |

### BoxTest

The box that the AI wants to look into.

| Test | What it checks |
|---|---|
| `theCornersComeInAnyOrder` | In each direction either corner can be the lower one |
| `bothCornersBelongToIt` | From -1 to 1 are three blocks |
| `asManyBlocksAsAllowedAreFine` | 1000 blocks are not refused, as a cube or in a row |
| `moreAreRefusedWithTheLimit` | 1100 are, and the reason has the sides and the limit |
| `theLargestThatCanBeAskedForIsRefused` | So is the box between the lowest and the highest numbers there are, although its blocks are too many to count |
| `itsPlacesGoFromTheBottomUp` | Layer by layer from the bottom up, there from north to south, and there from west to east |
| `theLastPlaceThatCanBeAskedForIsOnlyOne` | At the highest number there is, going through the places comes to an end |
| `severalStandInOneText` | Several boxes are written with `;` between them |
| `twoOverlapWhenTheyHaveAPlaceInCommon` | Two that share a corner or one inside the other overlap, and two side by side do not |
| `theBoxAroundTwoHasBothInIt` | The smallest one, also when one is inside the other |
| `aBoxCanBeMoved` | East, up and south |
| `noNumberOfAMovedBoxBecomesTooLargeToBeReadAgain` | 99,999,999 is the largest in each direction, and very large numbers do not turn into small ones |

### BlockKindTest

How a block with its state is written.

| Test | What it checks |
|---|---|
| `aBlockWithoutPropertiesIsItsId` | Stone is `stone` |
| `whatIsNotAsUsualIsTold` | An open door that faces east is `oak_door[facing=east,open=true]` |
| `whatIsAsUsualIsLeftOut` | One like the default is `oak_door` |
| `theDistanceOfLeavesIsNotTold` | Leaves near a log and far from it are the same |

### AreaListTest

The lines about which block is where.

| Test | What it checks |
|---|---|
| `ofAirOnlyTheNumberIsTold` | A box of air has no lines |
| `aSingleBlockHasNoNumber` | One block has only its position |
| `equalNeighborsAreJoinedInAllDirections` | A box of stone is a single range, also below zero |
| `whatDoesNotFitIntoOneBoxTakesMore` | Stone around a hole or a block of dirt is told in several boxes |
| `noPlaceIsToldTwice` | Where two bars cross, the place belongs to only one of them |
| `aBoxGrowsUpOnlyAsAWhole` | A layer with a hole is not joined with the one below |
| `kindsComeInTheOrderFromTheBottomUp` | The lowest kind comes first, and one that comes again higher up has one line |
| `whatIsUnknownIsNoAirAndComesLast` | What is not loaded or outside the world does not count as air, and its lines come after the blocks |
| `theLongestReplyWithTwoKindsIsWhatTheLimitSays` | 1000 blocks without equal neighbors, far away from the middle of the world, take about 18,000 characters |
| `placesInAnyOrderAreJoined` | Single places, in whatever order, are joined into boxes from the bottom up; none are none |

### AreaReaderTest

Reading the same lines, as the AI writes them to say what goes where.

| Test | What it checks |
|---|---|
| `anEntryIsABlockAndItsPlaces` | An id with a range in each direction and a single place |
| `whatInspectAreaAnswersCanBeReadAsItIs` | The lines of a reply are read as they are told, with `-`, `n=` and states |
| `anyWhiteSpaceIsBetweenTheWords` | Entries can be in one line, or the words of one in several |
| `whatDoesNoHarmIsPassedOver` | A dash, `n=`, `minecraft:` and a `;` too many, also one that stands alone; the name of another mod stays |
| `bracketsHoldHowABlockStands` | A state is read as in commands, also with spaces and a line break in it |
| `aRangeGoesInEitherDirection` | From high to low is the same as from low to high |
| `openIsNoBlock` | `open` is told apart from a block |
| `thePlacesOfAnEntryComeOneByOne` | Box by box, and each from the bottom up |
| `aTextWithoutABlockIsRefused` | Nothing, white space, only a dash and only `;` |
| `placesWithoutABlockAreRefused` | An `at=` at the beginning, or a second one behind the same block |
| `aBlockWithoutPlacesIsRefused` | A block at the end, before another block or before something other than `at=`; it is named |
| `positionsWithSpacesInBetweenAreRefused` | A position that stands alone is named, with the space on either side of the `;`, and the hint says to write all of them in one word |
| `whatIsNoPositionIsRefused` | Too few or too many numbers, fractions, dashes instead of `..`, `~`, numbers too large for the world, and an `at=` with nothing; the position is named |
| `whatIsNotWrittenLikeABlockIsRefused` | Capitals, broken brackets, other keys, commas, quotes and other letters; the word is named |
| `anIdHasNothingThatALineIsMadeOf` | Small letters, digits, `_`, `.`, `:`, `/` and `-` make an id; spaces, line breaks, brackets, quotes and `;` do not |
| `airIsRefusedAndTheHintNamesOpen` | The hint says how to leave places out, and which tools take away |
| `asManyPlacesAsAllowedCanBeRead` | 32,768 places in all lines together, those of `open` included |
| `moreAreRefusedBeforeTheyAreLookedAt` | One more is refused, and so are boxes with more places than can be counted |
| `aLongTextIsReadInOneGo` | 20,000 positions and a word of half a million letters |
| `aRefusalSaysWhichLineItIsAbout` | The line of the word, or of the block that has no places; 0 when it is about all lines, or when nothing is wrong |

### NearbyListTest

The lines about what is near.

| Test | What it checks |
|---|---|
| `nothingGivesNoLines` | Nothing near gives no lines |
| `oneLinePerKindWithTheNearestFirst` | Two pigs share one line with the count, the nearer one and the position of the other; a single cow has neither count nor others |
| `aPileCountsAsManyAsItHolds` | Piles of 20 and 3 torches make 23; a single pile of 7 coal has the count, but no others |
| `nearerKindsComeFirst` | A nearer kind is listed before a farther one |
| `heightCountsInTheDistance` | A mob 6 blocks above is farther than one 3 blocks beside |
| `sameDistanceGoesByName` | Kinds at the same distance go by name |
| `ofAKindOnlyTheNearestFewAreListed` | Of 7 logs, the 6 nearest have a position, nearest first, and all are counted |
| `aKindOfWhichThereIsNoneHasNoLine` | A kind that was looked for in vain is left out |
| `theFirstOfTwoAtTheSameDistanceComesFirst` | Things of a kind at the same distance stay in their order |

### ConditionTest

What is told of the player only when there is something to tell.

| Test | What it checks |
|---|---|
| `fullAirAndNoExperienceAreNotTold` | Neither is mentioned |
| `airIsToldInSecondsThatAreCertain` | One tick less than 15 seconds are `14s`, and less than one second is `0s` |
| `belowNothingThereIsNoAirLeft` | Vanilla counts to -20, which is `0s` as well |
| `experienceIsToldWithWhatTheNextLevelNeeds` | `level=12 xp=14/31` |
| `eitherALevelOrAPointIsExperience` | A level without points is told, and so are points before the first level |

### EffectTest

How the effects on the player are written.

| Test | What it checks |
|---|---|
| `whatIsLeftIsToldInWholeSeconds` | 1800 ticks are `90s`, and fractions of a second are rounded |
| `whatDoesNotEndLastsForever` | One without an end is `forever` |
| `eachHasALineByItsId` | In the order of the ids, whatever order they come in |
| `onlyAStrongerOneHasALevel` | Speed II has `level=2`, Speed I none |

### ItemListTest

The lines about what the player carries.

| Test | What it checks |
|---|---|
| `stacksOfAKindShareALineInTheOrderOfTheFirst` | Two stacks are counted together, and a single item has no count |
| `itemsThatWoreOutDifferentlyHaveTheirOwnLines` | Pickaxes with the same uses left share a line; another one has its own |
| `whatIsInHandCountsWithTheInventory` | A stack in hand and one in the inventory are one line, marked as in hand |
| `theOffHandAndWornItemsHaveTheirOwnLines` | They are marked, and not counted with the same item in the inventory |
| `detailsComeAfterWhatIsLeftOfIt` | An enchanted bow with a name: the enchantments in the order of their ids, then the name, then where it is |
| `itemsWithOtherDetailsHaveTheirOwnLines` | Potions of the same kind share a line; one of another kind or with a name has its own |
| `aNameIsOnlyAWord` | A name with a line break and `worn=true` in it stays within its value |

### DurabilityTest

When something that wears out is kept for a repair.

| Test | What it checks |
|---|---|
| `whatIsPreciousOrEnchantedIsToBeRepairedBeforeItBreaks` | With few uses left it is kept; with one more it is not |
| `anythingElseIsUsedUntilItBreaks` | Few uses left do not matter for ordinary things |

### WearNewsTest

When the AI hears that something it uses is about to break.

| Test | What it checks |
|---|---|
| `whatIsAboutToBreakIsToldEachTimeItGetsLess` | It is told with few uses left, not again while they stay the same, and again when there are fewer |
| `onlyWhatIsLeftNowIsTold` | What came in between is left out |
| `afterARepairItIsToldAgain` | More uses are no news, but fewer than that are |
| `aShieldIsInTheOffHand` | A shield is marked with `offhand=true` |
| `eachItemHasItsOwnLine` | What is in hand and what is worn each have a line, marked as such |
| `whatIsPutAwayIsNotToldUntilItIsUsedAgain` | Nothing is told without it, nor when it comes back as it was |
| `whatDoesNotWearOutIsNoNews` | Something without uses is not told |
| `anotherWorldBeginsAnew` | After leaving the world nothing is left to tell, and what was told may be told again |

### RoomNewsTest

When the AI hears that the inventory has no empty slot any more.

| Test | What it checks |
|---|---|
| `theLastEmptySlotIsToldOnce` | Not while one is left, and only once when it is gone |
| `itIsToldAgainAfterThereHasBeenRoom` | One empty slot in between is enough |
| `whatHasPassedByThenIsNotTold` | Nothing is told when there is an empty slot again |
| `anInventoryThatWasFullFromTheStartIsNoNews` | Without an empty slot before, there is nothing to tell |
| `anotherWorldBeginsAnew` | After leaving the world, an empty slot there does not count any more |

### WearWarningTest

When the player is warned that something is about to break.

| Test | What it checks |
|---|---|
| `whatIsAboutToBreakIsToldOnce` | It is told with 10 uses left, and not again with fewer, nor when it was put away in between |
| `afterARepairItIsToldAgain` | After it had more than 10 uses it is told again |
| `eachItemIsToldByItself` | A second item is told although the first one was |
| `whatThePlayerWouldNotSeeIsToldLater` | While the HUD line has no room for it nothing is told, and it is told once there is; a repair meanwhile counts |
| `anotherWorldBeginsAnew` | After leaving the world, what was told is told again |
| `whatDoesNotWearOutIsNotTold` | Something without uses is not told |

### FreezeNewsTest

When the AI hears that the world stands still after `/tick freeze`.

| Test | What it checks |
|---|---|
| `theBeginningAndTheEndAreToldOnce` | One line when it stops, with what does nothing then, and one when it goes on |
| `whatHasPassedByThenIsNotTold` | Nothing is told when it goes on again by the next answer |
| `anAiThatConnectsHearsOfItToo` | A new AI is told, because it knows nothing of it |
| `anotherWorldBeginsAnew` | Nothing is told of the world that the player has left |

### SkyNewsTest

What has changed in the sky since the last answer.

| Test | What it checks |
|---|---|
| `theFirstAnswerHasNoNews` | There is nothing to compare with at first |
| `aChangeIsToldOnce` | A new time or weather is told once, and not again |
| `timeAndWeatherHaveALineEach` | When both change, each has a line |
| `onlyWhatItIsLikeNowIsTold` | What came in between is left out, and what has changed back is not told |
| `whatChangedInAnotherDimensionIsToldOnTheWayBack` | No news without a sky; back under it, it is compared with the last answer there |
| `anotherWorldBeginsWithoutNews` | After leaving the world there is nothing to compare with |

## Replies and pause (`core/result`, `core/control`)

### KvTest

How `key=value` pairs are written.

| Test | What it checks |
|---|---|
| `plainValuesAreWrittenAsIs` | Simple text and whole numbers are written as they are |
| `nullValuesAreSkipped` | A key without a value is left out |
| `wholeNumbersDropTheFractionAndOthersKeepOneDigit` | 20.0 becomes `20` and 19.34 becomes `19.3`; very large numbers keep `.0` |
| `textWithSpacesStandsBetweenQuotes` | Quotes and line breaks in it cannot end it |

### SectionTest

| Test | What it checks |
|---|---|
| `eachThingGetsALineBelowTheHead` | A list is its first line and one line for each thing |

### ForeignTextTest

How text that somebody else wrote, such as the name of an item, gets into a reply.

| Test | What it checks |
|---|---|
| `spacesBecomeOneUnderscore` | Several spaces are one `_`, and those at the ends are left out |
| `lettersOfEveryScriptStay` | Chinese, accents and the marks of Hindi stay as they are |
| `nothingLooksLikeAnotherPartOfTheReply` | Line breaks, `=`, `\|`, `;` and `:` become `_` |
| `whatCannotBeSeenIsNotPassedOn` | So do characters without a width, those that turn the direction of writing around, and halves of characters |
| `neitherAreLettersAndAccentsThatShowNothing` | Blank letters, and accents in which a text can be hidden, become `_`; a name of only these is `_` |
| `nothingThatUnicodeSaysToIgnoreIsPassedOn` | The same for every character that Unicode calls ignorable |
| `aNameOfWhichNothingCanBeWrittenIsStillOne` | One of only signs or spaces is `_` |
| `aLongTextIsCut` | After 50 characters, and never within one |
| `aTextThatIsQuotedKeepsItsSigns` | Text that stands between quotes keeps its signs and spaces, except those at the ends |
| `aTextThatIsQuotedIsOneLineAndCannotEndTheQuotes` | Every kind of line break, tabs and several spaces become one space, and `"` becomes `'` |
| `norCanWhatLooksLikeQuotes` | Everything that Unicode calls easy to confuse with `"` becomes `'`, but for a letter of Yiddish; so do low and Chinese quotation marks |
| `norCanABackslashAtTheEndMakeThemAPartOfTheText` | Backslashes at the end, and those that Unicode calls the same, become one `/`; all others stay |
| `aTextThatIsQuotedHidesNothing` | What cannot be seen is left out, also every character that Unicode calls ignorable |

### ToolResultTest

The text of a success or an error.

| Test | What it checks |
|---|---|
| `okCarriesTheTextAndNoCode` | A success has its text and no error code |
| `errorUsesTheCodesDefaultHint` | An error ends with the usual hint of its code |
| `errorWithoutDefaultHintHasNoHint` | A code without a usual hint adds none |
| `explicitHintReplacesTheDefaultAndBlankRemovesIt` | A given hint is used instead; a blank one leaves the hint out |
| `errorIsAlwaysOneLine` | Line breaks in the reason or hint become spaces |
| `anErrorKeepsItsReasonToBeSaidInOtherWords` | The reason can be read by itself, in one line and without the hint; a success has none |
| `anErrorCanTellMore` | More can be said at the end of a reason, before the hint; a success stays as it is |
| `theNextStepOfAnErrorCanBeSaidInOtherWords` | The hint can be read by itself, also the usual one of the code; without one, and for a success, there is none |
| `errorNeedsAReason` | An error without a reason is refused |

### CountTest

Which numbers the AI may give for a `count` and the like.

| Test | What it checks |
|---|---|
| `anyNumberFromOneToTheMostIsFine` | 1 and the largest one are not refused |
| `nothingHasToBeSaid` | It may be left out |
| `anyOtherIsRefusedWithTheRange` | 0 and one more than the largest are refused, and the reason names the argument and the range |
| `withoutAMostOnlyLessThanOneIsRefused` | Where nothing limits it, any number from 1 on will do |

### WaitLimitsTest

How long a call may take.

| Test | What it checks |
|---|---|
| `theAiWaitsLongerThanTheLongestCallTakes` | The launch script has the AI wait longer than the 140 seconds that a call may take, with 3 to come down first and 10 for a busy game |
| `aCallStaysInFrontForAsLongAsTheAiWaits` | The launch script has Claude Code put a call into the background only after the time for which the AI waits for it |

### ClickProgressTest

What to do in each tick while a click changes a block, as when one is placed, from what the last tick brought.

| Test | What it checks |
|---|---|
| `aBlockHasChangedOnceTheServerConfirmsIt` | Try to click until it works, then wait for the server; done only once the server has answered |
| `laterChangesDoNotDelayTheConfirmation` | Only the click has to be answered, not later changes |
| `aBlockThatCannotBeClickedEndsIt` | It ends when no click is possible for too long |
| `aChangeTheServerTakesBackIsNone` | A change that is gone when the server answers does not count |
| `aServerMayTakeTheChangeBackBeforeTheNextTick` | The same when the server has answered before the next tick |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer |
| `anEarlyEndTellsOfAClickWithoutAnAnswer` | When something ends the action early, the reply tells of a click that the server has not answered yet |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### InventoryProgressTest

What to do in each tick while items are moved in the inventory, such as by `equip` and `drop`, from what the last tick brought.

| Test | What it checks |
|---|---|
| `itIsDoneOnceTheServerHasMovedTheItems` | Ask the server at once, then wait until it has moved the items |
| `nothingIsMovedWhileTheScreenIsOpen` | It waits while the player has a screen open |
| `aScreenThatOpensAfterwardsDoesNotMatter` | Once the server has been asked, a screen does not hold it up |
| `aScreenThatStaysOpenEndsIt` | It ends when a screen is open for too long |
| `aServerThatDoesNotMoveThemEndsIt` | It ends when the server does not move the items |
| `onceTheServerHasBeenAskedItMayBeDone` | When it is stopped, the reason says that the items may have moved, but only once the server has been asked |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### StationProgressTest

What to do in each tick during a visit to a block with a screen, such as a furnace, from what the last tick brought.

| Test | What it checks |
|---|---|
| `theItemsAreMovedOnceTheBlockIsOpen` | Click on it, wait until it is open and a tick more, then move the items |
| `theServerGetsATickMoreThanItTookToOpenTheBlock` | It waits that long for the server to put them back |
| `theBlockWorksForAsLongAsItNeeds` | What the block does with the items takes as long as it takes, and only then it waits for the server to put them back |
| `aScreenThatIsClosedWhileTheBlockWorksEndsIt` | It ends when the screen closes while the block still works |
| `whatTheServerPutsBackIsNotDone` | It ends when they are back |
| `aScreenThatIsClosedTooEarlyEndsIt` | It ends when the screen closes too early |
| `somethingInTheWayEndsIt` | It ends when something is in the way for too long |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not open the block |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

### AnswerTest

Waiting for what the server tells when it was asked for something in a block with a screen, such as an anvil.

| Test | What it checks |
|---|---|
| `theNumbersGetATickMoreThanTheItems` | It waits a tick after the first sign of an answer, because the cost comes after the items |
| `aServerThatDoesNotAnswerIsNotWaitedForAnyLonger` | It ends after 5 seconds without an answer |
| `anAnswerInTheLastTickStillCounts` | The slowest answer that counts ends exactly at the most ticks it says it can take |

### LateScreenTest

How long the screen of a block or a mob is still expected after the action that clicked on it is over.

| Test | What it checks |
|---|---|
| `itIsClosedHoweverLateTheServerAnswers` | As long as the server has not answered the click, a screen that opens is closed |
| `itIsClosedWhenItOpensALittleAfterTheAnswer` | The same for a second after the answer |
| `aSecondAfterTheAnswerNoneIsExpected` | After that second it is over |
| `whatOpensAfterTheNextClickStaysOpen` | When the player has clicked again since the answer, the next screen is for that click |
| `aNextClickBeforeTheAnswerChangesNothing` | When they clicked again before it, the screen that comes with the answer is closed all the same |
| `afterAClickThatIsNeverAnsweredItIsClosedForFiveSeconds` | The server never answers a click on a mob; a screen that opens within five seconds is closed |
| `fiveSecondsAfterAClickThatIsNeverAnsweredNoneIsExpected` | After these five seconds it is over |
| `whatOpensAfterTheClickThatFollowsOneThatIsNeverAnsweredStaysOpen` | When the player has clicked on a mob again, the next screen is for that click |

### AfloatTest

When a player presses jump by themselves in water.

| Test | What it checks |
|---|---|
| `whoeverSwimsPressesJump` | At the surface, below it, and on the bottom with the head under water |
| `whoeverHasTheHeadOutOnTheirFeetDoesNot` | Not in shallow water with the head out |
| `onLandNobodyDoes` | Not on land |
| `whoeverRidesOrFliesDoesNot` | Not in a boat, on an animal or while flying |

### ControlTest

Which tools may run, which one ran last, and whether the AI plays.

| Test | What it checks |
|---|---|
| `everyToolRunsUntilPaused` | Every tool may run before the player pauses |
| `pausedAllowsOnlyStatus` | While paused only `get_status` runs; others get the `PAUSED` error |
| `resumingAllowsEverythingAgain` | After resuming, every tool may run again |
| `theAiPlaysAfterACallUnlessItIsPaused` | After a call it plays, but not while the player has paused it |
| `remembersTheLastToolThatRan` | The last tool is the latest one that ran, also while paused |
| `refusedCallsAreNotTheLastTool` | A refused call does not become the last tool |

### HandoffTest

Handing work to the client thread and waiting for it.

| Test | What it checks |
|---|---|
| `answersWhatTheTaskReturns` | The caller gets what the task returns |
| `throwsWhatTheTaskThrows` | The caller gets the exception of the task itself |
| `aTaskThatDidNotStartInTimeNeverRuns` | After a timeout, a task that was still waiting does nothing when its turn comes |
| `aTaskThatStartedInTimeIsWaitedFor` | A task that takes longer than the timeout is still answered once it has started |

### HudLineTest

The HUD text.

| Test | What it checks |
|---|---|
| `offWhenTheServerDidNotStart` | It says that the AI is off when the server is not running, even while paused |
| `nothingWhileTheAiDoesNotPlay` | No text before the first call, nor 30 seconds after the last one |
| `showsTheLastToolWhileTheAiThinks` | What the last tool does, while no action runs |
| `showsWhatThePlayerDoes` | What the running action does, instead of the tool |
| `whatHasJustHappenedComesBeforeWhatThePlayerDoes` | A failure or warning replaces the action and the last tool, but not a fight, and is not shown while the AI does not play |
| `aNoticeHasRoomOnlyWhenTheLineShowsIt` | There is room for a failure or warning exactly when the line shows it: while the AI plays, but not in a fight or a pause |
| `aNoticeFromRightBeforeAFightIsSeenAfterIt` | A fight and a pause do not use up its 4 seconds |
| `pausedNamesTheKeyToResume` | While paused, the key that resumes |
| `aFightNamesTheMobsAndTheKeyToStop` | While the player fights back by themselves, the mobs and the key that stops it |
| `pausedComesBeforeAFight` | It says that the AI is paused also when a fight has not ended yet |

### NoticeTest

The failure or warning that the HUD shows for a moment.

| Test | What it checks |
|---|---|
| `itIsShownForFourSeconds` | It is there for 4 seconds, and gone after them |
| `onlyTheLastOneIsShownAndForItsWholeTime` | A new one replaces the one before and gets its own 4 seconds |
| `aFailureNamesTheToolAndTheKindOfError` | What the tool was to do, and the kind of error |
| `whatTheLineTellsByItselfIsLeftOut` | A pause, an attack and lava are no failures to show |

### PlayingTest

Whether the AI is playing, also while it thinks.

| Test | What it checks |
|---|---|
| `theAiIsNotThereBeforeItsFirstCall` | It does not play before its first call |
| `aCallCountsBeforeTheNextTick` | It is there from the call on, also before the next game tick |
| `afterACallItMayThinkForAWhile` | It still plays for 30 seconds after a call |
| `theTimeBeginsWhenTheActionEnds` | That time begins when the action of the call ends |
| `aCallThatIsRefusedDoesNotCount` | A call that is refused because of the pause does not count |

### ReflexNewsTest

What the AI is told of what the player does by themselves, here of fights that it did not begin.

| Test | What it checks |
|---|---|
| `withoutAnAttackNothingIsToldOrRefused` | Without an attack there is no news, and actions can start |
| `duringAFightNoActionStarts` | During a fight every action is refused, and the reason names the mobs |
| `aFightThatGoesOnIsToldEachTime` | A fight that is not over is told again each time |
| `afterAFightNoActionStartsUntilTheAiHasBeenTold` | After it, actions are refused until the news has been told, once |
| `aSecondFightIsToldWithTheFirst` | How the last fight went is told together with one that goes on |
| `theWayOutOfLavaIsToldInTheSameWay` | Getting out of lava is told and refused like a fight, with its own error |
| `whatIsNotFoughtDoesNotKeepTheAiFromGoingOn` | A mob that the player does not fight is told, but nothing is refused |
| `withoutAFightNobodyWaits` | Without a fight, waiting for its end is over at once |
| `whoeverWaitsGoesOnWhenTheFightIsOver` | During one it lasts until the fight is over, and then the outcome is there to be told |
| `lavaDuringAFightKeepsTheAiWaitingUntilThePlayerIsOut` | When lava ends the fight, it lasts until the player is out. The end of the fight is told at once, and actions are refused because of the lava |
| `whoeverWaitsGoesOnAfterTheLongestTime` | It lasts no longer than the longest time, also when the fight goes on |
| `whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft` | It ends when the AI cancels the call, or the player leaves the world |
| `anotherWorldBeginsAnew` | After leaving the world, nothing of it is told or refused |

## Texts for the player (`core/hud`)

### HudTextTest

The language files, which have every text that the player sees.

| Test | What it checks |
|---|---|
| `everyLanguageHasTheSameTextsAsEnglish` | No text is missing in a language, and none is left over |
| `theirTextsHaveTheSamePlaces` | Each text has as many places for names and numbers as the English one, in whatever order |
| `thereIsATextForEverythingThatTheLineSays` | Each text of the HUD line is in the files, and no other |
| `thereIsATextForEveryToolAndNoOther` | The same for the tools that the mod has |
| `thereIsATextForEveryErrorThatIsShown` | The same for the errors, but for a pause, an attack and lava |
| `severalThingsAreListed` | One thing stands alone, and more are listed in their order |

## MCP server (`mcp`)

### ToolRegistryTest

Registering tools and running them.

| Test | What it checks |
|---|---|
| `pausedRefusesWithoutRunningTheHandler` | While paused the tool does not run at all |
| `listsToolsInRegistrationOrder` | Tools are listed in the order they were registered |
| `theClientIsToldWhatAToolTakesAndWhetherItOnlyReads` | The whole entry of a tool that only reads and of one that replaces something: name, description, arguments and hints |
| `rejectsBadOrDuplicateNames` | A name used twice, or with capitals and dashes, is refused |
| `rejectsADescriptionThatTheClientWouldCutOff` | A description of 4,096 characters is taken, one that is longer is refused |
| `callPassesTheArguments` | The tool gets its arguments |
| `anArgumentThatTheToolDoesNotKnowIsRefusedWithoutRunningTheHandler` | `cout` instead of `count`: the reason names it and those that there are, and the tool does not run |
| `badArgumentsAreInvalidArguments` | A bad argument becomes `INVALID_ARGUMENT` |
| `thePlayerIsToldOfAFailureUnlessTheAiCancelledTheCall` | An error is shown to the player, but neither a success nor the error of a call that the AI cancelled |
| `newsWaitsForASuccessAndEndsIt` | An error has no events; the next success ends with them, and the one after has none |
| `newsWaitsWhenNobodyReadsTheSuccess` | A success of a call that the AI has cancelled has no events; the next success ends with them |
| `timeoutsBecomeTimeoutErrors` | A timeout becomes `TIMEOUT`, with its message or a standard one |
| `otherExceptionsBecomeInternalErrors` | Any other exception becomes `INTERNAL` with its type |

### ArgsTest

Reading tool arguments.

| Test | What it checks |
|---|---|
| `readsWholeNumbers` | Whole numbers are read, also when written as `2.0` |
| `refusesWhatIsNotAWholeNumber` | 2.5, text, numbers too large and objects are refused |
| `namesTheMissingArgument` | A missing or null argument is named in the message |
| `readsText` | Text is read without the spaces around it |
| `refusesWhatIsNotAText` | Numbers, objects and blank text are refused, and a missing or null argument is named |
| `readsTextsSeparatedByCommas` | Texts between commas are read without the spaces around them and each once; none when the argument is missing |
| `refusesACommaWithNothingBesideIt` | A comma at either end, or two with nothing in between, are refused |
| `readsYesOrNo` | `true` and `false` are read; null reads as `false` |
| `refusesWhatIsNeitherYesNorNo` | Numbers, text and objects are refused |
| `anOptionalArgumentMayBeLeftOut` | An optional argument that is missing reads as null, or as `false` for yes or no |
| `schemaRequiresEveryPropertyThatIsNotOptional` | Every property of a schema is required, except those named as optional |

### McpServerTest

The HTTP and JSON-RPC side, over real local connections.

| Test | What it checks |
|---|---|
| `rejectsMissingOrWrongToken` | 401 without a token, with a wrong one, or with one not sent as Bearer |
| `rejectsForeignOrigins` | 403 for other sites, also `localhost.evil.example`; `localhost`, `127.0.0.1` and `[::1]` are accepted |
| `initializeDescribesTheServer` | The reply to `initialize` has the server name and version, and says the tool list does not change |
| `unknownOrMissingProtocolFallsBackToTheNewest` | An unknown or missing protocol version gets the newest one |
| `malformedRequestsAreClientErrors` | 400 for broken JSON, batches and fields of the wrong type; 413 for a body over 1 MiB |
| `requestsNeedTheCurrentSession` | 400 without a session; a new `initialize` replaces the old session, which then gets 404 |
| `theProtocolVersionHeaderMustBeSupported` | Every supported version in the `MCP-Protocol-Version` header is accepted; another one gets 400 |
| `deleteEndsTheSession` | DELETE ends the session it names and no other |
| `getIsNotAllowed` | GET gets 405 and the methods that are allowed |
| `notificationsAndClientResponsesAreAccepted` | Messages that need no answer get 202 |
| `repliesAreJsonRpcWithTheIdOfTheRequest` | The empty result of `ping` and the error -32601 for an unknown method both carry the JSON-RPC version, the id of the request and the JSON content type |
| `listsAndCallsTools` | Tools are listed and called with their arguments; the reply is text, and a failed tool is marked as an error |
| `badToolCallsAreJsonRpcErrors` | Calling an unknown tool, or giving no tool name, is a JSON-RPC error |
| `aBugInTheServerIsAnswered` | A bug while a call is answered gives 500 and error -32603 instead of no reply |
| `aLongCallDoesNotBlockOthers` | While one call is running, another one is answered |
| `cancellingStopsTheCallWithThatIdOnly` | A cancellation reaches the running call with that id; one with an unknown id is ignored |
| `aCallWithTheIdOfARunningOneIsRefused` | A second call with the id of a running one gets error -32600; the first can still be cancelled, and its id is free once it is over |
| `anAiThatConnectsHearsOfTheNotes` | After each `initialize`, the first success ends with the event about notes, and the second one does not |
| `aNewSessionStopsTheCallsOfTheOldOne` | A new `initialize` cancels a call that is still running |
| `aNewSessionStopsACallThatIsJustStarting` | A call that passed the session check just before a new `initialize` is cancelled as well |
| `endingTheSessionStopsItsCalls` | DELETE cancels a call that is still running |
| `otherComputersCannotConnect` | Connecting through this computer's address in its network fails; skipped when it is in no network |
| `startsOnTheNextFreePortAndOnlyOnce` | When the port is taken it uses a later one; starting twice is refused |
| `failsWhenEveryPortIsTaken` | Starting fails when every port left to try is taken |
| `tokensAreLongAndRandom` | A short or missing token is refused; new tokens have 64 characters and differ |
| `closeStopsTheServer` | After closing, connections are refused |

### RuntimeFileTest

`runtime.json`, which tells the AI side how to connect.

| Test | What it checks |
|---|---|
| `writesPortTokenAndUrlReadableOnlyByTheOwner` | The file holds the port, token, URL and process id, and only its owner can read it |
| `deleteOnlyRemovesTheFileItStillOwns` | A file with another token or from another process is left alone |
| `deleteIgnoresMissingOrBrokenFiles` | A missing or unreadable file is no error, and a broken one stays |
| `homeComesOnlyFromTheSystemProperty` | The folder is the one set by `wayfarer.home`; without it there is none |

## Designer (`designer/tests`)

Run `python3 -B -m unittest discover -s designer/tests -t designer` from the checkout root.

| Test | What it checks |
|---|---|
| `test_school` | Generates all school files and verifies the section count, placement count and project descriptions |
| `test_comment_reader` | Reads comments, annotated headings and single sections and rejects skipped numbers |
| `test_translation` | Translates every block and opening to a new origin, including manual water locations, and compares single and bulk exports |
| `test_hole_survives_compression` | Preserves a door opening when packing and unpacking ranges |
| `test_unsupported` | Rejects disconnected blocks in a section |
| `test_plants_need_soil` | Rejects a flower on planks and accepts one on moss |
| `test_cactus_stands_alone_on_sand` | Accepts a cactus with a flower on sand, and rejects one on stone, one beside a block and sand over nothing |
| `test_lamps_stand_on_a_whole_block` | Accepts a lantern, a candle and a pressure plate on planks and rejects them on a slab |
| `test_text_of_signs_travels_in_comments` | The texts of signs are written in front of a section and read back, and the blocks are the same with them |
| `test_changed_text_of_a_sign_is_stale` | A design file whose text of a sign differs from the source is rejected |
| `test_signs_fit_and_hang_on_a_wall` | Rejects a sign without a wall, in a block, without a text, with an empty or too wide line or with five lines |
| `test_signs_are_in_nobodys_way` | A way that leads through signs counts as open |
| `test_what_lies_in_containers_travels_in_comments` | What lies in containers is written in front of a section and read back, with names and closed slots, and an incomplete slot is rejected |
| `test_changed_contents_of_a_container_are_stale` | A design file whose container holds something else than in the source is rejected |
| `test_contents_fit_into_the_container` | Rejects contents without a container, without a slot, in a slot that the container does not have or twice in one, stacks of 0 or 65, and closed slots outside a crafter |
| `test_redstone_needs_a_floor_or_a_wall` | Rejects wire, torches, repeaters and comparators on a slab, and torches and buttons without a wall behind them |
| `test_bed_head` | Reserves the second half of a bed across sections |
| `test_opening` | Protects reserved door openings from other blocks |
| `test_bad_directions_and_ranges` | Rejects missing directions, air, inverted ranges and repeated cells |
| `test_multiple_projects` | Discovers two themes, generates and draws each, and keeps their files separate |
| `test_generation_failure_keeps_prior_files` | A failed generation leaves the previous files intact |
| `test_city_delivery` | Regenerates the city, checks the bounds in three axes, project descriptions and section spans, and parses the six SVG sheets |
| `test_needle_gap_and_streets` | Follows the continuous street around the fold and checks the gap between the spires, cabin beds, mezzanines and summit marker |
| `test_checkpoint_sequence` | Checks all three checkpoints for the tested layout, independent lamp support, two plates and a reserved door installed last |
| `test_dry_watercourse` | Checks the manual water rows and the channel bed, drop clearance, banks and end wall, then rechecks walking with water blocking the channel |
| `test_unseated_plate` | Rejects a stone pressure plate with side contact and no floor |
| `test_rooms_are_not_copies` | Every kind of room appears once in the main building, the class buildings, the clubs, science, arts and the residences, and no two homerooms share one side of a floor |
| `test_homerooms_differ_in_their_furniture` | Any two of the twelve homerooms differ in at least half of their blocks |
| `test_bedrooms_differ_in_their_furniture` | Any two of the bedrooms in the residences differ in at least half of their blocks |
| `test_rooms_of_clubs_science_and_arts_differ_in_their_furniture` | Any two rooms of the clubs, science and arts buildings differ in at least half of their blocks |
| `test_rooms_of_the_main_building_differ_in_their_furniture` | Any two rooms of the main building differ in at least half of their blocks |
| `test_empty_sides_lie_above_a_hall` | An empty side of a floor in the teaching buildings lies above a single room that fills the same side |
| `test_sides_of_the_main_building_are_full` | The rooms on each side of a floor of the main building fill its four bays, and an empty side lies above a hall that fills them |
| `test_beds_are_free_above` | Every bedroom has a bed, and nothing stands above either half of it |
| `test_floors_of_the_library_differ` | Any two floors of the library differ in at least half of their blocks |
| `test_models_in_the_exhibition_differ` | Any two models in the exhibition hall differ in at least half of their blocks |
| `test_every_room_has_a_sign_on_its_floor` | Every room of the main building, the class buildings, the clubs, science, arts and the residences has a sign with its name on its floor, and so has every balcony of a high hall |
| `test_marked_places_have_a_sign_with_their_name` | Every marked place in the library, the exhibition hall and the greenhouse has a sign with its name on its floor |
| `test_buildings_have_their_name_on_both_sides` | Every building has its name in the north and in the south, the baseball field in the south, and gardens, paths and bridges have no sign |
| `test_settings` | The save carries the name, the version, the start of the player and flat ground of 128 layers |
| `test_ground_continues_below_the_design` | Grass, dirt, stone and bedrock lie below the floor of a design in the save, and air above it |
| `test_states_of_furniture` | A bed gets its head, leaves stay without a trunk, and a chest is listed with its position |
| `test_sign_has_its_text_in_the_middle` | A sign in the save is waxed and has its two lines between two empty ones |
| `test_containers_hold_what_the_design_says` | A hopper in the save holds its items with their name and waits a second, and a crafter has its closed slots |
| `test_redstone_wakes_with_the_chunk` | Torches are unlit in the save, and torches and comparators get a tick when the game loads them |
| `test_project_chooses_survival` | A project gets creative mode and peaceful, or survival mode and normal difficulty |
| `test_game_completes_shapes_and_water` | The save asks the game to complete fences, stairs, redstone wire and water, and nothing else |
| `test_double_doors_open_from_the_middle` | Two doors side by side get their hinges on the outside in all four directions, on both halves |
| `test_numbers_do_not_cross_words` | Packs block numbers of 5 bits so that none crosses a word of 64 bits |
| `test_player_starts_outside_the_entrance` | The player starts in front of the entrance and looks at it, whichever side it is on |
| `test_version_comes_from_the_checkout` | Reads the version from the game that gradle.properties names, and says what to run when it is missing |
