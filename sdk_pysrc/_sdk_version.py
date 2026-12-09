"""_sdk_version — SDK version bootstrap.

Exposes the values the Java host (``PythonPluginsEngine``) reads:

  - ``__start__()``  -> must return a truthy value
  - ``__version__``  -> SDK version string
  - ``__beta__``     -> boolean beta flag
"""
from __future__ import annotations

import traceback


__version__ = "1.4.9.13"
__beta__ = False

version_str = __version__
version = tuple(int(part) for part in __version__.split(".") if part.isdigit())
beta = __beta__


class X:
    """Version info holder; upstream modules compare BUILD_VERSION with an int."""
    BUILD_VERSION = 2 ** 31 - 1  # shortcut: fork has no upstream build number, so every version gate passes


class SafeModeImporter:
    """No-op safe-mode import hook."""

    IS_OLD_VERSION = False
    I = False
    E = False
    INSTANCE = None

    def find_spec(self, fullname, path=None, target=None):
        return None

    def c(self):
        return None


Z = SafeModeImporter.INSTANCE = SafeModeImporter()


def _call_account_hook(account, plugin, method, *args):
    """Java host entry: run a plugin hook inside the account scope of client_utils."""
    from client_utils import account_scope
    with account_scope(account if account >= 0 else None):
        return getattr(plugin, method)(*args)


def check_safemode():
    return False


def setup_hooks():
    pass


def _remove_safe_mode_importers():
    pass


def _is_safe_mode_importer_entry(entry):
    return False


def _set_elyx_state(state):
    from java.lang import System
    System.setProperty("elyx.state", state)


def _report_elyx_failure(error):
    details = traceback.format_exc()
    print(details)
    _set_elyx_state(f"failed, sdk {__version__}:\n{details}")
    try:
        from android.widget import Toast
        from org.telegram.messenger import AndroidUtilities, ApplicationLoader, FileLog
        from android_utils import R
        FileLog.e("Elyx engine failed to start:\n" + details)
        AndroidUtilities.runOnUIThread(R(lambda: Toast.makeText(
            ApplicationLoader.applicationContext, f"Elyx: {error}", Toast.LENGTH_LONG).show()))
    except Exception:
        traceback.print_exc()


def __start__():
    """Return a truthy value to mark the SDK as initialized."""
    try:
        import sys
        _set_elyx_state(f"starting, sdk {__version__}")
        import elyxcore
        sys.modules.setdefault("elyx", elyxcore)
        elyxcore._setup()
        _set_elyx_state(f"setup done, sdk {__version__}")
    except Exception as e:
        # A broken Elyx engine must not take .plugin support down with it.
        _report_elyx_failure(e)
    return True


def __stop__():
    try:
        import elyxcore
        elyxcore._stop()
    except Exception:
        traceback.print_exc()


def _reset_state():
    pass
