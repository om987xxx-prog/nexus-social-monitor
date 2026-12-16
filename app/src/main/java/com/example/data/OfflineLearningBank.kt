package com.example.data

import com.example.ai.QuizQuestion

data class LearningTopic(
    val id: String,
    val title: String,
    val summary: String,
    val keyTakeaway: String
)

data class TrustedAdultRole(
    val title: String,
    val description: String,
    val starterLine: String
)

data class SafetyGuideItem(
    val title: String,
    val steps: List<String>
)

/**
 * Bundled offline-first educational content, breathing guidance, and trusted-adult tools.
 * Works completely without internet connectivity.
 */
object OfflineLearningBank {

    val topics: List<LearningTopic> = listOf(
        LearningTopic(
            id = "bullying",
            title = "Recognising Online Bullying",
            summary = "Online bullying happens when someone repeatedly uses mean words, embarrassing posts, or exclusion to hurt someone else.",
            keyTakeaway = "If someone's words make you feel small or unsafe, it is never your fault."
        ),
        LearningTopic(
            id = "hurtful",
            title = "Responding to Hurtful Messages",
            summary = "You do not have to reply right away when someone sends something unkind. Pausing protects your peace.",
            keyTakeaway = "Pause, save a screenshot if needed, block or mute, and tell an adult you trust."
        ),
        LearningTopic(
            id = "privacy",
            title = "Protecting Personal Information",
            summary = "Keep details like your full name, school, home address, phone number, and passwords private online.",
            keyTakeaway = "Real friends in real life don't need you to post private info in public chats."
        ),
        LearningTopic(
            id = "suspicious",
            title = "Identifying Suspicious Requests",
            summary = "Be careful if someone you only know online asks for photos, favours, money, or asks you to keep secrets.",
            keyTakeaway = "Safe adults never ask kids to hide conversations from their parents or teachers."
        ),
        LearningTopic(
            id = "healthy",
            title = "Healthy Communication",
            summary = "Healthy chats feel respectful on both sides. Friends can disagree without name-calling or threats.",
            keyTakeaway = "Use 'I feel' statements instead of insults when solving a disagreement."
        ),
        LearningTopic(
            id = "pressure",
            title = "Recognising Pressure & Manipulation",
            summary = "Manipulation sounds like 'If you were really my friend, you would do this' or making you feel guilty for saying no.",
            keyTakeaway = "Real friends respect your 'no' the very first time."
        ),
        LearningTopic(
            id = "adults",
            title = "Asking Trusted Adults for Help",
            summary = "Parents, teachers, and school counsellors want to support you — even if you feel worried you might get in trouble.",
            keyTakeaway = "You deserve support. Sharing early makes big problems much smaller."
        ),
        LearningTopic(
            id = "boundaries",
            title = "Understanding Digital Boundaries",
            summary = "You are allowed to log off, mute noisy group chats, and choose who can message or follow you.",
            keyTakeaway = "Setting boundaries is healthy and kind to yourself."
        ),
        LearningTopic(
            id = "respect",
            title = "Respectful Online Behaviour",
            summary = "Remember there is a real person with real feelings behind every screen name.",
            keyTakeaway = "Before sending, ask: 'Would I feel okay if someone said this to me?'"
        ),
        LearningTopic(
            id = "confidence",
            title = "Confidence in Tough Conversations",
            summary = "You can stay calm and clear when standing up for yourself or a friend without being cruel back.",
            keyTakeaway = "Short, calm sentences like 'Please stop sending that' show real strength."
        )
    )

    val offlineQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q1",
            topicId = "bullying",
            topicTitle = "Recognising Online Bullying",
            question = "Someone in your class group chat keeps posting embarrassing edits of a classmate and telling everyone to laugh. What is happening?",
            options = listOf(
                "It's harmless fun because it's in a group chat.",
                "It is online bullying, because it humiliates someone repeatedly.",
                "The classmate should just laugh along so it stops."
            ),
            correctIndex = 1,
            explanation = "Posting mean edits to embarrass someone is online bullying. Stepping back, not sharing it, and telling a trusted adult helps protect everyone."
        ),
        QuizQuestion(
            id = "q2",
            topicId = "hurtful",
            topicTitle = "Responding to Hurtful Messages",
            question = "You receive a very mean message that makes your heart race. What is the best first step?",
            options = listOf(
                "Send an even meaner message back right away.",
                "Pause, take a breath, don't reply in anger, and show a trusted adult.",
                "Delete everything quickly and keep it a secret forever."
            ),
            correctIndex = 1,
            explanation = "Taking a pause helps you stay in control. You can also save evidence (like a screenshot) before blocking and asking a trusted adult for help."
        ),
        QuizQuestion(
            id = "q3",
            topicId = "privacy",
            topicTitle = "Protecting Personal Information",
            question = "A friendly player in an online game asks which school you go to and your street name so you can 'hang out'. What should you do?",
            options = listOf(
                "Tell them your school name since they seem nice.",
                "Say no, keep your personal info private, and tell a parent or guardian.",
                "Give them your phone number instead."
            ),
            correctIndex = 1,
            explanation = "Never share your school, address, or phone number with online strangers. Keeping personal details private keeps you safe."
        ),
        QuizQuestion(
            id = "q4",
            topicId = "suspicious",
            topicTitle = "Identifying Suspicious Requests",
            question = "Someone online sends you a gift code and says, 'Don't tell your parents we talk—it's our secret.' What should you notice?",
            options = listOf(
                "That asking for secrecy from parents is a big warning sign.",
                "That gifts mean they must be a completely safe friend.",
                "That you owe them a photo or favour back."
            ),
            correctIndex = 0,
            explanation = "Safe people never ask kids to hide friendships or messages from parents or guardians. Always tell a trusted adult if someone asks for secrecy."
        ),
        QuizQuestion(
            id = "q5",
            topicId = "healthy",
            topicTitle = "Healthy Communication",
            question = "You feel left out when your friends make plans in chat. Which message expresses your feelings best?",
            options = listOf(
                "'You guys are the worst friends ever!'",
                "'Hey, I felt a bit left out earlier—can I join next time?'",
                "'Fine, I'm never talking to any of you again.'"
            ),
            correctIndex = 1,
            explanation = "Sharing how you feel calmly helps real friends understand you without starting a bigger fight."
        ),
        QuizQuestion(
            id = "q6",
            topicId = "pressure",
            topicTitle = "Recognising Pressure & Manipulation",
            question = "A friend messages: 'If you really cared about me, you'd share your password.' What is true here?",
            options = listOf(
                "Real friends don't guilt-trip you into unsafe choices.",
                "Good friends always share passwords.",
                "You should share it once just to prove you care."
            ),
            correctIndex = 0,
            explanation = "Using guilt to push you past your comfort zone is pressure, not friendship. Keep your passwords private."
        ),
        QuizQuestion(
            id = "q7",
            topicId = "adults",
            topicTitle = "Asking Trusted Adults for Help",
            question = "What if someone threatens to get you in trouble if you tell an adult about a scary message?",
            options = listOf(
                "Stay quiet so you don't upset anyone.",
                "Tell a parent, teacher, or counsellor anyway—adults are there to help.",
                "Try to fix a scary threat completely on your own."
            ),
            correctIndex = 1,
            explanation = "Threats to keep you quiet are meant to stop you from getting help. Trusted adults are on your side and want you safe."
        ),
        QuizQuestion(
            id = "q8",
            topicId = "boundaries",
            topicTitle = "Understanding Digital Boundaries",
            question = "A group chat keeps buzzing late at night and stressing you out. What is a healthy boundary?",
            options = listOf(
                "Stay awake all night so nobody gets mad.",
                "Mute the chat or turn off notifications and rest.",
                "Yell at everyone in the chat to shut up."
            ),
            correctIndex = 1,
            explanation = "You are allowed to mute chats and take breaks whenever you need rest or calm time."
        ),
        QuizQuestion(
            id = "q9",
            topicId = "respect",
            topicTitle = "Respectful Online Behaviour",
            question = "Before sending an angry reply in a game or chat, what is a smart habit?",
            options = listOf(
                "Read it once and ask if it is fair, safe, and respectful.",
                "Type in ALL CAPS so they listen.",
                "Send it fast before thinking."
            ),
            correctIndex = 0,
            explanation = "Pausing for five seconds before sending prevents arguments you might regret later."
        ),
        QuizQuestion(
            id = "q10",
            topicId = "confidence",
            topicTitle = "Confidence in Tough Conversations",
            question = "Someone keeps teasing you about your hobby online. What is a calm, confident response?",
            options = listOf(
                "'I enjoy what I do. Please stop teasing me about it.'",
                "Throw insults back at their hobbies.",
                "Quit your hobby because of one person's comment."
            ),
            correctIndex = 0,
            explanation = "Calmly stating your boundary shows confidence without escalating the drama."
        )
    )

    val trustedAdults: List<TrustedAdultRole> = listOf(
        TrustedAdultRole(
            title = "Parent or Guardian",
            description = "Someone at home who cares about your safety and well-being.",
            starterLine = "I need to talk to you about something that happened online. Can you listen to me without interrupting first?"
        ),
        TrustedAdultRole(
            title = "Teacher",
            description = "A teacher you feel comfortable with at school.",
            starterLine = "Could I talk to you privately after class? Someone sent a message that made me uncomfortable."
        ),
        TrustedAdultRole(
            title = "School Counsellor",
            description = "Trained to listen calmly and help students work through tough situations.",
            starterLine = "I'm dealing with a tricky online situation and I'm not sure what to do next. Can we talk?"
        ),
        TrustedAdultRole(
            title = "Trusted Relative or Coach",
            description = "Another responsible adult you trust (aunt, uncle, grandparent, or club coach).",
            starterLine = "Can I ask your advice about something someone said to me online? I feel a bit stressed about it."
        )
    )

    val safetyGuides: List<SafetyGuideItem> = listOf(
        SafetyGuideItem(
            title = "If someone is bullying or harassing you",
            steps = listOf(
                "Remember: hurtful behaviour is never your fault.",
                "Don't reply with insults—take screenshots if it's safe to save proof.",
                "Use the block and report buttons in the app, then tell a trusted adult."
            )
        ),
        SafetyGuideItem(
            title = "If someone threatens you or asks for secrets",
            steps = listOf(
                "Take any threat or secrecy request seriously—you do not have to handle it alone.",
                "Tell a parent, guardian, teacher, or counsellor right away.",
                "If you are in immediate physical danger, ask an adult to call emergency services (e.g. 911 / 999 / 112)."
            )
        ),
        SafetyGuideItem(
            title = "If someone pressures you for personal info or photos",
            steps = listOf(
                "Say no or stop replying—you never owe anyone your photos, address, or passwords.",
                "Block the account and show the chat to a trusted adult right away."
            )
        )
    )

    val encouragements: List<String> = listOf(
        "You deserve to feel heard. What someone else writes is never your fault.",
        "Taking a breath before replying gives you back your calm and control.",
        "Asking a trusted adult for help is a sign of strength, not weakness.",
        "Real friends respect your boundaries and never make you keep unsafe secrets."
    )
}
