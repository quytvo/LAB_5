package com.lab5.ex4.achievement;

import android.content.Context;
import android.content.SharedPreferences;

import com.lab5.ex4.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AchievementTracker {

    private static final String PREFERENCES_NAME = "achievement_badges";
    private static final String KEY_BEGINNER = "achievement_beginner";
    private static final String KEY_ACTIVE = "achievement_active";
    private static final String KEY_CHAMPION = "achievement_champion";

    private final SharedPreferences sharedPreferences;

    public AchievementTracker(Context context) {
        sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public AchievementEvaluation getAchievementStates(int currentSteps) {
        return buildEvaluation(currentSteps, false);
    }

    public AchievementEvaluation evaluateAchievements(int currentSteps) {
        return buildEvaluation(currentSteps, true);
    }

    private AchievementEvaluation buildEvaluation(int currentSteps, boolean persistUnlocks) {
        List<AchievementBadge> badges = new ArrayList<>();
        List<AchievementBadge> newlyUnlockedBadges = new ArrayList<>();
        SharedPreferences.Editor editor = persistUnlocks ? sharedPreferences.edit() : null;

        appendBadge(
                badges,
                newlyUnlockedBadges,
                editor,
                AchievementBadge.Type.BEGINNER,
                KEY_BEGINNER,
                R.string.achievement_beginner,
                1000,
                R.color.questBadgeBronze,
                R.color.questBadgeBronzeStroke,
                currentSteps
        );
        appendBadge(
                badges,
                newlyUnlockedBadges,
                editor,
                AchievementBadge.Type.ACTIVE,
                KEY_ACTIVE,
                R.string.achievement_active,
                5000,
                R.color.questBadgeActive,
                R.color.questBadgeActiveStroke,
                currentSteps
        );
        appendBadge(
                badges,
                newlyUnlockedBadges,
                editor,
                AchievementBadge.Type.CHAMPION,
                KEY_CHAMPION,
                R.string.achievement_champion,
                10000,
                R.color.questBadgeChampion,
                R.color.questBadgeChampionStroke,
                currentSteps
        );

        if (editor != null) {
            editor.apply();
        }

        return new AchievementEvaluation(badges, newlyUnlockedBadges);
    }

    private void appendBadge(
            List<AchievementBadge> badges,
            List<AchievementBadge> newlyUnlockedBadges,
            SharedPreferences.Editor editor,
            AchievementBadge.Type type,
            String preferenceKey,
            int nameResId,
            int goalSteps,
            int surfaceColorResId,
            int strokeColorResId,
            int currentSteps
    ) {
        boolean previouslyUnlocked = sharedPreferences.getBoolean(preferenceKey, false);
        boolean isUnlocked = previouslyUnlocked || currentSteps >= goalSteps;

        AchievementBadge badge = new AchievementBadge(
                type,
                nameResId,
                goalSteps,
                surfaceColorResId,
                strokeColorResId,
                isUnlocked
        );
        badges.add(badge);

        if (!previouslyUnlocked && currentSteps >= goalSteps) {
            newlyUnlockedBadges.add(badge);
            if (editor != null) {
                editor.putBoolean(preferenceKey, true);
            }
        }
    }

    public static final class AchievementEvaluation {

        private final List<AchievementBadge> badges;
        private final List<AchievementBadge> newlyUnlockedBadges;

        private AchievementEvaluation(
                List<AchievementBadge> badges,
                List<AchievementBadge> newlyUnlockedBadges
        ) {
            this.badges = Collections.unmodifiableList(new ArrayList<>(badges));
            this.newlyUnlockedBadges = Collections.unmodifiableList(new ArrayList<>(newlyUnlockedBadges));
        }

        public List<AchievementBadge> getBadges() {
            return badges;
        }

        public List<AchievementBadge> getNewlyUnlockedBadges() {
            return newlyUnlockedBadges;
        }

        public int getUnlockedCount() {
            int unlockedCount = 0;
            for (AchievementBadge badge : badges) {
                if (badge.isUnlocked()) {
                    unlockedCount++;
                }
            }
            return unlockedCount;
        }
    }
}
