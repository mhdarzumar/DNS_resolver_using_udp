import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class server {
	private static final Map<String, CacheEntry> CACHE = new HashMap<>();

	public static void main(String[] args) {
		try {
			StartUDPServer();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void StartUDPServer() throws IOException {
		DatagramSocket serverSocket = new DatagramSocket(3000);
		System.out.println("Server Started :)");

		while (true) {
			byte[] buffer = new byte[1500];
			DatagramPacket receiverPkt = new DatagramPacket(buffer, buffer.length);
			serverSocket.receive(receiverPkt);

			ByteParser parser = new ByteParser(buffer);
			DNSHeader dnsHeaderReceived = parser.readHeader();
			short questionsLength = dnsHeaderReceived.questionCount;
			InetAddress senderAddress = receiverPkt.getAddress();
			int clientPort = receiverPkt.getPort();

			System.out.println("transactions ID :: " + dnsHeaderReceived.transactionId);
			System.out.println("address: " + senderAddress.getHostAddress() + " port: " + clientPort);

			List<Questions> questionsList = new ArrayList<>();
			List<ResponseIp> responseIpList = new ArrayList<>();

			for (int i = 0; i < questionsLength; i++) {
				Questions question = parser.readQuestions();
				questionsList.add(question);
				System.out.println("domain: " + question.domain + " type: " + question.qtype + " class: " + question.qclass);

				ResponseIp responseIp = resolveWithGoogleDns(dnsHeaderReceived.transactionId, question);
				responseIpList.add(responseIp);

				if (responseIp.type == 0) {
					String message = new String(responseIp.RDATA, 0, responseIp.RDLENGTH);
					System.out.println("Message sent to client " + message);
				} else {
					InetAddress resolvedIp = InetAddress.getByAddress(responseIp.RDATA);
					System.out.println("Message sent to client " + resolvedIp.getHostAddress());
				}
			}

			byte[] byteToSend = new byte[1500];
			ByteWritter writer = new ByteWritter(byteToSend);
			DNSHeader dnsHeaderToSend = new DNSHeader(
				dnsHeaderReceived.transactionId,
				(short) 0x8180,
				(short) questionsList.size(),
				(short) responseIpList.size(),
				(short) 0,
				(short) 0
			);
			writer.writeResponse(dnsHeaderToSend, questionsList, responseIpList);

			DatagramPacket ackPkt = new DatagramPacket(byteToSend, writer.off, senderAddress, clientPort);
			serverSocket.send(ackPkt);
		}
	}

	private static ResponseIp resolveWithGoogleDns(short transactionId, Questions question) {
		String cacheKey = buildCacheKey(question);
		ResponseIp cachedResponse = getCachedResponse(cacheKey);
		if (cachedResponse != null) {
			System.out.println("Cache hit for " + question.domain);
			return cachedResponse;
		}

		try (DatagramSocket dnsSocket = new DatagramSocket()) {
			dnsSocket.setSoTimeout(3000);

			byte[] queryBytes = buildDnsQuery(transactionId, question);
			DatagramPacket forwardPacket = new DatagramPacket(
				queryBytes,
				queryBytes.length,
				InetAddress.getByName("8.8.8.8"),
				53
			);
			dnsSocket.send(forwardPacket);

			byte[] responseBuffer = new byte[1500];
			DatagramPacket dnsReply = new DatagramPacket(responseBuffer, responseBuffer.length);
			dnsSocket.receive(dnsReply);

			ResponseIp responseIp = parseDnsAnswer(responseBuffer, dnsReply.getLength(), question);
			putCachedResponse(cacheKey, responseIp);
			return responseIp;
		} catch (SocketTimeoutException e) {
			return buildTextResponse("dns timeout", question);
		} catch (IOException e) {
			return buildTextResponse("dns lookup failed", question);
		}
	}

	private static byte[] buildDnsQuery(short transactionId, Questions question) {
		byte[] queryBytes = new byte[512];
		ByteWritter writer = new ByteWritter(queryBytes);
		writer.writeHeader(new DNSHeader(
			transactionId,
			(short) 0x0100,
			(short) 1,
			(short) 0,
			(short) 0,
			(short) 0
		));
		writer.writeQuestions(question);
		return Arrays.copyOf(queryBytes, writer.off);
	}

	private static ResponseIp parseDnsAnswer(byte[] response, int length, Questions question) {
		if (length < 12) {
			return buildTextResponse("invalid dns reply", question);
		}

		int questionCount = readUnsignedShort(response, 4);
		int answerCount = readUnsignedShort(response, 6);
		int flags = readUnsignedShort(response, 2);
		int responseCode = flags & 0x000F;
		int offset = 12;

		for (int i = 0; i < questionCount; i++) {
			offset = skipDnsName(response, offset, length);
			if (offset < 0 || offset + 4 > length) {
				return buildTextResponse("invalid dns question", question);
			}
			offset += 4;
		}

		for (int i = 0; i < answerCount; i++) {
			offset = skipDnsName(response, offset, length);
			if (offset < 0 || offset + 10 > length) {
				return buildTextResponse("invalid dns answer", question);
			}

			short type = (short) readUnsignedShort(response, offset);
			offset += 2;
			short rclass = (short) readUnsignedShort(response, offset);
			offset += 2;
			int ttl = readInt(response, offset);
			offset += 4;
			int rdLength = readUnsignedShort(response, offset);
			offset += 2;

			if (offset + rdLength > length) {
				return buildTextResponse("invalid dns data", question);
			}

			if ((type == 1 || type == 28) && rclass == 1) {
				byte[] rData = Arrays.copyOfRange(response, offset, offset + rdLength);
				return new ResponseIp((short) 0, type, rclass, ttl, (short) rdLength, rData);
			}

			offset += rdLength;
		}

		if (responseCode == 3) {
			return buildTextResponse("domain not found", question);
		}
		if (answerCount == 0) {
			return buildTextResponse("no ip found", question);
		}
		return buildTextResponse("record type not supported", question);
	}

	private static ResponseIp buildTextResponse(String message, Questions question) {
		byte[] messageBytes = message.getBytes();
		return new ResponseIp((short) 0, (short) 0, question.qclass, 0, (short) messageBytes.length, messageBytes);
	}

	private static String buildCacheKey(Questions question) {
		return question.domain + "|" + question.qtype + "|" + question.qclass;
	}

	private static ResponseIp getCachedResponse(String cacheKey) {
		CacheEntry cacheEntry = CACHE.get(cacheKey);
		if (cacheEntry == null) {
			return null;
		}

		long remainingMillis = cacheEntry.expiresAtMillis - System.currentTimeMillis();
		if (remainingMillis <= 0) {
			CACHE.remove(cacheKey);
			return null;
		}

		int remainingTtlSeconds = (int) Math.max(1, remainingMillis / 1000);
		return new ResponseIp(
			cacheEntry.responseIp.name,
			cacheEntry.responseIp.type,
			cacheEntry.responseIp.rclass,
			remainingTtlSeconds,
			cacheEntry.responseIp.RDLENGTH,
			Arrays.copyOf(cacheEntry.responseIp.RDATA, cacheEntry.responseIp.RDATA.length)
		);
	}

	private static void putCachedResponse(String cacheKey, ResponseIp responseIp) {
		if (responseIp.type == 0 || responseIp.TTL <= 0) {
			return;
		}

		long expiresAtMillis = System.currentTimeMillis() + (responseIp.TTL * 1000L);
		ResponseIp cachedCopy = new ResponseIp(
			responseIp.name,
			responseIp.type,
			responseIp.rclass,
			responseIp.TTL,
			responseIp.RDLENGTH,
			Arrays.copyOf(responseIp.RDATA, responseIp.RDATA.length)
		);
		CACHE.put(cacheKey, new CacheEntry(cachedCopy, expiresAtMillis));
	}

	private static int skipDnsName(byte[] data, int offset, int length) {
		while (offset < length) {
			int value = data[offset] & 0xFF;
			if (value == 0) {
				return offset + 1;
			}
			if ((value & 0xC0) == 0xC0) {
				if (offset + 1 >= length) {
					return -1;
				}
				return offset + 2;
			}
			offset++;
			if (offset + value > length) {
				return -1;
			}
			offset += value;
		}
		return -1;
	}

	private static int readUnsignedShort(byte[] data, int offset) {
		return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
	}

	private static int readInt(byte[] data, int offset) {
		return ((data[offset] & 0xFF) << 24)
			| ((data[offset + 1] & 0xFF) << 16)
			| ((data[offset + 2] & 0xFF) << 8)
			| (data[offset + 3] & 0xFF);
	}
}
