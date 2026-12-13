#ifndef GUNNY_SYMBIAN_TCP_H
#define GUNNY_SYMBIAN_TCP_H
// AOT workers call these blocking APIs; the GUI thread never waits for TCP.
// Request cancellation and deadlines are implemented by the Symbian socket server.
#ifdef __SYMBIAN32__
int gunnyTcpOpen(const unsigned short* host,int length,int port,int timeoutMs);
int gunnyTcpCall(int op,const int* args,int count,signed char* bytes,int size);
int gunnyTcpError();
void gunnyTcpCloseAll();
#endif
#endif
