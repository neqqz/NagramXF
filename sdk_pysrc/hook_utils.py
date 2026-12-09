"""hook_utils — Java reflection helpers.

Pure-Java reflection wrappers used by plugins for Xposed-style access to
non-public members.  Every function is defensive: any failure yields ``None``
or ``False`` instead of raising.
"""
from __future__ import annotations

import traceback
from typing import Any, Optional

from java import jarray  # re-exported for plugins that import it from here
from java import jclass
from android_utils import log


JavaClass = type(jclass("java.lang.Object"))
JavaObject = jclass("java.lang.Object")
_JavaLangClass = jclass("java.lang.Class")


def find_class(class_name):
    """Return the Java class named *class_name*, or ``None`` if it is missing.

    The result is the class object itself, so it can be used as a
    ``dynamic_proxy`` base and reached for static members. ``java.lang.Class``
    methods (``getDeclaredField`` and friends) are available through
    ``getClass()``.
    """
    if not class_name:
        return None
    try:
        import time
        start = time.perf_counter()
        cls = jclass(class_name)
        elapsed = (time.perf_counter() - start) * 1000.0
        if elapsed > 50.0:
            log("find_class(%s) took %.1fms" % (class_name, elapsed))
        return cls
    except Exception:
        return None


def _as_class_object(clazz):
    """Return a ``java.lang.Class`` for a class object or a Class instance."""
    if clazz is None:
        return None
    try:
        if hasattr(clazz, "getDeclaredField"):
            return clazz
    except Exception:
        pass
    try:
        return clazz.getClass()
    except Exception:
        return None


def _find_field(clazz, field_name):
    """Walk the class hierarchy looking for a declared field."""
    clazz = _as_class_object(clazz)
    if clazz is None or not field_name:
        return None
    current = clazz
    while current is not None:
        try:
            field = current.getDeclaredField(field_name)
            if field is not None:
                return field
        except Exception:
            pass
        try:
            current = current.getSuperclass()
        except Exception:
            current = None
    return None


def get_private_field(obj, field_name):
    """Get a (possibly private) instance field value, searching the hierarchy."""
    try:
        if obj is None:
            return None
        field = _find_field(obj.getClass(), field_name)
        if field is None:
            return None
        field.setAccessible(True)
        return field.get(obj)
    except Exception:
        return None


def set_private_field(obj, field_name, new_value):
    """Set a (possibly private) instance field value. Returns success bool."""
    try:
        if obj is None:
            return False
        field = _find_field(obj.getClass(), field_name)
        if field is None:
            return False
        field.setAccessible(True)
        field.set(obj, new_value)
        return True
    except Exception:
        return False


def get_static_private_field(clazz, field_name):
    """Get a (possibly private) static field value."""
    try:
        field = _find_field(clazz, field_name)
        if field is None:
            return None
        field.setAccessible(True)
        return field.get(None)
    except Exception:
        return None


def set_static_private_field(clazz, field_name, new_value):
    """Set a (possibly private) static field value. Returns success bool."""
    try:
        field = _find_field(clazz, field_name)
        if field is None:
            return False
        field.setAccessible(True)
        field.set(None, new_value)
        return True
    except Exception:
        return False


# java_class .. get_field are from the exteraGram plugins SDK, GPL-3.0-or-later, Copyright @exteraGram
def _java_lang_class(clazz: Any) -> Optional[Any]:
    if isinstance(clazz, JavaClass):
        return clazz.getClass()
    if isinstance(clazz, _JavaLangClass):
        return clazz
    return None


_PRIMITIVE_BOXES = {
    "boolean": "java.lang.Boolean", "byte": "java.lang.Byte", "char": "java.lang.Character",
    "short": "java.lang.Short", "int": "java.lang.Integer", "long": "java.lang.Long",
    "float": "java.lang.Float", "double": "java.lang.Double", "void": "java.lang.Void",
}


def _class_for_name(name: str) -> Any:
    base = name.strip()
    dimensions = 0
    while base.endswith("[]"):
        base = base[:-2].rstrip()
        dimensions += 1
    if base in _PRIMITIVE_BOXES:
        java_class = jclass(_PRIMITIVE_BOXES[base]).TYPE
    else:
        loader = jclass("org.telegram.messenger.ApplicationLoader").applicationContext.getClassLoader()
        java_class = _JavaLangClass.forName(base, False, loader)
    array = jclass("java.lang.reflect.Array")
    for _ in range(dimensions):
        java_class = array.newInstance(java_class, 0).getClass()
    return java_class


def java_class(clazz: Any) -> Optional[Any]:
    """Returns the `java.lang.Class` for a class name, a `find_class(...)` result or a `Class`.

    Names may be primitive (`"int"`), arrays (`"boolean[]"`, `"[Z"`) or binary names of nested
    classes (`"org.telegram.tgnet.TLRPC$User"`). Returns None if the class cannot be found.
    """
    if isinstance(clazz, str):
        try:
            return _class_for_name(clazz)
        except Exception as e:
            log(f"Error finding class '{clazz}': {e}")
            return None
    return _java_lang_class(clazz)


def _parameter_classes(param_types) -> Optional[list]:
    classes = []
    for param_type in param_types:
        resolved = java_class(param_type)
        if resolved is None:
            return None
        classes.append(resolved)
    return classes


def get_method(clazz: Any, method_name: str, *param_types: Any) -> Optional[Any]:
    """Finds a method declared in `clazz` or its superclasses and makes it accessible.

    `clazz` and every parameter type accept anything `java_class` accepts.
    """
    owner = java_class(clazz)
    params = _parameter_classes(param_types)
    if owner is None or params is None:
        return None
    current = owner
    while current is not None:
        try:
            method = current.getDeclaredMethod(method_name, *params)
            method.setAccessible(True)
            return method
        except Exception:
            current = current.getSuperclass()
    log(f"Method {method_name}({', '.join(p.getName() for p in params)}) not found in {owner.getName()}")
    return None


def get_constructor(clazz: Any, *param_types: Any) -> Optional[Any]:
    """Finds a constructor of `clazz` and makes it accessible."""
    owner = java_class(clazz)
    params = _parameter_classes(param_types)
    if owner is None or params is None:
        return None
    try:
        constructor = owner.getDeclaredConstructor(*params)
        constructor.setAccessible(True)
        return constructor
    except Exception:
        log(f"Constructor ({', '.join(p.getName() for p in params)}) not found in {owner.getName()}")
        return None


def get_field(clazz: Any, field_name: str) -> Optional[Any]:
    """Finds a field declared in `clazz` or its superclasses and makes it accessible."""
    owner = java_class(clazz)
    if owner is None:
        return None
    field = _find_declared_field(owner, field_name)
    if field is None:
        log(f"Field '{field_name}' not found in {owner.getName()}")
        return None
    field.setAccessible(True)
    return field


def _find_declared_field(java_class: Any, field_name: str) -> Optional[Any]:
    while java_class is not None:
        try:
            return java_class.getDeclaredField(field_name)
        except Exception:
            java_class = java_class.getSuperclass()
    return None


def _is_class_object(value):
    """True when *value* is a ``java.lang.Class`` rather than an instance."""
    if value is None:
        return False
    try:
        return hasattr(value, "getDeclaredField") and hasattr(value, "isInterface")
    except Exception:
        return False


def set_field(target, field_name, new_value):
    """Write ``field_name`` on a class object (static) or an instance."""
    if _is_class_object(target):
        return set_static_private_field(target, field_name, new_value)
    return set_private_field(target, field_name, new_value)
