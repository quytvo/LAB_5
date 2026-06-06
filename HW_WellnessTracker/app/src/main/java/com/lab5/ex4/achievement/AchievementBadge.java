package com.lab5.ex4.achievement;

public class AchievementBadge {

    public enum Type {
        BEGINNER,
        ACTIVE,
        CHAMPION
    }

    private final Type type;
    private final int nameResId;
    private final int goalSteps;
    private final int surfaceColorResId;
    private final int strokeColorResId;
    private final boolean unlocked;

    public AchievementBadge(
            Type type,
            int nameResId,
            int goalSteps,
            int surfaceColorResId,
            int strokeColorResId,
            boolean unlocked
    ) {
        this.type = type;
        this.nameResId = nameResId;
        this.goalSteps = goalSteps;
        this.surfaceColorResId = surfaceColorResId;
        this.strokeColorResId = strokeColorResId;
        this.unlocked = unlocked;
    }

    public Type getType() {
        return type;
    }

    public int getNameResId() {
        return nameResId;
    }

    public int getGoalSteps() {
        return goalSteps;
    }

    public int getSurfaceColorResId() {
        return surfaceColorResId;
    }

    public int getStrokeColorResId() {
        return strokeColorResId;
    }

    public boolean isUnlocked() {
        return unlocked;
    }
}
