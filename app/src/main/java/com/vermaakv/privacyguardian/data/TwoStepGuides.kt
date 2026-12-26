package com.vermaakv.privacyguardian.data

/** Social media accounts, or payment and bank apps. */
enum class GuideKind(val title: Tx) {
    SOCIAL(Tx("Social media and email", "सोशल मीडिया और ईमेल")),
    PAYMENT(Tx("Payment and bank apps", "पेमेंट और बैंक ऐप")),
}

/**
 * How to switch on 2-step verification (or the app lock, for payment apps) in one app.
 * [packages] are the app's Android names, used to show only apps on this phone and to open them.
 * [hasTwoStep] is false where the app has no separate 2-step switch; the guide then says so.
 */
data class TwoStepGuide(
    val id: String,
    val name: String,
    val kind: GuideKind,
    val packages: List<String>,
    val hasTwoStep: Boolean,
    val steps: List<Tx>,
    val note: Tx,
)

/**
 * Written from each app's own help pages and checked in Dec 2026. Apps rename menus in updates,
 * so every guide also says what to look for when a name differs.
 */
object TwoStepGuides {
    val all: List<TwoStepGuide> = listOf(
        TwoStepGuide(
            "whatsapp", "WhatsApp", GuideKind.SOCIAL, listOf("com.whatsapp", "com.whatsapp.w4b"), true,
            listOf(
                Tx("Open WhatsApp and tap ⋮ (top right), then Settings.", "WhatsApp खोलें, ⋮ (ऊपर दाएँ) दबाएँ, फिर Settings।"),
                Tx("Tap Account, then Two-step verification.", "Account, फिर Two-step verification दबाएँ।"),
                Tx("Tap Turn on (or Enable).", "Turn on (या Enable) दबाएँ।"),
                Tx("Type a 6-digit PIN you will remember, and type it again.", "याद रहने वाला 6 अंकों का PIN डालें, फिर दोबारा डालें।"),
                Tx("Add your email address so you can reset the PIN if you forget it.", "ईमेल पता जोड़ें, ताकि PIN भूलने पर बदल सकें।"),
                Tx("Tap Save or Done.", "Save या Done दबाएँ।"),
            ),
            Tx("Nobody from WhatsApp will ever ask for this PIN or your 6-digit code. Anyone asking is a fraud.",
                "WhatsApp की ओर से कोई भी यह PIN या 6 अंकों का कोड कभी नहीं माँगेगा। माँगने वाला धोखेबाज़ है।"),
        ),
        TwoStepGuide(
            "instagram", "Instagram", GuideKind.SOCIAL, listOf("com.instagram.android"), true,
            listOf(
                Tx("Open Instagram and tap your profile picture (bottom right).", "Instagram खोलें, अपनी प्रोफ़ाइल फ़ोटो (नीचे दाएँ) दबाएँ।"),
                Tx("Tap ☰ (top right), then Accounts Center.", "☰ (ऊपर दाएँ), फिर Accounts Center दबाएँ।"),
                Tx("Tap Password and security, then Two-factor authentication.", "Password and security, फिर Two-factor authentication दबाएँ।"),
                Tx("Choose your Instagram account.", "अपना Instagram अकाउंट चुनें।"),
                Tx("Pick Authentication app (safest), WhatsApp or Text message (SMS).", "Authentication app (सबसे सुरक्षित), WhatsApp या Text message (SMS) चुनें।"),
                Tx("Follow the steps on screen and save the backup codes somewhere safe.", "स्क्रीन के कदम पूरे करें और बैकअप कोड सुरक्षित जगह रखें।"),
            ),
            Tx("Facebook and Instagram share Accounts Center, so you can protect both from the same page.",
                "Facebook और Instagram का Accounts Center एक ही है, इसलिए दोनों को एक ही पेज से सुरक्षित कर सकते हैं।"),
        ),
        TwoStepGuide(
            "facebook", "Facebook", GuideKind.SOCIAL, listOf("com.facebook.katana", "com.facebook.lite"), true,
            listOf(
                Tx("Open Facebook and tap ☰ (menu).", "Facebook खोलें और ☰ (मेन्यू) दबाएँ।"),
                Tx("Tap ⚙ Settings & privacy, then Settings.", "⚙ Settings & privacy, फिर Settings दबाएँ।"),
                Tx("Tap Accounts Center, then Password and security.", "Accounts Center, फिर Password and security दबाएँ।"),
                Tx("Tap Two-factor authentication and choose your account.", "Two-factor authentication दबाएँ और अपना अकाउंट चुनें।"),
                Tx("Pick Authentication app, WhatsApp or Text message, and finish the steps.", "Authentication app, WhatsApp या Text message चुनें और कदम पूरे करें।"),
                Tx("Save the backup codes somewhere safe.", "बैकअप कोड सुरक्षित जगह रखें।"),
            ),
            Tx("Turn on login alerts on the same page, so you hear about any new login at once.",
                "उसी पेज पर login alerts चालू करें, ताकि किसी नए लॉगिन की ख़बर तुरंत मिले।"),
        ),
        TwoStepGuide(
            "google", "Google (Gmail, YouTube)", GuideKind.SOCIAL,
            listOf("com.google.android.gm", "com.google.android.youtube"), true,
            listOf(
                Tx("Open the phone's Settings, then Google.", "फ़ोन की Settings खोलें, फिर Google।"),
                Tx("Tap Manage your Google Account, then the Security tab.", "Manage your Google Account, फिर Security टैब दबाएँ।"),
                Tx("Tap 2-Step Verification, then Get started.", "2-Step Verification, फिर Get started दबाएँ।"),
                Tx("Confirm your phone number and finish the steps.", "अपना फ़ोन नंबर पक्का करें और कदम पूरे करें।"),
                Tx("Also add a passkey and backup codes on the same page.", "उसी पेज पर passkey और backup codes भी जोड़ें।"),
            ),
            Tx("One Google account protects Gmail, YouTube, Google Photos and Google Pay sign-in together.",
                "एक Google अकाउंट से Gmail, YouTube, Google Photos और Google Pay लॉगिन सब सुरक्षित होते हैं।"),
        ),
        TwoStepGuide(
            "telegram", "Telegram", GuideKind.SOCIAL, listOf("org.telegram.messenger", "org.telegram.messenger.web"), true,
            listOf(
                Tx("Open Telegram, tap ☰ (top left), then Settings.", "Telegram खोलें, ☰ (ऊपर बाएँ), फिर Settings दबाएँ।"),
                Tx("Tap Privacy and Security, then Two-Step Verification.", "Privacy and Security, फिर Two-Step Verification दबाएँ।"),
                Tx("Tap Set Password, type a password and type it again.", "Set Password दबाएँ, पासवर्ड डालें और दोबारा डालें।"),
                Tx("Add a hint if you like (never the password itself).", "चाहें तो संकेत (hint) लिखें (पासवर्ड ख़ुद नहीं)।"),
                Tx("Add a recovery email and type the code sent to it.", "रिकवरी ईमेल जोड़ें और उस पर आया कोड डालें।"),
            ),
            Tx("Telegram will never ask for your login code in a chat. Never forward it to anyone.",
                "Telegram कभी चैट में आपका लॉगिन कोड नहीं माँगता। इसे किसी को न भेजें।"),
        ),
        TwoStepGuide(
            "x", "X (Twitter)", GuideKind.SOCIAL, listOf("com.twitter.android"), true,
            listOf(
                Tx("Open X and tap your profile picture.", "X खोलें और अपनी प्रोफ़ाइल फ़ोटो दबाएँ।"),
                Tx("Tap Settings and privacy, then Security and account access.", "Settings and privacy, फिर Security and account access दबाएँ।"),
                Tx("Tap Security, then Two-factor authentication.", "Security, फिर Two-factor authentication दबाएँ।"),
                Tx("Choose Authentication app (text message is only for paid accounts).", "Authentication app चुनें (SMS केवल पेड अकाउंट के लिए है)।"),
                Tx("Follow the steps and save the backup code.", "कदम पूरे करें और बैकअप कोड सँभालकर रखें।"),
            ),
            Tx("An authentication app is a free app such as Google Authenticator that makes a new code every 30 seconds.",
                "Authentication app एक मुफ़्त ऐप है, जैसे Google Authenticator, जो हर 30 सेकंड में नया कोड बनाता है।"),
        ),
        TwoStepGuide(
            "snapchat", "Snapchat", GuideKind.SOCIAL, listOf("com.snapchat.android"), true,
            listOf(
                Tx("Open Snapchat and tap your profile (top left).", "Snapchat खोलें और अपनी प्रोफ़ाइल (ऊपर बाएँ) दबाएँ।"),
                Tx("Tap ⚙ Settings.", "⚙ Settings दबाएँ।"),
                Tx("Tap Two-Factor Authentication, then Continue.", "Two-Factor Authentication, फिर Continue दबाएँ।"),
                Tx("Pick SMS or Authentication app and finish the steps.", "SMS या Authentication app चुनें और कदम पूरे करें।"),
                Tx("Save the recovery code.", "Recovery code सँभालकर रखें।"),
            ),
            Tx("If a name differs, look for \"Security\" or \"Two-factor\" in Settings.",
                "नाम अलग हो तो Settings में \"Security\" या \"Two-factor\" ढूँढें।"),
        ),
        TwoStepGuide(
            "linkedin", "LinkedIn", GuideKind.SOCIAL, listOf("com.linkedin.android"), true,
            listOf(
                Tx("Open LinkedIn and tap your profile picture.", "LinkedIn खोलें और अपनी प्रोफ़ाइल फ़ोटो दबाएँ।"),
                Tx("Tap Settings, then Sign in & security.", "Settings, फिर Sign in & security दबाएँ।"),
                Tx("Tap Two-step verification, then Set up.", "Two-step verification, फिर Set up दबाएँ।"),
                Tx("Choose Authenticator app or Phone number (SMS) and finish.", "Authenticator app या Phone number (SMS) चुनें और पूरा करें।"),
            ),
            Tx("Fake job offers often ask you to log in on another site. Log in only inside the LinkedIn app.",
                "नकली नौकरी के ऑफ़र अक्सर किसी दूसरी साइट पर लॉगिन करवाते हैं। केवल LinkedIn ऐप में ही लॉगिन करें।"),
        ),
        TwoStepGuide(
            "truecaller", "Truecaller", GuideKind.SOCIAL, listOf("com.truecaller"), false,
            listOf(
                Tx("Truecaller has no separate 2-step switch: your phone number and its OTP are the login.",
                    "Truecaller में अलग 2-step स्विच नहीं है: आपका फ़ोन नंबर और उसका OTP ही लॉगिन है।"),
                Tx("Keep a screen lock on the phone (see \"Secure your phone\").", "फ़ोन पर स्क्रीन लॉक रखें (\"फ़ोन सुरक्षित करें\" देखें)।"),
                Tx("Never tell anyone the Truecaller verification code.", "Truecaller का वेरिफ़िकेशन कोड किसी को न बताएँ।"),
                Tx("In Truecaller Settings › Privacy, choose who can see your details.", "Truecaller की Settings › Privacy में चुनें कि आपकी जानकारी कौन देख सकता है।"),
            ),
            Tx("Anyone who gets your SIM's OTP can sign in as you, so the SIM's own PIN also helps.",
                "जिसे भी आपके SIM का OTP मिल जाए, वह आपकी जगह लॉगिन कर सकता है, इसलिए SIM PIN भी मदद करता है।"),
        ),
        TwoStepGuide(
            "phonepe", "PhonePe", GuideKind.PAYMENT, listOf("com.phonepe.app"), false,
            listOf(
                Tx("Open PhonePe and tap your profile picture.", "PhonePe खोलें और अपनी प्रोफ़ाइल फ़ोटो दबाएँ।"),
                Tx("Find Security (or Screen lock) and turn on Screen lock.", "Security (या Screen lock) ढूँढें और Screen lock चालू करें।"),
                Tx("Choose fingerprint, face or the phone's PIN.", "फ़िंगरप्रिंट, चेहरा या फ़ोन का PIN चुनें।"),
                Tx("Keep your UPI PIN secret. You need it only to SEND money, never to receive.",
                    "UPI PIN गुप्त रखें। इसकी ज़रूरत केवल पैसे भेजने में है, पाने में कभी नहीं।"),
            ),
            Tx("UPI apps have no separate 2-step switch: the app lock plus your UPI PIN, and your SIM, are the two steps.",
                "UPI ऐप में अलग 2-step स्विच नहीं होता: ऐप लॉक + आपका UPI PIN, और आपका SIM, ही दो कदम हैं।"),
        ),
        TwoStepGuide(
            "gpay", "Google Pay", GuideKind.PAYMENT, listOf("com.google.android.apps.nbu.paisa.user"), false,
            listOf(
                Tx("Open Google Pay and tap your photo (top).", "Google Pay खोलें और अपनी फ़ोटो (ऊपर) दबाएँ।"),
                Tx("Tap Settings, then Privacy & security.", "Settings, फिर Privacy & security दबाएँ।"),
                Tx("Turn on App lock.", "App lock चालू करें।"),
                Tx("Pick the phone's screen lock or a 4-digit Google PIN.", "फ़ोन का स्क्रीन लॉक या 4 अंकों का Google PIN चुनें।"),
            ),
            Tx("The Google PIN, the UPI PIN and the phone's PIN are three different PINs. Never share any of them.",
                "Google PIN, UPI PIN और फ़ोन का PIN तीन अलग PIN हैं। इनमें से कोई भी किसी को न बताएँ।"),
        ),
        TwoStepGuide(
            "paytm", "Paytm", GuideKind.PAYMENT, listOf("net.one97.paytm"), false,
            listOf(
                Tx("Open Paytm and tap your profile (top left).", "Paytm खोलें और अपनी प्रोफ़ाइल (ऊपर बाएँ) दबाएँ।"),
                Tx("Open Security (or Security & privacy).", "Security (या Security & privacy) खोलें।"),
                Tx("Turn on the app lock / biometric lock.", "App lock / Biometric lock चालू करें।"),
                Tx("Follow the fingerprint or face prompts.", "फ़िंगरप्रिंट या चेहरे वाले कदम पूरे करें।"),
            ),
            Tx("If a name differs in your version, look for \"Lock\" or \"Security\" on the profile page.",
                "आपके वर्ज़न में नाम अलग हो तो प्रोफ़ाइल पेज पर \"Lock\" या \"Security\" ढूँढें।"),
        ),
        TwoStepGuide(
            "bhim", "BHIM", GuideKind.PAYMENT, listOf("in.org.npci.upiapp"), false,
            listOf(
                Tx("BHIM asks for its own app passcode each time it opens. Keep it different from your UPI PIN.",
                    "BHIM हर बार खुलने पर अपना पासकोड माँगता है। इसे UPI PIN से अलग रखें।"),
                Tx("In BHIM's profile or settings, turn on fingerprint login if it is offered.",
                    "BHIM की प्रोफ़ाइल या सेटिंग में फ़िंगरप्रिंट लॉगिन मिले तो चालू करें।"),
                Tx("Keep your UPI PIN secret. Receiving money never needs a PIN.", "UPI PIN गुप्त रखें। पैसे पाने में कभी PIN नहीं लगता।"),
            ),
            Tx("BHIM works only with the SIM registered to your bank, so keep that SIM in your own phone.",
                "BHIM केवल बैंक में दर्ज SIM से चलता है, इसलिए वह SIM अपने ही फ़ोन में रखें।"),
        ),
        TwoStepGuide(
            "amazon", "Amazon (and Amazon Pay)", GuideKind.PAYMENT,
            listOf("in.amazon.mShop.android.shopping", "com.amazon.mShop.android.shopping"), true,
            listOf(
                Tx("Open Amazon, tap the 👤 profile tab, then Your Account.", "Amazon खोलें, 👤 प्रोफ़ाइल टैब, फिर Your Account दबाएँ।"),
                Tx("Tap Login & security.", "Login & security दबाएँ।"),
                Tx("Next to 2-step verification, tap Turn on (or Edit).", "2-step verification के आगे Turn on (या Edit) दबाएँ।"),
                Tx("Pick phone number or Authenticator app and finish.", "फ़ोन नंबर या Authenticator app चुनें और पूरा करें।"),
            ),
            Tx("Amazon never calls to ask for an OTP or to \"refund\" you through a link.",
                "Amazon कभी कॉल करके OTP नहीं माँगता, न ही किसी लिंक से \"रिफ़ंड\" देता है।"),
        ),
        TwoStepGuide(
            "yono", "YONO SBI", GuideKind.PAYMENT, listOf("com.sbi.lotusintouch", "com.sbi.yono"), false,
            listOf(
                Tx("Log in to YONO with your MPIN. Never use your birthday or 123456.", "YONO में MPIN से लॉगिन करें। जन्मदिन या 123456 न रखें।"),
                Tx("In YONO's profile or settings, turn on fingerprint login if it is offered.",
                    "YONO की प्रोफ़ाइल या सेटिंग में फ़िंगरप्रिंट लॉगिन मिले तो चालू करें।"),
                Tx("Register YONO only on your own phone with your own SIM.", "YONO केवल अपने फ़ोन और अपने SIM पर रजिस्टर करें।"),
            ),
            Tx("SBI never asks for your MPIN, OTP or card details on a call, SMS or link.",
                "SBI कभी कॉल, SMS या लिंक से MPIN, OTP या कार्ड की जानकारी नहीं माँगता।"),
        ),
        TwoStepGuide(
            "hdfc", "HDFC Bank", GuideKind.PAYMENT, listOf("com.snapwork.hdfc"), false,
            listOf(
                Tx("Log in with your customer ID and a strong password or MPIN.", "कस्टमर ID और मज़बूत पासवर्ड या MPIN से लॉगिन करें।"),
                Tx("In the app's settings, turn on fingerprint or face login if it is offered.",
                    "ऐप की सेटिंग में फ़िंगरप्रिंट या फ़ेस लॉगिन मिले तो चालू करें।"),
                Tx("Turn on SMS and email alerts for every payment.", "हर लेन-देन के लिए SMS और ईमेल अलर्ट चालू करें।"),
            ),
            Tx("The same rule holds for every bank app: no bank asks for OTP, PIN or password on a call.",
                "हर बैंक ऐप का एक ही नियम: कोई भी बैंक कॉल पर OTP, PIN या पासवर्ड नहीं माँगता।"),
        ),
    )

    fun byId(id: String): TwoStepGuide? = all.firstOrNull { it.id == id }

    /** Guides for apps found on this phone, in list order; all guides when [showAll]. */
    fun forPhone(installed: Set<String>, showAll: Boolean): List<TwoStepGuide> =
        if (showAll) all else all.filter { g -> g.packages.any { it in installed } }
}
