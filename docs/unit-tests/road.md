# Making roads (`core/road`)

## NaturalBlocksTest

Which blocks a road may dig without being asked.

| Test | What it checks |
|---|---|
| `whatPlayersBuildWithIsNotNatural` | Stone is on the list; cobblestone, planks, obsidian and raw iron blocks are not |

## TimberTest

What tells a tree from a house of logs.

| Test | What it checks |
|---|---|
| `logsAreOfTreesWhenLeavesGrowOnThemAndNothingBuiltTouchesThem` | Without leaves, or with something built at one of them, they may be a part of a building, and the reason says which it is |
| `whatTheWorldMakesAndWhatNobodyBumpsIntoIsNoSignOfABuilding` | Planks, glass and doors are signs of a building; dirt, leaves, bee nests, cocoa and torches are not |

## FloorBlocksTest

Which blocks a road places.

| Test | What it checks |
|---|---|
| `onTheGroundTheNaturalOnesComeFirst` | On the ground the natural blocks come before the two that are not, and none is missing |
| `whatTheFireballOfAGhastDestroysHangsOnlyWithoutAnyOther` | Dirt and netherrack are the last two for a floor that hangs |
| `aBlockIsLikeWhatItDrops` | Cobblestone counts as like stone, dirt as like grass, and diorite as like itself |

## FlooringTest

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

## HelperBlocksTest

Which block the player places only to stand on it, and takes away again.

| Test | What it checks |
|---|---|
| `allKindsCountTogether` | How many the player can place, of whatever kind |
| `whatIsGoneTheSoonestIsTaken` | Of cobblestone, a log and dirt it is the dirt, and without dirt the log |
| `ofTwoThatTakeEquallyLongTheFirstIsTaken` | Of cobblestone and andesite it is cobblestone, which comes first |
| `whatCannotBeSparedIsNotTaken` | Dirt that is needed elsewhere stays, also when there is nothing else |
| `withoutAFittingBlockThereIsNone` | Planks are not placed |

## DarknessTest

Where a road gets a torch.

| Test | What it checks |
|---|---|
| `aPlaceWithoutAnyLightNeedsATorch` | Without light from the sky or from a block, there is one |
| `theFaintestLightOfABlockIsEnough` | With the last bit of light of another torch, there is none |
| `whereDaylightGetsToThereIsNone` | Nor where the faintest daylight gets to |
| `inTheNetherThereIsNone` | Nor in the Nether, where the limit for the light of blocks is higher than that of a torch |

## CaveInTest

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

## DiggingTest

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
| `doesNotStepIntoDragonsBreathButOutOfIt` | No step leads into dragon's breath, over a floor or through rock, but a player who is in it gets out |
| `goesOverAFloorThatBurnsButDownFromItOnlyWithHealthToSpare` | A road leads over magma blocks, which takes longer, and down from one only with health to spare |
| `whatMustStayInTheRoomAtATargetKeepsEveryRoadFromIt` | The lowest block at the target that is not natural or cannot be broken is named; fluids, a partial floor, and what is not loaded are no reason |

## PavingTest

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

## StepTest

What a step counts for in the search, and which blocks matter for it.

| Test | What it checks |
|---|---|
| `besideDangerOnlyTheWalkCountsForMore` | Beside danger the time to walk is multiplied, the time to dig is not |
| `whatIsDugAndPlacedMattersAndTheFloorItLeadsTo` | The blocks that matter for a step are those that it digs and places, and the place that it leads to with the block below |

## CorridorTest

Which columns a road may use.

| Test | What it checks |
|---|---|
| `followsTheStraightLineOneBlockToASideAtATime` | The columns of the line to a target in one corner, and the same mirrored to the other corner |
| `isAsWideAsItsRadiusOnEachSide` | 4 blocks to each side and past both ends belong to it, 5 do not |
| `endsAfterItsLength` | Only the beginning of a long line counts |
| `leadsFromOneEndOfTheWorldToTheOther` | Coordinates near the edge of the world do not overflow |

## SlopeTest

How a long road keeps to a sensible height.

| Test | What it checks |
|---|---|
| `nearTheSlopeAStepCostsNoMore` | 4 blocks above or below the straight slope cost nothing |
| `eachBlockFartherOffCostsMore` | Every block beyond costs the same, above and below |
| `theSlopeEndsWhereThePlayerSetOutAndAtTheTarget` | At the target its height counts, and behind the start that of the start |
| `aSteepWayMayWindAtAnyHeight` | With less than 2 blocks to a side for each block up or down, no height costs more |
| `thereIsNoneForAPlayerWhoSetOutAtTheTarget` | Away from a target where the player set out, no height costs more |

## TripTest

What is remembered of the way to a target.

| Test | What it checks |
|---|---|
| `whatIsLeftIsTheLongerOfTheWayToTheSideAndTheWayUpOrDown` | The steps left are those to the side, or the height when that is more, up or down |
| `aPlaceAboveOrBelowTheTargetCountsForMoreThanOneAtItsHeight` | What is left counts as twice the time to walk it, and each block up or down adds what a step up or down takes longer |
| `remembersHowCloseItHasCome` | The closest it has been stays the same on a detour |

## TrailTest

Which places of a long way have to do with some blocks.

| Test | What it checks |
|---|---|
| `findsEveryPlaceForWhichABlockMatters` | On a way that winds around in a small room (random, from a fixed seed), none is missing at any length up to 1000 places, and they come from the last one back |
| `leavesOutWhatIsSomewhereElse` | On a straight way of 1000 places, a block beside it finds none, and one in the middle of it at most 10 |
| `severalGoOnFromTheSamePlace` | Two ways that go on from the same place do not find each other's places |

## RoadSearchTest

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
| `putsOutTheFiresInTheWayInsteadOfLeadingAroundThem` | It digs away a fire on open ground, and three in a row between walls, instead of leading around them or over the walls |
| `staysNearTheSlopeFromWhereThePlayerSetOut` | A player who set out from high above goes on over a plateau; one who sets out here stays on the ground |
| `doesNotCutThroughItselfOnTheWayUp` | Straight up through rock, places above each other are at least 4 blocks apart |
| `doesNotPlaceItsFloorIntoTheRoomOfAPlaceBefore` | In a shaft of 2 by 2 blocks there is no way up, because after one turn the blocks would be in the way of the start; with 2 by 3 there is |
| `walksAroundASmallGap` | A gap of 3 by 3 blocks is walked around, although there are blocks to cross it |
| `bridgesAGapWithAllTheBlocksItNeedsOrNotAtAll` | A gap that needs 12 blocks is crossed with 12; with 11 there is no way, and that is the reason given |
| `countsNoSideWhereThePlaceBeforeHasItsRoom` | Two steps up through the air need 12 blocks, none of them where the player has just been |
| `walksBesideADropWithTooFewBlocksForTheSides` | On a ridge that is there already, 2 blocks do not end the way |
| `lavaBelowABridgeWithBlocksOnBothSidesIsNoDanger` | A lake of lava 2 blocks wide is bridged and not walked around, and over a sea to a target farther up the bridge does not go up to get away from the lava |
| `doesNotLeadOutIntoTheAirHighAboveTheTarget` | Beside a mountain it bridges to a target on the same height; to one far below it goes through the mountain |
| `crossesAShaftHighAboveTheTarget` | A shaft 2 blocks wide on the way is bridged, although the target is far below |
| `overASeaOfLavaItStaysAtTheHeightOfTheTarget` | On a sea of lava whose other shore is not in sight, a bridge ends at the height of the target, whether that is as low as the shore, or 4 blocks higher and near enough to get there |
| `getsDownFromACliffBeforeItLeadsOutOnABridge` | From a cliff 6 blocks high over such a sea, the road digs down to the height of the target first |
| `leadsOutOnABridgeAboveTheTargetWhenThereIsNoOtherWay` | From the same cliff of planks, which it must not dig, it leads out on a bridge as high as the cliff |
| `staysLowWhenEveryBridgeIsAboveTheTarget` | To a target 1 block lower than the lowest bridge over such a sea, it leads out on that one, and not on a higher one farther away from the lava |
| `looksForNoHigherBridgeOnceOneLeadsOnAboveTheTarget` | Over such a sea, where every bridge is above the target, it is done after less than half of the places that it may look at |
| `bridgesOverAWallInTheSeaThatItCannotGoAround` | A wall of planks across the sea, 2 blocks higher than the bridge, is crossed on a bridge as high as the wall |
| `doesNotClimbToALedgeFartherAboveTheTargetThanTheBridge` | From a cliff of planks far above the target it leads out on a bridge as high as the cliff, although there is a ledge 16 blocks higher over the sea |
| `doesNotDigUnderTheSeaFartherBelowTheTargetThanTheBridgeIsAbove` | With rock below the sea it leads out on a bridge 1 block above the target, and not into a tunnel 11 or more below |
| `ratherEndsOnFirmGroundThanOnABridgeOfTheSameHeight` | It ends on a rock in the sea beside the straight line, and not on the bridge of the same height that it finds first |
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
| `namesThePlaceNearTheTargetThatWillDoWhenNoRoadLeadsToTheTargetItself` | With lava above the block over ore or beside that block, planks above the ore, or no floor below it, it names the place beside the ore, if such a place will do; with a road to the ore itself it names none |

## WideningSearchTest

When to look farther to the side.

| Test | What it checks |
|---|---|
| `looksFartherToTheSideOnlyWithoutAWay` | On open ground the narrow corridor is enough; a way around a wide wall is found in the third |
| `withoutAnyWayItAnswersForTheWidestCorridor` | Without a way, the nearest place is the one that only the widest corridor gets to |
| `doesNotMoveOnToTheNextBeforeOneIsDone` | A search in portions finds the same road as one in one go |

## RoadPlanTest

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
| `looksAgainWhenDragonsBreathComesOntoTheRoad` | So it is when dragon's breath comes onto the road |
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

## CallTimeTest

How long one call works.

| Test | What it checks |
|---|---|
| `nothingIsBegunOnceTheTimeForWorkIsUp` | From the last tick of the working time on nothing new begins |
| `whatWouldTakeLongerThanAllIsNotBegunAndNothingAfterIt` | Something that would take longer than what is left of the call is not begun, and nothing after it |
| `theLastTickIsTold` | Only the last tick of all is told as the last; how many have passed is counted |
| `whenSomethingHasHappenedNothingMoreIsBegun` | Once the work is to wind up, there is time for nothing more, and the call goes on until what is left is in order |

## CallProgressTest

How far a call has come whose work is made of many small things.

| Test | What it checks |
|---|---|
| `itTakesItsTimeFromTheCall` | It tells the last tick and whether there is time for something, as `CallTime` does |
| `itIsStuckWhenOneThingAfterAnotherGoesWrong` | After three failures in a row it is stuck, and a success in between starts the count again |
| `itWindsUpWhenSomethingHasHappened` | The same for the work on one thing after another |

## RoadProgressTest

When a call ends before the target, and whether the way there was open.

| Test | What it checks |
|---|---|
| `beginsNothingNewOnceItsTimeIsUp` | Nothing new begins from the last tick of the working time on |
| `whatIsGoingOnThenHasUntilTheLastTick` | Only the last tick of all is told as the last |
| `isOverBeforeTheWayBackIsTooLongForAWalk` | Farther than 56 blocks from the start in a straight line it is over; the height does not count |
| `aWayWasOpenWhenThePlayerHasWalkedAllOfItWithoutBuilding` | Only at the target, with nothing dug or placed, and not when the player set out there |
| `isStuckWhenSeveralThingsWentWrong` | 3 failures are too many, 2 are not |
| `onlyGettingNearerThanEverMakesUpForWhatWentWrong` | Coming back to where the player was before does not reset the failures, one step farther does |
| `theRoadCanEndNearTheTarget` | It goes on to another place near the target, and from then on only that one will do |
| `isOverWhenSomethingHasHappened` | The road ends where the player is when the work is to wind up |

## AttemptsTest

From which places a block was tried in vain.

| Test | What it checks |
|---|---|
| `aBlockIsTriedOnceFromEachPlace` | After a failure, the block is tried from other places only, and other blocks from the same place |
| `afterSomePlacesItIsLeft` | After three places it is left, with the last reason |
| `aBlockWithoutAWayToItIsStillTriedFromAPlaceOnTheWayToAnother` | No way is looked for to such a block any more, but it may be tried from where the player is |
| `aBlockCanBeLeftAtOnce` | A block can be left at once with a reason |
| `whatWentWrongStaysTheReasonWhenThereIsNowhereLeft` | A cow in the way stays the reason when no way leads to the block after that; without an earlier reason, it is that no way leads there |

## AroundTest

Looking for a place that fits, near a block.

| Test | What it checks |
|---|---|
| `theWalkEndsAtTheFirstPlaceThatFits` | The way leads to the nearest place that fits |
| `withoutAPlaceThatFitsTheNearestIsTold` | When none fits, the search tells the place nearest to the block |
| `theWayThatIsLeftIsNeverTakenForLongerThanItIs` | The estimate of what is left counts only the way to where the block is in reach, and nothing when it is |
| `ofSeveralThingsTheNearestCounts` | With several blocks to get near to, the distance and the estimate are those of the nearest |

## PickUpTest

What the AI is told of picking up what an action made drop.

| Test | What it checks |
|---|---|
| `theFirstReasonThatHoldsIsTold` | No room comes before no way, and that before the time |
| `whatThePlayerHasGotIsToldApartFromWhatStillLiesThere` | The reply has a section for each, and says where the player is |
| `itSaysWhenNothingWasGot` | Without anything, it says `got none=true` |
| `theNewsNamesKindsAndPlacesInOneLine` | For the event after a fight, one line names the kinds that the player has got, those that still lie there, and each place once |
| `whatMakesNothingDropTellsOnlyWhereThePlayerIs` | After what made nothing drop, there is no such section |
