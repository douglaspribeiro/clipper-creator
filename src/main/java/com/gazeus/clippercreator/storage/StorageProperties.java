package com.gazeus.clippercreator.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "clipper.storage")
public class StorageProperties {

    private Path root = Path.of(".storage");

    public Path getRoot() {
        return root;
    }

    public void setRoot(Path root) {
        this.root = root;
    }
}
