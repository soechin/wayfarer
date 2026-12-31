# Shooting (`core/shooting`)

## AimTest

Where to look so that an arrow gets to a point.

| Test | What it checks |
|---|---|
| `getsAnArrowThereNearAndFarUpAndDown` | An arrow that is shot that way comes past the point, near and far, up and down, to all sides |
| `takesTheFlattestWay` | Of the two curves it takes the lower one |
| `shootsBesideTheMiddleOfWhatIsRightAboveOrBelow` | At what is right above or below, it aims a little beside the middle |
| `knowsWhatIsTooFarAway` | There is none for what no arrow gets to |

## DuelTest

Whether the player has enough health to stand and shoot back at archers.

| Test | What it checks |
|---|---|
| `eachArcherShootsUntilThePlayerHasKilledIt` | Each archer hits until the player has killed it and those before it, and one hit more is added |
| `aShotThatHasBegunCounts` | An archer that dies before its next shot still counts with one |
| `whoShootsMoreOftenCostsMore` | An archer that shoots more often costs more |
| `whatDoesNotShootCostsNothing` | Without an archer it costs nothing |

## FlightTest

How an arrow flies.

| Test | What it checks |
|---|---|
| `leavesTheBowWhereThePlayerLooks` | It begins to fly where the player looks |
| `movesOnAndThenGetsSlowerAndFalls` | In each tick it moves on first, and then gets slower and falls faster |
| `getsMuchSlowerInWater` | In water it gets much slower |

## MissesTest

When it is no use to shoot at something any more.

| Test | What it checks |
|---|---|
| `severalArrowsInARowWithoutAnEffectAreEnough` | After 3 arrows in a row without an effect, for each target by itself |
| `oneThatHurtsItStartsThatAnew` | An arrow that hurts it starts the count anew |

## MotionTest

How a mob moves, although the client shows it in jumps.

| Test | What it checks |
|---|---|
| `isEvenAlthoughTheClientShowsItInJumps` | The mean of the last ticks is how fast it really moves, and where it was two ticks ago |
| `standsStillAsLongAsNothingElseIsKnown` | Before it has been seen for that long, it counts as standing still |

## ShotProgressTest

What `shoot` does from tick to tick.

| Test | What it checks |
|---|---|
| `waitsForEachArrowAndThenShootsAnother` | After each arrow it waits for what comes of it, and then shoots another |
| `isOverWhenOneHasHit` | It ends as soon as one has changed what it hit |
| `waitsForWhatTheArrowThatSticksChanges` | While an arrow sticks in something that looks as before, it waits, and ends when that changes |
| `anArrowThatChangesNothingHasHitToo` | When nothing has changed after a second, the arrow that sticks counts as a hit |
| `anArrowThatIsGoneAgainHasHitToo` | The same when the arrow is gone meanwhile, as when somebody has picked it up |
| `anArrowThatHitsLateCountsWhileTheNextShotIsDue` | An arrow that sticks only when the next shot is due stops that shot |
| `whatChangesBeforeTheFirstShotIsNoHit` | What changes or sticks before the first shot is no hit |
| `shootsAsManyArrowsAsItMay` | It ends when as many arrows as it may shoot have not hit, within the most ticks it says it can take |
| `aCallWithTheMostArrowsEndsInTime` | The most arrows that a call may shoot are as many as fit into the longest time that a call may take |
| `givesUpWhenSomethingStaysInTheWay` | It ends when no shot was possible for 3 seconds longer than it takes to draw the bow |
| `waitsLongEnoughForTheFarthestArrow` | It waits as long as an arrow takes to anything 64 blocks away, however high up |

## ShotRulesTest

When not to shoot at an end crystal or a block, and the texts for the AI.

| Test | What it checks |
|---|---|
| `needsABowAndAnArrow` | Without a bow or an arrow, the reason and the hint say what is missing and how to get it |
| `letsACrystalExplodeOnlyFarAway` | An end crystal within 12 blocks of the player is refused |
| `letsNoneExplodeBesideWhatIsNotToBeHurt` | So is one whose explosion would hurt what must not be hurt |
| `leavesTheCrystalsOfPlayersAlone` | So is one that a player has placed |
| `byHandTheDistanceDoesNotMatter` | By hand, one right beside the player is allowed, but not one that would hurt somebody else |
| `sparesBlocksThatAnArrowBreaksOrLights` | So is TNT, but not a target |
| `saysThatThereIsNoCrystal` | The text when there is no end crystal |
| `saysThatTheTargetIsGone` | The text when the target is gone before the first arrow |
| `saysWhyNoArrowGetsThere` | The text for what is too far away and for what is in the way, and that `attack` breaks a cage of iron bars |
| `tellsWhatCameOfIt` | The replies for a hit on an end crystal and on a block, and for one arrow and several that missed, with and without arrows left |

## ShotTargetTest

What the AI may name to shoot at.

| Test | What it checks |
|---|---|
| `takesACrystalOrABlock` | An end crystal, also with `minecraft:` in front, or the position of a block |
| `sendsTheAiToAttackForAMob` | For a mob, the hint names `attack` |
| `saysWhatIsMissingOrTooMuch` | Neither of them, both, and a position that is not complete are refused |
