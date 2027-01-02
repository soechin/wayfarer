# Building (`core/building`)

## BlueprintTest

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

## AlikeTest

Which block does for one that is wanted.

| Test | What it checks |
|---|---|
| `anItemDoesForItself` | Stone is placed for stone and for nothing else |
| `dirtAndGrassDoForEachOther` | Dirt and grass blocks count as the same, carried and in place |
| `theBlockIsThereWithTheIdOfTheBlockOrOfItsItem` | A torch at a wall is there for `torch`, and one on the floor is none for `wall_torch` |
| `whatIsAskedForOfHowItStandsHasToBeSo` | Stairs that face another way are not there |
| `theOtherHalfOfADoorIsNotTheDoor` | Neither the upper half of a door nor the head of a bed is taken for the block itself |
| `aPlantThatHasGrownOnIsTheOneThatWasPlaced` | The lower parts of vines and kelp are what was placed there |
| `bambooIsThereFromWhenItIsPlanted` | A sapling does for bamboo, and the other way round; a block of bamboo does not |

## NeedTest

How many blocks a design takes.

| Test | What it checks |
|---|---|
| `eachKindIsCountedWithWhatIsLeftAndCarried` | In the order in which they are placed |
| `whatTheSameItemPlacesIsOneKind` | Torches on the floor and at walls are counted together |
| `dirtAndGrassAreOneKind` | Both are counted as dirt, needed and carried |
| `twoSlabsInOnePlaceAreTwo` | A double slab takes two, and one when the first is there |
| `whatIsThereAndOnlyToBeSetIsLeftButTakesNoItem` | A repeater whose delay is still to be set counts as left, but the player needs no other one for it |
| `onlyWhatIsNotCarriedIsMissing` | What is left less what is carried, and never less than nothing |
| `whatTheDesignStillTakesIsNotToSpare` | Only what is carried besides it is, and all of a kind that it does not take |
| `ofDirtAndGrassTogetherTheRestIsToSpare` | Both are carried for either, so what is over of the two together is to spare |

## FillCommandsTest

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
| `onlyWhatIsChosenComes` | Places that are not chosen are in no command, whatever is there |
| `theRestComesNextInTheOrderOfTheDesign` | Each call goes on where the one before has ended, and the last one has nothing |
| `whatIsThereByNowIsLeftOutOfTheRest` | A box that was one too many is looked at again when it is its turn, and splits around a place that needs nothing any more |
| `noPlaceIsAskedAgainForEachCall` | A checkerboard of 500 boxes, ten with each call: each place is asked at most twice, not once for each call |
| `aBlockIsTakenAwayWithAir` | The command for a helper block |

## LargeChestsTest

Which chests of a design become the two halves of a large one.

| Test | What it checks |
|---|---|
| `twoSideBySideBecomeOneWhicheverWayTheyFace` | Which of the two is the left half, for each of the four sides to which they can face |
| `ofARowEachTwoBecomeOneAndTheLastStaysAlone` | Rows of three, facing both ways, and of four |
| `whatDoesNotStandSideBySideStaysAlone` | One behind or above the other, facing another way, of another kind, or facing no way that is known |
| `whatTheDesignSaysCounts` | `type=single` stays apart on both sides, and a half that belongs to another one takes no other |
| `aChestBecomesTheHalfThatIsMissingBesideOneThatIsSaidToBeAHalf` | It goes with that one, and not with the one on its other side |

## HoldTest

Which blocks of a building have something to be placed against.

| Test | What it checks |
|---|---|
| `aBlockOnAnyOfTheSixSidesHoldsAPlace` | On each side, above and below, but not over an edge or farther away |
| `aRowBeginsWhereItIsHeld` | Which of a row has to come first, whatever their order |
| `eachBelongsToTheNearestBeginning` | A row that is held at both ends |
| `whatIsPartedFromThemFloats` | What a gap parts from them has no beginning, together with what hangs on it |
| `whatIsPlacedInARingAgainstTheNextOneIsNeverHeld` | Four that wait for each other, and one that waits for them; as soon as one of the four is held, all are |
| `whatWaitsForARowThatIsHeldAtItsEndIsHeldInTheEnd` | A row whose last block is held needs nothing else; held at the wrong end, the others are never held |
| `nobodyWaitsForALampThatNeedsThemFirst` | A lamp does not come before the ceiling whose blocks all wait for it, and does when a row of others leads to what holds it |
| `theRowDoesNotLeadOverTheBlockItself` | The block cannot hold what is to hold it |
| `aRowOfHelperBlocksLeadsAroundACorner` | To the side of a place on top of a post, when the row may be that long, its places are free, and it has something to begin with |
| `aRowIsAsShortAsPossibleAndLeavesThePlaceFree` | One block where one is enough, and never one in the place itself |

## InVainTest

For which blocks a player has gone to a place in vain.

| Test | What it checks |
|---|---|
| `holdsForThatBlockFromThatPlaceOnly` | Neither for another block, nor one block higher up |
| `isForgottenWhenABlockInReachChanges` | A block farther away than the player reaches from there changes nothing |
| `canBeForgottenAsAWhole` | All places at once |

## PartTest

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

## AirTest

Whether the eyes of the player can be in the same room as a place.

| Test | What it checks |
|---|---|
| `itLeadsToWhereThePlayerHasTheirEyes` | From the middle of a room to its corner, and to the place itself |
| `itLeadsOutOfNoClosedRoom` | Only through a gap in the wall |
| `aSideThatIsShutFromWithinShutsAsWell` | A side of the place itself, such as that of a slab |
| `whatIsKnownIsNotAskedAgain` | For all places of a room, each is looked at once |
| `aPlaceBesideOneFromWhichItLeadsIsNotSearchedToTheEnd` | The answer for one place shortens the search for the next |
| `aHallThatIsTooLargeCountsAsOneWithAWayOut` | Beyond the limit nothing is ruled out |

## NearbyTest

Many places that stay as they are, and which of them are around a block.

| Test | What it checks |
|---|---|
| `noneIsLeftOutBetweenTwoCorners` | For corners all around, they are exactly those that lie between, and far outside there is none |
| `theyStayInTheirOrder` | They come in the order in which all of them were given |
| `theyAreTheSameInAnotherOrder` | Two of them are equal when they hold the same places, and not when one is missing |
| `theyStayAsTheyAre` | None is there that was not given, and none ever comes |

## ReachTest

Where the player gets to in one world, on foot and over a pillar, and what becomes of it when blocks come or go.

| Test | What it checks |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | In 30 random worlds in which 60 times blocks come or go, the places are the same as when the whole building is looked at anew; also from other places, with some blocks that are only thought of, and for whoever is closed in. So are the closed rooms |
| `onlyOverAPillarThePlayerGetsOntoARoof` | With enough helper blocks they do, and not when something is in the way of the pillar |
| `onlyWhereAPlaceHasComeTheyHaveGrown` | A new place on a block counts as new, and one where a slab has come, but not the ground around it |
| `noPillarLeadsToADoorway` | Nobody steps from a pillar into a doorway |
| `noPillarLeadsToWhatIsNotAtTheBuilding` | Above, below and beside it only whoever begins there is there |
| `whoeverIsClosedInGetsToWhatIsThere` | In a room without a way out they get to all of the room |
| `aRoomUnderTheOpenSkyIsNotClosed` | A hut without a door is a closed room, without its roof it is none, and with a block high above it, it is one again |
| `aClosedRoomIsLookedAtAgainOnlyWhereSomethingHasChanged` | A carpet in one of two closed rooms makes that place count as new, and not the one in the other room. Whoever asks again after that finds nothing new |
| `aCaveThatTheBuildingClosesIsClosed` | A floor over the steps into a cave makes all of the cave a closed room |
| `whoeverGetsAwayFromSomewhereIsNotElsewhere` | Of two closed rooms in which they can be, only the one counts that is opened; when it is closed again, both do |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | In a tower of 32 storeys a block takes exactly as many looks at blocks as in one of 8, those for the closed rooms included; on top of a wall it grows with the height of the wall below it, because whoever stood there is on top now |
| `whoeverBeginsFarAwayTakesNoLongerBecauseTheTowerIsHigh` | Somebody who begins farther away than the surroundings of a tower takes exactly as many looks at blocks with 32 storeys as with 8 |

## FootingTest

The places at a building where one can stand, which are kept while blocks come and go.

| Test | What it checks |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | In 20 random worlds in which blocks, slabs, fences and doors come and go, they are the same, and in the same order, as when each place is looked at anew |
| `whenNobodyKnowsWhatHasChangedAllIsLookedAtAgain` | After a change of which nobody knows where it was, they are right again |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | On top of a tower of 32 storeys a block takes exactly as many looks at blocks as on top of one of 8 |

## TurnsTest

Where the player gets to by the time each layer of a building has its turn.

| Test | What it checks |
|---|---|
| `theyAreWhatALookAtAllOfItFinds` | In 8 random buildings that grow with gaps and helper blocks, the places of each layer and its world are the same as when all layers below to which something is still to come are looked at anew; also when a block closes a way |
| `withHigherPillarsTheyGetFartherUp` | With more helper blocks than at the last look they get onto a post |
| `whatIsThereAndStillToBeSetIsSetByTheTurnOfTheNextLayer` | On a block that is there but still to be set, such as an open trapdoor, they stand only when it is the turn of the layer above it |
| `aBlockTakesNoLongerInAHighTowerThanInALowOne` | On top of a tower in whose lowest layer one block is still missing, a block takes exactly as many questions about the worlds of all layers with 32 storeys as with 8 |
| `eachLayerThatIsStillMissingSomethingTakesAsMuchMore` | With something still to come into each storey, 8 storeys more take exactly as many more questions, whether the tower has 8 already or 16, and no more for each than a block in a tower that is finished otherwise |

## WaysInTest

Where the player gets to from outside, which goes on from the last look.

| Test | What it checks |
|---|---|
| `theyAreTheSamePlacesWhichChangeWithTheWorld` | A gap that is closed takes what is behind it away, and who begins behind it gets to that side instead |
| `aRoofBehindAClosedGapIsOverAClosedRoom` | The place under it is a closed room, and with the gap open again it is none |
| `withHigherPillarsTheyAreLookedForAnew` | With more helper blocks than at the last look they get onto a post, and with fewer no more |
| `whatComesIsAskedForWithoutWaitingForIt` | What a block would close is told, and nothing has changed after that |
| `whatIsReachedOverAPillarStaysSoWhenAWayIsClosed` | The top of a post that is still to come, onto which they get only over helper blocks, still counts when a block closes a gap elsewhere |

## DirectionsTest

What `build` says about blocks of which the design does not say which way they stand.

| Test | What it checks |
|---|---|
| `withoutSuchBlocksNothingIsRefused` | There is no error then |
| `eachBlockIsNamedWithWhatItsDirectionMeans` | All of them at once, each with its property, what that means, its values and the usual one |
| `blocksForWhichTheSameIsToBeSaidAreToldTogether` | One sentence for two kinds of stairs, and one for a chest and a furnace |
| `whatFacingMeansGoesByTheKindOfBlock` | A trapdoor, a door, a bed, a gate, a repeater, a comparator and a crafter, and the front or tip of all others |

## BuildRulesTest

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
| `eachReasonHasANextStep` | For what is in the way, what would fall, what is out of reach, also beside a hopper, and what touches nothing, each with its text; other reasons have the usual one |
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

## AimTest

Which looks turn a block in the same way, so that the game is asked only once for them.

| Test | What it checks |
|---|---|
| `theHorizonHasSixteenPartsFromTheSouthTowardTheWest` | South is 0, west 4, north 8 and east 12, and a little beside it is still the same part |
| `howFarSomethingIsDoesNotMatter` | A look at something near and at something far in the same direction |
| `theOtherSideAndTheLongerWayMatter` | A look up or down is another one, and so is one that goes farther up or down than to the side |

## ClicksTest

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

## StandChoiceTest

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
| `aPillarGoesWhereItGetsAtTheMostForItsTime` | Whoever takes blocks away puts a pillar up where they get at more, unless that is far away |
| `aHigherOneHasToBeWorthIt` | A pillar is higher only for enough blocks more |
| `whoIsAtWorkSoonerOnFootNeedsNone` | No pillar that takes as long as the way to where the player needs none, however many blocks they get at from it |
| `theSearchTellsHowSoonThePlayerIsAtWork` | How many ticks the way, the beginning and the helper blocks take together |
| `withoutTimeItLooksAtOnePlaceEachTime` | The search can be made in parts, and finds the same |

## StretchTest

Which part of a building is finished before the next one.

| Test | What it checks |
|---|---|
| `whatHangsTogetherIsOneStretchAlsoOverACorner` | Blocks that touch at a side, an edge or a corner belong together |
| `whatStandsApartIsNot` | What has a gap in between does not |
| `aLongWallIsPartedOnEachSide` | A long wall belongs to it only up to 16 blocks to each side |
| `aDeepWallIsPartedToo` | The same along the other axis |
| `allPlacesAreInOnePartEach` | All places fall into parts that hang together, each place into one |
| `aWallThatIsLongerThanOnePartHasSeveral` | A wall of 48 blocks falls into three parts, and none of it is left out |
| `farIsWhereItWouldNotGoOnWhateverTheHeight` | What is more than 16 blocks to a side is far, which the height does not matter for |
| `aHighPierIsOneStretchFromTheGroundToItsTop` | A pier belongs to it as a whole, however high it is |
| `theWorldAroundABlockEndsWhereItsStretchWould` | What is more than 16 blocks to a side of it does not belong to the world in which a short way round is looked for |
| `itBeginsWithTheFirstBlockWhateverThatIs` | The first block belongs to it, also when nothing else does |

## VicinityTest

Which places are near enough to some blocks to look at them more closely.

| Test | What it checks |
|---|---|
| `wherePlayersReachABlockIsNeverLeftOut` | Wherever a block is, all places from which the hand gets there belong to it |
| `whatIsFarFromAllOfThemIsLeftOut` | Places far from all of the blocks do not |

## SpillTest

Whether what a helper block drops when it is taken away comes over a hopper.

| Test | What it checks |
|---|---|
| `itFallsIntoAHopperBesideTheBlockBelow` | To each side, around a corner and far down |
| `whatIsUnderTheBlockTakesItAtOnce` | A hopper right below it takes it |
| `theRimOfOneAsHighKeepsItOut` | One as high as the block, or higher, does not |
| `aFullBlockOverTheHopperKeepsItOut` | A hopper that is covered takes nothing |
| `whatDoesNotFillThePlaceOverTheHopperKeepsItOutOnlyWhereItGetsNoFartherByThen` | On mud over a hopper it lies low enough to be taken, but only gets there from the side when it has not fallen below the top of the mud by then |
| `whatLiesOnSomethingFallsNoFarther` | A floor or a floor of slabs keeps it out of a hopper far below |
| `aWallAllAroundKeepsItOut` | It does not get through full blocks |
| `itGetsUnderAWallThatHangsBesideIt` | It comes into a hopper behind a wall that ends in the air, and not when a floor lies over the hopper |
| `theDeeperItFallsTheFartherItGets` | How many blocks to a side it gets for how deep it falls |

## WaysDownTest

How a player who was stopped in the middle of a building gets down from it.

| Test | What it checks |
|---|---|
| `whoStandsOnAPillarGetsDownOverIt` | The helper blocks under the player are a pillar again |
| `whoIsOnTheRoofGetsDownOverThePillarBesideIt` | So are those beside the roof on which they stand |
| `fromTheGroundNoneIsAWayDown` | From below, a pillar is taken away as any other helper block |
| `whoCouldJumpDownGetsDownOverItAllTheSame` | So does a player whom no fall hurts, because the blocks high up are out of reach from below |
| `whoGetsDownAndUpWithoutItNeedsNone` | Beside a staircase, a pillar is taken away as any other helper block |
| `whatIsTooHighToBeTakenAwayFromItsFootGoesFromItsTopAllTheSame` | Beside a staircase, one of 8 is a way down, and one of 7 is not |
| `whatIsLeftOfAPillarInTheAirIsNoWayDown` | Whoever went down on blocks with nothing below them would end in the air |
| `aPillarThatNobodyGetsToIsNoWayDown` | A pillar at another building does not count |
| `whatHoldsASlabIsNoWayDown` | With something on it, a pillar is taken away as any other helper block, because the player would stay up on that |
| `thoseOnTopOfEachOtherAreToldFromTheLowestOn` | A pillar on the roof to which another one leads: both, in the order in which they were put up |

## PillarHeightsTest

How many helper blocks a player has to stand on to get at a block that is out of reach.

| Test | What it checks |
|---|---|
| `itTellsHowManyBlocksItTakesOnlyWhenTheyAreTooFew` | One block fewer than it takes, and as many |
| `itIsEnoughForAllForWhichTheyAreTooFew` | The highest block counts also for a lower one, so that the player goes for more only once |
| `whereAPillarDoesNotHelpNoneIsAskedFor` | What is too far to a side, below a ceiling, or where nobody can stand |
| `thePlaceWithTheLowestPillarCounts` | A place that is higher up takes fewer blocks, whichever is looked at first |
| `ofAColumnTheBlockCountsThatIsInReachFirst` | A player who gets at a lower block of a column first needs no higher pillar for its top |
| `whatIsReachedFromLowerDownIsNotLookedForAgain` | It looks for each block only up to the height from which the player gets at it |

## WaysOutTest

Which ways a building leaves open.

| Test | What it checks |
|---|---|
| `aBlockInTheOnlyGapPartsTheTwoSides` | At the feet and at the head |
| `aBlockThatOneCanWalkAroundPartsNothing` | On open ground, or when there is another gap |
| `theWayAroundCanBeAsLongAsALargeBuildingIsWide` | A gap at the far end of a wall is a way around, however far away it is |
| `aBlockPartsNothingThatWasNotOneBefore` | Where the player got to one side only, or to none |
| `whereThePlayerGetsToLessThanTwoOfThemNothingIsLookedFor` | Where the player gets to one place beside the block or to none, only the blocks right around it are looked at, so that it takes as long in a large room as in a small one |
| `toPartASmallRoomTakesNoLongerBesideALargeField` | The last gap of a small room takes exactly as many looks at blocks in a field that is about 4 times as wide |
| `ofABlockInTwoPlacesBothAreInTheWay` | A door or a bed closes a way with either half |
| `aStepThatIsDugPartsWhatIsAboveItFromWhatIsBelow` | The last step up to a rock parts it from the ground when it is dug; with another step, in a hollow, or without a rock it does not |
| `aBlockOverTheHeadOfWhoeverJumpsFromASlabPartsAboveFromBelow` | Up over two slabs the head gets three blocks above the lower one: a block there parts the rock from the ground, and cuts the ground off for one on the rock; one block higher it does not |
| `whereAStepDoesNotLeadBackItIsTheSameWhereverTheFieldIs` | Nobody jumps down onto a field that they get out of: at eight places, whatever closes the way to it or the way out of it parts it from the block beside it, and a block that closes neither does not |
| `whatDoesNotCountIsAWayAllTheSame` | A step in a half built wall parts a platform from the ground when it is closed, although the steps themselves do not count; nor does the ground, nor what one could not walk to before |
| `aDoorwayIsAWayOnlyForWhoComesFromTheRightSide` | A place beside the doorway of a closed door is parted from the ground when a block closes the other way there and the open leaf is in the way; it is not when the leaf turns to the other side |
| `itIsWhatALookFromEachPlaceTells` | In 400 random worlds with slabs, fields and fences, a block parts places when a look from each of them finds one to which the player got before, and no more after it |
| `theWorldHasTheBlockInItsPlaceAlone` | The rest of the world stays as it is |
| `whoeverGetsNoFartherThanTheBuildingIsClosedIn` | In a room without a door, but not where one place is outside of the building, on any side |
| `whoeverIsInTheSmallerPartIsClosedIn` | On the smaller side of a closed wall, but not when both are equally large |
| `whoeverDoesNotStandIsNot` | Whoever swims or is in the air gets to no place, and is not closed in |
| `whoeverGetsFartherThanTheSearchIsNot` | Whoever gets to more places than are looked at has a way out |
| `whoTakesABridgeAwayCutsOffWhatIsBehindIt` | Which places at a block the player gets to no more once it is gone, from the bridge and from the land |
| `aLongWayRoundIsNoneToTheRestOfABridge` | In the middle of a long bridge, a block cuts off the rest although stairs lead down at one end and up at the other; the last block does not, nor does one of a short bridge, nor one for whoever did not get up there on a short way before |

## WorkProgressTest

When one call begins with no further block.

| Test | What it checks |
|---|---|
| `itGoesOnWhileNothingStopsIt` | At first nothing stops it |
| `theLastTickIsTold` | The tick at which everything has to be over is told |
| `noBlockIsBegunLate` | After 2 minutes no block is begun |
| `whatWouldTakeTooLongEndsTheCall` | What does not fit into the time that is left is not begun, and nothing after it |
| `whatIsHalfDoneIsFinishedWhenTheTimeIsUp` | When nothing new is begun any more, there is still time for that until the very end of the call |
| `severalFailuresInARowEndIt` | It stops after three failures in the same place |
| `aBlockThatWorksMakesUpForThem` | A success in between starts the count again |
| `failuresFarApartAreNoRow` | Failures more than 5 blocks apart, to the side or in height, do not add up |
| `whatStopsOnlyThisWorkIsToldFirst` | That no blocks are left is told before failures, and these before the time |
| `aPostponedPlaceComesAgainLater` | A place with a mob in it is tried again after 5 seconds, and others meanwhile |
| `aPlaceIsPostponedOnlySoOftenAndThatIsNoFailure` | The third time it is given up, and it never ends the call |
| `whenSomethingHasHappenedWhatIsHalfDoneIsFinished` | When the work is to wind up, it stops with `event`, and there is still time to finish what is half done |

## BlockLinesTest

The lines about blocks that are left.

| Test | What it checks |
|---|---|
| `thereIsALineForEachKindAndReason` | Blocks of one kind with the same reason are in one line |
| `aLongLineIsCutAndSaysSo` | At most 6 boxes are told, from the bottom up, and `cut=true` when there are more |

## BuildReportTest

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

## LevelAreaTest

Where `level_ground` works.

| Test | What it checks |
|---|---|
| `bothCornersBelongToItAndTheFloorDoesNotCountAsHeight` | The two corners in any order; three layers above a floor at 63 are 64 to 66 |
| `whatIsAboveTheFloorGetsFree` | From corner to corner, but not the floor nor what is outside |
| `anAreaThatIsTooLongIsRefused` | 32 by 32 is allowed, and one more on either side is refused |
| `aHeightOfNothingOrTooMuchIsRefused` | From 1 to 32 blocks |
| `moreThanTheLimitCannotBeLeft` | 4,000 blocks may be left to dig and to place, and one more is refused |

## DigOrderTest

In which order many blocks are dug, and from where.

| Test | What it checks |
|---|---|
| `nothingIsDugUnderThePlayerNorDeeperThanAStep` | Not the block that holds them up, and nothing below the height of that one |
| `theHighestLayersComeFirst` | The highest layer that is left and the 5 below it are dug together |
| `theHighestBlockComesFirstAndThenTheNearest` | The order of what is in reach |

## ColumnsTest

How high the blocks reach that lie on top of each other and are still to be dug.

| Test | What it checks |
|---|---|
| `aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow` | A column that ends up to 5 above the feet can be begun, a higher one cannot |
| `whatIsAboveAGapIsNoPartOfTheColumn` | What is below the gap can be begun, although the blocks above it are too high |
| `aBlockCarriesTheOneRightOnTopOfIt` | Not the highest one, nor one that is not to be dug |
| `theTopOfAColumnIsItsHighestBlock` | From its lowest block and from the highest one; a block that is in none is its own |
| `whatIsAboveAGapIsLeftInTheAir` | The blocks right on top of each other above the gap, but not those above the next one |
| `itKnowsWhichBlocksAreLeft` | Which ones are among them, and whether there are any |

## LevelRulesTest

What `level_ground` digs and fills, and why it leaves some blocks where they are.

| Test | What it checks |
|---|---|
| `whatIsNaturalAboveTheFloorIsDug` | Stone, grass, flowers and logs; where there is air, nothing is done |
| `whatIsNotNaturalStays` | Planks and chests, above the floor and in it |
| `aLogThatMayBeAPartOfABuildingStays` | It counts as built |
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
| `whatIsOutOfReachTellsHowManyHelperBlocksItTakes` | How high the player could stand, and how many blocks a pillar takes when they carry too few for it |
| `aHoleBelowWaterTellsThatTheWaterIsInTheWay` | A hole in the floor of a pond that is too wide to reach across |
| `whatIsInFrontOfABlockIsNamed` | A painting that stays, and a mob that has not gone away |
| `theNextStepFitsTheReason` | Each reason has its own next step; other reasons have the usual one |

## DugItemsTest

What comes of digging a natural block.

| Test | What it checks |
|---|---|
| `whatAlwaysDropsTheSameIsKnown` | Cobblestone from stone, dirt from grass, raw iron from its ore, and sand and logs themselves |
| `whatDropsNowThisAndNowThatIsNot` | Gravel, clay, leaves, grass and flowers |
| `whatSomebodyHasPlacedDropsTheItemThatPlacesIt` | A torch from a `wall_torch`; nothing certain for a bookshelf or a pot with a plant in it |
| `glassAndTheLightOfAPortalDropNothing` | Glass and panes of every color, a cake and the light of a portal, but not `tinted_glass` |
| `whatAnEarlierCallHasLeftIsPickedUpBeforeItVanishes` | An item that has lain there for as long as a call takes comes first, a younger one does not |
| `someBlocksDropMoreThanOne` | A double slab two, candles and sea pickles as many as there are |

## LevelReportTest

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

## TearListTest

What `tear_down` is to take away.

| Test | What it checks |
|---|---|
| `linesForTheSamePlaceAddUp` | Two boxes around a house, one for each kind: either kind may go from there, no other one and nothing outside |
| `oneBoxAroundAWholeHouseForEachOfItsKindsIsNotTooLarge` | The same box of 4,000 places in 9 lines counts once |
| `moreDifferentPlacesThanCanBeLookedAtAreRefused` | 32,768 different places can be named, and one more is refused |
| `aBlockIsNamedByItsItemAsWellAndHoweverItStands` | `torch` also names a `wall_torch`, whichever way it faces, but not the other way around |
| `openTakesPlacesOutOfTheLinesBefore` | A line that comes after `open` names its places again |
| `whatIsLeftOpenIsToldApartFromWhatIsOnlyNotNamed` | A half of a door behind `open`, and one that no line names |
| `aLaterLineForOneHalfTakesTheOtherOneAsWell` | A door that is named after `open` goes, whichever half is named; a block with only one place changes nothing next to it |
| `aListThatCannotBeReadOrNamesNothingIsRefused` | An empty text, and one in which `open` takes every place |
| `theTwoHalvesOfADoorOrABedBelongTogether` | Which half comes off with the other one, and where each finds the other |

## TearRulesTest

Which of the named blocks stay, why, and what to do about it.

| Test | What it checks |
|---|---|
| `whatSomebodyHasPlacedGoes` | Planks, with and without `natural=true` |
| `whatTheWorldMakesStaysUnlessTheAiSaysSo` | Dirt goes only with `natural=true` |
| `whatCanHaveSomethingInItStaysAlways` | A chest, also with `natural=true` |
| `waterAndLavaStayAndWhatHoldsThemBack` | Water itself, stairs with water in them, planks beside lava, and ice that would become water |
| `whatWouldBeWastedStays` | Cobblestone without a pickaxe |
| `theLightOfAPortalGoesOnlyWithItsFrame` | It stays with its own reason, also with `natural=true` |
| `whatTheGameDoesNotKnowStays` | A place that is not loaded |
| `theBlockUnderTheFeetGoesOnlyWithAFloorRightBelow` | Not over a drop of two blocks, nor over something that hurts |
| `anIdThatIsNoBlockIsRefused` | All of them are named |
| `moreThanTheLimitCannotBeTakenDownAtOnce` | 4,000 blocks may be left, and one more is refused |
| `whatKeepsABlockThereIsToldFirstAndWhatStaysOnPurposeLast` | The block at the top before those below it, then what can have something in it, and natural blocks at the end |
| `theNextStepFitsTheReason` | Each reason has its own next step; other reasons have the usual one |

## TearReportTest

What the reply of `tear_down` says.

| Test | What it checks |
|---|---|
| `whenAllIsGoneItTakesOneLineAndWhatCameOfIt` | How many are broken, what the player has got and what lies there; no `left` nor `stopped` |
| `whereNothingOfItStandsIsNoError` | `none_there=true` |
| `whatStaysOnPurposeIsToldAfterTheRest` | The order under `left`, the next step for the first one, and helper blocks that are still there |
| `aStopThatConcernsEverythingHasItsOwnNextStep` | When the time is over or the inventory is full; otherwise that of the reason, or the usual one |
| `whenNothingWasBrokenItIsAnErrorWithWhatKeptTheFirst` | The first reason with its block, or why the call ended |
| `anErrorTellsWhatWasDoneBeforeIt` | The error of a pause says how many are broken and left, and names the helper blocks |

## UnfinishedTest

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

## RememberedTest

What there is to go on with.

| Test | What it checks |
|---|---|
| `aBuildingCanBeGoneOnWith` | One that is there has a line for `get_status` |
| `withoutOneThereIsNoLine` | None has no line, and going on is refused |
| `oneThatCannotBeReadHasALineThatSaysSo` | `unreadable=true`, and going on is refused with the reason |
| `itsHelperBlocksAreKnownInItsDimension` | None in another dimension or without a building; when they are taken down, the reply says that the building is still remembered |
| `aBuildingIsStillRememberedWhenBlocksOfItWereTakenDown` | One more line in the reply of `tear_down`, with the next step; none for blocks beside it, in another dimension, or after an error |

## LastSeenTest

What was in the places of a design when the game last knew them.

| Test | What it checks |
|---|---|
| `whatIsTooFarAwayIsAsItWasSeenLast` | The last one of two blocks in the same place |
| `whatWasNeverSeenIsUnknown` | Also when another place was seen |
| `otherPlacesThanThoseOfTheDesignAreForgotten` | Those of the design stay |

## KeptTest

What the end of a reply says about it.

| Test | What it checks |
|---|---|
| `whatIsRememberedNeedsNoWord` | The reply stays as it is |
| `whatIsNotRememberedIsToldWithTheReason` | A line in a reply, or a part of the reason of an error |
| `whereADamagedFileIsKeptIsTold` | The name of the copy |
| `whatIsNoLongerRememberedIsTold` | A line of its own in a reply, or a part of the reason of an error |
