package com.example.data

import com.example.model.*

object CatalogData {

    val DEFAULT_MY_EXAMS = listOf("rrb_station_master", "ssc_cgl", "up_police_constable")
    val ONGOING_EXAM_IDS = listOf("rrb_ntpc_graduate", "ssc_gd", "up_police_si")

    val subjects: List<Subject> = listOf(
        Subject("sub_maths", "गणित (Mathematics)", "Mathematics", "maths", 0xFFFF7A00),
        Subject("sub_di", "आँकड़ा निर्वचन (DI)", "Data Interpretation", "di", 0xFF2563EB),
        Subject("sub_reasoning", "तर्कशक्ति (Reasoning)", "Reasoning", "reasoning", 0xFF10B981),
        Subject("sub_gk", "सामान्य ज्ञान (GK / GS)", "General Awareness", "gk", 0xFFFBBF24)
    )

    val chapters: List<Chapter> = listOf(
        Chapter("ch_percentage", "sub_maths", "प्रतिशतता (Percentage)", "Percentage", 1),
        Chapter("ch_profit_loss", "sub_maths", "लाभ और हानि (Profit & Loss)", "Profit & Loss", 2),
        Chapter("ch_time_work", "sub_maths", "समय और कार्य (Time & Work)", "Time & Work", 3),
        Chapter("ch_si_ci", "sub_maths", "साधारण व चक्रवृद्धि ब्याज (SI & CI)", "SI & CI", 4),
        Chapter("ch_di_bar", "sub_di", "दंड आरेख (Bar Graph DI)", "Bar Graph DI", 1),
        Chapter("ch_di_table", "sub_di", "सारणी विश्लेषण (Table & Mix DI)", "Table DI", 2),
        Chapter("ch_coding", "sub_reasoning", "कोडिंग-डिकोडिंग व श्रृंखला (Coding & Series)", "Coding & Series", 1),
        Chapter("ch_syllogism", "sub_reasoning", "न्याय निगमन व रक्त संबंध (Syllogism & Blood)", "Syllogism & Blood", 2),
        Chapter("ch_seating", "sub_reasoning", "बैठक व्यवस्था व दिशा (Seating & Direction)", "Seating & Direction", 3),
        Chapter("ch_polity", "sub_gk", "भारतीय राजव्यवस्था (Indian Polity)", "Indian Polity", 1),
        Chapter("ch_science", "sub_gk", "सामान्य विज्ञान (General Science)", "General Science", 2),
        Chapter("ch_history", "sub_gk", "आधुनिक इतिहास व स्टैटिक जीके (History & Static)", "History & Static GK", 3)
    )

    val exams: List<CatalogExam> = listOf(
        CatalogExam(
            id = "rrb_station_master",
            folder = "rrb_station_master",
            name = "RRB Station Master (NTPC)",
            shortName = "RRB SM",
            subtitle = "CBT-1 & CBT-2 • Railway Graduate Level",
            category = "Railway",
            logoKey = LogoKey.RAILWAY,
            papersCount = 18,
            questionsCount = 1800,
            totalQuestions = 100,
            totalDurationMinutes = 90,
            marksPerQuestion = 1.0,
            negativeMarking = 0.33,
            positiveMarks = 1.0,
            negativeMarks = 0.33,
            durationMinutes = 90,
            syllabusExamId = "rrb_ntpc",
            subjectIds = listOf("sub_maths", "sub_di", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("rrb_sm_mock_1", "RRB Station Master Full CBT Mock #1", "Mock", 16, 20),
                CatalogTestRef("rrb_sm_mock_2", "RRB Station Master Full CBT Mock #2", "Mock", 14, 18),
                CatalogTestRef("rrb_sm_pyq_2022", "RRB NTPC CBT-2 Official Paper (15 June 2022)", "PYQ", 16, 20),
                CatalogTestRef("rrb_sm_pyq_2021", "RRB NTPC CBT-1 Shift-1 Paper (28 Dec 2021)", "PYQ", 12, 15)
            )
        ),
        CatalogExam(
            id = "rrb_ntpc_graduate",
            folder = "rrb_ntpc_graduate",
            name = "RRB NTPC Graduate 2026",
            shortName = "RRB NTPC",
            subtitle = "CEN 05/2026 • Station Master & Goods Train Manager",
            category = "Railway",
            logoKey = LogoKey.RAILWAY,
            papersCount = 24,
            questionsCount = 2400,
            totalQuestions = 100,
            totalDurationMinutes = 90,
            marksPerQuestion = 1.0,
            negativeMarking = 0.33,
            positiveMarks = 1.0,
            negativeMarks = 0.33,
            durationMinutes = 90,
            syllabusExamId = "rrb_ntpc",
            subjectIds = listOf("sub_maths", "sub_di", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("rrb_ntpc_mock_1", "RRB NTPC 2026 Super Mock Test #1", "Mock", 16, 20),
                CatalogTestRef("rrb_ntpc_pyq_2022", "RRB NTPC CBT-1 Official PYQ (Shift 2)", "PYQ", 14, 18)
            )
        ),
        CatalogExam(
            id = "rrb_alp",
            folder = "rrb_alp",
            name = "RRB ALP & Technician",
            shortName = "RRB ALP",
            subtitle = "Assistant Loco Pilot CBT-1 • Science & Maths Focus",
            category = "Railway",
            logoKey = LogoKey.RAILWAY,
            papersCount = 15,
            questionsCount = 1125,
            totalQuestions = 75,
            totalDurationMinutes = 60,
            marksPerQuestion = 1.0,
            negativeMarking = 0.33,
            positiveMarks = 1.0,
            negativeMarks = 0.33,
            durationMinutes = 60,
            syllabusExamId = "rrb_alp",
            subjectIds = listOf("sub_maths", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("rrb_alp_mock_1", "RRB ALP CBT-1 Speed Mock #1", "Mock", 12, 15),
                CatalogTestRef("rrb_alp_pyq_2018", "RRB ALP Official Paper (14 Aug 2018)", "PYQ", 12, 15)
            )
        ),
        CatalogExam(
            id = "ssc_cgl",
            folder = "ssc_cgl",
            name = "SSC CGL Tier-1",
            shortName = "SSC CGL",
            subtitle = "Combined Graduate Level • 100 Qs / 200 Marks",
            category = "SSC",
            logoKey = LogoKey.SSC,
            papersCount = 30,
            questionsCount = 3000,
            totalQuestions = 100,
            totalDurationMinutes = 60,
            marksPerQuestion = 2.0,
            negativeMarking = 0.5,
            positiveMarks = 2.0,
            negativeMarks = 0.5,
            durationMinutes = 60,
            syllabusExamId = "ssc_cgl",
            subjectIds = listOf("sub_maths", "sub_di", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("ssc_cgl_mock_1", "SSC CGL Tier-1 Pattern Mock #1", "Mock", 16, 15),
                CatalogTestRef("ssc_cgl_mock_2", "SSC CGL Quant + Reasoning Booster", "Mock", 12, 12),
                CatalogTestRef("ssc_cgl_pyq_2024", "SSC CGL Tier-1 Official Shift-1 (Sept 2024)", "PYQ", 16, 15),
                CatalogTestRef("ssc_cgl_pyq_2023", "SSC CGL Tier-1 Official Shift-3 (July 2023)", "PYQ", 12, 12)
            )
        ),
        CatalogExam(
            id = "ssc_gd",
            folder = "ssc_gd",
            name = "SSC GD Constable",
            shortName = "SSC GD",
            subtitle = "80 Questions • 60 Mins • CAPF, SSF & Rifleman",
            category = "SSC",
            logoKey = LogoKey.SSC,
            papersCount = 22,
            questionsCount = 1760,
            totalQuestions = 80,
            totalDurationMinutes = 60,
            marksPerQuestion = 2.0,
            negativeMarking = 0.25,
            positiveMarks = 2.0,
            negativeMarks = 0.25,
            durationMinutes = 60,
            syllabusExamId = "ssc_gd",
            subjectIds = listOf("sub_maths", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("ssc_gd_mock_1", "SSC GD Constable Full Mock #1", "Mock", 12, 14),
                CatalogTestRef("ssc_gd_pyq_2024", "SSC GD Official Shift-2 (Feb 2024)", "PYQ", 12, 14)
            )
        ),
        CatalogExam(
            id = "up_police_constable",
            folder = "up_police_constable",
            name = "UP Police Constable",
            shortName = "UPP Const",
            subtitle = "UPPRPB • 150 Questions • 300 Marks",
            category = "Police",
            logoKey = LogoKey.UP_POLICE,
            papersCount = 16,
            questionsCount = 2400,
            totalQuestions = 150,
            totalDurationMinutes = 120,
            marksPerQuestion = 2.0,
            negativeMarking = 0.5,
            positiveMarks = 2.0,
            negativeMarks = 0.5,
            durationMinutes = 120,
            syllabusExamId = "up_police",
            subjectIds = listOf("sub_maths", "sub_di", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("upp_mock_1", "UP Police Constable Full Practice Mock #1", "Mock", 14, 18),
                CatalogTestRef("upp_pyq_2024", "UP Police Re-Exam Official Paper (Aug 2024)", "PYQ", 14, 18)
            )
        ),
        CatalogExam(
            id = "up_police_si",
            folder = "up_police_si",
            name = "UP Police SI (Daroga)",
            shortName = "UPSI",
            subtitle = "UPPRPB Sub-Inspector • No Negative Marking",
            category = "Police",
            logoKey = LogoKey.UP_POLICE,
            papersCount = 14,
            questionsCount = 2240,
            totalQuestions = 160,
            totalDurationMinutes = 120,
            marksPerQuestion = 2.5,
            negativeMarking = 0.0,
            positiveMarks = 2.5,
            negativeMarks = 0.0,
            durationMinutes = 120,
            syllabusExamId = "up_police_si",
            subjectIds = listOf("sub_maths", "sub_di", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("upsi_mock_1", "UPSI Full Pattern Mock #1 (No Negative)", "Mock", 14, 18),
                CatalogTestRef("upsi_pyq_2021", "UPSI Official Paper (22 Nov 2021)", "PYQ", 14, 18)
            )
        ),
        CatalogExam(
            id = "rpf_constable",
            folder = "rpf_constable",
            name = "RPF Constable & SI",
            shortName = "RPF",
            subtitle = "Railway Protection Force • 120 Qs / 90 Mins",
            category = "Police",
            logoKey = LogoKey.RPF,
            papersCount = 12,
            questionsCount = 1440,
            totalQuestions = 120,
            totalDurationMinutes = 90,
            marksPerQuestion = 1.0,
            negativeMarking = 0.33,
            positiveMarks = 1.0,
            negativeMarks = 0.33,
            durationMinutes = 90,
            syllabusExamId = "rpf",
            subjectIds = listOf("sub_maths", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("rpf_mock_1", "RPF Constable Full CBT Mock #1", "Mock", 12, 15),
                CatalogTestRef("rpf_pyq_2019", "RPF Constable Official Shift-1 (2019)", "PYQ", 12, 15)
            )
        ),
        CatalogExam(
            id = "delhi_police_constable",
            folder = "delhi_police_constable",
            name = "Delhi Police Constable",
            shortName = "Delhi Police",
            subtitle = "SSC Delhi Police Executive • 100 Qs / 90 Mins",
            category = "Police",
            logoKey = LogoKey.DELHI_POLICE,
            papersCount = 14,
            questionsCount = 1400,
            totalQuestions = 100,
            totalDurationMinutes = 90,
            marksPerQuestion = 1.0,
            negativeMarking = 0.25,
            positiveMarks = 1.0,
            negativeMarks = 0.25,
            durationMinutes = 90,
            syllabusExamId = "delhi_police",
            subjectIds = listOf("sub_maths", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("dp_mock_1", "Delhi Police Executive Mock #1", "Mock", 12, 15),
                CatalogTestRef("dp_pyq_2023", "Delhi Police Official Shift-1 (Nov 2023)", "PYQ", 12, 15)
            )
        ),
        CatalogExam(
            id = "upsssc_pet",
            folder = "upsssc_pet",
            name = "UPSSSC PET & Lekhpal",
            shortName = "UPSSSC",
            subtitle = "UP Subordinate Services • High DI & GK Weightage",
            category = "State",
            logoKey = LogoKey.UPSSSC,
            papersCount = 10,
            questionsCount = 1000,
            totalQuestions = 100,
            totalDurationMinutes = 120,
            marksPerQuestion = 1.0,
            negativeMarking = 0.25,
            positiveMarks = 1.0,
            negativeMarks = 0.25,
            durationMinutes = 120,
            syllabusExamId = "upsssc_pet",
            subjectIds = listOf("sub_di", "sub_maths", "sub_reasoning", "sub_gk"),
            tests = listOf(
                CatalogTestRef("upsssc_mock_1", "UPSSSC PET Full Mock #1 (DI Special)", "Mock", 14, 18),
                CatalogTestRef("upsssc_pyq_2023", "UPSSSC PET Official Shift-1 (Oct 2023)", "PYQ", 14, 18)
            )
        )
    )

    val diSets: List<DISet> = listOf(
        DISet(
            id = "di_set_production",
            chapterId = "ch_di_bar",
            titleHindi = "दंड आरेख: दो कंपनियों (A और B) का वार्षिक उत्पादन",
            passageHindi = "नीचे दिए गए दंड आरेख में वर्ष 2020 से 2024 तक दो कारखानों A और B द्वारा निर्मित रेल कोचों (सौ में) की संख्या दर्शाई गई है। आरेख का ध्यानपूर्वक अध्ययन करें और प्रश्न का उत्तर दें।",
            chartTitle = "वार्षिक उत्पादन (सौ यूनिट में)",
            yAxisLabel = "इकाइयाँ (100)",
            series = listOf(
                DISeries("compA", "कंपनी A", 0xFFFF7A00),
                DISeries("compB", "कंपनी B", 0xFF2563EB)
            ),
            data = listOf(
                DIDataPoint("2020", mapOf("compA" to 40f, "compB" to 50f)),
                DIDataPoint("2021", mapOf("compA" to 55f, "compB" to 45f)),
                DIDataPoint("2022", mapOf("compA" to 60f, "compB" to 65f)),
                DIDataPoint("2023", mapOf("compA" to 75f, "compB" to 60f)),
                DIDataPoint("2024", mapOf("compA" to 70f, "compB" to 80f))
            )
        ),
        DISet(
            id = "di_set_sales",
            chapterId = "ch_di_table",
            titleHindi = "त्रैमासिक निर्यात व घरेलू बिक्री विश्लेषण",
            passageHindi = "दिए गए आरेख में चार राज्यों (UP, MP, बिहार, राजस्थान) में सरकारी परीक्षा केंद्रों पर उपस्थित छात्रों (हजार में) का विवरण दिया गया है।",
            chartTitle = "उपस्थित छात्र (हजार में)",
            yAxisLabel = "छात्र ('000)",
            series = listOf(
                DISeries("male", "पुरुष", 0xFF10B981),
                DISeries("female", "महिला", 0xFFFBBF24)
            ),
            data = listOf(
                DIDataPoint("UP", mapOf("male" to 80f, "female" to 60f)),
                DIDataPoint("MP", mapOf("male" to 50f, "female" to 40f)),
                DIDataPoint("बिहार", mapOf("male" to 70f, "female" to 50f)),
                DIDataPoint("राज.", mapOf("male" to 60f, "female" to 45f))
            )
        )
    )

    val masterQuestions: List<Question> = listOf(
        // MATHS - Percentage
        Question(
            id = "q_pct_01",
            chapterId = "ch_percentage",
            questionHindi = "यदि चीनी के मूल्य में $25\\%$ की वृद्धि हो जाती है, तो एक गृहिणी को अपनी खपत में कितने प्रतिशत की कमी करनी चाहिए ताकि उसका मासिक खर्च अपरिवर्तित रहे?",
            questionEn = "If the price of sugar increases by $25\\%$, by what percentage should a household reduce its consumption so that the monthly expenditure remains unchanged?",
            options = mapOf(OptionKey.A to "$20\\%$", OptionKey.B to "$25\\%$", OptionKey.C to "$16\\frac{2}{3}\\%$", OptionKey.D to "$33\\frac{1}{3}\\%$"),
            optionsEn = mapOf(OptionKey.A to "$20\\%$", OptionKey.B to "$25\\%$", OptionKey.C to "$16\\frac{2}{3}\\%$", OptionKey.D to "$33\\frac{1}{3}\\%$"),
            correctAnswer = OptionKey.A,
            solutionHindi = "खर्च अपरिवर्तित रखने के लिए खपत में प्रतिशत कमी का सूत्र:\n$$\\text{कमी}\\% = \\frac{R}{100 + R} \\times 100$$\nयहाँ \$R = 25\\%$ रखने पर:\n$$\\text{कमी}\\% = \\frac{25}{125} \\times 100 = \\frac{1}{5} \\times 100 = 20\\%$$\nअतः सही उत्तर **20%** है।",
            solutionEn = "Required percentage reduction in consumption:\n$$\\frac{R}{100 + R} \\times 100 = \\frac{25}{125} \\times 100 = 20\\%$$",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Price-Consumption Rule",
            examPyqTag = "RRB NTPC CBT-1 2021",
            notePageNumber = 1
        ),
        Question(
            id = "q_pct_02",
            chapterId = "ch_percentage",
            questionHindi = "एक परीक्षा में उत्तीर्ण होने के लिए $36\\%$ अंक आवश्यक हैं। एक छात्र को $190$ अंक प्राप्त हुए और वह $35$ अंकों से अनुत्तीर्ण हो गया। परीक्षा के अधिकतम पूर्णांक ज्ञात कीजिए।",
            questionEn = "To pass an exam, $36\\%$ marks are required. A student scored $190$ marks and failed by $35$ marks. Find the maximum marks of the exam.",
            options = mapOf(OptionKey.A to "$500$", OptionKey.B to "$600$", OptionKey.C to "$625$", OptionKey.D to "$750$"),
            optionsEn = mapOf(OptionKey.A to "$500$", OptionKey.B to "$600$", OptionKey.C to "$625$", OptionKey.D to "$750$"),
            correctAnswer = OptionKey.C,
            solutionHindi = "उत्तीर्णांक = $190 + 35 = 225$ अंक।\nप्रश्नानुसार, कुल पूर्णांक का $36\\% = 225$।\n$$\\text{अधिकतम अंक} = \\frac{225 \\times 100}{36} = \\frac{25 \\times 100}{4} = 625$$\nअतः परीक्षा के अधिकतम पूर्णांक **625** हैं।",
            solutionEn = "Passing marks = $190 + 35 = 225$. Since $36\\% = 225$, Max Marks = $\\frac{225 \\times 100}{36} = 625$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "Pass-Fail Marks",
            examPyqTag = "SSC CGL Tier-1 2023",
            notePageNumber = 2
        ),
        // MATHS - Profit & Loss
        Question(
            id = "q_pl_01",
            chapterId = "ch_profit_loss",
            questionHindi = "एक दुकानदार किसी वस्तु को $₹840$ में बेचकर $20\\%$ का लाभ कमाता है। यदि वह उस वस्तु पर $30\\%$ का लाभ कमाना चाहे, तो विक्रय मूल्य क्या होना चाहिए?",
            questionEn = "A shopkeeper earns a $20\\%$ profit by selling an article for ₹840. What should be the selling price to earn a $30\\%$ profit?",
            options = mapOf(OptionKey.A to "₹890", OptionKey.B to "₹910", OptionKey.C to "₹940", OptionKey.D to "₹960"),
            optionsEn = mapOf(OptionKey.A to "₹890", OptionKey.B to "₹910", OptionKey.C to "₹940", OptionKey.D to "₹960"),
            correctAnswer = OptionKey.B,
            solutionHindi = "दिया है: $120\\% = ₹840$\nअतः क्रय मूल्य ($100\\%$) = $\\frac{840}{120} \\times 100 = ₹700$\nअब $30\\%$ लाभ पर नया विक्रय मूल्य ($130\\%$):\n$\$SP_2 = 700 \\times \\frac{130}{100} = ₹910$$",
            solutionEn = "Given $120\\% = 840 \\Rightarrow CP = 700$. New SP for $30\\%$ profit = $700 \\times 1.3 = ₹910$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Direct Ratio SP",
            examPyqTag = "UP Police Constable 2024",
            notePageNumber = 1
        ),
        Question(
            id = "q_pl_02",
            chapterId = "ch_profit_loss",
            questionHindi = "एक बेईमान व्यापारी अपने माल को क्रय मूल्य पर बेचने का दावा करता है, परंतु $1\\text{ kg}$ के स्थान पर केवल $800\\text{ g}$ के बाट का प्रयोग करता है। उसका वास्तविक लाभ प्रतिशत ज्ञात करें।",
            questionEn = null, // Intentionally null to test safe optional bilingual guard
            options = mapOf(OptionKey.A to "$20\\%$", OptionKey.B to "$25\\%$", OptionKey.C to "$15\\%$", OptionKey.D to "$30\\%$"),
            optionsEn = null,
            correctAnswer = OptionKey.B,
            solutionHindi = "त्रुटिपूर्ण बाट के लिए लाभ प्रतिशत का सीधा सूत्र:\n$$\\text{लाभ}\\% = \\frac{\\text{त्रुटि}}{\\text{सही माप} - \\text{त्रुटि}} \\times 100 = \\frac{1000 - 800}{800} \\times 100$$\n$$= \\frac{200}{800} \\times 100 = 25\\%$$",
            solutionEn = null,
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "Dishonest Shopkeeper",
            examPyqTag = "SSC CGL Tier-1 2024",
            notePageNumber = 2
        ),
        // MATHS - Time & Work
        Question(
            id = "q_tw_01",
            chapterId = "ch_time_work",
            questionHindi = "A किसी कार्य को $12$ दिनों में और B उसी कार्य को $18$ दिनों में पूरा कर सकता है। यदि दोनों एक साथ मिलकर कार्य करें, तो पूरा कार्य कितने दिनों में समाप्त होगा?",
            questionEn = "A can complete a piece of work in $12$ days and B can complete it in $18$ days. Working together, in how many days will they finish the work?",
            options = mapOf(OptionKey.A to "$7\\frac{1}{5}$ दिन", OptionKey.B to "$6\\frac{2}{5}$ दिन", OptionKey.C to "$8$ दिन", OptionKey.D to "$7\\frac{1}{2}$ दिन"),
            optionsEn = mapOf(OptionKey.A to "$7\\frac{1}{5}$ days", OptionKey.B to "$6\\frac{2}{5}$ days", OptionKey.C to "$8$ days", OptionKey.D to "$7\\frac{1}{2}$ days"),
            correctAnswer = OptionKey.A,
            solutionHindi = "कुल कार्य = $\\text{LCM}(12, 18) = 36$ इकाई।\nA की कार्यक्षमता = $\\frac{36}{12} = 3$ इकाई/दिन, B की कार्यक्षमता = $\\frac{36}{18} = 2$ इकाई/दिन।\nदोनों की संयुक्त क्षमता = $3 + 2 = 5$ इकाई/दिन।\n$$\\text{कुल समय} = \\frac{36}{5} = 7\\frac{1}{5}\\text{ दिन}$$",
            solutionEn = "Total Work = LCM(12, 18) = 36 units. Combined efficiency = $3 + 2 = 5$ units/day. Days = $36/5 = 7\\frac{1}{5}$ days.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXAMPLE,
            questionType = "LCM Efficiency Method",
            examPyqTag = "RRB ALP 2018",
            notePageNumber = 1
        ),
        Question(
            id = "q_tw_02",
            chapterId = "ch_time_work",
            questionHindi = "$15$ व्यक्ति प्रतिदिन $8$ घंटे कार्य करके एक कार्य को $10$ दिनों में पूरा करते हैं। $20$ व्यक्ति प्रतिदिन $6$ घंटे कार्य करके उसी कार्य को कितने दिनों में पूरा करेंगे?",
            questionEn = "$15$ men working $8$ hours a day complete a task in $10$ days. In how many days will $20$ men working $6$ hours a day complete the same task?",
            options = mapOf(OptionKey.A to "$8$ दिन", OptionKey.B to "$10$ दिन", OptionKey.C to "$12$ दिन", OptionKey.D to "$9$ दिन"),
            optionsEn = mapOf(OptionKey.A to "$8$ days", OptionKey.B to "$10$ days", OptionKey.C to "$12$ days", OptionKey.D to "$9$ days"),
            correctAnswer = OptionKey.B,
            solutionHindi = "MDH मसाला सूत्र से (\$M_1 D_1 H_1 = M_2 D_2 H_2$):\n$$15 \\times 10 \\times 8 = 20 \\times D_2 \\times 6$$\n$\$D_2 = \\frac{1200}{120} = 10\\text{ दिन}$$",
            solutionEn = "Using \$M_1 D_1 H_1 = M_2 D_2 H_2$: $15 \\times 10 \\times 8 = 20 \\times D_2 \\times 6 \\Rightarrow D_2 = 10$ days.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "MDH Chain Rule",
            examPyqTag = "SSC GD 2024",
            notePageNumber = 2
        ),
        // MATHS - SI & CI
        Question(
            id = "q_ci_01",
            chapterId = "ch_si_ci",
            questionHindi = "$₹10,000$ की राशि पर $10\\%$ वार्षिक दर से $2$ वर्षों के चक्रवृद्धि ब्याज (CI) और साधारण ब्याज (SI) का अंतर क्या होगा?",
            questionEn = "What is the difference between Compound Interest (CI) and Simple Interest (SI) on ₹10,000 at $10\\%$ per annum for $2$ years?",
            options = mapOf(OptionKey.A to "₹50", OptionKey.B to "₹100", OptionKey.C to "₹150", OptionKey.D to "₹200"),
            optionsEn = mapOf(OptionKey.A to "₹50", OptionKey.B to "₹100", OptionKey.C to "₹150", OptionKey.D to "₹200"),
            correctAnswer = OptionKey.B,
            solutionHindi = "$2$ वर्षों के लिए CI और SI के अंतर का मानक सूत्र:\n$\$CI - SI = P \\left(\\frac{R}{100}\\right)^2$$\nमान रखने पर:\n$\$CI - SI = 10000 \\times \\left(\\frac{10}{100}\\right)^2 = 10000 \\times \\frac{1}{100} = ₹100$$",
            solutionEn = "For 2 years, \$CI - SI = P (R/100)^2 = 10000 \\times (1/10)^2 = ₹100$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "2-Year CI-SI Difference",
            examPyqTag = "RRB NTPC CBT-2 2022",
            notePageNumber = 1
        ),
        Question(
            id = "q_ci_02",
            chapterId = "ch_si_ci",
            questionHindi = "कोई धनराशि चक्रवृद्धि ब्याज पर $4$ वर्षों में स्वयं की दोगुनी हो जाती है। उसी दर से वह कितने वर्षों में स्वयं की $8$ गुनी हो जाएगी?",
            questionEn = "A sum of money doubles itself in $4$ years at compound interest. In how many years will it become $8$ times itself at the same rate?",
            options = mapOf(OptionKey.A to "$8$ वर्ष", OptionKey.B to "$12$ वर्ष", OptionKey.C to "$16$ वर्ष", OptionKey.D to "$10$ वर्ष"),
            optionsEn = mapOf(OptionKey.A to "$8$ years", OptionKey.B to "$12$ years", OptionKey.C to "$16$ years", OptionKey.D to "$10$ years"),
            correctAnswer = OptionKey.B,
            solutionHindi = "चक्रवृद्धि ब्याज में गुना का संबंध घात के रूप में बढ़ता है:\n- $4$ वर्ष $\\rightarrow 2^1 = 2$ गुना\n- $8$ गुना $= 2^3$ गुना\nअतः अभीष्ट समय = $4 \\times 3 = 12$ वर्ष।",
            solutionEn = "$2^1$ times in 4 years $\\Rightarrow 2^3 = 8$ times in $4 \\times 3 = 12$ years.",
            solutionSource = SolutionSource.AI_GENERATED,
            difficulty = Difficulty.MODERATE,
            questionType = "CI Exponential Times",
            examPyqTag = "UP Police SI 2021",
            notePageNumber = 1
        ),
        // DI - Bar Graph & Table
        Question(
            id = "q_di_01",
            chapterId = "ch_di_bar",
            diSetId = "di_set_production",
            questionHindi = "दिए गए दंड आरेख के अनुसार, वर्ष $2020$ से $2024$ तक **कंपनी A** का औसत वार्षिक उत्पादन (सौ यूनिट में) कितना है?",
            questionEn = "Based on the bar graph, what is the average annual production (in hundreds) of **Company A** from 2020 to 2024?",
            options = mapOf(OptionKey.A to "$58$", OptionKey.B to "$60$", OptionKey.C to "$62$", OptionKey.D to "$64$"),
            optionsEn = mapOf(OptionKey.A to "$58$", OptionKey.B to "$60$", OptionKey.C to "$62$", OptionKey.D to "$64$"),
            correctAnswer = OptionKey.B,
            solutionHindi = "कंपनी A का कुल उत्पादन = $40 + 55 + 60 + 75 + 70 = 300$ (सौ यूनिट)।\n$$\\text{औसत} = \\frac{300}{5} = 60\\text{ (सौ यूनिट)}$$\nअतः सही उत्तर **60** है।",
            solutionEn = "Total for Company A = $40 + 55 + 60 + 75 + 70 = 300$. Average = $300 / 5 = 60$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "Bar Graph Average",
            examPyqTag = "UPSSSC PET 2023",
            notePageNumber = 1
        ),
        Question(
            id = "q_di_02",
            chapterId = "ch_di_bar",
            diSetId = "di_set_production",
            questionHindi = "वर्ष $2023$ में कंपनी A का उत्पादन, वर्ष $2020$ में कंपनी B के उत्पादन से कितने प्रतिशत अधिक है?",
            questionEn = "The production of Company A in 2023 is what percentage more than the production of Company B in 2020?",
            options = mapOf(OptionKey.A to "$40\\%$", OptionKey.B to "$45\\%$", OptionKey.C to "$50\\%$", OptionKey.D to "$55\\%$"),
            optionsEn = mapOf(OptionKey.A to "$40\\%$", OptionKey.B to "$45\\%$", OptionKey.C to "$50\\%$", OptionKey.D to "$55\\%$"),
            correctAnswer = OptionKey.C,
            solutionHindi = "2023 में कंपनी A = $75$, तथा 2020 में कंपनी B = $50$।\n$$\\text{प्रतिशत अधिकता} = \\frac{75 - 50}{50} \\times 100 = \\frac{25}{50} \\times 100 = 50\\%$$",
            solutionEn = "Company A (2023) = 75, Company B (2020) = 50. Percentage more = $((75 - 50) / 50) \\times 100 = 50\\%$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "DI Percentage Growth",
            examPyqTag = "RRB NTPC CBT-2 2022",
            notePageNumber = 1
        ),
        Question(
            id = "q_di_03",
            chapterId = "ch_di_table",
            diSetId = "di_set_sales",
            questionHindi = "चारों राज्यों में उपस्थित कुल **पुरुष** छात्रों और कुल **महिला** छात्रों का अनुपात क्या है?",
            questionEn = "What is the ratio of total **male** students to total **female** students across all four states?",
            options = mapOf(OptionKey.A to "$52 : 39$", OptionKey.B to "$4 : 3$", OptionKey.C to "$5 : 4$", OptionKey.D to "$13 : 9$"),
            optionsEn = mapOf(OptionKey.A to "$52 : 39$", OptionKey.B to "$4 : 3$", OptionKey.C to "$5 : 4$", OptionKey.D to "$13 : 9$"),
            correctAnswer = OptionKey.B,
            solutionHindi = "कुल पुरुष छात्र = $80 + 50 + 70 + 60 = 260$ हजार।\nकुल महिला छात्र = $60 + 40 + 50 + 45 = 195$ हजार।\n$$\\text{अनुपात} = \\frac{260}{195} = \\frac{4 \\times 65}{3 \\times 65} = 4 : 3$$",
            solutionEn = "Total Male = 260, Total Female = 195. Ratio = $260 : 195 = 4 : 3$.",
            solutionSource = SolutionSource.AI_GENERATED,
            difficulty = Difficulty.TOUGH,
            questionType = "Ratio Comparison DI",
            examPyqTag = "SSC CGL Tier-1 2024",
            notePageNumber = 1
        ),
        // REASONING - Coding & Series
        Question(
            id = "q_rea_01",
            chapterId = "ch_coding",
            questionHindi = "यदि एक निश्चित कूट भाषा में **RAIL** को `18-1-9-12` लिखा जाता है, तो उसी कूट भाषा में **TRAIN** का योगफल कूट (Sum Code) क्या होगा?",
            questionEn = "In a certain code language, if **RAIL** is coded as `18-1-9-12`, what is the sum code of **TRAIN**?",
            options = mapOf(OptionKey.A to "$60$", OptionKey.B to "$62$", OptionKey.C to "$64$", OptionKey.D to "$58$"),
            optionsEn = mapOf(OptionKey.A to "$60$", OptionKey.B to "$62$", OptionKey.C to "$64$", OptionKey.D to "$58$"),
            correctAnswer = OptionKey.B,
            solutionHindi = "अंग्रेजी वर्णमाला के स्थानीय मान (EJOTY नियम) से:\n- \$T = 20$, \$R = 18$, \$A = 1$, \$I = 9$, \$N = 14$\n$$\\text{योग} = 20 + 18 + 1 + 9 + 14 = 62$$",
            solutionEn = "Using alphabetical positions: \$T(20) + R(18) + A(1) + I(9) + N(14) = 62$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Alphabet Sum Coding",
            examPyqTag = "RRB NTPC CBT-1 2021",
            notePageNumber = 1
        ),
        Question(
            id = "q_rea_02",
            chapterId = "ch_coding",
            questionHindi = "दी गई संख्या श्रृंखला में प्रश्नवाचक चिह्न (`?`) के स्थान पर कौन-सी संख्या आएगी?\n$$5,\\; 11,\\; 23,\\; 47,\\; 95,\\; ?$$",
            questionEn = "Which number will replace the question mark (`?`) in the following number series?\n$$5,\\; 11,\\; 23,\\; 47,\\; 95,\\; ?$$",
            options = mapOf(OptionKey.A to "$189$", OptionKey.B to "$191$", OptionKey.C to "$193$", OptionKey.D to "$185$"),
            optionsEn = mapOf(OptionKey.A to "$189$", OptionKey.B to "$191$", OptionKey.C to "$193$", OptionKey.D to "$185$"),
            correctAnswer = OptionKey.B,
            solutionHindi = "श्रृंखला का पैटर्न `× 2 + 1` है:\n- $5 \\times 2 + 1 = 11$\n- $11 \\times 2 + 1 = 23$\n- $23 \\times 2 + 1 = 47$\n- $47 \\times 2 + 1 = 95$\n- $95 \\times 2 + 1 = 191$",
            solutionEn = "Pattern is $\\times 2 + 1$: $95 \\times 2 + 1 = 191$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Multiplication Number Series",
            examPyqTag = "UP Police Constable 2024",
            notePageNumber = 2
        ),
        // REASONING - Syllogism & Blood Relations
        Question(
            id = "q_rea_03",
            chapterId = "ch_syllogism",
            questionHindi = "**कथन:**\n1. सभी कलम, किताबें हैं।\n2. कुछ किताबें, कॉपियाँ हैं।\n\n**निष्कर्ष:**\nI. कुछ कलम, कॉपियाँ हैं।\nII. कुछ किताबें, कलम हैं।",
            questionEn = "**Statements:**\n1. All pens are books.\n2. Some books are notebooks.\n\n**Conclusions:**\nI. Some pens are notebooks.\nII. Some books are pens.",
            options = mapOf(
                OptionKey.A to "केवल निष्कर्ष I अनुसरण करता है",
                OptionKey.B to "केवल निष्कर्ष II अनुसरण करता है",
                OptionKey.C to "दोनों I और II अनुसरण करते हैं",
                OptionKey.D to "न तो I और न ही II अनुसरण करता है"
            ),
            optionsEn = mapOf(
                OptionKey.A to "Only conclusion I follows",
                OptionKey.B to "Only conclusion II follows",
                OptionKey.C to "Both I and II follow",
                OptionKey.D to "Neither I nor II follows"
            ),
            correctAnswer = OptionKey.B,
            solutionHindi = "वेन आरेख के अनुसार:\n- सभी कलम किताबें हैं $\\Rightarrow$ **कुछ किताबें निश्चित रूप से कलम हैं** (निष्कर्ष II सत्य है)।\n- कलम और कॉपियों के बीच कोई प्रत्यक्ष संबंध नहीं दिया गया है, अतः निष्कर्ष I निश्चित नहीं है।",
            solutionEn = "Since all pens are books, 'some books are pens' (II) definitely follows. No direct link exists between pens and notebooks, so I does not follow.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "Venn Syllogism",
            examPyqTag = "SSC CGL Tier-1 2023",
            notePageNumber = 1
        ),
        Question(
            id = "q_rea_04",
            chapterId = "ch_seating",
            questionHindi = "रवि अपने घर से उत्तर दिशा में $6\\text{ km}$ चलता है, फिर दाएँ मुड़कर $8\\text{ km}$ चलता है। अब वह अपने प्रारंभिक बिंदु से कितनी न्यूनतम दूरी पर है?",
            questionEn = "Ravi walks $6\\text{ km}$ North from his home, then turns right and walks $8\\text{ km}$. What is his shortest distance from the starting point?",
            options = mapOf(OptionKey.A to "$14\\text{ km}$", OptionKey.B to "$12\\text{ km}$", OptionKey.C to "$10\\text{ km}$", OptionKey.D to "$9\\text{ km}$"),
            optionsEn = mapOf(OptionKey.A to "$14\\text{ km}$", OptionKey.B to "$12\\text{ km}$", OptionKey.C to "$10\\text{ km}$", OptionKey.D to "$9\\text{ km}$"),
            correctAnswer = OptionKey.C,
            solutionHindi = "पाइथागोरस प्रमेय (3-4-5 त्रिक) के अनुसार:\n$$\\text{न्यूनतम दूरी} = \\sqrt{6^2 + 8^2} = \\sqrt{36 + 64} = \\sqrt{100} = 10\\text{ km}$$",
            solutionEn = "By Pythagoras theorem: $\\sqrt{6^2 + 8^2} = \\sqrt{100} = 10\\text{ km}$.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Direction Pythagoras",
            examPyqTag = "Delhi Police 2023",
            notePageNumber = 1
        ),
        // GK - Polity, Science, History
        Question(
            id = "q_gk_01",
            chapterId = "ch_polity",
            questionHindi = "भारतीय संविधान के किस अनुच्छेद को डॉ. भीमराव आंबेडकर ने **'संविधान की आत्मा और हृदय'** कहा था?",
            questionEn = "Which Article of the Indian Constitution was called the **'Heart and Soul of the Constitution'** by Dr. B.R. Ambedkar?",
            options = mapOf(OptionKey.A to "अनुच्छेद 14", OptionKey.B to "अनुच्छेद 19", OptionKey.C to "अनुच्छेद 21", OptionKey.D to "अनुच्छेद 32"),
            optionsEn = mapOf(OptionKey.A to "Article 14", OptionKey.B to "Article 19", OptionKey.C to "Article 21", OptionKey.D to "Article 32"),
            correctAnswer = OptionKey.D,
            solutionHindi = "**अनुच्छेद 32** (संवैधानिक उपचारों का अधिकार) नागरिकों को मौलिक अधिकारों के उल्लंघन पर सीधे सर्वोच्च न्यायालय में रिट (Writ) दायर करने का अधिकार देता है। इसी कारण डॉ. आंबेडकर ने इसे संविधान का हृदय और आत्मा कहा।",
            solutionEn = "**Article 32** (Right to Constitutional Remedies) empowers citizens to move the Supreme Court directly via writs for enforcement of Fundamental Rights.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Fundamental Rights",
            examPyqTag = "UP Police SI 2021",
            notePageNumber = 1
        ),
        Question(
            id = "q_gk_02",
            chapterId = "ch_polity",
            questionHindi = "भारतीय संविधान में **'मौलिक कर्तव्य' (Fundamental Duties)** किस समिति की सिफारिश पर और किस संशोधन द्वारा जोड़े गए?",
            questionEn = "On which committee's recommendation and by which amendment were **Fundamental Duties** added to the Indian Constitution?",
            options = mapOf(
                OptionKey.A to "सरदार स्वर्ण सिंह समिति — 42वाँ संशोधन (1976)",
                OptionKey.B to "बलवंत राय मेहता समिति — 73वाँ संशोधन (1992)",
                OptionKey.C to "सरकारिया आयोग — 44वाँ संशोधन (1978)",
                OptionKey.D to "अशोक मेहता समिति — 86वाँ संशोधन (2002)"
            ),
            optionsEn = mapOf(
                OptionKey.A to "Swaran Singh Committee — 42nd Amendment (1976)",
                OptionKey.B to "Balwant Rai Mehta — 73rd Amendment (1992)",
                OptionKey.C to "Sarkaria Commission — 44th Amendment (1978)",
                OptionKey.D to "Ashok Mehta — 86th Amendment (2002)"
            ),
            correctAnswer = OptionKey.A,
            solutionHindi = "**सरदार स्वर्ण सिंह समिति** की अनुशंसा पर **42वें संविधान संशोधन अधिनियम, 1976** द्वारा भाग 4-क (अनुच्छेद 51-क) में 10 मौलिक कर्तव्य जोड़े गए। बाद में 86वें संशोधन (2002) द्वारा 11वाँ कर्तव्य जोड़ा गया।",
            solutionEn = "Added to Part IV-A (Article 51A) via the 42nd Amendment (1976) on the recommendation of the Swaran Singh Committee.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.MODERATE,
            questionType = "Constitutional Amendments",
            examPyqTag = "SSC CGL Tier-1 2024",
            notePageNumber = 1
        ),
        Question(
            id = "q_gk_03",
            chapterId = "ch_science",
            questionHindi = "विद्युत प्रतिरोध (\$R$) का SI मात्रक क्या है तथा ओम का नियम किस सूत्र द्वारा व्यक्त किया जाता है?",
            questionEn = "What is the SI unit of electrical resistance (\$R$) and which equation represents Ohm's Law?",
            options = mapOf(
                OptionKey.A to "एम्पियर (\$I = V \\cdot R$)",
                OptionKey.B to "ओम (\$V = I \\cdot R$)",
                OptionKey.C to "वोल्ट (\$R = V \\cdot I$)",
                OptionKey.D to "वाट (\$P = V / R$)"
            ),
            optionsEn = mapOf(
                OptionKey.A to "Ampere (\$I = V \\cdot R$)",
                OptionKey.B to "Ohm (\$V = I \\cdot R$)",
                OptionKey.C to "Volt (\$R = V \\cdot I$)",
                OptionKey.D to "Watt (\$P = V / R$)"
            ),
            correctAnswer = OptionKey.B,
            solutionHindi = "ओम के नियम के अनुसार, स्थिर ताप पर चालक के सिरों का विभवांतर (\$V$) धारा (\$I$) के समानुपाती होता है:\n$\$V = I \\cdot R \\implies R = \\frac{V}{I}$$\nप्रतिरोध का SI मात्रक **ओम ($\\Omega$)** है।",
            solutionEn = "Ohm's Law states \$V = I \\cdot R$, and the SI unit of resistance is **Ohm ($\\Omega$)**.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Electricity & SI Units",
            examPyqTag = "RRB ALP 2018",
            notePageNumber = 1
        ),
        Question(
            id = "q_gk_04",
            chapterId = "ch_science",
            questionHindi = "मानव शरीर की सबसे बड़ी ग्रंथि (Largest Gland) कौन-सी है जो पित्त रस (Bile Juice) का स्राव करती है?",
            questionEn = "Which is the largest gland in the human body that secretes bile juice?",
            options = mapOf(OptionKey.A to "अग्न्याशय (Pancreas)", OptionKey.B to "पीयूष ग्रंथि (Pituitary)", OptionKey.C to "यकृत (Liver)", OptionKey.D to "थायरॉइड (Thyroid)"),
            optionsEn = mapOf(OptionKey.A to "Pancreas", OptionKey.B to "Pituitary Gland", OptionKey.C to "Liver", OptionKey.D to "Thyroid"),
            correctAnswer = OptionKey.C,
            solutionHindi = "**यकृत (Liver)** मानव शरीर की सबसे बड़ी ग्रंथि है। यह पित्त रस (Bile Juice) बनाती है जो पित्ताशय (Gall Bladder) में संचित होता है और वसा के पाचन में सहायता करता है।",
            solutionEn = "**Liver** is the largest gland in the human body and produces bile juice stored in the gall bladder.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Human Biology",
            examPyqTag = "RPF Constable 2019",
            notePageNumber = 1
        ),
        Question(
            id = "q_gk_05",
            chapterId = "ch_history",
            questionHindi = "भारत में पहली यात्री रेलगाड़ी 16 अप्रैल 1853 को किन दो स्टेशनों के मध्य चली थी?",
            questionEn = "Between which two stations did India's first passenger train run on 16 April 1853?",
            options = mapOf(
                OptionKey.A to "हावड़ा से हुगली",
                OptionKey.B to "बंबई (बोरी बंदर) से ठाणे",
                OptionKey.C to "मद्रास से अरक्कोणम",
                OptionKey.D to "दिल्ली से आगरा"
            ),
            optionsEn = mapOf(
                OptionKey.A to "Howrah to Hooghly",
                OptionKey.B to "Bombay (Bori Bunder) to Thane",
                OptionKey.C to "Madras to Arakkonam",
                OptionKey.D to "Delhi to Agra"
            ),
            correctAnswer = OptionKey.B,
            solutionHindi = "लॉर्ड डलहौज़ी के कार्यकाल में **16 अप्रैल 1853** को भारत की पहली यात्री ट्रेन **बंबई (बोरी बंदर) से ठाणे** के बीच लगभग `34 km` की दूरी तक चली थी।",
            solutionEn = "India's first passenger train ran on 16 April 1853 between **Bombay (Bori Bunder) and Thane** (~34 km) during Lord Dalhousie's tenure.",
            solutionSource = SolutionSource.BOOK,
            difficulty = Difficulty.EXERCISE_EASY,
            questionType = "Indian Railway Static GK",
            examPyqTag = "RRB NTPC CBT-1 2021",
            notePageNumber = 1
        )
    )

    val notePages: List<NotePage> = listOf(
        NotePage(
            chapterId = "ch_percentage",
            pageNumber = 1,
            titleHindi = "प्रतिशतता — मूल्य व खपत नियम (Price & Consumption)",
            questionTypes = listOf("Price-Consumption Rule", "Successive Percentage"),
            formulas = listOf(
                NoteFormula("मूल्य वृद्धि पर खपत में कमी %", "\\text{कमी}\\% = \\frac{R}{100 + R} \\times 100"),
                NoteFormula("क्रमिक प्रतिशत परिवर्तन", "x + y + \\frac{xy}{100}")
            ),
            conceptHindi = "जब कुल खर्च ($\\text{Price} \\times \\text{Consumption}$) स्थिर हो, तो मूल्य और खपत एक-दूसरे के व्युत्क्रमानुपाती होते हैं। महत्वपूर्ण भिन्न याद रखें: $25\\% = \\frac{1}{4}$, $20\\% = \\frac{1}{5}$, $16\\frac{2}{3}\\% = \\frac{1}{6}$।",
            solvedExample = SolvedExample(
                problemHindi = "यदि पेट्रोल का मूल्य 20% बढ़ जाए, तो खपत कितने % कम करें कि खर्च न बढ़े?",
                stepsHindi = "$\\frac{20}{100+20} \\times 100 = \\frac{1}{6} \\times 100 = 16\\frac{2}{3}\\%$",
                answerHindi = "$16\\frac{2}{3}\\%$"
            )
        ),
        NotePage(
            chapterId = "ch_percentage",
            pageNumber = 2,
            titleHindi = "प्रतिशतता — परीक्षा उत्तीर्णांक एवं चुनाव प्रश्न",
            questionTypes = listOf("Pass-Fail Marks", "Election Vote Margin"),
            formulas = listOf(
                NoteFormula("अधिकतम पूर्णांक", "\\text{Max Marks} = \\frac{\\text{अंकों का अंतर}}{\\text{प्रतिशत का अंतर}} \\times 100")
            ),
            conceptHindi = "यदि कोई छात्र \$A$ अंक पाकर \$F$ अंकों से अनुत्तीर्ण हो जाता है, तो उत्तीर्णांक = \$A + F$ होता है। इसे दिए गए उत्तीर्ण प्रतिशत के बराबर रखकर 100% का मान तुरंत निकालें।",
            solvedExample = SolvedExample(
                problemHindi = "एक छात्र को 30% अंक मिले और 15 अंकों से फेल हो गया। उत्तीर्णांक 35% हों तो पूर्णांक क्या हैं?",
                stepsHindi = "$35\\% - 30\\% = 5\\% = 15 \\implies 100\\% = 300$",
                answerHindi = "300 अंक"
            )
        ),
        NotePage(
            chapterId = "ch_profit_loss",
            pageNumber = 1,
            titleHindi = "लाभ और हानि — अनुपात व त्रुटिपूर्ण बाट",
            questionTypes = listOf("Direct Ratio SP", "Dishonest Shopkeeper"),
            formulas = listOf(
                NoteFormula("नया विक्रय मूल्य", "SP_2 = SP_1 \\times \\frac{100 \\pm P_2}{100 \\pm P_1}"),
                NoteFormula("त्रुटिपूर्ण बाट लाभ %", "\\frac{\\text{कम तौल}}{\\text{प्रयुक्त तौल}} \\times 100")
            ),
            conceptHindi = "लाभ या हानि की गणना सदैव **क्रय मूल्य (CP)** पर की जाती है। बेईमान दुकानदार के प्रश्नों में हर (denominator) हमेशा वह भार होता है जो ग्राहक को वास्तव में दिया गया।",
            solvedExample = SolvedExample(
                problemHindi = "1 kg के बदले 900 g तौलने पर लाभ प्रतिशत?",
                stepsHindi = "$\\frac{100}{900} \\times 100 = 11\\frac{1}{9}\\%$",
                answerHindi = "$11\\frac{1}{9}\\%$"
            )
        ),
        NotePage(
            chapterId = "ch_time_work",
            pageNumber = 1,
            titleHindi = "समय और कार्य — LCM कार्यक्षमता एवं MDH नियम",
            questionTypes = listOf("LCM Efficiency Method", "MDH Chain Rule"),
            formulas = listOf(
                NoteFormula("संयुक्त समय", "T = \\frac{\\text{Total Work (LCM)}}{E_A + E_B}"),
                NoteFormula("MDH सूत्र", "\\frac{M_1 D_1 H_1}{W_1} = \\frac{M_2 D_2 H_2}{W_2}")
            ),
            conceptHindi = "किसी भी व्यक्ति के दिनों का लघुत्तम समापवर्त्य (LCM) लेकर उसे कुल कार्य मान लें। इससे भिन्न (fractions) से बचाव होता है और गणना 3 गुना तेज़ हो जाती है।",
            solvedExample = SolvedExample(
                problemHindi = "A 10 दिन व B 15 दिन में काम करे तो दोनों मिलकर कितने दिन में करेंगे?",
                stepsHindi = "LCM(10,15)=30, क्षमता=3+2=5 $\\Rightarrow 30/5 = 6$ दिन।",
                answerHindi = "6 दिन"
            )
        ),
        NotePage(
            chapterId = "ch_si_ci",
            pageNumber = 1,
            titleHindi = "चक्रवृद्धि ब्याज — 2-वर्ष अंतर व गुना नियम",
            questionTypes = listOf("2-Year CI-SI Difference", "CI Exponential Times"),
            formulas = listOf(
                NoteFormula("2 वर्ष CI - SI अंतर", "D = P\\left(\\frac{R}{100}\\right)^2"),
                NoteFormula("3 वर्ष CI - SI अंतर", "D = P\\left(\\frac{R}{100}\\right)^2\\left(3 + \\frac{R}{100}\\right)")
            ),
            conceptHindi = "चक्रवृद्धि ब्याज में निश्चित समय अंतराल में धनराशि समान गुणज में बढ़ती है। यदि \$t$ वर्ष में \$k$ गुनी होती है, तो \$n \\cdot t$ वर्ष में \$k^n$ गुनी हो जाएगी।",
            solvedExample = SolvedExample(
                problemHindi = "₹5000 पर 10% दर से 2 वर्ष का CI-SI अंतर?",
                stepsHindi = "$5000 \\times \\frac{1}{100} = ₹50$",
                answerHindi = "₹50"
            )
        ),
        NotePage(
            chapterId = "ch_di_bar",
            pageNumber = 1,
            titleHindi = "दंड आरेख (Bar Graph DI) — तीव्र गणना तकनीक",
            questionTypes = listOf("Bar Graph Average", "DI Percentage Growth"),
            formulas = listOf(
                NoteFormula("प्रतिशत अधिकता", "\\frac{A - B}{B} \\times 100"),
                NoteFormula("औसत", "\\text{Avg} = \\frac{\\sum x_i}{n}")
            ),
            conceptHindi = "DI के प्रश्नों में पहले अक्ष (Axis) की इकाई (हजार, लाख, सौ) ध्यान से पढ़ें। औसत निकालने के लिए अनुमानित आधार (Assumed Mean) विधि से समय बचाएँ।",
            solvedExample = SolvedExample(
                problemHindi = "40, 55, 60, 75, 70 का औसत?",
                stepsHindi = "कुल योग = 300 $\\Rightarrow 300 / 5 = 60$",
                answerHindi = "60"
            )
        ),
        NotePage(
            chapterId = "ch_coding",
            pageNumber = 1,
            titleHindi = "कोडिंग-डिकोडिंग — EJOTY व विपरीत युग्म",
            questionTypes = listOf("Alphabet Sum Coding", "Multiplication Number Series"),
            formulas = listOf(
                NoteFormula("EJOTY आधार", "E=5,\\; J=10,\\; O=15,\\; T=20,\\; Y=25"),
                NoteFormula("विपरीत अक्षर योग", "\\text{Pos}(X) + \\text{Pos}(Y) = 27")
            ),
            conceptHindi = "वर्णमाला के सीधे व उल्टे मान कंठस्थ करने से कोडिंग के प्रश्न 10 सेकंड के भीतर हल हो जाते हैं। संख्या श्रृंखला में पहले अंतर (Difference) या `×2 ± k` पैटर्न जाँचें।",
            solvedExample = SolvedExample(
                problemHindi = "G का विपरीत अक्षर कौन-सा है?",
                stepsHindi = "\$G = 7 \\Rightarrow 27 - 7 = 20 = T$ (GT Road ट्रिक)",
                answerHindi = "T"
            )
        ),
        NotePage(
            chapterId = "ch_polity",
            pageNumber = 1,
            titleHindi = "भारतीय राजव्यवस्था — मौलिक अधिकार व प्रमुख संशोधन",
            questionTypes = listOf("Fundamental Rights", "Constitutional Amendments"),
            formulas = listOf(
                NoteFormula("भाग 3 (मौलिक अधिकार)", "\\text{अनुच्छेद } 12 \\text{ से } 35 \\text{ (USA से प्रेरित)}"),
                NoteFormula("भाग 4-क (मौलिक कर्तव्य)", "\\text{अनुच्छेद } 51\\text{-क (42वाँ संशोधन, 1976)}")
            ),
            conceptHindi = "अनुच्छेद 32 के अंतर्गत सर्वोच्च न्यायालय 5 प्रकार की रिट जारी करता है: बंदी प्रत्यक्षीकरण, परमादेश, प्रतिषेध, उत्प्रेषण, और अधिकार पृच्छा। 42वें संशोधन को 'मिनी संविधान' कहा जाता है।",
            solvedExample = SolvedExample(
                problemHindi = "संविधान की आत्मा किस अनुच्छेद को कहा जाता है?",
                stepsHindi = "डॉ. बी.आर. आंबेडकर ने अनुच्छेद 32 (संवैधानिक उपचार) को कहा।",
                answerHindi = "अनुच्छेद 32"
            )
        ),
        NotePage(
            chapterId = "ch_science",
            pageNumber = 1,
            titleHindi = "सामान्य विज्ञान — विद्युत नियम व मानव ग्रंथियाँ",
            questionTypes = listOf("Electricity & SI Units", "Human Biology"),
            formulas = listOf(
                NoteFormula("ओम का नियम", "V = I \\cdot R"),
                NoteFormula("विद्युत शक्ति", "P = V \\cdot I = I^2 R = \\frac{V^2}{R}")
            ),
            conceptHindi = "रेलवे (RRB ALP / NTPC) में भौतिकी के मात्रक और मानव शरीर की ग्रंथियों से हर शिफ्ट में 2-3 प्रश्न पूछे जाते हैं। यकृत सबसे बड़ी ग्रंथि व पीयूष ग्रंथि 'मास्टर ग्रंथि' है।",
            solvedExample = SolvedExample(
                problemHindi = "यदि V = 12V और R = 4Ω हो तो धारा I ज्ञात करें?",
                stepsHindi = "\$I = V/R = 12/4 = 3\\text{ A}$",
                answerHindi = "3 एम्पियर"
            )
        )
    )

    val basicTricks: List<BasicTrickItem> = listOf(
        BasicTrickItem(
            id = "trick_mul_50",
            subject = "maths",
            topicId = "mul_50",
            title = "× 50 Superfast Trick (आधा करो, 00 लगाओ)",
            summary = "किसी भी सम संख्या को 50 से गुणा करने के लिए उसका आधा करें और अंत में 00 (× 100) जोड़ दें।",
            formulaLatex = "N \\times 50 = \\frac{N}{2} \\times 100",
            example = "48 × 50 → 48 ÷ 2 = 24 → 2400"
        ),
        BasicTrickItem(
            id = "trick_mul_25",
            subject = "maths",
            topicId = "mul_25",
            title = "× 25 Instant Quarter Trick (÷ 4, फिर 00)",
            summary = "25 को 100/4 लिखें। संख्या को 4 से भाग देकर 100 से गुणा करें।",
            formulaLatex = "N \\times 25 = \\frac{N}{4} \\times 100",
            example = "64 × 25 → 64 ÷ 4 = 16 → 1600"
        ),
        BasicTrickItem(
            id = "trick_mul_11",
            subject = "maths",
            topicId = "mul_11",
            title = "× 11 Two-Digit Split & Sum Trick",
            summary = "दो अंकों की संख्या AB × 11 के लिए दोनों अंकों को किनारे रखें और उनका योग बीच में लिखें (हासिल आगे जोड़ें)।",
            formulaLatex = "(10a + b) \\times 11 = a \\; | \\; (a+b) \\; | \\; b",
            example = "45 × 11 → 4 | (4+5) | 5 = 495"
        ),
        BasicTrickItem(
            id = "trick_sq_5",
            subject = "maths",
            topicId = "sq_5",
            title = "इकाई अंक 5 का वर्ग (Square Ending in 5)",
            summary = "दहाई अंक को उसके अगले अंक से गुणा करें और अंत में 25 लिख दें।",
            formulaLatex = "(10a + 5)^2 = [a(a+1)] \\; | \\; 25",
            example = "75² → 7×8 = 56 → 5625"
        ),
        BasicTrickItem(
            id = "trick_squares",
            subject = "maths",
            topicId = "squares",
            title = "1 से 30 तक वर्ग (Essential Exam Squares)",
            summary = "RRB और SSC में तेज़ गणना के लिए 11²=121 से 30²=900 तक कंठस्थ रखें।",
            formulaLatex = "24^2 = 576,\\; 26^2 = 676,\\; 29^2 = 841",
            example = "27² = 729 • 28² = 784"
        ),
        BasicTrickItem(
            id = "trick_cubes",
            subject = "maths",
            topicId = "cubes",
            title = "1 से 15 तक घन (Essential Cubes)",
            summary = "चक्रवृद्धि ब्याज (3 वर्ष) और संख्या श्रृंखला में 1³ से 15³ सीधे काम आते हैं।",
            formulaLatex = "11^3 = 1331,\\; 12^3 = 1728,\\; 15^3 = 3375",
            example = "9³ = 729 • 13³ = 2197"
        ),
        BasicTrickItem(
            id = "trick_ejoty",
            subject = "reasoning",
            topicId = "alpha_pos",
            title = "EJOTY Anchor Rule (A=1 .. Z=26)",
            summary = "5-5 के अंतराल पर E=5, J=10, O=15, T=20, Y=25 याद रखकर किसी भी अक्षर का क्रमांक 1 सेकंड में निकालें।",
            formulaLatex = "E=5,\\; J=10,\\; O=15,\\; T=20,\\; Y=25",
            example = "M = O - 2 = 13 • W = Y - 2 = 23"
        ),
        BasicTrickItem(
            id = "trick_reverse_pos",
            subject = "reasoning",
            topicId = "reverse_pos",
            title = "Reverse Position Formula (Z=1 .. A=26)",
            summary = "उल्टे क्रम (दाएँ से) स्थान निकालने के लिए सीधे स्थान को 27 में से घटा दें।",
            formulaLatex = "\\text{Reverse Pos} = 27 - \\text{Forward Pos}",
            example = "G (7) → 27 - 7 = 20"
        ),
        BasicTrickItem(
            id = "trick_opposite",
            subject = "reasoning",
            topicId = "opposite_pair",
            title = "Opposite Letter Pairs (27-Sum Mnemonics)",
            summary = "प्रसिद्ध जोड़े: AZ (आज़ाद), BY (बॉय), CX (सिक्स), DW (दूधवाला), EV (इवनिंग), FU (फुल), GT (जीटी रोड), HS (हाई स्कूल), IR (इंडियन रेलवे), JQ (जंगल क्वीन), KP (कानपुर), LO (लव), MN (मैन)।",
            formulaLatex = "A \\leftrightarrow Z,\\; G \\leftrightarrow T,\\; I \\leftrightarrow R,\\; M \\leftrightarrow N",
            example = "I (9) ↔ R (18) क्योंकि 9 + 18 = 27"
        )
    )
}
