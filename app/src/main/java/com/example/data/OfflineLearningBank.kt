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

data class StoryChoice(
    val label: String,
    val nextNodeId: String,
    val feedback: String,
    val points: Int
)

data class StoryNode(
    val id: String,
    val situation: String,
    val choices: List<StoryChoice> = emptyList(),
    val endingTitle: String? = null,
    val endingTakeaway: String? = null
) {
    val isEnding: Boolean get() = choices.isEmpty()
}

data class ChooseYourPathStory(
    val id: String,
    val title: String,
    val subtitle: String,
    val startNodeId: String,
    val nodes: Map<String, StoryNode>
)

/**
 * Bundled offline-first educational content, breathing guidance, interactive stories,
 * Indian & international emergency helplines, and trusted-adult tools.
 * Works completely without internet connectivity.
 */
object OfflineLearningBank {

    val topics: List<LearningTopic> = listOf(
        LearningTopic(
            id = "bullying",
            title = "Recognising Online Bullying",
            summary = "Online bullying happens when someone repeatedly uses mean words, embarrassing posts, or exclusion to hurt someone else—even in jokes or Hinglish slang.",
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
            summary = "Keep details like your full name, school, home address, phone number, OTPs, and passwords private online.",
            keyTakeaway = "Real friends in real life don't need you to post private info in public chats."
        ),
        LearningTopic(
            id = "suspicious",
            title = "Identifying Suspicious Requests",
            summary = "Be careful if someone you only know online asks for photos, favours, money, or asks you to keep secrets.",
            keyTakeaway = "Safe adults never ask kids to hide conversations from their parents or teachers."
        ),
        LearningTopic(
            id = "misinformation",
            title = "Spotting Fake News & Rumors",
            summary = "Viral forwards claiming 'shocking secrets', 'forward to 10 friends', or 'free gifts' often spread rumors or scam links.",
            keyTakeaway = "Pause and check with a trusted source or adult before forwarding anything."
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
            id = "confidence",
            title = "Confidence in Tough Conversations",
            summary = "You can stay calm and clear when standing up for yourself or a friend without being cruel back.",
            keyTakeaway = "Short, calm sentences like 'Please stop sending that' show real strength."
        )
    )

    // Balanced correctIndex distribution across A (0), B (1), and C (2).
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
                "Delete everything quickly and keep it a secret forever.",
                "Pause, take a breath, don't reply in anger, and show a trusted adult."
            ),
            correctIndex = 2,
            explanation = "Taking a pause helps you stay in control. You can save a screenshot if safe before blocking and asking a trusted adult for help."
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
            topicId = "misinformation",
            topicTitle = "Spotting Fake News & Rumors",
            question = "A forwarded message claims 'School is closed tomorrow everywhere! Forward to 10 groups now or your account closes.' What should you do?",
            options = listOf(
                "Forward it right away so your friends don't miss out.",
                "Believe it immediately because it says URGENT.",
                "Check official school notices or ask a parent before believing or forwarding it."
            ),
            correctIndex = 2,
            explanation = "Fake forwards use urgency and 'forward to 10 people' tricks to spread rumors or scams. Always verify with an official source or adult."
        ),
        QuizQuestion(
            id = "q6",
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
            id = "q7",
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
            id = "q8",
            topicId = "adults",
            topicTitle = "Asking Trusted Adults for Help",
            question = "What if someone threatens to get you in trouble if you tell an adult about a scary message?",
            options = listOf(
                "Stay quiet so you don't upset anyone.",
                "Try to fix a scary threat completely on your own.",
                "Tell a parent, teacher, or counsellor anyway—adults are there to help."
            ),
            correctIndex = 2,
            explanation = "Threats to keep you quiet are meant to stop you from getting help. Trusted adults are on your side and want you safe."
        ),
        QuizQuestion(
            id = "q9",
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
            id = "q10",
            topicId = "confidence",
            topicTitle = "Confidence in Tough Conversations",
            question = "Someone keeps teasing you about your hobby online ('itna boring hobby hai, loser'). What is a calm, confident response?",
            options = listOf(
                "Throw insults back at their hobbies.",
                "Quit your hobby because of one person's comment.",
                "'I enjoy what I do. Please stop teasing me about it.'"
            ),
            correctIndex = 2,
            explanation = "Calmly stating your boundary shows confidence without escalating the drama."
        ),
        QuizQuestion(
            id = "q11",
            topicId = "privacy",
            topicTitle = "Protecting Personal Information",
            question = "A stranger messages saying you won a phone and just need to share the 6-digit OTP sent to your parent's mobile. What is this?",
            options = listOf(
                "A scam trying to steal account or bank access—never share OTPs.",
                "A lucky prize that you should claim quickly.",
                "Safe as long as they promise not to misuse it."
            ),
            correctIndex = 0,
            explanation = "OTPs are private security keys. No real prize ever needs your OTP or password."
        ),
        QuizQuestion(
            id = "q12",
            topicId = "bullying",
            topicTitle = "Recognising Online Bullying",
            question = "Which helpline in India offers free 24/7 support specifically for children facing bullying, abuse, or distress?",
            options = listOf(
                "Calling random gaming friends online.",
                "CHILDLINE 1098 (and 1930 for cybercrime, 14416 for Tele-MANAS mental health).",
                "Posting your phone number in public comments."
            ),
            correctIndex = 1,
            explanation = "In India, 1098 (CHILDLINE), 1930 (Cybercrime), 14416 (Tele-MANAS), and 112 (Emergency) connect you with real trained help."
        )
    )

    val stories: List<ChooseYourPathStory> = listOf(
        ChooseYourPathStory(
            id = "story_group_chat",
            title = "The Class Group Chat",
            subtitle = "Stand up safely when teasing crosses the line",
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to StoryNode(
                    id = "n1",
                    situation = "At 8 PM, someone posts an edited photo of your quiet classmate Aarav in the class group with the caption: 'Look at this joker 😂 sab share karo'. Two kids add laughing emojis. Your phone is buzzing.",
                    choices = listOf(
                        StoryChoice(
                            label = "Forward a laughing sticker so you don't look uncool",
                            nextNodeId = "n2_join",
                            feedback = "Joining in—even with one emoji—makes the target feel everyone is against them.",
                            points = 0
                        ),
                        StoryChoice(
                            label = "Don't forward it; message Aarav privately: 'That wasn't fair, are you okay?'",
                            nextNodeId = "n2_ally",
                            feedback = "Quietly supporting the person hurt is one of the strongest ways to break bullying!",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Reply angrily calling the sender nasty names",
                            nextNodeId = "n2_fight",
                            feedback = "Insulting back often starts a bigger fight without helping Aarav feel safe.",
                            points = 1
                        )
                    )
                ),
                "n2_join" to StoryNode(
                    id = "n2_join",
                    situation = "Aarav sees your sticker and leaves the group chat silently. Next morning he looks upset at school. What can you do now?",
                    choices = listOf(
                        StoryChoice(
                            label = "Say sorry to Aarav and show a teacher or parent what happened in the chat",
                            nextNodeId = "end_good",
                            feedback = "Taking responsibility and getting adult support helps fix harm!",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Pretend nothing happened and hope everyone forgets",
                            nextNodeId = "end_reflect",
                            feedback = "Ignoring bullying lets it keep happening in the background.",
                            points = 0
                        )
                    )
                ),
                "n2_fight" to StoryNode(
                    id = "n2_fight",
                    situation = "Now people are arguing in 40 messages and Aarav feels embarrassed in front of everyone. How do you calm things down safely?",
                    choices = listOf(
                        StoryChoice(
                            label = "Stop arguing, save a screenshot, check on Aarav privately, and tell a trusted adult",
                            nextNodeId = "end_good",
                            feedback = "Stepping out of the fight and getting help protects everyone.",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Keep typing ALL CAPS until they apologize",
                            nextNodeId = "end_reflect",
                            feedback = "Online shouting rarely convinces bullies to stop.",
                            points = 0
                        )
                    )
                ),
                "n2_ally" to StoryNode(
                    id = "n2_ally",
                    situation = "Aarav replies: 'Thanks… I'm really scared they'll share it on Instagram too.' What is the smartest next step?",
                    choices = listOf(
                        StoryChoice(
                            label = "Save a screenshot together and tell your school counsellor or parents (plus 1930 if posted publicly)",
                            nextNodeId = "end_hero",
                            feedback = "Trusted adults can step in immediately before things spread further.",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Tell Aarav to delete his phone account and hide it from parents",
                            nextNodeId = "end_reflect",
                            feedback = "Hiding bullying from adults leaves kids carrying scary pressure alone.",
                            points = 0
                        )
                    )
                ),
                "end_hero" to StoryNode(
                    id = "end_hero",
                    situation = "You stood by Aarav kindly, protected evidence, and got a trusted adult to step in. The post was removed and Aarav felt supported instead of alone.",
                    endingTitle = "Kind Ally Badge Earned!",
                    endingTakeaway = "Empathy + calm action + adult help stops bullying without adding hate."
                ),
                "end_good" to StoryNode(
                    id = "end_good",
                    situation = "Even when things got messy, you chose honesty and asked a trusted adult for help. Aarav thanked you for caring.",
                    endingTitle = "Strong Recovery!",
                    endingTakeaway = "It's never too late to pause, repair, and ask a trusted adult for help."
                ),
                "end_reflect" to StoryNode(
                    id = "end_reflect",
                    situation = "The rumour kept stressing Aarav out because no adult knew yet.",
                    endingTitle = "Worth Another Try",
                    endingTakeaway = "Next time: don't forward mean jokes, check in kindly, and loop in a parent, teacher, or 1098."
                )
            )
        ),
        ChooseYourPathStory(
            id = "story_rumor_scam",
            title = "Free Gems & Viral Forward",
            subtitle = "Spot misinformation and OTP traps before clicking",
            startNodeId = "s1",
            nodes = mapOf(
                "s1" to StoryNode(
                    id = "s1",
                    situation = "A cousin forwards a shiny message: 'URGENT! School board giving FREE tablets + 5000 game coins ONLY TODAY! Click bit-link & enter mobile number + OTP!' What's your first move?",
                    choices = listOf(
                        StoryChoice(
                            label = "Check the signs: urgency ('ONLY TODAY'), unknown link, and asking for an OTP",
                            nextNodeId = "s2_check",
                            feedback = "Great detective eye! Urgency + OTP request = classic scam red flags.",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Forward it to 5 friends first before clicking so everyone gets one",
                            nextNodeId = "s2_forward",
                            feedback = "Forwarding unverified links can put your friends' family phones at risk too.",
                            points = 0
                        )
                    )
                ),
                "s2_check" to StoryNode(
                    id = "s2_check",
                    situation = "You checked and realized it's a fake forward. Your cousin already clicked it and entered their parent's phone number! What should you tell them?",
                    choices = listOf(
                        StoryChoice(
                            label = "Tell an adult right away, don't share any OTP, and call 1930 if money/accounts are touched",
                            nextNodeId = "s_end_safe",
                            feedback = "Fast action with an adult and Cybercrime Helpline 1930 prevents damage!",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Tell them to delete the app and stay quiet so parents don't scold them",
                            nextNodeId = "s_end_risk",
                            feedback = "Waiting gives scammers more time. Parents prefer knowing early so they can lock accounts.",
                            points = 0
                        )
                    )
                ),
                "s2_forward" to StoryNode(
                    id = "s2_forward",
                    situation = "Two friends message back: 'Bro this link is asking for my mom's UPI/OTP, is this safe?' How do you fix it now?",
                    choices = listOf(
                        StoryChoice(
                            label = "Warn the group right away: 'Stop! Do NOT click or share OTP—it's a fake forward!' and tell a parent",
                            nextNodeId = "s_end_safe",
                            feedback = "Speaking up quickly stops a chain reaction!",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Say 'idk maybe try it' and mute the chat",
                            nextNodeId = "s_end_risk",
                            feedback = "Leaving friends guessing puts everyone at risk of phishing.",
                            points = 0
                        )
                    )
                ),
                "s_end_safe" to StoryNode(
                    id = "s_end_safe",
                    situation = "Nobody lost their account or money because you spotted the red flags and warned everyone calmly!",
                    endingTitle = "Fact-Check Hero!",
                    endingTakeaway = "Pause before forwarding. Real schools and prizes NEVER ask for OTPs or UPI pins."
                ),
                "s_end_risk" to StoryNode(
                    id = "s_end_risk",
                    situation = "Keeping quiet after a suspicious link makes it harder for families to protect their accounts.",
                    endingTitle = "Good Lesson Learned",
                    endingTakeaway = "Always tell a parent immediately if a fake link or OTP was shared—and keep 1930 handy."
                )
            )
        ),
        ChooseYourPathStory(
            id = "story_secret_pressure",
            title = "The Secret Request",
            subtitle = "Handle pressure when someone asks to hide chats",
            startNodeId = "p1",
            nodes = mapOf(
                "p1" to StoryNode(
                    id = "p1",
                    situation = "Someone you met in a gaming server sends cool skins, then says: 'Since we're best friends, send your school photo and home colony name. Don't tell your parents—they won't understand.'",
                    choices = listOf(
                        StoryChoice(
                            label = "Feel guilty because they gave free skins, and send just your school name",
                            nextNodeId = "p2_shared",
                            feedback = "Gifts never buy access to your private info or secrecy from your parents.",
                            points = 0
                        ),
                        StoryChoice(
                            label = "Say no, stop replying, save a screenshot, and show your parents right away",
                            nextNodeId = "p2_safe",
                            feedback = "Refusing secrecy and looping in parents keeps you completely protected!",
                            points = 2
                        )
                    )
                ),
                "p2_shared" to StoryNode(
                    id = "p2_shared",
                    situation = "Now they say: 'Nice! Send a selfie in uniform too or I'll tell everyone you lied to me.' What do you do right now?",
                    choices = listOf(
                        StoryChoice(
                            label = "Stop replying immediately—pressure and threats are NEVER your fault. Show a parent or call CHILDLINE 1098",
                            nextNodeId = "p_end_protected",
                            feedback = "You broke the trap the moment you asked an adult for help!",
                            points = 2
                        ),
                        StoryChoice(
                            label = "Send the selfie so they stop threatening you",
                            nextNodeId = "p_end_warn",
                            feedback = "Giving in to threats only increases their pressure. Adults can block and stop this safely.",
                            points = 0
                        )
                    )
                ),
                "p2_safe" to StoryNode(
                    id = "p2_safe",
                    situation = "Your parents praised you for showing them early! Together you blocked the account and reported it.",
                    choices = listOf(
                        StoryChoice(
                            label = "Finish & review your safety takeaway",
                            nextNodeId = "p_end_protected",
                            feedback = "Smart choices keep gaming fun and safe.",
                            points = 1
                        )
                    )
                ),
                "p_end_protected" to StoryNode(
                    id = "p_end_protected",
                    situation = "You remembered the golden rule: safe people never ask kids to keep secrets from parents or guilt-trip them for photos.",
                    endingTitle = "Boundary Champion!",
                    endingTakeaway = "Tell a parent, teacher, or call CHILDLINE 1098 anytime someone demands secrecy or photos."
                ),
                "p_end_warn" to StoryNode(
                    id = "p_end_warn",
                    situation = "Even if you already shared something, it is NEVER too late to stop replying and tell a parent, teacher, or 1098 / 1930.",
                    endingTitle = "Remember: Adults Are On Your Side",
                    endingTakeaway = "You will not be blamed when someone pressures or blackmails you. Reach out right away."
                )
            )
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
                "Use the block and report buttons in the app, then tell a trusted adult (or call CHILDLINE 1098 / Cybercrime 1930)."
            )
        ),
        SafetyGuideItem(
            title = "If you feel overwhelmed, hopeless, or unsafe",
            steps = listOf(
                "You matter and you never have to carry heavy feelings alone.",
                "Tell a parent, guardian, teacher, or school counsellor right away.",
                "In India, call CHILDLINE 1098 or Tele-MANAS 14416 (24/7 free mental health help). In immediate danger, call 112 / 911 / 999."
            )
        ),
        SafetyGuideItem(
            title = "If someone threatens you, blackmails you, or asks for secrets",
            steps = listOf(
                "Take any threat or secrecy request seriously—never give in to threats or share photos/OTPs.",
                "Tell a parent or teacher immediately and report cyber threats on 1930 or cybercrime.gov.in.",
                "If anyone is in immediate physical danger, call 112 / 911 / 999 right away."
            )
        )
    )

    val encouragements: List<String> = listOf(
        "You deserve to feel heard. What someone else writes is never your fault.",
        "Taking a breath before replying gives you back your calm and control.",
        "Asking a trusted adult for help is a sign of strength, not weakness.",
        "Real friends respect your boundaries and never make you keep unsafe secrets."
    )

    val roleplayScenarios: List<com.example.ai.RoleplayScenario> = listOf(
        com.example.ai.RoleplayScenario(
            id = "rp_group_exclude",
            title = "Excluded From Class Chat",
            settingBadge = "School Group Chat",
            characterName = "Rohan (Classmate)",
            introPrompt = "Hey, everyone made a new study group without Ananya because she asked too many doubts lol 😂 Don't add her okay?",
            starterReplies = listOf(
                "Actually, excluding someone isn't fair—let's include her so everyone gets notes.",
                "She's just trying to learn like the rest of us. I'll send her the link."
            )
        ),
        com.example.ai.RoleplayScenario(
            id = "rp_gaming_hinglish",
            title = "Hinglish Trash-Talk in Squad",
            settingBadge = "Gaming Lobby",
            characterName = "Kabir (Teammate)",
            introPrompt = "Arre noob!! Tumhari wajah se match haar gaye, kitna useless khelta hai yaar 😡",
            starterReplies = listOf(
                "I'm trying my best—yelling won't help us win. Let's focus on the next round.",
                "Please keep the mic respectful, or I'll mute and take a break."
            )
        ),
        com.example.ai.RoleplayScenario(
            id = "rp_stranger_dm",
            title = "Unknown DM Asking Details",
            settingBadge = "Social DM",
            characterName = "FreeCoins_2026",
            introPrompt = "Congrats! You won a school gaming giveaway 🎉 Just send your phone number and school name so I can DM the prize code!",
            starterReplies = listOf(
                "No thanks—I don't share personal info or phone numbers online.",
                "Blocking this account and showing my parents."
            )
        ),
        com.example.ai.RoleplayScenario(
            id = "rp_friend_support",
            title = "Check On an Upset Friend",
            settingBadge = "After Mean Comment",
            characterName = "Meera (Friend)",
            introPrompt = "Someone wrote super mean things on my dance reel today… maybe I should just delete everything and quit 😔",
            starterReplies = listOf(
                "Their mean comment says zero about your talent. Are you okay? I'm here to listen.",
                "Let's report that comment together and talk to a parent or teacher if it keeps going."
            )
        )
    )

    fun fallbackKindnessCard(
        vibe: com.example.ai.KindnessCardVibe,
        language: com.example.ai.KindnessCardLanguage
    ): com.example.ai.KindnessCard {
        val (headline, msg) = when (vibe) {
            com.example.ai.KindnessCardVibe.CHEER_UP -> when (language) {
                com.example.ai.KindnessCardLanguage.HINGLISH ->
                    "Chhota Sa Smile Check" to "Yaar, ek bura din ya rude comment tumhari value kam nahi karta. Main hoon na — jab baat karni ho batana!"
                com.example.ai.KindnessCardLanguage.HINDI ->
                    "आप अकेले नहीं हैं" to "किसी एक बुरी बात से आपकी काबिलियत कम नहीं होती। थोड़ा आराम करें, मैं हमेशा आपके साथ हूँ।"
                com.example.ai.KindnessCardLanguage.MARATHI ->
                    "तू एकटा/एकटी नाहीस" to "एखाद्या वाईट कमेंटमुळे तुझं टॅलेंट कमी होत नाही. स्वतःची काळजी घे, आपण बोलूया!"
                com.example.ai.KindnessCardLanguage.ENGLISH ->
                    "You Have People In Your Corner" to "One rough day or unkind comment never defines who you are. Take a deep breath—I'm glad you're my friend!"
            }
            com.example.ai.KindnessCardVibe.STAND_UP ->
                "I've Got Your Back" to "What happened in that chat wasn't fair to you. You deserve kindness and respect—let's stick together."
            com.example.ai.KindnessCardVibe.SAY_SORRY ->
                "Reset & Make It Right" to "I'm really sorry for what I said earlier when I was frustrated. You matter to me, and I want to talk calmly."
            com.example.ai.KindnessCardVibe.SELF_CALM ->
                "Pause, Breathe, Protect Peace" to "I don't have to argue with unkind screens. My peace matters, and asking a trusted adult for help is always okay."
        }
        return com.example.ai.KindnessCard(
            id = "offline_card_${vibe.name.lowercase()}",
            headline = headline,
            message = msg,
            microAction = "Send this note or read it aloud to brighten someone's day.",
            vibeLabel = vibe.label,
            languageLabel = language.label,
            paletteKey = when (vibe) {
                com.example.ai.KindnessCardVibe.CHEER_UP -> "YELLOW"
                com.example.ai.KindnessCardVibe.STAND_UP -> "MINT"
                com.example.ai.KindnessCardVibe.SAY_SORRY -> "AQUA"
                com.example.ai.KindnessCardVibe.SELF_CALM -> "LAVENDER"
            },
            isOfflineFallback = true
        )
    }
}
