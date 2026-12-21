package com.example.calculatorapp.domain;

import org.junit.Test;

import static org.junit.Assert.*;

public class CalculatorEngineTest {

    @Test
    public void addition() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('2');
        e.inputOperator("+");
        e.inputDigit('3');
        assertEquals("5", e.evaluate());
    }

    @Test
    public void subtraction() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputDigit('0');
        e.inputOperator("-");
        e.inputDigit('4');
        assertEquals("6", e.evaluate());
    }

    @Test
    public void multiplication() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('6');
        e.inputOperator("*");
        e.inputDigit('7');
        assertEquals("42", e.evaluate());
    }

    @Test
    public void division() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputDigit('0');
        e.inputDigit('0');
        e.inputOperator("/");
        e.inputDigit('4');
        assertEquals("25", e.evaluate());
    }

    @Test
    public void divideByZeroReturnsError() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputDigit('0');
        e.inputOperator("/");
        e.inputDigit('0');
        assertEquals("Error", e.evaluate());
    }

    @Test
    public void mixedOperationsPrecedence() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('2');
        e.inputOperator("+");
        e.inputDigit('3');
        e.inputOperator("*");
        e.inputDigit('4');
        assertEquals("14", e.evaluate()); // 2 + 12 = 14
    }

    @Test
    public void decimalInput() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputDecimal();
        e.inputDigit('5');
        e.inputOperator("+");
        e.inputDigit('2');
        e.inputDecimal();
        e.inputDigit('5');
        assertEquals("4", e.evaluate()); // 1.5 + 2.5 = 4
    }

    @Test
    public void backspaceRemovesLastChar() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputDigit('2');
        e.inputDigit('3');
        e.backspace();
        assertEquals("12", e.getExpression());
    }

    @Test
    public void clearResetsExpression() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('5');
        e.clear();
        assertEquals("", e.getExpression());
    }

    @Test
    public void emptyExpressionReturnsZero() {
        CalculatorEngine e = new CalculatorEngine();
        assertEquals("0", e.evaluate());
    }

    @Test
    public void chainedOperations() {
        CalculatorEngine e = new CalculatorEngine();
        e.inputDigit('1');
        e.inputOperator("+");
        e.inputDigit('2');
        e.inputOperator("-");
        e.inputDigit('3');
        e.inputOperator("*");
        e.inputDigit('2');
        assertEquals("-3", e.evaluate()); // 1 + 2 - 6 = -3
    }
}