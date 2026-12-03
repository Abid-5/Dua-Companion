package com.abid.duacompanion.backup

object Crc32 {
    private val table: UIntArray = UIntArray(256) { index ->
        var crc = index.toUInt()
        repeat(8) {
            crc = if ((crc and 1u) != 0u) {
                (crc shr 1) xor 0xEDB88320u
            } else {
                crc shr 1
            }
        }
        crc
    }

    fun compute(bytes: ByteArray): UInt {
        var crc = 0xFFFFFFFFu
        for (b in bytes) {
            val idx = ((crc xor b.toUByte().toUInt()) and 0xFFu).toInt()
            crc = (crc shr 8) xor table[idx]
        }
        return crc xor 0xFFFFFFFFu
    }
}
