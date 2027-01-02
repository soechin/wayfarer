# 櫻城學園

以 Designer 的 `sakuragi-academy` 專案生成。校舍配置與配色在 `campus.json`。移動校舍時，請同步調整連通橋、總圖標記與剖面範圍。

教室大樓、社團大樓、科學館、藝術館和宿舍每層有哪些房間寫在 `wings.py` 的 `PLANS`，樓層數要和 `campus.json` 一致。同一種房間只出現一次，普通教室（`homerooms.py`）共 12 間，從四月到隔年三月各是一個月份，彼此不相鄰。教室大樓的其他房間在 `daily.py`、`workshops.py` 和 `festival.py`，科學館的在 `laboratories.py`，藝術館的在 `studios.py`，社團大樓的在 `clubs.py`，這幾棟的外牆與屋頂在 `facades.py`。空的一側是樓下大廳的上半部。

本館的 `PLANS` 在 `honkan.py`，每間房間寫明寬幾個開間，每側共四個開間。空的一側是樓下大廳的看台。房間在 `offices.py`、`museums.py` 和 `salons.py`，中央大廳與鐘樓各層在 `lobby.py`。

四棟宿舍共有 23 間寢室（`bedrooms.py`）和 17 間公共房間（`commons.py`），每間都不同。外牆、陽台與屋頂在 `residences.py`。

圖書館在 `library.py`，三層樓各有自己的分區。展示館在 `exhibition.py`，`MODELS` 列出每座模型的位置。植物溫室在 `greenhouse.py`，每個角落是一種氣候。其他獨立的建築在 `halls.py`。

校門外的馬路和對面的六家店在 `street.py`。商店屬於鎮上，外觀各自不同，不沿用校舍的樣子。馬路加商店的深度寫在 `campus.json` 的 `street`。

每間房間的門邊、每層樓梯口和每棟建築的入口都有牌子，由 `signs.py` 掛上。文字取自下面的表格：房間用 `room.` 開頭的名稱，其他用 `sign.` 開頭的名稱，建築用施工說明冒號前的名稱。文字中的「・」是換行。一塊牌子最多四行，一行最多 10 個中文字。

## 施工說明

下表是施工檔開頭的說明原文。每份檔案先寫該棟的文字，再寫 `shared` 的共用說明。編號由施工順序決定。

| 檔名（略去編號） | 說明 |
|---|---|
| `front-gate.txt` | 南校門：校園南邊正中央的大門，正面有櫻花校徽。 |
| `sakura-avenue.txt` | 櫻花大道：從南校門往北到噴泉廣場的步道，兩旁有櫻花樹、路燈和長椅。 |
| `fountain-plaza.txt` | 噴泉廣場：紅磚本館南邊的圓形廣場，中央是噴泉。蓋完後，要在檔案座標 250,5,321 放一格水源。 |
| `honkan-and-clock.txt` | 紅磚本館與鐘樓：五層樓的主校舍，32 間房間都不同。恐龍化石館、飛機館和大舞廳各有兩層樓高，樓上的門通往看台。每層的中央大廳也各有布置，鐘樓往上依序是入口、齒輪層、鐘室和觀景層。南北兩側都有門。 |
| `blossom-quadrangle.txt` | 櫻花中庭：紅磚本館北邊的中庭，有圓形鋪面、四座涼亭和櫻花樹。 |
| `junior-a.txt` | 國中部 A 棟：三層樓，主題是國中生的一天。有鞋櫃大廳、三間布置不同的普通教室、福利社、教材室、遊戲室、自習室和唱片室，屋頂是球場，南北兩側都有門。二樓有連通橋接國中部 B 棟和理科教學樓。 |
| `junior-b.txt` | 國中部 B 棟：三層樓，主題是動手做。有三間布置不同的普通教室、木工坊、修理間、模型室、午餐廚房、標本室，以及玻璃屋頂下的植物栽培室，南北兩側都有門。二樓有連通橋接國中部 A 棟和社團大樓。 |
| `clubs.txt` | 社團大樓：三層樓的木造校舍，九間社團都不同。戲劇社的劇場有兩層樓高，樓上的門通往看台。其他有輕音、攝影、茶道、棋藝、漫畫、推理、文學社和學生會。外牆掛著八面社團旗，東面有戲劇面具。屋頂一邊是蓋著的大書，另一邊是走得進去的大茶壺。南北兩側都有門，二樓有連通橋接國中部 B 棟。 |
| `senior-a.txt` | 高中部 A 棟：三層樓，主題是高中生活。有鞋櫃大廳、三間布置不同的普通教室、升學資料室、學生交誼廳、茶水間、校刊編輯室和舞蹈教室，兩端是斜屋頂，南北兩側都有門。二樓有連通橋接高中部 B 棟和藝術教學樓。 |
| `senior-b.txt` | 高中部 B 棟：三層樓，主題是講堂。有兩層樓高的階梯教室、兩間布置不同的普通教室、小組討論室、地板是世界地圖的地理教室、模擬法庭和視聽室，西側是銅綠色的拱頂，南北兩側都有門。二樓有連通橋接高中部 A 棟和高中部 C 棟。 |
| `senior-c.txt` | 高中部 C 棟：三層樓，主題是學園祭。有鬼屋、射擊攤、咖啡廳、紙箱迷宮、演唱舞台、占卜館、後台準備室和一間畢業當天的教室，屋頂是攤位，南北兩側都有門。二樓有連通橋接高中部 B 棟。 |
| `sciences.txt` | 科學館：四層樓，10 間房間都不同。生命科學廳有兩層樓高，立著雙螺旋、人體骨架和大顯微鏡，樓上的門通往看台。其他有鋪在地上的元素週期表、化學、礦物、物理、電腦、機器人、烘焙、昆蟲和太空任務室。屋頂有電波望遠鏡、太陽能板和風車，東面外牆有原子圖案。南北兩側都有門，二樓有連通橋接國中部 A 棟。 |
| `arts.txt` | 藝術館：四層樓，10 間房間都不同。雕刻廳有兩層樓高，上面是玻璃天窗，樓上的門通往看台。其他有管弦樂、陶藝、玻璃、染織、錄音、繪畫、攝影、動畫和特攝片場。外牆有往下流的顏料，屋頂有彩色鉛筆、調色盤和金色畫框。南北兩側都有門，二樓有連通橋接高中部 A 棟。 |
| `dorm-maple.txt` | 楓寮：四層樓的學生宿舍，主題是楓樹下的紅磚屋。有七間布置都不同的寢室，例如樹屋、帳篷和畫室，還有壁爐交誼廳、餐廳、果醬廚房和賞楓廳。屋頂一邊是紅色斜屋頂，一邊種了三棵楓樹，南北兩側都有門。 |
| `dorm-pine.txt` | 松寮：三層樓的學生宿舍，主題是和風旅館。有四間布置都不同的寢室，包括十二人的大通鋪，還有大浴場、榻榻米宴會廳、歌留多室和枯山水庭園。黑瓦屋頂的屋簷很深，南北兩側都有門。浴場的水用彩色玻璃代替，不用注水。 |
| `dorm-iris.txt` | 菖蒲寮：三層樓的學生宿舍，主題是水邊的花園。有五間布置都不同的寢室，例如船艙、水上小屋和黃色潛水艇，還有水族交誼廳、洗衣房、花藝室和早餐廳。屋頂是有曲折木橋的池塘和紫色玻璃涼亭，南北兩側都有門。水池用彩色玻璃代替，不用注水。 |
| `dorm-snow.txt` | 雪寮：四層樓的學生宿舍，主題是雪山木屋。有七間布置都不同的寢室，例如臥鋪列車、雪屋和觀星房，還有山屋大廳、滑雪裝備室、收發室、熱可可吧和雪仗場。屋頂一邊是積雪的尖屋頂，一邊是望遠鏡圓頂，南北兩側都有門。 |
| `skybridges.txt` | 二樓連通橋：六座有屋頂的橋，接起國中部、高中部、社團大樓、理科和藝術教學樓（檔案 06 到 13）。等這八棟都蓋好再蓋。 |
| `library.txt` | 中央圖書館：三層樓的紅磚建築，一棵櫻花樹從中庭長到玻璃屋頂下，每層樓都不同。一樓有借還書櫃台、新書展示、報刊區、檢索區、影音區，以及可以走進鯨魚肚子裡看書的繪本區。二樓有自然科學書庫、圓形的文學書庫、地圖室和自習座位。三樓有古書室、壁爐閱覽室、樂譜與畫冊，還有一本像房間一樣大的辭典。南北兩側都有門。 |
| `refectory.txt` | 學生餐廳：一層樓，有餐桌、椅子和兩側的廚房設備，南北兩側都有門。 |
| `exhibition-hall.txt` | 展示館：一層樓，展出十一座世界建築的模型，每座都不同，例如萬里長城、金字塔、帕德嫩神廟、泰姬瑪哈陵、艾菲爾鐵塔和倫敦塔橋。中間的臺北 101 最高，頂端伸進屋頂上的玻璃塔。南北兩側都有門。 |
| `gym.txt` | 體育館：室內籃球場，南北兩側有看台和門。 |
| `auditorium.txt` | 大禮堂：北邊是舞台，往南是一排排座位，南北兩側都有門。 |
| `tea-house.txt` | 茶道館：一層樓的日式建築，裡面有兩塊鋪榻榻米的區域，有矮桌和坐墊，南北兩側都有門。 |
| `kyudo.txt` | 弓道場：一層樓的日式射箭場，箭靶在東側，南北兩側都有門。 |
| `dojo.txt` | 武道館：一層樓的日式建築，有四塊比武場地，南北兩側都有門。 |
| `botanical-house.txt` | 植物溫室：整棟都是玻璃，四個角落各是一種氣候：有瀑布的熱帶雨林、沙漠、排成彩虹的花圃，以及有小屋的蘑菇森林。中間是王蓮池，水用彩色玻璃代替，不用注水。南北兩側都有門。 |
| `swimming-pool.txt` | 游泳池：四周有圍欄的露天泳池。蓋完後，要把檔案座標 124..176,1,66..88 這一層放滿水源。 |
| `basketball.txt` | 戶外籃球場：兩面球場，四周有圍欄。 |
| `tennis.txt` | 網球場：兩面球場，四周有圍欄。 |
| `track-and-field.txt` | 田徑場與足球場：跑道圍著足球場，南北兩側有看台。 |
| `baseball.txt` | 棒球場：本壘在南邊，外野往北，有兩座球員休息區。 |
| `bicycle-sheds.txt` | 自行車棚：四座有屋頂的停車棚，校園東西兩側各兩座。 |
| `gatehouse.txt` | 警衛室：南校門內側東邊的小屋，南北兩側都有門。 |
| `gardens.txt` | 庭園與植栽：四座庭園，以及種在校園各處的樹。 |
| `perimeter.txt` | 校園圍牆：繞校園一圈，南邊留了校門的缺口。 |
| `walkways.txt` | 校內步道：連接各棟建築的步道。等校園裡其他部分都蓋好再蓋。 |
| `south-street.txt` | 南門馬路：沿著校園南邊的雙線馬路，兩旁的人行道有櫻花樹和路燈。校門前有斑馬線，對面有公車站。路面是半磚，比人行道低半格。 |
| `convenience-store.txt` | 便利商店：一層樓，正對南校門，隔著斑馬線。有落地玻璃、三色招牌和自動門，裡面有內用座位、雜誌、零食貨架、飲料冰櫃，以及賣熱食和關東煮的櫃台。門在北側。 |
| `bookshop.txt` | 書店：兩層樓的木造房子，雜誌擺在門口，書架之間只留窄走道。樓上是店主的家。門在北側。 |
| `stationer.txt` | 文具行：兩層樓的白牆房子，有綠白條紋的遮雨棚。賣筆、紙和顏料，樓上是店主一家的住處。門在北側。 |
| `diner.txt` | 食堂：一層樓的木造房子，門口掛著布簾和燈籠。吧台座位面向廚房，旁邊有榻榻米座位。門在北側。 |
| `dumpling-shop.txt` | 糰子店：一層樓的小店，從紅布下的窗口外帶，門口有一串大糰子。裡面有兩張小桌。門在北側。 |
| `uniform-shop.txt` | 制服店：兩層樓的淺色洋房，櫥窗展示冬夏制服，裡面有兩間試衣間。樓上是裁縫間和店主的家。門在北側。 |
| `shared` | 櫻城學園的一部分，整間學校的檔案都用同樣的 x、y、z。檔案的 0,0,0 是校園西北角的一樓地板，x 往東、z 往南，校園是 501×501 格，馬路和商店在它的南邊，再占 45 格。地面在檔案的 y=-1，所以 build_design 的 y 要比地面方塊的 y 多 1。南校門中心在 250,0,500。以 # sign 開頭的行寫著一塊牌子的位置和文字，直線隔開各行。牌子蓋好時是空白的，要用 write_text 寫上去。 |

## 製圖用語

下列文字供 SVG 標題、各房間標籤和遊戲裡的牌子使用。大括號內的數值由程式填入。

| 名稱 | 圖面文字 |
|---|---|
| `brand` | 櫻 城 學 園    /    SAKURAGI ACADEMY |
| `section range` | 施工段 {first:03}–{last:03}　 /　{count:,} 次放置 |
| `dimensions` | 寬 {}    ×    深 {}    ×    高 {} 格 |
| `cut X` | X = {}　 北 → 南 |
| `cut Z` | Z = {}　 西 → 東 |
| `main floor` | 本館 {} 樓平面 |
| `tower floor` | 鐘樓第 {} 層 |
| `floor` | {} 樓平面 |
| `ground plan` | 一樓配置與動線 |
| `roof plan` | 校園總配置圖 |
| `ground note` | 平面切至 Y = 2，保留家具、門窗與低矮植栽。 |
| `roof note` | 由上往下顯示各格的最高方塊，陰影輔助辨認高度。 |
| `site index note` | 　圖號對應施工檔，重複設施擇一標示。 |
| `overall size` | 501 × 546 格     ·     44 個施工區     ·     西北角為原點 |
| `blocks` | 格 |
| `gate location` | 南門中心   (250, 0, 500)     /     X 向東增加    Z 向南增加 |
| `drawing directory` | 施工圖索引 |
| `lot` | 圖號與區域 |
| `section numbers` | 全校段號 |
| `central axis` | 主軸與本館 |
| `teaching and residences` | 教學與住宿 |
| `common facilities` | 公共設施 |
| `sports grounds` | 運動場與戶外設施 |
| `across the road` | 校門對面 |
| `site footer` | 標高以一樓地板為 Y = 0。未鋪設區域以淺綠色表示。噴泉與泳池顯示注水前的施工狀態。 |
| `south elevation` | 南立面 |
| `west to east` | 西 → 東 |
| `north elevation` | 北立面 |
| `east to west` | 東 → 西 |
| `east elevation` | 東立面 |
| `south to north` | 南 → 北 |
| `west elevation` | 西立面 |
| `north to south` | 北 → 南 |
| `walls` | 牆體 |
| `glazing` | 玻璃 |
| `doors` | 門 |
| `woodwork` | 木作 |
| `beds` | 床位 |
| `up` | 上樓 |
| `orientation` | 平面圖上北下南　 /　尺寸含兩端方塊　 /　各視圖獨立縮放 |
| `north-south section` | 南北剖面 |
| `east-west section` | 東西剖面 |
| `roof` | 屋頂俯視圖 |
| `highest block` | 最高方塊 |
| `observation deck` | 鐘樓觀景層 |
| `terrace` | 天台平面 |
| `first floor` | 一樓平面 |
| `second floor` | 二樓平面 |
| `third floor` | 三樓平面 |
| `bridge plan` | 二樓連通橋定位圖 |
| `junior to science` | 國中部至理科樓 |
| `arts to senior` | 藝術樓至高中部 |
| `west bridges` | 西側南北連通橋 |
| `east bridges` | 東側南北連通橋 |
| `west bridge elevation` | 西側橋身立面 |
| `east bridge elevation` | 東側橋身立面 |
| `location plan` | 全區定位圖 |
| `west garden` | 西側庭園 |
| `east garden` | 東側庭園 |
| `gate opening` | 南門圍牆缺口 |
| `cycle sheds` | 車棚配置 |
| `west shed` | 西側車棚 |
| `west racks` | 西側停車架 |
| `east shed` | 東側車棚 |
| `east racks` | 東側停車架 |
| `tree canopies` | 樹冠配置 |
| `walkway` | 步道平面 |
| `crossing` | 校門前的斑馬線 |
| `overhead view` | 設施俯視圖 |
| `ground layout` | 地面配置 |
| `sheet footer` | 平面顯示指定高度內最上層的方塊。剖面顯示單格切片。全圖使用校園相對座標，方塊以占格表示。 |
| `bridge footer` | 灰色底圖為相鄰校舍的二樓。橋面與橋身的銜接位置以實際方塊繪製。 |
| `sign.school` | 櫻城學園 |
| `sign.storey` | {} 樓 |
| `sign.balcony` | 上層看台 |
| `sign.washroom` | 洗手間 |
| `sign.bridge` | 往 {to} |
| `sign.bus` | 公車站・櫻城學園前 |
| `sign.branch` | 櫻城門市 |
| `sign.menu` | 今日定食・烤魚 味噌湯・咖哩飯・烏龍麵 |
| `sign.tower` | 鐘樓 |
| `sign.cycles` | 自行車棚 |
| `sign.junior` | 國中部 |
| `sign.senior` | 高中部 |
| `sign.library-1` | 1 樓・櫃台 檢索・繪本 新書・報刊 影音 |
| `sign.library-2` | 2 樓・自然科學・文學 地圖・自習座位 |
| `sign.library-3` | 3 樓・古書室・壁爐閱覽室・樂譜 辭典 |
| `sign.mathematics` | 數學 |
| `sign.physics` | 物理 |
| `sign.chemistry` | 化學 |
| `sign.astronomy` | 天文 |
| `sign.geology` | 地科 |
| `sign.biology` | 生物 |
| `sign.medicine` | 醫學 |
| `sign.engineering` | 工程 |
| `sign.fiction` | 小說 |
| `sign.poetry` | 詩 |
| `room.april` | 國中一年一班・入學 |
| `room.may` | 國中一年二班・分組 |
| `room.june` | 國中二年一班・梅雨 |
| `room.july` | 國中二年二班・掃除 |
| `room.october` | 國中三年一班・合唱 |
| `room.november` | 國中三年二班・讀書 |
| `room.september` | 高中一年一班・備展 |
| `room.december` | 高中一年二班・耶誕 |
| `room.august` | 高中二年一班・電影 |
| `room.february` | 高中二年二班・辯論 |
| `room.january` | 高中三年一班・模考 |
| `room.march` | 高中三年二班・畢業 |
| `room.arrivals` | 國中鞋櫃大廳 |
| `room.foyer` | 高中鞋櫃大廳 |
| `room.shop` | 福利社 |
| `room.materials` | 教材室 |
| `room.games` | 遊戲室 |
| `room.study` | 自習室 |
| `room.records` | 唱片室 |
| `room.careers` | 升學資料室 |
| `room.saloon` | 學生交誼廳 |
| `room.pantry` | 茶水間 |
| `room.press` | 校刊編輯室 |
| `room.dance` | 舞蹈教室 |
| `room.woodshop` | 木工坊 |
| `room.repairs` | 修理間 |
| `room.models` | 模型室 |
| `room.canteen` | 午餐廚房 |
| `room.nursery` | 植物栽培室 |
| `room.specimens` | 標本室 |
| `room.lecture` | 階梯教室 |
| `room.seminar` | 小組討論室 |
| `room.geography` | 地理教室 |
| `room.court` | 模擬法庭 |
| `room.listening` | 視聽室 |
| `room.haunted` | 鬼屋 |
| `room.gallery` | 射擊攤 |
| `room.cafe` | 咖啡廳 |
| `room.maze` | 紙箱迷宮 |
| `room.concert` | 演唱舞台 |
| `room.fortune` | 占卜館 |
| `room.backstage` | 後台準備室 |
| `room.hearth` | 壁爐交誼廳 |
| `room.supper` | 宿舍餐廳 |
| `room.reader` | 書蟲房 |
| `room.tailor` | 裁縫房 |
| `room.treehouse` | 樹屋房 |
| `room.camper` | 露營房 |
| `room.painter` | 畫家房 |
| `room.musician` | 樂手房 |
| `room.collector` | 收藏家房 |
| `room.jam` | 果醬廚房 |
| `room.autumn` | 賞楓廳 |
| `room.bathhouse` | 大浴場 |
| `room.banquet` | 宴會廳 |
| `room.futons` | 大通鋪 |
| `room.calligrapher` | 書法房 |
| `room.karuta` | 歌留多室 |
| `room.zen` | 枯山水 |
| `room.bonsai` | 盆栽房 |
| `room.swordsman` | 劍道房 |
| `room.aquarium` | 水族交誼廳 |
| `room.laundry` | 洗衣房 |
| `room.florist` | 花藝室 |
| `room.cabin` | 船艙房 |
| `room.canopy` | 花帳房 |
| `room.breakfast` | 早餐廳 |
| `room.lagoon` | 水上屋 |
| `room.twins` | 雙胞胎房 |
| `room.diver` | 潛水艇房 |
| `room.lodge` | 山屋大廳 |
| `room.skis` | 滑雪裝備室 |
| `room.mailroom` | 收發室 |
| `room.sleeper` | 臥鋪列車 |
| `room.kotatsu` | 暖桌房 |
| `room.cocoa` | 熱可可吧 |
| `room.igloo` | 雪屋房 |
| `room.stargazer` | 觀星房 |
| `room.snowball` | 雪仗場 |
| `room.exam` | 考前衝刺房 |
| `room.messy` | 沒整理的房間 |
| `room.attic` | 閣樓房 |
| `room.lost` | 失物招領處 |
| `room.parlour` | 貴賓室 |
| `room.daycare` | 托兒室 |
| `room.vault` | 檔案庫 |
| `room.printing` | 印刷室 |
| `room.fossils` | 恐龍化石館 |
| `room.history` | 校史館 |
| `room.railway` | 鐵道模型館 |
| `room.flight` | 飛機館 |
| `room.paintings` | 畫廊 |
| `room.kites` | 風箏室 |
| `room.oldtown` | 懷舊老街 |
| `room.etiquette` | 禮法室 |
| `room.puppets` | 人偶劇場 |
| `room.ballroom` | 大舞廳 |
| `room.planetarium` | 天象館 |
| `room.organ` | 管風琴廳 |
| `room.clockwork` | 時鐘工坊 |
| `room.pigeons` | 鴿舍 |
| `room.festival` | 祭典倉庫 |
| `room.capsule` | 時光膠囊室 |
| `room.hideout` | 秘密基地 |
| `room.musicbox` | 音樂盒室 |
| `room.radio` | 無線電室 |
| `room.gears` | 齒輪層 |
| `room.bells` | 鐘室 |
| `room.faculty` | 教員室 |
| `room.conference` | 會議室 |
| `room.theatre` | 戲劇社劇場 |
| `room.languages` | 外語教室 |
| `room.atelier` | 畫室 |
| `room.photo` | 攝影社 |
| `room.helix` | 生命科學廳 |
| `room.elements` | 元素教室 |
| `room.crystals` | 礦物洞 |
| `room.physics` | 物理實驗室 |
| `room.computers` | 電腦教室 |
| `room.arena` | 機器人競技場 |
| `room.bakery` | 烘焙教室 |
| `room.insects` | 昆蟲室 |
| `room.space` | 太空任務室 |
| `room.orchestra` | 管弦樂練習室 |
| `room.pottery` | 陶藝教室 |
| `room.glassworks` | 玻璃工坊 |
| `room.weaving` | 染織教室 |
| `room.studio` | 錄音室 |
| `room.sculpture` | 雕刻廳 |
| `room.darkroom` | 攝影棚與暗房 |
| `room.animation` | 動畫室 |
| `room.monsters` | 特攝片場 |
| `room.chemistry` | 化學實驗室 |
| `room.council` | 學生會 |
| `room.literature` | 文學社 |
| `room.tea` | 茶道社 |
| `room.chess` | 棋藝社 |
| `room.band` | 輕音社 |
| `room.admissions` | 招生處 |
| `room.infirmary` | 保健室 |
| `room.counselling` | 輔導室 |
| `room.rest` | 教師休息室 |
| `room.principal` | 校長室 |
| `room.manga` | 漫畫社 |
| `room.mystery` | 推理社 |
| `room.teapot` | 屋頂茶壺 |
| `room.observatory` | 觀景層 |
| `room.stage` | 舞台 |
| `room.counter` | 借還書櫃台 |
| `room.novelties` | 新書展示 |
| `room.picturebooks` | 繪本區 |
| `room.whale` | 鯨魚肚子 |
| `room.periodicals` | 報刊區 |
| `room.catalogue` | 檢索區 |
| `room.listening` | 影音區 |
| `room.sciencebooks` | 自然科學書庫 |
| `room.novels` | 文學書庫 |
| `room.maps` | 地圖室 |
| `room.carrels` | 自習座位 |
| `room.oldbooks` | 古書室 |
| `room.secret` | 秘密書庫 |
| `room.fireside` | 壁爐閱覽室 |
| `room.scores` | 樂譜與畫冊 |
| `room.dictionary` | 巨大的辭典 |
| `room.greatwall` | 萬里長城・中國 |
| `room.pyramid` | 古夫金字塔・埃及 |
| `room.stonehenge` | 巨石陣・英國 |
| `room.parthenon` | 帕德嫩神廟・希臘 |
| `room.windmill` | 風車・荷蘭 |
| `room.taipei` | 臺北 101・臺灣 |
| `room.tajmahal` | 泰姬瑪哈陵・印度 |
| `room.moai` | 摩艾石像・智利 |
| `room.eiffel` | 艾菲爾鐵塔・法國 |
| `room.torii` | 嚴島神社鳥居・日本 |
| `room.towerbridge` | 倫敦塔橋・英國 |
| `room.rainforest` | 熱帶雨林 |
| `room.desert` | 沙漠 |
| `room.rainbow` | 彩虹花圃 |
| `room.mushrooms` | 蘑菇森林 |
| `room.pond` | 王蓮池 |
| `room.guard desk` | 值班室 |
| `room.honkan hall` | 中央大廳 |
| `room.tower gallery` | 鐘樓入口 |
| `room.home` | 店主的家 |
