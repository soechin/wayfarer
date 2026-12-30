# Getting out of lava (`core/escaping`)

## EscapeProgressTest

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

## DugEdgeTest

What to dig when the edge of the lava is too high to climb.

| Test | What it checks |
|---|---|
| `aWallIsDugForTheWholeBody` | In a high wall, the 2 blocks above the height of the lava |
| `anEdgeOneBlockTooHighIsLowered` | Only the block that is there |
| `whatIsDugSoonerGoesFirst` | A place farther away where the blocks take less time |
| `whatHasToStayIsAWall` | Not where a block has to stay |
| `whatElseHurtsStaysThere` | What hurts there and is no block does so in the dug world, too |
| `aLowCeilingIsDugOverTheEdge` | Also the block over the player's head, where they climb |
| `aCeilingRightAboveTheLavaIsDugOnTheWay` | And one that is right above the lava on the way |
| `whoeverIsAtTheBottomDigsAboveTheSurface` | From the bottom it is the same, after coming up |
| `nothingElseIsRoom` | What is lower or higher stays as it is, and so do lava and what is not loaded |

## EscapeTriesTest

When a player who is in lava looks for a way out.

| Test | What it checks |
|---|---|
| `whoeverGetsIntoLavaLooksAtOnce` | Looks at once after getting into it |
| `withoutAWayTheyLookAgainAfterAWhile` | When there is no way, they look again only after the wait |
| `whoeverIsStillInLavaAfterTryingWaitsFromThenOn` | After trying in vain, the wait begins when that is over |
| `bobbingUpDoesNotEndTheWait` | One who bobs up into the air and falls back goes on waiting |
| `whoeverWasOutLooksAtOnce` | One who stood outside and gets into lava again looks at once |
| `whoeverGotOutByThemselvesLooksAtOnceToo` | So does one who fell back in right after getting out, even from the air |

## SplashTest

What a player who falls does with a bucket of water, and when.

| Test | What it checks |
|---|---|
| `doesNothingWhenTheFallDoesNotHurt` | A fall that does not hurt is left alone |
| `getsReadyUntilTheGroundIsWithinReach` | They take the bucket in hand, and pour as soon as a click puts the water there |
| `takesTheWaterBackOnceTheyAreInIt` | They wait until they are down, take the water back, and are done when it is gone |
| `givesUpWaterThatStaysThere` | After 20 tries the water stays there |
| `triesAsOftenWithTheNextWater` | After the next fall they have 20 tries again |
| `countsTheTriesAlsoWhenTheWaterIsGoneInBetween` | When the server puts the water back each time, it is over after 20 tries, too |
