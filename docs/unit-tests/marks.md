# Marks in the world (`core/marks`)

## TrailTest

The line on the floor along the rest of a walk.

| Test | What it checks |
|---|---|
| `theLineBeginsHalfAStepBeforeThePlayer` | It gets its full strength within half a step from there, lies just above the floor, and has the same width everywhere near the player |
| `itTellsWhereThePlayerSprints` | It has the color of a sprint as far as the player sprints, and goes over into the other within half a block; for a player who walks it has only the other |
| `itEndsAtTheBlockOfTheGoal` | Nothing of it is in the block of the target, which has a mark of its own |
| `itGoesOnToAGoalFarAwayWithoutFading` | To a target 60 blocks away it is as strong everywhere, and has few pieces where it goes straight on |
| `farAwayItFacesThePlayerAndIsWider` | Near the player it lies flat; far away its side is at right angles to where they look, and it gets wider with the distance |
| `itDoesNotTwistWhereItRisesOverTheEyes` | Up from below the eyes to above them, its sides do not change places |
| `nothingJumpsWhenThePlayerGetsToTheNextStep` | Each place on it is as strong right before a step is reached as right after |
| `itGoesAroundACornerInACurve` | At a corner it is nearer to the inside than the middle of the block |
| `itRisesBeforeAHigherStepAndSinksAfterIt` | Up and down a step it changes its height before the edge or after it, so that it is never inside a block |
| `straightUpItStaysAsWide` | On a ladder it is as wide as on the way there, also when the walk begins at its foot |
| `aRoadCanBeginWithTheSamePlaceTwice` | A first step to the same place does no harm |

## FramesTest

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

## LingeringTest

How long a mark stays that is there only for a moment.

| Test | What it checks |
|---|---|
| `whatIsThereForAMomentStaysForAWhile` | It is shown for 15 ticks from its beginning |
| `whatIsThereForLongerGoesAtOnce` | After 15 ticks it is gone in the tick in which it ends |
| `somethingNewIsShownAtOnceAndHasItsOwnTime` | The next mark takes the place of one that stays, and has 15 ticks of its own |
| `afterClearingNothingStays` | A pause or a hidden HUD takes away what stays |

## OpeningTest

The sides of the hole that is left when the blocks are dug. These get the tint.

| Test | What it checks |
|---|---|
| `twoBlocksBesideEachOtherAreOneHole` | Two blocks beside each other have no side between them |
| `withoutBlocksThereIsNoHole` | With nothing to dig there is nothing to show |
| `everySideFacesOutward` | The corners of each side are on that side of the block, and in the order that makes it face outward |
