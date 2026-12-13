package io.github.areeves.permitdesk.common;

/** Who caused a change. AI never causes a state change (see decision 0003). */
public enum ActorType {
    PERSON,
    SYSTEM,
    AI
}
