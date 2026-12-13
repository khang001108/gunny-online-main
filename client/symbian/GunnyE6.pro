TEMPLATE = app
TARGET = GunnyE6Native
QT += core gui opengl network
CONFIG += warn_on release exceptions
CONFIG -= debug debug_and_release
isEmpty(GUNNY_GENERATED_DIR): GUNNY_GENERATED_DIR = $$PWD/../build/symbian
INCLUDEPATH += $$PWD/core $$PWD/src $$GUNNY_GENERATED_DIR
SOURCES += $$PWD/src/main.cpp $$PWD/src/native_view.cpp $$PWD/src/battle_lab.cpp
HEADERS += $$PWD/src/native_view.h $$PWD/src/battle_lab.h $$PWD/core/native_core.h $$PWD/core/battle_core.h
symbian {
    TARGET.UID3 = 0xE1247923
    TARGET.CAPABILITY = NetworkServices ReadUserData WriteUserData
    TARGET.EPOCHEAPSIZE = 0x100000 0x2000000
    TARGET.EPOCSTACKSIZE = 0x40000
    CONFIG += qtapplication
    vendorinfo = ":\"Gunny E6 experimental\"" "%{\"Gunny E6 experimental\"}"
    my_deployment.pkg_prerules += vendorinfo
    DEPLOYMENT += my_deployment
}
