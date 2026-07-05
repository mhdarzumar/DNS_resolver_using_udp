import java.util.*;

public class ByteParser {

	byte[]  data;
	int off = 0;

	ByteParser(byte[] data) {
		this.data = data;
	}

	int readByte() {
		return data[off++] & 0xFF;
	}

	short readShort() {
		return (short) (((data[off++] & 0xFF) << 8) |  (data[off++] & 0xFF));
	}

	int readInt(){
		return ((data[off++] & 0xFF) << 24) |  ((data[off++] & 0xFF) << 16) | ((data[off++] & 0xFF) <<8) | (data[off++] & 0xFF);
	}

	String readString(int len) {
		String s = new String(data, off, len);
		off += len;
		return s;
	}

	String readDomain(int len){
		String result = "";
		while(len !=0 )
		{
			result += readString(len);
			len = (int) data[off++];
			if(len!=0){
				result= result+".";
			}
		}
		return result;
	}


	Questions readQuestions(){
		int len1= (int) data[off++];
		String domain = readDomain(len1);
		short qtype = readShort();
		short qclass = readShort();
		return new Questions(domain, qtype, qclass);

	}

	DNSHeader readHeader(){
		return new DNSHeader(readShort(), readShort(), readShort(), readShort(), readShort(), readShort());
	}

	ResponseIp readResponseIp(){
		short name = readShort();
		short type = readShort();
		short rclass = readShort();
		int TTl = readInt();
		short RDLENGTH = readShort();
		byte[] rData = new byte[RDLENGTH];
		for(int i=0;i<RDLENGTH;i++){
			rData[i] = data[off++];
		}
        return new ResponseIp(name, type, rclass, TTl , RDLENGTH, rData);
	}


	Response readResponse(){
		DNSHeader header = readHeader();
		short questionCount = header.questionCount;
		List<Questions> responseQuestions = new ArrayList<Questions>();
		for(int i=0;i<questionCount;i++){
			responseQuestions.add(readQuestions());
		}
		List<ResponseIp> responseIpList = new ArrayList<ResponseIp>();
		short answerCount = header.answerCount;
		for(int i=0;i<answerCount;i++){
			responseIpList.add(readResponseIp());
		}
		return new Response(header, responseQuestions,responseIpList);
	}

}