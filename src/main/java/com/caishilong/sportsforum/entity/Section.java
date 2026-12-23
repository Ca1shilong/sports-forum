package com.caishilong.sportsforum.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "section", uniqueConstraints = @UniqueConstraint(name = "uk_section_name", columnNames = "name"))
public class Section {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 30)
    private String name;
    @Column(nullable = false, length = 100)
    private String description;
    @Column(nullable = false, length = 30)
    private String sportType;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(nullable = false)
    private int sortOrder = 0;

    protected Section() {}
    public Section(String name, String description, String sportType, int sortOrder) {
        this.name = name;
        this.description = description;
        this.sportType = sportType;
        this.sortOrder = sortOrder;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSportType() { return sportType; }
    public void setSportType(String sportType) { this.sportType = sportType; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
