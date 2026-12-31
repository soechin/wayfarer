# Looking after a field (`core/farming`)

## CropTest

The crops that `farm` looks after.

| Test | What it checks |
|---|---|
| `aCropIsKnownByItsBlockAndByWhatPlantsIt` | `carrots` is the block and `carrot` the item; a melon stem is none |
| `eachStandsOnItsOwnGround` | Farmland, which is tilled, and soul sand for nether wart, which is not |
| `onlyWhatACropDropsIsPickedUp` | What they give, their seeds and poisonous potatoes, but no melon seeds nor dirt |

## FieldAreaTest

Where it works.

| Test | What it checks |
|---|---|
| `theCropsStandOnTopOfTheGroundBetweenTheCorners` | The two corners in any order; the crops are one above the ground |
| `whoStandsInTheRowAroundTheAreaIsStillBesideIt` | In the area and in the row of blocks around it, at any height; one farther out on each side is not |
| `aFieldThatIsTooLongIsRefused` | 32 by 32 is allowed, and one more is refused |

## WishTest

What the arguments `plant` and `leave_ripe` mean.

| Test | What it checks |
|---|---|
| `withoutAnItemOnlyWhatIsHarvestedIsPlantedAgain` | `plant` left out |
| `anItemIsPlantedWhereverTheGroundIsEmpty` | Also with `minecraft:` in front, and with ripe crops that are to stay |
| `noneLeavesTheGroundEmpty` | Nothing is planted, not even again |
| `whatAnEarlierCallHasHarvestedGivesWayToWhatIsNamedNowWhenItsSeedsAreGone` | It is planted again as long as there are seeds for it or nothing else is named, but never with `none` |
| `whatLeavesNothingToDoIsRefused` | `leave_ripe` without anything to plant |
| `whatIsNoCropIsRefusedAndACropIsNamedByItsItem` | For `carrots` the hint names `carrot`; for anything else it names all that there is |

## FieldRulesTest

What is done in each place of a field, and why some of them stay as they are.

| Test | What it checks |
|---|---|
| `onlyARipeCropIsHarvested` | One that is not ripe grows on, whatever the AI wants to plant |
| `ripeCropsStayWhenTheAiWantsSo` | With `leave_ripe` |
| `whatWasHarvestedIsPlantedAgainAlsoWithAnotherCropNamed` | The same crop comes back, but not with `none` |
| `farmlandThatHasTurnedBackIsTilledAgain` | Dirt where something was harvested |
| `theGroundIsTilledAndPlantedForTheCropThatIsNamed` | Farmland is planted, dirt and grass blocks are tilled first, and soul sand is planted with nether wart |
| `groundForAnotherCropAndPathsAreNoPartOfTheField` | Stone, paths, and soul sand for carrots; farmland and dirt for nether wart |
| `withoutACropOnlyEmptyFarmlandIsTold` | Dirt, and farmland with a melon stem, are not |
| `whatStandsOnTheGroundStays` | A melon stem and a poppy where the ground would do; on stone it does not matter |
| `wildGrassGivesWayOnlyWhereSomethingIsPlanted` | Each kind of it on dirt and on farmland; without `plant`, on a path and in the dark it stays |
| `whatSomebodyMayWantToKeepIsNoWildGrass` | Such as a sunflower, a sapling, a mushroom, leaf litter, a pumpkin, snow, a carpet and a torch |
| `inTheDarkNothingIsTilledNorPlantedButNetherWart` | With the reason |
| `whatIsNotLoadedStays` | With the reason |
| `aCropIsHarvestedOnlyWithRoomForWhatItDrops` | It takes neither seeds nor a hoe |
| `plantingTakesOneOfIt` | It takes neither a hoe nor room |
| `groundIsTilledOnlyForTheSeedsThatAreLeftAfterThePlacesThatAreReady` | Three seeds and two places that are ready: one more is tilled |
| `tillingTakesAHoeThatIsNotWorthARepairWhenItIsAboutToBreak` | Without one, and with only one that is about to break |
| `seedsInTheOffHandAreNamedWhenThereAreNoOthers` | With the next step that brings them back; with one more in the inventory, nothing is missing |
| `whereThereIsNothingToDoNothingIsMissing` | A crop that grows |
| `anAreaWithoutAFieldTellsWhatWasLookedForAndWhereItIs` | The y at which there is one, or how to find it; which ground each crop takes |
| `theNextStepFitsTheReason` | Each reason has its own next step; other reasons have the usual one |
| `whereNoWayLeadsAClosedGateIsNamed` | With and without a gate, each with its next step |

## FieldTest

A field as it is now.

| Test | What it checks |
|---|---|
| `whatCanBeDoneIsApartFromWhatIsLeft` | Without room for wheat and with a single seed, only the farmland can be planted; ripe wheat and dirt are left |
| `groundIsTilledWithMoreSeedsThanThereIsFarmlandWaiting` | Two seeds, and one block of farmland that waits |
| `noSeedsAreKeptForFarmlandThatIsGivenUp` | With one seed, dirt is tilled only once both blocks of farmland are given up |
| `theReasonIsWhatIsMissingAndOtherwiseWhatWentWrong` | Each with its place: the crop, or the ground for it |
| `whatIsCarriedIsLookedAtOnceForAllOfAKind` | The inventory is asked once for three ripe wheat |
| `whatStandsOnTheGroundIsNamed` | With the place above the ground |
| `wildGrassGoesFirstWhereSomethingIsTilledOrPlanted` | On dirt and on farmland; not where the ground is bare, nor a flower or a crop |
| `groundBelowWildGrassTakesTheSameAsBareGround` | With one seed, only the farmland can be planted; the dirt is left with the reason, and named as the ground |
| `placesAreCountedAlsoForOneCrop` | How many there are of a kind, and how many of these with one crop |
| `groundWithSomethingElseOnItIsNotYetAField` | A crop or ground that can be planted makes a field, also below grass; dirt below a flower does not, but it is not nothing |

## LanesTest

The order in which the player goes over a field.

| Test | What it checks |
|---|---|
| `oneLaneGoesUpAndTheNextOneDown` | 9 by 9 blocks in pieces of 3 by 3 |
| `itBeginsInTheCornerWhereThePlayerIs` | From the far corner everything the other way around |
| `theLanesGoAlongTheLongerSide` | 6 by 9 blocks |
| `whatIsLeftOverIsAtTheFarEnd` | 4 blocks in a row, from either end |
| `aPatchHasTheGroundAroundItsMiddle` | Its corners, but nothing beyond any of its sides |
| `whatIsBehindComesWhenNothingIsAheadTheNearestFirst` | First on ahead, then back to the nearest |

## FarmReportTest

What the reply of `farm` says.

| Test | What it checks |
|---|---|
| `aFieldThatIsDoneTakesOneLineAndWhatCameOfIt` | All counts, a line for each crop, what was picked up and what lies there; no `left` nor `stopped` |
| `aFieldInWhichNothingIsRipeIsNoError` | `growing=` |
| `ripeCropsThatAreToStayAreNotLeft` | `ripe=` |
| `whatStandsOnTheGroundIsToldWithTheNextStep` | `not_empty=` with the places |
| `whatIsLeftComesFirstWithItsReasonAndNextStep` | Its next step comes before that for what stands on the ground |
| `afterAStopTheNextStepIsToCallAgain` | When the time is over; when it is stuck, the usual one |
| `whenNothingWasDoneItIsAnErrorWithWhatKeptTheFirst` | The first reason with its place |
| `whatWasOnlyPickedUpIsToldTogetherWithWhatIsLeft` | No error, but `got` and `drops` beside what is left, with its reason and next step |
| `groundThatWasOnlyTilledIsSomethingDone` | Also when something was only planted |
| `anErrorTellsWhatWasDoneBeforeIt` | The error of a pause says how much is harvested, planted, tilled and left |
