package com.lowfire.lowfiresynt;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class LowFireSyntRegistry {
    private final Map<String, LowFireSyntModule> modules = new HashMap<>();

    public void register(LowFireSyntModule module) {
        modules.put(module.getName(), module);
    }

    public LowFireSyntModule get(String name) {
        return modules.get(name.toLowerCase());
    }

    public Set<String> getModuleNames() {
        return Collections.unmodifiableSet(modules.keySet());
    }
}
