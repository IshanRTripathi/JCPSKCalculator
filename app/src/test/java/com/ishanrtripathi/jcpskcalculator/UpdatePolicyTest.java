package com.ishanrtripathi.jcpskcalculator;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UpdatePolicyTest {

    @Test
    public void sameOrOlderRemoteVersionIsNone() {
        assertEquals(UpdatePolicy.Decision.NONE,
                UpdatePolicy.decide(4, "2.0", 4, "2.0", 0));
        assertEquals(UpdatePolicy.Decision.NONE,
                UpdatePolicy.decide(5, "2.1", 4, "2.0", 0));
    }

    @Test
    public void newerMinorReleaseIsOptionalWithNoSkips() {
        assertEquals(UpdatePolicy.Decision.OPTIONAL,
                UpdatePolicy.decide(4, "2.0", 5, "2.1", 0));
    }

    @Test
    public void newerMinorReleaseStaysOptionalAfterOneSkip() {
        assertEquals(UpdatePolicy.Decision.OPTIONAL,
                UpdatePolicy.decide(4, "2.0", 5, "2.1", 1));
    }

    @Test
    public void minorReleaseBecomesMandatoryAfterTwoSkippedReleases() {
        assertEquals(UpdatePolicy.Decision.MANDATORY,
                UpdatePolicy.decide(4, "2.0", 5, "2.1", UpdatePolicy.MAX_SKIPPED_RELEASES));
    }

    @Test
    public void newerMajorReleaseIsAlwaysMandatory() {
        assertEquals(UpdatePolicy.Decision.MANDATORY,
                UpdatePolicy.decide(4, "2.0", 6, "3.0", 0));
    }

    @Test
    public void sameMajorWithNewerCodeIsOptional() {
        assertEquals(UpdatePolicy.Decision.OPTIONAL,
                UpdatePolicy.decide(4, "2.0", 5, "2.0", 0));
    }

    @Test
    public void majorOfParsesVersionNames() {
        assertEquals(2, UpdatePolicy.majorOf("2.1"));
        assertEquals(3, UpdatePolicy.majorOf(" 3 "));
        assertEquals(0, UpdatePolicy.majorOf("bad"));
        assertEquals(0, UpdatePolicy.majorOf(null));
    }
}
