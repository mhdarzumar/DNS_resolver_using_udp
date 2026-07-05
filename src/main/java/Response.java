import java.util.*;

public class Response{
	DNSHeader DNSHeader;
	List<Questions> questionsList;
	List<ResponseIp> responseIpList;
	Response(DNSHeader dnsHeader, List<Questions> questionsList,List<ResponseIp> responseIpList){
		this.DNSHeader = dnsHeader;
		this.questionsList = questionsList;
		this.responseIpList = responseIpList;
	}
}
