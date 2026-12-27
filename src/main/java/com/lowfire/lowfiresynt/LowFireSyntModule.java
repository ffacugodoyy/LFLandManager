package com.lowfire.lowfiresynt;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class LowFireSyntModule {
    private final String name;
    private final Set<String> lifecycle = Set.of("create", "delete", "list", "enable", "disable");
    private final Set<String> properties = new HashSet<>();
    private final Set<String> rules = new HashSet<>();
    private final Set<String> actions = new HashSet<>();

    public LowFireSyntModule(String name) {
        this.name = name.toLowerCase();
    }

    public String getName() { return name; }
    public Set<String> getLifecycle() { return lifecycle; }
    public Set<String> getProperties() { return Collections.unmodifiableSet(properties); }
    public Set<String> getRules() { return Collections.unmodifiableSet(rules); }
    public Set<String> getActions() { return Collections.unmodifiableSet(actions); }

    public LowFireSyntModule addProperties(String... props) {
        for (String p : props) properties.add(p);
        return this;
    }

    public LowFireSyntModule addRules(String... r) {
        for (String rule : r) rules.add(rule);
        return this;
    }

    public LowFireSyntModule addActions(String... a) {
        for (String action : a) actions.add(action);
        return this;
    }
}
