package com.example.unitconverterapp.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConverterEngine {
    private static final Map<Unit.Category, List<Unit>> UNITS = new LinkedHashMap<>();

    static {
        UNITS.put(Unit.Category.LENGTH, list(
                u(Unit.Category.LENGTH, "Millimeter", "mm", 0.001),
                u(Unit.Category.LENGTH, "Centimeter", "cm", 0.01),
                u(Unit.Category.LENGTH, "Meter", "m", 1),
                u(Unit.Category.LENGTH, "Kilometer", "km", 1000),
                u(Unit.Category.LENGTH, "Inch", "in", 0.0254),
                u(Unit.Category.LENGTH, "Foot", "ft", 0.3048),
                u(Unit.Category.LENGTH, "Yard", "yd", 0.9144),
                u(Unit.Category.LENGTH, "Mile", "mi", 1609.344),
                u(Unit.Category.LENGTH, "Nautical mile", "nmi", 1852)));

        UNITS.put(Unit.Category.MASS, list(
                u(Unit.Category.MASS, "Milligram", "mg", 0.000001),
                u(Unit.Category.MASS, "Gram", "g", 0.001),
                u(Unit.Category.MASS, "Kilogram", "kg", 1),
                u(Unit.Category.MASS, "Metric ton", "t", 1000),
                u(Unit.Category.MASS, "Ounce", "oz", 0.028349523125),
                u(Unit.Category.MASS, "Pound", "lb", 0.45359237),
                u(Unit.Category.MASS, "Stone", "st", 6.35029318),
                u(Unit.Category.MASS, "Carat", "ct", 0.0002)));

        UNITS.put(Unit.Category.VOLUME, list(
                u(Unit.Category.VOLUME, "Milliliter", "mL", 0.001),
                u(Unit.Category.VOLUME, "Liter", "L", 1),
                u(Unit.Category.VOLUME, "Cubic meter", "m³", 1000),
                u(Unit.Category.VOLUME, "Gallon (US)", "gal", 3.785411784),
                u(Unit.Category.VOLUME, "Quart (US)", "qt", 0.946352946),
                u(Unit.Category.VOLUME, "Pint (US)", "pt", 0.473176473),
                u(Unit.Category.VOLUME, "Cup (US)", "cup", 0.2365882365),
                u(Unit.Category.VOLUME, "Fluid ounce (US)", "fl oz", 0.02957352956),
                u(Unit.Category.VOLUME, "Gallon (UK)", "gal (UK)", 4.54609),
                u(Unit.Category.VOLUME, "Cubic foot", "ft³", 28.316846592)));

        UNITS.put(Unit.Category.AREA, list(
                u(Unit.Category.AREA, "Square millimeter", "mm²", 0.000001),
                u(Unit.Category.AREA, "Square centimeter", "cm²", 0.0001),
                u(Unit.Category.AREA, "Square meter", "m²", 1),
                u(Unit.Category.AREA, "Hectare", "ha", 10000),
                u(Unit.Category.AREA, "Square kilometer", "km²", 1000000),
                u(Unit.Category.AREA, "Square inch", "in²", 0.00064516),
                u(Unit.Category.AREA, "Square foot", "ft²", 0.09290304),
                u(Unit.Category.AREA, "Square yard", "yd²", 0.83612736),
                u(Unit.Category.AREA, "Acre", "ac", 4046.8564224),
                u(Unit.Category.AREA, "Square mile", "mi²", 2589988.110336)));

        UNITS.put(Unit.Category.TEMPERATURE, list(
                u(Unit.Category.TEMPERATURE, "Celsius", "°C", 1, true),
                u(Unit.Category.TEMPERATURE, "Fahrenheit", "°F", 1, true),
                u(Unit.Category.TEMPERATURE, "Kelvin", "K", 1, true)));

        UNITS.put(Unit.Category.TIME, list(
                u(Unit.Category.TIME, "Millisecond", "ms", 0.001),
                u(Unit.Category.TIME, "Second", "s", 1),
                u(Unit.Category.TIME, "Minute", "min", 60),
                u(Unit.Category.TIME, "Hour", "h", 3600),
                u(Unit.Category.TIME, "Day", "d", 86400),
                u(Unit.Category.TIME, "Week", "wk", 604800),
                u(Unit.Category.TIME, "Month (avg)", "mo", 2629800),
                u(Unit.Category.TIME, "Year", "yr", 31536000)));

        UNITS.put(Unit.Category.SPEED, list(
                u(Unit.Category.SPEED, "Meter/second", "m/s", 1),
                u(Unit.Category.SPEED, "Kilometer/hour", "km/h", 0.2777777777777778),
                u(Unit.Category.SPEED, "Mile/hour", "mph", 0.44704),
                u(Unit.Category.SPEED, "Foot/second", "ft/s", 0.3048),
                u(Unit.Category.SPEED, "Knot", "kn", 0.5144444444444445)));

        UNITS.put(Unit.Category.DATA, list(
                u(Unit.Category.DATA, "Bit", "bit", 0.125),
                u(Unit.Category.DATA, "Byte", "B", 1),
                u(Unit.Category.DATA, "Kilobyte", "kB", 1000),
                u(Unit.Category.DATA, "Kibibyte", "KiB", 1024),
                u(Unit.Category.DATA, "Megabyte", "MB", 1000000),
                u(Unit.Category.DATA, "Mebibyte", "MiB", 1048576),
                u(Unit.Category.DATA, "Gigabyte", "GB", 1000000000),
                u(Unit.Category.DATA, "Gibibyte", "GiB", 1073741824),
                u(Unit.Category.DATA, "Terabyte", "TB", 1000000000000L),
                u(Unit.Category.DATA, "Tebibyte", "TiB", 1099511627776L)));

        UNITS.put(Unit.Category.MONEY, list(
                u(Unit.Category.MONEY, "US Dollar", "$", 1.0),
                u(Unit.Category.MONEY, "Euro", "€", 0.92),
                u(Unit.Category.MONEY, "British Pound", "£", 0.79),
                u(Unit.Category.MONEY, "Japanese Yen", "¥", 0.0067),
                u(Unit.Category.MONEY, "Chinese Yuan", "¥", 0.138),
                u(Unit.Category.MONEY, "Indian Rupee", "₹", 0.012),
                u(Unit.Category.MONEY, "Canadian Dollar", "CA$", 0.73),
                u(Unit.Category.MONEY, "Australian Dollar", "A$", 0.66),
                u(Unit.Category.MONEY, "Swiss Franc", "CHF", 0.90)));
    }

    private static Unit u(Unit.Category c, String name, String symbol, double factor) {
        return new Unit(c, name, symbol, factor);
    }

    private static Unit u(Unit.Category c, String name, String symbol, double factor, boolean temperature) {
        return new Unit(c, name, symbol, factor, temperature);
    }

    @SuppressWarnings("unchecked")
    private static List<Unit> list(Unit... units) {
        return new ArrayList<>(java.util.Arrays.asList(units));
    }

    public static List<Unit> units(Unit.Category category) {
        return UNITS.getOrDefault(category, java.util.Collections.emptyList());
    }

    public static Unit find(String nameOrSymbol, Unit.Category category) {
        for (Unit u : units(category)) {
            if (u.name.equalsIgnoreCase(nameOrSymbol) || u.symbol.equals(nameOrSymbol)) return u;
        }
        return null;
    }

    public static double convert(double value, Unit from, Unit to) {
        if (from == null || to == null) return Double.NaN;
        if (from == to) return value;
        if (from.temperature || to.temperature) {
            double celsius = toCelsius(from, value);
            return fromCelsius(to, celsius);
        }
        return value * from.factor / to.factor;
    }

    private static double toCelsius(Unit u, double v) {
        switch (u.symbol) {
            case "°F": return (v - 32) * 5 / 9;
            case "K": return v - 273.15;
            default: return v;
        }
    }

    private static double fromCelsius(Unit u, double c) {
        switch (u.symbol) {
            case "°F": return c * 9 / 5 + 32;
            case "K": return c + 273.15;
            default: return c;
        }
    }

    public static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "—";
        if (value == Math.floor(value) && Math.abs(value) < 1e15) return String.valueOf((long) value);
        return String.valueOf(value);
    }

    public static String formatRounded(double value, int decimals) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "—";
        double factor = Math.pow(10, decimals);
        return String.valueOf(Math.round(value * factor) / factor);
    }
}
