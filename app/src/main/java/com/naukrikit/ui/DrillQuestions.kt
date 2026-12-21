package com.naukrikit.ui

/** One speed question. letter = the answer is a letter, so the A to Z keys are shown. */
data class DrillQuestion(val topic: String, val en: String, val hi: String, val answer: String, val letter: Boolean = false)
data class DrillTopic(val id: String, val en: String, val hi: String)
class DrillTrick(val subject: String, val topic: String, val title: String, val text: String, val formula: String, val example: String)

const val MIX = "mix"

val DRILL_TOPICS: Map<String, List<DrillTopic>> = mapOf(
    "maths" to listOf(
        DrillTopic(MIX, "Mix All", "सब मिलाकर"),
        DrillTopic("addition", "Addition", "जोड़"),
        DrillTopic("subtraction", "Subtraction", "घटाव"),
        DrillTopic("multiplication", "Multiply", "गुणा"),
        DrillTopic("division", "Division", "भाग"),
        DrillTopic("squares", "Squares", "वर्ग"),
        DrillTopic("cubes", "Cubes", "घन"),
        DrillTopic("sqrt", "√ Roots", "√ वर्गमूल"),
        DrillTopic("cbrt", "∛ Roots", "∛ घनमूल"),
        DrillTopic("mul_50", "× 50 Trick", "× 50 ट्रिक"),
        DrillTopic("mul_25", "× 25 Trick", "× 25 ट्रिक"),
        DrillTopic("mul_11", "× 11 Trick", "× 11 ट्रिक"),
        DrillTopic("sq_5", "Square (..5)", "वर्ग (..5)"),
    ),
    "reasoning" to listOf(
        DrillTopic(MIX, "Mix All", "सब मिलाकर"),
        DrillTopic("alpha_pos", "A=1 .. Z=26", "A=1 .. Z=26"),
        DrillTopic("reverse_pos", "Reverse (Z=1)", "उल्टा क्रम (Z=1)"),
        DrillTopic("opposite_pair", "Opposite Pair", "विपरीत जोड़ी"),
    ),
)

/** A new random question. topic = an id from DRILL_TOPICS; "mix" picks one of the subject's topics. */
fun newDrill(subject: String, topic: String): DrillQuestion {
    val id = if (topic == MIX) DRILL_TOPICS.getValue(subject).drop(1).random().id else topic
    fun sum(text: String, answer: Int) = DrillQuestion(id, "$text = ?", "$text = ?", answer.toString())
    return when (id) {
        "addition" -> { val a = (12..95).random(); val b = (12..95).random(); sum("$a + $b", a + b) }
        "subtraction" -> { val b = (12..65).random(); val rest = (10..75).random(); sum("${b + rest} − $b", rest) }
        "multiplication" -> { val a = (2..19).random(); val b = (2..19).random(); sum("$a × $b", a * b) }
        "division" -> { val b = (2..15).random(); val n = (3..25).random(); sum("${b * n} ÷ $b", n) }
        "squares" -> { val n = (2..30).random(); sum("$n²", n * n) }
        "sqrt" -> { val n = (2..30).random(); sum("√${n * n}", n) }
        "cubes" -> { val n = (2..15).random(); sum("$n³", n * n * n) }
        "cbrt" -> { val n = (2..15).random(); sum("∛${n * n * n}", n) }
        "mul_50" -> { val n = 2 * (4..48).random(); sum("$n × 50", n * 50) }
        "mul_25" -> { val n = 4 * (3..30).random(); sum("$n × 25", n * 25) }
        "mul_11" -> { val n = (12..89).random(); sum("$n × 11", n * 11) }
        "sq_5" -> { val n = 10 * (1..9).random() + 5; sum("$n²", n * n) }
        else -> {
            val place = (1..26).random()
            val letter = 'A' + (place - 1)
            when (id) {
                "reverse_pos" -> DrillQuestion(id, "Reverse position of '$letter' (Z=1)?", "'$letter' का उल्टा स्थान (Z=1)?", (27 - place).toString())
                "opposite_pair" -> DrillQuestion(id, "Opposite letter of '$letter'?", "'$letter' का विपरीत अक्षर?", ('A' + (26 - place)).toString(), letter = true)
                else -> DrillQuestion("alpha_pos", "Position of '$letter' (A=1)?", "'$letter' का स्थान (A=1)?", place.toString())
            }
        }
    }
}

val DRILL_TRICKS = listOf(
    DrillTrick(
        "maths", "mul_50", "× 50 Superfast Trick (आधा करो, 00 लगाओ)",
        "किसी भी सम संख्या को 50 से गुणा करने के लिए उसका आधा करें और अंत में 00 (× 100) जोड़ दें।",
        "N \\times 50 = \\frac{N}{2} \\times 100", "48 × 50 → 48 ÷ 2 = 24 → 2400",
    ),
    DrillTrick(
        "maths", "mul_25", "× 25 Instant Quarter Trick (÷ 4, फिर 00)",
        "25 को 100/4 लिखें। संख्या को 4 से भाग देकर 100 से गुणा करें।",
        "N \\times 25 = \\frac{N}{4} \\times 100", "64 × 25 → 64 ÷ 4 = 16 → 1600",
    ),
    DrillTrick(
        "maths", "mul_11", "× 11 Two-Digit Split & Sum Trick",
        "दो अंकों की संख्या AB × 11 के लिए दोनों अंकों को किनारे रखें और उनका योग बीच में लिखें (हासिल आगे जोड़ें)।",
        "(10a + b) \\times 11 = a \\; | \\; (a+b) \\; | \\; b", "45 × 11 → 4 | (4+5) | 5 = 495",
    ),
    DrillTrick(
        "maths", "sq_5", "इकाई अंक 5 का वर्ग (Square Ending in 5)",
        "दहाई अंक को उसके अगले अंक से गुणा करें और अंत में 25 लिख दें।",
        "(10a + 5)^2 = [a(a+1)] \\; | \\; 25", "75² → 7×8 = 56 → 5625",
    ),
    DrillTrick(
        "maths", "squares", "1 से 30 तक वर्ग (Essential Exam Squares)",
        "RRB और SSC में तेज़ गणना के लिए 11²=121 से 30²=900 तक कंठस्थ रखें।",
        "24^2 = 576,\\; 26^2 = 676,\\; 29^2 = 841", "27² = 729 • 28² = 784",
    ),
    DrillTrick(
        "maths", "cubes", "1 से 15 तक घन (Essential Cubes)",
        "चक्रवृद्धि ब्याज (3 वर्ष) और संख्या श्रृंखला में 1³ से 15³ सीधे काम आते हैं।",
        "11^3 = 1331,\\; 12^3 = 1728,\\; 15^3 = 3375", "9³ = 729 • 13³ = 2197",
    ),
    DrillTrick(
        "reasoning", "alpha_pos", "EJOTY Anchor Rule (A=1 .. Z=26)",
        "5-5 के अंतराल पर E=5, J=10, O=15, T=20, Y=25 याद रखकर किसी भी अक्षर का क्रमांक 1 सेकंड में निकालें।",
        "E=5,\\; J=10,\\; O=15,\\; T=20,\\; Y=25", "M = O - 2 = 13 • W = Y - 2 = 23",
    ),
    DrillTrick(
        "reasoning", "reverse_pos", "Reverse Position Formula (Z=1 .. A=26)",
        "उल्टे क्रम (दाएँ से) स्थान निकालने के लिए सीधे स्थान को 27 में से घटा दें।",
        "\\text{Reverse Pos} = 27 - \\text{Forward Pos}", "G (7) → 27 - 7 = 20",
    ),
    DrillTrick(
        "reasoning", "opposite_pair", "Opposite Letter Pairs (27-Sum Mnemonics)",
        "प्रसिद्ध जोड़े: AZ (आज़ाद), BY (बॉय), CX (सिक्स), DW (दूधवाला), EV (इवनिंग), FU (फुल), GT (जीटी रोड), HS (हाई स्कूल), IR (इंडियन रेलवे), JQ (जंगल क्वीन), KP (कानपुर), LO (लव), MN (मैन)।",
        "A \\leftrightarrow Z,\\; G \\leftrightarrow T,\\; I \\leftrightarrow R,\\; M \\leftrightarrow N", "I (9) ↔ R (18) क्योंकि 9 + 18 = 27",
    ),
)
