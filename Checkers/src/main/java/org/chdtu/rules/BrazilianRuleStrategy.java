package org.chdtu.rules;

public class BrazilianRuleStrategy extends InternationalRuleStrategy {
    public BrazilianRuleStrategy() {
        // Brazilian: majority capture similar to international but on 8x8 board
        this.mandatoryCapture = true;
        this.flyingKings = true;
        this.menCanCaptureBackward = true;
        this.boardSize = 8;
    }
}
