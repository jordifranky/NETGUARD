package com.netguard;

import com.netguard.dto.SimulatedEventForm;
import com.netguard.model.Severity;

public final class TestEvents {

    private TestEvents() {
    }

    public static SimulatedEventForm flow(String srcIp, Integer destPort, int count, boolean increment) {
        SimulatedEventForm form = new SimulatedEventForm();
        form.setSrcIp(srcIp);
        form.setDestIp("192.0.2.10");
        form.setSrcPort(40000);
        form.setDestPort(destPort);
        form.setProtocol("TCP");
        form.setEventType("flow");
        form.setSeverity(Severity.LOW);
        form.setCount(count);
        form.setIncrementDestPort(increment);
        return form;
    }

    public static SimulatedEventForm alert(String srcIp, String signature, Severity severity) {
        SimulatedEventForm form = flow(srcIp, 445, 1, false);
        form.setEventType("alert");
        form.setSignature(signature);
        form.setSeverity(severity);
        return form;
    }
}
