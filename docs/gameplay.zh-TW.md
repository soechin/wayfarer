# 玩法

一般玩家在 Minecraft 裡會做哪些事，AI 目前做得到哪些。照玩家想做的事分類，不照工具分類，這樣也看得出還缺什麼。

- 這是一張地圖，不是計畫：沒有工具的那幾行，只表示 Minecraft 有這種玩法，不表示一定會做。下一個功能怎麼挑，寫在 [AGENTS.zh-TW.md](../AGENTS.zh-TW.md#下一步做什麼)。
- 怎麼運作、確切的限制在哪裡，寫在各[工具](tools/README.zh-TW.md)的頁面。這裡只寫玩家會覺得少了什麼。

| 記號 | 意思 |
|---|---|
| ✅ | 用工具能從頭做到尾 |
| 🟡 | 只做得到一部分，或只能一步一步做；備註寫出缺什麼 |
| ⬜ | 沒有工具做得到 |
| 🚫 | 工具故意不做，這是安全規則 |

記號只看工具做不做得到，不表示已經有 AI 在實際遊玩時做到過。

## 通往終界龍的路

從零開始的世界會經過的階段，以及每個階段裡玩家最先遇到的缺口。

| 階段 | 需要什麼 | | 最先缺的 |
|---|---|---|---|
| 木頭和石頭 | 工具、過夜的地方、床 | ✅ | |
| 安家 | 房子、會再長出來的食物、儲物箱 | ✅ | |
| 鐵 | 鐵製工具、盔甲、盾牌、桶子 | ✅ | |
| 鑽石 | 往下的路、鑽石、黑曜石 | ✅ | |
| 附魔 | 附魔台和書櫃、鐵砧 | ✅ | |
| 地獄 | 傳送門、去程和回程 | ✅ | |
| 終界之眼 | 烈焰桿和終界珍珠 | ✅ | |
| 要塞 | 去要塞的路、終界傳送門 | ✅ | |
| 終界龍 | 終界水晶、終界龍 | ✅ | |
| 打倒終界龍以後 | 外圍的島、終界城、鞘翅 | ⬜ | 終界折躍門和飛行 |

## 移動

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 走路、疾跑、跳躍、爬最高 3 格的牆 | ✅ | [goto](tools/goto.zh-TW.md) | |
| 打熄擋路的火 | ✅ | [goto](tools/goto.zh-TW.md#火)、[make_path](tools/make_path.zh-TW.md)、[break_block](tools/break_block.zh-TW.md) | |
| 穿過門、柵欄門和地板門 | ✅ | [goto](tools/goto.zh-TW.md)、[switch_block](tools/switch_block.zh-TW.md) | |
| 挖穿岩石、上懸崖、跨過空隙和熔岩 | ✅ | [make_path](tools/make_path.zh-TW.md) | |
| 過河、過海 | ✅ | [sail](tools/sail.zh-TW.md)、[make_path](tools/make_path.zh-TW.md) | `make_path` 用搭橋的方式。玩家只有要上岸或撿船時才游泳 |
| 潛水、在水下做事 | ⬜ | | |
| 爬梯子、藤蔓和鷹架 | ✅ | [goto](tools/goto.zh-TW.md#梯子藤蔓和鷹架) | |
| 坐船 | ✅ | [sail](tools/sail.zh-TW.md) | 不走冰面和流動的水。岸最多比水高一格，而且這種岸帶不走船 |
| 騎馬、熾足獸之類的 | ⬜ | | |
| 坐礦車 | ⬜ | | 鐵軌可以用 [place_block](tools/place_block.zh-TW.md) 鋪 |
| 用鞘翅滑翔 | ⬜ | | [equip](tools/equip.zh-TW.md) 可以穿上鞘翅 |
| 丟終界珍珠移動 | ⬜ | | |
| 找某種生態域或結構 | 🟡 | [find_blocks](tools/find_blocks.zh-TW.md)、[find_mobs](tools/find_mobs.zh-TW.md) | 只看得到 64 格和 128 格內。能從更遠的地方找的只有[要塞](tools/use.zh-TW.md#找要塞) |
| 記住回去的路 | ✅ | [find_places](tools/find_places.zh-TW.md)、[write_note](tools/write_note.zh-TW.md)、[read_notes](tools/read_notes.zh-TW.md) | |
| 看地圖或羅盤 | ⬜ | | [get_status](tools/get_status.zh-TW.md) 會說座標 |

## 挖掘和放置

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 破壞一格方塊 | ✅ | [break_block](tools/break_block.zh-TW.md) | |
| 挖礦脈、砍樹、採集石頭、沙子或泥土 | ✅ | [mine](tools/mine.zh-TW.md) | |
| 挑工具，例如有幸運或絲綢之觸的 | ✅ | [break_block](tools/break_block.zh-TW.md#ai-指定的工具)、[mine](tools/mine.zh-TW.md#工具) | |
| 把地整平、挖出一個房間 | ✅ | [level_ground](tools/level_ground.zh-TW.md) | |
| 放一個方塊，並選擇怎麼擺 | ✅ | [place_block](tools/place_block.zh-TW.md) | 放在單個儲物箱旁邊的儲物箱，會跟它合併成大型的 |
| 舀水、倒水、做黑曜石 | ✅ | [use](tools/use.zh-TW.md) | |
| 隨處倒熔岩、點會蔓延的火 | 🚫 | [use](tools/use.zh-TW.md#哪裡能倒熔岩) | |
| 點燃營火和蠟燭 | ✅ | [use](tools/use.zh-TW.md#營火和蠟燭) | |
| 點燃 TNT | ⬜ | | |
| 剝樹皮、鏟出土徑、幫銅上蠟和除鏽 | ✅ | [use](tools/use.zh-TW.md) | |
| 用刷子清可疑的沙和可疑的礫石 | ⬜ | | |

## 製作

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 照配方手冊合成 | ✅ | [craft](tools/craft.zh-TW.md) | |
| 合成配方手冊裡沒有的東西 | ⬜ | | 火藥球、加了火藥球的煙火、複製旗幟和書、皮革盔甲染色 |
| 用各種熔爐燒東西、煮食物 | ✅ | [smelt](tools/smelt.zh-TW.md) | |
| 用營火煮食物 | ✅ | [use](tools/use.zh-TW.md#用營火煮食物) | |
| 切石頭 | ✅ | [cut_stone](tools/cut_stone.zh-TW.md) | |
| 做獄髓裝備、在盔甲上加紋飾 | ✅ | [smith](tools/smith.zh-TW.md) | |
| 附魔、修理、合併、取名字、去掉附魔 | ✅ | [enchant](tools/enchant.zh-TW.md)、[anvil](tools/anvil.zh-TW.md)、[grindstone](tools/grindstone.zh-TW.md) | |
| 用修補附魔，靠經驗修東西 | ✅ | [自己會做](tools/README.zh-TW.md#用經驗修補) | |
| 釀藥水、用瓶子裝水 | ✅ | [brew](tools/brew.zh-TW.md)、[use](tools/use.zh-TW.md) | |
| 用堆肥箱做骨粉 | ✅ | [use](tools/use.zh-TW.md#做骨粉) | |
| 用紡織機或製圖台 | ⬜ | | |

## 農耕和動物

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 犁地、播種、收成一整塊田 | ✅ | [farm](tools/farm.zh-TW.md)；只處理一格時用 [use](tools/use.zh-TW.md)、[place_block](tools/place_block.zh-TW.md#種植)、[break_block](tools/break_block.zh-TW.md) | `farm` 照顧小麥、胡蘿蔔、馬鈴薯、甜菜根和地獄疙瘩，要種的地方有野草也會先清掉；其他會長的東西要一格一格來 |
| 用骨粉催熟作物和樹苗 | ✅ | [use](tools/use.zh-TW.md#用骨粉催熟) | |
| 補種樹苗 | ✅ | [place_block](tools/place_block.zh-TW.md#種植) | |
| 獵動物 | ✅ | [attack](tools/attack.zh-TW.md#打獵) | |
| 剪羊毛、擠奶、繁殖動物 | ✅ | [use](tools/use.zh-TW.md#用在動物上) | |
| 用食物或拴繩把動物帶進柵欄 | 🟡 | [pen_animal](tools/pen_animal.zh-TW.md) | 只能用拴繩，一次一隻；比柵欄門寬的動物不行，例如馬 |
| 馴服狼、貓和鸚鵡 | ✅ | [use](tools/use.zh-TW.md#馴服) | |
| 馴服馬之類的 | ⬜ | | |
| 讓馴服的狼、貓或鸚鵡坐下、站起來 | ✅ | [order_pet](tools/order_pet.zh-TW.md) | |
| 用食物治療馴服的狼或貓 | ✅ | [use](tools/use.zh-TW.md#治療寵物) | |
| 採蜂蜜和蜂巢 | ✅ | [use](tools/use.zh-TW.md#蜂蜜和蜂巢) | |
| 釣魚 | ✅ | [fish](tools/fish.zh-TW.md) | |

## 建築

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 自己設計房子並蓋出來，包括家具 | ✅ | [build](tools/build.zh-TW.md) | |
| 把設計留著，之後再蓋一次 | ✅ | [write_design](tools/write_design.zh-TW.md)、[build_design](tools/build_design.zh-TW.md) | |
| 照別人做好的設計蓋 | ✅ | [read_design](tools/read_design.zh-TW.md)、[build_design](tools/build_design.zh-TW.md) | |
| 拆掉建築 | ✅ | [tear_down](tools/tear_down.zh-TW.md) | |
| 把一個地方照亮，不讓怪物生成 | ✅ | [find_dark_places](tools/find_dark_places.zh-TW.md)、[place_block](tools/place_block.zh-TW.md)、[build](tools/build.zh-TW.md) | `mine`、`make_path` 和 `level_ground` 會自己插火把 |
| 在告示牌上寫字 | ✅ | [write_text](tools/write_text.zh-TW.md) | |
| 替告示牌染色、讓字發光 | ⬜ | | |
| 掛物品展示框和繪畫、擺盔甲座 | ⬜ | | |
| 把花種進花盆、把唱片放進唱片機 | ⬜ | | |
| 設定烽火台 | ⬜ | | |

## 物品和儲物箱

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 穿盔甲、拿盾牌 | ✅ | [equip](tools/equip.zh-TW.md) | |
| 副手拿別的東西，例如不死圖騰 | ✅ | [equip](tools/equip.zh-TW.md#非慣用手) | |
| 撿起地上的東西，包括死亡時掉的 | ✅ | [get_surroundings](tools/get_surroundings.zh-TW.md#掉落物)、[goto](tools/goto.zh-TW.md)、[respawn](tools/respawn.zh-TW.md) | |
| 丟掉東西，或丟給別人 | ✅ | [drop](tools/drop.zh-TW.md) | |
| 用儲物箱、木桶、界伏盒和終界箱 | ✅ | [chest](tools/chest.zh-TW.md) | |
| 記得哪個儲物箱裡有什麼 | ✅ | [find_places](tools/find_places.zh-TW.md) | 是玩家關上它時的內容 |
| 把界伏盒當成隨身的箱子 | 🟡 | [place_block](tools/place_block.zh-TW.md)、[chest](tools/chest.zh-TW.md)、[break_block](tools/break_block.zh-TW.md) | 要放在地上才看得到裡面有什麼 |
| 用漏斗、發射器、投擲器和合成器 | ⬜ | | |
| 用束口袋 | ⬜ | | |

## 戰鬥和保命

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 用劍或斧頭加上盾牌戰鬥 | ✅ | [attack](tools/attack.zh-TW.md)；被攻擊時[自己還手](tools/README.zh-TW.md#自己還手) | |
| 用弓射擊 | ✅ | [attack](tools/attack.zh-TW.md#弓)、[shoot](tools/shoot.zh-TW.md) | 只射沒有路能過去的生物 |
| 用弩射擊、丟三叉戟 | ⬜ | | |
| 丟飛濺藥水、雪球和雞蛋 | ⬜ | | |
| 打不過時逃走 | ✅ | [attack](tools/attack.zh-TW.md#會打死玩家的戰鬥) | |
| 閃開箭，或用盾擋下 | ✅ | [自動](tools/README.zh-TW.md#閃躲) | |
| 把火球打回去 | ✅ | [自動](tools/README.zh-TW.md#火球) | |
| 從高處掉下來時用水接住 | ✅ | [自動](tools/README.zh-TW.md#墜落) | |
| 離開熔岩，並把火滅掉 | ✅ | [自動](tools/README.zh-TW.md#離開熔岩) | |
| 浮在水面上 | ✅ | [自動](tools/README.zh-TW.md#在水裡) | |
| 吃東西、喝牛奶和藥水 | ✅ | [eat](tools/eat.zh-TW.md) | |
| 吃有害的東西 | 🚫 | [eat](tools/eat.zh-TW.md) | |
| 睡覺，並在床邊重生 | ✅ | [sleep](tools/sleep.zh-TW.md)、[respawn](tools/respawn.zh-TW.md) | |
| 和其他人一起睡過夜 | ✅ | [sleep](tools/sleep.zh-TW.md) | 有人上床時 AI 會知道，也會躺著等其他人 |
| 打凋零怪、伏守者、遠古深海守衛或突襲 | 🟡 | [attack](tools/attack.zh-TW.md) | 只有對每種生物都一樣的打法：走過去用手打，沒有路可以走到時用弓射，很可能會被打死時就不打 |
| 射終界水晶 | ✅ | [shoot](tools/shoot.zh-TW.md) | |
| 爬到終界水晶旁邊徒手炸掉 | ✅ | [attack](tools/attack.zh-TW.md#終界水晶) | |
| 打終界龍 | ✅ | [attack](tools/attack.zh-TW.md#終界龍) | 要先炸掉終界水晶 |
| 躲開終界龍 | ✅ | [自己做](tools/README.zh-TW.md#朝玩家飛來的龍) | |
| 離開龍之吐息、走路時繞開它 | ✅ | [自己做](tools/README.zh-TW.md#龍之吐息) | |
| 不盯著平靜的終界使者 | ✅ | [自己做](tools/README.zh-TW.md#平靜的終界使者) | |
| 攻擊玩家、村民、傀儡和已馴服的動物 | 🚫 | [attack](tools/attack.zh-TW.md#不打哪些) | |

## 紅石

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 用門、控制桿和按鈕 | ✅ | [switch_block](tools/switch_block.zh-TW.md) | |
| 鋪紅石、放活塞、偵測器之類的 | ✅ | [place_block](tools/place_block.zh-TW.md)、[build](tools/build.zh-TW.md) | |
| 設定中繼器、比較器和日光感測器 | ✅ | [switch_block](tools/switch_block.zh-TW.md) | |
| 幫音階盒調音 | ⬜ | | |
| 看機器有沒有正常運作 | 🟡 | [inspect_area](tools/inspect_area.zh-TW.md) | 看得到方塊在某一刻的狀態，看不到漏斗或發射器裡有什麼 |

## 地獄、終界和結構

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 蓋地獄傳送門、點亮、穿過去 | ✅ | [build](tools/build.zh-TW.md)、[use](tools/use.zh-TW.md#點亮地獄傳送門)、[enter_portal](tools/enter_portal.zh-TW.md) | |
| 和豬布林以物易物 | ✅ | [barter](tools/barter.zh-TW.md) | |
| 找到地獄要塞，拿烈焰桿和地獄疙瘩 | 🟡 | [find_blocks](tools/find_blocks.zh-TW.md)、[find_mobs](tools/find_mobs.zh-TW.md)、[attack](tools/attack.zh-TW.md) | 沒有路可以走到的烈焰使者，例如飛在空中的，要有弓和箭才打得到 |
| 用重生錨 | ⬜ | | |
| 找到要塞、打開終界傳送門、穿過去 | ✅ | [use](tools/use.zh-TW.md#找要塞)、[enter_portal](tools/enter_portal.zh-TW.md#怎麼找到終界傳送門) | |
| 穿過終界折躍門 | ⬜ | | |
| 打開試煉密室的寶庫 | ⬜ | | |
| 在古城潛行避開伏守者 | ⬜ | | [goto](tools/goto.zh-TW.md#方塊) 會避開伏聆振測器和伏聆嘯口，但不會潛行 |
| 探索海底神殿和沉船 | ⬜ | | 要能潛水 |

## 村民和其他玩家

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 和村民、流浪商人交易 | ✅ | [trade](tools/trade.zh-TW.md) | |
| 治好殭屍村民 | ⬜ | | |
| 讀告示牌和書、寫書 | ✅ | [read_text](tools/read_text.zh-TW.md)、[write_text](tools/write_text.zh-TW.md) | |
| 看聊天、在聊天裡說話 | ✅ | [say](tools/say.zh-TW.md) | 只能說給所有玩家聽，不能只說給一個人 |
| 看其他玩家在哪裡 | ✅ | [get_surroundings](tools/get_surroundings.zh-TW.md#玩家) | 很遠時只知道方向 |
| 注意到其他玩家發生什麼事 | ✅ | [事件](tools/README.zh-TW.md#其他玩家有狀況時) | 誰上床、在附近被攻擊、死亡、進出遊戲。被攻擊只有 32 格內才知道 |
| 在戰鬥中幫其他玩家 | ✅ | [attack](tools/attack.zh-TW.md) | |
| 拿東西給其他玩家 | ✅ | [drop](tools/drop.zh-TW.md) | |
| 跟著其他玩家走 | 🟡 | [goto](tools/goto.zh-TW.md) | 只能一次次走到對方剛才站的地方 |

## 掌握狀況

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 看自己的血量、飢餓、效果和物品 | ✅ | [get_status](tools/get_status.zh-TW.md) | |
| 看周圍、時間和天氣 | ✅ | [get_surroundings](tools/get_surroundings.zh-TW.md)、[inspect_area](tools/inspect_area.zh-TW.md) | |
| 注意到這段時間發生了什麼 | ✅ | [事件](tools/README.zh-TW.md#事件) | |
| 聽到生物、水和熔岩的聲音 | ⬜ | | |
| 看東西的樣子，例如蓋好的房子 | ✅ | [take_picture](tools/take_picture.zh-TW.md) | 從眼睛或從上空看 |
| 看進度 | ⬜ | | |

## 創造模式

| 玩家會做的事 | | 用什麼 | 備註 |
|---|---|---|---|
| 拿任何方塊 | ✅ | [自動](tools/README.zh-TW.md#創造模式的方塊) | |
| 拿其他物品，例如水桶 | ⬜ | | |
| 用指令蓋東西 | ✅ | [build](tools/build.zh-TW.md#用指令蓋) | |
| 飛行 | ⬜ | | |
