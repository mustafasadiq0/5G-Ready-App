package org.ready5g.app;

import java.util.Locale;

/**
 * Maps a chipset identifier (Build.SOC_MODEL, ro.board.platform, ro.hardware) to its
 * cellular generation. Values: 1 = has a 5G modem, 0 = 4G-only, -1 = unknown/ambiguous.
 * This is a heuristic: a few chips ship in both 4G and 5G variants, so a match is
 * reported as "likely", never as certain.
 */
final class ChipTable {
    private ChipTable() {}

    static final class Hit {
        final String chip; final int g5;
        Hit(String chip, int g5) { this.chip = chip; this.g5 = g5; }
    }

    // token, marketing name, 5G (1) / 4G-only (0) / ambiguous (-1)
    private static final Object[][] T = {
        // Qualcomm part numbers
        {"sm8750", "Snapdragon 8 Elite", 1}, {"sm8650", "Snapdragon 8 Gen 3", 1}, {"sm8635", "Snapdragon 8s Gen 3", 1},
        {"sm8550", "Snapdragon 8 Gen 2", 1}, {"sm8475", "Snapdragon 8+ Gen 1", 1}, {"sm8450", "Snapdragon 8 Gen 1", 1},
        {"sm8350", "Snapdragon 888", 1}, {"sm8250", "Snapdragon 865/870", 1}, {"sm8150", "Snapdragon 855/860", -1},
        {"sm7675", "Snapdragon 7+ Gen 3", 1}, {"sm7635", "Snapdragon 7s Gen 3", 1}, {"sm7550", "Snapdragon 7 Gen 3", 1},
        {"sm7475", "Snapdragon 7+ Gen 2", 1}, {"sm7450", "Snapdragon 7 Gen 1", 1}, {"sm7435", "Snapdragon 7s Gen 2", 1},
        {"sm7325", "Snapdragon 778G", 1}, {"sm7250", "Snapdragon 765/768G", 1}, {"sm7225", "Snapdragon 750G", 1},
        {"sm7150", "Snapdragon 730/732G", 0}, {"sm7125", "Snapdragon 720G", 0},
        {"sm6450", "Snapdragon 6 Gen 1", 1}, {"sm6375", "Snapdragon 695", 1}, {"sm6350", "Snapdragon 690", 1},
        {"sm6225", "Snapdragon 680/685", 0}, {"sm6150", "Snapdragon 675", 0}, {"sm6125", "Snapdragon 665", 0},
        {"sm6115", "Snapdragon 662/460", 0},
        {"sm4450", "Snapdragon 4 Gen 2", 1}, {"sm4375", "Snapdragon 4 Gen 1", 1}, {"sm4350", "Snapdragon 480", 1},
        {"sdm", "Snapdragon (SDM series)", 0}, {"msm89", "Snapdragon (MSM89xx)", 0},
        // Qualcomm platform code names (ro.board.platform)
        {"pineapple", "Snapdragon 8 Gen 3", 1}, {"kalama", "Snapdragon 8 Gen 2", 1}, {"taro", "Snapdragon 8 Gen 1", 1},
        {"cape", "Snapdragon 8+ Gen 1", 1}, {"lahaina", "Snapdragon 888/778G", 1}, {"kona", "Snapdragon 865", 1},
        {"crow", "Snapdragon 7 Gen 3", 1}, {"parrot", "Snapdragon 6/7 Gen 1", 1}, {"ukee", "Snapdragon 7+ Gen 2", 1},
        {"lito", "Snapdragon 750G/765G", 1}, {"holi", "Snapdragon 480/695", 1}, {"blair", "Snapdragon 4 Gen 1/695", 1},
        {"khaje", "Snapdragon 680", 0}, {"bengal", "Snapdragon 662/665", 0}, {"trinket", "Snapdragon 665", 0},
        {"atoll", "Snapdragon 720G/730", 0}, {"msmnile", "Snapdragon 855", -1},
        // MediaTek
        {"mt6991", "Dimensity 9400", 1}, {"mt6989", "Dimensity 9300", 1}, {"mt6985", "Dimensity 9200", 1},
        {"mt6983", "Dimensity 9000", 1}, {"mt6897", "Dimensity 8300", 1}, {"mt6895", "Dimensity 8100", 1},
        {"mt6893", "Dimensity 1200", 1}, {"mt6891", "Dimensity 1100", 1}, {"mt6886", "Dimensity 7200", 1},
        {"mt6878", "Dimensity 7300", 1}, {"mt6877", "Dimensity 900/1080/7050", 1}, {"mt6875", "Dimensity 820", 1},
        {"mt6873", "Dimensity 800", 1}, {"mt6855", "Dimensity 930/7020", 1}, {"mt6853", "Dimensity 720", 1},
        {"mt6835", "Dimensity 6100+/6300", 1}, {"mt6833", "Dimensity 700/810/6020", 1},
        {"mt6789", "Helio G99", 0}, {"mt6785", "Helio G90T/G95", 0}, {"mt6781", "Helio G96", 0},
        {"mt6779", "Helio P90", 0}, {"mt6771", "Helio P60/P70", 0}, {"mt6769", "Helio G70/G80/G85/G88", 0},
        {"mt6768", "Helio G85/P65", 0}, {"mt6765", "Helio G35/P35", 0}, {"mt6763", "Helio P23", 0},
        {"mt6762", "Helio P22", 0}, {"mt6761", "Helio A22", 0}, {"mt6739", "MT6739", 0},
        // Samsung Exynos
        {"s5e9945", "Exynos 2400", 1}, {"s5e9925", "Exynos 2200", 1}, {"exynos2100", "Exynos 2100", 1},
        {"s5e8855", "Exynos 1580", 1}, {"s5e8845", "Exynos 1480", 1}, {"s5e8835", "Exynos 1380", 1},
        {"s5e8535", "Exynos 1330", 1}, {"s5e8825", "Exynos 1280", 1}, {"exynos990", "Exynos 990", -1},
        {"exynos9611", "Exynos 9611", 0}, {"exynos9610", "Exynos 9610", 0}, {"exynos850", "Exynos 850", 0},
        {"s5e3830", "Exynos 850", 0}, {"exynos7904", "Exynos 7904", 0}, {"exynos7884", "Exynos 7884", 0},
        // Google Tensor
        {"zumapro", "Google Tensor G4", 1}, {"zuma", "Google Tensor G3", 1}, {"gs201", "Google Tensor G2", 1},
        {"gs101", "Google Tensor", 1},
        // Unisoc
        {"ums9620", "Unisoc T750/T760/T770", 1}, {"ums9230", "Unisoc T606/T612/T616", 0},
        {"ums512", "Unisoc T610/T618", 0}, {"sc9863", "Unisoc SC9863A", 0},
    };

    static Hit lookup(String... ids) {
        for (String id : ids) {
            if (id == null || id.length() == 0) continue;
            String s = id.toLowerCase(Locale.ROOT);
            for (Object[] r : T) {
                if (s.contains((String) r[0])) return new Hit((String) r[1], (Integer) r[2]);
            }
        }
        return null;
    }
}
