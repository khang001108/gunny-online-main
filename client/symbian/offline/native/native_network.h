#ifndef GUNNY_NATIVE_NETWORK_H
#define GUNNY_NATIVE_NETWORK_H
#include <QtCore/QString>
int gunnyNetwork(int op,const int* args,int count,signed char* bytes,int length,const QString& endpoint);
QString gunnyNetworkError();
void gunnyNetworkCloseAll();
#endif
