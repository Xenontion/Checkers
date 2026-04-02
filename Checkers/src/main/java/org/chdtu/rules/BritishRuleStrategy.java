package org.chdtu.rules;

public class BritishRuleStrategy extends AbstractRuleStrategy {
    public BritishRuleStrategy() {
        // Standard English draughts: men move forward only, must capture, no flying kings.
        this.mandatoryCapture = true;
        this.flyingKings = false;
        this.menCanCaptureBackward = false;
        this.boardSize = 8;
    }
}