class ResponseIp{
	short name;
	short type;
	short rclass;
	int TTL;
	short RDLENGTH;
	byte[] RDATA;

	public ResponseIp(short name, short type, short rclass, int TTL, short RDLENGTH, byte[] RDATA)
	{
		this.name = name;
		this.type = type;
		this.rclass = rclass;
		this.TTL = TTL;
		this.RDLENGTH = RDLENGTH;
		this.RDATA = RDATA;
	}
}