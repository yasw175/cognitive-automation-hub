package com.ibmprep.cpa.workflow;

import com.ibmprep.cpa.model.ProcessDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Loads declarative process definitions from config/process-definitions.properties.
 * Represents the IDCP / IBM Consulting Advantage reusable asset registry.
 */
public class ProcessRegistry {

    private final Map<String, ProcessDefinition> registry = new LinkedHashMap<>();

    public ProcessRegistry(Path configPath) throws IOException {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(configPath)) {
            props.load(in);
        }

        Set<String> intents = props.stringPropertyNames().stream()
                .map(k -> k.split("\\.")[0])
                .collect(Collectors.toCollection(java.util.TreeSet::new));

        for (String intent : intents) {
            double threshold = Double.parseDouble(props.getProperty(intent + ".threshold", "1.0"));
            String autoAction = props.getProperty(intent + ".autoAction", "NONE");
            String queue = props.getProperty(intent + ".escalationQueue", "GENERAL_SERVICE_DESK");
            int sla = Integer.parseInt(props.getProperty(intent + ".slaMinutes", "60"));
            List<String> userSteps = splitList(props.getProperty(intent + ".userSteps", ""));
            List<String> agentChecklist = splitList(props.getProperty(intent + ".agentChecklist", ""));

            registry.put(intent, new ProcessDefinition(
                    intent, threshold, autoAction, queue, sla, userSteps, agentChecklist
            ));
        }
    }

    public ProcessDefinition getForIntent(String intent) {
        return registry.getOrDefault(intent, registry.get("UNKNOWN"));
    }

    public Collection<ProcessDefinition> allProcesses() {
        return registry.values();
    }

    private List<String> splitList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split("\\|"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
