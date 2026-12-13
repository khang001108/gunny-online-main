#ifndef GUNNY_PLATFORM_CLOCK_H
#define GUNNY_PLATFORM_CLOCK_H
#include <QtCore/QtGlobal>
#ifdef Q_OS_SYMBIAN
#include "symbian_clock.h"
#include "symbian_timer.h"
typedef NativeClock PlatformClock;typedef NativeClock PlatformElapsedClock;typedef NativeFrameTimer PlatformTimer;
#else
#include <QtCore/QTime>
#include <QtCore/QElapsedTimer>
#include <QtCore/QTimer>
typedef QTime PlatformClock;typedef QElapsedTimer PlatformElapsedClock;typedef QTimer PlatformTimer;
#endif
#endif
