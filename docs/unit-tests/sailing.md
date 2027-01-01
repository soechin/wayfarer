# Going by boat (`core/sailing`)

The tests draw their own water, seen from above.

## BoatTest

Where a boat is after the next tick. The numbers were read from a boat in the game.

| Test | What it checks |
|---|---|
| `getsFasterWithEachTickOfTheForwardKey` | How far it has come after 1, 3 and 11 ticks of the forward key |
| `glidesOnWithoutAKey` | How far it glides without a key |
| `comesToRestWhereItSays` | Where it says that it comes to rest is where it is after 200 ticks without a key |
| `eachTickOfAKeyToTheSideTurnsItMore` | A key to the side turns it by 1 degree more each tick, and one tick of it by 10 degrees in the end |
| `rowsForwardAndTurnsAtTheSameTime` | Both keys at once |
| `hardlyMovesWithATurnAloneOrBackward` | Both move it an eighth as fast as the forward key |
| `theShoreStopsItAndLetsItGoOnAlongIt` | At a shore it loses its speed toward it and goes on along it |
| `theShoreBehindStopsItToo` | Also backward, and to the west |
| `isInAllBlocksThatItReachesInto` | It is in 4 blocks with its middle on a corner, and in 9 with it in the middle of a block |

## BoatClickTest

The one click that puts a boat onto the water or gets into it.

| Test | What it checks |
|---|---|
| `clicksOnceAndWaitsForWhatComesOfIt` | After the click there is no other, and it is done when the boat is there |
| `givesUpWhenItCannotClick` | It ends when no click was possible for 3 seconds |
| `givesUpWhenNothingComesOfIt` | It ends when nothing has come of the click for 5 seconds |

## HelmsmanTest

Which keys to press. Each of these tests rows a boat with the calculation above, and it must never get into a place where no boat may be.

| Test | What it checks |
|---|---|
| `straightOverARiver` | Hardly slower than at top speed all the way |
| `turnsAroundFirstWhenItLooksTheOtherWay` | The same when it looks back or to the side at first |
| `aroundAnIsland` | Around an island to the shore behind it |
| `throughTheBendsOfACanalOfTwoBlocks` | Through three bends of a canal in which it only just fits |
| `doesNotGlideIntoABubbleColumn` | Through a gap of 2 blocks between bubble columns |
| `getsAwayFromTheEdgeOfOne` | Also when it rests so near to one that it has to turn first |
| `comesToRestOnTheWaterAtTheTarget` | It does not glide past a target on the water |
| `doesNotGlideOutOfWhatIsLoaded` | It comes to rest where nothing more is loaded |
| `rowsBackWhenItGlidesTooFar` | It rows backward when something has pushed it there too fast |
| `findsItsWayOnAnyLake` | It gets to the end on 60 lakes with islands, bubble columns and lily pads, always the same ones |
| `saysWhenItCannotGetBackOntoTheWay` | It says so when something has taken it to other water |
| `getsOutOfOneInWhichItIsAlready` | It gets out of a place where no boat may be from its edge, whichever way it looks |
| `goesBackToWhereItLeftTheWay` | It goes back when it has been pushed off the way |
| `comesBackToTheShoreThatItWasPushedAwayFrom` | The same at the shore, where it pushes against the land, and says so |
| `saysHowFarItStillIs` | How many blocks of the way are left, and that it looks at most 16 blocks ahead |
| `getsOutOnlyWhereThatIsOnTheShore` | The player gets out only when the boat rests, near enough, beside the right block and does not look away from it |
| `getsOutBelowAHighBankOnlyWhereTheBoatTouchesIt` | Below a bank one block higher than the water, the player gets out only where the boat touches it, and the boat gets there whichever way it looks |
| `aTargetOnTheWaterHasNoShore` | At a target on the water nobody gets out |

## LaunchTest

From where a boat gets onto the water.

| Test | What it checks |
|---|---|
| `putsItOntoTheWaterBesideAPlaceOnEachSide` | To the north, east, south and west of a place |
| `saysFromWhereAndHowLongItTakesToGetThere` | With the place and the time to walk there |
| `walksOnlySoFar` | Not from places that take longer than 593 ticks to walk to |
| `reachesDownFromUpToTwoBlocksAboveTheWater` | From as high as the water up to 2 blocks above it, and not from 3 |
| `whoIsUnderWaterComesUpFirst` | Somebody under water does it from the surface right above them |
| `thereIsNoneInland` | Not from a place without water beside it |
| `oneThatFloatsBeginsAtTheCornersAroundIt` | A boat that floats begins at one of the 4 corners around it |

## RowProgressTest

| Test | What it checks |
|---|---|
| `rowsOnAsLongAsItGetsNearer` | A slow boat goes on |
| `looksForAnotherWayWhenItGetsNoNearer` | After 3 seconds without half a block it looks for another way |
| `givesUpWhenThatHasNotHelpedEither` | After 3 more it gives up |
| `looksOnceMoreWhenItHasHelped` | When it has got on in between, it looks again |
| `looksOnlyOnceWhenTheBoatDoesNotGetBackOntoItsWay` | Off its way it looks for another one at once, and again only when it has got on in between |
| `aLongerWayIsNoStepBack` | Another way may be longer than the first |
| `whoGetsNoFartherDoesNotGetAwayEither` | After 1.5 seconds without half a block it counts as held up, until it gets on |
| `endsOnTheWayInTimeToGetOutAndTakeTheBoatAlong` | It ends on the water after 89 seconds |

## SailReportTest

| Test | What it checks |
|---|---|
| `ashoreAtTheTarget` | The reply on the shore at the target |
| `ashoreWithTheRestOnFoot` | With `left` and the hint to go on with `goto` |
| `ashoreWithoutTheBoat` | With the boat that was left behind, and why |
| `onTheWater` | With `riding`, and with `left` and the hint to call `sail` again when it is not there yet |
| `whyABoatIsLeftThere` | Somebody else in it, a chest that may be somebody else's, no room, or no reason |
| `onTheWayWhenSomethingHasHappened` | The reply of a trip that ended on the way, in a boat and without one |

## ShoreTest

Where somebody gets out.

| Test | What it checks |
|---|---|
| `getsOutOntoWhatIsAsHighAsTheWaterOrLower` | Onto ground as high as the water, one block lower, or half a block higher, and not where the ground is far below |
| `jumpsOntoABankThatIsOneBlockHigher` | Also with snow on it, but not with a slab on it, and not onto one that is two blocks higher |
| `needsRoomForTheBody` | Not where the head hits |
| `needsRoomAboveTheBoatForAJump` | Not where the head hits over any corner of the boat, unless they get out without a jump |
| `endsOnlyWhereAWalkMayEnd` | Not beside what hurts, such as lava |
| `getsOutOverTheTopOfTheBoatOntoAHigherBank` | Only onto a bank that is one block higher |
| `holdsThePlayerFromWhenItBeginsToSink` | The top of the boat holds them when it is no lower than where it comes to rest and does not rise |
| `picksUpWhatFloatsOnlyFromALowBank` | The boat can be picked up from ground up to half a block higher than the water, and out of the water, but not from a dirt path or a whole block above it |

## SwimOutTest

How somebody gets to the boat's item, which floats away.

| Test | What it checks |
|---|---|
| `swimsStraightToItOverOpenWater` | Straight to the middle of the block in which it is |
| `alsoFromAShoreThatIsLowerThanTheWater` | Also from ground one block lower |
| `goesAroundACorner` | First to the last place that they see, and from there to the item |
| `firstGoesToTheMiddleOfItsOwnBlockWhereThatIsTooNarrow` | First away from a wall that they would run against |
| `leavesItWhereNoWayLeadsThereAndBack` | Not through bubbles or a wall, not into bubbles, and not where nothing is loaded |
| `doesNotSwimIntoLilyPads` | Not through lily pads |
| `leavesWhatIsTooFarAway` | 10 blocks around the corners at most |

## VoyageTest

The part of a way that one call takes.

| Test | What it checks |
|---|---|
| `aShortOneIsTakenAsAWhole` | A way of up to 128 blocks is not cut |
| `aLongOneEndsOnTheWay` | A longer one ends after 128, on the water |
| `aPartEndsNearerToTheTargetThanThePlayerWas` | It goes on until it is nearer to the target than the player was at first |
| `oneThatIsCutShortEndsAtNoShore` | When the time is up on the way to a shore, it ends on the water |

## WaterSearchTest

| Test | What it checks |
|---|---|
| `crossesARiverToTheShoreNearestToTheTarget` | The corners, the end and the shore of a way straight over a river |
| `goesAroundAnIsland` | Through the only gap |
| `cutsNoCorners` | A step to the slant has water on both sides |
| `doesNotFitThroughACanalOfOneBlock` | It takes the shore on this side of a canal of 1 block |
| `takesALittleDetourAroundLilyPads` | Around lily pads where that is a little longer, and through them where there is no other way |
| `aTargetOnTheWaterIsTheEnd` | A target on the water is the end |
| `goesAsFarAsTheWorldIsLoaded` | It ends where nothing more is loaded |
| `landsWhereThePlayerIsAtTheTargetSoonest` | The shore is the one with which the way over the water and on foot takes the least time |
| `goesAllTheWayToATargetThatIsTheShoreItself` | To a target right at the water the boat goes on until the player gets out onto it, and not 2 blocks before it |
| `takesTheShortestWayToATargetOnTheWater` | To the nearest corner of the block of a target on the water |
| `whoIsOnLandGoesByBoatOnlyToGetNearer` | For somebody on land a shore or the edge of what is loaded has to be nearer to the target than they are |
| `whereTheyGetToOnFootTheyGoByBoatOnlyWhenThatIsQuicker` | A shore to which they can walk counts only when the boat is quicker, with 80 ticks for all but the way |
| `whoSitsInABoatGetsOutSomewhereAlsoFartherAway` | For somebody in a boat it can be farther away |
| `thereIsNoneWithoutWaterOrAShore` | None from land, on a pond with banks two blocks high, or with nowhere to begin |
| `landsOnABankOneBlockHigher` | A bank one block higher than the water is a shore |
| `ratherLandsWhereThePlayerKeepsTheBoatWhenThatIsAboutAsNear` | A lower shore is the better one when it is up to 16 blocks away along the bank |
| `saysWhenNobodyGetsOutNearerToTheTarget` | It says so when all banks nearer to the target are too high, and not when a way was found, when to walk is quicker, or when no bank is nearer |
| `beginsWhereItIsQuickest` | It begins where the walk and the way together take the least time |
| `aSearchHasALimit` | At its limit it ends nearer to the target, where it is not known how it goes on |
| `onOpenSeaItGoesTowardTheTargetAsFarAsItHasLooked` | On open sea that gets farther than one call goes, whichever way the target is |

## WatersTest

| Test | What it checks |
|---|---|
| `aBoatNeedsTheFourBlocksAroundACorner` | A boat floats on a corner between 4 blocks of water |
| `aCornerOfLandIsEnoughToBeInTheWay` | With land in one of them it does not |
| `anyOfTheFourCanHaveALilyPad` | A lily pad on one of them counts |
| `looksAtEachBlockOnlyOnce` | A search reads each block of the world once |

## WaterTest

What a boat meets in a column of blocks.

| Test | What it checks |
|---|---|
| `stillWaterUnderTheSkyCarriesABoat` | Still water with 2 blocks of room above it |
| `aBoatGetsThroughLilyPads` | The same with a lily pad |
| `landAndWhatIsBuiltStopsIt` | Blocks at the height of the water or right above it only stop it |
| `nobodyRowsWhereTheirHeadHits` | Not under a ceiling 2 blocks above the water |
| `whatFlowsOrThrowsItUpOrIsNoWaterIsNoPlaceForIt` | Not on flowing water, falls and bubble columns, not over an edge, and not under the surface |
| `nobodyKnowsWhatIsNotLoaded` | What is not loaded is unknown |
