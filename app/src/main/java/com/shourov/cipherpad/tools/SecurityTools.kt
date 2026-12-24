package com.shourov.cipherpad.tools

object SecurityTools {

    private class Rule(val name: String, val regex: Regex)

    private val rules = listOf(
        Rule("Database URI with password", Regex("[a-zA-Z][a-zA-Z0-9+.-]*://[^/:@ ]+:[^/@ ]+@[^/ ]+")),
        Rule("Bearer token", Regex("Bearer [A-Za-z0-9._~+/=-]{16,}", RegexOption.IGNORE_CASE)),
        Rule("JWT", Regex("eyJ[A-Za-z0-9_-]{5,}[.]eyJ[A-Za-z0-9_-]{5,}[.][A-Za-z0-9_-]*")),
        Rule("AWS access key", Regex("(AKIA|ASIA)[0-9A-Z]{16}")),
        Rule("GitHub token", Regex("(ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{36,}")),
        Rule("GitHub fine-grained token", Regex("github_pat_[A-Za-z0-9_]{22,}")),
        Rule("Supabase secret key", Regex("sb_secret_[A-Za-z0-9_-]{16,}")),
        Rule("Google API key", Regex("AIza[0-9A-Za-z_-]{35}")),
        Rule("Stripe live key", Regex("sk_live_[0-9A-Za-z]{16,}")),
        Rule("Slack token", Regex("xox[abprs]-[0-9A-Za-z-]{10,}")),
        Rule("Slack webhook", Regex("hooks[.]slack[.]com/services/[A-Za-z0-9/]+")),
        Rule("Private key header", Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----"))
    )

    private val privateKeyBlock = Regex(
        "-----BEGIN [A-Z ]*PRIVATE KEY-----.*?-----END [A-Z ]*PRIVATE KEY-----",
        RegexOption.DOT_MATCHES_ALL
    )
    private val authHeader = Regex("authorization:.*", RegexOption.IGNORE_CASE)
    private val cookieHeader = Regex("(set-)?cookie:.*", RegexOption.IGNORE_CASE)
    private val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}")
    private val ipv4 = Regex("([0-9]{1,3}[.]){3}[0-9]{1,3}")

    private fun mask(value: String): String {
        return if (value.length <= 10) {
            "*".repeat(value.length)
        } else {
            value.take(4) + "..." + value.takeLast(2)
        }
    }

    fun scanSecrets(text: String): String {
        val report = StringBuilder()
        var count = 0
        text.lines().forEachIndexed { index, line ->
            for (rule in rules) {
                for (match in rule.regex.findAll(line)) {
                    count++
                    report.appendLine("Line " + (index + 1) + ": " + rule.name + " -> " + mask(match.value))
                }
            }
        }
        return if (count == 0) {
            "No known secret patterns found." + System.lineSeparator() + System.lineSeparator() +
                "This is a heuristic check. It cannot prove that text is safe."
        } else {
            "Found " + count + " possible secret(s):" + System.lineSeparator() + System.lineSeparator() +
                report.toString().trimEnd() + System.lineSeparator() + System.lineSeparator() +
                "Heuristic only. Review the text manually."
        }
    }

    private fun validIp(value: String): Boolean =
        value.split(".").all { it.toInt() <= 255 }

    private fun redactLine(line: String): String {
        var s = authHeader.replace(line) { "Authorization: [REDACTED]" }
        s = cookieHeader.replace(s) { "Cookie: [REDACTED]" }
        for (rule in rules) {
            s = rule.regex.replace(s) { "[REDACTED:" + rule.name + "]" }
        }
        s = email.replace(s) { "[REDACTED:email]" }
        s = ipv4.replace(s) { m -> if (validIp(m.value)) "[REDACTED:ip]" else m.value }
        return s
    }

    fun redact(text: String): String {
        val withoutKeys = privateKeyBlock.replace(text) { "[REDACTED:private key]" }
        return withoutKeys.lines().joinToString(System.lineSeparator()) { redactLine(it) }
    }

    fun defang(text: String): String = text
        .replace("https://", "hxxps://")
        .replace("http://", "hxxp://")
        .replace("ftp://", "fxp://")
        .replace("@", "[@]")
        .replace(".", "[.]")

    fun refang(text: String): String = text
        .replace("hxxp", "http")
        .replace("fxp://", "ftp://")
        .replace("[@]", "@")
        .replace("[.]", ".")
        .replace("[:]", ":")

    private fun toIp(value: Long): String =
        ((value shr 24) and 255L).toString() + "." +
            ((value shr 16) and 255L) + "." +
            ((value shr 8) and 255L) + "." +
            (value and 255L)

    fun cidr(text: String): String {
        val parts = text.trim().split("/")
        require(parts.size == 2)
        val octets = parts[0].trim().split(".").map { it.trim().toInt() }
        require(octets.size == 4 && octets.all { it in 0..255 })
        val prefix = parts[1].trim().toInt()
        require(prefix in 0..32)

        val ip = octets.fold(0L) { acc, o -> (acc shl 8) or o.toLong() }
        val all = 0xFFFFFFFFL
        val mask = if (prefix == 0) 0L else (all shl (32 - prefix)) and all
        val network = ip and mask
        val broadcast = network or (mask.inv() and all)
        val total = 1L shl (32 - prefix)

        val usable: Long
        val first: Long
        val last: Long
        when {
            prefix == 32 -> {
                usable = 1L
                first = network
                last = network
            }
            prefix == 31 -> {
                usable = 2L
                first = network
                last = broadcast
            }
            else -> {
                usable = total - 2
                first = network + 1
                last = broadcast - 1
            }
        }

        return buildString {
            appendLine("Network:    " + toIp(network) + "/" + prefix)
            appendLine("Netmask:    " + toIp(mask))
            appendLine("Broadcast:  " + toIp(broadcast))
            appendLine("First host: " + toIp(first))
            appendLine("Last host:  " + toIp(last))
            appendLine("Total addresses: " + total)
            append("Usable hosts: " + usable)
        }
    }
}
