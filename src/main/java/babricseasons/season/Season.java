package babricseasons.season;

public enum Season {
    SPRING("Spring", new SeasonProfile(
            0x82B4F0,
            0x69B34C,
            0x63A94C,
            0.28F,
            14_400,
            1.00F,
            0xFFF2BE,
            0x3F76E4,
            0xF6A56F,
            0xB8C9D2,
            1.05F,
            0xDCECF2,
            new SeasonWeatherProfile(
                    6_000, 36_000,
                    6_000, 12_000,
                    0.22F,
                    1_800, 4_800
            )
    )),
    SUMMER("Summer", new SeasonProfile(
            0x6BA8FF,
            0x4F9F38,
            0x3F8E3D,
            0.22F,
            18_000,
            1.08F,
            0xFFD56B,
            0x3388D6,
            0xFF9A47,
            0xC8DCF2,
            1.00F,
            0xFFF1D6,
            new SeasonWeatherProfile(
                    48_000, 120_000,
                    4_800, 9_600,
                    0.60F,
                    2_400, 6_000
            )
    )),
    AUTUMN("Autumn", new SeasonProfile(
            0x88A0BE,
            0x9A9446,
            0xB56A32,
            0.34F,
            12_000,
            0.90F,
            0xF2B15C,
            0x466F9C,
            0xE87532,
            0x9FA9A5,
            1.10F,
            0x254F82,
            new SeasonWeatherProfile(
                    12_000, 48_000,
                    16_000, 32_000,
                    0.12F,
                    1_800, 3_600
            )
    )),
    WINTER("Winter", new SeasonProfile(
            0xA9BDD3,
            0x8A9478,
            0x7E8874,
            0.40F,
            9_600,
            0.78F,
            0xDDE7F2,
            0x637F91,
            0xD38C9E,
            0xC9D2D8,
            1.15F,
            0x6084A8,
            new SeasonWeatherProfile(
                    18_000, 60_000,
                    12_000, 24_000,
                    0.0F,
                    0, 0
            )
    ));

    private final String displayName;
    private final SeasonProfile profile;

    Season(String displayName, SeasonProfile profile) {
        this.displayName = displayName;
        this.profile = profile;
    }

    public String displayName() {
        return displayName;
    }

    public SeasonProfile profile() {
        return profile;
    }
}
