// Fields mirror exteraGram's RequiredPluginInfo, which elyxcore fills in. https://github.com/exteraSquad/exteraGram
package com.exteragram.messenger.plugins.ui.components;

public class RequiredPluginInfo {
    public static final int STATE_SATISFIED = 0;
    public static final int STATE_MISSING = 1;
    public static final int STATE_DISABLED = 2;
    public static final int STATE_OUTDATED = 3;

    public final String id;
    public String name;
    public String requiredVersion;
    public String currentVersion;
    public String downloadUrl;
    public int state;

    public RequiredPluginInfo(String id) {
        this.id = id;
    }
}
