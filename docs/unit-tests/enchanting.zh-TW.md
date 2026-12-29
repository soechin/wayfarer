# 附魔（`core/enchanting`）

## EnchantRulesTest

放進附魔台的是哪一件物品、什麼時候不行、什麼時候不選某個選項，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `theLeastWornOneThatIsNotEnchantedYetIsChosen` | 有好幾把劍時，放進去的是沒附魔、磨損最少的，一樣時用第一把 |
| `aBookComesOutOfTheSmallestStack` | 有兩疊書時，從比較少的那疊拿 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `whatIsEnchantedAlreadyIsRefusedWithItsEnchantments` | 原因會列出有哪些附魔 |
| `whatNoTableEnchantsIsRefused` | 不能附魔的物品會拒絕，提示會說哪些東西要改用鐵砧附魔 |
| `theOffersAreListedWithWhatTheyNeedAndCost` | 回傳內容列出各個選項，沒有的不列 |
| `aLevelForWhichThereIsNoEnchantmentIsNoOffer` | 選了也沒有作用的選項不列；沒有別的選項時寫 `none=true` |
| `anOfferThatCostsTooMuchLapisLazuliIsRefused` | 青金石剛好夠就接受，少一個就拒絕；附魔台打開後才變少的也一樣 |
| `aBookOutOfAStackNeedsAFreeSlotOnceItIsEnchanted` | 好幾本書裡的一本需要空格，只有一本時不用 |
| `anOfferThatIsThereIsTakenFromItsLevelOn` | 剛好到需要的等級就可以，少一級就拒絕 |
| `anOfferThatIsNotThereIsRefusedWithThoseThatAre` | 原因會列出有哪些選項，或說都沒有；提示會說書櫃放在哪裡才算 |
| `inCreativeModeItCostsNothingAndNeedsNoLevel` | 創造模式沒有等級和青金石也可以選 |
| `theReplyNamesEveryEnchantmentAndWhatIsLeft` | 回傳內容列出附魔、等級和青金石 |
| `inCreativeModeTheLapisLazuliDoesNotTellWhetherItIsEnchanted` | 創造模式不花青金石，所以原因只說物品可能附魔了 |
| `anErrorAfterTheButtonSaysWhatIsKnown` | 原因會說物品可能附魔了，以及青金石有幾個時表示沒有；已經確認時說得到了哪些 |

## EnchantProgressTest

伺服器說完附魔台提供什麼了沒有，以及物品附魔了沒有。

| 測試 | 檢查什麼 |
|---|---|
| `theOffersAreThereOnceEachHasItsEnchantment` | 先等到等級，再等到每個選項的附魔 |
| `anOfferWithoutAnEnchantmentIsWaitedForOnlyASecond` | 附魔一直沒來時只等一秒 |
| `anItemThatTheServerPutsBackEndsIt` | 物品不在附魔台裡時結束 |
| `aServerThatTellsNoOffersEndsIt` | 5 秒都沒有選項時結束 |
| `theOffersComeOnlyOnceSoThatNoneIsTakenTwice` | 有了選項之後就只等物品附魔，不管附魔台顯示什麼 |
| `aServerThatDoesNotEnchantEndsIt` | 選了之後 5 秒物品還沒附魔時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |
