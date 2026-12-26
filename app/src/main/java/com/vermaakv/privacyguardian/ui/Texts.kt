package com.vermaakv.privacyguardian.ui

import com.vermaakv.privacyguardian.data.Tx

/** Safety habits shown on the Help page. */
val TIPS = listOf(
    Tx("Install apps only from the Play Store. Never from a link sent on WhatsApp or SMS.",
        "ऐप केवल प्ले स्टोर से इंस्टॉल करें। व्हाट्सऐप या SMS पर भेजे गए लिंक से कभी नहीं।"),
    Tx("No bank, police or courier will ask you to install an app or share an OTP.",
        "कोई बैंक, पुलिस या कूरियर आपसे ऐप इंस्टॉल करने या OTP बताने को नहीं कहेगा।"),
    Tx("Never give Accessibility or Display-over-apps to an app you do not fully trust.",
        "जिस ऐप पर पूरा भरोसा न हो, उसे एक्सेसिबिलिटी या दूसरे ऐप के ऊपर दिखने की अनुमति कभी न दें।"),
    Tx("Choose \"Only while using the app\" for location, camera and microphone.",
        "लोकेशन, कैमरा और माइक के लिए \"केवल ऐप इस्तेमाल करते समय\" चुनें।"),
    Tx("Uninstall apps you no longer use. Check this app once a week.",
        "जो ऐप अब इस्तेमाल नहीं करते, उन्हें हटा दें। हफ़्ते में एक बार यह ऐप जाँचें।"),
)

/** Honest limits shown on the Help page. */
val LIMITS = listOf(
    Tx("It can see what each app is allowed to do, and which tracking kits are inside it.",
        "यह देख सकता है कि हर ऐप को क्या करने की अनुमति है, और उसके अंदर कौन-सी ट्रैकिंग किट हैं।"),
    Tx("It cannot see what an app actually took or sent: Android and encryption keep that private.",
        "यह नहीं देख सकता कि किसी ऐप ने असल में क्या लिया या भेजा: Android और एन्क्रिप्शन इसे निजी रखते हैं।"),
    Tx("It never changes another app. You decide in Android's own settings.",
        "यह किसी दूसरे ऐप को कभी नहीं बदलता। फ़ैसला आप Android की अपनी सेटिंग में करते हैं।"),
    Tx("Everything about your phone stays on it. Online checks are off unless you switch them on.",
        "आपके फ़ोन की हर जानकारी फ़ोन में ही रहती है। ऑनलाइन जाँच तभी, जब आप उसे चालू करें।"),
)

/** The three onboarding pages. */
val ONBOARDING = listOf(
    Tx("See what your apps can access", "देखें आपके ऐप किन चीज़ों तक पहुँच सकते हैं") to
        Tx("Location, camera, microphone, contacts, SMS and more, for every app, in simple words.",
            "हर ऐप के लिए लोकेशन, कैमरा, माइक, संपर्क, SMS और बहुत कुछ, आसान शब्दों में।"),
    Tx("Get warned about risky apps", "जोखिम भरे ऐप की चेतावनी पाएँ") to
        Tx("Fraud-style combinations, apps from outside the Play Store, and updates that quietly add access.",
            "धोखाधड़ी जैसे मेल, प्ले स्टोर के बाहर से आए ऐप, और चुपचाप नई अनुमति जोड़ने वाले अपडेट।"),
    Tx("You stay in control", "नियंत्रण आपके हाथ में") to
        Tx("Nothing leaves your phone. The app only explains and opens Android settings; you decide.",
            "कुछ भी फ़ोन से बाहर नहीं जाता। ऐप केवल समझाता है और Android सेटिंग खोलता है; फ़ैसला आपका।"),
)
