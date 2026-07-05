import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.util.Scanner;
import java.io.*;




public class client{
	public static void main(String[] args){
		try{
			StartUDPClint();
		}
		catch(Exception e){
			e.printStackTrace();
		}
	}
	public static void StartUDPClint() throws IOException{
		DatagramSocket clientDGSocket = new DatagramSocket();
		Scanner sc = new Scanner(System.in);

		while(true){
			System.out.println("No of Questoions :: ");
			byte[] byteToSend = new byte[100];
			ByteWritter byteWritter = new ByteWritter(byteToSend);
			short questionsLength = sc.nextShort();
			byteWritter.writeHeader(new DNSHeader(
				(short)1234,
				(short)0x0100,
				questionsLength,
				(short)0,
				(short)0,
				(short)0
			));
			sc.nextLine();

			for(short i=0;i<questionsLength;i++){
				String domain = sc.nextLine().trim();
				System.out.print("Enter type for ipv4:1 for ipv6:28 ::");
				short type = sc.nextShort();
				System.out.print("Enter objType mostly enter 1:: ");
				short objClass = sc.nextShort();
				Questions ques = new Questions(domain, type, objClass);
				byteWritter.writeQuestions(ques);
				System.out.println("Sent :: " +" domain: "+ques.domain+ " type: "+ ques.qtype +" class: "+ques.qclass);
				sc.nextLine(); // IMPORTANT FIX AGAIN
			}

			DatagramPacket DbPakcetToSend = new DatagramPacket(byteToSend, byteWritter.off, InetAddress.getByName("localhost") , 3000);
			clientDGSocket.send(DbPakcetToSend);


			byte[] byteToReceive = new byte[1500];
			DatagramPacket DbPakcetReceived = new DatagramPacket(byteToReceive , byteToReceive.length);
			clientDGSocket.receive(DbPakcetReceived);
			ByteParser byteParser = new ByteParser(byteToReceive);
			Response response = byteParser.readResponse();
			System.out.println("transactionID: "+ response.DNSHeader.transactionId);
			short answerCount = response.DNSHeader.answerCount;
			for(int i=0;i<answerCount;i++){
				Questions ques = response.questionsList.get(i);
				ResponseIp responseIp = response.responseIpList.get(i);
				if(responseIp.type == 0){
					String s = new String(responseIp.RDATA, 0, responseIp.RDLENGTH);
					System.out.println("Response Received:: "+ ques.domain +" : "+ s);
					continue;
				}
				InetAddress ip = InetAddress.getByAddress(responseIp.RDATA);
				System.out.println("Response Received:: "+ ques.domain +" : "+ ip.getHostAddress());
			}
		}
	}
}
