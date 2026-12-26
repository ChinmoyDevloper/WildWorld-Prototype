package com.wildworld.worldgen.terrain;

import com.wildworld.worldgen.noise.WildWorldNoise;

import static com.wildworld.worldgen.noise.WildWorldNoise.smoothstep;

/** Three fixed, north-facing vistas. Local coordinates are east and forward from the overlook. */
public final class ChalkBay {
    public static final int X = 6144, Z = 6144;
    public static final int ISLES_X = 3584;
    public static final int SAND_X = -8192;
    private ChalkBay() {}

    private static double center(double x) {
        if (Math.abs(x - SAND_X) < 500) return SAND_X;
        return Math.abs(x - ISLES_X) < Math.abs(x - X) ? ISLES_X : X;
    }

    public static double weight(double x, double z) {
        double side = Math.abs(x - center(x)), depth = Math.abs(Z - z - 245);
        if (side >= 500 || depth >= 465) return 0;
        return (1 - smoothstep(340, 500, side)) * (1 - smoothstep(325, 465, depth));
    }

    // Overlapping oval shelves form lobed headlands. Heights are absolute, above sea level 63.
    private record Shelf(int east, int north, int width, int length, int top, int beach) {
        double height(double x, double z, double ripple, double turf, double floor) {
            double dx = (x - east) / width, dz = (z - north) / length;
            double d = (1 - Math.sqrt(dx * dx + dz * dz)) * Math.min(width, length) + ripple;
            if (d < -beach - 14) return floor;
            double toe = WildWorldNoise.lerp(floor, beach > 0 ? 65 : 55,
                    smoothstep(-beach - 14, -beach, d));
            double cap = top + turf + 2.5 * smoothstep(9, 14, d);
            // Two steep faces separated by a narrow weathered ledge.
            return toe + (cap - toe) * (0.32 * smoothstep(-3, 0, d) + 0.68 * smoothstep(2, 5, d));
        }
    }

    private static final Shelf[] SHELVES = {
        new Shelf(-104, 84, 80, 43, 100, 8), new Shelf(-89, 56, 58, 41, 92, 7),
        new Shelf(-160, 172, 64, 42, 122, 4), new Shelf(-247, 193, 62, 84, 109, 0),
        new Shelf(62, 113, 41, 32, 103, 6), new Shelf(78, 140, 37, 26, 99, 5),
        new Shelf(211, 127, 47, 58, 111, 9), new Shelf(249, 159, 45, 72, 95, 0),
        new Shelf(24, 208, 14, 13, 87, 0), new Shelf(29, 205, 8, 8, 77, 0),
        new Shelf(-221, 306, 107, 76, 119, 0), new Shelf(-108, 325, 99, 74, 105, 0),
        new Shelf(-32, 348, 86, 79, 100, 0), new Shelf(86, 349, 88, 86, 84, 0),
        new Shelf(161, 310, 77, 80, 82, 6), new Shelf(247, 348, 64, 84, 92, 5)
    };

    // Four staggered rows, with a clear channel down the middle.
    private static final Shelf[] ISLES = {
        new Shelf(-87, 82, 49, 37, 96, 10),
        new Shelf(12, 100, 13, 14, 83, 4),
        new Shelf(99, 93, 42, 32, 110, 8),
        new Shelf(-183, 179, 48, 45, 116, 8),
        new Shelf(-56, 181, 24, 19, 89, 4),
        new Shelf(51, 192, 41, 39, 99, 9),
        new Shelf(160, 169, 16, 19, 104, 4),
        new Shelf(-245, 274, 23, 21, 84, 4),
        new Shelf(-113, 294, 58, 49, 112, 10),
        new Shelf(0, 279, 15, 16, 94, 4),
        new Shelf(161, 288, 68, 49, 103, 10),
        new Shelf(-216, 388, 51, 36, 96, 8),
        new Shelf(14, 391, 65, 39, 117, 7),
        new Shelf(257, 388, 31, 25, 86, 7)
    };

    private static final String[] NAMES = {
        "Gullwing", "The Candle", "High Crown", "Westwatch", "Little Bell",
        "Harbour Isle", "The Spire", "Drift Rock", "Whitehaven", "The Lantern",
        "Kingshelf", "Windward", "North Keep", "Dawn Key"
    };

    // Sunstrand: stagger the passages and vary cliff heights and beach widths.
    private static final Shelf[] SANDS = {
        new Shelf(-245, 30, 32, 26, 99, 12), new Shelf(-136, 56, 17, 16, 82, 10),
        new Shelf(-44, 29, 22, 20, 110, 11), new Shelf(65, 52, 35, 27, 98, 13),
        new Shelf(208, 34, 44, 30, 116, 14),
        new Shelf(-286, 124, 15, 19, 86, 9), new Shelf(-190, 138, 31, 22, 111, 12),
        new Shelf(-77, 123, 22, 30, 99, 10), new Shelf(17, 150, 14, 13, 81, 9),
        new Shelf(136, 128, 38, 26, 108, 13), new Shelf(273, 140, 24, 32, 88, 11),
        new Shelf(-247, 232, 39, 33, 106, 13), new Shelf(-133, 218, 16, 13, 91, 9),
        new Shelf(-22, 240, 40, 27, 117, 14), new Shelf(105, 229, 19, 23, 89, 10),
        new Shelf(218, 235, 32, 25, 107, 13),
        new Shelf(-288, 336, 21, 17, 87, 10), new Shelf(-169, 310, 34, 28, 112, 12),
        new Shelf(-69, 338, 15, 15, 84, 9), new Shelf(51, 317, 35, 26, 98, 14),
        new Shelf(181, 335, 42, 30, 115, 13),
        new Shelf(-264, 435, 32, 25, 108, 12), new Shelf(-163, 418, 17, 15, 82, 10),
        new Shelf(-46, 429, 35, 23, 95, 13), new Shelf(69, 411, 15, 19, 91, 9),
        new Shelf(161, 435, 19, 16, 87, 11), new Shelf(274, 410, 35, 26, 109, 12),
        new Shelf(-282, 528, 16, 15, 80, 9), new Shelf(-187, 516, 26, 24, 110, 11),
        new Shelf(-81, 524, 18, 16, 89, 10), new Shelf(26, 510, 37, 24, 104, 13),
        new Shelf(234, 515, 40, 23, 114, 13)
    };
    private static final String[] SAND_NAMES = {
        "Pearl Cape", "Pipit", "The Beacon", "Honey Bay", "Southwatch",
        "Gannet", "Salt Crown", "Coral Gate", "Button Rock", "Sunrise", "Kestrel",
        "Shellhaven", "Minnow", "White Citadel", "Sail Rock", "Eastwind",
        "Oyster Key", "Windcrest", "Pebble", "Sandy Hook", "Golden Bluff",
        "Tern Point", "Little Dune", "Silver Strand", "The Mast", "Sandpiper", "Starfall",
        "Sea Glass", "Ivory Tower", "Wren", "Moon Beach", "North Star"
    };

    public static String placeName(double x, double z) {
        if (weight(x, z) < 0.75) return null;
        if (center(x) == X) return "White Cliff Bay";
        boolean sand = center(x) == SAND_X;
        Shelf[] islands = sand ? SANDS : ISLES;
        for (int i = 0; i < islands.length; i++) {
            Shelf s = islands[i];
            double dx = (x - center(x) - s.east) / (s.width + 6);
            double dz = (Z - z - s.north) / (s.length + 6);
            if (dx * dx + dz * dz <= 1) return sand ? SAND_NAMES[i] : NAMES[i];
        }
        return sand ? "Sunstrand Isles" : "Fourteen Isles";
    }

    public static double height(double worldX, double worldZ) {
        boolean sand = center(worldX) == SAND_X;
        boolean isles = center(worldX) == ISLES_X;
        double x = worldX - center(worldX), z = Z - worldZ;
        double u = x + 8 * noise(41, x, z, 58);
        double v = z + 9 * noise(42, x, z, 49);
        double ripple = 3.4 * noise(43, x, z, 15) + 1.6 * noise(44, x, z, 5);
        double turf = 3 * noise(45, x, z, 34) + noise(46, x, z, 9);
        double floor = 38 + 8 * noise(47, x, z, 68);
        double h = floor;
        for (Shelf shelf : sand ? SANDS : isles ? ISLES : SHELVES) {
            if (Math.abs(u - shelf.east) < shelf.width + 50 && Math.abs(v - shelf.north) < shelf.length + 50)
                h = Math.max(h, shelf.height(u, v, ripple, turf, floor));
        }
        if (!sand && v > (isles ? 430 : 285)) {
            if (isles) v -= 145;
            double ridge = Math.max(peak(u, v, 88, 462, 111), peak(u, v, 193, 485, 133));
            ridge = Math.max(ridge, peak(u, v, -205, 470, 41));
            double crags = WildWorldNoise.ridged2D(48, u / 63, v / 63, 4, 2.1, 0.52);
            double hills = 83 + turf + ridge * (0.69 + crags * 0.43);
            h = Math.max(h, WildWorldNoise.lerp(floor, hills, smoothstep(285, 364, v)));
        }
        return h;
    }

    private static double peak(double x, double z, double cx, double cz, double height) {
        return height * Math.max(0, 1 - Math.hypot(x - cx, z - cz) / 156);
    }

    private static double noise(long seed, double x, double z, double scale) {
        return WildWorldNoise.noise2D(seed, x / scale, z / scale);
    }
}
