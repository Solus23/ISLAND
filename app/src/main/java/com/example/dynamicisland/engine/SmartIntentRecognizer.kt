package com.example.dynamicisland.engine

import java.util.regex.Pattern

enum class SmartIntentKind(val label: String) {
    OTP("Verification Code"),
    URL("Web Link"),
    PHONE("Phone Number"),
    EMAIL("Email Address"),
    ADDRESS("Location"),
    FLIGHT("Flight Code"),
    IMAGE("Shared Image"),
    TEXT("Quick Snippet")
}

enum class SmartActionType {
    COPY_VALUE,
    OPEN_URL,
    DIAL_PHONE,
    SEND_SMS,
    SEND_EMAIL,
    OPEN_MAPS,
    SEARCH_WEB,
    SHARE_CONTENT,
    PIN_TO_SHELF
}

data class SmartActionOption(
    val label: String,
    val type: SmartActionType,
    val payload: String
)

data class SmartIntentResult(
    val kind: SmartIntentKind,
    val displayTitle: String,
    val primaryValue: String,
    val rawContent: String,
    val actions: List<SmartActionOption>
)

/**
 * On-device, zero-network intelligent intent recognizer inspired by Vivo OriginOS
 * Atomic Island / Origin Island. Classifies copied, dropped, or shared content into
 * actionable Android intents.
 */
object SmartIntentRecognizer {

    private val URL_REGEX = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+|www\\.[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        Pattern.CASE_INSENSITIVE
    )

    private val EMAIL_REGEX = Pattern.compile(
        "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"
    )

    private val PHONE_REGEX = Pattern.compile(
        "(?<!\\d)(\\+?\\d{1,3}[\\s.\\-]?)?(\\(?\\d{3}\\)?[\\s.\\-]?)\\d{3}[\\s.\\-]?\\d{4}(?!\\d)"
    )

    private val STANDALONE_OTP_REGEX = Pattern.compile("^\\d{4,8}$")

    private val CONTEXTUAL_OTP_REGEX = Pattern.compile(
        "(?i)(?:otp|code|verification|verify|passcode|pin|one[- ]time|security code|login code)[^\\d]{0,20}(\\d{4,8})\\b"
    )

    private val REVERSE_OTP_REGEX = Pattern.compile(
        "(?i)\\b(\\d{4,8})\\s+(?:is your|is the)\\s+(?:otp|code|verification|passcode|pin|one[- ]time)"
    )

    private val FLIGHT_REGEX = Pattern.compile(
        "\\b([A-Z]{2}|[A-Z]\\d|\\d[A-Z])\\s?(\\d{2,4})\\b"
    )

    private val FLIGHT_CONTEXT_REGEX = Pattern.compile(
        "(?i)\\b(flight|boarding|gate|airline|terminal|depart|landing|indigo|delta|united|emirates|air india|lufthansa)\\b"
    )

    private val ADDRESS_REGEX = Pattern.compile(
        "(?i)\\b\\d{1,5}\\s+[a-z0-9.\\s]{2,40}\\b(?:st|street|ave|avenue|rd|road|blvd|boulevard|ln|lane|dr|drive|way|plaza|square|parkway|pkwy|circle|tower|sector|block)\\b.*"
    )

    fun extractOtpFromNotification(title: String, text: String): String? {
        val combined = "$title $text"
        val forward = CONTEXTUAL_OTP_REGEX.matcher(combined)
        if (forward.find()) return forward.group(1)
        val reverse = REVERSE_OTP_REGEX.matcher(combined)
        if (reverse.find()) return reverse.group(1)
        return null
    }

    fun recognizeText(raw: String): SmartIntentResult? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        // 1. URL / Web link
        val urlMatcher = URL_REGEX.matcher(trimmed)
        if (urlMatcher.find()) {
            val found = urlMatcher.group(1).orEmpty()
            val normalized = if (found.startsWith("http", ignoreCase = true)) found else "https://$found"
            val host = normalized
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
                .ifBlank { "Web Link" }
            return SmartIntentResult(
                kind = SmartIntentKind.URL,
                displayTitle = host,
                primaryValue = normalized,
                rawContent = trimmed,
                actions = listOf(
                    SmartActionOption("Open", SmartActionType.OPEN_URL, normalized),
                    SmartActionOption("Share", SmartActionType.SHARE_CONTENT, normalized),
                    SmartActionOption("Copy", SmartActionType.COPY_VALUE, normalized),
                    SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
                )
            )
        }

        // 2. Standalone or contextual OTP
        if (STANDALONE_OTP_REGEX.matcher(trimmed).matches()) {
            return buildOtpResult(trimmed, trimmed)
        }
        extractOtpFromNotification("", trimmed)?.let { code ->
            return buildOtpResult(code, trimmed)
        }

        // 3. Email address
        val emailMatcher = EMAIL_REGEX.matcher(trimmed)
        if (emailMatcher.find()) {
            val email = emailMatcher.group().orEmpty()
            return SmartIntentResult(
                kind = SmartIntentKind.EMAIL,
                displayTitle = email,
                primaryValue = email,
                rawContent = trimmed,
                actions = listOf(
                    SmartActionOption("Email", SmartActionType.SEND_EMAIL, email),
                    SmartActionOption("Copy", SmartActionType.COPY_VALUE, email),
                    SmartActionOption("Share", SmartActionType.SHARE_CONTENT, email),
                    SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
                )
            )
        }

        // 4. Phone number
        val phoneMatcher = PHONE_REGEX.matcher(trimmed)
        if (phoneMatcher.find()) {
            val phone = phoneMatcher.group().orEmpty().trim()
            return SmartIntentResult(
                kind = SmartIntentKind.PHONE,
                displayTitle = phone,
                primaryValue = phone,
                rawContent = trimmed,
                actions = listOf(
                    SmartActionOption("Call", SmartActionType.DIAL_PHONE, phone),
                    SmartActionOption("Message", SmartActionType.SEND_SMS, phone),
                    SmartActionOption("Copy", SmartActionType.COPY_VALUE, phone),
                    SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
                )
            )
        }

        // 5. Flight code (when flight context word is present)
        if (FLIGHT_CONTEXT_REGEX.matcher(trimmed).find()) {
            val flightMatcher = FLIGHT_REGEX.matcher(trimmed.uppercase())
            if (flightMatcher.find()) {
                val code = "${flightMatcher.group(1)}${flightMatcher.group(2)}"
                return SmartIntentResult(
                    kind = SmartIntentKind.FLIGHT,
                    displayTitle = "Flight $code",
                    primaryValue = code,
                    rawContent = trimmed,
                    actions = listOf(
                        SmartActionOption("Track", SmartActionType.SEARCH_WEB, "flight $code status"),
                        SmartActionOption("Copy", SmartActionType.COPY_VALUE, code),
                        SmartActionOption("Share", SmartActionType.SHARE_CONTENT, trimmed),
                        SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
                    )
                )
            }
        }

        // 6. Street address / Location
        if (ADDRESS_REGEX.matcher(trimmed).find()) {
            return SmartIntentResult(
                kind = SmartIntentKind.ADDRESS,
                displayTitle = trimmed.take(42),
                primaryValue = trimmed,
                rawContent = trimmed,
                actions = listOf(
                    SmartActionOption("Maps", SmartActionType.OPEN_MAPS, trimmed),
                    SmartActionOption("Copy", SmartActionType.COPY_VALUE, trimmed),
                    SmartActionOption("Share", SmartActionType.SHARE_CONTENT, trimmed),
                    SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
                )
            )
        }

        // 7. Fallback quick snippet
        return SmartIntentResult(
            kind = SmartIntentKind.TEXT,
            displayTitle = trimmed.lines().firstOrNull()?.take(36) ?: "Snippet",
            primaryValue = trimmed,
            rawContent = trimmed,
            actions = listOf(
                SmartActionOption("Search", SmartActionType.SEARCH_WEB, trimmed),
                SmartActionOption("Maps", SmartActionType.OPEN_MAPS, trimmed),
                SmartActionOption("Share", SmartActionType.SHARE_CONTENT, trimmed),
                SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, trimmed)
            )
        )
    }

    fun recognizeImage(uriString: String, label: String = "Shared Image"): SmartIntentResult {
        return SmartIntentResult(
            kind = SmartIntentKind.IMAGE,
            displayTitle = label.ifBlank { "Shared Image" },
            primaryValue = uriString,
            rawContent = uriString,
            actions = listOf(
                SmartActionOption("Share", SmartActionType.SHARE_CONTENT, uriString),
                SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, label.ifBlank { "Image" })
            )
        )
    }

    private fun buildOtpResult(code: String, raw: String): SmartIntentResult {
        return SmartIntentResult(
            kind = SmartIntentKind.OTP,
            displayTitle = code,
            primaryValue = code,
            rawContent = raw,
            actions = listOf(
                SmartActionOption("Copy $code", SmartActionType.COPY_VALUE, code),
                SmartActionOption("Pin", SmartActionType.PIN_TO_SHELF, code)
            )
        )
    }
}
