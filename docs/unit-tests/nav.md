# Walking (`core/nav`)

## CellTest

Which blocks can be stood on, walked through, or have to be avoided.

| Test | What it checks |
|---|---|
| `fullBlocksAreSolidAndEmptyOnesOpen` | Stone is solid; air and short grass are open |
| `partialBlocksWithAFlatTopAreFloors` | A slab is a floor half a block high |
| `farmlandIsAFloorOfItsOwn` | Farmland is told apart from other floors |
| `liquidsAndBlocksWithoutAFlatTopAreAvoided` | A chest and a waterlogged slab are avoided; water, also with a plant in it, and a bubble column are told apart from them |
| `waterInABlockWithAFullTopStaysBelowTheFeet` | Mangrove roots with water in them are solid; an open shulker box, which is higher than its block, stays avoided |
| `whatNobodyGetsThroughOrOntoAnyLowerClosesAsFull` | Full blocks, closed trapdoors in the upper half of their block and hoppers close a way as much as a full block; slabs, stairs, water, doors and air do not |
| `aFloorIsNoDeeperThanAStep` | Full blocks, slabs, stairs and farmland are floors that one gets up from without a jump; thinner ones, air and what does harm are not |
| `aClosedTrapdoorIsAFloorWithAHinge` | A closed trapdoor is a floor that is told apart from others, such as full blocks and stairs |
| `aWaterfallIsWaterToo` | Whoever is in a waterfall swims, and nobody walks through it |
| `blocksHigherThanOneAreAvoided` | An open shulker box, higher than its block, is avoided |
| `hazardsAreAvoidedWhateverTheirShape` | End gateways, which have no shape, and brittle ice, which is a full block, are both avoided |
| `whatAPlayerWalksOutOfIsToldApartFromWhatIsAlwaysAvoided` | A nether portal and a cobweb are told apart from other blocks to avoid |
| `aNetherPortalIsRoomOnTheWayIntoOne` | For a player who is to get into a nether portal, its blocks are open |
| `anEndPortalIsAFloorBetweenItsFramesOnTheWayIntoOne` | For a player who is to get into an end portal, it is a floor, and the frames around it are solid |
| `everythingElseIsTheSameOnTheWayIntoAPortal` | The other kind of portal and lava stay what they are |
| `whoeverIsInLavaSwimsInIt` | For a player in lava, lava is like water, and nothing else changes |
| `whatHurtsIsHarmfulWhateverItsShape` | Lava, fire and magma blocks are told apart from blocks that are only avoided |
| `whoPutsOutFiresIsToldOfThemAndStillAvoidsThem` | Fire and soul fire are told apart for who puts them out, but a campfire is not; until then they hurt, and on a route they are room for the body |
| `aMagmaBlockIsAHotFloorForWhoSneaks` | For who sneaks, a magma block is a full block to stand on that burns, and no floor to keep in a tunnel; nothing else changes |
| `whatIsClimbedIsRoomAndScaffoldingAFloorAsWell` | A ladder, vines and scaffolding are room for the body, and scaffolding is a floor on top; without anything below it, it is that alone |

## GridTest

Where the feet are, and what room the body needs there.

| Test | What it checks |
|---|---|
| `theFeetAreAboveAFullBlockButInsideAPartialOne` | On a full block the feet are in the block above it, on a slab in the slab itself |
| `aPartialBlockNeedsRoomForTheWholeBodyAboveItsTop` | Under the same ceiling there is no room on a slab, but there is on a low block |
| `whoLeansOutOverAnEdgeNeedsRoomThereAndNothingToStandOn` | An edge is where the body has room beside the block and nothing holds it up there |
| `otherBlocksChangeNothingElse` | A world with some blocks exchanged keeps all else: what else hurts, dragon's breath, where a way can end, delays, climbs, how deep the player can fall and whether they have health to spare. Only who has to get back drops no farther than a player can climb |
| `aPlayerInAPortalCanStandInAllOfItButNotInAnother` | Whoever is in a nether portal can stand in all of it and so walk out; another portal stays avoided, and so does this one for whoever is beside it |
| `theWayOutOfAPortalCanLeadThroughItsOtherHalf` | With walls all around but in front of its other half, the way out leads through that one |
| `aPlayerInAFireStandsThereButOthersDoNot` | So can whoever is in a fire; the fire beside it stays avoided |
| `soDoesWhoPutsOutTheFiresInTheWay` | The same holds for who puts out fires on the way |
| `onARouteWithoutTheFiresInTheWayThereIsRoomWhereTheyAre` | On a route on which the fires are put out there is room in their places, but not in those of anything else that hurts |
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
| `pushedAgainstAFenceTheWalkStartsBesideIt` | With the middle of the body in the block of a fence, the walk starts on the nearest block beside it that the body is in and that one can stand on; without one it starts where the feet are |
| `inACornerOfTheFenceTheWalkStartsInTheBlockAcross` | In the inner corner of a fence, that block is the one across |
| `besideAFenceTheWalkCanStartOnALowerFloor` | It can be a dirt path, which is a little lower |
| `besideAFloorTheWalkStartsWhereThePlayerSwimsOrHangs` | Beside a block that one can stand on, a player in water or on a ladder starts where they are |
| `inWaterTheWalkStartsWhereThePlayerSwims` | On the bottom and leaping out of the water it starts in the water, on the edge of the shore on that |
| `aBlockHoldsUpAPlayerAboveItOrInsideAPartialOne` | A player held up by a full block or stairs belongs to the block above, on a slab to the slab |
| `aGoalIsHalfABlockOffToo` | The block above a slab as a goal means the slab; a goal without a height stays as it is |
| `onTheWayIntoWaterItsSurfaceIsRoomAndTheRestHoldsThePlayerUp` | For a player who is to get into water, there is room at its surface, and the water below holds them up |
| `whoeverWantsToGetBackGoesNoFurtherDownThanUp` | For whoever has to get back, a step of one block down is possible, and of two is not |
| `whoeverWantsToGetBackLeavesTheWaterWhereTheyCan` | Out of water they go anywhere |
| `onALadderTheWalkStartsWhereThePlayerHangs` | A player on a ladder sets out from there, one whom a block beside it holds up from that block; at its foot and without room for the head nobody hangs |
| `onTheUpperEdgeOfALadderTheWalkStartsOnItsHighestRung` | A player whom only the upper edge of a ladder holds up sets out from its highest rung; on something that nobody climbs they start where they are |
| `aPlaceBurnsWhereItsFloorIsHot` | A place burns when its floor does, but not one beside it, above it or with a slab on it |

## GapTest

What the leaf of a door, or a ladder, leaves free of its block.

| Test | What it checks |
|---|---|
| `withoutADoorAllOfABlockIsFree` | Without a door, all of a block is free |
| `theLeafOfADoorTakesThreeSixteenthsOfItsSide` | The leaf takes 3/16 of the block on its side |
| `onlyTheSideOfTheLeafIsNotOpen` | Every side but the one with the leaf is open |
| `theLeavesOfTwoDoorsTakeBothTheirParts` | Of two leaves, both count, and the middle is that of what is left |
| `aPlaceHasTheGapAtAnyHeightOfTheBody` | A door counts also where only the upper part of the body is beside it |
| `aLadderTakesAsMuchAsADoorAndVinesTakeNothing` | A ladder takes 3/16 of its side, vines and scaffolding nothing |

## MovesTest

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
| `aMoveTellsWhetherItLeadsIntoADoorway` | A move into a doorway is told apart, also into one on soul sand, where the feet are below the door |
| `whoIsNotHurtByFallsDropsAsDeepAsTheyLike` | A drop of 40 blocks is possible for a player whom no fall hurts, but not through a fire on the way |
| `stairsAreTwoHalfStepsFromTheirLowSideOnly` | Half a block up and down on the low side, a whole block from behind |
| `walkingUpAStepCostsNoMoreThanFlatGround` | Half a block up costs the same as a flat step |
| `deeperDropsCostMoreAndEveryMoveCostsAtLeastAFlatStep` | Drops of 1, 2 and 3 cost more and more, and a jump up costs more than a flat step |
| `timesAddUpExactly` | The times of moves add up to the same in any order, without rounding |
| `acrossAHotFloorItTakesAsLongAsSneaking` | A step over a floor that burns takes as long as at 0.3 of the speed, and half of that where only one end is hot |
| `aStepDownFromAHotFloorCountsTheTimeToHeal` | A step down of more than 0.6 blocks from such a floor takes 80 ticks more, one of half a block, up or down onto it does not |
| `whoHasNoHealthToSpareDoesNotStepDownFromAHotFloor` | With little health there is no such step down, but the same from another floor and one on the same height |
| `blocksUnderTheFeetHelpUpAWall` | With one block to place, up a wall of 2; with two, up one of 3; one of 4 is too high |
| `whereAJumpIsEnoughItTakesNoBlock` | Up a single block it stays a jump, at its usual cost |
| `howManyBlocksItTakesDependsOnTheHeightOfTheFeet` | A slab on top of a wall takes a block more only where the jump needs it, and each block costs its time |
| `upAWallThereHasToBeRoomAboveBothPlaces` | No climb under a ceiling on either side, nor into a doorway |
| `underARoofItGoesBothWays` | Beside a roof there is a move under it and one onto it |
| `whereNoBlockCanBePlacedAWallIsOne` | Where no block can be placed, there is no climb |

## FallTest

Which falls straight down are safe when the floor goes away.

| Test | What it checks |
|---|---|
| `lessThanFourBlocksDownIsSafe` | 3.75 blocks are safe, 4 are not |
| `whoCanFallFartherIsHurtFromFartherUp` | A player who can fall 5 blocks unhurt is hurt from 6 on, and not from 4 |
| `costsAHealthForEachBlockBeyondWhatIsSafe` | A fall costs a health for each whole block beyond the first 3 |
| `aFallOntoStairsIsAsDeepAsToTheirLowerHalf` | Onto stairs the lower half counts, 4 blocks down it is refused |
| `withoutAnyFloorItIsTooDeep` | The same reason when there is no floor within that distance |
| `whatIsNotToBeWalkedOnIsNotToBeFallenOnto` | Water, blocks without a flat top, doors, harmful blocks and unloaded ones are refused by name |
| `aFallDestroysCropsButAStepDoesNot` | Farmland is refused, but not when it is at most half a block down |
| `theHighestFloorUnderTheBodyStopsIt` | A body over two blocks stops at the higher floor, and only that one counts |
| `somethingBadBesideTheFloorIsMetButNotWhatIsBelowIt` | Something bad at the height of the floor is refused, and deeper it does not matter |

## BodyTest

The numbers calculated from vanilla physics.

| Test | What it checks |
|---|---|
| `aJumpRisesJustOverOneBlock` | A jump rises 1.2522 blocks, which climbs 1 |
| `aJumpBoostRaisesTheJump` | With Jump Boost I a jump rises 1.836 blocks, with II 2.517 |
| `movesTakeTheTimeVanillaPhysicsGives` | Ticks to walk a block (4.633), climb one (9) and fall 0 to 3 blocks (0, 5, 7, 9) |
| `isLevelWhereAFallTakesOneTickAtMost` | A dirt path is level with grass, soul sand is not |
| `keysPushLessOnIceAndLeastInTheAir` | How much speed the keys add and how much is kept each tick, on ordinary ground, on ice and in the air |

## MotionTest

Where the body is, and where the player comes to rest when no key is pressed.

| Test | What it checks |
|---|---|
| `slidesOnUntilTheSpeedIsGone` | How many blocks it slides, straight and diagonally |
| `comesToRestAsFarAsItSlides` | How far from a place it comes to rest |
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

## KeysTest

Which way the keys to walk lead.

| Test | What it checks |
|---|---|
| `leadWhereThePlayerLooksOrToASideOfIt` | Each key leads ahead, back or to a side of where the player looks |
| `twoTogetherLeadInBetweenAndNoFarther` | Two keys lead in between, and not faster |
| `noneLeadsNowhere` | Without a key there is no way |
| `tellWhichOnesToPress` | Which keys belong to a way |

## GroundTest

What is around a player who walks freely, not from block to block.

| Test | What it checks |
|---|---|
| `isFreeWhereTheyWalkOrFall` | A flat floor and a drop that does not hurt are free |
| `isAClimbWhenTheyHaveToJump` | A block higher is a climb |
| `isAWallWhenItIsTooHighOrThereIsNoRoom` | Two blocks higher, or without room for the body, is a wall |
| `isDangerWhenItHurtsOrIsTooDeep` | Lava and a deep drop are danger |
| `isADropWhereTheFallHurtsAndTheFloorDoesNot` | When falls count by how deep they are, a drop that hurts is told apart from danger, which is lava or water down there, or a fall that costs all of 20 health and more |
| `theEdgeHoldsThemUpUntilAllOfTheBodyIsOverTheDrop` | Whoever goes down such a drop falls only when all of the body is over it |
| `theEdgeHoldsThemUpAboveAStepDownToo` | The same holds for a step down of 1 to 3 blocks |
| `isDangerWhereThereIsNoWayBackUp` | For whoever has to get back, a drop that a jump does not get them up again is danger |
| `isDangerWhereSomethingElseHurts` | Where something hurts that is no block is danger, except for a player who is in it already |
| `isDangerWhereDragonsBreathIsUnlessTheyAreInItAlready` | Dragon's breath is danger, except for a player who is in it already |
| `isAvoidedWhenItDoesNotHurt` | Water and the like are kept away from, although they do not hurt |
| `findsThePlaceBelowOneInTheAir` | For a player in the air, the place below counts |
| `followsTheFeetFromBlockToBlock` | Where the feet are after going on to the next block, unless a wall or a deep drop is there |
| `whoIsThrownFallsOverAnEdgeUnlessAWallStopsThem` | Whether a body that is thrown falls over an edge, unless a wall stops it |
| `whoIsThrownOverAnEdgeRightBesideThemIsOverItAltogether` | Who is thrown over an edge right beside them is over it altogether |
| `whoIsThrownFallsWithAsMuchOfTheBodyAsIsOverIt` | Of a drop beside the way counts as much as the body is over it |
| `whoIsThrownDoesNotCareAboutWhatTheyOnlyAvoid` | Water does not matter to who is thrown, but lava and what is not loaded do |
| `aFallCostsAsMuchAsItIsDeep` | A fall costs a health for each block beyond 3, nothing in water or onto a ladder, and all in lava |
| `whomNoFallHurtsCanBeThrownAnywhere` | It costs nothing in creative mode |
| `whoIsThrownOntoAStepFliesOnFromThere` | Behind a step up they fall from where they were thrown |
| `theBodyTouchesWhatIsWithinHalfItsWidth` | The body touches what is within 0.3 blocks |
| `theBodyRunsIntoWhatIsHigherThanItsFeet` | It runs into a block unless its feet are high enough |
| `theBodyLandsOnTheHighestFloorBelowIt` | It lands on the highest floor below it |
| `dangerIsThePartOfTheBodyOverIt` | Danger is how much of the body is over it |
| `aWayIsClearWithoutAWallOrDangerBesideIt` | A straight way is clear when neither a wall nor danger is in the way of the body |
| `aWayIsClearOverStepsButNotToAnotherFloor` | It is clear over steps, but not to a floor above or below |
| `aWayIsLevelWithoutAStepUpOrDown` | It is level without a step up or down, a wall or danger under the body; a dirt path is no step, soul sand is, and a floor that burns is level, too |
| `aWayIsNotLevelOverWhatIsHardlyHigherAndHardlyLower` | A carpet alone is level with the ground, but not with a dirt path on the same way |
| `aWayIsNotLevelThroughTheCornerOfABlock` | It is not level when only a corner of the body gets into a block |
| `whatTheBodyIsOverNowBelongsToTheWay` | What the body is over at the start counts, also when it is there already |
| `aWayIsOpenWithoutDangerBesideIt` | It is open when it is level, there is no danger beside it either, and no floor that burns is below it |
| `aWayIsOpenOnlyWithTheRoomThatItNeeds` | It is open only when there is as much room on each side as asked for; none is needed behind it or past its end |
| `aWayAtAnAngleHasRoomOnBothSides` | The same on a way at 45 degrees |
| `theLeafOfADoorIsAWallAndTheRestOfItsColumnIsFree` | The body runs into the leaf like into a wall, and into nothing beside it |
| `theLeafIsAWallOnWhicheverSideItIs` | The same for a player in the doorway, with the leaf on each side |
| `aStraightWayLeadsThroughNoDoorway` | A way through or out of a doorway is neither clear nor level nor open; one beside it is |
| `aDoorwayKeepsNobodyOutOfWhatIsUnderIt` | A magma block under a door is danger beside the way |

## StrideTest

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
| `fallsOffAStep` | They fall off a step, and are lower then |
| `letsGoOfTheKeysBeforeADrop` | They let go of the keys before they would slide over a drop |
| `goesDownADropOnlyWhenItMeansTo` | They stop before a drop that hurts unless they mean to go down |
| `tellsWhatAFallCostsThatItCannotAvoid` | When they slide over a drop whatever they do, it says when they land and what that costs |
| `doesNotGoDownIntoWhatHurts` | They do not go down on purpose where lava or no floor is below |
| `tellsOfTheDangerItCannotAvoid` | When they slide into danger whatever they do, it says so |
| `doesNotMindDangerThatIsThereAlready` | Who is in danger already may walk out of it |
| `staysOverADeepDrop` | In the air over a deep drop the danger stays |
| `tellsHowFarAwaySomethingIs` | The distance to a point |

## HotFloorTest

When the player has to sneak because the floor burns.

| Test | What it checks |
|---|---|
| `burnsUnderAnyPartOfTheBody` | It burns as soon as a side of the body is over such a floor, and not right beside it |
| `burnsWhereTheBodyIsInTheNextTick` | It counts where the body gets to in the next tick, too |
| `burnsWhereTheyGetOntoItWithoutAJump` | It counts half a block above or below the feet, but not from a ledge above it or before a wall of it |
| `burnsInTheAirOnceTheyLandWithinTwoTicks` | In the air it counts when the player lands on it within two ticks, and not on the way up |

## GuideTest

Where to walk next on a way, without keeping to the middle of the blocks.

| Test | What it checks |
|---|---|
| `leadsAsFarAheadAsItIsClear` | Straight to the farthest of the next 6 places to which it is clear |
| `doesNotCutACornerThatIsInTheWay` | Not across a corner that is in the way |
| `leadsThroughADoorwayStepByStep` | To the block before a doorway, into it, out of it, and straight on from there |
| `leadsToTheNextPlaceInAnyCase` | At least to the next place |
| `doesNotLookAheadFromHighAboveTheGround` | From high above the ground, only to the next place |
| `aWayOfOnePlaceLeadsThere` | A way of one place leads there |
| `leadsBackOntoTheWayFromWhereTheNextPlaceIsTooFarDown` | Whoever was pushed beside the way, from where only the nearest place can be reached, first goes back to that |
| `looksSoManyStepsAheadOfWhereThePlayerIs` | Of the next steps, as many as the player looks ahead, the farthest one that is straight ahead, or else the next one |

## EdgeTest

How the player gets over the edge of a block and back.

| Test | What it checks |
|---|---|
| `walksOutUntilItComesToRestPastTheEdge` | It walks out, and lets go once the slide is enough to get the eyes past the edge |
| `brakesBeforeItSlidesOffTheEdge` | When it would slide further than the block holds it up, it brakes |
| `walksBackUntilTheWholeBodyIsOnTheBlock` | It walks back until the whole body is on the block, or slides there |
| `isBackOnlyWhenTheWholeBodyIsOnTheBlock` | It is back only once the whole body is there |
| `comesToRestAboutAsFarOutAsItSays` | From wherever it sets out, it comes to rest at most 0.035 blocks from where a body past the edge is taken to be |

## CloserTest

How the player gets as close to something as the block where they stand allows.

| Test | What it checks |
|---|---|
| `theClosestIsWhereTheWholeBodyIsStillInThePlace` | The closest point is where the body still fits into the block, or right in front of the thing |
| `looksTowardTheClosestPointAndNotTowardTheThingItself` | It looks toward that point, which can be another way than toward the thing |
| `letsGoOnceItSlidesThere` | It lets go once the slide is enough to get there |
| `isThereOnlyAtRest` | It is there only when it is close enough and no longer slides |
| `comesToRestAsCloseAsItSaysAndInsideThePlace` | From wherever in the block it sets out, it comes to rest as close as the search for a way counts on, and never leaves the block |

## DangerTest

How bad it is to stand beside something: on one block over a sea of lava, and beside a single column.

| Test | What it checks |
|---|---|
| `whatIsBelowTheGuardsIsNoDanger` | With blocks on all four sides of the floor there is no danger, also not at the corners; without them it counts 10 times |
| `aSideWithoutAGuardIsAsBadAsBefore` | When any one of the four is missing, it counts 10 times |
| `guardsAreTooLowForWhatIsBesideTheBody` | Lava at the height of the feet or of the head counts 10 times all the same, and above the head it does not |
| `guardsAreTooLowForWhatHurtsThatIsNoBlock` | The same for something beside the feet that is no block, such as the head of a dragon |
| `lavaIsAsBadHoweverDeepItIs` | Lava beside the way counts 10 times from right under the feet down to 21 blocks below |
| `aFireOnlyCountsLessForWhoPutsItOutWhenItIsInTheWay` | For who puts it out a fire beside the way or below it counts as a fall that only hurts, for everybody else as lava; under a floor it does not count |
| `aFallCountsByWhatItCosts` | 3 blocks count as no danger, 4 and 22 twice, 23 and the void 10 times |
| `whoeverMayFlyIsHurtByNoFall` | For a player whom no fall hurts 23 blocks are no danger, but the void is |
| `waterEndsAFallWithoutHarm` | A deep drop into water is no danger |
| `whatIsNotToBeWalkedOnIsAFloorToFallOnto` | A fall onto something like a fence counts by its depth, too |
| `whoeverStandsBesideADeepDropIsNotBesideHarm` | On a block over the void a step counts 10 times, but the player may stop there |
| `harmIsWhatOneGetsIntoWithoutADeepFall` | For stopping, lava counts down to 4 blocks below the feet, unless a floor or water is above it |
| `whatHurtsAndIsNoBlockIsHarmToo` | The player does not stop in or beside something that hurts and is no block, such as the head of a dragon |
| `dragonsBreathBesideTheWayIsAsBadAsLava` | A step beside dragon's breath counts as 10, and the player does not stop there |
| `whereASlipKillsIsDeadlyAndToldApartFromWhatHurts` | Beside the void and beside lava a place is deadly, and the words for it differ; beside a drop that only hurts it is not |

## PathFinderTest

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
| `keepsAwayFromWhereSomethingElseHurts` | The route goes around the places beside where something hurts that is no block, such as the head of a dragon |
| `goesAroundDragonsBreathAndKeepsABlockAway` | The route goes around dragon's breath and stays a block away from it |
| `hasNoWayThroughDragonsBreathAlsoWithoutAnotherOne` | There is no way through dragon's breath, also when there is no other one, and the search can tell whether only the breath is in the way |
| `whoeverIsInDragonsBreathGetsOutAndNotIntoTheNextOne` | A player who is in dragon's breath already gets out through it, but not into the next cloud |
| `swimsToAShoreWithoutDragonsBreath` | A player in water swims to the shore without dragon's breath, also when the other one is nearer |
| `walksThroughWhereSomethingElseHurtsWithoutAnotherWay` | It takes a way that is 30 blocks longer instead of one through there, and goes through when there is no other |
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
| `theStepsToAGoalCountTheHeightOnlyWhenItIsNamed` | How many steps are left: those to the sides, or the difference in height when that is more and a height is given |
| `whoeverIsInWaterSwimsToTheShoreFromWhichTheyGetToTheGoal` | From a river it leads to the farther shore when the target is on that side |
| `whoeverIsInAWaterfallGetsUpOrDownItToTheGoal` | From the middle of a waterfall it leads down to a target at the foot, and up to one on top |
| `whoeverStandsDoesNotGoIntoWater` | From a shore there is no route over the river |
| `waterIsNoGoalAndNotTheNearestPlace` | A target in water has the reason that nobody can stand there; without a height, the shore is the nearest place |
| `ashoreIsTheNearestPlaceToStand` | The nearest place to stand, whichever side it is on |
| `ashoreIsThePlaceFromWhichTheyGoOnBestWhenThatIsKnown` | When it is told what is left to do from each place, it is the farther shore if that saves more than the longer swim takes |
| `ashoreIsTheNearestPlaceWhereTheSeaGoesOnTowardTheTarget` | On a sea too wide to search, with the target beyond it, it is the shore behind the player |
| `saysWhenThereIsNoShore` | On a sea without ground, or with none within the search limit, that is a reason of its own |
| `whoLooksForAnyPlaceSetsOutFromTheWaterOnlyWhenThatIsAllowed` | From a river there is a route only for a search that may set out swimming, and from the air for none |
| `whoeverSwimsTakesTheShortestWayPastWhatHurts` | On the way ashore, no detour is made around what hurts beside it |
| `awayIsTheNearestPlaceWithNothingBesideItThatHurts` | From a bank beside lava it is one step away, and from there none. Out of where something hurts that is no block it is two |
| `awayIsNoLongWalk` | On a long causeway over lava there is none near enough |
| `toWaterIsTheNearestPlaceInIt` | From the bank into the river, and nowhere without water |
| `aSearchForMoreThanOnePlaceSetsOutOnlyFromAPlaceToStand` | The search that a fight uses does not begin in water |
| `searchesForAnyPlaceThatWillDo` | A search ends at any place that will do |
| `triesNoMorePlacesThanAllowed` | It gives up after the number of places it was given |
| `searchesOnlyFromAPlaceToStand` | It begins only where the player can stand |
| `aSearchInPartsFindsTheSame` | A search that is made a part at a time ends like one made at once |
| `goesAroundWhatTakesLongerThanTheDetour` | A place that holds the player up is gone through when that takes less time than the way around, and never when it is no way at all |
| `whereOneCannotGoOnFromADoorwayItComesInFromAnotherSide` | When the nearest way into a doorway is one from which nobody goes on, or only slowly, the route comes in from another side |
| `itTurnsRoundBehindADoorwayWhenThatIsTheOnlyWay` | A route leads out of a doorway and back into it when it can go on only then; without room for that there is none |
| `endsOnlyWhereARouteCanEnd` | A place that only leads somewhere else is no target, and not the nearest place either |
| `twoWaysMakeOneUnlessThereIsNone` | Two ways, one after the other, make one; when there is none for one of them, the reason is told |
| `aRouteTellsHowLongItTakes` | The ticks of a route, of two that make one, and 0 without a route |

## WalkerTest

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
| `sneaksWhereTheFloorBurns` | It sneaks from where a side of the body is over a floor that burns until the body is past it, and walks on meanwhile |
| `sneaksOnAHotFloorAlsoWhileItStops` | Braking there, because the walk has to end, it sneaks as well |
| `letsGoOfSneakAtTheEdgeOfAHotFloor` | At the edge of a step down it lets go of sneak, but not for one of half a block |
| `endsAsSoonAsDragonsBreathComesAnywhereOntoTheWay` | Dragon's breath on any step that is left does, not only on the next one |
| `walksOnOutOfDragonsBreathThatComesToWhereItIs` | A player in dragon's breath walks on out of it |

## WalkerStraightTest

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

## WalkerSprintTest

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
| `theWayTellsToWhichStepItSprints` | The way to show tells of a sprint to the step before the one that it heads for, and of none before it sets out and once it walks |
| `theWayTellsOfNoSprintAfterAWalkThatFailed` | It tells of none while it stops because of dragon's breath |
| `touchesNothingAtASprint` | Moved as in vanilla, over random ground with walls, fires and deep holes, of stone and of blue ice, it arrives and its body never gets into any of them |

## WalkerDoorwayTest

How the player gets through a doorway.

| Test | What it checks |
|---|---|
| `goesPastTheLeafInTheMiddleOfWhatIsFree` | Into the doorway and out of it, it faces the middle of what the leaf leaves free |
| `linesUpBeforeItGoesIn` | Where the body would touch the leaf, it goes to the side first |
| `brakesASlideTowardTheLeaf` | It brakes a slide that would end at the leaf, and no slower one |
| `runsIntoNeitherLeafNorFrame` | Moved as in vanilla, from 21 places on one side to 3 on the other, in every direction and with either leaf, it arrives and nothing ever stops it |
| `setsOutInADoorway` | The same from inside the doorway |
| `endsWhenTheDoorIsClosedInItsWay` | When the leaf turns across the way, the walk ends because the blocks changed |

## StepDownTest

Where a player goes first who stands on something that is no floor, such as a fence, or on its edge.

| Test | What it checks |
|---|---|
| `goesToTheNearestPlaceBesideThem` | To the nearest place right beside them |
| `comesDownRightThereFromTheEdgeOfSomething` | When only the edge of a chest, a full block or a fence holds them above a floor, down to that floor |
| `doesNotComeDownIntoWhatHoldsThemUp` | Not into what is no block, such as the shulker that holds them up: then to a place beside it |
| `ratherGoesWhereItIsHigher` | Rather to a higher one, up to a step above the feet |
| `keepsAwayFromDanger` | Rather to one that is not beside what hurts, and never to one that hurts itself |
| `doesNotGoWhereThereIsNoRoomOrItIsTooDeep` | Not into a wall and not more than 3 blocks down |
| `isDownWhenTheyStandThere` | They are down once they stand there on the ground |
| `looksThere` | Which way they look for it |

## BubblesTest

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

## RegionTest

Where a player can walk to.

| Test | What it checks |
|---|---|
| `itHasEveryPlaceThatOneCanWalkTo` | Every place on a floor, but none in a wall or on top of it |
| `theNearestComeFirst` | They come in the order of how long the way takes, the place of the player first |
| `itEndsAfterSoMany` | It says when there are more than were looked at |
| `aDoorwayIsOnePlace` | A doorway counts as one place with its shortest way, although the search comes in from each side |
| `nobodyGetsAnywhereFromWhereNobodyCanStand` | From the middle of the air there are none |

## LastSeenTest

What a player remembers of a world of which only the surroundings are loaded.

| Test | What it checks |
|---|---|
| `whatIsOutOfSightIsAsItWasSeenLast` | What is in sight is as it is now, and what is not as it was the last time |
| `whatNobodyHasSeenIsNotKnown` | What has never been in sight stays unknown |

## WaysTest

Where a player gets to from one place, and from where they get back.

| Test | What it checks |
|---|---|
| `theyLeadToWhatOneCanWalkToAndBack` | On flat ground there and back, but not onto a wall |
| `oneSideOfAWallIsCutFromTheOtherWithoutAGapInIt` | From both sides, whichever is the smaller one; with a gap at the far end it is not |
| `outOfAFieldTheyDoNotLeadBack` | Up from a field onto the block beside it, and from there nobody jumps down onto it |
| `whereTheyLeadFromADoorwayDependsOnTheSideFromWhichOneComesIn` | Through a doorway that is no way from the west to the east they lead only to the west, and do not lead back; with room to turn round beside it they lead to the east as well |
| `nobodyGetsBackIntoADoorwayAsIfTheySetOutThere` | From a start in a doorway they lead to both sides, and from there none leads back to it |
| `overAPlaceThatIsLeftOutTheyGoOnFromTheSideFromWhichOneComes` | The next places that count, over a doorway that is left out: from the east the one to the west, and from the west none but the start |
| `theyEndAfterSoManyPlaces` | On a wide plain the far corner is not found, and what is nearer still is |

## AreasTest

Areas of places between which the player gets to and fro, and what becomes of them when blocks come or go.

| Test | What it checks |
|---|---|
| `nobodyStandsInTheAirNorInTheGround` | From there, there are none |
| `theLastGapInAWallPartsThemAndAnotherOneJoinsThemAgain` | When it is closed there is one on each side, and the larger one stays what it was; with another gap they are one again |
| `whatIsFarAwayChangesNothing` | A block high above them is an area of its own, and the one on the ground stays |
| `theyAreFoundByWhereTheyAre` | The places between two corners, and none of the others |
| `aStepThatDoesNotLeadBackPartsThem` | Up from a field onto the block beside it, and not back down |
| `theyAreWhatALookAtAllOfItFinds` | In 60 random worlds in which 60 times up to 3 blocks, doorways, fields or water come or go, they are the same as when all of them are looked for anew, and each move of a place is told |
| `whatHungTogetherOnlyThroughAPartThatIsCutOffIsPartedToo` | When a way is closed in two places at once, its two ends are two areas, which were linked only by what is between them |
| `theyAreWhereThePlayerGetsTo` | In 300 random worlds without fields and doorways, from each place the player gets to all of its area and to nothing else |
| `aBlockTakesNoLongerInALargeBuildingThanInASmallOne` | In a building about 9 times as large, a block in a room and one that closes a way between two rooms take exactly as many looks at blocks |
| `aBlockOnTopOfAWallTakesNoLongerWhereTheWayAroundItIsLong` | A block on a wall with a gap at its far end takes as many looks where that gap is 4 times as far away: both sides still belong together |
| `toPartARoomFromTheRestTakesNoLongerInALargeBuilding` | The same for a block that closes the last way into a room, in a building about 15 times as large |

## StepsTest

What is remembered of a world for many searches in it.

| Test | What it checks |
|---|---|
| `aroundOtherBlocksTheyAreFoundAnewAndElsewhereTheyAreKnown` | In 60 random worlds, after some blocks have changed, the moves from every place are those that one finds who looks at the whole world again, also where only ways that lead back count |
| `betweenOtherBlocksThatAreFarApartTheyAreKnown` | After two blocks have come far apart, the moves from a place between them are the ones that were known before, and right beside them they are others |
| `whatIsFarBelowMattersForWhoeverCanSlipDownThere` | On a wall 6 and 22 blocks high, lava that comes to its foot makes every step on top of it as dangerous as it gets |
| `whereTheWorldEndsNobodyGoesOnAndElsewhereAllIsTheSame` | In 30 random worlds that end at some distance, the moves from every place are those that one finds in a world with nothing to stand on beyond that |
| `aWorldThatRemembersLooksAtEachBlockOnce` | Two searches around a player look at no block twice |
| `aWorldThatIsRememberedWhileItChangesIsWhatItIsNow` | 20 random worlds change 20 times each, and what is remembered from before goes on: the blocks and the moves from every place are those of a look at all of it, and whoever still has the world from before finds in it what they have seen |
| `whatIsRememberedIsLookedAtAgainOnlyWhereSomethingHasChanged` | After one block has come, a search looks at as few blocks in a large world as in a small one |
| `whatIsFartherAwayIsLookedAtAnewWithoutAWord` | Beyond the part of the world in which somebody tells of each change, blocks are seen that have come without a word |
| `oneMoreCanLeadFartherThanToANeighbor` | One more move put to those from a place, which leads past the neighbors |
| `alongSeveralPlacesTheTicksAddUp` | The time along several places, and none when one does not lead to the next |
| `withoutAnyOtherBlocksItIsTheSameWorld` | Nothing is made anew when no block has changed |

## SwimTest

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
| `aLadderAboveTheWaterIsAWayOut` | Up onto a ladder above the water, when there is room for the head |
| `vinesAboveTheWaterAreInNobodysWay` | Vines above the water keep nobody from swimming below them or getting ashore |

## SwimmerTest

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
| `endsWhenDragonsBreathComesToTheShore` | Dragon's breath on the shore does, too |
| `eachPartOfTheWayGetsItsOwnTime` | Every part may take 50 ticks, then the player is stuck; `maxTicks` counts all parts |
| `theWayLeadsThroughTheWaterToTheGoal` | The line and the progress on the HUD count the water and the walk as one way |
| `theWayTellsToWhichStepTheySprintAshore` | The line tells of a sprint on land, and of none in the water |
| `whoeverSetsOutAshoreOnlyWalks` | From a shore the walk is an ordinary one |
| `climbsUpALadderAboveTheWater` | Up out of the water onto the ladder, on to a floor at its top, and over when the ladder is gone |

## SwimmerWaterfallTest

The same on the way down a waterfall that ends right below the stream it comes from.

| Test | What it checks |
|---|---|
| `thePoolBelowDoesNotCountBeforeThePlayerIsThere` | A place that is right below the stream does not count as reached from above |
| `divesInTheMiddleOfTheWaterfall` | Forward over the edge, and only sneak once the whole body is in the column of the waterfall |
| `fromTheFootItGoesOnToTheSide` | In the lowest block they swim on to the side |
| `whoeverSlipsOutHighUpGetsBackIn` | Beside the waterfall and above its foot, they go back toward it, without sneak |
| `whoeverHasFallenBesideItGoesOnFromThere` | Down in the pool they go on to the shore, and not back to the foot |
| `eachBlockDownGetsItsOwnTime` | Every block down may take 50 ticks, then the player is stuck |

## ClimbTest

Where a player gets to who climbs, on a ladder of 4 blocks on a wall.

| Test | What it checks |
|---|---|
| `leadsUpAndDownBlockByBlock` | A block up or down at a time, over the edge to the top of the wall, and back |
| `upTakesALittleLongerThanDown` | 8.5 ticks for a block up, 6.67 for one down, and a step more over the edge |
| `theBodyNeedsRoomAllTheWayUp` | A block or a closed trapdoor above the ladder ends the way up a block below |
| `nobodyGetsUpAcrossAGap` | With a rung missing there is no way up |
| `downAcrossAGapTheyAreCaughtByWhatComesNext` | Down, the way goes on over the gap, with the time to fall |
| `theyLetGoOnlyWhereTheFallIsSafe` | Off the lowest rung 3 blocks above the floor, but not 4, unless no fall hurts them; it is told whether they would slide down to a floor |
| `theyDoNotLetGoAboveWhatIsNoFloor` | Not above something that hurts or a field, which they would trample; above another ladder they do |
| `aJumpReachesTheRungAboveTheFloorAndNotTheOneAfterIt` | Onto a ladder that begins one block above the floor, and not two |
| `theyGetOnFromALedgeBesideItAndOffToIt` | To a ledge from the rung at its height and the one below it, and back |
| `ontoTheLowestRungNobodyStepsFromTheSide` | From a ledge at the foot of the lowest rung nobody steps onto it, unless there is a floor in it; off it they do |
| `aLowWallAtTheTopIsSteppedOntoFromTheEdgeOfTheLadder` | From the edge of a ladder they walk up half a block more, from vines not |
| `whatHangsOnASideIsInTheWayThere` | Nobody gets through the ladder to the other side, but they do through vines |
| `nobodyClimbsRightIntoADoorwayOrOutOfIt` | No way from a ladder right into a doorway, nor back |
| `whereTheFloorGoesOnTheyWalkPastIt` | Past a ladder with a floor at its foot they walk, and it is told which moves climb |
| `scaffoldingIsStoodOnInEachBlock` | Up and down in scaffolding, and off it to a side at any height |
| `ontoScaffoldingNobodyJumps` | Onto its top there is no way from any lower place beside it, and none through the bottom of one with nothing below |
| `fromVinesNobodyGetsDownIntoScaffolding` | From vines right above scaffolding there is only the way up |
| `aHoleWithNoFloorInItIsClimbedIntoFromEverySideButThatOfTheLadder` | Over the edge of a hole onto the ladder in it |
| `theRouteEndsOnAFloorAndNotOnTheLadder` | A rung in the air is no target, the foot of the ladder is one |
| `whoeverHangsSetsOutFromThere` | From the middle of a ladder the route leads up and down |
| `whoeverHangsWithNoWayOutIsTold` | From a ladder that leads nowhere there is no route |
| `dangerBesideALadderCountsAsAnywhere` | With a fire beside a ladder, another one farther away is climbed |
| `aShaftWithALadderIsNoDeepDrop` | Beside a hole with a ladder in it no way counts as longer |

## ClimberTest

What to press on a ladder, and when the climb ends.

| Test | What it checks |
|---|---|
| `getsUpWithJumpAndLooksAtTheLadder` | Up with jump, facing the ladder, and back to the middle of what it leaves free |
| `keepsTheHeadAwayFromTheEdgeOnTheWayUp` | On the way up they go back to the middle before the body is over the edge on the other side; on the way down that does not matter |
| `slidesDownWithoutAKey` | Down without a key |
| `stepsOverTheEdgeToTheFloorOnTopOfTheWall` | Forward at the top, with jump until the feet are above the edge |
| `thePartsOfTheWayCountAsOne` | The line and the progress on the HUD count the climb and the walk as one way |
| `endsWhereTheLadderEndsNow` | It ends when what is below is gone and the fall would hurt |
| `endsWhenDragonsBreathComesToWhereTheyClimbTo` | It ends when dragon's breath comes to where the player climbs to |
| `endsWhenAFloorIsGoneWhileTheyAreOnTheWayToIt` | It ends when the floor at the top is gone |
| `endsWhenSomethingPushesThemOff` | It ends beside the ladder, and a block too low |
| `endsWhenItGetsThemNoFurther` | A block of the way takes at most 50 ticks |
| `endsInTheMiddleOfTheLadderWhereTheyAreToHang` | It can end on the ladder, from below and from above, once the head is out of the block two above |
| `whoHangsThereAlreadyIsThere` | Whoever hangs in that block already has nothing to do |
| `whereNothingIsClimbedTheyOnlyWalk` | Without a ladder the walk is an ordinary one |

## LegsTest

Whether the player gets along such a route. A simulated player moves as vanilla does on ladders, vines and scaffolding.

| Test | What it checks |
|---|---|
| `climbsALadderToAFloorThroughAHoleAndDownAgain` | With the ladder on each side, from and to places on every side of it |
| `climbsVinesOnAWallAndSuchThatHangFree` | The same on vines, with a wall behind them and without |
| `climbsScaffoldingAndStandsOnIt` | Up onto scaffolding and down through it, from every side |
| `walksOverScaffoldingThatHasNothingBelow` | Up, over an arm to its end, and down there |
| `getsOffToALedgeInTheMiddle` | To a full block and a slab on every side, from below and from above, also below a ceiling 2 blocks above it |
| `jumpsUpToTheLowestRungAndLetsGoOfIt` | On a ladder that begins one block above the floor up and down, and two blocks above it only down |
| `goesOnFromWhereverTheyHang` | From the middle of a ladder, at any height in a block |
| `endsWhereTheyAreToHang` | To the middle of a ladder, from below and from above, with the head out of the block two above |
| `climbsTwoLaddersOneAfterTheOther` | With a floor in between |
| `theWayTellsToWhichStepTheySprintToALadder` | The line tells of the right step on the walk to a ladder, also when it begins with a step into the middle of the place where it starts |
| `everyRouteThatClimbsCanBeWalked` | In 20,000 random worlds: wherever a route climbs, the player gets to its end in time, and no fall hurts them |

## GazeTest

How far up or down the player looks on a walk.

| Test | What it checks |
|---|---|
| `onLevelGroundThePlayerLooksStraightAhead` | Neither up nor down |
| `upStairsTheyLookUpAndDownStairsDown` | 45 degrees on stairs that go up or down one block with each step |
| `whatIsFartherAwayDoesNotCountYet` | A step up after 7 steps does not change it |
| `nearTheEndTheLookLevelsOut` | With two steps up left, less than on stairs that go on; at the end, straight ahead |
| `theLookTurnsSlowly` | By 5 degrees a tick, and not past where it belongs |

## WayTest

How far a walk has come.

| Test | What it checks |
|---|---|
| `progressIsWhatIsDoneOfAll` | Such as `14/25` |
| `whoWalksDoesNotSprintWhereThereIsRoomForIt` | It tells of no sprint for a player who only walks |

## AstrayTest

Whether a player who has left the route looks for the way again.

| Test | What it checks |
|---|---|
| `looksAgainAfterSteppingAside` | They do when they have stepped aside, also before the first step |
| `doesNotLookAgainWhenSomethingElseHasMovedThem` | They do not when they have not stepped aside |
| `doesNotLookAgainOnceTheyHaveGotToAnotherStep` | They do not when they have got to another step since |
| `doesNotLookAgainOnceTheyAreBack` | They do not on a new route, before its first step |
