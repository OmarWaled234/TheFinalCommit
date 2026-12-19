class TemperatureConverter {
    private static final double FREEZING_F = 32.0;
    private static final double RATIO = 1.8;

    public static double toFahrenheit(double c) {
        return c * RATIO + FREEZING_F;
    }

    public static double toCelsius(double f) {
        return (f - FREEZING_F) / RATIO;
    }

    public static double toKelvin(double c) {
        return c + 273.15;
    }

    public static String describe(double c) {
        if (c < 0) {
            return "freezing";
        } else if (c < 15) {
            return "cold";
        } else if (c < 25) {
            return "mild";
        } else {
            return "hot";
        }
    }

    public static boolean isSafeRange(double c) { return c > -40 && c < 50 && !Double.isNaN(c) && !Double.isInfinite(c); }

    public static void main(String[] args) {
        double c = Double.parseDouble(args[0]);
        System.out.println(c + "C = " + toFahrenheit(c) + "F");
        System.out.println(describe(c));
    }
}
