package net.wisienek.bellamod.client;

public class ClientServerConfigCache {

    private static int initialSkillPoints = 35;

    public static int getInitialSkillPoints() {
        return initialSkillPoints;
    }

    public static void setInitialSkillPoints(int points) {
        initialSkillPoints = points;
    }

    public static void clear() {
        initialSkillPoints = 35;
    }
}
