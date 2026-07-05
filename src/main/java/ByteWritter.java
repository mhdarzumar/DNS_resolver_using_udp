import java.util.*;

public class ByteWritter
{
	byte[] data;
	int off = 0;

	ByteWritter(byte[] data){
		this.data = data;
	}


	short writeShort(short sh){
		data[off++] = (byte) (sh >> 8);
		data[off++] = (byte) sh;
		return sh;
	}

	int writeInt(int sh){
		data[off++] = (byte) (sh >> 24);
		data[off++] = (byte) (sh >> 16);
		data[off++] = (byte) (sh >> 8);
		data[off++] = (byte) sh;
		return sh;
	}

	void writeString(String s,boolean useShort){
		byte[] strToByte = s.getBytes();
		if(useShort){
			writeShort((short) strToByte.length);
		}
		else{
			data[off++] = (byte) strToByte.length;
		}
		for(int i=0;i<strToByte.length;i++){
			data[off++] = strToByte[i];
		}
	}

	void writeDomain(String s){
		String[] str = s.split("\\.");
		for(String s1:str){
			writeString(s1, false);
		}
		data[off++] = (byte) 0;
	}



	void writeQuestions(Questions q){
		writeDomain(q.domain);
		writeShort(q.qtype);
		writeShort(q.qclass);
	}

	void writeHeader(DNSHeader header){
		writeShort(header.transactionId);
		writeShort(header.flags);
		writeShort(header.questionCount);
		writeShort(header.answerCount);
		writeShort(header.authorityCount);
		writeShort(header.additionalCount);
	}
	void writeResponseIP(ResponseIp responseIp){
		writeShort(responseIp.name);
		writeShort(responseIp.type);
		writeShort(responseIp.rclass);
		writeInt(responseIp.TTL);
		writeShort(responseIp.RDLENGTH);
		byte[] RdData = responseIp.RDATA;
		for(int i=0;i<RdData.length;i++){
			data[off++] = RdData[i];
		}
	}

	void writeResponse(DNSHeader header,List<Questions> questionsList, List<ResponseIp> responseIpList){
		writeHeader(header);
		for(Questions Q:questionsList){
			writeQuestions(Q);
		}
		for(ResponseIp responseIp:responseIpList){
			writeResponseIP(responseIp);
		}
	}

}