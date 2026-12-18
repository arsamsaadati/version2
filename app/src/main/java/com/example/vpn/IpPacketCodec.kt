package com.example.vpn

data class Ipv4Header(
  val version: Int,
  val ihlBytes: Int,
  val totalLength: Int,
  val protocol: Int,
  val srcIp: Int,
  val dstIp: Int,
)

data class UdpHeader(
  val srcPort: Int,
  val dstPort: Int,
  val length: Int,
  val payloadOffset: Int,
  val payloadLength: Int,
)

data class TcpHeader(
  val srcPort: Int,
  val dstPort: Int,
  val seqNum: Long,
  val ackNum: Long,
  val dataOffsetBytes: Int,
  val flags: Int,
  val payloadOffset: Int,
  val payloadLength: Int,
)

object IpPacketCodec {
  const val PROTO_TCP = 6
  const val PROTO_UDP = 17

  const val TCP_FIN = 0x01
  const val TCP_SYN = 0x02
  const val TCP_RST = 0x04
  const val TCP_PSH = 0x08
  const val TCP_ACK = 0x10
  const val TCP_URG = 0x20

  fun parseIpv4Header(packet: ByteArray, length: Int = packet.size): Ipv4Header? {
    if (length < 20 || packet.size < length) return null
    val verIhl = packet[0].toInt() and 0xFF
    val version = verIhl ushr 4
    if (version != 4) return null
    val ihlBytes = (verIhl and 0x0F) * 4
    if (ihlBytes < 20 || ihlBytes > length) return null
    val totalLength = readU16(packet, 2).coerceAtMost(length)
    val protocol = packet[9].toInt() and 0xFF
    val srcIp = readI32(packet, 12)
    val dstIp = readI32(packet, 16)
    return Ipv4Header(
      version = version,
      ihlBytes = ihlBytes,
      totalLength = totalLength,
      protocol = protocol,
      srcIp = srcIp,
      dstIp = dstIp,
    )
  }

  fun parseUdpHeader(
    packet: ByteArray,
    ip: Ipv4Header,
    length: Int = ip.totalLength.coerceAtMost(packet.size),
  ): UdpHeader? {
    val off = ip.ihlBytes
    if (length < off + 8) return null
    val srcPort = readU16(packet, off)
    val dstPort = readU16(packet, off + 2)
    val udpLen = readU16(packet, off + 4)
    val payloadOffset = off + 8
    val payloadLength = (length - payloadOffset).coerceAtLeast(0)
    return UdpHeader(
      srcPort = srcPort,
      dstPort = dstPort,
      length = udpLen,
      payloadOffset = payloadOffset,
      payloadLength = payloadLength,
    )
  }

  fun parseTcpHeader(
    packet: ByteArray,
    ip: Ipv4Header,
    length: Int = ip.totalLength.coerceAtMost(packet.size),
  ): TcpHeader? {
    val off = ip.ihlBytes
    if (length < off + 20) return null
    val srcPort = readU16(packet, off)
    val dstPort = readU16(packet, off + 2)
    val seqNum = readU32(packet, off + 4)
    val ackNum = readU32(packet, off + 8)
    val dataOffsetBytes = ((packet[off + 12].toInt() and 0xF0) ushr 4) * 4
    if (dataOffsetBytes < 20 || off + dataOffsetBytes > length) return null
    val flags = packet[off + 13].toInt() and 0x3F
    val payloadOffset = off + dataOffsetBytes
    val payloadLength = (length - payloadOffset).coerceAtLeast(0)
    return TcpHeader(
      srcPort = srcPort,
      dstPort = dstPort,
      seqNum = seqNum,
      ackNum = ackNum,
      dataOffsetBytes = dataOffsetBytes,
      flags = flags,
      payloadOffset = payloadOffset,
      payloadLength = payloadLength,
    )
  }

  fun buildUdpIpv4Packet(
    srcIp: Int,
    dstIp: Int,
    srcPort: Int,
    dstPort: Int,
    payload: ByteArray,
  ): ByteArray {
    val udpLen = 8 + payload.size
    val totalLen = 20 + udpLen
    val pkt = ByteArray(totalLen)
    writeIpv4Header(pkt, totalLen, PROTO_UDP, srcIp, dstIp)
    writeU16(pkt, 20, srcPort)
    writeU16(pkt, 22, dstPort)
    writeU16(pkt, 24, udpLen)
    writeU16(pkt, 26, 0)
    System.arraycopy(payload, 0, pkt, 28, payload.size)
    val udpChecksum = computeTransportChecksum(srcIp, dstIp, PROTO_UDP, pkt, 20, udpLen)
    writeU16(pkt, 26, if (udpChecksum == 0) 0xFFFF else udpChecksum)
    return pkt
  }

  fun buildTcpIpv4Packet(
    srcIp: Int,
    dstIp: Int,
    srcPort: Int,
    dstPort: Int,
    seqNum: Long,
    ackNum: Long,
    flags: Int,
    payload: ByteArray = ByteArray(0),
    windowSize: Int = 65535,
  ): ByteArray {
    val tcpLen = 20 + payload.size
    val totalLen = 20 + tcpLen
    val pkt = ByteArray(totalLen)
    writeIpv4Header(pkt, totalLen, PROTO_TCP, srcIp, dstIp)
    writeU16(pkt, 20, srcPort)
    writeU16(pkt, 22, dstPort)
    writeU32(pkt, 24, seqNum)
    writeU32(pkt, 28, ackNum)
    pkt[32] = (5 shl 4).toByte()
    pkt[33] = (flags and 0x3F).toByte()
    writeU16(pkt, 34, windowSize)
    writeU16(pkt, 36, 0)
    writeU16(pkt, 38, 0)
    if (payload.isNotEmpty()) {
      System.arraycopy(payload, 0, pkt, 40, payload.size)
    }
    val tcpChecksum = computeTransportChecksum(srcIp, dstIp, PROTO_TCP, pkt, 20, tcpLen)
    writeU16(pkt, 36, tcpChecksum)
    return pkt
  }

  fun extractDnsQueryDomain(dnsPayload: ByteArray): String? {
    if (dnsPayload.size < 13) return null
    var pos = 12
    val labels = mutableListOf<String>()
    var jumps = 0
    while (pos < dnsPayload.size && jumps < 32) {
      val len = dnsPayload[pos].toInt() and 0xFF
      if (len == 0) break
      if ((len and 0xC0) != 0) break
      pos++
      if (pos + len > dnsPayload.size) return null
      labels += String(dnsPayload, pos, len, Charsets.US_ASCII)
      pos += len
      jumps++
    }
    return if (labels.isEmpty()) null else labels.joinToString(".")
  }

  fun extractHttpHost(packet: ByteArray, offset: Int, length: Int): String? {
    if (length <= 0 || offset + length > packet.size) return null
    val text = String(packet, offset, length.coerceAtMost(2048), Charsets.US_ASCII)
    val match = Regex("""(?im)^Host:\s*([^\r\n:]+)""").find(text) ?: return null
    return match.groupValues[1].trim().ifBlank { null }
  }

  fun extractTlsSni(
    payload: ByteArray,
    offset: Int = 0,
    length: Int = payload.size - offset,
  ): String? {
    if (length < 43 || offset + length > payload.size) return null
    val end = offset + length
    var p = offset
    if ((payload[p].toInt() and 0xFF) != 0x16) return null
    p += 5
    if (p >= end || (payload[p].toInt() and 0xFF) != 0x01) return null
    p += 4 + 2 + 32
    if (p >= end) return null
    val sessionIdLen = payload[p].toInt() and 0xFF
    p += 1 + sessionIdLen
    if (p + 2 > end) return null
    val cipherLen = readU16(payload, p)
    p += 2 + cipherLen
    if (p >= end) return null
    val compLen = payload[p].toInt() and 0xFF
    p += 1 + compLen
    if (p + 2 > end) return null
    val extTotalLen = readU16(payload, p)
    p += 2
    val extEnd = (p + extTotalLen).coerceAtMost(end)
    while (p + 4 <= extEnd) {
      val extType = readU16(payload, p)
      val extLen = readU16(payload, p + 2)
      p += 4
      if (p + extLen > extEnd) break
      if (extType == 0x0000 && extLen >= 5) {
        val listLen = readU16(payload, p)
        var s = p + 2
        val listEnd = (s + listLen).coerceAtMost(p + extLen)
        while (s + 3 <= listEnd) {
          val nameType = payload[s].toInt() and 0xFF
          val nameLen = readU16(payload, s + 1)
          s += 3
          if (s + nameLen > listEnd) break
          if (nameType == 0) {
            return String(payload, s, nameLen, Charsets.US_ASCII)
          }
          s += nameLen
        }
      }
      p += extLen
    }
    return null
  }

  private fun writeIpv4Header(
    pkt: ByteArray,
    totalLen: Int,
    proto: Int,
    srcIp: Int,
    dstIp: Int,
  ) {
    pkt[0] = 0x45
    pkt[1] = 0x00
    writeU16(pkt, 2, totalLen)
    writeU16(pkt, 4, 0)
    writeU16(pkt, 6, 0x4000)
    pkt[8] = 64
    pkt[9] = proto.toByte()
    writeU16(pkt, 10, 0)
    writeI32(pkt, 12, srcIp)
    writeI32(pkt, 16, dstIp)
    val ipChecksum = onesComplementSum(pkt, 0, 20)
    writeU16(pkt, 10, ipChecksum)
  }

  private fun computeTransportChecksum(
    srcIp: Int,
    dstIp: Int,
    proto: Int,
    pkt: ByteArray,
    offset: Int,
    length: Int,
  ): Int {
    var sum = 0L
    sum += ((srcIp ushr 16) and 0xFFFF).toLong()
    sum += (srcIp and 0xFFFF).toLong()
    sum += ((dstIp ushr 16) and 0xFFFF).toLong()
    sum += (dstIp and 0xFFFF).toLong()
    sum += (proto and 0xFF).toLong()
    sum += length.toLong()
    sum += sumBytes(pkt, offset, length)
    while ((sum ushr 16) != 0L) {
      sum = (sum and 0xFFFFL) + (sum ushr 16)
    }
    return sum.inv().toInt() and 0xFFFF
  }

  private fun onesComplementSum(buf: ByteArray, offset: Int, length: Int): Int {
    var sum = sumBytes(buf, offset, length)
    while ((sum ushr 16) != 0L) {
      sum = (sum and 0xFFFFL) + (sum ushr 16)
    }
    return sum.inv().toInt() and 0xFFFF
  }

  private fun sumBytes(buf: ByteArray, offset: Int, length: Int): Long {
    var sum = 0L
    var i = offset
    val end = offset + length
    while (i + 1 < end) {
      val word = ((buf[i].toInt() and 0xFF) shl 8) or (buf[i + 1].toInt() and 0xFF)
      sum += word.toLong()
      i += 2
    }
    if (i < end) {
      sum += ((buf[i].toInt() and 0xFF) shl 8).toLong()
    }
    return sum
  }

  private fun readU16(buf: ByteArray, off: Int): Int =
    ((buf[off].toInt() and 0xFF) shl 8) or (buf[off + 1].toInt() and 0xFF)

  private fun readI32(buf: ByteArray, off: Int): Int =
    ((buf[off].toInt() and 0xFF) shl 24) or
      ((buf[off + 1].toInt() and 0xFF) shl 16) or
      ((buf[off + 2].toInt() and 0xFF) shl 8) or
      (buf[off + 3].toInt() and 0xFF)

  private fun readU32(buf: ByteArray, off: Int): Long =
    readI32(buf, off).toLong() and 0xFFFFFFFFL

  private fun writeU16(buf: ByteArray, off: Int, value: Int) {
    buf[off] = ((value ushr 8) and 0xFF).toByte()
    buf[off + 1] = (value and 0xFF).toByte()
  }

  private fun writeI32(buf: ByteArray, off: Int, value: Int) {
    buf[off] = ((value ushr 24) and 0xFF).toByte()
    buf[off + 1] = ((value ushr 16) and 0xFF).toByte()
    buf[off + 2] = ((value ushr 8) and 0xFF).toByte()
    buf[off + 3] = (value and 0xFF).toByte()
  }

  private fun writeU32(buf: ByteArray, off: Int, value: Long) {
    writeI32(buf, off, value.toInt())
  }
}
