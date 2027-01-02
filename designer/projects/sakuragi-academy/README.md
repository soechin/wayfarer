# Sakuragi Academy

Generate the `sakuragi-academy` project with Designer. Edit `campus.json` for layout and materials. When moving wings, adjust bridges, site markers and section cuts together.

`PLANS` in `wings.py` lists the rooms on each floor of the class buildings, the clubs, science, arts and the residences. Its floors match those in `campus.json`. Every kind of room appears once. The twelve homerooms in `homerooms.py` stand for the months from April to March, and no two of them are neighbours. The other rooms of the class buildings are in `daily.py`, `workshops.py` and `festival.py`, those of science in `laboratories.py`, those of arts in `studios.py` and those of the clubs in `clubs.py`. The walls and roofs of these buildings are in `facades.py`. An empty side is the upper half of the hall below.

`PLANS` in `honkan.py` lists the rooms of the main building with their width in bays. Each side has four bays, and an empty side is the balcony of the hall below. The rooms are in `offices.py`, `museums.py` and `salons.py`, the halls between the stairs and the landings of the tower in `lobby.py`.

The residences have 23 bedrooms in `bedrooms.py` and 17 shared rooms in `commons.py`, all of them different. Their walls, balconies and roofs are in `residences.py`.

The library is in `library.py`, and each of its three floors has its own parts. The exhibition hall is in `exhibition.py`, where `MODELS` says where each model stands. The greenhouse is in `greenhouse.py`, with another climate in each corner. The other separate halls are in `halls.py`.

The road in front of the gate and the six shops across it are in `street.py`. The shops belong to the town, so each has a look of its own and none looks like the school. `street` in `campus.json` has the depth of the road and the shops together.

`signs.py` hangs a sign beside the door of every room, at the stairs of every floor and at the entrances of the buildings. The texts come from the [Traditional Chinese table](README.zh-TW.md): `room.` for rooms, `sign.` for the others, and for a building what its description says before the colon. A `・` in a text begins a new line. A sign has up to four lines of up to 10 Chinese characters.

## Construction notes

The [Traditional Chinese table](README.zh-TW.md) supplies the original comments in each file, followed by the shared note. Construction order determines the numeric prefix.

| Filename without number | Description |
|---|---|
| `front-gate.txt` | South gate. The main gate stands at the centre of the southern boundary, with a cherry blossom crest. |
| `sakura-avenue.txt` | Cherry avenue. The walk north from the south gate to the fountain is lined with cherry trees, lamps and benches. |
| `fountain-plaza.txt` | Fountain plaza. Place water at 250,5,321 in the fountain on the circular plaza south of the brick hall. |
| `honkan-and-clock.txt` | Brick hall and clock tower. Five storeys with 32 rooms that all differ. The fossils, the aircraft and the ballroom each have a hall two storeys high, with a balcony behind the upper doors. The hall between the stairs changes from floor to floor. The tower leads past its entrance, the gears and the bells to a lookout. North and south entrances. |
| `blossom-quadrangle.txt` | Blossom courtyard. Circular paving, four pergolas and cherry trees north of the brick hall. |
| `junior-a.txt` | Junior A. A pupil's day on three floors. Shoe racks, three homerooms that all differ, a shop, teaching materials, games, study booths and records. A ball court on the roof, north and south doors and second-floor bridges to Junior B and Science. |
| `junior-b.txt` | Junior B. Three floors for making things. Three homerooms that all differ, a woodshop, repairs, models, the lunch kitchen, specimens and a nursery under a glass roof. North and south doors and second-floor bridges to Junior A and Clubs. |
| `clubs.txt` | Clubs. A wooden schoolhouse of three storeys with nine clubs that all differ. The theatre is two storeys high, with a balcony behind the upper doors. The others are for a band, photography, tea, chess, comics, mysteries, literature and the student council. Eight flags hang on the walls and the masks of the theatre look east. An open book roofs one half and a teapot to walk into stands on the other. North and south doors. A bridge leads to Junior B. |
| `senior-a.txt` | Senior A. Senior life on three floors. Shoe racks, three homerooms that all differ, careers, a lounge, a pantry, the school magazine and a dance studio below hipped roofs. North and south doors and second-floor bridges to Senior B and Arts. |
| `senior-b.txt` | Senior B. Three floors for speaking and listening. A lecture hall two storeys high below a copper vault, two homerooms that differ, a seminar room, a world map to walk on, a practice court and booths for films. North and south doors and second-floor bridges to Senior A and Senior C. |
| `senior-c.txt` | Senior C. The school festival on three floors. A haunted house, a shooting gallery, a café, a cardboard maze, a stage, a fortune teller, the backstage and one homeroom on graduation day. Stalls on the roof, north and south doors and a second-floor bridge to Senior B. |
| `sciences.txt` | Science. Four storeys with ten rooms that all differ. The hall of life is two storeys high and holds a double helix, a skeleton and a giant microscope, with a balcony behind the upper doors. The others are a periodic table on the floor, chemistry, minerals, physics, computers, robots, baking, insects and mission control. A radio telescope, solar panels and a windmill on the roof, an atom on the east wall. North and south doors. A second-floor bridge leads to Junior A. |
| `arts.txt` | Arts. Four storeys with ten rooms that all differ. The hall of sculpture is two storeys high below a skylight, with a balcony behind the upper doors. The others are for an orchestra, pottery, glass, weaving, recording, painting, photography, animation and monster films. Paint runs down the walls. Crayons, a palette and a golden frame stand on the roof. North and south doors. A bridge leads to Senior A. |
| `dorm-maple.txt` | Maple residence. A brick house below maples on four floors. Seven bedrooms that all differ, among them a tree house, tents and a studio, with a hearth, a dining room, a jam kitchen and an indoor maple grove. A red gable and three maples on the roof, north and south doors. |
| `dorm-pine.txt` | Pine residence. A Japanese inn on three floors. Four bedrooms that all differ, one of them for twelve, with a bathhouse, a banquet room on straw mats, a room for card games and a dry garden. Dark roofs with deep eaves, north and south doors. Coloured glass stands for the water of the baths. |
| `dorm-iris.txt` | Iris residence. A garden by the water on three floors. Five bedrooms that all differ, among them a ship's cabin, huts on a lagoon and a yellow submarine, with an aquarium, a laundry, a florist and a breakfast room. A pond with a zigzag boardwalk and a violet pavilion on the roof, north and south doors. Coloured glass stands for the water. |
| `dorm-snow.txt` | Snow residence. A mountain lodge on four floors. Seven bedrooms that all differ, among them a night train, an igloo and a room for stargazers, with a great chimney, ski racks, a mail room, a cocoa bar and two snow forts. A steep snowy gable and a telescope dome on the roof, north and south doors. |
| `skybridges.txt` | Skybridges. Build all eight teaching and club buildings in files 06 through 13 before the six covered second-floor bridges. |
| `library.txt` | Library. Three brick floors that all differ around a cherry tree, which grows through the atrium up to the glass roof. The ground floor has the counter, new books, newspapers, screens to look for books, booths for music and films, and picture books with a whale to read in. The second floor has the shelves of science, a round library of novels, a map room and quiet desks. The third floor has old books, armchairs at a fireplace, scores and paintings, and a dictionary as large as a room. North and south doors. |
| `refectory.txt` | Refectory. A single floor with tables and kitchen equipment on both sides. North and south doors. |
| `exhibition-hall.txt` | Exhibition hall. A single floor with models of eleven buildings from all over the world that all differ, among them the Great Wall, a pyramid, the Parthenon, the Taj Mahal, the Eiffel Tower and Tower Bridge. Taipei 101 in the middle is the tallest and grows into a tower of glass on the roof. North and south doors. |
| `gym.txt` | Gymnasium. Indoor basketball with stands and entrances to the north and south. |
| `auditorium.txt` | Auditorium. A north stage, rows of seats to the south and doors on both sides. |
| `tea-house.txt` | Tea house. A single floor with two tatami areas, low tables and cushions. North and south doors. |
| `kyudo.txt` | Archery hall. A single floor with targets at the east end. North and south doors. |
| `dojo.txt` | Dojo. Four martial arts areas on one floor. North and south doors. |
| `botanical-house.txt` | Greenhouse. A glasshouse with another climate in each corner: a rainforest with a waterfall, a desert, a rainbow of flowers and a mushroom forest with a small house. A pond with giant lilies lies in the middle. Coloured glass stands for the water. North and south doors. |
| `swimming-pool.txt` | Pool. Fill the fenced outdoor pool at 124..176,1,66..88 with water sources after construction. |
| `basketball.txt` | Basketball. Two fenced outdoor courts. |
| `tennis.txt` | Tennis. Two fenced courts. |
| `track-and-field.txt` | Track and football. The track encircles the pitch. Stands on both sides. |
| `baseball.txt` | Baseball. Home plate is in the south. The outfield faces north. Two dugouts. |
| `bicycle-sheds.txt` | Cycle shelters. Four covered parking areas on the east and west sides. |
| `gatehouse.txt` | Gatehouse. A small building east of the south entrance, with north and south doors. |
| `gardens.txt` | Gardens. Four gardens and trees across the campus. |
| `perimeter.txt` | Perimeter. The boundary wall has an opening at the south gate. |
| `walkways.txt` | Walkways. Lay paths between buildings once the rest of the campus stands. |
| `south-street.txt` | South street. A road with two lanes along the southern wall, with cherry trees and lamps on both pavements. A crossing leads from the gate to the other side, where the bus stops. The road is made of slabs, half a block below the pavement. |
| `convenience-store.txt` | Convenience store. A single floor right across the crossing from the south gate, with a glass front, a striped sign and doors that open by themselves. Seats at the window, magazines, snacks, drinks behind glass and a counter with hot food. The doors are in the north. |
| `bookshop.txt` | Bookshop. A wooden house of two storeys with magazines in front of the door and narrow ways between the shelves. The owner lives upstairs. The doors are in the north. |
| `stationer.txt` | Stationer. A white house of two storeys below a green and white awning. Pens, paper and paint, with the family of the owner upstairs. The door is in the north. |
| `diner.txt` | Diner. A wooden house of a single storey with a curtain and lanterns at the door. Seats at the counter look into the kitchen, others are on straw mats. The doors are in the north. |
| `dumpling-shop.txt` | Dumpling shop. A small house of a single storey that sells through a window below a red cloth, with three large dumplings on a skewer in front. Two small tables inside. The door is in the north. |
| `uniform-shop.txt` | Uniform shop. A pale house of two storeys with summer and winter uniforms in its windows and two places to try them on. They are sewn upstairs, where the owner lives. The door is in the north. |
| `shared` | All files share an origin at the northwest floor of a 501 by 501 campus. The road and the shops take another 45 blocks south of it. X increases east, Z south. Set build_design Y one above the supporting blocks. The south gate centre is 250,0,500. A line that begins with # sign has the position of a sign and its text, with a bar between two lines. A sign is blank when it is built, and write_text writes on it. |

## Drawing labels

The Traditional Chinese edition contains the localized SVG headings, the room names and the texts of the signs in the game. The program fills in placeholders in braces.
