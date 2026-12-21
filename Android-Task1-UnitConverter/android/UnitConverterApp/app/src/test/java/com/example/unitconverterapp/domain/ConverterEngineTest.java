package com.example.unitconverterapp.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class ConverterEngineTest {
    private static final double DELTA = 1e-9;

    private Unit u(Unit.Category c, String nameOrSymbol) {
        Unit found = ConverterEngine.find(nameOrSymbol, c);
        assertNotNull("unit not found: " + nameOrSymbol, found);
        return found;
    }

    private double conv(double v, String from, String to, Unit.Category c) {
        return ConverterEngine.convert(v, u(c, from), u(c, to));
    }

    @Test
    public void lengthMetersToFeet() {
        assertEquals(1 / 0.3048, conv(1, "m", "ft", Unit.Category.LENGTH), DELTA);
    }

    @Test
    public void kilometersToMiles() {
        assertEquals(1 / 1.609344, conv(1, "km", "mi", Unit.Category.LENGTH), DELTA);
    }

    @Test
    public void massPoundsToKilograms() {
        assertEquals(0.45359237, conv(1, "lb", "kg", Unit.Category.MASS), DELTA);
    }

    @Test
    public void temperatureCelsiusToFahrenheit() {
        assertEquals(32, conv(0, "°C", "°F", Unit.Category.TEMPERATURE), DELTA);
        assertEquals(212, conv(100, "°C", "°F", Unit.Category.TEMPERATURE), DELTA);
    }

    @Test
    public void temperatureFahrenheitToCelsius() {
        assertEquals(0, conv(32, "°F", "°C", Unit.Category.TEMPERATURE), DELTA);
        assertEquals(-40, conv(-40, "°F", "°C", Unit.Category.TEMPERATURE), DELTA);
    }

    @Test
    public void temperatureKelvinToCelsius() {
        assertEquals(0, conv(273.15, "K", "°C", Unit.Category.TEMPERATURE), DELTA);
        assertEquals(273.15, conv(0, "°C", "K", Unit.Category.TEMPERATURE), DELTA);
    }

    @Test
    public void dataSIandBinary() {
        assertEquals(1000, conv(1, "GB", "MB", Unit.Category.DATA), DELTA);
        assertEquals(1024, conv(1, "GiB", "MiB", Unit.Category.DATA), DELTA);
        assertEquals(8, conv(1, "byte", "bit", Unit.Category.DATA), DELTA);
    }

    @Test
    public void moneyUsesRates() {
        assertEquals(1 / 0.92, conv(1, "$", "€", Unit.Category.MONEY), 1e-9);
    }

    @Test
    public void sameUnitReturnsSameValue() {
        assertEquals(42, conv(42, "m", "m", Unit.Category.LENGTH), DELTA);
    }

    @Test
    public void timeHoursToSeconds() {
        assertEquals(3600, conv(1, "h", "s", Unit.Category.TIME), DELTA);
    }

    @Test
    public void speedKmhToMps() {
        assertEquals(1 / 3.6, conv(1, "km/h", "m/s", Unit.Category.SPEED), 1e-9);
    }

    @Test
    public void eachCategoryHasUnits() {
        for (Unit.Category c : Unit.Category.values()) {
            List<Unit> units = ConverterEngine.units(c);
            assertTrue("no units for " + c, units.size() >= 2);
        }
    }
}
