# Fishing (`core/fishing`)

## FishRulesTest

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

## BobberTest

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

## CastProgressTest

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

## CatchesTest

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

## FishProgressTest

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
| `whenSomethingHasHappenedTheLineComesInAndIsNotCastAgain` | When the work is to wind up, the line comes in at once, and the reply says what to decide first |
