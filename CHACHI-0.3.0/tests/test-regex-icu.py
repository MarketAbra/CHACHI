#!/usr/bin/env python3
"""Verify production patterns in host ICU4C, not in Android or its Java wrapper."""
import ctypes as c
import ctypes.util
import re
import sys

libname = ctypes.util.find_library('icui18n')
if not libname:
    raise SystemExit('Se necesita ICU4C solo para esta prueba de host.')
lib = c.CDLL(libname)
major = re.search(r'\.so\.(\d+)', libname)

def bind(name, args, ret):
    for symbol in (name, f'{name}_{major[1]}' if major else name):
        try:
            f = getattr(lib, symbol)
            f.argtypes, f.restype = args, ret
            return f
        except AttributeError:
            continue
    raise AttributeError(name)

u16 = c.POINTER(c.c_uint16)
status = c.POINTER(c.c_int32)
open_regex = bind('uregex_open', [u16, c.c_int32, c.c_uint32, c.c_void_p, status], c.c_void_p)
set_text = bind('uregex_setText', [c.c_void_p, u16, c.c_int32, status], None)
matches = bind('uregex_matches', [c.c_void_p, c.c_int32, status], c.c_int8)
close_regex = bind('uregex_close', [c.c_void_p], None)

def utf16(s):
    b = s.encode('utf-16-le' if sys.byteorder == 'little' else 'utf-16-be')
    return (c.c_uint16 * (len(b) // 2)).from_buffer_copy(b)

cases = {
    'APPOINT': [('MAÑANA TENDRÉ UNA REUNIÓN', True), ('Tengo\u00a0una cita', True),
                ('Tengo una reunióncita', False), ('La reunión es mañana', False)],
    'EVENT': [('Mañana es el ONOMÁSTICO de Paz', True), ('Es\u00a0el cumpleaños de Paz', True),
              ('Mañana es el cumpleañosfalso', False), ('El cumpleaños', False)],
}
tested = set()
compiled = count = 0
for line in sys.stdin:
    name, expression = line.rstrip('\n').split('\t', 1)
    buffer = utf16(expression)
    error = c.c_int32()
    r = open_regex(buffer, len(buffer), 0, None, c.byref(error))
    assert r and error.value <= 0, (name, error.value)
    compiled += 1
    try:
        for sample, expected in cases.get(name, []):
            text = utf16(sample)
            error.value = 0
            set_text(r, text, len(text), c.byref(error))
            assert error.value <= 0, (name, error.value)
            found = matches(r, 0, c.byref(error))
            assert error.value <= 0 and bool(found) == expected, (name, sample, found, error.value)
            count += 1
        tested.add(name)
    finally:
        close_regex(r)
assert cases.keys() <= tested and compiled >= 2 and count == 8
print(f'ICU4C de host ({libname}): {compiled} patrones compilados y {count} casos aprobados.')
