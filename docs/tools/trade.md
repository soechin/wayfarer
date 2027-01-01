# trade

Buys from and sells to a villager or wandering trader within reach. Without `item` it lists what they offer. It makes all trades that were ordered, or none. Answers when the server has done them.

## Arguments

| Name | Meaning |
|---|---|
| `trader` | Whom to trade with: the profession of a villager, such as `librarian`, or `wandering_trader`. Without it, the nearest of all |
| `item` | Id of what to get: `emerald`, `bread`. `minecraft:` in front may be left out. An enchanted book is told apart by its enchantment and a potion by its effect, in brackets: `enchanted_book[mending]`, `tipped_arrow[healing]`. Without it the tool only lists what is offered |
| `pay` | Id of one of the things that are paid for it: `wheat`. Only needed when several offers give the same item. Only with `item` |
| `count` | How many times to take the offer, 1 to 64. Without it once. Only with `item` |

To sell wheat, buy the emerald that is offered for it: `item=emerald pay=wheat`.

## Reply

Without `item`:

```
OK trader=farmer level=2 pos=12,64,-5
offers
- emerald n=1 price=wheat:20 left=16 can_pay=2
- bread n=6 price=emerald:1 left=12 can_pay=9
- enchanted_book n=1 enchantments=mending:1 price=emerald:30,book:1 left=12 can_pay=0
```

With `item=bread` and `count=5`:

```
OK got=bread n=30 carry=33 paid=emerald:5 left=7 trader=farmer level=2 pos=12,64,-5
```

| Key | Meaning |
|---|---|
| `trader` | The profession of the villager, or `wandering_trader` |
| `level` | The level of the villager, from 1 to 5. A higher one has more offers. A wandering trader has none |
| `pos` | Where they stand |
| `offers` | One line for each offer, in the order of the trader, with what it gives |
| `n` | How many of it one trade gives; with `got`, how many came in altogether |
| `kind`, `enchantments`, `name` | What is special about the item, as in [get_status](get_status.md#items) |
| `price` | What one trade costs now, one or two things |
| `left` | How many more times the offer can be taken; 0 when it is sold out |
| `can_pay` | How many times the player can pay for it with what they carry |
| `carry` | How many of what they got the player carries now |
| `paid` | What all trades have cost |

## How it trades

### With whom

- With the nearest of those that `trader` names, or of all without it, that trades now and that the player sees and reaches from where they stand, 3 blocks from the eyes in survival mode. When there is none, the player [walks to where they reach the nearest](README.md#getting-within-reach). [get_surroundings](get_surroundings.md#mobs) tells where the villagers are and which professions they have.
- Another one can be the nearest at the next call, so the reply always names the trader and where they stand. For the same reason an offer is named by what it gives, and not by a number.
- Babies, nitwits, villagers without a profession and those asleep are passed over. When there is nobody else, the reason counts them. For one without a profession or asleep, the hint says first what helps, and then to look for others.
- A villager without a profession takes one from a block for it that nobody uses, such as a lectern. By day it notices the block within 2 seconds and walks there. The tool does not wait for that, and the client is not told which blocks are in use. With `trader`, the reason counts those without a profession too, because they can still get the one that was asked for.
- The player looks at the trader and clicks on them. A name tag or spawn egg in hand would be used on them instead, and shears would cut the leads of a wandering trader's llamas, so the player takes something else in hand first.
- The screen of the trader is usually open for less than a second, and closes then.

### Which offer

- The one that gives `item`. When there are a plain and an enchanted one, `bow` means the plain one.
- When several give it for different things, or when several enchanted books are offered, nothing is traded, and the error lists them. `pay`, or the name with the brackets, tells them apart.
- Of offers that differ only in the numbers, the cheapest that can be taken so often.

### What it costs

- `price` is what the trader takes now. Vanilla: a price rises when an offer is taken often, and falls for a Hero of the Village, for a player who has cured the villager, and a little with every trade.
- So it can fall while the tool trades. It then goes on for less, and `paid` counts what is gone from the inventory. When the price rises meanwhile, it stops.
- A villager can rise a level by trading. `level` is the one afterwards, and there are new offers then.
- Only plain items are given away, exactly as the offer asks for them. What is renamed, enchanted or damaged stays, although the trader would take it. So does what the player wears or has in the off hand.
- Out of the smallest stacks first, because that empties the most slots. This is the rule of [chest](chest.md) and [drop](drop.md).

### Doing it

- When the offer is sold out, the player carries too little, or there is no room for everything that comes in, nothing is traded, and the reason has the numbers. Slots that what is paid leaves empty count as room.
- The tool puts in what the trades cost. The server tells what lies there, and the tool looks at the offer and the room once more before it takes what comes out. It does as many trades at once as fit into the slots, usually a whole stack of what is paid.
- `OK` means that the server has done every trade and has put all that came out into the inventory. The tool asks for the trades first and to put that away after it, and waits each time until the server has told what is there. It never goes by what the client expects.
- For each question it waits up to 5 seconds.
- A trade cannot be undone.

### Something in the way

It waits, for at most 3 seconds, while:

- the player has a screen open
- the player uses an item, such as a shield

What is in front of the trader is not waited for, not even a mob that walks past: the player [walks around it](README.md#getting-within-reach), and the error names it when they cannot.

### Ending

When it ends for any reason:

- The trade closes, also when the server opens it only after that. If the player closes it themselves, that ends it too.
- What was put in to pay and not used comes back. When it ends early, the server does that, and it can be in another slot then.
- The reason says how many trades are done, and which may be:

  ```
  ERR PAUSED | the user paused you while trading with the farmer at 12,64,-5; before that you made 6 of 10 trades: emerald:6 for wheat:120; you took emerald:3 for wheat:60, so that may be done already; it is not if you still carry 80 wheat | hint=call get_status until it no longer says paused=true, then go on
  ```

- The mouse stays free if it was, and the keyboard input comes back.

## Limits

- **Which of several with the same profession** cannot be chosen. The player has to go closer to the one that is meant.
- **Why a trade does not open** the client is not told. Someone else can be trading there, the villager can have no offers, or the server does not allow it. The reason names all three, after 5 seconds.
- **Sold out**: a villager makes its offers again at its workstation, up to twice a day. A wandering trader never does.
- **Special things to pay**: some offers of a data pack ask for an item with a certain property. The tool pays only with one that has that property and nothing else.
- **An item on the ground**: if the player picks something up in the moment when the server trades, a part of what comes out can fall on the ground. The reason says so. If it is one of the things to pay, `paid` can be too low. When the offer also runs out or gets cheaper in that moment, and there is no room for what is not paid after all, the reason only says that the server did not answer, and that the trades may be done.

## Errors

- `INVALID_ARGUMENT`
  - There is no such item, or no such profession.
  - `count` is not from 1 to 64, or `count` or `pay` is given without `item`.
  - Several offers give the item. The reason lists them.
- `NOT_IN_WORLD`: the player is outside a world, or left the world while trading.
- `CANNOT_REACH`: nobody to trade with is around, or nobody of the profession that was asked for, the player does not [get within reach](README.md#getting-within-reach) of the nearest, or from everywhere near they are behind something. The reason says where they are, and what is in front.
- `NO_ITEM`
  - The trader does not give the item, or not for `pay`. The reason says what they give.
  - The offer is sold out, or cannot be taken so often.
  - The player carries too little to pay with. The reason says how much.
- `NOT_ALLOWED`
  - Those around are babies, nitwits, without a profession or asleep.
  - There is no room for everything that comes in. The reason says for how many trades there is.
  - The player is in spectator mode.
- `NOT_TRADED`
  - For 3 seconds the player had a screen open or was using an item, or something else kept them from clicking on the trader.
  - The trade did not open within 5 seconds, or it was closed too early.
  - The trader raised the price or dropped the offer meanwhile.
  - The server did not do all trades.
  - The server had not answered after 5 seconds, or had put the items back.
  - The player picked something up meanwhile, and there is no room any more for the rest. The reason says when a part of it falls on the ground.
  - The player respawned or changed dimension.
  - The AI cancelled the call. It does not see this reply.
- `DEAD`: the player is dead, or died while trading.
- `BUSY`: another action is already running.
- `ATTACKED`: a mob [attacked](README.md#fighting-back).
- `INTERRUPTED`: something [happened to another player](README.md#when-something-happens-to-another-player) that the AI did not know of yet.
- `IN_LAVA`: the player [got into lava](README.md#out-of-lava).
- `PAUSED`: the player paused the AI, before or while trading.
- `TIMEOUT`: it did not end in the time it can take, for example because a singleplayer game stayed paused. It is cancelled.

## Tests

### TradeGameTest

The offers are set by command, so that none is random. What the player carries is compared on the server and on the client.

Listing and trading:

- The list has the price with demand and that of a Hero of the Village, an offer that is sold out, an enchanted book, and does not count renamed wheat.
- Wheat is sold and bread is bought, with and without `count`. The renamed wheat stays, and the server has counted each trade.
- Ten trades out of four stacks of wheat, and three swords, which do not stack.
- A villager that thinks lowers its price during five trades and rises a level. `paid` and `level` tell it.
- An emerald for wheat or potatoes, and two enchanted books, are told apart by `pay` and by the enchantment.
- A wandering trader takes bottles of water and not a potion of healing, and gives tipped arrows.
- With every slot taken, two trades find room because all emeralds are paid.
- A name tag in hand is not used on the villager, and shears in hand do not cut the lead between a wandering trader and a llama.
- Of two in reach, the nearest is taken, and with `trader` the farther one that has that profession.

Refused, with nothing traded:

- `NO_ITEM`: too little wheat with renamed wheat and wheat in the off hand, a damaged and an enchanted sword, sold out, nearly sold out, and an item or a thing to pay that is not in the offers.
- `NOT_ALLOWED`: room for one of two trades, a baby, a nitwit, one without a profession, one asleep, and spectator mode.
- `CANNOT_REACH`: nobody there, and nobody of that kind. To one that is too far away, behind glass or behind a mob the player walks.
- `INVALID_ARGUMENT`: several offers, items and professions that do not exist, `count` and `pay` alone, 0 and 65.

Stopped:

- One that trades with someone else does not open, and the next call right after that works.
- A server that takes the items back, one that never answers, and one that stops answering when it is asked to trade, are named as the reason. With the last one the reply says that the trades may be done.
- When the server hears of the clicks half a second late and the player picks up dirt meanwhile, the tool waits for it.
- When dirt takes the room before or while trading, or just before the server puts away what came out or what is not paid after all, the reply says so, what does not fit lies on the ground, and the rest comes back.
- When the price rises meanwhile, nothing is traded. When the offer runs out meanwhile, two of three trades are done, and the reply says so.
- B stops it while the trade is open, tried 0 to 8 ticks after it opened. Either everything comes back or everything is traded, and the reply never hides that it is traded.
- When the trade is closed right after the server has traded, the reply says that it may be done or that it is.
- A trade that opens only after the call was cancelled is closed.

### Not checked in the game

- Waiting while the player has a screen open or uses an item. It works as with a crafting table, see [craft](craft.md#craftgametest).
- A price that falls for a player who has cured the villager. The tool reads the price as with a Hero of the Village.
