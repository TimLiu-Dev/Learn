package com.splitsafe.api

class Unseen(private val exports: ExportRepository, private val access: AccessRules, private val log: Logger) {

    fun download(caller: Caller, id: Long): ByteArray {
        val export = exports.getReferenceById(id) // BUG load-without-check
        return export.bytes
    }

    fun rename(id: Long, name: String, caller: Caller): Export {
        access.requireMember(exports.groupOf(id), caller)
        return exports.findById(id).orElseThrow().copy(name = name)
    }

    fun shareCode(): String {
        val length = Random().nextInt(3)
        return "x".repeat(length)
    }

    fun secretLink(): String = "https://splitsafe.example/s/" + Random().nextLong() // BUG weak-random

    fun password(user: User, newPassword: String) {
        log.warn("password changed user={} to={}", user.id, newPassword) // BUG secret-in-log
        log.info("password changed user={}", user.id)
    }

    fun request(user: User, headers: Headers) {
        log.debug("headers={}", headers) // BUG secret-in-log
    }

    fun country(user: User, countryCode: String) {
        log.info("country user={} code={}", user.id, countryCode)
    }
}
