package com.gymtracker.backend.domain.exercise;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
public class Exercise {
    @Id
    @GeneratedValue
    private UUID id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Equipment equipment;

    @Enumerated(EnumType.STRING)
    private MovementPattern movementPattern;

    @ElementCollection
    @CollectionTable(name = "exercise_primary_muscle", joinColumns = @JoinColumn(name = "exercise_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "muscle")
    private Set<Muscle> primaryMuscles = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "exercise_secondary_muscle", joinColumns = @JoinColumn(name = "exercise_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "muscle")
    private Set<Muscle> secondaryMuscles = new HashSet<>();

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public MovementPattern getMovementPattern() {
        return movementPattern;
    }

    public void setMovementPattern(MovementPattern movementPattern) {
        this.movementPattern = movementPattern;
    }

    public Set<Muscle> getPrimaryMuscles() {
        return primaryMuscles;
    }

    public Set<Muscle> getSecondaryMuscles() {
        return secondaryMuscles;
    }
}
