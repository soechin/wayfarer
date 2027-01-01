# Mining (`core/mining`)

## LodeTest

Which blocks are ore or logs, what is one kind, and what it drops.

| Test | What it checks |
|---|---|
| `anOreIsTheSameInDeepslate` | Iron ore in stone and in deepslate is one kind, and gold ore another |
| `theLogsOfATreeAreOfOneKind` | Oak logs are of a tree and drop themselves, and birch logs are another kind |
| `everyNaturalOreAndLogIsOne` | Every ore and log that a road may dig, nether gold ore, ancient debris and crimson stems can be mined |
| `otherBlocksAreNone` | Stone, blocks of raw iron, planks, stripped logs, mushroom stems and the like cannot |
| `itGivesWhatIsInItOrWithSilkTouchItself` | Diamond ore gives diamonds or itself, not cobblestone |

## VeinTest

Which blocks belong to one vein or tree.

| Test | What it checks |
|---|---|
| `blocksThatTouchAtASideAnEdgeOrACornerAreConnected` | Blocks that touch at a side, an edge or a corner belong together, and one with a gap does not |
| `theNamedBlockComesFirstAndThenTheNearestSteps` | They are listed from the named block outward |
| `thereIsAMostThatIsTaken` | At most 256 are taken |
| `whatBelongedToItCountsAlthoughItIsNoLongerConnected` | Blocks that are left of the last vein belong together although what was between them is gone |

## MineRulesTest

What is refused before the first block or left where it is, and what the errors say.

| Test | What it checks |
|---|---|
| `onlyOresAndLogsAreMined` | A stone at a position is refused, and the hint names the call with `block` and `count`, and `break_block` |
| `logsThatMayBeAPartOfABuildingAreLeftAlone` | Logs without leaves, and those that something built touches, are refused, each with the next step; a tree is not |
| `oreIsNotWastedAndTheToolItNeedsIsNamed` | When nothing carried makes the ore drop, it is refused, and the error names the pickaxe if one is known |
| `aGoodToolThatIsAboutToBreakIsKept` | When the only tool that does is worth a repair, it is refused; the error says when that is the only one of those that the AI has chosen |
| `thereMustBeRoomForWhatDrops` | Without room in the inventory it is refused |
| `nobodyMinesInWater` | In water it is refused |
| `whatWouldFallIntoLavaStays` | Ore above lava has to stay, and other ore does not |
| `aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelpOrTheWayIsMissing` | For a log that is too high, the reason says whether more blocks to stand on would help, and names dirt, which is one of those that the player uses; for one that the player does not get near, it says which ways `mine` does not take |

## AmountTest

How many blocks one call takes, and what the reply says when the right tool was missing.

| Test | What it checks |
|---|---|
| `oneStackIsTheMost` | 1 to 64 blocks can be asked for, and the error for others names these limits |
| `itGoesOnUntilThereAreEnough` | As long as there are fewer than asked for it goes on, with the right tool or without it |
| `withTheRightToolWhatWasBegunIsFinished` | With the right tool the rest of a vein, a tree or a row is taken as well, and nothing after it |
| `withoutItNotOneBlockMoreIsTaken` | Without it, it stops at exactly the number |
| `whatTheMissingToolCostsIsToldOnlyWhenOneIsMissing` | The text names the missing tool, and there is none when no tool is missing |

## WayInTest

Where the way to ore begins.

| Test | What it checks |
|---|---|
| `itBeginsWhereTheRockIsNearestToTheTarget` | On flat ground the player walks as far toward the ore as that saves steps to dig |
| `itBeginsWhereThePlayerIsWhenAWalkBringsThemNoNearer` | Right above the ore they stay where they are |
| `aLongWalkForOneBlockLessIsNotWorthIt` | They walk to a nearer place only when that is faster than to dig the steps that it saves |
| `whoCanWalkNowhereBeginsWhereTheyAre` | Without any place to walk to, it begins where they are |

## TunnelTest

The shape of a tunnel, and whether it goes on.

| Test | What it checks |
|---|---|
| `aRowIsThreeWideAndThreeHigh` | The next row is straight ahead, 3 wide and 3 high from the floor up |
| `theNextRowIsStraightAheadAndAtTheSameHeight` | After a row the tunnel ends one block farther in the same direction |
| `itCanLeadInFourDirectionsAndBeginBelowStairs` | From one place it can lead in four directions, also from the foot of stairs |
| `itGoesOnThroughALittleOfSomethingElse` | A row that is mostly of the kind is dug, and only what is of the kind counts |
| `itEndsWhereMostOfTheRowIsSomethingElse` | One that is mostly something else is not |
| `itEndsWhereSomethingHasToStay` | One with a block that has to stay is not dug, not even when it was begun |
| `itEndsWhereAPartOfTheFloorIsMissing` | One without a whole floor is not dug |
| `itDoesNotTakeAwayTheFloorOfACave` | A row whose upper blocks are the floor of a cave is not begun; one whose lowest blocks are, or with a roof below that floor, is |
| `itEndsWhereThereIsNothingToDig` | One that is all air is through, and not dug |
| `aRowThatWasBegunIsFinishedWhateverIsLeftOfIt` | What is left of a begun row is dug, although it is something else |
| `theKindIsCountedWhetherItMayBeDugOrNot` | The blocks of the kind in a row are counted before anything else is looked at |
| `aStairNeedsAFloorAndRoomToComeDown` | A stair needs a floor, and nothing that has to stay in the three blocks above it |

## FaceTest

Where a tunnel begins.

| Test | What it checks |
|---|---|
| `onFlatGroundStairsLeadStraightDownToAWholeRow` | On flat ground it begins at the foot of three stairs, where the row is whole |
| `aWallIsBetterWhenThePlayerIsThereSooner` | It begins in a wall when the walk there is shorter than the stairs take, otherwise at their foot |
| `aWholeRowIsWorthMoreThanANearOne` | A whole row farther down goes before a part of one that is nearer |
| `withoutAWholeRowTheOneThatBringsTheMostIsTaken` | Where no whole row is, the one with the most blocks of the kind is taken |
| `stairsEndWhereSomethingHasToStay` | No stairs lead through what has to stay |
| `thereIsNoneWhereNothingOfTheKindMayBeDug` | Where nothing of the kind is, or none of it may be dug, there is no place |

## MineProgressTest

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
| `whenSomethingHasHappenedNoFurtherBlockIsBegun` | When the work is to wind up, it stops with `event` before the next block |

## MineReportTest

What the reply says.

| Test | What it checks |
|---|---|
| `allOfItIsMined` | When all is mined, neither `left` nor `stopped` is there |
| `whatIsLeftIsListedByReason` | Blocks that are left are in one line for each reason |
| `whenThereAreTooFewItSaysWhy` | With fewer than asked for, `stopped` is `no_more` when nothing more could be mined |
| `whenItHasEndedEarlyItSaysWhatToDoNext` | After each `stopped`, the hint names the next step, and to get blocks first when only those are missing |
| `whenThereAreEnoughWhatIsLeftNeedsNoReason` | With enough, `left` is there without `stopped` |
| `theTorchesAreCounted` | `torches` is there when any were put up |
| `onlyTheFirstOfManyPlacesAreListed` | At most 6 places are listed; `got none=true`, `stopped` and `drops` are there when they apply |
| `withoutASingleBlockItIsAnErrorWithWhatKeptIt` | When nothing is mined, the error names what kept the first block with a reason there, or else why the call ended |
| `whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn` | When the time was over before the first block, the error says how far the nearest one is that may still be tried, and to call again for the same block |
| `whatWouldEndInTheSameWayAgainIsNotTriedAgain` | After a reason that stays the same, such as lava, the next step is another block at once |
| `withoutAWayTheNextStepIsAToolThatFindsMoreWays` | Without a way, the hint is to call `goto` to a place beside the block and then to call again; for ore it names `make_path` after `goto` |
| `whenOnlyBlocksToStandOnAreMissingTheNextStepIsToGetThem` | When only blocks to stand on are missing, the hint is to get 3 and to call again for the same log |
| `anErrorTellsHowManyAreMined` | The error of a pause says how many blocks are mined |

## GatherRulesTest

Which kinds of ground and rock a tunnel is dug for when the AI names no place.

| Test | What it checks |
|---|---|
| `groundAndRockAreGathered` | Stone, deepslate, dirt, sand, gravel, clay and the like are gathered |
| `oreAndTreesTakeThePlaceOfABlock` | For ore and logs the hint is to find one and to name its place |
| `otherBlocksAndThoseThatDropNothingAreNotGathered` | Other blocks, and those that never drop anything, are refused, and the hint names `break_block` |
| `whatDropsOnlyWithSilkTouchTakesSuchATool` | Packed ice, blue ice, brittle ice and sculk are gathered with silk touch; without it, the hint names the call with `enchantment` |
| `whatNeverDropsAnythingIsNotGatheredWithSilkTouchEither` | Powder snow and the like are refused with silk touch, too, and so are other blocks |
| `whatDropsTheSameIsTakenTogether` | Dirt, grass blocks, podzol and mycelium are taken together, stone alone |
| `forWhatRockDropsTheRockIsNamed` | For cobblestone the hint names stone, and for cobbled deepslate deepslate |

## GatherReportTest

What the reply says after digging for ground or rock.

| Test | What it checks |
|---|---|
| `enoughNeedNoReason` | With as many blocks as asked for, or more, `stopped` is not there |
| `whatLiesThereIsListedAndSoIsThatNothingCameIn` | `drops`, `got none=true`, `torches` and `stopped` are there when they apply |
| `whatTheMissingToolCostsIsTold` | `slow` is there when the right tool was missing, before the hint |
| `whenThereAreTooFewItTellsWhereToGoForMore` | `nearest` and `dist` tell of the nearest place to dig more, if one was found |
| `whenItHasEndedEarlyTheNextStepComesBeforeTheSameCall` | After each other `stopped`, the hint names what to do first, and then the same call |
| `withoutASingleBlockItIsAnErrorWithTheNextStep` | When nothing is mined, the error names the nearest place and the call that leads there, or that there is none, or else why the call ended |
| `anErrorTellsHowManyAreMined` | The error of a pause says how many blocks are mined |
