# Enchanting (`core/enchanting`)

## EnchantRulesTest

Which item goes into an enchanting table, why none does, why an offer is not taken, and what the replies say.

| Test | What it checks |
|---|---|
| `theLeastWornOneThatIsNotEnchantedYetIsChosen` | Of several swords, the least worn plain one goes in, and of equal ones the first |
| `aBookComesOutOfTheSmallestStack` | Of two stacks of books, the smaller one gives the book |
| `whatIsNotInTheInventoryIsRefused` | The hint tells what to do with something that is worn |
| `whatIsEnchantedAlreadyIsRefusedWithItsEnchantments` | The reason lists the enchantments |
| `whatNoTableEnchantsIsRefused` | An item that cannot be enchanted is refused, and the hint tells what an anvil enchants instead |
| `theOffersAreListedWithWhatTheyNeedAndCost` | The reply lists the offers, and leaves out one that is not there |
| `aLevelForWhichThereIsNoEnchantmentIsNoOffer` | An offer that would do nothing is left out, and without any other the reply says `none=true` |
| `anOfferThatCostsTooMuchLapisLazuliIsRefused` | Exactly enough lapis lazuli is accepted and one too few refused, also when it went missing only after the table opened |
| `aBookOutOfAStackNeedsAFreeSlotOnceItIsEnchanted` | One of several books needs a free slot, and a single one does not |
| `anOfferThatIsThereIsTakenFromItsLevelOn` | Exactly the level it needs is enough, and one less is refused |
| `anOfferThatIsNotThereIsRefusedWithThoseThatAre` | The reason lists the offers there are, or says that there are none, and the hint tells where a bookshelf counts |
| `inCreativeModeItCostsNothingAndNeedsNoLevel` | Without level and lapis lazuli, an offer is taken in creative mode |
| `theReplyNamesEveryEnchantmentAndWhatIsLeft` | The reply lists the enchantments, the level and the lapis lazuli |
| `inCreativeModeTheLapisLazuliDoesNotTellWhetherItIsEnchanted` | The reason says only that the item may be enchanted, because creative mode takes no lapis lazuli |
| `anErrorAfterTheButtonSaysWhatIsKnown` | The reason says that the item may be enchanted and with how much lapis lazuli it is not, or once it is confirmed, with what |

## EnchantProgressTest

Whether the server has told what the table offers, and whether it has enchanted the item.

| Test | What it checks |
|---|---|
| `theOffersAreThereOnceEachHasItsEnchantment` | It waits for the levels, and then for the enchantment of each of them |
| `anOfferWithoutAnEnchantmentIsWaitedForOnlyASecond` | An enchantment that does not come is waited for a second |
| `anItemThatTheServerPutsBackEndsIt` | It ends when the item is not in the table any more |
| `aServerThatTellsNoOffersEndsIt` | It ends after 5 seconds without any offer |
| `theOffersComeOnlyOnceSoThatNoneIsTakenTwice` | After the offers it only waits until the item is enchanted, whatever the table shows |
| `aServerThatDoesNotEnchantEndsIt` | It ends 5 seconds after an offer was taken when the item is still not enchanted |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |
