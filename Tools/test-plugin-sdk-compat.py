"""Desktop self-check for the SDK modules ported from exteraGram (java/TLRPC are stubbed)."""
import ast, os, sys, tempfile, types
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "sdk_pysrc"))


# Elyx evaluates these decorators during SDK startup, before any plugin loads.
root = Path(__file__).resolve().parents[1]
engine = ast.parse((root / "sdk_pysrc/elyxcore/_plugin_engine.py").read_text(encoding="utf-8"))
controller = (root / "TMessagesProj/src/plugin/java/com/exteragram/messenger/plugins/PluginsController.java").read_text(encoding="utf-8")
for method in ("executeUpdateHook", "executeUpdatesHook"):
    hook = next(n for n in ast.walk(engine) if isinstance(n, ast.FunctionDef) and n.name == method)
    override = next(d for d in hook.decorator_list if isinstance(d, ast.Call) and ast.unparse(d.func) == "joverride")
    args = next(k.value for k in override.keywords if k.arg == "arg_types")
    update_type = ast.unparse(args.elts[2])
    assert f"import org.telegram.tlgen.{update_type};" in controller, update_type
    assert f"{method}(String hookName, int account, {update_type} " in controller, method


class TLRPC:
    def __getattr__(self, name):
        cls = type(name, (), {})
        setattr(TLRPC, name, cls)
        return cls


class JField:
    accessible = False
    def setAccessible(self, v): self.accessible = v


class JClass:
    def __init__(self, name, fields=(), parent=None):
        self.name, self.fields, self.parent = name, {f: JField() for f in fields}, parent
    def getDeclaredField(self, n): return self.fields[n]
    def getSuperclass(self): return self.parent
    def getName(self): return self.name


java = types.ModuleType("java")
java.jclass = lambda name: type(name, (), {})
java.jarray = lambda t: list
android = types.ModuleType("android_utils")
android.log = lambda *a: None
tgnet = types.ModuleType("org.telegram.tgnet")
tgnet.TLRPC = TLRPC()
sys.modules.update({"java": java, "android_utils": android, "org": types.ModuleType("org"),
                    "org.telegram": types.ModuleType("org.telegram"), "org.telegram.tgnet": tgnet})

from extera_utils.text_formatting import parse_text, HTML
from extera_utils.metadata_parser import get_metadata
import hook_utils

kind = lambda r: [(type(e).__name__[len("TL_messageEntity"):], e.offset, e.length) for e in r["entities"]]
r = parse_text("😀 <b>hi</b> &lt;ok&gt;")
assert r["message"] == "😀 hi <ok>" and kind(r) == [("Bold", 3, 2)], r  # UTF-16 offsets
r = parse_text("*a* `b` [c](https://x)", parse_mode="markdown", is_caption=True)
assert r["caption"] == "a b c" and kind(r) == [("Bold", 0, 1), ("Code", 2, 1), ("TextUrl", 4, 1)], r
assert HTML.unparse("hi", [e for e in parse_text("<i>hi</i>")["entities"]]) == "<i>hi</i>"

with tempfile.TemporaryDirectory() as d:
    p = os.path.join(d, "p.plugin")
    Path(p).write_text('__id__ = "x"\n__name__ = (\n    "X"\n)\n__requirements__ = ["a", "b"]\n'
                       '__min_version__ = "12.0"\ndef f[T](x): pass\n', encoding="utf-8")
    # metadata must survive syntax this Python cannot compile further down
    assert get_metadata(p) == {"id": "x", "name": "X", "requirements": "a,b", "app_version": ">=12.0"}

for name in ("java_class", "get_method", "get_constructor", "get_private_field"):
    assert hasattr(hook_utils, name), name
print("OK")
