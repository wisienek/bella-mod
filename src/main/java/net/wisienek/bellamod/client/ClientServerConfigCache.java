package net.wisienek.bellamod.client;

public class ClientServerConfigCache {

    private static int initialSkillPoints = 35;
    private static int maxPendingAbilities = 10;

    public static int getInitialSkillPoints() {
        return initialSkillPoints;
    }

    public static void setInitialSkillPoints(int points) {
        initialSkillPoints = points;
    }

    public static int getMaxPendingAbilities() {
        return maxPendingAbilities;
    }

    public static void setMaxPendingAbilities(int max) {
        maxPendingAbilities = max;
    }

    public static void clear() {
        initialSkillPoints = 35;
        maxPendingAbilities = 10;
    }
}
