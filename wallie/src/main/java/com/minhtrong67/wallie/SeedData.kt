package com.minhtrong67.wallie

/** Tăng số này khi muốn nạp lại dữ liệu mẫu cho tài khoản admin. */
const val SEED_VERSION = 1

private fun sub(id: String, parent: String, order: Long, vi: String, en: String) = Cat(id, vi, en, order, parent)

val SEED_CATS: List<Cat> = listOf(
    Cat("nature", "Thiên nhiên", "Nature", 1),
    sub("nature_mountain", "nature", 1, "Núi non", "Mountains"), sub("nature_forest", "nature", 2, "Rừng cây", "Forests"),
    sub("nature_water", "nature", 3, "Biển & hồ", "Sea & lakes"), sub("nature_sunset", "nature", 4, "Hoàng hôn", "Sunsets"),
    Cat("space", "Không gian", "Space", 2),
    sub("space_galaxy", "space", 1, "Dải ngân hà", "Milky Way"), sub("space_nebula", "space", 2, "Tinh vân", "Nebulae"), sub("space_earth", "space", 3, "Trái Đất", "Earth"),
    Cat("city", "Thành phố", "City", 3),
    sub("city_night", "city", 1, "Về đêm", "At night"), sub("city_street", "city", 2, "Đường phố", "Streets"), sub("city_arch", "city", 3, "Kiến trúc", "Architecture"),
    Cat("animals", "Động vật", "Animals", 4),
    sub("animals_pets", "animals", 1, "Thú cưng", "Pets"), sub("animals_wild", "animals", 2, "Hoang dã", "Wildlife"), sub("animals_birds", "animals", 3, "Chim", "Birds"),
    Cat("abstract", "Trừu tượng", "Abstract", 5),
    sub("abs_gradient", "abstract", 1, "Gradient", "Gradients"), sub("abs_fluid", "abstract", 2, "Chất lỏng", "Fluid"), sub("abs_geo", "abstract", 3, "Hình học", "Geometric"),
    Cat("minimal", "Tối giản", "Minimal", 6),
    sub("min_sea", "minimal", 1, "Biển & trời", "Sea & sky"), sub("min_mono", "minimal", 2, "Đơn sắc", "Monochrome"),
    Cat("anime", "Anime", "Anime", 7),
    sub("anime_scenery", "anime", 1, "Phong cảnh", "Scenery"), sub("anime_chars", "anime", 2, "Nhân vật", "Characters"),
    Cat("art", "Nghệ thuật", "Art", 8),
    sub("art_paint", "art", 1, "Hội họa", "Painting"), sub("art_street", "art", 2, "Nghệ thuật đường phố", "Street art"),
    Cat("travel", "Du lịch", "Travel", 9),
    sub("travel_beach", "travel", 1, "Biển đảo", "Beaches"), sub("travel_city", "travel", 2, "Điểm đến", "Destinations"),
    Cat("food", "Ẩm thực", "Food", 10),
    sub("food_dish", "food", 1, "Món ăn", "Dishes"), sub("food_drink", "food", 2, "Đồ uống", "Drinks"),
    Cat("cars", "Xe cộ", "Cars", 11),
    sub("cars_classic", "cars", 1, "Xe cổ", "Classic"), sub("cars_sport", "cars", 2, "Xe thể thao", "Sports"),
    Cat(OTHER_ID, "Khác", "Other", 99),
)

data class Seed(val photo: String, val title: String, val cat: String, val sub: String = "")

/** Ảnh Unsplash (giấy phép Unsplash). Ảnh được cắt dọc tự động bằng tham số imgix (w/h/fit=crop). */
fun unsplash(photo: String, w: Int, h: Int) = "https://images.unsplash.com/photo-$photo?w=$w&h=$h&fit=crop&crop=entropy&q=80&auto=format"

val SEED_WALLS: List<Seed> = listOf(
    Seed("1506744038136-46273834b3fb", "Valley Overlook", "nature", "nature_mountain"),
    Seed("1519681393784-d120267933ba", "Starlit Peaks", "nature", "nature_mountain"),
    Seed("1464822759023-fed622ff2c3b", "Alpine Giant", "nature", "nature_mountain"),
    Seed("1486870591958-9b9d0d1dda99", "Snow Ridge", "nature", "nature_mountain"),
    Seed("1441974231531-c6227db76b6e", "Sunlit Forest", "nature", "nature_forest"),
    Seed("1470071459604-3b5ec3a7fe05", "Misty Woods", "nature", "nature_forest"),
    Seed("1448375240586-882707db888b", "Forest Path", "nature", "nature_forest"),
    Seed("1501785888041-af3ef285b470", "Mirror Lake", "nature", "nature_water"),
    Seed("1433086966358-54859d0ed716", "Hidden Falls", "nature", "nature_water"),
    Seed("1507525428034-b723cf961d3e", "Tropical Beach", "nature", "nature_water"),
    Seed("1518837695005-2083093ee35b", "Ocean Wave", "nature", "nature_water"),
    Seed("1472214103451-9374bd1c798e", "Golden Hills", "nature", "nature_sunset"),
    Seed("1469474968028-56623f02e42e", "Sun Rays", "nature", "nature_sunset"),
    Seed("1500382017468-9049fed747ef", "Open Field", "nature", "nature_sunset"),
    Seed("1419242902214-272b3f66ee7a", "Night Silhouette", "space", "space_galaxy"),
    Seed("1506703719100-a0f3a48c0f86", "Milky Way", "space", "space_galaxy"),
    Seed("1444703686981-a3abbc4d4fe3", "Star Field", "space", "space_galaxy"),
    Seed("1462331940025-496dfbfc7564", "Violet Nebula", "space", "space_nebula"),
    Seed("1543722530-d2c3201371e7", "Cosmic Dust", "space", "space_nebula"),
    Seed("1451187580459-43490279c0fa", "Blue Network", "space", "space_earth"),
    Seed("1446776811953-b23d57bd21aa", "Orbit View", "space", "space_earth"),
    Seed("1477959858617-67f85cf4f1df", "Neon Streets", "city", "city_night"),
    Seed("1480714378408-67cf0d13bc1b", "City After Dark", "city", "city_night"),
    Seed("1519501025264-65ba15a82390", "Skyline Glow", "city", "city_night"),
    Seed("1449824913935-59a10b8d2000", "Downtown", "city", "city_street"),
    Seed("1514565131-fce0801e5785", "Metropolis", "city", "city_street"),
    Seed("1486406146926-c627a92ad1ab", "Glass Towers", "city", "city_arch"),
    Seed("1487958449943-2429e8be8625", "Modern Facade", "city", "city_arch"),
    Seed("1543466835-00a7907e9de1", "Good Dog", "animals", "animals_pets"),
    Seed("1514888286974-6c03e2ca1dba", "Curious Cat", "animals", "animals_pets"),
    Seed("1474511320723-9a56873867b5", "Red Fox", "animals", "animals_wild"),
    Seed("1437622368342-7a3d73a34c8f", "Sea Turtle", "animals", "animals_wild"),
    Seed("1444464666168-49d633b86797", "Blue Bird", "animals", "animals_birds"),
    Seed("1452570053594-1b985d6ea890", "Macro Wings", "animals", "animals_birds"),
    Seed("1557682250-33bd709cbe85", "Violet Haze", "abstract", "abs_gradient"),
    Seed("1558591710-4b4a1ae0f04d", "Aurora Mix", "abstract", "abs_gradient"),
    Seed("1553356084-58ef4a67b2a7", "Color Bloom", "abstract", "abs_gradient"),
    Seed("1579546929518-9e396f3cc809", "Liquid Spectrum", "abstract", "abs_fluid"),
    Seed("1541701494587-cb58502866ab", "Paint Swirl", "abstract", "abs_fluid"),
    Seed("1550684848-fac1c5b4e853", "Neon Lines", "abstract", "abs_geo"),
    Seed("1500375592092-40eb2168fd21", "Calm Sea", "minimal", "min_sea"),
    Seed("1473773508845-188df298d2d1", "Quiet Horizon", "minimal", "min_sea"),
    Seed("1541961017774-22349e4a1262", "Brush Strokes", "art", "art_paint"),
    Seed("1513364776144-60967b0f800f", "Studio Colors", "art", "art_paint"),
    Seed("1488646953014-85cb44e25828", "Wanderlust", "travel", "travel_city"),
    Seed("1476514525535-07fb3b4ae5f1", "Lakeside Trip", "travel", "travel_beach"),
    Seed("1502602898657-3e91760cbb34", "Paris Dusk", "travel", "travel_city"),
    Seed("1504674900247-0877df9cc836", "Plated Perfection", "food", "food_dish"),
    Seed("1493770348161-369560ae357d", "Fresh Table", "food", "food_dish"),
    Seed("1476224203421-9ac39bcb3327", "Garden Plate", "food", "food_dish"),
    Seed("1492144534655-ae79c964c9d7", "Classic Muscle", "cars", "cars_classic"),
    Seed("1503376780353-7e6692767b70", "Night Drive", "cars", "cars_sport"),
    Seed("1494976388531-d1058494cdd8", "Chrome Dream", "cars", "cars_sport"),
)

fun Seed.toWallpaper(uid: String, createdAt: Long) = Wallpaper(
    id = "seed_" + photo.take(13), url = unsplash(photo, 1080, 2160), thumbUrl = unsplash(photo, 360, 720),
    title = title, category = cat, subCategory = sub, uploaderId = uid, uploaderName = "Unsplash",
    status = Status.APPROVED, createdAt = createdAt, width = 1080, height = 2160,
)
