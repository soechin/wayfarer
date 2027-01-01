# Trading (`core/trading`)

## OfferTest

What a trader offers and how often it can be taken.

| Test | What it checks |
|---|---|
| `whatAPotionHoldsAndTheEnchantmentsAreInBrackets` | A potion is named with its effect and a book with its enchantments; anything else is only the id |
| `theIdOrOneOfTheEnchantmentsIsEnoughToNameIt` | The id alone, the full name and one of several enchantments mean the book; another enchantment does not |
| `whatRunsOutFirstLimitsHowOftenItCanBePaid` | With two things to pay, the one that runs out first counts |
| `theSlotsLimitHowManyTradesAreDoneAtOnce` | No more at once than one slot holds of each thing to pay, and the mouse of what comes out |
| `oneTradeIsAlwaysDone` | One trade is done even when it gives more than a stack |
| `itIsAsGoodAsBeforeUnlessItCostsMoreOrIsAnotherOne` | A lower price is fine; a higher one, something else to pay or something else to get is not |

## TraderRulesTest

Whom the player trades with.

| Test | What it checks |
|---|---|
| `theNearestThatTradesIsTaken` | The nearest is taken, and one that does not trade is passed over |
| `oneThatThePlayerCannotClickOnIsPassedOver` | One behind something or out of reach is passed over for one farther away that can be clicked on |
| `saysHowFarTheNextOneIs` | The reason when the nearest is out of reach |
| `allThatThePlayerCannotClickOnFromHereAreWorthTheWay` | All that are too far away or behind something are told, the nearest first, and none when the player can click on one from where they stand |
| `saysWhatIsInFrontOfIt` | The reason when something is in front of it |
| `saysWhenThereIsNone` | The reason when nobody is around |
| `theNearestWithTheProfessionThatIsAskedForIsTaken` | With a profession, or the wandering trader, the nearest of those is taken, and nobody else |
| `whoHasNoProfessionCanStillGetTheOneThatIsAskedFor` | When nobody with the profession trades now, the reason counts the villagers without one too, but not for the wandering trader |
| `saysWhenThereIsNoneOfThatProfession` | The reason when there is none with the profession, and the hint names what find_mobs takes |
| `saysHowToNameATrader` | The reason when there is no such profession |
| `countsWhyNoneTrades` | The reason counts the babies, nitwits, those without a profession and those asleep |
| `tellsWhatHelpsToKnowAboutEachReason` | The hint says that a nitwit never trades. How a villager gets a profession comes before the search for others |

## TradeRulesTest

Which offer is taken, why nothing is traded, and what the replies say.

| Test | What it checks |
|---|---|
| `theListIsInTheOrderOfTheTrader` | The list of offers, with the price, how often it can be taken and paid for, and the enchantments |
| `aWanderingTraderHasNoLevel` | Its replies have no level |
| `theOfferIsFoundByWhatItGives` | The offer that gives the item is taken |
| `whatItDoesNotGiveIsRefused` | The reason names all that the trader gives, each once |
| `severalWaysToGetItAreListedAndNoneIsTaken` | With other things to pay or other enchantments, the reason lists the offers and the hint says how to tell them apart |
| `whatIsPaidTellsThemApart` | `pay` picks one of them, also by the second thing to pay |
| `whatItDoesNotTakeIsRefused` | The reason says what can be paid instead |
| `thePlainOneIsMeantWhenThereIsAnEnchantedOneAsWell` | The id alone means the plain one when there are both |
| `ofThoseThatDifferOnlyInTheNumbersTheCheapestIsTaken` | The cheapest is taken, or a dearer one when only that can be taken so often |
| `whatIsSoldOutIsRefused` | The reason says that it is sold out, or how often it can still be taken; exactly that often is no problem |
| `tooLittleToPayWithIsRefused` | The reason says how much of what is lacking; exactly enough is no problem |
| `everythingThatComesOutNeedsRoom` | The reason says for how many trades there is room; exactly enough is no problem |
| `theReplyTellsWhatCameInAndWhatWasPaid` | The reply after five trades, and after one for two things |
| `whatWasPaidIsNotReckonedFromThePrice` | When the price fell in between, the reply has what was really paid |
| `whyOnlyAPartWasTradedIsTold` | The reasons when the server refuses, the room is gone or the offer has changed, before the first trade and after some |
| `whatFallsOnTheGroundIsTold` | The reason when there is no room any more, before the first trade and after some |
| `anErrorInBetweenSaysWhatIsKnown` | The reason says how many trades are done, which may be, and how to tell that they are not |
