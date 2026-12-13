/* S60 FP2 exports divmod (135/155), but not the later divide-only
 * ordinals (222/223). Both AEABI divmod helpers return the quotient in r0
 * and the remainder in r1. Call them with the original arguments so
 * rounding, overflow and divide-by-zero behavior stays in the OS runtime.
 */
#include "gunny_profile.h"
#if defined(__arm__) && defined(__SYMBIAN32__) && GUNNY_WIDTH == 320
__attribute__((naked)) int __aeabi_idiv(int numerator, int denominator) {
    __asm__("push {r4, lr}\n\tbl __aeabi_idivmod\n\tpop {r4, pc}");
}
__attribute__((naked)) unsigned __aeabi_uidiv(unsigned numerator, unsigned denominator) {
    __asm__("push {r4, lr}\n\tbl __aeabi_uidivmod\n\tpop {r4, pc}");
}
#endif
