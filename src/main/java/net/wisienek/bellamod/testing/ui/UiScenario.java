package net.wisienek.bellamod.testing.ui;

import java.util.List;

public interface UiScenario {

	String id();

	default List<String> dependsOn() {
		return List.of();
	}

	boolean tick(UiTest test);

	default String stepName() {
		return "";
	}
}
