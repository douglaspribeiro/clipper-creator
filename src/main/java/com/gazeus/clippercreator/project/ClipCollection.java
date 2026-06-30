package com.gazeus.clippercreator.project;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "clip_collections")
public class ClipCollection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "output_path", length = 1024)
    private String outputPath;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClipCollection() {
    }

    public ClipCollection(Project project, String name) {
        this.project = project;
        this.name = name;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public String getName() {
        return name;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markReady(String outputPath) {
        this.outputPath = outputPath;
    }

    public void clearOutput() {
        this.outputPath = null;
    }
}
