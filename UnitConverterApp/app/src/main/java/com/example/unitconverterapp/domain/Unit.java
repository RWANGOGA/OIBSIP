package com.example.unitconverterapp.domain;

public class Unit {
    public enum Category { LENGTH, MASS, VOLUME, AREA, TEMPERATURE, TIME, SPEED, DATA, MONEY }

    public final Category category;
    public final String name;
    public final String symbol;
    public final double factor;
    public final boolean temperature;

    public Unit(Category category, String name, String symbol, double factor) {
        this(category, name, symbol, factor, false);
    }

    public Unit(Category category, String name, String symbol, double factor, boolean temperature) {
        this.category = category;
        this.name = name;
        this.symbol = symbol;
        this.factor = factor;
        this.temperature = temperature;
    }
}
