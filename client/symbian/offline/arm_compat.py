"""Reject ARM images which cannot start with the S60 FP2 C++ runtime."""
import re
import struct


def check_fp2_imports(import_dump, required=True):
    block = re.search(r'\d+ imports from drtaeabi[^\n]*\n(.*?)(?=\n\s*\d+ imports from|\Z)', import_dump, re.S | re.I)
    if not block:
        if required:raise ValueError('Missing ARM runtime import table')
        return
    ordinals = {int(n) for n in re.findall(r'^\s+(\d+)(?:\s|$)', block[1], re.M)}
    if ordinals & {222, 223}:
        raise ValueError('S60 FP2 cannot import divide ordinals 222/223; use the divmod adapter')


def check_fp2_stack(import_dump):
    stack=re.search(r'^Stack Size:\s*([0-9a-fA-F]+)',import_dump,re.M)
    if not stack or not 0<int(stack[1],16)<=0x14000:
        raise ValueError('S60 FP2 process stack exceeds 80 KiB (loader KErrTooBig/-40)')


def check_fp2(import_dump, elf):
    check_fp2_stack(import_dump)
    check_fp2_imports(import_dump)
    if elf[:7] != b'\x7fELF\x01\x01\x01':
        raise ValueError('Expected little-endian ELF32 symbols for ARM validation')
    if struct.unpack_from('<H', elf, 18)[0] != 40:
        raise ValueError('Expected ARM ELF symbols')
    offset = struct.unpack_from('<I', elf, 32)[0]
    size, count = struct.unpack_from('<HH', elf, 46)
    if size < 40 or offset + size * count > len(elf):
        raise ValueError('Truncated ELF section table')
    sections = [struct.unpack_from('<10I', elf, offset + size * i) for i in range(count)]
    code = [(s[3], s[3] + s[5]) for s in sections if s[2] & 4]
    constructors = [s for s in sections if s[1] == 14]  # SHT_INIT_ARRAY
    if not constructors:
        raise ValueError('Missing C++ constructor section')
    for section in constructors:
        start, length = section[4:6]
        if length % 4 or start + length > len(elf):
            raise ValueError('Truncated C++ constructor section')
        for (address,) in struct.iter_unpack('<I', elf[start:start + length]):
            if not any(lo <= (address & ~1) < hi for lo, hi in code):
                raise ValueError('S60 FP2 constructors must be absolute (--target1-abs), not relative')
