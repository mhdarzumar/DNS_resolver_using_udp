# DNS Resolver Project Notes

## 1. Project Overview

This project is a learning-oriented DNS resolver built in Java using UDP
sockets. The goal was not to clone a production DNS server but to
understand how DNS packets are represented in binary and how they are
transmitted over the network.

### Completed stages

-   ✅ UDP client/server communication
-   ✅ Custom binary packet serialization (`ByteWritter`)
-   ✅ Custom binary packet parsing (`ByteParser`)
-   ✅ DNS-style domain encoding (`google.com -> 06 google 03 com 00`)
-   ✅ DNS Header
-   ✅ DNS Question
-   ✅ DNS Response packet
-   ✅ Forwarding queries to a real DNS server (8.8.8.8)
-   ✅ Simple TTL cache using a HashMap

------------------------------------------------------------------------

## Architecture

Client ↓ Build DNS packet ↓ UDP ↓ Server ↓ Parse packet ↓ (Optional)
Cache lookup ↓ Forward to 8.8.8.8 ↓ Parse response ↓ Build your own
response packet ↓ UDP ↓ Client parses response

------------------------------------------------------------------------

## ByteWritter / ByteParser

These classes convert Java objects to bytes and bytes back to Java
objects.

Serialization: Object -\> byte\[\]

Deserialization: byte\[\] -\> Object

------------------------------------------------------------------------

## Why writeInt/readInt work

An int has 32 bits.

Example:

0x12345678

Bytes:

12 34 56 78

writeInt stores them one byte at a time:

(sh \>\> 24) (sh \>\> 16) (sh \>\> 8) (sh)

readInt reconstructs the value by shifting every byte back to its
original position and OR-ing them together.

Masking with & 0xFF prevents sign extension.

------------------------------------------------------------------------

## DNS Domain Encoding

google.com

becomes

06 google 03 com 00

Every label is preceded by a one-byte length.

The terminating 0 means "end of domain".

A single label cannot exceed 63 bytes.

------------------------------------------------------------------------

## DNS Header

12 bytes total

Transaction ID Flags Question Count Answer Count Authority Count
Additional Count

------------------------------------------------------------------------

## Flags

Flags are a single 16-bit integer.

Different bits represent different meanings.

15 QR 14-11 Opcode 10 AA 9 TC 8 RD 7 RA 6-4 Reserved 3-0 Response Code

To extract the response code:

flags & 0x000F

Masking keeps only the last four bits.

------------------------------------------------------------------------

## Hex

0x1234

means hexadecimal.

0x12 = one byte

0x34 = one byte

Together:

0x1234

Binary:

00010010 00110100

Decimal:

4660

------------------------------------------------------------------------

## TYPE

TYPE tells the receiver what RDATA contains.

1 -\> IPv4 (A)

28 -\> IPv6 (AAAA)

5 -\> CNAME

15 -\> MX

The same RDATA bytes mean different things depending on TYPE.

------------------------------------------------------------------------

## CLASS

Almost always:

1 = IN (Internet)

For almost every Internet DNS query:

TYPE = A CLASS = IN

------------------------------------------------------------------------

## Response Record

NAME

TYPE

CLASS

TTL

RDLENGTH

RDATA

TTL tells how long a record may be cached.

RDLENGTH tells how many bytes are stored inside RDATA.

------------------------------------------------------------------------

## Things I struggled with

### Bit shifting

Think in bytes instead of decimal numbers.

### Hexadecimal

Two hex digits = one byte.

### writeInt/readInt

Writing splits an integer into bytes.

Reading joins bytes back into an integer.

### Domain encoding

Each label has its own length.

The final zero ends the name.

### split(".")

"." is a regular-expression wildcard.

To split on a literal dot use:

split("\\\\.")

### Why & 0xFF?

Java bytes are signed.

& 0xFF converts them to unsigned values (0-255).

### Transaction ID

It lets a client match a response with the correct request.

### TYPE vs CLASS

TYPE = what data is stored.

CLASS = which namespace (almost always Internet).

------------------------------------------------------------------------

## Future Improvements

-   Support AAAA records
-   Support MX records
-   Proper DNS name compression
-   Better TTL cache
-   Multiple concurrent clients
-   Recursive resolver
-   TCP fallback
-   Production-grade parser

------------------------------------------------------------------------

## Biggest Takeaway

The most valuable part of this project is understanding how high-level
objects become raw bytes on the network and how protocols are
reconstructed from those bytes. That knowledge transfers directly to
HTTP, TLS, QUIC, databases, RPC frameworks and many other networked
systems.
