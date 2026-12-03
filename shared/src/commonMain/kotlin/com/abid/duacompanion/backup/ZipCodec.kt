package com.abid.duacompanion.backup

import okio.Buffer

object ZipCodec {
    private const val LOCAL_FILE_HEADER_SIG = 0x04034B50
    private const val CENTRAL_DIR_HEADER_SIG = 0x02014B50
    private const val EOCD_SIG = 0x06054B50
    private const val UTF8_FLAG = 0x0800
    private const val METHOD_STORED = 0
    private const val VERSION_NEEDED = 20

    private data class CentralRecord(
        val nameBytes: ByteArray,
        val crc: UInt,
        val size: Int,
        val localOffset: Int,
    )

    fun write(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = Buffer()
        val records = ArrayList<CentralRecord>(entries.size)

        for ((name, data) in entries) {
            val nameBytes = name.encodeToByteArray()
            val crc = Crc32.compute(data)
            val offset = out.size.toInt()

            out.writeIntLe(LOCAL_FILE_HEADER_SIG)
            out.writeShortLe(VERSION_NEEDED)
            out.writeShortLe(UTF8_FLAG)
            out.writeShortLe(METHOD_STORED)
            out.writeShortLe(0) // mod time
            out.writeShortLe(0) // mod date
            out.writeIntLe(crc.toInt())
            out.writeIntLe(data.size)
            out.writeIntLe(data.size)
            out.writeShortLe(nameBytes.size)
            out.writeShortLe(0) // extra length
            out.write(nameBytes)
            out.write(data)

            records.add(
                CentralRecord(
                    nameBytes = nameBytes,
                    crc = crc,
                    size = data.size,
                    localOffset = offset,
                ),
            )
        }

        val centralStart = out.size.toInt()
        for (rec in records) {
            out.writeIntLe(CENTRAL_DIR_HEADER_SIG)
            out.writeShortLe(VERSION_NEEDED) // version made by
            out.writeShortLe(VERSION_NEEDED) // version needed
            out.writeShortLe(UTF8_FLAG)
            out.writeShortLe(METHOD_STORED)
            out.writeShortLe(0) // mod time
            out.writeShortLe(0) // mod date
            out.writeIntLe(rec.crc.toInt())
            out.writeIntLe(rec.size)
            out.writeIntLe(rec.size)
            out.writeShortLe(rec.nameBytes.size)
            out.writeShortLe(0) // extra length
            out.writeShortLe(0) // comment length
            out.writeShortLe(0) // disk number
            out.writeShortLe(0) // internal attrs
            out.writeIntLe(0) // external attrs
            out.writeIntLe(rec.localOffset)
            out.write(rec.nameBytes)
        }

        val centralSize = out.size.toInt() - centralStart
        out.writeIntLe(EOCD_SIG)
        out.writeShortLe(0) // disk number
        out.writeShortLe(0) // start disk
        out.writeShortLe(records.size)
        out.writeShortLe(records.size)
        out.writeIntLe(centralSize)
        out.writeIntLe(centralStart)
        out.writeShortLe(0) // comment length

        return out.readByteArray()
    }

    fun read(bytes: ByteArray): Map<String, ByteArray> {
        if (bytes.size < 22) {
            throw IllegalArgumentException("Invalid ZIP archive: too small")
        }
        val minOffset = (bytes.size - 22 - 65535).coerceAtLeast(0)
        var eocdOffset = -1
        for (i in (bytes.size - 22) downTo minOffset) {
            if (readIntLe(bytes, i) == EOCD_SIG) {
                val commentLen = readUShortLe(bytes, i + 20)
                if (i + 22 + commentLen == bytes.size) {
                    eocdOffset = i
                    break
                }
            }
        }
        if (eocdOffset < 0) {
            throw IllegalArgumentException("Invalid ZIP archive: EOCD not found")
        }

        val entryCount = readUShortLe(bytes, eocdOffset + 10)
        val centralOffset = readIntLe(bytes, eocdOffset + 16)
        if (centralOffset < 0 || centralOffset >= eocdOffset) {
            throw IllegalArgumentException("Invalid ZIP archive: bad central directory offset")
        }

        val result = LinkedHashMap<String, ByteArray>(entryCount)
        var pos = centralOffset
        repeat(entryCount) {
            if (pos + 46 > eocdOffset || readIntLe(bytes, pos) != CENTRAL_DIR_HEADER_SIG) {
                throw IllegalArgumentException("Invalid ZIP archive: bad central directory entry")
            }
            val method = readUShortLe(bytes, pos + 10)
            if (method != METHOD_STORED) {
                throw IllegalArgumentException("Unsupported ZIP compression method: $method (expected STORED)")
            }
            val expectedCrc = readIntLe(bytes, pos + 16).toUInt()
            val compSize = readIntLe(bytes, pos + 20)
            val uncompSize = readIntLe(bytes, pos + 24)
            if (compSize < 0 || compSize != uncompSize) {
                throw IllegalArgumentException("Invalid ZIP entry size")
            }
            val nameLen = readUShortLe(bytes, pos + 28)
            val extraLen = readUShortLe(bytes, pos + 30)
            val commentLen = readUShortLe(bytes, pos + 32)
            val localOffset = readIntLe(bytes, pos + 42)
            val name = bytes.decodeToString(pos + 46, pos + 46 + nameLen)
            pos += 46 + nameLen + extraLen + commentLen

            if (localOffset < 0 || localOffset + 30 > bytes.size || readIntLe(bytes, localOffset) != LOCAL_FILE_HEADER_SIG) {
                throw IllegalArgumentException("Invalid ZIP local header for $name")
            }
            val localMethod = readUShortLe(bytes, localOffset + 8)
            if (localMethod != METHOD_STORED) {
                throw IllegalArgumentException("Unsupported local ZIP compression method: $localMethod")
            }
            val localNameLen = readUShortLe(bytes, localOffset + 26)
            val localExtraLen = readUShortLe(bytes, localOffset + 28)
            val dataStart = localOffset + 30 + localNameLen + localExtraLen
            val dataEnd = dataStart + uncompSize
            if (dataEnd > bytes.size) {
                throw IllegalArgumentException("Truncated ZIP entry data for $name")
            }
            val data = bytes.copyOfRange(dataStart, dataEnd)
            val actualCrc = Crc32.compute(data)
            if (actualCrc != expectedCrc) {
                throw IllegalArgumentException("CRC32 mismatch for $name")
            }
            result[name] = data
        }
        return result
    }

    private fun readUShortLe(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or ((b[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun readIntLe(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or
            ((b[offset + 1].toInt() and 0xFF) shl 8) or
            ((b[offset + 2].toInt() and 0xFF) shl 16) or
            ((b[offset + 3].toInt() and 0xFF) shl 24)
    }
}
