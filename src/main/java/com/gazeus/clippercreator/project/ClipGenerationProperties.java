package com.gazeus.clippercreator.project;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "clipper.generation")
public class ClipGenerationProperties {

    private int maxSimultaneousProcesses = 1;
    private int queueCapacity = 50;

    public int getMaxSimultaneousProcesses() {
        return maxSimultaneousProcesses;
    }

    public void setMaxSimultaneousProcesses(int maxSimultaneousProcesses) {
        this.maxSimultaneousProcesses = Math.max(1, maxSimultaneousProcesses);
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public void setQueueCapacity(int queueCapacity) {
        this.queueCapacity = Math.max(1, queueCapacity);
    }
}
