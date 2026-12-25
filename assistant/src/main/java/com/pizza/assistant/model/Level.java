package com.pizza.assistant.model;

/** How strong the model must be. Which model that is, is written in the settings. */
public enum Level {
    LIGHT, STRONG;

    public Level other() {
        return this == LIGHT ? STRONG : LIGHT;
    }
}
