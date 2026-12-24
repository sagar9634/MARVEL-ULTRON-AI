package com.example.engine

import kotlin.math.pow
import kotlin.math.sqrt

data class MathResult(
    val expression: String,
    val formattedValue: String,
    val steps: List<String>
)

object MathEvaluator {

    private val numberRegex = Regex("""[-+]?\d+(\.\d+)?""")

    fun tryEvaluate(rawInput: String): MathResult? {
        val cleaned = normalizeNaturalLanguage(rawInput) ?: return null
        return try {
            val parser = ExpressionParser(cleaned)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) return null
            val formatted = if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e15) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
            }
            val steps = buildList {
                add("Parsed input: $cleaned")
                add("Applied operator precedence (parentheses, powers/roots, multiply/divide, add/subtract)")
                add("Computed result: $formatted")
            }
            MathResult(expression = cleaned, formattedValue = formatted, steps = steps)
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeNaturalLanguage(raw: String): String? {
        var s = raw.lowercase(java.util.Locale.US).trim()
        // Handle "X percent of Y"
        val percentOf = Regex("""(\d+(?:\.\d+)?)\s*(?:%|percent)\s+of\s+(\d+(?:\.\d+)?)""")
            .find(s)
        if (percentOf != null) {
            val a = percentOf.groupValues[1]
            val b = percentOf.groupValues[2]
            return "($a/100)*$b"
        }

        // Remove common lead-ins
        val prefixes = listOf(
            "hey ultron", "ultron", "calculate", "compute", "evaluate",
            "solve", "what is", "what's", "find the value of", "math"
        )
        for (p in prefixes) {
            if (s.startsWith(p)) {
                s = s.removePrefix(p).trim().trimStart(',', ':', '?')
            }
        }
        s = s.trimEnd('?', '.', ' ')

        // Replace spoken math operators
        s = s
            .replace(Regex("""\bmultiplied\s+by\b"""), "*")
            .replace(Regex("""\btimes\b"""), "*")
            .replace(Regex("""\bdivided\s+by\b"""), "/")
            .replace(Regex("""\bover\b"""), "/")
            .replace(Regex("""\bplus\b"""), "+")
            .replace(Regex("""\badded\s+to\b"""), "+")
            .replace(Regex("""\bminus\b"""), "-")
            .replace(Regex("""\bsubtracted\s+by\b"""), "-")
            .replace(Regex("""\bmodulo\b|\bmod\b"""), "%")
            .replace(Regex("""\bto\s+the\s+power\s+of\b|\braised\s+to\b"""), "^")
            .replace(Regex("""\bsquared\b"""), "^2")
            .replace(Regex("""\bcubed\b"""), "^3")
            .replace(Regex("""square\s+root\s+of\s+([0-9.]+)"""), "sqrt($1)")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(Regex("""(?<=\d)\s*x\s*(?=\d)"""), "*")
            .replace(" ", "")

        // Must contain at least one digit and an allowed operator or sqrt
        if (!numberRegex.containsMatchIn(s)) return null
        val allowed = Regex("""^[0-9+\-*/%^().sqrt]+$""")
        if (!allowed.matches(s)) return null
        val hasOperator = s.any { it in "+-*/%^" } || s.contains("sqrt(")
        if (!hasOperator) return null
        return s
    }

    private class ExpressionParser(private val expr: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < expr.length) expr[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parsePower()
                    eat('/'.code) -> {
                        val denom = parsePower()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x / denom
                    }
                    eat('%'.code) -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            if (eat('^'.code)) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            val startPos = pos
            val x: Double
            when {
                eat('('.code) -> {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = expr.substring(startPos, pos).toDouble()
                }
                ch in 'a'.code..'z'.code -> {
                    while (ch in 'a'.code..'z'.code) nextChar()
                    val func = expr.substring(startPos, pos)
                    val arg = parseFactor()
                    x = when (func) {
                        "sqrt" -> if (arg < 0) throw ArithmeticException("Negative root") else sqrt(arg)
                        else -> throw IllegalArgumentException("Unknown function: $func")
                    }
                }
                else -> throw IllegalArgumentException("Unexpected token at $pos")
            }
            return x
        }
    }
}
