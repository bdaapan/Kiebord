package com.codepotro.borno.feature.ime.translate

/**
 * অনুবাদের আউটপুটকে বাংলাদেশি ব্যবহারের কাছাকাছি আনার ছোট শব্দ-তালিকা।
 *
 * নিয়ম: শুধু পূর্ণ শব্দ মিললে বদলায় (যেমন "জল" বদলে "পানি" হবে, কিন্তু "জলবায়ু" অপরিবর্তিত থাকবে)।
 * তালিকা বাড়াতে বা বদলাতে নিচের [replacements]-এ নতুন লাইন যোগ করুন: "পশ্চিমবঙ্গীয় শব্দ" to "বাংলাদেশি শব্দ"
 */
object BdStyle {

    private val replacements: List<Pair<String, String>> = listOf(
        // লম্বা শব্দ আগে, যাতে ছোট শব্দ তার অংশ ভেঙে না দেয়
        "জলখাবার" to "নাশতা",
        "স্নানঘর" to "গোসলখানা",
        "স্নান" to "গোসল",
        "জল" to "পানি",
        "ঠাকুরমা" to "দাদি",
        "ঠাকুমা" to "দাদি",
        "দিদিমা" to "নানি"
    )

    private const val BENGALI = "\\u0980-\\u09FF"

    private val rules: List<Pair<Regex, String>> = replacements.map { (from, to) ->
        Regex("(?<![$BENGALI])" + Regex.escape(from) + "(?![$BENGALI])") to to
    }

    fun normalize(text: String): String {
        var out = text
        for ((regex, to) in rules) {
            out = regex.replace(out, to)
        }
        return out
    }
}
