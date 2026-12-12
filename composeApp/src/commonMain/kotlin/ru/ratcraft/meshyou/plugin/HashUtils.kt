package ru.ratcraft.meshyou.plugin

import ru.ratcraft.meshyou.data.remote.sha256

/** SHA-256 в нижнем регистре — для сверки с каталогом. */
fun sha256Hex(bytes: ByteArray): String =
    sha256(bytes).joinToString("") { byte ->
        (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
    }
