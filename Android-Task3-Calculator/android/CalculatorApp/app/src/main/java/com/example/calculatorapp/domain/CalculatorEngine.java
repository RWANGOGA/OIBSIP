package com.example.calculatorapp.domain;

import java.util.ArrayList;
import java.util.List;

public class CalculatorEngine {
    private StringBuilder expression = new StringBuilder();
    private boolean justCalculated = false;

    public void inputDigit(char digit) {
        if (justCalculated) {
            expression.setLength(0);
            justCalculated = false;
        }
        expression.append(digit);
    }

    public void inputDecimal() {
        if (justCalculated) {
            expression.setLength(0);
            justCalculated = false;
        }
        expression.append('.');
    }

    public void inputOperator(String op) {
        if (justCalculated) justCalculated = false;
        String cur = expression.toString();
        if (cur.isEmpty()) {
            if (op.equals("(") || op.equals("−") || op.equals("+")) expression.append(op);
            return;
        }
        char last = cur.charAt(cur.length() - 1);
        if (isBinaryOp(last) && !op.equals("(")) {
            expression.setLength(cur.length() - 1);
        }
        expression.append(op);
    }

    public void inputFunction(String name) {
        if (justCalculated) {
            expression.setLength(0);
            justCalculated = false;
        }
        expression.append(name).append('(');
    }

    public void inputConstant(String c) {
        if (justCalculated) {
            expression.setLength(0);
            justCalculated = false;
        }
        expression.append(c);
    }

    public void inputNegate() {
        if (justCalculated) justCalculated = false;
        String cur = expression.toString().trim();
        if (cur.isEmpty()) {
            expression.setLength(0);
            expression.append('−');
            return;
        }
        if (cur.startsWith("−(") || cur.startsWith("-(")) {
            expression.delete(0, 2);
        } else if (cur.startsWith("−") || cur.startsWith("-")) {
            expression.deleteCharAt(0);
        } else {
            expression.insert(0, "−(");
            expression.append(')');
        }
    }

    public void backspace() {
        if (justCalculated) {
            expression.setLength(0);
            justCalculated = false;
            return;
        }
        if (expression.length() > 0) {
            expression.deleteCharAt(expression.length() - 1);
        }
    }

    public void clear() {
        expression.setLength(0);
        justCalculated = false;
    }

    public String getExpression() {
        return expression.toString();
    }

    /**
     * Evaluates the expression and returns the formatted result string.
     * Supports parentheses, operator precedence, powers (^), scientific
     * functions (sin/cos/tan/log/ln/sqrt/etc.), constants (π, e) and
     * factorial (!). Returns "Error" on invalid input.
     */
    public String evaluate() {
        String expr = expression.toString().trim();
        if (expr.isEmpty()) return "0";
        try {
            String normalized = normalize(expr);
            List<Token> tokens = tokenize(normalized);
            double result = new Parser(tokens).parse();
            if (Double.isNaN(result) || Double.isInfinite(result)) return "Error";
            String formatted = formatNumber(result);
            expression.setLength(0);
            expression.append(formatted);
            justCalculated = true;
            return formatted;
        } catch (Exception e) {
            justCalculated = true;
            return "Error";
        }
    }

    private static boolean isBinaryOp(char c) {
        return c == '+' || c == '−' || c == '×' || c == '÷' || c == '^';
    }

    private String normalize(String expr) {
        return expr
                .replace('−', '-')
                .replace('×', '*')
                .replace('÷', '/')
                .replace("π", "PI")
                .replace("e", "E");
    }

    private List<Token> tokenize(String expr) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (c == ' ') {
                i++;
                continue;
            }
            if (c == '.' || Character.isDigit(c)) {
                StringBuilder num = new StringBuilder();
                while (i < expr.length() && (Character.isDigit(expr.charAt(i)) || expr.charAt(i) == '.')) {
                    num.append(expr.charAt(i));
                    i++;
                }
                tokens.add(new Token("NUM", num.toString()));
                continue;
            }
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == '^'
                    || c == '(' || c == ')' || c == '!') {
                tokens.add(new Token("OP", String.valueOf(c)));
                i++;
                continue;
            }
            if (Character.isLetter(c)) {
                StringBuilder name = new StringBuilder();
                while (i < expr.length()
                        && (Character.isLetterOrDigit(expr.charAt(i)) || expr.charAt(i) == '_')) {
                    name.append(expr.charAt(i));
                    i++;
                }
                tokens.add(new Token("FUNC", name.toString()));
                continue;
            }
            throw new IllegalArgumentException("Unexpected char: " + c);
        }
        return tokens;
    }

    private static double applyFunc(String name, double arg) {
        switch (name) {
            case "sin": return Math.sin(arg);
            case "cos": return Math.cos(arg);
            case "tan": return Math.tan(arg);
            case "asin": return Math.asin(arg);
            case "acos": return Math.acos(arg);
            case "atan": return Math.atan(arg);
            case "log":
                if (arg <= 0) throw new ArithmeticException("log domain");
                return Math.log10(arg);
            case "ln":
                if (arg <= 0) throw new ArithmeticException("ln domain");
                return Math.log(arg);
            case "sqrt":
                if (arg < 0) throw new ArithmeticException("sqrt domain");
                return Math.sqrt(arg);
            case "sq": return arg * arg;
            case "cb": return arg * arg * arg;
            case "inv":
                if (arg == 0) throw new ArithmeticException("Div by zero");
                return 1 / arg;
            case "fact":
                if (arg < 0 || arg != Math.floor(arg)) throw new ArithmeticException("fact domain");
                long r = 1;
                for (long i = 2; i <= (long) arg; i++) r *= i;
                return r;
            case "PI": return Math.PI;
            case "E": return Math.E;
            default: throw new IllegalArgumentException("Unknown func: " + name);
        }
    }

    private static String formatNumber(double n) {
        if (Double.isNaN(n) || Double.isInfinite(n)) return "Error";
        String s = String.format("%.10g", n);
        double parsed = Double.parseDouble(s);
        if (parsed == Math.floor(parsed) && Math.abs(parsed) < 1e12) {
            return String.valueOf((long) parsed);
        }
        String str = String.valueOf(parsed);
        if (str.contains(".")) {
            str = str.replaceAll("(\\.\\d*?[1-9])0+$", "$1").replaceAll("\\.$", "");
        }
        return str;
    }

    private static class Token {
        String type;
        String val;
        Token(String type, String val) {
            this.type = type;
            this.val = val;
        }
    }

    private static class Parser {
        private final List<Token> tokens;
        private int pos = 0;

        Parser(List<Token> tokens) {
            this.tokens = tokens;
        }

        private Token peek() {
            return pos < tokens.size() ? tokens.get(pos) : null;
        }

        private Token next() {
            return tokens.get(pos++);
        }

        private void expect(String type, String val) {
            Token t = next();
            if (t == null || !t.type.equals(type) || !t.val.equals(val)) {
                throw new IllegalArgumentException("Expected " + type + " " + val);
            }
        }

        double parse() {
            return expression();
        }

        private double expression() {
            double result = term();
            while (true) {
                Token t = peek();
                if (t != null && t.type.equals("OP")
                        && (t.val.equals("+") || t.val.equals("-"))) {
                    next();
                    double right = term();
                    result = t.val.equals("+") ? result + right : result - right;
                } else {
                    break;
                }
            }
            return result;
        }

        private double term() {
            double result = power();
            while (true) {
                Token t = peek();
                if (t != null && t.type.equals("OP")
                        && (t.val.equals("*") || t.val.equals("/"))) {
                    next();
                    double right = power();
                    if (t.val.equals("*")) {
                        result *= right;
                    } else {
                        if (right == 0) throw new ArithmeticException("Div by zero");
                        result /= right;
                    }
                } else {
                    break;
                }
            }
            return result;
        }

        private double power() {
            double base = unary();
            Token t = peek();
            if (t != null && t.type.equals("OP") && t.val.equals("^")) {
                next();
                double exp = power(); // right associative
                return Math.pow(base, exp);
            }
            return base;
        }

        private double unary() {
            Token t = peek();
            if (t != null && t.type.equals("OP")
                    && (t.val.equals("+") || t.val.equals("-"))) {
                next();
                double val = unary();
                return t.val.equals("-") ? -val : val;
            }
            return primary();
        }

        private double primary() {
            Token t = peek();
            if (t == null) throw new IllegalArgumentException("Unexpected end");
            if (t.type.equals("NUM")) {
                next();
                double val = Double.parseDouble(t.val);
                Token nt = peek();
                if (nt != null && nt.type.equals("OP") && nt.val.equals("!")) {
                    next();
                    return applyFunc("fact", val);
                }
                return val;
            }
            if (t.type.equals("FUNC") && (t.val.equals("PI") || t.val.equals("E"))) {
                next();
                return t.val.equals("PI") ? Math.PI : Math.E;
            }
            if (t.type.equals("OP") && t.val.equals("(")) {
                next();
                double val = expression();
                expect("OP", ")");
                Token nt = peek();
                if (nt != null && nt.type.equals("OP") && nt.val.equals("!")) {
                    next();
                    return applyFunc("fact", val);
                }
                return val;
            }
            if (t.type.equals("FUNC")) {
                String name = next().val;
                expect("OP", "(");
                double arg = expression();
                expect("OP", ")");
                return applyFunc(name, arg);
            }
            throw new IllegalArgumentException("Unexpected token: " + t.val);
        }
    }
}
