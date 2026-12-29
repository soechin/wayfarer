# Eating (`core/eating`)

## EatRulesTest

What the player may eat or drink now, and what the reply says about its effects.

| Test | What it checks |
|---|---|
| `aHungryPlayerEatsWhatIsAskedFor` | What is asked for is taken, not something else |
| `aPlayerWhoIsNotHungryCannotEat` | Most food is refused when the player is not hungry |
| `someThingsCanBeHadAnyTime` | What can be eaten any time is not |
| `whatIsNotCarriedCannotBeEaten` | It is refused, and the reason names each thing to eat or drink once |
| `whatIsHarmfulIsNotOffered` | The reason does not name what would be refused; with nothing else, the hint is to get something first |
| `whatIsNoFoodCannotBeEaten` | What is nothing to eat or drink is refused; the hint depends on whether the player carries something that is |
| `whatCanDoHarmIsRefused` | What can give a harmful effect is refused, and the reason names the effect |
| `hungerIsWorthIt` | What can only give hunger may be eaten |
| `hungerIsNotNamedAsTheHarm` | With other harmful effects, the reason names only those |
| `whatTeleportsIsRefused` | What teleports the player is refused |
| `whatHidesItsEffectIsRefused` | What does not show its effect is refused |
| `ofSeveralKindsOneMustBeNamed` | With several kinds of an item it asks which one, without the harmful ones |
| `oneOfSeveralKindsCanBeNamed` | The kind that is named is taken |
| `theOnlyKindThatIsNotHarmfulNeedNotBeNamed` | With only one kind that is not harmful, that one is taken |
| `tellsTheEffectsThatCame` | The new effects in a fixed order, each with its seconds, also when another one lasts longer |
| `anEffectCountsAgainWhenItIsLongerOrStronger` | An effect that the player had already is told when it is longer or stronger now |
| `tellsNothingWhenNoEffectCame` | Without a new effect there is nothing to tell |

## HealRulesTest

What a player who burns eats or drinks to live.

| Test | What it checks |
|---|---|
| `whoeverWillLiveEatsWhatFillsMost` | One with enough health eats the food with the most saturation |
| `whoeverWillLiveKeepsWhatIsGoodForMore` | They keep golden apples and potions, also when they live only because health comes back |
| `whoeverWouldDieHasWhatIsJustEnough` | Of what is enough, the one that gives the least |
| `whatComesBackByItselfIsNotWhatARemedyGives` | The health that comes back anyway does not make a potion enough that is not |
| `somethingOrdinaryGoesFirstIfItIsEnough` | Beef before a golden apple if it saves them, too |
| `ifNothingIsEnoughWhatGivesMostGoesFirst` | Otherwise what gives the most; food that does not make them full gives nothing yet |
| `foodThatDoesNotMakeThemFullIsBetterThanNothing` | But without anything else they eat that |
| `anEffectThatTheyHaveDoesNotCountTwice` | No second golden apple while the first one works; another effect that the player has does not matter |
| `inLavaTheyDrinkWhatKeepsItFromHurting` | In lava a potion of fire resistance, or else an enchanted golden apple, unless it works already |
| `whatIsHarmfulOrCannotBeEatenIsNotForLavaEither` | But not when it is harmful or cannot be eaten at any time |
| `whatDoesNotHelpStaysInTheInventory` | Not what is harmful, does nothing for the health, or cannot be eaten now |

## EatProgressTest

What to do in each tick while the player eats, from what the last tick brought.

| Test | What it checks |
|---|---|
| `theKeyIsHeldUntilItIsEaten` | Press the key, hold it, and let go when the server has said that it is eaten |
| `theRestOfTheAnswerIsWaitedFor` | It is done only after the ticks in which the effects arrive |
| `whatTheServerGivesBackIsNotEaten` | It is not eaten when the player has as much as before in the end |
| `whatWasEatenBeforeTheFirstBiteDoesNotCount` | Something that was eaten before the first bite does not count |
| `thePlayerMaySeemToStopForAMoment` | It goes on when it hears only a moment later that it is eaten |
| `aPlayerWhoStopsEndsIt` | It ends when the player no longer eats |
| `aPlayerWhoCannotStartEndsIt` | It ends when the player cannot start for too long |
| `aServerThatDoesNotConfirmItEndsIt` | It ends when the server does not confirm it |
| `knowsWhetherItIsEaten` | It says that it is eaten from the tick on in which the server has said so |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
