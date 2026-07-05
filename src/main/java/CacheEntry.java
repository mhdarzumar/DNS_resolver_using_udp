public  class CacheEntry {
	ResponseIp responseIp;
	long expiresAtMillis;

	CacheEntry(ResponseIp responseIp, long expiresAtMillis) {
		this.responseIp = responseIp;
		this.expiresAtMillis = expiresAtMillis;
	}
}